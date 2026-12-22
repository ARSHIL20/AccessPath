package com.example.ui.screens

import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.AccessibilityPassport
import com.example.model.AccessibilityProfile
import com.example.model.PassportProfile
import com.example.model.PrivacyPreferences
import com.example.model.RequirementKey
import com.example.model.UserProfile
import com.example.ui.auth.AuthSessionState
import com.example.ui.theme.AppElevation
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.ScoreExcellentContainer
import com.example.ui.theme.ScoreExcellentText
import com.example.ui.theme.computeAdaptiveLayoutSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val AVATAR_COLORS = listOf(
    Pair("Teal Ocean", listOf(Color(0xFF0D9488), Color(0xFF14B8A6))),
    Pair("Royal Indigo", listOf(Color(0xFF4F46E5), Color(0xFF6366F1))),
    Pair("Emerald Forest", listOf(Color(0xFF059669), Color(0xFF10B981))),
    Pair("Sunset Rose", listOf(Color(0xFFE11D48), Color(0xFFF43F5E))),
    Pair("Amber Solar", listOf(Color(0xFFD97706), Color(0xFFF59E0B)))
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UserProfileScreen(
    userProfile: UserProfile,
    passport: AccessibilityPassport,
    authSession: AuthSessionState = AuthSessionState.Guest,
    isAuthBusy: Boolean = false,
    authMessage: String? = null,
    appearanceMode: String = "dark",
    onAppearanceModeChanged: (String) -> Unit = {},
    languageCode: String = "en",
    onLanguageCodeChanged: (String) -> Unit = {},
    highContrast: Boolean = false,
    onHighContrastChanged: (Boolean) -> Unit = {},
    reducedMotionEnabled: Boolean = false,
    onReducedMotionChanged: (Boolean) -> Unit = {},
    notificationsEnabled: Boolean = true,
    onNotificationsEnabledChanged: (Boolean) -> Unit = {},
    voiceGuidanceEnabled: Boolean = false,
    onVoiceGuidanceChanged: (Boolean) -> Unit = {},
    autoPlayCarouselsEnabled: Boolean = true,
    onAutoPlayCarouselsChanged: (Boolean) -> Unit = {},
    onOpenSavedTab: () -> Unit = {},
    onSelectPassportProfile: (String) -> Unit,
    onSetFamilyMode: (Boolean, Set<String>) -> Unit = { _, _ -> },
    onCreatePassportProfile: (
        name: String,
        baseProfile: AccessibilityProfile,
        essentialRequirements: Set<RequirementKey>,
        preferredRequirements: Set<RequirementKey>
    ) -> Unit,
    onUpdatePassportRequirements: (
        profileId: String,
        essentialRequirements: Set<RequirementKey>,
        preferredRequirements: Set<RequirementKey>
    ) -> Unit,
    onUpdatePrivacy: (PrivacyPreferences) -> Unit,
    onSaveProfile: (
        fullName: String,
        email: String,
        phone: String,
        location: String,
        avatarIndex: Int,
        preferredProfile: AccessibilityProfile,
        bio: String
    ) -> Unit,
    onOpenSignIn: () -> Unit = {},
    onSignInWithGoogle: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()

    var isEditing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var saveSuccessMessage by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showCreatePassportSheet by remember { mutableStateOf(false) }
    var showRequirementsEditor by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var expandedGuide by remember { mutableStateOf(false) }
    var expandedAbout by remember { mutableStateOf(false) }
    var expandedHelp by remember { mutableStateOf(false) }

    BackHandler(enabled = isEditing) {
        isEditing = false
        validationError = null
    }

    var nameField by remember(userProfile, isEditing) { mutableStateOf(userProfile.fullName) }
    var emailField by remember(userProfile, isEditing) { mutableStateOf(userProfile.email) }
    var phoneField by remember(userProfile, isEditing) { mutableStateOf(userProfile.phone) }
    var locationField by remember(userProfile, isEditing) { mutableStateOf(userProfile.location) }
    var bioField by remember(userProfile, isEditing) { mutableStateOf(userProfile.bio) }
    var selectedAvatarIndex by remember(userProfile, isEditing) { mutableIntStateOf(userProfile.avatarIndex) }
    var selectedProfileType by remember(userProfile, isEditing) { mutableStateOf(userProfile.preferredProfile) }

    val activePassport = passport.activeProfile

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("user_profile_screen"),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Profile",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                },
                actions = {
                    if (!isEditing) {
                        IconButton(
                            onClick = {
                                isEditing = true
                                validationError = null
                                saveSuccessMessage = null
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_profile_action_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Profile",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val layoutSpec = computeAdaptiveLayoutSpec(
                availableWidthDp = maxWidth,
                fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = com.example.ui.theme.AppContentWidth.readableMax)
                    .testTag("profile_scroll_column"),
                contentPadding = PaddingValues(
                    horizontal = layoutSpec.horizontalPadding,
                    vertical = AppSpacing.lg
                ),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
            if (saveSuccessMessage != null) {
                item {
                    AnimatedVisibility(
                        visible = saveSuccessMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            color = ScoreExcellentContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_save_success_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = ScoreExcellentText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = saveSuccessMessage ?: "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ScoreExcellentText
                                )
                            }
                        }
                    }
                }
            }

            if (validationError != null) {
                item {
                    AnimatedVisibility(
                        visible = validationError != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_validation_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = validationError ?: "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            // Profile Header Card
            item {
                val activeColors = AVATAR_COLORS.getOrElse(selectedAvatarIndex) { AVATAR_COLORS.first() }.second
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_header_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = AppElevation.card)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        val authUser = authSession as? AuthSessionState.Authenticated
                        val displayedName = authUser?.displayName?.takeIf { it.isNotBlank() }
                            ?: userProfile.fullName
                        val displayedEmail = authUser?.email?.takeIf { it.isNotBlank() }
                            ?: userProfile.email
                        val displayedVerified = authUser?.isEmailVerified ?: userProfile.isEmailVerified
                        val displayedPhotoUrl = authUser?.photoUrl?.takeIf { it.isNotBlank() }

                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(activeColors)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = displayedName.split(" ")
                                    .mapNotNull { it.firstOrNull()?.toString() }
                                    .take(2)
                                    .joinToString("")
                                    .ifBlank { "AP" },
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White
                            )
                            if (displayedPhotoUrl != null) {
                                AsyncImage(
                                    model = displayedPhotoUrl,
                                    contentDescription = "Profile photo of $displayedName",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = displayedName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (displayedVerified) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Verified Member",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (displayedEmail.isNotBlank()) {
                                Text(
                                    text = displayedEmail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (userProfile.location.isNotBlank()) {
                                Row(
                                    modifier = Modifier.padding(top = AppSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = userProfile.location,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (isEditing) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                            ) {
                                Text(
                                    text = "Avatar Palette",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                                ) {
                                    AVATAR_COLORS.indices.forEach { index ->
                                        val isCurrent = index == selectedAvatarIndex
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(AVATAR_COLORS[index].second))
                                                .border(
                                                    width = if (isCurrent) 3.dp else 1.dp,
                                                    color = if (isCurrent) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                    shape = CircleShape
                                                )
                                                .clickable { selectedAvatarIndex = index }
                                                .testTag("avatar_option_$index"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isCurrent) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected palette ${AVATAR_COLORS[index].first}",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Accessibility Passport Card (Phase 9)
            item {
                AccessibilityPassportCard(
                    passport = passport,
                    activePassport = activePassport,
                    showRequirementsEditor = showRequirementsEditor,
                    onToggleRequirementsEditor = { showRequirementsEditor = !showRequirementsEditor },
                    onSelectPassportProfile = onSelectPassportProfile,
                    onOpenCreateSheet = { showCreatePassportSheet = true },
                    onUpdatePassportRequirements = onUpdatePassportRequirements,
                    onSetFamilyMode = onSetFamilyMode
                )
            }

            // Community Impact Stats
            item {
                Card(
                    onClick = onOpenSavedTab,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_stats_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = AppSpacing.lg, horizontal = AppSpacing.sm),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileStatItem(
                            icon = Icons.Default.RateReview,
                            count = userProfile.reviewsCount.toString(),
                            label = "Reviews"
                        )
                        ProfileStatItem(
                            icon = Icons.Default.ThumbUp,
                            count = userProfile.helpfulVotesCount.toString(),
                            label = "Helpful"
                        )
                        ProfileStatItem(
                            icon = Icons.Default.Bookmark,
                            count = userProfile.savedPlacesCount.toString(),
                            label = "Saved"
                        )
                    }
                }
            }

            // Personal Information Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_details_form_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = AppElevation.card)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isEditing) "Edit Personal Information" else "Personal Information",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!isEditing) {
                                OutlinedButton(
                                    onClick = {
                                        isEditing = true
                                        validationError = null
                                    },
                                    modifier = Modifier
                                        .heightIn(min = AppSpacing.minTouchTarget)
                                        .testTag("edit_profile_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit")
                                }
                            }
                        }

                        HorizontalDivider()

                        if (isEditing) {
                            OutlinedTextField(
                                value = nameField,
                                onValueChange = { nameField = it },
                                label = { Text("Full Name *") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_name_input")
                            )
                            OutlinedTextField(
                                value = emailField,
                                onValueChange = { emailField = it },
                                label = { Text("Email Address *") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_email_input")
                            )
                            OutlinedTextField(
                                value = phoneField,
                                onValueChange = { phoneField = it },
                                label = { Text("Phone Number") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_phone_input")
                            )
                            OutlinedTextField(
                                value = locationField,
                                onValueChange = { locationField = it },
                                label = { Text("City / Region") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_location_input")
                            )
                            OutlinedTextField(
                                value = bioField,
                                onValueChange = { bioField = it },
                                label = { Text("About You & Accessibility Needs") },
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_bio_input")
                            )

                            Text(
                                text = "Default Scoring Perspective:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                            ) {
                                AccessibilityProfile.entries.forEach { profile ->
                                    val isSelected = profile == selectedProfileType
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedProfileType = profile },
                                        label = { Text(profile.shortName) },
                                        modifier = Modifier.testTag("pref_profile_${profile.id}")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        isEditing = false
                                        validationError = null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = AppSpacing.minTouchTarget)
                                        .testTag("cancel_edit_profile_button")
                                ) {
                                    Text("Cancel")
                                }
                                Button(
                                    onClick = {
                                        if (nameField.trim().length < 2) {
                                            validationError = "Please enter a valid full name (at least 2 characters)."
                                            return@Button
                                        }
                                        if (!Patterns.EMAIL_ADDRESS.matcher(emailField.trim()).matches()) {
                                            validationError = "Please enter a valid email address."
                                            return@Button
                                        }
                                        isSaving = true
                                        validationError = null
                                        coroutineScope.launch {
                                            delay(120L)
                                            onSaveProfile(
                                                nameField,
                                                emailField,
                                                phoneField,
                                                locationField,
                                                selectedAvatarIndex,
                                                selectedProfileType,
                                                bioField
                                            )
                                            isSaving = false
                                            isEditing = false
                                            saveSuccessMessage = "Profile saved locally on device."
                                            delay(3000L)
                                            saveSuccessMessage = null
                                        }
                                    },
                                    enabled = !isSaving,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = AppSpacing.minTouchTarget)
                                        .testTag("save_profile_button")
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Save")
                                    }
                                }
                            }
                        } else {
                            ProfileDetailField(Icons.Default.Person, "Full Name", userProfile.fullName)
                            ProfileDetailField(Icons.Default.Email, "Email Address", userProfile.email)
                            ProfileDetailField(Icons.Default.Phone, "Phone Number", userProfile.phone.ifBlank { "Not provided" })
                            ProfileDetailField(Icons.Default.LocationOn, "Location", userProfile.location.ifBlank { "Not provided" })
                            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                                Text(
                                    text = "About Me",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = userProfile.bio.ifBlank { "No bio added yet." },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Privacy & Data Settings Card (Phase 2 & 11)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_privacy_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = AppElevation.card)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Privacy & Settings",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        PrivacyToggleRow(
                            title = "Minimize Location Collection",
                            subtitle = "Use illustrative district coordinates without background GPS tracking.",
                            checked = passport.privacy.minimizeLocationCollection,
                            onCheckedChange = {
                                onUpdatePrivacy(passport.privacy.copy(minimizeLocationCollection = it))
                            },
                            testTag = "privacy_minimize_location_switch"
                        )
                        HorizontalDivider()
                        PrivacyToggleRow(
                            title = "Show Name on Community Reviews",
                            subtitle = "When off, new reviews display as Community Visitor instead of your profile name.",
                            checked = passport.privacy.shareProfileInReviews,
                            onCheckedChange = {
                                onUpdatePrivacy(passport.privacy.copy(shareProfileInReviews = it))
                            },
                            testTag = "privacy_share_name_switch"
                        )
                        HorizontalDivider()
                        PrivacyToggleRow(
                            title = "Keep Visit Checklist Notes Local",
                            subtitle = "Visit plans and personal preparation notes never leave your device.",
                            checked = passport.privacy.hidePersonalChecklistNotes,
                            onCheckedChange = {
                                onUpdatePrivacy(passport.privacy.copy(hidePersonalChecklistNotes = it))
                            },
                            testTag = "privacy_local_notes_switch"
                        )
                    }
                }
            }

            // Scoring Guide, About & Help/Support moved inside Profile (Phase 2)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_about_help_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = AppElevation.card)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        ExpandableInfoSection(
                            icon = Icons.Default.Badge,
                            title = "Scoring & Confidence Guide",
                            expanded = expandedGuide,
                            onToggle = { expandedGuide = !expandedGuide },
                            testTag = "profile_scoring_guide_toggle",
                            body = "Suitability combines your active Accessibility Passport's Essential and Preferred requirements with verified journey stage evidence and active barrier alerts. High average ratings never mask a missing essential requirement or critical lift/entry barrier."
                        )
                        HorizontalDivider()
                        ExpandableInfoSection(
                            icon = Icons.Default.Info,
                            title = "About AccessPath & Data Transparency",
                            expanded = expandedAbout,
                            onToggle = { expandedAbout = !expandedAbout },
                            testTag = "profile_about_toggle",
                            body = "AccessPath helps visitors verify step-free paths, washrooms, hearing loops, and sensory zones before traveling. Venues labeled 'Pre-seeded Sample Data' use illustrative demonstration records and an illustrative district map. Cloud AI summaries process only anonymized community feedback."
                        )
                        HorizontalDivider()
                        ExpandableInfoSection(
                            icon = Icons.AutoMirrored.Filled.HelpOutline,
                            title = "Help & Support",
                            expanded = expandedHelp,
                            onToggle = { expandedHelp = !expandedHelp },
                            testTag = "profile_help_toggle",
                            body = "Need to report outdated information or an out-of-service elevator? Open any venue and tap Report inside Current Accessibility Alerts. Saved venues, custom passports, and visit checklists work offline via local Room storage."
                        )
                    }
                }
            }

            // Appearance, Accessibility Display & Language Settings Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_appearance_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        Text(
                            text = "App Settings",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text("Appearance", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                        ) {
                            listOf("dark" to "Dark", "light" to "Light", "system" to "System").forEach { (mode, label) ->
                                FilterChip(
                                    selected = appearanceMode == mode,
                                    onClick = { onAppearanceModeChanged(mode) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("appearance_chip_$mode")
                                )
                            }
                        }

                        HorizontalDivider()

                        PrivacyToggleRow(
                            title = "High-Contrast Mode",
                            subtitle = "Increase borders and text contrast across all screens.",
                            checked = highContrast,
                            onCheckedChange = onHighContrastChanged,
                            testTag = "setting_high_contrast_switch"
                        )
                        HorizontalDivider()
                        PrivacyToggleRow(
                            title = "Reduced-Motion Mode",
                            subtitle = "Minimize transitions and animations.",
                            checked = reducedMotionEnabled,
                            onCheckedChange = onReducedMotionChanged,
                            testTag = "setting_reduced_motion_switch"
                        )
                        HorizontalDivider()
                        PrivacyToggleRow(
                            title = "Auto-Play Photo Sliders",
                            subtitle = if (reducedMotionEnabled) {
                                "Paused automatically while Reduced-Motion Mode is active."
                            } else {
                                "Automatically slide venue photographs every 3 seconds."
                            },
                            checked = autoPlayCarouselsEnabled && !reducedMotionEnabled,
                            onCheckedChange = { if (!reducedMotionEnabled) onAutoPlayCarouselsChanged(it) },
                            testTag = "setting_autoplay_carousels_switch"
                        )
                        HorizontalDivider()
                        PrivacyToggleRow(
                            title = "Voice Guidance",
                            subtitle = "Prefer spoken summaries and turn-by-turn announcements.",
                            checked = voiceGuidanceEnabled,
                            onCheckedChange = onVoiceGuidanceChanged,
                            testTag = "setting_voice_guidance_switch"
                        )
                        HorizontalDivider()
                        PrivacyToggleRow(
                            title = "Accessibility Alerts",
                            subtitle = "Show barrier alerts for elevators, ramps, and routes.",
                            checked = notificationsEnabled,
                            onCheckedChange = onNotificationsEnabledChanged,
                            testTag = "setting_notifications_switch"
                        )

                        HorizontalDivider()

                        Text("Language", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                        ) {
                            listOf("en" to "English", "hi" to "हिंदी (Hindi)").forEach { (code, label) ->
                                FilterChip(
                                    selected = languageCode == code,
                                    onClick = { onLanguageCodeChanged(code) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            // Account & Separated Logout Section (Phase 7)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_account_actions_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        Text(
                            text = "Account",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        when (authSession) {
                            is AuthSessionState.Authenticated -> {
                                Text(
                                    text = "Signed in as ${authSession.email.ifBlank { authSession.displayName }}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = { showDeleteDialog = true },
                                    enabled = !isAuthBusy,
                                    modifier = Modifier
                                        .heightIn(min = AppSpacing.minTouchTarget)
                                        .testTag("delete_account_button")
                                ) {
                                    Text(
                                        text = "Delete Account",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            AuthSessionState.Guest -> {
                                Text(
                                    text = "Browsing as Guest with local device storage. Log in to sync saved places across devices.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onOpenSignIn,
                                    enabled = !isAuthBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("profile_open_login_button")
                                ) {
                                    Text("Log in / Sign up", style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = onSignInWithGoogle,
                                    enabled = !isAuthBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("profile_google_signin_button")
                                ) {
                                    if (isAuthBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Signing in...")
                                    } else {
                                        Text("Continue with Google")
                                    }
                                }
                            }
                        }

                        if (!authMessage.isNullOrBlank()) {
                            Text(
                                text = authMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Clearly separated bottom Logout button with subtle red accent
            item {
                OutlinedButton(
                    onClick = { showLogoutDialog = true },
                    enabled = !isAuthBusy,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(top = AppSpacing.sm)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.sm))
                    Text(
                        text = if (authSession is AuthSessionState.Authenticated) "Log Out" else "Log Out / Switch Account",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Log out of AccessPath?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to log out of AccessPath?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier.testTag("logout_cancel_button")
                ) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("logout_confirm_button")
                ) {
                    Text("Log Out")
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete Account?", style = MaterialTheme.typography.titleLarge) },
            text = { Text("This permanently deletes your account and cloud-saved records. This cannot be undone.") },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            }
        )
    }

    if (showCreatePassportSheet) {
        CreatePassportProfileSheet(
            onDismiss = { showCreatePassportSheet = false },
            onCreate = { name, base, essentials, preferred ->
                onCreatePassportProfile(name, base, essentials, preferred)
                showCreatePassportSheet = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccessibilityPassportCard(
    passport: AccessibilityPassport,
    activePassport: PassportProfile,
    showRequirementsEditor: Boolean,
    onToggleRequirementsEditor: () -> Unit,
    onSelectPassportProfile: (String) -> Unit,
    onOpenCreateSheet: () -> Unit,
    onUpdatePassportRequirements: (String, Set<RequirementKey>, Set<RequirementKey>) -> Unit,
    onSetFamilyMode: (Boolean, Set<String>) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("accessibility_passport_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = AppElevation.card)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Accessibility Passport",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Active: ${activePassport.name} (${activePassport.essentialRequirements.size} essential)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedButton(
                    onClick = onOpenCreateSheet,
                    modifier = Modifier
                        .heightIn(min = AppSpacing.minTouchTarget)
                        .testTag("create_passport_profile_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Profile")
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                passport.profiles.forEach { profile ->
                    val isSelected = profile.id == activePassport.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPassportProfile(profile.id) },
                        label = { Text(profile.name) },
                        modifier = Modifier.testTag("passport_profile_chip_${profile.id}")
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(AppSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                ) {
                    Text(
                        text = "Essential Requirements (${activePassport.essentialRequirements.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (activePassport.essentialRequirements.isEmpty()) "None selected"
                        else activePassport.essentialRequirements.joinToString(", ") { it.label },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (activePassport.preferredRequirements.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(AppSpacing.xs))
                        Text(
                            text = "Preferred (${activePassport.preferredRequirements.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = activePassport.preferredRequirements.joinToString(", ") { it.label },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = AppSpacing.sm)
                ) {
                    Text(
                        text = "Family Mode (Multi-Profile)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Combine essential requirements across multiple profiles for family outings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = passport.familyModeEnabled,
                    onCheckedChange = { enabled ->
                        onSetFamilyMode(enabled, passport.companionProfileIds.ifEmpty { passport.profiles.map { it.id }.toSet() })
                    },
                    modifier = Modifier.testTag("family_mode_switch")
                )
            }

            if (passport.familyModeEnabled) {
                Text(
                    text = "Include Companion Profiles:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                ) {
                    passport.profiles.forEach { p ->
                        val isIncluded = passport.companionProfileIds.contains(p.id) || p.id == passport.activeProfileId
                        FilterChip(
                            selected = isIncluded,
                            onClick = {
                                val nextCompanions = if (passport.companionProfileIds.contains(p.id)) {
                                    passport.companionProfileIds - p.id
                                } else {
                                    passport.companionProfileIds + p.id
                                }
                                onSetFamilyMode(true, nextCompanions)
                            },
                            label = { Text(p.name) }
                        )
                    }
                }
            }

            TextButton(
                onClick = onToggleRequirementsEditor,
                modifier = Modifier
                    .heightIn(min = AppSpacing.minTouchTarget)
                    .testTag("toggle_passport_requirements_editor")
            ) {
                Text(if (showRequirementsEditor) "Done Customizing Requirements" else "Customize Essential vs Preferred")
            }

            if (showRequirementsEditor) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    RequirementKey.entries.forEach { key ->
                        val isEssential = activePassport.essentialRequirements.contains(key)
                        val isPreferred = activePassport.preferredRequirements.contains(key)

                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(AppSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                            ) {
                                Text(
                                    text = key.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = key.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                                ) {
                                    FilterChip(
                                        selected = isEssential,
                                        onClick = {
                                            val nextEssential = if (isEssential) {
                                                activePassport.essentialRequirements - key
                                            } else {
                                                activePassport.essentialRequirements + key
                                            }
                                            val nextPreferred = activePassport.preferredRequirements - key
                                            onUpdatePassportRequirements(activePassport.id, nextEssential, nextPreferred)
                                        },
                                        label = { Text("Essential") },
                                        modifier = Modifier.testTag("req_${key.id}_essential")
                                    )
                                    FilterChip(
                                        selected = isPreferred,
                                        onClick = {
                                            val nextPreferred = if (isPreferred) {
                                                activePassport.preferredRequirements - key
                                            } else {
                                                activePassport.preferredRequirements + key
                                            }
                                            val nextEssential = activePassport.essentialRequirements - key
                                            onUpdatePassportRequirements(activePassport.id, nextEssential, nextPreferred)
                                        },
                                        label = { Text("Preferred") },
                                        modifier = Modifier.testTag("req_${key.id}_preferred")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreatePassportProfileSheet(
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        baseProfile: AccessibilityProfile,
        essentialRequirements: Set<RequirementKey>,
        preferredRequirements: Set<RequirementKey>
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var profileName by remember { mutableStateOf("") }
    var baseProfile by remember { mutableStateOf(AccessibilityProfile.WHEELCHAIR) }
    var essentials by remember {
        mutableStateOf(setOf(RequirementKey.STEP_FREE_ENTRY, RequirementKey.ROLL_IN_WASHROOM))
    }
    var preferred by remember {
        mutableStateOf(setOf(RequirementKey.ACCESSIBLE_LIFT))
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("create_passport_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.lg)
                .verticalScroll(rememberScrollState())
                .padding(bottom = AppSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Text(
                text = "New Accessibility Passport Profile",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = profileName,
                onValueChange = {
                    profileName = it
                    errorMessage = null
                },
                label = { Text("Profile Name *") },
                placeholder = { Text("e.g. Electric Wheelchair + Quiet Zones") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_passport_name_input")
            )

            Text(
                text = "Primary Perspective",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                AccessibilityProfile.entries.filter { it != AccessibilityProfile.GENERAL }.forEach { profile ->
                    FilterChip(
                        selected = profile == baseProfile,
                        onClick = { baseProfile = profile },
                        label = { Text(profile.shortName) }
                    )
                }
            }

            Text(
                text = "Tap Requirements to Mark as Essential",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                RequirementKey.entries.forEach { key ->
                    val isEssential = essentials.contains(key)
                    FilterChip(
                        selected = isEssential,
                        onClick = {
                            essentials = if (isEssential) essentials - key else essentials + key
                            preferred = preferred - key
                        },
                        label = { Text(key.label) }
                    )
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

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
                        if (profileName.trim().length < 2) {
                            errorMessage = "Enter a name for this profile."
                            return@Button
                        }
                        onCreate(profileName.trim(), baseProfile, essentials, preferred)
                    },
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = AppSpacing.minTouchTarget)
                        .testTag("save_new_passport_button")
                ) {
                    Text("Create Profile")
                }
            }
        }
    }
}

@Composable
private fun PrivacyToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = AppSpacing.md),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun ExpandableInfoSection(
    icon: ImageVector,
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    body: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppSpacing.minTouchTarget)
                .clickable { onToggle() }
                .padding(vertical = AppSpacing.xs)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (expanded) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = AppSpacing.xs, bottom = AppSpacing.sm)
            )
        }
    }
}

@Composable
private fun ProfileStatItem(
    icon: ImageVector,
    count: String,
    label: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = count,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfileDetailField(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
