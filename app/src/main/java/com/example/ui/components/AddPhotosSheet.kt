package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.PendingPhotoUpload
import com.example.model.PhotoUploadStatus
import com.example.ui.theme.AppSpacing

/**
 * Sheet for appending new accessibility photos to an existing venue.
 * Never overwrites existing venue photos or the venue's cover photo preference.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPhotosSheet(
    venueName: String,
    existingPhotoCount: Int,
    drafts: List<PendingPhotoUpload>,
    isUploading: Boolean,
    statusMessage: String?,
    onDraftsChange: (List<PendingPhotoUpload>) -> Unit,
    onUploadClick: () -> Unit,
    onRetryPhoto: (String) -> Unit,
    onCancelPhoto: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var localError by remember { mutableStateOf<String?>(null) }
    val pendingCount = drafts.count {
        it.status == PhotoUploadStatus.PENDING || it.status == PhotoUploadStatus.FAILED || it.status == PhotoUploadStatus.CANCELLED
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isUploading) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("add_photos_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.lg)
                .verticalScroll(rememberScrollState())
                .padding(bottom = AppSpacing.xl)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add Venue Photos",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$venueName • Appends to $existingPhotoCount existing photo${if (existingPhotoCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDismiss, enabled = !isUploading) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close add photos sheet")
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.md))

            VenuePhotoUploadSection(
                photos = drafts,
                onPhotosChange = {
                    localError = null
                    onDraftsChange(it)
                },
                allowCoverSelection = false,
                isUploading = isUploading,
                onRetryPhoto = onRetryPhoto,
                onCancelPhoto = onCancelPhoto,
                sectionTitle = "New Photos to Append"
            )

            if (!statusMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(AppSpacing.sm))
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (localError != null) {
                Spacer(modifier = Modifier.height(AppSpacing.sm))
                Text(
                    text = localError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isUploading,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Close")
                }
                Button(
                    onClick = {
                        if (pendingCount == 0) {
                            localError = "Select or capture at least one photo to upload."
                            return@Button
                        }
                        localError = null
                        onUploadClick()
                    },
                    enabled = !isUploading && pendingCount > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("confirm_upload_photos_button")
                ) {
                    Text(
                        text = if (isUploading) "Uploading..." else "Upload $pendingCount Photo${if (pendingCount == 1) "" else "s"}",
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
