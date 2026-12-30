// Pure game logic ported 1:1 from Party Games Android (Imposter, Just One, Empire, Mafia, Act Your Age)

export const GameMode = {
  WORDS: "WORDS",
  QUESTIONS: "QUESTIONS",
  AGE_QUESTIONS: "AGE_QUESTIONS",
  HERD_QUESTIONS: "HERD_QUESTIONS",
  BLANK_SLATE_CUES: "BLANK_SLATE_CUES"
};

export const PackTargetGame = {
  IMPOSTER: "IMPOSTER",
  JUST_ONE: "JUST_ONE",
  SHARED: "SHARED",
  ACT_YOUR_AGE: "ACT_YOUR_AGE",
  HERD_MENTALITY: "HERD_MENTALITY",
  BLANK_SLATE: "BLANK_SLATE"
};

export const JustOneInputMode = {
  PASS_AND_PLAY: "PASS_AND_PLAY",
  PAPER: "PAPER"
};

export const JustOneDeckLengthMode = {
  AUTO_13_OR_TWO_TURNS: "AUTO_13_OR_TWO_TURNS",
  CLASSIC_13: "CLASSIC_13",
  ONE_TURN_EACH: "ONE_TURN_EACH",
  TWO_TURNS_EACH: "TWO_TURNS_EACH"
};

export const JustOneOutcome = {
  CORRECT: "CORRECT",
  SKIPPED: "SKIPPED",
  WRONG: "WRONG"
};

