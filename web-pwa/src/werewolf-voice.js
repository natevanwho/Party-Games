import { loadCachedVoiceClip, saveCachedVoiceClip } from "./storage.js";

export const GEMINI_TTS_MODEL = "gemini-3.1-flash-tts-preview";
export const GEMINI_TTS_VOICE = "Charon";
export const GEMINI_AI_STUDIO_URL = "https://aistudio.google.com/apikey";
export const DEFAULT_PCM_SAMPLE_RATE = 24000;
export const DEFAULT_SPEECH_PITCH = 1.0;
export const DEFAULT_SPEECH_RATE = 0.97;
const SYNTHESIS_TIMEOUT_MS = 20000;
const PREWARM_PACE_MS = 350;
const RATE_LIMIT_COOLDOWN_MS = 60000;
const WEBKIT_SPEAK_SETTLE_MS = 60;

// Legacy Mac/iOS novelty & Eloquence voices that sound noticeably robotic
const ROBOTIC_NOVELTY_VOICE_RE =
  /\b(fred|reed|rocko|albert|bahh|bells|boing|bubbles|cellos|deranged|good news|bad news|hysterical|jester|junior|kathy|organ|princess|ralph|superstar|trinoids|whisper|wobble|zarvox|eddy|flo|grandma|grandpa|sandy|shelley)\b/i;

const NATURAL_ENHANCED_RE = /\b(premium|enhanced|natural|neural|siri|wavenet|studio)\b/i;
const NATURAL_PERSONA_RE =
  /\b(daniel|arthur|aaron|oliver|evan|nathan|matthew|alex|nicky|samantha|ava|allison|karen|serena|martha|victoria|zoe|tessa)\b/i;
const MODERN_ENGINE_RE = /\b(google\s+us\s+english|microsoft|apple)\b/i;

export const ONUW_CUE_NIGHT_INTRO =
  "Night falls on the village. Keep your eyes down and pass the device around the circle for your secret night turns.";
export const ONUW_CUE_MORNING_INTRO =
  "Night swaps are complete. Pass the device around the circle once more for final morning checks.";
export const ONUW_CUE_DAWN_WAKE = "Dawn breaks over the village. Everyone, wake up!";
export const ONUW_CUE_VOTE_START = "Discussion is over. Cast your secret votes around the circle.";
export const ONUW_VOICE_TEST_PHRASE = "Night falls on the village.";

const memoryClipCache = new Map();
const inFlightSyntheses = new Map();

let sharedVoiceCtx = null;
let activeSourceNode = null;
let activePlayResolve = null;
let activeVoiceToken = 0;
let prewarmToken = 0;
let rateLimitCooldownUntil = 0;
let speechPrimedByTap = false;
let voicesListenerAttached = false;
let voicesUpdatedCallback = null;

export function getWerewolfVoiceStatusLabel(engineState) {
  switch (engineState) {
    case "CHARON":
      return "Charon Voice";
    case "SYNTHESIZING":
      return "Warming Voice";
    case "NATURAL":
      return "Natural Voice";
    default:
      return "Browser Voice";
  }
}

export function isRoboticNoveltyVoice(voice) {
  const name = String(voice?.name || "").trim();
  if (!name) return false;
  return ROBOTIC_NOVELTY_VOICE_RE.test(name);
}

export function scoreNaturalSpeechVoice(voice) {
  if (!voice) return -10000;
  const name = String(voice.name || "");
  const lang = String(voice.lang || "");
  if (isRoboticNoveltyVoice(voice)) return -1000;

  let score = 0;
  if (NATURAL_ENHANCED_RE.test(name)) score += 120;
  if (NATURAL_PERSONA_RE.test(name)) score += 85;
  if (MODERN_ENGINE_RE.test(name)) score += 60;
  if (/^en[-_](us|gb)/i.test(lang)) score += 30;
  else if (/^en\b/i.test(lang)) score += 18;
  if (voice.localService) score += 14;
  if (voice.default) score += 6;
  return score;
}

