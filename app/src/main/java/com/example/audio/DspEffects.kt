package com.example.audio

import com.example.domain.TrackFxSettings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * GOAT Audio Engine V3 — Complete studio DSP processing chain:
 * - Noise Gate / Reduction
 * - 3-Band EQ + 7-Band Graphic Equalizer (60Hz .. 12kHz)
 * - Bass Enhancer + Sub-Bass Harmonic Synthesizer
 * - Soft-knee Dynamics Compressor
 * - Saturation / Distortion (tanh harmonic drive)
 * - Stereo Chorus (LFO modulated delay)
 * - Stereo Ping-Pong Delay
 * - Schroeder Algorithmic Reverb (4 comb + 2 allpass)
 * - Mid/Side Stereo Widener
 * - Brickwall Master Limiter & RMS/Peak Loudness Normalization
 */
object DspEffects {

    val GRAPHIC_EQ_FREQS_HZ = doubleArrayOf(60.0, 170.0, 350.0, 1000.0, 2500.0, 6000.0, 12000.0)
    val GRAPHIC_EQ_LABELS = listOf("60", "170", "350", "1k", "2.5k", "6k", "12k")

    val GRAPHIC_EQ_PRESETS: Map<String, List<Float>> = linkedMapOf(
        "Flat" to listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Vocal Presence" to listOf(-3f, -1f, 0f, 2f, 4f, 3.5f, 2f),
        "Warm Bass" to listOf(5f, 3.5f, 1f, 0f, -1f, 0f, 0.5f),
        "Club Punch" to listOf(6f, 3f, -1.5f, 0f, 2.5f, 4f, 3f),
        "Airy Master" to listOf(1.5f, 0f, -1f, 0.5f, 2f, 3.5f, 5f),
    )

    class Biquad(
        private val b0: Double,
        private val b1: Double,
        private val b2: Double,
        private val a1: Double,
        private val a2: Double,
    ) {
        private var z1 = 0.0
        private var z2 = 0.0

        fun process(x: Float): Float {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y.toFloat()
        }

        companion object {
            fun lowShelf(sr: Int, freq: Double, gainDb: Float, slope: Double = 0.9): Biquad {
                if (abs(gainDb) < 0.05f) return Biquad(1.0, 0.0, 0.0, 0.0, 0.0)
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * freq.coerceIn(20.0, sr * 0.45) / sr
                val cosw = cos(w0)
                val sinw = sin(w0)
                val alpha = sinw / 2.0 * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
                val s = 2.0 * sqrt(a) * alpha
                val b0 = a * ((a + 1) - (a - 1) * cosw + s)
                val b1 = 2 * a * ((a - 1) - (a + 1) * cosw)
                val b2 = a * ((a + 1) - (a - 1) * cosw - s)
                val a0 = (a + 1) + (a - 1) * cosw + s
                val a1 = -2 * ((a - 1) + (a + 1) * cosw)
                val a2 = (a + 1) + (a - 1) * cosw - s
                return Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
            }

            fun highShelf(sr: Int, freq: Double, gainDb: Float, slope: Double = 0.9): Biquad {
                if (abs(gainDb) < 0.05f) return Biquad(1.0, 0.0, 0.0, 0.0, 0.0)
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * freq.coerceIn(20.0, sr * 0.45) / sr
                val cosw = cos(w0)
                val sinw = sin(w0)
                val alpha = sinw / 2.0 * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
                val s = 2.0 * sqrt(a) * alpha
                val b0 = a * ((a + 1) + (a - 1) * cosw + s)
                val b1 = -2 * a * ((a - 1) + (a + 1) * cosw)
                val b2 = a * ((a + 1) + (a - 1) * cosw - s)
                val a0 = (a + 1) - (a - 1) * cosw + s
                val a1 = 2 * ((a - 1) - (a + 1) * cosw)
                val a2 = (a + 1) - (a - 1) * cosw - s
                return Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
            }

            fun peaking(sr: Int, freq: Double, gainDb: Float, q: Double = 1.2): Biquad {
                if (abs(gainDb) < 0.05f) return Biquad(1.0, 0.0, 0.0, 0.0, 0.0)
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * freq.coerceIn(20.0, sr * 0.45) / sr
                val cosw = cos(w0)
                val alpha = sin(w0) / (2.0 * q)
                val b0 = 1.0 + alpha * a
                val b1 = -2.0 * cosw
                val b2 = 1.0 - alpha * a
                val a0 = 1.0 + alpha / a
                val a1 = -2.0 * cosw
                val a2 = 1.0 - alpha / a
                return Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
            }

            fun lowPass(sr: Int, freq: Double, q: Double = 0.707): Biquad {
                val w0 = 2.0 * PI * freq.coerceIn(25.0, sr * 0.45) / sr
                val cosw = cos(w0)
                val alpha = sin(w0) / (2.0 * q)
                val b0 = (1.0 - cosw) / 2.0
                val b1 = 1.0 - cosw
                val b2 = (1.0 - cosw) / 2.0
                val a0 = 1.0 + alpha
                val a1 = -2.0 * cosw
                val a2 = 1.0 - alpha
                return Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
            }

            fun highPass(sr: Int, freq: Double, q: Double = 0.707): Biquad {
                val w0 = 2.0 * PI * freq.coerceIn(25.0, sr * 0.45) / sr
                val cosw = cos(w0)
                val alpha = sin(w0) / (2.0 * q)
                val b0 = (1.0 + cosw) / 2.0
                val b1 = -(1.0 + cosw)
                val b2 = (1.0 + cosw) / 2.0
                val a0 = 1.0 + alpha
                val a1 = -2.0 * cosw
                val a2 = 1.0 - alpha
                return Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
            }
        }
    }

