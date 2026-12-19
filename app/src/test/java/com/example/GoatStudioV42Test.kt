package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.ModelHubManager
import com.example.ai.StemSeparationCatalogue
import com.example.audio.DrumAndKeyboardSynth
import com.example.audio.DrumPadKind
import com.example.audio.DspEffects
import com.example.audio.MultitrackEngine
import com.example.audio.WavCodec
import com.example.data.ProjectBackupManager
import com.example.data.local.AutomationPointEntity
import com.example.data.local.ClipEntity
import com.example.data.local.CustomFxPresetEntity
import com.example.data.local.ExternalReferenceEntity
import com.example.data.local.GoatDatabase
import com.example.data.local.MidiNoteEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TrackEntity
import com.example.domain.AiProviderType
import com.example.domain.FxPresetLibrary
import com.example.domain.StyleCategory
import com.example.domain.StyleTemplates
import com.example.domain.TrackType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.zip.ZipFile
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
class GoatStudioV42Test {

    @Test
    fun styleTemplates_containPopAndEdmWithValidBpmRanges() {
        val pop = StyleTemplates.byCategory(StyleCategory.POP)
        val edm = StyleTemplates.byCategory(StyleCategory.EDM)
        assertTrue("Expected at least 5 Pop templates", pop.size >= 5)
        assertTrue("Expected at least 3 EDM templates", edm.size >= 3)
        assertTrue(pop.any { it.name.contains("Malbora Kazım") })
        assertTrue(pop.any { it.name.contains("Ariana Grande") })
        assertTrue(pop.any { it.name.contains("Taylor Swift") })
        assertTrue(pop.any { it.name.contains("Charli XCX") })
        assertTrue(pop.any { it.name.contains("Fifth Harmony") })
        assertTrue(edm.any { it.name.contains("Pitbull") })
        assertTrue(edm.any { it.name.contains("Justin Bieber") })
        assertTrue(edm.any { it.name.contains("Sean Paul") })
        StyleTemplates.all.forEach { tpl ->
            assertTrue("bpmMin < bpmMax for ${tpl.id}", tpl.bpmMin < tpl.bpmMax)
            assertTrue("defaultBpm in range for ${tpl.id}", tpl.defaultBpm in tpl.bpmMin..tpl.bpmMax)
        }
    }

    @Test
    fun fxPresetLibrary_containsElevenPacksAndModifiesRenderedAudio() {
        assertTrue("Expected >= 11 built-in FX presets", FxPresetLibrary.builtInPresets.size >= 11)
        val sr = 44100
        val dry = DrumAndKeyboardSynth.synthesizeKeyNote(60, 400, 0.8f, sr)
        val wetL = dry.left.copyOf()
        val wetR = dry.right.copyOf()
        val preset = FxPresetLibrary.findById("fx_hyperpop_sat")!!
        DspEffects.applyTrackFx(wetL, wetR, sr, preset.settings)
        var maxDiff = 0f
        for (i in dry.left.indices) {
            maxDiff = maxOf(maxDiff, abs(wetL[i] - dry.left[i]))
        }
        assertTrue("FX preset must measurably transform audio buffer", maxDiff > 0.01f)
        assertEquals("fx_club_bass_punch", FxPresetLibrary.recommendPresetFor(TrackType.BASS).id)
        assertEquals("fx_female_vocal_air", FxPresetLibrary.recommendPresetFor(TrackType.VOCAL_LEAD, "female_lead.wav").id)
    }

    @Test
    fun aiProviderCapabilities_areHonestForTextVsAudioProviders() {
        assertFalse(AiProviderType.GEMINI_AI_LOGIC.supportsAudioGeneration)
        assertFalse(AiProviderType.OPENAI_COMPATIBLE.supportsAudioGeneration)
        assertFalse(AiProviderType.LOCAL_DSP_ONLY.supportsAudioGeneration)
        assertTrue(AiProviderType.SUNO_WORKFLOW.supportsAudioGeneration)
        assertTrue(AiProviderType.ACE_MUSIC.supportsAudioGeneration)
    }

    @Test
    fun stemCatalogue_reportsHonestCapabilitiesWithoutFake40Stems() {
        assertEquals(40, StemSeparationCatalogue.all40Stems.size)
        assertEquals(4, StemSeparationCatalogue.supportedCount("local_dsp_4stem"))
        assertEquals(6, StemSeparationCatalogue.supportedCount("demucs_ht_6stem"))
        assertEquals(40, StemSeparationCatalogue.supportedCount("ext_40stem_api"))
    }

    @Test
    fun modelHub_computesSha256AndProducesSecretFreeSnippets() {
        val temp = File.createTempFile("goat_model_test", ".bin")
        try {
            temp.writeText("GOAT-STUDIO-TEST-WEIGHTS-V42")
            val h1 = ModelHubManager.computeSha256(temp)
            val h2 = ModelHubManager.computeSha256(temp)
            assertEquals(64, h1.length)
            assertEquals(h1, h2)
            temp.writeText("TAMPERED")
            assertNotEquals(h1, ModelHubManager.computeSha256(temp))
        } finally {
            temp.delete()
        }
        AiProviderType.entries.forEach { p ->
            val snippet = ModelHubManager.buildSafeConfigSnippet(p)
            assertFalse("Snippet must not expose real secret tokens", snippet.contains("sk-"))
        }
    }

