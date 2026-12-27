package com.zoewave.probase.gotmind.features.tea.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight, zero-dependency audio synthesizer for Quiet Bowl:
 * - Soft "matsukaze" (wind in the pines) kettle simmer loop
 * - Gentle harmonic singing-bowl chime for ritual stage transitions
 */
interface TeaAudioController {
    fun setKettleRunning(running: Boolean)
    fun playChime(isCompletion: Boolean = false)
    fun release()
}

class TeaAudioEngine(
    private val coordinator: com.zoewave.probase.gotmind.data.audio.GotMindAudioCoordinator
) : TeaAudioController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var kettleJob: Job? = null
    private var kettleTrack: AudioTrack? = null
    @Volatile
    private var isKettleActive = false

    init {
        coordinator.registerTeaEngine {
            setKettleRunning(false)
        }
    }

    override fun setKettleRunning(running: Boolean) {
        if (running == isKettleActive) return
        isKettleActive = running
        if (running) {
            coordinator.notifyTeaEngineStarted()
            startKettleLoop()
        } else {
            stopKettleLoop()
            coordinator.notifyEngineStopped(com.zoewave.probase.gotmind.data.audio.AudioEngineType.TEA)
        }
    }

    private fun startKettleLoop() {
        kettleJob?.cancel()
        kettleJob = scope.launch {
            val sampleRate = 22050
            val chunkSize = 2048
            val track = runCatching {
                val minBuffer = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(chunkSize * 2)

                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(minBuffer)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            kettleTrack = track
            val buffer = ShortArray(chunkSize)
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var sampleIndex = 0L

            runCatching {
                track.play()
                while (isActive && isKettleActive) {
                    for (i in 0 until chunkSize) {
                        val white = Random.nextDouble(-1.0, 1.0)
                        // Simple pink-noise filter approximating soft kettle steam
                        b0 = 0.997 * b0 + white * 0.029
                        b1 = 0.985 * b1 + white * 0.032
                        b2 = 0.950 * b2 + white * 0.048
                        val pink = (b0 + b1 + b2 + white * 0.015) * 0.16
                        // Slow breathing swell (~6s cycle)
                        val swell = 0.72 + 0.28 * sin(2.0 * PI * sampleIndex / (sampleRate * 6.0))
                        val sample = (pink * swell * Short.MAX_VALUE * 0.22)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[i] = sample.toShort()
                        sampleIndex++
                    }
                    track.write(buffer, 0, chunkSize)
                }
            }
            runCatching {
                track.stop()
                track.release()
            }
            if (kettleTrack === track) {
                kettleTrack = null
            }
        }
    }

    private fun stopKettleLoop() {
        isKettleActive = false
        kettleJob?.cancel()
        kettleJob = null
        kettleTrack?.let { track ->
            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
        }
        kettleTrack = null
    }

    override fun playChime(isCompletion: Boolean) {
        scope.launch {
            val sampleRate = 22050
            val durationSeconds = if (isCompletion) 2.4 else 1.5
            val numSamples = (sampleRate * durationSeconds).toInt()
            val samples = ShortArray(numSamples)
            val baseFreq = if (isCompletion) 432.0 else 528.0

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val attack = (t / 0.018).coerceAtMost(1.0)
                val decay = exp(-t * if (isCompletion) 1.6 else 2.4)
                val harmonic1 = sin(2.0 * PI * baseFreq * t) * 0.65
                val harmonic2 = sin(2.0 * PI * (baseFreq * 2.0) * t) * 0.22 * exp(-t * 1.4)
                val harmonic3 = sin(2.0 * PI * (baseFreq * 2.98) * t) * 0.10 * exp(-t * 2.8)
                val wave = (harmonic1 + harmonic2 + harmonic3) * attack * decay
                samples[i] = (wave * Short.MAX_VALUE * 0.28)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }

            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                kotlinx.coroutines.delay((durationSeconds * 1000).toLong() + 100L)
                track.stop()
                track.release()
            }
        }
    }

    /** Stops playback only: this is a singleton, so its scope must outlive any one ViewModel. */
    override fun release() {
        setKettleRunning(false)
    }

    internal val canPlay: Boolean get() = scope.isActive
}
