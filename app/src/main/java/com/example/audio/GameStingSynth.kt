package com.example.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Procedural 24 kHz PCM sound-effect synthesizer matching PinkCowMooPlayer's warmth,
 * loudness, room reflections, and capped soft saturation.
 * Every sting renders expressive glides, brass/bell harmonics, filtered noise bursts,
 * and comedic envelopes so results feel lively on phone speakers without external files.
 */
internal object GameStingSynth {
    private const val SAMPLE_RATE = 24_000

    private class SeededRng(seed: Long) {
        private var state = if (seed == 0L) 1L else seed
        fun nextDouble(): Double {
            state = state * 6364136223846793005L + 1442695040888963407L
            val bits = (state ushr 11) and ((1L shl 53) - 1)
            return bits.toDouble() / (1L shl 53).toDouble()
        }
        fun nextSigned(): Double = nextDouble() * 2.0 - 1.0
    }

    fun synthesize(kind: GameStingKind, sampleRate: Int = SAMPLE_RATE): ShortArray {
        val sr = sampleRate.coerceAtLeast(8_000)
        val raw = when (kind) {
            GameStingKind.IMPOSTER_CAUGHT -> renderImposterCaught(sr)
            GameStingKind.IMPOSTER_ESCAPED -> renderImposterEscaped(sr)
            GameStingKind.JUST_ONE_SPARKLE -> renderJustOneSparkle(sr)
            GameStingKind.JUST_ONE_WRONG -> renderJustOneWrong(sr)
            GameStingKind.JUST_ONE_SKIP -> renderJustOneSkip(sr)
            GameStingKind.JUST_ONE_CANCEL -> renderJustOneCancel(sr)
            GameStingKind.AGE_CHILD -> renderAgeChild(sr)
            GameStingKind.AGE_TEEN -> renderAgeTeen(sr)
            GameStingKind.AGE_ADULT -> renderAgeAdult(sr)
            GameStingKind.AGE_SENIOR -> renderAgeSenior(sr)
            GameStingKind.BLANK_SLATE_PAIR -> renderBlankSlatePair(sr)
            GameStingKind.BLANK_SLATE_MATCH -> renderBlankSlateMatch(sr)
            GameStingKind.BLANK_SLATE_MISS -> renderBlankSlateMiss(sr)
            GameStingKind.HERD_WIN_ROUND -> renderHerdWinRound(sr)
            GameStingKind.GAME_OVER_FANFARE -> renderGameOverFanfare(sr)
        }
        return finishWithReflectionsAndSaturation(raw, sr)
    }

