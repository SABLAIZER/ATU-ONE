package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
        UploaderLeaderboardEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AtuDatabase : RoomDatabase() {
    abstract fun atuDao(): AtuDao

    companion object {
        @Volatile
        private var INSTANCE: AtuDatabase? = null

        fun getInstance(context: Context): AtuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AtuDatabase::class.java,
                    "atu_one_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
