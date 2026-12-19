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
    ],
    version = 2,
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

        fun getInstance(context: Context): GoatDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GoatDatabase::class.java,
                    "goat_studio.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