    fun applyTrackFx(
        left: FloatArray,
        right: FloatArray,
        sampleRate: Int,
        fx: TrackFxSettings,
    ) {
        // 1. Noise gate / reduction
        if (fx.noiseGateDb > -68f) {
            applyNoiseGate(left, right, sampleRate, fx.noiseGateDb)
        }

        // 2. Classic 3-Band EQ
        if (abs(fx.eqLowDb) >= 0.1f || abs(fx.eqMidDb) >= 0.1f || abs(fx.eqHighDb) >= 0.1f) {
            val lLow = Biquad.lowShelf(sampleRate, 120.0, fx.eqLowDb)
            val lMid = Biquad.peaking(sampleRate, 1200.0, fx.eqMidDb)
            val lHigh = Biquad.highShelf(sampleRate, 6500.0, fx.eqHighDb)
            val rLow = Biquad.lowShelf(sampleRate, 120.0, fx.eqLowDb)
            val rMid = Biquad.peaking(sampleRate, 1200.0, fx.eqMidDb)
            val rHigh = Biquad.highShelf(sampleRate, 6500.0, fx.eqHighDb)
            for (i in left.indices) {
                left[i] = lHigh.process(lMid.process(lLow.process(left[i])))
                right[i] = rHigh.process(rMid.process(rLow.process(right[i])))
            }
        }

        // 3. 7-Band Graphic EQ
        if (fx.graphicEqBandsDb.any { abs(it) >= 0.1f }) {
            val filtersL = GRAPHIC_EQ_FREQS_HZ.mapIndexed { idx, freq ->
                val gain = fx.graphicEqBandsDb.getOrElse(idx) { 0f }.coerceIn(-12f, 12f)
                when (idx) {
                    0 -> Biquad.lowShelf(sampleRate, freq, gain)
                    GRAPHIC_EQ_FREQS_HZ.lastIndex -> Biquad.highShelf(sampleRate, freq, gain)
                    else -> Biquad.peaking(sampleRate, freq, gain, q = 1.4)
                }
            }
            val filtersR = GRAPHIC_EQ_FREQS_HZ.mapIndexed { idx, freq ->
                val gain = fx.graphicEqBandsDb.getOrElse(idx) { 0f }.coerceIn(-12f, 12f)
                when (idx) {
                    0 -> Biquad.lowShelf(sampleRate, freq, gain)
                    GRAPHIC_EQ_FREQS_HZ.lastIndex -> Biquad.highShelf(sampleRate, freq, gain)
                    else -> Biquad.peaking(sampleRate, freq, gain, q = 1.4)
                }
            }
            for (i in left.indices) {
                var l = left[i]
                var r = right[i]
                for (f in filtersL.indices) {
                    l = filtersL[f].process(l)
                    r = filtersR[f].process(r)
                }
                left[i] = l
                right[i] = r
            }
        }

        // 4. Bass Enhancer & Sub-Bass Harmonic Synthesizer
        if (fx.bassEnhance > 0.01f || fx.subBassMix > 0.01f) {
            applyBassEnhancer(left, right, sampleRate, fx.bassEnhance, fx.subBassMix)
        }

        // 5. Saturation / Harmonic Distortion
        if (fx.saturationDrive > 0.01f) {
            applySaturation(left, right, fx.saturationDrive)
        }

        // 6. Dynamics Compressor
        if (fx.compEnabled) {
            applyCompressor(left, right, sampleRate, fx.compThresholdDb, fx.compRatio)
        }

        // 7. Stereo Chorus
        if (fx.chorusMix > 0.01f) {
            applyChorus(left, right, sampleRate, fx.chorusMix)
        }

        // 8. Stereo Ping-Pong Delay
        if (fx.delayMix > 0.01f) {
            applyDelay(left, right, sampleRate, fx.delayMs, fx.delayFeedback, fx.delayMix)
        }

        // 9. Schroeder Reverb
        if (fx.reverbMix > 0.01f) {
            applyReverb(left, right, sampleRate, fx.reverbMix)
        }

        // 10. Mid/Side Stereo Widening
        if (abs(fx.stereoWidth - 1.0f) >= 0.02f) {
            applyStereoWidth(left, right, fx.stereoWidth)
        }
    }

