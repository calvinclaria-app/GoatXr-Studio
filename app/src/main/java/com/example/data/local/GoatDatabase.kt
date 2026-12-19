package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProjectEntity::class,
        TrackEntity::class,
        ClipEntity::class,
        AnalysisEntity::class,
        ModelVersionEntity::class,
        EvaluationLogEntity::class,
        ExportHistoryEntity::class,
        MidiNoteEntity::class,
        AutomationPointEntity::class,
        CustomFxPresetEntity::class,
        LocalModelEntity::class,
        ExternalReferenceEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class GoatDatabase : RoomDatabase() {
    abstract fun goatDao(): GoatDao

    companion object {
        @Volatile
        private var INSTANCE: GoatDatabase? = null

        /**
         * Non-destructive Migration 1 -> 2 preserving all existing V1 user projects,
         * tracks, clips, analyses, model versions, evaluation logs, and exports.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN markersCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN groupName TEXT NOT NULL DEFAULT 'Main'")
                db.execSQL("ALTER TABLE tracks ADD COLUMN inputRouting TEXT NOT NULL DEFAULT 'Mic / File'")
                db.execSQL("ALTER TABLE tracks ADD COLUMN outputRouting TEXT NOT NULL DEFAULT 'Master'")
                db.execSQL("ALTER TABLE tracks ADD COLUMN graphicEqCsv TEXT NOT NULL DEFAULT '0,0,0,0,0,0,0'")
                db.execSQL("ALTER TABLE tracks ADD COLUMN bassEnhance REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE tracks ADD COLUMN subBassMix REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE tracks ADD COLUMN chorusMix REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE tracks ADD COLUMN saturationDrive REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE tracks ADD COLUMN stereoWidth REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE tracks ADD COLUMN noiseGateDb REAL NOT NULL DEFAULT -72.0")
            }
        }

        /**
         * Non-destructive Migration 2 -> 3 adding V4.2 tables while keeping all existing
         * projects, tracks, clips, analyses, models, logs, and exports intact.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `midi_notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `trackId` INTEGER NOT NULL,
                        `pitch` INTEGER NOT NULL,
                        `startMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `velocity` REAL NOT NULL,
                        `instrumentKind` TEXT NOT NULL,
                        FOREIGN KEY(`trackId`) REFERENCES `tracks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_midi_notes_trackId` ON `midi_notes` (`trackId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `automation_points` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `trackId` INTEGER NOT NULL,
                        `paramKey` TEXT NOT NULL,
                        `timeMs` INTEGER NOT NULL,
                        `value` REAL NOT NULL,
                        FOREIGN KEY(`trackId`) REFERENCES `tracks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_automation_points_trackId` ON `automation_points` (`trackId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_fx_presets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `eqLowDb` REAL NOT NULL,
                        `eqMidDb` REAL NOT NULL,
                        `eqHighDb` REAL NOT NULL,
                        `graphicEqCsv` TEXT NOT NULL,
                        `bassEnhance` REAL NOT NULL,
                        `subBassMix` REAL NOT NULL,
                        `compThresholdDb` REAL NOT NULL,
                        `compRatio` REAL NOT NULL,
                        `compEnabled` INTEGER NOT NULL,
                        `reverbMix` REAL NOT NULL,
                        `delayMs` REAL NOT NULL,
                        `delayFeedback` REAL NOT NULL,
                        `delayMix` REAL NOT NULL,
                        `chorusMix` REAL NOT NULL,
                        `saturationDrive` REAL NOT NULL,
                        `stereoWidth` REAL NOT NULL,
                        `noiseGateDb` REAL NOT NULL,
                        `limiterCeilingDb` REAL NOT NULL,
                        `limiterEnabled` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `local_models` (
                        `modelId` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `version` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `license` TEXT NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `expectedSha256` TEXT NOT NULL,
                        `verifiedSha256` TEXT NOT NULL,
                        `localPath` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `minRamMb` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`modelId`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `external_references` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `projectId` INTEGER,
                        `platform` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `url` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): GoatDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GoatDatabase::class.java,
                    "goat_studio.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
