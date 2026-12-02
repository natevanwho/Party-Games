import { collectCrossGameAvoidWords, generateAiPackBatch } from "../ai.js";
import { svg } from "../icons.js";
import {
  GameMode,
  PackTargetGame,
  getPackItemCount,
  getPackUnplayedCount,
  isPackForImposter,
  isPackForJustOne
} from "../logic.js";
import {
  closeModal,
  escapeHtml,
  renderBottomNav,
  showConfirmModal,
  showModal,
  showToast
} from "./components.js";

export function renderPacksScreen(state) {
  const playedSet = new Set(state.persisted.playedKeys);
  const filter = state.packsFilter;
  const visiblePacks = state.allPacks.filter((p) => {
    if (filter === "IMPOSTER") return isPackForImposter(p);
    if (filter === "JUST_ONE") return isPackForJustOne(p);
    return true;
  });

  const isOnline = typeof navigator === "undefined" ? true : navigator.onLine !== false;
  const hasAiReady = Boolean((state.persisted.aiConfig?.apiKey ?? "").trim()) || state.persisted.aiConfig?.mode !== "key";

  return `
    <div class="screen-frame">
      <div class="top-header">
        <div class="top-header-text" style="padding-left:6px;">
          <h1>Word &amp; Question Packs</h1>
          <div class="subtitle">Offline built-ins + custom &amp; manual AI refresh</div>
        </div>
        <button type="button" class="btn btn-primary btn-sm" id="packs-new-custom">${svg.add} <span>New Pack</span></button>
      </div>

      <div class="screen-scroll with-bottom-nav">
        <div class="card primary-tint">
          <div class="row-between">
            <div class="row-gap">
              <span style="color:var(--primary); display:inline-flex;">${svg.sparkle}</span>
              <span style="font-weight:750; font-size:16px;">AI Pack Generator &amp; Refresh</span>
            </div>
            <span class="pill ${isOnline ? "secondary" : "tertiary"}">${isOnline ? "Online" : "Offline"}</span>
          </div>
          <div class="muted-text">
            Built-in packs work 100% offline. When connected, generate new packs or manually top up packs with fresh words on demand.
          </div>
          <div class="flow-row">
            <button type="button" class="btn btn-primary btn-sm" id="packs-ai-create" ${isOnline ? "" : "disabled"}>${svg.sparkle} <span>Generate AI Pack</span></button>
            <button type="button" class="btn btn-outline btn-sm" id="packs-ai-refresh-all" ${isOnline ? "" : "disabled"}>${svg.refresh} <span>Refresh Low Packs</span></button>
            <button type="button" class="btn btn-outline btn-sm" id="packs-ai-settings">AI Settings</button>
          </div>
          ${!hasAiReady ? `<div class="muted-text">Tip: Tap AI Settings to add your Gemini API key if hosting statically.</div>` : ""}
        </div>

        <div class="row-between">
          <div class="flow-row">
            <button type="button" class="chip ${filter === "ALL" ? "selected" : ""}" data-packs-filter="ALL">All (${state.allPacks.length})</button>
            <button type="button" class="chip ${filter === "IMPOSTER" ? "selected" : ""}" data-packs-filter="IMPOSTER">Imposter</button>
            <button type="button" class="chip ${filter === "JUST_ONE" ? "selected-secondary" : ""}" data-packs-filter="JUST_ONE">Just One</button>
          </div>
          ${
            state.persisted.playedKeys.length > 0
              ? `<button type="button" class="btn-text" id="packs-reset-played" style="font-size:13px;">Reset History (${state.persisted.playedKeys.length})</button>`
              : ""
          }
        </div>

        <div style="display:flex; flex-direction:column; gap:10px;">
          ${visiblePacks
            .map((pack) => {
              const total = getPackItemCount(pack);
              const unplayed = getPackUnplayedCount(pack, playedSet);
              const gameLabel = isPackForJustOne(pack) ? "Just One" : "Imposter";
              const modeLabel = pack.mode === GameMode.WORDS ? "Words" : "Questions";
              return `
                <div class="card clickable" data-pack-open="${escapeHtml(pack.id)}" style="gap:8px;">
                  <div class="row-between">
                    <div style="font-weight:750; font-size:17px;">${escapeHtml(pack.title)}</div>
                    <span class="pill ${isPackForJustOne(pack) ? "secondary" : "primary"}">${gameLabel} · ${modeLabel}</span>
                  </div>
                  <div class="muted-text">${escapeHtml(pack.description)}</div>
                  <div class="row-between">
                    <div class="flow-row">
                      <span class="pill">${total} total</span>
                      <span class="pill ${unplayed < 6 ? "tertiary" : "secondary"}">${unplayed} unplayed</span>
                      ${pack.isCustom ? `<span class="pill buttercream">Custom</span>` : ""}
                    </div>
                    ${
                      pack.isCustom
                        ? `<button type="button" class="icon-btn" data-pack-delete="${escapeHtml(pack.id)}" aria-label="Delete custom pack">${svg.trash}</button>`
                        : ""
                    }
                  </div>
                </div>
              `;
            })
            .join("")}
        </div>
      </div>

      ${renderBottomNav("packs")}
    </div>
  `;
}

