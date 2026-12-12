const NON_ALNUM_REGEX = /[^a-z0-9\s]/g;
const WHITESPACE_REGEX = /\s+/;

export const SIMPLE_NUMBER_QUESTION_REGEX =
  /\b(?:how many|on a scale|scale of\s+\d+|1\s*(?:to|-)\s*10|what number|pick a number|guess a number|how old|what percent(?:age)?|how long\s+(?:in|for)\s+(?:seconds|minutes|hours|days|weeks|months|years))\b/i;

export function normalizePromptKey(raw) {
  return String(raw ?? "")
    .trim()
    .toLowerCase()
    .replace(NON_ALNUM_REGEX, " ")
    .replace(WHITESPACE_REGEX, " ")
    .trim();
}

export function pluralStemKey(raw) {
  const clean = normalizePromptKey(raw).replace(/\s+/g, "");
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

export const DIRECT_AGE_GIVEAWAY_REGEX =
  /\b(?:how old are you|what(?:'s| is) your age|what year were you born|when were you born|what decade were you born|what grade are you in|what generation are you|are you a (?:boomer|millennial|gen ?z|gen ?x|baby boomer|teenager|toddler|senior citizen))\b/i;

export function isSingleWordClueValid(word) {
  const trimmed = String(word ?? "").trim();
  if (!trimmed || WHITESPACE_REGEX.test(trimmed)) return false;
  if (!/[a-z0-9]/i.test(trimmed)) return false;
  if (trimmed.includes("-")) return false;
  if (/^(?:[A-Za-z]\.){2,}[A-Za-z]?$/i.test(trimmed)) return false;
  const lettersOnly = trimmed.replace(/[^A-Za-z]/g, "");
  if (lettersOnly.length >= 2 && /^[A-Z]{2,}$/.test(lettersOnly)) return false;
  return /^[a-z0-9][a-z0-9']{1,28}$/i.test(trimmed);
}

export function isSimpleNumberQuestion(question) {
  return SIMPLE_NUMBER_QUESTION_REGEX.test(String(question ?? "").trim());
}

export function isAgeQuestionValid(question) {
  const trimmed = String(question ?? "").trim();
  if (trimmed.length < 10 || trimmed.length > 150) return false;
  return !DIRECT_AGE_GIVEAWAY_REGEX.test(trimmed);
}

export function isHerdQuestionValid(question) {
  const trimmed = String(question ?? "").trim();
  return trimmed.length >= 10 && trimmed.length <= 150;
}

export function isBlankSlateCueValid(cue) {
  const trimmed = String(cue ?? "").trim();
  if (trimmed.length < 4 || trimmed.length > 80) return false;
  if (!trimmed.includes("___")) return false;
  return /[a-z0-9]/i.test(trimmed.replace(/_/g, ""));
}

export function isQuestionPairValid(mainQuestion, imposterQuestion) {
  const main = String(mainQuestion ?? "").trim();
  const imposter = String(imposterQuestion ?? "").trim();
  if (!main || !imposter) return false;
  if (normalizePromptKey(main) === normalizePromptKey(imposter)) return false;
  if (isSimpleNumberQuestion(main) || isSimpleNumberQuestion(imposter)) return false;
  return true;
}

export function buildForbiddenKeys({ currentTexts = [], historyKeys = [], crossGameTexts = [] }) {
  const exactSet = new Set();
  const stemSet = new Set();

  for (const text of currentTexts) {
    const norm = normalizePromptKey(text);
    const stem = pluralStemKey(text);
    if (norm) exactSet.add(norm);
    if (stem) stemSet.add(stem);
  }

  for (const hist of historyKeys) {
    const norm = normalizePromptKey(hist);
    const stem = pluralStemKey(hist);
    if (norm) exactSet.add(norm);
    if (stem) stemSet.add(stem);
  }

  for (const cross of crossGameTexts) {
    const norm = normalizePromptKey(cross);
    const stem = pluralStemKey(cross);
    if (norm) exactSet.add(norm);
    if (stem) stemSet.add(stem);
  }

  return { exactSet, stemSet };
}

export function hasDuplicateKey(text, forbidden, includeStem = true) {
  const norm = normalizePromptKey(text);
  if (!norm) return true;
  if (forbidden.exactSet.has(norm)) return true;
  if (includeStem) {
    const stem = pluralStemKey(text);
    if (stem && forbidden.stemSet.has(stem)) return true;
  }
  return false;
}

export function markUsedKey(text, forbidden) {
  const norm = normalizePromptKey(text);
  const stem = pluralStemKey(text);
  if (norm) forbidden.exactSet.add(norm);
  if (stem) forbidden.stemSet.add(stem);
}

export function mergePackRefresh({
  pack,
  candidates = [],
  historyKeys = [],
  crossGameWords = [],
  maxPerPack = 90,
  maxHistory = 360,
  stamp = Date.now()
}) {
  const mode = pack.mode;
  const isWords = mode === "WORDS";
  const isAgeQuestions = mode === "AGE_QUESTIONS";
  const isHerdQuestions = mode === "HERD_QUESTIONS";
  const isBlankSlateCues = mode === "BLANK_SLATE_CUES";
  const isPromptList = isAgeQuestions || isHerdQuestions || isBlankSlateCues;

  const currentItems = isWords
    ? (pack.words ?? [])
    : isPromptList
      ? (pack.prompts ?? pack.words ?? [])
      : (pack.questions ?? []);
  const currentTexts = isWords
    ? currentItems.map((item) => item.word)
    : isPromptList
      ? currentItems.map((item) => item.cue ?? item.question ?? item.word)
      : currentItems.map((item) => item.mainQuestion);

  const forbidden = buildForbiddenKeys({
    currentTexts,
    historyKeys,
    crossGameTexts: isWords ? crossGameWords : []
  });

  const accepted = [];
  const nextHistory = [...historyKeys];
  const shortTag = pack.id.replace(/[^a-z0-9]/gi, "").slice(-8);

  if (isWords) {
    const requireSingleWord = pack.targetGame === "JUST_ONE";
    candidates.forEach((rawWord, idx) => {
      const word = String(rawWord ?? "").trim().replace(/\s+/g, " ");
      if (!word) return;
      if (requireSingleWord && !isSingleWordClueValid(word)) return;
      if (hasDuplicateKey(word, forbidden, true)) return;

      markUsedKey(word, forbidden);
      const normKey = normalizePromptKey(word);
      if (normKey) nextHistory.push(normKey);

      accepted.push({
        id: `gh_w_${shortTag}_${stamp}_${idx}`,
        word
      });
    });
  } else if (isAgeQuestions) {
    candidates.forEach((rawQuestion, idx) => {
      const question = String(rawQuestion ?? "").trim().replace(/\s+/g, " ");
      if (!isAgeQuestionValid(question)) return;
      if (hasDuplicateKey(question, forbidden, false)) return;

      markUsedKey(question, forbidden);
      const normKey = normalizePromptKey(question);
      if (normKey) nextHistory.push(normKey);

      accepted.push({
        id: `gh_aya_${shortTag}_${stamp}_${idx}`,
        question
      });
    });
  } else if (isHerdQuestions) {
    candidates.forEach((rawQuestion, idx) => {
      const question = String(rawQuestion ?? "").trim().replace(/\s+/g, " ");
      if (!isHerdQuestionValid(question)) return;
      if (hasDuplicateKey(question, forbidden, false)) return;

      markUsedKey(question, forbidden);
      const normKey = normalizePromptKey(question);
      if (normKey) nextHistory.push(normKey);

      accepted.push({
        id: `gh_hm_${shortTag}_${stamp}_${idx}`,
        question
      });
    });
  } else if (isBlankSlateCues) {
    candidates.forEach((rawCue, idx) => {
      const cue = String(rawCue ?? "").trim().replace(/\s+/g, " ");
      if (!isBlankSlateCueValid(cue)) return;
      if (hasDuplicateKey(cue, forbidden, false)) return;

      markUsedKey(cue, forbidden);
      const normKey = normalizePromptKey(cue);
      if (normKey) nextHistory.push(normKey);

      accepted.push({
        id: `gh_bs_${shortTag}_${stamp}_${idx}`,
        cue
      });
    });
  } else {
    candidates.forEach((rawPair, idx) => {
      const mainQuestion = String(rawPair?.mainQuestion ?? "").trim();
      const imposterQuestion = String(rawPair?.imposterQuestion ?? "").trim();
      if (!isQuestionPairValid(mainQuestion, imposterQuestion)) return;
      if (hasDuplicateKey(mainQuestion, forbidden, false)) return;

      markUsedKey(mainQuestion, forbidden);
      const normKey = normalizePromptKey(mainQuestion);
      if (normKey) nextHistory.push(normKey);

      accepted.push({
        id: `gh_q_${shortTag}_${stamp}_${idx}`,
        mainQuestion,
        imposterQuestion
      });
    });
  }

  const combined = [...currentItems, ...accepted];
  const trimmed = combined.length > maxPerPack ? combined.slice(combined.length - maxPerPack) : combined;
  const dedupedHistory = Array.from(new Set(nextHistory.map(normalizePromptKey).filter(Boolean)));
  const trimmedHistory =
    dedupedHistory.length > maxHistory
      ? dedupedHistory.slice(dedupedHistory.length - maxHistory)
      : dedupedHistory;

  const updatedPack = isWords
    ? { ...pack, words: trimmed }
    : isPromptList
      ? { ...pack, prompts: trimmed }
      : { ...pack, questions: trimmed };

  return {
    updatedPack,
    updatedHistory: trimmedHistory,
    addedCount: accepted.length
  };
}

export function pairPacksIntoBatches(packs, groupSize = 2) {
  const buckets = new Map();
  for (const pack of packs) {
    const key = `${pack.mode}::${pack.targetGame ?? "IMPOSTER"}`;
    if (!buckets.has(key)) buckets.set(key, []);
    buckets.get(key).push(pack);
  }

  const batches = [];
  for (const [, list] of buckets) {
    for (let i = 0; i < list.length; i += groupSize) {
      batches.push({
        mode: list[0].mode,
        targetGame: list[0].targetGame ?? "IMPOSTER",
        packs: list.slice(i, i + groupSize)
      });
    }
  }
  return batches;
}

export function collectCrossGameWords(packs, targetGame) {
  if (targetGame === "JUST_ONE") {
    return packs
      .filter((p) => p.mode === "WORDS" && p.targetGame === "IMPOSTER")
      .flatMap((p) => (p.words ?? []).map((w) => w.word));
  }
  if (targetGame === "IMPOSTER") {
    return packs
      .filter((p) => p.mode === "WORDS" && p.targetGame === "JUST_ONE")
      .flatMap((p) => (p.words ?? []).map((w) => w.word));
  }
  return [];
}
