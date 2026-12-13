import assert from "node:assert/strict";
import test from "node:test";
import {
  applyRoomCommand,
  createInitialRoomState,
  joinOrReconnectSeat,
  projectRoomForSeat
} from "../src/room-engine.js";
import { computeJustOneTierTitle } from "../src/just-one-rules.js";

test("Just One room enforces guesser secrecy, 3-player 2-clue rule, and duplicate auto-cancel", () => {
  const room = createInitialRoomState({
    roomCode: "MINT",
    gameType: "just_one",
    hostName: "Alice"
  });
  const hostToken = room.hostToken;
  room.seats[0].connected = true;

  const bob = joinOrReconnectSeat(room, { name: "Bob" }).seat;
  const carol = joinOrReconnectSeat(room, { name: "Carol" }).seat;

  assert.equal(room.seats.length, 3);

  const sampleWords = Array.from({ length: 12 }, (_, i) => ({
    id: `w_${i}`,
    category: "Everyday",
    word: ["Guitar", "Lantern", "Glacier", "Popcorn", "Compass", "Volcano", "Anchor", "Feather", "Cactus", "Marble", "Violin", "Whisper"][i]
  }));

  applyRoomCommand(room, hostToken, {
    type: "START_JUST_ONE",
    deckLengthMode: "CLASSIC_13",
    words: sampleWords
  });

  // Game immediately assigns a random mystery word and enters WRITE_CLUES
  assert.equal(room.justOne.phase, "WRITE_CLUES");

  const guesserView = projectRoomForSeat(room, room.hostPlayerId);
  const bobView = projectRoomForSeat(room, bob.playerId);

  // Critical anti-cheat check: Guesser MUST NOT receive mysteryWord
  assert.equal(guesserView.justOne.isGuesser, true);
  assert.equal(guesserView.justOne.mysteryWord, null);
  assert.equal(guesserView.justOne.cluesPerWriter, 2);

  // Writers DO receive the auto-assigned mystery word
  assert.equal(bobView.justOne.isGuesser, false);
  assert.ok(typeof bobView.justOne.mysteryWord === "string" && bobView.justOne.mysteryWord.length > 0);

  // Rejects multi-word, acronyms, and hyphenated clues with rule reminders
  assert.throws(
    () => applyRoomCommand(room, bob.playerToken, { type: "JO_SUBMIT_CLUES", clues: ["two words", "Acoustic"] }),
    /Not allowed:.*1-word/i
  );
  assert.throws(
    () => applyRoomCommand(room, bob.playerToken, { type: "JO_SUBMIT_CLUES", clues: ["NASA", "Acoustic"] }),
    /Not allowed:.*Acronyms/i
  );
  assert.throws(
    () => applyRoomCommand(room, bob.playerToken, { type: "JO_SUBMIT_CLUES", clues: ["fast-food", "Acoustic"] }),
    /Not allowed:.*Hyphenated/i
  );

  // Submit matching clue ("Strings" vs "String") across writers -> auto-canceled
  applyRoomCommand(room, bob.playerToken, { type: "JO_SUBMIT_CLUES", clues: ["Strings", "Acoustic"] });
  assert.equal(room.justOne.phase, "WRITE_CLUES");

  applyRoomCommand(room, carol.playerToken, { type: "JO_SUBMIT_CLUES", clues: ["String", "Wood"] });
  assert.equal(room.justOne.phase, "REVIEW_CLUES");

  const guesserInReview = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(guesserInReview.justOne.reviewClues.length, 0);
  assert.equal(guesserInReview.justOne.mysteryWord, null);

  // Active Guesser (even if Host) MUST NOT be able to toggle clues
  const bobViewInReview = projectRoomForSeat(room, bob.playerId);
  assert.equal(bobViewInReview.justOne.reviewClues.length, 4);
  const firstClue = bobViewInReview.justOne.reviewClues[0];
  assert.throws(
    () => applyRoomCommand(room, hostToken, { type: "JO_TOGGLE_CLUE", clueId: firstClue.id }),
    /Guesser cannot review or toggle clues/
  );

  // Non-host writer (Bob) CAN toggle a clue and reveal surviving clues to Guesser (Alice)
  const stringClue = bobViewInReview.justOne.reviewClues.find((c) => c.rawText === "Strings");
  assert.ok(stringClue && stringClue.isCanceled);
  applyRoomCommand(room, bob.playerToken, { type: "JO_TOGGLE_CLUE", clueId: stringClue.id });
  const afterToggle = projectRoomForSeat(room, bob.playerId);
  assert.equal(afterToggle.justOne.reviewClues.find((c) => c.id === stringClue.id).isCanceled, false);

  // Restore it back to canceled before confirming
  applyRoomCommand(room, bob.playerToken, { type: "JO_TOGGLE_CLUE", clueId: stringClue.id });
  applyRoomCommand(room, bob.playerToken, { type: "JO_CONFIRM_CLUES" });
  const guesserSeeingClues = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(guesserSeeingClues.justOne.reviewClues.length, 0);
  assert.deepEqual(guesserSeeingClues.justOne.survivingClues, ["Acoustic", "Wood"]);
  assert.deepEqual(
    guesserSeeingClues.justOne.survivingClueDetails.map((c) => ({ writerName: c.writerName, rawText: c.rawText })),
    [
      { writerName: "Bob", rawText: "Acoustic" },
      { writerName: "Carol", rawText: "Wood" }
    ]
  );
  assert.equal(guesserSeeingClues.justOne.mysteryWord, null);

  // Non-guessers keep the full list (including canceled clues) during GUESS_WORD
  const bobSeeingAllClues = projectRoomForSeat(room, bob.playerId);
  assert.equal(bobSeeingAllClues.justOne.reviewClues.length, 4);
  assert.deepEqual(bobSeeingAllClues.justOne.survivingClues, ["Acoustic", "Wood"]);
  assert.equal(bobSeeingAllClues.justOne.reviewClues.filter((c) => c.isCanceled).length, 2);

  applyRoomCommand(room, hostToken, { type: "JO_RECORD_OUTCOME", outcome: "CORRECT" });
  const afterOutcome = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(afterOutcome.justOne.wonCount, 1);
  assert.equal(afterOutcome.justOne.deckRemaining, 12);
  assert.ok(afterOutcome.justOne.mysteryWord !== null);
  assert.equal(afterOutcome.justOne.reviewClues.length, 4);

  // Next card automatically rotates to Bob as Guesser and goes straight into WRITE_CLUES
  applyRoomCommand(room, hostToken, { type: "JO_NEXT_CARD" });
  assert.equal(room.justOne.phase, "WRITE_CLUES");
  const bobCard2 = projectRoomForSeat(room, bob.playerId);
  const aliceCard2 = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(bobCard2.justOne.isGuesser, true);
  assert.equal(bobCard2.justOne.mysteryWord, null);
  assert.equal(aliceCard2.justOne.isGuesser, false);
  assert.ok(typeof aliceCard2.justOne.mysteryWord === "string" && aliceCard2.justOne.mysteryWord.length > 0);

  assert.equal(computeJustOneTierTitle(13, 13), "Perfect score! Can you do it again?");
  assert.equal(computeJustOneTierTitle(12, 13), "Incredible! Your friends must be impressed?");
  assert.equal(computeJustOneTierTitle(11, 13), "Awesome! That's a score worth celebrating!");
  assert.equal(computeJustOneTierTitle(9, 13), "Wow, not bad at all!");
  assert.equal(computeJustOneTierTitle(7, 13), "You're in the average. Can you do better?");
  assert.equal(computeJustOneTierTitle(5, 13), "That's a good start. Try again!");
  assert.equal(computeJustOneTierTitle(2, 13), "Try again, and again, and again.");
});

