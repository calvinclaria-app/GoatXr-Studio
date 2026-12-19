package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext
import kotlin.math.abs

class VocalRecorder {
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _inputLevel = MutableStateFlow(0f)
    val inputLevel: StateFlow<Float> = _inputLevel.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    @Volatile
    private var stopRequested = false

    fun stop() {
        stopRequested = true
    }

    @SuppressLint("MissingPermission")
    suspend fun recordToWav(outputFile: File, sampleRate: Int = 44100): PcmBuffer =
        withContext(Dispatchers.IO) {
            stopRequested = false
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)

            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )

            require(recorder.state == AudioRecord.STATE_INITIALIZED) {
                "Microphone could not be initialized."
            }

            val samples = mutableListOf<Float>()
            val readBuf = ShortArray(minBuf / 2)
            _isRecording.value = true
            _elapsedMs.value = 0L

            try {
                recorder.startRecording()
                val startWall = System.currentTimeMillis()
                while (!stopRequested && coroutineContext.isActive && samples.size < sampleRate * 120) {
                    val read = recorder.read(readBuf, 0, readBuf.size)
                    if (read > 0) {
                        var peak = 0f
                        for (i in 0 until read) {
                            val s = readBuf[i] / 32768f
                            samples.add(s)
                            val a = abs(s)
                            if (a > peak) peak = a
                        }
                        _inputLevel.value = peak
                        _elapsedMs.value = System.currentTimeMillis() - startWall
                    }
                }
            } finally {
                _isRecording.value = false
                _inputLevel.value = 0f
                runCatching {
                    recorder.stop()
                    recorder.release()
                }
            }

            val arr = samples.toFloatArray()
            WavCodec.writeWav(outputFile, arr, arr, sampleRate, 16)
            PcmBuffer(arr, arr, sampleRate)
        }
}