export function bindPacksEvents(container, state, actions) {
  container.querySelectorAll("[data-packs-filter]").forEach((btn) => {
    btn.addEventListener("click", () => actions.packsSetFilter(btn.getAttribute("data-packs-filter")));
  });

  document.getElementById("packs-reset-played")?.addEventListener("click", () => {
    showConfirmModal({
      title: "Reset Played Word History?",
      body: "All built-in and custom words will be marked as fresh and unplayed again.",
      confirmLabel: "Reset History",
      onConfirm: () => actions.packsResetPlayedHistory()
    });
  });

  document.getElementById("packs-ai-settings")?.addEventListener("click", () => openAiSettingsModal(state, actions));
  document.getElementById("packs-ai-create")?.addEventListener("click", () => openAiCreateModal(state, actions));
  document.getElementById("packs-ai-refresh-all")?.addEventListener("click", () => openRefreshAllModal(state, actions));
  document.getElementById("packs-new-custom")?.addEventListener("click", () => openPackEditorModal(null, actions));

  container.querySelectorAll("[data-pack-delete]").forEach((btn) => {
    btn.addEventListener("click", (e) => {
      e.stopPropagation();
      const id = btn.getAttribute("data-pack-delete");
      showConfirmModal({
        title: "Delete Custom Pack?",
        body: "This removes the custom pack from this browser.",
        confirmLabel: "Delete",
        onConfirm: () => actions.packsDeleteCustom(id)
      });
    });
  });

  container.querySelectorAll("[data-pack-open]").forEach((card) => {
    card.addEventListener("click", () => {
      const id = card.getAttribute("data-pack-open");
      const pack = state.allPacks.find((p) => p.id === id);
      if (pack) openPackDetailModal(pack, state, actions);
    });
  });
}

function openAiSettingsModal(state, actions) {
  const cfg = state.persisted.aiConfig ?? { apiKey: "", proxyUrl: "/api/gemini", mode: "auto" };
  showModal({
    title: "AI Refresh Settings",
    bodyHtml: `
      <div style="display:flex; flex-direction:column; gap:12px;">
        <div class="muted-text">For static hosting (like GitHub Pages or Netlify Drop), enter a Gemini API key saved locally in this browser. If deploying to Vercel with GEMINI_API_KEY set on the server, leave the key blank and use Auto / Proxy.</div>
        <div>
          <label class="field-label" for="ai-cfg-key">Gemini API Key (stored only on this device)</label>
          <input id="ai-cfg-key" class="field" type="password" placeholder="AIza..." value="${escapeHtml(cfg.apiKey)}" autocomplete="off" />
        </div>
        <div>
          <label class="field-label" for="ai-cfg-proxy">Serverless Proxy Endpoint (optional)</label>
          <input id="ai-cfg-proxy" class="field" type="text" placeholder="/api/gemini" value="${escapeHtml(cfg.proxyUrl)}" autocomplete="off" />
        </div>
      </div>
    `,
    actionsHtml: `
      <button type="button" class="btn btn-outline flex-1" id="ai-cfg-cancel">Cancel</button>
      <button type="button" class="btn btn-primary flex-1" id="ai-cfg-save">Save Settings</button>
    `,
    onMount: () => {
      document.getElementById("ai-cfg-cancel")?.addEventListener("click", closeModal);
      document.getElementById("ai-cfg-save")?.addEventListener("click", () => {
        const apiKey = document.getElementById("ai-cfg-key").value.trim();
        const proxyUrl = document.getElementById("ai-cfg-proxy").value.trim() || "/api/gemini";
        actions.packsSaveAiConfig({ apiKey, proxyUrl, mode: apiKey ? "key" : "auto" });
        closeModal();
        showToast("AI settings saved.");
      });
    }
  });
}