test("Act Your Age room protects secret age/hands, enforces circle Q&A order, and scores turns", () => {
  const room = createInitialRoomState({
    roomCode: "SAGE",
    gameType: "act_your_age",
    hostName: "Alice"
  });
  const hostToken = room.hostToken;
  room.seats[0].connected = true;
  const bob = joinOrReconnectSeat(room, { name: "Bob" }).seat;
  const carol = joinOrReconnectSeat(room, { name: "Carol" }).seat;

  const cards = Array.from({ length: 25 }, (_, i) => ({
    id: `q_${i}`,
    category: "Life",
    question: `Question prompt #${i + 1}?`
  }));

  applyRoomCommand(room, hostToken, {
    type: "START_ACT_YOUR_AGE",
    rotations: 1,
    cards
  });

  // Turn 0: Alice is Actor, Bob & Carol are Guessers
  const aliceView = projectRoomForSeat(room, room.hostPlayerId);
  const bobView = projectRoomForSeat(room, bob.playerId);
  const carolView = projectRoomForSeat(room, carol.playerId);

  assert.equal(aliceView.actYourAge.isActor, true);
  assert.ok(Number.isInteger(aliceView.actYourAge.secretAge));
  assert.equal(bobView.actYourAge.isActor, false);
  assert.equal(bobView.actYourAge.secretAge, null);
  assert.equal(bobView.actYourAge.myHand.length, 5);
  assert.equal(carolView.actYourAge.myHand.length, 5);

  // Carol submits out of seating order before Bob
  const carolChosen = carolView.actYourAge.myHand[1];
  const bobChosen = bobView.actYourAge.myHand[0];
  applyRoomCommand(room, carol.playerToken, { type: "AYA_SUBMIT_QUESTION", cardId: carolChosen.id });
  assert.equal(room.actYourAge.phase, "PICK_QUESTIONS");

  applyRoomCommand(room, bob.playerToken, { type: "AYA_SUBMIT_QUESTION", cardId: bobChosen.id });
  assert.equal(room.actYourAge.phase, "QUESTION_READOUT");

  // Questions MUST be ordered clockwise starting after Actor (Bob then Carol)
  const bobReadout = projectRoomForSeat(room, bob.playerId);
  assert.deepEqual(
    bobReadout.actYourAge.askedQuestionsThisTurn.map((q) => q.guesserName),
    ["Bob", "Carol"]
  );
  assert.equal(bobReadout.actYourAge.askedQuestionsThisTurn[0].isMine, true);
  assert.equal(bobReadout.actYourAge.askedQuestionsThisTurn[1].isMine, false);
  assert.equal(bobReadout.actYourAge.myHand.length, 5);
  assert.ok(bobReadout.actYourAge.myNewCardId !== null);

  applyRoomCommand(room, hostToken, { type: "AYA_START_GUESSING" });
  assert.equal(room.actYourAge.phase, "SUBMIT_GUESSES");

  // Secret age exact hit by Bob awards Bob +1 AND Actor Alice +1
  const secretAge = room.actYourAge.currentSecretAge;
  const wrongAge = secretAge === 50 ? 20 : 50;
  applyRoomCommand(room, bob.playerToken, { type: "AYA_SUBMIT_GUESS", age: secretAge });
  assert.equal(projectRoomForSeat(room, carol.playerId).actYourAge.phase, "SUBMIT_GUESSES");

  applyRoomCommand(room, carol.playerToken, { type: "AYA_SUBMIT_GUESS", age: wrongAge });
  const resultsView = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(resultsView.actYourAge.phase, "TURN_RESULTS");
  assert.equal(resultsView.actYourAge.lastTurnResult.exactMatchAwardedToActor, true);

  const scores = Object.fromEntries(resultsView.actYourAge.leaderboard.map((p) => [p.name, p.score]));
  assert.equal(scores.Alice, 1);
  assert.equal(scores.Bob, 1);
  assert.equal(scores.Carol, 0);
});

