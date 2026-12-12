import { shuffleArray } from "./just-one-rules.js";

export const HERD_MIN_PLAYERS = 3;
export const HERD_DEFAULT_WIN_TARGET = 8;
export const HERD_MAX_ANSWER_LEN = 60;

const NON_ALNUM_REGEX = /[^a-z0-9\s]/g;
const MULTI_SPACE_REGEX = /\s+/g;
const STOP_ARTICLES = new Set(["a", "an", "the", "my", "some"]);

export function normalizeHerdAnswerKey(raw) {
  const ascii = String(raw ?? "")
    .trim()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "");
  const cleaned = ascii
    .toLowerCase()
    .replace(/['’]/g, "")
    .replace(NON_ALNUM_REGEX, " ")
    .replace(MULTI_SPACE_REGEX, " ")
    .trim();
  if (!cleaned) return "";
  const tokens = cleaned.split(" ").filter(Boolean);
  const stripped = tokens.length > 1 && STOP_ARTICLES.has(tokens[0]) ? tokens.slice(1) : tokens;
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
    const dist = damerauLevenshtein(compactA, compactB);
    if ((maxLen >= 5 && dist === 1) || (minLen >= 8 && dist <= 2)) {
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
      displayLabel: pickGroupDisplayLabel(cleanMembers),
      members: cleanMembers
    });
  }
  return sortGroups(groups);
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

  return sortGroups(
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
    displayLabel: pickGroupDisplayLabel(remaining),
    members: remaining
  };
  const standalone = {
    groupId: `grp_${extracted.playerId}_${salt % 100000}`,
    displayLabel: String(extracted.rawAnswer ?? "").trim(),
    members: [extracted]
  };

  return sortGroups(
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

export function buildHerdPromptDeck(questions, randomFn = Math.random) {
  const clean = (Array.isArray(questions) ? questions : [])
    .map((q, idx) => ({
      id: String(q?.id ?? `hm_${idx}`),
      category: String(q?.category ?? "Herd Mentality"),
      question: String(q?.question ?? q?.word ?? "").trim(),
      addedAtMs: Number(q?.addedAtMs) || 0
    }))
    .filter((q) => q.question.length > 0);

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
