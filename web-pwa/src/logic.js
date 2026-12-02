// Pure game logic ported 1:1 from Party Games Android (Imposter, Just One, Empire)

export const GameMode = {
  WORDS: "WORDS",
  QUESTIONS: "QUESTIONS"
};

export const PackTargetGame = {
  IMPOSTER: "IMPOSTER",
  JUST_ONE: "JUST_ONE"
};

export const JustOneInputMode = {
  PASS_AND_PLAY: "PASS_AND_PLAY",
  PAPER: "PAPER"
};

export const JustOneDeckLengthMode = {
  AUTO_13_OR_TWO_TURNS: "AUTO_13_OR_TWO_TURNS",
  CLASSIC_13: "CLASSIC_13",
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
  return pack.targetGame !== PackTargetGame.JUST_ONE;
}

export function isPackForJustOne(pack) {
  return pack.mode === GameMode.WORDS && pack.targetGame === PackTargetGame.JUST_ONE;
}

export function getPackItemCount(pack) {
  return pack.mode === GameMode.WORDS
    ? (pack.wordItems?.length ?? 0)
    : (pack.questionItems?.length ?? 0);
}

export function getPackUnplayedCount(pack, playedKeysSet) {
  if (pack.mode === GameMode.WORDS) {
    return (pack.wordItems ?? []).filter((w) => !playedKeysSet.has(`W:${w.id}`)).length;
  }
  return (pack.questionItems ?? []).filter((q) => !playedKeysSet.has(`Q:${q.id}`)).length;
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

export function pickImposterPrompt(
  packs,
  selectedIds,
  mode,
  playedKeysSet,
  recentlyUsedKeys = [],
  randomFn = Math.random
) {
  const activePacks = packs.filter(
    (p) => isPackForImposter(p) && p.mode === mode && selectedIds.has(p.id)
  );
  const recentSet = new Set(recentlyUsedKeys);

  if (mode === GameMode.WORDS) {
    const candidates = activePacks.flatMap((pack) =>
      (pack.wordItems ?? []).map((item) => ({ pack, item }))
    );
    if (!candidates.length) return null;
    const unplayed = candidates.filter(({ item }) => !playedKeysSet.has(`W:${item.id}`));
    const pool = unplayed.length
      ? unplayed
      : candidates.filter(({ item }) => !recentSet.has(`W:${item.id}`));
    const finalPool = pool.length ? pool : candidates;
    const chosen = finalPool[Math.floor(randomFn() * finalPool.length)];
    return {
      promptKey: `W:${chosen.item.id}`,
      packId: chosen.pack.id,
      prompt: {
        type: GameMode.WORDS,
        packTitle: chosen.pack.title,
        category: chosen.item.category,
        word: chosen.item.word
      }
    };
  }

  const candidates = activePacks.flatMap((pack) =>
    (pack.questionItems ?? []).map((item) => ({ pack, item }))
  );
  if (!candidates.length) return null;
  const unplayed = candidates.filter(({ item }) => !playedKeysSet.has(`Q:${item.id}`));
  const pool = unplayed.length
    ? unplayed
    : candidates.filter(({ item }) => !recentSet.has(`Q:${item.id}`));
  const finalPool = pool.length ? pool : candidates;
  const chosen = finalPool[Math.floor(randomFn() * finalPool.length)];
  return {
    promptKey: `Q:${chosen.item.id}`,
    packId: chosen.pack.id,
    prompt: {
      type: GameMode.QUESTIONS,
      packTitle: chosen.pack.title,
      category: chosen.item.category,
      mainQuestion: chosen.item.mainQuestion,
      imposterQuestion: chosen.item.imposterQuestion
    }
  };
}

// ==================== JUST ONE ====================

export function resolveJustOneDeckSize(playerCount, mode) {
  const safePlayers = Math.max(3, playerCount);
  switch (mode) {
    case JustOneDeckLengthMode.CLASSIC_13:
      return 13;
    case JustOneDeckLengthMode.TWO_TURNS_EACH:
      return safePlayers * 2;
    case JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS:
    default:
      return safePlayers > 7 ? safePlayers * 2 : 13;
  }
}

export function isSingleWordClueValid(clue) {
  const trimmed = (clue ?? "").trim();
  return trimmed.length > 0 && !/\s+/.test(trimmed);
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
    return {
      ...clue,
      isAutoCanceled: isDuplicate || matchesTarget,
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
  const safeTotal = Math.max(1, totalDeckCards);
  const ratio = wonCount / safeTotal;
  if (wonCount === safeTotal) return "Perfect Score! Unbeatable!";
  if (ratio >= 0.84) return "Incredible! Just One Masters!";
  if (ratio >= 0.68) return "Great Team! Solid Score!";
  if (ratio >= 0.45) return "Good Effort! Try Higher!";
  return "Warm-Up Round! Run It Back!";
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