export function listNaturalSpeechVoices(voicesOverride = null) {
  let raw = voicesOverride;
  if (!Array.isArray(raw)) {
    if (typeof window === "undefined" || !("speechSynthesis" in window)) return [];
    raw = window.speechSynthesis.getVoices?.() ?? [];
  }
  const english = raw.filter((v) => /^en\b/i.test(String(v?.lang || "")));
  const pool = english.length ? english : raw;
  if (!pool.length) return [];

  const nonNovelty = pool.filter((v) => !isRoboticNoveltyVoice(v));
  const cleanPool = nonNovelty.length ? nonNovelty : pool;

  const seen = new Set();
  return [...cleanPool]
    .sort((a, b) => scoreNaturalSpeechVoice(b) - scoreNaturalSpeechVoice(a))
    .filter((v) => {
      const uri = String(v?.voiceURI || v?.name || "");
      if (!uri || seen.has(uri)) return false;
      seen.add(uri);
      return true;
    })
    .map((v) => {
      const name = String(v.name || "System Voice").trim();
      const lang = String(v.lang || "").trim();
      const shortLang = lang ? lang.replace(/^en[-_]/i, "").toUpperCase() : "";
      const suffix = shortLang && !name.toUpperCase().includes(shortLang) ? ` (${shortLang})` : "";
      return {
        voiceURI: String(v.voiceURI || name),
        name,
        lang,
        localService: Boolean(v.localService),
        label: `${name}${suffix}`
      };
    });
}

export function selectBestSpeechVoice(preferredVoiceURI = "", voicesOverride = null) {
  let raw = voicesOverride;
  if (!Array.isArray(raw)) {
    if (typeof window === "undefined" || !("speechSynthesis" in window)) return null;
    raw = window.speechSynthesis.getVoices?.() ?? [];
  }
  if (!raw.length) return null;

  const targetUri = String(preferredVoiceURI || "").trim();
  if (targetUri) {
    const exact = raw.find((v) => v?.voiceURI === targetUri || v?.name === targetUri);
    if (exact) return exact;
  }

  const english = raw.filter((v) => /^en\b/i.test(String(v?.lang || "")));
  const pool = english.length ? english : raw;
  const nonNovelty = pool.filter((v) => !isRoboticNoveltyVoice(v));
  const candidates = nonNovelty.length ? nonNovelty : pool;

  return [...candidates].sort((a, b) => scoreNaturalSpeechVoice(b) - scoreNaturalSpeechVoice(a))[0] ?? null;
}

export function setWerewolfVoicesUpdatedListener(listener) {
  voicesUpdatedCallback = typeof listener === "function" ? listener : null;
  ensureVoiceListReady();
}

function ensureVoiceListReady() {
  if (typeof window === "undefined" || !("speechSynthesis" in window)) return;
  try {
    window.speechSynthesis.getVoices?.();
    if (!voicesListenerAttached && typeof window.speechSynthesis.addEventListener === "function") {
      voicesListenerAttached = true;
      window.speechSynthesis.addEventListener("voiceschanged", () => {
        voicesUpdatedCallback?.();
      });
    }
  } catch {
    // Ignore SpeechSynthesis event errors
  }
}

export function buildWerewolfPrewarmPhrases(players = []) {
  const ordered = [
    ONUW_CUE_NIGHT_INTRO,
    ONUW_CUE_MORNING_INTRO,
    ONUW_CUE_DAWN_WAKE,
    ONUW_CUE_VOTE_START
  ];
  for (const p of players) {
    const cleanName = typeof p?.name === "string" ? p.name.trim() : "";
    if (cleanName) {
      ordered.push(`Pass the device to ${cleanName}.`);
    }
  }
  return [...new Set(ordered.map((s) => s.trim()).filter(Boolean))];
}

export function decodeBase64ToBytes(base64) {
  const clean = String(base64 || "").replace(/\s+/g, "");
  if (!clean) return new Uint8Array(0);
  if (typeof atob === "function") {
    const bin = atob(clean);
    const out = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) {
      out[i] = bin.charCodeAt(i);
    }
    return out;
  }
  if (typeof Buffer !== "undefined") {
    return new Uint8Array(Buffer.from(clean, "base64"));
  }
  throw new Error("Base64 decoding is unavailable in this environment.");
}

