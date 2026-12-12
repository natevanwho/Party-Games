import fs from "node:fs";
import path from "node:path";
import {
  collectCrossGameWords,
  mergePackRefresh,
  pairPacksIntoBatches
} from "./catalog-utils.mjs";

const ROOT_DIR = path.resolve(process.cwd());
const CATALOG_PATH = path.join(ROOT_DIR, "catalog.json");
const HISTORY_PATH = path.join(ROOT_DIR, ".github", "catalog-history.json");

const MODEL_CANDIDATES = [
  process.env.GEMINI_MODEL,
  "gemini-2.5-flash",
  "gemini-2.5-flash-lite",
  "gemini-3-flash-preview",
  "gemini-3.5-flash-lite"
].filter(Boolean);

const SYSTEM_INSTRUCTION = [
  "You create clean, clever, all-ages prompts for a social party game hub called Party Games (Imposter, Just One, Act Your Age, Herd Mentality & Blank Slate).",
  "STRICT CONTENT RULES:",
  "- Everything MUST be 100% clean, PG, and suitable for friends, families, teens, and classrooms.",
  "- ZERO profanity, crude humor, adult themes, dating/romance innuendo, alcohol/drugs, politics, or dark/violent topics.",
  "- Keep wording crisp, concrete, relatable, and fun to play aloud in a group.",
  "- Never repeat, pluralize, or lightly rephrase items listed in the exclusion lists."
].join("\n");

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function parseArgs(argv) {
  const options = {
    dryRun: false,
    itemsPerPack: Number(process.env.ITEMS_PER_PACK || 25),
    maxPerPack: Number(process.env.MAX_PER_PACK || 90)
  };
  for (const arg of argv) {
    if (arg === "--dry-run") options.dryRun = true;
    else if (arg.startsWith("--count=")) options.itemsPerPack = Number(arg.split("=")[1]) || 25;
    else if (arg.startsWith("--max=")) options.maxPerPack = Number(arg.split("=")[1]) || 90;
  }
  options.itemsPerPack = Math.max(5, Math.min(35, options.itemsPerPack));
  options.maxPerPack = Math.max(25, Math.min(120, options.maxPerPack));
  return options;
}

const GROUPED_WORDS_SCHEMA = {
  type: "OBJECT",
  properties: {
    groups: {
      type: "ARRAY",
      items: {
        type: "OBJECT",
        properties: {
          packId: { type: "STRING" },
          words: {
            type: "ARRAY",
            items: { type: "STRING" }
          }
        },
        required: ["packId", "words"]
      }
    }
  },
  required: ["groups"]
};

const GROUPED_QUESTIONS_SCHEMA = {
  type: "OBJECT",
  properties: {
    groups: {
      type: "ARRAY",
      items: {
        type: "OBJECT",
        properties: {
          packId: { type: "STRING" },
          pairs: {
            type: "ARRAY",
            items: {
              type: "OBJECT",
              properties: {
                mainQuestion: { type: "STRING" },
                imposterQuestion: { type: "STRING" }
              },
              required: ["mainQuestion", "imposterQuestion"]
            }
          }
        },
        required: ["packId", "pairs"]
      }
    }
  },
  required: ["groups"]
};

const GROUPED_AGE_QUESTIONS_SCHEMA = {
  type: "OBJECT",
  properties: {
    groups: {
      type: "ARRAY",
      items: {
        type: "OBJECT",
        properties: {
          packId: { type: "STRING" },
          questions: {
            type: "ARRAY",
            items: { type: "STRING" }
          }
        },
        required: ["packId", "questions"]
      }
    }
  },
  required: ["groups"]
};

let activeModelIndex = 0;