    private fun mixTone(
        buf: DoubleArray,
        sr: Int,
        startSec: Double,
        durationSec: Double,
        freqStart: Double,
        freqEnd: Double = freqStart,
        amp: Double = 0.4,
        timbre: String = "bell",
        attackSec: Double = 0.012,
        decayRate: Double = 4.2,
        vibratoHz: Double = 0.0,
        vibratoDepth: Double = 0.0
    ) {
        val startIdx = (startSec * sr).roundToInt()
        val count = (durationSec * sr).roundToInt().coerceAtLeast(1)
        val attackSamples = (attackSec * sr).roundToInt().coerceAtLeast(1)
        var phase = 0.0
        for (i in 0 until count) {
            val idx = startIdx + i
            if (idx !in buf.indices) break
            val u = i.toDouble() / count
            val t = i.toDouble() / sr
            val baseFreq = freqStart * (freqEnd / freqStart).pow(u)
            val vib = if (vibratoHz > 0.0 && vibratoDepth > 0.0) {
                1.0 + vibratoDepth * sin(2.0 * PI * vibratoHz * t) * (u * 1.4).coerceIn(0.0, 1.0)
            } else {
                1.0
            }
            phase += (baseFreq * vib) / sr
            val p = phase - phase.toLong()
            val sample = when (timbre) {
                "brass" -> {
                    val f1 = sin(2.0 * PI * p)
                    val f2 = sin(4.0 * PI * p) * 0.55
                    val f3 = sin(6.0 * PI * p) * 0.34
                    val f4 = sin(8.0 * PI * p) * 0.18
                    val f5 = sin(10.0 * PI * p) * 0.09
                    (f1 + f2 + f3 + f4 + f5) * 0.58
                }
                "muted_brass" -> {
                    val f1 = sin(2.0 * PI * p) * 0.85
                    val f2 = sin(4.0 * PI * p) * 0.68
                    val f3 = sin(6.0 * PI * p) * 0.42
                    val f4 = sin(8.0 * PI * p) * 0.15
                    tanh((f1 + f2 + f3 + f4) * 0.95) * 0.68
                }
                "siren" -> {
                    sin(2.0 * PI * p) * 0.72 +
                        sin(4.0 * PI * p) * 0.28 +
                        sin(6.0 * PI * p) * 0.14
                }
                "whistle" -> {
                    sin(2.0 * PI * p) * 0.90 + sin(4.0 * PI * p) * 0.12
                }
                "xylophone" -> {
                    val envOvertone = exp(-14.0 * u)
                    sin(2.0 * PI * p) * 0.78 +
                        sin(2.0 * PI * 3.0 * p) * 0.24 * envOvertone +
                        sin(2.0 * PI * 4.0 * p) * 0.10 * envOvertone
                }
                "cowbell" -> {
                    val sq1 = if (p < 0.5) 1.0 else -1.0
                    val p2 = (phase * 1.483) % 1.0
                    val sq2 = if (p2 < 0.5) 1.0 else -1.0
                    (sq1 * 0.5 + sq2 * 0.5) * 0.55 + sin(2.0 * PI * p) * 0.22
                }
                "buzzer" -> {
                    val saw = 2.0 * p - 1.0
                    val sub = sin(PI * p)
                    tanh((saw * 0.75 + sub * 0.35) * 1.8) * 0.62
                }
                else -> { // bell / chime
                    val overtoneFade = exp(-8.0 * u)
                    sin(2.0 * PI * p) * 0.74 +
                        sin(4.0 * PI * p) * 0.22 * overtoneFade +
                        sin(2.0 * PI * 2.756 * p) * 0.16 * exp(-10.0 * u)
                }
            }
            val attack = if (i < attackSamples) sin((i.toDouble() / attackSamples) * PI * 0.5) else 1.0
            val release = if (u > 0.86) sin(((1.0 - u) / 0.14).coerceIn(0.0, 1.0) * PI * 0.5) else 1.0
            val decay = exp(-decayRate * u)
            buf[idx] += sample * amp * attack * release * decay
        }
    }

    private fun mixNoiseBurst(
        buf: DoubleArray,
        sr: Int,
        startSec: Double,
        durationSec: Double,
        amp: Double,
        bandLowAlpha: Double,
        bandHighAlpha: Double,
        decayRate: Double = 6.5,
        seed: Long = 101L
    ) {
        val rng = SeededRng(seed)
        val startIdx = (startSec * sr).roundToInt()
        val count = (durationSec * sr).roundToInt().coerceAtLeast(1)
        var lpFast = 0.0
        var lpSlow = 0.0
        for (i in 0 until count) {
            val idx = startIdx + i
            if (idx !in buf.indices) break
            val u = i.toDouble() / count
            val white = rng.nextSigned()
            lpFast += bandHighAlpha * (white - lpFast)
            lpSlow += bandLowAlpha * (white - lpSlow)
            val bp = lpFast - lpSlow
            val env = sin((u / 0.08).coerceIn(0.0, 1.0) * PI * 0.5) * exp(-decayRate * u)
            buf[idx] += bp * amp * env
        }
    }