export function decodeGeminiAudioPayload(base64Data, mimeType = "") {
  const bytes = decodeBase64ToBytes(base64Data);
  if (!bytes.length) {
    throw new Error("Gemini TTS returned an empty audio payload.");
  }

  if (
    bytes.length >= 44 &&
    bytes[0] === 0x52 &&
    bytes[1] === 0x49 &&
    bytes[2] === 0x46 &&
    bytes[3] === 0x46
  ) {
    const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
    const parsedRate = view.getUint32(24, true);
    const sampleRate =
      parsedRate >= 8000 && parsedRate <= 96000 ? parsedRate : DEFAULT_PCM_SAMPLE_RATE;

    let offset = 12;
    while (offset + 8 <= bytes.length) {
      const chunkId = String.fromCharCode(
        bytes[offset],
        bytes[offset + 1],
        bytes[offset + 2],
        bytes[offset + 3]
      );
      const chunkSize = Math.max(0, view.getUint32(offset + 4, true));
      if (chunkId === "data") {
        const dataStart = offset + 8;
        const dataEnd = Math.min(bytes.length, dataStart + chunkSize);
        return {
          pcmBytes: bytes.slice(dataStart, dataEnd),
          sampleRate
        };
      }
      offset += 8 + chunkSize + (chunkSize & 1);
    }
    return {
      pcmBytes: bytes.slice(44),
      sampleRate
    };
  }

  const rateMatch = /rate=(\d+)/i.exec(String(mimeType || ""));
  const parsedRate = rateMatch ? Number(rateMatch[1]) : NaN;
  const sampleRate =
    Number.isFinite(parsedRate) && parsedRate >= 8000 && parsedRate <= 96000
      ? parsedRate
      : DEFAULT_PCM_SAMPLE_RATE;

  return {
    pcmBytes: bytes,
    sampleRate
  };
}

export async function computeVoiceCacheKey(text) {
  const normalized = `charon_v1:${String(text || "").trim()}`;
  try {
    if (typeof crypto !== "undefined" && crypto.subtle && typeof TextEncoder !== "undefined") {
      const data = new TextEncoder().encode(normalized);
      const hashBuffer = await crypto.subtle.digest("SHA-256", data);
      return Array.from(new Uint8Array(hashBuffer))
        .map((b) => b.toString(16).padStart(2, "0"))
        .join("");
    }
  } catch {
    // Fallback below for restricted contexts
  }
  let h1 = 0x811c9dc5;
  let h2 = 0x9e3779b9;
  for (let i = 0; i < normalized.length; i++) {
    const ch = normalized.charCodeAt(i);
    h1 ^= ch;
    h1 = Math.imul(h1, 0x01000193);
    h2 ^= ch + i;
    h2 = Math.imul(h2, 0x85ebca6b);
  }
  return `fnv_${(h1 >>> 0).toString(16)}_${(h2 >>> 0).toString(16)}_${normalized.length}`;
}

export function extractGeminiErrorMessage(status, payload) {
  const apiMsg = String(payload?.error?.message || "").trim();
  const apiStatus = String(payload?.error?.status || "").trim();
  if (status === 429 || apiStatus === "RESOURCE_EXHAUSTED") {
    return "Free Gemini rate limit reached briefly—using device natural voice for now.";
  }
  if (status === 400 || status === 401 || status === 403) {
    if (/api[_ ]?key|permission|unauthorized/i.test(apiMsg)) {
      return "API key rejected by Google AI Studio—check the copied key.";
    }
    return apiMsg || "Gemini rejected this key or request—check AI Studio permissions.";
  }
  if (apiMsg) return apiMsg;
  return `Gemini voice request failed (${status || "network error"}).`;
}

function getVoiceAudioContext() {
  if (typeof window === "undefined") return null;
  const Ctx = window.AudioContext || window.webkitAudioContext;
  if (!Ctx) return null;
  if (!sharedVoiceCtx) {
    try {
      sharedVoiceCtx = new Ctx();
    } catch {
      return null;
    }
  }
  return sharedVoiceCtx;
}

