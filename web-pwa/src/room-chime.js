// Synthesized Web Audio chimes & transition detector for Own-Device QR Room Mode.
// Pass & Play does not use this module.

let sharedAudioCtx = null;
let audioUnlockedByGesture = false;
let audioStateListener = null;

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
  if (ctx.state === "suspended") {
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
    { freq: 523.25, offset: 0, duration: 0.11, gain: 0.15, wave: "triangle" }, // C5
    { freq: 659.25, offset: 0.09, duration: 0.11, gain: 0.15, wave: "triangle" }, // E5
    { freq: 783.99, offset: 0.18, duration: 0.13, gain: 0.16, wave: "triangle" }, // G5
    { freq: 1046.5, offset: 0.29, duration: 0.34, gain: 0.18, wave: "triangle" } // C6
  ],
  imposter_escaped: [
    { freq: 311.13, freqEnd: 293.66, offset: 0, duration: 0.22, gain: 0.14, wave: "sawtooth" }, // Eb4 -> D4
    { freq: 277.18, freqEnd: 261.63, offset: 0.23, duration: 0.22, gain: 0.14, wave: "sawtooth" }, // C#4 -> C4
    { freq: 246.94, freqEnd: 185.0, offset: 0.46, duration: 0.48, gain: 0.15, wave: "sawtooth" } // Wah-wah-waaaah
  ],
  just_one_cancel: [
    { freq: 215, freqEnd: 155, offset: 0, duration: 0.18, gain: 0.14, wave: "sawtooth" }
  ],
  just_one_sparkle: [
    { freq: 659.25, offset: 0, duration: 0.09, gain: 0.12, wave: "sine" },
    { freq: 783.99, offset: 0.07, duration: 0.09, gain: 0.12, wave: "sine" },
    { freq: 987.77, offset: 0.14, duration: 0.11, gain: 0.13, wave: "sine" },
    { freq: 1318.5, offset: 0.22, duration: 0.26, gain: 0.14, wave: "sine" }
  ],
  age_child: [
    { freq: 783.99, offset: 0, duration: 0.09, gain: 0.12, wave: "sine" },
    { freq: 1046.5, offset: 0.08, duration: 0.12, gain: 0.13, wave: "sine" },
    { freq: 1318.5, offset: 0.16, duration: 0.18, gain: 0.12, wave: "sine" }
  ],
  age_teen: [
    { freq: 440, offset: 0, duration: 0.08, gain: 0.12, wave: "triangle" },
    { freq: 587.33, offset: 0.08, duration: 0.1, gain: 0.13, wave: "triangle" },
    { freq: 783.99, offset: 0.16, duration: 0.18, gain: 0.14, wave: "triangle" }
  ],
  age_adult: [
    { freq: 392, offset: 0, duration: 0.1, gain: 0.12, wave: "triangle" },
    { freq: 493.88, offset: 0.09, duration: 0.18, gain: 0.13, wave: "triangle" }
  ],
  age_senior: [
    { freq: 293.66, offset: 0, duration: 0.14, gain: 0.13, wave: "sine" },
    { freq: 261.63, offset: 0.13, duration: 0.14, gain: 0.13, wave: "sine" },
    { freq: 329.63, offset: 0.26, duration: 0.24, gain: 0.14, wave: "sine" }
  ],
  blank_slate_pair: [
    { freq: 987.77, offset: 0, duration: 0.13, gain: 0.14, wave: "sine" }, // B5 ding
    { freq: 1318.51, offset: 0.12, duration: 0.28, gain: 0.15, wave: "sine" } // E6 ding!
  ]
};

function scheduleSynthNotes(pattern) {
  const ctx = getAudioContext();
  if (!ctx || !pattern) return;

  const trigger = () => {
    const startAt = ctx.currentTime + 0.015;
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
      env.connect(ctx.destination);
      osc.start(t0);
      osc.stop(tEnd + 0.025);
    }
  };

  if (ctx.state === "suspended") {
    ctx.resume().then(trigger).catch(() => {});
  } else {
    trigger();
  }
}

export function playRoomChime(kind) {
  scheduleSynthNotes(CHIME_PATTERNS[kind]);
}

export function playGameSting(kind) {
  scheduleSynthNotes(STING_PATTERNS[kind]);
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
  "CLASSIC_BARN",
  "DRAMATIC_DIVA",
  "SQUEAKY_CALF",
  "DOUBLE_MOO",
  "GRUMPY_BULL"
];

