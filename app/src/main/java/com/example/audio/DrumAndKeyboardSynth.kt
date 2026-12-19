package com.example.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class DrumPadKind(val label: String, val midiPitch: Int, val colorHex: Long) {
    KICK("KICK", 36, 0xFFD9A441L),
    SNARE("SNARE", 38, 0xFFFF8F5AL),
    CLAP("CLAP", 39, 0xFFE58BC7L),
    HIHAT_CLOSED("HH-C", 42, 0xFF60C8FFL),
    HIHAT_OPEN("HH-O", 46, 0xFF36D399L),
    SUB_808("808", 41, 0xFF9C7AFFL),
    PERC("PERC", 47, 0xFF42E2B8L),
    CRASH("CRASH", 49, 0xFFFFB74DL),
}

/**
 * Real-time low-latency synthesized Drum Pad kit, piano note renderer,
 * and audible metronome click buffer for GOAT Studio V4.2 DAW.
 */
object DrumAndKeyboardSynth {

    fun midiToHz(midiPitch: Int): Float =
        (440.0 * 2.0.pow((midiPitch - 69) / 12.0)).toFloat()

    fun noteName(midiPitch: Int): String {
        val names = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
        val octave = (midiPitch / 12) - 1
        return "${names[midiPitch % 12]}$octave"
    }

    fun synthesizeDrumPad(
        kind: DrumPadKind,
        velocity: Float = 0.9f,
        sampleRate: Int = 44100,
    ): PcmBuffer {
        val vel = velocity.coerceIn(0.1f, 1.0f)
        val rng = Random(kind.midiPitch * 997)
        val durationMs = when (kind) {
            DrumPadKind.KICK -> 260
            DrumPadKind.SNARE -> 210
            DrumPadKind.CLAP -> 220
            DrumPadKind.HIHAT_CLOSED -> 85
            DrumPadKind.HIHAT_OPEN -> 360
            DrumPadKind.SUB_808 -> 620
            DrumPadKind.PERC -> 180
            DrumPadKind.CRASH -> 750
        }
        val frames = (durationMs * sampleRate) / 1000
        val left = FloatArray(frames)
        val right = FloatArray(frames)
        var phase = 0.0
        for (i in 0 until frames) {
            val t = i.toDouble() / sampleRate
            val noise = rng.nextFloat() * 2f - 1f
            val sample = when (kind) {
                DrumPadKind.KICK -> {
                    val freq = 48.0 + 130.0 * exp(-t * 28.0)
                    phase += 2.0 * PI * freq / sampleRate
                    val env = exp(-t * 11.5)
                    tanh((sin(phase) * 1.45 * env).toFloat()) * 0.95f
                }
                DrumPadKind.SUB_808 -> {
                    val freq = 41.2 + 55.0 * exp(-t * 24.0)
                    phase += 2.0 * PI * freq / sampleRate
                    val env = exp(-t * 3.8)
                    tanh((sin(phase) * 1.3 * env).toFloat()) * 0.92f
                }
                DrumPadKind.SNARE -> {
                    val body = sin(2.0 * PI * (185.0 - 45.0 * t) * t).toFloat() * exp(-t * 18.0).toFloat()
                    val snap = noise * exp(-t * 20.0).toFloat()
                    (body * 0.55f + snap * 0.65f).coerceIn(-1f, 1f)
                }
                DrumPadKind.CLAP -> {
                    val burst = if (t < 0.012 || (t in 0.018..0.030) || (t in 0.036..0.048)) 1.0f else exp(-(t - 0.048) * 16.0).toFloat().coerceIn(0f, 1f)
                    (noise * burst * 0.72f).coerceIn(-1f, 1f)
                }
                DrumPadKind.HIHAT_CLOSED -> {
                    val metallic = (sin(2.0 * PI * 3800.0 * t) * 0.35 + sin(2.0 * PI * 6200.0 * t) * 0.25).toFloat()
                    ((noise * 0.7f + metallic * 0.3f) * exp(-t * 48.0).toFloat()).coerceIn(-1f, 1f)
                }
                DrumPadKind.HIHAT_OPEN -> {
                    val metallic = (sin(2.0 * PI * 3950.0 * t) * 0.3 + sin(2.0 * PI * 6450.0 * t) * 0.25).toFloat()
                    ((noise * 0.68f + metallic * 0.32f) * exp(-t * 7.8).toFloat()).coerceIn(-1f, 1f)
                }
                DrumPadKind.PERC -> {
                    val freq = 340.0 + 220.0 * exp(-t * 30.0)
                    phase += 2.0 * PI * freq / sampleRate
                    (sin(phase).toFloat() * exp(-t * 16.0).toFloat() * 0.8f).coerceIn(-1f, 1f)
                }
                DrumPadKind.CRASH -> {
                    val metallic = (sin(2.0 * PI * 4200.0 * t) + sin(2.0 * PI * 5700.0 * t) + sin(2.0 * PI * 7100.0 * t)).toFloat() * 0.14f
                    ((noise * 0.6f + metallic) * exp(-t * 3.2).toFloat()).coerceIn(-1f, 1f)
                }
            }
            val s = (sample * vel).coerceIn(-1f, 1f)
            val pan = if (kind == DrumPadKind.HIHAT_CLOSED || kind == DrumPadKind.HIHAT_OPEN) 0.14f
            else if (kind == DrumPadKind.PERC) -0.18f else 0f
            left[i] = (s * (1f - pan.coerceAtLeast(0f))).coerceIn(-1f, 1f)
            right[i] = (s * (1f + pan.coerceAtMost(0f))).coerceIn(-1f, 1f)
        }
        return PcmBuffer(left, right, sampleRate)
    }

    fun synthesizeKeyNote(
        midiPitch: Int,
        durationMs: Int = 340,
        velocity: Float = 0.82f,
        sampleRate: Int = 44100,
    ): PcmBuffer {
        val hz = midiToHz(midiPitch)
        val params = SynthParams(
            waveform = SynthWaveform.SAW,
            baseFreqHz = hz,
            durationSec = (durationMs / 1000f).coerceIn(0.3f, 8.0f),
            attackSec = 0.012f,
            decaySec = 0.08f,
            sustainLevel = 0.68f,
            releaseSec = 0.12f,
            filterCutoffHz = (hz * 5.2f).coerceIn(700f, 9000f),
            subBassBoost = 0.25f,
        )
        val pcm = SynthInstrument.renderSynthBuffer(params, playChord = false, sampleRate = sampleRate)
        val gain = velocity.coerceIn(0.1f, 1.0f) * 0.75f
        for (i in pcm.left.indices) {
            pcm.left[i] *= gain
            pcm.right[i] *= gain
        }
        return pcm
    }

    /**
     * Generates a crisp metronome click buffer (accented high woodblock tick on beat 1).
     */
    fun generateMetronomeClick(accent: Boolean, sampleRate: Int = 44100): FloatArray {
        val frames = (0.045 * sampleRate).toInt()
        val buf = FloatArray(frames)
        val freq = if (accent) 1320.0 else 880.0
        val amp = if (accent) 0.55f else 0.34f
        for (i in 0 until frames) {
            val t = i.toDouble() / sampleRate
            buf[i] = (sin(2.0 * PI * freq * t) * exp(-t * 95.0)).toFloat() * amp
        }
        return buf
    }
}
