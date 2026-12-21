package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.AccessPathRepository
import com.example.model.ADD_VENUE_ACCESSIBILITY_FEATURES
import com.example.model.AddVenueFormPayload
import com.example.model.CarouselPhotoItem
import com.example.model.FeatureAvailability
import com.example.model.PhotoCategory
import com.example.model.PhotoModerationStatus
import com.example.model.Place
import com.example.model.VENUE_CATEGORIES
import com.example.model.VenuePhoto
import com.example.model.defaultAddVenueFeatureStates
import com.example.model.resolveCarouselPhotos
import com.example.ui.components.VenueImageCarousel
import com.example.ui.theme.AccessPathTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VenuePhotoAndCarouselTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun venueCategories_andPhotoCategories_matchFullSpecification() {
        assertEquals(15, VENUE_CATEGORIES.size)
        assertTrue(VENUE_CATEGORIES.contains("Hospital"))
        assertTrue(VENUE_CATEGORIES.contains("ATM and Bank"))
        assertTrue(VENUE_CATEGORIES.contains("Public Washroom"))
        assertTrue(VENUE_CATEGORIES.contains("Other"))

        assertEquals(12, PhotoCategory.entries.size)
        assertTrue(PhotoCategory.entries.contains(PhotoCategory.MAIN_ENTRANCE))
        assertTrue(PhotoCategory.entries.contains(PhotoCategory.WHEELCHAIR_RAMP))
        assertTrue(PhotoCategory.entries.contains(PhotoCategory.ACCESSIBILITY_BARRIER))
    }

    @Test
    fun addVenueFeatures_allDefaultToUnknown_neverAutoAvailable() {
        val defaults = defaultAddVenueFeatureStates()
        assertEquals(15, ADD_VENUE_ACCESSIBILITY_FEATURES.size)
        assertEquals(15, defaults.size)
        assertTrue(defaults.values.all { it == FeatureAvailability.UNKNOWN })

        val repo = AccessPathRepository()
        val created = repo.addNewPlaceFromForm(
            AddVenueFormPayload(
                name = "Community Clinic",
                category = "Hospital",
                address = "42 Oak Street",
                city = "San Francisco",
                state = "CA",
                pinCode = "94102",
                description = "Community test venue",
                openingHours = "9 AM - 5 PM",
                contactPhone = "",
                website = "",
                lat = 37.7749,
                lng = -122.4194,
                featureStates = defaults
            )
        )
        assertTrue(created.supportedTags.isEmpty())
        assertTrue(created.accessibilityFeatures.values.all { it == FeatureAvailability.UNKNOWN })
    }

    @Test
    fun resolveCarouselPhotos_mergesCoverFirst_deduplicates_andExcludesFlagged() {
        val samplePlace = Place(
            id = "v1",
            name = "Test Hub",
            category = "Hospital",
            address = "1 Main",
            neighborhood = "Central",
            description = "Desc",
            supportedTags = emptySet(),
            amenityDetails = emptyList(),
            openingHours = "Open",
            isSampleData = true
        )
        val remote = listOf(
            VenuePhoto(
                id = "p1",
                venueId = "v1",
                storagePath = "venues/v1/photos/p1.webp",
                downloadUrl = "https://example.com/1.webp",
                category = PhotoCategory.ELEVATOR,
                displayOrder = 2,
                isCover = false,
                moderationStatus = PhotoModerationStatus.APPROVED
            ),
            VenuePhoto(
                id = "p2",
                venueId = "v1",
                storagePath = "venues/v1/photos/p2.webp",
                downloadUrl = "https://example.com/2.webp",
                category = PhotoCategory.MAIN_ENTRANCE,
                displayOrder = 5,
                isCover = true,
                moderationStatus = PhotoModerationStatus.APPROVED
            ),
            VenuePhoto(
                id = "p_flagged",
                venueId = "v1",
                storagePath = "venues/v1/photos/f.webp",
                downloadUrl = "https://example.com/flagged.webp",
                category = PhotoCategory.OTHER,
                displayOrder = 0,
                isCover = false,
                moderationStatus = PhotoModerationStatus.FLAGGED
            ),
            VenuePhoto(
                id = "p_dup",
                venueId = "v1",
                storagePath = "venues/v1/photos/d.webp",
                downloadUrl = "https://example.com/1.webp",
                category = PhotoCategory.STAIRS,
                displayOrder = 3,
                isCover = false,
                moderationStatus = PhotoModerationStatus.APPROVED
            )
        )

        val resolved = samplePlace.resolveCarouselPhotos(remote)
        assertEquals("p2", resolved.first().id)
        assertTrue(resolved.none { it.id == "p_flagged" })
        assertEquals(1, resolved.count { it.imageUrl == "https://example.com/1.webp" })
        // Bundled fallback drawables still remain after remote items
        assertTrue(resolved.any { !it.isRemote })
    }

    @Test
    fun carousel_emptyState_showsNoPhotosPlaceholderAndAddButton() {
        var addClicked = false
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                VenueImageCarousel(
                    photos = emptyList(),
                    venueName = "New Venue",
                    onAddPhotoClick = { addClicked = true },
                    testTagPrefix = "test_car"
                )
            }
        }
        composeRule.onNodeWithTag("test_car_empty").assertIsDisplayed()
        composeRule.onNodeWithText("No photos available.").assertIsDisplayed()
        composeRule.onNodeWithTag("test_car_add_photo_btn").performClick()
        assertTrue(addClicked)
    }

    @Test
    fun carousel_singlePhoto_rendersStaticWithoutDotsOrPlayPause() {
        val single = listOf(
            CarouselPhotoItem(
                id = "one",
                drawableRes = R.drawable.img_public_library_1791713499087,
                category = PhotoCategory.MAIN_ENTRANCE
            )
        )
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = false) {
                VenueImageCarousel(
                    photos = single,
                    venueName = "Solo Library",
                    testTagPrefix = "solo_car"
                )
            }
        }
        composeRule.onNodeWithTag("solo_car_single").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_car_dots").assertDoesNotExist()
        composeRule.onNodeWithTag("solo_car_play_pause").assertDoesNotExist()
    }

    @Test
    fun carousel_multiPhoto_showsCounterDotsAndPlayPauseToggle() {
        val multi = listOf(
            CarouselPhotoItem(id = "a", drawableRes = R.drawable.img_public_library_1791713499087),
            CarouselPhotoItem(id = "b", drawableRes = R.drawable.img_transit_hub_1791713415968)
        )
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = false) {
                VenueImageCarousel(
                    photos = multi,
                    venueName = "Multi Hub",
                    showArrows = true,
                    testTagPrefix = "multi_car"
                )
            }
        }
        composeRule.onNodeWithTag("multi_car").assertIsDisplayed()
        composeRule.onNodeWithTag("multi_car_dots").assertIsDisplayed()
        composeRule.onNodeWithTag("multi_car_counter").assertIsDisplayed()
        composeRule.onNodeWithTag("multi_car_play_pause").assertIsDisplayed()
        composeRule.onNodeWithTag("multi_car_play_pause").performClick()
    }
}
