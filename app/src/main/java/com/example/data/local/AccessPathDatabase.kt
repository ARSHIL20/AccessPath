package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BookmarkedPlaceEntity::class,
        UserPlaceEntity::class,
        UserReviewEntity::class,
        HelpfulReviewMarkEntity::class,
        BarrierReportEntity::class,
        SavedVisitPlanEntity::class,
        UserProfileEntity::class,
        AccessibilityPassportEntity::class,
        CachedAiSummaryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AccessPathDatabase : RoomDatabase() {
    abstract fun accessPathDao(): AccessPathDao

    companion object {
        @Volatile
        private var INSTANCE: AccessPathDatabase? = null

        /**
         * Schema migration from initial v1 local tables (bookmarks, user places, reviews, profile)
         * to v2 adding barrier_reports, saved_visit_plans, accessibility_passport_state,
         * helpful_review_marks, and cached_ai_summaries.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS helpful_review_marks (
                        reviewId TEXT NOT NULL PRIMARY KEY,
                        delta INTEGER NOT NULL,
                        markedByMe INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS barrier_reports (
                        id TEXT NOT NULL PRIMARY KEY,
                        placeId TEXT NOT NULL,
                        stageId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        severityName TEXT NOT NULL,
                        statusName TEXT NOT NULL,
                        reportedAtMillis INTEGER NOT NULL,
                        expiresAtMillis INTEGER NOT NULL,
                        timestampLabel TEXT NOT NULL,
                        confirmationsCount INTEGER NOT NULL,
                        disputesCount INTEGER NOT NULL,
                        isSampleData INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_visit_plans (
                        placeId TEXT NOT NULL PRIMARY KEY,
                        plannedDateLabel TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        checklistJson TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS accessibility_passport_state (
                        id TEXT NOT NULL PRIMARY KEY,
                        activeProfileId TEXT NOT NULL,
                        profilesJson TEXT NOT NULL,
                        minimizeLocationCollection INTEGER NOT NULL,
                        shareProfileInReviews INTEGER NOT NULL,
                        hidePersonalChecklistNotes INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cached_ai_summaries (
                        placeId TEXT NOT NULL PRIMARY KEY,
                        headline TEXT NOT NULL,
                        overallVerdict TEXT NOT NULL,
                        strengthsJson TEXT NOT NULL,
                        cautionsJson TEXT NOT NULL,
                        practicalTip TEXT NOT NULL,
                        generatedDate TEXT NOT NULL,
                        reviewCountAnalyzed INTEGER NOT NULL,
                        confidenceBadge TEXT NOT NULL,
                        isCloudAiGenerated INTEGER NOT NULL,
                        profileContextId TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val SECURE_DELETE_CALLBACK = object : RoomDatabase.Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                runCatching {
                    db.query("PRAGMA secure_delete = ON").close()
                }
            }
        }

        fun getInstance(context: Context): AccessPathDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AccessPathDatabase::class.java,
                    "accesspath_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(SECURE_DELETE_CALLBACK)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
