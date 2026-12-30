// Synthesized Web Audio chimes & transition detector for Own-Device QR Room Mode.
// Pass & Play does not use chimes, though both modes share the loud PCM SFX & Pink Cow engines.
import {
  GAME_STING_KINDS,
  SILENT_WAV_DATA_URI,
  encodeMonoPcmToWavBytes,
  synthesizeGameStingSamples
} from "./game-stings.js";

export { GAME_STING_KINDS, encodeMonoPcmToWavBytes, synthesizeGameStingSamples };

let sharedAudioCtx = null;
let sharedFallbackAudioEl = null;
let lastFallbackBlobUrl = null;
let audioUnlockedByGesture = false;
let audioStateListener = null;

function trySetPlaybackAudioSession() {
  try {
    if (typeof navigator !== "undefined" && navigator.audioSession && navigator.audioSession.type !== "playback") {
      navigator.audioSession.type = "playback";
    }
  } catch {
    // Unsupported or read-only on older browsers
  }
}

function getFallbackAudioEl() {
  if (typeof Audio === "undefined") return null;
  if (!sharedFallbackAudioEl) {
    try {
      const el = new Audio();
      el.setAttribute?.("playsinline", "");
      el.setAttribute?.("webkit-playsinline", "");
      el.preload = "auto";
      el.volume = 1.0;
      sharedFallbackAudioEl = el;
    } catch {
      return null;
    }
  }
  return sharedFallbackAudioEl;
}

function primeFallbackAudioFromTap() {
  const el = getFallbackAudioEl();
  if (!el) return;
  try {
    if (!el.src || el.src === SILENT_WAV_DATA_URI) {
      el.src = SILENT_WAV_DATA_URI;
      const p = el.play();
      if (p && typeof p.catch === "function") p.catch(() => {});
    }
  } catch {
    // Ignore on restricted environments
  }
}

function playPcmViaFallbackAudioElement(pcm, sampleRate = 24000) {
  const el = getFallbackAudioEl();
  if (!el || typeof Blob === "undefined" || typeof URL === "undefined" || typeof URL.createObjectURL !== "function") {
    return false;
  }
  try {
    trySetPlaybackAudioSession();
    const wavBytes = encodeMonoPcmToWavBytes(pcm, sampleRate);
    const blob = new Blob([wavBytes], { type: "audio/wav" });
    const nextUrl = URL.createObjectURL(blob);
    const prevUrl = lastFallbackBlobUrl;
    lastFallbackBlobUrl = nextUrl;
    el.pause?.();
    el.src = nextUrl;
    el.currentTime = 0;
    el.volume = 1.0;
    const p = el.play();
    if (p && typeof p.catch === "function") p.catch(() => {});
    if (prevUrl) {
      setTimeout(() => {
        try {
          URL.revokeObjectURL(prevUrl);
        } catch {
          // Ignore
        }
      }, 4000);
    }
    return true;
  } catch {
    return false;
  }
}

function getAudioContext() {
  if (typeof window === "undefined") return null;
  const Ctx = window.AudioContext || window.webkitAudioContext;
  if (!Ctx) return null;
  if (!sharedAudioCtx) {
    try {
      sharedAudioCtx = new Ctx();
      sharedAudioCtx.addEventListener?.("statechange", () => {
        if (sharedAudioCtx?.state === "running" && audioUnlockedByGesture) {
          audioStateListener?.();
        }
      });
    } catch {
      return null;
    }
  }
  return sharedAudioCtx;
}

export function setRoomAudioStateListener(listener) {
  audioStateListener = typeof listener === "function" ? listener : null;
}

export function unlockRoomAudioFromTap() {
  trySetPlaybackAudioSession();
  primeFallbackAudioFromTap();
  const ctx = getAudioContext();
  if (!ctx) return false;
  const wasUnlocked = audioUnlockedByGesture && ctx.state === "running";
  try {
    // Play a 1-sample silent buffer synchronously inside the tap/click/touchend handler
    // so iOS Safari and iOS Home Screen PWAs unlock Web Audio for subsequent socket callbacks.
    const buffer = ctx.createBuffer(1, 1, 22050);
    const source = ctx.createBufferSource();
    source.buffer = buffer;
    source.connect(ctx.destination);
    source.start(0);
  } catch {
    // Ignore on restricted environments
  }
  audioUnlockedByGesture = true;
  if (ctx.state === "suspended" || ctx.state === "interrupted") {
    ctx
      .resume()
      .then(() => {
        if (!wasUnlocked) audioStateListener?.();
      })
      .catch(() => {});
  } else if (!wasUnlocked) {
    audioStateListener?.();
  }
  return ctx.state === "running";
}

