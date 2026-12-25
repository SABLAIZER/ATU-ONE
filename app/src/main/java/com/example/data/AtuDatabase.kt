package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CourseEntity::class,
        DownloadedPaperEntity::class,
        WalletTransactionEntity::class,
        CampusBookmarkEntity::class,
        StudentAccountEntity::class,
        TimetableClassEntity::class,
        MarketplaceItemEntity::class,
        LibraryBookEntity::class,
        UploaderLeaderboardEntity::class,
        PastQuestionCourseEntity::class,
        PastQuestionPdfEntity::class,
        CacheSyncStatusEntity::class,
        AnnouncementEntity::class,
        HostelEntity::class,
        LiveClassEntity::class,
        CampusLocationEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class AtuDatabase : RoomDatabase() {
    abstract fun atuDao(): AtuDao

    companion object {
        @Volatile
        private var INSTANCE: AtuDatabase? = null

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE library_books ADD COLUMN cachedFilePath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE library_books ADD COLUMN downloadedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cached_pq_courses (
                        id TEXT NOT NULL PRIMARY KEY,
                        code TEXT NOT NULL,
                        title TEXT NOT NULL,
                        department TEXT NOT NULL,
                        level TEXT NOT NULL,
                        cachedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cached_pq_pdfs (
                        id TEXT NOT NULL PRIMARY KEY,
                        courseId TEXT NOT NULL,
                        fileName TEXT NOT NULL,
                        semester TEXT NOT NULL,
                        year TEXT NOT NULL,
                        pages INTEGER NOT NULL,
                        sizeLabel TEXT NOT NULL,
                        questionsSerialized TEXT NOT NULL,
                        isDownloaded INTEGER NOT NULL DEFAULT 0,
                        cachedFilePath TEXT NOT NULL DEFAULT '',
                        cachedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cache_sync_status (
                        cacheKey TEXT NOT NULL PRIMARY KEY,
                        label TEXT NOT NULL,
                        itemCount INTEGER NOT NULL,
                        lastSyncedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE student_accounts ADD COLUMN program TEXT NOT NULL DEFAULT 'BTech Applied Informatics (INF)'")
                db.execSQL("ALTER TABLE student_accounts ADD COLUMN level TEXT NOT NULL DEFAULT 'Level 100'")
                db.execSQL("ALTER TABLE timetable_classes ADD COLUMN isUserCustom INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS campus_announcements (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        dateLabel TEXT NOT NULL,
                        location TEXT NOT NULL,
                        summary TEXT NOT NULL,
                        fullDetails TEXT NOT NULL,
                        isUrgent INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS campus_hostels (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        rating REAL NOT NULL DEFAULT 4.6,
                        distanceLabel TEXT NOT NULL,
                        pricePerSemesterGhs INTEGER NOT NULL,
                        badge TEXT NOT NULL,
                        amenitiesSerialized TEXT NOT NULL,
                        nearTudu INTEGER NOT NULL DEFAULT 1,
                        availableNow INTEGER NOT NULL DEFAULT 1,
                        phone TEXT NOT NULL,
                        whatsappDigits TEXT NOT NULL,
                        address TEXT NOT NULL,
                        description TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS live_classes (
                        id TEXT NOT NULL PRIMARY KEY,
                        courseCode TEXT NOT NULL,
                        courseTitle TEXT NOT NULL,
                        timeLabel TEXT NOT NULL,
                        lecturer TEXT NOT NULL,
                        level TEXT NOT NULL,
                        roomName TEXT NOT NULL,
                        statusName TEXT NOT NULL,
                        participantsCount INTEGER NOT NULL,
                        startHour INTEGER NOT NULL,
                        startMinute INTEGER NOT NULL,
                        dayOfWeek TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS campus_locations (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        shortLabel TEXT NOT NULL,
                        category TEXT NOT NULL,
                        isCibt INTEGER NOT NULL DEFAULT 0,
                        mapX REAL NOT NULL DEFAULT 0.5,
                        mapY REAL NOT NULL DEFAULT 0.5,
                        latitude REAL NOT NULL DEFAULT 5.5538,
                        longitude REAL NOT NULL DEFAULT -0.2060,
                        walkMinutesFromGate INTEGER NOT NULL DEFAULT 3,
                        distanceLabel TEXT NOT NULL,
                        openHours TEXT NOT NULL,
                        roomsAndServices TEXT NOT NULL,
                        directionsSummary TEXT NOT NULL,
                        stepsSerialized TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE campus_locations ADD COLUMN hardToFind INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE campus_locations ADD COLUMN floorLevel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE campus_locations ADD COLUMN landmarkHint TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE campus_locations ADD COLUMN photoUrl TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AtuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AtuDatabase::class.java,
                    "atu_one_db"
                )
                    .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