function openAiCreateModal(state, actions) {
  let targetGame = PackTargetGame.IMPOSTER;
  let mode = GameMode.WORDS;
  let batchSize = 15;

  const render = () => {
    showModal({
      title: "Generate New AI Pack",
      bodyHtml: `
        <div style="display:flex; flex-direction:column; gap:12px;">
          <div>
            <label class="field-label" for="ai-topic">Pack Topic</label>
            <input id="ai-topic" class="field" type="text" placeholder="e.g. Retro Arcade, Cozy Baking, Ocean Life" autocomplete="off" />
          </div>
          <div>
            <div class="field-label">Target Game</div>
            <div class="flow-row">
              <button type="button" class="chip ${targetGame === PackTargetGame.IMPOSTER ? "selected" : ""}" data-ai-tg="IMPOSTER">Imposter</button>
              <button type="button" class="chip ${targetGame === PackTargetGame.JUST_ONE ? "selected-secondary" : ""}" data-ai-tg="JUST_ONE">Just One (1-Word)</button>
            </div>
          </div>
          ${
            targetGame === PackTargetGame.IMPOSTER
              ? `
            <div>
              <div class="field-label">Mode</div>
              <div class="flow-row">
                <button type="button" class="chip ${mode === GameMode.WORDS ? "selected" : ""}" data-ai-mode="WORDS">Words</button>
                <button type="button" class="chip ${mode === GameMode.QUESTIONS ? "selected" : ""}" data-ai-mode="QUESTIONS">Questions</button>
              </div>
            </div>
          `
              : ""
          }
          <div>
            <div class="field-label">Items to Generate</div>
            <div class="flow-row">
              ${[10, 15, 20]
                .map((n) => `<button type="button" class="chip ${batchSize === n ? "selected" : ""}" data-ai-size="${n}">${n} items</button>`)
                .join("")}
            </div>
          </div>
          <div id="ai-gen-status" class="muted-text"></div>
        </div>
      `,
      actionsHtml: `
        <button type="button" class="btn btn-outline flex-1" id="ai-create-cancel">Cancel</button>
        <button type="button" class="btn btn-primary flex-1" id="ai-create-go">${svg.sparkle} <span>Generate</span></button>
      `,
      onMount: () => {
        document.querySelectorAll("[data-ai-tg]").forEach((btn) => {
          btn.addEventListener("click", () => {
            targetGame = btn.getAttribute("data-ai-tg");
            if (targetGame === PackTargetGame.JUST_ONE) mode = GameMode.WORDS;
            render();
          });
        });
        document.querySelectorAll("[data-ai-mode]").forEach((btn) => {
          btn.addEventListener("click", () => {
            mode = btn.getAttribute("data-ai-mode");
            render();
          });
        });
        document.querySelectorAll("[data-ai-size]").forEach((btn) => {
          btn.addEventListener("click", () => {
            batchSize = Number(btn.getAttribute("data-ai-size"));
            render();
          });
        });
        document.getElementById("ai-create-cancel")?.addEventListener("click", closeModal);
        document.getElementById("ai-create-go")?.addEventListener("click", async () => {
          const topic = document.getElementById("ai-topic").value.trim();
          const statusEl = document.getElementById("ai-gen-status");
          const goBtn = document.getElementById("ai-create-go");
          if (!topic) {
            statusEl.innerHTML = `<span class="error-text">Enter a topic first.</span>`;
            return;
          }
          goBtn.disabled = true;
          statusEl.textContent = "Generating clean, describable prompts...";
          try {
            const crossAvoid = mode === GameMode.WORDS ? collectCrossGameAvoidWords(state.allPacks, targetGame) : [];
            const batch = await generateAiPackBatch({
              topic,
              mode,
              targetGame,
              count: batchSize,
              crossGameAvoidWords: crossAvoid,
              aiConfig: state.persisted.aiConfig
            });
            actions.packsCreateCustom({
              id: `custom_ai_${Date.now()}`,
              title: batch.packTitle,
              description: batch.description,
              mode,
              targetGame,
              wordItems: batch.wordItems,
              questionItems: batch.questionItems
            });
            closeModal();
            showToast(`Added "${batch.packTitle}"!`);
          } catch (err) {
            goBtn.disabled = false;
            statusEl.innerHTML = `<span class="error-text">${escapeHtml(err.message)}</span>`;
          }
        });
      }
    });
  };
  render();
}

