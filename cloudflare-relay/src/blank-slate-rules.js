import { shuffleArray } from "./just-one-rules.js";

export const BLANK_SLATE_MIN_PLAYERS = 3;
export const BLANK_SLATE_DEFAULT_WIN_TARGET = 25;
export const BLANK_SLATE_MAX_ANSWER_LEN = 28;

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

function extractCueTokens(cuePrompt) {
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
    const cueTokens = extractCueTokens(cuePrompt);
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

function damerauLevenshtein(a, b) {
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
    const dist = damerauLevenshtein(stemA, stemB);
    if (dist === 1 && isAllowedFirstCharSubstitution(stemA, stemB)) {
      return true;
    }
  }
  return false;
}

function pickGroupDisplayLabel(members) {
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

function sortGroups(groups) {
  return [...groups].sort((a, b) => {
    const ptsDiff = pointsForBlankSlateGroupSize(b.members.length) - pointsForBlankSlateGroupSize(a.members.length);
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
      displayLabel: pickGroupDisplayLabel(cleanMembers),
      members: cleanMembers
    });
  }
  return sortGroups(groups);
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

  return sortGroups(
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
    displayLabel: pickGroupDisplayLabel(remaining),
    members: remaining
  };
  const standalone = {
    groupId: `bsg_${extracted.playerId}_${salt % 100000}`,
    displayLabel: String(extracted.rawAnswer ?? "").trim(),
    members: [extracted]
  };

  return sortGroups(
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

export function buildBlankSlateCueDeck(cues, randomFn = Math.random) {
  const clean = (Array.isArray(cues) ? cues : [])
    .map((c, idx) => ({
      id: String(c?.id ?? `bs_${idx}`),
      category: String(c?.category ?? "Blank Slate"),
      cue: String(c?.cue ?? c?.question ?? c?.word ?? "").trim(),
      addedAtMs: Number(c?.addedAtMs) || 0
    }))
    .filter((c) => c.cue.length > 0);

  if (clean.length === 0) return [];

  const byDate = new Map();
  for (const card of clean) {
    const bucketKey = card.addedAtMs;
    if (!byDate.has(bucketKey)) byDate.set(bucketKey, []);
    byDate.get(bucketKey).push(card);
  }

  const orderedBuckets = [...byDate.keys()].sort((a, b) => a - b);
  const ordered = [];
  for (const key of orderedBuckets) {
    ordered.push(...shuffleArray(byDate.get(key), randomFn));
  }
  return ordered;
}
