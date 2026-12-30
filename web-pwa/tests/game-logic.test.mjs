import assert from "node:assert/strict";
import test from "node:test";
import { BUILT_IN_PACKS } from "../src/catalog.js";
import {
  BLANK_SLATE_DEFAULT_WIN_TARGET,
  GameMode,
  HERD_DEFAULT_WIN_TARGET,
  JustOneDeckLengthMode,
  JustOneOutcome,
  MafiaRole,
  MafiaWinner,
  PackTargetGame,
  WerewolfRole,
  WerewolfWinningSide,
  applyDrunkSwap,
  applyJustOneScoreStep,
  applyRobberSwap,
  applyTroublemakerSwap,
  areBlankSlateAnswersSimilar,
  areHerdAnswersSimilar,
  areJustOneWordsSimilar,
  autoFlagDuplicateClues,
  buildInitialBlankSlateGroups,
  buildInitialHerdAnswerGroups,
  buildShuffledAgeDeck,
  buildShuffledEmpireList,
  cluesMatchMysteryWord,
  computeJustOneTierTitle,
  dealMafiaPlayers,
  dealWerewolfGame,
  doesJustOneClueContainMysteryWord,
  evaluateBlankSlateRound,
  evaluateHerdRound,
  evaluateMafiaWinner,
  evaluateWerewolfGameResult,
  getBlankSlateAnswerValidationError,
  getCanonicalWerewolfNightQueue,
  getJustOneClueValidationError,
  getOrderedActYourAgeGuessers,
  getSpeakingOrder,
  getTurnPositionFor,
  getWerewolfDeckTotal,
  isActYourAgeQuestionValid,
  isBlankSlateCueValid,
  isHerdMentalityQuestionValid,
  isHyphenatedJustOneClue,
  isJustOneClueCanceled,
  isPackForActYourAge,
  isPackForBlankSlate,
  isPackForHerdMentality,
  isPackForImposter,
  isPackForJustOne,
  isSimpleNumberQuestion,
  isSingleWordClueValid,
  mergeBlankSlateGroups,
  mergeHerdGroups,
  orderByOldestDateBlocksShuffled,
  orderEmpireEntriesForBoard,
  parseRemoteCatalogTimestampMs,
  pickOldestDateBlockCandidate,
  playCardAndDrawReplacement,
  recommendedWerewolfCounts,
  resolveCanonicalNightSwaps,
  resolveJustOneDeckSize,
  resolveMafiaNight,
  scoreActYourAgeTurn,
  splitBlankSlateMemberFromGroup,
  splitHerdMemberFromGroup,
  validateEmpireFakeNames,
  validateMafiaRoleConfig,
  validateWerewolfSetup,
  GROUPING_MODES,
  GROUPING_REMAINDER_MODES,
  SCORECARD_END_REASONS,
  SCORECARD_SORT_MODES,
  SCORECARD_WIN_MODES,
  computeGroupSizePreview,
  advanceScorecardToNextRound,
  evaluateScorecard,
  formatGroupsForSharing,
  generateShuffledGroups,
  hasUnevenGroupDivision,
  parsePlayerNamesList,
  parsePositiveIntInput,
  parseSignedScoreInput
} from "../src/logic.js";
import {
  DEFAULT_GITHUB_RAW_URL,
  formatCatalogSourceDisplay,
  mergeRemoteCatalogIntoOverlays,
  resolveGitHubCatalogUrl
} from "../src/sync.js";
import { encodeQrMatrix, renderQrSvg } from "../src/qr.js";
import {
  DEFAULT_ROOM_RELAY_URL,
  buildGuestJoinUrl,
  normalizeRelayHttpUrl,
  relayHttpToWsUrl
} from "../src/room-client.js";
import {
  GAME_STING_KINDS,
  MOO_VOICE_VARIANTS,
  determineRoomChimeType,
  encodeMonoPcmToWavBytes,
  isWebHapticsSupported,
  selectNextMooVariant,
  synthesizeGameStingSamples,
  synthesizeOrganicMooSamples,
  triggerRoomHaptic
} from "../src/room-chime.js";
import { loadPersistedData } from "../src/storage.js";
import {
  DEFAULT_SPEECH_PITCH,
  DEFAULT_SPEECH_RATE,
  ONUW_CUE_DAWN_WAKE,
  ONUW_CUE_MORNING_INTRO,
  ONUW_CUE_NIGHT_INTRO,
  ONUW_CUE_VOTE_START,
  buildWerewolfPrewarmPhrases,
  computeVoiceCacheKey,
  decodeGeminiAudioPayload,
  extractGeminiErrorMessage,
  getWerewolfVoiceStatusLabel,
  isRoboticNoveltyVoice,
  listNaturalSpeechVoices,
  selectBestSpeechVoice
} from "../src/werewolf-voice.js";

test("built-in catalog has 22 packs with disjoint Imposter/Just One words, 160 AYA cards, 150+ Herd prompts, and 160 Blank Slate cues", () => {
  assert.equal(BUILT_IN_PACKS.length, 22);
  const imposterWords = BUILT_IN_PACKS.filter((p) => isPackForImposter(p) && p.mode === GameMode.WORDS);
  const imposterQuestions = BUILT_IN_PACKS.filter((p) => isPackForImposter(p) && p.mode === GameMode.QUESTIONS);
  const justOneWords = BUILT_IN_PACKS.filter((p) => isPackForJustOne(p));
  const actYourAgeDecks = BUILT_IN_PACKS.filter((p) => isPackForActYourAge(p));
  const herdDecks = BUILT_IN_PACKS.filter((p) => isPackForHerdMentality(p));
  const blankSlateDecks = BUILT_IN_PACKS.filter((p) => isPackForBlankSlate(p));

  assert.equal(imposterWords.length, 7);
  assert.equal(imposterQuestions.length, 6);
  assert.equal(justOneWords.length, 6);
  assert.equal(actYourAgeDecks.length, 1);
  assert.equal(actYourAgeDecks[0].wordItems.length, 160);
  assert.equal(herdDecks.length, 1);
  assert.ok(herdDecks[0].wordItems.length >= 150);
  assert.equal(blankSlateDecks.length, 1);
  assert.equal(blankSlateDecks[0].wordItems.length, 160);
  const moviesPack = imposterWords.find((p) => p.id === "builtin_words_movies");
  assert.ok(moviesPack);
  assert.equal(moviesPack.wordItems.length, 18);

  const impSet = new Set(imposterWords.flatMap((p) => p.wordItems.map((w) => w.word.trim().toLowerCase())));
  for (const pack of justOneWords) {
    for (const item of pack.wordItems) {
      assert.ok(isSingleWordClueValid(item.word), `Expected single word: ${item.word}`);
      assert.ok(!impSet.has(item.word.trim().toLowerCase()), `Overlap found: ${item.word}`);
    }
  }

  for (const pack of imposterQuestions) {
    for (const q of pack.questionItems) {
      assert.ok(!isSimpleNumberQuestion(q.mainQuestion), q.mainQuestion);
      assert.ok(!isSimpleNumberQuestion(q.imposterQuestion), q.imposterQuestion);
    }
  }

  for (const item of actYourAgeDecks[0].wordItems) {
    assert.ok(isActYourAgeQuestionValid(item.word), `Invalid AYA question: ${item.word}`);
  }

  const seenHerd = new Set();
  for (const item of herdDecks[0].wordItems) {
    assert.ok(isHerdMentalityQuestionValid(item.word), `Invalid Herd prompt: ${item.word}`);
    const key = item.word.trim().toLowerCase();
    assert.ok(!seenHerd.has(key), `Duplicate Herd prompt: ${item.word}`);
    seenHerd.add(key);
  }

  const seenBs = new Set();
  for (const item of blankSlateDecks[0].wordItems) {
    assert.ok(isBlankSlateCueValid(item.word), `Invalid Blank Slate cue: ${item.word}`);
    const key = item.word.trim().toLowerCase();
    assert.ok(!seenBs.has(key), `Duplicate Blank Slate cue: ${item.word}`);
    seenBs.add(key);
  }

  const sharedPack = { mode: GameMode.WORDS, targetGame: PackTargetGame.SHARED };
  assert.ok(isPackForImposter(sharedPack));
  assert.ok(isPackForJustOne(sharedPack));
  assert.ok(!isPackForActYourAge(sharedPack));
  assert.ok(!isPackForHerdMentality(sharedPack));
  assert.ok(!isPackForBlankSlate(sharedPack));
});

test("imposter speaking order preserves exact seating from starter", () => {
  const players = ["Alice", "Bob", "Charlie", "Diana", "Eli"].map((name, i) => ({ name, circleIndex: i }));
  assert.deepEqual(
    getSpeakingOrder(players, 3).map((p) => p.name),
    ["Diana", "Eli", "Alice", "Bob", "Charlie"]
  );
  assert.deepEqual(
    players.map((p) => getTurnPositionFor(players, 3, p.circleIndex)),
    [3, 4, 5, 1, 2]
  );
});

