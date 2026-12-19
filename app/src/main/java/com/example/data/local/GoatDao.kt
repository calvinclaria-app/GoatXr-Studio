package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GoatDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtMs DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    fun observeProjectById(id: Long): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: Long): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: Long)

    // Tracks
    @Query("SELECT * FROM tracks WHERE projectId = :projectId ORDER BY orderIndex ASC, id ASC")
    fun observeTracks(projectId: Long): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE projectId = :projectId ORDER BY orderIndex ASC, id ASC")
    suspend fun getTracks(projectId: Long): List<TrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrack(track: TrackEntity): Long

    @Update
    suspend fun updateTrack(track: TrackEntity)

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun deleteTrack(id: Long)

    // Clips
    @Query("""
        SELECT c.* FROM clips c
        INNER JOIN tracks t ON c.trackId = t.id
        WHERE t.projectId = :projectId
        ORDER BY c.startMs ASC, c.id ASC
    """)
    fun observeClipsForProject(projectId: Long): Flow<List<ClipEntity>>

    @Query("""
        SELECT c.* FROM clips c
        INNER JOIN tracks t ON c.trackId = t.id
        WHERE t.projectId = :projectId
        ORDER BY c.startMs ASC, c.id ASC
    """)
    suspend fun getClipsForProject(projectId: Long): List<ClipEntity>

    @Query("SELECT * FROM clips WHERE id = :id LIMIT 1")
    suspend fun getClipById(id: Long): ClipEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClip(clip: ClipEntity): Long

    @Update
    suspend fun updateClip(clip: ClipEntity)

    @Delete
    suspend fun deleteClip(clip: ClipEntity)

    @Query("DELETE FROM clips WHERE trackId IN (SELECT id FROM tracks WHERE projectId = :projectId)")
    suspend fun deleteClipsForProject(projectId: Long)

    @Query("DELETE FROM tracks WHERE projectId = :projectId")
    suspend fun deleteTracksForProject(projectId: Long)

    // Analyses
    @Query("SELECT * FROM analyses WHERE projectId = :projectId ORDER BY createdAtMs DESC")
    fun observeAnalyses(projectId: Long): Flow<List<AnalysisEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalysis(analysis: AnalysisEntity): Long

    @Query("UPDATE analyses SET aiInsightText = :text WHERE id = :id")
    suspend fun updateAnalysisInsight(id: Long, text: String)

    // Model Lab
    @Query("SELECT * FROM model_versions ORDER BY validatedAtMs DESC")
    fun observeModelVersions(): Flow<List<ModelVersionEntity>>

    @Query("SELECT * FROM model_versions WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveModelVersion(): ModelVersionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModelVersion(version: ModelVersionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModelVersions(versions: List<ModelVersionEntity>)

    @Query("UPDATE model_versions SET isActive = CASE WHEN versionId = :versionId THEN 1 ELSE 0 END WHERE engineType = :engineType")
    suspend fun activateModelVersion(versionId: String, engineType: String)

    @Query("SELECT * FROM evaluation_logs ORDER BY createdAtMs DESC LIMIT 100")
    fun observeEvaluationLogs(): Flow<List<EvaluationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvaluationLog(log: EvaluationLogEntity): Long

    @Query("DELETE FROM evaluation_logs")
    suspend fun clearEvaluationLogs()

    // Exports
    @Query("SELECT * FROM export_history ORDER BY createdAtMs DESC LIMIT 50")
    fun observeExportHistory(): Flow<List<ExportHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExportHistory(entry: ExportHistoryEntity): Long
}