export function unlockRoomAudio() {
  return unlockRoomAudioFromTap();
}

export function needsRoomAudioUnlock() {
  if (typeof window === "undefined") return false;
  const ctx = getAudioContext();
  if (!ctx) return false;
  return !audioUnlockedByGesture || ctx.state !== "running";
}

/**
 * Determines whether a QR Room state transition warrants a local audio chime.
 * Returns "player_joined" | "action_ready" | "all_ready" | "round_done" | null.
 */
export function determineRoomChimeType(prev, next) {
  if (!prev || !next || prev.roomCode !== next.roomCode) return null;

  if (next.status === "LOBBY") {
    if (prev.status === "LOBBY" && (next.seats?.length ?? 0) > (prev.seats?.length ?? 0)) {
      return "player_joined";
    }
    return null;
  }

  if (next.gameType === "just_one" && next.justOne) {
    const jo = next.justOne;
    const prevKey = prev.justOne
      ? `${prev.justOne.cardNumberInGame}_${prev.justOne.phase}`
      : prev.status;
    const nextKey = `${jo.cardNumberInGame}_${jo.phase}`;
    if (prevKey === nextKey) return null;

    switch (jo.phase) {
      case "PICK_NUMBER":
        return jo.isGuesser ? "action_ready" : null;
      case "WRITE_CLUES":
        return !jo.isGuesser ? "action_ready" : null;
      case "REVIEW_CLUES":
        return !jo.isGuesser ? "all_ready" : null;
      case "GUESS_WORD":
        return jo.isGuesser || next.isHost ? "all_ready" : null;
      case "GAME_OVER":
        return "round_done";
      default:
        return null;
    }
  }

  if (next.gameType === "act_your_age" && next.actYourAge) {
    const aya = next.actYourAge;
    const prevKey = prev.actYourAge
      ? `${prev.actYourAge.turnNumber}_${prev.actYourAge.phase}`
      : prev.status;
    const nextKey = `${aya.turnNumber}_${aya.phase}`;
    if (prevKey === nextKey) return null;

    switch (aya.phase) {
      case "PICK_QUESTIONS":
        return "action_ready";
      case "QUESTION_READOUT":
        return "all_ready";
      case "SUBMIT_GUESSES":
        return !aya.isActor ? "action_ready" : null;
      case "TURN_RESULTS":
        return "all_ready";
      case "GAME_OVER":
        return "round_done";
      default:
        return null;
    }
  }

  if (next.gameType === "herd_mentality" && next.herdMentality) {
    const hm = next.herdMentality;
    const prevKey = prev.herdMentality
      ? `${prev.herdMentality.roundNumber}_${prev.herdMentality.phase}`
      : prev.status;
    const nextKey = `${hm.roundNumber}_${hm.phase}`;
    if (prevKey === nextKey) return null;

    switch (hm.phase) {
      case "WRITE_ANSWERS":
        return "action_ready";
      case "REVIEW_ANSWERS":
        return "all_ready";
      case "ROUND_RESULTS":
        return "all_ready";
      case "GAME_OVER":
        return "round_done";
      default:
        return null;
    }
  }

  if (next.gameType === "blank_slate" && next.blankSlate) {
    const bs = next.blankSlate;
    const prevKey = prev.blankSlate
      ? `${prev.blankSlate.roundNumber}_${prev.blankSlate.phase}`
      : prev.status;
    const nextKey = `${bs.roundNumber}_${bs.phase}`;
    if (prevKey === nextKey) return null;

    switch (bs.phase) {
      case "WRITE_ANSWERS":
        return "action_ready";
      case "REVIEW_ANSWERS":
        return "all_ready";
      case "ROUND_RESULTS":
        return "all_ready";
      case "GAME_OVER":
        return "round_done";
      default:
        return null;
    }
  }

  if (next.gameType === "imposter" && next.imposter) {
    const imp = next.imposter;
    const prevKey = prev.imposter
      ? `${prev.imposter.roundNumber}_${prev.imposter.phase}`
      : prev.status;
    const nextKey = `${imp.roundNumber}_${imp.phase}`;
    if (prevKey === nextKey) return null;

    switch (imp.phase) {
      case "ROLE_VIEW":
        return "action_ready";
      case "DISCUSSION":
        return "all_ready";
      case "VOTING":
        return "action_ready";
      case "RESULTS":
        return "round_done";
      default:
        return null;
    }
  }

  return null;
}