    private fun applyNoiseGate(left: FloatArray, right: FloatArray, sr: Int, thresholdDb: Float) {
        val thresh = 10f.pow(thresholdDb / 20f)
        val release = exp(-1.0 / (0.065 * sr)).toFloat()
        var gate = 1f
        for (i in left.indices) {
            val peak = max(abs(left[i]), abs(right[i]))
            val target = if (peak >= thresh) 1f else 0.04f
            gate = if (target > gate) target else gate * release + target * (1f - release)
            left[i] *= gate
            right[i] *= gate
        }
    }

    private fun applyBassEnhancer(
        left: FloatArray,
        right: FloatArray,
        sr: Int,
        enhance: Float,
        subMix: Float,
    ) {
        val lpL = Biquad.lowPass(sr, 130.0)
        val lpR = Biquad.lowPass(sr, 130.0)
        val subLp = Biquad.lowPass(sr, 95.0)
        val enh = enhance.coerceIn(0f, 1f)
        val sub = subMix.coerceIn(0f, 1f)
        var signState = 1f
        var prev = 0f
        for (i in left.indices) {
            val lowL = lpL.process(left[i])
            val lowR = lpR.process(right[i])
            val harmL = tanh((lowL * (1.0 + enh * 2.5)).toDouble()).toFloat() * enh * 0.6f
            val harmR = tanh((lowR * (1.0 + enh * 2.5)).toDouble()).toFloat() * enh * 0.6f
            val monoLow = 0.5f * (lowL + lowR)
            if (prev <= 0f && monoLow > 0f) signState = -signState
            prev = monoLow
            val subWave = subLp.process(abs(monoLow) * signState) * sub * 0.85f
            left[i] = (left[i] + harmL + subWave).coerceIn(-1.6f, 1.6f)
            right[i] = (right[i] + harmR + subWave).coerceIn(-1.6f, 1.6f)
        }
    }

    private fun applySaturation(left: FloatArray, right: FloatArray, drive: Float) {
        val d = 1.0 + drive.coerceIn(0f, 1f) * 5.5
        val norm = 1.0 / tanh(d)
        for (i in left.indices) {
            left[i] = (tanh(left[i] * d) * norm).toFloat()
            right[i] = (tanh(right[i] * d) * norm).toFloat()
        }
    }

