package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AccessibilityCategory
import com.example.model.Place
import com.example.ui.theme.AppSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewSubmissionSheet(
    place: Place,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onSubmitReview: (
        authorName: String,
        authorRole: String,
        stepFreeRating: Int,
        liftsRating: Int,
        washroomsRating: Int,
        seatingRating: Int,
        wayfindingRating: Int,
        comment: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var authorName by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("Wheelchair User") }

    var overallQuickRating by remember { mutableIntStateOf(5) }
    var showCategoryFineTune by remember { mutableStateOf(false) }

    var stepFreeRating by remember { mutableIntStateOf(5) }
    var liftsRating by remember { mutableIntStateOf(5) }
    var washroomsRating by remember { mutableIntStateOf(5) }
    var seatingRating by remember { mutableIntStateOf(5) }
    var wayfindingRating by remember { mutableIntStateOf(5) }

    var commentText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val roles = listOf(
        "Wheelchair User",
        "Power Chair Traveler",
        "Senior (Walker/Cane)",
        "Low Vision / Guide Dog",
        "Deaf / Hard of Hearing",
        "Sensory / Neurodivergent",
        "Parent with Stroller",
        "General Visitor"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier.testTag("review_submission_sheet"),
        containerColor = MaterialTheme.colorScheme.surface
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
                        text = "Rate & Review Venue",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(AppSpacing.minTouchTarget)
                        .testTag("close_review_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close review form"
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.md))

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_star_rating_card")
            ) {
                Column(
                    modifier = Modifier.padding(AppSpacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    Text(
                        text = "Overall Accessibility Rating",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (star in 1..5) {
                            val isSelected = star <= overallQuickRating
                            Icon(
                                imageVector = if (isSelected) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "$star stars",
                                tint = if (isSelected) Color(0xFFEAB308) else MaterialTheme.colorScheme.outline,
                                modifier = Modifier
                                    .size(AppSpacing.minTouchTarget)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(bounded = true, radius = 24.dp)
                                    ) {
                                        overallQuickRating = star
                                        stepFreeRating = star
                                        liftsRating = star
                                        washroomsRating = star
                                        seatingRating = star
                                        wayfindingRating = star
                                    }
                                    .padding(6.dp)
                                    .testTag("quick_star_$star")
                            )
                        }
                    }

                    Text(
                        text = when (overallQuickRating) {
                            5 -> "5 Stars • Barrier-Free"
                            4 -> "4 Stars • Highly Accessible"
                            3 -> "3 Stars • Moderate Access"
                            2 -> "2 Stars • Noticeable Barriers"
                            else -> "1 Star • Severe Obstacles"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.md))

            OutlinedTextField(
                value = authorName,
                onValueChange = { authorName = it },
                label = { Text("Your Name or Display Initials") },
                placeholder = { Text("e.g. Alex Rivera") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("author_name_input")
            )

            Spacer(modifier = Modifier.height(AppSpacing.md))

            Text(
                text = "Your Accessibility Perspective",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(AppSpacing.sm))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                roles.forEach { role ->
                    val isSelected = role == selectedRole
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .clickable { selectedRole = role }
                            .testTag("role_chip_$role")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm)
                        ) {
                            Text(
                                text = role,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.lg))

            Text(
                text = "Written Experience",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(AppSpacing.xs))
            OutlinedTextField(
                value = commentText,
                onValueChange = {
                    commentText = it
                    errorMessage = null
                },
                placeholder = {
                    Text("Share entrance, lift, seating, or restroom details you observed...")
                },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("review_comment_input")
            )

            Spacer(modifier = Modifier.height(AppSpacing.md))

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppSpacing.minTouchTarget)
                    .clickable { showCategoryFineTune = !showCategoryFineTune }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (showCategoryFineTune) "Hide category star breakdown" else "Customize individual category stars (Optional)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (showCategoryFineTune) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            AnimatedVisibility(visible = showCategoryFineTune) {
                Column(
                    modifier = Modifier.padding(top = AppSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    InteractiveCategoryRatingInput(
                        category = AccessibilityCategory.STEP_FREE,
                        currentRating = stepFreeRating,
                        onRatingChanged = { stepFreeRating = it }
                    )
                    InteractiveCategoryRatingInput(
                        category = AccessibilityCategory.LIFTS,
                        currentRating = liftsRating,
                        onRatingChanged = { liftsRating = it }
                    )
                    InteractiveCategoryRatingInput(
                        category = AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                        currentRating = washroomsRating,
                        onRatingChanged = { washroomsRating = it }
                    )
                    InteractiveCategoryRatingInput(
                        category = AccessibilityCategory.SEATING,
                        currentRating = seatingRating,
                        onRatingChanged = { seatingRating = it }
                    )
                    InteractiveCategoryRatingInput(
                        category = AccessibilityCategory.WAYFINDING,
                        currentRating = wayfindingRating,
                        onRatingChanged = { wayfindingRating = it }
                    )
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(AppSpacing.sm))
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = AppSpacing.minTouchTarget)
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        if (commentText.trim().length < 4) {
                            errorMessage = "Please enter a brief written observation."
                            return@Button
                        }
                        onSubmitReview(
                            authorName.ifBlank { "Community Contributor" },
                            selectedRole,
                            stepFreeRating,
                            liftsRating,
                            washroomsRating,
                            seatingRating,
                            wayfindingRating,
                            commentText
                        )
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .weight(1.5f)
                        .heightIn(min = AppSpacing.minTouchTarget)
                        .testTag("submit_review_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(if (isSubmitting) "Submitting..." else "Submit Rating")
                }
            }
        }
    }
}