export function unlockWerewolfAudio() {
  ensureVoiceListReady();
  const ctx = getVoiceAudioContext();
  if (ctx) {
    try {
      // Synchronously trigger a 1-sample silent buffer inside the user tap so iOS Safari/PWA unlocks Web Audio
      const buffer = ctx.createBuffer(1, 1, 22050);
      const source = ctx.createBufferSource();
      source.buffer = buffer;
      source.connect(ctx.destination);
      source.start(0);
    } catch {
      // Ignore silent buffer failures
    }
    if (ctx.state === "suspended") {
      ctx.resume().catch(() => {});
    }
  }

  // Synchronously prime iOS WebKit SpeechSynthesis queue inside tap gesture
  try {
    if (
      !speechPrimedByTap &&
      typeof window !== "undefined" &&
      "speechSynthesis" in window &&
      typeof SpeechSynthesisUtterance !== "undefined"
    ) {
      speechPrimedByTap = true;
      if (!window.speechSynthesis.speaking && !window.speechSynthesis.pending) {
        const primer = new SpeechSynthesisUtterance(" ");
        primer.volume = 0;
        primer.rate = 1.0;
        primer.pitch = 1.0;
        window.speechSynthesis.speak(primer);
      }
    }
  } catch {
    // Ignore SpeechSynthesis unlock errors
  }
}

export function playWerewolfCueTone(cueKind = "night") {
  const ctx = getVoiceAudioContext();
  if (!ctx) return false;
  if (ctx.state === "suspended") {
    ctx.resume().catch(() => {});
  }
  try {
    const tones = {
      night: [
        { freq: 293.66, start: 0, dur: 0.42, gain: 0.48, type: "triangle" },
        { freq: 220.0, start: 0.16, dur: 0.56, gain: 0.54, type: "sine" }
      ],
      morning: [
        { freq: 329.63, start: 0, dur: 0.24, gain: 0.44, type: "sine" },
        { freq: 415.3, start: 0.12, dur: 0.34, gain: 0.48, type: "sine" }
      ],
      dawn: [
        { freq: 261.63, start: 0, dur: 0.22, gain: 0.42, type: "triangle" },
        { freq: 329.63, start: 0.11, dur: 0.24, gain: 0.46, type: "triangle" },
        { freq: 392.0, start: 0.22, dur: 0.34, gain: 0.52, type: "sine" },
        { freq: 523.25, start: 0.34, dur: 0.48, gain: 0.54, type: "sine" }
      ],
      vote: [
        { freq: 440.0, start: 0, dur: 0.16, gain: 0.48, type: "triangle" },
        { freq: 659.25, start: 0.11, dur: 0.28, gain: 0.50, type: "sine" }
      ],
      preview: [{ freq: 329.63, start: 0, dur: 0.36, gain: 0.46, type: "sine" }]
    }[cueKind] || [{ freq: 329.63, start: 0, dur: 0.3, gain: 0.44, type: "sine" }];

    let outputNode = ctx.destination;
    if (typeof ctx.createDynamicsCompressor === "function") {
      const limiter = ctx.createDynamicsCompressor();
      limiter.threshold.setValueAtTime(-1.5, ctx.currentTime);
      limiter.knee.setValueAtTime(3, ctx.currentTime);
      limiter.ratio.setValueAtTime(16, ctx.currentTime);
      limiter.attack.setValueAtTime(0.002, ctx.currentTime);
      limiter.release.setValueAtTime(0.12, ctx.currentTime);
      limiter.connect(ctx.destination);
      outputNode = limiter;
    }

    const now = ctx.currentTime;
    for (const note of tones) {
      const osc = ctx.createOscillator();
      const amp = ctx.createGain();
      osc.type = note.type;
      osc.frequency.setValueAtTime(note.freq, now + note.start);
      amp.gain.setValueAtTime(0.0001, now + note.start);
      amp.gain.exponentialRampToValueAtTime(note.gain, now + note.start + 0.025);
      amp.gain.exponentialRampToValueAtTime(0.0001, now + note.start + note.dur);
      osc.connect(amp);
      amp.connect(outputNode);
      osc.start(now + note.start);
      osc.stop(now + note.start + note.dur + 0.03);
    }
    return true;
  } catch {
    return false;
  }
}

export function clearVoiceRuntimeState() {
  rateLimitCooldownUntil = 0;
}

function stopActiveWebAudioNode() {
  if (activeSourceNode) {
    try {
      activeSourceNode.onended = null;
      activeSourceNode.stop(0);
    } catch {
      // Already stopped
    }
    try {
      activeSourceNode.disconnect();
    } catch {
      // Ignore disconnect errors
    }
    activeSourceNode = null;
  }
  if (activePlayResolve) {
    const finish = activePlayResolve;
    activePlayResolve = null;
    finish();
  }
}