const CHIME_PATTERNS = {
  player_joined: [{ freq: 587.33, offset: 0, duration: 0.14, gain: 0.11 }], // D5 soft pop
  action_ready: [
    { freq: 523.25, offset: 0, duration: 0.14, gain: 0.12 }, // C5
    { freq: 659.25, offset: 0.085, duration: 0.2, gain: 0.13 } // E5
  ],
  all_ready: [
    { freq: 587.33, offset: 0, duration: 0.13, gain: 0.12 }, // D5
    { freq: 739.99, offset: 0.08, duration: 0.13, gain: 0.12 }, // F#5
    { freq: 880.0, offset: 0.16, duration: 0.24, gain: 0.14 } // A5
  ],
  round_done: [
    { freq: 523.25, offset: 0, duration: 0.14, gain: 0.12 }, // C5
    { freq: 659.25, offset: 0.09, duration: 0.14, gain: 0.12 }, // E5
    { freq: 783.99, offset: 0.18, duration: 0.26, gain: 0.14 } // G5
  ]
};

const STING_PATTERNS = {
  // Imposter SFX stings ONLY (zero music)
  imposter_caught: [
    { freq: 523.25, offset: 0, duration: 0.12, gain: 0.62, wave: "triangle" }, // C5
    { freq: 659.25, offset: 0.09, duration: 0.12, gain: 0.64, wave: "triangle" }, // E5
    { freq: 783.99, offset: 0.18, duration: 0.14, gain: 0.68, wave: "triangle" }, // G5
    { freq: 1046.5, offset: 0.29, duration: 0.36, gain: 0.78, wave: "triangle" } // C6
  ],
  imposter_escaped: [
    { freq: 311.13, freqEnd: 293.66, offset: 0, duration: 0.22, gain: 0.54, wave: "sawtooth" }, // Eb4 -> D4
    { freq: 277.18, freqEnd: 261.63, offset: 0.23, duration: 0.22, gain: 0.56, wave: "sawtooth" }, // C#4 -> C4
    { freq: 246.94, freqEnd: 185.0, offset: 0.46, duration: 0.48, gain: 0.62, wave: "sawtooth" } // Wah-wah-waaaah
  ],
  just_one_cancel: [
    { freq: 215, freqEnd: 155, offset: 0, duration: 0.20, gain: 0.62, wave: "sawtooth" }
  ],
  just_one_sparkle: [
    { freq: 659.25, offset: 0, duration: 0.10, gain: 0.56, wave: "sine" },
    { freq: 783.99, offset: 0.07, duration: 0.10, gain: 0.60, wave: "sine" },
    { freq: 987.77, offset: 0.14, duration: 0.12, gain: 0.64, wave: "sine" },
    { freq: 1318.5, offset: 0.22, duration: 0.28, gain: 0.72, wave: "sine" }
  ],
  age_child: [
    { freq: 783.99, offset: 0, duration: 0.10, gain: 0.58, wave: "sine" },
    { freq: 1046.5, offset: 0.08, duration: 0.13, gain: 0.64, wave: "sine" },
    { freq: 1318.5, offset: 0.16, duration: 0.20, gain: 0.66, wave: "sine" }
  ],
  age_teen: [
    { freq: 440, offset: 0, duration: 0.09, gain: 0.58, wave: "triangle" },
    { freq: 587.33, offset: 0.08, duration: 0.11, gain: 0.64, wave: "triangle" },
    { freq: 783.99, offset: 0.16, duration: 0.20, gain: 0.70, wave: "triangle" }
  ],
  age_adult: [
    { freq: 392, offset: 0, duration: 0.11, gain: 0.60, wave: "triangle" },
    { freq: 493.88, offset: 0.09, duration: 0.20, gain: 0.68, wave: "triangle" }
  ],
  age_senior: [
    { freq: 293.66, offset: 0, duration: 0.15, gain: 0.62, wave: "sine" },
    { freq: 261.63, offset: 0.13, duration: 0.15, gain: 0.62, wave: "sine" },
    { freq: 329.63, offset: 0.26, duration: 0.26, gain: 0.70, wave: "sine" }
  ],
  blank_slate_pair: [
    { freq: 987.77, offset: 0, duration: 0.14, gain: 0.66, wave: "sine" }, // B5 ding
    { freq: 1318.51, offset: 0.12, duration: 0.30, gain: 0.74, wave: "sine" } // E6 ding!
  ]
};

