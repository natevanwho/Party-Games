import { BUILT_IN_PACKS } from "./catalog.js";
import {
  GROUPING_MODES,
  GROUPING_REMAINDER_MODES,
  SCORECARD_SORT_MODES,
  SCORECARD_WIN_MODES,
  normalizeGroupingMode,
  normalizeGroupingRemainderMode,
  normalizeScorecardSortMode,
  normalizeScorecardWinMode
} from "./logic.js";
import { DEFAULT_ROOM_RELAY_URL } from "./room-client.js";

const DB_NAME = "party_games_pwa_db";
const DB_VERSION = 2;
const STORE_NAME = "kv";
const TTS_CACHE_STORE = "tts_clips";
const STATE_KEY = "app_persistence_v1";
const LS_FALLBACK_KEY = "party_games_pwa_persistence_v1";

const DEFAULT_PERSISTED = {
  packOverlays: {}, // { [packId]: { wordItems: [], questionItems: [] } }
  customPacks: [],
  playedKeys: [],
  recentPlayers: [],
  syncConfig: {
    customUrl: "",
    autoSync: true,
    lastSyncedAt: null,
    catalogVersion: null,
    lastAddedCount: 0,
    lastUpdatedPacksCount: 0,
    lastSourceUsed: null
  },
  roomConfig: {
    relayUrl: DEFAULT_ROOM_RELAY_URL,
    guestBaseUrl: "",
    soundEnabled: true,
    hapticsEnabled: true,
    mooEnabled: true
  },
  werewolfVoiceConfig: {
    preferredVoiceURI: "",
    geminiVoiceEnabled: false,
    geminiApiKey: ""
  },
  scorecardState: {
    players: [],
    roundCount: 1,
    scores: {},
    targetScore: null,
    targetRounds: null,
    winMode: SCORECARD_WIN_MODES.HIGHEST,
    sortMode: SCORECARD_SORT_MODES.MANUAL,
    fillZerosOnNextRound: false
  },
  groupingToolState: {
    rawNamesText: "",
    mode: GROUPING_MODES.SIZE,
    value: 2,
    remainderMode: GROUPING_REMAINDER_MODES.BALANCE,
    groups: []
  },
  installDismissed: false
};

function openDb() {
  return new Promise((resolve, reject) => {
    if (typeof indexedDB === "undefined") {
      reject(new Error("IndexedDB unavailable"));
      return;
    }
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        db.createObjectStore(STORE_NAME);
      }
      if (!db.objectStoreNames.contains(TTS_CACHE_STORE)) {
        db.createObjectStore(TTS_CACHE_STORE);
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

export async function loadCachedVoiceClip(key) {
  if (!key) return null;
  try {
    const db = await openDb();
    const record = await new Promise((resolve, reject) => {
      const tx = db.transaction(TTS_CACHE_STORE, "readonly");
      const req = tx.objectStore(TTS_CACHE_STORE).get(key);
      req.onsuccess = () => resolve(req.result ?? null);
      req.onerror = () => reject(req.error);
    });
    if (!record || !record.pcmBytes || !(record.pcmBytes.byteLength > 0)) {
      return null;
    }
    return {
      pcmBytes: record.pcmBytes instanceof Uint8Array ? record.pcmBytes : new Uint8Array(record.pcmBytes),
      sampleRate: Number.isFinite(record.sampleRate) ? record.sampleRate : 24000
    };
  } catch {
    return null;
  }
}

export async function saveCachedVoiceClip(key, clip) {
  if (!key || !clip?.pcmBytes?.byteLength) return false;
  try {
    const db = await openDb();
    await new Promise((resolve, reject) => {
      const tx = db.transaction(TTS_CACHE_STORE, "readwrite");
      const req = tx.objectStore(TTS_CACHE_STORE).put(
        {
          pcmBytes: clip.pcmBytes instanceof Uint8Array ? clip.pcmBytes : new Uint8Array(clip.pcmBytes),
          sampleRate: Number.isFinite(clip.sampleRate) ? clip.sampleRate : 24000,
          updatedAt: Date.now()
        },
        key
      );
      req.onsuccess = () => resolve();
      req.onerror = () => reject(req.error);
    });
    return true;
  } catch {
    return false;
  }
}

export async function loadPersistedData() {
  try {
    const db = await openDb();
    const raw = await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, "readonly");
      const req = tx.objectStore(STORE_NAME).get(STATE_KEY);
      req.onsuccess = () => resolve(req.result ?? null);
      req.onerror = () => reject(req.error);
    });
    if (raw) {
      return mergeDefaults(raw);
    }
  } catch {
    // Fallback to localStorage
  }

  try {
    const lsRaw = localStorage.getItem(LS_FALLBACK_KEY);
    if (lsRaw) {
      return mergeDefaults(JSON.parse(lsRaw));
    }
  } catch {
    // Ignore storage parse failure
  }

  return structuredClone(DEFAULT_PERSISTED);
}

