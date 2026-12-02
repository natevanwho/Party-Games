import { BUILT_IN_PACKS } from "./catalog.js";

const DB_NAME = "party_games_pwa_db";
const STORE_NAME = "kv";
const STATE_KEY = "app_persistence_v1";
const LS_FALLBACK_KEY = "party_games_pwa_persistence_v1";

const DEFAULT_PERSISTED = {
  packOverlays: {}, // { [packId]: { wordItems: [], questionItems: [] } }
  customPacks: [],
  playedKeys: [],
  recentPlayers: [],
  aiConfig: {
    apiKey: "",
    proxyUrl: "/api/gemini",
    mode: "auto" // "auto" | "key" | "proxy"
  },
  installDismissed: false
};

function openDb() {
  return new Promise((resolve, reject) => {
    if (typeof indexedDB === "undefined") {
      reject(new Error("IndexedDB unavailable"));
      return;
    }
    const req = indexedDB.open(DB_NAME, 1);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        db.createObjectStore(STORE_NAME);
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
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
    aiConfig: {
      apiKey: typeof raw?.aiConfig?.apiKey === "string" ? raw.aiConfig.apiKey : "",
      proxyUrl: typeof raw?.aiConfig?.proxyUrl === "string" ? raw.aiConfig.proxyUrl : "/api/gemini",
      mode: raw?.aiConfig?.mode ?? "auto"
    },
    installDismissed: Boolean(raw?.installDismissed)
  };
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
