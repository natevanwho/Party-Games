import {
  JustOneDeckLengthMode,
  JustOneOutcome,
  areJustOneWordsSimilar,
  autoFlagDuplicateClues,
  computeJustOneTierTitle,
  dealJustOneCard,
  getJustOneClueValidationError,
  isJustOneClueCanceled,
  isSingleWordClueValid,
  resolveJustOneDeckSize,
  shuffleArray
} from "./just-one-rules.js";
import {
  ACT_YOUR_AGE_HAND_SIZE,
  MAX_ACT_YOUR_AGE,
  MIN_ACT_YOUR_AGE,
  MIN_ACT_YOUR_AGE_PLAYERS,
  ageBracketLabelAndTip,
  buildShuffledAgeDeck,
  playCardAndDrawReplacement,
  scoreActYourAgeTurn
} from "./act-your-age-rules.js";
import {
  HERD_DEFAULT_WIN_TARGET,
  HERD_MAX_ANSWER_LEN,
  HERD_MIN_PLAYERS,
  buildHerdPromptDeck,
  buildInitialHerdAnswerGroups,
  evaluateHerdRound,
  mergeHerdGroups,
  splitHerdMemberFromGroup
} from "./herd-mentality-rules.js";
import {
  BLANK_SLATE_DEFAULT_WIN_TARGET,
  BLANK_SLATE_MIN_PLAYERS,
  buildBlankSlateCueDeck,
  buildInitialBlankSlateGroups,
  evaluateBlankSlateRound,
  getBlankSlateAnswerValidationError,
  mergeBlankSlateGroups,
  pointsForBlankSlateGroupSize,
  splitBlankSlateMemberFromGroup
} from "./blank-slate-rules.js";

const ROOM_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

export function generateRoomCode(randomFn = Math.random) {
  let code = "";
  for (let i = 0; i < 4; i++) {
    code += ROOM_CODE_ALPHABET[Math.floor(randomFn() * ROOM_CODE_ALPHABET.length)];
  }
  return code;
}

export function generateToken(randomFn = Math.random) {
  const bytes = [];
  for (let i = 0; i < 16; i++) {
    bytes.push(Math.floor(randomFn() * 256).toString(16).padStart(2, "0"));
  }
  return bytes.join("");
}

const SUPPORTED_QR_GAMES = ["just_one", "act_your_age", "herd_mentality", "blank_slate", "imposter"];

export function createInitialRoomState({ roomCode, gameType, hostName, randomFn = Math.random }) {
  const cleanGameType = SUPPORTED_QR_GAMES.includes(gameType) ? gameType : "just_one";
  const cleanHostName = String(hostName ?? "Host").trim() || "Host";
  const hostToken = generateToken(randomFn);
  const hostId = "seat_0";
  return {
    roomCode: String(roomCode).toUpperCase(),
    gameType: cleanGameType,
    status: "LOBBY", // "LOBBY" | "PLAYING" | "ENDED"
    hostToken,
    hostPlayerId: hostId,
    nextSeatSeq: 1,
    createdAt: Date.now(),
    lastActivityAt: Date.now(),
    seats: [
      {
        playerId: hostId,
        playerName: cleanHostName,
        seatIndex: 0,
        isHost: true,
        connected: false,
        playerToken: hostToken
      }
    ],
    justOne: null,
    actYourAge: null,
    herdMentality: null,
    blankSlate: null,
    imposter: null
  };
}

function reindexSeats(room) {
  room.seats.forEach((seat, idx) => {
    seat.seatIndex = idx;
  });
}

function findSeatByToken(room, token) {
  if (!token) return null;
  return room.seats.find((s) => s.playerToken === token) ?? null;
}

function assertHost(room, token) {
  if (!token || token !== room.hostToken) {
    throw new Error("Only the room Host can perform this action.");
  }
}

export function joinOrReconnectSeat(room, { name, token, reclaim = false }, randomFn = Math.random) {
  room.lastActivityAt = Date.now();
  if (room.status === "ENDED") {
    throw new Error("This room has already ended.");
  }

  const byToken = findSeatByToken(room, token);
  if (byToken) {
    byToken.connected = true;
    return { seat: byToken, reconnected: true };
  }

  const cleanName = String(name ?? "").trim();
  if (!cleanName) {
    throw new Error("Enter your name to join.");
  }
  if (cleanName.length > 24) {
    throw new Error("Name must be 24 characters or fewer.");
  }

  const existingByName = room.seats.find(
    (s) => s.playerName.toLowerCase() === cleanName.toLowerCase()
  );
  if (existingByName) {
    if (!existingByName.isHost && (!existingByName.connected || reclaim)) {
      existingByName.connected = true;
      return { seat: existingByName, reconnected: true };
    }
    throw new Error(`${cleanName} is already in this room. Pick another name or ask the Host.`);
  }

  if (room.status !== "LOBBY") {
    throw new Error("Game already started—ask the Host to start a new game or reclaim your previous seat.");
  }
  const maxSeats =
    room.gameType === "herd_mentality" ||
    room.gameType === "blank_slate" ||
    room.gameType === "imposter"
      ? 20
      : 12;
  if (room.seats.length >= maxSeats) {
    throw new Error(`Room is full (max ${maxSeats} players).`);
  }

  const newSeat = {
    playerId: `seat_${room.nextSeatSeq++}`,
    playerName: cleanName,
    seatIndex: room.seats.length,
    isHost: false,
    connected: true,
    playerToken: generateToken(randomFn)
  };
  room.seats.push(newSeat);
  reindexSeats(room);
  return { seat: newSeat, reconnected: false };
}

function buildJustOneWriterStatuses(seats, guesserSeatIndex) {
  return seats
    .filter((_, idx) => idx !== guesserSeatIndex)
    .map((s) => ({
      seatIndex: s.seatIndex,
      playerId: s.playerId,
      name: s.playerName,
      cluesSubmitted: false,
      skipped: false
    }));
}

function startJustOneSession(room, { deckLengthMode, words }, randomFn = Math.random) {
  if (room.seats.length < 3) {
    throw new Error("Need at least 3 players in the room to start Just One.");
  }
  const cleanPool = (Array.isArray(words) ? words : [])
    .map((w, idx) => ({
      id: String(w?.id ?? `w_${idx}`),
      category: String(w?.category ?? "Mixed"),
      word: String(w?.word ?? "").trim()
    }))
    .filter((w) => w.word.length > 0);

  if (cleanPool.length < 5) {
    throw new Error("Select Just One packs with at least 5 words.");
  }

  const mode = Object.values(JustOneDeckLengthMode).includes(deckLengthMode)
    ? deckLengthMode
    : JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS;
  const deckSize = resolveJustOneDeckSize(room.seats.length, mode);
  const dealt = dealJustOneCard(1, cleanPool, [], randomFn);
  if (!dealt) {
    throw new Error("Could not deal first Just One card.");
  }

  const guesserSeatIndex = 0;
  room.status = "PLAYING";
  room.justOne = {
    phase: "WRITE_CLUES",
    promptRevision: 1,
    deckLengthMode: mode,
    wordPool: cleanPool,
    usedWordIds: dealt.nextUsedWordIds,
    guesserSeatIndex,
    deckTotalCards: deckSize,
    deckRemaining: deckSize,
    wonCount: 0,
    cardNumberInGame: 1,
    currentCard: dealt.card,
    writerStatuses: buildJustOneWriterStatuses(room.seats, guesserSeatIndex),
    submittedClues: [],
    lastOutcome: null,
    history: []
  };
}

function startActYourAgeSession(room, { rotations, cards }, randomFn = Math.random) {
  if (room.seats.length < MIN_ACT_YOUR_AGE_PLAYERS) {
    throw new Error(`Need at least ${MIN_ACT_YOUR_AGE_PLAYERS} players to start Act Your Age.`);
  }
  const cleanCards = (Array.isArray(cards) ? cards : [])
    .map((c, idx) => ({
      id: String(c?.id ?? `aya_${idx}`),
      category: String(c?.category ?? "Mixed"),
      question: String(c?.question ?? c?.word ?? "").trim()
    }))
    .filter((c) => c.question.length > 0);

  if (cleanCards.length < room.seats.length * ACT_YOUR_AGE_HAND_SIZE) {
    throw new Error(
      `Need at least ${room.seats.length * ACT_YOUR_AGE_HAND_SIZE} question cards for ${room.seats.length} players.`
    );
  }

  const players = room.seats.map((seat, index) => ({
    id: seat.playerId,
    name: seat.playerName,
    circleIndex: index,
    score: 0,
    closestWins: 0,
    exactHitsAsGuesser: 0,
    exactBonusesAsActor: 0
  }));

  const shuffledAges = buildShuffledAgeDeck(randomFn);
  const shuffledCards = shuffleArray(cleanCards, randomFn);
  const handsByPlayerId = {};
  let cursor = 0;
  for (const player of players) {
    handsByPlayerId[player.id] = shuffledCards.slice(cursor, cursor + ACT_YOUR_AGE_HAND_SIZE);
    cursor += ACT_YOUR_AGE_HAND_SIZE;
  }

  const clampedRotations = Math.max(1, Math.min(3, Number(rotations) || 3));
  room.status = "PLAYING";
  room.actYourAge = prepareActYourAgeTurn(
    {
      phase: "PICK_QUESTIONS",
      rotationsTotal: clampedRotations,
      sourceCards: cleanCards,
      players,
      ageDeck: shuffledAges,
      drawPile: shuffledCards.slice(cursor),
      discardPile: [],
      skippedCardIds: [],
      handsByPlayerId,
      lastDrawnCardIdByPlayer: {},
      turnIndex: 0,
      turnHistory: []
    },
    0
  );
}

function prepareActYourAgeTurn(base, turnIndex, actorIndexOverride = null) {
  const players = base.players;
  const actorIndex =
    actorIndexOverride !== null && actorIndexOverride !== undefined
      ? ((actorIndexOverride % players.length) + players.length) % players.length
      : turnIndex % players.length;
  const actor = players[actorIndex];
  const guesserOrderIds = [];
  for (let offset = 1; offset < players.length; offset++) {
    guesserOrderIds.push(players[(actorIndex + offset) % players.length].id);
  }
  const secretAge = base.ageDeck[turnIndex % base.ageDeck.length] ?? 25;
  return {
    ...base,
    phase: "PICK_QUESTIONS",
    promptRevision: (base.promptRevision ?? 0) + 1,
    turnIndex,
    actorIndex,
    actorId: actor.id,
    guesserOrderIds,
    skippedPlayerIds: [],
    currentSecretAge: secretAge,
    pickedCardByGuesserId: {},
    askedQuestionsThisTurn: [],
    readoutCheckedGuesserIds: [],
    submittedGuesses: {},
    turnStartPlayersSnapshot: players.map((p) => ({ ...p })),
    lastTurnResult: null
  };
}

function finalizeQuestionsToReadout(aya, randomFn = Math.random) {
  const skippedSet = new Set(aya.skippedPlayerIds ?? []);
  const orderedQuestions = [];
  for (const guesserId of aya.guesserOrderIds) {
    if (skippedSet.has(guesserId)) continue;
    const pickedCardId = aya.pickedCardByGuesserId[guesserId];
    const hand = aya.handsByPlayerId[guesserId] ?? [];
    const card = hand.find((c) => c.id === pickedCardId) ?? hand[0];
    if (!card) continue;

    const guesser = aya.players.find((p) => p.id === guesserId);
    const drawRes = playCardAndDrawReplacement(hand, card.id, aya.drawPile, aya.discardPile, randomFn);
    aya.handsByPlayerId[guesserId] = drawRes.updatedHand;
    aya.drawPile = drawRes.updatedDrawPile;
    aya.discardPile = drawRes.updatedDiscardPile;
    if (drawRes.drawnReplacementCard?.id) {
      aya.lastDrawnCardIdByPlayer[guesserId] = drawRes.drawnReplacementCard.id;
    } else {
      delete aya.lastDrawnCardIdByPlayer[guesserId];
    }

    orderedQuestions.push({
      cardId: card.id,
      guesserId,
      guesserName: guesser?.name ?? "",
      question: card.question,
      category: card.category
    });
  }
  aya.askedQuestionsThisTurn = orderedQuestions;
  aya.readoutCheckedGuesserIds = [];
  aya.phase = "QUESTION_READOUT";
}

