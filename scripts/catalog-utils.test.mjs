import assert from "node:assert/strict";
import test from "node:test";
import {
  collectCrossGameWords,
  isAgeQuestionValid,
  isBlankSlateCueValid,
  isHerdQuestionValid,
  isQuestionPairValid,
  isSimpleNumberQuestion,
  isSingleWordClueValid,
  mergePackRefresh,
  pairPacksIntoBatches
} from "./catalog-utils.mjs";

test("isSingleWordClueValid enforces single-word non-acronym unhyphenated clues for Just One", () => {
  assert.equal(isSingleWordClueValid("Telescope"), true);
  assert.equal(isSingleWordClueValid("Jack-o-Lantern"), false);
  assert.equal(isSingleWordClueValid("X-Ray"), false);
  assert.equal(isSingleWordClueValid("NASA"), false);
  assert.equal(isSingleWordClueValid("U.S.A."), false);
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

test("isAgeQuestionValid blocks direct age/birthyear giveaways and accepts playful questions", () => {
  assert.equal(isAgeQuestionValid("How old are you right now?"), false);
  assert.equal(isAgeQuestionValid("What year were you born?"), false);
  assert.equal(isAgeQuestionValid("Are you a Millennial or older?"), false);
  assert.equal(isAgeQuestionValid("Too short"), false);
  assert.equal(
    isAgeQuestionValid("What time did you wake up this morning, and how did you feel about it?"),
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

test("mergePackRefresh supports AGE_QUESTIONS up to 250 cards and blocks direct age giveaways", () => {
  const pack = {
    id: "builtin_act_your_age_mixed",
    title: "Act Your Age: All-Ages Mix",
    mode: "AGE_QUESTIONS",
    targetGame: "ACT_YOUR_AGE",
    prompts: Array.from({ length: 230 }, (_, idx) => ({
      id: `aya_${idx}`,
      question: `Sample age acting prompt number ${idx}?`
    }))
  };

  const candidates = [
    "How old are you really?", // blocked direct giveaway
    "What year were you born?", // blocked direct giveaway
    "Sample age acting prompt number 5?", // duplicate -> blocked
    ...Array.from({ length: 30 }, (_, idx) => `Fresh question about weekend habits #${idx}?`)
  ];

  const { updatedPack, addedCount } = mergePackRefresh({
    pack,
    candidates,
    historyKeys: [],
    maxPerPack: 250,
    maxHistory: 500,
    stamp: 1700000000
  });

  assert.equal(addedCount, 30);
  assert.equal(updatedPack.prompts.length, 250);
  assert.equal(
    updatedPack.prompts.some((p) => p.question === "Fresh question about weekend habits #29?"),
    true
  );
});

test("pairPacksIntoBatches groups same-mode and same-targetGame packs into pairs", () => {
  const packs = [
    { id: "w1", mode: "WORDS", targetGame: "IMPOSTER" },
    { id: "w2", mode: "WORDS", targetGame: "IMPOSTER" },
    { id: "w3", mode: "WORDS", targetGame: "IMPOSTER" },
    { id: "j1", mode: "WORDS", targetGame: "JUST_ONE" },
    { id: "j2", mode: "WORDS", targetGame: "JUST_ONE" },
    { id: "q1", mode: "QUESTIONS", targetGame: "IMPOSTER" },
    { id: "a1", mode: "AGE_QUESTIONS", targetGame: "ACT_YOUR_AGE" },
    { id: "h1", mode: "HERD_QUESTIONS", targetGame: "HERD_MENTALITY" },
    { id: "bs1", mode: "BLANK_SLATE_CUES", targetGame: "BLANK_SLATE" }
  ];

  const batches = pairPacksIntoBatches(packs, 2);
  assert.equal(batches.length, 7);
  assert.deepEqual(
    batches.map((b) => b.packs.map((p) => p.id)),
    [["w1", "w2"], ["w3"], ["j1", "j2"], ["q1"], ["a1"], ["h1"], ["bs1"]]
  );
  assert.deepEqual(
    collectCrossGameWords(
      [{ id: "imp", mode: "WORDS", targetGame: "IMPOSTER", words: [{ word: "Campfire" }] }],
      "JUST_ONE"
    ),
    ["Campfire"]
  );
  assert.deepEqual(collectCrossGameWords(packs, "ACT_YOUR_AGE"), []);
  assert.deepEqual(collectCrossGameWords(packs, "HERD_MENTALITY"), []);
  assert.deepEqual(collectCrossGameWords(packs, "BLANK_SLATE"), []);
});

test("mergePackRefresh supports HERD_QUESTIONS up to 150 prompts and deduplicates prompts", () => {
  assert.equal(isHerdQuestionValid("Short"), false);
  assert.equal(isHerdQuestionValid("What is the best pizza topping?"), true);

  const pack = {
    id: "builtin_herd_mentality_classic",
    title: "Classic Herd Prompts",
    mode: "HERD_QUESTIONS",
    targetGame: "HERD_MENTALITY",
    prompts: Array.from({ length: 140 }, (_, idx) => ({
      id: `hm${idx + 1}`,
      question: `Sample consensus question number ${idx + 1}?`
    }))
  };

  const candidates = [
    "Sample consensus question number 10?", // duplicate -> blocked
    "Too short", // blocked
    ...Array.from({ length: 15 }, (_, idx) => `Fresh consensus snack prompt #${idx + 1}?`)
  ];

  const { updatedPack, addedCount } = mergePackRefresh({
    pack,
    candidates,
    historyKeys: [],
    maxPerPack: 150,
    maxHistory: 400,
    stamp: 1700000000
  });

  assert.equal(addedCount, 15);
  assert.equal(updatedPack.prompts.length, 150);
  assert.equal(
    updatedPack.prompts.some((p) => p.question === "Fresh consensus snack prompt #15?"),
    true
  );
});

test("mergePackRefresh supports BLANK_SLATE_CUES up to 160 cues and rejects invalid cues", () => {
  assert.equal(isBlankSlateCueValid("No blank here"), false);
  assert.equal(isBlankSlateCueValid("______"), false);
  assert.equal(isBlankSlateCueValid("Cream ______"), true);

  const pack = {
    id: "builtin_blank_slate_classic",
    title: "Classic Word Cues",
    mode: "BLANK_SLATE_CUES",
    targetGame: "BLANK_SLATE",
    prompts: Array.from({ length: 150 }, (_, idx) => ({
      id: `bs${idx + 1}`,
      cue: `SampleCue${idx + 1} ______`
    }))
  };

  const candidates = [
    "SampleCue5 ______", // duplicate -> blocked
    "Missing Blank", // invalid -> blocked
    ...Array.from({ length: 15 }, (_, idx) => `FreshCue${idx + 1} ______`)
  ];

  const { updatedPack, addedCount } = mergePackRefresh({
    pack,
    candidates,
    historyKeys: [],
    maxPerPack: 160,
    maxHistory: 400,
    stamp: 1700000000
  });

  assert.equal(addedCount, 15);
  assert.equal(updatedPack.prompts.length, 160);
  assert.equal(
    updatedPack.prompts.some((p) => p.cue === "FreshCue15 ______"),
    true
  );
});

