package com.example.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

enum class SynthWaveform(val label: String) {
    SINE("Sine"),
    SAW("Sawtooth"),
    SQUARE("Square"),
    TRIANGLE("Triangle"),
}

data class SynthParams(
    val waveform: SynthWaveform = SynthWaveform.SAW,
    val baseFreqHz: Float = 220f,
    val attackSec: Float = 0.02f,
    val decaySec: Float = 0.14f,
    val sustainLevel: Float = 0.65f,
    val releaseSec: Float = 0.25f,
    val filterCutoffHz: Float = 2400f,
    val lfoRateHz: Float = 4.5f,
    val lfoDepth: Float = 0.015f,
    val subBassBoost: Float = 0.25f,
    val durationSec: Float = 2.0f,
)

object SynthInstrument {
    val presets: Map<String, SynthParams> = linkedMapOf(
        "Gold 808 Sub" to SynthParams(SynthWaveform.SINE, 55f, 0.008f, 0.28f, 0.55f, 0.35f, 380f, 0f, 0f, 0.55f, 2.4f),
        "Warm Analog Pad" to SynthParams(SynthWaveform.SAW, 220f, 0.18f, 0.25f, 0.78f, 0.45f, 1600f, 3.2f, 0.01f, 0.15f, 3.2f),
        "Trap Lead" to SynthParams(SynthWaveform.SQUARE, 329.63f, 0.015f, 0.12f, 0.60f, 0.20f, 3400f, 5.6f, 0.018f, 0f, 1.6f),
        "Pluck Arp" to SynthParams(SynthWaveform.TRIANGLE, 440f, 0.005f, 0.18f, 0.15f, 0.22f, 2800f, 0f, 0f, 0.1f, 1.5f),
    )

    fun noteFreqHz(semitonesFromA4: Int): Float = (440.0 * 2.0.pow(semitonesFromA4 / 12.0)).toFloat()

    /**
     * Renders a playable mono/stereo synth clip (chord or single note) using oscillator,
     * ADSR envelope, LFO pitch vibrato, sub-octave layer, and biquad low-pass filter.
     */
    fun renderSynthBuffer(
        params: SynthParams,
        playChord: Boolean = false,
        sampleRate: Int = 44100,
    ): PcmBuffer {
        val totalFrames = (params.durationSec.coerceIn(0.3f, 8.0f) * sampleRate).toInt()
        val left = FloatArray(totalFrames)
        val right = FloatArray(totalFrames)

        val freqs = if (playChord) {
            listOf(params.baseFreqHz, params.baseFreqHz * 1.1892f, params.baseFreqHz * 1.4983f) // minor triad
        } else {
            listOf(params.baseFreqHz)
        }

        val lpL = DspEffects.Biquad.lowPass(sampleRate, params.filterCutoffHz.toDouble(), q = 1.1)
        val lpR = DspEffects.Biquad.lowPass(sampleRate, params.filterCutoffHz.toDouble(), q = 1.1)

        val atk = (params.attackSec * sampleRate).toInt().coerceAtLeast(1)
        val dec = (params.decaySec * sampleRate).toInt().coerceAtLeast(1)
        val rel = (params.releaseSec * sampleRate).toInt().coerceAtLeast(1)
        val relStart = (totalFrames - rel).coerceAtLeast(atk + 1)

        val phases = DoubleArray(freqs.size)
        var subPhase = 0.0

        for (i in 0 until totalFrames) {
            val env = when {
                i < atk -> i.toFloat() / atk
                i < atk + dec -> 1f - (1f - params.sustainLevel) * ((i - atk).toFloat() / dec)
                i >= relStart -> params.sustainLevel * ((totalFrames - i).toFloat() / rel).coerceIn(0f, 1f)
                else -> params.sustainLevel
            }
            val lfo = 1.0 + params.lfoDepth * sin(2.0 * PI * params.lfoRateHz * i / sampleRate)

            var sumL = 0.0
            var sumR = 0.0
            for (v in freqs.indices) {
                val f = freqs[v] * lfo
                phases[v] = (phases[v] + f / sampleRate) % 1.0
                val sample = oscSample(params.waveform, phases[v])
                val panSpread = if (freqs.size > 1) (v - 1) * 0.25 else 0.0
                sumL += sample * (0.65 - panSpread * 0.3)
                sumR += sample * (0.65 + panSpread * 0.3)
            }
            val norm = 1.0 / freqs.size
            sumL *= norm
            sumR *= norm

            if (params.subBassBoost > 0.01f) {
                subPhase = (subPhase + (params.baseFreqHz * 0.5) / sampleRate) % 1.0
                val sub = sin(2.0 * PI * subPhase) * params.subBassBoost * 0.65
                sumL += sub
                sumR += sub
            }

            left[i] = lpL.process((sumL * env * 0.72).toFloat()).coerceIn(-1f, 1f)
            right[i] = lpR.process((sumR * env * 0.72).toFloat()).coerceIn(-1f, 1f)
        }
        return PcmBuffer(left, right, sampleRate)
    }

    private fun oscSample(type: SynthWaveform, phase: Double): Double = when (type) {
        SynthWaveform.SINE -> sin(2.0 * PI * phase)
        SynthWaveform.SAW -> 2.0 * phase - 1.0
        SynthWaveform.SQUARE -> if (phase < 0.5) 0.85 else -0.85
        SynthWaveform.TRIANGLE -> 1.0 - 4.0 * abs(phase - 0.5)
    }
}
