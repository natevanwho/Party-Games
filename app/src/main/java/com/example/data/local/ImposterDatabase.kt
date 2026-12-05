package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CustomPackEntity::class,
        CustomPromptItemEntity::class,
        PackExpansionItemEntity::class,
        RecentPlayerEntity::class,
        PackOverrideStateEntity::class,
        PlayedPromptEntity::class,
        PackFreshnessEntity::class,
        SyncPreferencesEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class ImposterDatabase : RoomDatabase() {
    abstract fun imposterDao(): ImposterDao

    companion object {
        @Volatile
        private var instance: ImposterDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pack_override_states` (`packId` TEXT NOT NULL, `replaceBuiltInItems` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`packId`))"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `played_prompts` (`promptKey` TEXT NOT NULL, `packId` TEXT NOT NULL, `playedAt` INTEGER NOT NULL, PRIMARY KEY(`promptKey`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_played_prompts_packId` ON `played_prompts` (`packId`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pack_freshness` (`packId` TEXT NOT NULL, `lastRefreshedAt` INTEGER NOT NULL, PRIMARY KEY(`packId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `sync_preferences` (`id` INTEGER NOT NULL, `autoTopUpEnabled` INTEGER NOT NULL, `defaultBatchSize` INTEGER NOT NULL, `lastAutoSyncAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `custom_packs` ADD COLUMN `targetGame` TEXT NOT NULL DEFAULT 'SHARED'"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `sync_preferences` ADD COLUMN `catalogSource` TEXT NOT NULL DEFAULT 'natevanwho/Party-Games'"
                )
                db.execSQL(
                    "ALTER TABLE `sync_preferences` ADD COLUMN `lastCatalogEtag` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE `sync_preferences` ADD COLUMN `lastCatalogVersion` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE `sync_preferences` ADD COLUMN `lastSyncedItemCount` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `sync_preferences` ADD COLUMN `roomRelayUrl` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE `sync_preferences` ADD COLUMN `guestPwaBaseUrl` TEXT NOT NULL DEFAULT 'https://natevanwho.github.io/Party-Games/'"
                )
            }
        }

        fun getInstance(context: Context): ImposterDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ImposterDatabase::class.java,
                    "imposter_party.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