async function callGemini({ apiKey, prompt, responseSchema }) {
  for (let mIdx = activeModelIndex; mIdx < MODEL_CANDIDATES.length; mIdx += 1) {
    const model = MODEL_CANDIDATES[mIdx];
    const url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(apiKey)}`;

    for (let attempt = 0; attempt < 3; attempt += 1) {
      const controller = new AbortController();
      const timeout = setTimeout(() => controller.abort(), 55_000);
      try {
        const res = await fetch(url, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          signal: controller.signal,
          body: JSON.stringify({
            systemInstruction: { parts: [{ text: SYSTEM_INSTRUCTION }] },
            contents: [{ role: "user", parts: [{ text: prompt }] }],
            generationConfig: {
              responseMimeType: "application/json",
              responseSchema,
              temperature: 0.9
            }
          })
        });
        clearTimeout(timeout);

        if (res.status === 404 || res.status === 400) {
          const text = await res.text().catch(() => "");
          console.warn(`Model ${model} unavailable (${res.status}): ${text.slice(0, 120)}`);
          break; // Try next model candidate
        }

        if (res.status === 429 || res.status >= 500) {
          const waitMs = attempt === 0 ? 7000 : 16000;
          console.warn(`Transient ${res.status} on ${model}; backing off ${waitMs}ms...`);
          await sleep(waitMs);
          continue;
        }

        if (!res.ok) {
          const errBody = await res.text().catch(() => "");
          throw new Error(`Gemini error ${res.status} on ${model}: ${errBody.slice(0, 180)}`);
        }

        const data = await res.json();
        const rawText = data?.candidates?.[0]?.content?.parts
          ?.map((p) => p?.text ?? "")
          .join("")
          .trim();

        if (!rawText) {
          throw new Error(`Empty text response from ${model}`);
        }
        activeModelIndex = mIdx;
        return JSON.parse(rawText);
      } catch (err) {
        clearTimeout(timeout);
        if (err?.name === "AbortError" || attempt < 2) {
          const waitMs = attempt === 0 ? 6000 : 14000;
          console.warn(`Attempt ${attempt + 1} issue on ${model} (${err.message}); retrying in ${waitMs}ms...`);
          await sleep(waitMs);
          continue;
        }
        if (mIdx === MODEL_CANDIDATES.length - 1) {
          throw err;
        }
      }
    }
  }
  throw new Error("All configured Gemini models failed for this batch.");
}

function buildWordsPrompt(packs, countPerPack, historyMap, crossGameWords) {
  const crossSample = crossGameWords.slice(-50).join(", ");
  const specs = packs
    .map((pack) => {
      const currentAvoid = (pack.words ?? []).slice(-35).map((w) => w.word);
      const historyAvoid = (historyMap[pack.id] ?? []).slice(-45);
      const avoidList = Array.from(new Set([...currentAvoid, ...historyAvoid])).slice(-60).join(", ");
      const style =
        pack.targetGame === "JUST_ONE"
          ? "STRICTLY ONE WORD ONLY (zero spaces, NO acronyms or abbreviations like NASA/USA/LOL, NO hyphenated words; concrete & visual noun/animal/food/place/character easily clued in 1 word; NO abstract qualities)"
          : pack.id === "builtin_words_movies"
            ? "1-3 words; ONLY mainstream, widely recognized PG/PG-13 blockbuster/classic movies, animated hits, and household-name actors & actresses (NO obscure indie films, lesser-known character actors, or hard trivia)"
            : "1-3 words (concrete object, place, food, character, or activity players can describe easily; NO abstract qualities)";
      return `- packId="${pack.id}", theme="${pack.title}" (${pack.description}), style="${style}", avoid=[${avoidList}]`;
    })
    .join("\n");

  return [
    `Generate ${countPerPack} fresh, clean Words Mode items for EACH of the following ${packs.length} pack(s).`,
    `Every item must fit its packId theme and style and MUST NOT repeat or pluralize its avoid list${crossSample ? ` or these other-game words: [${crossSample}]` : ""}:`,
    specs
  ].join("\n");
}

function buildQuestionsPrompt(packs, countPerPack, historyMap) {
  const specs = packs
    .map((pack) => {
      const currentAvoid = (pack.questions ?? []).slice(-25).map((q) => q.mainQuestion);
      const historyAvoid = (historyMap[pack.id] ?? []).slice(-25);
      const avoidList = Array.from(new Set([...currentAvoid, ...historyAvoid])).slice(-35).join(" | ");
      return `- packId="${pack.id}", theme="${pack.title}" (${pack.description}), avoid=[${avoidList}]`;
    })
    .join("\n");

  return [
    `Generate ${countPerPack} fresh, clean Questions Mode pairs for EACH of the following ${packs.length} Imposter pack(s).`,
    "RULES FOR EVERY PAIR:",
    "1. Both mainQuestion and imposterQuestion must sound natural on their own.",
    "2. TIGHT ANSWER OVERLAP: Both MUST expect the exact same narrow type of answer (e.g., both a pizza topping, both a phone app, both a zoo animal) so the imposter sounds plausible—just slightly funny or unexpected.",
    "3. NEVER write questions answered with simple numbers, counts, ages, durations, or 1-to-10 scales.",
    "4. Keep every question 100% clean and all-ages, and avoid repeating the listed existing questions:",
    specs
  ].join("\n");
}

function buildAgeQuestionsPrompt(packs, countPerPack, historyMap) {
  const specs = packs
    .map((pack) => {
      const currentAvoid = (pack.prompts ?? [])
        .slice(-45)
        .map((p) => p.question ?? p.word ?? "");
      const historyAvoid = (historyMap[pack.id] ?? []).slice(-60);
      const avoidList = Array.from(new Set([...currentAvoid, ...historyAvoid]))
        .slice(-80)
        .join(" | ");
      return `- packId="${pack.id}", theme="${pack.title}" (${pack.description}), avoid=[${avoidList}]`;
    })
    .join("\n");

  return [
    `Generate ${countPerPack} fresh, clean question cards for the party game Act Your Age for EACH of the following pack(s).`,
    "HOW THE GAME WORKS: One player secretly pretends to be a random age between 1 and 100. Other players ask one of these questions aloud to guess that secret age based on how they answer in character.",
    "RULES FOR EVERY QUESTION:",
    "1. Open-ended, playful, all-ages questions about habits, daily routines, favorite snacks, tech/media familiarity, travel, weekend energy, memories, or hypothetical choices where a 5-year-old, 16-year-old, 35-year-old, and 75-year-old would naturally answer differently.",
    "2. STRICTLY FORBIDDEN: Never ask 'How old are you?', 'What is your age?', 'What year were you born?', or generation labels like Millennial / Gen Z / Boomer.",
    "3. Keep each question concise (1 sentence, 10–140 chars), 100% clean PG, and completely distinct from the avoid list:",
    specs
  ].join("\n");
}

function buildHerdQuestionsPrompt(packs, countPerPack, historyMap) {
  const specs = packs
    .map((pack) => {
      const currentAvoid = (pack.prompts ?? [])
        .slice(-45)
        .map((p) => p.question ?? p.word ?? "");
      const historyAvoid = (historyMap[pack.id] ?? []).slice(-60);
      const avoidList = Array.from(new Set([...currentAvoid, ...historyAvoid]))
        .slice(-80)
        .join(" | ");
      return `- packId="${pack.id}", theme="${pack.title}" (${pack.description}), avoid=[${avoidList}]`;
    })
    .join("\n");

  return [
    `Generate ${countPerPack} fresh, clean consensus question prompts for the party game Herd Mentality for EACH of the following pack(s).`,
    "HOW THE GAME WORKS: Everyone secretly writes down the FIRST popular answer that pops into their head to match the majority ('the herd') and avoid being the odd one out with the Pink Cow.",
    "RULES FOR EVERY PROMPT:",
    "1. Short, punchy questions inviting a 1-to-3 word concrete answer (e.g., 'What is the best pizza topping?', 'Name a yellow fruit.', 'What is a classic road trip snack?').",
    "2. Broad enough to produce fun agreement OR funny splits — never niche trivia with only one factual right answer.",
    "3. Keep every prompt 10-120 chars, 100% clean PG/all-ages, and completely distinct from the avoid list:",
    specs
  ].join("\n");
}

function buildBlankSlateCuesPrompt(packs, countPerPack, historyMap) {
  const specs = packs
    .map((pack) => {
      const currentAvoid = (pack.prompts ?? [])
        .slice(-50)
        .map((p) => p.cue ?? p.question ?? p.word ?? "");
      const historyAvoid = (historyMap[pack.id] ?? []).slice(-70);
      const avoidList = Array.from(new Set([...currentAvoid, ...historyAvoid]))
        .slice(-90)
        .join(" | ");
      return `- packId="${pack.id}", theme="${pack.title}" (${pack.description}), avoid=[${avoidList}]`;
    })
    .join("\n");

  return [
    `Generate ${countPerPack} fresh, clean Word Cue cards for the party game Blank Slate for EACH of the following pack(s).`,
    "HOW THE GAME WORKS: Everyone sees a two-part phrase with one blank (like 'Cream ______' or '______ Out') and secretly writes 1 word to complete it. Matching 1 other player scores +3; matching 2+ scores +1.",
    "RULES FOR EVERY CUE CARD:",
    "1. Format strictly as '<Word> ______' OR '______ <Word>' (using 6 underscores ______ for the blank). Mix both front-blank and back-blank styles.",
    "2. Pick fun, everyday phrases/compounds with 2 to 6 obvious completions (like 'Peanut ______', 'Night ______', '______ Box', '______ Party') so players get exciting near-matches!",
    "3. Keep every cue concise (6-40 chars), 100% clean PG/all-ages, and completely distinct from the avoid list:",
    specs
  ].join("\n");
}

async function generateBatchMap({ apiKey, mode, packs, countPerPack, historyMap, crossGameWords }) {
  const prompt = whenPrompt(mode, packs, countPerPack, historyMap, crossGameWords);

  const schema =
    mode === "WORDS"
      ? GROUPED_WORDS_SCHEMA
      : mode === "AGE_QUESTIONS" || mode === "HERD_QUESTIONS" || mode === "BLANK_SLATE_CUES"
        ? GROUPED_AGE_QUESTIONS_SCHEMA
        : GROUPED_QUESTIONS_SCHEMA;
  const parsed = await callGemini({ apiKey, prompt, responseSchema: schema });
  const groups = Array.isArray(parsed?.groups) ? parsed.groups : [];
  const result = new Map();

  for (const group of groups) {
    const id = String(group?.packId ?? "").trim();
    if (!id) continue;
    const candidates =
      mode === "WORDS"
        ? group?.words
        : mode === "AGE_QUESTIONS" || mode === "HERD_QUESTIONS" || mode === "BLANK_SLATE_CUES"
          ? group?.questions
          : group?.pairs;
    if (Array.isArray(candidates) && candidates.length > 0) {
      result.set(id, candidates);
    }
  }
  return result;
}

function whenPrompt(mode, packs, countPerPack, historyMap, crossGameWords) {
  if (mode === "WORDS") return buildWordsPrompt(packs, countPerPack, historyMap, crossGameWords);
  if (mode === "AGE_QUESTIONS") return buildAgeQuestionsPrompt(packs, countPerPack, historyMap);
  if (mode === "HERD_QUESTIONS") return buildHerdQuestionsPrompt(packs, countPerPack, historyMap);
  if (mode === "BLANK_SLATE_CUES") return buildBlankSlateCuesPrompt(packs, countPerPack, historyMap);
  return buildQuestionsPrompt(packs, countPerPack, historyMap);
}

async function main() {
  const options = parseArgs(process.argv.slice(2));
  const catalog = JSON.parse(fs.readFileSync(CATALOG_PATH, "utf8"));
  const historyMap = fs.existsSync(HISTORY_PATH)
    ? JSON.parse(fs.readFileSync(HISTORY_PATH, "utf8"))
    : {};

  const packs = Array.isArray(catalog.packs) ? catalog.packs : [];
  const batches = pairPacksIntoBatches(packs, 2);

  console.log(
    `Loaded ${packs.length} packs -> ${batches.length} paired batch calls (${options.itemsPerPack} new items/pack, cap ${options.maxPerPack}/pack).`
  );

  if (options.dryRun) {
    console.log("Dry run complete. No API calls or file writes performed.");
    return;
  }

  const apiKey = (process.env.GEMINI_API_KEY || "").trim();
  if (!apiKey) {
    throw new Error("Missing GEMINI_API_KEY environment variable.");
  }

  const stamp = Date.now();
  const updatedById = new Map(packs.map((p) => [p.id, p]));
  let totalAdded = 0;

  for (let i = 0; i < batches.length; i += 1) {
    const batch = batches[i];
    const batchTitles = batch.packs.map((p) => p.title).join(" + ");
    console.log(`[${i + 1}/${batches.length}] Generating for ${batchTitles}...`);

    const crossGameWords =
      batch.mode === "WORDS"
        ? collectCrossGameWords(Array.from(updatedById.values()), batch.targetGame)
        : [];

    const batchItemsPerPack =
      batch.mode === "AGE_QUESTIONS" ? Math.max(options.itemsPerPack, 35) : options.itemsPerPack;
    const batchMaxPerPack =
      batch.mode === "AGE_QUESTIONS"
        ? Math.max(options.maxPerPack, 250)
        : batch.mode === "HERD_QUESTIONS" || batch.mode === "BLANK_SLATE_CUES"
          ? Math.max(options.maxPerPack, 150)
          : options.maxPerPack;
    const batchMaxHistory =
      batch.mode === "AGE_QUESTIONS"
        ? 500
        : batch.mode === "HERD_QUESTIONS" || batch.mode === "BLANK_SLATE_CUES"
          ? 400
          : 360;

    let candidateMap = new Map();
    try {
      candidateMap = await generateBatchMap({
        apiKey,
        mode: batch.mode,
        packs: batch.packs,
        countPerPack: batchItemsPerPack,
        historyMap,
        crossGameWords
      });
    } catch (err) {
      console.warn(`Batch "${batchTitles}" failed (${err.message}); falling back per pack.`);
    }

    for (const pack of batch.packs) {
      let candidates = candidateMap.get(pack.id);
      if (!candidates || candidates.length === 0) {
        await sleep(3000);
        try {
          const singleMap = await generateBatchMap({
            apiKey,
            mode: pack.mode,
            packs: [pack],
            countPerPack: batchItemsPerPack,
            historyMap,
            crossGameWords
          });
          candidates = singleMap.get(pack.id) ?? [];
        } catch (err) {
          console.warn(`Skipping ${pack.title} this run: ${err.message}`);
          candidates = [];
        }
      }

      if (candidates.length > 0) {
        const merged = mergePackRefresh({
          pack: updatedById.get(pack.id),
          candidates,
          historyKeys: historyMap[pack.id] ?? [],
          crossGameWords,
          maxPerPack: batchMaxPerPack,
          maxHistory: batchMaxHistory,
          stamp
        });
        updatedById.set(pack.id, merged.updatedPack);
        historyMap[pack.id] = merged.updatedHistory;
        totalAdded += merged.addedCount;
        const poolLen =
          batch.mode === "WORDS"
            ? merged.updatedPack.words.length
            : batch.mode === "AGE_QUESTIONS" || batch.mode === "HERD_QUESTIONS" || batch.mode === "BLANK_SLATE_CUES"
              ? merged.updatedPack.prompts.length
              : merged.updatedPack.questions.length;
        console.log(`  -> ${pack.title}: +${merged.addedCount} accepted (pool size ${poolLen}/${batchMaxPerPack})`);
      }
    }

    if (i < batches.length - 1) {
      await sleep(5500);
    }
  }

  if (totalAdded === 0) {
    console.warn("No new unique items were added across all packs; leaving catalog untouched.");
    return;
  }

  const nowIso = new Date().toISOString();
  const nextCatalog = {
    ...catalog,
    schemaVersion: 1,
    catalogVersion: nowIso,
    updatedAt: nowIso,
    maxPerPack: options.maxPerPack,
    itemsPerRefresh: options.itemsPerPack,
    packs: packs.map((p) => updatedById.get(p.id))
  };

  fs.writeFileSync(CATALOG_PATH, `${JSON.stringify(nextCatalog, null, 2)}\n`, "utf8");
  fs.mkdirSync(path.dirname(HISTORY_PATH), { recursive: true });
  fs.writeFileSync(HISTORY_PATH, `${JSON.stringify(historyMap, null, 2)}\n`, "utf8");
  console.log(`Catalog refresh finished: +${totalAdded} total new prompts saved at ${nowIso}.`);
}

main().catch((err) => {
  console.error(err);
  process.exitCode = 1;
});