function openRefreshAllModal(state, actions) {
  const playedSet = new Set(state.persisted.playedKeys);
  const lowPacks = state.allPacks.filter((p) => {
    const threshold = isPackForJustOne(p) ? 14 : 10;
    return getPackUnplayedCount(p, playedSet) < threshold;
  });
  const candidates = lowPacks.length ? lowPacks.slice(0, 4) : state.allPacks.slice(0, 3);

  showModal({
    title: "Manual Pack Refresh",
    bodyHtml: `
      <div style="display:flex; flex-direction:column; gap:10px;">
        <div class="muted-text">Adds 8 fresh, non-duplicate items to ${candidates.length} ${lowPacks.length ? "low-stock" : "featured"} packs (${candidates.map((p) => escapeHtml(p.title)).join(", ")}).</div>
        <div id="refresh-all-status" class="muted-text">Ready to refresh when you tap Start.</div>
      </div>
    `,
    actionsHtml: `
      <button type="button" class="btn btn-outline flex-1" id="refresh-cancel">Cancel</button>
      <button type="button" class="btn btn-primary flex-1" id="refresh-go">${svg.refresh} <span>Refresh ${candidates.length} Packs</span></button>
    `,
    onMount: () => {
      document.getElementById("refresh-cancel")?.addEventListener("click", closeModal);
      document.getElementById("refresh-go")?.addEventListener("click", async () => {
        const goBtn = document.getElementById("refresh-go");
        const statusEl = document.getElementById("refresh-all-status");
        goBtn.disabled = true;
        let updatedCount = 0;
        for (const pack of candidates) {
          statusEl.textContent = `Refreshing "${pack.title}" (${updatedCount + 1}/${candidates.length})...`;
          try {
            const existing =
              pack.mode === GameMode.WORDS
                ? pack.wordItems.map((w) => w.word)
                : pack.questionItems.map((q) => q.mainQuestion);
            const crossAvoid =
              pack.mode === GameMode.WORDS ? collectCrossGameAvoidWords(state.allPacks, pack.targetGame) : [];
            const batch = await generateAiPackBatch({
              topic: pack.title,
              mode: pack.mode,
              targetGame: pack.targetGame,
              count: 8,
              existingItems: existing,
              crossGameAvoidWords: crossAvoid,
              aiConfig: state.persisted.aiConfig
            });
            actions.packsAppendItems(pack.id, batch.wordItems, batch.questionItems);
            updatedCount++;
          } catch (err) {
            statusEl.innerHTML = `<span class="error-text">${escapeHtml(err.message)}</span>`;
            goBtn.disabled = false;
            return;
          }
        }
        closeModal();
        showToast(`Refreshed ${updatedCount} packs with fresh prompts!`);
      });
    }
  });
}