function scheduleSynthNotes(pattern, { isSting = false } = {}) {
  const ctx = getAudioContext();
  if (!ctx || !pattern) return;

  const trigger = () => {
    const startAt = ctx.currentTime + 0.015;
    let outputNode = ctx.destination;
    if (isSting && typeof ctx.createDynamicsCompressor === "function") {
      const limiter = ctx.createDynamicsCompressor();
      limiter.threshold.setValueAtTime(-1.5, ctx.currentTime);
      limiter.knee.setValueAtTime(3, ctx.currentTime);
      limiter.ratio.setValueAtTime(16, ctx.currentTime);
      limiter.attack.setValueAtTime(0.002, ctx.currentTime);
      limiter.release.setValueAtTime(0.12, ctx.currentTime);
      limiter.connect(ctx.destination);
      outputNode = limiter;
    }

    for (const note of pattern) {
      const osc = ctx.createOscillator();
      const env = ctx.createGain();
      osc.type = note.wave || "triangle";
      const t0 = startAt + note.offset;
      const tEnd = t0 + note.duration;
      osc.frequency.setValueAtTime(note.freq, t0);
      if (note.freqEnd) {
        osc.frequency.exponentialRampToValueAtTime(note.freqEnd, tEnd);
      }

      env.gain.setValueAtTime(0.0001, t0);
      env.gain.linearRampToValueAtTime(note.gain, t0 + 0.014);
      env.gain.exponentialRampToValueAtTime(0.0001, tEnd);

      osc.connect(env);
      env.connect(outputNode);
      osc.start(t0);
      osc.stop(tEnd + 0.025);
    }
  };

  if (ctx.state === "suspended" || ctx.state === "interrupted") {
    ctx.resume().then(trigger).catch(() => {});
  } else {
    trigger();
  }
}

function playPcmSamplesLoud(pcm, sampleRate = 24000, preGainValue = 1.35) {
  if (!pcm || pcm.length === 0) return false;
  trySetPlaybackAudioSession();
  const ctx = getAudioContext();
  if (!ctx) {
    return playPcmViaFallbackAudioElement(pcm, sampleRate);
  }

  const fire = () => {
    try {
      const preGain = ctx.createGain();
      preGain.gain.setValueAtTime(preGainValue, ctx.currentTime);

      const limiter = ctx.createDynamicsCompressor();
      limiter.threshold.setValueAtTime(-1.5, ctx.currentTime);
      limiter.knee.setValueAtTime(3, ctx.currentTime);
      limiter.ratio.setValueAtTime(16, ctx.currentTime);
      limiter.attack.setValueAtTime(0.002, ctx.currentTime);
      limiter.release.setValueAtTime(0.12, ctx.currentTime);

      const masterGain = ctx.createGain();
      masterGain.gain.setValueAtTime(1.0, ctx.currentTime);
      preGain.connect(limiter);
      limiter.connect(masterGain);
      masterGain.connect(ctx.destination);

      const audioBuffer = ctx.createBuffer(1, pcm.length, sampleRate);
      if (typeof audioBuffer.copyToChannel === "function") {
        audioBuffer.copyToChannel(pcm, 0);
      } else {
        audioBuffer.getChannelData(0).set(pcm);
      }
      const source = ctx.createBufferSource();
      source.buffer = audioBuffer;
      source.connect(preGain);
      source.start(ctx.currentTime + 0.015);
      return true;
    } catch {
      return playPcmViaFallbackAudioElement(pcm, sampleRate);
    }
  };

  if (ctx.state === "suspended" || ctx.state === "interrupted") {
    ctx
      .resume()
      .then(() => {
        if (ctx.state === "running") {
          fire();
        } else {
          playPcmViaFallbackAudioElement(pcm, sampleRate);
        }
      })
      .catch(() => {
        playPcmViaFallbackAudioElement(pcm, sampleRate);
      });
    return true;
  }
  return fire();
}