test("Herd Mentality room handles grouping, host merge/split, Pink Cow transfer, win block, and tiebreaker", () => {
  const room = createInitialRoomState({
    roomCode: "MOOO",
    gameType: "herd_mentality",
    hostName: "Alice"
  });
  const hostToken = room.hostToken;
  room.seats[0].connected = true;
  const bob = joinOrReconnectSeat(room, { name: "Bob" }).seat;
  const carol = joinOrReconnectSeat(room, { name: "Carol" }).seat;

  const questions = Array.from({ length: 10 }, (_, i) => ({
    id: `hm_${i}`,
    category: "Herd Mentality",
    question: `Consensus prompt #${i + 1}?`
  }));

  applyRoomCommand(room, hostToken, {
    type: "START_HERD_MENTALITY",
    winTargetCows: 8,
    questions
  });
  assert.equal(room.herdMentality.phase, "WRITE_ANSWERS");
  assert.equal(room.herdMentality.roundNumber, 1);

  // Force to review throws if fewer than 2 answers submitted
  applyRoomCommand(room, hostToken, { type: "HM_SUBMIT_ANSWER", answer: "Pepperoni" });
  assert.throws(
    () => applyRoomCommand(room, hostToken, { type: "HM_FORCE_TO_REVIEW" }),
    /Wait for at least 2 players/i
  );

  // Force to review works once 2+ answers submitted, then also test normal auto-advance on all submitted
  applyRoomCommand(room, bob.playerToken, { type: "HM_SUBMIT_ANSWER", answer: "pepperoni" });
  applyRoomCommand(room, carol.playerToken, { type: "HM_SUBMIT_ANSWER", answer: "Pineapple" });
  assert.equal(room.herdMentality.phase, "REVIEW_ANSWERS");

  // Auto-grouped into 2 groups: Pepperoni (2) & Pineapple (1)
  const reviewHost = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(reviewHost.herdMentality.answerGroups.length, 2);
  assert.equal(reviewHost.herdMentality.liveEvaluation.pinkCowRecipientId, carol.playerId);

  // Split Pepperoni group -> 3 groups (majority disappears, 3 solos -> no pink cow recipient)
  const pepperoniGroup = reviewHost.herdMentality.answerGroups.find((g) => g.members.length === 2);
  applyRoomCommand(room, hostToken, {
    type: "HM_SPLIT_ANSWER",
    groupId: pepperoniGroup.groupId,
    playerId: bob.playerId
  });
  const afterSplit = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(afterSplit.herdMentality.answerGroups.length, 3);
  assert.equal(afterSplit.herdMentality.liveEvaluation.allUnique, true);
  assert.equal(afterSplit.herdMentality.liveEvaluation.pinkCowRecipientId, null);

  // Host merges Alice and Bob back together
  const aliceGroup = afterSplit.herdMentality.answerGroups.find((g) =>
    g.members.some((m) => m.playerId === room.hostPlayerId)
  );
  const bobGroup = afterSplit.herdMentality.answerGroups.find((g) =>
    g.members.some((m) => m.playerId === bob.playerId)
  );
  applyRoomCommand(room, hostToken, {
    type: "HM_MERGE_GROUPS",
    sourceGroupId: bobGroup.groupId,
    targetGroupId: aliceGroup.groupId
  });
  const afterMerge = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(afterMerge.herdMentality.answerGroups.length, 2);
  assert.equal(afterMerge.herdMentality.liveEvaluation.pinkCowRecipientId, carol.playerId);

  // Confirm Round -> Alice & Bob earn 1 cow; Carol gets Pink Cow
  applyRoomCommand(room, hostToken, { type: "HM_CONFIRM_ROUND" });
  assert.equal(room.herdMentality.phase, "ROUND_RESULTS");
  const carolView = projectRoomForSeat(room, carol.playerId);
  const bobView = projectRoomForSeat(room, bob.playerId);
  assert.equal(carolView.herdMentality.isMePinkCowHolder, true);
  assert.equal(bobView.herdMentality.isMePinkCowHolder, false);
  assert.equal(bobView.herdMentality.pinkCowHolderName, "Carol");

  // Advance to Round 2
  applyRoomCommand(room, hostToken, { type: "HM_NEXT_ROUND" });
  assert.equal(room.herdMentality.phase, "WRITE_ANSWERS");
  assert.equal(room.herdMentality.roundNumber, 2);

  // Simulate sudden death & win-blocker: set Alice=7, Bob=7, Carol=7 (Carol holds Pink Cow)
  room.herdMentality.players = room.herdMentality.players.map((p) => ({ ...p, cows: 7 }));
  // Alice & Bob submit "Tacos", Carol submits "Tacos" -> all match? Let's make Carol solo "Salad" -> Carol keeps Pink Cow and Alice+Bob hit 8!
  applyRoomCommand(room, hostToken, { type: "HM_SUBMIT_ANSWER", answer: "Tacos" });
  applyRoomCommand(room, bob.playerToken, { type: "HM_SUBMIT_ANSWER", answer: "Tacos" });
  applyRoomCommand(room, carol.playerToken, { type: "HM_SUBMIT_ANSWER", answer: "Salad" });
  applyRoomCommand(room, hostToken, { type: "HM_CONFIRM_ROUND" });
  // Alice & Bob both at 8 without Pink Cow -> Sudden death bumps winTargetCows to 9!
  assert.equal(room.herdMentality.phase, "ROUND_RESULTS");
  assert.equal(room.herdMentality.winTargetCows, 9);
  assert.equal(room.herdMentality.winnerPlayerId, null);

  // Next round: Alice & Carol match "Coffee", Bob submits solo "Tea" -> Pink Cow moves to Bob, Carol stays 7, Alice hits 9 and wins!
  applyRoomCommand(room, hostToken, { type: "HM_NEXT_ROUND" });
  applyRoomCommand(room, hostToken, { type: "HM_SUBMIT_ANSWER", answer: "Coffee" });
  applyRoomCommand(room, carol.playerToken, { type: "HM_SUBMIT_ANSWER", answer: "Coffee" });
  applyRoomCommand(room, bob.playerToken, { type: "HM_SUBMIT_ANSWER", answer: "Tea" });
  applyRoomCommand(room, hostToken, { type: "HM_CONFIRM_ROUND" });
  assert.equal(room.herdMentality.phase, "GAME_OVER");
  assert.equal(room.herdMentality.winnerPlayerId, room.hostPlayerId);
});

