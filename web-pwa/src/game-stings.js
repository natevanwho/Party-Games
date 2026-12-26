// Procedural 24 kHz PCM sound-effect synthesizer matching Pink Cow's warmth,
// loudness, early reflections, and capped soft saturation, plus WAV encoding
// for iOS Safari / Home Screen PWA <audio playsinline> fallback.

function createRng(seed = 1) {
  let state = (Number(seed) || 1) >>> 0;
  if (state === 0) state = 1;
  return () => {
    state = (state + 0x6d2b79f5) >>> 0;
    let t = Math.imul(state ^ (state >>> 15), 1 | state);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function mixTone(
  buf,
  sr,
  {
    startSec = 0,
    durationSec = 0.2,
    freqStart = 440,
    freqEnd = freqStart,
    amp = 0.4,
    timbre = "bell",
    attackSec = 0.012,
    decayRate = 4.2,
    vibratoHz = 0,
    vibratoDepth = 0
  }
) {
  const startIdx = Math.round(startSec * sr);
  const count = Math.max(1, Math.round(durationSec * sr));
  const attackSamples = Math.max(1, Math.round(attackSec * sr));
  let phase = 0;
  const ratio = freqEnd / freqStart;

  for (let i = 0; i < count; i++) {
    const idx = startIdx + i;
    if (idx >= buf.length) break;
    if (idx < 0) continue;
    const u = i / count;
    const t = i / sr;
    const baseFreq = freqStart * Math.pow(ratio, u);
    const vib =
      vibratoHz > 0 && vibratoDepth > 0
        ? 1 + vibratoDepth * Math.sin(2 * Math.PI * vibratoHz * t) * Math.min(1, u * 1.4)
        : 1;
    phase += (baseFreq * vib) / sr;
    const p = phase - Math.floor(phase);
    let sample = 0;
    if (timbre === "brass") {
      sample =
        (Math.sin(2 * Math.PI * p) +
          Math.sin(4 * Math.PI * p) * 0.55 +
          Math.sin(6 * Math.PI * p) * 0.34 +
          Math.sin(8 * Math.PI * p) * 0.18 +
          Math.sin(10 * Math.PI * p) * 0.09) *
        0.58;
    } else if (timbre === "muted_brass") {
      const sum =
        Math.sin(2 * Math.PI * p) * 0.85 +
        Math.sin(4 * Math.PI * p) * 0.68 +
        Math.sin(6 * Math.PI * p) * 0.42 +
        Math.sin(8 * Math.PI * p) * 0.15;
      sample = Math.tanh(sum * 0.95) * 0.68;
    } else if (timbre === "siren") {
      sample =
        Math.sin(2 * Math.PI * p) * 0.72 +
        Math.sin(4 * Math.PI * p) * 0.28 +
        Math.sin(6 * Math.PI * p) * 0.14;
    } else if (timbre === "whistle") {
      sample = Math.sin(2 * Math.PI * p) * 0.9 + Math.sin(4 * Math.PI * p) * 0.12;
    } else if (timbre === "xylophone") {
      const ov = Math.exp(-14 * u);
      sample =
        Math.sin(2 * Math.PI * p) * 0.78 +
        Math.sin(6 * Math.PI * p) * 0.24 * ov +
        Math.sin(8 * Math.PI * p) * 0.1 * ov;
    } else if (timbre === "cowbell") {
      const sq1 = p < 0.5 ? 1 : -1;
      const p2 = (phase * 1.483) % 1;
      const sq2 = p2 < 0.5 ? 1 : -1;
      sample = (sq1 * 0.5 + sq2 * 0.5) * 0.55 + Math.sin(2 * Math.PI * p) * 0.22;
    } else if (timbre === "buzzer") {
      const saw = 2 * p - 1;
      const sub = Math.sin(Math.PI * p);
      sample = Math.tanh((saw * 0.75 + sub * 0.35) * 1.8) * 0.62;
    } else {
      sample =
        Math.sin(2 * Math.PI * p) * 0.74 +
        Math.sin(4 * Math.PI * p) * 0.22 * Math.exp(-8 * u) +
        Math.sin(2 * Math.PI * 2.756 * p) * 0.16 * Math.exp(-10 * u);
    }
    const attack = i < attackSamples ? Math.sin((i / attackSamples) * Math.PI * 0.5) : 1;
    const release = u > 0.86 ? Math.sin(Math.max(0, (1 - u) / 0.14) * Math.PI * 0.5) : 1;
    const decay = Math.exp(-decayRate * u);
    buf[idx] += sample * amp * attack * release * decay;
  }
}

function mixNoiseBurst(
  buf,
  sr,
  {
    startSec = 0,
    durationSec = 0.2,
    amp = 0.3,
    bandLowAlpha = 0.1,
    bandHighAlpha = 0.6,
    decayRate = 6.5,
    seed = 101
  }
) {
  const rng = createRng(seed);
  const startIdx = Math.round(startSec * sr);
  const count = Math.max(1, Math.round(durationSec * sr));
  let lpFast = 0;
  let lpSlow = 0;
  for (let i = 0; i < count; i++) {
    const idx = startIdx + i;
    if (idx >= buf.length) break;
    if (idx < 0) continue;
    const u = i / count;
    const white = rng() * 2 - 1;
    lpFast += bandHighAlpha * (white - lpFast);
    lpSlow += bandLowAlpha * (white - lpSlow);
    const bp = lpFast - lpSlow;
    const env = Math.sin(Math.min(1, u / 0.08) * Math.PI * 0.5) * Math.exp(-decayRate * u);
    buf[idx] += bp * amp * env;
  }
}

export const GAME_STING_KINDS = [
  "imposter_caught",
  "imposter_escaped",
  "just_one_sparkle",
  "just_one_wrong",
  "just_one_skip",
  "just_one_cancel",
  "age_child",
  "age_teen",
  "age_adult",
  "age_senior",
  "blank_slate_pair",
  "blank_slate_match",
  "blank_slate_miss",
  "herd_win_round",
  "game_over_fanfare"
];

function finishWithReflections(dry, sr) {
  const tap1 = Math.round(0.014 * sr);
  const tap2 = Math.round(0.031 * sr);
  const tailSamples = Math.round(0.055 * sr);
  const wet = new Float64Array(dry.length + tailSamples);
  let peak = 1e-6;
  for (let i = 0; i < wet.length; i++) {
    let acc = i < dry.length ? dry[i] : 0;
    if (i >= tap1 && i - tap1 < dry.length) acc += dry[i - tap1] * 0.13;
    if (i >= tap2 && i - tap2 < dry.length) acc += dry[i - tap2] * 0.07;
    wet[i] = acc;
    const absAcc = Math.abs(acc);
    if (absAcc > peak) peak = absAcc;
  }
  const out = new Float32Array(wet.length);
  for (let i = 0; i < wet.length; i++) {
    out[i] = Math.tanh((wet[i] / peak) * 2.45) * 0.98;
  }
  return out;
}

export function synthesizeGameStingSamples(kind, sampleRate = 24000) {
  const sr = Math.max(8000, Number(sampleRate) || 24000);
  let buf = null;

  switch (kind) {
    case "imposter_caught": {
      buf = new Float64Array(Math.round(1.32 * sr));
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.14, freqStart: 620, freqEnd: 980, amp: 0.34, timbre: "siren", decayRate: 1.4 });
      mixTone(buf, sr, { startSec: 0.14, durationSec: 0.15, freqStart: 980, freqEnd: 640, amp: 0.34, timbre: "siren", decayRate: 1.6 });
      mixTone(buf, sr, { startSec: 0.28, durationSec: 0.18, freqStart: 155, freqEnd: 52, amp: 0.55, timbre: "brass", attackSec: 0.004, decayRate: 8.5 });
      mixNoiseBurst(buf, sr, { startSec: 0.28, durationSec: 0.09, amp: 0.42, bandLowAlpha: 0.05, bandHighAlpha: 0.35, decayRate: 12.0, seed: 11 });
      mixTone(buf, sr, { startSec: 0.4, durationSec: 0.12, freqStart: 523.25, amp: 0.42, timbre: "brass", decayRate: 2.8 });
      mixTone(buf, sr, { startSec: 0.5, durationSec: 0.12, freqStart: 659.25, amp: 0.44, timbre: "brass", decayRate: 2.8 });
      mixTone(buf, sr, { startSec: 0.6, durationSec: 0.14, freqStart: 783.99, amp: 0.46, timbre: "brass", decayRate: 2.4 });
      mixTone(buf, sr, { startSec: 0.72, durationSec: 0.56, freqStart: 1046.5, amp: 0.42, timbre: "brass", decayRate: 2.3, vibratoHz: 5.5, vibratoDepth: 0.006 });
      mixTone(buf, sr, { startSec: 0.72, durationSec: 0.56, freqStart: 523.25, amp: 0.28, timbre: "brass", decayRate: 2.5 });
      mixTone(buf, sr, { startSec: 0.72, durationSec: 0.56, freqStart: 659.25, amp: 0.26, timbre: "brass", decayRate: 2.5 });
      mixTone(buf, sr, { startSec: 0.72, durationSec: 0.56, freqStart: 783.99, amp: 0.26, timbre: "brass", decayRate: 2.5 });
      mixNoiseBurst(buf, sr, { startSec: 0.72, durationSec: 0.22, amp: 0.28, bandLowAlpha: 0.35, bandHighAlpha: 0.85, decayRate: 6.5, seed: 12 });
      mixTone(buf, sr, { startSec: 0.76, durationSec: 0.32, freqStart: 1567.98, amp: 0.18, timbre: "bell", decayRate: 5.0 });
      mixTone(buf, sr, { startSec: 0.83, durationSec: 0.34, freqStart: 2093.0, amp: 0.16, timbre: "bell", decayRate: 5.2 });
      break;
    }
    case "imposter_escaped": {
      buf = new Float64Array(Math.round(1.44 * sr));
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.23, freqStart: 311.13, freqEnd: 293.66, amp: 0.48, timbre: "muted_brass", attackSec: 0.025, decayRate: 2.2 });
      mixTone(buf, sr, { startSec: 0.25, durationSec: 0.23, freqStart: 293.66, freqEnd: 277.18, amp: 0.48, timbre: "muted_brass", attackSec: 0.025, decayRate: 2.2 });
      mixTone(buf, sr, { startSec: 0.5, durationSec: 0.23, freqStart: 277.18, freqEnd: 261.63, amp: 0.5, timbre: "muted_brass", attackSec: 0.025, decayRate: 2.2 });
      mixTone(buf, sr, { startSec: 0.75, durationSec: 0.64, freqStart: 261.63, freqEnd: 185.0, amp: 0.54, timbre: "muted_brass", attackSec: 0.03, decayRate: 1.6, vibratoHz: 5.8, vibratoDepth: 0.024 });
      mixNoiseBurst(buf, sr, { startSec: 0.78, durationSec: 0.42, amp: 0.12, bandLowAlpha: 0.06, bandHighAlpha: 0.22, decayRate: 3.5, seed: 21 });
      break;
    }
    case "just_one_sparkle": {
      buf = new Float64Array(Math.round(0.94 * sr));
      const notes = [587.33, 739.99, 880.0, 1174.66, 1479.98];
      notes.forEach((f, idx) => {
        mixTone(buf, sr, { startSec: idx * 0.075, durationSec: 0.34, freqStart: f, amp: 0.32, timbre: "xylophone", attackSec: 0.006, decayRate: 4.5 });
      });
      mixTone(buf, sr, { startSec: 0.34, durationSec: 0.52, freqStart: 1174.66, amp: 0.3, timbre: "bell", decayRate: 3.2 });
      mixTone(buf, sr, { startSec: 0.4, durationSec: 0.52, freqStart: 1760.0, amp: 0.28, timbre: "bell", decayRate: 3.6 });
      mixNoiseBurst(buf, sr, { startSec: 0.36, durationSec: 0.22, amp: 0.24, bandLowAlpha: 0.45, bandHighAlpha: 0.9, decayRate: 7.0, seed: 31 });
      break;
    }
    case "just_one_wrong": {
      buf = new Float64Array(Math.round(0.72 * sr));
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.2, freqStart: 290, freqEnd: 210, amp: 0.44, timbre: "buzzer", attackSec: 0.008, decayRate: 4.0 });
      mixTone(buf, sr, { startSec: 0.21, durationSec: 0.44, freqStart: 215, freqEnd: 128, amp: 0.48, timbre: "buzzer", attackSec: 0.01, decayRate: 2.6, vibratoHz: 9.0, vibratoDepth: 0.018 });
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.14, freqStart: 140, freqEnd: 95, amp: 0.28, timbre: "muted_brass", decayRate: 6.0 });
      break;
    }
    case "just_one_skip": {
      buf = new Float64Array(Math.round(0.4 * sr));
      mixNoiseBurst(buf, sr, { startSec: 0.0, durationSec: 0.28, amp: 0.48, bandLowAlpha: 0.08, bandHighAlpha: 0.55, decayRate: 4.8, seed: 41 });
      mixTone(buf, sr, { startSec: 0.02, durationSec: 0.22, freqStart: 660, freqEnd: 310, amp: 0.28, timbre: "whistle", attackSec: 0.02, decayRate: 6.0 });
      mixTone(buf, sr, { startSec: 0.2, durationSec: 0.1, freqStart: 340, freqEnd: 280, amp: 0.22, timbre: "xylophone", attackSec: 0.004, decayRate: 11.0 });
      break;
    }
    case "just_one_cancel": {
      buf = new Float64Array(Math.round(0.38 * sr));
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.2, freqStart: 520, freqEnd: 130, amp: 0.42, timbre: "buzzer", attackSec: 0.005, decayRate: 5.5 });
      mixNoiseBurst(buf, sr, { startSec: 0.0, durationSec: 0.18, amp: 0.44, bandLowAlpha: 0.22, bandHighAlpha: 0.72, decayRate: 7.5, seed: 51 });
      mixTone(buf, sr, { startSec: 0.18, durationSec: 0.14, freqStart: 130, freqEnd: 72, amp: 0.38, timbre: "brass", attackSec: 0.004, decayRate: 9.0 });
      break;
    }
    case "age_child": {
      buf = new Float64Array(Math.round(0.88 * sr));
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.16, freqStart: 659.25, amp: 0.36, timbre: "xylophone", attackSec: 0.005, decayRate: 6.0 });
      mixTone(buf, sr, { startSec: 0.08, durationSec: 0.16, freqStart: 880, amp: 0.36, timbre: "xylophone", attackSec: 0.005, decayRate: 6.0 });
      mixTone(buf, sr, { startSec: 0.16, durationSec: 0.18, freqStart: 1046.5, amp: 0.38, timbre: "xylophone", attackSec: 0.005, decayRate: 5.5 });
      mixTone(buf, sr, { startSec: 0.26, durationSec: 0.42, freqStart: 720, freqEnd: 1850, amp: 0.36, timbre: "whistle", attackSec: 0.02, decayRate: 2.6 });
      mixTone(buf, sr, { startSec: 0.62, durationSec: 0.2, freqStart: 1567.98, freqEnd: 1318.51, amp: 0.26, timbre: "whistle", attackSec: 0.015, decayRate: 6.0 });
      break;
    }
    case "age_teen": {
      buf = new Float64Array(Math.round(0.78 * sr));
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.14, freqStart: 440, amp: 0.36, timbre: "brass", attackSec: 0.006, decayRate: 6.0 });
      mixTone(buf, sr, { startSec: 0.11, durationSec: 0.14, freqStart: 587.33, amp: 0.38, timbre: "brass", attackSec: 0.006, decayRate: 6.0 });
      mixTone(buf, sr, { startSec: 0.22, durationSec: 0.48, freqStart: 783.99, freqEnd: 880, amp: 0.36, timbre: "brass", attackSec: 0.01, decayRate: 3.2 });
      mixTone(buf, sr, { startSec: 0.22, durationSec: 0.48, freqStart: 1174.66, freqEnd: 1318.51, amp: 0.22, timbre: "bell", attackSec: 0.01, decayRate: 3.8 });
      mixNoiseBurst(buf, sr, { startSec: 0.0, durationSec: 0.06, amp: 0.26, bandLowAlpha: 0.3, bandHighAlpha: 0.85, decayRate: 14.0, seed: 61 });
      break;
    }
    case "age_adult": {
      buf = new Float64Array(Math.round(0.86 * sr));
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.22, freqStart: 392, amp: 0.36, timbre: "bell", attackSec: 0.01, decayRate: 4.2 });
      mixTone(buf, sr, { startSec: 0.16, durationSec: 0.62, freqStart: 493.88, amp: 0.34, timbre: "bell", decayRate: 2.8, vibratoHz: 5.0, vibratoDepth: 0.008 });
      mixTone(buf, sr, { startSec: 0.16, durationSec: 0.62, freqStart: 587.33, amp: 0.28, timbre: "bell", decayRate: 2.8, vibratoHz: 5.0, vibratoDepth: 0.008 });
      mixTone(buf, sr, { startSec: 0.16, durationSec: 0.62, freqStart: 739.99, amp: 0.22, timbre: "bell", decayRate: 3.2, vibratoHz: 5.0, vibratoDepth: 0.008 });
      break;
    }
    case "age_senior": {
      buf = new Float64Array(Math.round(1.05 * sr));
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.38, freqStart: 392, amp: 0.38, timbre: "bell", attackSec: 0.012, decayRate: 2.8 });
      mixTone(buf, sr, { startSec: 0.32, durationSec: 0.44, freqStart: 293.66, amp: 0.42, timbre: "bell", attackSec: 0.012, decayRate: 2.6 });
      mixTone(buf, sr, { startSec: 0.6, durationSec: 0.4, freqStart: 261.63, freqEnd: 233.08, amp: 0.3, timbre: "muted_brass", attackSec: 0.03, decayRate: 3.0, vibratoHz: 4.8, vibratoDepth: 0.012 });
      break;
    }
    case "blank_slate_pair": {
      buf = new Float64Array(Math.round(0.96 * sr));
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.26, freqStart: 987.77, amp: 0.36, timbre: "bell", attackSec: 0.005, decayRate: 4.2 });
      mixTone(buf, sr, { startSec: 0.11, durationSec: 0.3, freqStart: 1318.51, amp: 0.38, timbre: "bell", attackSec: 0.005, decayRate: 3.8 });
      mixTone(buf, sr, { startSec: 0.23, durationSec: 0.64, freqStart: 1567.98, amp: 0.42, timbre: "bell", attackSec: 0.005, decayRate: 2.8 });
      mixTone(buf, sr, { startSec: 0.23, durationSec: 0.64, freqStart: 1975.53, amp: 0.24, timbre: "bell", attackSec: 0.008, decayRate: 3.5 });
      mixNoiseBurst(buf, sr, { startSec: 0.22, durationSec: 0.22, amp: 0.24, bandLowAlpha: 0.48, bandHighAlpha: 0.92, decayRate: 7.5, seed: 71 });
      break;
    }
    case "blank_slate_match": {
      buf = new Float64Array(Math.round(0.52 * sr));
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.22, freqStart: 659.25, amp: 0.34, timbre: "xylophone", attackSec: 0.006, decayRate: 5.5 });
      mixTone(buf, sr, { startSec: 0.1, durationSec: 0.36, freqStart: 880, amp: 0.38, timbre: "bell", attackSec: 0.006, decayRate: 4.0 });
      break;
    }
    case "blank_slate_miss": {
      buf = new Float64Array(Math.round(0.44 * sr));
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.14, freqStart: 310, freqEnd: 240, amp: 0.34, timbre: "whistle", attackSec: 0.01, decayRate: 6.5 });
      mixTone(buf, sr, { startSec: 0.14, durationSec: 0.24, freqStart: 220, freqEnd: 150, amp: 0.36, timbre: "muted_brass", attackSec: 0.01, decayRate: 5.0 });
      break;
    }
    case "herd_win_round": {
      buf = new Float64Array(Math.round(0.86 * sr));
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.11, freqStart: 560, amp: 0.3, timbre: "cowbell", attackSec: 0.003, decayRate: 10.0 });
      mixTone(buf, sr, { startSec: 0.11, durationSec: 0.11, freqStart: 560, amp: 0.32, timbre: "cowbell", attackSec: 0.003, decayRate: 10.0 });
      mixTone(buf, sr, { startSec: 0.23, durationSec: 0.22, freqStart: 840, amp: 0.36, timbre: "cowbell", attackSec: 0.003, decayRate: 7.0 });
      mixTone(buf, sr, { startSec: 0.3, durationSec: 0.5, freqStart: 523.25, amp: 0.3, timbre: "brass", attackSec: 0.012, decayRate: 3.2 });
      mixTone(buf, sr, { startSec: 0.3, durationSec: 0.5, freqStart: 659.25, amp: 0.28, timbre: "brass", attackSec: 0.012, decayRate: 3.2 });
      mixTone(buf, sr, { startSec: 0.3, durationSec: 0.5, freqStart: 783.99, amp: 0.28, timbre: "brass", attackSec: 0.012, decayRate: 3.2 });
      break;
    }
    case "game_over_fanfare": {
      buf = new Float64Array(Math.round(1.5 * sr));
      mixTone(buf, sr, { startSec: 0.0, durationSec: 0.14, freqStart: 392, amp: 0.36, timbre: "brass", attackSec: 0.008, decayRate: 3.8 });
      mixTone(buf, sr, { startSec: 0.12, durationSec: 0.14, freqStart: 523.25, amp: 0.38, timbre: "brass", attackSec: 0.008, decayRate: 3.8 });
      mixTone(buf, sr, { startSec: 0.24, durationSec: 0.14, freqStart: 659.25, amp: 0.4, timbre: "brass", attackSec: 0.008, decayRate: 3.8 });
      mixTone(buf, sr, { startSec: 0.36, durationSec: 0.2, freqStart: 783.99, amp: 0.44, timbre: "brass", attackSec: 0.008, decayRate: 2.8 });
      mixTone(buf, sr, { startSec: 0.56, durationSec: 0.11, freqStart: 659.25, amp: 0.38, timbre: "brass", attackSec: 0.008, decayRate: 4.5 });
      mixTone(buf, sr, { startSec: 0.68, durationSec: 0.78, freqStart: 1046.5, amp: 0.42, timbre: "brass", attackSec: 0.012, decayRate: 2.0, vibratoHz: 5.4, vibratoDepth: 0.006 });
      mixTone(buf, sr, { startSec: 0.68, durationSec: 0.78, freqStart: 523.25, amp: 0.28, timbre: "brass", attackSec: 0.012, decayRate: 2.2 });
      mixTone(buf, sr, { startSec: 0.68, durationSec: 0.78, freqStart: 659.25, amp: 0.28, timbre: "brass", attackSec: 0.012, decayRate: 2.2 });
      mixTone(buf, sr, { startSec: 0.68, durationSec: 0.78, freqStart: 783.99, amp: 0.28, timbre: "brass", attackSec: 0.012, decayRate: 2.2 });
      mixNoiseBurst(buf, sr, { startSec: 0.68, durationSec: 0.32, amp: 0.3, bandLowAlpha: 0.35, bandHighAlpha: 0.88, decayRate: 5.5, seed: 81 });
      mixTone(buf, sr, { startSec: 0.72, durationSec: 0.42, freqStart: 1318.51, amp: 0.2, timbre: "bell", decayRate: 4.5 });
      mixTone(buf, sr, { startSec: 0.8, durationSec: 0.45, freqStart: 1567.98, amp: 0.18, timbre: "bell", decayRate: 4.5 });
      mixTone(buf, sr, { startSec: 0.88, durationSec: 0.48, freqStart: 2093.0, amp: 0.16, timbre: "bell", decayRate: 4.5 });
      break;
    }
    default:
      return null;
  }

  return finishWithReflections(buf, sr);
}