    private fun applyChorus(left: FloatArray, right: FloatArray, sr: Int, wetMix: Float) {
        val maxDelay = (sr * 0.045).toInt().coerceAtLeast(128)
        val bufL = FloatArray(maxDelay)
        val bufR = FloatArray(maxDelay)
        val wet = wetMix.coerceIn(0f, 0.8f) * 0.5f
        val baseDelay = sr * 0.018
        val depth = sr * 0.004
        val rate = 0.85
        var writeIdx = 0
        for (i in left.indices) {
            bufL[writeIdx] = left[i]
            bufR[writeIdx] = right[i]
            val lfoL = sin(2.0 * PI * rate * i / sr)
            val lfoR = cos(2.0 * PI * rate * i / sr)
            val dL = (baseDelay + lfoL * depth).toInt().coerceIn(1, maxDelay - 1)
            val dR = (baseDelay + lfoR * depth).toInt().coerceIn(1, maxDelay - 1)
            val rIdxL = (writeIdx - dL + maxDelay) % maxDelay
            val rIdxR = (writeIdx - dR + maxDelay) % maxDelay
            left[i] = left[i] * (1f - wet * 0.4f) + bufL[rIdxL] * wet
            right[i] = right[i] * (1f - wet * 0.4f) + bufR[rIdxR] * wet
            writeIdx = (writeIdx + 1) % maxDelay
        }
    }

    private fun applyStereoWidth(left: FloatArray, right: FloatArray, width: Float) {
        val w = width.coerceIn(0f, 2.0f)
        for (i in left.indices) {
            val mid = 0.5f * (left[i] + right[i])
            val side = 0.5f * (left[i] - right[i]) * w
            left[i] = (mid + side).coerceIn(-1.5f, 1.5f)
            right[i] = (mid - side).coerceIn(-1.5f, 1.5f)
        }
    }

    private fun applyCompressor(
        left: FloatArray,
        right: FloatArray,
        sr: Int,
        thresholdDb: Float,
        ratio: Float,
    ) {
        val thresholdLin = 10f.pow(thresholdDb / 20f)
        val r = ratio.coerceAtLeast(1.1f)
        val attackCoeff = exp(-1.0 / (0.008 * sr)).toFloat()
        val releaseCoeff = exp(-1.0 / (0.110 * sr)).toFloat()
        val makeupGain = 10f.pow((abs(thresholdDb) * (1f - 1f / r) * 0.25f) / 20f).coerceAtMost(2.2f)
        var env = 0f
        for (i in left.indices) {
            val level = max(abs(left[i]), abs(right[i]))
            env = if (level > env) {
                attackCoeff * env + (1f - attackCoeff) * level
            } else {
                releaseCoeff * env + (1f - releaseCoeff) * level
            }
            val gain = if (env > thresholdLin) {
                val envDb = 20f * log10(env.toDouble()).toFloat()
                val over = envDb - thresholdDb
                val targetDb = thresholdDb + over / r
                10f.pow((targetDb - envDb) / 20f)
            } else 1f
            left[i] *= gain * makeupGain
            right[i] *= gain * makeupGain
        }
    }

    private fun applyDelay(
        left: FloatArray,
        right: FloatArray,
        sr: Int,
        delayMs: Float,
        feedback: Float,
        wetMix: Float,
    ) {
        val delaySamples = ((delayMs.coerceIn(40f, 1200f) / 1000f) * sr).toInt()
        if (delaySamples <= 0) return
        val bufL = FloatArray(delaySamples)
        val bufR = FloatArray(delaySamples)
        val fb = feedback.coerceIn(0f, 0.78f)
        val wet = wetMix.coerceIn(0f, 0.85f)
        val dry = 1f - wet * 0.35f
        var idx = 0
        for (i in left.indices) {
            val dL = bufL[idx]
            val dR = bufR[idx]
            val inL = left[i]
            val inR = right[i]
            bufL[idx] = inL + dR * fb
            bufR[idx] = inR + dL * fb
            left[i] = inL * dry + dL * wet
            right[i] = inR * dry + dR * wet
            idx = (idx + 1) % delaySamples
        }
    }