test("Blank Slate room enforces 1-word rules, supports merge/split, awards +3/+1/0, and handles tiebreaker", () => {
  const room = createInitialRoomState({
    roomCode: "SLTE",
    gameType: "blank_slate",
    hostName: "Alice"
  });
  const hostToken = room.hostToken;
  room.seats[0].connected = true;
  const bob = joinOrReconnectSeat(room, { name: "Bob" }).seat;
  const carol = joinOrReconnectSeat(room, { name: "Carol" }).seat;
  const dan = joinOrReconnectSeat(room, { name: "Dan" }).seat;

  const cues = Array.from({ length: 8 }, (_, i) => ({
    id: `bs_${i}`,
    category: "Blank Slate",
    cue: `Morning ______ #${i + 1}`
  }));

  applyRoomCommand(room, hostToken, {
    type: "START_BLANK_SLATE",
    winTargetPoints: 25,
    cues
  });
  assert.equal(room.blankSlate.phase, "WRITE_ANSWERS");
  assert.equal(room.blankSlate.roundNumber, 1);
  assert.equal(room.blankSlate.winTargetPoints, 25);

  // Rejects multi-word, single letter, and repeating cue word
  assert.throws(
    () => applyRoomCommand(room, hostToken, { type: "BS_SUBMIT_ANSWER", answer: "two words" }),
    /1 word/i
  );
  assert.throws(
    () => applyRoomCommand(room, hostToken, { type: "BS_SUBMIT_ANSWER", answer: "A" }),
    /single letter/i
  );
  assert.throws(
    () => applyRoomCommand(room, hostToken, { type: "BS_SUBMIT_ANSWER", answer: "Morning" }),
    /cue card/i
  );

  // Force to review requires >= 2 submitted answers
  applyRoomCommand(room, hostToken, { type: "BS_SUBMIT_ANSWER", answer: "Coffee" });
  assert.throws(
    () => applyRoomCommand(room, hostToken, { type: "BS_FORCE_TO_REVIEW" }),
    /at least 2 players/i
  );

  applyRoomCommand(room, bob.playerToken, { type: "BS_SUBMIT_ANSWER", answer: "coffees" });
  applyRoomCommand(room, carol.playerToken, { type: "BS_SUBMIT_ANSWER", answer: "Espresso" });
  applyRoomCommand(room, dan.playerToken, { type: "BS_SUBMIT_ANSWER", answer: "Toast" });
  assert.equal(room.blankSlate.phase, "REVIEW_ANSWERS");

  // Coffee/coffees auto-grouped into exact pair (+3), Espresso & Toast solo (0)
  const reviewHost = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(reviewHost.blankSlate.answerGroups.length, 3);
  const coffeeGroup = reviewHost.blankSlate.answerGroups.find((g) => g.members.length === 2);
  assert.equal(coffeeGroup.pointsEach, 3);

  // Host merges Espresso with Coffee -> becomes crowd of 3 (+1)
  const espressoGroup = reviewHost.blankSlate.answerGroups.find((g) =>
    g.members.some((m) => m.playerId === carol.playerId)
  );
  applyRoomCommand(room, hostToken, {
    type: "BS_MERGE_GROUPS",
    sourceGroupId: espressoGroup.groupId,
    targetGroupId: coffeeGroup.groupId
  });
  const afterMerge = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(afterMerge.blankSlate.answerGroups.length, 2);
  const crowdGroup = afterMerge.blankSlate.answerGroups.find((g) => g.members.length === 3);
  assert.equal(crowdGroup.pointsEach, 1);

  // Host splits Carol back out -> Coffee/coffees returns to exact pair (+3)
  applyRoomCommand(room, hostToken, {
    type: "BS_SPLIT_ANSWER",
    groupId: crowdGroup.groupId,
    playerId: carol.playerId
  });
  applyRoomCommand(room, hostToken, { type: "BS_CONFIRM_ROUND" });
  assert.equal(room.blankSlate.phase, "ROUND_RESULTS");
  const scoresAfterR1 = Object.fromEntries(
    projectRoomForSeat(room, room.hostPlayerId).blankSlate.players.map((p) => [p.name, p.score])
  );
  assert.equal(scoresAfterR1.Alice, 3);
  assert.equal(scoresAfterR1.Bob, 3);
  assert.equal(scoresAfterR1.Carol, 0);
  assert.equal(scoresAfterR1.Dan, 0);

  // Next round + sudden death tiebreaker at 25+
  applyRoomCommand(room, hostToken, { type: "BS_NEXT_ROUND" });
  assert.equal(room.blankSlate.phase, "WRITE_ANSWERS");
  assert.equal(room.blankSlate.roundNumber, 2);
  room.blankSlate.players = room.blankSlate.players.map((p) =>
    p.id === room.hostPlayerId || p.id === bob.playerId ? { ...p, score: 22 } : p
  );
  applyRoomCommand(room, hostToken, { type: "BS_SUBMIT_ANSWER", answer: "Cream" });
  applyRoomCommand(room, bob.playerToken, { type: "BS_SUBMIT_ANSWER", answer: "Cream" });
  applyRoomCommand(room, carol.playerToken, { type: "BS_SUBMIT_ANSWER", answer: "Sugar" });
  applyRoomCommand(room, dan.playerToken, { type: "BS_SUBMIT_ANSWER", answer: "Bread" });
  applyRoomCommand(room, hostToken, { type: "BS_CONFIRM_ROUND" });
  assert.equal(room.blankSlate.phase, "ROUND_RESULTS");
  assert.equal(room.blankSlate.winTargetPoints, 26);

  // Round 3: Alice pairs with Carol -> Alice hits 28 and wins outright!
  applyRoomCommand(room, hostToken, { type: "BS_NEXT_ROUND" });
  applyRoomCommand(room, hostToken, { type: "BS_SUBMIT_ANSWER", answer: "Butter" });
  applyRoomCommand(room, carol.playerToken, { type: "BS_SUBMIT_ANSWER", answer: "Butter" });
  applyRoomCommand(room, bob.playerToken, { type: "BS_SUBMIT_ANSWER", answer: "Jam" });
  applyRoomCommand(room, dan.playerToken, { type: "BS_SUBMIT_ANSWER", answer: "Honey" });
  applyRoomCommand(room, hostToken, { type: "BS_CONFIRM_ROUND" });
  assert.equal(room.blankSlate.phase, "GAME_OVER");
  assert.equal(room.blankSlate.winnerPlayerId, room.hostPlayerId);
});

