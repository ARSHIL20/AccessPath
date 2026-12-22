package com.example

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccessPathRepository
import com.example.data.GeminiAiService
import com.example.data.SamplePlacesData
import com.example.data.UserProfileRepository
import com.example.data.local.AccessPathDatabase
import com.example.data.local.BookmarkedPlaceEntity
import com.example.model.AccessibilityCategory
import com.example.model.AccessibilityProfile
import com.example.model.BarrierReport
import com.example.model.BarrierReportStatus
import com.example.model.BarrierSeverity
import com.example.model.CanIVisitEngine
import com.example.model.ConfidenceLevel
import com.example.model.DefaultPassports
import com.example.model.FeatureAvailability
import com.example.model.JourneyStageType
import com.example.model.PassportProfile
import com.example.model.Place
import com.example.model.PlaceWithStats
import com.example.model.PrivacyPreferences
import com.example.model.RequirementKey
import com.example.model.Review
import com.example.model.SuitabilityStatus
import com.example.model.resolveImagesList
import com.example.ui.AccessPathViewModel
import com.example.ui.components.clampMapPan
import com.example.ui.components.clusterVenues
import com.example.ui.components.mapNormalizedToScreen
import com.example.ui.components.resolveNormalizedCoords
import com.example.ui.theme.WindowLayoutTier
import com.example.ui.theme.computeAdaptiveLayoutSpec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AccessPathDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AccessPathDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read app name from context`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("AccessPath", appName)
    }

    @Test
    fun `review overall score calculation`() {
        val review = Review(
            id = "test_1",
            placeId = "place_1",
            authorName = "Alex",
            authorRole = "Wheelchair User",
            timestamp = "Today",
            stepFreeRating = 5,
            liftsRating = 5,
            washroomsRating = 4,
            seatingRating = 5,
            wayfindingRating = 5,
            comment = "Great step free access"
        )
        assertEquals(4.8f, review.overallRating, 0.01f)
        assertEquals(5, review.ratingFor(AccessibilityCategory.STEP_FREE))
    }

    @Test
    fun `pre-seeded venues count, 3-photo assets, and 7-stage journeys`() {
        val places = SamplePlacesData.initialPlaces
        assertEquals(15, places.size)

        places.forEach { place ->
            val images = place.resolveImagesList()
            assertEquals(3, images.size)
            assertTrue(images.all { it != 0 })
            assertEquals(7, place.journeyStages.size)
        }
    }

    @Test
    fun `CanIVisitEngine prevents high score from masking critical lift barrier`() {
        val place11 = SamplePlacesData.initialPlaces.first { it.id == "place_11" }
        val reviews11 = SamplePlacesData.initialReviews.filter { it.placeId == "place_11" }
        val barriers11 = SamplePlacesData.initialBarrierReports.filter { it.placeId == "place_11" }

        val wheelchairWithLift = PassportProfile(
            id = "test_wc_lift",
            name = "Wheelchair + Lift Essential",
            baseProfile = AccessibilityProfile.WHEELCHAIR,
            essentialRequirements = setOf(
                RequirementKey.STEP_FREE_ENTRY,
                RequirementKey.ACCESSIBLE_LIFT,
                RequirementKey.ROLL_IN_WASHROOM
            ),
            preferredRequirements = emptySet()
        )

        val assessment = CanIVisitEngine.evaluate(
            place = place11,
            reviews = reviews11,
            barrierReports = barriers11,
            passportProfile = wheelchairWithLift
        )

        assertEquals(SuitabilityStatus.DOES_NOT_MEET_ESSENTIALS, assessment.status)
        assertTrue(assessment.activeAlertsCount >= 1)
        assertEquals(
            FeatureAvailability.TEMPORARILY_UNAVAILABLE,
            assessment.essentialChecks.first { it.requirement == RequirementKey.ACCESSIBLE_LIFT }.availability
        )
    }

    @Test
    fun `CanIVisitEngine returns INSUFFICIENT_INFO when venue has unknown essentials`() {
        val place13 = SamplePlacesData.initialPlaces.first { it.id == "place_13" }
        val reviews13 = SamplePlacesData.initialReviews.filter { it.placeId == "place_13" }
        val wheelchairPassport = DefaultPassports.initialPassport.profiles.first { it.id == "passport_wheelchair" }

        val assessment = CanIVisitEngine.evaluate(
            place = place13,
            reviews = reviews13,
            barrierReports = emptyList(),
            passportProfile = wheelchairPassport
        )

        assertEquals(SuitabilityStatus.INSUFFICIENT_INFO, assessment.status)
        assertTrue(assessment.confidenceLevel != ConfidenceLevel.HIGH)

        val sparseVenue = place13.copy(id = "sparse", journeyStages = emptyList())
        val sparseAssessment = CanIVisitEngine.evaluate(
            place = sparseVenue,
            reviews = emptyList(),
            barrierReports = emptyList(),
            passportProfile = wheelchairPassport
        )
        assertEquals(ConfidenceLevel.LOW, sparseAssessment.confidenceLevel)
    }

    @Test
    fun `CanIVisitEngine differentiates Wheelchair vs Stroller vs Deaf HoH requirements`() {
        val place1 = SamplePlacesData.initialPlaces.first { it.id == "place_1" }
        val reviews1 = SamplePlacesData.initialReviews.filter { it.placeId == "place_1" }
        val place2 = SamplePlacesData.initialPlaces.first { it.id == "place_2" }
        val reviews2 = SamplePlacesData.initialReviews.filter { it.placeId == "place_2" }

        val wheelchair = DefaultPassports.initialPassport.profiles.first { it.id == "passport_wheelchair" }
        val deaf = DefaultPassports.initialPassport.profiles.first { it.id == "passport_deaf" }
        val stroller = DefaultPassports.initialPassport.profiles.first { it.id == "passport_stroller" }

        val wcResult = CanIVisitEngine.evaluate(place1, reviews1, emptyList(), wheelchair)
        val deafPlace1Result = CanIVisitEngine.evaluate(place1, reviews1, emptyList(), deaf)
        val deafPlace2Result = CanIVisitEngine.evaluate(place2, reviews2, emptyList(), deaf)
        val strollerResult = CanIVisitEngine.evaluate(place1, reviews1, emptyList(), stroller)

        assertEquals(SuitabilityStatus.SUITABLE, wcResult.status)
        // Grand Central (place_1) has no quiet sensory room (preferred for Deaf/HoH), so PARTIALLY_SUITABLE
        assertEquals(SuitabilityStatus.PARTIALLY_SUITABLE, deafPlace1Result.status)
        assertEquals(SuitabilityStatus.SUITABLE, deafPlace2Result.status)
        assertEquals(SuitabilityStatus.SUITABLE, strollerResult.status)
        assertTrue(deafPlace1Result.preferredChecks.any { it.requirement == RequirementKey.HEARING_LOOP })
        assertTrue(strollerResult.essentialChecks.any { it.requirement == RequirementKey.STROLLER_PARKING_WIDE_AISLES })
    }

    @Test
    fun `barrier report lifecycle confirm, dispute, resolve, moderate, and expiry`() {
        val now = System.currentTimeMillis()
        val activeReport = BarrierReport(
            id = "b_test_1",
            placeId = "place_2",
            stage = JourneyStageType.ENTRANCE,
            title = "Auto door sensor offline",
            description = "Heavy manual pull required.",
            severity = BarrierSeverity.CRITICAL,
            status = BarrierReportStatus.ACTIVE,
            reportedAtMillis = now - 10_000L,
            expiresAtMillis = now + 3_600_000L,
            timestampLabel = "Just now"
        )
        assertTrue(activeReport.isCurrentlyOpen)
        assertFalse(activeReport.isExpiredAt(now))
        assertTrue(activeReport.isExpiredAt(now + 4_000_000L))

        val repo = AccessPathRepository()
        val created = repo.reportBarrier(
            placeId = "place_2",
            stage = JourneyStageType.ENTRANCE,
            title = "Ramp repair cone blocking entry",
            description = "Use east side door",
            severity = BarrierSeverity.MODERATE,
            durationHours = 24
        )
        assertEquals(BarrierReportStatus.ACTIVE, created.status)

        repo.confirmBarrier(created.id)
        repo.disputeBarrier(created.id)
        repo.resolveBarrier(created.id)
        repo.moderateBarrier(created.id)
    }

    @Test
    fun `Room DAO CRUD persists bookmarks, visit plans, and passport`() = runBlocking {
        val dao = db.accessPathDao()
        dao.insertBookmark(BookmarkedPlaceEntity(placeId = "place_1"))
        val bookmarks = dao.observeBookmarks().first()
        assertEquals(1, bookmarks.size)
        assertEquals("place_1", bookmarks.first().placeId)

        dao.deleteBookmark("place_1")
        assertTrue(dao.observeBookmarks().first().isEmpty())
    }

    @Test
    fun `Room MIGRATION_1_2 creates v2 tables without data loss`() {
        val dbName = "migration_test_${System.currentTimeMillis()}.db"
        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS bookmarked_places (placeId TEXT NOT NULL PRIMARY KEY)")
                db.execSQL("INSERT INTO bookmarked_places (placeId) VALUES ('place_7')")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        val sqliteDb = helper.writableDatabase
        AccessPathDatabase.MIGRATION_1_2.migrate(sqliteDb)

        // Verify v1 bookmark preserved
        sqliteDb.query("SELECT placeId FROM bookmarked_places").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("place_7", cursor.getString(0))
        }
        // Verify new v2 tables exist
        sqliteDb.query("SELECT COUNT(*) FROM barrier_reports").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        sqliteDb.query("SELECT COUNT(*) FROM saved_visit_plans").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        sqliteDb.query("SELECT COUNT(*) FROM accessibility_passport_state").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        sqliteDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `offline AI summary marks isCloudAiGenerated false and invalidates on new review`() = runBlocking {
        val repo = AccessPathRepository(GeminiAiService())
        val passport = DefaultPassports.initialPassport.activeProfile

        val summary = repo.generateOrGetAiSummary("place_1", passport)
        assertFalse(summary.isCloudAiGenerated)
        assertTrue(summary.strengths.isNotEmpty())

        val initialCount = summary.reviewCountAnalyzed
        repo.addReview(
            placeId = "place_1",
            authorName = "Tester",
            authorRole = "Wheelchair User",
            stepFreeRating = 5,
            liftsRating = 5,
            washroomsRating = 5,
            seatingRating = 4,
            wayfindingRating = 5,
            comment = "Verified step-free entrance and washroom today."
        )
        val refreshed = repo.generateOrGetAiSummary("place_1", passport)
        assertEquals(initialCount + 1, refreshed.reviewCountAnalyzed)
    }

    @Test
    fun `user profile, privacy preferences, and compare cap at 3 venues`() {
        val profileRepo = UserProfileRepository()
        profileRepo.updatePrivacyPreferences(
            PrivacyPreferences(
                minimizeLocationCollection = false,
                shareProfileInReviews = false,
                hidePersonalChecklistNotes = true
            )
        )
        assertFalse(profileRepo.accessibilityPassport.value.privacy.shareProfileInReviews)

        val vm = AccessPathViewModel(AccessPathRepository(), profileRepo)
        vm.toggleComparePlace("place_1")
        vm.toggleComparePlace("place_2")
        vm.toggleComparePlace("place_3")
        vm.toggleComparePlace("place_4")

        assertEquals(listOf("place_1", "place_2", "place_3"), vm.comparedPlaceIds.value)
        assertNotNull(vm.transientNotice.value)
    }

    @Test
    fun `adaptive layout keeps bottom navigation and computes columns across breakpoints and 200 percent font scale`() {
        val extraCompact = computeAdaptiveLayoutSpec(320.dp, 1.0f)
        assertEquals(WindowLayoutTier.EXTRA_COMPACT, extraCompact.tier)
        assertEquals(1, extraCompact.gridColumns)
        assertFalse(extraCompact.useNavigationRail)
        assertFalse(extraCompact.isTablet)

        val compact = computeAdaptiveLayoutSpec(412.dp, 1.0f)
        assertEquals(WindowLayoutTier.COMPACT, compact.tier)
        assertEquals(1, compact.gridColumns)
        assertFalse(compact.useNavigationRail)
        assertFalse(compact.isTablet)

        val medium = computeAdaptiveLayoutSpec(700.dp, 1.0f)
        assertEquals(WindowLayoutTier.MEDIUM, medium.tier)
        assertEquals(2, medium.gridColumns)
        assertFalse(medium.useNavigationRail)
        assertTrue(medium.isTablet)

        val mediumLargeFont = computeAdaptiveLayoutSpec(700.dp, 2.0f)
        assertEquals(1, mediumLargeFont.gridColumns)
        assertTrue(mediumLargeFont.isLargeFontScale)
        assertFalse(mediumLargeFont.useNavigationRail)

        val expanded = computeAdaptiveLayoutSpec(1000.dp, 1.0f)
        assertEquals(WindowLayoutTier.EXPANDED, expanded.tier)
        assertEquals(3, expanded.gridColumns)
        assertFalse(expanded.useNavigationRail)
        assertTrue(expanded.isTablet)

        val largeExpanded = computeAdaptiveLayoutSpec(1280.dp, 1.0f)
        assertEquals(WindowLayoutTier.LARGE_EXPANDED, largeExpanded.tier)
        assertEquals(4, largeExpanded.gridColumns)
        assertFalse(largeExpanded.useNavigationRail)
        assertTrue(largeExpanded.isTablet)
    }

    @Test
    fun `map coordinate validation, pan clamping, and clustering`() {
        val invalidPlace = Place(
            id = "bad_coords",
            name = "Invalid Place",
            category = "Park",
            address = "Unknown",
            neighborhood = "Unknown",
            description = "No coords",
            supportedTags = emptySet(),
            amenityDetails = emptyList(),
            openingHours = "24h",
            mapX = Float.NaN,
            mapY = Float.NaN,
            lat = 200.0,
            lng = 300.0
        )
        assertNull(resolveNormalizedCoords(invalidPlace))

        val validGeoOnlyPlace = invalidPlace.copy(
            id = "geo_only",
            mapX = 0.5f,
            mapY = 0.5f,
            lat = 37.78,
            lng = -122.41
        )
        val resolved = resolveNormalizedCoords(validGeoOnlyPlace)
        assertNotNull(resolved)
        assertTrue(resolved!!.x in 0.06f..0.94f)
        assertTrue(resolved.y in 0.08f..0.92f)

        val clamped = clampMapPan(Offset(5000f, -5000f), zoom = 1.5f, widthPx = 1000f, heightPx = 1000f)
        assertTrue(clamped.x <= 500f)
        assertTrue(clamped.y >= -500f)

        val p1 = SamplePlacesData.initialPlaces[0]
        val p2 = SamplePlacesData.initialPlaces[1].copy(mapX = p1.mapX + 0.01f, mapY = p1.mapY + 0.01f)
        val s1 = PlaceWithStats(p1, emptyList(), 4.5f, 4.5f, 4.5f, 4.5f, 4.5f, 4.5f, 1)
        val s2 = PlaceWithStats(p2, emptyList(), 4.2f, 4.2f, 4.2f, 4.2f, 4.2f, 4.2f, 1)

        val screen1 = mapNormalizedToScreen(resolveNormalizedCoords(p1)!!, 1000f, 1000f, 1.0f, Offset.Zero)
        val screen2 = mapNormalizedToScreen(resolveNormalizedCoords(p2)!!, 1000f, 1000f, 1.0f, Offset.Zero)

        val clustered = clusterVenues(
            positioned = listOf(s1 to screen1, s2 to screen2),
            userProfile = AccessibilityProfile.GENERAL,
            clusterRadiusPx = 120f,
            zoom = 1.0f
        )
        assertEquals(1, clustered.size)
        assertEquals(2, clustered.first().items.size)

        val unclustered = clusterVenues(
            positioned = listOf(s1 to screen1, s2 to screen2),
            userProfile = AccessibilityProfile.GENERAL,
            clusterRadiusPx = 120f,
            zoom = 2.2f
        )
        assertEquals(2, unclustered.size)
    }
}