test("just one deck uses 1 turn each for large groups (min 13) and counts without penalty", () => {
  assert.equal(resolveJustOneDeckSize(7, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS), 13);
  assert.equal(resolveJustOneDeckSize(8, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS), 13);
  assert.equal(resolveJustOneDeckSize(10, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS), 13);
  assert.equal(resolveJustOneDeckSize(14, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS), 14);
  assert.equal(resolveJustOneDeckSize(9, JustOneDeckLengthMode.CLASSIC_13), 13);
  assert.equal(resolveJustOneDeckSize(9, JustOneDeckLengthMode.ONE_TURN_EACH), 9);
  assert.equal(resolveJustOneDeckSize(5, JustOneDeckLengthMode.TWO_TURNS_EACH), 10);

  const wrongStep = applyJustOneScoreStep(5, 8, JustOneOutcome.WRONG);
  assert.equal(wrongStep.nextWonCount, 5);
  assert.equal(wrongStep.nextDeckRemaining, 7);
  assert.equal(wrongStep.deckCardsConsumed, 1);

  assert.equal(computeJustOneTierTitle(13, 13), "Perfect score! Can you do it again?");
  assert.equal(computeJustOneTierTitle(12, 13), "Incredible! Your friends must be impressed?");
  assert.equal(computeJustOneTierTitle(11, 13), "Awesome! That's a score worth celebrating!");
  assert.equal(computeJustOneTierTitle(10, 13), "Wow, not bad at all!");
  assert.equal(computeJustOneTierTitle(9, 13), "Wow, not bad at all!");
  assert.equal(computeJustOneTierTitle(8, 13), "You're in the average. Can you do better?");
  assert.equal(computeJustOneTierTitle(7, 13), "You're in the average. Can you do better?");
  assert.equal(computeJustOneTierTitle(6, 13), "That's a good start. Try again!");
  assert.equal(computeJustOneTierTitle(4, 13), "That's a good start. Try again!");
  assert.equal(computeJustOneTierTitle(3, 13), "Try again, and again, and again.");
  assert.equal(computeJustOneTierTitle(0, 13), "Try again, and again, and again.");
  assert.equal(computeJustOneTierTitle(16, 16), "Perfect score! Can you do it again?");
});

test("just one duplicate detection catches slight misspellings without false positives", () => {
  assert.ok(areJustOneWordsSimilar("Pizza", "Piza"));
  assert.ok(areJustOneWordsSimilar("Dolphin", "Dolfin"));
  assert.ok(areJustOneWordsSimilar("Restaurant", "Restaraunt"));
  assert.ok(areJustOneWordsSimilar("Weird", "Wierd"));
  assert.ok(cluesMatchMysteryWord("Flamenngo", "Flamingo"));

  assert.ok(!areJustOneWordsSimilar("Cat", "Car"));
  assert.ok(!areJustOneWordsSimilar("Mountain", "Fountain"));

  const clues = [
    { id: "c1", rawText: "Balloons" },
    { id: "c2", rawText: "Baloon" },
    { id: "c3", rawText: "Flamengo" },
    { id: "c4", rawText: "Beach" }
  ];
  const flagged = autoFlagDuplicateClues(clues, "Flamingo");
  assert.ok(isJustOneClueCanceled(flagged[0]));
  assert.ok(isJustOneClueCanceled(flagged[1]));
  assert.ok(isJustOneClueCanceled(flagged[2]));
  assert.ok(!isJustOneClueCanceled(flagged[3]));
});

test("just one rejects spaces, acronyms, and hyphenated clues with rule reminder prompts", () => {
  assert.equal(isSingleWordClueValid("Telescope"), true);
  assert.equal(getJustOneClueValidationError("Ocean"), null);

  for (const multiWord of ["ice cream", "two words"]) {
    assert.equal(isSingleWordClueValid(multiWord), false);
    assert.match(getJustOneClueValidationError(multiWord), /Not allowed:.*1-word.*no spaces/i);
  }

  for (const acronym of ["NASA", "USA", "LOL", "TV", "U.S.A."]) {
    assert.equal(isSingleWordClueValid(acronym), false);
    assert.match(getJustOneClueValidationError(acronym), /Not allowed:.*Acronyms/i);
  }

  for (const hyphenated of ["fast-food", "X-Ray", "jack-in-the-box", "-word"]) {
    assert.equal(isSingleWordClueValid(hyphenated), false);
    assert.equal(isHyphenatedJustOneClue(hyphenated), true);
    assert.match(getJustOneClueValidationError(hyphenated), /Not allowed:.*Hyphenated/i);
  }

  const flagged = autoFlagDuplicateClues(
    [
      { id: "h1", rawText: "fast-food" },
      { id: "a1", rawText: "NASA" },
      { id: "ok", rawText: "Kitchen" }
    ],
    "Burger"
  );
  assert.equal(isJustOneClueCanceled(flagged[0]), true);
  assert.equal(isJustOneClueCanceled(flagged[1]), true);
  assert.equal(isJustOneClueCanceled(flagged[2]), false);
});

test("empire validation and shuffle combine real names + 3 fake names cleanly", () => {
  const realNames = ["Einstein", "Taylor Swift", "Spider-Man", "Beyonce"];
  assert.ok(validateEmpireFakeNames(realNames, ["Cleopatra", "Mozart", ""]) !== null);
  assert.ok(validateEmpireFakeNames(realNames, ["Cleopatra", "cleopatra", "Mozart"]) !== null);
  assert.ok(validateEmpireFakeNames(realNames, ["Cleopatra", "einstein", "Mozart"]) !== null);
  assert.equal(validateEmpireFakeNames(realNames, ["Cleopatra", "Mozart", "Sherlock Holmes"]), null);

  const entries = buildShuffledEmpireList(realNames, ["Cleopatra", "Mozart", "Sherlock Holmes"]);
  assert.equal(entries.length, 7);
  assert.equal(entries.filter((e) => !e.isFake).length, 4);
  assert.equal(entries.filter((e) => e.isFake).length, 3);
  assert.ok(entries.every((e) => !e.isMarkedOff));

  // Checking off indices 1 and 3 moves them to bottom in original order while keeping remaining in original order at top
  const marked = entries.map((e, idx) => (idx === 1 || idx === 3 ? { ...e, isMarkedOff: true } : e));
  const orderedAll = orderEmpireEntriesForBoard(marked, "ALL");
  assert.deepEqual(
    orderedAll.map((x) => x.readOrder),
    [1, 3, 5, 6, 7, 2, 4]
  );
  assert.deepEqual(
    orderEmpireEntriesForBoard(marked, "REMAINING").map((x) => x.readOrder),
    [1, 3, 5, 6, 7]
  );
  // Unmarking index 1 restores it between 1 and 3 in its original position
  const restored = marked.map((e, idx) => (idx === 1 ? { ...e, isMarkedOff: false } : e));
  assert.deepEqual(
    orderEmpireEntriesForBoard(restored, "ALL").map((x) => x.readOrder),
    [1, 2, 3, 5, 6, 7, 4]
  );
});

test("mafia roles, night resolution, godfather read, jester solo win, and win conditions work", () => {
  const names = ["Alice", "Bob", "Cara", "Dan", "Eli", "Fay"];
  const config = {
    mafiaCount: 2,
    includeDoctor: true,
    includeDetective: true,
    includeGodfather: true,
    includeJester: true,
    includeMayor: true
  };
  assert.equal(validateMafiaRoleConfig(names.length, config), null);
  const dealt = dealMafiaPlayers(names, config);
  assert.equal(dealt.length, 6);
  const gf = dealt.find((p) => p.role.id === MafiaRole.GODFATHER.id);
  assert.ok(gf);
  assert.equal(gf.role.detectiveResultIsMafia, false);

  const villager = dealt.find((p) => p.role.faction === "TOWN");
  const savedNight = resolveMafiaNight(dealt, villager.id, villager.id, 1);
  assert.equal(savedNight.wasSaved, true);
  assert.equal(savedNight.eliminatedPlayer, null);

  const lethalNight = resolveMafiaNight(dealt, villager.id, gf.id, 1);
  assert.equal(lethalNight.wasSaved, false);
  assert.equal(lethalNight.eliminatedPlayer.id, villager.id);

  const jester = dealt.find((p) => p.role.id === MafiaRole.JESTER.id);
  const jesterWin = evaluateMafiaWinner(dealt, jester);
  assert.equal(jesterWin.winner.id, MafiaWinner.JESTER.id);

  const noMafiaPlayers = dealt.map((p) =>
    p.role.faction === "MAFIA" ? { ...p, isAlive: false } : p
  );
  assert.equal(evaluateMafiaWinner(noMafiaPlayers, null).winner.id, MafiaWinner.TOWN.id);
});

