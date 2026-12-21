package com.example.data.remote

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.model.PhotoCategory
import com.example.model.PhotoModerationStatus
import com.example.model.VenuePhoto
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.UploadTask
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Keep
@IgnoreExtraProperties
data class FirestoreVenuePhotoDto(
    @DocumentId val id: String = "",
    val venueId: String = "",
    val storagePath: String = "",
    val thumbnailStoragePath: String = "",
    val downloadUrl: String = "",
    val thumbnailUrl: String = "",
    val category: String = PhotoCategory.GENERAL_VENUE_PHOTO.id,
    val description: String = "",
    val uploadedBy: String = "",
    val uploaderName: String = "",
    val uploadedAt: Timestamp? = null,
    val displayOrder: Int = 0,
    val isCover: Boolean = false,
    val contentHash: String = "",
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val fileSizeBytes: Long = 0L,
    val moderationStatus: String = PhotoModerationStatus.PENDING.id
)

/**
 * Real Firebase Storage + Firestore photo repository.
 * - Uploads compressed WebP full & thumbnail images to `venues/{venueId}/photos/{photoId}.webp`.
 * - Persists metadata under `community_venues/{venueId}/photos/{photoId}` in the provisioned DB.
 * - Cleans up orphaned Storage objects if the Firestore metadata write fails.
 * - Never fabricates upload success when Firebase Storage is unavailable or misconfigured.
 */
class FirebaseStoragePhotoRepository(context: Context) {

    private val appContext = context.applicationContext
    private val processor = VenuePhotoProcessor(appContext)
    private val activeTasks = ConcurrentHashMap<String, UploadTask>()

    private val firestore: FirebaseFirestore by lazy {
        val dbId = appContext.getString(R.string.firestore_database_id)
        require(dbId.isNotBlank() && dbId != "(default)") {
            "Provisioned firestore_database_id is missing."
        }
        FirebaseFirestore.getInstance(dbId)
    }

    private val storage: FirebaseStorage by lazy {
        FirebaseStorage.getInstance()
    }

