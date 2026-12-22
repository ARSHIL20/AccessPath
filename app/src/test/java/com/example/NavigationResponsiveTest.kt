package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AccessPathRepository
import com.example.data.UserProfileRepository
import com.example.ui.AccessPathApp
import com.example.ui.AccessPathViewModel
import com.example.ui.auth.AuthEntryDestination
import com.example.ui.theme.AccessPathTheme
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h1280dp")
class NavigationResponsiveTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun createTestViewModel(): AccessPathViewModel {
        return AccessPathViewModel(
            repository = AccessPathRepository(),
            profileRepository = UserProfileRepository()
        )
    }

    private fun assertBottomNavigationGeometry(
        containerWidth: Dp,
        containerHeight: Dp
    ) {
        composeRule.onNodeWithTag("app_nav_rail").assertDoesNotExist()
        val barNode = composeRule.onNodeWithTag("app_bottom_nav_bar")
        val itemsContainerNode = composeRule.onNodeWithTag("app_bottom_nav_items_container")

        barNode.assertIsDisplayed()
        itemsContainerNode.assertIsDisplayed()

        val barBounds = barNode.getUnclippedBoundsInRoot()
        val itemsBounds = itemsContainerNode.getUnclippedBoundsInRoot()

        // Full-width bottom bar anchored at the bottom edge (never left/right/top)
        assertTrue(
            "Bottom nav bar left edge should start at 0.dp for width=$containerWidth, was ${barBounds.left}",
            barBounds.left.value <= 1f
        )
        assertTrue(
            "Bottom nav bar right edge should span full width=$containerWidth, was ${barBounds.right}",
            abs(barBounds.right.value - containerWidth.value) <= 2f
        )
        assertTrue(
            "Bottom nav bar must sit in lower half of height=$containerHeight, top=${barBounds.top}",
            barBounds.top.value > containerHeight.value * 0.65f
        )
        assertTrue(
            "Bottom nav bar bottom should align to bottom edge=$containerHeight, was ${barBounds.bottom}",
            abs(barBounds.bottom.value - containerHeight.value) <= 2f
        )

        // Centered inner item container capped at <= 680dp on wide tablets
        val itemsWidth = itemsBounds.right.value - itemsBounds.left.value
        assertTrue(
            "Bottom nav items container should be <= 682dp, was $itemsWidth",
            itemsWidth <= 682f
        )
        val leftGap = itemsBounds.left.value
        val rightGap = containerWidth.value - itemsBounds.right.value
        assertTrue(
            "Bottom nav items container should be centered (leftGap=$leftGap, rightGap=$rightGap)",
            abs(leftGap - rightGap) <= 2f
        )

        val tabTags = listOf(
            "nav_tab_home",
            "nav_tab_explore",
            "nav_tab_map",
            "nav_tab_saved",
            "nav_tab_profile"
        )
        val tabBounds = tabTags.map { tag ->
            val node = composeRule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            node.getUnclippedBoundsInRoot()
        }

        // Verify equal horizontal distribution, same row alignment, and >= 48dp touch height
        val expectedTabWidth = (tabBounds.first().right.value - tabBounds.first().left.value)
        tabBounds.forEachIndexed { index, bounds ->
            val width = bounds.right.value - bounds.left.value
            val height = bounds.bottom.value - bounds.top.value
            assertTrue("Tab $index width=$width differs from $expectedTabWidth", abs(width - expectedTabWidth) <= 2f)
            assertTrue("Tab $index height=$height must be >= 48dp", height >= 48f)
            assertTrue(
                "Tab $index top=${bounds.top} should match first tab top=${tabBounds.first().top}",
                abs(bounds.top.value - tabBounds.first().top.value) <= 2f
            )
            if (index > 0) {
                assertTrue(
                    "Tab $index left=${bounds.left} must follow previous tab left=${tabBounds[index - 1].left}",
                    bounds.left.value > tabBounds[index - 1].left.value
                )
            }
        }
    }

    @Test
    fun `bottom navigation remains anchored and centered across mobile tablet landscape and split screen widths`() {
        val scenarios = listOf(
            320.dp to 640.dp,   // Small phone
            360.dp to 800.dp,   // Standard Android phone
            375.dp to 812.dp,   // Compact portrait
            390.dp to 844.dp,   // Modern portrait
            412.dp to 915.dp,   // Large Android phone
            430.dp to 932.dp,   // Extra-large phone
            500.dp to 600.dp,   // Split-screen / unfolded compact
            600.dp to 960.dp,   // Small tablet / portrait foldable
            720.dp to 1024.dp,  // Medium tablet
            768.dp to 1024.dp,  // Classic tablet portrait
            800.dp to 1280.dp,  // 800dp tablet portrait
            820.dp to 1180.dp,  // 820dp tablet portrait
            834.dp to 1194.dp,  // 11-inch tablet portrait
            1024.dp to 768.dp,  // Tablet landscape 1024dp
            1280.dp to 800.dp,  // Large tablet landscape 1280dp
            840.dp to 412.dp    // Phone landscape
        )

        var widthState by mutableStateOf(360.dp)
        var heightState by mutableStateOf(800.dp)
        val vm = createTestViewModel()

        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                Box(modifier = Modifier.size(widthState, heightState)) {
                    AccessPathApp(
                        viewModel = vm,
                        initialEntryDestination = AuthEntryDestination.MAIN_APP
                    )
                }
            }
        }

        scenarios.forEach { (w, h) ->
            composeRule.runOnUiThread {
                widthState = w
                heightState = h
            }
            composeRule.waitForIdle()
            assertBottomNavigationGeometry(containerWidth = w, containerHeight = h)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h800dp")
    fun `tablet navigation switches all five tabs highlights active tab and hides on secondary and auth routes`() {
        val vm = createTestViewModel()
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                AccessPathApp(
                    viewModel = vm,
                    initialEntryDestination = AuthEntryDestination.MAIN_APP
                )
            }
        }
        composeRule.waitForIdle()

        // Home initially selected
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_home").assertIsSelected()
        composeRule.onNodeWithTag("nav_tab_explore").assertIsNotSelected()

        // Explore
        composeRule.onNodeWithTag("nav_tab_explore").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("explore_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_explore").assertIsSelected()
        composeRule.onNodeWithTag("app_bottom_nav_bar").assertIsDisplayed()

        // Map
        composeRule.onNodeWithTag("nav_tab_map").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_map").assertIsSelected()
        composeRule.onNodeWithTag("app_bottom_nav_bar").assertIsDisplayed()

        // Saved
        composeRule.onNodeWithTag("nav_tab_saved").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("saved_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_saved").assertIsSelected()
        composeRule.onNodeWithTag("app_bottom_nav_bar").assertIsDisplayed()

        // Profile
        composeRule.onNodeWithTag("nav_tab_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("user_profile_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_profile").assertIsSelected()
        composeRule.onNodeWithTag("app_bottom_nav_bar").assertIsDisplayed()

        // Open Explore and tap a venue -> bottom nav must hide on PlaceDetail secondary route
        composeRule.onNodeWithTag("nav_tab_explore").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("places_lazy_list").performScrollToNode(hasTestTag("place_card_place_1"))
        composeRule.onNodeWithTag("place_card_place_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_scroll_column").assertIsDisplayed()
        composeRule.onNodeWithTag("app_bottom_nav_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("app_nav_rail").assertDoesNotExist()

        // Navigate back -> bottom nav must reappear at the bottom
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_bottom_nav_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("app_nav_rail").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h1000dp")
    fun `bottom bar hides on sign in screen and stays anchored at 200 percent font scale on tablet`() {
        val vm = createTestViewModel()
        var entry by mutableStateOf(AuthEntryDestination.SIGN_IN)

        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                CompositionLocalProvider(LocalDensity provides Density(density = 1.0f, fontScale = 2.0f)) {
                    AccessPathApp(
                        viewModel = vm,
                        initialEntryDestination = entry
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Hidden on auth screen
        composeRule.onNodeWithTag("sign_in_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("app_bottom_nav_bar").assertDoesNotExist()

        // Shown at bottom when entering main app even at 200% accessibility font scale
        composeRule.runOnUiThread { entry = AuthEntryDestination.MAIN_APP }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_nav_rail").assertDoesNotExist()
        composeRule.onNodeWithTag("app_bottom_nav_bar").assertIsDisplayed()
        val bounds = composeRule.onNodeWithTag("app_bottom_nav_bar").getUnclippedBoundsInRoot()
        assertTrue("Bottom nav bar must remain at bottom at 200% font scale", bounds.top.value > 700f)
    }
}
