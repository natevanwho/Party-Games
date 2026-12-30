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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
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
    REAL_PASTURE_COW("Pasture Cow Moo"),
    LONG_MEADOW_MOO("Long Meadow Moo"),
    RASPY_BARN_HEIFER("Raspy Barn Cow"),
    DEEP_ANGUS_BULL("Deep Angus Bull"),
    WARM_DAIRY_COW("Warm Dairy Cow"),
    LOWING_HERD_CALF("Lowing Herd Calf"),
    DOUBLE_PASTURE_MOO("Double Pasture Moo")
}

fun selectNextPinkCowMooVariant(
    lastVariant: PinkCowMooVariant? = null,
    randomIndex: (Int) -> Int = { size -> Random.nextInt(size) }
): PinkCowMooVariant {
    val all = PinkCowMooVariant.entries
    val candidates = all.filter { it != lastVariant }.ifEmpty { all }
    val idx = randomIndex(candidates.size).coerceIn(0, candidates.lastIndex)
    return candidates[idx]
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
 * Realistic organic Pink Cow moo synthesizer for Android AudioTrack.
 * Produces 7 distinct bovine voices using LF-style glottal pulse shaping, cycle-to-cycle
 * pitch jitter and shimmer, subharmonic vocal fry, band-passed nasal breath turbulence,
 * 3-formant bovine vocal-tract trajectories, and early barn reflections without external files.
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
        val chosen = selectNextPinkCowMooVariant(lastVariant)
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

    internal fun synthesizeVariantPcm(variant: PinkCowMooVariant): ShortArray {
        return when (variant) {
            PinkCowMooVariant.REAL_PASTURE_COW -> renderOrganicCowPcm(
                durationSec = 1.65,
                f0Start = 106.0,
                f0Peak = 126.0,
                f0End = 86.0,
                f1Open = 410.0,
                f2Open = 840.0,
                f3Hz = 1760.0,
                fryWeight = 0.28,
                breathWeight = 0.14,
                jitterAmount = 0.016,
                midSwell = false,
                closeTail = false,
                seed = 101
            )
            PinkCowMooVariant.LONG_MEADOW_MOO -> renderOrganicCowPcm(
                durationSec = 2.02,
                f0Start = 118.0,
                f0Peak = 146.0,
                f0End = 98.0,
                f1Open = 455.0,
                f2Open = 920.0,
                f3Hz = 1880.0,
                fryWeight = 0.22,
                breathWeight = 0.13,
                jitterAmount = 0.014,
                midSwell = true,
                closeTail = false,
                seed = 202
            )
            PinkCowMooVariant.RASPY_BARN_HEIFER -> renderOrganicCowPcm(
                durationSec = 1.40,
                f0Start = 138.0,
                f0Peak = 166.0,
                f0End = 110.0,
                f1Open = 485.0,
                f2Open = 975.0,
                f3Hz = 1980.0,
                fryWeight = 0.36,
                breathWeight = 0.18,
                jitterAmount = 0.022,
                midSwell = false,
                closeTail = false,
                seed = 303
            )
            PinkCowMooVariant.DEEP_ANGUS_BULL -> renderOrganicCowPcm(
                durationSec = 1.78,
                f0Start = 76.0,
                f0Peak = 92.0,
                f0End = 63.0,
                f1Open = 335.0,
                f2Open = 700.0,
                f3Hz = 1480.0,
                fryWeight = 0.40,
                breathWeight = 0.16,
                jitterAmount = 0.020,
                midSwell = false,
                closeTail = false,
                seed = 404
            )
            PinkCowMooVariant.WARM_DAIRY_COW -> renderOrganicCowPcm(
                durationSec = 1.54,
                f0Start = 112.0,
                f0Peak = 134.0,
                f0End = 92.0,
                f1Open = 425.0,
                f2Open = 860.0,
                f3Hz = 1800.0,
                fryWeight = 0.25,
                breathWeight = 0.14,
                jitterAmount = 0.015,
                midSwell = false,
                closeTail = true,
                seed = 505
            )
            PinkCowMooVariant.LOWING_HERD_CALF -> renderOrganicCowPcm(
                durationSec = 1.18,
                f0Start = 152.0,
                f0Peak = 186.0,
                f0End = 128.0,
                f1Open = 505.0,
                f2Open = 1030.0,
                f3Hz = 2100.0,
                fryWeight = 0.21,
                breathWeight = 0.17,
                jitterAmount = 0.018,
                midSwell = false,
                closeTail = true,
                seed = 606
            )
            PinkCowMooVariant.DOUBLE_PASTURE_MOO -> {
                val first = renderOrganicCowPcm(
                    durationSec = 0.56,
                    f0Start = 104.0,
                    f0Peak = 130.0,
                    f0End = 116.0,
                    f1Open = 395.0,
                    f2Open = 815.0,
                    f3Hz = 1720.0,
                    fryWeight = 0.30,
                    breathWeight = 0.16,
                    jitterAmount = 0.017,
                    midSwell = false,
                    closeTail = true,
                    seed = 707
                )
                val gap = ShortArray((0.18 * sampleRate).roundToInt())
                val second = renderOrganicCowPcm(
                    durationSec = 1.24,
                    f0Start = 114.0,
                    f0Peak = 138.0,
                    f0End = 88.0,
                    f1Open = 420.0,
                    f2Open = 865.0,
                    f3Hz = 1790.0,
                    fryWeight = 0.28,
                    breathWeight = 0.14,
                    jitterAmount = 0.016,
                    midSwell = false,
                    closeTail = false,
                    seed = 708
                )
                first + gap + second
            }
        }
    }

    /**
     * Synthesizes a realistic organic cow moo using:
     * 1) Rounded LF-style glottal pulse with cycle-to-cycle pitch jitter and shimmer
     * 2) Subharmonic vocal-fry throat rattle blended heavily at onset and lazy release
     * 3) Band-passed wet nasal & breath turbulence
     * 4) Three bovine-tract vocal formants (F1/F2/F3) sweeping Mmm -> Aaaauuu -> relaxed hum
     * 5) Faint early-reflection barn/pasture taps
     */
    private fun renderOrganicCowPcm(
        durationSec: Double,
        f0Start: Double,
        f0Peak: Double,
        f0End: Double,
        f1Open: Double,
        f2Open: Double,
        f3Hz: Double,
        fryWeight: Double,
        breathWeight: Double,
        jitterAmount: Double,
        midSwell: Boolean,
        closeTail: Boolean,
        seed: Int
    ): ShortArray {
        val totalSamples = (durationSec * sampleRate).roundToInt().coerceAtLeast(1)
        val dry = DoubleArray(totalSamples)
        val rng = Random(seed)

        var phase = 0.0
        var subPhase = 0.0
        var cycleJitter = 0.0
        var cycleShimmer = 1.0

        // DC-blocker & glottal slope state
        var prevGlot = 0.0
        var glotHp = 0.0

        // Breath turbulence filter state
        var breathLp1 = 0.0
        var breathLp2 = 0.0

        // 3 damped vocal-tract resonators + chest low-pass
        var chestLp = 0.0
        var f1y1 = 0.0
        var f1y2 = 0.0
        var f2y1 = 0.0
        var f2y2 = 0.0
        var f3y1 = 0.0
        var f3y2 = 0.0

        val peakPoint = if (midSwell) 0.34 else 0.25

        for (i in 0 until totalSamples) {
            val u = i.toDouble() / totalSamples
            val t = i.toDouble() / sampleRate

            // Organic lazy pitch arch with slight mid-phrase dip/swell when calling across a field
            var baseF0 = if (u < peakPoint) {
                val p = u / peakPoint
                f0Start + (f0Peak - f0Start) * sin(p * PI * 0.5)
            } else {
                val p = (u - peakPoint) / (1.0 - peakPoint)
                val sag = p.pow(1.28)
                f0Peak + (f0End - f0Peak) * (sag * sag * (3.0 - 2.0 * sag))
            }
            if (midSwell && u > 0.36 && u < 0.78) {
                val s = (u - 0.36) / 0.42
                baseF0 += (f0Peak - f0Start) * 0.35 * sin(s * PI)
            }

            // Irregular slow bovine warble (incommensurate rates) + per-glottal-cycle pitch jitter
            val warble =
                1.8 * sin(2.0 * PI * 2.15 * t + 0.4) +
                    1.2 * sin(2.0 * PI * 3.45 * t + 1.7)
            val instF0 = (baseF0 + warble) * (1.0 + cycleJitter)

            val prevPhase = phase
            phase += (instF0.coerceAtLeast(38.0) / sampleRate)
            if (phase >= 1.0) {
                phase -= 1.0
                cycleJitter = (rng.nextDouble() * 2.0 - 1.0) * jitterAmount
                cycleShimmer = 1.0 - rng.nextDouble() * 0.14
            } else if (prevPhase == 0.0) {
                cycleJitter = (rng.nextDouble() * 2.0 - 1.0) * jitterAmount
            }
            subPhase = (subPhase + (instF0 * 0.5) / sampleRate) % 1.0

            // LF-inspired rounded glottal flow pulse (open phase 0..0.68, gentle return)
            val openEnd = 0.56
            val closeEnd = 0.70
            val glotFlow = when {
                phase < openEnd -> {
                    val x = phase / openEnd
                    sin(x * PI * 0.5).pow(1.45)
                }
                phase < closeEnd -> {
                    val x = (phase - openEnd) / (closeEnd - openEnd)
                    cos(x * PI * 0.5).pow(1.7)
                }
                else -> 0.0
            }
            // Differentiate flow gently to capture crisp glottal closure impulse without sawtooth harshness
            val dGlot = (glotFlow - prevGlot) * 3.8
            prevGlot = glotFlow
            glotHp = 0.985 * glotHp + dGlot

            // Subharmonic vocal-fry throat rattle stronger during nasal attack and lazy tail sag
            val fryCurve = (1.0 - (u / 0.24).coerceIn(0.0, 1.0)) * 0.65 +
                ((u - 0.58) / 0.42).coerceIn(0.0, 1.0) * 0.85 +
                0.28
            val subPulse = if (subPhase < 0.46) sin((subPhase / 0.46) * PI) else -0.25
            val frySignal = subPulse * (0.5 + 0.5 * glotFlow) * fryWeight * fryCurve

            // Turbulent breath & wet nasal air noise modulated subtly by glottal phase
            val white = rng.nextDouble() * 2.0 - 1.0
            breathLp1 += 0.16 * (white - breathLp1)
            breathLp2 += 0.05 * (white - breathLp2)
            val nasalNoise = (breathLp1 - breathLp2) * (0.45 + 0.55 * glotFlow)
            val breathEnvelope =
                ((1.0 - (u / 0.22).coerceIn(0.0, 1.0)) * 0.8 +
                    ((u - 0.65) / 0.35).coerceIn(0.0, 1.0) * 0.6 +
                    0.35)
            val breathSignal = nasalNoise * breathWeight * breathEnvelope * 3.2

            // Blend rounded glottal flow with crisper closure derivative so upper bovine formants project on phone speakers
            val sourceExcitation = ((glotHp * 0.72 + dGlot * 1.15) * cycleShimmer) + frySignal + breathSignal

            // Bovine mouth opening curve: Mmm (closed lips ~0..12%) -> open Aaaauuu -> optional closed hum
            val openUp = ((u - 0.06) / 0.16).coerceIn(0.0, 1.0)
            val closeDown = ((u - 0.74) / 0.26).coerceIn(0.0, 1.0)
            val tailCloseFactor = if (closeTail) 0.76 else 0.32
            val mouthOpen = openUp * (1.0 - tailCloseFactor * closeDown)

            val curF1 = 205.0 + (f1Open - 205.0) * mouthOpen
            val curF2 = 490.0 + (f2Open - 490.0) * mouthOpen
            val curF3 = (f3Hz * 0.82) + (f3Hz * 0.18) * mouthOpen

            // Three formant resonators with wider biological mucosal damping
            val r1 = exp(-PI * 82.0 / sampleRate)
            val a11 = -2.0 * r1 * cos(2.0 * PI * curF1 / sampleRate)
            val f1Out = sourceExcitation - a11 * f1y1 - (r1 * r1) * f1y2
            f1y2 = f1y1
            f1y1 = f1Out

            val r2 = exp(-PI * 124.0 / sampleRate)
            val a21 = -2.0 * r2 * cos(2.0 * PI * curF2 / sampleRate)
            val f2Out = sourceExcitation - a21 * f2y1 - (r2 * r2) * f2y2
            f2y2 = f2y1
            f2y1 = f2Out

            val r3 = exp(-PI * 210.0 / sampleRate)
            val a31 = -2.0 * r3 * cos(2.0 * PI * curF3 / sampleRate)
            val f3Out = sourceExcitation - a31 * f3y1 - (r3 * r3) * f3y2
            f3y2 = f3y1
            f3y1 = f3Out

            // Deep chest warmth low-pass
            chestLp += 0.075 * (sourceExcitation - chestLp)

            // Scale F2 (vowel body) and F3 (nasal projection) above sub-bass F1 so phone speakers deliver full moo loudness
            val tractMix =
                (0.16 * chestLp) +
                    (0.038 * f1Out) +
                    (0.28 * (0.28 + 0.72 * mouthOpen) * f2Out) +
                    (0.42 * (0.24 + 0.76 * mouthOpen) * f3Out) +
                    (0.28 * breathSignal)

            val attack = (u / 0.065).coerceIn(0.0, 1.0)
            val release = ((1.0 - u) / 0.14).coerceIn(0.0, 1.0)
            val env = sin(attack * PI * 0.5) * sin(release * PI * 0.5) * (0.82 + 0.18 * mouthOpen)

            dry[i] = tractMix * env
        }

        // Subtle outdoor barn early reflections (13ms & 29ms taps) + phone-speaker mastering EQ
        // High-pass ~260 Hz clears sub-audible mud that robs headroom; +14 dB peaking EQ @ 1050 Hz lifts cow presence
        val tap1 = (0.013 * sampleRate).roundToInt()
        val tap2 = (0.029 * sampleRate).roundToInt()
        val tailSamples = (0.06 * sampleRate).roundToInt()
        val wet = DoubleArray(totalSamples + tailSamples)

        val hpR = exp(-2.0 * PI * 260.0 / sampleRate)
        var hpX = 0.0
        var hpY = 0.0

        val eqGainDb = 14.0
        val eqA = 10.0.pow(eqGainDb / 40.0)
        val eqW0 = 2.0 * PI * 1050.0 / sampleRate
        val eqAlpha = sin(eqW0) / (2.0 * 0.65)
        val eqCos = cos(eqW0)
        val eqA0 = 1.0 + eqAlpha / eqA
        val b0 = (1.0 + eqAlpha * eqA) / eqA0
        val b1 = (-2.0 * eqCos) / eqA0
        val b2 = (1.0 - eqAlpha * eqA) / eqA0
        val a1 = (-2.0 * eqCos) / eqA0
        val a2 = (1.0 - eqAlpha / eqA) / eqA0
        var x1 = 0.0
        var x2 = 0.0
        var y1 = 0.0
        var y2 = 0.0

        var peak = 1e-6
        for (i in wet.indices) {
            var acc = if (i < totalSamples) dry[i] else 0.0
            if (i >= tap1 && i - tap1 < totalSamples) acc += dry[i - tap1] * 0.14
            if (i >= tap2 && i - tap2 < totalSamples) acc += dry[i - tap2] * 0.08
            val hp = acc - hpX + hpR * hpY
            hpX = acc
            hpY = hp
            val eq = b0 * hp + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1
            x1 = hp
            y2 = y1
            y1 = eq
            wet[i] = eq
            val absEq = abs(eq)
            if (absEq > peak) peak = absEq
        }

        // Soft limiter + gentle 4.5 kHz anti-fizz low-pass + DC removal + safe peak trim for loud clean output
        val lpAlpha = 1.0 - exp(-2.0 * PI * 4500.0 / sampleRate)
        var lpY = 0.0
        val floated = DoubleArray(wet.size)
        var dcSum = 0.0
        for (i in wet.indices) {
            val sat = tanh((wet[i] / peak) * 4.5) * 0.99
            lpY += lpAlpha * (sat - lpY)
            floated[i] = lpY
            dcSum += lpY
        }
        val dc = dcSum / floated.size.coerceAtLeast(1)
        var postPeak = 1e-6
        for (i in floated.indices) {
            val centered = floated[i] - dc
            floated[i] = centered
            val ab = abs(centered)
            if (ab > postPeak) postPeak = ab
        }
        val trim = 0.99 / postPeak
        return ShortArray(floated.size) { i ->
            val shaped = (floated[i] * trim).coerceIn(-0.99, 0.99)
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
        runCatching { track.setVolume(AudioTrack.getMaxVolume()) }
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