    private fun applyReverb(
        left: FloatArray,
        right: FloatArray,
        sr: Int,
        wetMix: Float,
    ) {
        val scale = sr / 44100.0
        val combDelaysL = intArrayOf(1116, 1188, 1277, 1356).map { max(64, (it * scale).toInt()) }
        val combDelaysR = intArrayOf(1139, 1211, 1300, 1379).map { max(64, (it * scale).toInt()) }
        val apDelays = intArrayOf(225, 556).map { max(32, (it * scale).toInt()) }

        val combsL = combDelaysL.map { FloatArray(it) }
        val combsR = combDelaysR.map { FloatArray(it) }
        val combPosL = IntArray(combsL.size)
        val combPosR = IntArray(combsR.size)
        val apsL = apDelays.map { FloatArray(it) }
        val apsR = apDelays.map { FloatArray(it) }
        val apPosL = IntArray(apsL.size)
        val apPosR = IntArray(apsR.size)

        val fb = 0.78f
        val wet = wetMix.coerceIn(0f, 0.85f) * 0.28f
        val dry = 1f - wetMix.coerceIn(0f, 0.85f) * 0.22f

        for (i in left.indices) {
            val inL = left[i]
            val inR = right[i]
            var accL = 0f
            var accR = 0f
            for (c in combsL.indices) {
                val pL = combPosL[c]
                val outL = combsL[c][pL]
                combsL[c][pL] = inL + outL * fb
                combPosL[c] = (pL + 1) % combsL[c].size
                accL += outL

                val pR = combPosR[c]
                val outR = combsR[c][pR]
                combsR[c][pR] = inR + outR * fb
                combPosR[c] = (pR + 1) % combsR[c].size
                accR += outR
            }
            for (a in apsL.indices) {
                val pL = apPosL[a]
                val bufOutL = apsL[a][pL]
                val nextL = bufOutL - accL * 0.5f
                apsL[a][pL] = accL + bufOutL * 0.5f
                apPosL[a] = (pL + 1) % apsL[a].size
                accL = nextL

                val pR = apPosR[a]
                val bufOutR = apsR[a][pR]
                val nextR = bufOutR - accR * 0.5f
                apsR[a][pR] = accR + bufOutR * 0.5f
                apPosR[a] = (pR + 1) % apsR[a].size
                accR = nextR
            }
            left[i] = inL * dry + accL * wet
            right[i] = inR * dry + accR * wet
        }
    }

    fun applyMasterLimiter(
        left: FloatArray,
        right: FloatArray,
        ceilingDb: Float,
    ): Float {
        val ceilingLin = 10f.pow(ceilingDb.coerceIn(-6f, 0f) / 20f)
        var env = 1f
        var minGain = 1f
        for (i in left.indices) {
            val peak = max(abs(left[i]), abs(right[i]))
            val neededGain = if (peak > ceilingLin) ceilingLin / peak else 1f
            env = if (neededGain < env) neededGain else min(1f, env + 0.0005f)
            if (env < minGain) minGain = env
            left[i] = (left[i] * env).coerceIn(-ceilingLin, ceilingLin)
            right[i] = (right[i] * env).coerceIn(-ceilingLin, ceilingLin)
        }
        return if (minGain < 0.999f) (20f * log10(minGain.toDouble())).toFloat() else 0f
    }

    fun normalizeLoudness(
        left: FloatArray,
        right: FloatArray,
        targetDb: Float,
        isPeakMode: Boolean,
    ) {
        if (left.isEmpty()) return
        val gain = if (isPeakMode) {
            var peak = 1e-6f
            for (i in left.indices) peak = maxOf(peak, abs(left[i]), abs(right[i]))
            10f.pow(targetDb / 20f) / peak
        } else {
            var sumSq = 0.0
            for (i in left.indices) {
                sumSq += 0.5 * (left[i] * left[i] + right[i] * right[i])
            }
            val rms = sqrt(sumSq / left.size).toFloat().coerceAtLeast(1e-6f)
            // Approximate integrated LUFS target with safe peak headroom clamp
            (10f.pow(targetDb / 20f) / rms).coerceAtMost(4.0f)
        }
        for (i in left.indices) {
            left[i] = (left[i] * gain).coerceIn(-1f, 1f)
            right[i] = (right[i] * gain).coerceIn(-1f, 1f)
        }
    }

    fun parseGraphicEqCsv(csv: String): List<Float> {
        val parts = csv.split(",").mapNotNull { it.trim().toFloatOrNull() }
        return if (parts.size == 7) parts else List(7) { 0f }
    }
}