test("act your age deck, discard recycling, tie scoring, and exact actor bonus work", () => {
  const ages = buildShuffledAgeDeck();
  assert.equal(ages.length, 100);
  assert.equal(new Set(ages).size, 100);

  assert.ok(!isActYourAgeQuestionValid("How old are you right now?"));
  assert.ok(isActYourAgeQuestionValid("What does your ideal Saturday morning look like?"));

  const hand = [
    { id: "c1", question: "Q1" },
    { id: "c2", question: "Q2" },
    { id: "c3", question: "Q3" },
    { id: "c4", question: "Q4" },
    { id: "c5", question: "Q5" }
  ];
  const recycled = playCardAndDrawReplacement(hand, "c1", [], [{ id: "d1", question: "D1" }]);
  assert.equal(recycled.updatedHand.length, 5);
  assert.equal(recycled.drawnReplacementCard.id, "d1");

  const actor = { id: "a", name: "Alice", circleIndex: 0 };
  const guessers = [
    { id: "b", name: "Bob", circleIndex: 1 },
    { id: "c", name: "Cara", circleIndex: 2 },
    { id: "d", name: "Dan", circleIndex: 3 }
  ];

  // Tie scenario
  const tieResult = scoreActYourAgeTurn({
    turnNumber: 1,
    rotationNumber: 1,
    actor,
    secretAge: 40,
    guessers,
    guesses: { b: 37, c: 43, d: 20 },
    askedQuestions: []
  });
  assert.deepEqual([...tieResult.closestPlayerIds].sort(), ["b", "c"]);
  assert.equal(tieResult.exactMatchAwardedToActor, false);

  // Exact scenario awards guesser +2 and actor +1
  const exactResult = scoreActYourAgeTurn({
    turnNumber: 2,
    rotationNumber: 1,
    actor,
    secretAge: 65,
    guessers,
    guesses: { b: 65, c: 60, d: 70 },
    askedQuestions: []
  });
  assert.deepEqual([...exactResult.closestPlayerIds], ["b"]);
  assert.equal(exactResult.exactMatchAwardedToActor, true);
  assert.equal(exactResult.exactMatchCount, 1);
  assert.equal(exactResult.actorPointsDelta, 1);
  assert.equal(exactResult.actorMissedPenalty, false);
  assert.equal(exactResult.guessOutcomes.find((o) => o.playerId === "b").pointsAwarded, 2);

  // Two exact hits award both guessers +2 and actor +2
  const multiExact = scoreActYourAgeTurn({
    turnNumber: 3,
    rotationNumber: 1,
    actor,
    secretAge: 65,
    guessers,
    guesses: { b: 65, c: 65, d: 70 },
    askedQuestions: []
  });
  assert.equal(multiExact.exactMatchCount, 2);
  assert.equal(multiExact.actorPointsDelta, 2);
  assert.equal(multiExact.guessOutcomes.find((o) => o.playerId === "b").pointsAwarded, 2);
  assert.equal(multiExact.guessOutcomes.find((o) => o.playerId === "c").pointsAwarded, 2);

  // Nobody within 10 years penalizes actor -1 while closest guesser gets +1
  const farMiss = scoreActYourAgeTurn({
    turnNumber: 4,
    rotationNumber: 1,
    actor,
    secretAge: 65,
    guessers,
    guesses: { b: 50, c: 30, d: 90 },
    askedQuestions: []
  });
  assert.equal(farMiss.minDistance, 15);
  assert.equal(farMiss.actorMissedPenalty, true);
  assert.equal(farMiss.actorPointsDelta, -1);
  assert.equal(farMiss.guessOutcomes.find((o) => o.playerId === "b").pointsAwarded, 1);

  // Circle reading order always starts with the player to the Actor's left and wraps clockwise
  const circle = [actor, ...guessers];
  assert.deepEqual(
    getOrderedActYourAgeGuessers(circle, 2).map((p) => p.name),
    ["Dan", "Alice", "Bob"]
  );
});

test("github catalog sync resolves sources and merges non-duplicate words and age prompts", () => {
  assert.equal(resolveGitHubCatalogUrl(""), DEFAULT_GITHUB_RAW_URL);
  assert.equal(
    resolveGitHubCatalogUrl("natevanwho/Party-Games"),
    "https://raw.githubusercontent.com/natevanwho/Party-Games/main/catalog.json"
  );
  assert.equal(formatCatalogSourceDisplay(""), "natevanwho/Party-Games");

  const remoteCatalog = {
    catalogVersion: "2026-12-04",
    packs: [
      {
        id: "builtin_justone_inventions",
        category: "Objects & Gadgets",
        words: [
          { id: "gh_jo_1", word: "Gyroscope" },
          { id: "gh_jo_dup", word: "Popcorn" }, // overlapping Imposter word rejected!
          { id: "gh_jo_two", word: "Two Words" } // multi-word Just One rejected!
        ]
      },
      {
        id: "builtin_act_your_age_mixed",
        category: "Mixed Questions",
        prompts: [
          { id: "gh_aya_1", question: "What kind of dessert would you never turn down at a party?" },
          { id: "gh_aya_bad", question: "What year were you born?" } // direct giveaway rejected!
        ]
      }
    ]
  };

  const merged = mergeRemoteCatalogIntoOverlays(BUILT_IN_PACKS, {}, remoteCatalog);
  assert.equal(merged.addedCount, 2);
  assert.equal(merged.updatedPacksCount, 2);
  assert.equal(merged.nextOverlays.builtin_justone_inventions.wordItems.length, 1);
  assert.equal(merged.nextOverlays.builtin_act_your_age_mixed.wordItems.length, 1);
});

test("date-block selection draws oldest unplayed day first and repeats oldest-played first", () => {
  const day1 = Date.UTC(2026, 10, 1);
  const day2 = Date.UTC(2026, 10, 8);
  assert.equal(parseRemoteCatalogTimestampMs(`gh_w_movies_${day2}_0`), day2);
  assert.equal(parseRemoteCatalogTimestampMs("wp1", 0), 0);

  const candidates = [
    { value: "newest", promptKey: "W:new", addedAtMs: day2 },
    { value: "builtin", promptKey: "W:built", addedAtMs: 0 },
    { value: "older", promptKey: "W:old", addedAtMs: day1 }
  ];

  // Unplayed prefers built-in (dateBlock 0) before older (day1) and newest (day2)
  const firstPick = pickOldestDateBlockCandidate({
    candidates,
    playedKeys: [],
    randomFn: () => 0
  });
  assert.equal(firstPick.value, "builtin");

  // Once builtin is played, older (day1) comes strictly before newest (day2)
  const secondPick = pickOldestDateBlockCandidate({
    candidates,
    playedKeys: ["W:built"],
    randomFn: () => 0
  });
  assert.equal(secondPick.value, "older");

  // Full ordering places unplayed oldest->newest, then played oldest-played->newest-played
  const ordered = orderByOldestDateBlocksShuffled({
    candidates,
    playedKeys: ["W:new", "W:built"],
    randomFn: () => 0
  });
  assert.deepEqual(ordered, ["older", "newest", "builtin"]);
});

test("sync purges only played rotated overlay items absent from remote catalog and cleans played history", () => {
  const day1 = Date.UTC(2026, 10, 1);
  const existingOverlays = {
    builtin_words_movies: {
      wordItems: [
        { id: `gh_w_mov_${day1}_0`, category: "Movies & Stars", word: "Titanic", addedAtMs: day1 },
        { id: `gh_w_mov_${day1}_1`, category: "Movies & Stars", word: "Shrek", addedAtMs: day1 },
        { id: `gh_w_mov_${day1}_2`, category: "Movies & Stars", word: "Inception", addedAtMs: day1 }
      ],
      questionItems: []
    }
  };
  const remoteCatalog = {
    catalogVersion: "2026-12-08",
    packs: [
      {
        id: "builtin_words_movies",
        category: "Movies & Stars",
        words: [
          { id: `gh_w_mov_${day1}_1`, word: "Shrek" }, // rotated out? No, still active
          { id: "gh_w_mov_new_0", word: "Barbie" } // newly added
        ]
      }
    ]
  };
  // Titanic is played + absent -> PURGE; Shrek is played + present -> KEEP; Inception is unplayed + absent -> KEEP
  const merged = mergeRemoteCatalogIntoOverlays(
    BUILT_IN_PACKS,
    existingOverlays,
    remoteCatalog,
    [`W:gh_w_mov_${day1}_0`, `W:gh_w_mov_${day1}_1`]
  );
  assert.equal(merged.purgedCount, 1);
  assert.deepEqual(merged.purgedPlayedKeys, [`W:gh_w_mov_${day1}_0`]);
  assert.deepEqual(
    merged.nextOverlays.builtin_words_movies.wordItems.map((w) => w.word),
    ["Shrek", "Inception", "Barbie"]
  );
});

