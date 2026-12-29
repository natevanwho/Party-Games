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
  assert.equal(guesserInReview.justOne.hostIsGuesser, true);
  assert.equal(guesserInReview.justOne.canReviewClues, false);
  assert.equal(bobViewInReview.justOne.hostIsGuesser, true);
  assert.equal(bobViewInReview.justOne.canReviewClues, true);
  const firstClue = bobViewInReview.justOne.reviewClues[0];
  assert.throws(
    () => applyRoomCommand(room, hostToken, { type: "JO_TOGGLE_CLUE", clueId: firstClue.id }),
    /Guesser cannot review or toggle clues/
  );

  // When Host (Alice) IS the Guesser, teammates (Bob) CAN toggle and confirm clues
  const stringClue = bobViewInReview.justOne.reviewClues.find((c) => c.rawText === "Strings");
  assert.ok(stringClue && stringClue.isCanceled);
  applyRoomCommand(room, bob.playerToken, { type: "JO_TOGGLE_CLUE", clueId: stringClue.id });
  assert.equal(
    projectRoomForSeat(room, bob.playerId).justOne.reviewClues.find((c) => c.id === stringClue.id).isCanceled,
    false
  );
  // Restore canceled state before confirming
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

  // Non-host cannot record outcome or advance card
  assert.throws(
    () => applyRoomCommand(room, bob.playerToken, { type: "JO_RECORD_OUTCOME", outcome: "CORRECT" }),
    /Only the room Host/
  );
  applyRoomCommand(room, hostToken, { type: "JO_RECORD_OUTCOME", outcome: "CORRECT" });
  const afterOutcome = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(afterOutcome.justOne.wonCount, 1);
  assert.equal(afterOutcome.justOne.deckRemaining, 12);
  assert.ok(afterOutcome.justOne.mysteryWord !== null);
  assert.equal(afterOutcome.justOne.reviewClues.length, 4);

  assert.throws(
    () => applyRoomCommand(room, bob.playerToken, { type: "JO_NEXT_CARD" }),
    /Only the room Host/
  );

  // Next card automatically rotates to Bob as Guesser and goes straight into WRITE_CLUES
  applyRoomCommand(room, hostToken, { type: "JO_NEXT_CARD" });
  assert.equal(room.justOne.phase, "WRITE_CLUES");
  const bobCard2 = projectRoomForSeat(room, bob.playerId);
  const aliceCard2 = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(bobCard2.justOne.isGuesser, true);
  assert.equal(bobCard2.justOne.mysteryWord, null);
  assert.equal(aliceCard2.justOne.isGuesser, false);
  assert.ok(typeof aliceCard2.justOne.mysteryWord === "string" && aliceCard2.justOne.mysteryWord.length > 0);

  // Card 2: Host (Alice) is now a Writer so Host CAN toggle clues in REVIEW_CLUES
  applyRoomCommand(room, hostToken, { type: "JO_SUBMIT_CLUES", clues: ["Metal", "Bright"] });
  applyRoomCommand(room, carol.playerToken, { type: "JO_SUBMIT_CLUES", clues: ["Metals", "Dark"] });
  assert.equal(room.justOne.phase, "REVIEW_CLUES");
  const aliceReview2 = projectRoomForSeat(room, room.hostPlayerId);
  const carolReview2 = projectRoomForSeat(room, carol.playerId);
  assert.equal(aliceReview2.justOne.hostIsGuesser, false);
  assert.equal(aliceReview2.justOne.canReviewClues, true);
  assert.equal(carolReview2.justOne.hostIsGuesser, false);
  assert.equal(carolReview2.justOne.canReviewClues, false);
  const metalClue = aliceReview2.justOne.reviewClues.find((c) => c.rawText === "Metal");
  assert.ok(metalClue && metalClue.isCanceled);
  // Non-host writer (Carol) MUST NOT be able to toggle or confirm when Host is NOT guessing
  assert.throws(
    () => applyRoomCommand(room, carol.playerToken, { type: "JO_TOGGLE_CLUE", clueId: metalClue.id }),
    /Only the room Host/
  );
  assert.throws(
    () => applyRoomCommand(room, carol.playerToken, { type: "JO_CONFIRM_CLUES" }),
    /Only the room Host/
  );
  applyRoomCommand(room, hostToken, { type: "JO_TOGGLE_CLUE", clueId: metalClue.id });
  assert.equal(
    projectRoomForSeat(room, room.hostPlayerId).justOne.reviewClues.find((c) => c.id === metalClue.id).isCanceled,
    false
  );
  applyRoomCommand(room, hostToken, { type: "JO_TOGGLE_CLUE", clueId: metalClue.id });
  applyRoomCommand(room, hostToken, { type: "JO_CONFIRM_CLUES" });
  assert.equal(room.justOne.phase, "GUESS_WORD");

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

  // Secret age exact hit by Bob awards Bob +2 AND Actor Alice +1
  const secretAge = room.actYourAge.currentSecretAge;
  const wrongAge = secretAge === 50 ? 20 : 50;
  applyRoomCommand(room, bob.playerToken, { type: "AYA_SUBMIT_GUESS", age: secretAge });
  assert.equal(projectRoomForSeat(room, carol.playerId).actYourAge.phase, "SUBMIT_GUESSES");

  applyRoomCommand(room, carol.playerToken, { type: "AYA_SUBMIT_GUESS", age: wrongAge });
  const resultsView = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(resultsView.actYourAge.phase, "TURN_RESULTS");
  assert.equal(resultsView.actYourAge.lastTurnResult.exactMatchAwardedToActor, true);
  assert.equal(resultsView.actYourAge.lastTurnResult.exactMatchCount, 1);

  const scores = Object.fromEntries(resultsView.actYourAge.leaderboard.map((p) => [p.name, p.score]));
  assert.equal(scores.Alice, 1);
  assert.equal(scores.Bob, 2);
  assert.equal(scores.Carol, 0);

  // Host overrides Carol to also hit exact age -> Alice +2, Bob +2, Carol +2 (no double-counting)
  applyRoomCommand(room, hostToken, { type: "AYA_OVERRIDE_GUESS", playerId: carol.playerId, age: secretAge });
  const recalcExact = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(recalcExact.actYourAge.lastTurnResult.exactMatchCount, 2);
  const scores2 = Object.fromEntries(recalcExact.actYourAge.leaderboard.map((p) => [p.name, p.score]));
  assert.equal(scores2.Alice, 2);
  assert.equal(scores2.Bob, 2);
  assert.equal(scores2.Carol, 2);

  // Host overrides both guesses to be >10 years away -> Actor Alice -1, closest guesser +1
  const farClosest = secretAge <= 50 ? secretAge + 12 : secretAge - 12;
  const farOther = secretAge <= 50 ? secretAge + 25 : secretAge - 25;
  applyRoomCommand(room, hostToken, { type: "AYA_OVERRIDE_GUESS", playerId: bob.playerId, age: farClosest });
  applyRoomCommand(room, hostToken, { type: "AYA_OVERRIDE_GUESS", playerId: carol.playerId, age: farOther });
  const recalcPenalty = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(recalcPenalty.actYourAge.lastTurnResult.actorMissedPenalty, true);
  assert.equal(recalcPenalty.actYourAge.lastTurnResult.actorPointsDelta, -1);
  const scores3 = Object.fromEntries(recalcPenalty.actYourAge.leaderboard.map((p) => [p.name, p.score]));
  assert.equal(scores3.Alice, -1);
  assert.equal(scores3.Bob, 1);
  assert.equal(scores3.Carol, 0);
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

