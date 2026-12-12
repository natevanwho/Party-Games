import {
  GameMode,
  PackTargetGame,
  clueStemKey,
  isActYourAgeQuestionValid,
  isBlankSlateCueValid,
  isHerdMentalityQuestionValid,
  isPackForImposter,
  isPackForJustOne,
  isSimpleNumberQuestion,
  isSingleWordClueValid,
  parseRemoteCatalogTimestampMs
} from "./logic.js";

export const DEFAULT_GITHUB_REPO = "natevanwho/Party-Games";
export const DEFAULT_CATALOG_SOURCE = "./catalog.json";
export const DEFAULT_GITHUB_RAW_URL =
  "https://raw.githubusercontent.com/natevanwho/Party-Games/main/catalog.json";

const REPO_SHORTHAND_REGEX = /^[A-Za-z0-9_.-]+\/[A-Za-z0-9_.-]+$/;
const GITHUB_WEB_REPO_REGEX =
  /^https?:\/\/github\.com\/([A-Za-z0-9_.-]+\/[A-Za-z0-9_.-]+?)(?:\.git|\/.*)?$/i;

export function normalizePromptKey(raw) {
  return String(raw ?? "")
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9\s]/g, " ")
    .replace(/\s+/g, " ")
    .trim();
}

export function resolveGitHubCatalogUrl(source) {
  const trimmed = String(source ?? "").trim();
  if (!trimmed) {
    return DEFAULT_GITHUB_RAW_URL;
  }
  if (REPO_SHORTHAND_REGEX.test(trimmed)) {
    return `https://raw.githubusercontent.com/${trimmed}/main/catalog.json`;
  }
  const webMatch = GITHUB_WEB_REPO_REGEX.exec(trimmed);
  if (webMatch) {
    return `https://raw.githubusercontent.com/${webMatch[1]}/main/catalog.json`;
  }
  if (/^https?:\/\//i.test(trimmed) || trimmed.startsWith("./") || trimmed.startsWith("/")) {
    return trimmed;
  }
  throw new Error("Enter a GitHub repository like owner/repo or a full https:// URL.");
}