    fun observeVenuePhotos(venueId: String): Flow<List<VenuePhoto>> {
        val safeVenueId = sanitizeId(venueId)
        return firestore.collection("community_venues")
            .document(safeVenueId)
            .collection("photos")
            .orderBy("displayOrder", Query.Direction.ASCENDING)
            .limit(40)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreVenuePhotoDto::class.java)?.toDomain()
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.logSafeWarning("observeVenuePhotos($safeVenueId)", e)
                emit(emptyList())
            }
    }

    fun observeRecentCommunityPhotos(): Flow<Map<String, List<VenuePhoto>>> {
        return firestore.collectionGroup("photos")
            .orderBy("uploadedAt", Query.Direction.DESCENDING)
            .limit(200)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { it.toObject(FirestoreVenuePhotoDto::class.java)?.toDomain() }
                    .groupBy { it.venueId }
                    .mapValues { (_, list) -> list.sortedBy { it.displayOrder } }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.logSafeWarning("observeRecentCommunityPhotos", e)
                emit(emptyMap())
            }
    }

    suspend fun uploadVenuePhoto(
        draftId: String,
        venueId: String,
        uri: Uri,
        category: PhotoCategory,
        description: String,
        uploaderUid: String,
        uploaderName: String,
        displayOrder: Int,
        isCover: Boolean,
        existingHashes: Set<String> = emptySet(),
        onProgress: (Float) -> Unit = {}
    ): Result<VenuePhoto> = withContext(Dispatchers.IO) {
        val safeVenueId = sanitizeId(venueId)
        val photoId = "p_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val fullPath = "venues/$safeVenueId/photos/$photoId.webp"
        val thumbPath = "venues/$safeVenueId/photos/${photoId}_thumb.webp"

        try {
            if (uploaderUid.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Please sign in to upload venue photos."))
            }

            onProgress(0.05f)
            val processed = processor.processForUpload(uri).getOrElse { err ->
                return@withContext Result.failure(err)
            }

            if (processed.contentHashSha256 in existingHashes) {
                return@withContext Result.failure(
                    IllegalStateException("Duplicate photo detected. This image has already been uploaded for this venue.")
                )
            }

            val metadata = StorageMetadata.Builder()
                .setContentType(processed.mimeType)
                .setCustomMetadata("uploadedBy", uploaderUid)
                .setCustomMetadata("venueId", safeVenueId)
                .setCustomMetadata("photoId", photoId)
                .setCustomMetadata("category", category.id)
                .build()

            val fullRef = storage.reference.child(fullPath)
            val uploadTask = fullRef.putBytes(processed.fullBytes, metadata)
            activeTasks[draftId] = uploadTask

            uploadTask.addOnProgressListener { snap ->
                val ratio = if (snap.totalByteCount > 0L) {
                    snap.bytesTransferred.toFloat() / snap.totalByteCount.toFloat()
                } else 0.1f
                onProgress((0.10f + ratio * 0.65f).coerceIn(0.10f, 0.75f))
            }

            uploadTask.await()
            activeTasks.remove(draftId)
            val downloadUrl = fullRef.downloadUrl.await().toString()

            // Upload lightweight thumbnail for fast cards/preloads
            onProgress(0.80f)
            val thumbRef = storage.reference.child(thumbPath)
            val thumbUrl = try {
                thumbRef.putBytes(processed.thumbnailBytes, metadata).await()
                thumbRef.downloadUrl.await().toString()
            } catch (thumbErr: Exception) {
                if (thumbErr is CancellationException) throw thumbErr
                Log.w(TAG, "Thumbnail upload skipped: ${thumbErr.javaClass.simpleName}")
                downloadUrl
            }

            onProgress(0.92f)
            val photoDocRef = firestore.collection("community_venues")
                .document(safeVenueId)
                .collection("photos")
                .document(photoId)

            val docPayload = mapOf(
                "venueId" to safeVenueId,
                "storagePath" to fullPath,
                "thumbnailStoragePath" to thumbPath,
                "downloadUrl" to downloadUrl,
                "thumbnailUrl" to thumbUrl,
                "category" to category.id,
                "description" to description.trim().take(280),
                "uploadedBy" to uploaderUid,
                "uploaderName" to uploaderName.trim().take(80).ifBlank { "Community Contributor" },
                "uploadedAt" to FieldValue.serverTimestamp(),
                "displayOrder" to displayOrder.coerceAtLeast(0),
                "isCover" to isCover,
                "contentHash" to processed.contentHashSha256,
                "widthPx" to processed.widthPx,
                "heightPx" to processed.heightPx,
                "fileSizeBytes" to processed.fullBytes.size.toLong(),
                "moderationStatus" to PhotoModerationStatus.PENDING.id
            )

            try {
                photoDocRef.set(docPayload).await()
            } catch (metaErr: Exception) {
                // Clean up orphaned Storage files if metadata write fails
                runCatching { fullRef.delete().await() }
                runCatching { thumbRef.delete().await() }
                throw metaErr
            }

            onProgress(1f)
            Result.success(
                VenuePhoto(
                    id = photoId,
                    venueId = safeVenueId,
                    storagePath = fullPath,
                    thumbnailStoragePath = thumbPath,
                    downloadUrl = downloadUrl,
                    thumbnailUrl = thumbUrl,
                    category = category,
                    description = description.trim().take(280),
                    uploadedBy = uploaderUid,
                    uploaderName = uploaderName.trim().take(80).ifBlank { "Community Contributor" },
                    uploadedAtMillis = System.currentTimeMillis(),
                    uploadedDateLabel = SimpleDateFormat("MMM d, yyyy", Locale.US).format(java.util.Date()),
                    displayOrder = displayOrder,
                    isCover = isCover,
                    contentHash = processed.contentHashSha256,
                    widthPx = processed.widthPx,
                    heightPx = processed.heightPx,
                    fileSizeBytes = processed.fullBytes.size.toLong(),
                    moderationStatus = PhotoModerationStatus.PENDING
                )
            )
        } catch (ce: CancellationException) {
            activeTasks.remove(draftId)
            throw ce
        } catch (e: Exception) {
            activeTasks.remove(draftId)
            val friendly = mapStorageErrorMessage(e)
            Log.w(TAG, "uploadVenuePhoto failed (${e.javaClass.simpleName}): $friendly")
            Result.failure(Exception(friendly, e))
        }
    }

    fun cancelUpload(draftId: String): Boolean {
        val task = activeTasks.remove(draftId) ?: return false
        return task.cancel()
    }

    suspend fun deleteVenuePhoto(venueId: String, photo: VenuePhoto): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val safeVenueId = sanitizeId(venueId)
            firestore.collection("community_venues")
                .document(safeVenueId)
                .collection("photos")
                .document(sanitizeId(photo.id))
                .delete()
                .await()
            if (photo.storagePath.isNotBlank()) {
                runCatching { storage.reference.child(photo.storagePath).delete().await() }
            }
            if (photo.thumbnailStoragePath.isNotBlank()) {
                runCatching { storage.reference.child(photo.thumbnailStoragePath).delete().await() }
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(Exception(mapStorageErrorMessage(e), e))
        }
    }

    suspend fun reportPhoto(
        reporterUid: String,
        venueId: String,
        photoId: String,
        reason: String,
        details: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val reportId = "pr_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            firestore.collection("photo_reports")
                .document(reportId)
                .set(
                    mapOf(
                        "reporterUid" to reporterUid,
                        "venueId" to sanitizeId(venueId),
                        "photoId" to sanitizeId(photoId),
                        "reason" to reason.trim().take(80),
                        "details" to details.trim().take(400),
                        "status" to "OPEN",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            FirestoreErrorHandler.logSafeWarning("reportPhoto", e)
            Result.failure(e)
        }
    }

    private fun mapStorageErrorMessage(error: Exception): String {
        if (error is StorageException) {
            return when (error.errorCode) {
                StorageException.ERROR_BUCKET_NOT_FOUND,
                StorageException.ERROR_PROJECT_NOT_FOUND ->
                    "Firebase Storage is not enabled yet for this project. Enable Storage in Firebase Console and deploy storage.rules."
                StorageException.ERROR_NOT_AUTHORIZED ->
                    "Upload denied by Firebase Storage security rules. Sign in and verify storage.rules are deployed."
                StorageException.ERROR_NOT_AUTHENTICATED ->
                    "Please sign in before uploading venue photos."
                StorageException.ERROR_CANCELED ->
                    "Upload cancelled."
                StorageException.ERROR_RETRY_LIMIT_EXCEEDED ->
                    "Network unstable — upload timed out. Please retry."
                else -> error.localizedMessage ?: "Firebase Storage upload failed."
            }
        }
        val msg = error.message.orEmpty()
        if (msg.contains("does not exist at location", ignoreCase = true) ||
            msg.contains("Object does not exist", ignoreCase = true)
        ) {
            return "Firebase Storage bucket is not initialized yet. Enable Storage in Firebase Console."
        }
        return msg.ifBlank { "Unable to upload photo. Check your connection and try again." }
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(128).ifBlank { "v_${System.currentTimeMillis()}" }
    }

    private fun FirestoreVenuePhotoDto.toDomain(): VenuePhoto {
        val millis = uploadedAt?.toDate()?.time ?: 0L
        val label = uploadedAt?.toDate()?.let {
            SimpleDateFormat("MMM d, yyyy", Locale.US).format(it)
        } ?: "Recently uploaded"
        return VenuePhoto(
            id = id,
            venueId = venueId,
            storagePath = storagePath,
            thumbnailStoragePath = thumbnailStoragePath,
            downloadUrl = downloadUrl,
            thumbnailUrl = thumbnailUrl.ifBlank { downloadUrl },
            category = PhotoCategory.fromId(category),
            description = description,
            uploadedBy = uploadedBy,
            uploaderName = uploaderName,
            uploadedAtMillis = millis,
            uploadedDateLabel = label,
            displayOrder = displayOrder,
            isCover = isCover,
            contentHash = contentHash,
            widthPx = widthPx,
            heightPx = heightPx,
            fileSizeBytes = fileSizeBytes,
            moderationStatus = PhotoModerationStatus.fromId(moderationStatus)
        )
    }

    companion object {
        private const val TAG = "AccessPathStorage"
    }
}