function openPackDetailModal(pack, state, actions) {
  const playedSet = new Set(state.persisted.playedKeys);
  const itemsHtml =
    pack.mode === GameMode.WORDS
      ? pack.wordItems
          .map((w) => {
            const played = playedSet.has(`W:${w.id}`);
            return `<span class="pill ${played ? "" : "primary"}" style="${played ? "opacity:0.55; text-decoration:line-through;" : ""}">${escapeHtml(w.word)}</span>`;
          })
          .join("")
      : pack.questionItems
          .map(
            (q) => `
          <div class="card low" style="padding:10px 12px; gap:4px;">
            <div style="font-weight:650; font-size:14px;">${escapeHtml(q.mainQuestion)}</div>
            <div class="muted-text" style="font-size:13px;">Imposter: ${escapeHtml(q.imposterQuestion)}</div>
          </div>
        `
          )
          .join("");

  showModal({
    title: pack.title,
    bodyHtml: `
      <div style="display:flex; flex-direction:column; gap:12px;">
        <div class="muted-text">${escapeHtml(pack.description)}</div>
        <div id="pack-detail-status" class="muted-text"></div>
        <div class="${pack.mode === GameMode.WORDS ? "flow-row" : ""}" style="${pack.mode === GameMode.QUESTIONS ? "display:flex; flex-direction:column; gap:8px;" : ""}">
          ${itemsHtml}
        </div>
      </div>
    `,
    actionsHtml: `
      ${pack.isCustom ? `<button type="button" class="btn btn-outline" id="pack-edit-btn">Edit</button>` : ""}
      <button type="button" class="btn btn-primary flex-1" id="pack-ai-topup">${svg.sparkle} <span>Add 10 Fresh with AI</span></button>
    `,
    onMount: () => {
      document.getElementById("pack-edit-btn")?.addEventListener("click", () => {
        closeModal();
        openPackEditorModal(pack, actions);
      });
      document.getElementById("pack-ai-topup")?.addEventListener("click", async () => {
        const btn = document.getElementById("pack-ai-topup");
        const statusEl = document.getElementById("pack-detail-status");
        btn.disabled = true;
        statusEl.textContent = "Generating 10 fresh items...";
        try {
          const existing =
            pack.mode === GameMode.WORDS
              ? pack.wordItems.map((w) => w.word)
              : pack.questionItems.map((q) => q.mainQuestion);
          const crossAvoid =
            pack.mode === GameMode.WORDS ? collectCrossGameAvoidWords(state.allPacks, pack.targetGame) : [];
          const batch = await generateAiPackBatch({
            topic: pack.title,
            mode: pack.mode,
            targetGame: pack.targetGame,
            count: 10,
            existingItems: existing,
            crossGameAvoidWords: crossAvoid,
            aiConfig: state.persisted.aiConfig
          });
          actions.packsAppendItems(pack.id, batch.wordItems, batch.questionItems);
          closeModal();
          showToast(`Added ${batch.wordItems.length || batch.questionItems.length} fresh items!`);
        } catch (err) {
          btn.disabled = false;
          statusEl.innerHTML = `<span class="error-text">${escapeHtml(err.message)}</span>`;
        }
      });
    }
  });
}