test("host can manually skip hard words/questions across all 5 QR room games", () => {
  const fixedRng = () => 0.25;
  const room = createInitialRoomState({ roomCode: "SKIP", gameType: "just_one", hostName: "Alice" }, fixedRng);
  const hostToken = room.hostToken;
  room.seats[0].connected = true;
  const bob = joinOrReconnectSeat(room, { name: "Bob", reclaim: false }, fixedRng).seat;
  const carol = joinOrReconnectSeat(room, { name: "Carol", reclaim: false }, fixedRng).seat;

  // 1) Just One: JO_SKIP_CARD swaps card without changing deckRemaining, guesser, or history
  applyRoomCommand(
    room,
    hostToken,
    {
      type: "START_JUST_ONE",
      deckLengthMode: "CLASSIC_13",
      words: Array.from({ length: 12 }, (_, i) => ({
        id: `jo_${i}`,
        category: "Words",
        word: `Word${i}`
      }))
    },
    fixedRng
  );
  const initialCardWords = room.justOne.currentCard.words.map((w) => w.id);
  const initialRemaining = room.justOne.deckRemaining;
  const initialGuesser = room.justOne.guesserSeatIndex;

  assert.throws(
    () => applyRoomCommand(room, bob.playerToken, { type: "JO_SKIP_CARD" }, fixedRng),
    /Only the room Host/
  );
  applyRoomCommand(room, hostToken, { type: "JO_SKIP_CARD" }, fixedRng);
  assert.equal(room.justOne.phase, "WRITE_CLUES");
  assert.equal(room.justOne.deckRemaining, initialRemaining);
  assert.equal(room.justOne.guesserSeatIndex, initialGuesser);
  assert.notDeepEqual(room.justOne.currentCard.words.map((w) => w.id), initialCardWords);

  // Verify host projection carries history and mysteryWordId for Correct/Wrong/Left counters & persistent skip tracking
  const hostJoView = projectRoomForSeat(room, room.hostPlayerId);
  assert.equal(hostJoView.justOne.deckRemaining, initialRemaining);
  assert.ok(Array.isArray(hostJoView.justOne.history));
  const expectedWord = room.justOne.currentCard.words[room.justOne.currentCard.chosenIndex];
  assert.equal(hostJoView.justOne.mysteryWordId, expectedWord.id);

  // 2) Act Your Age: AYA_SKIP_QUESTION redraws hands in PICK_QUESTIONS and swaps single/all in QUESTION_READOUT
  applyRoomCommand(room, hostToken, { type: "SWITCH_GAME", gameType: "act_your_age" }, fixedRng);
  applyRoomCommand(
    room,
    hostToken,
    {
      type: "START_ACT_YOUR_AGE",
      rotations: 1,
      cards: Array.from({ length: 30 }, (_, i) => ({
        id: `aya_${i}`,
        category: "Fun",
        question: `Question number ${i}?`
      }))
    },
    fixedRng
  );
  const firstTurnActor = room.actYourAge.actorId;
  const bobOldHand = room.actYourAge.handsByPlayerId[bob.playerId].map((c) => c.id);
  assert.throws(
    () => applyRoomCommand(room, bob.playerToken, { type: "AYA_SKIP_QUESTION" }, fixedRng),
    /Only the room Host/
  );
  applyRoomCommand(room, hostToken, { type: "AYA_SKIP_QUESTION" }, fixedRng);
  assert.equal(room.actYourAge.actorId, firstTurnActor);
  assert.equal(room.actYourAge.phase, "PICK_QUESTIONS");
  assert.notDeepEqual(room.actYourAge.handsByPlayerId[bob.playerId].map((c) => c.id), bobOldHand);
  for (const id of bobOldHand) {
    assert.ok(room.actYourAge.skippedCardIds.includes(id), `Expected skipped AYA card ${id}`);
  }

  // Move to readout and swap a single guesser's question
  applyRoomCommand(room, hostToken, { type: "AYA_FORCE_TO_READOUT" }, fixedRng);
  assert.equal(room.actYourAge.phase, "QUESTION_READOUT");
  const targetQ = room.actYourAge.askedQuestionsThisTurn[0];
  const oldQText = targetQ.question;
  const oldQCardId = targetQ.cardId;
  assert.ok(oldQCardId);
  applyRoomCommand(room, hostToken, { type: "AYA_SKIP_QUESTION", guesserId: targetQ.guesserId }, fixedRng);
  const updatedQ = room.actYourAge.askedQuestionsThisTurn.find((q) => q.guesserId === targetQ.guesserId);
  assert.notEqual(updatedQ.question, oldQText);
  assert.ok(room.actYourAge.skippedCardIds.includes(oldQCardId));

  // 3) Herd Mentality: HM_SKIP_QUESTION draws a fresh card keeping roundNumber & scores and skips on reshuffle
  applyRoomCommand(room, hostToken, { type: "SWITCH_GAME", gameType: "herd_mentality" }, fixedRng);
  applyRoomCommand(
    room,
    hostToken,
    {
      type: "START_HERD_MENTALITY",
      questions: [
        { id: "hm_1", category: "Food", question: "Best topping?" },
        { id: "hm_2", category: "Food", question: "Best soup?" }
      ]
    },
    fixedRng
  );
  const hmFirstId = room.herdMentality.currentCard.id;
  const hmFirstQ = room.herdMentality.currentCard.question;
  applyRoomCommand(room, bob.playerToken, { type: "HM_SUBMIT_ANSWER", answer: "Cheese" }, fixedRng);
  assert.throws(
    () => applyRoomCommand(room, bob.playerToken, { type: "HM_SKIP_QUESTION" }, fixedRng),
    /Only the room Host/
  );
  applyRoomCommand(room, hostToken, { type: "HM_SKIP_QUESTION" }, fixedRng);
  assert.equal(room.herdMentality.roundNumber, 1);
  assert.equal(room.herdMentality.phase, "WRITE_ANSWERS");
  assert.equal(Object.keys(room.herdMentality.submittedAnswersByPlayerId).length, 0);
  assert.notEqual(room.herdMentality.currentCard.question, hmFirstQ);
  assert.ok(room.herdMentality.skippedQuestionIds.includes(hmFirstId));
  // Reshuffling/exhausting deck must keep the skipped question excluded when another card remains
  applyRoomCommand(room, hostToken, { type: "HM_SKIP_QUESTION" }, fixedRng);
  assert.equal(room.herdMentality.skippedQuestionIds.length, 2);

  // Verify HM deck reshuffle excludes skipped IDs when non-skipped IDs remain
  applyRoomCommand(
    room,
    hostToken,
    {
      type: "START_HERD_MENTALITY",
      questions: [
        { id: "hm_a", category: "Food", question: "A?" },
        { id: "hm_b", category: "Food", question: "B?" },
        { id: "hm_c", category: "Food", question: "C?" }
      ]
    },
    fixedRng
  );
  const hmSkippedId = room.herdMentality.currentCard.id;
  applyRoomCommand(room, hostToken, { type: "HM_SKIP_QUESTION" }, fixedRng);
  assert.ok(room.herdMentality.skippedQuestionIds.includes(hmSkippedId));
  for (let i = 0; i < 4; i++) {
    applyRoomCommand(room, bob.playerToken, { type: "HM_SUBMIT_ANSWER", answer: "X" }, fixedRng);
    applyRoomCommand(room, carol.playerToken, { type: "HM_SUBMIT_ANSWER", answer: "X" }, fixedRng);
    applyRoomCommand(room, hostToken, { type: "HM_SUBMIT_ANSWER", answer: "X" }, fixedRng);
    applyRoomCommand(room, hostToken, { type: "HM_SCORE_ROUND" }, fixedRng);
    if (room.herdMentality.phase === "SCORE_SUMMARY") {
      applyRoomCommand(room, hostToken, { type: "HM_NEXT_ROUND" }, fixedRng);
    }
    if (room.herdMentality.phase === "WRITE_ANSWERS") {
      assert.notEqual(room.herdMentality.currentCard.id, hmSkippedId);
    }
  }

  // 4) Blank Slate: BS_SKIP_CUE draws a fresh cue keeping roundNumber & scores and skips on reshuffle
  applyRoomCommand(room, hostToken, { type: "SWITCH_GAME", gameType: "blank_slate" }, fixedRng);
  applyRoomCommand(
    room,
    hostToken,
    {
      type: "START_BLANK_SLATE",
      winTargetPoints: 25,
      cues: [
        { id: "bs_1", category: "Classic", cue: "Cream ______" },
        { id: "bs_2", category: "Classic", cue: "______ Cake" },
        { id: "bs_3", category: "Classic", cue: "Hot ______" }
      ]
    },
    fixedRng
  );
  const bsFirstId = room.blankSlate.currentCard.id;
  const bsFirstCue = room.blankSlate.currentCard.cue;
  applyRoomCommand(room, carol.playerToken, { type: "BS_SUBMIT_ANSWER", answer: "Cheese" }, fixedRng);
  assert.throws(
    () => applyRoomCommand(room, carol.playerToken, { type: "BS_SKIP_CUE" }, fixedRng),
    /Only the room Host/
  );
  applyRoomCommand(room, hostToken, { type: "BS_SKIP_CUE" }, fixedRng);
  assert.equal(room.blankSlate.roundNumber, 1);
  assert.equal(room.blankSlate.phase, "WRITE_ANSWERS");
  assert.equal(Object.keys(room.blankSlate.submittedAnswersByPlayerId).length, 0);
  assert.notEqual(room.blankSlate.currentCard.cue, bsFirstCue);
  assert.ok(room.blankSlate.skippedCueIds.includes(bsFirstId));
  for (let i = 0; i < 4; i++) {
    applyRoomCommand(room, hostToken, { type: "BS_SUBMIT_ANSWER", answer: "One" }, fixedRng);
    applyRoomCommand(room, bob.playerToken, { type: "BS_SUBMIT_ANSWER", answer: "Two" }, fixedRng);
    applyRoomCommand(room, carol.playerToken, { type: "BS_SUBMIT_ANSWER", answer: "Three" }, fixedRng);
    if (room.blankSlate.phase === "REVEAL_ANSWERS") {
      applyRoomCommand(room, hostToken, { type: "BS_NEXT_ROUND" }, fixedRng);
    }
    if (room.blankSlate.phase === "WRITE_ANSWERS") {
      assert.notEqual(room.blankSlate.currentCard.id, bsFirstId);
    }
  }

  // 5) Imposter: IMP_SKIP_PROMPT swaps prompt & resets round to ROLE_VIEW keeping roundNumber; host projection includes speaking order & promptId
  applyRoomCommand(room, hostToken, { type: "SWITCH_GAME", gameType: "imposter" }, fixedRng);
  applyRoomCommand(
    room,
    hostToken,
    {
      type: "START_IMPOSTER",
      mode: "WORDS",
      imposterCountOption: 1,
      isRandomImposterCount: false,
      discussionSeconds: 0,
      prompts: [
        { id: "imp_1", category: "Places", word: "Library" },
        { id: "imp_2", category: "Places", word: "Bakery" },
        { id: "imp_3", category: "Places", word: "Museum" }
      ]
    },
    fixedRng
  );
  const firstPromptId = room.imposter.currentPrompt.id;
  applyRoomCommand(room, hostToken, { type: "IMP_START_DISCUSSION" }, fixedRng);
  const hostImpDiscussion = projectRoomForSeat(room, room.hostPlayerId);
  const guestImpDiscussion = projectRoomForSeat(room, bob.playerId);
  assert.ok(hostImpDiscussion.imposter.startingPlayerId);
  assert.equal(hostImpDiscussion.imposter.playerStatuses.length, 3);
  assert.equal(hostImpDiscussion.imposter.promptId, firstPromptId);
  assert.equal(guestImpDiscussion.imposter.promptId, null);

  assert.throws(
    () => applyRoomCommand(room, bob.playerToken, { type: "IMP_SKIP_PROMPT" }, fixedRng),
    /Only the room Host/
  );
  applyRoomCommand(room, hostToken, { type: "IMP_SKIP_PROMPT" }, fixedRng);
  assert.equal(room.imposter.roundNumber, 1);
  assert.equal(room.imposter.phase, "ROLE_VIEW");
  assert.notEqual(room.imposter.currentPrompt.id, firstPromptId);
  assert.ok(room.imposter.skippedPromptIds.includes(firstPromptId));
  assert.ok(room.imposter.usedPromptIds.includes(firstPromptId));

  // Verify subsequent rounds skip the host-skipped prompt even across cycle reshuffles
  for (let i = 0; i < 4; i++) {
    applyRoomCommand(room, hostToken, { type: "IMP_START_DISCUSSION" }, fixedRng);
    applyRoomCommand(room, hostToken, { type: "IMP_START_VOTING" }, fixedRng);
    applyRoomCommand(room, hostToken, { type: "IMP_CAST_VOTE", suspectIds: [], noImposters: true }, fixedRng);
    applyRoomCommand(room, bob.playerToken, { type: "IMP_CAST_VOTE", suspectIds: [], noImposters: true }, fixedRng);
    applyRoomCommand(room, carol.playerToken, { type: "IMP_CAST_VOTE", suspectIds: [], noImposters: true }, fixedRng);
    applyRoomCommand(room, hostToken, { type: "IMP_NEXT_ROUND" }, fixedRng);
    assert.notEqual(room.imposter.currentPrompt.id, firstPromptId);
  }
});