test("Just One rejects clues containing or contained within the mystery word", () => {
  const room = createInitialRoomState({
    roomCode: "SNOW",
    gameType: "just_one",
    hostName: "Alice"
  });
  const hostToken = room.hostToken;
  room.seats[0].connected = true;
  const bob = joinOrReconnectSeat(room, { name: "Bob" }).seat;
  const carol = joinOrReconnectSeat(room, { name: "Carol" }).seat;

  const snowDeck = Array.from({ length: 10 }, (_, i) => ({
    id: `snow_${i}`,
    category: "Winter",
    word: "Snowman"
  }));
  applyRoomCommand(room, hostToken, {
    type: "START_JUST_ONE",
    deckLengthMode: "CLASSIC_13",
    words: snowDeck
  });

  // Guesser is Alice (seat 0). Bob & Carol are writers with mystery word "Snowman".
  assert.throws(
    () => applyRoomCommand(room, bob.playerToken, { type: "JO_SUBMIT_CLUES", clues: ["Snow", "Winter"] }),
    /cannot contain or be part of the mystery word/i
  );
  assert.throws(
    () => applyRoomCommand(room, carol.playerToken, { type: "JO_SUBMIT_CLUES", clues: ["Snowman", "Frosty"] }),
    /cannot contain or be part of the mystery word/i
  );

  // Also test shorter mystery word inside longer clues: "Snow" vs "Snowman" & "Snowy"
  room.justOne.currentCard.words[room.justOne.currentCard.chosenIndex].word = "Snow";
  assert.throws(
    () => applyRoomCommand(room, bob.playerToken, { type: "JO_SUBMIT_CLUES", clues: ["Snowman", "Winter"] }),
    /cannot contain or be part of the mystery word/i
  );
  assert.throws(
    () => applyRoomCommand(room, carol.playerToken, { type: "JO_SUBMIT_CLUES", clues: ["Snowy", "Winter"] }),
    /cannot contain or be part of the mystery word/i
  );

  // Valid clues still succeed
  applyRoomCommand(room, bob.playerToken, { type: "JO_SUBMIT_CLUES", clues: ["Frosty", "Winter"] });
  assert.equal(room.justOne.writerStatuses.find((w) => w.playerId === bob.playerId).cluesSubmitted, true);
});

