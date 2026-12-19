package com.example

import com.example.audio.BeatVocalAnalyzer
import com.example.audio.DawSnapshot
import com.example.audio.DspEffects
import com.example.audio.StudioDemoGenerator
import com.example.audio.UndoRedoManager
import com.example.audio.VocalAlignmentEngine
import com.example.audio.WavCodec
import com.example.data.local.ClipEntity
import com.example.data.local.TrackEntity
import com.example.domain.TrackFxSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.io.path.createTempDirectory
import kotlin.math.abs

class GoatStudioDspTest {

    @Test
    fun wavCodec_roundTrip16BitPreservesSignal() {
        val dir = createTempDirectory("goat_wav_test").toFile()
        try {
            val file = dir.resolve("test_16.wav")
            val sr = 44100
            val orig = StudioDemoGenerator.generateInstrumentalBeat(bpm = 120f, key = "A", scale = "Minor", bars = 1, sampleRate = sr)
            WavCodec.writeWav(file, orig.left, orig.right, sr, 16)

            val readBack = WavCodec.readWav(file)
            assertEquals(orig.frameCount, readBack.frameCount)
            assertEquals(sr, readBack.sampleRate)
            var maxErr = 0f
            for (i in 0 until minOf(1000, orig.frameCount)) {
                maxErr = maxOf(maxErr, abs(orig.left[i] - readBack.left[i]))
            }
            assertTrue("Expected quantization error < 0.001, got $maxErr", maxErr < 0.001f)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun flacEncoder_writesValidMagicAndStreamInfo() {
        val dir = createTempDirectory("goat_flac_test").toFile()
        try {
            val file = dir.resolve("master.flac")
            val left = FloatArray(4500) { i -> kotlin.math.sin(i * 0.05).toFloat() * 0.5f }
            val right = left.copyOf()
            WavCodec.writeFlac(file, left, right, 44100, 16)
            assertTrue("FLAC file should be created and non-empty", file.exists() && file.length() > 1000L)
            val header = file.inputStream().use { s -> ByteArray(5).also { s.read(it) } }
            assertEquals("fLaC", String(header, 0, 4, Charsets.US_ASCII))
            assertEquals(0x80, header[4].toInt() and 0xFF) // isLast=1, STREAMINFO=0
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun beatAnalyzer_detectsTempoAndSections() {
        val beat = StudioDemoGenerator.generateInstrumentalBeat(bpm = 120f, key = "A", scale = "Minor", bars = 4)
        val report = BeatVocalAnalyzer.analyze(beat, isVocal = false)
        assertTrue("Detected BPM ${report.bpm} should be close to 120 (or half/double)",
            abs(report.bpm - 120f) < 12f || abs(report.bpm * 2f - 120f) < 12f || abs(report.bpm * 0.5f - 120f) < 12f)
        assertTrue("Should detect multiple onsets", report.onsetTimesMs.size >= 4)
        assertTrue("Should segment song sections", report.sections.isNotEmpty())
        assertTrue("Beat grid should be populated", report.beatGridMs.isNotEmpty())
    }

    @Test
    fun vocalAlignment_reducesTimingOffsetNonDestructively() {
        val dir = createTempDirectory("goat_align_test").toFile()
        try {
            val beat = StudioDemoGenerator.generateInstrumentalBeat(bpm = 124f, key = "A", scale = "Minor", bars = 4)
            val vocal = StudioDemoGenerator.generateMisalignedVocalGuide(
                targetBeatBpm = 124f,
                key = "A",
                scale = "Minor",
                deliberateShiftMs = 155L,
                deliberateTempoDriftRatio = 0.96f,
            )
            val outFile = dir.resolve("aligned_copy.wav")
            val result = VocalAlignmentEngine.alignVocalToBeat(
                beatPcm = beat,
                vocalPcm = vocal,
                originalClipId = 1L,
                outputFile = outFile,
            )
            assertTrue("Aligned WAV file must be written separately", outFile.exists() && outFile.length() > 1000L)
            assertTrue(
                "Alignment should tighten or preserve error: before=${result.report.avgErrorBeforeMs}, after=${result.report.avgErrorAfterMs}",
                result.report.avgErrorAfterMs <= result.report.avgErrorBeforeMs + 1f
            )
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun dspEffects_limiterPreventsClipping() {
        val left = FloatArray(2048) { 1.8f }
        val right = FloatArray(2048) { -1.8f }
        val gr = DspEffects.applyMasterLimiter(left, right, -1.0f)
        assertTrue("Limiter should apply negative gain reduction, got $gr", gr < -1f)
        assertTrue("Output peak must stay <= 0.90 linear", left.maxOf { abs(it) } <= 0.90f)
    }

    @Test
    fun undoRedo_restoresSnapshotsCorrectly() {
        val mgr = UndoRedoManager()
        val snap1 = DawSnapshot(
            tracks = listOf(TrackEntity(id = 1, projectId = 1, name = "Beat", trackType = "BEAT", colorHex = 0xFFF5A623)),
            clips = listOf(ClipEntity(id = 1, trackId = 1, name = "Clip A", originalFilePath = "a.wav", activeFilePath = "a.wav")),
            label = "Initial",
        )
        val snap2 = snap1.copy(clips = emptyList(), label = "Deleted")
        mgr.push(snap1)
        assertTrue(mgr.canUndo)
        val undone = mgr.undo(snap2)
        assertEquals(1, undone?.clips?.size)
        val redone = mgr.redo(snap1)
        assertEquals(0, redone?.clips?.size)
    }
}
