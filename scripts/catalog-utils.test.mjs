import assert from "node:assert/strict";
import test from "node:test";
import {
  collectCrossGameWords,
  isQuestionPairValid,
  isSimpleNumberQuestion,
  isSingleWordClueValid,
  mergePackRefresh,
  pairPacksIntoBatches
} from "./catalog-utils.mjs";

test("isSingleWordClueValid enforces single-word clues for Just One", () => {
  assert.equal(isSingleWordClueValid("Telescope"), true);
  assert.equal(isSingleWordClueValid("Jack-o-Lantern"), true);
  assert.equal(isSingleWordClueValid("Ice Cream"), false);
  assert.equal(isSingleWordClueValid("Roller Coaster"), false);
  assert.equal(isSingleWordClueValid(""), false);
});

test("isQuestionPairValid blocks numbers, duplicates, and blanks", () => {
  assert.equal(isSimpleNumberQuestion("How many slices can you eat?"), true);
  assert.equal(isSimpleNumberQuestion("On a scale of 1 to 10, how spicy?"), true);
  assert.equal(isQuestionPairValid("How many cups of coffee?", "What drink wakes you up?"), false);
  assert.equal(isQuestionPairValid("Favorite pizza topping?", "favorite pizza topping"), false);
  assert.equal(
    isQuestionPairValid(
      "What's your favorite ice cream flavor?",
      "What ice cream flavor melts way too fast?"
    ),
    true
  );
});

test("mergePackRefresh deduplicates plurals, isolates cross-game words, and caps at 90", () => {
  const existingWords = Array.from({ length: 80 }, (_, idx) => ({
    id: `old_${idx}`,
    word: `ExistingItem${idx}`
  }));

  const pack = {
    id: "builtin_justone_animals",
    title: "Animals & Wildlife",
    mode: "WORDS",
    targetGame: "JUST_ONE",
    words: [...existingWords, { id: "old_cat", word: "Cat" }]
  };

  const candidates = [
    "Cats", // plural duplicate of existing Cat -> rejected
    "Giraffe", // in historyKeys -> rejected
    "Sea Turtle", // multi-word for Just One -> rejected
    "Campfire", // cross-game Imposter word -> rejected
    "Narwhal", // valid new
    ...Array.from({ length: 20 }, (_, i) => `Creature${i}`)
  ];

  const { updatedPack, updatedHistory, addedCount } = mergePackRefresh({
    pack,
    candidates,
    historyKeys: ["giraffe"],
    crossGameWords: ["Campfire"],
    maxPerPack: 90,
    maxHistory: 200,
    stamp: 1700000000
  });

  assert.equal(addedCount, 21);
  assert.equal(updatedPack.words.length, 90);
  // Oldest items were trimmed cleanly while newest Narwhal & Creature19 survived
  assert.equal(updatedPack.words.some((w) => w.word === "Narwhal"), true);
  assert.equal(updatedPack.words.some((w) => w.word === "Creature19"), true);
  assert.equal(updatedPack.words.some((w) => w.word === "ExistingItem0"), false);
  assert.equal(updatedHistory.includes("narwhal"), true);
});

test("pairPacksIntoBatches groups same-mode and same-targetGame packs into pairs", () => {
  const packs = [
    { id: "w1", mode: "WORDS", targetGame: "IMPOSTER" },
    { id: "w2", mode: "WORDS", targetGame: "IMPOSTER" },
    { id: "w3", mode: "WORDS", targetGame: "IMPOSTER" },
    { id: "j1", mode: "WORDS", targetGame: "JUST_ONE" },
    { id: "j2", mode: "WORDS", targetGame: "JUST_ONE" },
    { id: "q1", mode: "QUESTIONS", targetGame: "IMPOSTER" }
  ];

  const batches = pairPacksIntoBatches(packs, 2);
  assert.equal(batches.length, 4);
  assert.deepEqual(
    batches.map((b) => b.packs.map((p) => p.id)),
    [["w1", "w2"], ["w3"], ["j1", "j2"], ["q1"]]
  );
  assert.deepEqual(
    collectCrossGameWords(
      [{ id: "imp", mode: "WORDS", targetGame: "IMPOSTER", words: [{ word: "Campfire" }] }],
      "JUST_ONE"
    ),
    ["Campfire"]
  );
});