export const REALISTIC_MOO_VARIANTS = [
  "REAL_PASTURE_COW",
  "LONG_MEADOW_MOO",
  "RASPY_BARN_HEIFER",
  "DEEP_ANGUS_BULL"
];

export const ALL_MOO_VARIANTS = [
  ...MOO_VOICE_VARIANTS,
  ...REALISTIC_MOO_VARIANTS
];

export const MOO_SOUND_STYLES = ["mixed", "realistic", "digital"];

export function normalizeMooStyle(style) {
  const clean = String(style || "").trim().toLowerCase();
  return MOO_SOUND_STYLES.includes(clean) ? clean : "mixed";
}

export function selectNextMooVariant({
  style = "mixed",
  lastVariant = null,
  forceVariant = null,
  randomFn = Math.random
} = {}) {
  if (forceVariant && ALL_MOO_VARIANTS.includes(forceVariant)) {
    return forceVariant;
  }
  const normalizedStyle = normalizeMooStyle(style);
  const pool =
    normalizedStyle === "realistic"
      ? REALISTIC_MOO_VARIANTS
      : normalizedStyle === "digital"
        ? MOO_VOICE_VARIANTS
        : ALL_MOO_VARIANTS;
  const nonRepeating = pool.filter((v) => v !== lastVariant);
  const candidates = nonRepeating.length > 0 ? nonRepeating : pool;
  const rawRoll = Number(randomFn());
  const clampedRoll = Number.isFinite(rawRoll) ? Math.min(0.999999, Math.max(0, rawRoll)) : 0;
  return candidates[Math.floor(clampedRoll * candidates.length)] || candidates[0];
}

let lastMooVariant = null;
let sharedSoftClipCurve = null;

function getSoftClipCurve() {
  if (sharedSoftClipCurve) return sharedSoftClipCurve;
  const n = 256;
  const curve = new Float32Array(n);
  for (let i = 0; i < n; i++) {
    const x = (i * 2) / n - 1;
    curve[i] = Math.tanh(2.4 * x);
  }
  sharedSoftClipCurve = curve;
  return curve;
}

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
        seed: 404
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
        seed: 101
      };
  }
}

function clamp01(value) {
  return value < 0 ? 0 : value > 1 ? 1 : value;
}

/**
 * Pure organic bovine acoustic synthesizer returning Float32Array samples in [-1, 1].
 * Combines LF-style rounded glottal excitation, cycle-to-cycle pitch jitter & shimmer,
 * subharmonic vocal fry, band-passed nasal breath turbulence, 3 bovine vocal-tract formants,
 * chest warmth low-pass, and faint early barn reflections.
 */
export function synthesizeOrganicMooSamples(variant = "REAL_PASTURE_COW", sampleRate = 24000) {
  const sr = Math.max(8000, Number(sampleRate) || 24000);
  const params = getOrganicMooParams(variant);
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

    const sourceExcitation = glotHp * cycleShimmer + frySignal + breathSignal;

    const openUp = clamp01((u - 0.07) / 0.17);
    const closeDown = clamp01((u - 0.72) / 0.28);
    const mouthOpen = openUp * (1 - 0.32 * closeDown);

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
      0.40 * chestLp +
      0.052 * f1Out +
      0.022 * mouthOpen * f2Out +
      0.008 * mouthOpen * f3Out +
      0.18 * breathSignal;

    const attack = clamp01(u / 0.09);
    const release = clamp01((1 - u) / 0.18);
    const env =
      Math.sin(attack * Math.PI * 0.5) *
      Math.sin(release * Math.PI * 0.5) *
      (0.76 + 0.24 * mouthOpen);

    dry[i] = tractMix * env;
  }

  const tap1 = Math.round(0.013 * sr);
  const tap2 = Math.round(0.029 * sr);
  const tailSamples = Math.round(0.06 * sr);
  const wet = new Float64Array(totalSamples + tailSamples);
  let peak = 1e-6;
  for (let i = 0; i < wet.length; i++) {
    let acc = i < totalSamples ? dry[i] : 0;
    if (i >= tap1 && i - tap1 < totalSamples) acc += dry[i - tap1] * 0.14;
    if (i >= tap2 && i - tap2 < totalSamples) acc += dry[i - tap2] * 0.08;
    wet[i] = acc;
    const absAcc = Math.abs(acc);
    if (absAcc > peak) peak = absAcc;
  }

  const out = new Float32Array(wet.length);
  for (let i = 0; i < wet.length; i++) {
    const norm = (wet[i] / peak) * 1.75;
    out[i] = Math.tanh(norm) * 0.95;
  }
  return out;
}