test("werewolf N+3 presets, canonical night queue, swaps, hunter chain, and tanner wins work", () => {
  for (let n = 3; n <= 10; n++) {
    const deck = recommendedWerewolfCounts(n);
    assert.equal(getWerewolfDeckTotal(deck), n + 3);
    assert.equal(validateWerewolfSetup(n, deck), null);
  }
  assert.ok(validateWerewolfSetup(2, recommendedWerewolfCounts(3)) !== null);
  assert.ok(validateWerewolfSetup(3, recommendedWerewolfCounts(4)) !== null);

  const customDeck = {
    [WerewolfRole.DRUNK.id]: 1,
    [WerewolfRole.SEER.id]: 1,
    [WerewolfRole.WEREWOLF.id]: 2,
    [WerewolfRole.VILLAGER.id]: 2,
    [WerewolfRole.TANNER.id]: 1
  };
  assert.deepEqual(
    getCanonicalWerewolfNightQueue(customDeck).map((r) => r.id),
    [WerewolfRole.WEREWOLF.id, WerewolfRole.SEER.id, WerewolfRole.DRUNK.id]
  );

  const deal = dealWerewolfGame(["Alice", "Bob", "Cara", "Dan"], customDeck);
  assert.equal(deal.players.length, 4);
  assert.equal(deal.centerCards.length, 3);

  const alice = { id: "a", name: "Alice", circleIndex: 0, initialRole: WerewolfRole.ROBBER, currentRole: WerewolfRole.ROBBER };
  const bob = { id: "b", name: "Bob", circleIndex: 1, initialRole: WerewolfRole.WEREWOLF, currentRole: WerewolfRole.WEREWOLF };
  const cara = { id: "c", name: "Cara", circleIndex: 2, initialRole: WerewolfRole.TROUBLEMAKER, currentRole: WerewolfRole.TROUBLEMAKER };
  const dan = { id: "d", name: "Dan", circleIndex: 3, initialRole: WerewolfRole.DRUNK, currentRole: WerewolfRole.DRUNK };
  const eli = { id: "e", name: "Eli", circleIndex: 4, initialRole: WerewolfRole.INSOMNIAC, currentRole: WerewolfRole.INSOMNIAC };
  const center = [WerewolfRole.SEER, WerewolfRole.VILLAGER, WerewolfRole.TANNER];

  const afterRobber = applyRobberSwap([alice, bob, cara, dan, eli], "a", "b");
  assert.equal(afterRobber.robberNewRole.id, WerewolfRole.WEREWOLF.id);
  const afterTm = applyTroublemakerSwap(afterRobber.players, "b", "e");
  const afterDrunk = applyDrunkSwap(afterTm, center, "d", 2);

  assert.equal(afterDrunk.players.find((p) => p.id === "a").currentRole.id, WerewolfRole.WEREWOLF.id);
  assert.equal(afterDrunk.players.find((p) => p.id === "b").currentRole.id, WerewolfRole.INSOMNIAC.id);
  assert.equal(afterDrunk.players.find((p) => p.id === "d").currentRole.id, WerewolfRole.TANNER.id);
  assert.equal(afterDrunk.players.find((p) => p.id === "e").currentRole.id, WerewolfRole.ROBBER.id);
  assert.equal(afterDrunk.centerCards[2].id, WerewolfRole.DRUNK.id);

  // Hunter triggers elimination on their vote target
  const hunter = { id: "h", name: "Hunter", initialRole: WerewolfRole.HUNTER, currentRole: WerewolfRole.HUNTER };
  const wolf = { id: "w", name: "Wolf", initialRole: WerewolfRole.WEREWOLF, currentRole: WerewolfRole.WEREWOLF };
  const vill = { id: "v", name: "Vill", initialRole: WerewolfRole.VILLAGER, currentRole: WerewolfRole.VILLAGER };
  const hunterRes = evaluateWerewolfGameResult([hunter, wolf, vill], { w: "h", v: "h", h: "w" });
  assert.deepEqual([...hunterRes.eliminatedPlayerIds].sort(), ["h", "w"]);
  assert.equal(hunterRes.winningSide, WerewolfWinningSide.VILLAGE);

  // Tanner & Werewolf tie both die -> Tanner & Village Both Win!
  const tanner = { id: "t", name: "Tanner", initialRole: WerewolfRole.TANNER, currentRole: WerewolfRole.TANNER };
  const p4 = { id: "x", name: "Dan", initialRole: WerewolfRole.VILLAGER, currentRole: WerewolfRole.VILLAGER };
  const sharedRes = evaluateWerewolfGameResult([tanner, wolf, vill, p4], { w: "t", v: "t", x: "w", t: "w" });
  assert.equal(sharedRes.winningSide, WerewolfWinningSide.TANNER_AND_VILLAGE);
});

test("werewolf resolveCanonicalNightSwaps runs Robber -> Troublemaker -> Drunk regardless of seating", () => {
  const drunk = { id: "p1", name: "Dan", circleIndex: 0, initialRole: WerewolfRole.DRUNK, currentRole: WerewolfRole.DRUNK };
  const tm = { id: "p2", name: "Cara", circleIndex: 1, initialRole: WerewolfRole.TROUBLEMAKER, currentRole: WerewolfRole.TROUBLEMAKER };
  const robber = { id: "p3", name: "Alice", circleIndex: 2, initialRole: WerewolfRole.ROBBER, currentRole: WerewolfRole.ROBBER };
  const wolf = { id: "p4", name: "Bob", circleIndex: 3, initialRole: WerewolfRole.WEREWOLF, currentRole: WerewolfRole.WEREWOLF };
  const insomniac = { id: "p5", name: "Eli", circleIndex: 4, initialRole: WerewolfRole.INSOMNIAC, currentRole: WerewolfRole.INSOMNIAC };
  const center = [WerewolfRole.SEER, WerewolfRole.VILLAGER, WerewolfRole.TANNER];

  const resolved = resolveCanonicalNightSwaps({
    players: [drunk, tm, robber, wolf, insomniac],
    centerCards: center,
    robberTargetPlayerId: wolf.id,
    troublemakerSelectedIds: [robber.id, insomniac.id],
    drunkCenterIndex: 0
  });

  assert.equal(resolved.players.find((p) => p.id === "p1").currentRole.id, WerewolfRole.SEER.id);
  assert.equal(resolved.players.find((p) => p.id === "p2").currentRole.id, WerewolfRole.TROUBLEMAKER.id);
  assert.equal(resolved.players.find((p) => p.id === "p3").currentRole.id, WerewolfRole.INSOMNIAC.id);
  assert.equal(resolved.players.find((p) => p.id === "p4").currentRole.id, WerewolfRole.ROBBER.id);
  assert.equal(resolved.players.find((p) => p.id === "p5").currentRole.id, WerewolfRole.WEREWOLF.id);
  assert.deepEqual(
    resolved.centerCards.map((c) => c.id),
    [WerewolfRole.DRUNK.id, WerewolfRole.VILLAGER.id, WerewolfRole.TANNER.id]
  );

  // Skipped Robber & Troublemaker keep initial roles intact
  const skipped = resolveCanonicalNightSwaps({
    players: [drunk, tm, robber, wolf, insomniac],
    centerCards: center,
    robberTargetPlayerId: null,
    troublemakerSelectedIds: [],
    drunkCenterIndex: null
  });
  assert.ok(skipped.players.every((p) => p.currentRole.id === p.initialRole.id));
  assert.deepEqual(skipped.centerCards.map((c) => c.id), center.map((c) => c.id));
});

test("qr encoder produces scannable finder-anchored square matrix and svg for invite urls", () => {
  const inviteUrl = buildGuestJoinUrl({
    guestBaseUrl: "https://natevanwho.github.io/Party-Games/",
    roomCode: "mint",
    relayUrl: "party-games-relay.user.workers.dev/"
  });
  assert.equal(
    inviteUrl,
    "https://natevanwho.github.io/Party-Games/?room=MINT&r=party-games-relay.user.workers.dev"
  );
  assert.equal(normalizeRelayHttpUrl("wss://my-relay.workers.dev/"), "https://my-relay.workers.dev");
  assert.equal(relayHttpToWsUrl("https://my-relay.workers.dev"), "wss://my-relay.workers.dev");
  assert.equal(relayHttpToWsUrl("http://127.0.0.1:8787"), "ws://127.0.0.1:8787");

  const grid = encodeQrMatrix(inviteUrl);
  assert.ok(grid.length >= 29);
  assert.equal(grid[0].length, grid.length);
  // Top-left 7x7 finder corners must be dark
  assert.equal(grid[0][0], 1);
  assert.equal(grid[0][6], 1);
  assert.equal(grid[6][0], 1);
  assert.equal(grid[1][1], 0);
  assert.equal(grid[3][3], 1);

  const svgStr = renderQrSvg(inviteUrl, 200);
  assert.ok(svgStr.includes("<svg"));
  assert.ok(svgStr.includes("<rect"));
});

test("default room relay URL, chime sound toggle, and haptics toggle are preconfigured", async () => {
  assert.equal(DEFAULT_ROOM_RELAY_URL, "https://party-games-relay.natevanwho.workers.dev");
  const persisted = await loadPersistedData();
  assert.equal(persisted.roomConfig.relayUrl, DEFAULT_ROOM_RELAY_URL);
  assert.equal(persisted.roomConfig.soundEnabled, true);
  assert.equal(persisted.roomConfig.hapticsEnabled, true);
  assert.equal(typeof isWebHapticsSupported(), "boolean");
  assert.equal(triggerRoomHaptic("action_ready"), false);
});

