package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.model.CanIVisitEngine
import com.example.model.SuitabilityStatus
import com.example.ui.auth.AuthEntryDestination
import com.example.ui.auth.AuthSessionState
import com.example.ui.auth.StartupAuthState
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.ForgotPasswordScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PhotoGalleryScreen
import com.example.ui.screens.PlaceDetailScreen
import com.example.ui.screens.RecentlyViewedScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SignInScreen
import com.example.ui.screens.SignUpScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.computeAdaptiveLayoutSpec

private const val ROUTE_PLACE_DETAIL_PATTERN = "place_detail/{placeId}"
private const val ROUTE_PHOTO_GALLERY_PATTERN = "photo_gallery/{placeId}/{initialIndex}"
private const val ROUTE_NOTIFICATIONS = "notifications"
private const val ROUTE_RECENTLY_VIEWED = "recently_viewed"

private fun placeDetailRoute(placeId: String): String = "place_detail/$placeId"
private fun photoGalleryRoute(placeId: String, initialIndex: Int): String = "photo_gallery/$placeId/$initialIndex"

private data class PrimaryNavItem(
    val tab: PrimaryTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val PRIMARY_NAV_ITEMS = listOf(
    PrimaryNavItem(PrimaryTab.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_home"),
    PrimaryNavItem(PrimaryTab.EXPLORE, R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_tab_explore"),
    PrimaryNavItem(PrimaryTab.MAP, R.string.nav_map, Icons.Filled.Map, Icons.Outlined.Map, "nav_tab_map"),
    PrimaryNavItem(PrimaryTab.SAVED, R.string.nav_saved, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder, "nav_tab_saved"),
    PrimaryNavItem(PrimaryTab.PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_tab_profile")
)

@Composable
fun AccessPathApp(
    viewModel: AccessPathViewModel = viewModel(factory = AccessPathViewModel.factory(LocalContext.current)),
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
    initialEntryDestination: AuthEntryDestination? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val authSession by viewModel.authSession.collectAsStateWithLifecycle()
    val startupAuthState by viewModel.startupAuthState.collectAsStateWithLifecycle()
    val vmEntryDestination by viewModel.entryDestination.collectAsStateWithLifecycle()
    val effectiveEntry = initialEntryDestination ?: vmEntryDestination
    val isAuthBusy by viewModel.isAuthBusy.collectAsStateWithLifecycle()
    val authMessage by viewModel.authMessage.collectAsStateWithLifecycle()
    val isEmailPasswordDisabled by viewModel.isEmailPasswordProviderDisabled.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current

    // Run startup Firebase initialization and auth check once per cold process launch
    LaunchedEffect(Unit) {
        if (effectiveEntry == AuthEntryDestination.SPLASH) {
            viewModel.resolveStartupAuth()
        }
    }

    // Smooth crossfade between Splash, Auth screens, and MAIN_APP while keeping Splash off the backstack
    Crossfade(
        targetState = effectiveEntry,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 280),
        label = "entry_destination_transition"
    ) { entry ->
        when (entry) {
            AuthEntryDestination.SPLASH -> {
                val initError = (startupAuthState as? StartupAuthState.Error)?.message
                SplashScreen(
                    errorMessage = initError,
                    onRetry = { viewModel.resolveStartupAuth() },
                    onMinimumDisplayComplete = { viewModel.markSplashMinimumDisplayComplete() },
                    modifier = modifier
                )
            }

            AuthEntryDestination.SIGN_IN -> {
                SignInScreen(
                    isBusy = isAuthBusy,
                    errorMessage = authMessage,
                    isFirebaseAvailable = viewModel.isFirebaseAuthAvailable,
                    isGoogleSignInAvailable = viewModel.isGoogleSignInAvailable,
                    isEmailPasswordDisabled = isEmailPasswordDisabled,
                    firebaseProjectId = viewModel.firebaseProjectId,
                    firebaseConfigError = viewModel.firebaseConfigError,
                    onEmailPasswordSignIn = viewModel::signInWithEmailPassword,
                    onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                    onForgotPasswordClick = { viewModel.navigateAuthEntry(AuthEntryDestination.FORGOT_PASSWORD) },
                    onSignUpClick = { viewModel.navigateAuthEntry(AuthEntryDestination.SIGN_UP) },
                    onRetryEmailPassword = viewModel::retryEmailPasswordAuth,
                    onDismissError = viewModel::clearAuthMessage,
                    modifier = modifier
                )
            }

            AuthEntryDestination.SIGN_UP -> {
                SignUpScreen(
                    isBusy = isAuthBusy,
                    errorMessage = authMessage,
                    isFirebaseAvailable = viewModel.isFirebaseAuthAvailable,
                    isGoogleSignInAvailable = viewModel.isGoogleSignInAvailable,
                    isEmailPasswordDisabled = isEmailPasswordDisabled,
                    firebaseProjectId = viewModel.firebaseProjectId,
                    firebaseConfigError = viewModel.firebaseConfigError,
                    onCreateAccount = viewModel::signUpWithEmailPassword,
                    onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                    onLogInClick = { viewModel.navigateAuthEntry(AuthEntryDestination.SIGN_IN) },
                    onBack = { viewModel.navigateAuthEntry(AuthEntryDestination.SIGN_IN) },
                    onRetryEmailPassword = viewModel::retryEmailPasswordAuth,
                    onDismissError = viewModel::clearAuthMessage,
                    modifier = modifier
                )
            }

            AuthEntryDestination.FORGOT_PASSWORD -> {
                ForgotPasswordScreen(
                    isBusy = isAuthBusy,
                    errorMessage = authMessage,
                    isEmailPasswordDisabled = isEmailPasswordDisabled,
                    firebaseProjectId = viewModel.firebaseProjectId,
                    onSendResetEmail = viewModel::sendPasswordResetEmail,
                    onReturnToLogin = { viewModel.navigateAuthEntry(AuthEntryDestination.SIGN_IN) },
                    onRetryEmailPassword = viewModel::retryEmailPasswordAuth,
                    onDismissError = viewModel::clearAuthMessage,
                    modifier = modifier
                )
            }

            AuthEntryDestination.MAIN_APP -> {
                MainAppScaffold(
                    viewModel = viewModel,
                    authSession = authSession,
                    isAuthBusy = isAuthBusy,
                    authMessage = authMessage,
                    appearanceMode = appearanceMode,
                    onAppearanceModeChanged = onAppearanceModeChanged,
                    languageCode = languageCode,
                    onLanguageCodeChanged = onLanguageCodeChanged,
                    highContrast = highContrast,
                    onHighContrastChanged = onHighContrastChanged,
                    reducedMotionEnabled = reducedMotionEnabled,
                    onReducedMotionChanged = onReducedMotionChanged,
                    notificationsEnabled = notificationsEnabled,
                    onNotificationsEnabledChanged = onNotificationsEnabledChanged,
                    voiceGuidanceEnabled = voiceGuidanceEnabled,
                    onVoiceGuidanceChanged = onVoiceGuidanceChanged,
                    autoPlayCarouselsEnabled = autoPlayCarouselsEnabled,
                    onAutoPlayCarouselsChanged = onAutoPlayCarouselsChanged,
                    modifier = modifier
                )
            }
        }
    }
}

@Composable
private fun MainAppScaffold(
    viewModel: AccessPathViewModel,
    authSession: AuthSessionState,
    isAuthBusy: Boolean,
    authMessage: String?,
    appearanceMode: String,
    onAppearanceModeChanged: (String) -> Unit,
    languageCode: String,
    onLanguageCodeChanged: (String) -> Unit,
    highContrast: Boolean,
    onHighContrastChanged: (Boolean) -> Unit,
    reducedMotionEnabled: Boolean,
    onReducedMotionChanged: (Boolean) -> Unit,
    notificationsEnabled: Boolean,
    onNotificationsEnabledChanged: (Boolean) -> Unit,
    voiceGuidanceEnabled: Boolean,
    onVoiceGuidanceChanged: (Boolean) -> Unit,
    autoPlayCarouselsEnabled: Boolean,
    onAutoPlayCarouselsChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: PrimaryTab.HOME.route
    val isMapFullscreen by viewModel.isMapFullscreen.collectAsStateWithLifecycle()

    val isSecondaryFullScreen = currentRoute.startsWith("place_detail") ||
        currentRoute.startsWith("photo_gallery") ||
        currentRoute == ROUTE_NOTIFICATIONS ||
        currentRoute == ROUTE_RECENTLY_VIEWED
    val isMapFullscreenActive = currentRoute == PrimaryTab.MAP.route && isMapFullscreen
    val showPrimaryNav = !isSecondaryFullScreen && !isMapFullscreenActive

    fun navigateToPrimaryTab(tab: PrimaryTab) {
        val liveRoute = navController.currentBackStackEntry?.destination?.route
        if (liveRoute == tab.route) return
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToPlaceDetail(placeId: String) {
        val liveEntry = navController.currentBackStackEntry
        val liveRoute = liveEntry?.destination?.route.orEmpty()
        val activePlaceId = liveEntry?.arguments?.getString("placeId")
        if (liveRoute.startsWith("place_detail") && activePlaceId == placeId) return
        viewModel.markPlaceViewed(placeId)
        navController.navigate(placeDetailRoute(placeId)) {
            launchSingleTop = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val layoutSpec = computeAdaptiveLayoutSpec(
            availableWidthDp = maxWidth,
            fontScale = density.fontScale
        )
        val isImeVisible = WindowInsets.ime.getBottom(density) > 0
        val showBottomNav = showPrimaryNav && !isImeVisible

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomNav) {
                    AccessPathBottomBar(
                        currentRoute = currentRoute,
                        isTablet = layoutSpec.isTablet,
                        onNavigate = ::navigateToPrimaryTab
                    )
                }
            }
        ) { innerPadding ->
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                AccessPathNavHost(
                    navController = navController,
                    viewModel = viewModel,
                    authSession = authSession,
                    isAuthBusy = isAuthBusy,
                    authMessage = authMessage,
                    appearanceMode = appearanceMode,
                    onAppearanceModeChanged = onAppearanceModeChanged,
                    languageCode = languageCode,
                    onLanguageCodeChanged = onLanguageCodeChanged,
                    highContrast = highContrast,
                    onHighContrastChanged = onHighContrastChanged,
                    reducedMotionEnabled = reducedMotionEnabled,
                    onReducedMotionChanged = onReducedMotionChanged,
                    notificationsEnabled = notificationsEnabled,
                    onNotificationsEnabledChanged = onNotificationsEnabledChanged,
                    voiceGuidanceEnabled = voiceGuidanceEnabled,
                    onVoiceGuidanceChanged = onVoiceGuidanceChanged,
                    autoPlayCarouselsEnabled = autoPlayCarouselsEnabled,
                    onAutoPlayCarouselsChanged = onAutoPlayCarouselsChanged,
                    onNavigatePrimary = ::navigateToPrimaryTab,
                    onOpenPlaceDetail = ::navigateToPlaceDetail,
                    onOpenPhotoGallery = { placeId, index ->
                        navController.navigate(photoGalleryRoute(placeId, index)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenNotifications = {
                        navController.navigate(ROUTE_NOTIFICATIONS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenRecentlyViewed = {
                        navController.navigate(ROUTE_RECENTLY_VIEWED) {
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AccessPathBottomBar(
    currentRoute: String,
    isTablet: Boolean,
    onNavigate: (PrimaryTab) -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val navBarInsets = WindowInsets.navigationBars.only(
        WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_bottom_nav_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(navBarInsets),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .heightIn(min = if (isTablet) 72.dp else 68.dp)
                        .padding(horizontal = if (isTablet) 12.dp else 4.dp, vertical = 4.dp)
                        .selectableGroup()
                        .testTag("app_bottom_nav_items_container"),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PRIMARY_NAV_ITEMS.forEach { item ->
                        val selected = currentRoute == item.tab.route
                        val labelText = stringResource(item.labelRes)
                        val contentTint by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(durationMillis = if (reducedMotion) 0 else 180),
                            label = "nav_tint_${item.tab.route}"
                        )
                        val pillColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                            animationSpec = tween(durationMillis = if (reducedMotion) 0 else 180),
                            label = "nav_pill_${item.tab.route}"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .selectable(
                                    selected = selected,
                                    onClick = { onNavigate(item.tab) },
                                    role = Role.Tab
                                )
                                .semantics {
                                    contentDescription = labelText
                                }
                                .testTag(item.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(52.dp)
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(pillColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = null,
                                        tint = contentTint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Text(
                                    text = labelText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = contentTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessPathNavHost(
    navController: NavHostController,
    viewModel: AccessPathViewModel,
    authSession: AuthSessionState,
    isAuthBusy: Boolean,
    authMessage: String?,
    appearanceMode: String,
    onAppearanceModeChanged: (String) -> Unit,
    languageCode: String,
    onLanguageCodeChanged: (String) -> Unit,
    highContrast: Boolean,
    onHighContrastChanged: (Boolean) -> Unit,
    reducedMotionEnabled: Boolean,
    onReducedMotionChanged: (Boolean) -> Unit,
    notificationsEnabled: Boolean,
    onNotificationsEnabledChanged: (Boolean) -> Unit,
    voiceGuidanceEnabled: Boolean,
    onVoiceGuidanceChanged: (Boolean) -> Unit,
    autoPlayCarouselsEnabled: Boolean,
    onAutoPlayCarouselsChanged: (Boolean) -> Unit,
    onNavigatePrimary: (PrimaryTab) -> Unit,
    onOpenPlaceDetail: (String) -> Unit,
    onOpenPhotoGallery: (String, Int) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenRecentlyViewed: () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current

    NavHost(
        navController = navController,
        startDestination = PrimaryTab.HOME.route,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { if (reducedMotion) EnterTransition.None else androidx.compose.animation.fadeIn() },
        exitTransition = { if (reducedMotion) ExitTransition.None else androidx.compose.animation.fadeOut() },
        popEnterTransition = { if (reducedMotion) EnterTransition.None else androidx.compose.animation.fadeIn() },
        popExitTransition = { if (reducedMotion) ExitTransition.None else androidx.compose.animation.fadeOut() }
    ) {
        composable(PrimaryTab.HOME.route) {
            val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
            val cityPlaces by viewModel.cityPlaces.collectAsStateWithLifecycle()
            val recentlyViewedPlaces by viewModel.recentlyViewedPlaces.collectAsStateWithLifecycle()
            val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
            val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
            val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
            val accessibilityProfile by viewModel.selectedProfile.collectAsStateWithLifecycle()
            val activePassportProfile by viewModel.activePassportProfile.collectAsStateWithLifecycle()
            val venuePhotosByPlaceId by viewModel.venuePhotosByPlaceId.collectAsStateWithLifecycle()

            HomeScreen(
                allCityPlaces = cityPlaces,
                recentlyViewedPlaces = recentlyViewedPlaces,
                selectedCity = selectedCity,
                onSelectCity = viewModel::selectCity,
                searchQuery = searchQuery,
                onSearchQueryChanged = viewModel::setSearchQuery,
                recentSearches = recentSearches,
                onRecordRecentSearch = viewModel::recordRecentSearch,
                onRemoveRecentSearch = viewModel::removeRecentSearch,
                onClearRecentSearches = viewModel::clearRecentSearches,
                authSession = authSession,
                userFullName = userProfile.fullName,
                userProfile = accessibilityProfile,
                activePassportName = activePassportProfile.name,
                distanceLabelFor = viewModel::distanceLabel,
                onOpenExploreTab = { onNavigatePrimary(PrimaryTab.EXPLORE) },
                onOpenMapTab = { onNavigatePrimary(PrimaryTab.MAP) },
                onOpenSavedTab = { onNavigatePrimary(PrimaryTab.SAVED) },
                onOpenProfileTab = { onNavigatePrimary(PrimaryTab.PROFILE) },
                onOpenNotifications = onOpenNotifications,
                onOpenRecentlyViewed = onOpenRecentlyViewed,
                onPlaceSelected = onOpenPlaceDetail,
                venuePhotosByPlaceId = venuePhotosByPlaceId,
                onToggleBookmark = viewModel::toggleBookmark
            )
        }

        composable(PrimaryTab.EXPLORE.route) {
            val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
            val cityPlaces by viewModel.cityPlaces.collectAsStateWithLifecycle()
            val filteredPlaces by viewModel.filteredPlaces.collectAsStateWithLifecycle()
            val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
            val selectedVenueCategory by viewModel.selectedVenueCategory.collectAsStateWithLifecycle()
            val selectedCategories by viewModel.selectedCategories.collectAsStateWithLifecycle()
            val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
            val onlySuitableFilter by viewModel.onlySuitableFilter.collectAsStateWithLifecycle()
            val exploreFirstVisibleIndex by viewModel.exploreFirstVisibleIndex.collectAsStateWithLifecycle()
            val accessibilityProfile by viewModel.selectedProfile.collectAsStateWithLifecycle()
            val activePassportProfile by viewModel.activePassportProfile.collectAsStateWithLifecycle()
            val isSubmittingPlace by viewModel.isSubmittingPlace.collectAsStateWithLifecycle()
            val askQueryResult by viewModel.askQueryResult.collectAsStateWithLifecycle()
            val isAskLoading by viewModel.isAskLoading.collectAsStateWithLifecycle()
            val venuePhotosByPlaceId by viewModel.venuePhotosByPlaceId.collectAsStateWithLifecycle()

            ExploreScreen(
                places = filteredPlaces,
                allCityPlaces = cityPlaces,
                selectedCity = selectedCity,
                onSelectCity = viewModel::selectCity,
                searchQuery = searchQuery,
                onSearchQueryChanged = viewModel::setSearchQuery,
                onRecordRecentSearch = viewModel::recordRecentSearch,
                selectedVenueCategory = selectedVenueCategory,
                onSelectVenueCategory = viewModel::setVenueCategory,
                selectedCategories = selectedCategories,
                onToggleCategory = viewModel::toggleCategory,
                onlySuitableFilter = onlySuitableFilter,
                onToggleOnlySuitable = viewModel::setOnlySuitableFilter,
                onClearFilters = viewModel::clearFilters,
                sortOption = sortOption,
                onSortOptionChanged = viewModel::setSortOption,
                userProfile = accessibilityProfile,
                activePassportName = activePassportProfile.name,
                distanceLabelFor = viewModel::distanceLabel,
                askQueryResult = askQueryResult,
                isAskLoading = isAskLoading,
                onSubmitAskQuery = viewModel::submitAskQuery,
                onClearAskResult = viewModel::clearAskResult,
                initialScrollIndex = exploreFirstVisibleIndex,
                onScrollIndexChanged = viewModel::updateExploreScrollIndex,
                onPlaceSelected = onOpenPlaceDetail,
                onToggleBookmark = viewModel::toggleBookmark,
                isSubmittingPlace = isSubmittingPlace,
                onAddPlace = { name, category, address, neighborhood, desc, tags, amenities, hours ->
                    viewModel.addPlace(
                        name = name,
                        category = category,
                        address = address,
                        neighborhood = neighborhood,
                        description = desc,
                        tags = tags,
                        amenities = amenities,
                        hours = hours,
                        onCreated = { newId -> onOpenPlaceDetail(newId) }
                    )
                },
                onAddPlaceFromForm = { payload ->
                    viewModel.addPlaceFromForm(
                        payload = payload,
                        onCreated = { newId -> onOpenPlaceDetail(newId) }
                    )
                },
                venuePhotosByPlaceId = venuePhotosByPlaceId
            )
        }

        composable(PrimaryTab.MAP.route) {
            val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
            val filteredPlaces by viewModel.filteredPlaces.collectAsStateWithLifecycle()
            val accessibilityProfile by viewModel.selectedProfile.collectAsStateWithLifecycle()
            val mapSelectedPlaceId by viewModel.mapSelectedPlaceId.collectAsStateWithLifecycle()
            val mapZoom by viewModel.mapZoom.collectAsStateWithLifecycle()
            val mapPanX by viewModel.mapPanX.collectAsStateWithLifecycle()
            val mapPanY by viewModel.mapPanY.collectAsStateWithLifecycle()
            val isMapFullscreen by viewModel.isMapFullscreen.collectAsStateWithLifecycle()
            val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
            val selectedCategories by viewModel.selectedCategories.collectAsStateWithLifecycle()
            val onlySuitableFilter by viewModel.onlySuitableFilter.collectAsStateWithLifecycle()
            val onlyParkingFilter by viewModel.onlyParkingFilter.collectAsStateWithLifecycle()
            val venuePhotosByPlaceId by viewModel.venuePhotosByPlaceId.collectAsStateWithLifecycle()

            MapScreen(
                places = filteredPlaces,
                activeCity = selectedCity,
                userProfile = accessibilityProfile,
                selectedPlaceId = mapSelectedPlaceId,
                onSelectMapPlace = viewModel::selectMapPlace,
                mapZoom = mapZoom,
                mapPan = Offset(mapPanX, mapPanY),
                onMapCameraChanged = { zoom, pan ->
                    viewModel.updateMapCamera(zoom, pan.x, pan.y)
                },
                isFullscreen = isMapFullscreen,
                onToggleFullscreen = { viewModel.setMapFullscreen(!isMapFullscreen) },
                onPlaceSelected = onOpenPlaceDetail,
                onOpenListView = {
                    viewModel.setMapFullscreen(false)
                    onNavigatePrimary(PrimaryTab.EXPLORE)
                },
                onResetFilters = {
                    viewModel.setSearchQuery("")
                    viewModel.clearFilters()
                },
                searchQuery = searchQuery,
                onSearchQueryChanged = viewModel::setSearchQuery,
                selectedCategories = selectedCategories,
                onToggleCategory = viewModel::toggleCategory,
                onlySuitableFilter = onlySuitableFilter,
                onToggleOnlySuitable = viewModel::setOnlySuitableFilter,
                onlyParkingFilter = onlyParkingFilter,
                onToggleOnlyParking = viewModel::setOnlyParkingFilter,
                distanceLabelFor = viewModel::distanceLabel,
                venuePhotosByPlaceId = venuePhotosByPlaceId,
                onToggleBookmark = viewModel::toggleBookmark
            )
        }

        composable(PrimaryTab.SAVED.route) {
            val savedPlaces by viewModel.savedPlaces.collectAsStateWithLifecycle()
            val recentlyViewedPlaces by viewModel.recentlyViewedPlaces.collectAsStateWithLifecycle()
            val comparedPlaces by viewModel.comparedPlaces.collectAsStateWithLifecycle()
            val accessibilityProfile by viewModel.selectedProfile.collectAsStateWithLifecycle()
            val transientNotice by viewModel.transientNotice.collectAsStateWithLifecycle()
            val removedBookmarkUndo by viewModel.lastRemovedBookmark.collectAsStateWithLifecycle()
            val venuePhotosByPlaceId by viewModel.venuePhotosByPlaceId.collectAsStateWithLifecycle()

            SavedScreen(
                savedPlaces = savedPlaces,
                recentlyViewedPlaces = recentlyViewedPlaces,
                comparedPlaces = comparedPlaces,
                userProfile = accessibilityProfile,
                authSession = authSession,
                distanceLabelFor = viewModel::distanceLabel,
                transientNotice = transientNotice,
                onDismissNotice = viewModel::clearTransientNotice,
                removedBookmarkUndo = removedBookmarkUndo,
                onUndoRemoveBookmark = viewModel::undoRemoveBookmark,
                onDismissRemovedBookmarkUndo = viewModel::dismissRemovedBookmarkUndo,
                onPlaceSelected = onOpenPlaceDetail,
                onToggleBookmark = viewModel::toggleBookmark,
                onToggleCompare = viewModel::toggleComparePlace,
                onClearCompare = viewModel::clearComparePlaces,
                onSaveVisitPlan = { placeId, dateLabel, notes ->
                    viewModel.saveVisitPlan(placeId, dateLabel, notes)
                },
                onToggleChecklistItem = viewModel::toggleChecklistItem,
                onAddChecklistItem = viewModel::addChecklistItem,
                onDeleteVisitPlan = viewModel::deleteVisitPlan,
                onExploreClick = { onNavigatePrimary(PrimaryTab.EXPLORE) },
                onOpenRecentlyViewed = onOpenRecentlyViewed,
                venuePhotosByPlaceId = venuePhotosByPlaceId
            )
        }

        composable(PrimaryTab.PROFILE.route) {
            val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
            val passport by viewModel.accessibilityPassport.collectAsStateWithLifecycle()

            UserProfileScreen(
                userProfile = userProfile,
                passport = passport,
                authSession = authSession,
                isAuthBusy = isAuthBusy,
                authMessage = authMessage,
                appearanceMode = appearanceMode,
                onAppearanceModeChanged = onAppearanceModeChanged,
                languageCode = languageCode,
                onLanguageCodeChanged = onLanguageCodeChanged,
                highContrast = highContrast,
                onHighContrastChanged = onHighContrastChanged,
                reducedMotionEnabled = reducedMotionEnabled,
                onReducedMotionChanged = onReducedMotionChanged,
                notificationsEnabled = notificationsEnabled,
                onNotificationsEnabledChanged = onNotificationsEnabledChanged,
                voiceGuidanceEnabled = voiceGuidanceEnabled,
                onVoiceGuidanceChanged = onVoiceGuidanceChanged,
                autoPlayCarouselsEnabled = autoPlayCarouselsEnabled,
                onAutoPlayCarouselsChanged = onAutoPlayCarouselsChanged,
                onOpenSavedTab = { onNavigatePrimary(PrimaryTab.SAVED) },
                onSelectPassportProfile = viewModel::selectPassportProfile,
                onSetFamilyMode = viewModel::setFamilyMode,
                onCreatePassportProfile = viewModel::createPassportProfile,
                onUpdatePassportRequirements = viewModel::updatePassportRequirements,
                onUpdatePrivacy = viewModel::updatePrivacyPreferences,
                onSaveProfile = { name, email, phone, loc, avatarIdx, prefProfile, bio ->
                    viewModel.updateProfile(name, email, phone, loc, avatarIdx, prefProfile, bio)
                },
                onOpenSignIn = { viewModel.navigateAuthEntry(AuthEntryDestination.SIGN_IN) },
                onSignInWithGoogle = { viewModel.signInWithGoogle(context) },
                onSignOut = { viewModel.signOut(context) },
                onDeleteAccount = { viewModel.deleteAccount(context) }
            )
        }

        composable(ROUTE_NOTIFICATIONS) {
            val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
            val cityPlaces by viewModel.cityPlaces.collectAsStateWithLifecycle()

            NotificationsScreen(
                allCityPlaces = cityPlaces,
                selectedCity = selectedCity,
                onPlaceSelected = onOpenPlaceDetail,
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_RECENTLY_VIEWED) {
            val history by viewModel.recentlyViewedHistory.collectAsStateWithLifecycle()
            val venuePhotosByPlaceId by viewModel.venuePhotosByPlaceId.collectAsStateWithLifecycle()

            RecentlyViewedScreen(
                history = history,
                distanceLabelFor = viewModel::distanceLabel,
                venuePhotosByPlaceId = venuePhotosByPlaceId,
                onBack = { navController.popBackStack() },
                onPlaceSelected = onOpenPlaceDetail,
                onToggleBookmark = viewModel::toggleBookmark,
                onRemoveEntry = viewModel::removeRecentlyViewed,
                onClearHistory = viewModel::clearRecentlyViewed,
                onDiscoverPlaces = {
                    navController.popBackStack()
                    onNavigatePrimary(PrimaryTab.EXPLORE)
                }
            )
        }

        composable(
            route = ROUTE_PHOTO_GALLERY_PATTERN,
            arguments = listOf(
                navArgument("placeId") { type = NavType.StringType },
                navArgument("initialIndex") { type = NavType.IntType }
            )
        ) { entry ->
            val allPlaces by viewModel.allPlaces.collectAsStateWithLifecycle()
            val venuePhotosByPlaceId by viewModel.venuePhotosByPlaceId.collectAsStateWithLifecycle()
            val placeId = entry.arguments?.getString("placeId").orEmpty()
            val initialIndex = entry.arguments?.getInt("initialIndex") ?: 0
            val placeStats = allPlaces.find { it.place.id == placeId }
            if (placeStats != null) {
                LaunchedEffect(placeId) {
                    viewModel.ensureVenuePhotosObserved(placeId)
                }
                PhotoGalleryScreen(
                    placeStats = placeStats,
                    initialIndex = initialIndex,
                    remotePhotos = venuePhotosByPlaceId[placeId].orEmpty(),
                    onReportPhoto = viewModel::reportVenuePhoto,
                    onClose = { navController.popBackStack() }
                )
            }
        }

        composable(
            route = ROUTE_PLACE_DETAIL_PATTERN,
            arguments = listOf(navArgument("placeId") { type = NavType.StringType })
        ) { entry ->
            val allPlaces by viewModel.allPlaces.collectAsStateWithLifecycle()
            val accessibilityProfile by viewModel.selectedProfile.collectAsStateWithLifecycle()
            val activePassportProfile by viewModel.activePassportProfile.collectAsStateWithLifecycle()
            val comparedPlaceIds by viewModel.comparedPlaceIds.collectAsStateWithLifecycle()
            val isAiLoading by viewModel.isAiLoading.collectAsStateWithLifecycle()
            val aiErrorMessage by viewModel.aiErrorMessage.collectAsStateWithLifecycle()
            val isSubmittingReview by viewModel.isSubmittingReview.collectAsStateWithLifecycle()
            val isSubmittingBarrier by viewModel.isSubmittingBarrier.collectAsStateWithLifecycle()
            val transientNotice by viewModel.transientNotice.collectAsStateWithLifecycle()
            val venuePhotosByPlaceId by viewModel.venuePhotosByPlaceId.collectAsStateWithLifecycle()
            val addPhotosDrafts by viewModel.addPhotosDrafts.collectAsStateWithLifecycle()
            val isUploadingPhotos by viewModel.isUploadingPhotos.collectAsStateWithLifecycle()
            val photoUploadMessage by viewModel.photoUploadMessage.collectAsStateWithLifecycle()

            val placeId = entry.arguments?.getString("placeId").orEmpty()
            val placeStats = allPlaces.find { it.place.id == placeId }
            if (placeStats != null) {
                LaunchedEffect(placeId) {
                    viewModel.ensureVenuePhotosObserved(placeId)
                }
                val showAlternatives = placeStats.canIVisit?.status == SuitabilityStatus.DOES_NOT_MEET_ESSENTIALS ||
                    placeStats.canIVisit?.status == SuitabilityStatus.INSUFFICIENT_INFO
                val smartAlternatives = if (showAlternatives) {
                    CanIVisitEngine.recommendSmartAlternatives(placeStats, allPlaces)
                } else {
                    emptyList()
                }

                PlaceDetailScreen(
                    placeStats = placeStats,
                    initialProfile = accessibilityProfile,
                    activePassportName = activePassportProfile.name,
                    distanceLabel = viewModel.distanceLabel(placeStats),
                    smartAlternatives = smartAlternatives,
                    isCompared = comparedPlaceIds.contains(placeId),
                    isAiLoading = isAiLoading,
                    aiErrorMessage = aiErrorMessage,
                    isSubmittingReview = isSubmittingReview,
                    isSubmittingBarrier = isSubmittingBarrier,
                    transientNotice = transientNotice,
                    onDismissNotice = viewModel::clearTransientNotice,
                    onBackClicked = {
                        viewModel.clearAiError()
                        navController.popBackStack()
                    },
                    onToggleBookmark = { viewModel.toggleBookmark(placeId) },
                    onToggleCompare = { viewModel.toggleComparePlace(placeId) },
                    onGenerateAiSummary = { viewModel.generateAiSummary(placeId, forceRefresh = true) },
                    onViewOnMap = {
                        viewModel.focusPlaceOnMap(placeId)
                        viewModel.setMapFullscreen(false)
                        navController.popBackStack()
                        onNavigatePrimary(PrimaryTab.MAP)
                    },
                    onOpenPhotoGallery = { idx -> onOpenPhotoGallery(placeId, idx) },
                    onOpenAlternativePlace = onOpenPlaceDetail,
                    onQuickStepCheck = { hasSteps -> viewModel.submitQuickStepCheck(placeId, hasSteps) },
                    onSubmitReview = { author, role, stepFree, lifts, washrooms, seating, signs, comment ->
                        viewModel.submitReview(
                            placeId = placeId,
                            authorName = author,
                            authorRole = role,
                            stepFreeRating = stepFree,
                            liftsRating = lifts,
                            washroomsRating = washrooms,
                            seatingRating = seating,
                            wayfindingRating = signs,
                            comment = comment
                        )
                    },
                    onHelpfulReviewClicked = viewModel::toggleHelpfulReview,
                    onReportBarrier = { stage, title, desc, severity, durationHours ->
                        viewModel.reportBarrier(placeId, stage, title, desc, severity, durationHours)
                    },
                    onConfirmBarrier = viewModel::confirmBarrier,
                    onResolveBarrier = viewModel::resolveBarrier,
                    onDisputeBarrier = viewModel::disputeBarrier,
                    onModerateBarrier = viewModel::moderateBarrier,
                    onSaveVisitPlan = { dateLabel, notes ->
                        viewModel.saveVisitPlan(placeId, dateLabel, notes)
                    },
                    onAddChecklistItem = { label ->
                        viewModel.addChecklistItem(placeId, label)
                    },
                    onToggleChecklistItem = { itemId ->
                        viewModel.toggleChecklistItem(placeId, itemId)
                    },
                    onDeleteVisitPlan = { viewModel.deleteVisitPlan(placeId) },
                    remotePhotos = venuePhotosByPlaceId[placeId].orEmpty(),
                    addPhotosDrafts = addPhotosDrafts,
                    isUploadingPhotos = isUploadingPhotos,
                    photoUploadMessage = photoUploadMessage,
                    onAddPhotosDraftsChange = viewModel::updateAddPhotosDrafts,
                    onUploadAddPhotos = { viewModel.uploadPendingPhotosForVenue(placeId) },
                    onRetryAddPhoto = { localId -> viewModel.retrySinglePhotoUpload(placeId, localId) },
                    onCancelAddPhoto = viewModel::cancelSinglePhotoUpload,
                    onClearAddPhotosDrafts = viewModel::clearAddPhotosDrafts
                )
            }
        }
    }
}