export async function savePersistedData(data) {
  const safeData = mergeDefaults(data);
  try {
    localStorage.setItem(LS_FALLBACK_KEY, JSON.stringify(safeData));
  } catch {
    // Ignore quota error
  }
  try {
    const db = await openDb();
    await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, "readwrite");
      const req = tx.objectStore(STORE_NAME).put(safeData, STATE_KEY);
      req.onsuccess = () => resolve();
      req.onerror = () => reject(req.error);
    });
  } catch {
    // localStorage already saved above
  }
}

function mergeDefaults(raw) {
  return {
    packOverlays: raw?.packOverlays && typeof raw.packOverlays === "object" ? raw.packOverlays : {},
    customPacks: Array.isArray(raw?.customPacks) ? raw.customPacks : [],
    playedKeys: Array.isArray(raw?.playedKeys) ? raw.playedKeys : [],
    recentPlayers: Array.isArray(raw?.recentPlayers) ? raw.recentPlayers : [],
    syncConfig: {
      customUrl: typeof raw?.syncConfig?.customUrl === "string" ? raw.syncConfig.customUrl : "",
      autoSync: raw?.syncConfig?.autoSync !== undefined ? Boolean(raw.syncConfig.autoSync) : true,
      lastSyncedAt: typeof raw?.syncConfig?.lastSyncedAt === "string" ? raw.syncConfig.lastSyncedAt : null,
      catalogVersion: typeof raw?.syncConfig?.catalogVersion === "string" ? raw.syncConfig.catalogVersion : null,
      lastAddedCount: Number.isFinite(raw?.syncConfig?.lastAddedCount) ? raw.syncConfig.lastAddedCount : 0,
      lastUpdatedPacksCount: Number.isFinite(raw?.syncConfig?.lastUpdatedPacksCount)
        ? raw.syncConfig.lastUpdatedPacksCount
        : 0,
      lastSourceUsed: typeof raw?.syncConfig?.lastSourceUsed === "string" ? raw.syncConfig.lastSourceUsed : null
    },
    roomConfig: {
      relayUrl:
        typeof raw?.roomConfig?.relayUrl === "string" && raw.roomConfig.relayUrl.trim()
          ? raw.roomConfig.relayUrl.trim()
          : DEFAULT_ROOM_RELAY_URL,
      guestBaseUrl: typeof raw?.roomConfig?.guestBaseUrl === "string" ? raw.roomConfig.guestBaseUrl : "",
      soundEnabled:
        raw?.roomConfig?.soundEnabled !== undefined ? Boolean(raw.roomConfig.soundEnabled) : true,
      hapticsEnabled:
        raw?.roomConfig?.hapticsEnabled !== undefined ? Boolean(raw.roomConfig.hapticsEnabled) : true,
      mooEnabled:
        raw?.roomConfig?.mooEnabled !== undefined ? Boolean(raw.roomConfig.mooEnabled) : true
    },
    werewolfVoiceConfig: {
      preferredVoiceURI:
        typeof raw?.werewolfVoiceConfig?.preferredVoiceURI === "string"
          ? raw.werewolfVoiceConfig.preferredVoiceURI.trim()
          : "",
      geminiVoiceEnabled: Boolean(raw?.werewolfVoiceConfig?.geminiVoiceEnabled),
      geminiApiKey:
        typeof raw?.werewolfVoiceConfig?.geminiApiKey === "string"
          ? raw.werewolfVoiceConfig.geminiApiKey.trim()
          : ""
    },
    scorecardState: sanitizeScorecardState(raw?.scorecardState),
    groupingToolState: sanitizeGroupingToolState(raw?.groupingToolState),
    installDismissed: Boolean(raw?.installDismissed)
  };
}

