package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.model.PendingPhotoUpload
import com.example.model.PhotoCategory
import com.example.model.PhotoUploadStatus
import com.example.model.VenuePhotoLimits
import java.io.File

/**
 * Reusable Venue Photos picker and manager supporting:
 * - Camera capture via FileProvider + runtime CAMERA permission
 * - Multi-select gallery picker via zero-permission PickMultipleVisualMedia(10)
 * - Rounded dashed upload drop-zone matching AccessPath's dark & neon-green brand
 * - Category tagging (12 accessibility categories), description, cover choice, reorder, replace, remove
 * - Per-photo upload progress, retry failed upload, and cancel ongoing upload
 */
@Composable
fun VenuePhotoUploadSection(
    photos: List<PendingPhotoUpload>,
    onPhotosChange: (List<PendingPhotoUpload>) -> Unit,
    modifier: Modifier = Modifier,
    allowCoverSelection: Boolean = true,
    maxPhotos: Int = VenuePhotoLimits.MAX_PHOTOS_PER_BATCH,
    isUploading: Boolean = false,
    onRetryPhoto: ((String) -> Unit)? = null,
    onCancelPhoto: ((String) -> Unit)? = null,
    sectionTitle: String = "Venue Photos"
) {
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var replaceTargetLocalId by remember { mutableStateOf<String?>(null) }
    var inlineMessage by remember { mutableStateOf<String?>(null) }

    val remainingSlots = (maxPhotos - photos.size).coerceAtLeast(0)

    val multiGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxPhotos.coerceAtLeast(2))
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        inlineMessage = null
        val allowed = uris.take(remainingSlots)
        if (uris.size > remainingSlots) {
            inlineMessage = "Maximum $maxPhotos photos allowed per upload. Added first $remainingSlots."
        }
        val newDrafts = allowed.mapIndexed { idx, uri ->
            PendingPhotoUpload(
                uri = uri,
                category = PhotoCategory.MAIN_ENTRANCE,
                isCover = allowCoverSelection && photos.isEmpty() && idx == 0
            )
        }
        onPhotosChange(photos + newDrafts)
    }

    val singleReplaceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetId = replaceTargetLocalId
        replaceTargetLocalId = null
        if (uri == null || targetId == null) return@rememberLauncherForActivityResult
        inlineMessage = null
        onPhotosChange(
            photos.map { draft ->
                if (draft.localId == targetId) {
                    draft.copy(
                        uri = uri,
                        status = PhotoUploadStatus.PENDING,
                        progress = 0f,
                        errorMessage = null
                    )
                } else draft
            }
        )
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            inlineMessage = null
            if (photos.size >= maxPhotos) {
                inlineMessage = "Maximum $maxPhotos photos reached."
            } else {
                onPhotosChange(
                    photos + PendingPhotoUpload(
                        uri = uri,
                        category = PhotoCategory.MAIN_ENTRANCE,
                        isCover = allowCoverSelection && photos.isEmpty()
                    )
                )
            }
        }
    }

    val launchCamera: () -> Unit = {
        val uri = createTempCameraUri(context)
        if (uri != null) {
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            inlineMessage = "Unable to prepare camera capture file on this device."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            inlineMessage = "Camera permission is needed to take a venue photo. You can still upload from your gallery."
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("venue_photo_upload_section")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Text(
                    text = "${photos.size} / $maxPhotos",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Rounded dashed neon-green upload zone
        val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E1411))
                .testTag("venue_photo_dropzone")
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRoundRect(
                    color = borderColor,
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Add clear accessibility photos",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Up to $maxPhotos photos • JPG, PNG, WebP, or HEIC • Max 10 MB each",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (remainingSlots <= 0) {
                                inlineMessage = "Maximum $maxPhotos photos selected. Remove one to add another."
                                return@OutlinedButton
                            }
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) launchCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        enabled = !isUploading && remainingSlots > 0,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("take_photo_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Take Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = {
                            if (remainingSlots <= 0) {
                                inlineMessage = "Maximum $maxPhotos photos selected. Remove one to add another."
                                return@OutlinedButton
                            }
                            multiGalleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isUploading && remainingSlots > 0,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("upload_gallery_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Privacy guidance note
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF141A17))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.PrivacyTip,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Privacy tip: Avoid identifiable faces, private documents, or license plates. GPS metadata is stripped on upload.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (inlineMessage != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = inlineMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (photos.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                photos.forEachIndexed { index, draft ->
                    DraftPhotoCard(
                        draft = draft,
                        index = index,
                        total = photos.size,
                        allowCoverSelection = allowCoverSelection,
                        isUploading = isUploading,
                        onSetCover = {
                            onPhotosChange(
                                photos.mapIndexed { idx, item -> item.copy(isCover = idx == index) }
                            )
                        },
                        onCategoryChange = { newCat ->
                            onPhotosChange(
                                photos.map { item -> if (item.localId == draft.localId) item.copy(category = newCat) else item }
                            )
                        },
                        onDescriptionChange = { newDesc ->
                            onPhotosChange(
                                photos.map { item ->
                                    if (item.localId == draft.localId) item.copy(description = newDesc.take(280)) else item
                                }
                            )
                        },
                        onMoveLeft = {
                            if (index > 0) {
                                val mutable = photos.toMutableList()
                                val item = mutable.removeAt(index)
                                mutable.add(index - 1, item)
                                onPhotosChange(mutable)
                            }
                        },
                        onMoveRight = {
                            if (index < photos.lastIndex) {
                                val mutable = photos.toMutableList()
                                val item = mutable.removeAt(index)
                                mutable.add(index + 1, item)
                                onPhotosChange(mutable)
                            }
                        },
                        onReplace = {
                            replaceTargetLocalId = draft.localId
                            singleReplaceLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemove = {
                            val updated = photos.filterNot { it.localId == draft.localId }
                            val fixedCover = if (allowCoverSelection && updated.isNotEmpty() && updated.none { it.isCover }) {
                                updated.mapIndexed { idx, item -> item.copy(isCover = idx == 0) }
                            } else updated
                            onPhotosChange(fixedCover)
                        },
                        onRetry = { onRetryPhoto?.invoke(draft.localId) },
                        onCancel = { onCancelPhoto?.invoke(draft.localId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DraftPhotoCard(
    draft: PendingPhotoUpload,
    index: Int,
    total: Int,
    allowCoverSelection: Boolean,
    isUploading: Boolean,
    onSetCover: () -> Unit,
    onCategoryChange: (PhotoCategory) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onReplace: () -> Unit,
    onRemove: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    var categoryExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF141A17),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (draft.isCover && allowCoverSelection) 1.5.dp else 1.dp,
                color = if (draft.isCover && allowCoverSelection) MaterialTheme.colorScheme.primary else Color(0xFF28332D),
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("draft_photo_card_$index")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0A0F0D))
                ) {
                    AsyncImage(
                        model = draft.uri,
                        contentDescription = "Selected venue photo ${index + 1}, ${draft.category.label}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    if (draft.isCover && allowCoverSelection) {
                        Surface(
                            shape = RoundedCornerShape(bottomEnd = 8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.TopStart)
                        ) {
                            Text(
                                text = "Cover",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF06150C),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Category selector dropdown
                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0C120F),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFF28332D), RoundedCornerShape(10.dp))
                                .clickable(enabled = !isUploading) { categoryExpanded = true }
                                .testTag("draft_photo_category_$index")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 40.dp)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = draft.category.label,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Change",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false }
                        ) {
                            PhotoCategory.entries.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.label) },
                                    onClick = {
                                        onCategoryChange(cat)
                                        categoryExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draft.description,
                        onValueChange = onDescriptionChange,
                        enabled = !isUploading && draft.status != PhotoUploadStatus.UPLOADED,
                        placeholder = { Text("Short description (optional)", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Action bar: cover, reorder, replace, remove
            if (draft.status == PhotoUploadStatus.PENDING || draft.status == PhotoUploadStatus.FAILED || draft.status == PhotoUploadStatus.CANCELLED) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (allowCoverSelection) {
                            IconButton(onClick = onSetCover, enabled = !isUploading) {
                                Icon(
                                    imageVector = if (draft.isCover) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = if (draft.isCover) "Cover photo" else "Set as cover photo",
                                    tint = if (draft.isCover) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = onMoveLeft, enabled = !isUploading && index > 0) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Move photo earlier",
                                tint = if (index > 0) MaterialTheme.colorScheme.onSurface else Color(0xFF425049)
                            )
                        }
                        IconButton(onClick = onMoveRight, enabled = !isUploading && index < total - 1) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Move photo later",
                                tint = if (index < total - 1) MaterialTheme.colorScheme.onSurface else Color(0xFF425049)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onReplace, enabled = !isUploading) {
                            Icon(
                                imageVector = Icons.Outlined.SwapHoriz,
                                contentDescription = "Replace photo",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onRemove, enabled = !isUploading) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove photo",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Per-photo upload status / progress / retry / cancel
            when (draft.status) {
                PhotoUploadStatus.VALIDATING,
                PhotoUploadStatus.UPLOADING,
                PhotoUploadStatus.SAVING_METADATA -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { draft.progress.coerceIn(0f, 1f) },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = Color(0xFF28332D),
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Text(
                            text = "${(draft.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = onCancel) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cancel photo upload",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = when (draft.status) {
                            PhotoUploadStatus.VALIDATING -> "Optimizing & stripping GPS metadata..."
                            PhotoUploadStatus.SAVING_METADATA -> "Saving photo details..."
                            else -> "Uploading to Firebase Storage..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                PhotoUploadStatus.UPLOADED -> {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Uploaded successfully",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                PhotoUploadStatus.FAILED -> {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = draft.errorMessage ?: "Upload failed.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        TextButton(onClick = onRetry) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Retry")
                        }
                    }
                }

                PhotoUploadStatus.CANCELLED -> {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Upload cancelled.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                PhotoUploadStatus.PENDING -> Unit
            }
        }
    }
}

private fun createTempCameraUri(context: Context): Uri? {
    return try {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "venue_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (_: Exception) {
        null
    }
}