test("Host non-destructive skip-player commands work across all 5 QR room games without removing seats", () => {
  const rng = () => 0.12;

  // 1) Just One: JO_SKIP_GUESSER rotates guesser without removing seat or consuming deck
  const joRoom = createInitialRoomState({ roomCode: "SKJO", gameType: "just_one", hostName: "Alice" });
  const joHost = joRoom.hostToken;
  const joBob = joinOrReconnectSeat(joRoom, { name: "Bob" }).seat;
  joinOrReconnectSeat(joRoom, { name: "Carol" });
  applyRoomCommand(
    joRoom,
    joHost,
    {
      type: "START_JUST_ONE",
      deckLengthMode: "CLASSIC_13",
      words: Array.from({ length: 15 }, (_, i) => ({ id: `jw_${i}`, category: "Fun", word: `Word${i}` }))
    },
    rng
  );
  const deckBefore = joRoom.justOne.deckRemaining;
  const initialGuesserIdx = joRoom.justOne.guesserSeatIndex;
  assert.throws(() => applyRoomCommand(joRoom, joBob.playerToken, { type: "JO_SKIP_GUESSER" }, rng), /Only the room Host/);
  applyRoomCommand(joRoom, joHost, { type: "JO_SKIP_GUESSER" }, rng);
  assert.equal(joRoom.seats.length, 3);
  assert.equal(joRoom.justOne.deckRemaining, deckBefore);
  assert.equal(joRoom.justOne.guesserSeatIndex, (initialGuesserIdx + 1) % 3);

  // 2) Act Your Age: AYA_SKIP_ACTOR and AYA_SKIP_PLAYER
  const ayaRoom = createInitialRoomState({ roomCode: "SKAY", gameType: "act_your_age", hostName: "Alice" });
  const ayaHost = ayaRoom.hostToken;
  const ayaBob = joinOrReconnectSeat(ayaRoom, { name: "Bob" }).seat;
  const ayaCarol = joinOrReconnectSeat(ayaRoom, { name: "Carol" }).seat;
  applyRoomCommand(
    ayaRoom,
    ayaHost,
    {
      type: "START_ACT_YOUR_AGE",
      rotations: 1,
      cards: Array.from({ length: 30 }, (_, i) => ({ id: `ac_${i}`, category: "Life", question: `Q${i}?` }))
    },
    rng
  );
  const firstActorIdx = ayaRoom.actYourAge.actorIndex;
  assert.throws(() => applyRoomCommand(ayaRoom, ayaBob.playerToken, { type: "AYA_SKIP_ACTOR" }, rng), /Only the room Host/);
  applyRoomCommand(ayaRoom, ayaHost, { type: "AYA_SKIP_ACTOR" }, rng);
  assert.equal(ayaRoom.actYourAge.actorIndex, (firstActorIdx + 1) % 3);
  assert.equal(ayaRoom.actYourAge.players.length, 3);
  const activeGuesserId = ayaRoom.actYourAge.guesserOrderIds[0];
  const otherGuesser = ayaRoom.seats.find((s) => s.playerId !== ayaRoom.actYourAge.players[ayaRoom.actYourAge.actorIndex].id && s.playerId !== activeGuesserId);
  assert.throws(() => applyRoomCommand(ayaRoom, ayaCarol.playerToken, { type: "AYA_SKIP_PLAYER", playerId: activeGuesserId }, rng), /Only the room Host/);
  applyRoomCommand(ayaRoom, ayaHost, { type: "AYA_SKIP_PLAYER", playerId: activeGuesserId }, rng);
  const ayaView = projectRoomForSeat(ayaRoom, ayaRoom.hostPlayerId);
  assert.equal(ayaView.actYourAge.questionProgress.find((p) => p.playerId === activeGuesserId).skipped, true);
  // Submitting remaining guesser advances to readout
  const otherCardId = ayaRoom.actYourAge.handsByPlayerId[otherGuesser.playerId][0].id;
  applyRoomCommand(ayaRoom, otherGuesser.playerToken, { type: "AYA_SUBMIT_QUESTION", cardId: otherCardId }, rng);
  assert.equal(ayaRoom.actYourAge.phase, "QUESTION_READOUT");

  // 3) Herd Mentality: HM_SKIP_PLAYER excludes player from Pink Cow & restores next round
  const hmRoom = createInitialRoomState({ roomCode: "SKHM", gameType: "herd_mentality", hostName: "Alice" });
  const hmHost = hmRoom.hostToken;
  const hmBob = joinOrReconnectSeat(hmRoom, { name: "Bob" }).seat;
  const hmCarol = joinOrReconnectSeat(hmRoom, { name: "Carol" }).seat;
  applyRoomCommand(
    hmRoom,
    hmHost,
    {
      type: "START_HERD_MENTALITY",
      winTargetCows: 8,
      questions: Array.from({ length: 6 }, (_, i) => ({ id: `hm_${i}`, category: "Food", question: `Herd Q${i}?` }))
    },
    rng
  );
  applyRoomCommand(hmRoom, hmHost, { type: "HM_SUBMIT_ANSWER", answer: "Pizza" }, rng);
  applyRoomCommand(hmRoom, hmBob.playerToken, { type: "HM_SUBMIT_ANSWER", answer: "Pizza" }, rng);
  assert.throws(() => applyRoomCommand(hmRoom, hmBob.playerToken, { type: "HM_SKIP_PLAYER", playerId: hmCarol.playerId }, rng), /Only the room Host/);
  applyRoomCommand(hmRoom, hmHost, { type: "HM_SKIP_PLAYER", playerId: hmCarol.playerId }, rng);
  assert.equal(hmRoom.herdMentality.phase, "REVIEW_ANSWERS");
  const hmView = projectRoomForSeat(hmRoom, hmRoom.hostPlayerId);
  assert.equal(hmView.herdMentality.submissionStatuses.find((s) => s.playerId === hmCarol.playerId).skipped, true);
  applyRoomCommand(hmRoom, hmHost, { type: "HM_CONFIRM_ROUND" }, rng);
  assert.equal(hmRoom.herdMentality.pinkCowHolderId, null);
  applyRoomCommand(hmRoom, hmHost, { type: "HM_NEXT_ROUND" }, rng);
  assert.equal(hmRoom.herdMentality.skippedPlayerIds.length, 0);
  assert.equal(hmRoom.seats.length, 3);

  // 4) Blank Slate: BS_SKIP_PLAYER advances to review without kicking player
  const bsRoom = createInitialRoomState({ roomCode: "SKBS", gameType: "blank_slate", hostName: "Alice" });
  const bsHost = bsRoom.hostToken;
  const bsBob = joinOrReconnectSeat(bsRoom, { name: "Bob" }).seat;
  const bsCarol = joinOrReconnectSeat(bsRoom, { name: "Carol" }).seat;
  applyRoomCommand(
    bsRoom,
    bsHost,
    {
      type: "START_BLANK_SLATE",
      winTargetPoints: 25,
      cues: Array.from({ length: 6 }, (_, i) => ({ id: `bs_${i}`, category: "Classic", cue: `Hot ______ ${i}` }))
    },
    rng
  );
  applyRoomCommand(bsRoom, bsHost, { type: "BS_SUBMIT_ANSWER", answer: "dog" }, rng);
  applyRoomCommand(bsRoom, bsBob.playerToken, { type: "BS_SUBMIT_ANSWER", answer: "dog" }, rng);
  assert.throws(() => applyRoomCommand(bsRoom, bsCarol.playerToken, { type: "BS_SKIP_PLAYER", playerId: bsCarol.playerId }, rng), /Only the room Host/);
  applyRoomCommand(bsRoom, bsHost, { type: "BS_SKIP_PLAYER", playerId: bsCarol.playerId }, rng);
  assert.equal(bsRoom.blankSlate.phase, "REVIEW_ANSWERS");
  assert.equal(projectRoomForSeat(bsRoom, bsRoom.hostPlayerId).blankSlate.submissionStatuses.find((s) => s.playerId === bsCarol.playerId).skipped, true);
  assert.equal(bsRoom.seats.length, 3);

  // 5) Imposter: IMP_SKIP_PLAYER marks player skipped & advances ROLE_VIEW / VOTING
  const impRoom = createInitialRoomState({ roomCode: "SKIM", gameType: "imposter", hostName: "Alice" });
  const impHost = impRoom.hostToken;
  const impBob = joinOrReconnectSeat(impRoom, { name: "Bob" }).seat;
  const impCarol = joinOrReconnectSeat(impRoom, { name: "Carol" }).seat;
  applyRoomCommand(
    impRoom,
    impHost,
    {
      type: "START_IMPOSTER",
      mode: "WORDS",
      imposterCount: 1,
      showCategoryToImposter: true,
      discussionSeconds: 0,
      prompts: [
        { id: "si_1", category: "Places", word: "Zoo" },
        { id: "si_2", category: "Places", word: "Park" }
      ]
    },
    rng
  );
  applyRoomCommand(impRoom, impHost, { type: "IMP_MARK_READY" }, rng);
  applyRoomCommand(impRoom, impBob.playerToken, { type: "IMP_MARK_READY" }, rng);
  assert.throws(() => applyRoomCommand(impRoom, impBob.playerToken, { type: "IMP_SKIP_PLAYER", playerId: impCarol.playerId }, rng), /Only the room Host/);
  applyRoomCommand(impRoom, impHost, { type: "IMP_SKIP_PLAYER", playerId: impCarol.playerId }, rng);
  const impView = projectRoomForSeat(impRoom, impRoom.hostPlayerId);
  assert.equal(impView.imposter.playerStatuses.find((s) => s.playerId === impCarol.playerId).skipped, true);
  assert.equal(impRoom.seats.length, 3);
});