test("SWITCH_GAME preserves room code, seats, and tokens while resetting game state", () => {
  const room = createInitialRoomState({
    roomCode: "SWCH",
    gameType: "just_one",
    hostName: "Alice"
  });
  const hostToken = room.hostToken;
  room.seats[0].connected = true;
  const bob = joinOrReconnectSeat(room, { name: "Bob" }).seat;
  const carol = joinOrReconnectSeat(room, { name: "Carol" }).seat;

  const sampleWords = Array.from({ length: 10 }, (_, i) => ({
    id: `w_${i}`,
    category: "Everyday",
    word: `Word${i}`
  }));
  applyRoomCommand(room, hostToken, {
    type: "START_JUST_ONE",
    deckLengthMode: "CLASSIC_13",
    words: sampleWords
  });
  assert.equal(room.status, "PLAYING");
  assert.ok(room.justOne !== null);

  // Non-host cannot switch game
  assert.throws(
    () => applyRoomCommand(room, bob.playerToken, { type: "SWITCH_GAME", gameType: "imposter" }),
    /Only the room Host/i
  );

  // Host switches from Just One to Imposter
  applyRoomCommand(room, hostToken, { type: "SWITCH_GAME", gameType: "imposter" });
  assert.equal(room.roomCode, "SWCH");
  assert.equal(room.gameType, "imposter");
  assert.equal(room.status, "LOBBY");
  assert.equal(room.justOne, null);
  assert.deepEqual(
    room.seats.map((s) => ({ id: s.playerId, name: s.playerName, tok: s.playerToken })),
    [
      { id: room.hostPlayerId, name: "Alice", tok: hostToken },
      { id: bob.playerId, name: "Bob", tok: bob.playerToken },
      { id: carol.playerId, name: "Carol", tok: carol.playerToken }
    ]
  );

  // Switch across blank_slate, herd_mentality, act_your_age
  for (const nextType of ["blank_slate", "herd_mentality", "act_your_age", "just_one"]) {
    applyRoomCommand(room, hostToken, { type: "SWITCH_GAME", gameType: nextType });
    assert.equal(room.gameType, nextType);
    assert.equal(room.status, "LOBBY");
  }
});