test("determineRoomChimeType detects role-aware ready cues without initial-load noise", () => {
  const baseLobby = {
    roomCode: "MINT",
    status: "LOBBY",
    gameType: "just_one",
    isHost: true,
    seats: [{ playerId: "p1" }]
  };
  assert.equal(determineRoomChimeType(null, baseLobby), null);
  assert.equal(
    determineRoomChimeType(baseLobby, { ...baseLobby, seats: [{ playerId: "p1" }, { playerId: "p2" }] }),
    "player_joined"
  );

  // Just One: starting or advancing directly into WRITE_CLUES chimes writers only, while REVIEW/GUESS chime appropriately
  const joWrite = {
    roomCode: "MINT",
    status: "PLAYING",
    gameType: "just_one",
    isHost: false,
    justOne: { cardNumberInGame: 1, phase: "WRITE_CLUES", isGuesser: false }
  };
  const joOutcome = {
    roomCode: "MINT",
    status: "PLAYING",
    gameType: "just_one",
    isHost: false,
    justOne: { cardNumberInGame: 1, phase: "ROUND_OUTCOME", isGuesser: false }
  };
  assert.equal(determineRoomChimeType(baseLobby, joWrite), "action_ready");
  assert.equal(
    determineRoomChimeType(joOutcome, {
      ...joWrite,
      justOne: { cardNumberInGame: 2, phase: "WRITE_CLUES", isGuesser: true }
    }),
    null
  );
  assert.equal(
    determineRoomChimeType(joWrite, { ...joWrite, justOne: { cardNumberInGame: 1, phase: "REVIEW_CLUES", isGuesser: false } }),
    "all_ready"
  );
  assert.equal(
    determineRoomChimeType(
      { ...joWrite, isHost: true, justOne: { cardNumberInGame: 1, phase: "REVIEW_CLUES", isGuesser: true } },
      { ...joWrite, isHost: true, justOne: { cardNumberInGame: 1, phase: "GUESS_WORD", isGuesser: true } }
    ),
    "all_ready"
  );

  // Act Your Age: all_ready on readout and results, action_ready on guesser submit phase
  const ayaPick = {
    roomCode: "SAGE",
    status: "PLAYING",
    gameType: "act_your_age",
    isHost: false,
    actYourAge: { turnNumber: 1, phase: "PICK_QUESTIONS", isActor: false }
  };
  const ayaReadout = {
    roomCode: "SAGE",
    status: "PLAYING",
    gameType: "act_your_age",
    isHost: false,
    actYourAge: { turnNumber: 1, phase: "QUESTION_READOUT", isActor: false }
  };
  const ayaGuess = {
    roomCode: "SAGE",
    status: "PLAYING",
    gameType: "act_your_age",
    isHost: false,
    actYourAge: { turnNumber: 1, phase: "SUBMIT_GUESSES", isActor: false }
  };
  const ayaResults = {
    roomCode: "SAGE",
    status: "PLAYING",
    gameType: "act_your_age",
    isHost: false,
    actYourAge: { turnNumber: 1, phase: "TURN_RESULTS", isActor: false }
  };
  assert.equal(determineRoomChimeType(ayaPick, ayaReadout), "all_ready");
  assert.equal(determineRoomChimeType(ayaReadout, ayaGuess), "action_ready");
  assert.equal(determineRoomChimeType(ayaGuess, ayaResults), "all_ready");
});

test("werewolf optional Gemini voice defaults, audio decoding, prewarm list, and errors work", async () => {
  const persisted = await loadPersistedData();
  assert.equal(persisted.werewolfVoiceConfig.geminiVoiceEnabled, false);
  assert.equal(persisted.werewolfVoiceConfig.geminiApiKey, "");

  assert.equal(getWerewolfVoiceStatusLabel("CHARON"), "Charon Voice");
  assert.equal(getWerewolfVoiceStatusLabel("SYNTHESIZING"), "Warming Voice");
  assert.equal(getWerewolfVoiceStatusLabel("BROWSER_FALLBACK"), "Browser Voice");

  // Raw 16-bit PCM decoding with mimeType sample rate
  const rawPcm = Buffer.from([0x01, 0x02, 0x03, 0x04]);
  const decodedRaw = decodeGeminiAudioPayload(rawPcm.toString("base64"), "audio/L16;codec=pcm;rate=24000");
  assert.equal(decodedRaw.sampleRate, 24000);
  assert.deepEqual([...decodedRaw.pcmBytes], [1, 2, 3, 4]);

  // Minimal 44-byte RIFF/WAV extraction preserves embedded sample rate and PCM data payload
  const wav = Buffer.alloc(48);
  wav.write("RIFF", 0, "ascii");
  wav.writeUInt32LE(40, 4);
  wav.write("WAVE", 8, "ascii");
  wav.write("fmt ", 12, "ascii");
  wav.writeUInt32LE(16, 16);
  wav.writeUInt16LE(1, 20);
  wav.writeUInt16LE(1, 22);
  wav.writeUInt32LE(22050, 24);
  wav.writeUInt32LE(44100, 28);
  wav.writeUInt16LE(2, 32);
  wav.writeUInt16LE(16, 34);
  wav.write("data", 36, "ascii");
  wav.writeUInt32LE(4, 40);
  wav.writeUInt8(0x10, 44);
  wav.writeUInt8(0x20, 45);
  wav.writeUInt8(0x30, 46);
  wav.writeUInt8(0x40, 47);

  const decodedWav = decodeGeminiAudioPayload(wav.toString("base64"), "audio/wav");
  assert.equal(decodedWav.sampleRate, 22050);
  assert.deepEqual([...decodedWav.pcmBytes], [0x10, 0x20, 0x30, 0x40]);

  const k1 = await computeVoiceCacheKey("Night falls on the village.");
  const k2 = await computeVoiceCacheKey("  Night falls on the village. ");
  const k3 = await computeVoiceCacheKey("Pass the device to Alice.");
  assert.equal(k1, k2);
  assert.notEqual(k1, k3);

  const phrases = buildWerewolfPrewarmPhrases([
    { name: "Alice" },
    { name: "Bob" },
    { name: "Alice" },
    { name: " " }
  ]);
  assert.deepEqual(phrases, [
    ONUW_CUE_NIGHT_INTRO,
    ONUW_CUE_MORNING_INTRO,
    ONUW_CUE_DAWN_WAKE,
    ONUW_CUE_VOTE_START,
    "Pass the device to Alice.",
    "Pass the device to Bob."
  ]);

  assert.match(extractGeminiErrorMessage(429, { error: { status: "RESOURCE_EXHAUSTED" } }), /rate limit/i);
  assert.match(
    extractGeminiErrorMessage(403, { error: { message: "API key not valid." } }),
    /API key rejected/i
  );
});

test("herd mentality fuzzy grouping, merge/split, scoring, pink cow blocker, tiebreaker, and chimes work", () => {
  assert.ok(areHerdAnswersSimilar("the beach", "Beach"));
  assert.ok(areHerdAnswersSimilar("Pizzas", "Pizza"));
  assert.ok(areHerdAnswersSimilar("Restaraunt", "Restaurant"));
  assert.ok(!areHerdAnswersSimilar("Pizza", "Sushi"));

  const groups = buildInitialHerdAnswerGroups([
    { playerId: "p1", playerName: "Alice", rawAnswer: "French fries" },
    { playerId: "p2", playerName: "Bob", rawAnswer: "Fries" },
    { playerId: "p3", playerName: "Cara", rawAnswer: "Beach" },
    { playerId: "p4", playerName: "Dan", rawAnswer: "the beach" }
  ]);
  assert.equal(groups.length, 3);

  const g1 = groups.find((g) => g.members.some((m) => m.playerId === "p1"));
  const g2 = groups.find((g) => g.members.some((m) => m.playerId === "p2"));
  const merged = mergeHerdGroups(groups, g2.groupId, g1.groupId);
  assert.equal(merged.length, 2);

  const split = splitHerdMemberFromGroup(merged, g1.groupId, "p2", 42);
  assert.equal(split.length, 3);

  const players = [
    { id: "p1", name: "Alice", cows: 7 },
    { id: "p2", name: "Bob", cows: 7 },
    { id: "p3", name: "Cara", cows: 7 }
  ];

  // p1+p2 tie at 8 cows while p3 holds Pink Cow -> sudden death target bumps to 9
  const tieEval = evaluateHerdRound({
    groups: buildInitialHerdAnswerGroups([
      { playerId: "p1", playerName: "Alice", rawAnswer: "Tacos" },
      { playerId: "p2", playerName: "Bob", rawAnswer: "Tacos" },
      { playerId: "p3", playerName: "Cara", rawAnswer: "Salad" }
    ]),
    currentPinkCowHolderId: null,
    players,
    winTargetCows: HERD_DEFAULT_WIN_TARGET
  });
  assert.equal(tieEval.pinkCowRecipientId, "p3");
  assert.equal(tieEval.winnerPlayerId, null);
  assert.equal(tieEval.tiebreakerTriggered, true);
  assert.equal(tieEval.nextWinTargetCows, 9);

  assert.equal(MOO_VOICE_VARIANTS.length, 7);

  const hmLobby = { roomCode: "MOOO", status: "LOBBY", gameType: "herd_mentality", seats: [] };
  const hmWrite = {
    roomCode: "MOOO",
    status: "PLAYING",
    gameType: "herd_mentality",
    herdMentality: { roundNumber: 1, phase: "WRITE_ANSWERS" }
  };
  const hmReview = {
    roomCode: "MOOO",
    status: "PLAYING",
    gameType: "herd_mentality",
    herdMentality: { roundNumber: 1, phase: "REVIEW_ANSWERS" }
  };
  const hmResults = {
    roomCode: "MOOO",
    status: "PLAYING",
    gameType: "herd_mentality",
    herdMentality: { roundNumber: 1, phase: "ROUND_RESULTS" }
  };
  const hmOver = {
    roomCode: "MOOO",
    status: "PLAYING",
    gameType: "herd_mentality",
    herdMentality: { roundNumber: 1, phase: "GAME_OVER" }
  };

  assert.equal(determineRoomChimeType(hmLobby, hmWrite), "action_ready");
  assert.equal(determineRoomChimeType(hmWrite, hmReview), "all_ready");
  assert.equal(determineRoomChimeType(hmReview, hmResults), "all_ready");
  assert.equal(determineRoomChimeType(hmReview, hmOver), "round_done");
});