function scheduleSingleMooVoice(ctx, masterOut, startAt, spec) {
  const {
    duration,
    fStart,
    fPeak,
    fEnd,
    f1Start,
    f1Peak,
    f1End,
    f2Start,
    f2Peak,
    f2End,
    vibratoHz,
    vibratoDepthHz,
    gainPeak
  } = spec;

  const endAt = startAt + duration;
  const peakAt = startAt + duration * 0.34;

  // Main vocal cord sawtooth + warm subharmonic
  const osc = ctx.createOscillator();
  osc.type = "sawtooth";
  osc.frequency.setValueAtTime(fStart, startAt);
  osc.frequency.exponentialRampToValueAtTime(fPeak, peakAt);
  osc.frequency.exponentialRampToValueAtTime(fEnd, endAt);

  const subOsc = ctx.createOscillator();
  subOsc.type = "triangle";
  subOsc.frequency.setValueAtTime(fStart * 0.5, startAt);
  subOsc.frequency.exponentialRampToValueAtTime(fPeak * 0.5, peakAt);
  subOsc.frequency.exponentialRampToValueAtTime(fEnd * 0.5, endAt);

  // Subtle barnyard vibrato
  const vib = ctx.createOscillator();
  const vibGain = ctx.createGain();
  vib.type = "sine";
  vib.frequency.setValueAtTime(vibratoHz, startAt);
  vibGain.gain.setValueAtTime(vibratoDepthHz, startAt);
  vib.connect(vibGain);
  vibGain.connect(osc.frequency);

  // Dual vocal-tract formants: "Mmm" -> "ooo" -> "uh"
  const f1 = ctx.createBiquadFilter();
  f1.type = "bandpass";
  f1.Q.setValueAtTime(4.2, startAt);
  f1.frequency.setValueAtTime(f1Start, startAt);
  f1.frequency.exponentialRampToValueAtTime(f1Peak, peakAt);
  f1.frequency.exponentialRampToValueAtTime(f1End, endAt);

  const f2 = ctx.createBiquadFilter();
  f2.type = "bandpass";
  f2.Q.setValueAtTime(6.0, startAt);
  f2.frequency.setValueAtTime(f2Start, startAt);
  f2.frequency.exponentialRampToValueAtTime(f2Peak, peakAt);
  f2.frequency.exponentialRampToValueAtTime(f2End, endAt);

  const f1Gain = ctx.createGain();
  f1Gain.gain.setValueAtTime(1.5, startAt);
  const f2Gain = ctx.createGain();
  f2Gain.gain.setValueAtTime(0.85, startAt);
  const subGain = ctx.createGain();
  subGain.gain.setValueAtTime(0.42, startAt);

  // Warm nasal chest drive + envelope
  const shaper = ctx.createWaveShaper();
  shaper.curve = getSoftClipCurve();
  shaper.oversample = "2x";

  const env = ctx.createGain();
  env.gain.setValueAtTime(0.0001, startAt);
  env.gain.linearRampToValueAtTime(gainPeak, startAt + Math.min(0.11, duration * 0.14));
  env.gain.setValueAtTime(gainPeak * 0.92, startAt + duration * 0.72);
  env.gain.exponentialRampToValueAtTime(0.0001, endAt);

  osc.connect(f1);
  osc.connect(f2);
  f1.connect(f1Gain);
  f2.connect(f2Gain);
  f1Gain.connect(shaper);
  f2Gain.connect(shaper);
  subOsc.connect(subGain);
  subGain.connect(shaper);

  shaper.connect(env);
  env.connect(masterOut);

  osc.start(startAt);
  subOsc.start(startAt);
  vib.start(startAt);
  osc.stop(endAt + 0.04);
  subOsc.stop(endAt + 0.04);
  vib.stop(endAt + 0.04);
}

