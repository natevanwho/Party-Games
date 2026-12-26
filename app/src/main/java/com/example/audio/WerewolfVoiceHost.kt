package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.tanh
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "WerewolfVoiceHost"
private const val GEMINI_TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val CHARON_VOICE_NAME = "Charon"
private const val DEFAULT_SAMPLE_RATE = 24_000
private const val SYNTHESIS_TIMEOUT_MS = 20_000L

enum class VoiceHostEngineState {
    GEMINI_CHARON,
    SYNTHESIZING_CHARON,
    SYSTEM_MALE_FALLBACK
}

private data class PcmClip(
    val pcmBytes: ByteArray,
    val sampleRate: Int
)

class WerewolfVoiceHost(private val context: Context) {

    @OptIn(PublicPreviewAPI::class)
    private val geminiTtsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GEMINI_TTS_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(
                    voice = Voice(CHARON_VOICE_NAME),
                    languageCode = "en-US"
                )
            }
        )
    }

    private val cacheDir: File by lazy {
        File(context.cacheDir, "onuw_charon_tts").apply { mkdirs() }
    }

    private val memoryCache = ConcurrentHashMap<String, PcmClip>()
    private val inFlightMutexes = ConcurrentHashMap<String, Mutex>()

    private val _engineState = MutableStateFlow(VoiceHostEngineState.GEMINI_CHARON)
    val engineState: StateFlow<VoiceHostEngineState> = _engineState.asStateFlow()

    private val _lastErrorMessage = MutableStateFlow<String?>(null)
    val lastErrorMessage: StateFlow<String?> = _lastErrorMessage.asStateFlow()

    @Volatile
    private var activeAudioTrack: AudioTrack? = null

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var ttsReady: Boolean = false

    private val pendingUtterances = ConcurrentHashMap<String, CompletableDeferred<Unit>>()

    private fun initFallbackTts() {
        try {
            val engine = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val instance = tts ?: return@TextToSpeech
                    instance.language = Locale.US
                    val deepVoice = runCatching {
                        instance.voices
                            ?.filter { it.locale.language.equals("en", ignoreCase = true) && !it.isNetworkConnectionRequired }
                            ?.sortedWith(
                                compareByDescending<android.speech.tts.Voice> { voice ->
                                    val name = voice.name.lowercase(Locale.US)
                                    val maleHints = listOf("male", "iom", "iol", "sfg", "tpd", "en-us-x-iol", "en-us-x-iom", "en-us-x-tpd", "en-gb-x-rjs")
                                    if (maleHints.any { it in name }) 2 else 0
                                }.thenByDescending { it.quality }
                            )
                            ?.firstOrNull()
                    }.getOrNull()
                    if (deepVoice != null) {
                        instance.voice = deepVoice
                    }
                    instance.setPitch(0.96f)
                    instance.setSpeechRate(0.95f)
                    ttsReady = true
                }
            }
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (utteranceId != null) {
                        pendingUtterances.remove(utteranceId)?.complete(Unit)
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId != null) {
                        pendingUtterances.remove(utteranceId)?.complete(Unit)
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (utteranceId != null) {
                        pendingUtterances.remove(utteranceId)?.complete(Unit)
                    }
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    if (utteranceId != null) {
                        pendingUtterances.remove(utteranceId)?.complete(Unit)
                    }
                }
            })
            tts = engine
        } catch (e: Exception) {
            Log.w(TAG, "System fallback TTS unavailable", e)
            ttsReady = false
        }
    }

    suspend fun prewarmPhrases(texts: List<String>) = coroutineScope {
        val unique = texts.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val jobs = mutableListOf<Job>()
        for (phrase in unique) {
            jobs += launch(Dispatchers.IO) {
                try {
                    getOrSynthesizeCharonClip(phrase)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Prewarm skipped for phrase due to error: ${e.message}")
                }
            }
        }
        jobs.forEach { it.join() }
    }

    suspend fun speakAndWait(text: String, isMuted: Boolean) {
        val cleanText = text.trim()
        if (cleanText.isEmpty() || isMuted) return

        val clip = try {
            _engineState.value = VoiceHostEngineState.SYNTHESIZING_CHARON
            getOrSynthesizeCharonClip(cleanText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini Charon TTS timed out; falling back to male system voice", e)
            _lastErrorMessage.value = "Gemini voice timed out—using offline male narrator."
            null
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Charon TTS failed; falling back to male system voice", e)
            _lastErrorMessage.value = e.localizedMessage ?: "Gemini voice unavailable offline—using system voice."
            null
        }

        if (clip != null) {
            _engineState.value = VoiceHostEngineState.GEMINI_CHARON
            _lastErrorMessage.value = null
            playPcmClipAndWait(clip)
        } else {
            _engineState.value = VoiceHostEngineState.SYSTEM_MALE_FALLBACK
            speakFallbackAndWait(cleanText)
        }
    }

    fun stop() {
        try {
            activeAudioTrack?.let { track ->
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
                track.flush()
                track.stop()
            }
        } catch (_: Exception) {
        }
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        pendingUtterances.values.forEach { it.complete(Unit) }
        pendingUtterances.clear()
    }

    fun release() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        ttsReady = false
    }

    private suspend fun getOrSynthesizeCharonClip(text: String): PcmClip? {
        val key = sha256("charon_v1:$text")
        memoryCache[key]?.let { return it }

        val lock = inFlightMutexes.getOrPut(key) { Mutex() }
        return lock.withLock {
            memoryCache[key]?.let { return@withLock it }
            readFromDiskCache(key)?.let { diskClip ->
                memoryCache[key] = diskClip
                return@withLock diskClip
            }

            val synthesized = withTimeout(SYNTHESIS_TIMEOUT_MS) {
                val response = geminiTtsModel.generateContent(text)
                val audioPart = response.inlineDataParts.firstOrNull()
                    ?: response.candidates.firstOrNull()?.content?.parts
                        ?.filterIsInstance<com.google.firebase.ai.type.InlineDataPart>()
                        ?.firstOrNull()
                val rawBytes = audioPart?.inlineData
                    ?: throw IllegalStateException("Gemini TTS returned empty audio payload.")
                decodeAudioPayload(rawBytes, audioPart.mimeType)
            }

            memoryCache[key] = synthesized
            writeToDiskCache(key, synthesized)
            synthesized
        }
    }

    private suspend fun playPcmClipAndWait(clip: PcmClip) = withContext(Dispatchers.IO) {
        if (clip.pcmBytes.isEmpty()) return@withContext
        val minBuf = AudioTrack.getMinBufferSize(
            clip.sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        val playbackBytes = boostSpeechPcm(clip.pcmBytes)
        val bufferSize = maxOf(minBuf, playbackBytes.size)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(clip.sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        activeAudioTrack = track
        try {
            val written = track.write(playbackBytes, 0, playbackBytes.size)
            if (written <= 0) {
                throw IllegalStateException("AudioTrack write failed ($written).")
            }
            runCatching { track.setVolume(AudioTrack.getMaxVolume()) }
            val totalFrames = playbackBytes.size / 2
            val expectedDurationMs = ((totalFrames.toDouble() / clip.sampleRate.toDouble()) * 1000.0).toLong()
            track.play()

            var elapsed = 0L
            val stepMs = 60L
            val maxWaitMs = expectedDurationMs + 1200L
            while (elapsed < maxWaitMs) {
                if (track.playState != AudioTrack.PLAYSTATE_PLAYING) break
                if (track.playbackHeadPosition >= totalFrames) break
                delay(stepMs)
                elapsed += stepMs
            }
        } finally {
            activeAudioTrack = null
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.release()
            }
        }
    }

    private suspend fun speakFallbackAndWait(text: String) {
        if (tts == null) {
            initFallbackTts()
        }
        if (!ttsReady) return
        val utteranceId = "onuw_${System.nanoTime()}"
        val deferred = CompletableDeferred<Unit>()
        pendingUtterances[utteranceId] = deferred
        try {
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            val res = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            if (res != TextToSpeech.SUCCESS) {
                pendingUtterances.remove(utteranceId)
                return
            }
            withTimeout(14_000L) {
                deferred.await()
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                pendingUtterances.remove(utteranceId)
            } else {
                pendingUtterances.remove(utteranceId)
                stop()
                throw e
            }
        } catch (_: Exception) {
            pendingUtterances.remove(utteranceId)
        }
    }

    private fun boostSpeechPcm(pcmBytes: ByteArray): ByteArray {
        val sampleCount = pcmBytes.size / 2
        if (sampleCount <= 0) return pcmBytes
        val src = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
        var peak = 0.0
        for (i in 0 until sampleCount) {
            val absSample = abs(src.getShort(i * 2).toDouble()) / 32768.0
            if (absSample > peak) peak = absSample
        }
        if (peak < 0.02) return pcmBytes
        val targetDrive = (1.65 / peak).coerceIn(1.35, 3.0)
        val out = ByteArray(sampleCount * 2)
        val dst = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until sampleCount) {
            val s = src.getShort(i * 2).toDouble() / 32768.0
            val boosted = tanh(s * targetDrive) * 0.98
            val pcm16 = (boosted * Short.MAX_VALUE)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            dst.putShort(i * 2, pcm16)
        }
        return out
    }

    private fun decodeAudioPayload(bytes: ByteArray, mimeType: String): PcmClip {
        if (
            bytes.size >= 44 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        ) {
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val sampleRate = buf.getInt(24).takeIf { it in 8000..96000 } ?: DEFAULT_SAMPLE_RATE
            var offset = 12
            while (offset + 8 <= bytes.size) {
                val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
                val chunkSize = buf.getInt(offset + 4).coerceAtLeast(0)
                if (chunkId == "data") {
                    val dataStart = offset + 8
                    val dataEnd = (dataStart + chunkSize).coerceAtMost(bytes.size)
                    return PcmClip(bytes.copyOfRange(dataStart, dataEnd), sampleRate)
                }
                offset += 8 + chunkSize + (chunkSize and 1)
            }
            return PcmClip(bytes.copyOfRange(44, bytes.size), sampleRate)
        }
        val rateMatch = Regex("rate=(\\d+)").find(mimeType)
        val sampleRate = rateMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?.takeIf { it in 8000..96000 }
            ?: DEFAULT_SAMPLE_RATE
        return PcmClip(bytes, sampleRate)
    }

    private fun readFromDiskCache(key: String): PcmClip? = runCatching {
        val pcmFile = File(cacheDir, "$key.pcm")
        val metaFile = File(cacheDir, "$key.meta")
        if (!pcmFile.exists() || pcmFile.length() <= 0L) return@runCatching null
        val sampleRate = if (metaFile.exists()) {
            metaFile.readText().trim().toIntOrNull() ?: DEFAULT_SAMPLE_RATE
        } else {
            DEFAULT_SAMPLE_RATE
        }
        PcmClip(pcmFile.readBytes(), sampleRate)
    }.getOrNull()

    private fun writeToDiskCache(key: String, clip: PcmClip) {
        runCatching {
            File(cacheDir, "$key.meta").writeText(clip.sampleRate.toString())
            File(cacheDir, "$key.pcm").writeBytes(clip.pcmBytes)
        }.onFailure {
            Log.w(TAG, "Failed writing Charon cache clip", it)
        }
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
