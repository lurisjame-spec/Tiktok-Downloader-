package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [DownloadRecordEntity::class, DownloadTaskEntity::class, BrowsingHistoryEntity::class],
  version = 3,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun downloadHistoryDao(): DownloadHistoryDao

  abstract fun downloadTaskDao(): DownloadTaskDao

  abstract fun browsingHistoryDao(): BrowsingHistoryDao

  companion object {
    @Volatile private var instance: AppDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `download_queue` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `canonicalKey` TEXT NOT NULL,
              `sourceUrl` TEXT NOT NULL,
              `title` TEXT NOT NULL,
              `authorHandle` TEXT NOT NULL,
              `coverUrl` TEXT,
              `format` TEXT NOT NULL,
              `preferWatermarkFree` INTEGER NOT NULL,
              `status` TEXT NOT NULL,
              `downloadedBytes` INTEGER NOT NULL,
              `totalBytes` INTEGER NOT NULL,
              `speedBytesPerSec` INTEGER NOT NULL,
              `progress` REAL NOT NULL,
              `threadsUsed` INTEGER NOT NULL,
              `retryCount` INTEGER NOT NULL,
              `maxRetries` INTEGER NOT NULL,
              `errorMessage` TEXT,
              `mediaUri` TEXT,
              `fileName` TEXT,
              `tempFilePath` TEXT,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_download_queue_canonicalKey` ON `download_queue` (`canonicalKey`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_download_queue_status` ON `download_queue` (`status`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_download_queue_createdAt` ON `download_queue` (`createdAt`)"
          )
        }
      }

    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `browsing_history` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `url` TEXT NOT NULL,
              `title` TEXT NOT NULL,
              `domain` TEXT NOT NULL,
              `visitedAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_browsing_history_url` ON `browsing_history` (`url`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_browsing_history_visitedAt` ON `browsing_history` (`visitedAt`)"
          )
        }
      }

    fun getInstance(context: Context): AppDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "yodasave_vault.db",
              )
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { instance = it }
        }
    }
  }
}