function getMooSpec(variant) {
  switch (variant) {
    case "DRAMATIC_DIVA":
      return [
        {
          offset: 0,
          duration: 1.55,
          fStart: 138,
          fPeak: 176,
          fEnd: 112,
          f1Start: 320,
          f1Peak: 510,
          f1End: 380,
          f2Start: 700,
          f2Peak: 1020,
          f2End: 760,
          vibratoHz: 6.2,
          vibratoDepthHz: 9,
          gainPeak: 0.95
        }
      ];
    case "SQUEAKY_CALF":
      return [
        {
          offset: 0,
          duration: 0.88,
          fStart: 190,
          fPeak: 238,
          fEnd: 170,
          f1Start: 420,
          f1Peak: 660,
          f1End: 480,
          f2Start: 920,
          f2Peak: 1250,
          f2End: 980,
          vibratoHz: 7.0,
          vibratoDepthHz: 7,
          gainPeak: 0.9
        }
      ];
    case "DOUBLE_MOO":
      return [
        {
          offset: 0,
          duration: 0.42,
          fStart: 130,
          fPeak: 158,
          fEnd: 124,
          f1Start: 310,
          f1Peak: 470,
          f1End: 360,
          f2Start: 690,
          f2Peak: 920,
          f2End: 740,
          vibratoHz: 5.0,
          vibratoDepthHz: 4,
          gainPeak: 0.88
        },
        {
          offset: 0.56,
          duration: 1.05,
          fStart: 126,
          fPeak: 162,
          fEnd: 102,
          f1Start: 320,
          f1Peak: 495,
          f1End: 350,
          f2Start: 710,
          f2Peak: 960,
          f2End: 720,
          vibratoHz: 5.5,
          vibratoDepthHz: 6,
          gainPeak: 0.95
        }
      ];
    case "GRUMPY_BULL":
      return [
        {
          offset: 0,
          duration: 1.4,
          fStart: 94,
          fPeak: 112,
          fEnd: 78,
          f1Start: 250,
          f1Peak: 390,
          f1End: 290,
          f2Start: 580,
          f2Peak: 800,
          f2End: 600,
          vibratoHz: 4.1,
          vibratoDepthHz: 5,
          gainPeak: 0.98
        }
      ];
    case "CLASSIC_BARN":
    default:
      return [
        {
          offset: 0,
          duration: 1.15,
          fStart: 124,
          fPeak: 152,
          fEnd: 108,
          f1Start: 300,
          f1Peak: 480,
          f1End: 360,
          f2Start: 670,
          f2Peak: 930,
          f2End: 730,
          vibratoHz: 4.8,
          vibratoDepthHz: 5,
          gainPeak: 0.95
        }
      ];
  }
}

export function playRandomPinkCowMoo({
  forceVariant = null,
  style = "mixed",
  haptics = true
} = {}) {
  const variant = selectNextMooVariant({
    style,
    lastVariant: lastMooVariant,
    forceVariant
  });
  lastMooVariant = variant;

  const isRealistic = REALISTIC_MOO_VARIANTS.includes(variant);
  const organicParams = isRealistic ? getOrganicMooParams(variant) : null;
  const segments = isRealistic ? null : getMooSpec(variant);
  const durationMs = isRealistic
    ? Math.round((organicParams.durationSec + 0.06) * 1000)
    : Math.round(
        segments.reduce((best, s) => Math.max(best, (s.offset + s.duration) * 1000), 900)
      );

  if (haptics) {
    triggerRoomHaptic("pink_cow_moo");
  }

  const ctx = getAudioContext();
  if (!ctx) {
    return { played: false, variant, durationMs };
  }

  const fire = () => {
    try {
      const compressor = ctx.createDynamicsCompressor();
      compressor.threshold.setValueAtTime(-12, ctx.currentTime);
      compressor.knee.setValueAtTime(16, ctx.currentTime);
      compressor.ratio.setValueAtTime(4, ctx.currentTime);
      compressor.attack.setValueAtTime(0.004, ctx.currentTime);
      compressor.release.setValueAtTime(0.15, ctx.currentTime);

      const masterGain = ctx.createGain();
      masterGain.gain.setValueAtTime(0.92, ctx.currentTime);
      compressor.connect(masterGain);
      masterGain.connect(ctx.destination);

      const tBase = ctx.currentTime + 0.02;
      if (isRealistic) {
        const bufferSr = 24000;
        const pcm = synthesizeOrganicMooSamples(variant, bufferSr);
        const audioBuffer = ctx.createBuffer(1, pcm.length, bufferSr);
        if (typeof audioBuffer.copyToChannel === "function") {
          audioBuffer.copyToChannel(pcm, 0);
        } else {
          audioBuffer.getChannelData(0).set(pcm);
        }
        const source = ctx.createBufferSource();
        source.buffer = audioBuffer;
        source.connect(compressor);
        source.start(tBase);
      } else {
        for (const seg of segments) {
          scheduleSingleMooVoice(ctx, compressor, tBase + seg.offset, seg);
        }
      }
    } catch {
      // Ignore Web Audio graph error on restricted environments
    }
  };

  if (ctx.state === "suspended") {
    ctx.resume().then(fire).catch(() => {});
  } else {
    fire();
  }

  return { played: ctx.state !== "suspended", variant, durationMs };
}
