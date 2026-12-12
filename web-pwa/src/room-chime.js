// Synthesized Web Audio chimes & transition detector for Own-Device QR Room Mode.
// Pass & Play does not use this module.

let sharedAudioCtx = null;

function getAudioContext() {
  if (typeof window === "undefined") return null;
  const Ctx = window.AudioContext || window.webkitAudioContext;
  if (!Ctx) return null;
  if (!sharedAudioCtx) {
    try {
      sharedAudioCtx = new Ctx();
    } catch {
      return null;
    }
  }
  return sharedAudioCtx;
}

export function unlockRoomAudio() {
  const ctx = getAudioContext();
  if (!ctx) return;
  if (ctx.state === "suspended") {
    ctx.resume().catch(() => {});
  }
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

export function playRoomChime(kind) {
  const pattern = CHIME_PATTERNS[kind];
  if (!pattern) return;
  const ctx = getAudioContext();
  if (!ctx) return;

  const trigger = () => {
    const startAt = ctx.currentTime + 0.015;
    for (const note of pattern) {
      const osc = ctx.createOscillator();
      const env = ctx.createGain();
      osc.type = "triangle";
      osc.frequency.setValueAtTime(note.freq, startAt + note.offset);

      const t0 = startAt + note.offset;
      const tEnd = t0 + note.duration;
      env.gain.setValueAtTime(0.0001, t0);
      env.gain.linearRampToValueAtTime(note.gain, t0 + 0.014);
      env.gain.exponentialRampToValueAtTime(0.0001, tEnd);

      osc.connect(env);
      env.connect(ctx.destination);
      osc.start(t0);
      osc.stop(tEnd + 0.02);
    }
  };

  if (ctx.state === "suspended") {
    ctx.resume().then(trigger).catch(() => {});
  } else {
    trigger();
  }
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

export function playRandomPinkCowMoo({ forceVariant = null, haptics = true } = {}) {
  const candidates = MOO_VOICE_VARIANTS.filter((v) => v !== lastMooVariant);
  const variant =
    forceVariant && MOO_VOICE_VARIANTS.includes(forceVariant)
      ? forceVariant
      : candidates[Math.floor(Math.random() * candidates.length)] || MOO_VOICE_VARIANTS[0];
  lastMooVariant = variant;

  const segments = getMooSpec(variant);
  const durationMs = Math.round(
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
      for (const seg of segments) {
        scheduleSingleMooVoice(ctx, compressor, tBase + seg.offset, seg);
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
