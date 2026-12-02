import {
  GameMode,
  PackTargetGame,
  isPackForImposter,
  isPackForJustOne,
  isSimpleNumberQuestion,
  isSingleWordClueValid
} from "./logic.js";

const GEMINI_MODEL = "gemini-2.5-flash";

async function callGeminiJson({ prompt, responseSchema, aiConfig }) {
  if (typeof navigator !== "undefined" && navigator.onLine === false) {
    throw new Error("You're offline. Reconnect to Wi-Fi or cellular data to refresh packs with AI.");
  }

  const systemInstruction = [
    "You create clean, clever, all-ages prompts for a social party game hub called Party Games (Imposter & Just One).",
    "STRICT CONTENT RULES:",
    "- Everything MUST be 100% clean, PG, and suitable for friends, families, teens, and classrooms.",
    "- ZERO profanity, crude humor, adult themes, dating/romance innuendo, alcohol/drugs, politics, or dark/violent topics.",
    "- Keep wording crisp, relatable, and concrete so players can describe or answer easily."
  ].join("\n");

  const payload = {
    systemInstruction: { parts: [{ text: systemInstruction }] },
    contents: [{ role: "user", parts: [{ text: prompt }] }],
    generationConfig: {
      responseMimeType: "application/json",
      responseSchema,
      temperature: 0.9
    }
  };

  const apiKey = (aiConfig?.apiKey ?? "").trim();
  const proxyUrl = (aiConfig?.proxyUrl ?? "/api/gemini").trim();
  const mode = aiConfig?.mode ?? "auto";

  // 1) Try serverless proxy if configured and mode allows it
  if ((mode === "proxy" || (mode === "auto" && !apiKey)) && proxyUrl) {
    try {
      const res = await fetch(proxyUrl, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ model: GEMINI_MODEL, payload })
      });
      if (res.ok) {
        const data = await res.json();
        const text = extractGeminiText(data);
        if (text) return JSON.parse(text);
      } else if (mode === "proxy") {
        const errBody = await res.text().catch(() => "");
        throw new Error(`AI proxy returned ${res.status}. ${errBody}`.trim());
      }
    } catch (err) {
      if (mode === "proxy" || !apiKey) {
        throw new Error(
          apiKey
            ? err.message
            : "No Gemini API key configured. Open AI Settings in Packs to add your key or deploy the /api/gemini proxy."
        );
      }
    }
  }

  // 2) Direct browser call with host's Gemini API key stored locally
  if (!apiKey) {
    throw new Error(
      "Add a Gemini API key in Packs -> AI Settings (or deploy with /api/gemini proxy) to generate fresh words."
    );
  }

  const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${GEMINI_MODEL}:generateContent?key=${encodeURIComponent(apiKey)}`;
  const res = await fetch(endpoint, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });

  if (!res.ok) {
    const errText = await res.text().catch(() => "");
    throw new Error(`Gemini request failed (${res.status}). ${errText.slice(0, 140)}`);
  }

  const json = await res.json();
  const text = extractGeminiText(json);
  if (!text) {
    throw new Error("Gemini returned an empty response. Please try again.");
  }
  return JSON.parse(text);
}

function extractGeminiText(data) {
  if (typeof data?.text === "string") return data.text;
  const parts = data?.candidates?.[0]?.content?.parts;
  if (Array.isArray(parts)) {
    return parts.map((p) => p?.text ?? "").join("").trim();
  }
  return "";
}

const WORDS_SCHEMA = {
  type: "OBJECT",
  properties: {
    packTitle: { type: "STRING" },
    description: { type: "STRING" },
    categoryLabel: { type: "STRING" },
    words: { type: "ARRAY", items: { type: "STRING" } }
  },
  required: ["packTitle", "description", "categoryLabel", "words"]
};

const QUESTIONS_SCHEMA = {
  type: "OBJECT",
  properties: {
    packTitle: { type: "STRING" },
    description: { type: "STRING" },
    categoryLabel: { type: "STRING" },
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
  required: ["packTitle", "description", "categoryLabel", "pairs"]
};

export function collectCrossGameAvoidWords(allPacks, targetGame) {
  return allPacks
    .filter((p) =>
      targetGame === PackTargetGame.JUST_ONE ? isPackForImposter(p) : isPackForJustOne(p)
    )
    .flatMap((p) => (p.wordItems ?? []).map((w) => w.word))
    .filter(Boolean);
}

export async function generateAiPackBatch({
  topic,
  mode,
  targetGame,
  count = 15,
  existingItems = [],
  crossGameAvoidWords = [],
  aiConfig
}) {
  const stamp = Date.now();
  const avoidOther = crossGameAvoidWords.slice(0, 50).join(", ");
  const avoidSelf = existingItems.slice(-40).join(mode === GameMode.WORDS ? ", " : " | ");

  if (mode === GameMode.WORDS) {
    const isJustOne = targetGame === PackTargetGame.JUST_ONE;
    const styleRule = isJustOne
      ? "EVERY item MUST be a SINGLE word (no spaces, no hyphenated phrases), concrete, visual, and easily describable with 1-word clues (never abstract emotions or obscure jargon)."
      : "1-3 words max per item, concrete, vivid, and easily describable with clever clues (objects, foods, animals, places, or everyday activities; NO abstract concepts).";

    const prompt = [
      `Create a clean Words Mode pack for ${isJustOne ? "Just One" : "Imposter"} about: "${topic}".`,
      `Generate exactly ${count} unique items.`,
      `STYLE RULE: ${styleRule}`,
      avoidSelf ? `Do NOT repeat these existing items: [${avoidSelf}]` : "",
      avoidOther ? `Keep separate from the other game—avoid these words: [${avoidOther}]` : ""
    ]
      .filter(Boolean)
      .join("\n");

    const parsed = await callGeminiJson({ prompt, responseSchema: WORDS_SCHEMA, aiConfig });
    const category = (parsed.categoryLabel || parsed.packTitle || topic).trim();
    const seen = new Set([
      ...existingItems.map((x) => x.trim().toLowerCase()),
      ...crossGameAvoidWords.map((x) => x.trim().toLowerCase())
    ]);

    const rawList = Array.isArray(parsed.words) ? parsed.words.map((w) => String(w).trim()) : [];
    const filtered = isJustOne ? rawList.filter((w) => isSingleWordClueValid(w)) : rawList.filter(Boolean);
    const wordItems = [];

    filtered.forEach((word, idx) => {
      if (seen.add(word.toLowerCase())) {
        wordItems.push({
          id: `ai_w_${stamp}_${idx}`,
          category,
          word
        });
      }
    });

    if (!wordItems.length) {
      throw new Error("No fresh words matched the rules. Try a slightly broader topic.");
    }

    return {
      packTitle: (parsed.packTitle || topic).trim(),
      description: (parsed.description || `Fresh words about ${topic}.`).trim(),
      categoryLabel: category,
      wordItems,
      questionItems: []
    };
  }

  const prompt = [
    `Create a clean Questions Mode pack for Imposter about: "${topic}".`,
    `Generate exactly ${count} unique question pairs.`,
    "1. Both mainQuestion and imposterQuestion must sound completely normal on their own.",
    "2. TIGHT ANSWER OVERLAP: Both MUST expect the exact same narrow type of descriptive answer (e.g., both a pizza topping, both a phone app, both an ice cream flavor) so the imposter's answer blends in plausibly.",
    "3. AVOID simple number answers: NEVER ask 'how many', 'scale of 1 to 10', 'what number', 'how old', or anything answered with a bare number.",
    avoidSelf ? `Do NOT repeat these existing questions: [${avoidSelf}]` : ""
  ]
    .filter(Boolean)
    .join("\n");

  const parsed = await callGeminiJson({ prompt, responseSchema: QUESTIONS_SCHEMA, aiConfig });
  const category = (parsed.categoryLabel || parsed.packTitle || topic).trim();
  const seenMain = new Set(existingItems.map((x) => x.trim().toLowerCase()));
  const rawPairs = Array.isArray(parsed.pairs) ? parsed.pairs : [];
  const questionItems = [];

  rawPairs.forEach((pair, idx) => {
    const mainQ = String(pair?.mainQuestion ?? "").trim();
    const imposterQ = String(pair?.imposterQuestion ?? "").trim();
    if (
      mainQ &&
      imposterQ &&
      mainQ.toLowerCase() !== imposterQ.toLowerCase() &&
      !isSimpleNumberQuestion(mainQ) &&
      !isSimpleNumberQuestion(imposterQ) &&
      seenMain.add(mainQ.toLowerCase())
    ) {
      questionItems.push({
        id: `ai_q_${stamp}_${idx}`,
        category,
        mainQuestion: mainQ,
        imposterQuestion: imposterQ
      });
    }
  });

  if (!questionItems.length) {
    throw new Error("No valid question pairs returned. Try another topic.");
  }

  return {
    packTitle: (parsed.packTitle || topic).trim(),
    description: (parsed.description || `Fresh question pairs about ${topic}.`).trim(),
    categoryLabel: category,
    wordItems: [],
    questionItems
  };
}