test("Imposter question mode keeps answers and group question visible during VOTING while skipping clears prior inputs across all games", () => {
  const rng = () => 0.15;

  // 1) Imposter Question Mode: answers & mainQuestion stay visible in VOTING, and IMP_SKIP_PROMPT wipes submitted answers & bumps promptRevision
  const impRoom = createInitialRoomState({ roomCode: "QVIS", gameType: "imposter", hostName: "Alice" });
  const impHost = impRoom.hostToken;
  const impBob = joinOrReconnectSeat(impRoom, { name: "Bob" }).seat;
  const impCarol = joinOrReconnectSeat(impRoom, { name: "Carol" }).seat;
  applyRoomCommand(
    impRoom,
    impHost,
    {
      type: "START_IMPOSTER",
      mode: "QUESTIONS",
      imposterCountOption: 1,
      isRandomImposterCount: false,
      discussionSeconds: 0,
      prompts: [
        { id: "iq_1", category: "Food", mainQuestion: "Favorite pizza topping?", imposterQuestion: "Favorite ice cream flavor?" },
        { id: "iq_2", category: "Food", mainQuestion: "Best breakfast food?", imposterQuestion: "Best midnight snack?" }
      ]
    },
    rng
  );
  const revBeforeSkip = impRoom.imposter.promptRevision;
  applyRoomCommand(impRoom, impHost, { type: "IMP_SUBMIT_ANSWER", answer: "Pepperoni" }, rng);
  applyRoomCommand(impRoom, impBob.playerToken, { type: "IMP_SUBMIT_ANSWER", answer: "Mushrooms" }, rng);
  applyRoomCommand(impRoom, impCarol.playerToken, { type: "IMP_SUBMIT_ANSWER", answer: "Mint Chip" }, rng);
  applyRoomCommand(impRoom, impHost, { type: "IMP_START_DISCUSSION" }, rng);
  applyRoomCommand(impRoom, impHost, { type: "IMP_START_VOTING" }, rng);
  assert.equal(impRoom.imposter.phase, "VOTING");

  const activePrompt = impRoom.imposter.currentPrompt;
  const hostVoteView = projectRoomForSeat(impRoom, impRoom.hostPlayerId);
  const guestVoteView = projectRoomForSeat(impRoom, impBob.playerId);
  assert.equal(hostVoteView.imposter.mainQuestion, activePrompt.mainQuestion);
  assert.equal(guestVoteView.imposter.mainQuestion, activePrompt.mainQuestion);
  assert.equal(hostVoteView.imposter.imposterQuestion, null);
  assert.equal(guestVoteView.imposter.imposterQuestion, null);
  assert.equal(
    hostVoteView.imposter.playerStatuses.find((s) => s.playerId === impBob.playerId).submittedAnswer,
    "Mushrooms"
  );
  assert.equal(
    guestVoteView.imposter.playerStatuses.find((s) => s.playerId === impCarol.playerId).submittedAnswer,
    "Mint Chip"
  );

  // Skip prompt during VOTING clears all submitted answers, votes, ready flags, and increments promptRevision
  applyRoomCommand(impRoom, impHost, { type: "IMP_CAST_VOTE", suspectIds: [impCarol.playerId], noImposters: false }, rng);
  applyRoomCommand(impRoom, impHost, { type: "IMP_SKIP_PROMPT" }, rng);
  assert.equal(impRoom.imposter.phase, "ROLE_VIEW");
  assert.equal(impRoom.imposter.promptRevision, revBeforeSkip + 1);
  assert.deepEqual(impRoom.imposter.submittedAnswersByPlayerId, {});
  assert.deepEqual(impRoom.imposter.votesByPlayerId, {});
  const postSkipView = projectRoomForSeat(impRoom, impBob.playerId);
  assert.equal(postSkipView.imposter.mySubmittedAnswer, null);
  assert.equal(postSkipView.imposter.hasVoted, false);

  // 2) Just One: JO_SKIP_CARD & JO_SKIP_GUESSER clear submitted clues and increment promptRevision
  const joRoom = createInitialRoomState({ roomCode: "JOCL", gameType: "just_one", hostName: "Alice" });
  const joHost = joRoom.hostToken;
  const joBob = joinOrReconnectSeat(joRoom, { name: "Bob" }).seat;
  const joCarol = joinOrReconnectSeat(joRoom, { name: "Carol" }).seat;
  applyRoomCommand(
    joRoom,
    joHost,
    {
      type: "START_JUST_ONE",
      deckLengthMode: "CLASSIC_13",
      words: Array.from({ length: 15 }, (_, i) => ({ id: `joc_${i}`, category: "Fun", word: `Word${i}` }))
    },
    rng
  );
  const joRev1 = joRoom.justOne.promptRevision;
  const writerToken = joRoom.justOne.guesserSeatIndex === 0 ? joBob.playerToken : joHost;
  applyRoomCommand(joRoom, writerToken, { type: "JO_SUBMIT_CLUES", clues: ["Alpha", "Beta"] }, rng);
  assert.equal(joRoom.justOne.submittedClues.length, 2);
  applyRoomCommand(joRoom, joHost, { type: "JO_SKIP_CARD" }, rng);
  assert.equal(joRoom.justOne.submittedClues.length, 0);
  assert.equal(joRoom.justOne.promptRevision, joRev1 + 1);
  assert.equal(joRoom.justOne.phase, "WRITE_CLUES");

  const nextWriterToken = joRoom.justOne.guesserSeatIndex === 2 ? joBob.playerToken : joCarol.playerToken;
  applyRoomCommand(joRoom, nextWriterToken, { type: "JO_SUBMIT_CLUES", clues: ["Gamma", "Delta"] }, rng);
  assert.equal(joRoom.justOne.submittedClues.length, 2);
  applyRoomCommand(joRoom, joHost, { type: "JO_SKIP_GUESSER" }, rng);
  assert.equal(joRoom.justOne.submittedClues.length, 0);
  assert.equal(joRoom.justOne.promptRevision, joRev1 + 2);

  // 3) Act Your Age: AYA_SKIP_QUESTION in SUBMIT_GUESSES clears guesses, swaps question, and bumps promptRevision
  const ayaRoom = createInitialRoomState({ roomCode: "AYAC", gameType: "act_your_age", hostName: "Alice" });
  const ayaHost = ayaRoom.hostToken;
  const ayaBob = joinOrReconnectSeat(ayaRoom, { name: "Bob" }).seat;
  const ayaCarol = joinOrReconnectSeat(ayaRoom, { name: "Carol" }).seat;
  applyRoomCommand(
    ayaRoom,
    ayaHost,
    {
      type: "START_ACT_YOUR_AGE",
      rotations: 1,
      cards: Array.from({ length: 30 }, (_, i) => ({ id: `ayc_${i}`, category: "Life", question: `Question ${i}?` }))
    },
    rng
  );
  const guesserA = ayaRoom.seats.find((s) => s.playerId === ayaRoom.actYourAge.guesserOrderIds[0]);
  const guesserB = ayaRoom.seats.find((s) => s.playerId === ayaRoom.actYourAge.guesserOrderIds[1]);
  applyRoomCommand(ayaRoom, guesserA.playerToken, { type: "AYA_SUBMIT_QUESTION", cardId: ayaRoom.actYourAge.handsByPlayerId[guesserA.playerId][0].id }, rng);
  applyRoomCommand(ayaRoom, guesserB.playerToken, { type: "AYA_SUBMIT_QUESTION", cardId: ayaRoom.actYourAge.handsByPlayerId[guesserB.playerId][0].id }, rng);
  applyRoomCommand(ayaRoom, ayaHost, { type: "AYA_START_GUESSING" }, rng);
  applyRoomCommand(ayaRoom, guesserA.playerToken, { type: "AYA_SUBMIT_GUESS", age: 28 }, rng);
  assert.equal(Object.keys(ayaRoom.actYourAge.submittedGuesses).length, 1);
  const ayaRevBefore = ayaRoom.actYourAge.promptRevision;
  applyRoomCommand(ayaRoom, ayaHost, { type: "AYA_SKIP_QUESTION" }, rng);
  assert.equal(ayaRoom.actYourAge.phase, "QUESTION_READOUT");
  assert.deepEqual(ayaRoom.actYourAge.submittedGuesses, {});
  assert.equal(ayaRoom.actYourAge.promptRevision, ayaRevBefore + 1);
});






