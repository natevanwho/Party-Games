package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.room.RoomGameType
import com.example.data.room.RoomStateProjection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

enum class RoomChimeType {
    PLAYER_JOINED,
    ACTION_READY,
    ALL_READY,
    ROUND_DONE
}

enum class GameStingKind {
    IMPOSTER_CAUGHT,
    IMPOSTER_ESCAPED,
    JUST_ONE_CANCEL,
    JUST_ONE_SPARKLE,
    JUST_ONE_WRONG,
    JUST_ONE_SKIP,
    AGE_CHILD,
    AGE_TEEN,
    AGE_ADULT,
    AGE_SENIOR,
    BLANK_SLATE_PAIR,
    BLANK_SLATE_MATCH,
    BLANK_SLATE_MISS,
    HERD_WIN_ROUND,
    GAME_OVER_FANFARE
}

object RoomChimePreferences {
    private const val PREFS_NAME = "party_games_prefs"
    private const val KEY_ROOM_CHIMES_ENABLED = "room_chimes_enabled"
    private const val KEY_ROOM_HAPTICS_ENABLED = "room_haptics_enabled"

    fun isEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ROOM_CHIMES_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ROOM_CHIMES_ENABLED, enabled)
            .apply()
    }

    fun isHapticsEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ROOM_HAPTICS_ENABLED, true)

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ROOM_HAPTICS_ENABLED, enabled)
            .apply()
    }
}

fun determineRoomChimeType(
    prev: RoomStateProjection?,
    next: RoomStateProjection?
): RoomChimeType? {
    if (prev == null || next == null || prev.roomCode != next.roomCode) return null

    if (next.status == "LOBBY") {
        return if (prev.status == "LOBBY" && next.seats.size > prev.seats.size) {
            RoomChimeType.PLAYER_JOINED
        } else {
            null
        }
    }

    if (next.gameType == RoomGameType.JUST_ONE && next.justOne != null) {
        val jo = next.justOne
        val prevKey = prev.justOne?.let { "${it.cardNumberInGame}_${it.phase}" } ?: prev.status
        val nextKey = "${jo.cardNumberInGame}_${jo.phase}"
        if (prevKey == nextKey) return null

        return when (jo.phase) {
            "PICK_NUMBER" -> if (jo.isGuesser) RoomChimeType.ACTION_READY else null
            "WRITE_CLUES" -> if (!jo.isGuesser) RoomChimeType.ACTION_READY else null
            "REVIEW_CLUES" -> if (!jo.isGuesser) RoomChimeType.ALL_READY else null
            "GUESS_WORD" -> if (jo.isGuesser || next.isHost) RoomChimeType.ALL_READY else null
            "GAME_OVER" -> RoomChimeType.ROUND_DONE
            else -> null
        }
    }

    if (next.gameType == RoomGameType.ACT_YOUR_AGE && next.actYourAge != null) {
        val aya = next.actYourAge
        val prevKey = prev.actYourAge?.let { "${it.turnNumber}_${it.phase}" } ?: prev.status
        val nextKey = "${aya.turnNumber}_${aya.phase}"
        if (prevKey == nextKey) return null

        return when (aya.phase) {
            "PICK_QUESTIONS" -> RoomChimeType.ACTION_READY
            "QUESTION_READOUT" -> RoomChimeType.ALL_READY
            "SUBMIT_GUESSES" -> if (!aya.isActor) RoomChimeType.ACTION_READY else null
            "TURN_RESULTS" -> RoomChimeType.ALL_READY
            "GAME_OVER" -> RoomChimeType.ROUND_DONE
            else -> null
        }
    }

    if (next.gameType == RoomGameType.HERD_MENTALITY && next.herdMentality != null) {
        val hm = next.herdMentality
        val prevKey = prev.herdMentality?.let { "${it.roundNumber}_${it.phase}" } ?: prev.status
        val nextKey = "${hm.roundNumber}_${hm.phase}"
        if (prevKey == nextKey) return null

        return when (hm.phase) {
            "WRITE_ANSWERS" -> RoomChimeType.ACTION_READY
            "REVIEW_ANSWERS" -> RoomChimeType.ALL_READY
            "ROUND_RESULTS" -> RoomChimeType.ALL_READY
            "GAME_OVER" -> RoomChimeType.ROUND_DONE
            else -> null
        }
    }

    if (next.gameType == RoomGameType.BLANK_SLATE && next.blankSlate != null) {
        val bs = next.blankSlate
        val prevKey = prev.blankSlate?.let { "${it.roundNumber}_${it.phase}" } ?: prev.status
        val nextKey = "${bs.roundNumber}_${bs.phase}"
        if (prevKey == nextKey) return null

        return when (bs.phase) {
            "WRITE_ANSWERS" -> RoomChimeType.ACTION_READY
            "REVIEW_ANSWERS" -> RoomChimeType.ALL_READY
            "ROUND_RESULTS" -> RoomChimeType.ALL_READY
            "GAME_OVER" -> RoomChimeType.ROUND_DONE
            else -> null
        }
    }

    if (next.gameType == RoomGameType.IMPOSTER && next.imposter != null) {
        val imp = next.imposter
        val prevKey = prev.imposter?.let { "${it.roundNumber}_${it.phase}" } ?: prev.status
        val nextKey = "${imp.roundNumber}_${imp.phase}"
        if (prevKey == nextKey) return null

        return when (imp.phase) {
            "ROLE_VIEW" -> RoomChimeType.ACTION_READY
            "DISCUSSION" -> RoomChimeType.ALL_READY
            "VOTING" -> RoomChimeType.ACTION_READY
            "RESULTS" -> RoomChimeType.ROUND_DONE
            else -> null
        }
    }

    return null
}

