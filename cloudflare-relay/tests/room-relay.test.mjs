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