    @Test
    fun regionCompliance_neverBlocksLocalEditingForGermanOrTurkishLocale() {
        assertTrue(ModelHubManager.isLocalEditingAllowed("DE"))
        assertTrue(ModelHubManager.isLocalEditingAllowed("TR"))
        assertTrue(ModelHubManager.isLocalEditingAllowed("GLOBAL"))
        assertTrue(ModelHubManager.profileFor("DE").localEditingAllowed)
    }

    @Test
    fun dawEngine_rendersMidiNotesDrumPadsMetronomeAndAutomation() = runTest {
        val kick = DrumAndKeyboardSynth.synthesizeDrumPad(DrumPadKind.KICK, 0.9f, 44100)
        val click = DrumAndKeyboardSynth.generateMetronomeClick(true, 44100)
        assertTrue(kick.frameCount > 1000)
        assertTrue(click.isNotEmpty())

        val engine = MultitrackEngine()
        val project = ProjectEntity(id = 1L, name = "DAW V4.2 Test", bpm = 120f)
        val track = TrackEntity(id = 10L, projectId = 1L, name = "Synth", trackType = TrackType.SYNTH.name, colorHex = 0xFF00D4FFL)
        val notes = listOf(
            MidiNoteEntity(trackId = 10L, pitch = 60, startMs = 0L, durationMs = 300L, velocity = 0.9f, instrumentKind = "SYNTH"),
            MidiNoteEntity(trackId = 10L, pitch = 36, startMs = 500L, durationMs = 200L, velocity = 0.95f, instrumentKind = "DRUM"),
        )
        val automation = listOf(
            AutomationPointEntity(trackId = 10L, paramKey = "VOLUME", timeMs = 0L, value = 0.2f),
            AutomationPointEntity(trackId = 10L, paramKey = "VOLUME", timeMs = 900L, value = 1.0f),
        )
        val rendered = engine.renderMix(
            project = project,
            tracks = listOf(track),
            clips = emptyList(),
            sampleRate = 44100,
            midiNotes = notes,
            automationPoints = automation,
        )
        assertTrue("Rendered MIDI mix should have audible peak above -40 dBFS", rendered.peakDb > -40f)
    }

    @Test
    fun backupV3_roundTripsMidiAutomationPresetsAndExternalRefsWithoutSecrets() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, GoatDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.goatDao()
        try {
            val pid = dao.insertProject(ProjectEntity(name = "Backup V4.2", bpm = 126f))
            val tid = dao.insertTrack(TrackEntity(projectId = pid, name = "Lead", trackType = TrackType.VOCAL_LEAD.name, colorHex = 0xFFD9A441L))
            val wavFile = File(ctx.cacheDir, "v42_test_clip.wav")
            val notePcm = DrumAndKeyboardSynth.synthesizeKeyNote(64, 300, 0.8f, 44100)
            WavCodec.writeWav(wavFile, notePcm.left, notePcm.right, notePcm.sampleRate, 16)
            dao.insertClip(
                ClipEntity(
                    trackId = tid,
                    name = "Vocal Clip",
                    originalFilePath = wavFile.absolutePath,
                    activeFilePath = wavFile.absolutePath,
                    sourceDurationMs = 300L,
                )
            )
            dao.insertMidiNote(MidiNoteEntity(trackId = tid, pitch = 67, startMs = 0L, durationMs = 250L))
            dao.insertAutomationPoint(AutomationPointEntity(trackId = tid, paramKey = "VOLUME", timeMs = 100L, value = 0.75f))
            dao.insertCustomFxPreset(CustomFxPresetEntity(name = "My V4.2 Vocal", category = "CUSTOM"))
            dao.insertExternalReference(ExternalReferenceEntity(platform = "YOUTUBE", title = "Ref Track", url = "https://www.youtube.com/watch?v=test"))

            val manager = ProjectBackupManager(ctx, dao)
            val exported = manager.exportProjectZip(pid)
            assertTrue(exported.zipFile.exists())

            // Verify zero secrets metadata
            ZipFile(exported.zipFile).use { zf ->
                val projEntry = zf.getEntry("GOAT_PROJECT_BACKUP/project.json")
                val text = zf.getInputStream(projEntry).bufferedReader().readText()
                assertTrue(text.contains("\"secretsIncluded\": false"))
                assertTrue(text.contains("\"appVersion\": \"4.2\""))
                assertTrue(text.contains("My V4.2 Vocal"))
            }

            val restored = manager.importProjectZipFile(exported.zipFile)
            assertEquals(1, restored.restoredTracks)
            assertEquals(1, restored.restoredClips)
            assertEquals(1, dao.getMidiNotesForProject(restored.projectId).size)
            assertEquals(1, dao.getAutomationForProject(restored.projectId).size)
            assertTrue(dao.getCustomFxPresets().size >= 2)
            assertTrue(dao.getExternalReferences().size >= 2)
        } finally {
            db.close()
        }
    }
}