/**
 * Encodes mono Float32 PCM samples [-1, 1] into a standard 16-bit RIFF/WAVE Uint8Array.
 * Used as a rock-solid HTML <audio playsinline> fallback for iOS Safari / Home Screen PWAs.
 */
export function encodeMonoPcmToWavBytes(samples, sampleRate = 24000) {
  const numSamples = samples.length;
  const dataBytes = numSamples * 2;
  const buffer = new ArrayBuffer(44 + dataBytes);
  const view = new DataView(buffer);

  const writeStr = (offset, str) => {
    for (let i = 0; i < str.length; i++) {
      view.setUint8(offset + i, str.charCodeAt(i));
    }
  };

  writeStr(0, "RIFF");
  view.setUint32(4, 36 + dataBytes, true);
  writeStr(8, "WAVE");
  writeStr(12, "fmt ");
  view.setUint32(16, 16, true); // PCM chunk size
  view.setUint16(20, 1, true); // PCM format
  view.setUint16(22, 1, true); // mono
  view.setUint32(24, sampleRate, true);
  view.setUint32(28, sampleRate * 2, true); // byte rate
  view.setUint16(32, 2, true); // block align
  view.setUint16(34, 16, true); // bits per sample
  writeStr(36, "data");
  view.setUint32(40, dataBytes, true);

  let offset = 44;
  for (let i = 0; i < numSamples; i++) {
    const s = Math.max(-1, Math.min(1, samples[i]));
    view.setInt16(offset, Math.round(s * 32767), true);
    offset += 2;
  }
  return new Uint8Array(buffer);
}

// 1-sample silent WAV for synchronously priming iOS <audio playsinline> inside user taps.
export const SILENT_WAV_DATA_URI =
  "data:audio/wav;base64,UklGRiQAAABXQVZFZm10IBAAAAABAAEAQB8AAEAfAAABAAgAZGF0YQAAAAA=";
