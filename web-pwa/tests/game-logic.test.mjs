import assert from "node:assert/strict";
import test from "node:test";
import { BUILT_IN_PACKS } from "../src/catalog.js";
import {
  GameMode,
  JustOneDeckLengthMode,
  JustOneOutcome,
  applyJustOneScoreStep,
  areJustOneWordsSimilar,
  autoFlagDuplicateClues,
  buildShuffledEmpireList,
  cluesMatchMysteryWord,
  computeJustOneTierTitle,
  getSpeakingOrder,
  getTurnPositionFor,
  isJustOneClueCanceled,
  isPackForImposter,
  isPackForJustOne,
  isSimpleNumberQuestion,
  isSingleWordClueValid,
  resolveJustOneDeckSize,
  validateEmpireFakeNames
} from "../src/logic.js";

test("built-in catalog has 18 packs with disjoint Imposter and Just One word sets", () => {
  assert.equal(BUILT_IN_PACKS.length, 18);
  const imposterWords = BUILT_IN_PACKS.filter((p) => isPackForImposter(p) && p.mode === GameMode.WORDS);
  const imposterQuestions = BUILT_IN_PACKS.filter((p) => isPackForImposter(p) && p.mode === GameMode.QUESTIONS);
  const justOneWords = BUILT_IN_PACKS.filter((p) => isPackForJustOne(p));

  assert.equal(imposterWords.length, 6);
  assert.equal(imposterQuestions.length, 6);
  assert.equal(justOneWords.length, 6);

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

test("just one deck scales to 2 turns each for 8+ players and counts without penalty", () => {
  assert.equal(resolveJustOneDeckSize(7, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS), 13);
  assert.equal(resolveJustOneDeckSize(8, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS), 16);
  assert.equal(resolveJustOneDeckSize(10, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS), 20);
  assert.equal(resolveJustOneDeckSize(9, JustOneDeckLengthMode.CLASSIC_13), 13);
  assert.equal(resolveJustOneDeckSize(5, JustOneDeckLengthMode.TWO_TURNS_EACH), 10);

  const wrongStep = applyJustOneScoreStep(5, 8, JustOneOutcome.WRONG);
  assert.equal(wrongStep.nextWonCount, 5);
  assert.equal(wrongStep.nextDeckRemaining, 7);
  assert.equal(wrongStep.deckCardsConsumed, 1);

  assert.equal(computeJustOneTierTitle(16, 16), "Perfect Score! Unbeatable!");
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
});