function finalizeActYourAgeTurnScoring(aya, { recalculate = false } = {}) {
  const basePlayers =
    recalculate && Array.isArray(aya.turnStartPlayersSnapshot) && aya.turnStartPlayersSnapshot.length === aya.players.length
      ? aya.turnStartPlayersSnapshot.map((p) => ({ ...p }))
      : aya.players;
  const actor = basePlayers[aya.actorIndex];
  const skippedSet = new Set(aya.skippedPlayerIds ?? []);
  const guessers = aya.guesserOrderIds
    .filter((id) => !skippedSet.has(id) || Number.isInteger(aya.submittedGuesses[id]))
    .map((id) => basePlayers.find((p) => p.id === id))
    .filter(Boolean);

  const result = scoreActYourAgeTurn({
    turnNumber: aya.turnIndex + 1,
    rotationNumber: Math.floor(aya.turnIndex / basePlayers.length) + 1,
    actor,
    secretAge: aya.currentSecretAge,
    guessers,
    guesses: aya.submittedGuesses,
    askedQuestions: aya.askedQuestionsThisTurn
  });

  if (!recalculate) {
    aya.turnStartPlayersSnapshot = basePlayers.map((p) => ({ ...p }));
  }

  aya.players = basePlayers.map((player) => {
    const outcome = result.guessOutcomes.find((o) => o.playerId === player.id);
    if (player.id === actor.id && result.actorPointsDelta !== 0) {
      return {
        ...player,
        score: player.score + result.actorPointsDelta,
        exactBonusesAsActor: player.exactBonusesAsActor + (result.exactMatchCount ?? 0)
      };
    }
    if (outcome) {
      return {
        ...player,
        score: player.score + outcome.pointsAwarded,
        closestWins: player.closestWins + (outcome.isClosestWinner ? 1 : 0),
        exactHitsAsGuesser: player.exactHitsAsGuesser + (outcome.isExactHit ? 1 : 0)
      };
    }
    return player;
  });

  aya.lastTurnResult = result;
  if (recalculate) {
    const idx = aya.turnHistory.findIndex((h) => h.turnNumber === result.turnNumber);
    if (idx >= 0) {
      const nextHistory = [...aya.turnHistory];
      nextHistory[idx] = result;
      aya.turnHistory = nextHistory;
    } else {
      aya.turnHistory = [...aya.turnHistory, result];
    }
  } else {
    aya.turnHistory = [...aya.turnHistory, result];
  }
  aya.phase = "TURN_RESULTS";
}

function drawNextHerdCard(hm, randomFn = Math.random) {
  if (!hm.deckQueue || hm.deckQueue.length === 0) {
    const skippedSet = new Set(hm.skippedQuestionIds ?? []);
    const nonSkipped = (hm.sourceQuestions ?? []).filter((q) => !skippedSet.has(q.id));
    const pool = nonSkipped.length > 0 ? nonSkipped : hm.sourceQuestions;
    hm.deckQueue = buildHerdPromptDeck(pool, randomFn);
  }
  const [nextCard, ...rest] = hm.deckQueue;
  hm.deckQueue = rest;
  return nextCard ?? { id: `hm_fallback_${hm.roundNumber}`, category: "Herd Mentality", question: "What is the best pizza topping?" };
}

function transitionHerdToReview(hm) {
  const submissions = Object.entries(hm.submittedAnswersByPlayerId).map(([playerId, rawAnswer]) => {
    const player = hm.players.find((p) => p.id === playerId);
    return {
      playerId,
      playerName: player?.name ?? "",
      rawAnswer
    };
  });
  hm.answerGroups = buildInitialHerdAnswerGroups(submissions);
  hm.phase = "REVIEW_ANSWERS";
}

function startHerdMentalitySession(room, { questions }, randomFn = Math.random) {
  if (room.seats.length < HERD_MIN_PLAYERS) {
    throw new Error(`Need at least ${HERD_MIN_PLAYERS} players to start Herd Mentality.`);
  }
  const sourceQuestions = (Array.isArray(questions) ? questions : [])
    .map((q, idx) => ({
      id: String(q?.id ?? `hm_${idx}`),
      category: String(q?.category ?? "Herd Mentality"),
      question: String(q?.question ?? q?.word ?? "").trim(),
      addedAtMs: Number(q?.addedAtMs) || 0
    }))
    .filter((q) => q.question.length > 0);

  if (sourceQuestions.length === 0) {
    throw new Error("Select at least one Herd Mentality prompt pack before starting.");
  }

  const deckQueue = buildHerdPromptDeck(sourceQuestions, randomFn);
  const firstCard = deckQueue[0];
  const remainingDeck = deckQueue.slice(1);

  const players = room.seats.map((seat, idx) => ({
    id: seat.playerId,
    name: seat.playerName,
    circleIndex: idx,
    cows: 0,
    roundsWon: 0,
    pinkCowPickups: 0
  }));

  room.status = "PLAYING";
  room.herdMentality = {
    phase: "WRITE_ANSWERS",
    promptRevision: 1,
    roundNumber: 1,
    winTargetCows: HERD_DEFAULT_WIN_TARGET,
    pinkCowHolderId: null,
    sourceQuestions,
    deckQueue: remainingDeck,
    skippedQuestionIds: [],
    skippedPlayerIds: [],
    currentCard: firstCard,
    players,
    submittedAnswersByPlayerId: {},
    answerGroups: [],
    lastRoundResult: null,
    winnerPlayerId: null,
    history: []
  };
}

function drawNextBlankSlateCard(bs, randomFn = Math.random) {
  if (!bs.deckQueue || bs.deckQueue.length === 0) {
    const skippedSet = new Set(bs.skippedCueIds ?? []);
    const nonSkipped = (bs.sourceCues ?? []).filter((c) => !skippedSet.has(c.id));
    const pool = nonSkipped.length > 0 ? nonSkipped : bs.sourceCues;
    bs.deckQueue = buildBlankSlateCueDeck(pool, randomFn);
  }
  const [nextCard, ...rest] = bs.deckQueue;
  bs.deckQueue = rest;
  return nextCard ?? { id: `bs_fallback_${bs.roundNumber}`, category: "Blank Slate", cue: "Cream ______" };
}

function transitionBlankSlateToReview(bs) {
  const submissions = Object.entries(bs.submittedAnswersByPlayerId).map(([playerId, rawAnswer]) => {
    const player = bs.players.find((p) => p.id === playerId);
    return {
      playerId,
      playerName: player?.name ?? "",
      rawAnswer
    };
  });
  bs.answerGroups = buildInitialBlankSlateGroups(submissions);
  bs.phase = "REVIEW_ANSWERS";
}

function startBlankSlateSession(room, { cues, winTargetPoints }, randomFn = Math.random) {
  if (room.seats.length < BLANK_SLATE_MIN_PLAYERS) {
    throw new Error(`Need at least ${BLANK_SLATE_MIN_PLAYERS} players to start Blank Slate.`);
  }
  const sourceCues = (Array.isArray(cues) ? cues : [])
    .map((c, idx) => ({
      id: String(c?.id ?? `bs_${idx}`),
      category: String(c?.category ?? "Blank Slate"),
      cue: String(c?.cue ?? c?.question ?? c?.word ?? "").trim(),
      addedAtMs: Number(c?.addedAtMs) || 0
    }))
    .filter((c) => c.cue.length > 0);

  if (sourceCues.length === 0) {
    throw new Error("Select at least one Blank Slate cue pack before starting.");
  }

  const parsedTarget = Number(winTargetPoints);
  const clampedTarget =
    Number.isInteger(parsedTarget) && parsedTarget >= 5 && parsedTarget <= 100
      ? parsedTarget
      : BLANK_SLATE_DEFAULT_WIN_TARGET;

  const deckQueue = buildBlankSlateCueDeck(sourceCues, randomFn);
  const firstCard = deckQueue[0];
  const remainingDeck = deckQueue.slice(1);

  const players = room.seats.map((seat, idx) => ({
    id: seat.playerId,
    name: seat.playerName,
    circleIndex: idx,
    score: 0,
    exactPairsCount: 0,
    crowdMatchesCount: 0
  }));

  room.status = "PLAYING";
  room.blankSlate = {
    phase: "WRITE_ANSWERS",
    promptRevision: 1,
    roundNumber: 1,
    winTargetPoints: clampedTarget,
    sourceCues,
    deckQueue: remainingDeck,
    skippedCueIds: [],
    skippedPlayerIds: [],
    currentCard: firstCard,
    players,
    submittedAnswersByPlayerId: {},
    answerGroups: [],
    lastRoundResult: null,
    winnerPlayerId: null,
    history: []
  };
}

function drawNextImposterPrompt(imp, randomFn = Math.random) {
  const skipped = new Set(imp.skippedPromptIds ?? []);
  const used = new Set(imp.usedPromptIds ?? []);
  for (const id of skipped) used.add(id);
  let unused = imp.promptPool.filter((p) => !used.has(p.id));
  if (unused.length === 0) {
    used.clear();
    const nonSkipped = imp.promptPool.filter((p) => !skipped.has(p.id));
    if (nonSkipped.length > 0) {
      for (const id of skipped) used.add(id);
      unused = shuffleArray(nonSkipped, randomFn);
    } else {
      unused = shuffleArray(imp.promptPool, randomFn);
    }
  }
  const nextPrompt = unused[0];
  if (nextPrompt) used.add(nextPrompt.id);
  imp.usedPromptIds = [...used];
  return nextPrompt;
}

function chooseImposterCount(playerCount, { imposterCountOption, isRandomImposterCount }, randomFn = Math.random) {
  if (isRandomImposterCount) {
    const maxCap = Math.max(1, Math.min(playerCount, Math.ceil(playerCount / 2)));
    const roll = randomFn();
    if (roll < 0.08) return 0;
    if (maxCap >= 2 && roll > 0.72) return 2;
    return 1;
  }
  const parsed = Number(imposterCountOption);
  if (!Number.isInteger(parsed)) return 1;
  return Math.max(0, Math.min(playerCount, parsed));
}

function setupImposterRound(room, imp, roundNumber, randomFn = Math.random) {
  const prompt = drawNextImposterPrompt(imp, randomFn);
  const count = chooseImposterCount(room.seats.length, imp, randomFn);
  const shuffledIds = shuffleArray(room.seats.map((s) => s.playerId), randomFn);
  const imposterIds = shuffledIds.slice(0, count);
  const startingPlayer = room.seats[Math.floor(randomFn() * room.seats.length)] ?? room.seats[0];

  imp.roundNumber = roundNumber;
  imp.promptRevision = (imp.promptRevision ?? 0) + 1;
  imp.phase = "ROLE_VIEW";
  imp.currentPrompt = prompt;
  imp.imposterIds = imposterIds;
  imp.startingPlayerId = startingPlayer?.playerId ?? room.hostPlayerId;
  imp.readyPlayerIds = [];
  imp.skippedPlayerIds = [];
  imp.submittedAnswersByPlayerId = {};
  imp.mainQuestionRevealed = false;
  imp.discussionEndsAtMs = null;
  imp.votesByPlayerId = {};
  imp.lastResult = null;
  return imp;
}