test("blank slate validation, grouping, merge/split, scoring (+3/+1/0), tiebreaker, sync, and chimes work", () => {
  assert.equal(getBlankSlateAnswerValidationError("Coffee", "Morning ______"), null);
  assert.ok(getBlankSlateAnswerValidationError("two words", "Morning ______"));
  assert.ok(getBlankSlateAnswerValidationError("A", "Morning ______"));
  assert.ok(getBlankSlateAnswerValidationError("Morning", "Morning ______"));

  assert.ok(areBlankSlateAnswersSimilar("Coffee", "coffees"));
  assert.ok(areBlankSlateAnswersSimilar("Restuarant", "Restaurant"));
  assert.ok(!areBlankSlateAnswersSimilar("Bat", "Cat"));

  const groups = buildInitialBlankSlateGroups([
    { playerId: "p1", playerName: "Alice", rawAnswer: "Soda" },
    { playerId: "p2", playerName: "Bob", rawAnswer: "sodas" },
    { playerId: "p3", playerName: "Cara", rawAnswer: "Pop" },
    { playerId: "p4", playerName: "Dan", rawAnswer: "Cone" },
    { playerId: "p5", playerName: "Eli", rawAnswer: "Cone" },
    { playerId: "p6", playerName: "Fay", rawAnswer: "Cone" }
  ]);
  assert.equal(groups.length, 3);

  const sodaGroup = groups.find((g) => g.members.some((m) => m.playerId === "p1"));
  const popGroup = groups.find((g) => g.members.some((m) => m.playerId === "p3"));
  const merged = mergeBlankSlateGroups(groups, popGroup.groupId, sodaGroup.groupId);
  assert.equal(merged.length, 2);

  const split = splitBlankSlateMemberFromGroup(merged, sodaGroup.groupId, "p3", 99);
  assert.equal(split.length, 3);

  const evalRes = evaluateBlankSlateRound({
    groups: split,
    players: [
      { id: "p1", name: "Alice", score: 0 },
      { id: "p2", name: "Bob", score: 0 },
      { id: "p3", name: "Cara", score: 0 },
      { id: "p4", name: "Dan", score: 0 },
      { id: "p5", name: "Eli", score: 0 },
      { id: "p6", name: "Fay", score: 0 }
    ],
    winTargetPoints: BLANK_SLATE_DEFAULT_WIN_TARGET
  });
  assert.equal(evalRes.playerPointsAwarded.p1, 3);
  assert.equal(evalRes.playerPointsAwarded.p2, 3);
  assert.equal(evalRes.playerPointsAwarded.p3, 0);
  assert.equal(evalRes.playerPointsAwarded.p4, 1);
  assert.equal(evalRes.playerPointsAwarded.p5, 1);
  assert.equal(evalRes.playerPointsAwarded.p6, 1);
  assert.equal(evalRes.winnerPlayerId, null);

  // Tiebreaker when 2+ players tie at >= 25 pts
  const tieEval = evaluateBlankSlateRound({
    groups: buildInitialBlankSlateGroups([
      { playerId: "p1", playerName: "Alice", rawAnswer: "Soda" },
      { playerId: "p2", playerName: "Bob", rawAnswer: "Soda" },
      { playerId: "p3", playerName: "Cara", rawAnswer: "Tea" }
    ]),
    players: [
      { id: "p1", name: "Alice", score: 22 },
      { id: "p2", name: "Bob", score: 22 },
      { id: "p3", name: "Cara", score: 10 }
    ],
    winTargetPoints: 25
  });
  assert.equal(tieEval.winnerPlayerId, null);
  assert.equal(tieEval.tiebreakerTriggered, true);
  assert.equal(tieEval.nextWinTargetPoints, 26);

  // Remote catalog merge works for BLANK_SLATE_CUES
  const mergedRemote = mergeRemoteCatalogIntoOverlays(BUILT_IN_PACKS, {}, {
    catalogVersion: "2026-12-12",
    packs: [
      {
        id: "builtin_blank_slate_classic",
        category: "Blank Slate",
        mode: "BLANK_SLATE_CUES",
        targetGame: "BLANK_SLATE",
        words: [
          { id: "gh_bs_1", word: "Roller ______" },
          { id: "gh_bs_bad", word: "No Blank Here" }
        ]
      }
    ]
  });
  assert.equal(mergedRemote.addedCount, 1);
  assert.equal(mergedRemote.nextOverlays.builtin_blank_slate_classic.wordItems.length, 1);

  const bsLobby = { roomCode: "SLTE", status: "LOBBY", gameType: "blank_slate", seats: [] };
  const bsWrite = {
    roomCode: "SLTE",
    status: "PLAYING",
    gameType: "blank_slate",
    blankSlate: { roundNumber: 1, phase: "WRITE_ANSWERS" }
  };
  const bsReview = {
    roomCode: "SLTE",
    status: "PLAYING",
    gameType: "blank_slate",
    blankSlate: { roundNumber: 1, phase: "REVIEW_ANSWERS" }
  };
  const bsOver = {
    roomCode: "SLTE",
    status: "PLAYING",
    gameType: "blank_slate",
    blankSlate: { roundNumber: 1, phase: "GAME_OVER" }
  };
  assert.equal(determineRoomChimeType(bsLobby, bsWrite), "action_ready");
  assert.equal(determineRoomChimeType(bsWrite, bsReview), "all_ready");
  assert.equal(determineRoomChimeType(bsReview, bsOver), "round_done");
});

test("just one blocks clues containing or inside mystery word and imposter room chimes transition cleanly", () => {
  assert.equal(doesJustOneClueContainMysteryWord("snowman", "snow"), true);
  assert.equal(doesJustOneClueContainMysteryWord("snow", "snowman"), true);
  assert.equal(doesJustOneClueContainMysteryWord("iceberg", "snow"), false);

  assert.ok(getJustOneClueValidationError("snowman", "snow"));
  assert.ok(getJustOneClueValidationError("snow", "snowman"));
  assert.equal(isSingleWordClueValid("snowman", "snow"), false);
  assert.equal(isSingleWordClueValid("frost", "snow"), true);
  assert.equal(getJustOneClueValidationError("frost", "snow"), null);

  const impLobby = { roomCode: "SUS1", status: "LOBBY", gameType: "imposter", seats: [] };
  const impRole = {
    roomCode: "SUS1",
    status: "PLAYING",
    gameType: "imposter",
    imposter: { roundNumber: 1, phase: "ROLE_VIEW" }
  };
  const impDiscuss = {
    roomCode: "SUS1",
    status: "PLAYING",
    gameType: "imposter",
    imposter: { roundNumber: 1, phase: "DISCUSSION" }
  };
  const impVote = {
    roomCode: "SUS1",
    status: "PLAYING",
    gameType: "imposter",
    imposter: { roundNumber: 1, phase: "VOTING" }
  };
  const impResults = {
    roomCode: "SUS1",
    status: "PLAYING",
    gameType: "imposter",
    imposter: { roundNumber: 1, phase: "RESULTS" }
  };

  assert.equal(determineRoomChimeType(impLobby, impRole), "action_ready");
  assert.equal(determineRoomChimeType(impRole, impDiscuss), "all_ready");
  assert.equal(determineRoomChimeType(impDiscuss, impVote), "action_ready");
  assert.equal(determineRoomChimeType(impVote, impResults), "round_done");
});

test("werewolf voice ranking filters robotic novelty voices, prefers natural Apple/Enhanced voices, and keeps natural pitch", async () => {
  const persisted = await loadPersistedData();
  assert.equal(persisted.werewolfVoiceConfig.preferredVoiceURI, "");
  assert.equal(DEFAULT_SPEECH_PITCH, 1.0);
  assert.equal(DEFAULT_SPEECH_RATE, 0.97);
  assert.equal(getWerewolfVoiceStatusLabel("NATURAL"), "Natural Voice");

  assert.equal(isRoboticNoveltyVoice({ name: "Fred" }), true);
  assert.equal(isRoboticNoveltyVoice({ name: "Reed (English)" }), true);
  assert.equal(isRoboticNoveltyVoice({ name: "Zarvox" }), true);
  assert.equal(isRoboticNoveltyVoice({ name: "Daniel (Enhanced)" }), false);
  assert.equal(isRoboticNoveltyVoice({ name: "Aaron" }), false);

  const mockVoices = [
    { voiceURI: "com.apple.speech.synthesis.voice.Fred", name: "Fred", lang: "en-US", localService: true },
    { voiceURI: "com.apple.voice.compact.en-US.Samantha", name: "Samantha", lang: "en-US", localService: true },
    { voiceURI: "com.apple.voice.enhanced.en-US.Aaron", name: "Aaron (Enhanced)", lang: "en-US", localService: true },
    { voiceURI: "fr-FR-voice", name: "Thomas", lang: "fr-FR", localService: true }
  ];

  const listed = listNaturalSpeechVoices(mockVoices);
  assert.equal(listed.some((v) => v.name === "Fred"), false);
  assert.equal(listed.some((v) => v.lang === "fr-FR"), false);
  assert.equal(listed[0].name, "Aaron (Enhanced)");

  const autoBest = selectBestSpeechVoice("", mockVoices);
  assert.equal(autoBest?.name, "Aaron (Enhanced)");

  const explicit = selectBestSpeechVoice("com.apple.voice.compact.en-US.Samantha", mockVoices);
  assert.equal(explicit?.name, "Samantha");
});