export function shuffleArray(items, randomFn = Math.random) {
  const copy = [...items];
  for (let i = copy.length - 1; i > 0; i--) {
    const j = Math.floor(randomFn() * (i + 1));
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

export function isPackForImposter(pack) {
  return (
    pack.targetGame !== PackTargetGame.JUST_ONE &&
    pack.targetGame !== PackTargetGame.ACT_YOUR_AGE &&
    pack.targetGame !== PackTargetGame.HERD_MENTALITY &&
    pack.targetGame !== PackTargetGame.BLANK_SLATE &&
    pack.mode !== GameMode.AGE_QUESTIONS &&
    pack.mode !== GameMode.HERD_QUESTIONS &&
    pack.mode !== GameMode.BLANK_SLATE_CUES
  );
}

export function isPackForJustOne(pack) {
  return (
    pack.mode === GameMode.WORDS &&
    (pack.targetGame === PackTargetGame.JUST_ONE || pack.targetGame === PackTargetGame.SHARED)
  );
}

export function isPackForActYourAge(pack) {
  return pack.mode === GameMode.AGE_QUESTIONS || pack.targetGame === PackTargetGame.ACT_YOUR_AGE;
}

export function isPackForHerdMentality(pack) {
  return (
    pack.mode === GameMode.HERD_QUESTIONS || pack.targetGame === PackTargetGame.HERD_MENTALITY
  );
}

export function isPackForBlankSlate(pack) {
  return (
    pack.mode === GameMode.BLANK_SLATE_CUES || pack.targetGame === PackTargetGame.BLANK_SLATE
  );
}

export function getPackItemCount(pack) {
  return pack.mode === GameMode.QUESTIONS
    ? (pack.questionItems?.length ?? 0)
    : (pack.wordItems?.length ?? 0);
}

export function getPackUnplayedCount(pack, playedKeysSet) {
  if (pack.mode === GameMode.QUESTIONS) {
    return (pack.questionItems ?? []).filter((q) => !playedKeysSet.has(`Q:${q.id}`)).length;
  }
  return (pack.wordItems ?? []).filter((w) => !playedKeysSet.has(`W:${w.id}`)).length;
}

// ==================== IMPOSTER ====================

export function getSpeakingOrder(players, starterIndex) {
  if (!players.length) return [];
  const safeStart = Math.max(0, Math.min(starterIndex, players.length - 1));
  return players.map((_, offset) => players[(safeStart + offset) % players.length]);
}

export function getTurnPositionFor(players, starterIndex, circleIndex) {
  if (!players.length) return 1;
  const safeStart = Math.max(0, Math.min(starterIndex, players.length - 1));
  const safeIdx = Math.max(0, Math.min(circleIndex, players.length - 1));
  return ((safeIdx - safeStart + players.length) % players.length) + 1;
}

const SIMPLE_NUMBER_PATTERNS = [
  /how many\b/i,
  /on a scale\b/i,
  /scale of \d/i,
  /what number\b/i,
  /pick a number\b/i,
  /how old\b/i,
  /what age\b/i,
  /how tall\b/i,
  /what percentage\b/i,
  /how much money\b/i,
  /how much would you pay\b/i,
  /how long (can|do|did|would) you\b/i,
  /how often per\b/i,
  /from 1 to 10\b/i,
  /1 to 10\b/i
];

export function isSimpleNumberQuestion(question) {
  const normalized = (question ?? "").trim();
  return SIMPLE_NUMBER_PATTERNS.some((re) => re.test(normalized));
}

const DAY_MILLIS = 86_400_000;
const MIN_EPOCH_MILLIS = 1_000_000_000_000;

export function parseRemoteCatalogTimestampMs(remoteId, fallbackMs = 0) {
  const parts = String(remoteId ?? "").trim().split("_");
  for (const part of parts) {
    if (!/^\d{13,}$/.test(part)) continue;
    const parsed = Number(part);
    if (Number.isFinite(parsed) && parsed >= MIN_EPOCH_MILLIS) {
      return parsed;
    }
  }
  return fallbackMs;
}

export function promptDateBlock(addedAtMs) {
  const num = Number(addedAtMs);
  if (!Number.isFinite(num) || num <= 0) return 0;
  return Math.floor(num / DAY_MILLIS);
}

export function resolveItemAddedAtMs(item) {
  if (Number.isFinite(item?.addedAtMs) && item.addedAtMs > 0) return item.addedAtMs;
  return parseRemoteCatalogTimestampMs(item?.id, 0);
}

function buildPlayedIndexMap(playedKeysInput) {
  const map = new Map();
  const list = Array.isArray(playedKeysInput) ? playedKeysInput : Array.from(playedKeysInput ?? []);
  list.forEach((key, idx) => {
    map.set(key, idx);
  });
  return map;
}

export function pickOldestDateBlockCandidate({
  candidates,
  playedKeys = [],
  recentlyUsedKeys = [],
  randomFn = Math.random
}) {
  if (!candidates.length) return null;
  const playedIndexMap = buildPlayedIndexMap(playedKeys);

  const unplayed = candidates.filter((c) => !playedIndexMap.has(c.promptKey));
  if (unplayed.length) {
    const byBlock = new Map();
    for (const c of unplayed) {
      const block = promptDateBlock(c.addedAtMs);
      if (!byBlock.has(block)) byBlock.set(block, []);
      byBlock.get(block).push(c);
    }
    const earliestBlock = Math.min(...byBlock.keys());
    const pool = byBlock.get(earliestBlock);
    return pool[Math.floor(randomFn() * pool.length)];
  }

  const recentSet = new Set(recentlyUsedKeys);
  const filtered = candidates.filter((c) => !recentSet.has(c.promptKey));
  const eligible = filtered.length ? filtered : candidates;
  const ordered = [...eligible].sort((a, b) => {
    const idxA = playedIndexMap.get(a.promptKey) ?? -1;
    const idxB = playedIndexMap.get(b.promptKey) ?? -1;
    if (idxA !== idxB) return idxA - idxB;
    const blockDiff = promptDateBlock(a.addedAtMs) - promptDateBlock(b.addedAtMs);
    if (blockDiff !== 0) return blockDiff;
    return (a.addedAtMs ?? 0) - (b.addedAtMs ?? 0);
  });

  const cohortSize = Math.max(1, Math.min(8, Math.floor(ordered.length / 3) || 1));
  const cohort = ordered.slice(0, cohortSize);
  return cohort[Math.floor(randomFn() * cohort.length)];
}

export function orderByOldestDateBlocksShuffled({
  candidates,
  playedKeys = [],
  randomFn = Math.random
}) {
  if (!candidates.length) return [];
  const playedIndexMap = buildPlayedIndexMap(playedKeys);
  const unplayed = [];
  const played = [];
  for (const c of candidates) {
    if (playedIndexMap.has(c.promptKey)) played.push(c);
    else unplayed.push(c);
  }

  const unplayedOrdered = [];
  if (unplayed.length) {
    const byBlock = new Map();
    for (const c of unplayed) {
      const block = promptDateBlock(c.addedAtMs);
      if (!byBlock.has(block)) byBlock.set(block, []);
      byBlock.get(block).push(c);
    }
    const blocksSorted = [...byBlock.keys()].sort((a, b) => a - b);
    for (const blockKey of blocksSorted) {
      const shuffled = shuffleArray(byBlock.get(blockKey), randomFn);
      shuffled.forEach((c) => unplayedOrdered.push(c.value));
    }
  }

  const playedOrdered = [];
  if (played.length) {
    const sortedPlayed = [...played].sort((a, b) => {
      const idxA = playedIndexMap.get(a.promptKey) ?? -1;
      const idxB = playedIndexMap.get(b.promptKey) ?? -1;
      if (idxA !== idxB) return idxA - idxB;
      const blockDiff = promptDateBlock(a.addedAtMs) - promptDateBlock(b.addedAtMs);
      if (blockDiff !== 0) return blockDiff;
      return (a.addedAtMs ?? 0) - (b.addedAtMs ?? 0);
    });
    const cohortSize = Math.max(1, Math.min(10, Math.floor(sortedPlayed.length / 4) || 1));
    for (let i = 0; i < sortedPlayed.length; i += cohortSize) {
      const chunk = shuffleArray(sortedPlayed.slice(i, i + cohortSize), randomFn);
      chunk.forEach((c) => playedOrdered.push(c.value));
    }
  }

  return [...unplayedOrdered, ...playedOrdered];
}

export function pickImposterPrompt(
  packs,
  selectedIds,
  mode,
  playedKeysInput,
  recentlyUsedKeys = [],
  randomFn = Math.random
) {
  const activePacks = packs.filter(
    (p) => isPackForImposter(p) && p.mode === mode && selectedIds.has(p.id)
  );

  if (mode === GameMode.WORDS) {
    const candidates = activePacks.flatMap((pack) =>
      (pack.wordItems ?? []).map((item) => ({
        value: { pack, item },
        promptKey: `W:${item.id}`,
        addedAtMs: resolveItemAddedAtMs(item)
      }))
    );
    const chosen = pickOldestDateBlockCandidate({
      candidates,
      playedKeys: playedKeysInput,
      recentlyUsedKeys,
      randomFn
    });
    if (!chosen) return null;
    const { pack, item } = chosen.value;
    return {
      promptKey: chosen.promptKey,
      packId: pack.id,
      prompt: {
        type: GameMode.WORDS,
        packTitle: pack.title,
        category: item.category,
        word: item.word
      }
    };
  }

  const candidates = activePacks.flatMap((pack) =>
    (pack.questionItems ?? []).map((item) => ({
      value: { pack, item },
      promptKey: `Q:${item.id}`,
      addedAtMs: resolveItemAddedAtMs(item)
    }))
  );
  const chosen = pickOldestDateBlockCandidate({
    candidates,
    playedKeys: playedKeysInput,
    recentlyUsedKeys,
    randomFn
  });
  if (!chosen) return null;
  const { pack, item } = chosen.value;
  return {
    promptKey: chosen.promptKey,
    packId: pack.id,
    prompt: {
      type: GameMode.QUESTIONS,
      packTitle: pack.title,
      category: item.category,
      mainQuestion: item.mainQuestion,
      imposterQuestion: item.imposterQuestion
    }
  };
}

// ==================== JUST ONE ====================

export function resolveJustOneDeckSize(playerCount, mode) {
  const safePlayers = Math.max(3, playerCount);
  switch (mode) {
    case JustOneDeckLengthMode.CLASSIC_13:
      return 13;
    case JustOneDeckLengthMode.ONE_TURN_EACH:
      return safePlayers;
    case JustOneDeckLengthMode.TWO_TURNS_EACH:
      return safePlayers * 2;
    case JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS:
    default:
      return Math.max(13, safePlayers);
  }
}

export function isHyphenatedJustOneClue(clue) {
  return (clue ?? "").trim().includes("-");
}

export function doesJustOneClueContainMysteryWord(clue, mysteryWord) {
  const cleanClue = normalizeJustOneClue(clue);
  const cleanTarget = normalizeJustOneClue(mysteryWord);
  if (!cleanClue || !cleanTarget) return false;

  const targetTokens = [
    cleanTarget,
    ...String(mysteryWord ?? "")
      .trim()
      .split(/\s+/)
      .map(normalizeJustOneClue)
      .filter(Boolean)
  ];

  return targetTokens.some((tok) => {
    if (!tok) return false;
    if (cleanClue === tok) return true;
    if (tok.length >= 3 && cleanClue.includes(tok)) return true;
    if (cleanClue.length >= 3 && tok.includes(cleanClue)) return true;
    return false;
  });
}

export function getJustOneClueValidationError(clue, mysteryWord = "") {
  const trimmed = (clue ?? "").trim();
  if (!trimmed.length) return "Enter a 1-word clue.";
  if (/\s+/.test(trimmed)) {
    return "Not allowed: Only 1-word clues allowed (no spaces). Reminder: no spaces, no acronyms, and no unnatural hyphenated words — please enter a legal word.";
  }
  if (!/[A-Za-z0-9]/.test(trimmed)) {
    return "Not allowed: Enter a real 1-word clue (no spaces, acronyms, or unnatural hyphenated words).";
  }
  if (/^(?:[A-Za-z]\.){2,}[A-Za-z]?$/.test(trimmed)) {
    return "Not allowed: Acronyms (like U.S.A.) aren't allowed. Reminder: enter 1 legal full word with no spaces, acronyms, or unnatural hyphenated words.";
  }
  if (trimmed.includes("-")) {
    return "Not allowed: Hyphenated words aren't allowed (no unnatural hyphenated words). Reminder: enter 1 legal single word with no spaces or acronyms.";
  }
  const lettersOnly = trimmed.replace(/[^A-Za-z]/g, "");
  if (lettersOnly.length >= 2 && /^[A-Z]{2,}$/.test(lettersOnly)) {
    return "Not allowed: Acronyms or all-caps abbreviations (like NASA or LOL) aren't allowed. Reminder: write 1 legal full word with no spaces or unnatural hyphenated words.";
  }
  if (mysteryWord && doesJustOneClueContainMysteryWord(trimmed, mysteryWord)) {
    return "Not allowed: Your clue cannot contain or be part of the mystery word. Enter a different legal 1-word clue.";
  }
  return null;
}

export function isSingleWordClueValid(clue, mysteryWord = "") {
  return getJustOneClueValidationError(clue, mysteryWord) === null;
}

export function normalizeJustOneClue(raw) {
  return (raw ?? "").trim().toLowerCase().replace(/[^a-z0-9]/g, "");
}

export function clueStemKey(raw) {
  const clean = normalizeJustOneClue(raw);
  if (clean.length <= 3) return clean;
  if (clean.endsWith("ies") && clean.length > 4) {
    return clean.slice(0, -3) + "y";
  }
  if (
    clean.endsWith("ches") ||
    clean.endsWith("shes") ||
    clean.endsWith("sses") ||
    clean.endsWith("xes") ||
    clean.endsWith("zes")
  ) {
    return clean.slice(0, -2);
  }
  if (clean.endsWith("s") && !clean.endsWith("ss")) {
    return clean.slice(0, -1);
  }
  if (clean.endsWith("ing") && clean.length > 5) {
    const base = clean.slice(0, -3);
    if (base.length >= 2 && base[base.length - 1] === base[base.length - 2]) {
      return base.slice(0, -1);
    }
    return base;
  }
  if (clean.endsWith("ed") && clean.length > 4) {
    const base = clean.slice(0, -2);
    if (base.length >= 2 && base[base.length - 1] === base[base.length - 2]) {
      return base.slice(0, -1);
    }
    return base;
  }
  return clean;
}

function foldSpellingVariants(stem) {
  if (!stem) return stem;
  const phonetic = stem.replace(/ph/g, "f").replace(/ck/g, "k");
  let out = "";
  let prev = null;
  for (const ch of phonetic) {
    if (ch !== prev) {
      out += ch;
      prev = ch;
    }
  }
  return out;
}

function damerauLevenshteinDistance(a, b) {
  if (a === b) return 0;
  if (!a.length) return b.length;
  if (!b.length) return a.length;

  const dp = Array.from({ length: a.length + 1 }, () => new Array(b.length + 1).fill(0));
  for (let i = 0; i <= a.length; i++) dp[i][0] = i;
  for (let j = 0; j <= b.length; j++) dp[0][j] = j;

  for (let i = 1; i <= a.length; i++) {
    for (let j = 1; j <= b.length; j++) {
      const cost = a[i - 1] === b[j - 1] ? 0 : 1;
      let best = Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost);
      if (i > 1 && j > 1 && a[i - 1] === b[j - 2] && a[i - 2] === b[j - 1]) {
        best = Math.min(best, dp[i - 2][j - 2] + 1);
      }
      dp[i][j] = best;
    }
  }
  return dp[a.length][b.length];
}

function isAllowedFirstCharSubstitution(a, b) {
  if (a.length !== b.length || !a.length) return true;
  if (a[0] === b[0]) return true;
  if (a.slice(1) !== b.slice(1)) return true;
  const pair = [a[0], b[0]].sort().join("");
  return pair === "ck" || pair === "cs";
}

export function areJustOneWordsSimilar(first, second) {
  const stemA = clueStemKey(first);
  const stemB = clueStemKey(second);
  if (!stemA || !stemB) return false;
  if (stemA === stemB) return true;

  const maxLen = Math.max(stemA.length, stemB.length);
  const minLen = Math.min(stemA.length, stemB.length);
  if (maxLen <= 3 || minLen <= 2) return false;

  const foldA = foldSpellingVariants(stemA);
  const foldB = foldSpellingVariants(stemB);
  if (maxLen >= 5 && foldA === foldB) return true;

  const distStem = damerauLevenshteinDistance(stemA, stemB);
  if (
    stemA.length === stemB.length &&
    maxLen >= 4 &&
    distStem === 1 &&
    [...stemA].sort().join("") === [...stemB].sort().join("")
  ) {
    return true;
  }

  const distFold = damerauLevenshteinDistance(foldA, foldB);
  if (maxLen >= 6 && minLen >= 5 && (distStem <= 1 || distFold <= 1)) {
    if (distStem <= 1 && isAllowedFirstCharSubstitution(stemA, stemB)) return true;
    if (distFold <= 1 && isAllowedFirstCharSubstitution(foldA, foldB)) return true;
  }

  if (maxLen >= 8 && minLen >= 6 && (distStem <= 2 || distFold <= 2)) {
    if (stemA[0] === stemB[0] || foldA[0] === foldB[0]) return true;
  }

  return false;
}

export function cluesMatchMysteryWord(clue, mysteryWord) {
  if (doesJustOneClueContainMysteryWord(clue, mysteryWord)) return true;
  if (areJustOneWordsSimilar(clue, mysteryWord)) return true;
  const tokens = (mysteryWord ?? "").trim().split(/\s+/).filter(Boolean);
  return tokens.some((t) => areJustOneWordsSimilar(clue, t));
}

export function autoFlagDuplicateClues(clues, mysteryWord) {
  return clues.map((clue, index) => {
    const isDuplicate = clues.some(
      (other, otherIdx) => otherIdx !== index && areJustOneWordsSimilar(clue.rawText, other.rawText)
    );
    const matchesTarget = cluesMatchMysteryWord(clue.rawText, mysteryWord);
    const isInvalidOrHyphen =
      String(clue.rawText ?? "").includes("-") || getJustOneClueValidationError(clue.rawText, mysteryWord) !== null;
    return {
      ...clue,
      isAutoCanceled: isDuplicate || matchesTarget || isInvalidOrHyphen,
      isManuallyOverridden: false
    };
  });
}

export function isJustOneClueCanceled(clue) {
  return clue.isManuallyOverridden ? !clue.isAutoCanceled : clue.isAutoCanceled;
}

export function applyJustOneScoreStep(wonCount, deckRemaining, outcome) {
  if (deckRemaining <= 0) {
    return {
      nextWonCount: wonCount,
      nextDeckRemaining: 0,
      deckCardsConsumed: 0,
      extraPenaltyFromWonPile: false
    };
  }
  if (outcome === JustOneOutcome.CORRECT) {
    return {
      nextWonCount: wonCount + 1,
      nextDeckRemaining: Math.max(0, deckRemaining - 1),
      deckCardsConsumed: 1,
      extraPenaltyFromWonPile: false
    };
  }
  return {
    nextWonCount: wonCount,
    nextDeckRemaining: Math.max(0, deckRemaining - 1),
    deckCardsConsumed: 1,
    extraPenaltyFromWonPile: false
  };
}

export function computeJustOneTierTitle(wonCount, totalDeckCards) {
  const safeTotal = Math.max(1, Number(totalDeckCards) || 13);
  const clampedWon = Math.max(0, Math.min(safeTotal, Number(wonCount) || 0));
  const normalizedScore =
    safeTotal === 13
      ? clampedWon
      : clampedWon >= safeTotal
        ? 13
        : Math.min(12, Math.max(0, Math.floor((clampedWon * 13 + Math.floor(safeTotal / 2)) / safeTotal)));

  if (normalizedScore >= 13) return "Perfect score! Can you do it again?";
  if (normalizedScore === 12) return "Incredible! Your friends must be impressed?";
  if (normalizedScore === 11) return "Awesome! That's a score worth celebrating!";
  if (normalizedScore >= 9) return "Wow, not bad at all!";
  if (normalizedScore >= 7) return "You're in the average. Can you do better?";
  if (normalizedScore >= 4) return "That's a good start. Try again!";
  return "Try again, and again, and again.";
}

// ==================== EMPIRE ====================

export function validateEmpireFakeNames(realNames, fakeInputs) {
  if (!Array.isArray(fakeInputs) || fakeInputs.length !== 3) {
    return "Please enter all 3 fake names.";
  }
  const trimmedFakes = fakeInputs.map((s) => (s ?? "").trim());
  if (trimmedFakes.some((s) => !s)) {
    return "All 3 fake names are required.";
  }
  const seenFakes = new Set();
  for (const fake of trimmedFakes) {
    const key = fake.toLowerCase();
    if (seenFakes.has(key)) {
      return `"${fake}" is entered twice in the fake names.`;
    }
    seenFakes.add(key);
  }
  const realKeys = new Set(realNames.map((n) => (n ?? "").trim().toLowerCase()));
  for (const fake of trimmedFakes) {
    if (realKeys.has(fake.toLowerCase())) {
      return `"${fake}" was already given by a player. Pick a different fake name.`;
    }
  }
  return null;
}

export function buildShuffledEmpireList(realNames, fakeNames, randomFn = Math.random) {
  const realEntries = realNames
    .map((raw, idx) => ({ clean: (raw ?? "").trim(), idx }))
    .filter((x) => x.clean.length > 0)
    .map(({ clean, idx }) => ({
      id: `real_${idx}`,
      name: clean,
      isFake: false,
      isMarkedOff: false
    }));

  const fakeEntries = fakeNames
    .map((raw, idx) => ({ clean: (raw ?? "").trim(), idx }))
    .filter((x) => x.clean.length > 0)
    .map(({ clean, idx }) => ({
      id: `fake_${idx}`,
      name: clean,
      isFake: true,
      isMarkedOff: false
    }));

  return shuffleArray([...realEntries, ...fakeEntries], randomFn);
}

export function orderEmpireEntriesForBoard(entries, filter = "ALL") {
  const indexed = (entries || []).map((entry, idx) => ({
    entry,
    readOrder: idx + 1
  }));
  const remaining = indexed.filter(({ entry }) => !entry.isMarkedOff);
  if (filter === "REMAINING") {
    return remaining;
  }
  return [...remaining, ...indexed.filter(({ entry }) => entry.isMarkedOff)];
}

// ==================== MAFIA ====================

export const MIN_MAFIA_PLAYERS = 4;

export const MafiaFaction = {
  MAFIA: "MAFIA",
  TOWN: "TOWN",
  NEUTRAL: "NEUTRAL"
};

export const MafiaFactionLabel = {
  MAFIA: "Mafia Team",
  TOWN: "Town Team",
  NEUTRAL: "Neutral"
};

export const MafiaRole = {
  MAFIA: {
    id: "MAFIA",
    displayName: "Mafia",
    faction: MafiaFaction.MAFIA,
    factionLabel: "Mafia Team",
    shortTagline: "Eliminate Town at night",
    roleDescription:
      "Blend in during the Day. Each Night, quietly agree with any fellow Mafia on one living player to eliminate.",
    detectiveResultIsMafia: true
  },
  GODFATHER: {
    id: "GODFATHER",
    displayName: "Godfather",
    faction: MafiaFaction.MAFIA,
    factionLabel: "Mafia Team",
    shortTagline: "Mafia boss · looks Innocent",
    roleDescription:
      "You lead the Mafia at Night to eliminate Town players, but if the Detective checks you, you appear Innocent!",
    detectiveResultIsMafia: false
  },
  DOCTOR: {
    id: "DOCTOR",
    displayName: "Doctor",
    faction: MafiaFaction.TOWN,
    factionLabel: "Town Team",
    shortTagline: "Save 1 player each night",
    roleDescription:
      "Each Night, silently pick one living player (including yourself) to protect from Mafia—just never the same person two nights in a row.",
    detectiveResultIsMafia: false
  },
  DETECTIVE: {
    id: "DETECTIVE",
    displayName: "Detective",
    faction: MafiaFaction.TOWN,
    factionLabel: "Town Team",
    shortTagline: "Inspect 1 player at night",
    roleDescription:
      "Each Night, point to one living player to learn whether they are Mafia or Innocent (watch out—the Godfather reads as Innocent!).",
    detectiveResultIsMafia: false
  },
  VILLAGER: {
    id: "VILLAGER",
    displayName: "Villager",
    faction: MafiaFaction.TOWN,
    factionLabel: "Town Team",
    shortTagline: "Spot clues & vote Mafia",
    roleDescription:
      "You have no Night ability. Listen closely during Day discussions, catch bluffs, and vote out the Mafia.",
    detectiveResultIsMafia: false
  },
  JESTER: {
    id: "JESTER",
    displayName: "Jester",
    faction: MafiaFaction.NEUTRAL,
    factionLabel: "Neutral",
    shortTagline: "Win if Town votes you out",
    roleDescription:
      "You win solo immediately if the Town votes to eliminate you during the Day! Act suspicious enough to draw votes without dying at Night.",
    detectiveResultIsMafia: false
  },
  MAYOR: {
    id: "MAYOR",
    displayName: "Mayor",
    faction: MafiaFaction.TOWN,
    factionLabel: "Town Team",
    shortTagline: "2× vote weight when revealed",
    roleDescription:
      "You are on the Town team. During any Day vote, you may reveal your Mayor role so your vote counts double.",
    detectiveResultIsMafia: false
  }
};

export const MafiaEliminationReason = {
  NIGHT_KILL: "NIGHT_KILL",
  DAY_VOTE: "DAY_VOTE"
};

export const MafiaWinner = {
  TOWN: { id: "TOWN", title: "Town Wins!" },
  MAFIA: { id: "MAFIA", title: "Mafia Wins!" },
  JESTER: { id: "JESTER", title: "Jester Wins!" }
};

export function recommendedMafiaCount(playerCount) {
  if (playerCount <= 6) return 1;
  if (playerCount <= 10) return 2;
  return 3;
}

export function maxAllowedMafiaCount(playerCount) {
  if (playerCount < MIN_MAFIA_PLAYERS) return 1;
  return Math.max(1, Math.floor((playerCount - 1) / 2));
}

export function validateMafiaRoleConfig(playerCount, config) {
  if (playerCount < MIN_MAFIA_PLAYERS) {
    return `Add at least ${MIN_MAFIA_PLAYERS} players (5+ recommended) to play Mafia.`;
  }
  if (config.mafiaCount < 1) {
    return "At least 1 Mafia role is required.";
  }
  const maxMafia = maxAllowedMafiaCount(playerCount);
  if (config.mafiaCount > maxMafia) {
    return `Too many Mafia for ${playerCount} players (max ${maxMafia}).`;
  }
  const nonMafiaSpecials = [
    config.includeDoctor,
    config.includeDetective,
    config.includeJester,
    config.includeMayor
  ].filter(Boolean).length;
  if (config.mafiaCount + nonMafiaSpecials > playerCount) {
    return `Too many special roles for ${playerCount} players — turn off a bonus role or add players.`;
  }
  const townCount = playerCount - config.mafiaCount - (config.includeJester ? 1 : 0);
  if (townCount < 1) {
    return "At least 1 Town player is required.";
  }
  return null;
}

export function buildMafiaRolePool(playerCount, config) {
  const err = validateMafiaRoleConfig(playerCount, config);
  if (err) throw new Error(err);

  const pool = [];
  if (config.includeGodfather && config.mafiaCount >= 1) {
    pool.push(MafiaRole.GODFATHER);
    for (let i = 0; i < config.mafiaCount - 1; i++) pool.push(MafiaRole.MAFIA);
  } else {
    for (let i = 0; i < config.mafiaCount; i++) pool.push(MafiaRole.MAFIA);
  }

  if (config.includeDoctor) pool.push(MafiaRole.DOCTOR);
  if (config.includeDetective) pool.push(MafiaRole.DETECTIVE);
  if (config.includeMayor) pool.push(MafiaRole.MAYOR);
  if (config.includeJester) pool.push(MafiaRole.JESTER);

  while (pool.length < playerCount) {
    pool.push(MafiaRole.VILLAGER);
  }
  return pool;
}

export function dealMafiaPlayers(playerNames, config, randomFn = Math.random) {
  const shuffledRoles = shuffleArray(buildMafiaRolePool(playerNames.length, config), randomFn);
  return playerNames.map((name, index) => ({
    id: `mafia_p_${index}_${name.trim().toLowerCase().replace(/\s+/g, "_")}`,
    name: name.trim(),
    circleIndex: index,
    role: shuffledRoles[index],
    isAlive: true,
    hasViewedRole: false,
    isMayorRevealed: false,
    eliminatedRound: null,
    eliminatedReason: null
  }));
}

export function evaluateMafiaWinner(players, justEliminatedDayVotePlayer = null) {
  if (justEliminatedDayVotePlayer?.role?.id === MafiaRole.JESTER.id) {
    return {
      winner: MafiaWinner.JESTER,
      reason: `${justEliminatedDayVotePlayer.name} was the Jester and tricked the Town into voting them out!`
    };
  }
  const living = players.filter((p) => p.isAlive);
  const livingMafia = living.filter((p) => p.role.faction === MafiaFaction.MAFIA).length;
  const livingNonMafia = living.filter((p) => p.role.faction !== MafiaFaction.MAFIA).length;

  if (livingMafia === 0) {
    return {
      winner: MafiaWinner.TOWN,
      reason: "All Mafia members have been eliminated."
    };
  }
  if (livingMafia >= livingNonMafia) {
    return {
      winner: MafiaWinner.MAFIA,
      reason: "The Mafia now equals or outnumbers the remaining players."
    };
  }
  return null;
}

export function resolveMafiaNight(players, mafiaTargetId, doctorSaveId, roundNumber) {
  const target = players.find((p) => p.id === mafiaTargetId && p.isAlive) ?? null;
  if (!target) {
    return {
      updatedPlayers: players,
      eliminatedPlayer: null,
      wasSaved: false,
      logEntry: `Night ${roundNumber}: No one was eliminated.`
    };
  }

  if (doctorSaveId && doctorSaveId === target.id) {
    return {
      updatedPlayers: players,
      eliminatedPlayer: null,
      wasSaved: true,
      logEntry: `Night ${roundNumber}: Doctor saved ${target.name} from elimination.`
    };
  }

  const updatedPlayers = players.map((p) =>
    p.id === target.id
      ? {
          ...p,
          isAlive: false,
          eliminatedRound: roundNumber,
          eliminatedReason: MafiaEliminationReason.NIGHT_KILL
        }
      : p
  );
  const eliminatedPlayer = updatedPlayers.find((p) => p.id === target.id);
  return {
    updatedPlayers,
    eliminatedPlayer,
    wasSaved: false,
    logEntry: `Night ${roundNumber}: ${eliminatedPlayer.name} was eliminated (${eliminatedPlayer.role.displayName}).`
  };
}

// ==================== ACT YOUR AGE ====================

export const MIN_ACT_YOUR_AGE_PLAYERS = 3;
export const ACT_YOUR_AGE_HAND_SIZE = 5;
export const MIN_ACT_YOUR_AGE = 1;
export const MAX_ACT_YOUR_AGE = 100;

export const DIRECT_AGE_GIVEAWAY_REGEX =
  /\b(?:how old are you|what(?:'s| is) your age|what year were you born|when were you born|what decade were you born|what grade are you in|what generation are you|are you a (?:boomer|millennial|gen ?z|gen ?x|baby boomer|teenager|toddler|senior citizen))\b/i;

export function isActYourAgeQuestionValid(question) {
  const trimmed = (question ?? "").trim();
  if (trimmed.length < 10 || trimmed.length > 150) return false;
  return !DIRECT_AGE_GIVEAWAY_REGEX.test(trimmed);
}

export function ageBracketLabelAndTip(age) {
  if (age <= 4) {
    return [
      `Toddler / Preschool (${age})`,
      "Short simple sentences, big curiosity, naps, and favorite snacks."
    ];
  }
  if (age <= 9) {
    return [
      `Elementary Kid (${age})`,
      "Recess games, cartoons, losing teeth, and big enthusiasm."
    ];
  }
  if (age <= 13) {
    return [
      `Pre-Teen (${age})`,
      "Growing independence, weekend hobbies, friends, and favorite shows."
    ];
  }
  if (age <= 18) {
    return [
      `Teenager (${age})`,
      "High school life, learning to drive, late nights, and hanging out."
    ];
  }
  if (age <= 25) {
    return [
      `Young Adult (${age})`,
      "First apartment energy, takeout, staying out late, figuring life out."
    ];
  }
  if (age <= 39) {
    return [
      `Thirties Vibe (${age})`,
      "Busy schedules, strong coffee opinions, errands, and hosting friends."
    ];
  }
  if (age <= 59) {
    return [
      `Mid-Life Pro (${age})`,
      "Classic music nostalgia, practical advice, comfort routines, and travel."
    ];
  }
  if (age <= 79) {
    return [
      `Golden Years (${age})`,
      "Unrushed mornings, lifetime stories, favorite hobbies, and early dinners."
    ];
  }
  return [
    `Legend Status (${age})`,
    "Decades of perspective, sharp wit, zero rush, and bold honesty."
  ];
}

export function buildShuffledAgeDeck(randomFn = Math.random) {
  const ages = Array.from({ length: MAX_ACT_YOUR_AGE - MIN_ACT_YOUR_AGE + 1 }, (_, i) => i + MIN_ACT_YOUR_AGE);
  return shuffleArray(ages, randomFn);
}

export function playCardAndDrawReplacement(
  currentHand,
  playedCardId,
  drawPile,
  discardPile,
  randomFn = Math.random
) {
  const playedCard = currentHand.find((c) => c.id === playedCardId) ?? null;
  if (!playedCard) {
    return {
      updatedHand: currentHand,
      updatedDrawPile: drawPile,
      updatedDiscardPile: discardPile,
      drawnReplacementCard: null
    };
  }

  const keptCards = currentHand.filter((c) => c.id !== playedCardId);
  let nextDraw = [...drawPile];
  let nextDiscard = [...discardPile, playedCard];

  if (nextDraw.length === 0 && nextDiscard.length > 0) {
    const recyclable = discardPile.length > 0 ? discardPile : nextDiscard;
    nextDraw = shuffleArray(recyclable, randomFn);
    nextDiscard = discardPile.length > 0 ? [playedCard] : [];
  }

  const replacement = nextDraw[0] ?? null;
  const remainingDraw = replacement ? nextDraw.slice(1) : [];
  const updatedHand = replacement ? [...keptCards, replacement] : keptCards;

  return {
    updatedHand,
    updatedDrawPile: remainingDraw,
    updatedDiscardPile: nextDiscard,
    drawnReplacementCard: replacement
  };
}

export function getOrderedActYourAgeGuessers(players, actorIndex) {
  if (!Array.isArray(players) || players.length <= 1) return [];
  const safeActorIdx = ((Number(actorIndex) || 0) % players.length + players.length) % players.length;
  const ordered = [];
  for (let offset = 1; offset < players.length; offset++) {
    ordered.push(players[(safeActorIdx + offset) % players.length]);
  }
  return ordered;
}

export function scoreActYourAgeTurn({
  turnNumber,
  rotationNumber,
  actor,
  secretAge,
  guessers,
  guesses,
  askedQuestions
}) {
  const distances = guessers
    .filter((p) => Number.isFinite(guesses[p.id]))
    .map((p) => ({
      player: p,
      guessedAge: guesses[p.id],
      distance: Math.abs(guesses[p.id] - secretAge)
    }));

  const minDistance = distances.length
    ? Math.min(...distances.map((d) => d.distance))
    : Number.MAX_SAFE_INTEGER;
  const closestPlayerIds = new Set(
    distances.filter((d) => d.distance === minDistance).map((d) => d.player.id)
  );
  const exactMatchCount = distances.filter((d) => d.distance === 0).length;
  const exactMatchAwardedToActor = exactMatchCount > 0;
  const actorMissedPenalty = distances.length > 0 && minDistance > 10;
  const actorPointsDelta = exactMatchCount > 0 ? exactMatchCount : actorMissedPenalty ? -1 : 0;

  const guessOutcomes = [...distances]
    .sort((a, b) => a.distance - b.distance || a.player.circleIndex - b.player.circleIndex)
    .map(({ player, guessedAge, distance }) => {
      const isClosestWinner = closestPlayerIds.has(player.id);
      const isExactHit = distance === 0;
      const pointsAwarded = isExactHit ? 2 : isClosestWinner ? 1 : 0;
      return {
        playerId: player.id,
        playerName: player.name,
        guessedAge,
        distance,
        isClosestWinner,
        isExactHit,
        pointsAwarded
      };
    });

  return {
    turnNumber,
    rotationNumber,
    actorId: actor.id,
    actorName: actor.name,
    secretAge,
    closestPlayerIds,
    minDistance,
    exactMatchCount,
    exactMatchAwardedToActor,
    actorMissedPenalty,
    actorPointsDelta,
    guessOutcomes,
    askedQuestions
  };
}

// ==================== ONE NIGHT ULTIMATE WEREWOLF ====================

export const MIN_WEREWOLF_PLAYERS = 3;
export const MAX_WEREWOLF_PLAYERS = 10;
export const WEREWOLF_CENTER_CARD_COUNT = 3;
export const WEREWOLF_NIGHT_BUFFER_SECONDS = 3;
export const WEREWOLF_DEFAULT_CUE_PAUSE_SECONDS = 3;

export const WerewolfTeam = {
  VILLAGE: "VILLAGE",
  EVIL: "EVIL",
  INDEPENDENT: "INDEPENDENT"
};

export const WerewolfTeamLabel = {
  VILLAGE: "Village Team",
  EVIL: "Evil Team",
  INDEPENDENT: "Independent"
};

export const WerewolfRole = {
  WEREWOLF: {
    id: "WEREWOLF",
    displayName: "Werewolf",
    team: WerewolfTeam.EVIL,
    teamLabel: "Evil Team",
    maxCards: 2,
    wakeOrder: 1,
    summary: "Sees other Werewolves during the Night turn. If alone, peeks at 1 Center card.",
    nightPrompt:
      "Look for any fellow Werewolves below. If you are the Lone Wolf, tap 1 Center card to peek at it."
  },
  MINION: {
    id: "MINION",
    displayName: "Minion",
    team: WerewolfTeam.EVIL,
    teamLabel: "Evil Team",
    maxCards: 1,
    wakeOrder: 2,
    summary:
      "Learns who the Werewolves are during Night. Helps Evil survive without Wolves knowing them.",
    nightPrompt:
      "Learn which players hold Werewolf cards and protect them during Day discussion."
  },
  SEER: {
    id: "SEER",
    displayName: "Seer",
    team: WerewolfTeam.VILLAGE,
    teamLabel: "Village Team",
    maxCards: 1,
    wakeOrder: 3,
    summary: "May look at 1 other player's starting card OR 2 Center cards during the night.",
    nightPrompt:
      "Choose ONE action: view 1 other player's card, or peek at 2 Center cards."
  },
  ROBBER: {
    id: "ROBBER",
    displayName: "Robber",
    team: WerewolfTeam.VILLAGE,
    teamLabel: "Village Team",
    maxCards: 1,
    wakeOrder: 4,
    summary: "May swap their card with another player's card, then view their new role.",
    nightPrompt:
      "Optionally tap 1 other player to steal their card and immediately see your new role."
  },
  TROUBLEMAKER: {
    id: "TROUBLEMAKER",
    displayName: "Troublemaker",
    team: WerewolfTeam.VILLAGE,
    teamLabel: "Village Team",
    maxCards: 1,
    wakeOrder: 5,
    summary: "May swap the cards of 2 other players without looking at either one.",
    nightPrompt:
      "Optionally select 2 other players to silently swap their cards after Robber acts."
  },
  DRUNK: {
    id: "DRUNK",
    displayName: "Drunk",
    team: WerewolfTeam.VILLAGE,
    teamLabel: "Village Team",
    maxCards: 1,
    wakeOrder: 6,
    summary: "Must swap their card with 1 Center card without looking at their new card.",
    nightPrompt:
      "Tap 1 Center card to blindly swap your card with it."
  },
  INSOMNIAC: {
    id: "INSOMNIAC",
    displayName: "Insomniac",
    team: WerewolfTeam.VILLAGE,
    teamLabel: "Village Team",
    maxCards: 1,
    wakeOrder: 7,
    summary: "Checks their own final card right before dawn to see whether it was swapped.",
    nightPrompt:
      "Complete a Night Watch decoy now; you will inspect your final role in the Morning Check pass."
  },
  VILLAGER: {
    id: "VILLAGER",
    displayName: "Villager",
    team: WerewolfTeam.VILLAGE,
    teamLabel: "Village Team",
    maxCards: 3,
    wakeOrder: null,
    summary: "No night swap ability. Uses decoy Night Watch taps so other players cannot read your turn.",
    nightPrompt:
      "Tap 2 Night Watch seals to keep your turn timing identical to active night roles."
  },
  TANNER: {
    id: "TANNER",
    displayName: "Tanner",
    team: WerewolfTeam.INDEPENDENT,
    teamLabel: "Independent",
    maxCards: 1,
    wakeOrder: null,
    summary: "Hates their job and wins ONLY if they are voted out during the day.",
    nightPrompt:
      "Tap 2 Night Watch seals to blend in, then convince the Village to eliminate you."
  },
  HUNTER: {
    id: "HUNTER",
    displayName: "Hunter",
    team: WerewolfTeam.VILLAGE,
    teamLabel: "Village Team",
    maxCards: 1,
    wakeOrder: null,
    summary: "If voted out during the day, the player the Hunter voted for is also eliminated.",
    nightPrompt:
      "Tap 2 Night Watch seals to blend in and listen carefully during Day debate."
  }
};

export const WEREWOLF_ROLE_LIST = [
  WerewolfRole.WEREWOLF,
  WerewolfRole.MINION,
  WerewolfRole.SEER,
  WerewolfRole.ROBBER,
  WerewolfRole.TROUBLEMAKER,
  WerewolfRole.DRUNK,
  WerewolfRole.INSOMNIAC,
  WerewolfRole.VILLAGER,
  WerewolfRole.TANNER,
  WerewolfRole.HUNTER
];

export const WEREWOLF_CANONICAL_NIGHT_ORDER = [
  WerewolfRole.WEREWOLF,
  WerewolfRole.MINION,
  WerewolfRole.SEER,
  WerewolfRole.ROBBER,
  WerewolfRole.TROUBLEMAKER,
  WerewolfRole.DRUNK,
  WerewolfRole.INSOMNIAC
];

export const WerewolfWinningSide = {
  VILLAGE: { id: "VILLAGE", title: "Village Team Wins!" },
  WEREWOLVES: { id: "WEREWOLVES", title: "Werewolf Team Wins!" },
  TANNER_SOLO: { id: "TANNER_SOLO", title: "Tanner Wins Alone!" },
  TANNER_AND_VILLAGE: { id: "TANNER_AND_VILLAGE", title: "Tanner & Village Both Win!" },
  MINION_EVIL: { id: "MINION_EVIL", title: "Evil Team (Minion) Wins!" },
  NOBODY_ALL_LOSE: { id: "NOBODY_ALL_LOSE", title: "Village Misvoted — Nobody Wins!" }
};

export function recommendedWerewolfCounts(playerCount) {
  const clamped = Math.max(MIN_WEREWOLF_PLAYERS, Math.min(MAX_WEREWOLF_PLAYERS, playerCount));
  const presets = {
    3: { WEREWOLF: 2, SEER: 1, ROBBER: 1, TROUBLEMAKER: 1, VILLAGER: 1 },
    4: { WEREWOLF: 2, SEER: 1, ROBBER: 1, TROUBLEMAKER: 1, DRUNK: 1, VILLAGER: 1 },
    5: { WEREWOLF: 2, SEER: 1, ROBBER: 1, TROUBLEMAKER: 1, DRUNK: 1, INSOMNIAC: 1, VILLAGER: 1 },
    6: { WEREWOLF: 2, MINION: 1, SEER: 1, ROBBER: 1, TROUBLEMAKER: 1, DRUNK: 1, INSOMNIAC: 1, VILLAGER: 1 },
    7: { WEREWOLF: 2, MINION: 1, SEER: 1, ROBBER: 1, TROUBLEMAKER: 1, DRUNK: 1, INSOMNIAC: 1, TANNER: 1, HUNTER: 1 },
    8: { WEREWOLF: 2, MINION: 1, SEER: 1, ROBBER: 1, TROUBLEMAKER: 1, DRUNK: 1, INSOMNIAC: 1, TANNER: 1, HUNTER: 1, VILLAGER: 1 },
    9: { WEREWOLF: 2, MINION: 1, SEER: 1, ROBBER: 1, TROUBLEMAKER: 1, DRUNK: 1, INSOMNIAC: 1, TANNER: 1, HUNTER: 1, VILLAGER: 2 },
    10: { WEREWOLF: 2, MINION: 1, SEER: 1, ROBBER: 1, TROUBLEMAKER: 1, DRUNK: 1, INSOMNIAC: 1, TANNER: 1, HUNTER: 1, VILLAGER: 3 }
  };
  const base = {
    WEREWOLF: 0,
    MINION: 0,
    SEER: 0,
    ROBBER: 0,
    TROUBLEMAKER: 0,
    DRUNK: 0,
    INSOMNIAC: 0,
    VILLAGER: 0,
    TANNER: 0,
    HUNTER: 0
  };
  return { ...base, ...presets[clamped] };
}

export function getWerewolfDeckTotal(deckCounts) {
  return WEREWOLF_ROLE_LIST.reduce((sum, r) => sum + (deckCounts?.[r.id] ?? 0), 0);
}

export function buildWerewolfCardPool(deckCounts) {
  const pool = [];
  for (const role of WEREWOLF_ROLE_LIST) {
    const count = Math.max(0, Math.min(role.maxCards, deckCounts?.[role.id] ?? 0));
    for (let i = 0; i < count; i++) pool.push(role);
  }
  return pool;
}

export function getCanonicalWerewolfNightQueue(deckCounts) {
  return WEREWOLF_CANONICAL_NIGHT_ORDER.filter((role) => (deckCounts?.[role.id] ?? 0) > 0);
}

export function validateWerewolfSetup(playerCount, deckCounts) {
  if (playerCount < MIN_WEREWOLF_PLAYERS) {
    return `Add at least ${MIN_WEREWOLF_PLAYERS} players to play One Night Ultimate Werewolf.`;
  }
  if (playerCount > MAX_WEREWOLF_PLAYERS) {
    return `Maximum ${MAX_WEREWOLF_PLAYERS} players supported for this role deck.`;
  }
  const required = playerCount + WEREWOLF_CENTER_CARD_COUNT;
  const total = getWerewolfDeckTotal(deckCounts);
  if (total < required) {
    const diff = required - total;
    return `Select ${diff} more role card${diff === 1 ? "" : "s"} (${total} / ${required} needed).`;
  }
  if (total > required) {
    const diff = total - required;
    return `Remove ${diff} role card${diff === 1 ? "" : "s"} (${total} / ${required} needed).`;
  }
  return null;
}

export function dealWerewolfGame(playerNames, deckCounts, randomFn = Math.random) {
  const err = validateWerewolfSetup(playerNames.length, deckCounts);
  if (err) throw new Error(err);

  const shuffled = shuffleArray(buildWerewolfCardPool(deckCounts), randomFn);
  const players = playerNames.map((rawName, idx) => {
    const role = shuffled[idx];
    return {
      id: `onuw_p_${idx}_${rawName.trim().toLowerCase().replace(/\s+/g, "_")}`,
      name: rawName.trim(),
      circleIndex: idx,
      initialRole: role,
      currentRole: role
    };
  });
  const centerCards = shuffled.slice(playerNames.length, playerNames.length + WEREWOLF_CENTER_CARD_COUNT);
  return { players, centerCards };
}

export function applyRobberSwap(players, robberPlayerId, targetPlayerId) {
  const robber = players.find((p) => p.id === robberPlayerId);
  const target = players.find((p) => p.id === targetPlayerId && p.id !== robberPlayerId);
  if (!robber || !target) return { players, robberNewRole: null };

  const robberNewRole = target.currentRole;
  const targetNewRole = robber.currentRole;
  const updated = players.map((p) => {
    if (p.id === robber.id) return { ...p, currentRole: robberNewRole };
    if (p.id === target.id) return { ...p, currentRole: targetNewRole };
    return p;
  });
  return { players: updated, robberNewRole };
}

export function applyTroublemakerSwap(players, firstTargetId, secondTargetId) {
  if (!firstTargetId || !secondTargetId || firstTargetId === secondTargetId) return players;
  const first = players.find((p) => p.id === firstTargetId);
  const second = players.find((p) => p.id === secondTargetId);
  if (!first || !second) return players;

  return players.map((p) => {
    if (p.id === first.id) return { ...p, currentRole: second.currentRole };
    if (p.id === second.id) return { ...p, currentRole: first.currentRole };
    return p;
  });
}

export function applyDrunkSwap(players, centerCards, drunkPlayerId, centerIndex) {
  if (centerIndex < 0 || centerIndex >= centerCards.length) return { players, centerCards };
  const drunk = players.find((p) => p.id === drunkPlayerId);
  if (!drunk) return { players, centerCards };

  const oldDrunkRole = drunk.currentRole;
  const oldCenterRole = centerCards[centerIndex];
  const updatedPlayers = players.map((p) =>
    p.id === drunk.id ? { ...p, currentRole: oldCenterRole } : p
  );
  const updatedCenter = centerCards.map((role, idx) =>
    idx === centerIndex ? oldDrunkRole : role
  );
  return { players: updatedPlayers, centerCards: updatedCenter };
}

/**
 * Executes recorded Night intents in strict canonical One Night Ultimate Werewolf wake order:
 * Robber (#4) -> Troublemaker (#5) -> Drunk (#6), regardless of player seating order.
 */
export function resolveCanonicalNightSwaps({
  players,
  centerCards,
  robberTargetPlayerId = null,
  troublemakerSelectedIds = [],
  drunkCenterIndex = null
}) {
  let updatedPlayers = players.map((p) => ({ ...p, currentRole: p.initialRole }));
  let updatedCenter = [...centerCards];

  if (robberTargetPlayerId) {
    const robber = updatedPlayers.find((p) => p.initialRole.id === WerewolfRole.ROBBER.id);
    if (robber && robber.id !== robberTargetPlayerId) {
      updatedPlayers = applyRobberSwap(updatedPlayers, robber.id, robberTargetPlayerId).players;
    }
  }

  if (Array.isArray(troublemakerSelectedIds) && troublemakerSelectedIds.length === 2) {
    updatedPlayers = applyTroublemakerSwap(
      updatedPlayers,
      troublemakerSelectedIds[0],
      troublemakerSelectedIds[1]
    );
  }

  if (drunkCenterIndex !== null && drunkCenterIndex !== undefined) {
    const drunk = updatedPlayers.find((p) => p.initialRole.id === WerewolfRole.DRUNK.id);
    if (drunk) {
      const res = applyDrunkSwap(updatedPlayers, updatedCenter, drunk.id, drunkCenterIndex);
      updatedPlayers = res.players;
      updatedCenter = res.centerCards;
    }
  }

  return { players: updatedPlayers, centerCards: updatedCenter };
}

export function evaluateWerewolfGameResult(players, votesByVoterId) {
  const voteCounts = {};
  players.forEach((p) => {
    voteCounts[p.id] = 0;
  });
  Object.entries(votesByVoterId ?? {}).forEach(([voterId, targetId]) => {
    if (voterId !== targetId && targetId in voteCounts) {
      voteCounts[targetId] += 1;
    }
  });

  const maxVotes = Math.max(0, ...Object.values(voteCounts));
  const eliminatedIds = new Set(
    maxVotes >= 2
      ? Object.entries(voteCounts)
          .filter(([, count]) => count === maxVotes)
          .map(([id]) => id)
      : []
  );

  // Hunter rule with BFS/queue expansion to avoid loops
  const hunterTriggeredByIds = new Set();
  const queue = [...eliminatedIds];
  while (queue.length > 0) {
    const deadId = queue.shift();
    const deadPlayer = players.find((p) => p.id === deadId);
    if (deadPlayer && deadPlayer.currentRole.id === WerewolfRole.HUNTER.id && !hunterTriggeredByIds.has(deadId)) {
      hunterTriggeredByIds.add(deadId);
      const targetId = votesByVoterId?.[deadId];
      if (targetId && targetId !== deadId && !eliminatedIds.has(targetId)) {
        eliminatedIds.add(targetId);
        queue.push(targetId);
      }
    }
  }

  const eliminatedPlayers = players.filter((p) => eliminatedIds.has(p.id));
  const finalWerewolves = players.filter((p) => p.currentRole.id === WerewolfRole.WEREWOLF.id);
  const finalMinions = players.filter((p) => p.currentRole.id === WerewolfRole.MINION.id);

  const werewolfDied = eliminatedPlayers.some((p) => p.currentRole.id === WerewolfRole.WEREWOLF.id);
  const tannerDied = eliminatedPlayers.some((p) => p.currentRole.id === WerewolfRole.TANNER.id);

  let winningSide;
  let winReason;

  if (tannerDied && werewolfDied) {
    const tannerNames = eliminatedPlayers
      .filter((p) => p.currentRole.id === WerewolfRole.TANNER.id)
      .map((p) => p.name)
      .join(", ");
    winningSide = WerewolfWinningSide.TANNER_AND_VILLAGE;
    winReason = `Both the Tanner (${tannerNames}) and a Werewolf were eliminated, so Tanner and Village share the win!`;
  } else if (tannerDied) {
    const tannerNames = eliminatedPlayers
      .filter((p) => p.currentRole.id === WerewolfRole.TANNER.id)
      .map((p) => p.name)
      .join(", ");
    winningSide = WerewolfWinningSide.TANNER_SOLO;
    winReason = `The Tanner (${tannerNames}) was eliminated and no Werewolf died—Tanner wins alone!`;
  } else if (werewolfDied) {
    const wolfNames = eliminatedPlayers
      .filter((p) => p.currentRole.id === WerewolfRole.WEREWOLF.id)
      .map((p) => p.name)
      .join(", ");
    winningSide = WerewolfWinningSide.VILLAGE;
    winReason = `The Village caught Werewolf ${wolfNames}!`;
  } else if (finalWerewolves.length > 0) {
    const survivingWolves = finalWerewolves.map((p) => p.name).join(", ");
    const noKillNote = eliminatedIds.size === 0 ? " (everyone received at most 1 vote)" : "";
    winningSide = WerewolfWinningSide.WEREWOLVES;
    winReason = `No Werewolf was eliminated${noKillNote}. Surviving Werewolves: ${survivingWolves}.`;
  } else if (eliminatedIds.size === 0) {
    winningSide = WerewolfWinningSide.VILLAGE;
    winReason = "All Werewolves were in the Center, and nobody was eliminated (max 1 vote each)!";
  } else if (finalMinions.length > 0) {
    const minionNames = finalMinions.map((p) => p.name).join(", ");
    winningSide = WerewolfWinningSide.MINION_EVIL;
    winReason = `No Werewolves were among players, yet the Village eliminated someone instead of passing—Minion (${minionNames}) wins!`;
  } else {
    const wrongNames = eliminatedPlayers.map((p) => p.name).join(", ");
    winningSide = WerewolfWinningSide.NOBODY_ALL_LOSE;
    winReason = `No Werewolves were in players' hands, yet ${wrongNames} was eliminated!`;
  }

  return {
    winningSide,
    winReason,
    eliminatedPlayerIds: eliminatedIds,
    hunterTriggeredByIds,
    voteCountsByPlayerId: voteCounts,
    votesByVoterId: { ...votesByVoterId }
  };
}

// ==================== HERD MENTALITY ====================

export const HERD_MIN_PLAYERS = 3;
export const HERD_DEFAULT_WIN_TARGET = 8;
export const HERD_MAX_ANSWER_LEN = 48;

const HERD_NON_ALNUM_REGEX = /[^a-z0-9\s]/g;
const HERD_MULTI_SPACE_REGEX = /\s+/g;
const HERD_STOP_ARTICLES = new Set(["a", "an", "the", "my", "some"]);

export function isHerdMentalityQuestionValid(question) {
  const trimmed = String(question ?? "").trim();
  return trimmed.length >= 10 && trimmed.length <= 150;
}

export function normalizeHerdAnswerKey(raw) {
  const ascii = String(raw ?? "")
    .trim()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "");
  const cleaned = ascii
    .toLowerCase()
    .replace(/['’]/g, "")
    .replace(HERD_NON_ALNUM_REGEX, " ")
    .replace(HERD_MULTI_SPACE_REGEX, " ")
    .trim();
  if (!cleaned) return "";
  const tokens = cleaned.split(" ").filter(Boolean);
  const stripped = tokens.length > 1 && HERD_STOP_ARTICLES.has(tokens[0]) ? tokens.slice(1) : tokens;
  return stripped.join(" ");
}

function stemHerdToken(token) {
  if (token.length <= 3) return token;
  if (token.endsWith("ies") && token.length > 4) {
    return `${token.slice(0, -3)}y`;
  }
  if (
    token.endsWith("ches") ||
    token.endsWith("shes") ||
    token.endsWith("sses") ||
    token.endsWith("xes") ||
    token.endsWith("zes")
  ) {
    return token.slice(0, -2);
  }
  if (token.endsWith("s") && !token.endsWith("ss")) {
    return token.slice(0, -1);
  }
  return token;
}

export function herdAnswerStemKey(raw) {
  const norm = normalizeHerdAnswerKey(raw);
  if (!norm) return "";
  return norm.split(" ").map(stemHerdToken).join(" ");
}

function herdCompactKey(raw) {
  return herdAnswerStemKey(raw).replace(/\s+/g, "");
}

export function areHerdAnswersSimilar(first, second) {
  const normA = normalizeHerdAnswerKey(first);
  const normB = normalizeHerdAnswerKey(second);
  if (!normA || !normB) return false;
  if (normA === normB) return true;

  const stemA = herdAnswerStemKey(first);
  const stemB = herdAnswerStemKey(second);
  if (stemA === stemB) return true;

  const compactA = herdCompactKey(first);
  const compactB = herdCompactKey(second);
  if (compactA === compactB) return true;

  const minLen = Math.min(compactA.length, compactB.length);
  const maxLen = Math.max(compactA.length, compactB.length);
  if (Math.abs(compactA.length - compactB.length) <= 2 && minLen >= 5) {
    const dist = damerauLevenshteinDistance(compactA, compactB);
    if ((maxLen >= 5 && dist === 1) || (minLen >= 8 && dist <= 2)) {
      return true;
    }
  }
  return false;
}

function pickHerdGroupDisplayLabel(members) {
  if (!members || members.length === 0) return "";
  const counts = new Map();
  for (const m of members) {
    const key = String(m.rawAnswer ?? "").trim();
    counts.set(key, (counts.get(key) ?? 0) + 1);
  }
  return [...counts.entries()].sort((a, b) => {
    if (b[1] !== a[1]) return b[1] - a[1];
    if (a[0].length !== b[0].length) return a[0].length - b[0].length;
    return a[0].toLowerCase().localeCompare(b[0].toLowerCase());
  })[0][0];
}

function sortHerdGroups(groups) {
  return [...groups].sort((a, b) => {
    if (b.members.length !== a.members.length) {
      return b.members.length - a.members.length;
    }
    return a.displayLabel.toLowerCase().localeCompare(b.displayLabel.toLowerCase());
  });
}

export function buildInitialHerdAnswerGroups(submissions) {
  if (!Array.isArray(submissions) || submissions.length === 0) return [];
  const n = submissions.length;
  const parent = Array.from({ length: n }, (_, i) => i);

  function find(x) {
    let cur = x;
    while (parent[cur] !== cur) {
      parent[cur] = parent[parent[cur]];
      cur = parent[cur];
    }
    return cur;
  }

  function union(a, b) {
    const ra = find(a);
    const rb = find(b);
    if (ra !== rb) parent[rb] = ra;
  }

  for (let i = 0; i < n; i++) {
    for (let j = i + 1; j < n; j++) {
      if (areHerdAnswersSimilar(submissions[i].rawAnswer, submissions[j].rawAnswer)) {
        union(i, j);
      }
    }
  }

  const buckets = new Map();
  for (let i = 0; i < n; i++) {
    const root = find(i);
    if (!buckets.has(root)) buckets.set(root, []);
    buckets.get(root).push(submissions[i]);
  }

  const groups = [];
  for (const members of buckets.values()) {
    const cleanMembers = [...members].sort((a, b) =>
      a.playerName.toLowerCase().localeCompare(b.playerName.toLowerCase())
    );
    groups.push({
      groupId: `grp_${cleanMembers[0].playerId}`,
      displayLabel: pickHerdGroupDisplayLabel(cleanMembers),
      members: cleanMembers
    });
  }
  return sortHerdGroups(groups);
}

export function mergeHerdGroups(groups, sourceGroupId, targetGroupId) {
  if (!sourceGroupId || !targetGroupId || sourceGroupId === targetGroupId) return groups;
  const source = groups.find((g) => g.groupId === sourceGroupId);
  const target = groups.find((g) => g.groupId === targetGroupId);
  if (!source || !target) return groups;

  const seen = new Set();
  const combinedMembers = [...target.members, ...source.members]
    .filter((m) => {
      if (seen.has(m.playerId)) return false;
      seen.add(m.playerId);
      return true;
    })
    .sort((a, b) => a.playerName.toLowerCase().localeCompare(b.playerName.toLowerCase()));

  const mergedGroup = {
    groupId: target.groupId,
    displayLabel:
      source.members.length > target.members.length ? source.displayLabel : target.displayLabel,
    members: combinedMembers
  };

  return sortHerdGroups(
    groups
      .filter((g) => g.groupId !== sourceGroupId && g.groupId !== targetGroupId)
      .concat(mergedGroup)
  );
}

export function splitHerdMemberFromGroup(groups, groupId, playerId, salt = Date.now()) {
  const target = groups.find((g) => g.groupId === groupId);
  if (!target || target.members.length <= 1) return groups;
  const extracted = target.members.find((m) => m.playerId === playerId);
  if (!extracted) return groups;
  const remaining = target.members.filter((m) => m.playerId !== playerId);

  const updatedExisting = {
    groupId:
      target.groupId === `grp_${extracted.playerId}`
        ? `grp_${remaining[0].playerId}`
        : target.groupId,
    displayLabel: pickHerdGroupDisplayLabel(remaining),
    members: remaining
  };
  const standalone = {
    groupId: `grp_${extracted.playerId}_${salt % 100000}`,
    displayLabel: String(extracted.rawAnswer ?? "").trim(),
    members: [extracted]
  };

  return sortHerdGroups(
    groups
      .filter((g) => g.groupId !== groupId)
      .concat([updatedExisting, standalone])
  );
}

export function evaluateHerdRound({
  groups,
  currentPinkCowHolderId = null,
  players = [],
  winTargetCows = HERD_DEFAULT_WIN_TARGET
}) {
  const nonEmpty = (groups ?? []).filter((g) => Array.isArray(g.members) && g.members.length > 0);
  const maxSize = nonEmpty.reduce((best, g) => Math.max(best, g.members.length), 0);
  const topGroups = maxSize >= 2 ? nonEmpty.filter((g) => g.members.length === maxSize) : [];

  const winningGroup = topGroups.length === 1 ? topGroups[0] : null;
  const cowWinnerIds = winningGroup ? winningGroup.members.map((m) => m.playerId) : [];
  const cowWinnerSet = new Set(cowWinnerIds);

  const soloGroups = nonEmpty.filter((g) => g.members.length === 1);
  const soloAnswerPlayerIds = soloGroups.map((g) => g.members[0].playerId);
  const pinkCowRecipientId = soloGroups.length === 1 ? soloGroups[0].members[0].playerId : null;
  const nextPinkCowHolderId = pinkCowRecipientId ?? currentPinkCowHolderId ?? null;
  const pinkCowChanged =
    pinkCowRecipientId !== null && pinkCowRecipientId !== (currentPinkCowHolderId ?? null);

  const projectedPlayers = players.map((p) => ({
    ...p,
    cows: p.cows + (cowWinnerSet.has(p.id) ? 1 : 0)
  }));

  const eligibleAtTarget = projectedPlayers.filter(
    (p) => p.cows >= winTargetCows && p.id !== nextPinkCowHolderId
  );

  let winnerPlayerId = null;
  let nextWinTargetCows = winTargetCows;
  let tiebreakerTriggered = false;

  if (eligibleAtTarget.length > 0) {
    const highestCows = eligibleAtTarget.reduce((best, p) => Math.max(best, p.cows), 0);
    const leaders = eligibleAtTarget.filter((p) => p.cows === highestCows);
    if (leaders.length === 1) {
      winnerPlayerId = leaders[0].id;
    } else {
      tiebreakerTriggered = true;
      nextWinTargetCows = highestCows + 1;
    }
  }

  return {
    winningGroupId: winningGroup?.groupId ?? null,
    winningLabel: winningGroup?.displayLabel ?? null,
    cowWinnerIds,
    isMajorityTie: maxSize >= 2 && topGroups.length > 1,
    allUnique: maxSize <= 1 && nonEmpty.length > 0,
    pinkCowRecipientId,
    nextPinkCowHolderId,
    pinkCowChanged,
    soloAnswerPlayerIds,
    winnerPlayerId,
    nextWinTargetCows,
    tiebreakerTriggered
  };
}

// ==================== BLANK SLATE ====================

export const BLANK_SLATE_MIN_PLAYERS = 3;
export const BLANK_SLATE_DEFAULT_WIN_TARGET = 25;
export const BLANK_SLATE_WIN_TARGET_PRESETS = [15, 25, 35];
export const BLANK_SLATE_MAX_ANSWER_LEN = 28;

export function isBlankSlateCueValid(cue) {
  const trimmed = String(cue ?? "").trim();
  if (trimmed.length < 4 || trimmed.length > 80) return false;
  if (!trimmed.includes("___")) return false;
  return /[a-z0-9]/i.test(trimmed.replace(/_/g, ""));
}

export function normalizeBlankSlateWord(raw) {
  const ascii = String(raw ?? "")
    .trim()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "");
  return ascii
    .toLowerCase()
    .replace(/['’]/g, "")
    .replace(/[^a-z0-9]/g, "");
}

export function blankSlateWordStemKey(raw) {
  const clean = normalizeBlankSlateWord(raw);
  if (clean.length <= 3) return clean;
  if (clean.endsWith("ies") && clean.length > 4) {
    return `${clean.slice(0, -3)}y`;
  }
  if (
    clean.endsWith("ches") ||
    clean.endsWith("shes") ||
    clean.endsWith("sses") ||
    clean.endsWith("xes") ||
    clean.endsWith("zes")
  ) {
    return clean.slice(0, -2);
  }
  if (clean.endsWith("s") && !clean.endsWith("ss")) {
    return clean.slice(0, -1);
  }
  return clean;
}

function extractBlankSlateCueTokens(cuePrompt) {
  return new Set(
    String(cuePrompt ?? "")
      .replace(/_+/g, " ")
      .split(/\s+/)
      .map((t) => normalizeBlankSlateWord(t))
      .filter(Boolean)
  );
}

export function getBlankSlateAnswerValidationError(answer, cuePrompt = "") {
  const trimmed = String(answer ?? "").trim();
  if (!trimmed) return "Write 1 word to complete the phrase.";
  if (/\s/.test(trimmed)) return "Only 1 word allowed (no spaces).";
  if (trimmed.length > BLANK_SLATE_MAX_ANSWER_LEN) {
    return `Keep your word under ${BLANK_SLATE_MAX_ANSWER_LEN} characters.`;
  }
  const alnum = normalizeBlankSlateWord(trimmed);
  if (!alnum) return "Enter a real word.";
  if (alnum.length === 1 && /[a-z]/i.test(alnum)) {
    return "Write a full word, not a single letter.";
  }
  if (cuePrompt && String(cuePrompt).trim()) {
    const cueTokens = extractBlankSlateCueTokens(cuePrompt);
    const stem = blankSlateWordStemKey(trimmed);
    if (
      cueTokens.has(alnum) ||
      (stem.length >= 3 && [...cueTokens].some((t) => blankSlateWordStemKey(t) === stem))
    ) {
      return "Don't repeat a word already on the cue card.";
    }
  }
  return null;
}

export function pointsForBlankSlateGroupSize(groupSize) {
  if (groupSize === 2) return 3;
  if (groupSize >= 3) return 1;
  return 0;
}

export function areBlankSlateAnswersSimilar(first, second) {
  const normA = normalizeBlankSlateWord(first);
  const normB = normalizeBlankSlateWord(second);
  if (!normA || !normB) return false;
  if (normA === normB) return true;

  const stemA = blankSlateWordStemKey(first);
  const stemB = blankSlateWordStemKey(second);
  if (stemA === stemB) return true;

  const minLen = Math.min(stemA.length, stemB.length);
  const maxLen = Math.max(stemA.length, stemB.length);
  if (Math.abs(stemA.length - stemB.length) <= 1 && minLen >= 5 && maxLen >= 5) {
    const dist = damerauLevenshteinDistance(stemA, stemB);
    if (dist === 1 && isAllowedFirstCharSubstitution(stemA, stemB)) {
      return true;
    }
  }
  return false;
}

function pickBlankSlateGroupDisplayLabel(members) {
  if (!members || members.length === 0) return "";
  const counts = new Map();
  for (const m of members) {
    const key = String(m.rawAnswer ?? "").trim();
    counts.set(key, (counts.get(key) ?? 0) + 1);
  }
  return [...counts.entries()].sort((a, b) => {
    if (b[1] !== a[1]) return b[1] - a[1];
    if (a[0].length !== b[0].length) return a[0].length - b[0].length;
    return a[0].toLowerCase().localeCompare(b[0].toLowerCase());
  })[0][0];
}

function sortBlankSlateGroups(groups) {
  return [...groups].sort((a, b) => {
    const ptsDiff =
      pointsForBlankSlateGroupSize(b.members.length) -
      pointsForBlankSlateGroupSize(a.members.length);
    if (ptsDiff !== 0) return ptsDiff;
    if (b.members.length !== a.members.length) return b.members.length - a.members.length;
    return a.displayLabel.toLowerCase().localeCompare(b.displayLabel.toLowerCase());
  });
}

export function buildInitialBlankSlateGroups(submissions) {
  if (!Array.isArray(submissions) || submissions.length === 0) return [];
  const n = submissions.length;
  const parent = Array.from({ length: n }, (_, i) => i);

  function find(x) {
    let cur = x;
    while (parent[cur] !== cur) {
      parent[cur] = parent[parent[cur]];
      cur = parent[cur];
    }
    return cur;
  }

  function union(a, b) {
    const ra = find(a);
    const rb = find(b);
    if (ra !== rb) parent[rb] = ra;
  }

  for (let i = 0; i < n; i++) {
    for (let j = i + 1; j < n; j++) {
      if (areBlankSlateAnswersSimilar(submissions[i].rawAnswer, submissions[j].rawAnswer)) {
        union(i, j);
      }
    }
  }

  const buckets = new Map();
  for (let i = 0; i < n; i++) {
    const root = find(i);
    if (!buckets.has(root)) buckets.set(root, []);
    buckets.get(root).push(submissions[i]);
  }

  const groups = [];
  for (const members of buckets.values()) {
    const cleanMembers = [...members].sort((a, b) =>
      a.playerName.toLowerCase().localeCompare(b.playerName.toLowerCase())
    );
    groups.push({
      groupId: `bsg_${cleanMembers[0].playerId}`,
      displayLabel: pickBlankSlateGroupDisplayLabel(cleanMembers),
      members: cleanMembers
    });
  }
  return sortBlankSlateGroups(groups);
}

export function mergeBlankSlateGroups(groups, sourceGroupId, targetGroupId) {
  if (!sourceGroupId || !targetGroupId || sourceGroupId === targetGroupId) return groups;
  const source = groups.find((g) => g.groupId === sourceGroupId);
  const target = groups.find((g) => g.groupId === targetGroupId);
  if (!source || !target) return groups;

  const seen = new Set();
  const combinedMembers = [...target.members, ...source.members]
    .filter((m) => {
      if (seen.has(m.playerId)) return false;
      seen.add(m.playerId);
      return true;
    })
    .sort((a, b) => a.playerName.toLowerCase().localeCompare(b.playerName.toLowerCase()));

  const mergedGroup = {
    groupId: target.groupId,
    displayLabel:
      source.members.length > target.members.length ? source.displayLabel : target.displayLabel,
    members: combinedMembers
  };

  return sortBlankSlateGroups(
    groups
      .filter((g) => g.groupId !== sourceGroupId && g.groupId !== targetGroupId)
      .concat(mergedGroup)
  );
}

export function splitBlankSlateMemberFromGroup(groups, groupId, playerId, salt = Date.now()) {
  const target = groups.find((g) => g.groupId === groupId);
  if (!target || target.members.length <= 1) return groups;
  const extracted = target.members.find((m) => m.playerId === playerId);
  if (!extracted) return groups;
  const remaining = target.members.filter((m) => m.playerId !== playerId);

  const updatedExisting = {
    groupId:
      target.groupId === `bsg_${extracted.playerId}`
        ? `bsg_${remaining[0].playerId}`
        : target.groupId,
    displayLabel: pickBlankSlateGroupDisplayLabel(remaining),
    members: remaining
  };
  const standalone = {
    groupId: `bsg_${extracted.playerId}_${salt % 100000}`,
    displayLabel: String(extracted.rawAnswer ?? "").trim(),
    members: [extracted]
  };

  return sortBlankSlateGroups(
    groups
      .filter((g) => g.groupId !== groupId)
      .concat([updatedExisting, standalone])
  );
}

export function evaluateBlankSlateRound({
  groups,
  players = [],
  winTargetPoints = BLANK_SLATE_DEFAULT_WIN_TARGET
}) {
  const nonEmpty = (groups ?? []).filter((g) => Array.isArray(g.members) && g.members.length > 0);
  const pairGroupIds = nonEmpty.filter((g) => g.members.length === 2).map((g) => g.groupId);
  const crowdGroupIds = nonEmpty.filter((g) => g.members.length >= 3).map((g) => g.groupId);

  const playerPointsAwarded = {};
  for (const p of players) playerPointsAwarded[p.id] = 0;
  for (const group of nonEmpty) {
    const pts = pointsForBlankSlateGroupSize(group.members.length);
    for (const member of group.members) {
      playerPointsAwarded[member.playerId] = pts;
    }
  }

  const projectedPlayers = players.map((p) => ({
    ...p,
    score: p.score + (playerPointsAwarded[p.id] ?? 0)
  }));

  const eligibleAtTarget = projectedPlayers.filter((p) => p.score >= winTargetPoints);
  let winnerPlayerId = null;
  let nextWinTargetPoints = winTargetPoints;
  let tiebreakerTriggered = false;

  if (eligibleAtTarget.length > 0) {
    const highestScore = eligibleAtTarget.reduce((best, p) => Math.max(best, p.score), 0);
    const leaders = eligibleAtTarget.filter((p) => p.score === highestScore);
    if (leaders.length === 1) {
      winnerPlayerId = leaders[0].id;
    } else {
      tiebreakerTriggered = true;
      nextWinTargetPoints = highestScore + 1;
    }
  }

  return {
    pairGroupIds,
    crowdGroupIds,
    playerPointsAwarded,
    winnerPlayerId,
    nextWinTargetPoints,
    tiebreakerTriggered
  };
}

// ==================== SCORECARD UTILITY ====================

export const SCORECARD_WIN_MODES = {
  HIGHEST: "highest",
  LOWEST: "lowest"
};

export const SCORECARD_SORT_MODES = {
  MANUAL: "manual",
  WINNING: "winning"
};

export const SCORECARD_END_REASONS = {
  NONE: "none",
  SCORE: "score",
  ROUNDS: "rounds",
  BOTH: "both"
};

export function normalizeScorecardWinMode(raw) {
  return String(raw ?? "").trim().toLowerCase() === SCORECARD_WIN_MODES.LOWEST
    ? SCORECARD_WIN_MODES.LOWEST
    : SCORECARD_WIN_MODES.HIGHEST;
}

export function normalizeScorecardSortMode(raw) {
  return String(raw ?? "").trim().toLowerCase() === SCORECARD_SORT_MODES.WINNING
    ? SCORECARD_SORT_MODES.WINNING
    : SCORECARD_SORT_MODES.MANUAL;
}

export function parseSignedScoreInput(raw) {
  const cleaned = String(raw ?? "").trim().replace(/\u2212/g, "-");
  if (!cleaned || cleaned === "-" || cleaned === "+") return null;
  if (!/^[+-]?\d+$/.test(cleaned)) return null;
  const parsed = Number.parseInt(cleaned, 10);
  return Number.isSafeInteger(parsed) ? parsed : null;
}

export function parsePositiveIntInput(raw) {
  const cleaned = String(raw ?? "").trim();
  if (!cleaned || !/^\+?\d+$/.test(cleaned)) return null;
  const parsed = Number.parseInt(cleaned, 10);
  return Number.isSafeInteger(parsed) && parsed >= 1 ? parsed : null;
}

export function parsePlayerNamesList(raw) {
  return String(raw ?? "")
    .split(/[\r\n,;]+/)
    .map((name) => name.trim())
    .filter(Boolean);
}

export function evaluateScorecard(scorecardState) {
  const players = Array.isArray(scorecardState?.players) ? scorecardState.players : [];
  const roundCount = Math.max(1, Number(scorecardState?.roundCount) || 1);
  const scores = scorecardState?.scores && typeof scorecardState.scores === "object" ? scorecardState.scores : {};
  const targetScore =
    typeof scorecardState?.targetScore === "number" && Number.isFinite(scorecardState.targetScore)
      ? Math.trunc(scorecardState.targetScore)
      : null;
  const targetRounds =
    typeof scorecardState?.targetRounds === "number" &&
    Number.isFinite(scorecardState.targetRounds) &&
    Math.trunc(scorecardState.targetRounds) >= 1
      ? Math.trunc(scorecardState.targetRounds)
      : null;
  const winMode = normalizeScorecardWinMode(scorecardState?.winMode);
  const sortMode = normalizeScorecardSortMode(scorecardState?.sortMode);

  if (players.length === 0) {
    return {
      summaries: [],
      gameOver: false,
      leaders: [],
      winners: [],
      endReason: SCORECARD_END_REASONS.NONE,
      hitScoreTarget: false,
      hitRoundsTarget: false
    };
  }

  const rawTotals = players.map((player, manualIndex) => {
    const playerRounds = scores[player.id] && typeof scores[player.id] === "object" ? scores[player.id] : {};
    let total = 0;
    let enteredRounds = 0;
    for (let r = 0; r < roundCount; r++) {
      const val = playerRounds[r];
      if (typeof val === "number" && Number.isFinite(val)) {
        total += Math.trunc(val);
        enteredRounds += 1;
      }
    }
    return { player, manualIndex, total, enteredRounds };
  });

  const anyEntered = rawTotals.some((entry) => entry.enteredRounds > 0);
  const hitScoreTarget = targetScore !== null && anyEntered && rawTotals.some((entry) => entry.total >= targetScore);
  const hitRoundsTarget =
    targetRounds !== null &&
    anyEntered &&
    (rawTotals.every((entry) => entry.enteredRounds >= targetRounds) || roundCount > targetRounds);
  const gameOver = hitScoreTarget || hitRoundsTarget;
  const endReason =
    hitScoreTarget && hitRoundsTarget
      ? SCORECARD_END_REASONS.BOTH
      : hitScoreTarget
        ? SCORECARD_END_REASONS.SCORE
        : hitRoundsTarget
          ? SCORECARD_END_REASONS.ROUNDS
          : SCORECARD_END_REASONS.NONE;

  let bestTotal = null;
  if (anyEntered) {
    bestTotal =
      winMode === SCORECARD_WIN_MODES.LOWEST
        ? Math.min(...rawTotals.map((entry) => entry.total))
        : Math.max(...rawTotals.map((entry) => entry.total));
  }

  const sortedByWinning = anyEntered
    ? [...rawTotals].sort((a, b) => {
        const scoreCmp =
          winMode === SCORECARD_WIN_MODES.LOWEST ? a.total - b.total : b.total - a.total;
        return scoreCmp !== 0 ? scoreCmp : a.manualIndex - b.manualIndex;
      })
    : rawTotals;

  const rankByPlayerId = new Map();
  if (anyEntered) {
    let currentRank = 1;
    sortedByWinning.forEach((entry, idx) => {
      if (idx > 0 && entry.total !== sortedByWinning[idx - 1].total) {
        currentRank = idx + 1;
      }
      rankByPlayerId.set(entry.player.id, currentRank);
    });
  }

  const orderedEntries = sortMode === SCORECARD_SORT_MODES.WINNING && anyEntered ? sortedByWinning : rawTotals;

  const summaries = orderedEntries.map(({ player, total, enteredRounds }) => {
    const hitTarget = targetScore !== null && anyEntered && total >= targetScore;
    const isLeader = bestTotal !== null && total === bestTotal;
    const isWinner = gameOver && isLeader;
    return {
      player,
      total,
      enteredRounds,
      hitTarget,
      isLeader,
      isWinner,
      rank: rankByPlayerId.get(player.id) ?? null
    };
  });

  return {
    summaries,
    gameOver,
    leaders: summaries.filter((s) => s.isLeader),
    winners: summaries.filter((s) => s.isWinner),
    endReason,
    hitScoreTarget,
    hitRoundsTarget
  };
}

export function advanceScorecardToNextRound(scorecardState, fillBlanksWithZero = Boolean(scorecardState?.fillZerosOnNextRound)) {
  const sc = scorecardState || { players: [], roundCount: 1, scores: {} };
  const players = Array.isArray(sc.players) ? sc.players : [];
  const currentRoundCount = Math.max(1, Math.trunc(Number(sc.roundCount) || 1));
  const currentRoundIdx = currentRoundCount - 1;
  const nextScores = {};
  for (const [pid, rm] of Object.entries(sc.scores || {})) {
    if (rm && typeof rm === "object") nextScores[pid] = { ...rm };
  }
  let filledCount = 0;
  if (fillBlanksWithZero && players.length > 0) {
    for (const player of players) {
      if (!player?.id) continue;
      const pMap = nextScores[player.id] ? { ...nextScores[player.id] } : {};
      if (typeof pMap[currentRoundIdx] !== "number") {
        pMap[currentRoundIdx] = 0;
        nextScores[player.id] = pMap;
        filledCount += 1;
      }
    }
  }
  return {
    state: {
      ...sc,
      roundCount: currentRoundCount + 1,
      scores: nextScores
    },
    filledCount
  };
}

// ==================== GROUPING TOOL UTILITY ====================

export const GROUPING_MODES = {
  SIZE: "size",
  COUNT: "count"
};

export const GROUPING_REMAINDER_MODES = {
  BALANCE: "balance",
  REMAINDER: "remainder"
};

export function normalizeGroupingMode(raw) {
  return String(raw ?? "").trim().toLowerCase() === GROUPING_MODES.COUNT
    ? GROUPING_MODES.COUNT
    : GROUPING_MODES.SIZE;
}

export function normalizeGroupingRemainderMode(raw) {
  return String(raw ?? "").trim().toLowerCase() === GROUPING_REMAINDER_MODES.REMAINDER
    ? GROUPING_REMAINDER_MODES.REMAINDER
    : GROUPING_REMAINDER_MODES.BALANCE;
}

export function computeGroupSizePreview(nameCount, mode, value, remainderMode) {
  const n = Math.max(0, Math.trunc(Number(nameCount) || 0));
  if (n === 0) return [];
  const safeVal = Math.max(1, Math.trunc(Number(value) || 1));
  const m = normalizeGroupingMode(mode);
  const rMode = normalizeGroupingRemainderMode(remainderMode);

  if (m === GROUPING_MODES.SIZE) {
    const size = Math.min(safeVal, n);
    if (rMode === GROUPING_REMAINDER_MODES.REMAINDER) {
      const full = Math.floor(n / size);
      const rem = n % size;
      const out = Array(full).fill(size);
      if (rem > 0) out.push(rem);
      return out;
    }
    const groupCount = Math.max(1, Math.ceil(n / size));
    const base = Math.floor(n / groupCount);
    const rem = n % groupCount;
    return Array.from({ length: groupCount }, (_, i) => base + (i < rem ? 1 : 0));
  }

  const groupCount = Math.min(safeVal, n);
  const base = Math.floor(n / groupCount);
  const rem = n % groupCount;
  if (rMode === GROUPING_REMAINDER_MODES.REMAINDER && rem > 0) {
    return [...Array(groupCount).fill(base), rem];
  }
  return Array.from({ length: groupCount }, (_, i) => base + (i < rem ? 1 : 0));
}

export function hasUnevenGroupDivision(nameCount, mode, value) {
  const n = Math.max(0, Math.trunc(Number(nameCount) || 0));
  if (n <= 1) return false;
  const safeVal = Math.max(1, Math.trunc(Number(value) || 1));
  const m = normalizeGroupingMode(mode);
  const clamped = Math.min(safeVal, n);
  return clamped > 1 && n % clamped !== 0;
}

export function partitionIntoGroups(names, mode, value, remainderMode) {
  if (!Array.isArray(names) || names.length === 0) return [];
  const sizes = computeGroupSizePreview(names.length, mode, value, remainderMode);
  const result = [];
  let cursor = 0;
  for (const size of sizes) {
    if (size <= 0 || cursor >= names.length) continue;
    result.push(names.slice(cursor, cursor + size));
    cursor += size;
  }
  return result;
}

export function generateShuffledGroups(names, mode, value, remainderMode, randomFn = Math.random) {
  if (!Array.isArray(names) || names.length === 0) return [];
  const shuffled = shuffleArray(names, randomFn);
  return partitionIntoGroups(shuffled, mode, value, remainderMode);
}

export function formatGroupsForSharing(groups) {
  if (!Array.isArray(groups) || groups.length === 0) return "";
  return groups.map((members, idx) => `Group ${idx + 1}: ${members.join(", ")}`).join("\n");
}



