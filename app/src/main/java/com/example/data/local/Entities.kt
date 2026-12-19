package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val genre: String = "Hip-Hop / R&B",
    val bpm: Float = 120f,
    val musicalKey: String = "A",
    val scale: String = "Minor",
    val timeSignature: String = "4/4",
    val sampleRate: Int = 44100,
    val masterGain: Float = 1.0f,
    val masterPitchSemitones: Float = 0f,
    val masterTempoRatio: Float = 1.0f,
    val masterLimiterCeilingDb: Float = -0.3f,
    val masterLimiterEnabled: Boolean = true,
    val rightsDeclaration: String = "OWN_ORIGINAL",
    val beatFileName: String? = null,
    val markersCsv: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "tracks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("projectId")]
)
data class TrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val name: String,
    val trackType: String,
    val colorHex: Long,
    val orderIndex: Int = 0,
    val volume: Float = 0.9f,
    val pan: Float = 0f,
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val eqLowDb: Float = 0f,
    val eqMidDb: Float = 0f,
    val eqHighDb: Float = 0f,
    val compThresholdDb: Float = -14f,
    val compRatio: Float = 2.5f,
    val compEnabled: Boolean = false,
    val reverbMix: Float = 0f,
    val delayMs: Float = 260f,
    val delayFeedback: Float = 0.25f,
    val delayMix: Float = 0f,
    // V2.0 / Audio Engine V3 fields
    val groupName: String = "Main",
    val inputRouting: String = "Mic / File",
    val outputRouting: String = "Master",
    val graphicEqCsv: String = "0,0,0,0,0,0,0",
    val bassEnhance: Float = 0f,
    val subBassMix: Float = 0f,
    val chorusMix: Float = 0f,
    val saturationDrive: Float = 0f,
    val stereoWidth: Float = 1.0f,
    val noiseGateDb: Float = -72f,
)

@Entity(
    tableName = "clips",
    foreignKeys = [
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("trackId")]
)
data class ClipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: Long,
    val name: String,
    // Non-destructive rule: originalFilePath is NEVER overwritten or deleted on align/trim/edit.
    val originalFilePath: String,
    val activeFilePath: String,
    val startMs: Long = 0L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val sourceDurationMs: Long = 0L,
    val fadeInMs: Long = 20L,
    val fadeOutMs: Long = 40L,
    val gain: Float = 1.0f,
    val pitchSemitones: Float = 0f,
    val stretchRatio: Float = 1.0f,
    val isAlignedCopy: Boolean = false,
    val waveformCsv: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "analyses",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("projectId")]
)
data class AnalysisEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val sourceName: String,
    val sourceKind: String, // BEAT or VOCAL
    val bpm: Float,
    val bpmConfidence: Float,
    val musicalKey: String,
    val scale: String,
    val timeSignature: String,
    val durationMs: Long,
    val peakDb: Float,
    val rmsDb: Float,
    val sectionsJson: String,
    val onsetsCsv: String,
    val beatsCsv: String,
    val aiInsightText: String? = null,
    val engineVersion: String,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "model_versions")
data class ModelVersionEntity(
    @PrimaryKey val versionId: String,
    val displayName: String,
    val engineType: String, // DSP_ALIGNER, BEAT_ANALYZER, AI_PROMPT_PROFILE
    val avgAlignmentErrorMs: Float,
    val bpmAccuracyPct: Float,
    val isActive: Boolean,
    val isRollbackTarget: Boolean,
    val notes: String,
    val validatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "evaluation_logs")
data class EvaluationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // ALIGNMENT_BENCHMARK, USER_FEEDBACK, TECHNICAL_ERROR
    val modelVersion: String,
    val summary: String,
    val metricBeforeMs: Float? = null,
    val metricAfterMs: Float? = null,
    val userApproved: Boolean = false,
    val consentedForImprovement: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "export_history")
data class ExportHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val fileName: String,
    val filePath: String,
    val formatLabel: String,
    val targetLabel: String,
    val sampleRate: Int,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val createdAtMs: Long = System.currentTimeMillis(),
)