    private fun renderImposterCaught(sr: Int): DoubleArray {
        val buf = DoubleArray((1.32 * sr).roundToInt())
        // Playful police siren "wee-woo" chirp
        mixTone(buf, sr, 0.00, 0.14, 620.0, 980.0, amp = 0.34, timbre = "siren", decayRate = 1.4)
        mixTone(buf, sr, 0.14, 0.15, 980.0, 640.0, amp = 0.34, timbre = "siren", decayRate = 1.6)
        // Gavel / jail-door thud
        mixTone(buf, sr, 0.28, 0.18, 155.0, 52.0, amp = 0.55, timbre = "brass", attackSec = 0.004, decayRate = 8.5)
        mixNoiseBurst(buf, sr, 0.28, 0.09, amp = 0.42, bandLowAlpha = 0.05, bandHighAlpha = 0.35, decayRate = 12.0, seed = 11L)
        // Victory brass fanfare (C5 - E5 - G5 -> big C6 chord)
        mixTone(buf, sr, 0.40, 0.12, 523.25, amp = 0.42, timbre = "brass", decayRate = 2.8)
        mixTone(buf, sr, 0.50, 0.12, 659.25, amp = 0.44, timbre = "brass", decayRate = 2.8)
        mixTone(buf, sr, 0.60, 0.14, 783.99, amp = 0.46, timbre = "brass", decayRate = 2.4)
        mixTone(buf, sr, 0.72, 0.56, 1046.50, amp = 0.42, timbre = "brass", decayRate = 2.3, vibratoHz = 5.5, vibratoDepth = 0.006)
        mixTone(buf, sr, 0.72, 0.56, 523.25, amp = 0.28, timbre = "brass", decayRate = 2.5)
        mixTone(buf, sr, 0.72, 0.56, 659.25, amp = 0.26, timbre = "brass", decayRate = 2.5)
        mixTone(buf, sr, 0.72, 0.56, 783.99, amp = 0.26, timbre = "brass", decayRate = 2.5)
        // Sparkle confetti pop
        mixNoiseBurst(buf, sr, 0.72, 0.22, amp = 0.28, bandLowAlpha = 0.35, bandHighAlpha = 0.85, decayRate = 6.5, seed = 12L)
        mixTone(buf, sr, 0.76, 0.32, 1567.98, amp = 0.18, timbre = "bell", decayRate = 5.0)
        mixTone(buf, sr, 0.83, 0.34, 2093.00, amp = 0.16, timbre = "bell", decayRate = 5.2)
        return buf
    }

    private fun renderImposterEscaped(sr: Int): DoubleArray {
        val buf = DoubleArray((1.44 * sr).roundToInt())
        // Classic comedic muted trombone "wah-wah-wah-waaaaaah"
        mixTone(buf, sr, 0.00, 0.23, 311.13, 293.66, amp = 0.48, timbre = "muted_brass", attackSec = 0.025, decayRate = 2.2)
        mixTone(buf, sr, 0.25, 0.23, 293.66, 277.18, amp = 0.48, timbre = "muted_brass", attackSec = 0.025, decayRate = 2.2)
        mixTone(buf, sr, 0.50, 0.23, 277.18, 261.63, amp = 0.50, timbre = "muted_brass", attackSec = 0.025, decayRate = 2.2)
        mixTone(
            buf, sr, 0.75, 0.64,
            261.63, 185.00,
            amp = 0.54,
            timbre = "muted_brass",
            attackSec = 0.03,
            decayRate = 1.6,
            vibratoHz = 5.8,
            vibratoDepth = 0.024
        )
        // Subtle sneaky brush breath on the final slide
        mixNoiseBurst(buf, sr, 0.78, 0.42, amp = 0.12, bandLowAlpha = 0.06, bandHighAlpha = 0.22, decayRate = 3.5, seed = 21L)
        return buf
    }

    private fun renderJustOneSparkle(sr: Int): DoubleArray {
        val buf = DoubleArray((0.94 * sr).roundToInt())
        val notes = doubleArrayOf(587.33, 739.99, 880.0, 1174.66, 1479.98)
        notes.forEachIndexed { idx, freq ->
            mixTone(buf, sr, idx * 0.075, 0.34, freq, amp = 0.32, timbre = "xylophone", attackSec = 0.006, decayRate = 4.5)
        }
        mixTone(buf, sr, 0.34, 0.52, 1174.66, amp = 0.30, timbre = "bell", decayRate = 3.2)
        mixTone(buf, sr, 0.40, 0.52, 1760.00, amp = 0.28, timbre = "bell", decayRate = 3.6)
        mixNoiseBurst(buf, sr, 0.36, 0.22, amp = 0.24, bandLowAlpha = 0.45, bandHighAlpha = 0.90, decayRate = 7.0, seed = 31L)
        return buf
    }