private data class ChimeNote(
    val freqHz: Double,
    val startOffsetSec: Double,
    val durationSec: Double,
    val amplitude: Double
)

class RoomChimePlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var activeChimeTrack: AudioTrack? = null

    @Volatile
    private var activeStingTrack: AudioTrack? = null

    fun play(type: RoomChimeType) {
        scope.launch {
            val notes = when (type) {
                RoomChimeType.PLAYER_JOINED -> listOf(
                    ChimeNote(587.33, 0.0, 0.14, 0.20)
                )
                RoomChimeType.ACTION_READY -> listOf(
                    ChimeNote(523.25, 0.0, 0.14, 0.22),
                    ChimeNote(659.25, 0.085, 0.20, 0.24)
                )
                RoomChimeType.ALL_READY -> listOf(
                    ChimeNote(587.33, 0.0, 0.13, 0.22),
                    ChimeNote(739.99, 0.08, 0.13, 0.22),
                    ChimeNote(880.00, 0.16, 0.24, 0.25)
                )
                RoomChimeType.ROUND_DONE -> listOf(
                    ChimeNote(523.25, 0.0, 0.14, 0.22),
                    ChimeNote(659.25, 0.09, 0.14, 0.22),
                    ChimeNote(783.99, 0.18, 0.26, 0.25)
                )
            }
            val pcm = synthesizeChimePcm(notes)
            playPcm(pcm, useMediaUsage = false)
        }
    }

    fun playGameSting(kind: GameStingKind) {
        scope.launch {
            val pcm = GameStingSynth.synthesize(kind, sampleRate = 24_000)
            playPcm(pcm, useMediaUsage = true)
        }
    }

    fun triggerHaptic(context: Context, type: RoomChimeType) {
        val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.applicationContext
                .getSystemService(VibratorManager::class.java)
                ?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (!vibrator.hasVibrator()) return

        val timings = when (type) {
            RoomChimeType.PLAYER_JOINED -> longArrayOf(0L, 28L)
            RoomChimeType.ACTION_READY -> longArrayOf(0L, 35L, 65L, 45L)
            RoomChimeType.ALL_READY -> longArrayOf(0L, 30L, 55L, 30L, 55L, 55L)
            RoomChimeType.ROUND_DONE -> longArrayOf(0L, 45L, 65L, 70L)
        }

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        }
    }

    private fun synthesizeChimePcm(
        notes: List<ChimeNote>,
        gainScale: Double = 1.0,
        decayRate: Double = 6.5,
        softLimit: Boolean = false
    ): ShortArray {
        val sampleRate = 24_000
        val totalSec = (notes.maxOfOrNull { it.startOffsetSec + it.durationSec } ?: 0.2) + 0.03
        val totalSamples = (totalSec * sampleRate).roundToInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)

        for (note in notes) {
            val startSample = (note.startOffsetSec * sampleRate).roundToInt()
            val noteSamples = (note.durationSec * sampleRate).roundToInt()
            val attackSamples = (0.014 * sampleRate).roundToInt().coerceAtLeast(1)
            for (i in 0 until noteSamples) {
                val idx = startSample + i
                if (idx !in mix.indices) break
                val t = i.toDouble() / sampleRate
                val phase = (t * note.freqHz) % 1.0
                val triangle = 4.0 * abs(phase - 0.5) - 1.0
                val softFundamental = sin(2.0 * PI * note.freqHz * t)
                val wave = 0.65 * softFundamental + 0.35 * triangle
                val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
                val decay = exp(-decayRate * (i.toDouble() / noteSamples))
                mix[idx] += wave * note.amplitude * attack * decay
            }
        }

        return ShortArray(totalSamples) { i ->
            val shaped = if (softLimit) {
                tanh(mix[i] * gainScale) * 0.98
            } else {
                (mix[i] * gainScale).coerceIn(-0.95, 0.95)
            }
            (shaped * Short.MAX_VALUE).roundToInt().toShort()
        }
    }

    private fun playPcm(samples: ShortArray, useMediaUsage: Boolean = false) {
        stopTrack(isSting = useMediaUsage)
        val byteCount = samples.size * 2
        val usage = if (useMediaUsage) {
            AudioAttributes.USAGE_MEDIA
        } else {
            AudioAttributes.USAGE_ASSISTANCE_SONIFICATION
        }
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(24_000)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteCount.coerceAtLeast(2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return

        val written = track.write(samples, 0, samples.size)
        if (written <= 0) {
            runCatching { track.release() }
            return
        }
        if (useMediaUsage) {
            runCatching { track.setVolume(AudioTrack.getMaxVolume()) }
            activeStingTrack = track
        } else {
            activeChimeTrack = track
        }
        runCatching { track.play() }
    }

    private fun stopTrack(isSting: Boolean) {
        val current = if (isSting) activeStingTrack else activeChimeTrack
        if (isSting) {
            activeStingTrack = null
        } else {
            activeChimeTrack = null
        }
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
        stopTrack(isSting = false)
        stopTrack(isSting = true)
        scope.cancel()
    }
}