function openPackEditorModal(existingPack, actions) {
  let title = existingPack?.title ?? "";
  let description = existingPack?.description ?? "";
  let targetGame = existingPack?.targetGame ?? PackTargetGame.IMPOSTER;
  let mode = existingPack?.mode ?? GameMode.WORDS;
  let wordLines = (existingPack?.wordItems ?? []).map((w) => w.word).join("\n");
  let qLines = (existingPack?.questionItems ?? []).map((q) => `${q.mainQuestion} | ${q.imposterQuestion}`).join("\n");

  const render = () => {
    showModal({
      title: existingPack ? "Edit Custom Pack" : "New Custom Pack",
      bodyHtml: `
        <div style="display:flex; flex-direction:column; gap:12px;">
          <div>
            <label class="field-label" for="ed-title">Pack Title</label>
            <input id="ed-title" class="field" type="text" value="${escapeHtml(title)}" placeholder="e.g. Family Inside Jokes" />
          </div>
          <div>
            <label class="field-label" for="ed-desc">Description</label>
            <input id="ed-desc" class="field" type="text" value="${escapeHtml(description)}" placeholder="Short description" />
          </div>
          <div>
            <div class="field-label">Target Game</div>
            <div class="flow-row">
              <button type="button" class="chip ${targetGame === PackTargetGame.IMPOSTER ? "selected" : ""}" data-ed-tg="IMPOSTER">Imposter</button>
              <button type="button" class="chip ${targetGame === PackTargetGame.JUST_ONE ? "selected-secondary" : ""}" data-ed-tg="JUST_ONE">Just One</button>
            </div>
          </div>
          ${
            targetGame === PackTargetGame.IMPOSTER
              ? `
            <div>
              <div class="field-label">Mode</div>
              <div class="flow-row">
                <button type="button" class="chip ${mode === GameMode.WORDS ? "selected" : ""}" data-ed-mode="WORDS">Words</button>
                <button type="button" class="chip ${mode === GameMode.QUESTIONS ? "selected" : ""}" data-ed-mode="QUESTIONS">Questions</button>
              </div>
            </div>
          `
              : ""
          }
          ${
            mode === GameMode.WORDS
              ? `
            <div>
              <label class="field-label" for="ed-words">Words (one per line)</label>
              <textarea id="ed-words" class="field textarea-field" placeholder="Telescope&#10;Volcano&#10;Croissant">${escapeHtml(wordLines)}</textarea>
            </div>
          `
              : `
            <div>
              <label class="field-label" for="ed-qs">Question Pairs (Crew Question | Imposter Question, one per line)</label>
              <textarea id="ed-qs" class="field textarea-field" placeholder="Best pizza topping? | Worst pizza topping?">${escapeHtml(qLines)}</textarea>
            </div>
          `
          }
          <div id="ed-error" class="error-text"></div>
        </div>
      `,
      actionsHtml: `
        <button type="button" class="btn btn-outline flex-1" id="ed-cancel">Cancel</button>
        <button type="button" class="btn btn-primary flex-1" id="ed-save">Save Pack</button>
      `,
      onMount: () => {
        const syncInputs = () => {
          title = document.getElementById("ed-title")?.value ?? title;
          description = document.getElementById("ed-desc")?.value ?? description;
          if (mode === GameMode.WORDS) {
            wordLines = document.getElementById("ed-words")?.value ?? wordLines;
          } else {
            qLines = document.getElementById("ed-qs")?.value ?? qLines;
          }
        };
        document.querySelectorAll("[data-ed-tg]").forEach((btn) => {
          btn.addEventListener("click", () => {
            syncInputs();
            targetGame = btn.getAttribute("data-ed-tg");
            if (targetGame === PackTargetGame.JUST_ONE) mode = GameMode.WORDS;
            render();
          });
        });
        document.querySelectorAll("[data-ed-mode]").forEach((btn) => {
          btn.addEventListener("click", () => {
            syncInputs();
            mode = btn.getAttribute("data-ed-mode");
            render();
          });
        });
        document.getElementById("ed-cancel")?.addEventListener("click", closeModal);
        document.getElementById("ed-save")?.addEventListener("click", () => {
          syncInputs();
          const cleanTitle = title.trim();
          const errEl = document.getElementById("ed-error");
          if (!cleanTitle) {
            errEl.textContent = "Enter a pack title.";
            return;
          }
          const stamp = Date.now();
          if (mode === GameMode.WORDS) {
            const words = wordLines
              .split(/\n/)
              .map((s) => s.trim())
              .filter(Boolean);
            if (!words.length) {
              errEl.textContent = "Add at least one word.";
              return;
            }
            const packObj = {
              id: existingPack?.id ?? `custom_${stamp}`,
              title: cleanTitle,
              description: description.trim() || `Custom ${cleanTitle} pack.`,
              mode: GameMode.WORDS,
              targetGame,
              wordItems: words.map((word, idx) => ({ id: `cw_${stamp}_${idx}`, category: cleanTitle, word })),
              questionItems: []
            };
            if (existingPack) actions.packsUpdateCustom(packObj);
            else actions.packsCreateCustom(packObj);
          } else {
            const pairs = qLines
              .split(/\n/)
              .map((line) => line.split("|").map((p) => p.trim()))
              .filter((parts) => parts.length >= 2 && parts[0] && parts[1]);
            if (!pairs.length) {
              errEl.textContent = "Add at least one pair formatted as: Crew Question | Imposter Question";
              return;
            }
            const packObj = {
              id: existingPack?.id ?? `custom_${stamp}`,
              title: cleanTitle,
              description: description.trim() || `Custom ${cleanTitle} questions.`,
              mode: GameMode.QUESTIONS,
              targetGame: PackTargetGame.IMPOSTER,
              wordItems: [],
              questionItems: pairs.map(([mainQuestion, imposterQuestion], idx) => ({
                id: `cq_${stamp}_${idx}`,
                category: cleanTitle,
                mainQuestion,
                imposterQuestion
              }))
            };
            if (existingPack) actions.packsUpdateCustom(packObj);
            else actions.packsCreateCustom(packObj);
          }
          closeModal();
          showToast(`Saved "${cleanTitle}"!`);
        });
      }
    });
  };
  render();
}
