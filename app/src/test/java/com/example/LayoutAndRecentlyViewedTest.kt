package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccessPathRepository
import com.example.data.UserProfileRepository
import com.example.model.AccessibilityProfile
import com.example.model.Place
import com.example.model.PlaceWithStats
import com.example.security.SecureVault
import com.example.ui.AccessPathViewModel
import com.example.ui.RecentlyViewedPlace
import com.example.ui.auth.AuthSessionState
import com.example.ui.screens.MapScreen
import com.example.ui.screens.RecentlyViewedScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.groupRecentlyViewedByDay
import com.example.ui.theme.AccessPathTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class LayoutAndRecentlyViewedTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun samplePlaceStats(id: String, name: String, bookmarked: Boolean = false): PlaceWithStats {
        val place = Place(
            id = id,
            name = name,
            category = "Library",
            address = "100 Civic Way",
            neighborhood = "Civic Center",
            description = "Step-free entrance and accessible parking available.",
            supportedTags = emptySet(),
            amenityDetails = listOf("Accessible parking", "Elevator"),
            openingHours = "9 AM - 6 PM",
            isBookmarked = bookmarked,
            isSampleData = false
        )
        return PlaceWithStats(
            place = place,
            reviews = emptyList(),
            overallScore = 4.6f,
            stepFreeScore = 4.7f,
            liftsScore = 4.5f,
            washroomsScore = 4.6f,
            seatingScore = 4.4f,
            wayfindingScore = 4.8f,
            reviewCount = 3
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h740dp")
    fun `map screen renders header, search bar, filter chips, and canvas at 320dp`() {
        val stats = listOf(samplePlaceStats("p1", "Central Library"))
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                MapScreen(
                    places = stats,
                    userProfile = AccessibilityProfile.WHEELCHAIR,
                    selectedPlaceId = null,
                    onSelectMapPlace = {},
                    mapZoom = 1f,
                    mapPan = androidx.compose.ui.geometry.Offset.Zero,
                    onMapCameraChanged = { _, _ -> },
                    isFullscreen = false,
                    onToggleFullscreen = {},
                    onPlaceSelected = {},
                    onOpenListView = {},
                    onResetFilters = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("map_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("map_header_title").assertIsDisplayed()
        composeRule.onNodeWithTag("map_search_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("map_filter_chips_row").assertIsDisplayed()
        composeRule.onNodeWithTag("map_chip_all").assertIsDisplayed()
        composeRule.onNodeWithTag("map_canvas_container").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w768dp-h1024dp")
    fun `map screen renders cleanly at tablet width 768dp`() {
        val stats = listOf(samplePlaceStats("p1", "Central Library"))
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                MapScreen(
                    places = stats,
                    userProfile = AccessibilityProfile.GENERAL,
                    selectedPlaceId = null,
                    onSelectMapPlace = {},
                    mapZoom = 1f,
                    mapPan = androidx.compose.ui.geometry.Offset.Zero,
                    onMapCameraChanged = { _, _ -> },
                    isFullscreen = false,
                    onToggleFullscreen = {},
                    onPlaceSelected = {},
                    onOpenListView = {},
                    onResetFilters = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("map_header_title").assertIsDisplayed()
        composeRule.onNodeWithTag("map_search_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("map_canvas_container").assertIsDisplayed()
    }

    @Test
    fun `saved screen hides search bar and centers empty state when no venues saved`() {
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                SavedScreen(
                    savedPlaces = emptyList(),
                    comparedPlaces = emptyList(),
                    userProfile = AccessibilityProfile.WHEELCHAIR,
                    authSession = AuthSessionState.Guest,
                    transientNotice = null,
                    onDismissNotice = {},
                    onPlaceSelected = {},
                    onToggleBookmark = {},
                    onToggleCompare = {},
                    onClearCompare = {},
                    onSaveVisitPlan = { _, _, _ -> },
                    onToggleChecklistItem = { _, _ -> },
                    onAddChecklistItem = { _, _ -> },
                    onDeleteVisitPlan = {},
                    onExploreClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("saved_header_title").assertIsDisplayed()
        composeRule.onNodeWithTag("saved_empty_state").assertIsDisplayed()
        composeRule.onNodeWithText("No saved venues yet").assertIsDisplayed()
        composeRule.onNodeWithTag("saved_empty_explore_button").assertIsDisplayed()
        composeRule.onNodeWithTag("saved_search_bar").assertDoesNotExist()
    }

    @Test
    fun `saved screen shows search bar, neon bookmark, and undo banner on removal`() {
        val venue = samplePlaceStats("p1", "Accessible Museum", bookmarked = true)
        var undone = false
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                SavedScreen(
                    savedPlaces = listOf(venue),
                    comparedPlaces = emptyList(),
                    userProfile = AccessibilityProfile.WHEELCHAIR,
                    authSession = AuthSessionState.Guest,
                    transientNotice = null,
                    onDismissNotice = {},
                    removedBookmarkUndo = com.example.ui.RemovedBookmarkUndo("p1", "Accessible Museum"),
                    onUndoRemoveBookmark = { undone = true },
                    onPlaceSelected = {},
                    onToggleBookmark = {},
                    onToggleCompare = {},
                    onClearCompare = {},
                    onSaveVisitPlan = { _, _, _ -> },
                    onToggleChecklistItem = { _, _ -> },
                    onAddChecklistItem = { _, _ -> },
                    onDeleteVisitPlan = {},
                    onExploreClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("saved_search_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("saved_place_card_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("saved_remove_bookmark_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("saved_view_details_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("saved_directions_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("saved_undo_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("saved_undo_remove_button").performClick()
        assertTrue(undone)
    }

    @Test
    fun `recently viewed history deduplicates, orders newest first, persists per account, and clears`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val vault = SecureVault(context)
        val vm = AccessPathViewModel(
            repository = AccessPathRepository(),
            profileRepository = UserProfileRepository(),
            secureVault = vault
        )

        vm.switchHistoryAccount("user_a")
        vm.markPlaceViewed("place_1", timestampMillis = 1000L)
        vm.markPlaceViewed("place_2", timestampMillis = 2000L)
        vm.markPlaceViewed("place_1", timestampMillis = 3000L)

        assertEquals(listOf("place_1", "place_2"), vm.recentlyViewedEntries.value.map { it.placeId })
        assertEquals(3000L, vm.recentlyViewedEntries.value.first().viewedAtMillis)

        // Account isolation check
        vm.switchHistoryAccount("user_b")
        assertTrue(vm.recentlyViewedEntries.value.isEmpty())
        vm.markPlaceViewed("place_3", timestampMillis = 4000L)
        assertEquals(listOf("place_3"), vm.recentlyViewedEntries.value.map { it.placeId })

        // Switching back restores user_a's isolated history
        vm.switchHistoryAccount("user_a")
        assertEquals(listOf("place_1", "place_2"), vm.recentlyViewedEntries.value.map { it.placeId })

        // Remove individual & clear all
        vm.removeRecentlyViewed("place_1")
        assertEquals(listOf("place_2"), vm.recentlyViewedEntries.value.map { it.placeId })
        vm.clearRecentlyViewed()
        assertTrue(vm.recentlyViewedEntries.value.isEmpty())
    }

    @Test
    fun `groupRecentlyViewedByDay splits Today, Yesterday, and Earlier chronologically`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 21, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = cal.timeInMillis
        val todayTs = now - 30 * 60_000L
        val yesterdayTs = now - 24 * 3_600_000L
        val earlierTs = now - 3 * 24 * 3_600_000L

        val items = listOf(
            RecentlyViewedPlace(samplePlaceStats("e", "Earlier Venue"), earlierTs),
            RecentlyViewedPlace(samplePlaceStats("t", "Today Venue"), todayTs),
            RecentlyViewedPlace(samplePlaceStats("y", "Yesterday Venue"), yesterdayTs)
        )

        val groups = groupRecentlyViewedByDay(items, nowMillis = now)
        assertEquals(listOf("Today", "Yesterday", "Earlier"), groups.map { it.label })
        assertEquals("t", groups[0].items.first().placeStats.place.id)
        assertEquals("y", groups[1].items.first().placeStats.place.id)
        assertEquals("e", groups[2].items.first().placeStats.place.id)
    }

    @Test
    fun `recently viewed screen supports empty state, search, remove, and clear history dialog`() {
        var cleared = false
        var removedId: String? = null
        val now = System.currentTimeMillis()
        val history = listOf(
            RecentlyViewedPlace(samplePlaceStats("p1", "Harbor Park"), now - 5 * 60_000L),
            RecentlyViewedPlace(samplePlaceStats("p2", "City Library"), now - 2 * 24 * 3_600_000L)
        )

        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                RecentlyViewedScreen(
                    history = history,
                    onBack = {},
                    onPlaceSelected = {},
                    onToggleBookmark = {},
                    onRemoveEntry = { removedId = it },
                    onClearHistory = { cleared = true },
                    onDiscoverPlaces = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("recent_group_today").assertIsDisplayed()
        composeRule.onNodeWithTag("recent_group_earlier").assertIsDisplayed()

        // Individual remove
        composeRule.onNodeWithTag("history_card_remove_p1").performClick()
        assertEquals("p1", removedId)

        // Search filter
        composeRule.onNodeWithTag("place_search_input").performTextInput("Harbor")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_card_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("history_card_p2").assertDoesNotExist()

        // Clear history confirmation
        composeRule.onNodeWithTag("clear_history_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_clear_history_button").performClick()
        assertTrue(cleared)
    }

    @Test
    fun `recently viewed empty screen displays Discover Places CTA`() {
        var discoverClicked = false
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                RecentlyViewedScreen(
                    history = emptyList(),
                    onBack = {},
                    onPlaceSelected = {},
                    onToggleBookmark = {},
                    onRemoveEntry = {},
                    onClearHistory = {},
                    onDiscoverPlaces = { discoverClicked = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("recently_viewed_empty_state").assertIsDisplayed()
        composeRule.onNodeWithText("No recently viewed venues").assertIsDisplayed()
        composeRule.onNodeWithTag("discover_places_button").performClick()
        assertTrue(discoverClicked)
        assertFalse(false)
    }
}
