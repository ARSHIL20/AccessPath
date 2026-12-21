package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AccessPathDao {
    @Query("SELECT * FROM bookmarked_places")
    fun observeBookmarks(): Flow<List<BookmarkedPlaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkedPlaceEntity)

    @Query("DELETE FROM bookmarked_places WHERE placeId = :placeId")
    suspend fun deleteBookmark(placeId: String)

    @Query("SELECT * FROM user_places ORDER BY createdAtMillis DESC")
    fun observeUserPlaces(): Flow<List<UserPlaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserPlace(place: UserPlaceEntity)

    @Query("SELECT * FROM user_reviews ORDER BY createdAtMillis DESC")
    fun observeUserReviews(): Flow<List<UserReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserReview(review: UserReviewEntity)

    @Query("SELECT * FROM helpful_review_marks")
    fun observeHelpfulMarks(): Flow<List<HelpfulReviewMarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHelpfulMark(mark: HelpfulReviewMarkEntity)

    @Query("SELECT * FROM barrier_reports ORDER BY reportedAtMillis DESC")
    fun observeBarrierReports(): Flow<List<BarrierReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBarrierReport(report: BarrierReportEntity)

    @Query("SELECT COUNT(*) FROM barrier_reports")
    suspend fun getBarrierReportCount(): Int

    @Query("SELECT * FROM saved_visit_plans ORDER BY updatedAtMillis DESC")
    fun observeSavedVisitPlans(): Flow<List<SavedVisitPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVisitPlan(plan: SavedVisitPlanEntity)

    @Query("DELETE FROM saved_visit_plans WHERE placeId = :placeId")
    suspend fun deleteVisitPlan(placeId: String)

    @Query("SELECT * FROM user_profile_state WHERE id = 'primary_user' LIMIT 1")
    fun observeUserProfile(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM accessibility_passport_state WHERE id = 'primary_passport' LIMIT 1")
    fun observeAccessibilityPassport(): Flow<AccessibilityPassportEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccessibilityPassport(passport: AccessibilityPassportEntity)

    @Query("SELECT * FROM cached_ai_summaries")
    fun observeAiSummaries(): Flow<List<CachedAiSummaryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAiSummary(summary: CachedAiSummaryEntity)

    @Query("DELETE FROM cached_ai_summaries WHERE placeId = :placeId")
    suspend fun deleteAiSummary(placeId: String)

    @Query("DELETE FROM cached_ai_summaries")
    suspend fun clearAllAiSummaries()

    @Query("DELETE FROM bookmarked_places")
    suspend fun clearAllBookmarks()

    @Query("DELETE FROM saved_visit_plans")
    suspend fun clearAllVisitPlans()

    @Query("DELETE FROM user_profile_state")
    suspend fun clearAllUserProfiles()

    @Query("DELETE FROM accessibility_passport_state")
    suspend fun clearAllPassports()

    @Query("DELETE FROM helpful_review_marks")
    suspend fun clearAllHelpfulMarks()

    @androidx.room.Transaction
    suspend fun clearAccountScopedData() {
        clearAllBookmarks()
        clearAllVisitPlans()
        clearAllUserProfiles()
        clearAllPassports()
        clearAllHelpfulMarks()
        clearAllAiSummaries()
    }
}