function finalizeImposterVoting(room, imp) {
  const voteCounts = {};
  const votersBySuspectId = {};
  let noImpostersVotes = 0;
  const noImpostersVoterNames = [];
  const seatById = new Map(room.seats.map((s) => [s.playerId, s]));

  for (const s of room.seats) {
    voteCounts[s.playerId] = 0;
    votersBySuspectId[s.playerId] = [];
  }

  for (const [voterId, ballot] of Object.entries(imp.votesByPlayerId)) {
    const voterName = seatById.get(voterId)?.playerName ?? "";
    if (ballot?.noImposters) {
      noImpostersVotes += 1;
      if (voterName) noImpostersVoterNames.push(voterName);
    } else if (Array.isArray(ballot?.suspectIds)) {
      for (const suspectId of ballot.suspectIds) {
        if (suspectId in voteCounts) {
          voteCounts[suspectId] += 1;
          if (voterName) votersBySuspectId[suspectId].push(voterName);
        }
      }
    }
  }

  const maxSuspectVotes = Math.max(0, ...Object.values(voteCounts));
  let votedNoImposters = false;
  let accusedIds = [];

  if (maxSuspectVotes === 0 || noImpostersVotes > maxSuspectVotes) {
    votedNoImposters = true;
  } else {
    const ranked = Object.entries(voteCounts)
      .filter(([, count]) => count > 0)
      .sort((a, b) => b[1] - a[1]);
    const targetSlots = Math.max(1, imp.imposterIds.length);
    const cutoffVotes = ranked[Math.min(targetSlots - 1, ranked.length - 1)]?.[1] ?? maxSuspectVotes;
    accusedIds = ranked.filter(([, count]) => count >= cutoffVotes).map(([id]) => id);
  }

  const actualSet = new Set(imp.imposterIds);
  const accusedSet = new Set(accusedIds);
  const actualNames = imp.imposterIds.map((id) => seatById.get(id)?.playerName ?? "").filter(Boolean);
  const sameSet =
    actualSet.size === accusedSet.size && [...actualSet].every((id) => accusedSet.has(id));
  const overlapCount = [...accusedSet].filter((id) => actualSet.has(id)).length;

  let headline;
  let subline;
  let crewWon;
  if (actualSet.size === 0 && votedNoImposters) {
    headline = "Spot On!";
    subline = "There really were zero imposters this round.";
    crewWon = true;
  } else if (actualSet.size === 0) {
    headline = "Plot Twist!";
    subline = "There were zero imposters in the circle!";
    crewWon = false;
  } else if (sameSet) {
    headline = actualNames.length === 1 ? "Imposter Caught!" : "All Imposters Caught!";
    subline = `The circle spotted ${actualNames.join(", ")}.`;
    crewWon = true;
  } else if (overlapCount > 0) {
    headline = "Partial Catch!";
    subline = `You caught some, while ${actualNames.join(", ")} slipped past.`;
    crewWon = false;
  } else {
    headline = actualNames.length === 1 ? "Imposter Escaped!" : "Imposters Escaped!";
    subline = `${actualNames.join(", ")} blended right in.`;
    crewWon = false;
  }

  imp.lastResult = {
    headline,
    subline,
    crewWon,
    votedNoImposters,
    accusedIds,
    voteCounts,
    votersBySuspectId,
    noImpostersVotes,
    noImpostersVoterNames
  };
  imp.phase = "RESULTS";
}

function startImposterSession(
  room,
  { mode, imposterCountOption, isRandomImposterCount, discussionSeconds, prompts },
  randomFn = Math.random
) {
  if (room.seats.length < 3) {
    throw new Error("Need at least 3 players in the room to start Imposter.");
  }
  const cleanMode = mode === "QUESTIONS" ? "QUESTIONS" : "WORDS";
  const cleanPrompts = (Array.isArray(prompts) ? prompts : [])
    .map((p, idx) => {
      if (cleanMode === "WORDS") {
        return {
          id: String(p?.id ?? `imp_w_${idx}`),
          category: String(p?.category ?? "Mixed"),
          word: String(p?.word ?? "").trim()
        };
      }
      return {
        id: String(p?.id ?? `imp_q_${idx}`),
        category: String(p?.category ?? "Questions"),
        mainQuestion: String(p?.mainQuestion ?? "").trim(),
        imposterQuestion: String(p?.imposterQuestion ?? "").trim()
      };
    })
    .filter((p) => (cleanMode === "WORDS" ? p.word.length > 0 : p.mainQuestion.length > 0 && p.imposterQuestion.length > 0));

  if (cleanPrompts.length === 0) {
    throw new Error("Select at least one Imposter pack with prompts before starting.");
  }

  const parsedTimer = Number(discussionSeconds);
  const clampedTimer =
    Number.isInteger(parsedTimer) && parsedTimer >= 0 && parsedTimer <= 300 ? parsedTimer : 0;

  room.status = "PLAYING";
  room.imposter = setupImposterRound(
    room,
    {
      mode: cleanMode,
      imposterCountOption: Number.isInteger(Number(imposterCountOption))
        ? Number(imposterCountOption)
        : 1,
      isRandomImposterCount: Boolean(isRandomImposterCount),
      discussionSeconds: clampedTimer,
      promptPool: shuffleArray(cleanPrompts, randomFn),
      usedPromptIds: [],
      skippedPromptIds: []
    },
    1,
    randomFn
  );
}