test("pink cow realistic moo engine provides 7 non-repeating organic voices and no style toggle", async () => {
  const persisted = await loadPersistedData();
  assert.equal(persisted.roomConfig.mooEnabled, true);
  assert.equal(persisted.roomConfig.mooStyle, undefined);

  assert.equal(MOO_VOICE_VARIANTS.length, 7);
  assert.deepEqual(MOO_VOICE_VARIANTS, [
    "REAL_PASTURE_COW",
    "LONG_MEADOW_MOO",
    "RASPY_BARN_HEIFER",
    "DEEP_ANGUS_BULL",
    "WARM_DAIRY_COW",
    "LOWING_HERD_CALF",
    "DOUBLE_PASTURE_MOO"
  ]);

  for (const previous of MOO_VOICE_VARIANTS) {
    for (let roll = 0; roll < 1; roll += 0.1) {
      const picked = selectNextMooVariant({
        lastVariant: previous,
        randomFn: () => roll
      });
      assert.ok(MOO_VOICE_VARIANTS.includes(picked));
      assert.notEqual(picked, previous);
    }
  }

  assert.equal(
    selectNextMooVariant({ lastVariant: "REAL_PASTURE_COW", forceVariant: "DOUBLE_PASTURE_MOO" }),
    "DOUBLE_PASTURE_MOO"
  );

  for (const variant of MOO_VOICE_VARIANTS) {
    const samples = synthesizeOrganicMooSamples(variant, 24000);
    assert.ok(samples instanceof Float32Array);
    assert.ok(samples.length > 24000, `${variant} should be longer than 1s`);
    let peak = 0;
    for (let i = 0; i < samples.length; i++) {
      const s = samples[i];
      assert.ok(Number.isFinite(s) && s >= -1 && s <= 1, `${variant} sample out of bounds`);
      if (Math.abs(s) > peak) peak = Math.abs(s);
    }
    assert.ok(peak > 0.35, `${variant} should produce audible peak energy (${peak})`);
  }
});

test("scorecard handles negative scores, highest/lowest target win rules, ties, and persistence defaults", async () => {
  const persisted = await loadPersistedData();
  assert.deepEqual(persisted.scorecardState, {
    players: [],
    roundCount: 1,
    scores: {},
    targetScore: null,
    targetRounds: null,
    winMode: SCORECARD_WIN_MODES.HIGHEST,
    sortMode: SCORECARD_SORT_MODES.MANUAL,
    fillZerosOnNextRound: false
  });

  assert.equal(parseSignedScoreInput(" -15 "), -15);
  assert.equal(parseSignedScoreInput("\u22127"), -7);
  assert.equal(parseSignedScoreInput("+42"), 42);
  assert.equal(parseSignedScoreInput("-"), null);
  assert.equal(parseSignedScoreInput("abc"), null);
  assert.equal(parseSignedScoreInput("12.5"), null);

  const players = [
    { id: "a", name: "Alex" },
    { id: "b", name: "Sam" },
    { id: "c", name: "Maya" }
  ];
  const highState = {
    players,
    roundCount: 3,
    scores: {
      a: { 0: 40, 1: -10, 2: 20 },
      b: { 0: 30, 1: 20 },
      c: { 0: 15, 1: -25 }
    },
    targetScore: 50,
    winMode: SCORECARD_WIN_MODES.HIGHEST
  };
  const evalHigh = evaluateScorecard(highState);
  assert.equal(evalHigh.gameOver, true);
  assert.deepEqual(evalHigh.winners.map((w) => w.player.id), ["a", "b"]);
  assert.equal(evalHigh.summaries.find((s) => s.player.id === "c").total, -10);

  const evalLow = evaluateScorecard({ ...highState, winMode: SCORECARD_WIN_MODES.LOWEST });
  assert.equal(evalLow.gameOver, true);
  assert.deepEqual(evalLow.winners.map((w) => w.player.id), ["c"]);

  const evalOpen = evaluateScorecard({ ...highState, targetScore: null, winMode: SCORECARD_WIN_MODES.LOWEST });
  assert.equal(evalOpen.gameOver, false);
  assert.deepEqual(evalOpen.winners, []);
  assert.deepEqual(evalOpen.leaders.map((l) => l.player.id), ["c"]);

  const blankAdvance = advanceScorecardToNextRound(highState, false);
  assert.equal(blankAdvance.state.roundCount, 4);
  assert.equal(blankAdvance.filledCount, 0);
  assert.equal(blankAdvance.state.scores.b[2], undefined);

  const fillAdvance = advanceScorecardToNextRound(highState, true);
  assert.equal(fillAdvance.state.roundCount, 4);
  assert.equal(fillAdvance.filledCount, 2);
  assert.equal(fillAdvance.state.scores.a[2], 20);
  assert.equal(fillAdvance.state.scores.b[2], 0);
  assert.equal(fillAdvance.state.scores.c[2], 0);
  assert.equal(fillAdvance.state.scores.c[0], 15);

  // Positive int parser for round limits
  assert.equal(parsePositiveIntInput(" 5 "), 5);
  assert.equal(parsePositiveIntInput("0"), null);
  assert.equal(parsePositiveIntInput("-3"), null);
  assert.equal(parsePositiveIntInput("2.5"), null);
  assert.equal(parsePositiveIntInput(""), null);

  // Winning vs manual sort order + competition ranks on ties
  const unsortedPlayers = [
    { id: "c", name: "Maya" },
    { id: "a", name: "Alex" },
    { id: "b", name: "Sam" }
  ];
  const sortScores = {
    c: { 0: -10 },
    a: { 0: 25 },
    b: { 0: 25 }
  };
  const manualEval = evaluateScorecard({
    players: unsortedPlayers,
    roundCount: 1,
    scores: sortScores,
    sortMode: SCORECARD_SORT_MODES.MANUAL
  });
  assert.deepEqual(manualEval.summaries.map((s) => s.player.id), ["c", "a", "b"]);

  const winHighEval = evaluateScorecard({
    players: unsortedPlayers,
    roundCount: 1,
    scores: sortScores,
    winMode: SCORECARD_WIN_MODES.HIGHEST,
    sortMode: SCORECARD_SORT_MODES.WINNING
  });
  assert.deepEqual(winHighEval.summaries.map((s) => s.player.id), ["a", "b", "c"]);
  assert.deepEqual(winHighEval.summaries.map((s) => s.rank), [1, 1, 3]);

  const winLowEval = evaluateScorecard({
    players: unsortedPlayers,
    roundCount: 1,
    scores: sortScores,
    winMode: SCORECARD_WIN_MODES.LOWEST,
    sortMode: SCORECARD_SORT_MODES.WINNING
  });
  assert.deepEqual(winLowEval.summaries.map((s) => s.player.id), ["c", "a", "b"]);
  assert.deepEqual(winLowEval.summaries.map((s) => s.rank), [1, 2, 2]);

  // Round limit & combined score + rounds rules
  const roundsPartial = evaluateScorecard({
    players,
    roundCount: 2,
    scores: { a: { 0: 10, 1: 15 }, b: { 0: 12, 1: 8 }, c: { 0: 20 } },
    targetRounds: 2,
    winMode: SCORECARD_WIN_MODES.HIGHEST
  });
  assert.equal(roundsPartial.gameOver, false);
  assert.equal(roundsPartial.endReason, SCORECARD_END_REASONS.NONE);

  const roundsComplete = evaluateScorecard({
    players,
    roundCount: 2,
    scores: { a: { 0: 10, 1: 15 }, b: { 0: 12, 1: 8 }, c: { 0: 20, 1: 10 } },
    targetRounds: 2,
    winMode: SCORECARD_WIN_MODES.HIGHEST
  });
  assert.equal(roundsComplete.gameOver, true);
  assert.equal(roundsComplete.endReason, SCORECARD_END_REASONS.ROUNDS);
  assert.deepEqual(roundsComplete.winners.map((w) => w.player.id), ["c"]);

  const comboScoreFirst = evaluateScorecard({
    players,
    roundCount: 1,
    scores: { a: { 0: 60 }, b: { 0: 10 }, c: { 0: 5 } },
    targetScore: 50,
    targetRounds: 5,
    winMode: SCORECARD_WIN_MODES.HIGHEST
  });
  assert.equal(comboScoreFirst.gameOver, true);
  assert.equal(comboScoreFirst.endReason, SCORECARD_END_REASONS.SCORE);

  const comboBoth = evaluateScorecard({
    players,
    roundCount: 2,
    scores: { a: { 0: 30, 1: 25 }, b: { 0: 10, 1: 10 }, c: { 0: 5, 1: 15 } },
    targetScore: 50,
    targetRounds: 2,
    winMode: SCORECARD_WIN_MODES.HIGHEST
  });
  assert.equal(comboBoth.gameOver, true);
  assert.equal(comboBoth.endReason, SCORECARD_END_REASONS.BOTH);

  // View renders sort toggle, rank badges, max rounds field, and winner subtitle
  const { renderScorecardScreen } = await import("../src/views/scorecard.js");
  const scHtml = renderScorecardScreen({
    persisted: {
      recentPlayers: [],
      scorecardState: {
        players: unsortedPlayers,
        roundCount: 2,
        scores: { c: { 0: 5, 1: 4 }, a: { 0: 30, 1: 25 }, b: { 0: 10, 1: 10 } },
        targetScore: 50,
        targetRounds: 2,
        winMode: SCORECARD_WIN_MODES.HIGHEST,
        sortMode: SCORECARD_SORT_MODES.WINNING,
        fillZerosOnNextRound: false
      }
    },
    scorecardUi: { playerInput: "", rulesExpanded: true }
  });
  assert.ok(scHtml.includes("data-sc-sort-mode=\"winning\""));
  assert.ok(scHtml.includes("data-sc-sort-mode=\"manual\""));
  assert.ok(scHtml.includes("id=\"sc-target-rounds-input\""));
  assert.ok(scHtml.includes("#1"));
  assert.ok(scHtml.includes("High → Low"));
  assert.ok(scHtml.includes("Target 50 &amp; 2 rounds reached"));
  assert.ok(scHtml.indexOf("Alex") < scHtml.indexOf("Maya"));
});