test("Imposter QR room protects roles/words/questions, runs voting, and supports Words & Questions modes", () => {
  const room = createInitialRoomState({
    roomCode: "SUSY",
    gameType: "imposter",
    hostName: "Alice"
  });
  const hostToken = room.hostToken;
  room.seats[0].connected = true;
  const bob = joinOrReconnectSeat(room, { name: "Bob" }).seat;
  const carol = joinOrReconnectSeat(room, { name: "Carol" }).seat;

  // Deterministic RNG picks first entry or deterministic shuffle
  const fixedRng = () => 0.1;

  // 1) Words Mode
  applyRoomCommand(
    room,
    hostToken,
    {
      type: "START_IMPOSTER",
      mode: "WORDS",
      imposterCountOption: 1,
      isRandomImposterCount: false,
      discussionSeconds: 90,
      prompts: [
        { id: "imp_w_1", category: "Food", word: "Tiramisu" },
        { id: "imp_w_2", category: "Space", word: "Comet" }
      ]
    },
    fixedRng
  );

  assert.equal(room.status, "PLAYING");
  assert.equal(room.imposter.phase, "ROLE_VIEW");
  assert.equal(room.imposter.imposterIds.length, 1);

  const impId = room.imposter.imposterIds[0];
  const crewSeat = room.seats.find((s) => s.playerId !== impId);
  const impSeat = room.seats.find((s) => s.playerId === impId);

  const crewView = projectRoomForSeat(room, crewSeat.playerId);
  const impView = projectRoomForSeat(room, impSeat.playerId);

  assert.equal(crewView.imposter.isMeImposter, false);
  assert.ok(typeof crewView.imposter.myWord === "string" && crewView.imposter.myWord.length > 0);
  assert.equal(crewView.imposter.secretWord, null);

  // Critical anti-cheat check: Imposter MUST NOT see myWord or secretWord before RESULTS
  assert.equal(impView.imposter.isMeImposter, true);
  assert.equal(impView.imposter.myWord, null);
  assert.equal(impView.imposter.secretWord, null);

  // All 3 mark ready -> auto-advances to DISCUSSION
  applyRoomCommand(room, hostToken, { type: "IMP_MARK_READY", ready: true });
  applyRoomCommand(room, bob.playerToken, { type: "IMP_MARK_READY", ready: true });
  applyRoomCommand(room, carol.playerToken, { type: "IMP_MARK_READY", ready: true });
  assert.equal(room.imposter.phase, "DISCUSSION");

  const prevStarter = room.imposter.startingPlayerId;
  applyRoomCommand(room, hostToken, { type: "IMP_REROLL_STARTER" }, () => 0.9);
  assert.notEqual(room.imposter.startingPlayerId, prevStarter);

  // Voting: everyone votes for impId -> Crew Victory
  applyRoomCommand(room, hostToken, { type: "IMP_START_VOTING" });
  assert.equal(room.imposter.phase, "VOTING");
  applyRoomCommand(room, hostToken, { type: "IMP_CAST_VOTE", suspectIds: [impId], noImposters: false });
  applyRoomCommand(room, bob.playerToken, { type: "IMP_CAST_VOTE", suspectIds: [impId], noImposters: false });
  applyRoomCommand(room, carol.playerToken, { type: "IMP_CAST_VOTE", suspectIds: [impId], noImposters: false });

  assert.equal(room.imposter.phase, "RESULTS");
  const resultsView = projectRoomForSeat(room, hostToken ? room.hostPlayerId : impSeat.playerId);
  assert.equal(resultsView.imposter.results.crewWon, true);
  assert.ok(resultsView.imposter.secretWord !== null);
  assert.equal(
    resultsView.imposter.playerStatuses.find((p) => p.playerId === impId).isImposter,
    true
  );

  // 2) Questions Mode (Imposter doesn't know their role!)
  applyRoomCommand(
    room,
    hostToken,
    {
      type: "START_IMPOSTER",
      mode: "QUESTIONS",
      imposterCountOption: 1,
      isRandomImposterCount: false,
      discussionSeconds: 0,
      prompts: [
        {
          id: "imp_q_1",
          category: "Habits",
          mainQuestion: "How many cups of coffee do you drink daily?",
          imposterQuestion: "How many hours do you sleep each night?"
        }
      ]
    },
    fixedRng
  );

  const qImpId = room.imposter.imposterIds[0];
  const qCrewSeat = room.seats.find((s) => s.playerId !== qImpId);
  const qImpSeat = room.seats.find((s) => s.playerId === qImpId);

  const qCrewView = projectRoomForSeat(room, qCrewSeat.playerId);
  const qImpView = projectRoomForSeat(room, qImpSeat.playerId);
  assert.equal(qCrewView.imposter.isMeImposter, null);
  assert.equal(qImpView.imposter.isMeImposter, null);
  assert.equal(qCrewView.imposter.myQuestion, "How many cups of coffee do you drink daily?");
  assert.equal(qImpView.imposter.myQuestion, "How many hours do you sleep each night?");
  assert.equal(qImpView.imposter.mainQuestion, null);

  // Submit secret answers -> DISCUSSION
  applyRoomCommand(room, hostToken, { type: "IMP_SUBMIT_ANSWER", answer: "2" });
  applyRoomCommand(room, bob.playerToken, { type: "IMP_SUBMIT_ANSWER", answer: "8" });
  applyRoomCommand(room, carol.playerToken, { type: "IMP_SUBMIT_ANSWER", answer: "1" });
  assert.equal(room.imposter.phase, "DISCUSSION");

  // Group question hidden until Host toggles it on
  assert.equal(projectRoomForSeat(room, qImpSeat.playerId).imposter.mainQuestion, null);
  applyRoomCommand(room, hostToken, { type: "IMP_TOGGLE_MAIN_QUESTION" });
  assert.equal(
    projectRoomForSeat(room, qImpSeat.playerId).imposter.mainQuestion,
    "How many cups of coffee do you drink daily?"
  );

  // Wrong vote -> Imposter Escaped!
  applyRoomCommand(room, hostToken, { type: "IMP_START_VOTING" });
  applyRoomCommand(room, hostToken, { type: "IMP_CAST_VOTE", suspectIds: [qCrewSeat.playerId], noImposters: false });
  applyRoomCommand(room, bob.playerToken, { type: "IMP_CAST_VOTE", suspectIds: [qCrewSeat.playerId], noImposters: false });
  applyRoomCommand(room, carol.playerToken, { type: "IMP_CAST_VOTE", suspectIds: [qCrewSeat.playerId], noImposters: false });
  assert.equal(room.imposter.phase, "RESULTS");
  assert.equal(projectRoomForSeat(room, room.hostPlayerId).imposter.results.crewWon, false);
});