export function formatCatalogSourceDisplay(source) {
  const trimmed = String(source ?? "").trim();
  if (!trimmed) return DEFAULT_GITHUB_REPO;
  return (
    trimmed
      .replace(/^https:\/\/github\.com\//i, "")
      .replace(/^https:\/\/raw\.githubusercontent\.com\//i, "")
      .replace(/\/main\/catalog\.json$/i, "")
      .replace(/\/+$/, "") || DEFAULT_GITHUB_REPO
  );
}

function addWordKeysToSets(word, exactSet, stemSet) {
  const norm = normalizePromptKey(word);
  const stem = clueStemKey(word);
  if (norm) exactSet.add(norm);
  if (stem) stemSet.add(stem);
}

export function mergeRemoteCatalogIntoOverlays(
  builtInPacks,
  existingOverlays = {},
  remoteCatalog,
  playedKeys = []
) {
  if (!remoteCatalog || !Array.isArray(remoteCatalog.packs)) {
    throw new Error("Invalid catalog.json format (missing packs array).");
  }

  const playedKeysSet = new Set(Array.isArray(playedKeys) ? playedKeys : Array.from(playedKeys ?? []));
  const nowMs = Date.now();
  const nextOverlays = {};
  for (const [id, overlay] of Object.entries(existingOverlays ?? {})) {
    nextOverlays[id] = {
      wordItems: [...(overlay?.wordItems ?? [])],
      questionItems: [...(overlay?.questionItems ?? [])]
    };
  }

  const purgedPlayedKeys = [];
  let purgedCount = 0;
  let purgedPacksCount = 0;

  // Step 1: Purge only synced overlay items that are BOTH already played AND no longer on GitHub
  for (const remotePack of remoteCatalog.packs) {
    const builtIn = builtInPacks.find((p) => p.id === remotePack.id);
    if (!builtIn) continue;
    const overlay = nextOverlays[builtIn.id];
    if (!overlay) continue;

    if (builtIn.mode === GameMode.QUESTIONS) {
      const activeRemoteNorms = new Set(
        (remotePack.questions ?? []).map((q) => normalizePromptKey(q?.mainQuestion)).filter(Boolean)
      );
      if (activeRemoteNorms.size > 0 && overlay.questionItems.length > 0) {
        const kept = [];
        let packPurged = 0;
        for (const item of overlay.questionItems) {
          const key = `Q:${item.id}`;
          const norm = normalizePromptKey(item.mainQuestion);
          if (playedKeysSet.has(key) && norm && !activeRemoteNorms.has(norm)) {
            purgedPlayedKeys.push(key);
            playedKeysSet.delete(key);
            purgedCount += 1;
            packPurged += 1;
          } else {
            kept.push(item);
          }
        }
        if (packPurged > 0) {
          nextOverlays[builtIn.id] = { ...overlay, questionItems: kept };
          purgedPacksCount += 1;
        }
      }
    } else {
      const isAgeDeck =
        builtIn.mode === GameMode.AGE_QUESTIONS || builtIn.targetGame === PackTargetGame.ACT_YOUR_AGE;
      const isHerdDeck =
        builtIn.mode === GameMode.HERD_QUESTIONS || builtIn.targetGame === PackTargetGame.HERD_MENTALITY;
      const isBlankSlateDeck =
        builtIn.mode === GameMode.BLANK_SLATE_CUES || builtIn.targetGame === PackTargetGame.BLANK_SLATE;
      const rawRemote = isAgeDeck || isHerdDeck || isBlankSlateDeck
        ? (remotePack.prompts ?? remotePack.words ?? [])
        : (remotePack.words ?? []);
      const activeRemoteNorms = new Set(
        rawRemote
          .map((r) => normalizePromptKey(typeof r === "string" ? r : r?.cue ?? r?.question ?? r?.word))
          .filter(Boolean)
      );
      if (activeRemoteNorms.size > 0 && overlay.wordItems.length > 0) {
        const kept = [];
        let packPurged = 0;
        for (const item of overlay.wordItems) {
          const key = `W:${item.id}`;
          const norm = normalizePromptKey(item.word);
          if (playedKeysSet.has(key) && norm && !activeRemoteNorms.has(norm)) {
            purgedPlayedKeys.push(key);
            playedKeysSet.delete(key);
            purgedCount += 1;
            packPurged += 1;
          } else {
            kept.push(item);
          }
        }
        if (packPurged > 0) {
          nextOverlays[builtIn.id] = { ...overlay, wordItems: kept };
          purgedPacksCount += 1;
        }
      }
    }
  }

  // Track cross-game words so Imposter and Just One stay strictly disjoint
  const imposterWordExact = new Set();
  const imposterWordStem = new Set();
  const justOneWordExact = new Set();
  const justOneWordStem = new Set();

  for (const pack of builtInPacks) {
    const extra = nextOverlays[pack.id];
    const combinedWords = [...(pack.wordItems ?? []), ...(extra?.wordItems ?? [])];
    if (isPackForJustOne(pack) && pack.targetGame !== PackTargetGame.SHARED) {
      combinedWords.forEach((w) => addWordKeysToSets(w.word, justOneWordExact, justOneWordStem));
    } else if (isPackForImposter(pack) && pack.mode === GameMode.WORDS && pack.targetGame !== PackTargetGame.SHARED) {
      combinedWords.forEach((w) => addWordKeysToSets(w.word, imposterWordExact, imposterWordStem));
    }
  }

  let addedCount = 0;
  let updatedPacksCount = purgedPacksCount;

  for (const remotePack of remoteCatalog.packs) {
    const builtIn = builtInPacks.find((p) => p.id === remotePack.id);
    if (!builtIn) continue;

    const currentOverlay = nextOverlays[builtIn.id] ?? { wordItems: [], questionItems: [] };
    const category = (remotePack.category || builtIn.title || "").trim();

    if (builtIn.mode === GameMode.QUESTIONS) {
      const existingQs = [...(builtIn.questionItems ?? []), ...currentOverlay.questionItems];
      const existingIds = new Set(existingQs.map((q) => q.id));
      const existingNorms = new Set(existingQs.map((q) => normalizePromptKey(q.mainQuestion)));
      const newQuestions = [];

      for (const qItem of remotePack.questions ?? []) {
        const id = String(qItem?.id ?? "").trim();
        const mainQuestion = String(qItem?.mainQuestion ?? "").trim();
        const imposterQuestion = String(qItem?.imposterQuestion ?? "").trim();
        const normMain = normalizePromptKey(mainQuestion);
        if (
          !id ||
          !mainQuestion ||
          !imposterQuestion ||
          normalizePromptKey(mainQuestion) === normalizePromptKey(imposterQuestion) ||
          isSimpleNumberQuestion(mainQuestion) ||
          isSimpleNumberQuestion(imposterQuestion)
        ) {
          continue;
        }
        if (existingIds.has(id) || existingNorms.has(normMain)) continue;

        existingIds.add(id);
        existingNorms.add(normMain);
        newQuestions.push({
          id,
          category,
          mainQuestion,
          imposterQuestion,
          addedAtMs: parseRemoteCatalogTimestampMs(id, nowMs)
        });
      }

      if (newQuestions.length > 0) {
        nextOverlays[builtIn.id] = {
          wordItems: currentOverlay.wordItems,
          questionItems: [...currentOverlay.questionItems, ...newQuestions]
        };
        addedCount += newQuestions.length;
        updatedPacksCount += 1;
      }
    } else {
      const existingWords = [...(builtIn.wordItems ?? []), ...currentOverlay.wordItems];
      const existingIds = new Set(existingWords.map((w) => w.id));
      const existingNorms = new Set(existingWords.map((w) => normalizePromptKey(w.word)));
      const existingStems = new Set(existingWords.map((w) => clueStemKey(w.word)));
      const isJustOneOnly = builtIn.targetGame === PackTargetGame.JUST_ONE;
      const isAgeDeck =
        builtIn.mode === GameMode.AGE_QUESTIONS || builtIn.targetGame === PackTargetGame.ACT_YOUR_AGE;
      const isHerdDeck =
        builtIn.mode === GameMode.HERD_QUESTIONS || builtIn.targetGame === PackTargetGame.HERD_MENTALITY;
      const isBlankSlateDeck =
        builtIn.mode === GameMode.BLANK_SLATE_CUES || builtIn.targetGame === PackTargetGame.BLANK_SLATE;
      const isPromptList = isAgeDeck || isHerdDeck || isBlankSlateDeck;
      const isImposterOnlyWords =
        builtIn.mode === GameMode.WORDS && builtIn.targetGame === PackTargetGame.IMPOSTER;

      const rawItems = isPromptList
        ? (remotePack.prompts ?? remotePack.words ?? [])
        : (remotePack.words ?? []);
      const newWords = [];

      for (let idx = 0; idx < rawItems.length; idx++) {
        const rawEntry = rawItems[idx];
        const isString = typeof rawEntry === "string";
        const word = isString
          ? rawEntry.trim()
          : String(rawEntry?.cue ?? rawEntry?.question ?? rawEntry?.word ?? "").trim();
        const id =
          (!isString && String(rawEntry?.id ?? "").trim()) ||
          `${isAgeDeck ? "gh_aya" : isHerdDeck ? "gh_hm" : isBlankSlateDeck ? "gh_bs" : "gh_w"}_${builtIn.id}_${idx}`;

        const norm = normalizePromptKey(word);
        const stem = clueStemKey(word);
        if (!id || !word || !norm) continue;
        if (existingIds.has(id) || existingNorms.has(norm)) continue;
        if (!isPromptList && stem && existingStems.has(stem)) continue;

        if (isJustOneOnly) {
          if (!isSingleWordClueValid(word)) continue;
          if (imposterWordExact.has(norm) || (stem && imposterWordStem.has(stem))) continue;
          addWordKeysToSets(word, justOneWordExact, justOneWordStem);
        } else if (isImposterOnlyWords) {
          if (justOneWordExact.has(norm) || (stem && justOneWordStem.has(stem))) continue;
          addWordKeysToSets(word, imposterWordExact, imposterWordStem);
        } else if (isAgeDeck) {
          if (!isActYourAgeQuestionValid(word)) continue;
        } else if (isHerdDeck) {
          if (!isHerdMentalityQuestionValid(word)) continue;
        } else if (isBlankSlateDeck) {
          if (!isBlankSlateCueValid(word)) continue;
        }

        existingIds.add(id);
        existingNorms.add(norm);
        if (stem) existingStems.add(stem);
        newWords.push({
          id,
          category,
          word,
          addedAtMs: parseRemoteCatalogTimestampMs(id, nowMs)
        });
      }

      if (newWords.length > 0) {
        nextOverlays[builtIn.id] = {
          wordItems: [...currentOverlay.wordItems, ...newWords],
          questionItems: currentOverlay.questionItems
        };
        addedCount += newWords.length;
        updatedPacksCount += 1;
      }
    }
  }

  return {
    nextOverlays,
    addedCount,
    updatedPacksCount,
    purgedCount,
    purgedPlayedKeys,
    catalogVersion: remoteCatalog.catalogVersion || remoteCatalog.updatedAt || null
  };
}

export async function fetchAndSyncGitHubCatalog({
  customUrl = "",
  builtInPacks,
  existingOverlays = {},
  playedKeys = [],
  fetchImpl = fetch
}) {
  if (typeof navigator !== "undefined" && navigator.onLine === false) {
    throw new Error("You're offline. Reconnect to sync fresh weekly cards from GitHub.");
  }

  const trimmedCustom = String(customUrl ?? "").trim();
  const candidates = trimmedCustom
    ? [resolveGitHubCatalogUrl(trimmedCustom)]
    : [DEFAULT_CATALOG_SOURCE, DEFAULT_GITHUB_RAW_URL];

  const tried = new Set();
  let lastError = null;

  for (const url of candidates) {
    if (!url || tried.has(url)) continue;
    tried.add(url);
    try {
      const response = await fetchImpl(url, { cache: "no-store" });
      if (!response.ok) {
        lastError =
          response.status === 404
            ? new Error(
                `Catalog not found at ${formatCatalogSourceDisplay(trimmedCustom || url)}. Push catalog.json to your main branch first.`
              )
            : new Error(`Catalog fetch failed (HTTP ${response.status}) from ${url}`);
        continue;
      }
      const json = await response.json();
      if (!json || !Array.isArray(json.packs)) {
        lastError = new Error(`Invalid catalog JSON returned by ${url}`);
        continue;
      }
      const merged = mergeRemoteCatalogIntoOverlays(builtInPacks, existingOverlays, json, playedKeys);
      return {
        ...merged,
        sourceUsed: url,
        syncedAt: new Date().toISOString()
      };
    } catch (err) {
      lastError = err;
    }
  }

  throw lastError ?? new Error("Unable to reach GitHub catalog.json right now.");
}