export function stopWerewolfVoiceAudio() {
  activeVoiceToken += 1;
  stopActiveWebAudioNode();
  try {
    if (typeof window !== "undefined" && "speechSynthesis" in window) {
      if (window.speechSynthesis.speaking || window.speechSynthesis.pending) {
        window.speechSynthesis.cancel();
      }
    }
  } catch {
    // Ignore SpeechSynthesis environment errors
  }
}

export function speakBrowserVoice(
  text,
  { wait = false, token = activeVoiceToken, preferredVoiceURI = "" } = {}
) {
  if (!text) return Promise.resolve();
  if (
    typeof window === "undefined" ||
    !("speechSynthesis" in window) ||
    typeof SpeechSynthesisUtterance === "undefined"
  ) {
    return Promise.resolve();
  }

  ensureVoiceListReady();
  const synth = window.speechSynthesis;
  const hadActiveSpeech = Boolean(synth.speaking || synth.pending);
  if (hadActiveSpeech) {
    try {
      synth.cancel();
    } catch {
      // Ignore cancel error
    }
  }

  const dispatchUtterance = (onDone) => {
    if (token !== activeVoiceToken) {
      onDone?.();
      return;
    }
    try {
      const utterance = new SpeechSynthesisUtterance(text);
      utterance.lang = "en-US";
      utterance.pitch = DEFAULT_SPEECH_PITCH;
      utterance.rate = DEFAULT_SPEECH_RATE;
      utterance.volume = 1.0;
      const chosenVoice = selectBestSpeechVoice(preferredVoiceURI);
      if (chosenVoice) {
        utterance.voice = chosenVoice;
        if (chosenVoice.lang) utterance.lang = chosenVoice.lang;
      }
      if (onDone) {
        utterance.onend = onDone;
        utterance.onerror = onDone;
      }
      synth.speak(utterance);
    } catch {
      onDone?.();
    }
  };

  if (!wait) {
    if (hadActiveSpeech) {
      setTimeout(() => dispatchUtterance(null), WEBKIT_SPEAK_SETTLE_MS);
    } else {
      dispatchUtterance(null);
    }
    return Promise.resolve();
  }

  return new Promise((resolve) => {
    let settled = false;
    const finish = () => {
      if (settled) return;
      settled = true;
      resolve();
    };
    const fallbackMs = Math.max(2200, Math.min(8500, text.length * 75));
    const fallbackTimer = setTimeout(finish, fallbackMs);

    const onSpeechEnd = () => {
      clearTimeout(fallbackTimer);
      finish();
    };

    if (hadActiveSpeech) {
      setTimeout(() => dispatchUtterance(onSpeechEnd), WEBKIT_SPEAK_SETTLE_MS);
    } else {
      dispatchUtterance(onSpeechEnd);
    }
  });
}