export function applyRoomCommand(room, token, message, randomFn = Math.random) {
  const seat = findSeatByToken(room, token);
  if (!seat) {
    throw new Error("Unauthorized room session.");
  }
  if (room.status === "ENDED" && message?.type !== "PING") {
    throw new Error("This room has already ended.");
  }

  room.lastActivityAt = Date.now();
  const type = message?.type;

  switch (type) {
    case "HOST_UPDATE_NAME": {
      assertHost(room, token);
      const clean = String(message.name ?? "").trim();
      if (!clean) throw new Error("Enter a valid Host name.");
      const conflict = room.seats.some(
        (s) => s.playerId !== seat.playerId && s.playerName.toLowerCase() === clean.toLowerCase()
      );
      if (conflict) throw new Error(`${clean} is already seated.`);
      seat.playerName = clean;
      return;
    }

    case "REORDER_SEAT": {
      assertHost(room, token);
      if (room.status !== "LOBBY") throw new Error("Can only reorder seats in the lobby.");
      const from = Number(message.fromIndex);
      const to = Number(message.toIndex);
      if (
        !Number.isInteger(from) ||
        !Number.isInteger(to) ||
        from < 0 ||
        to < 0 ||
        from >= room.seats.length ||
        to >= room.seats.length
      ) {
        return;
      }
      const [moved] = room.seats.splice(from, 1);
      room.seats.splice(to, 0, moved);
      reindexSeats(room);
      return;
    }

    case "KICK_SEAT": {
      assertHost(room, token);
      const targetId = String(message.playerId ?? "");
      if (targetId === room.hostPlayerId) throw new Error("Host cannot remove themselves.");
      const idx = room.seats.findIndex((s) => s.playerId === targetId);
      if (idx === -1) return;
      room.seats.splice(idx, 1);
      reindexSeats(room);
      if (room.status === "PLAYING" && room.seats.length < 3) {
        room.status = "LOBBY";
        room.justOne = null;
        room.actYourAge = null;
        room.herdMentality = null;
        room.blankSlate = null;
        room.imposter = null;
      }
      return;
    }

    case "SWITCH_GAME": {
      assertHost(room, token);
      const nextGameType = String(message.gameType ?? "").trim();
      if (!SUPPORTED_QR_GAMES.includes(nextGameType)) {
        throw new Error("Unsupported game type for QR room switching.");
      }
      room.gameType = nextGameType;
      room.status = "LOBBY";
      room.justOne = null;
      room.actYourAge = null;
      room.herdMentality = null;
      room.blankSlate = null;
      room.imposter = null;
      return;
    }

    case "END_ROOM": {
      assertHost(room, token);
      room.status = "ENDED";
      return;
    }

    case "START_JUST_ONE": {
      assertHost(room, token);
      if (room.gameType !== "just_one") throw new Error("Room is not configured for Just One.");
      startJustOneSession(room, message, randomFn);
      return;
    }

    case "START_ACT_YOUR_AGE": {
      assertHost(room, token);
      if (room.gameType !== "act_your_age") throw new Error("Room is not configured for Act Your Age.");
      startActYourAgeSession(room, message, randomFn);
      return;
    }

    case "START_HERD_MENTALITY": {
      assertHost(room, token);
      if (room.gameType !== "herd_mentality") {
        throw new Error("Room is not configured for Herd Mentality.");
      }
      startHerdMentalitySession(room, message, randomFn);
      return;
    }

    case "START_BLANK_SLATE": {
      assertHost(room, token);
      if (room.gameType !== "blank_slate") {
        throw new Error("Room is not configured for Blank Slate.");
      }
      startBlankSlateSession(room, message, randomFn);
      return;
    }

    case "START_IMPOSTER": {
      assertHost(room, token);
      if (room.gameType !== "imposter") {
        throw new Error("Room is not configured for Imposter.");
      }
      startImposterSession(room, message, randomFn);
      return;
    }

    case "PLAY_AGAIN": {
      assertHost(room, token);
      if (room.gameType === "just_one" && room.justOne) {
        startJustOneSession(
          room,
          { deckLengthMode: room.justOne.deckLengthMode, words: room.justOne.wordPool },
          randomFn
        );
      } else if (room.gameType === "act_your_age" && room.actYourAge) {
        startActYourAgeSession(
          room,
          { rotations: room.actYourAge.rotationsTotal, cards: room.actYourAge.sourceCards },
          randomFn
        );
      } else if (room.gameType === "herd_mentality" && room.herdMentality) {
        startHerdMentalitySession(
          room,
          { questions: room.herdMentality.sourceQuestions },
          randomFn
        );
      } else if (room.gameType === "blank_slate" && room.blankSlate) {
        startBlankSlateSession(
          room,
          {
            cues: room.blankSlate.sourceCues,
            winTargetPoints: room.blankSlate.winTargetPoints
          },
          randomFn
        );
      } else if (room.gameType === "imposter" && room.imposter) {
        startImposterSession(
          room,
          {
            mode: room.imposter.mode,
            imposterCountOption: room.imposter.imposterCountOption,
            isRandomImposterCount: room.imposter.isRandomImposterCount,
            discussionSeconds: room.imposter.discussionSeconds,
            prompts: room.imposter.promptPool
          },
          randomFn
        );
      }
      return;
    }

    // ==================== JUST ONE COMMANDS ====================

    case "JO_PICK_SLOT": {
      const jo = room.justOne;
      if (!jo) return;
      if (jo.phase === "WRITE_CLUES") return;
      if (jo.phase !== "PICK_NUMBER") throw new Error("Not waiting for slot selection.");
      const isGuesser = seat.seatIndex === jo.guesserSeatIndex;
      if (!isGuesser && !seat.isHost) {
        throw new Error("Only the active Guesser or Host can pick the number.");
      }
      const slotIndex = Number(message.slotIndex);
      if (!Number.isInteger(slotIndex) || slotIndex < 0 || slotIndex >= 5) {
        throw new Error("Pick a slot from 1 to 5.");
      }
      jo.currentCard.chosenIndex = slotIndex;
      jo.writerStatuses = buildJustOneWriterStatuses(room.seats, jo.guesserSeatIndex);
      jo.submittedClues = [];
      jo.phase = "WRITE_CLUES";
      return;
    }

    case "JO_SUBMIT_CLUES": {
      const jo = room.justOne;
      if (!jo || jo.phase !== "WRITE_CLUES") throw new Error("Not accepting clues right now.");
      if (seat.seatIndex === jo.guesserSeatIndex) {
        throw new Error("The active Guesser cannot submit clues.");
      }
      const required = room.seats.length === 3 ? 2 : 1;
      const mysteryWord = jo.currentCard.words[jo.currentCard.chosenIndex]?.word ?? "";
      const rawClues = Array.isArray(message.clues) ? message.clues.slice(0, required) : [];
      const cleaned = rawClues.map((c) => String(c ?? "").trim()).filter(Boolean);
      const firstErr = cleaned.map((c) => getJustOneClueValidationError(c, mysteryWord)).find(Boolean);
      if (cleaned.length !== required || !cleaned.every((c) => isSingleWordClueValid(c, mysteryWord))) {
        throw new Error(
          firstErr ||
            (required === 2
              ? "Not allowed: Enter 2 legal 1-word clues (no spaces, acronyms, or unnatural hyphenated words)."
              : "Not allowed: Enter 1 legal 1-word clue (no spaces, acronyms, or unnatural hyphenated words).")
        );
      }
      if (required >= 2 && areJustOneWordsSimilar(cleaned[0], cleaned[1])) {
        throw new Error("Not allowed: Your two clues match each other! Enter two different legal 1-word clues.");
      }

      jo.submittedClues = [
        ...jo.submittedClues.filter((c) => c.writerPlayerId !== seat.playerId),
        ...cleaned.map((rawText, idx) => ({
          id: `clue_${jo.cardNumberInGame}_${seat.playerId}_${idx + 1}`,
          writerPlayerId: seat.playerId,
          writerSeatIndex: seat.seatIndex,
          writerName: seat.playerName,
          clueNumber: idx + 1,
          rawText,
          isAutoCanceled: false,
          isManuallyOverridden: false
        }))
      ];

      jo.writerStatuses = jo.writerStatuses.map((w) =>
        w.playerId === seat.playerId ? { ...w, cluesSubmitted: true, skipped: false } : w
      );

      if (jo.writerStatuses.every((w) => w.cluesSubmitted)) {
        const mysteryWord = jo.currentCard.words[jo.currentCard.chosenIndex]?.word ?? "";
        jo.submittedClues = autoFlagDuplicateClues(jo.submittedClues, mysteryWord);
        jo.phase = "REVIEW_CLUES";
      }
      return;
    }

    case "JO_SKIP_WRITER": {
      assertHost(room, token);
      const jo = room.justOne;
      if (!jo || jo.phase !== "WRITE_CLUES") return;
      const targetPlayerId = String(message.playerId ?? "");
      jo.submittedClues = jo.submittedClues.filter((c) => c.writerPlayerId !== targetPlayerId);
      jo.writerStatuses = jo.writerStatuses.map((w) =>
        w.playerId === targetPlayerId ? { ...w, cluesSubmitted: true, skipped: true } : w
      );
      if (jo.writerStatuses.every((w) => w.cluesSubmitted)) {
        const mysteryWord = jo.currentCard.words[jo.currentCard.chosenIndex]?.word ?? "";
        jo.submittedClues = autoFlagDuplicateClues(jo.submittedClues, mysteryWord);
        jo.phase = "REVIEW_CLUES";
      }
      return;
    }

    case "JO_FORCE_TO_REVIEW": {
      assertHost(room, token);
      const jo = room.justOne;
      if (!jo || jo.phase !== "WRITE_CLUES") return;
      jo.writerStatuses = jo.writerStatuses.map((w) =>
        w.cluesSubmitted ? w : { ...w, cluesSubmitted: true, skipped: true }
      );
      const mysteryWord = jo.currentCard.words[jo.currentCard.chosenIndex]?.word ?? "";
      jo.submittedClues = autoFlagDuplicateClues(jo.submittedClues, mysteryWord);
      jo.phase = "REVIEW_CLUES";
      return;
    }

    case "JO_TOGGLE_CLUE": {
      const jo = room.justOne;
      if (!jo || jo.phase !== "REVIEW_CLUES") return;
      if (seat.seatIndex === jo.guesserSeatIndex) {
        throw new Error("The active Guesser cannot review or toggle clues.");
      }
      const hostSeat = room.seats.find((s) => s.playerId === room.hostPlayerId) ?? null;
      const hostIsGuesser = hostSeat?.seatIndex === jo.guesserSeatIndex;
      if (!hostIsGuesser && token !== room.hostToken) {
        throw new Error("Only the room Host can perform this action.");
      }
      const clueId = String(message.clueId ?? "");
      jo.submittedClues = jo.submittedClues.map((c) =>
        c.id === clueId ? { ...c, isManuallyOverridden: !c.isManuallyOverridden } : c
      );
      return;
    }

    case "JO_CONFIRM_CLUES": {
      const jo = room.justOne;
      if (!jo || jo.phase !== "REVIEW_CLUES") return;
      const hostSeat = room.seats.find((s) => s.playerId === room.hostPlayerId) ?? null;
      const hostIsGuesser = hostSeat?.seatIndex === jo.guesserSeatIndex;
      const isNonGuesserWriter = seat.seatIndex !== jo.guesserSeatIndex;
      if (token !== room.hostToken && !(hostIsGuesser && isNonGuesserWriter)) {
        throw new Error("Only the room Host can perform this action.");
      }
      jo.phase = "GUESS_WORD";
      return;
    }

    case "JO_RECORD_OUTCOME": {
      assertHost(room, token);
      const jo = room.justOne;
      if (!jo || jo.phase !== "GUESS_WORD") return;
      const outcome = message.outcome;
      if (!Object.values(JustOneOutcome).includes(outcome)) {
        throw new Error("Invalid outcome.");
      }
      const mysteryWord = jo.currentCard.words[jo.currentCard.chosenIndex]?.word ?? "";
      if (jo.deckRemaining > 0) {
        if (outcome === JustOneOutcome.CORRECT) jo.wonCount += 1;
        jo.deckRemaining = Math.max(0, jo.deckRemaining - 1);
      }
      jo.lastOutcome = outcome;
      jo.history.push({
        cardNumber: jo.cardNumberInGame,
        guesserName: room.seats[jo.guesserSeatIndex]?.playerName ?? "",
        mysteryWord,
        outcome,
        survivingClues: jo.submittedClues.filter((c) => !isJustOneClueCanceled(c)).map((c) => c.rawText),
        canceledClues: jo.submittedClues.filter((c) => isJustOneClueCanceled(c)).map((c) => c.rawText)
      });
      jo.phase = "ROUND_OUTCOME";
      return;
    }

    case "JO_NEXT_CARD": {
      assertHost(room, token);
      const jo = room.justOne;
      if (!jo || jo.phase !== "ROUND_OUTCOME") return;
      if (jo.deckRemaining <= 0) {
        jo.phase = "GAME_OVER";
        return;
      }
      const nextNum = jo.cardNumberInGame + 1;
      const dealt = dealJustOneCard(nextNum, jo.wordPool, jo.usedWordIds, randomFn);
      if (!dealt) {
        jo.phase = "GAME_OVER";
        return;
      }
      jo.usedWordIds = dealt.nextUsedWordIds;
      jo.guesserSeatIndex = (jo.guesserSeatIndex + 1) % room.seats.length;
      jo.cardNumberInGame = nextNum;
      jo.promptRevision = (jo.promptRevision ?? 1) + 1;
      jo.currentCard = dealt.card;
      jo.writerStatuses = buildJustOneWriterStatuses(room.seats, jo.guesserSeatIndex);
      jo.submittedClues = [];
      jo.lastOutcome = null;
      jo.phase = "WRITE_CLUES";
      return;
    }

    case "JO_SKIP_CARD": {
      assertHost(room, token);
      const jo = room.justOne;
      if (!jo || jo.phase === "ROUND_OUTCOME" || jo.phase === "GAME_OVER") return;
      const dealt = dealJustOneCard(jo.cardNumberInGame, jo.wordPool, jo.usedWordIds, randomFn);
      if (!dealt) return;
      jo.usedWordIds = dealt.nextUsedWordIds;
      jo.promptRevision = (jo.promptRevision ?? 1) + 1;
      jo.currentCard = dealt.card;
      jo.writerStatuses = buildJustOneWriterStatuses(room.seats, jo.guesserSeatIndex);
      jo.submittedClues = [];
      jo.lastOutcome = null;
      jo.phase = "WRITE_CLUES";
      return;
    }

    case "JO_SKIP_GUESSER": {
      assertHost(room, token);
      const jo = room.justOne;
      if (!jo || jo.phase === "ROUND_OUTCOME" || jo.phase === "GAME_OVER") return;
      if (room.seats.length < 2) return;
      // Rotate to next guesser in the circle without removing the skipped player or consuming a deck card.
      jo.guesserSeatIndex = (jo.guesserSeatIndex + 1) % room.seats.length;
      jo.promptRevision = (jo.promptRevision ?? 1) + 1;
      const dealt = dealJustOneCard(jo.cardNumberInGame, jo.wordPool, jo.usedWordIds, randomFn);
      if (dealt) {
        jo.usedWordIds = dealt.nextUsedWordIds;
        jo.currentCard = dealt.card;
      }
      jo.writerStatuses = buildJustOneWriterStatuses(room.seats, jo.guesserSeatIndex);
      jo.submittedClues = [];
      jo.lastOutcome = null;
      jo.phase = "WRITE_CLUES";
      return;
    }

    // ==================== ACT YOUR AGE COMMANDS ====================

    case "AYA_SUBMIT_QUESTION": {
      const aya = room.actYourAge;
      if (!aya || aya.phase !== "PICK_QUESTIONS") {
        throw new Error("Not in secret question selection phase.");
      }
      if (seat.playerId === aya.actorId) {
        throw new Error("The Actor does not pick a question.");
      }
      const cardId = String(message.cardId ?? "");
      const hand = aya.handsByPlayerId[seat.playerId] ?? [];
      if (!hand.some((c) => c.id === cardId)) {
        throw new Error("Selected card is not in your hand.");
      }
      aya.pickedCardByGuesserId[seat.playerId] = cardId;
      aya.skippedPlayerIds = (aya.skippedPlayerIds ?? []).filter((id) => id !== seat.playerId);
      const skippedSet = new Set(aya.skippedPlayerIds ?? []);
      if (aya.guesserOrderIds.every((id) => skippedSet.has(id) || Boolean(aya.pickedCardByGuesserId[id]))) {
        finalizeQuestionsToReadout(aya, randomFn);
      }
      return;
    }

    case "AYA_FORCE_TO_READOUT": {
      assertHost(room, token);
      const aya = room.actYourAge;
      if (!aya || aya.phase !== "PICK_QUESTIONS") return;
      for (const guesserId of aya.guesserOrderIds) {
        if (!aya.pickedCardByGuesserId[guesserId]) {
          const fallback = aya.handsByPlayerId[guesserId]?.[0];
          if (fallback) aya.pickedCardByGuesserId[guesserId] = fallback.id;
        }
      }
      finalizeQuestionsToReadout(aya, randomFn);
      return;
    }

    case "AYA_TOGGLE_READOUT": {
      const aya = room.actYourAge;
      if (!aya || aya.phase !== "QUESTION_READOUT") return;
      const targetGuesserId = String(message.guesserId ?? "");
      if (!seat.isHost && seat.playerId !== targetGuesserId && seat.playerId !== aya.actorId) {
        throw new Error("Only that player, the Actor, or the Host can mark this question read.");
      }
      const set = new Set(aya.readoutCheckedGuesserIds);
      if (set.has(targetGuesserId)) set.delete(targetGuesserId);
      else set.add(targetGuesserId);
      aya.readoutCheckedGuesserIds = [...set];
      return;
    }

    case "AYA_START_GUESSING": {
      assertHost(room, token);
      const aya = room.actYourAge;
      if (!aya || aya.phase !== "QUESTION_READOUT") return;
      aya.submittedGuesses = {};
      aya.phase = "SUBMIT_GUESSES";
      return;
    }

    case "AYA_SUBMIT_GUESS": {
      const aya = room.actYourAge;
      if (!aya || aya.phase !== "SUBMIT_GUESSES") {
        throw new Error("Not accepting age guesses right now.");
      }
      if (seat.playerId === aya.actorId) {
        throw new Error("The Actor does not guess their own age.");
      }
      const age = Number(message.age);
      if (!Number.isInteger(age) || age < MIN_ACT_YOUR_AGE || age > MAX_ACT_YOUR_AGE) {
        throw new Error(`Age guess must be a whole number between ${MIN_ACT_YOUR_AGE} and ${MAX_ACT_YOUR_AGE}.`);
      }
      aya.submittedGuesses[seat.playerId] = age;
      aya.skippedPlayerIds = (aya.skippedPlayerIds ?? []).filter((id) => id !== seat.playerId);
      const skippedSet = new Set(aya.skippedPlayerIds ?? []);
      if (aya.guesserOrderIds.every((id) => skippedSet.has(id) || Number.isInteger(aya.submittedGuesses[id]))) {
        finalizeActYourAgeTurnScoring(aya);
      }
      return;
    }

    case "AYA_FORCE_SCORE_TURN": {
      assertHost(room, token);
      const aya = room.actYourAge;
      if (!aya || aya.phase !== "SUBMIT_GUESSES") return;
      if (Object.keys(aya.submittedGuesses).length === 0) {
        throw new Error("Wait for at least 1 guess before scoring the turn.");
      }
      finalizeActYourAgeTurnScoring(aya);
      return;
    }

    case "AYA_OVERRIDE_GUESS": {
      assertHost(room, token);
      const aya = room.actYourAge;
      if (!aya || (aya.phase !== "SUBMIT_GUESSES" && aya.phase !== "TURN_RESULTS")) {
        throw new Error("Can only override guesses during guessing or turn results.");
      }
      const targetPlayerId = String(message.playerId ?? "");
      if (!targetPlayerId || targetPlayerId === aya.actorId || !aya.guesserOrderIds.includes(targetPlayerId)) {
        throw new Error("Select a valid guesser to override.");
      }
      const age = Number(message.age);
      if (!Number.isInteger(age) || age < MIN_ACT_YOUR_AGE || age > MAX_ACT_YOUR_AGE) {
        throw new Error(`Age guess must be a whole number between ${MIN_ACT_YOUR_AGE} and ${MAX_ACT_YOUR_AGE}.`);
      }
      aya.submittedGuesses[targetPlayerId] = age;
      aya.skippedPlayerIds = (aya.skippedPlayerIds ?? []).filter((id) => id !== targetPlayerId);
      if (aya.phase === "TURN_RESULTS") {
        finalizeActYourAgeTurnScoring(aya, { recalculate: true });
      } else {
        const skippedSet = new Set(aya.skippedPlayerIds ?? []);
        if (aya.guesserOrderIds.every((id) => skippedSet.has(id) || Number.isInteger(aya.submittedGuesses[id]))) {
          finalizeActYourAgeTurnScoring(aya);
        }
      }
      return;
    }

    case "AYA_NEXT_TURN": {
      assertHost(room, token);
      const aya = room.actYourAge;
      if (!aya || aya.phase !== "TURN_RESULTS") return;
      const nextTurn = aya.turnIndex + 1;
      const totalTurns = aya.players.length * aya.rotationsTotal;
      if (nextTurn >= totalTurns) {
        aya.phase = "GAME_OVER";
        return;
      }
      const nextActorIdx = (aya.actorIndex + 1) % aya.players.length;
      room.actYourAge = prepareActYourAgeTurn(aya, nextTurn, nextActorIdx);
      return;
    }

    case "AYA_SKIP_ACTOR": {
      assertHost(room, token);
      const aya = room.actYourAge;
      if (!aya || aya.phase === "TURN_RESULTS" || aya.phase === "GAME_OVER") return;
      if (aya.players.length < 2) return;
      // Rotate to the next actor without consuming the turn or removing the skipped player.
      const nextActorIdx = (aya.actorIndex + 1) % aya.players.length;
      room.actYourAge = prepareActYourAgeTurn(aya, aya.turnIndex, nextActorIdx);
      return;
    }

    case "AYA_SKIP_PLAYER": {
      assertHost(room, token);
      const aya = room.actYourAge;
      if (!aya || (aya.phase !== "PICK_QUESTIONS" && aya.phase !== "SUBMIT_GUESSES")) return;
      const targetPlayerId = String(message.playerId ?? "");
      if (!aya.guesserOrderIds.includes(targetPlayerId)) return;
      const skippedSet = new Set(aya.skippedPlayerIds ?? []);
      skippedSet.add(targetPlayerId);
      aya.skippedPlayerIds = [...skippedSet];
      if (aya.phase === "PICK_QUESTIONS") {
        delete aya.pickedCardByGuesserId[targetPlayerId];
        if (aya.guesserOrderIds.every((id) => skippedSet.has(id) || Boolean(aya.pickedCardByGuesserId[id]))) {
          finalizeQuestionsToReadout(aya, randomFn);
        }
      } else if (aya.phase === "SUBMIT_GUESSES") {
        delete aya.submittedGuesses[targetPlayerId];
        const hasAnyGuess = Object.keys(aya.submittedGuesses).length > 0;
        if (hasAnyGuess && aya.guesserOrderIds.every((id) => skippedSet.has(id) || Number.isInteger(aya.submittedGuesses[id]))) {
          finalizeActYourAgeTurnScoring(aya);
        }
      }
      return;
    }

    case "AYA_SKIP_QUESTION": {
      assertHost(room, token);
      const aya = room.actYourAge;
      if (!aya || aya.phase === "TURN_RESULTS" || aya.phase === "GAME_OVER") return;

      const skippedSet = new Set(aya.skippedCardIds ?? []);
      const drawReplacement = (skippedCard) => {
        if (skippedCard?.id) {
          skippedSet.add(skippedCard.id);
        }
        // Do NOT put skipped cards back into discardPile so they won't resurface.
        if (!aya.drawPile || aya.drawPile.length === 0) {
          const recyclableDiscard = (aya.discardPile ?? []).filter((c) => !skippedSet.has(c.id));
          if (recyclableDiscard.length > 0) {
            aya.drawPile = shuffleArray(recyclableDiscard, randomFn);
            aya.discardPile = [];
          } else if (aya.sourceCards && aya.sourceCards.length > 0) {
            const nonSkipped = aya.sourceCards.filter((c) => !skippedSet.has(c.id));
            aya.drawPile = shuffleArray(nonSkipped.length > 0 ? nonSkipped : aya.sourceCards, randomFn);
          }
        }
        const [nextCard, ...rest] = aya.drawPile ?? [];
        aya.drawPile = rest;
        return nextCard ?? skippedCard ?? null;
      };

      if (aya.phase === "PICK_QUESTIONS") {
        // Deal fresh hands for every guesser while preserving actor, turnIndex, and scores.
        for (const guesserId of aya.guesserOrderIds) {
          const oldHand = aya.handsByPlayerId[guesserId] ?? [];
          const newHand = [];
          for (const card of oldHand) {
            const replacement = drawReplacement(card);
            if (replacement) newHand.push(replacement);
          }
          aya.handsByPlayerId[guesserId] = newHand;
          delete aya.lastDrawnCardIdByPlayer[guesserId];
        }
        aya.skippedCardIds = [...skippedSet];
        aya.pickedCardByGuesserId = {};
        aya.submittedGuesses = {};
        aya.readoutCheckedGuesserIds = [];
        aya.promptRevision = (aya.promptRevision ?? 1) + 1;
        return;
      }

      // QUESTION_READOUT or SUBMIT_GUESSES: replace either one guesser's question or all asked questions.
      const targetGuesserId = message.guesserId ? String(message.guesserId) : null;
      const targets = targetGuesserId
        ? aya.askedQuestionsThisTurn.filter((q) => q.guesserId === targetGuesserId)
        : aya.askedQuestionsThisTurn;
      if (targets.length === 0) return;

      const updatedQuestions = aya.askedQuestionsThisTurn.map((q) => {
        if (targetGuesserId && q.guesserId !== targetGuesserId) return q;
        const replacement = drawReplacement({
          id: q.cardId ?? `aya_skipped_${aya.turnIndex}_${q.guesserId}`,
          category: q.category ?? "Mixed",
          question: q.question ?? ""
        });
        if (!replacement) return q;
        return {
          cardId: replacement.id,
          guesserId: q.guesserId,
          guesserName: q.guesserName,
          question: replacement.question,
          category: replacement.category
        };
      });

      aya.skippedCardIds = [...skippedSet];
      aya.askedQuestionsThisTurn = updatedQuestions;
      aya.promptRevision = (aya.promptRevision ?? 1) + 1;
      if (targetGuesserId) {
        aya.readoutCheckedGuesserIds = (aya.readoutCheckedGuesserIds ?? []).filter(
          (id) => id !== targetGuesserId
        );
      } else {
        aya.readoutCheckedGuesserIds = [];
      }
      if (aya.phase === "SUBMIT_GUESSES") {
        aya.submittedGuesses = {};
        aya.phase = "QUESTION_READOUT";
      } else {
        aya.submittedGuesses = {};
      }
      return;
    }

    // ==================== HERD MENTALITY COMMANDS ====================

    case "HM_SUBMIT_ANSWER": {
      const hm = room.herdMentality;
      if (!hm || hm.phase !== "WRITE_ANSWERS") {
        throw new Error("Not accepting answers right now.");
      }
      const cleanAnswer = String(message.answer ?? "").trim().replace(/\s+/g, " ");
      if (!cleanAnswer) {
        throw new Error("Enter an answer before locking in.");
      }
      if (cleanAnswer.length > HERD_MAX_ANSWER_LEN) {
        throw new Error(`Keep your answer to ${HERD_MAX_ANSWER_LEN} characters or fewer.`);
      }
      hm.submittedAnswersByPlayerId[seat.playerId] = cleanAnswer;
      hm.skippedPlayerIds = (hm.skippedPlayerIds ?? []).filter((id) => id !== seat.playerId);
      const skippedSet = new Set(hm.skippedPlayerIds ?? []);
      if (hm.players.every((p) => skippedSet.has(p.id) || Boolean(hm.submittedAnswersByPlayerId[p.id]))) {
        transitionHerdToReview(hm);
      }
      return;
    }

    case "HM_FORCE_TO_REVIEW": {
      assertHost(room, token);
      const hm = room.herdMentality;
      if (!hm || hm.phase !== "WRITE_ANSWERS") return;
      const submittedCount = Object.keys(hm.submittedAnswersByPlayerId).length;
      if (submittedCount < 2) {
        throw new Error("Wait for at least 2 players to submit an answer first.");
      }
      transitionHerdToReview(hm);
      return;
    }

    case "HM_MERGE_GROUPS": {
      assertHost(room, token);
      const hm = room.herdMentality;
      if (!hm || hm.phase !== "REVIEW_ANSWERS") return;
      const sourceGroupId = String(message.sourceGroupId ?? "");
      const targetGroupId = String(message.targetGroupId ?? "");
      hm.answerGroups = mergeHerdGroups(hm.answerGroups, sourceGroupId, targetGroupId);
      return;
    }

    case "HM_SPLIT_ANSWER": {
      assertHost(room, token);
      const hm = room.herdMentality;
      if (!hm || hm.phase !== "REVIEW_ANSWERS") return;
      const groupId = String(message.groupId ?? "");
      const playerId = String(message.playerId ?? "");
      hm.answerGroups = splitHerdMemberFromGroup(hm.answerGroups, groupId, playerId);
      return;
    }

    case "HM_CONFIRM_ROUND": {
      assertHost(room, token);
      const hm = room.herdMentality;
      if (!hm || hm.phase !== "REVIEW_ANSWERS") return;
      const evaluation = evaluateHerdRound({
        groups: hm.answerGroups,
        currentPinkCowHolderId: hm.pinkCowHolderId,
        players: hm.players,
        winTargetCows: hm.winTargetCows
      });
      const cowWinnerSet = new Set(evaluation.cowWinnerIds);
      const previousPinkHolderId = hm.pinkCowHolderId;

      hm.players = hm.players.map((p) => {
        const wonCow = cowWinnerSet.has(p.id);
        const receivedPinkCow =
          evaluation.pinkCowRecipientId === p.id && previousPinkHolderId !== p.id;
        return {
          ...p,
          cows: p.cows + (wonCow ? 1 : 0),
          roundsWon: p.roundsWon + (wonCow ? 1 : 0),
          pinkCowPickups: p.pinkCowPickups + (receivedPinkCow ? 1 : 0)
        };
      });

      hm.pinkCowHolderId = evaluation.nextPinkCowHolderId;
      hm.winTargetCows = evaluation.nextWinTargetCows;

      const playerById = new Map(hm.players.map((p) => [p.id, p]));
      const cowWinnerNames = evaluation.cowWinnerIds
        .map((id) => playerById.get(id)?.name ?? "")
        .filter(Boolean);
      const pinkCowRecipientName = evaluation.pinkCowRecipientId
        ? playerById.get(evaluation.pinkCowRecipientId)?.name ?? null
        : null;
      const pinkCowHolderNameAfter = hm.pinkCowHolderId
        ? playerById.get(hm.pinkCowHolderId)?.name ?? null
        : null;

      const record = {
        roundNumber: hm.roundNumber,
        question: hm.currentCard.question,
        winningGroupId: evaluation.winningGroupId,
        winningLabel: evaluation.winningLabel,
        cowWinnerIds: evaluation.cowWinnerIds,
        cowWinnerNames,
        isMajorityTie: evaluation.isMajorityTie,
        allUnique: evaluation.allUnique,
        pinkCowRecipientId: evaluation.pinkCowRecipientId,
        pinkCowRecipientName,
        pinkCowChanged: evaluation.pinkCowChanged,
        pinkCowHolderIdAfter: hm.pinkCowHolderId,
        pinkCowHolderNameAfter,
        tiebreakerTriggered: evaluation.tiebreakerTriggered,
        winTargetAfter: hm.winTargetCows,
        groupsSummary: hm.answerGroups.map(
          (g) => `${g.displayLabel} (${g.members.length})`
        )
      };

      hm.lastRoundResult = record;
      hm.history = [...hm.history, record];

      if (evaluation.winnerPlayerId) {
        hm.winnerPlayerId = evaluation.winnerPlayerId;
        hm.phase = "GAME_OVER";
      } else {
        hm.phase = "ROUND_RESULTS";
      }
      return;
    }

    case "HM_NEXT_ROUND": {
      assertHost(room, token);
      const hm = room.herdMentality;
      if (!hm || hm.phase !== "ROUND_RESULTS") return;
      hm.roundNumber += 1;
      hm.promptRevision = (hm.promptRevision ?? 1) + 1;
      hm.currentCard = drawNextHerdCard(hm, randomFn);
      hm.skippedPlayerIds = [];
      hm.submittedAnswersByPlayerId = {};
      hm.answerGroups = [];
      hm.lastRoundResult = null;
      hm.phase = "WRITE_ANSWERS";
      return;
    }

    case "HM_SKIP_PLAYER": {
      assertHost(room, token);
      const hm = room.herdMentality;
      if (!hm || hm.phase !== "WRITE_ANSWERS") return;
      const targetPlayerId = String(message.playerId ?? "");
      if (!hm.players.some((p) => p.id === targetPlayerId)) return;
      const skippedSet = new Set(hm.skippedPlayerIds ?? []);
      skippedSet.add(targetPlayerId);
      delete hm.submittedAnswersByPlayerId[targetPlayerId];
      hm.skippedPlayerIds = [...skippedSet];
      const submittedCount = Object.keys(hm.submittedAnswersByPlayerId).length;
      if (
        submittedCount >= 1 &&
        hm.players.every((p) => skippedSet.has(p.id) || Boolean(hm.submittedAnswersByPlayerId[p.id]))
      ) {
        transitionHerdToReview(hm);
      }
      return;
    }

    case "HM_SKIP_QUESTION": {
      assertHost(room, token);
      const hm = room.herdMentality;
      if (!hm || (hm.phase !== "WRITE_ANSWERS" && hm.phase !== "REVIEW_ANSWERS")) return;
      if (hm.currentCard?.id) {
        const skippedSet = new Set(hm.skippedQuestionIds ?? []);
        skippedSet.add(hm.currentCard.id);
        hm.skippedQuestionIds = [...skippedSet];
      }
      hm.promptRevision = (hm.promptRevision ?? 1) + 1;
      hm.currentCard = drawNextHerdCard(hm, randomFn);
      hm.skippedPlayerIds = [];
      hm.submittedAnswersByPlayerId = {};
      hm.answerGroups = [];
      hm.lastRoundResult = null;
      hm.phase = "WRITE_ANSWERS";
      return;
    }

    // ==================== BLANK SLATE COMMANDS ====================

    case "BS_SUBMIT_ANSWER": {
      const bs = room.blankSlate;
      if (!bs || bs.phase !== "WRITE_ANSWERS") {
        throw new Error("Not accepting answers right now.");
      }
      const err = getBlankSlateAnswerValidationError(message.answer, bs.currentCard?.cue ?? "");
      if (err) {
        throw new Error(err);
      }
      bs.submittedAnswersByPlayerId[seat.playerId] = String(message.answer ?? "").trim();
      bs.skippedPlayerIds = (bs.skippedPlayerIds ?? []).filter((id) => id !== seat.playerId);
      const skippedSet = new Set(bs.skippedPlayerIds ?? []);
      if (bs.players.every((p) => skippedSet.has(p.id) || Boolean(bs.submittedAnswersByPlayerId[p.id]))) {
        transitionBlankSlateToReview(bs);
      }
      return;
    }

    case "BS_FORCE_TO_REVIEW": {
      assertHost(room, token);
      const bs = room.blankSlate;
      if (!bs || bs.phase !== "WRITE_ANSWERS") return;
      const submittedCount = Object.keys(bs.submittedAnswersByPlayerId).length;
      if (submittedCount < 2) {
        throw new Error("Wait for at least 2 players to submit a word first.");
      }
      transitionBlankSlateToReview(bs);
      return;
    }

    case "BS_MERGE_GROUPS": {
      assertHost(room, token);
      const bs = room.blankSlate;
      if (!bs || bs.phase !== "REVIEW_ANSWERS") return;
      const sourceGroupId = String(message.sourceGroupId ?? "");
      const targetGroupId = String(message.targetGroupId ?? "");
      bs.answerGroups = mergeBlankSlateGroups(bs.answerGroups, sourceGroupId, targetGroupId);
      return;
    }

    case "BS_SPLIT_ANSWER": {
      assertHost(room, token);
      const bs = room.blankSlate;
      if (!bs || bs.phase !== "REVIEW_ANSWERS") return;
      const groupId = String(message.groupId ?? "");
      const playerId = String(message.playerId ?? "");
      bs.answerGroups = splitBlankSlateMemberFromGroup(bs.answerGroups, groupId, playerId);
      return;
    }

    case "BS_CONFIRM_ROUND": {
      assertHost(room, token);
      const bs = room.blankSlate;
      if (!bs || bs.phase !== "REVIEW_ANSWERS") return;
      const evaluation = evaluateBlankSlateRound({
        groups: bs.answerGroups,
        players: bs.players,
        winTargetPoints: bs.winTargetPoints
      });

      bs.players = bs.players.map((p) => {
        const pts = evaluation.playerPointsAwarded[p.id] ?? 0;
        return {
          ...p,
          score: p.score + pts,
          exactPairsCount: p.exactPairsCount + (pts === 3 ? 1 : 0),
          crowdMatchesCount: p.crowdMatchesCount + (pts === 1 ? 1 : 0)
        };
      });

      bs.winTargetPoints = evaluation.nextWinTargetPoints;

      const playerById = new Map(bs.players.map((p) => [p.id, p]));
      const pairWinnerIds = bs.answerGroups
        .filter((g) => g.members.length === 2)
        .flatMap((g) => g.members.map((m) => m.playerId));
      const crowdWinnerIds = bs.answerGroups
        .filter((g) => g.members.length >= 3)
        .flatMap((g) => g.members.map((m) => m.playerId));

      const record = {
        roundNumber: bs.roundNumber,
        cue: bs.currentCard?.cue ?? "",
        pairLabels: bs.answerGroups
          .filter((g) => g.members.length === 2)
          .map((g) => g.displayLabel),
        crowdLabels: bs.answerGroups
          .filter((g) => g.members.length >= 3)
          .map((g) => `${g.displayLabel} (${g.members.length})`),
        pairWinnerIds,
        pairWinnerNames: pairWinnerIds.map((id) => playerById.get(id)?.name ?? "").filter(Boolean),
        crowdWinnerIds,
        crowdWinnerNames: crowdWinnerIds.map((id) => playerById.get(id)?.name ?? "").filter(Boolean),
        playerPointsAwarded: evaluation.playerPointsAwarded,
        tiebreakerTriggered: evaluation.tiebreakerTriggered,
        winTargetAfter: bs.winTargetPoints,
        groupsSummary: bs.answerGroups.map(
          (g) => `${g.displayLabel} (${g.members.length}: +${pointsForBlankSlateGroupSize(g.members.length)})`
        )
      };

      bs.lastRoundResult = record;
      bs.history = [...bs.history, record];

      if (evaluation.winnerPlayerId) {
        bs.winnerPlayerId = evaluation.winnerPlayerId;
        bs.phase = "GAME_OVER";
      } else {
        bs.phase = "ROUND_RESULTS";
      }
      return;
    }

    case "BS_NEXT_ROUND": {
      assertHost(room, token);
      const bs = room.blankSlate;
      if (!bs || bs.phase !== "ROUND_RESULTS") return;
      bs.roundNumber += 1;
      bs.promptRevision = (bs.promptRevision ?? 1) + 1;
      bs.currentCard = drawNextBlankSlateCard(bs, randomFn);
      bs.skippedPlayerIds = [];
      bs.submittedAnswersByPlayerId = {};
      bs.answerGroups = [];
      bs.lastRoundResult = null;
      bs.phase = "WRITE_ANSWERS";
      return;
    }

    case "BS_SKIP_PLAYER": {
      assertHost(room, token);
      const bs = room.blankSlate;
      if (!bs || bs.phase !== "WRITE_ANSWERS") return;
      const targetPlayerId = String(message.playerId ?? "");
      if (!bs.players.some((p) => p.id === targetPlayerId)) return;
      const skippedSet = new Set(bs.skippedPlayerIds ?? []);
      skippedSet.add(targetPlayerId);
      delete bs.submittedAnswersByPlayerId[targetPlayerId];
      bs.skippedPlayerIds = [...skippedSet];
      const submittedCount = Object.keys(bs.submittedAnswersByPlayerId).length;
      if (
        submittedCount >= 1 &&
        bs.players.every((p) => skippedSet.has(p.id) || Boolean(bs.submittedAnswersByPlayerId[p.id]))
      ) {
        transitionBlankSlateToReview(bs);
      }
      return;
    }

    case "BS_SKIP_CUE": {
      assertHost(room, token);
      const bs = room.blankSlate;
      if (!bs || (bs.phase !== "WRITE_ANSWERS" && bs.phase !== "REVIEW_ANSWERS")) return;
      if (bs.currentCard?.id) {
        const skippedSet = new Set(bs.skippedCueIds ?? []);
        skippedSet.add(bs.currentCard.id);
        bs.skippedCueIds = [...skippedSet];
      }
      bs.promptRevision = (bs.promptRevision ?? 1) + 1;
      bs.currentCard = drawNextBlankSlateCard(bs, randomFn);
      bs.skippedPlayerIds = [];
      bs.submittedAnswersByPlayerId = {};
      bs.answerGroups = [];
      bs.lastRoundResult = null;
      bs.phase = "WRITE_ANSWERS";
      return;
    }

    // ==================== IMPOSTER COMMANDS ====================

    case "IMP_MARK_READY": {
      const imp = room.imposter;
      if (!imp || imp.phase !== "ROLE_VIEW") return;
      const set = new Set(imp.readyPlayerIds);
      if (message.ready === false) set.delete(seat.playerId);
      else set.add(seat.playerId);
      imp.readyPlayerIds = [...set];
      imp.skippedPlayerIds = (imp.skippedPlayerIds ?? []).filter((id) => id !== seat.playerId);
      const impSkipped = new Set(imp.skippedPlayerIds ?? []);
      if (
        imp.mode === "WORDS" &&
        room.seats.every((s) => impSkipped.has(s.playerId) || set.has(s.playerId))
      ) {
        imp.phase = "DISCUSSION";
        imp.discussionEndsAtMs =
          imp.discussionSeconds > 0 ? Date.now() + imp.discussionSeconds * 1000 : null;
      }
      return;
    }

    case "IMP_SUBMIT_ANSWER": {
      const imp = room.imposter;
      if (!imp || imp.phase !== "ROLE_VIEW") {
        throw new Error("Not accepting secret answers right now.");
      }
      if (imp.mode !== "QUESTIONS") {
        throw new Error("Written answers are only used in Questions mode.");
      }
      const clean = String(message.answer ?? "").trim().replace(/\s+/g, " ");
      if (!clean) {
        throw new Error("Enter an answer before locking in.");
      }
      if (clean.length > 80) {
        throw new Error("Keep your answer to 80 characters or fewer.");
      }
      imp.submittedAnswersByPlayerId[seat.playerId] = clean;
      imp.skippedPlayerIds = (imp.skippedPlayerIds ?? []).filter((id) => id !== seat.playerId);
      if (!imp.readyPlayerIds.includes(seat.playerId)) {
        imp.readyPlayerIds = [...imp.readyPlayerIds, seat.playerId];
      }
      const impSkipped = new Set(imp.skippedPlayerIds ?? []);
      if (room.seats.every((s) => impSkipped.has(s.playerId) || Boolean(imp.submittedAnswersByPlayerId[s.playerId]))) {
        imp.phase = "DISCUSSION";
        imp.discussionEndsAtMs =
          imp.discussionSeconds > 0 ? Date.now() + imp.discussionSeconds * 1000 : null;
      }
      return;
    }

    case "IMP_START_DISCUSSION": {
      assertHost(room, token);
      const imp = room.imposter;
      if (!imp || imp.phase !== "ROLE_VIEW") return;
      imp.phase = "DISCUSSION";
      imp.discussionEndsAtMs =
        imp.discussionSeconds > 0 ? Date.now() + imp.discussionSeconds * 1000 : null;
      return;
    }

    case "IMP_REROLL_STARTER": {
      assertHost(room, token);
      const imp = room.imposter;
      if (!imp || imp.phase !== "DISCUSSION") return;
      const others = room.seats.filter((s) => s.playerId !== imp.startingPlayerId);
      const pool = others.length ? others : room.seats;
      const picked = pool[Math.floor(randomFn() * pool.length)] ?? room.seats[0];
      imp.startingPlayerId = picked?.playerId ?? imp.startingPlayerId;
      return;
    }

    case "IMP_TOGGLE_MAIN_QUESTION": {
      assertHost(room, token);
      const imp = room.imposter;
      if (!imp || imp.phase !== "DISCUSSION" || imp.mode !== "QUESTIONS") return;
      imp.mainQuestionRevealed = !imp.mainQuestionRevealed;
      return;
    }

    case "IMP_START_VOTING": {
      assertHost(room, token);
      const imp = room.imposter;
      if (!imp || imp.phase !== "DISCUSSION") return;
      imp.votesByPlayerId = {};
      imp.phase = "VOTING";
      return;
    }

    case "IMP_CAST_VOTE": {
      const imp = room.imposter;
      if (!imp || imp.phase !== "VOTING") {
        throw new Error("Voting is not open right now.");
      }
      const noImposters = Boolean(message.noImposters);
      const validIds = new Set(room.seats.map((s) => s.playerId));
      const suspectIds = Array.isArray(message.suspectIds)
        ? [...new Set(message.suspectIds.map((id) => String(id)).filter((id) => validIds.has(id)))]
        : [];
      if (!noImposters && suspectIds.length === 0) {
        throw new Error("Select at least one suspect or choose No Imposters.");
      }
      imp.votesByPlayerId[seat.playerId] = {
        noImposters,
        suspectIds: noImposters ? [] : suspectIds
      };
      imp.skippedPlayerIds = (imp.skippedPlayerIds ?? []).filter((id) => id !== seat.playerId);
      const impSkipped = new Set(imp.skippedPlayerIds ?? []);
      if (room.seats.every((s) => impSkipped.has(s.playerId) || Boolean(imp.votesByPlayerId[s.playerId]))) {
        finalizeImposterVoting(room, imp);
      }
      return;
    }

    case "IMP_SKIP_PLAYER": {
      assertHost(room, token);
      const imp = room.imposter;
      if (!imp || (imp.phase !== "ROLE_VIEW" && imp.phase !== "VOTING")) return;
      const targetPlayerId = String(message.playerId ?? "");
      if (!room.seats.some((s) => s.playerId === targetPlayerId)) return;
      const skippedSet = new Set(imp.skippedPlayerIds ?? []);
      skippedSet.add(targetPlayerId);
      imp.skippedPlayerIds = [...skippedSet];
      if (imp.phase === "ROLE_VIEW") {
        delete imp.submittedAnswersByPlayerId[targetPlayerId];
        if (!imp.readyPlayerIds.includes(targetPlayerId)) {
          imp.readyPlayerIds = [...imp.readyPlayerIds, targetPlayerId];
        }
        const readySet = new Set(imp.readyPlayerIds);
        const allDone =
          imp.mode === "WORDS"
            ? room.seats.every((s) => skippedSet.has(s.playerId) || readySet.has(s.playerId))
            : room.seats.every((s) => skippedSet.has(s.playerId) || Boolean(imp.submittedAnswersByPlayerId[s.playerId]));
        if (allDone) {
          imp.phase = "DISCUSSION";
          imp.discussionEndsAtMs =
            imp.discussionSeconds > 0 ? Date.now() + imp.discussionSeconds * 1000 : null;
        }
      } else if (imp.phase === "VOTING") {
        delete imp.votesByPlayerId[targetPlayerId];
        const hasVote = Object.keys(imp.votesByPlayerId).length > 0;
        if (hasVote && room.seats.every((s) => skippedSet.has(s.playerId) || Boolean(imp.votesByPlayerId[s.playerId]))) {
          finalizeImposterVoting(room, imp);
        }
      }
      return;
    }

    case "IMP_LOCK_RESULTS": {
      assertHost(room, token);
      const imp = room.imposter;
      if (!imp || imp.phase !== "VOTING") return;
      if (Object.keys(imp.votesByPlayerId).length === 0) {
        throw new Error("Wait for at least 1 player to cast a vote first.");
      }
      finalizeImposterVoting(room, imp);
      return;
    }

    case "IMP_NEXT_ROUND": {
      assertHost(room, token);
      const imp = room.imposter;
      if (!imp || imp.phase !== "RESULTS") return;
      setupImposterRound(room, imp, imp.roundNumber + 1, randomFn);
      return;
    }

    case "IMP_SKIP_PROMPT": {
      assertHost(room, token);
      const imp = room.imposter;
      if (!imp || (imp.phase !== "ROLE_VIEW" && imp.phase !== "DISCUSSION" && imp.phase !== "VOTING")) {
        return;
      }
      if (imp.currentPrompt?.id) {
        const skippedSet = new Set(imp.skippedPromptIds ?? []);
        skippedSet.add(imp.currentPrompt.id);
        imp.skippedPromptIds = [...skippedSet];
        const usedSet = new Set(imp.usedPromptIds ?? []);
        usedSet.add(imp.currentPrompt.id);
        imp.usedPromptIds = [...usedSet];
      }
      setupImposterRound(room, imp, imp.roundNumber, randomFn);
      return;
    }

    default:
      return;
  }
}

