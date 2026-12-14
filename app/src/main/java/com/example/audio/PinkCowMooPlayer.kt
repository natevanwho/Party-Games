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

enum class PinkCowMooCategory {
    FUNNY_DIGITAL,
    REALISTIC_ORGANIC
}

enum class PinkCowMooStyle(
    val wireValue: String,
    val label: String,
    val description: String
) {
    MIXED(
        wireValue = "mixed",
        label = "Mixed",
        description = "Randomly mixes realistic cows and funny digital moos"
    ),
    REALISTIC(
        wireValue = "realistic",
        label = "Realistic",
        description = "Organic throaty pasture & barn cow moos only"
    ),
    DIGITAL(
        wireValue = "digital",
        label = "Digital",
        description = "Goofy cartoon synth cow moos only"
    );

    companion object {
        fun fromWire(value: String?): PinkCowMooStyle =
            entries.firstOrNull { it.wireValue.equals(value?.trim(), ignoreCase = true) } ?: MIXED
    }
}

enum class PinkCowMooVariant(
    val label: String,
    val category: PinkCowMooCategory
) {
    CLASSIC_BARN("Classic Barn Moo", PinkCowMooCategory.FUNNY_DIGITAL),
    DRAMATIC_DIVA("Dramatic Diva Moo", PinkCowMooCategory.FUNNY_DIGITAL),
    SQUEAKY_CALF("Squeaky Calf Moo", PinkCowMooCategory.FUNNY_DIGITAL),
    DOUBLE_MOO("Double Moo-Moo", PinkCowMooCategory.FUNNY_DIGITAL),
    GRUMPY_BULL("Grumpy Bull Moo", PinkCowMooCategory.FUNNY_DIGITAL),
    REAL_PASTURE_COW("Pasture Cow Moo", PinkCowMooCategory.REALISTIC_ORGANIC),
    LONG_MEADOW_MOO("Long Meadow Moo", PinkCowMooCategory.REALISTIC_ORGANIC),
    RASPY_BARN_HEIFER("Raspy Barn Cow", PinkCowMooCategory.REALISTIC_ORGANIC),
    DEEP_ANGUS_BULL("Deep Angus Bull", PinkCowMooCategory.REALISTIC_ORGANIC)
}

fun selectPinkCowMooCandidates(
    style: PinkCowMooStyle,
    lastVariant: PinkCowMooVariant? = null
): List<PinkCowMooVariant> {
    val pool = when (style) {
        PinkCowMooStyle.MIXED -> PinkCowMooVariant.entries
        PinkCowMooStyle.REALISTIC -> PinkCowMooVariant.entries.filter {
            it.category == PinkCowMooCategory.REALISTIC_ORGANIC
        }
        PinkCowMooStyle.DIGITAL -> PinkCowMooVariant.entries.filter {
            it.category == PinkCowMooCategory.FUNNY_DIGITAL
        }
    }
    val nonRepeating = pool.filter { it != lastVariant }
    return nonRepeating.ifEmpty { pool }
}

object PinkCowSoundPreferences {
    private const val PREFS_NAME = "party_games_prefs"
    private const val KEY_PINK_COW_MOO_ENABLED = "pink_cow_moo_enabled"
    private const val KEY_PINK_COW_MOO_STYLE = "pink_cow_moo_style"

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

    fun getMooStyle(context: Context): PinkCowMooStyle {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PINK_COW_MOO_STYLE, PinkCowMooStyle.MIXED.wireValue)
        return PinkCowMooStyle.fromWire(raw)
    }

    fun setMooStyle(context: Context, style: PinkCowMooStyle) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PINK_COW_MOO_STYLE, style.wireValue)
            .apply()
    }
}

/**
 * Dual-engine Pink Cow moo generator for Android AudioTrack:
 * - Preserves the 5 comedic digital formant-synth variants.
 * - Adds 4 realistic organic cow voices using glottal pulse shaping, cycle-to-cycle jitter/shimmer,
 *   subharmonic vocal fry, band-passed nasal breath turbulence, 3-formant bovine vocal-tract curves,
 *   and early-reflection barn airiness without external audio files.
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
        styleOverride: PinkCowMooStyle? = null,
        onStarted: ((PinkCowMooVariant) -> Unit)? = null
    ): PinkCowMooVariant {
        val style = styleOverride ?: context?.let(PinkCowSoundPreferences::getMooStyle) ?: PinkCowMooStyle.MIXED
        val candidates = selectPinkCowMooCandidates(style, lastVariant)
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

    internal fun synthesizeVariantPcm(variant: PinkCowMooVariant): ShortArray {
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
                seed = 404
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
        val peak = raw.maxOfOrNull { abs(it) }?.coerceAtLeast(1e-6) ?: 1.0
        return ShortArray(totalSamples) { i ->
            val norm = (raw[i] / peak) * drive
            val shaped = tanh(norm) * 0.96
            (shaped * Short.MAX_VALUE).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /**
     * Synthesizes a realistic organic cow moo using:
     * 1) Rounded LF-style glottal pulse with cycle-to-cycle pitch jitter and shimmer
     * 2) Subharmonic vocal-fry throat rattle blended heavily at onset and lazy release
     * 3) Band-passed wet nasal & breath turbulence
     * 4) Three bovine-tract vocal formants (F1/F2/F3) sweeping Mmm -> Aaaauuu -> relaxed sigh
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

            val sourceExcitation = (glotHp * cycleShimmer) + frySignal + breathSignal

            // Bovine mouth opening curve: Mmm (closed lips ~0..12%) -> open Aaaauuu -> soft taper
            val openUp = ((u - 0.07) / 0.17).coerceIn(0.0, 1.0)
            val closeDown = ((u - 0.72) / 0.28).coerceIn(0.0, 1.0)
            val mouthOpen = openUp * (1.0 - 0.32 * closeDown)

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

            val tractMix =
                (0.40 * chestLp) +
                    (0.052 * f1Out) +
                    (0.022 * mouthOpen * f2Out) +
                    (0.008 * mouthOpen * f3Out) +
                    (0.18 * breathSignal)

            val attack = (u / 0.09).coerceIn(0.0, 1.0)
            val release = ((1.0 - u) / 0.18).coerceIn(0.0, 1.0)
            val env = sin(attack * PI * 0.5) * sin(release * PI * 0.5) * (0.76 + 0.24 * mouthOpen)

            dry[i] = tractMix * env
        }

        // Subtle outdoor barn early reflections (13ms & 29ms taps) so it breathes in space
        val tap1 = (0.013 * sampleRate).roundToInt()
        val tap2 = (0.029 * sampleRate).roundToInt()
        val tailSamples = (0.06 * sampleRate).roundToInt()
        val wet = DoubleArray(totalSamples + tailSamples)
        for (i in wet.indices) {
            var acc = if (i < totalSamples) dry[i] else 0.0
            if (i >= tap1 && i - tap1 < totalSamples) acc += dry[i - tap1] * 0.14
            if (i >= tap2 && i - tap2 < totalSamples) acc += dry[i - tap2] * 0.08
            wet[i] = acc
        }

        val peak = wet.maxOfOrNull { abs(it) }?.coerceAtLeast(1e-6) ?: 1.0
        return ShortArray(wet.size) { i ->
            val norm = (wet[i] / peak) * 1.75
            val shaped = tanh(norm) * 0.95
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