async function fetchCharonClipFromGemini(text, apiKey) {
  const cleanKey = String(apiKey || "").trim();
  if (!cleanKey) {
    throw new Error("Paste your Gemini API key first.");
  }

  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), SYNTHESIS_TIMEOUT_MS);
  try {
    const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(
      GEMINI_TTS_MODEL
    )}:generateContent?key=${encodeURIComponent(cleanKey)}`;

    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        contents: [
          {
            role: "user",
            parts: [{ text }]
          }
        ],
        generationConfig: {
          responseModalities: ["AUDIO"],
          speechConfig: {
            voiceConfig: {
              prebuiltVoiceConfig: {
                voiceName: GEMINI_TTS_VOICE
              }
            },
            languageCode: "en-US"
          }
        }
      }),
      signal: controller.signal
    });

    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      const err = new Error(extractGeminiErrorMessage(response.status, data));
      err.status = response.status;
      if (response.status === 429 || data?.error?.status === "RESOURCE_EXHAUSTED") {
        rateLimitCooldownUntil = Date.now() + RATE_LIMIT_COOLDOWN_MS;
      }
      throw err;
    }

    const parts = data?.candidates?.[0]?.content?.parts ?? [];
    const audioPart = parts.find((p) => p?.inlineData?.data);
    if (!audioPart?.inlineData?.data) {
      throw new Error("Gemini TTS returned no audio data for this phrase.");
    }

    return decodeGeminiAudioPayload(audioPart.inlineData.data, audioPart.inlineData.mimeType || "");
  } catch (err) {
    if (err?.name === "AbortError") {
      throw new Error("Gemini voice timed out—using device natural voice.");
    }
    throw err;
  } finally {
    clearTimeout(timeout);
  }
}

async function getOrSynthesizeCharonClip(text, apiKey, { ignoreCooldown = false } = {}) {
  const cleanText = String(text || "").trim();
  if (!cleanText) return null;

  const key = await computeVoiceCacheKey(cleanText);
  if (memoryClipCache.has(key)) {
    return memoryClipCache.get(key);
  }

  if (inFlightSyntheses.has(key)) {
    return inFlightSyntheses.get(key);
  }

  const task = (async () => {
    const cached = await loadCachedVoiceClip(key);
    if (cached?.pcmBytes?.byteLength) {
      memoryClipCache.set(key, cached);
      return cached;
    }

    if (!ignoreCooldown && Date.now() < rateLimitCooldownUntil) {
      const err = new Error("Free Gemini rate limit cooldown active—using device voice.");
      err.status = 429;
      throw err;
    }

    const synthesized = await fetchCharonClipFromGemini(cleanText, apiKey);
    memoryClipCache.set(key, synthesized);
    await saveCachedVoiceClip(key, synthesized);
    return synthesized;
  })();

  inFlightSyntheses.set(key, task);
  try {
    return await task;
  } finally {
    inFlightSyntheses.delete(key);
  }
}

async function playPcmClipWithWebAudio(clip, { wait = false, token = activeVoiceToken } = {}) {
  const ctx = getVoiceAudioContext();
  if (!ctx || !clip?.pcmBytes?.byteLength) {
    throw new Error("Web Audio playback is unavailable.");
  }

  if (ctx.state === "suspended") {
    await ctx.resume();
  }

  if (token !== activeVoiceToken) return;

  const frameCount = Math.floor(clip.pcmBytes.byteLength / 2);
  if (frameCount <= 0) {
    throw new Error("Decoded Gemini audio clip was empty.");
  }

  const sampleRate =
    Number.isFinite(clip.sampleRate) && clip.sampleRate >= 8000 && clip.sampleRate <= 96000
      ? clip.sampleRate
      : DEFAULT_PCM_SAMPLE_RATE;

  const audioBuffer = ctx.createBuffer(1, frameCount, sampleRate);
  const channel = audioBuffer.getChannelData(0);
  const view = new DataView(
    clip.pcmBytes.buffer,
    clip.pcmBytes.byteOffset,
    clip.pcmBytes.byteLength
  );
  let peak = 0;
  for (let i = 0; i < frameCount; i++) {
    const sample = view.getInt16(i * 2, true) / 32768;
    channel[i] = sample;
    const absSample = Math.abs(sample);
    if (absSample > peak) peak = absSample;
  }
  if (peak >= 0.02) {
    const targetDrive = Math.min(3.0, Math.max(1.35, 1.65 / peak));
    for (let i = 0; i < frameCount; i++) {
      channel[i] = Math.tanh(channel[i] * targetDrive) * 0.98;
    }
  }

  stopActiveWebAudioNode();
  if (token !== activeVoiceToken) return;

  const source = ctx.createBufferSource();
  source.buffer = audioBuffer;
  source.connect(ctx.destination);
  activeSourceNode = source;

  const donePromise = new Promise((resolve) => {
    let finished = false;
    const finish = () => {
      if (finished) return;
      finished = true;
      if (activeSourceNode === source) activeSourceNode = null;
      if (activePlayResolve === finish) activePlayResolve = null;
      resolve();
    };
    activePlayResolve = finish;
    source.onended = finish;
    const expectedMs = Math.ceil((frameCount / sampleRate) * 1000) + 1200;
    setTimeout(finish, expectedMs);
    source.start(0);
  });

  if (wait) {
    await donePromise;
  }
}

export async function prewarmWerewolfCharonPhrases(
  phrases,
  { apiKey, enabled, isMuted, onStateChange } = {}
) {
  const cleanKey = String(apiKey || "").trim();
  if (!enabled || !cleanKey || isMuted || !Array.isArray(phrases) || !phrases.length) {
    return;
  }

  const myPrewarm = ++prewarmToken;
  const unique = [...new Set(phrases.map((p) => String(p || "").trim()).filter(Boolean))];
  onStateChange?.("SYNTHESIZING", null);

  for (let i = 0; i < unique.length; i++) {
    if (myPrewarm !== prewarmToken) return;
    const phrase = unique[i];
    try {
      const key = await computeVoiceCacheKey(phrase);
      const alreadyCached = memoryClipCache.has(key) || Boolean(await loadCachedVoiceClip(key));
      await getOrSynthesizeCharonClip(phrase, cleanKey);
      if (!alreadyCached && i < unique.length - 1) {
        await new Promise((r) => setTimeout(r, PREWARM_PACE_MS));
      }
    } catch (err) {
      if (err?.status === 400 || err?.status === 401 || err?.status === 403 || err?.status === 429) {
        onStateChange?.("NATURAL", err.message);
        return;
      }
    }
  }

  if (myPrewarm === prewarmToken) {
    onStateChange?.("CHARON", null);
  }
}

export async function speakWerewolfText(
  text,
  {
    apiKey = "",
    enabled = false,
    isMuted = false,
    wait = false,
    preferredVoiceURI = "",
    cueTone = null,
    onStateChange
  } = {}
) {
  const cleanText = String(text || "").trim();
  if (!cleanText || isMuted) return;

  const myToken = ++activeVoiceToken;
  stopActiveWebAudioNode();

  if (cueTone) {
    playWerewolfCueTone(cueTone);
  }

  const cleanKey = String(apiKey || "").trim();
  if (enabled && cleanKey) {
    try {
      onStateChange?.("SYNTHESIZING", null);
      const clip = await getOrSynthesizeCharonClip(cleanText, cleanKey);
      if (myToken !== activeVoiceToken) return;
      if (clip) {
        onStateChange?.("CHARON", null);
        await playPcmClipWithWebAudio(clip, { wait, token: myToken });
        return;
      }
    } catch (err) {
      if (myToken !== activeVoiceToken) return;
      onStateChange?.("NATURAL", err?.message || "Using device natural voice.");
    }
  } else {
    onStateChange?.("NATURAL", null);
  }

  if (myToken !== activeVoiceToken) return;
  await speakBrowserVoice(cleanText, { wait, token: myToken, preferredVoiceURI });
}

export async function testWerewolfSystemVoice(preferredVoiceURI = "", onStateChange = null) {
  unlockWerewolfAudio();
  const chosen = selectBestSpeechVoice(preferredVoiceURI);
  onStateChange?.("NATURAL", null);
  await speakWerewolfText(ONUW_VOICE_TEST_PHRASE, {
    enabled: false,
    isMuted: false,
    wait: true,
    preferredVoiceURI,
    cueTone: "preview",
    onStateChange
  });
  return {
    ok: true,
    voiceName: chosen?.name || "System Default",
    message: chosen?.name
      ? `Playing "${chosen.name}". (On iPhone, turn off the side Silent switch.)`
      : "Playing device voice. (On iPhone, turn off the side Silent switch.)"
  };
}

export async function testWerewolfCharonVoice(apiKey, onStateChange) {
  const cleanKey = String(apiKey || "").trim();
  if (!cleanKey) {
    return {
      ok: false,
      usedCharon: false,
      message: "Paste your Gemini API key from AI Studio first."
    };
  }

  unlockWerewolfAudio();
  clearVoiceRuntimeState();
  const myToken = ++activeVoiceToken;
  stopActiveWebAudioNode();
  onStateChange?.("SYNTHESIZING", null);

  try {
    const clip = await getOrSynthesizeCharonClip(ONUW_VOICE_TEST_PHRASE, cleanKey, {
      ignoreCooldown: true
    });
    if (myToken !== activeVoiceToken) {
      return { ok: false, usedCharon: false, message: "Test cancelled." };
    }
    onStateChange?.("CHARON", null);
    await playPcmClipWithWebAudio(clip, { wait: true, token: myToken });
    return {
      ok: true,
      usedCharon: true,
      message: "Charon voice ready and cached on this device!"
    };
  } catch (err) {
    const msg = err?.message || "Could not play Gemini Charon—device voice will cover instead.";
    onStateChange?.("NATURAL", msg);
    return {
      ok: false,
      usedCharon: false,
      message: msg
    };
  }
}