export function projectRoomForSeat(room, viewerPlayerId) {
  const viewerSeat = room.seats.find((s) => s.playerId === viewerPlayerId) ?? null;
  const publicSeats = room.seats.map((s) => ({
    playerId: s.playerId,
    playerName: s.playerName,
    seatIndex: s.seatIndex,
    isHost: s.isHost,
    connected: s.connected
  }));

  const base = {
    roomCode: room.roomCode,
    gameType: room.gameType,
    status: room.status,
    myPlayerId: viewerPlayerId,
    myName: viewerSeat?.playerName ?? "",
    mySeatIndex: viewerSeat?.seatIndex ?? -1,
    isHost: Boolean(viewerSeat?.isHost),
    seats: publicSeats,
    justOne: null,
    actYourAge: null,
    herdMentality: null,
    blankSlate: null,
    imposter: null
  };

  if (room.gameType === "just_one" && room.justOne) {
    const jo = room.justOne;
    const isGuesser = viewerSeat?.seatIndex === jo.guesserSeatIndex;
    const guesserName = room.seats[jo.guesserSeatIndex]?.playerName ?? "";
    const chosenWord =
      jo.currentCard?.chosenIndex !== null && jo.currentCard?.chosenIndex !== undefined
        ? jo.currentCard.words[jo.currentCard.chosenIndex]
        : null;

    const canSeeMysteryWord =
      (!isGuesser && jo.phase !== "PICK_NUMBER") ||
      jo.phase === "ROUND_OUTCOME" ||
      jo.phase === "GAME_OVER";

    const canSeeCluesList =
      (!isGuesser && (jo.phase === "REVIEW_CLUES" || jo.phase === "GUESS_WORD" || jo.phase === "ROUND_OUTCOME")) ||
      (isGuesser && jo.phase === "ROUND_OUTCOME");

    const myExistingClues = !isGuesser && viewerSeat
      ? jo.submittedClues
          .filter((c) => c.writerPlayerId === viewerSeat.playerId)
          .sort((a, b) => a.clueNumber - b.clueNumber)
          .map((c) => c.rawText)
      : [];

    const myWriterStatus = viewerSeat
      ? jo.writerStatuses.find((w) => w.playerId === viewerSeat.playerId) ?? null
      : null;

    const hostSeat = room.seats.find((s) => s.playerId === room.hostPlayerId) ?? null;
    const hostIsGuesser = hostSeat?.seatIndex === jo.guesserSeatIndex;
    const canReviewClues = !isGuesser && (Boolean(viewerSeat?.isHost) || hostIsGuesser);

    base.justOne = {
      phase: jo.phase,
      promptRevision: jo.promptRevision ?? 1,
      deckLengthMode: jo.deckLengthMode,
      cardNumberInGame: jo.cardNumberInGame,
      deckTotalCards: jo.deckTotalCards,
      deckRemaining: jo.deckRemaining,
      wonCount: jo.wonCount,
      guesserSeatIndex: jo.guesserSeatIndex,
      guesserName,
      isGuesser,
      hostIsGuesser,
      canReviewClues,
      cluesPerWriter: room.seats.length === 3 ? 2 : 1,
      chosenSlotNumber:
        jo.currentCard?.chosenIndex !== null && jo.currentCard?.chosenIndex !== undefined
          ? jo.currentCard.chosenIndex + 1
          : null,
      mysteryWordId: canSeeMysteryWord || viewerSeat?.isHost ? chosenWord?.id ?? null : null,
      mysteryWord: canSeeMysteryWord ? chosenWord?.word ?? null : null,
      mysteryCategory: canSeeMysteryWord ? chosenWord?.category ?? null : null,
      writerStatuses: jo.writerStatuses.map((w) => ({
        seatIndex: w.seatIndex,
        playerId: w.playerId,
        name: w.name,
        cluesSubmitted: w.cluesSubmitted,
        skipped: Boolean(w.skipped)
      })),
      myCluesSubmitted: Boolean(myWriterStatus?.cluesSubmitted),
      myClues: myExistingClues,
      reviewClues: canSeeCluesList
        ? jo.submittedClues.map((c) => ({
            id: c.id,
            writerName: c.writerName,
            rawText: c.rawText,
            isAutoCanceled: Boolean(c.isAutoCanceled),
            isManuallyOverridden: Boolean(c.isManuallyOverridden),
            isCanceled: isJustOneClueCanceled(c)
          }))
        : [],
      survivingClues:
        jo.phase === "GUESS_WORD" || jo.phase === "ROUND_OUTCOME"
          ? jo.submittedClues.filter((c) => !isJustOneClueCanceled(c)).map((c) => c.rawText)
          : [],
      survivingClueDetails:
        jo.phase === "GUESS_WORD" || jo.phase === "ROUND_OUTCOME"
          ? jo.submittedClues
              .filter((c) => !isJustOneClueCanceled(c))
              .map((c) => ({
                id: c.id,
                writerName: c.writerName,
                rawText: c.rawText
              }))
          : [],
      lastOutcome: jo.lastOutcome,
      tierTitle: jo.phase === "GAME_OVER" ? computeJustOneTierTitle(jo.wonCount, jo.deckTotalCards) : null,
      history: jo.history
    };
  }

  if (room.gameType === "act_your_age" && room.actYourAge) {
    const aya = room.actYourAge;
    const isActor = viewerPlayerId === aya.actorId;
    const actorPlayer = aya.players[aya.actorIndex];
    const totalTurns = aya.players.length * aya.rotationsTotal;
    const [bracketTitle, bracketTip] = ageBracketLabelAndTip(aya.currentSecretAge);
    const canSeeSecretAge = isActor || aya.phase === "TURN_RESULTS" || aya.phase === "GAME_OVER";

    const ayaSkippedSet = new Set(aya.skippedPlayerIds ?? []);
    const questionProgress = aya.guesserOrderIds.map((gid) => {
      const p = aya.players.find((x) => x.id === gid);
      return {
        playerId: gid,
        playerName: p?.name ?? "",
        submitted: Boolean(aya.pickedCardByGuesserId[gid]),
        skipped: ayaSkippedSet.has(gid)
      };
    });

    const guessProgress = aya.guesserOrderIds.map((gid) => {
      const p = aya.players.find((x) => x.id === gid);
      return {
        playerId: gid,
        playerName: p?.name ?? "",
        submitted: Number.isInteger(aya.submittedGuesses[gid]),
        skipped: ayaSkippedSet.has(gid)
      };
    });

    const myPickedCardId = viewerPlayerId ? aya.pickedCardByGuesserId[viewerPlayerId] ?? null : null;
    const myHand = !isActor && viewerPlayerId ? aya.handsByPlayerId[viewerPlayerId] ?? [] : [];
    const myLockedCard = myPickedCardId ? myHand.find((c) => c.id === myPickedCardId) ?? null : null;

    const leaderboard = [...aya.players].sort(
      (a, b) =>
        b.score - a.score ||
        b.exactHitsAsGuesser - a.exactHitsAsGuesser ||
        b.closestWins - a.closestWins ||
        a.circleIndex - b.circleIndex
    );

    base.actYourAge = {
      phase: aya.phase,
      promptRevision: aya.promptRevision ?? 1,
      rotationsTotal: aya.rotationsTotal,
      currentRotation: Math.floor(aya.turnIndex / aya.players.length) + 1,
      turnNumber: aya.turnIndex + 1,
      totalTurns,
      drawPileRemaining: aya.drawPile.length,
      actorId: aya.actorId,
      actorName: actorPlayer?.name ?? "",
      isActor,
      secretAge: canSeeSecretAge ? aya.currentSecretAge : null,
      ageBracketTitle: canSeeSecretAge ? bracketTitle : null,
      ageBracketTip: canSeeSecretAge ? bracketTip : null,
      myHand,
      myNewCardId: viewerPlayerId ? aya.lastDrawnCardIdByPlayer[viewerPlayerId] ?? null : null,
      myPickedCardId,
      myLockedQuestionText: myLockedCard?.question ?? null,
      questionProgress,
      askedQuestionsThisTurn:
        aya.phase === "QUESTION_READOUT" ||
        aya.phase === "SUBMIT_GUESSES" ||
        aya.phase === "TURN_RESULTS"
          ? aya.askedQuestionsThisTurn.map((q) => ({
              ...q,
              isMine: q.guesserId === viewerPlayerId,
              isRead: aya.readoutCheckedGuesserIds.includes(q.guesserId)
            }))
          : [],
      readoutCheckedGuesserIds: aya.readoutCheckedGuesserIds,
      mySubmittedGuess: viewerPlayerId && Number.isInteger(aya.submittedGuesses[viewerPlayerId])
        ? aya.submittedGuesses[viewerPlayerId]
        : null,
      guessProgress,
      lastTurnResult: aya.phase === "TURN_RESULTS" ? aya.lastTurnResult : null,
      leaderboard
    };
  }

  if (room.gameType === "herd_mentality" && room.herdMentality) {
    const hm = room.herdMentality;
    const playerById = new Map(hm.players.map((p) => [p.id, p]));
    const pinkCowHolderName = hm.pinkCowHolderId
      ? playerById.get(hm.pinkCowHolderId)?.name ?? null
      : null;
    const winnerName = hm.winnerPlayerId
      ? playerById.get(hm.winnerPlayerId)?.name ?? null
      : null;

    const liveEvaluation =
      hm.phase === "REVIEW_ANSWERS"
        ? evaluateHerdRound({
            groups: hm.answerGroups,
            currentPinkCowHolderId: hm.pinkCowHolderId,
            players: hm.players,
            winTargetCows: hm.winTargetCows
          })
        : null;

    const sortedPlayers = [...hm.players].sort((a, b) => {
      if (b.cows !== a.cows) return b.cows - a.cows;
      const aPink = a.id === hm.pinkCowHolderId ? 1 : 0;
      const bPink = b.id === hm.pinkCowHolderId ? 1 : 0;
      if (aPink !== bPink) return aPink - bPink;
      return a.circleIndex - b.circleIndex;
    });

    base.herdMentality = {
      phase: hm.phase,
      promptRevision: hm.promptRevision ?? 1,
      roundNumber: hm.roundNumber,
      winTargetCows: hm.winTargetCows,
      questionId: hm.currentCard?.id ?? "",
      questionCategory: hm.currentCard?.category ?? "Herd Mentality",
      question: hm.currentCard?.question ?? "",
      pinkCowHolderId: hm.pinkCowHolderId,
      pinkCowHolderName,
      isMePinkCowHolder: Boolean(viewerPlayerId && hm.pinkCowHolderId === viewerPlayerId),
      players: sortedPlayers.map((p) => ({
        ...p,
        hasPinkCow: p.id === hm.pinkCowHolderId
      })),
      submissionStatuses: hm.players.map((p) => ({
        playerId: p.id,
        name: p.name,
        submitted: Boolean(hm.submittedAnswersByPlayerId[p.id]),
        skipped: Boolean((hm.skippedPlayerIds ?? []).includes(p.id))
      })),
      hasSubmitted: Boolean(viewerPlayerId && hm.submittedAnswersByPlayerId[viewerPlayerId]),
      mySubmittedAnswer: viewerPlayerId
        ? hm.submittedAnswersByPlayerId[viewerPlayerId] ?? null
        : null,
      answerGroups:
        hm.phase === "REVIEW_ANSWERS" ||
        hm.phase === "ROUND_RESULTS" ||
        hm.phase === "GAME_OVER"
          ? hm.answerGroups
          : [],
      liveEvaluation: liveEvaluation
        ? {
            winningGroupId: liveEvaluation.winningGroupId,
            winningLabel: liveEvaluation.winningLabel,
            cowWinnerIds: liveEvaluation.cowWinnerIds,
            cowWinnerNames: liveEvaluation.cowWinnerIds
              .map((id) => playerById.get(id)?.name ?? "")
              .filter(Boolean),
            isMajorityTie: liveEvaluation.isMajorityTie,
            allUnique: liveEvaluation.allUnique,
            pinkCowRecipientId: liveEvaluation.pinkCowRecipientId,
            pinkCowRecipientName: liveEvaluation.pinkCowRecipientId
              ? playerById.get(liveEvaluation.pinkCowRecipientId)?.name ?? null
              : null,
            nextPinkCowHolderId: liveEvaluation.nextPinkCowHolderId,
            nextPinkCowHolderName: liveEvaluation.nextPinkCowHolderId
              ? playerById.get(liveEvaluation.nextPinkCowHolderId)?.name ?? null
              : null,
            pinkCowChanged: liveEvaluation.pinkCowChanged,
            soloAnswerPlayerIds: liveEvaluation.soloAnswerPlayerIds
          }
        : null,
      lastRoundResult: hm.lastRoundResult,
      winnerPlayerId: hm.winnerPlayerId,
      winnerName,
      history: hm.history
    };
  }

  if (room.gameType === "blank_slate" && room.blankSlate) {
    const bs = room.blankSlate;
    const playerById = new Map(bs.players.map((p) => [p.id, p]));
    const winnerName = bs.winnerPlayerId
      ? playerById.get(bs.winnerPlayerId)?.name ?? null
      : null;

    const liveEvaluation =
      bs.phase === "REVIEW_ANSWERS"
        ? evaluateBlankSlateRound({
            groups: bs.answerGroups,
            players: bs.players,
            winTargetPoints: bs.winTargetPoints
          })
        : null;

    const sortedPlayers = [...bs.players].sort((a, b) => {
      if (b.score !== a.score) return b.score - a.score;
      if (b.exactPairsCount !== a.exactPairsCount) return b.exactPairsCount - a.exactPairsCount;
      return a.circleIndex - b.circleIndex;
    });

    base.blankSlate = {
      phase: bs.phase,
      promptRevision: bs.promptRevision ?? 1,
      roundNumber: bs.roundNumber,
      winTargetPoints: bs.winTargetPoints,
      cueId: bs.currentCard?.id ?? "",
      cueCategory: bs.currentCard?.category ?? "Blank Slate",
      cue: bs.currentCard?.cue ?? "",
      players: sortedPlayers,
      submissionStatuses: bs.players.map((p) => ({
        playerId: p.id,
        name: p.name,
        submitted: Boolean(bs.submittedAnswersByPlayerId[p.id]),
        skipped: Boolean((bs.skippedPlayerIds ?? []).includes(p.id))
      })),
      hasSubmitted: Boolean(viewerPlayerId && bs.submittedAnswersByPlayerId[viewerPlayerId]),
      mySubmittedAnswer: viewerPlayerId
        ? bs.submittedAnswersByPlayerId[viewerPlayerId] ?? null
        : null,
      answerGroups:
        bs.phase === "REVIEW_ANSWERS" ||
        bs.phase === "ROUND_RESULTS" ||
        bs.phase === "GAME_OVER"
          ? bs.answerGroups.map((g) => ({
              ...g,
              pointsEach: pointsForBlankSlateGroupSize(g.members.length)
            }))
          : [],
      liveEvaluation: liveEvaluation
        ? {
            pairGroupIds: liveEvaluation.pairGroupIds,
            crowdGroupIds: liveEvaluation.crowdGroupIds,
            playerPointsAwarded: liveEvaluation.playerPointsAwarded,
            winnerPlayerId: liveEvaluation.winnerPlayerId,
            winnerName: liveEvaluation.winnerPlayerId
              ? playerById.get(liveEvaluation.winnerPlayerId)?.name ?? null
              : null,
            nextWinTargetPoints: liveEvaluation.nextWinTargetPoints,
            tiebreakerTriggered: liveEvaluation.tiebreakerTriggered
          }
        : null,
      lastRoundResult: bs.lastRoundResult,
      winnerPlayerId: bs.winnerPlayerId,
      winnerName,
      history: bs.history
    };
  }

  if (room.gameType === "imposter" && room.imposter) {
    const imp = room.imposter;
    const isViewerImposter = Boolean(viewerPlayerId && imp.imposterIds.includes(viewerPlayerId));
    const prompt = imp.currentPrompt || {};
    const startingSeat = room.seats.find((s) => s.playerId === imp.startingPlayerId) ?? room.seats[0];
    const readySet = new Set(imp.readyPlayerIds);
    const isResults = imp.phase === "RESULTS";
    const showRolesNow = isResults;

    const myQuestion =
      imp.mode === "QUESTIONS"
        ? isViewerImposter
          ? prompt.imposterQuestion ?? ""
          : prompt.mainQuestion ?? ""
        : null;

    const myWord =
      imp.mode === "WORDS"
        ? isViewerImposter
          ? null
          : prompt.word ?? ""
        : null;

    const showMainQuestionNow =
      imp.mode === "QUESTIONS" &&
      (isResults || imp.phase === "VOTING" || (imp.phase === "DISCUSSION" && imp.mainQuestionRevealed));

    const myVote = viewerPlayerId ? imp.votesByPlayerId[viewerPlayerId] ?? null : null;

    base.imposter = {
      mode: imp.mode,
      phase: imp.phase,
      promptRevision: imp.promptRevision ?? 1,
      roundNumber: imp.roundNumber,
      discussionSeconds: imp.discussionSeconds,
      discussionEndsAtMs: imp.discussionEndsAtMs,
      promptId: viewerSeat?.isHost ? prompt.id ?? null : null,
      category: prompt.category ?? "Mixed",
      isMeImposter:
        isResults || imp.mode === "WORDS"
          ? isViewerImposter
          : null,
      myWord,
      myQuestion,
      secretWord: isResults && imp.mode === "WORDS" ? prompt.word ?? null : null,
      mainQuestion: showMainQuestionNow ? prompt.mainQuestion ?? null : null,
      imposterQuestion: isResults && imp.mode === "QUESTIONS" ? prompt.imposterQuestion ?? null : null,
      mainQuestionRevealed: Boolean(imp.mainQuestionRevealed),
      startingPlayerId: imp.startingPlayerId,
      startingPlayerName: startingSeat?.playerName ?? "",
      isMeReady: Boolean(viewerPlayerId && readySet.has(viewerPlayerId)),
      mySubmittedAnswer:
        viewerPlayerId && imp.submittedAnswersByPlayerId[viewerPlayerId]
          ? imp.submittedAnswersByPlayerId[viewerPlayerId]
          : null,
      myVoteNoImposters: Boolean(myVote?.noImposters),
      myVoteSuspectIds: Array.isArray(myVote?.suspectIds) ? myVote.suspectIds : [],
      hasVoted: Boolean(myVote),
      playerStatuses: room.seats.map((s) => ({
        playerId: s.playerId,
        playerName: s.playerName,
        seatIndex: s.seatIndex,
        ready: readySet.has(s.playerId),
        skipped: Boolean((imp.skippedPlayerIds ?? []).includes(s.playerId)),
        answerSubmitted: Boolean(imp.submittedAnswersByPlayerId[s.playerId]),
        submittedAnswer:
          (imp.phase === "DISCUSSION" && imp.mainQuestionRevealed) || imp.phase === "VOTING" || isResults
            ? imp.submittedAnswersByPlayerId[s.playerId] ?? null
            : null,
        hasVoted: Boolean(imp.votesByPlayerId[s.playerId]),
        isImposter: showRolesNow ? imp.imposterIds.includes(s.playerId) : null,
        wasAccused: isResults ? Boolean(imp.lastResult?.accusedIds?.includes(s.playerId)) : false,
        voteCount: isResults ? imp.lastResult?.voteCounts?.[s.playerId] ?? 0 : 0,
        voters: isResults ? imp.lastResult?.votersBySuspectId?.[s.playerId] ?? [] : []
      })),
      results: isResults ? imp.lastResult : null
    };
  }

  return base;
}
