export const JustOneOutcome = {
  CORRECT: "CORRECT",
  SKIPPED: "SKIPPED",
  WRONG: "WRONG"
};

export const JustOneDeckLengthMode = {
  AUTO_13_OR_TWO_TURNS: "AUTO_13_OR_TWO_TURNS",
  CLASSIC_13: "CLASSIC_13",
  ONE_TURN_EACH: "ONE_TURN_EACH",
  TWO_TURNS_EACH: "TWO_TURNS_EACH"
};

export function resolveJustOneDeckSize(playerCount, mode) {
  const safePlayers = Math.max(3, Number(playerCount) || 3);
  if (mode === JustOneDeckLengthMode.CLASSIC_13) return 13;
  if (mode === JustOneDeckLengthMode.ONE_TURN_EACH) return safePlayers;
  if (mode === JustOneDeckLengthMode.TWO_TURNS_EACH) return safePlayers * 2;
  return Math.max(13, safePlayers);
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
  const trimmed = String(clue ?? "").trim();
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
  return String(raw ?? "")
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9]/g, "");
}

export function clueStemKey(raw) {
  let clean = normalizeJustOneClue(raw);
  if (clean.length <= 3) return clean;
  if (clean.endsWith("ies") && clean.length > 4) {
    clean = clean.slice(0, -3) + "y";
  } else if (
    clean.endsWith("ches") ||
    clean.endsWith("shes") ||
    clean.endsWith("sses") ||
    clean.endsWith("xes") ||
    clean.endsWith("zes")
  ) {
    clean = clean.slice(0, -2);
  } else if (clean.endsWith("s") && !clean.endsWith("ss")) {
    clean = clean.slice(0, -1);
  }

  if (clean.endsWith("ing") && clean.length > 5) {
    const base = clean.slice(0, -3);
    return base.length >= 2 && base[base.length - 1] === base[base.length - 2]
      ? base.slice(0, -1)
      : base;
  }
  if (clean.endsWith("ed") && clean.length > 4) {
    const base = clean.slice(0, -2);
    return base.length >= 2 && base[base.length - 1] === base[base.length - 2]
      ? base.slice(0, -1)
      : base;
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
    stemA.split("").sort().join("") === stemB.split("").sort().join("")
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
  const tokens = String(mysteryWord ?? "")
    .trim()
    .split(/\s+/)
    .filter(Boolean);
  return tokens.some((tok) => areJustOneWordsSimilar(clue, tok));
}

export function autoFlagDuplicateClues(clues, mysteryWord) {
  return clues.map((clue, index) => {
    const isDuplicate = clues.some(
      (other, otherIndex) => otherIndex !== index && areJustOneWordsSimilar(clue.rawText, other.rawText)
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
  return clue.isManuallyOverridden ? !clue.isAutoCanceled : Boolean(clue.isAutoCanceled);
}

export function computeJustOneTierTitle(wonCount, deckSize = 13) {
  const safeTotal = Math.max(1, Number(deckSize) || 13);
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

export function shuffleArray(items, randomFn = Math.random) {
  const copy = [...items];
  for (let i = copy.length - 1; i > 0; i--) {
    const j = Math.floor(randomFn() * (i + 1));
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

export function dealJustOneCard(cardNumber, wordPool, usedWordIds, randomFn = Math.random) {
  if (!Array.isArray(wordPool) || wordPool.length < 5) return null;
  const used = new Set(usedWordIds ?? []);
  let unused = shuffleArray(
    wordPool.filter((w) => !used.has(w.id)),
    randomFn
  );
  let chosen;
  if (unused.length >= 5) {
    chosen = unused.slice(0, 5);
  } else {
    used.clear();
    const pickedIds = new Set(unused.map((w) => w.id));
    const remainder = shuffleArray(
      wordPool.filter((w) => !pickedIds.has(w.id)),
      randomFn
    );
    chosen = [...unused, ...remainder].slice(0, 5);
  }
  chosen.forEach((w) => used.add(w.id));
  const chosenIndex = Math.floor(randomFn() * chosen.length);
  return {
    card: {
      cardNumber,
      words: chosen,
      chosenIndex
    },
    nextUsedWordIds: [...used]
  };
}
