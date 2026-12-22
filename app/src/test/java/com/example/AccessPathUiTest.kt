package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.example.data.AccessPathRepository
import com.example.data.UserProfileRepository
import com.example.model.AccessibilityProfile
import com.example.model.Place
import com.example.model.PlaceWithStats
import com.example.ui.AccessPathApp
import com.example.ui.AccessPathViewModel
import com.example.ui.auth.AuthEntryDestination
import com.example.ui.components.InteractiveVenuesMap
import com.example.ui.screens.PlaceDetailScreen
import com.example.ui.screens.SignInScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.AccessPathTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class AccessPathUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun createTestViewModel(): AccessPathViewModel {
        return AccessPathViewModel(
            repository = AccessPathRepository(),
            profileRepository = UserProfileRepository()
        )
    }

    @Test
    fun `four primary navigation destinations switch cleanly and no legacy footer exists`() {
        val vm = createTestViewModel()
        composeRule.setContent {
            AccessPathTheme(darkTheme = false, reducedMotionOverride = true) {
                AccessPathApp(
                    viewModel = vm,
                    initialEntryDestination = AuthEntryDestination.MAIN_APP
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_home").assertExists()
        composeRule.onNodeWithTag("nav_tab_explore").assertExists()

        composeRule.onNodeWithTag("nav_tab_explore").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("explore_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("explore_main_heading").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("user_profile_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_map").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    @Test
    fun `add venue form and rate venue flow work end to end`() {
        val vm = createTestViewModel()
        composeRule.setContent {
            AccessPathTheme(reducedMotionOverride = true) {
                AccessPathApp(
                    viewModel = vm,
                    initialEntryDestination = AuthEntryDestination.MAIN_APP
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_tab_explore").performClick()
        composeRule.waitForIdle()

        // Open Add Venue sheet
        composeRule.onNodeWithTag("fab_add_place").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_place_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("add_place_name_input").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        // Navigate to a venue and open Rate Venue sheet
        composeRule.onNodeWithTag("places_lazy_list").performScrollToNode(hasTestTag("place_card_place_1"))
        composeRule.onNodeWithTag("place_card_place_1").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("open_write_review_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("review_submission_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_star_5").performClick()
        composeRule.onNodeWithTag("submit_review_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h1000dp")
    fun `tablet width keeps bottom navigation bar instead of side rail`() {
        val vm = createTestViewModel()
        composeRule.setContent {
            AccessPathTheme(darkTheme = false, reducedMotionOverride = true) {
                AccessPathApp(
                    viewModel = vm,
                    initialEntryDestination = AuthEntryDestination.MAIN_APP
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("app_nav_rail").assertDoesNotExist()
        composeRule.onNodeWithTag("app_bottom_nav_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("app_bottom_nav_items_container").assertIsDisplayed()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w340dp-h800dp")
    fun `200 percent font scale in dark mode renders home without crashing`() {
        val vm = createTestViewModel()
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                CompositionLocalProvider(LocalDensity provides Density(density = 1.0f, fontScale = 2.0f)) {
                    AccessPathApp(
                        viewModel = vm,
                        initialEntryDestination = AuthEntryDestination.MAIN_APP
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("home_find_route_button").assertIsDisplayed()
    }

    @Test
    fun `empty search shows helpful empty state and reset button`() {
        val vm = createTestViewModel()
        composeRule.setContent {
            AccessPathTheme(reducedMotionOverride = true) {
                AccessPathApp(
                    viewModel = vm,
                    initialEntryDestination = AuthEntryDestination.MAIN_APP
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_tab_explore").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("place_search_input").performTextInput("zzznonexistentvenue999")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("empty_places_state").assertIsDisplayed()
        composeRule.onNodeWithText("Clear all filters").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("places_lazy_list").assertIsDisplayed()
    }

    @Test
    fun `place detail renders single View on Map action, Can I Visit card, and photo navigation`() {
        val vm = createTestViewModel()
        composeRule.setContent {
            AccessPathTheme(reducedMotionOverride = true) {
                AccessPathApp(
                    viewModel = vm,
                    initialEntryDestination = AuthEntryDestination.MAIN_APP
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_tab_explore").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("places_lazy_list").performScrollToNode(hasTestTag("place_card_place_1"))
        composeRule.onNodeWithTag("place_card_place_1").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("place_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_photo_gallery").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_next_photo").performClick()
        composeRule.onNodeWithTag("detail_scroll_column").performScrollToNode(hasTestTag("can_i_visit_card"))
        composeRule.onNodeWithTag("can_i_visit_card").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_view_on_map_button").assertIsDisplayed()
        composeRule.onNodeWithTag("open_write_review_button").assertIsDisplayed()

        composeRule.onNodeWithTag("detail_view_on_map_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_screen").assertIsDisplayed()
    }

    @Test
    fun `long venue name renders cleanly without truncation crash`() {
        val longPlace = Place(
            id = "long_place",
            name = "Metropolitan Civic Center for Universal Design, Adaptive Performing Arts & Community Transit",
            category = "Civic Center",
            address = "1000 Grand Accessibility Boulevard",
            neighborhood = "Civic District",
            description = "Long title resilience verification venue.",
            supportedTags = emptySet(),
            amenityDetails = listOf("Step-free entry", "Accessible washroom"),
            openingHours = "Daily 8:00 AM - 9:00 PM",
            isSampleData = false
        )
        val stats = PlaceWithStats(
            place = longPlace,
            reviews = emptyList(),
            overallScore = 4.6f,
            stepFreeScore = 4.7f,
            liftsScore = 4.5f,
            washroomsScore = 4.6f,
            seatingScore = 4.4f,
            wayfindingScore = 4.8f,
            reviewCount = 0
        )

        composeRule.setContent {
            AccessPathTheme(reducedMotionOverride = true) {
                PlaceDetailScreen(
                    placeStats = stats,
                    initialProfile = AccessibilityProfile.WHEELCHAIR,
                    isAiLoading = false,
                    onBackClicked = {},
                    onToggleBookmark = {},
                    onGenerateAiSummary = {},
                    onViewOnMap = {},
                    onSubmitReview = { _, _, _, _, _, _, _, _ -> },
                    onHelpfulReviewClicked = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("detail_header_info").assertIsDisplayed()
        composeRule.onAllNodesWithText(longPlace.name).assertCountEquals(2)
    }

    @Test
    fun `map handles invalid coordinates gracefully`() {
        val badPlace = Place(
            id = "bad_1",
            name = "Missing Coordinates Venue",
            category = "Park",
            address = "Unknown",
            neighborhood = "District",
            description = "Invalid coords test",
            supportedTags = emptySet(),
            amenityDetails = emptyList(),
            openingHours = "24h",
            mapX = Float.NaN,
            mapY = Float.NaN,
            lat = 999.0,
            lng = 999.0
        )
        val badStats = PlaceWithStats(badPlace, emptyList(), 4.0f, 4f, 4f, 4f, 4f, 4f, 0)

        composeRule.setContent {
            AccessPathTheme(reducedMotionOverride = true) {
                Box(modifier = Modifier.fillMaxSize()) {
                    InteractiveVenuesMap(
                        places = listOf(badStats),
                        userProfile = AccessibilityProfile.GENERAL,
                        onPlaceSelected = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("map_invalid_coords_banner").assertIsDisplayed()
    }

    @Test
    fun `splash screen renders logo, app name, and tagline cleanly`() {
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                SplashScreen()
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("splash_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("splash_logo_image").assertIsDisplayed()
        composeRule.onNodeWithTag("splash_app_name").assertIsDisplayed()
        composeRule.onNodeWithTag("splash_tagline").assertIsDisplayed()
    }

    @Test
    fun `splash initialization failure displays retry button`() {
        var retried = false
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                SplashScreen(
                    errorMessage = "Unable to initialize authentication.",
                    onRetry = { retried = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("splash_error_container").assertIsDisplayed()
        composeRule.onNodeWithTag("splash_retry_button").performClick()
        assertTrue(retried)
    }

    @Test
    fun `login screen renders complete auth controls and navigation links`() {
        var signUpClicked = false
        var forgotClicked = false
        var googleClicked = false
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                SignInScreen(
                    isBusy = false,
                    errorMessage = null,
                    isFirebaseAvailable = true,
                    isGoogleSignInAvailable = true,
                    onGoogleSignIn = { googleClicked = true },
                    onForgotPasswordClick = { forgotClicked = true },
                    onSignUpClick = { signUpClicked = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sign_in_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("login_logo_image").assertIsDisplayed()
        composeRule.onNodeWithTag("login_welcome_heading").assertIsDisplayed()
        composeRule.onNodeWithTag("login_subtitle").assertIsDisplayed()
        composeRule.onNodeWithTag("login_email_input").assertIsDisplayed()
        composeRule.onNodeWithTag("login_password_input").assertIsDisplayed()
        composeRule.onNodeWithTag("login_toggle_password").assertIsDisplayed()
        composeRule.onNodeWithTag("login_forgot_password_button").assertIsDisplayed()
        composeRule.onNodeWithTag("login_submit_button").assertIsDisplayed()
        composeRule.onNodeWithTag("continue_with_google_button").assertIsDisplayed()
        composeRule.onNodeWithTag("login_go_to_signup_button").assertIsDisplayed()
        composeRule.onNodeWithTag("login_privacy_policy_link").assertIsDisplayed()
        composeRule.onNodeWithTag("login_terms_link").assertIsDisplayed()

        composeRule.onNodeWithTag("login_forgot_password_button").performClick()
        assertTrue(forgotClicked)
        composeRule.onNodeWithTag("login_go_to_signup_button").performClick()
        assertTrue(signUpClicked)
        composeRule.onNodeWithTag("continue_with_google_button").performClick()
        assertTrue(googleClicked)
    }

    @Test
    fun `sign up screen renders required fields and provider disabled recovery banner`() {
        var retried = false
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                com.example.ui.screens.SignUpScreen(
                    isBusy = false,
                    errorMessage = "Email/Password sign-up is disabled for Firebase project gen-lang-client-0105447914.",
                    isGoogleSignInAvailable = true,
                    isEmailPasswordDisabled = true,
                    firebaseProjectId = "gen-lang-client-0105447914",
                    onCreateAccount = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onLogInClick = {},
                    onBack = {},
                    onRetryEmailPassword = { retried = true },
                    onDismissError = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sign_up_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("provider_disabled_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("provider_disabled_google_button").assertIsDisplayed()
        composeRule.onNodeWithTag("open_firebase_console_button").assertIsDisplayed()
        composeRule.onNodeWithTag("retry_email_password_button").performClick()
        assertTrue(retried)
    }

    @Test
    fun `forgot password screen renders email input and reset controls`() {
        var backClicked = false
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                com.example.ui.screens.ForgotPasswordScreen(
                    isBusy = false,
                    errorMessage = null,
                    onSendResetEmail = { _, _ -> },
                    onReturnToLogin = { backClicked = true },
                    onDismissError = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("forgot_password_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("forgot_email_input").assertIsDisplayed()
        composeRule.onNodeWithTag("forgot_submit_button").assertIsDisplayed()
        composeRule.onNodeWithTag("forgot_return_login_button").performClick()
        assertTrue(backClicked)
    }
}
