import { loadCachedVoiceClip, saveCachedVoiceClip } from "./storage.js";

export const GEMINI_TTS_MODEL = "gemini-3.1-flash-tts-preview";
export const GEMINI_TTS_VOICE = "Charon";
export const GEMINI_AI_STUDIO_URL = "https://aistudio.google.com/apikey";
export const DEFAULT_PCM_SAMPLE_RATE = 24000;
const SYNTHESIS_TIMEOUT_MS = 20000;
const PREWARM_PACE_MS = 350;
const RATE_LIMIT_COOLDOWN_MS = 60000;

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

export function getWerewolfVoiceStatusLabel(engineState) {
  switch (engineState) {
    case "CHARON":
      return "Charon Voice";
    case "SYNTHESIZING":
      return "Warming Voice";
    default:
      return "Browser Voice";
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
    return "Free Gemini rate limit reached briefly—using browser male voice for now.";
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
  const ctx = getVoiceAudioContext();
  if (!ctx) return;
  if (ctx.state === "suspended") {
    ctx.resume().catch(() => {});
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
      window.speechSynthesis.cancel();
    }
  } catch {
    // Ignore SpeechSynthesis environment errors
  }
}

function selectMaleSpeechVoice() {
  if (typeof window === "undefined" || !("speechSynthesis" in window)) return null;
  const voices = window.speechSynthesis.getVoices?.() ?? [];
  const english = voices.filter((v) => String(v.lang || "").toLowerCase().startsWith("en"));
  const pool = english.length ? english : voices;
  if (!pool.length) return null;
  const maleHint = /\b(daniel|alex|aaron|arthur|fred|rishi|oliver|george|david|mark|james|thomas|guy|male|reed|rocko)\b/i;
  const femaleHint = /\b(samantha|victoria|karen|moira|tessa|fiona|allison|ava|susan|zira|female|hazel|serena|kate|veena)\b/i;
  return (
    pool.find((v) => maleHint.test(v.name) && !femaleHint.test(v.name)) ||
    pool.find((v) => !femaleHint.test(v.name)) ||
    pool[0]
  );
}

function speakBrowserVoice(text, { wait = false, token = activeVoiceToken } = {}) {
  if (!text) return Promise.resolve();
  if (!wait) {
    try {
      if (typeof window !== "undefined" && "speechSynthesis" in window && typeof SpeechSynthesisUtterance !== "undefined") {
        window.speechSynthesis.cancel();
        const utterance = new SpeechSynthesisUtterance(text);
        utterance.lang = "en-US";
        utterance.pitch = 0.85;
        utterance.rate = 0.92;
        const maleVoice = selectMaleSpeechVoice();
        if (maleVoice) utterance.voice = maleVoice;
        window.speechSynthesis.speak(utterance);
      }
    } catch {
      // Ignore SpeechSynthesis errors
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

    try {
      if (typeof window !== "undefined" && "speechSynthesis" in window && typeof SpeechSynthesisUtterance !== "undefined") {
        window.speechSynthesis.cancel();
        const utterance = new SpeechSynthesisUtterance(text);
        utterance.lang = "en-US";
        utterance.pitch = 0.85;
        utterance.rate = 0.92;
        const maleVoice = selectMaleSpeechVoice();
        if (maleVoice) utterance.voice = maleVoice;
        utterance.onend = () => {
          clearTimeout(fallbackTimer);
          if (token === activeVoiceToken || settled) finish();
          else finish();
        };
        utterance.onerror = () => {
          clearTimeout(fallbackTimer);
          finish();
        };
        window.speechSynthesis.speak(utterance);
      } else {
        clearTimeout(fallbackTimer);
        finish();
      }
    } catch {
      clearTimeout(fallbackTimer);
      finish();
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
      throw new Error("Gemini voice timed out—using browser male narrator.");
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
      const err = new Error("Free Gemini rate limit cooldown active—using browser voice.");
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
  for (let i = 0; i < frameCount; i++) {
    channel[i] = view.getInt16(i * 2, true) / 32768;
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
        onStateChange?.("BROWSER_FALLBACK", err.message);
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
  { apiKey = "", enabled = false, isMuted = false, wait = false, onStateChange } = {}
) {
  const cleanText = String(text || "").trim();
  if (!cleanText || isMuted) return;

  const myToken = ++activeVoiceToken;
  stopActiveWebAudioNode();
  try {
    if (typeof window !== "undefined" && "speechSynthesis" in window) {
      window.speechSynthesis.cancel();
    }
  } catch {
    // Ignore SpeechSynthesis cancel failures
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
      onStateChange?.("BROWSER_FALLBACK", err?.message || "Using browser male voice fallback.");
    }
  } else {
    onStateChange?.("BROWSER_FALLBACK", null);
  }

  if (myToken !== activeVoiceToken) return;
  await speakBrowserVoice(cleanText, { wait, token: myToken });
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
    const msg = err?.message || "Could not play Gemini Charon—browser voice will cover instead.";
    onStateChange?.("BROWSER_FALLBACK", msg);
    return {
      ok: false,
      usedCharon: false,
      message: msg
    };
  }
}
