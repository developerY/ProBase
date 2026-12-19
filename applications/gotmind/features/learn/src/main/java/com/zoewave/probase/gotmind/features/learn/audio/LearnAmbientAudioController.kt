package com.zoewave.probase.gotmind.features.learn.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.zoewave.probase.gotmind.data.audio.GotMindAudioCoordinator
import com.zoewave.probase.gotmind.model.learn.LearnSoundscape
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

interface LearnAmbientAudioController {
    fun play(soundscape: LearnSoundscape, scope: CoroutineScope)
    fun stop()
}

@Singleton
class LearnAmbientAudioPlayer @Inject constructor(
    private val coordinator: GotMindAudioCoordinator
) : LearnAmbientAudioController {
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    override fun play(soundscape: LearnSoundscape, scope: CoroutineScope) {
        stop()
        coordinator.notifyZenEngineStarted() // Triggers audio exclusivity across Zen/Tea/Learn
        playJob = scope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val bufferSize = runCatching {
                AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
            }.getOrDefault(4096).coerceAtLeast(2048)

            val track = try {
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
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }

            audioTrack = track
            try {
                track.play()
                val samples = ShortArray(1024)
                var sampleIndex = 0L
                var lp1 = 0.0
                var lp2 = 0.0
                val rng = Random(42)

                while (isActive) {
                    for (i in samples.indices) {
                        val t = sampleIndex.toDouble() / sampleRate
                        val wave = 0.55 + 0.45 * sin(2.0 * PI * soundscape.modulationHz * t)
                        val white = rng.nextDouble() * 2.0 - 1.0
                        val cutoff = when (soundscape.id) {
                            "pine_rain" -> 0.16
                            "night_stillness" -> 0.04
                            else -> 0.075
                        }
                        lp1 += cutoff * (white - lp1)
                        lp2 += cutoff * (lp1 - lp2)
                        val drone = sin(2.0 * PI * soundscape.baseFrequencyHz * t) * 0.14
                        val mixed = when (soundscape.id) {
                            "night_stillness" -> (lp2 * 0.55 + drone * 1.4) * (0.75 + 0.25 * wave)
                            "pine_rain" -> (lp1 * 0.35 + lp2 * 0.45) * (0.85 + 0.15 * wave)
                            else -> lp2 * 1.15 * wave + drone * 0.4
                        }
                        val clamped = (mixed * 11000.0).coerceIn(-28000.0, 28000.0)
                        samples[i] = clamped.toInt().toShort()
                        sampleIndex++
                    }
                    track.write(samples, 0, samples.size)
                }
            } catch (_: Throwable) {
                // Ignore playback stop interruptions
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    override fun stop() {
        playJob?.cancel()
        playJob = null
        audioTrack?.let { track ->
            try {
                track.pause()
                track.flush()
                track.release()
            } catch (_: Throwable) {
            }
        }
        audioTrack = null
    }
}