export function playRoomChime(kind) {
  scheduleSynthNotes(CHIME_PATTERNS[kind]);
}

export function playGameSting(kind) {
  const pcm = synthesizeGameStingSamples(kind, 24000);
  if (pcm) {
    return playPcmSamplesLoud(pcm, 24000, 1.35);
  }
  scheduleSynthNotes(STING_PATTERNS[kind], { isSting: true });
  return Boolean(STING_PATTERNS[kind]);
}

export function ageBracketStingKey(age) {
  const n = Number(age) || 30;
  if (n <= 9) return "age_child";
  if (n <= 19) return "age_teen";
  if (n <= 59) return "age_adult";
  return "age_senior";
}

const HAPTIC_PATTERNS = {
  player_joined: [28],
  action_ready: [35, 65, 45],
  all_ready: [30, 55, 30, 55, 55],
  round_done: [45, 65, 70],
  pink_cow_moo: [90, 60, 170]
};

export function isWebHapticsSupported() {
  return typeof navigator !== "undefined" && typeof navigator.vibrate === "function";
}

export function triggerRoomHaptic(kind) {
  const pattern = HAPTIC_PATTERNS[kind];
  if (!pattern || !isWebHapticsSupported()) return false;
  try {
    return Boolean(navigator.vibrate(pattern));
  } catch {
    return false;
  }
}

// ==================== PINK COW MOO SYNTHESIZER ====================

export const MOO_VOICE_VARIANTS = [
  "REAL_PASTURE_COW",
  "LONG_MEADOW_MOO",
  "RASPY_BARN_HEIFER",
  "DEEP_ANGUS_BULL",
  "WARM_DAIRY_COW",
  "LOWING_HERD_CALF",
  "DOUBLE_PASTURE_MOO"
];

export function selectNextMooVariant({
  lastVariant = null,
  forceVariant = null,
  randomFn = Math.random
} = {}) {
  if (forceVariant && MOO_VOICE_VARIANTS.includes(forceVariant)) {
    return forceVariant;
  }
  const nonRepeating = MOO_VOICE_VARIANTS.filter((v) => v !== lastVariant);
  const candidates = nonRepeating.length > 0 ? nonRepeating : MOO_VOICE_VARIANTS;
  const rawRoll = Number(randomFn());
  const clampedRoll = Number.isFinite(rawRoll) ? Math.min(0.999999, Math.max(0, rawRoll)) : 0;
  return candidates[Math.floor(clampedRoll * candidates.length)] || candidates[0];
}

let lastMooVariant = null;

export function isMooAudioSuspended() {
  const ctx = getAudioContext();
  if (!ctx) return false;
  return ctx.state === "suspended";
}