test("grouping tool parses names, handles size/count and balance/remainder splits, and persists defaults", async () => {
  const persisted = await loadPersistedData();
  assert.deepEqual(persisted.groupingToolState, {
    rawNamesText: "",
    mode: GROUPING_MODES.SIZE,
    value: 2,
    remainderMode: GROUPING_REMAINDER_MODES.BALANCE,
    groups: []
  });

  const names = parsePlayerNamesList("Alex, Sam\nMaya; Zoe\n\nLiam, Noah, Emma, Oli, Kai, Tess");
  assert.equal(names.length, 10);

  assert.equal(hasUnevenGroupDivision(10, GROUPING_MODES.SIZE, 3), true);
  assert.equal(hasUnevenGroupDivision(10, GROUPING_MODES.COUNT, 3), true);
  assert.equal(hasUnevenGroupDivision(9, GROUPING_MODES.SIZE, 3), false);

  assert.deepEqual(computeGroupSizePreview(10, GROUPING_MODES.SIZE, 3, GROUPING_REMAINDER_MODES.BALANCE), [3, 3, 2, 2]);
  assert.deepEqual(computeGroupSizePreview(10, GROUPING_MODES.SIZE, 3, GROUPING_REMAINDER_MODES.REMAINDER), [3, 3, 3, 1]);
  assert.deepEqual(computeGroupSizePreview(10, GROUPING_MODES.COUNT, 3, GROUPING_REMAINDER_MODES.BALANCE), [4, 3, 3]);
  assert.deepEqual(computeGroupSizePreview(10, GROUPING_MODES.COUNT, 3, GROUPING_REMAINDER_MODES.REMAINDER), [3, 3, 3, 1]);

  let seed = 0.37;
  const groups = generateShuffledGroups(
    names,
    GROUPING_MODES.COUNT,
    3,
    GROUPING_REMAINDER_MODES.BALANCE,
    () => {
      seed = (seed + 0.29) % 1;
      return seed;
    }
  );
  assert.deepEqual(groups.map((g) => g.length), [4, 3, 3]);
  assert.deepEqual(new Set(groups.flat()), new Set(names));
  assert.ok(formatGroupsForSharing(groups).startsWith("Group 1:"));
});

test("procedural PCM game stings synthesize bounded audible audio and valid WAV bytes for iOS fallback", () => {
  assert.ok(GAME_STING_KINDS.includes("imposter_caught"));
  assert.ok(GAME_STING_KINDS.includes("imposter_escaped"));
  assert.ok(GAME_STING_KINDS.includes("just_one_sparkle"));
  assert.ok(GAME_STING_KINDS.includes("just_one_wrong"));
  assert.ok(GAME_STING_KINDS.includes("just_one_skip"));
  assert.ok(GAME_STING_KINDS.includes("herd_win_round"));
  assert.ok(GAME_STING_KINDS.includes("blank_slate_pair"));
  assert.ok(GAME_STING_KINDS.includes("game_over_fanfare"));

  for (const kind of GAME_STING_KINDS) {
    const pcm = synthesizeGameStingSamples(kind, 24000);
    assert.ok(pcm instanceof Float32Array, `Expected Float32Array for ${kind}`);
    assert.ok(pcm.length > 8000, `Expected audible duration for ${kind}`);
    let sumSq = 0;
    let peak = 0;
    for (let i = 0; i < pcm.length; i++) {
      const v = pcm[i];
      assert.ok(Number.isFinite(v) && v >= -1 && v <= 1, `Out-of-range sample for ${kind}`);
      sumSq += v * v;
      if (Math.abs(v) > peak) peak = Math.abs(v);
    }
    const rms = Math.sqrt(sumSq / pcm.length);
    assert.ok(peak > 0.85, `Expected punchy peak for ${kind}, got ${peak}`);
    assert.ok(rms > 0.12, `Expected strong RMS for ${kind}, got ${rms}`);
  }

  const sample = synthesizeGameStingSamples("imposter_caught", 24000);
  const wav = encodeMonoPcmToWavBytes(sample, 24000);
  assert.equal(wav.length, 44 + sample.length * 2);
  assert.equal(String.fromCharCode(wav[0], wav[1], wav[2], wav[3]), "RIFF");
  assert.equal(String.fromCharCode(wav[8], wav[9], wav[10], wav[11]), "WAVE");
  assert.equal(String.fromCharCode(wav[36], wav[37], wav[38], wav[39]), "data");
});

test("Web PWA Imposter question mode keeps answers visible during VOTING and places skip above inputs", async () => {
  const { renderImposterScreen } = await import("../src/views/imposter.js");
  const { renderRoomScreen } = await import("../src/views/room.js");

  const passVotingState = {
    allPacks: [],
    persisted: { recentPlayers: [], playedKeys: [] },
    imposter: {
      phase: "VOTING",
      mode: GameMode.QUESTIONS,
      selectedMode: GameMode.QUESTIONS,
      playStyle: "PASS_AND_PLAY",
      promptRevision: 2,
      roundNumber: 1,
      players: [
        { id: "p1", name: "Alice", circleIndex: 0, isImposter: false, hasViewedRole: true, submittedAnswer: "Pepperoni" },
        { id: "p2", name: "Bob", circleIndex: 1, isImposter: true, hasViewedRole: true, submittedAnswer: "Rocky Road" },
        { id: "p3", name: "Carol", circleIndex: 2, isImposter: false, hasViewedRole: true, submittedAnswer: "Cheese" }
      ],
      selectedPrompt: {
        type: GameMode.QUESTIONS,
        category: "Food",
        mainQuestion: "Best pizza topping?",
        imposterQuestion: "Best ice cream flavor?"
      },
      starterIndex: 0,
      selectedSuspectIds: new Set(),
      votedNoImposters: false,
      activeRevealPlayerId: "p2",
      revealUnlocked: false,
      revealAnswerDraft: ""
    }
  };
  const votingHtml = renderImposterScreen(passVotingState);
  assert.ok(votingHtml.includes("Best pizza topping?"));
  assert.ok(votingHtml.includes("Pepperoni"));
  assert.ok(votingHtml.includes("Rocky Road"));
  assert.ok(votingHtml.includes("Cheese"));
  assert.ok(votingHtml.includes("imp-skip-prompt"));
  assert.ok(votingHtml.indexOf("imp-skip-prompt") < votingHtml.indexOf("imp-lock-vote"));

  const holdRevealHtml = renderImposterScreen({
    ...passVotingState,
    imposter: {
      ...passVotingState.imposter,
      phase: "HOLD_REVEAL",
      activeRevealPlayerId: "p2",
      revealUnlocked: false,
      revealAnswerDraft: ""
    }
  });
  assert.ok(holdRevealHtml.includes("Bob"));
  assert.ok(holdRevealHtml.indexOf("imp-reveal-skip") < holdRevealHtml.indexOf("imp-hold-card"));
  assert.ok(holdRevealHtml.indexOf("imp-skip-prompt") < holdRevealHtml.indexOf("imp-hold-card"));

  const qrVotingHtml = renderRoomScreen({
    allPacks: [],
    persisted: { roomConfig: {} },
    room: {
      isHost: false,
      myName: "Bob",
      mySeatIndex: 1,
      unlockedSecretKey: null,
      roomState: {
        roomCode: "QVIS",
        gameType: "imposter",
        status: "PLAYING",
        myPlayerId: "p2",
        myName: "Bob",
        isHost: false,
        seats: [
          { playerId: "p1", playerName: "Alice", seatIndex: 0, isHost: true, connected: true },
          { playerId: "p2", playerName: "Bob", seatIndex: 1, isHost: false, connected: true }
        ],
        imposter: {
          mode: "QUESTIONS",
          phase: "VOTING",
          promptRevision: 3,
          roundNumber: 1,
          category: "Food",
          isMeImposter: null,
          myQuestion: "Best ice cream flavor?",
          mainQuestion: "Best pizza topping?",
          startingPlayerId: "p1",
          startingPlayerName: "Alice",
          hasVoted: false,
          myVoteNoImposters: false,
          myVoteSuspectIds: [],
          playerStatuses: [
            { playerId: "p1", playerName: "Alice", seatIndex: 0, ready: true, skipped: false, answerSubmitted: true, submittedAnswer: "Pepperoni", hasVoted: false },
            { playerId: "p2", playerName: "Bob", seatIndex: 1, ready: true, skipped: false, answerSubmitted: true, submittedAnswer: "Rocky Road", hasVoted: false }
          ]
        }
      }
    }
  });
  assert.ok(qrVotingHtml.includes("Best pizza topping?"));
  assert.ok(qrVotingHtml.includes("Pepperoni"));
  assert.ok(qrVotingHtml.includes("Rocky Road"));
});
