package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.LocalPlaylistEntity
import com.example.data.model.LocalPlaylistTrackCrossRef
import com.example.data.model.OfflineDownloadEntity

@Database(
    entities = [
        OfflineDownloadEntity::class,
        LocalPlaylistEntity::class,
        LocalPlaylistTrackCrossRef::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MvPlayerDatabase : RoomDatabase() {
    abstract fun mvPlayerDao(): MvPlayerDao

    companion object {
        @Volatile
        private var INSTANCE: MvPlayerDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `local_playlists` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `local_playlist_tracks` (
                        `playlistId` TEXT NOT NULL,
                        `trackId` TEXT NOT NULL,
                        `addedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`playlistId`, `trackId`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): MvPlayerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MvPlayerDatabase::class.java,
                    "mv_player.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
