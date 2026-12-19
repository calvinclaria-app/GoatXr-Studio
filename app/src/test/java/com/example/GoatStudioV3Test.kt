package com.example

import com.example.ai.AudioEngineV3Registry
import com.example.ai.ProviderCredentials
import com.example.audio.AudioToolsEngine
import com.example.audio.DspEffects
import com.example.audio.PcmBuffer
import com.example.audio.SynthInstrument
import com.example.audio.SynthParams
import com.example.audio.SynthWaveform
import com.example.core.AppLanguage
import com.example.core.GoatLocalization
import com.example.core.MalboraKazimQuotes
import com.example.data.ProjectBackupManager
import com.example.data.local.ClipEntity
import com.example.data.local.GoatDao
import com.example.data.local.GoatDatabase
import com.example.data.local.ProjectEntity
import com.example.data.local.TrackEntity
import com.example.domain.AiProviderType
import com.example.domain.ExportFormat
import com.example.domain.ProviderConnectionState
import com.example.domain.TrackFxSettings
import com.example.domain.TrackType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipFile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GoatStudioV3Test {

    @Test
    fun localizationAndQuoteRotationWork() {
        val tr = GoatLocalization.forLanguage(AppLanguage.TR)
        val en = GoatLocalization.forLanguage(AppLanguage.EN)
        assertEquals(AppLanguage.TR, tr.lang)
        assertEquals(AppLanguage.EN, en.lang)
        assertTrue(tr.noSubscription.contains("ABONELİK"))
        assertTrue(en.noSubscription.contains("SUBSCRIPTION"))

        val ctx = RuntimeEnvironment.getApplication()
        val first = MalboraKazimQuotes.nextLaunchQuote(ctx)
        val second = MalboraKazimQuotes.nextLaunchQuote(ctx)
        assertTrue(first.contains("abonelik") || MalboraKazimQuotes.quotes.contains(first))
        assertTrue(first != second)
    }

    @Test
    fun providerRegistryEvaluatesAllSevenProvidersHonestly() {
        val ctx = RuntimeEnvironment.getApplication()
        val statuses = AudioEngineV3Registry.evaluateStatuses(ctx, ProviderCredentials())
        assertEquals(7, statuses.size)
        val openAi = statuses.first { it.type == AiProviderType.OPENAI_COMPATIBLE }
        assertEquals(ProviderConnectionState.AUTH_REQUIRED, openAi.state)
        val gemini = statuses.first { it.type == AiProviderType.GEMINI_AI_LOGIC }
        assertEquals(ProviderConnectionState.CONNECTED, gemini.state)
        val modelA = statuses.first { it.type == AiProviderType.LOCAL_MODEL_A }
        assertEquals(ProviderConnectionState.UNAVAILABLE, modelA.state)

        val configured = AudioEngineV3Registry.evaluateStatuses(
            ctx,
            ProviderCredentials(openAiApiKey = "sk-test-local"),
        )
        assertEquals(
            ProviderConnectionState.CONNECTED,
            configured.first { it.type == AiProviderType.OPENAI_COMPATIBLE }.state,
        )
    }

    @Test
    fun extendedV3DspAndNormalizationStayBounded() {
        val sr = 44100
        val n = sr / 2
        val left = FloatArray(n) { i -> (sin(2.0 * PI * 110.0 * i / sr) * 0.35).toFloat() }
        val right = FloatArray(n) { i -> (sin(2.0 * PI * 220.0 * i / sr) * 0.25).toFloat() }
        val fx = TrackFxSettings(
            graphicEqBandsDb = listOf(4f, 2f, -1f, 0f, 3f, 2f, 1f),
            bassEnhance = 0.6f,
            subBassMix = 0.4f,
            saturationDrive = 0.5f,
            chorusMix = 0.35f,
            stereoWidth = 1.4f,
            noiseGateDb = -40f,
            compEnabled = true,
        )
        DspEffects.applyTrackFx(left, right, sr, fx)
        DspEffects.normalizeLoudness(left, right, targetDb = -1f, isPeakMode = true)
        val peak = maxOf(left.maxOf { abs(it) }, right.maxOf { abs(it) })
        assertTrue("Expected non-zero output after V3 FX chain", peak > 0.2f)
        assertTrue("Expected peak bounded <= 1.0", peak <= 1.0f)
    }

    @Test
    fun synthInstrumentProducesPlayableStereoWaveform() {
        val pcm = SynthInstrument.renderSynthBuffer(
            SynthParams(waveform = SynthWaveform.SAW, baseFreqHz = 220f, durationSec = 0.8f),
            playChord = true,
            sampleRate = 44100,
        )
        assertTrue(pcm.frameCount > 30_000)
        val maxAmp = pcm.left.maxOf { abs(it) }
        assertTrue("Synth waveform must be audible", maxAmp > 0.05f)
        assertTrue("Synth waveform must not clip", maxAmp <= 1.0f)
    }

    @Test
    fun audioToolsSeparateStemsAndConvertMonoFlac() {
        val tmp = File(RuntimeEnvironment.getApplication().cacheDir, "v3_tools_test").apply { deleteRecursively(); mkdirs() }
        val sr = 44100
        val n = sr / 2
        val l = FloatArray(n) { i -> (sin(2.0 * PI * 80.0 * i / sr) * 0.4 + sin(2.0 * PI * 1000.0 * i / sr) * 0.3).toFloat() }
        val r = FloatArray(n) { i -> (sin(2.0 * PI * 80.0 * i / sr) * 0.4 + sin(2.0 * PI * 1000.0 * i / sr) * 0.2).toFloat() }
        val src = PcmBuffer(l, r, sr)

        val stems = AudioToolsEngine.separateStems(src, "demo_beat.wav", tmp)
        assertTrue(stems.vocalsFile.exists() && stems.vocalsFile.length() > 44)
        assertTrue(stems.instrumentalFile.exists() && stems.instrumentalFile.length() > 44)
        assertTrue(stems.bassFile.exists() && stems.bassFile.length() > 44)
        assertTrue(stems.drumsFile.exists() && stems.drumsFile.length() > 44)

        val conv = AudioToolsEngine.convertBuffer(src, "demo_beat.wav", tmp, ExportFormat.FLAC, 48000, mono = true)
        assertTrue(conv.outputFile.exists() && conv.outputFile.extension == "flac")
        assertEquals(1, conv.channels)
        assertEquals(48000, conv.sampleRate)
    }

    @Test
    fun projectZipBackupRoundTripsAndExcludesSecrets() = runBlocking {
        val ctx = RuntimeEnvironment.getApplication()
        val db = GoatDatabase.getInstance(ctx)
        val dao: GoatDao = db.goatDao()
        val manager = ProjectBackupManager(ctx, dao)

        val tmpDir = File(ctx.cacheDir, "zip_test").apply { deleteRecursively(); mkdirs() }
        val beatWav = File(tmpDir, "beat.wav")
        val pcm = SynthInstrument.renderSynthBuffer(SynthParams(durationSec = 0.5f))
        com.example.audio.WavCodec.writeWav(beatWav, pcm.left, pcm.right, pcm.sampleRate, 16)

        val pid = dao.insertProject(ProjectEntity(name = "BackupTest", bpm = 128f, markersCsv = "0:Intro|4000:Drop"))
        val tid = dao.insertTrack(TrackEntity(projectId = pid, name = "Beat", trackType = TrackType.BEAT.name, colorHex = 0xFFF5A623L, bassEnhance = 0.45f))
        dao.insertClip(ClipEntity(trackId = tid, name = "TestBeat", originalFilePath = beatWav.absolutePath, activeFilePath = beatWav.absolutePath, sourceDurationMs = 500L))

        val exported = manager.exportProjectZip(pid)
        assertTrue(exported.zipFile.exists())
        assertEquals(1, exported.includedAudioCount)

        // Verify required ZIP structure and zero secret leak
        ZipFile(exported.zipFile).use { zf ->
            val names = zf.entries().toList().map { it.name }
            assertTrue(names.contains("GOAT_PROJECT_BACKUP/project.json"))
            assertTrue(names.contains("GOAT_PROJECT_BACKUP/effects/track_fx.json"))
            assertTrue(names.contains("GOAT_PROJECT_BACKUP/metadata/backup_info.json"))
            assertTrue(names.any { it.startsWith("GOAT_PROJECT_BACKUP/beats/") && it.endsWith(".wav") })

            val jsonText = zf.getInputStream(zf.getEntry("GOAT_PROJECT_BACKUP/project.json")).bufferedReader().readText()
            assertFalse(jsonText.contains("openAiApiKey"))
            assertFalse(jsonText.contains("sunoMcpToken"))
            assertTrue(jsonText.contains("0:Intro|4000:Drop"))
        }

        // Import back into Room and verify restored metadata
        val imported = manager.importProjectZipFile(exported.zipFile)
        assertEquals(1, imported.restoredTracks)
        assertEquals(1, imported.restoredClips)
        assertTrue(imported.missingReferences.isEmpty())
    }
}