    private fun renderJustOneWrong(sr: Int): DoubleArray {
        val buf = DoubleArray((0.72 * sr).roundToInt())
        // Playful cartoon "bonk-boing / uh-oh!"
        mixTone(buf, sr, 0.00, 0.20, 290.0, 210.0, amp = 0.44, timbre = "buzzer", attackSec = 0.008, decayRate = 4.0)
        mixTone(buf, sr, 0.21, 0.44, 215.0, 128.0, amp = 0.48, timbre = "buzzer", attackSec = 0.01, decayRate = 2.6, vibratoHz = 9.0, vibratoDepth = 0.018)
        mixTone(buf, sr, 0.00, 0.14, 140.0, 95.0, amp = 0.28, timbre = "muted_brass", decayRate = 6.0)
        return buf
    }

    private fun renderJustOneSkip(sr: Int): DoubleArray {
        val buf = DoubleArray((0.40 * sr).roundToInt())
        // Airy card-swipe whoosh + soft tap
        mixNoiseBurst(buf, sr, 0.00, 0.28, amp = 0.48, bandLowAlpha = 0.08, bandHighAlpha = 0.55, decayRate = 4.8, seed = 41L)
        mixTone(buf, sr, 0.02, 0.22, 660.0, 310.0, amp = 0.28, timbre = "whistle", attackSec = 0.02, decayRate = 6.0)
        mixTone(buf, sr, 0.20, 0.10, 340.0, 280.0, amp = 0.22, timbre = "xylophone", attackSec = 0.004, decayRate = 11.0)
        return buf
    }

    private fun renderJustOneCancel(sr: Int): DoubleArray {
        val buf = DoubleArray((0.38 * sr).roundToInt())
        // Crisp dry-erase scratch / record zip downward + thud
        mixTone(buf, sr, 0.00, 0.20, 520.0, 130.0, amp = 0.42, timbre = "buzzer", attackSec = 0.005, decayRate = 5.5)
        mixNoiseBurst(buf, sr, 0.00, 0.18, amp = 0.44, bandLowAlpha = 0.22, bandHighAlpha = 0.72, decayRate = 7.5, seed = 51L)
        mixTone(buf, sr, 0.18, 0.14, 130.0, 72.0, amp = 0.38, timbre = "brass", attackSec = 0.004, decayRate = 9.0)
        return buf
    }

    private fun renderAgeChild(sr: Int): DoubleArray {
        val buf = DoubleArray((0.88 * sr).roundToInt())
        // Bouncy toy xylophone + silly upward slide whistle
        mixTone(buf, sr, 0.00, 0.16, 659.25, amp = 0.36, timbre = "xylophone", attackSec = 0.005, decayRate = 6.0)
        mixTone(buf, sr, 0.08, 0.16, 880.00, amp = 0.36, timbre = "xylophone", attackSec = 0.005, decayRate = 6.0)
        mixTone(buf, sr, 0.16, 0.18, 1046.50, amp = 0.38, timbre = "xylophone", attackSec = 0.005, decayRate = 5.5)
        mixTone(buf, sr, 0.26, 0.42, 720.0, 1850.0, amp = 0.36, timbre = "whistle", attackSec = 0.02, decayRate = 2.6)
        mixTone(buf, sr, 0.62, 0.20, 1567.98, 1318.51, amp = 0.26, timbre = "whistle", attackSec = 0.015, decayRate = 6.0)
        return buf
    }

    private fun renderAgeTeen(sr: Int): DoubleArray {
        val buf = DoubleArray((0.78 * sr).roundToInt())
        // Snappy retro-pop chord pluck + upward glide
        mixTone(buf, sr, 0.00, 0.14, 440.0, amp = 0.36, timbre = "brass", attackSec = 0.006, decayRate = 6.0)
        mixTone(buf, sr, 0.11, 0.14, 587.33, amp = 0.38, timbre = "brass", attackSec = 0.006, decayRate = 6.0)
        mixTone(buf, sr, 0.22, 0.48, 783.99, 880.0, amp = 0.36, timbre = "brass", attackSec = 0.01, decayRate = 3.2)
        mixTone(buf, sr, 0.22, 0.48, 1174.66, 1318.51, amp = 0.22, timbre = "bell", attackSec = 0.01, decayRate = 3.8)
        mixNoiseBurst(buf, sr, 0.00, 0.06, amp = 0.26, bandLowAlpha = 0.3, bandHighAlpha = 0.85, decayRate = 14.0, seed = 61L)
        return buf
    }

