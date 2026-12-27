package com.zoewave.probase.gotmind.features.calm.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.zoewave.probase.gotmind.model.calm.SoundscapeId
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

import javax.inject.Inject
import javax.inject.Singleton
import com.zoewave.probase.gotmind.data.audio.GotMindAudioCoordinator
import com.zoewave.probase.gotmind.data.audio.AudioEngineType

/**
 * Real-time procedural PCM audio engine for GotMind Zen.
 * Synthesizes layered nature soundscapes, soft meditation pads, breathing phase cues,
 * and singing-bowl bells locally without external audio dependencies.
 */
@Singleton
class ZenAudioEngine @Inject constructor(
    private val coordinator: GotMindAudioCoordinator
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var ambientJob: Job? = null
    private var chimeJob: Job? = null
    @Volatile private var activeSounds: Set<SoundscapeId> = emptySet()
    @Volatile private var meditationPadActive: Boolean = false
    @Volatile private var isEngineRunning: Boolean = false
    private val sampleRate = 22050

    init {
        coordinator.registerZenEngine {
            stopAmbientStream()
        }
    }

    fun updateAmbientMix(sounds: Set<SoundscapeId>, meditationActive: Boolean, playing: Boolean) {
        activeSounds = sounds
        meditationPadActive = meditationActive
        val shouldRun = playing && (sounds.isNotEmpty() || meditationActive)
        if (shouldRun && !isEngineRunning) {
            coordinator.notifyZenEngineStarted()
            startAmbientStream()
        } else if (!shouldRun && isEngineRunning) {
            stopAmbientStream()
            coordinator.notifyEngineStopped(AudioEngineType.ZEN)
        }
    }

    fun playBreathCue(isInhale: Boolean) {
        val freq = if (isInhale) 432.0 else 324.0
        playToneChime(baseFreq = freq, durationMs = 450, volume = 0.16)
    }

    fun playSingingBowlBell() {
        playToneChime(baseFreq = 528.0, durationMs = 1600, volume = 0.25)
    }

    private fun startAmbientStream() {
        isEngineRunning = true
        ambientJob?.cancel()
        ambientJob = scope.launch {
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuffer * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: run {
                isEngineRunning = false
                return@launch
            }

            try {
                track.play()
                val chunkSamples = 1024
                val buffer = ShortArray(chunkSamples)
                var brown = 0.0
                var rainLp = 0.0
                var streamLp = 0.0
                var breezeLp = 0.0
                var sampleIndex = 0L
                val rng = Random(42)

                while (isActive && isEngineRunning) {
                    val sounds = activeSounds
                    val pad = meditationPadActive

                    for (i in 0 until chunkSamples) {
                        val t = sampleIndex.toDouble() / sampleRate
                        val white = rng.nextDouble() * 2.0 - 1.0
                        brown = (brown + 0.02 * white) / 1.02
                        var mix = 0.0

                        if (SoundscapeId.OCEAN_WAVES in sounds) {
                            // Slow surf swell every ~8 seconds
                            val waveEnv = 0.25 + 0.75 * (0.5 + 0.5 * sin(2.0 * PI * 0.125 * t))
                            mix += brown * 2.2 * waveEnv
                        }
                        if (SoundscapeId.RAIN in sounds) {
                            rainLp = rainLp * 0.75 + white * 0.25
                            val drop = if (rng.nextDouble() < 0.0025) (rng.nextDouble() - 0.5) * 0.45 else 0.0
                            mix += rainLp * 0.35 + drop
                        }
                        if (SoundscapeId.GENTLE_RAINFALL in sounds) {
                            rainLp = rainLp * 0.85 + white * 0.15
                            mix += rainLp * 0.25
                        }
                        if (SoundscapeId.FOREST in sounds) {
                            breezeLp = breezeLp * 0.94 + white * 0.06
                            val breezeEnv = 0.4 + 0.6 * (0.5 + 0.5 * sin(2.0 * PI * 0.09 * t))
                            val distantBird = if (((sampleIndex / sampleRate) % 9L) == 2L) {
                                sin(2.0 * PI * 1480.0 * t) * 0.02 * sin(PI * (t % 1.0))
                            } else 0.0
                            mix += breezeLp * 1.1 * breezeEnv + distantBird
                        }
                        if (SoundscapeId.WATER_STREAM in sounds) {
                            streamLp = streamLp * 0.68 + white * 0.32
                            val ripple = 0.7 + 0.3 * sin(2.0 * PI * 1.6 * t)
                            mix += (streamLp - brown * 0.5) * 0.32 * ripple
                        }
                        if (SoundscapeId.NIGHT_AMBIENCE in sounds) {
                            val cricketGate = 0.5 + 0.5 * sin(2.0 * PI * 0.35 * t)
                            val pulse = sin(2.0 * PI * 3200.0 * t) * (0.5 + 0.5 * sin(2.0 * PI * 14.0 * t)) * 0.015 * cricketGate
                            val nightDrone = sin(2.0 * PI * 110.0 * t) * 0.03
                            mix += brown * 0.45 + pulse + nightDrone
                        }
                        if (pad) {
                            // Warm harmonic meditation drone (174Hz + 261Hz fifth) with slow breath modulation
                            val padEnv = 0.65 + 0.35 * sin(2.0 * PI * 0.1 * t)
                            val tone = (sin(2.0 * PI * 174.0 * t) * 0.08 +
                                    sin(2.0 * PI * 261.0 * t) * 0.045 +
                                    sin(2.0 * PI * 348.0 * t) * 0.02) * padEnv
                            mix += tone
                        }

                        val clamped = (mix * 0.45).coerceIn(-0.95, 0.95)
                        buffer[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                        sampleIndex++
                    }
                    track.write(buffer, 0, chunkSamples)
                }
            } catch (_: Throwable) {
                // Ignore audio hardware interruptions gracefully
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    private fun stopAmbientStream() {
        isEngineRunning = false
        ambientJob?.cancel()
        ambientJob = null
    }

    private fun playToneChime(baseFreq: Double, durationMs: Int, volume: Double) {
        chimeJob?.cancel()
        chimeJob = scope.launch {
            val totalSamples = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(totalSamples)

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val attack = (t / 0.025).coerceAtMost(1.0)
                val decay = exp(-3.5 * t / (durationMs / 1000.0))
                val wave = sin(2.0 * PI * baseFreq * t) * 0.7 +
                        sin(2.0 * PI * (baseFreq * 1.5) * t) * 0.2 +
                        sin(2.0 * PI * (baseFreq * 2.0) * t) * 0.1
                val sample = (wave * attack * decay * volume).coerceIn(-0.95, 0.95)
                buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }

            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes((totalSamples * 2).coerceAtLeast(2048))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, totalSamples)
                track.play()
                kotlinx.coroutines.delay(durationMs.toLong() + 100L)
                track.stop()
                track.release()
            }
        }
    }

    /**
     * Stops all playback. The engine is a process-wide singleton shared by every Zen screen, so
     * its scope must outlive any one ViewModel: cancelling it would silence Zen until restart.
     */
    fun release() {
        stopAmbientStream()
        chimeJob?.cancel()
        coordinator.notifyEngineStopped(AudioEngineType.ZEN)
    }

    internal val canPlay: Boolean get() = scope.isActive
}