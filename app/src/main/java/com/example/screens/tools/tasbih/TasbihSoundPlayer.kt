package com.example.screens.tools.tasbih

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Low-latency, zero-dependency sound generator for Tasbih counting.
 *
 * Synthesizes two tiny, warm PCM buffers in memory:
 * - A soft wooden/water-drop tap tone (~55 ms)
 * - A gentle two-note harmonic completion chime (~320 ms)
 *
 * Respects device silent/vibrate mode and media volume automatically.
 * Uses a small pool of static [AudioTrack] instances so rapid taps never lag or crash.
 */
class TasbihSoundPlayer(context: Context) {

    private val audioManager: AudioManager? = runCatching {
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()

    private val tapPcm: ShortArray = generateTapPcm()
    private val completePcm: ShortArray = generateCompletePcm()

    private val tapPool: List<AudioTrack> = buildList {
        repeat(TAP_POOL_SIZE) {
            createStaticTrack(tapPcm)?.let(this::add)
        }
    }
    private var nextTapIndex = 0
    private val completeTrack: AudioTrack? = createStaticTrack(completePcm)
    private var released = false

    fun playTap(enabled: Boolean) {
        if (released || !canPlayNow(enabled)) return
        if (tapPool.isEmpty()) return
        val track = tapPool[nextTapIndex % tapPool.size]
        nextTapIndex = (nextTapIndex + 1) % tapPool.size
        playStatic(track, tapPcm)
    }

    fun playComplete(enabled: Boolean) {
        if (released || !canPlayNow(enabled)) return
        val track = completeTrack ?: return
        playStatic(track, completePcm)
    }

    fun release() {
        if (released) return
        released = true
        tapPool.forEach { track ->
            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
        }
        completeTrack?.let { track ->
            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
        }
    }

    private fun canPlayNow(enabled: Boolean): Boolean {
        if (!enabled) return false
        val manager = audioManager ?: return false
        val ringerMode = runCatching { manager.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
        val mediaVolume = runCatching { manager.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        return shouldPlaySound(
            enabled = enabled,
            ringerMode = ringerMode,
            mediaVolume = mediaVolume
        )
    }

    private fun playStatic(track: AudioTrack, pcm: ShortArray) {
        runCatching {
            if (track.state != AudioTrack.STATE_INITIALIZED) return
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.pause()
                track.flush()
            }
            track.reloadStaticData()
            // In case a ROM expects an explicit frame rewind after pause/flush.
            track.setPlaybackHeadPosition(0)
            track.play()
        }
    }

    private fun createStaticTrack(pcm: ShortArray): AudioTrack? {
        return runCatching {
            val byteSize = pcm.size * 2
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE_HZ)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(audioAttributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return@runCatching null
            }
            track.write(pcm, 0, pcm.size)
            track
        }.getOrNull()
    }

    companion object {
        internal const val SAMPLE_RATE_HZ = 44_100
        private const val TAP_POOL_SIZE = 3

        internal fun shouldPlaySound(
            enabled: Boolean,
            ringerMode: Int,
            mediaVolume: Int
        ): Boolean {
            if (!enabled) return false
            if (ringerMode == AudioManager.RINGER_MODE_SILENT ||
                ringerMode == AudioManager.RINGER_MODE_VIBRATE
            ) {
                return false
            }
            return mediaVolume > 0
        }

        /**
         * Generates a soft, rounded water-drop / wooden bead click (~55 ms) at low volume.
         */
        internal fun generateTapPcm(sampleRate: Int = SAMPLE_RATE_HZ): ShortArray {
            val durationMs = 55
            val totalSamples = (sampleRate * durationMs) / 1000
            val out = ShortArray(totalSamples)
            val attackSamples = (sampleRate * 0.004).coerceAtLeast(1.0)
            var phase = 0.0

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate.toDouble()
                val progress = i.toDouble() / totalSamples.toDouble()
                // Gentle downward pitch glide (510 Hz -> 335 Hz) mimics a soft wooden/water tap.
                val freq = 510.0 - 175.0 * progress
                phase += (2.0 * PI * freq) / sampleRate.toDouble()

                val attack = (i.toDouble() / attackSamples).coerceIn(0.0, 1.0)
                val decay = exp(-t * 58.0)
                val envelope = attack * decay

                // Keep peak volume calm and gentle (~22% full scale).
                val sample = (sin(phase) * 0.85 + sin(phase * 2.0) * 0.15) * envelope * 0.22
                out[i] = (sample * Short.MAX_VALUE).roundToInt().coerceIn(
                    Short.MIN_VALUE.toInt(),
                    Short.MAX_VALUE.toInt()
                ).toShort()
            }
            return out
        }

        /**
         * Generates a calm, soft two-note harmonic completion chime (~320 ms).
         */
        internal fun generateCompletePcm(sampleRate: Int = SAMPLE_RATE_HZ): ShortArray {
            val durationMs = 320
            val totalSamples = (sampleRate * durationMs) / 1000
            val out = ShortArray(totalSamples)
            val secondNoteStart = (sampleRate * 0.095).toInt()
            val attackSamples = (sampleRate * 0.010).coerceAtLeast(1.0)

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate.toDouble()
                val firstAttack = (i.toDouble() / attackSamples).coerceIn(0.0, 1.0)
                val firstEnv = firstAttack * exp(-t * 11.5)
                val firstWave = sin(2.0 * PI * 523.25 * t) * firstEnv * 0.55 // C5

                val secondWave = if (i >= secondNoteStart) {
                    val t2 = (i - secondNoteStart).toDouble() / sampleRate.toDouble()
                    val secondAttack = ((i - secondNoteStart).toDouble() / attackSamples).coerceIn(0.0, 1.0)
                    val secondEnv = secondAttack * exp(-t2 * 9.5)
                    sin(2.0 * PI * 659.25 * t2) * secondEnv * 0.65 // E5
                } else {
                    0.0
                }

                // Soft overall amplitude (~24% full scale).
                val sample = (firstWave + secondWave) * 0.24
                out[i] = (sample * Short.MAX_VALUE).roundToInt().coerceIn(
                    Short.MIN_VALUE.toInt(),
                    Short.MAX_VALUE.toInt()
                ).toShort()
            }
            return out
        }
    }
}