    private fun renderAgeAdult(sr: Int): DoubleArray {
        val buf = DoubleArray((0.86 * sr).roundToInt())
        // Warm vibraphone "da-dum!" lounge triad
        mixTone(buf, sr, 0.00, 0.22, 392.00, amp = 0.36, timbre = "bell", attackSec = 0.01, decayRate = 4.2)
        mixTone(buf, sr, 0.16, 0.62, 493.88, amp = 0.34, timbre = "bell", decayRate = 2.8, vibratoHz = 5.0, vibratoDepth = 0.008)
        mixTone(buf, sr, 0.16, 0.62, 587.33, amp = 0.28, timbre = "bell", decayRate = 2.8, vibratoHz = 5.0, vibratoDepth = 0.008)
        mixTone(buf, sr, 0.16, 0.62, 739.99, amp = 0.22, timbre = "bell", decayRate = 3.2, vibratoHz = 5.0, vibratoDepth = 0.008)
        return buf
    }

    private fun renderAgeSenior(sr: Int): DoubleArray {
        val buf = DoubleArray((1.05 * sr).roundToInt())
        // Distinguished grandfather clock "ding-dong" + warm horn sigh
        mixTone(buf, sr, 0.00, 0.38, 392.00, amp = 0.38, timbre = "bell", attackSec = 0.012, decayRate = 2.8)
        mixTone(buf, sr, 0.32, 0.44, 293.66, amp = 0.42, timbre = "bell", attackSec = 0.012, decayRate = 2.6)
        mixTone(buf, sr, 0.60, 0.40, 261.63, 233.08, amp = 0.30, timbre = "muted_brass", attackSec = 0.03, decayRate = 3.0, vibratoHz = 4.8, vibratoDepth = 0.012)
        return buf
    }

    private fun renderBlankSlatePair(sr: Int): DoubleArray {
        val buf = DoubleArray((0.96 * sr).roundToInt())
        // Game-show mind-meld triple ding + shimmer pop
        mixTone(buf, sr, 0.00, 0.26, 987.77, amp = 0.36, timbre = "bell", attackSec = 0.005, decayRate = 4.2)
        mixTone(buf, sr, 0.11, 0.30, 1318.51, amp = 0.38, timbre = "bell", attackSec = 0.005, decayRate = 3.8)
        mixTone(buf, sr, 0.23, 0.64, 1567.98, amp = 0.42, timbre = "bell", attackSec = 0.005, decayRate = 2.8)
        mixTone(buf, sr, 0.23, 0.64, 1975.53, amp = 0.24, timbre = "bell", attackSec = 0.008, decayRate = 3.5)
        mixNoiseBurst(buf, sr, 0.22, 0.22, amp = 0.24, bandLowAlpha = 0.48, bandHighAlpha = 0.92, decayRate = 7.5, seed = 71L)
        return buf
    }

    private fun renderBlankSlateMatch(sr: Int): DoubleArray {
        val buf = DoubleArray((0.52 * sr).roundToInt())
        mixTone(buf, sr, 0.00, 0.22, 659.25, amp = 0.34, timbre = "xylophone", attackSec = 0.006, decayRate = 5.5)
        mixTone(buf, sr, 0.10, 0.36, 880.00, amp = 0.38, timbre = "bell", attackSec = 0.006, decayRate = 4.0)
        return buf
    }

    private fun renderBlankSlateMiss(sr: Int): DoubleArray {
        val buf = DoubleArray((0.44 * sr).roundToInt())
        mixTone(buf, sr, 0.00, 0.14, 310.0, 240.0, amp = 0.34, timbre = "whistle", attackSec = 0.01, decayRate = 6.5)
        mixTone(buf, sr, 0.14, 0.24, 220.0, 150.0, amp = 0.36, timbre = "muted_brass", attackSec = 0.01, decayRate = 5.0)
        return buf
    }

