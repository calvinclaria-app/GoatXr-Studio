package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.local.ClipEntity
import com.example.data.local.GoatDao
import com.example.data.local.ProjectEntity
import com.example.data.local.TrackEntity
import com.example.domain.TrackType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupExportResult(
    val zipFile: File,
    val fileSizeBytes: Long,
    val includedAudioCount: Int,
    val missingAudioCount: Int,
    val trackCount: Int,
    val clipCount: Int,
)

data class BackupImportResult(
    val projectId: Long,
    val projectName: String,
    val restoredTracks: Int,
    val restoredClips: Int,
    val missingReferences: List<String>,
    val warnings: List<String>,
)

/**
 * Portable Full Project ZIP Backup & Restore Manager.
 * Archive structure:
 *   GOAT_PROJECT_BACKUP/
 *     project.json
 *     audio/
 *     vocals/
 *     beats/
 *     stems/
 *     effects/track_fx.json
 *     assets/
 *     metadata/backup_info.json
 *
 * Security guarantee: API keys, tokens, passwords, and SharedPreferences secrets
 * are NEVER read or written into backup archives. Zip Slip path traversal is blocked.
 */
class ProjectBackupManager(
    private val context: Context,
    private val dao: GoatDao,
) {
    private val backupsDir: File
        get() = File(context.filesDir, "backups").apply { mkdirs() }

    private val restoredMediaRoot: File
        get() = File(context.filesDir, "projects_media").apply { mkdirs() }

    suspend fun exportProjectZip(projectId: Long): BackupExportResult = withContext(Dispatchers.IO) {
        val project = dao.getProjectById(projectId)
            ?: throw IllegalStateException("Project not found (id=$projectId)")
        val tracks = dao.getTracks(projectId)
        val clips = dao.getClipsForProject(projectId)
        val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "GOAT_Project" }
        val outZip = File(backupsDir, "${safeName}_GOAT_PROJECT_BACKUP.zip")
        exportProjectZipToFile(project, tracks, clips, outZip)
    }

    suspend fun exportProjectZipToFile(
        project: ProjectEntity,
        tracks: List<TrackEntity>,
        clips: List<ClipEntity>,
        outZip: File,
    ): BackupExportResult = withContext(Dispatchers.IO) {
        outZip.parentFile?.mkdirs()
        val root = "GOAT_PROJECT_BACKUP/"
        val trackById = tracks.associateBy { it.id }

        val copiedPaths = mutableMapOf<String, String>() // absPath -> zipRelPath
        var includedAudio = 0
        var missingAudio = 0

        ZipOutputStream(BufferedOutputStream(FileOutputStream(outZip))).use { zos ->
            // Always create standard folder structure entries
            val folders = listOf("audio/", "vocals/", "beats/", "stems/", "effects/", "assets/", "metadata/")
            for (folder in folders) {
                zos.putNextEntry(ZipEntry(root + folder))
                zos.closeEntry()
            }

            fun archiveAudioFile(absPath: String, trackType: String, fileHint: String): String? {
                if (absPath.isBlank()) return null
                copiedPaths[absPath]?.let { return it }
                val src = File(absPath)
                if (!src.exists() || !src.isFile) {
                    missingAudio++
                    return null
                }
                val subfolder = when (trackType) {
                    TrackType.BEAT.name -> "beats"
                    TrackType.VOCAL_LEAD.name,
                    TrackType.VOCAL_DOUBLE.name,
                    TrackType.HARMONY.name,
                    TrackType.ADLIB.name,
                    TrackType.AI_VOCAL.name,
                    TrackType.RECORDED_VOCAL.name -> "vocals"
                    TrackType.BASS.name,
                    TrackType.SYNTH.name,
                    TrackType.DRUMS.name -> "stems"
                    else -> "audio"
                }
                val ext = src.extension.ifBlank { "wav" }
                val cleanHint = fileHint.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36).ifBlank { "clip" }
                val uniqueName = "${cleanHint}_${copiedPaths.size + 1}.$ext"
                val relPath = "$subfolder/$uniqueName"
                zos.putNextEntry(ZipEntry(root + relPath))
                FileInputStream(src).use { fis -> fis.copyTo(zos, 8192) }
                zos.closeEntry()
                copiedPaths[absPath] = relPath
                includedAudio++
                return relPath
            }

            val tracksJson = JSONArray()
            val fxSummaryJson = JSONArray()
            for (t in tracks) {
                tracksJson.put(
                    JSONObject().apply {
                        put("oldId", t.id)
                        put("name", t.name)
                        put("trackType", t.trackType)
                        put("colorHex", t.colorHex)
                        put("orderIndex", t.orderIndex)
                        put("volume", t.volume.toDouble())
                        put("pan", t.pan.toDouble())
                        put("isMuted", t.isMuted)
                        put("isSolo", t.isSolo)
                        put("eqLowDb", t.eqLowDb.toDouble())
                        put("eqMidDb", t.eqMidDb.toDouble())
                        put("eqHighDb", t.eqHighDb.toDouble())
                        put("compThresholdDb", t.compThresholdDb.toDouble())
                        put("compRatio", t.compRatio.toDouble())
                        put("compEnabled", t.compEnabled)
                        put("reverbMix", t.reverbMix.toDouble())
                        put("delayMs", t.delayMs.toDouble())
                        put("delayFeedback", t.delayFeedback.toDouble())
                        put("delayMix", t.delayMix.toDouble())
                        put("groupName", t.groupName)
                        put("inputRouting", t.inputRouting)
                        put("outputRouting", t.outputRouting)
                        put("graphicEqCsv", t.graphicEqCsv)
                        put("bassEnhance", t.bassEnhance.toDouble())
                        put("subBassMix", t.subBassMix.toDouble())
                        put("chorusMix", t.chorusMix.toDouble())
                        put("saturationDrive", t.saturationDrive.toDouble())
                        put("stereoWidth", t.stereoWidth.toDouble())
                        put("noiseGateDb", t.noiseGateDb.toDouble())
                    }
                )
                fxSummaryJson.put(
                    JSONObject().apply {
                        put("trackName", t.name)
                        put("graphicEqCsv", t.graphicEqCsv)
                        put("bassEnhance", t.bassEnhance.toDouble())
                        put("subBassMix", t.subBassMix.toDouble())
                        put("chorusMix", t.chorusMix.toDouble())
                        put("saturationDrive", t.saturationDrive.toDouble())
                        put("stereoWidth", t.stereoWidth.toDouble())
                        put("noiseGateDb", t.noiseGateDb.toDouble())
                        put("reverbMix", t.reverbMix.toDouble())
                        put("delayMix", t.delayMix.toDouble())
                        put("compEnabled", t.compEnabled)
                    }
                )
            }

            val clipsJson = JSONArray()
            for (c in clips) {
                val tType = trackById[c.trackId]?.trackType ?: TrackType.IMPORTED_AUDIO.name
                val origRel = archiveAudioFile(c.originalFilePath, tType, "${c.name}_orig")
                val activeRel = if (c.activeFilePath == c.originalFilePath) {
                    origRel
                } else {
                    archiveAudioFile(c.activeFilePath, tType, "${c.name}_active")
                }
                clipsJson.put(
                    JSONObject().apply {
                        put("oldTrackId", c.trackId)
                        put("name", c.name)
                        put("originalRelPath", origRel ?: "")
                        put("activeRelPath", activeRel ?: "")
                        put("startMs", c.startMs)
                        put("trimStartMs", c.trimStartMs)
                        put("trimEndMs", c.trimEndMs)
                        put("sourceDurationMs", c.sourceDurationMs)
                        put("fadeInMs", c.fadeInMs)
                        put("fadeOutMs", c.fadeOutMs)
                        put("gain", c.gain.toDouble())
                        put("pitchSemitones", c.pitchSemitones.toDouble())
                        put("stretchRatio", c.stretchRatio.toDouble())
                        put("isAlignedCopy", c.isAlignedCopy)
                        put("waveformCsv", c.waveformCsv)
                    }
                )
            }

            val projectJson = JSONObject().apply {
                put("schemaVersion", 2)
                put("engineVersion", "GOAT Audio Engine V3")
                put("appVersion", "2.0")
                put("secretsIncluded", false)
                put("project", JSONObject().apply {
                    put("name", project.name)
                    put("genre", project.genre)
                    put("bpm", project.bpm.toDouble())
                    put("musicalKey", project.musicalKey)
                    put("scale", project.scale)
                    put("timeSignature", project.timeSignature)
                    put("sampleRate", project.sampleRate)
                    put("masterGain", project.masterGain.toDouble())
                    put("masterPitchSemitones", project.masterPitchSemitones.toDouble())
                    put("masterTempoRatio", project.masterTempoRatio.toDouble())
                    put("masterLimiterCeilingDb", project.masterLimiterCeilingDb.toDouble())
                    put("masterLimiterEnabled", project.masterLimiterEnabled)
                    put("rightsDeclaration", project.rightsDeclaration)
                    put("beatFileName", project.beatFileName ?: "")
                    put("markersCsv", project.markersCsv)
                })
                put("tracks", tracksJson)
                put("clips", clipsJson)
            }

            val backupInfoJson = JSONObject().apply {
                put("createdAtMs", System.currentTimeMillis())
                put("format", "GOAT_PROJECT_BACKUP")
                put("version", "2.0")
                put("includedAudioFiles", includedAudio)
                put("missingAudioFiles", missingAudio)
                put("containsApiKeys", false)
                put("licenseNotice", "Project created with GOAT Studio V2.0 (Apache-2.0 app license). User owns their recordings.")
            }

            writeZipText(zos, "${root}project.json", projectJson.toString(2))
            writeZipText(zos, "${root}effects/track_fx.json", fxSummaryJson.toString(2))
            writeZipText(zos, "${root}metadata/backup_info.json", backupInfoJson.toString(2))
        }

        BackupExportResult(
            zipFile = outZip,
            fileSizeBytes = outZip.length(),
            includedAudioCount = includedAudio,
            missingAudioCount = missingAudio,
            trackCount = tracks.size,
            clipCount = clips.size,
        )
    }

    suspend fun importProjectZip(uri: Uri): BackupImportResult = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Cannot open selected ZIP backup.")
        stream.use { importProjectZipStream(it) }
    }

    suspend fun importProjectZipFile(zipFile: File): BackupImportResult = withContext(Dispatchers.IO) {
        require(zipFile.exists()) { "Backup ZIP file not found." }
        FileInputStream(zipFile).use { importProjectZipStream(it) }
    }

    private suspend fun importProjectZipStream(input: InputStream): BackupImportResult {
        val extractDir = File(restoredMediaRoot, "restore_${UUID.randomUUID().toString().take(8)}").apply { mkdirs() }
        val canonicalExtractRoot = extractDir.canonicalPath + File.separator
        val extractedEntries = mutableSetOf<String>()
        val warnings = mutableListOf<String>()

        ZipInputStream(BufferedInputStream(input)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val rawName = entry.name.replace('\\', '/')
                if (!entry.isDirectory) {
                    val outFile = File(extractDir, rawName)
                    val canonicalOut = outFile.canonicalPath
                    if (!canonicalOut.startsWith(canonicalExtractRoot)) {
                        warnings.add("Blocked unsafe ZIP entry: $rawName")
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos -> zis.copyTo(fos, 8192) }
                        extractedEntries.add(rawName)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        // Locate project.json either under GOAT_PROJECT_BACKUP/ or archive root
        val projectJsonFile = File(extractDir, "GOAT_PROJECT_BACKUP/project.json").takeIf { it.exists() }
            ?: File(extractDir, "project.json").takeIf { it.exists() }
            ?: throw IllegalStateException("Invalid backup ZIP: missing GOAT_PROJECT_BACKUP/project.json.")

        val contentRoot = projectJsonFile.parentFile ?: extractDir
        val rootJson = JSONObject(projectJsonFile.readText(Charsets.UTF_8))
        val pObj = rootJson.getJSONObject("project")
        val tracksArr = rootJson.optJSONArray("tracks") ?: JSONArray()
        val clipsArr = rootJson.optJSONArray("clips") ?: JSONArray()

        val restoredName = "${pObj.optString("name", "Restored Project")} (Restored)"
        val newProjectId = dao.insertProject(
            ProjectEntity(
                name = restoredName,
                genre = pObj.optString("genre", "Hip-Hop / R&B"),
                bpm = pObj.optDouble("bpm", 120.0).toFloat(),
                musicalKey = pObj.optString("musicalKey", "A"),
                scale = pObj.optString("scale", "Minor"),
                timeSignature = pObj.optString("timeSignature", "4/4"),
                sampleRate = pObj.optInt("sampleRate", 44100),
                masterGain = pObj.optDouble("masterGain", 1.0).toFloat(),
                masterPitchSemitones = pObj.optDouble("masterPitchSemitones", 0.0).toFloat(),
                masterTempoRatio = pObj.optDouble("masterTempoRatio", 1.0).toFloat(),
                masterLimiterCeilingDb = pObj.optDouble("masterLimiterCeilingDb", -0.3).toFloat(),
                masterLimiterEnabled = pObj.optBoolean("masterLimiterEnabled", true),
                rightsDeclaration = pObj.optString("rightsDeclaration", "OWN_ORIGINAL"),
                beatFileName = pObj.optString("beatFileName").ifBlank { null },
                markersCsv = pObj.optString("markersCsv", ""),
                createdAtMs = System.currentTimeMillis(),
                updatedAtMs = System.currentTimeMillis(),
            )
        )

        val oldToNewTrackId = mutableMapOf<Long, Long>()
        for (i in 0 until tracksArr.length()) {
            val t = tracksArr.getJSONObject(i)
            val newTrackId = dao.insertTrack(
                TrackEntity(
                    projectId = newProjectId,
                    name = t.optString("name", "Track ${i + 1}"),
                    trackType = t.optString("trackType", TrackType.IMPORTED_AUDIO.name),
                    colorHex = t.optLong("colorHex", 0xFFD9A441L),
                    orderIndex = t.optInt("orderIndex", i),
                    volume = t.optDouble("volume", 0.9).toFloat(),
                    pan = t.optDouble("pan", 0.0).toFloat(),
                    isMuted = t.optBoolean("isMuted", false),
                    isSolo = t.optBoolean("isSolo", false),
                    eqLowDb = t.optDouble("eqLowDb", 0.0).toFloat(),
                    eqMidDb = t.optDouble("eqMidDb", 0.0).toFloat(),
                    eqHighDb = t.optDouble("eqHighDb", 0.0).toFloat(),
                    compThresholdDb = t.optDouble("compThresholdDb", -14.0).toFloat(),
                    compRatio = t.optDouble("compRatio", 2.5).toFloat(),
                    compEnabled = t.optBoolean("compEnabled", false),
                    reverbMix = t.optDouble("reverbMix", 0.0).toFloat(),
                    delayMs = t.optDouble("delayMs", 260.0).toFloat(),
                    delayFeedback = t.optDouble("delayFeedback", 0.25).toFloat(),
                    delayMix = t.optDouble("delayMix", 0.0).toFloat(),
                    groupName = t.optString("groupName", "Main"),
                    inputRouting = t.optString("inputRouting", "Mic / File"),
                    outputRouting = t.optString("outputRouting", "Master"),
                    graphicEqCsv = t.optString("graphicEqCsv", "0,0,0,0,0,0,0"),
                    bassEnhance = t.optDouble("bassEnhance", 0.0).toFloat(),
                    subBassMix = t.optDouble("subBassMix", 0.0).toFloat(),
                    chorusMix = t.optDouble("chorusMix", 0.0).toFloat(),
                    saturationDrive = t.optDouble("saturationDrive", 0.0).toFloat(),
                    stereoWidth = t.optDouble("stereoWidth", 1.0).toFloat(),
                    noiseGateDb = t.optDouble("noiseGateDb", -72.0).toFloat(),
                )
            )
            oldToNewTrackId[t.optLong("oldId", i.toLong())] = newTrackId
        }

        val missingRefs = mutableListOf<String>()
        var restoredClips = 0
        for (i in 0 until clipsArr.length()) {
            val c = clipsArr.getJSONObject(i)
            val mappedTrackId = oldToNewTrackId[c.optLong("oldTrackId")] ?: oldToNewTrackId.values.firstOrNull() ?: continue
            val origRel = c.optString("originalRelPath")
            val activeRel = c.optString("activeRelPath").ifBlank { origRel }
            val origFile = if (origRel.isNotBlank()) File(contentRoot, origRel) else null
            val activeFile = if (activeRel.isNotBlank()) File(contentRoot, activeRel) else null
            val origOk = origFile != null && origFile.exists()
            val activeOk = activeFile != null && activeFile.exists()

            if (!origOk) {
                missingRefs.add("${c.optString("name", "Clip")} (${origRel.ifBlank { "no file" }})")
                warnings.add("Missing audio file for clip '${c.optString("name")}' — metadata restored without audio.")
            }

            dao.insertClip(
                ClipEntity(
                    trackId = mappedTrackId,
                    name = c.optString("name", "Clip ${i + 1}"),
                    originalFilePath = if (origOk) origFile!!.absolutePath else "",
                    activeFilePath = if (activeOk) activeFile!!.absolutePath else if (origOk) origFile!!.absolutePath else "",
                    startMs = c.optLong("startMs", 0L),
                    trimStartMs = c.optLong("trimStartMs", 0L),
                    trimEndMs = c.optLong("trimEndMs", 0L),
                    sourceDurationMs = c.optLong("sourceDurationMs", 0L),
                    fadeInMs = c.optLong("fadeInMs", 20L),
                    fadeOutMs = c.optLong("fadeOutMs", 40L),
                    gain = c.optDouble("gain", 1.0).toFloat(),
                    pitchSemitones = c.optDouble("pitchSemitones", 0.0).toFloat(),
                    stretchRatio = c.optDouble("stretchRatio", 1.0).toFloat(),
                    isAlignedCopy = c.optBoolean("isAlignedCopy", false),
                    waveformCsv = c.optString("waveformCsv", ""),
                )
            )
            restoredClips++
        }

        return BackupImportResult(
            projectId = newProjectId,
            projectName = restoredName,
            restoredTracks = oldToNewTrackId.size,
            restoredClips = restoredClips,
            missingReferences = missingRefs,
            warnings = warnings,
        )
    }

    private fun writeZipText(zos: ZipOutputStream, entryName: String, content: String) {
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }
}