function sanitizeScorecardState(raw) {
  const players = Array.isArray(raw?.players)
    ? raw.players
        .map((p) => ({
          id: typeof p?.id === "string" ? p.id.trim() : "",
          name: typeof p?.name === "string" ? p.name.trim() : ""
        }))
        .filter((p) => p.id && p.name)
    : [];
  const roundCount = Math.max(1, Math.trunc(Number(raw?.roundCount) || 1));
  const targetScore =
    typeof raw?.targetScore === "number" && Number.isFinite(raw.targetScore)
      ? Math.trunc(raw.targetScore)
      : null;
  const targetRounds =
    typeof raw?.targetRounds === "number" &&
    Number.isFinite(raw.targetRounds) &&
    Math.trunc(raw.targetRounds) >= 1
      ? Math.trunc(raw.targetRounds)
      : null;
  const winMode = normalizeScorecardWinMode(raw?.winMode);
  const sortMode = normalizeScorecardSortMode(raw?.sortMode);
  const scores = {};
  if (raw?.scores && typeof raw.scores === "object") {
    for (const [playerId, roundMap] of Object.entries(raw.scores)) {
      if (!roundMap || typeof roundMap !== "object") continue;
      const cleanMap = {};
      for (const [rKey, val] of Object.entries(roundMap)) {
        const rIdx = Number.parseInt(rKey, 10);
        if (Number.isInteger(rIdx) && rIdx >= 0 && typeof val === "number" && Number.isFinite(val)) {
          cleanMap[rIdx] = Math.trunc(val);
        }
      }
      if (Object.keys(cleanMap).length > 0) {
        scores[playerId] = cleanMap;
      }
    }
  }
  const fillZerosOnNextRound = Boolean(raw?.fillZerosOnNextRound);
  return { players, roundCount, scores, targetScore, targetRounds, winMode, sortMode, fillZerosOnNextRound };
}

function sanitizeGroupingToolState(raw) {
  const rawNamesText = typeof raw?.rawNamesText === "string" ? raw.rawNamesText : "";
  const mode = normalizeGroupingMode(raw?.mode);
  const value = Math.max(1, Math.min(50, Math.trunc(Number(raw?.value) || 2)));
  const remainderMode = normalizeGroupingRemainderMode(raw?.remainderMode);
  const groups = Array.isArray(raw?.groups)
    ? raw.groups
        .map((g) => (Array.isArray(g) ? g.map((m) => String(m ?? "").trim()).filter(Boolean) : []))
        .filter((g) => g.length > 0)
    : [];
  return { rawNamesText, mode, value, remainderMode, groups };
}

export function buildAllPacks(persisted) {
  const overlays = persisted.packOverlays ?? {};
  const builtIns = BUILT_IN_PACKS.map((pack) => {
    const extra = overlays[pack.id];
    if (!extra) return pack;
    return {
      ...pack,
      wordItems: [...pack.wordItems, ...(extra.wordItems ?? [])],
      questionItems: [...pack.questionItems, ...(extra.questionItems ?? [])]
    };
  });
  const customs = (persisted.customPacks ?? []).map((pack) => ({
    ...pack,
    isCustom: true,
    wordItems: pack.wordItems ?? [],
    questionItems: pack.questionItems ?? []
  }));
  return [...builtIns, ...customs];
}