    private fun renderHerdWinRound(sr: Int): DoubleArray {
        val buf = DoubleArray((0.86 * sr).roundToInt())
        // Cheerful loud cowbell "tink-tink-TANK!" + warm full happy triad
        mixTone(buf, sr, 0.00, 0.13, 560.0, amp = 0.56, timbre = "cowbell", attackSec = 0.003, decayRate = 5.5)
        mixTone(buf, sr, 0.11, 0.13, 560.0, amp = 0.60, timbre = "cowbell", attackSec = 0.003, decayRate = 5.5)
        mixTone(buf, sr, 0.23, 0.26, 840.0, amp = 0.66, timbre = "cowbell", attackSec = 0.003, decayRate = 4.2)
        mixTone(buf, sr, 0.30, 0.52, 523.25, amp = 0.42, timbre = "brass", attackSec = 0.010, decayRate = 2.0)
        mixTone(buf, sr, 0.30, 0.52, 659.25, amp = 0.38, timbre = "brass", attackSec = 0.010, decayRate = 2.0)
        mixTone(buf, sr, 0.30, 0.52, 783.99, amp = 0.38, timbre = "brass", attackSec = 0.010, decayRate = 2.0)
        return buf
    }

    private fun renderGameOverFanfare(sr: Int): DoubleArray {
        val buf = DoubleArray((1.50 * sr).roundToInt())
        // Joyful game-show champion fanfare: G4-C5-E5-G5... big C major chord + confetti!
        mixTone(buf, sr, 0.00, 0.14, 392.00, amp = 0.36, timbre = "brass", attackSec = 0.008, decayRate = 3.8)
        mixTone(buf, sr, 0.12, 0.14, 523.25, amp = 0.38, timbre = "brass", attackSec = 0.008, decayRate = 3.8)
        mixTone(buf, sr, 0.24, 0.14, 659.25, amp = 0.40, timbre = "brass", attackSec = 0.008, decayRate = 3.8)
        mixTone(buf, sr, 0.36, 0.20, 783.99, amp = 0.44, timbre = "brass", attackSec = 0.008, decayRate = 2.8)
        mixTone(buf, sr, 0.56, 0.11, 659.25, amp = 0.38, timbre = "brass", attackSec = 0.008, decayRate = 4.5)
        mixTone(buf, sr, 0.68, 0.78, 1046.50, amp = 0.42, timbre = "brass", attackSec = 0.012, decayRate = 2.0, vibratoHz = 5.4, vibratoDepth = 0.006)
        mixTone(buf, sr, 0.68, 0.78, 523.25, amp = 0.28, timbre = "brass", attackSec = 0.012, decayRate = 2.2)
        mixTone(buf, sr, 0.68, 0.78, 659.25, amp = 0.28, timbre = "brass", attackSec = 0.012, decayRate = 2.2)
        mixTone(buf, sr, 0.68, 0.78, 783.99, amp = 0.28, timbre = "brass", attackSec = 0.012, decayRate = 2.2)
        // Sparkling confetti pop
        mixNoiseBurst(buf, sr, 0.68, 0.32, amp = 0.30, bandLowAlpha = 0.35, bandHighAlpha = 0.88, decayRate = 5.5, seed = 81L)
        mixTone(buf, sr, 0.72, 0.42, 1318.51, amp = 0.20, timbre = "bell", decayRate = 4.5)
        mixTone(buf, sr, 0.80, 0.45, 1567.98, amp = 0.18, timbre = "bell", decayRate = 4.5)
        mixTone(buf, sr, 0.88, 0.48, 2093.00, amp = 0.16, timbre = "bell", decayRate = 4.5)
        return buf
    }

    private fun finishWithReflectionsAndSaturation(dry: DoubleArray, sr: Int): ShortArray {
        val tap1 = (0.014 * sr).roundToInt()
        val tap2 = (0.031 * sr).roundToInt()
        val tailSamples = (0.055 * sr).roundToInt()
        val wet = DoubleArray(dry.size + tailSamples)
        var peak = 1e-6
        for (i in wet.indices) {
            var acc = if (i < dry.size) dry[i] else 0.0
            if (i >= tap1 && i - tap1 < dry.size) acc += dry[i - tap1] * 0.13
            if (i >= tap2 && i - tap2 < dry.size) acc += dry[i - tap2] * 0.07
            wet[i] = acc
            val absAcc = abs(acc)
            if (absAcc > peak) peak = absAcc
        }
        return ShortArray(wet.size) { i ->
            val norm = (wet[i] / peak) * 2.45
            val shaped = tanh(norm) * 0.98
            (shaped * Short.MAX_VALUE)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }
}
