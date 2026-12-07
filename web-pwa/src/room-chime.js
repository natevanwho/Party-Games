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
  round_done: [45, 65, 70]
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
