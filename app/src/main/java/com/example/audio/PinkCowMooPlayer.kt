package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

enum class PinkCowMooVariant(val label: String) {
    CLASSIC_BARN("Classic Barn Moo"),
    DRAMATIC_DIVA("Dramatic Diva Moo"),
    SQUEAKY_CALF("Squeaky Calf Moo"),
    DOUBLE_MOO("Double Moo-Moo"),
    GRUMPY_BULL("Grumpy Bull Moo")
}

object PinkCowSoundPreferences {
    private const val PREFS_NAME = "party_games_prefs"
    private const val KEY_PINK_COW_MOO_ENABLED = "pink_cow_moo_enabled"

    fun isMooEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PINK_COW_MOO_ENABLED, true)

    fun setMooEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PINK_COW_MOO_ENABLED, enabled)
            .apply()
    }
}

/**
 * Formant-synthesized loud & funny cow moo generator for Android AudioTrack.
 * Generates 5 distinct cow voices with nasal 'M' onset, resonant 'oo/aw' formants,
 * pitch bend, and vocal vibrato without needing external audio asset files.
 */
class PinkCowMooPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 24_000

    @Volatile
    private var activeTrack: AudioTrack? = null

    private var lastVariant: PinkCowMooVariant? = null

    fun playRandomMoo(
        context: Context? = null,
        hapticsEnabled: Boolean = true,
        onStarted: ((PinkCowMooVariant) -> Unit)? = null
    ): PinkCowMooVariant {
        val candidates = PinkCowMooVariant.entries.filter { it != lastVariant }
        val chosen = candidates[Random.nextInt(candidates.size)]
        lastVariant = chosen
        playMoo(chosen, context, hapticsEnabled)
        onStarted?.invoke(chosen)
        return chosen
    }

    fun playMoo(
        variant: PinkCowMooVariant,
        context: Context? = null,
        hapticsEnabled: Boolean = true
    ) {
        if (context != null && hapticsEnabled) {
            triggerMooHaptic(context)
        }
        scope.launch {
            val pcm = synthesizeVariantPcm(variant)
            playPcmLoud(pcm)
        }
    }

    private fun triggerMooHaptic(context: Context) {
        val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.applicationContext
                .getSystemService(VibratorManager::class.java)
                ?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (!vibrator.hasVibrator()) return

        val timings = longArrayOf(0L, 90L, 60L, 170L)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        }
    }

    private fun synthesizeVariantPcm(variant: PinkCowMooVariant): ShortArray {
        return when (variant) {
            PinkCowMooVariant.CLASSIC_BARN -> renderSingleMoo(
                durationSec = 1.32,
                f0Start = 136.0,
                f0Peak = 172.0,
                f0End = 112.0,
                vibratoRate = 5.4,
                vibratoDepth = 4.2,
                f1Hz = 410.0,
                f2Hz = 860.0,
                drive = 2.2
            )
            PinkCowMooVariant.DRAMATIC_DIVA -> renderSingleMoo(
                durationSec = 1.50,
                f0Start = 148.0,
                f0Peak = 236.0,
                f0End = 118.0,
                vibratoRate = 6.8,
                vibratoDepth = 7.5,
                f1Hz = 480.0,
                f2Hz = 990.0,
                drive = 2.4
            )
            PinkCowMooVariant.SQUEAKY_CALF -> renderSingleMoo(
                durationSec = 0.88,
                f0Start = 235.0,
                f0Peak = 295.0,
                f0End = 198.0,
                vibratoRate = 7.2,
                vibratoDepth = 6.0,
                f1Hz = 560.0,
                f2Hz = 1180.0,
                drive = 2.0
            )
            PinkCowMooVariant.DOUBLE_MOO -> {
                val first = renderSingleMoo(
                    durationSec = 0.44,
                    f0Start = 152.0,
                    f0Peak = 198.0,
                    f0End = 165.0,
                    vibratoRate = 6.0,
                    vibratoDepth = 3.5,
                    f1Hz = 440.0,
                    f2Hz = 920.0,
                    drive = 2.3
                )
                val gap = ShortArray((0.12 * sampleRate).roundToInt())
                val second = renderSingleMoo(
                    durationSec = 0.92,
                    f0Start = 140.0,
                    f0Peak = 186.0,
                    f0End = 108.0,
                    vibratoRate = 5.5,
                    vibratoDepth = 5.5,
                    f1Hz = 415.0,
                    f2Hz = 870.0,
                    drive = 2.3
                )
                first + gap + second
            }
            PinkCowMooVariant.GRUMPY_BULL -> renderSingleMoo(
                durationSec = 1.42,
                f0Start = 96.0,
                f0Peak = 116.0,
                f0End = 78.0,
                vibratoRate = 4.6,
                vibratoDepth = 4.5,
                f1Hz = 340.0,
                f2Hz = 730.0,
                drive = 2.7
            )
        }
    }

    private fun renderSingleMoo(
        durationSec: Double,
        f0Start: Double,
        f0Peak: Double,
        f0End: Double,
        vibratoRate: Double,
        vibratoDepth: Double,
        f1Hz: Double,
        f2Hz: Double,
        drive: Double
    ): ShortArray {
        val totalSamples = (durationSec * sampleRate).roundToInt().coerceAtLeast(1)
        val raw = DoubleArray(totalSamples)

        // Two-pole biquad formant filters for warm vocal 'M -> OOO -> uh' shaping
        var phase = 0.0
        var lpY1 = 0.0
        var f1y1 = 0.0
        var f1y2 = 0.0
        var f2y1 = 0.0
        var f2y2 = 0.0

        val peakPoint = 0.28
        for (i in 0 until totalSamples) {
            val u = i.toDouble() / totalSamples
            val t = i.toDouble() / sampleRate

            // Smooth pitch arch: rise from closed nasal start to peak, then droop at tail
            val baseF0 = if (u < peakPoint) {
                val p = u / peakPoint
                f0Start + (f0Peak - f0Start) * sin(p * PI * 0.5)
            } else {
                val p = (u - peakPoint) / (1.0 - peakPoint)
                f0Peak + (f0End - f0Peak) * (p * p * (3.0 - 2.0 * p))
            }
            val vibRamp = ((u - 0.15) / 0.35).coerceIn(0.0, 1.0)
            val instF0 = baseF0 + vibRamp * vibratoDepth * sin(2.0 * PI * vibratoRate * t)

            phase = (phase + instF0 / sampleRate) % 1.0
            // Rich glottal-like sawtooth + sub-octave buzz
            val saw = 2.0 * phase - 1.0
            val pulse = if (phase < 0.32) 0.55 else -0.30
            val glottal = 0.65 * saw + 0.35 * pulse

            // Mouth opening: nasal 'Mmm' for first 14%, then open 'ooo' vowel
            val mouthOpen = ((u - 0.10) / 0.16).coerceIn(0.0, 1.0)
            val curF1 = 270.0 + (f1Hz - 270.0) * mouthOpen
            val curF2 = 620.0 + (f2Hz - 620.0) * mouthOpen

            // Resonant formant filters (simple damped 2nd-order resonators)
            val r1 = exp(-PI * 75.0 / sampleRate)
            val a11 = -2.0 * r1 * cos(2.0 * PI * curF1 / sampleRate)
            val a12 = r1 * r1
            val f1Out = glottal - a11 * f1y1 - a12 * f1y2
            f1y2 = f1y1
            f1y1 = f1Out

            val r2 = exp(-PI * 110.0 / sampleRate)
            val a21 = -2.0 * r2 * cos(2.0 * PI * curF2 / sampleRate)
            val a22 = r2 * r2
            val f2Out = glottal - a21 * f2y1 - a22 * f2y2
            f2y2 = f2y1
            f2y1 = f2Out

            // Gentle low-pass warm chest tone
            val alpha = 0.12
            lpY1 += alpha * (glottal - lpY1)

            val vowelMix = (0.34 * lpY1) + (0.045 * f1Out) + (0.018 * mouthOpen * f2Out)

            // Envelope: soft attack, full body, natural trailing release
            val attack = (u / 0.06).coerceIn(0.0, 1.0)
            val release = ((1.0 - u) / 0.14).coerceIn(0.0, 1.0)
            val env = attack * release * (0.85 + 0.15 * mouthOpen)

            raw[i] = vowelMix * env
        }

        // Normalize & soft-saturate for loud, unmistakable living-room volume without harsh clipping
        val peak = raw.maxOfOrNull { kotlin.math.abs(it) }?.coerceAtLeast(1e-6) ?: 1.0
        return ShortArray(totalSamples) { i ->
            val norm = (raw[i] / peak) * drive
            val shaped = tanh(norm) * 0.96
            (shaped * Short.MAX_VALUE).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun playPcmLoud(samples: ShortArray) {
        stopActiveTrack()
        val byteCount = samples.size * 2
        val track = runCatching {
            AudioTrack.Builder()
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
                .setBufferSizeInBytes(byteCount.coerceAtLeast(4096))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return

        val written = track.write(samples, 0, samples.size)
        if (written <= 0) {
            runCatching { track.release() }
            return
        }
        activeTrack = track
        runCatching { track.play() }
    }

    private fun stopActiveTrack() {
        val current = activeTrack
        activeTrack = null
        if (current != null) {
            runCatching {
                if (current.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    current.stop()
                }
                current.release()
            }
        }
    }

    fun release() {
        stopActiveTrack()
        scope.cancel()
    }
}