function createSeededPrng(seed) {
  let state = (Number(seed) || 1) >>> 0;
  if (state === 0) state = 1;
  return () => {
    state = (state + 0x6d2b79f5) >>> 0;
    let t = Math.imul(state ^ (state >>> 15), 1 | state);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function getOrganicMooParams(variant) {
  switch (variant) {
    case "LONG_MEADOW_MOO":
      return {
        durationSec: 2.02,
        f0Start: 118,
        f0Peak: 146,
        f0End: 98,
        f1Open: 455,
        f2Open: 920,
        f3Hz: 1880,
        fryWeight: 0.22,
        breathWeight: 0.13,
        jitterAmount: 0.014,
        midSwell: true,
        closeTail: false,
        seed: 202
      };
    case "RASPY_BARN_HEIFER":
      return {
        durationSec: 1.40,
        f0Start: 138,
        f0Peak: 166,
        f0End: 110,
        f1Open: 485,
        f2Open: 975,
        f3Hz: 1980,
        fryWeight: 0.36,
        breathWeight: 0.18,
        jitterAmount: 0.022,
        midSwell: false,
        closeTail: false,
        seed: 303
      };
    case "DEEP_ANGUS_BULL":
      return {
        durationSec: 1.78,
        f0Start: 76,
        f0Peak: 92,
        f0End: 63,
        f1Open: 335,
        f2Open: 700,
        f3Hz: 1480,
        fryWeight: 0.40,
        breathWeight: 0.16,
        jitterAmount: 0.020,
        midSwell: false,
        closeTail: false,
        seed: 404
      };
    case "WARM_DAIRY_COW":
      return {
        durationSec: 1.54,
        f0Start: 112,
        f0Peak: 134,
        f0End: 92,
        f1Open: 425,
        f2Open: 860,
        f3Hz: 1800,
        fryWeight: 0.25,
        breathWeight: 0.14,
        jitterAmount: 0.015,
        midSwell: false,
        closeTail: true,
        seed: 505
      };
    case "LOWING_HERD_CALF":
      return {
        durationSec: 1.18,
        f0Start: 152,
        f0Peak: 186,
        f0End: 128,
        f1Open: 505,
        f2Open: 1030,
        f3Hz: 2100,
        fryWeight: 0.21,
        breathWeight: 0.17,
        jitterAmount: 0.018,
        midSwell: false,
        closeTail: true,
        seed: 606
      };
    case "REAL_PASTURE_COW":
    default:
      return {
        durationSec: 1.65,
        f0Start: 106,
        f0Peak: 126,
        f0End: 86,
        f1Open: 410,
        f2Open: 840,
        f3Hz: 1760,
        fryWeight: 0.28,
        breathWeight: 0.14,
        jitterAmount: 0.016,
        midSwell: false,
        closeTail: false,
        seed: 101
      };
  }
}

function clamp01(value) {
  return value < 0 ? 0 : value > 1 ? 1 : value;
}

function renderOrganicSegmentSamples(params, sr) {
  const totalSamples = Math.max(1, Math.round(params.durationSec * sr));
  const dry = new Float64Array(totalSamples);
  const rand = createSeededPrng(params.seed);

  let phase = 0;
  let subPhase = 0;
  let cycleJitter = 0;
  let cycleShimmer = 1;

  let prevGlot = 0;
  let glotHp = 0;

  let breathLp1 = 0;
  let breathLp2 = 0;

  let chestLp = 0;
  let f1y1 = 0;
  let f1y2 = 0;
  let f2y1 = 0;
  let f2y2 = 0;
  let f3y1 = 0;
  let f3y2 = 0;

  const peakPoint = params.midSwell ? 0.34 : 0.25;
  const srScale = 24000 / sr;
  const glotDecay = Math.pow(0.985, srScale);
  const breathAlpha1 = 1 - Math.pow(1 - 0.16, srScale);
  const breathAlpha2 = 1 - Math.pow(1 - 0.05, srScale);
  const chestAlpha = 1 - Math.pow(1 - 0.075, srScale);

  const r1 = Math.exp((-Math.PI * 82) / sr);
  const r2 = Math.exp((-Math.PI * 124) / sr);
  const r3 = Math.exp((-Math.PI * 210) / sr);
  const r1Sq = r1 * r1;
  const r2Sq = r2 * r2;
  const r3Sq = r3 * r3;
  const tailCloseFactor = params.closeTail ? 0.76 : 0.32;

  for (let i = 0; i < totalSamples; i++) {
    const u = i / totalSamples;
    const t = i / sr;

    let baseF0;
    if (u < peakPoint) {
      const p = u / peakPoint;
      baseF0 = params.f0Start + (params.f0Peak - params.f0Start) * Math.sin(p * Math.PI * 0.5);
    } else {
      const p = (u - peakPoint) / (1 - peakPoint);
      const sag = Math.pow(p, 1.28);
      baseF0 = params.f0Peak + (params.f0End - params.f0Peak) * (sag * sag * (3 - 2 * sag));
    }
    if (params.midSwell && u > 0.36 && u < 0.78) {
      const s = (u - 0.36) / 0.42;
      baseF0 += (params.f0Peak - params.f0Start) * 0.35 * Math.sin(s * Math.PI);
    }

    const warble =
      1.8 * Math.sin(2 * Math.PI * 2.15 * t + 0.4) +
      1.2 * Math.sin(2 * Math.PI * 3.45 * t + 1.7);
    const instF0 = Math.max(38, (baseF0 + warble) * (1 + cycleJitter));

    const prevPhase = phase;
    phase += instF0 / sr;
    if (phase >= 1) {
      phase -= 1;
      cycleJitter = (rand() * 2 - 1) * params.jitterAmount;
      cycleShimmer = 1 - rand() * 0.14;
    } else if (prevPhase === 0) {
      cycleJitter = (rand() * 2 - 1) * params.jitterAmount;
    }
    subPhase = (subPhase + (instF0 * 0.5) / sr) % 1;

    const openEnd = 0.56;
    const closeEnd = 0.70;
    let glotFlow = 0;
    if (phase < openEnd) {
      const x = phase / openEnd;
      glotFlow = Math.pow(Math.sin(x * Math.PI * 0.5), 1.45);
    } else if (phase < closeEnd) {
      const x = (phase - openEnd) / (closeEnd - openEnd);
      glotFlow = Math.pow(Math.cos(x * Math.PI * 0.5), 1.7);
    }
    const dGlot = (glotFlow - prevGlot) * 3.8;
    prevGlot = glotFlow;
    glotHp = glotDecay * glotHp + dGlot;

    const fryCurve =
      (1 - clamp01(u / 0.24)) * 0.65 +
      clamp01((u - 0.58) / 0.42) * 0.85 +
      0.28;
    const subPulse = subPhase < 0.46 ? Math.sin((subPhase / 0.46) * Math.PI) : -0.25;
    const frySignal = subPulse * (0.5 + 0.5 * glotFlow) * params.fryWeight * fryCurve;

    const white = rand() * 2 - 1;
    breathLp1 += breathAlpha1 * (white - breathLp1);
    breathLp2 += breathAlpha2 * (white - breathLp2);
    const nasalNoise = (breathLp1 - breathLp2) * (0.45 + 0.55 * glotFlow);
    const breathEnvelope =
      (1 - clamp01(u / 0.22)) * 0.8 +
      clamp01((u - 0.65) / 0.35) * 0.6 +
      0.35;
    const breathSignal = nasalNoise * params.breathWeight * breathEnvelope * 3.2;

    const sourceExcitation = (glotHp * 0.72 + dGlot * 1.15) * cycleShimmer + frySignal + breathSignal;

    const openUp = clamp01((u - 0.06) / 0.16);
    const closeDown = clamp01((u - 0.74) / 0.26);
    const mouthOpen = openUp * (1 - tailCloseFactor * closeDown);

    const curF1 = 205 + (params.f1Open - 205) * mouthOpen;
    const curF2 = 490 + (params.f2Open - 490) * mouthOpen;
    const curF3 = params.f3Hz * 0.82 + params.f3Hz * 0.18 * mouthOpen;

    const a11 = -2 * r1 * Math.cos((2 * Math.PI * curF1) / sr);
    const f1Out = sourceExcitation - a11 * f1y1 - r1Sq * f1y2;
    f1y2 = f1y1;
    f1y1 = f1Out;

    const a21 = -2 * r2 * Math.cos((2 * Math.PI * curF2) / sr);
    const f2Out = sourceExcitation - a21 * f2y1 - r2Sq * f2y2;
    f2y2 = f2y1;
    f2y1 = f2Out;

    const a31 = -2 * r3 * Math.cos((2 * Math.PI * curF3) / sr);
    const f3Out = sourceExcitation - a31 * f3y1 - r3Sq * f3y2;
    f3y2 = f3y1;
    f3y1 = f3Out;

    chestLp += chestAlpha * (sourceExcitation - chestLp);

    const tractMix =
      0.16 * chestLp +
      0.038 * f1Out +
      0.28 * (0.28 + 0.72 * mouthOpen) * f2Out +
      0.42 * (0.24 + 0.76 * mouthOpen) * f3Out +
      0.28 * breathSignal;

    const attack = clamp01(u / 0.065);
    const release = clamp01((1 - u) / 0.14);
    const env =
      Math.sin(attack * Math.PI * 0.5) *
      Math.sin(release * Math.PI * 0.5) *
      (0.82 + 0.18 * mouthOpen);

    dry[i] = tractMix * env;
  }

  const tap1 = Math.round(0.013 * sr);
  const tap2 = Math.round(0.029 * sr);
  const tailSamples = Math.round(0.06 * sr);
  const wet = new Float64Array(totalSamples + tailSamples);

  const hpR = Math.exp((-2 * Math.PI * 260) / sr);
  let hpX = 0;
  let hpY = 0;

  const eqA = Math.pow(10, 14.0 / 40);
  const eqW0 = (2 * Math.PI * 1050) / sr;
  const eqAlpha = Math.sin(eqW0) / (2 * 0.65);
  const eqCos = Math.cos(eqW0);
  const eqA0 = 1 + eqAlpha / eqA;
  const b0 = (1 + eqAlpha * eqA) / eqA0;
  const b1 = (-2 * eqCos) / eqA0;
  const b2 = (1 - eqAlpha * eqA) / eqA0;
  const a1 = (-2 * eqCos) / eqA0;
  const a2 = (1 - eqAlpha / eqA) / eqA0;
  let x1 = 0;
  let x2 = 0;
  let y1 = 0;
  let y2 = 0;

  let peak = 1e-6;
  for (let i = 0; i < wet.length; i++) {
    let acc = i < totalSamples ? dry[i] : 0;
    if (i >= tap1 && i - tap1 < totalSamples) acc += dry[i - tap1] * 0.14;
    if (i >= tap2 && i - tap2 < totalSamples) acc += dry[i - tap2] * 0.08;
    const hp = acc - hpX + hpR * hpY;
    hpX = acc;
    hpY = hp;
    const eq = b0 * hp + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
    x2 = x1;
    x1 = hp;
    y2 = y1;
    y1 = eq;
    wet[i] = eq;
    const absEq = Math.abs(eq);
    if (absEq > peak) peak = absEq;
  }

  const lpAlpha = 1 - Math.exp((-2 * Math.PI * 4500) / sr);
  let lpY = 0;
  let dcSum = 0;
  const out = new Float32Array(wet.length);
  for (let i = 0; i < wet.length; i++) {
    const sat = Math.tanh((wet[i] / peak) * 4.5) * 0.99;
    lpY += lpAlpha * (sat - lpY);
    out[i] = lpY;
    dcSum += lpY;
  }
  const dc = out.length > 0 ? dcSum / out.length : 0;
  let postPeak = 1e-6;
  for (let i = 0; i < out.length; i++) {
    const centered = out[i] - dc;
    out[i] = centered;
    const ab = Math.abs(centered);
    if (ab > postPeak) postPeak = ab;
  }
  const trim = 0.99 / postPeak;
  for (let i = 0; i < out.length; i++) {
    const v = out[i] * trim;
    out[i] = v < -0.99 ? -0.99 : v > 0.99 ? 0.99 : v;
  }
  return out;
}

/**
 * Pure organic bovine acoustic synthesizer returning Float32Array samples in [-1, 1].
 */
export function synthesizeOrganicMooSamples(variant = "REAL_PASTURE_COW", sampleRate = 24000) {
  const sr = Math.max(8000, Number(sampleRate) || 24000);
  if (variant === "DOUBLE_PASTURE_MOO") {
    const first = renderOrganicSegmentSamples(
      {
        durationSec: 0.56,
        f0Start: 104,
        f0Peak: 130,
        f0End: 116,
        f1Open: 395,
        f2Open: 815,
        f3Hz: 1720,
        fryWeight: 0.30,
        breathWeight: 0.16,
        jitterAmount: 0.017,
        midSwell: false,
        closeTail: true,
        seed: 707
      },
      sr
    );
    const gapSamples = Math.round(0.18 * sr);
    const second = renderOrganicSegmentSamples(
      {
        durationSec: 1.24,
        f0Start: 114,
        f0Peak: 138,
        f0End: 88,
        f1Open: 420,
        f2Open: 865,
        f3Hz: 1790,
        fryWeight: 0.28,
        breathWeight: 0.14,
        jitterAmount: 0.016,
        midSwell: false,
        closeTail: false,
        seed: 708
      },
      sr
    );
    const joined = new Float32Array(first.length + gapSamples + second.length);
    joined.set(first, 0);
    joined.set(second, first.length + gapSamples);
    return joined;
  }
  return renderOrganicSegmentSamples(getOrganicMooParams(variant), sr);
}

export function playRandomPinkCowMoo({ forceVariant = null, haptics = true } = {}) {
  const variant = selectNextMooVariant({
    lastVariant: lastMooVariant,
    forceVariant
  });
  lastMooVariant = variant;

  const bufferSr = 24000;
  const pcm = synthesizeOrganicMooSamples(variant, bufferSr);
  const durationMs = Math.round((pcm.length / bufferSr) * 1000);

  if (haptics) {
    triggerRoomHaptic("pink_cow_moo");
  }

  const played = playPcmSamplesLoud(pcm, bufferSr, 2.0);
  return { played, variant, durationMs };
}
