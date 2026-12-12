import { svg } from "../icons.js";
import {
  GameMode,
  PackTargetGame,
  getPackItemCount,
  getPackUnplayedCount,
  isActYourAgeQuestionValid,
  isBlankSlateCueValid,
  isHerdMentalityQuestionValid,
  isPackForActYourAge,
  isPackForBlankSlate,
  isPackForHerdMentality,
  isPackForImposter,
  isPackForJustOne
} from "../logic.js";
import { DEFAULT_GITHUB_REPO, formatCatalogSourceDisplay } from "../sync.js";
import {
  closeModal,
  escapeHtml,
  renderBottomNav,
  showConfirmModal,
  showModal,
  showToast
} from "./components.js";

function formatSyncTime(iso) {
  if (!iso) return "Never";
  try {
    const d = new Date(iso);
    return d.toLocaleString(undefined, { month: "short", day: "numeric", hour: "numeric", minute: "2-digit" });
  } catch {
    return "Recently";
  }
}

export function renderPacksScreen(state) {
  const playedSet = new Set(state.persisted.playedKeys);
  const filterTarget = state.packsFilterTarget ?? "ALL";
  const filterMode = state.packsFilterMode ?? "ALL";

  const filteredPacks = state.allPacks.filter((p) => {
    const targetMatch =
      filterTarget === "ALL" ||
      (filterTarget === "IMPOSTER" && isPackForImposter(p)) ||
      (filterTarget === "JUST_ONE" && isPackForJustOne(p)) ||
      (filterTarget === "ACT_YOUR_AGE" && isPackForActYourAge(p)) ||
      (filterTarget === "HERD_MENTALITY" && isPackForHerdMentality(p)) ||
      (filterTarget === "BLANK_SLATE" && isPackForBlankSlate(p));
    const modeMatch =
      filterMode === "ALL" ||
      (filterMode === "WORDS" && p.mode === GameMode.WORDS) ||
      (filterMode === "QUESTIONS" && p.mode === GameMode.QUESTIONS);
    return targetMatch && modeMatch;
  });

  const visiblePacks = [...filteredPacks].sort(
    (a, b) => Number(Boolean(b.isCustom)) - Number(Boolean(a.isCustom))
  );

  const isOnline = typeof navigator === "undefined" ? true : navigator.onLine !== false;
  const syncCfg = state.persisted.syncConfig ?? {};
  const syncStatus = state.syncStatus ?? { type: "idle", message: "" };
  const sourceDisplay = formatCatalogSourceDisplay(syncCfg.customUrl);

  let statusHtml = "";
  if (syncStatus.type === "syncing") {
    statusHtml = `<div class="card low" style="padding:10px 12px;"><div style="font-weight:650; font-size:13px;">Syncing weekly packs from GitHub...</div></div>`;
  } else if (syncStatus.type === "synced") {
    statusHtml = `<div class="card secondary-tint" style="padding:10px 12px;"><div style="font-weight:700; font-size:13px;">${escapeHtml(syncStatus.message)}</div></div>`;
  } else if (syncStatus.type === "uptodate") {
    statusHtml = `<div class="card low" style="padding:10px 12px;"><div style="font-weight:650; font-size:13px;">All packs are up to date.</div></div>`;
  } else if (syncStatus.type === "error") {
    statusHtml = `<div class="card tertiary-tint" style="padding:10px 12px;"><div class="error-text">${escapeHtml(syncStatus.message)}</div></div>`;
  }

  return `
    <div class="screen-frame">
      <div class="top-header">
        <div class="top-header-text" style="padding-left:6px;">
          <h1>Word &amp; Question Packs</h1>
          <div class="subtitle">Smart no-repeat deck · Weekly GitHub drops</div>
        </div>
        <button type="button" class="btn btn-primary btn-sm" id="packs-new-custom">${svg.add} <span>New Pack</span></button>
      </div>

      <div class="screen-scroll with-bottom-nav">
        <div class="card primary-tint">
          <div class="row-between">
            <div class="row-gap">
              <span style="color:var(--primary); display:inline-flex;">${svg.sync}</span>
              <span style="font-weight:750; font-size:16px;">Shared Pack Sync</span>
            </div>
            <div class="row-gap" style="gap:6px;">
              <span class="pill primary">Fridays · Weekly Drops</span>
              <span class="pill ${isOnline ? "secondary" : "tertiary"}">${isOnline ? "Online" : "Offline"}</span>
            </div>
          </div>
          <div class="muted-text">
            New prompts and Act Your Age questions sync directly from GitHub with zero duplicates.
          </div>
          ${statusHtml}
          <div class="row-between" style="background:var(--surface); padding:10px 12px; border-radius:14px; border:1px solid var(--outline-variant);">
            <div style="flex:1;">
              <div style="font-weight:700; font-size:14px;">Auto-sync on startup</div>
              <div class="muted-text" style="font-size:12px;">
                Wi-Fi or cellular · Last checked: ${escapeHtml(formatSyncTime(syncCfg.lastSyncedAt))}${syncCfg.catalogVersion ? ` · v${escapeHtml(syncCfg.catalogVersion)}` : ""}
              </div>
            </div>
            <button
              type="button"
              id="packs-auto-sync-toggle"
              class="switch-btn ${syncCfg.autoSync ? "on" : ""}"
              role="switch"
              aria-checked="${syncCfg.autoSync ? "true" : "false"}"
              aria-label="Toggle auto-sync on startup"
            >
              <span class="switch-knob"></span>
            </button>
          </div>
          <div class="flow-row">
            <button type="button" class="btn btn-primary btn-sm" id="packs-sync-now" ${isOnline && syncStatus.type !== "syncing" ? "" : "disabled"}>
              ${svg.sync} <span>${syncStatus.type === "syncing" ? "Syncing..." : "Sync Fresh Packs Now"}</span>
            </button>
            <button type="button" class="btn btn-outline btn-sm" id="packs-source-btn">
              ${svg.link} <span>Source: ${escapeHtml(sourceDisplay)}</span>
            </button>
          </div>
        </div>

        <div style="display:flex; flex-direction:column; gap:8px;">
          <div class="row-between">
            <div class="flow-row">
              <button type="button" class="chip ${filterTarget === "ALL" ? "selected" : ""}" data-packs-target="ALL">All (${state.allPacks.length})</button>
              <button type="button" class="chip ${filterTarget === "IMPOSTER" ? "selected" : ""}" data-packs-target="IMPOSTER">Imposter</button>
              <button type="button" class="chip ${filterTarget === "JUST_ONE" ? "selected-secondary" : ""}" data-packs-target="JUST_ONE">Just One</button>
              <button type="button" class="chip ${filterTarget === "ACT_YOUR_AGE" ? "selected-secondary" : ""}" data-packs-target="ACT_YOUR_AGE">Act Your Age</button>
              <button type="button" class="chip ${filterTarget === "HERD_MENTALITY" ? "selected-pink" : ""}" data-packs-target="HERD_MENTALITY">Herd Mentality</button>
              <button type="button" class="chip ${filterTarget === "BLANK_SLATE" ? "selected-secondary" : ""}" data-packs-target="BLANK_SLATE">Blank Slate</button>
            </div>
            ${
              state.persisted.playedKeys.length > 0
                ? `<button type="button" class="btn-text" id="packs-reset-played" style="font-size:13px;">Reset History (${state.persisted.playedKeys.length})</button>`
                : ""
            }
          </div>

          ${
            filterTarget !== "ACT_YOUR_AGE" && filterTarget !== "HERD_MENTALITY" && filterTarget !== "BLANK_SLATE"
              ? `
            <div class="flow-row">
              <button type="button" class="chip ${filterMode === "WORDS" ? "selected" : ""}" data-packs-mode="WORDS">Words</button>
              <button type="button" class="chip ${filterMode === "QUESTIONS" ? "selected" : ""}" data-packs-mode="QUESTIONS">Questions</button>
            </div>
          `
              : ""
          }
        </div>

        <div style="display:flex; flex-direction:column; gap:10px;">
          ${visiblePacks
            .map((pack) => {
              const total = getPackItemCount(pack);
              const unplayed = getPackUnplayedCount(pack, playedSet);
              const isAgeDeck = isPackForActYourAge(pack);
              const isHerdDeck = isPackForHerdMentality(pack);
              const isBlankSlateDeck = isPackForBlankSlate(pack);
              const isShared = pack.targetGame === PackTargetGame.SHARED;
              const targetLabel = isBlankSlateDeck
                ? "Blank Slate"
                : isHerdDeck
                ? "Herd Mentality"
                : isAgeDeck
                ? "Act Your Age"
                : isShared
                ? "Both Games"
                : isPackForJustOne(pack)
                ? "Just One"
                : "Imposter";
              const targetPillClass = isHerdDeck
                ? "pink-cow"
                : isBlankSlateDeck || isAgeDeck || isPackForJustOne(pack)
                ? "secondary"
                : isShared
                ? "buttercream"
                : "primary";
              const modeLabel = isBlankSlateDeck
                ? "Word Cues"
                : isHerdDeck
                ? "Herd Prompts"
                : pack.mode === GameMode.AGE_QUESTIONS
                ? "Age Deck"
                : pack.mode === GameMode.WORDS
                ? "Words"
                : "Questions";
              const countLabel = isAgeDeck ? `${total} cards` : `${unplayed}/${total} fresh`;

              return `
                <div class="card clickable" data-pack-open="${escapeHtml(pack.id)}" style="gap:8px;">
                  <div class="row-between">
                    <div style="font-weight:750; font-size:17px;">${escapeHtml(pack.title)}</div>
                    <span class="pill ${targetPillClass}">${targetLabel}</span>
                  </div>
                  <div class="muted-text">${escapeHtml(pack.description)}</div>
                  <div class="row-between">
                    <div class="flow-row">
                      <span class="pill">${modeLabel}</span>
                      <span class="pill ${isAgeDeck || unplayed >= 6 ? "secondary" : "tertiary"}">${countLabel}</span>
                      ${pack.isCustom ? `<span class="pill buttercream">Custom</span>` : ""}
                    </div>
                    ${
                      pack.isCustom
                        ? `
                      <div class="row-gap" style="gap:4px;">
                        <button type="button" class="icon-btn" data-pack-edit="${escapeHtml(pack.id)}" aria-label="Edit custom pack">${svg.edit}</button>
                        <button type="button" class="icon-btn" data-pack-delete="${escapeHtml(pack.id)}" aria-label="Delete custom pack">${svg.trash}</button>
                      </div>
                    `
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
  container.querySelectorAll("[data-packs-target]").forEach((btn) => {
    btn.addEventListener("click", () =>
      actions.packsSetFilterTarget(btn.getAttribute("data-packs-target"))
    );
  });
  container.querySelectorAll("[data-packs-mode]").forEach((btn) => {
    btn.addEventListener("click", () =>
      actions.packsToggleFilterMode(btn.getAttribute("data-packs-mode"))
    );
  });

  document.getElementById("packs-reset-played")?.addEventListener("click", () => {
    showConfirmModal({
      title: "Reset Played Word History?",
      body: "All built-in and custom words will be marked as fresh and unplayed again.",
      confirmLabel: "Reset History",
      onConfirm: () => actions.packsResetPlayedHistory()
    });
  });

  document.getElementById("packs-auto-sync-toggle")?.addEventListener("click", () => {
    actions.packsToggleAutoSync();
  });

  document.getElementById("packs-sync-now")?.addEventListener("click", () => {
    actions.packsSyncNow(true);
  });

  document.getElementById("packs-source-btn")?.addEventListener("click", () => {
    openGitHubSourceModal(state, actions);
  });

  document.getElementById("packs-new-custom")?.addEventListener("click", () => {
    openPackEditorModal(null, actions);
  });

  container.querySelectorAll("[data-pack-edit]").forEach((btn) => {
    btn.addEventListener("click", (e) => {
      e.stopPropagation();
      const id = btn.getAttribute("data-pack-edit");
      const pack = state.allPacks.find((p) => p.id === id);
      if (pack) openPackEditorModal(pack, actions);
    });
  });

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

function openGitHubSourceModal(state, actions) {
  const currentUrl = state.persisted.syncConfig?.customUrl ?? "";
  showModal({
    title: "GitHub Catalog Source",
    bodyHtml: `
      <div style="display:flex; flex-direction:column; gap:12px;">
        <div class="muted-text">
          Enter a GitHub repository (like <strong>${DEFAULT_GITHUB_REPO}</strong>) or a full <code>https://</code> link to your <code>catalog.json</code>. Leave blank to sync from this site's bundled catalog and the default repository.
        </div>
        <div>
          <label class="field-label" for="gh-source-input">GitHub Repo or catalog.json URL</label>
          <input id="gh-source-input" class="field" type="text" placeholder="${DEFAULT_GITHUB_REPO}" value="${escapeHtml(currentUrl)}" autocomplete="off" />
        </div>
        <div>
          <button type="button" class="btn btn-outline btn-sm" id="gh-source-reset">Reset to ${DEFAULT_GITHUB_REPO}</button>
        </div>
        <div id="gh-source-err" class="error-text"></div>
      </div>
    `,
    actionsHtml: `
      <button type="button" class="btn btn-outline flex-1" id="gh-source-cancel">Cancel</button>
      <button type="button" class="btn btn-primary flex-1" id="gh-source-save">${svg.sync} <span>Save &amp; Sync</span></button>
    `,
    onMount: () => {
      document.getElementById("gh-source-cancel")?.addEventListener("click", closeModal);
      document.getElementById("gh-source-reset")?.addEventListener("click", () => {
        const input = document.getElementById("gh-source-input");
        if (input) input.value = "";
      });
      document.getElementById("gh-source-save")?.addEventListener("click", async () => {
        const raw = document.getElementById("gh-source-input")?.value.trim() ?? "";
        const errEl = document.getElementById("gh-source-err");
        try {
          await actions.packsSaveSyncSourceAndSync(raw);
          closeModal();
        } catch (err) {
          if (errEl) errEl.textContent = err?.message || "Invalid GitHub catalog source.";
        }
      });
    }
  });
}

function openPackDetailModal(pack, state, actions) {
  const playedSet = new Set(state.persisted.playedKeys);
  const isAgeDeck = isPackForActYourAge(pack);
  const isHerdDeck = isPackForHerdMentality(pack);
  const isBlankSlateDeck = isPackForBlankSlate(pack);
  const isListDeck = isAgeDeck || isHerdDeck || isBlankSlateDeck;

  let itemsHtml = "";
  if (pack.mode === GameMode.QUESTIONS) {
    itemsHtml = pack.questionItems
      .map(
        (q) => `
          <div class="card low" style="padding:10px 12px; gap:4px;">
            <div style="font-weight:650; font-size:14px;">${escapeHtml(q.mainQuestion)}</div>
            <div class="muted-text" style="font-size:13px;">Imposter: ${escapeHtml(q.imposterQuestion)}</div>
          </div>
        `
      )
      .join("");
  } else if (isListDeck) {
    itemsHtml = pack.wordItems
      .map(
        (w, idx) => {
          const played = (isHerdDeck || isBlankSlateDeck) && playedSet.has(`W:${w.id}`);
          return `
          <div class="card low" style="padding:10px 12px; gap:4px; ${played ? "opacity:0.6;" : ""}">
            <div class="row-gap" style="gap:8px; align-items:flex-start;">
              <span class="order-badge ${isHerdDeck ? "" : "secondary"}" style="width:24px; height:24px; font-size:11px; ${isHerdDeck ? "background:#FCE0EA; color:#881B45;" : ""}">${idx + 1}</span>
              <div style="font-size:14px; font-weight:600; flex:1; ${played ? "text-decoration:line-through;" : ""}">${escapeHtml(w.word)}</div>
              ${played ? `<span class="pill">Played</span>` : ""}
            </div>
          </div>
        `;
        }
      )
      .join("");
  } else {
    itemsHtml = pack.wordItems
      .map((w) => {
        const played = playedSet.has(`W:${w.id}`);
        return `<span class="pill ${played ? "" : "primary"}" style="${played ? "opacity:0.55; text-decoration:line-through;" : ""}">${escapeHtml(w.word)}</span>`;
      })
      .join("");
  }

  showModal({
    title: pack.title,
    badgeHtml: `<span class="pill ${isHerdDeck ? "pink-cow" : isBlankSlateDeck || isAgeDeck || isPackForJustOne(pack) ? "secondary" : "primary"}">${getPackItemCount(pack)} items</span>`,
    bodyHtml: `
      <div style="display:flex; flex-direction:column; gap:12px;">
        <div class="muted-text">${escapeHtml(pack.description)}</div>
        <div class="${pack.mode === GameMode.WORDS && !isListDeck ? "flow-row" : ""}" style="${pack.mode !== GameMode.WORDS || isListDeck ? "display:flex; flex-direction:column; gap:8px;" : ""}">
          ${itemsHtml}
        </div>
      </div>
    `,
    actionsHtml: `
      ${pack.isCustom ? `<button type="button" class="btn btn-outline flex-1" id="pack-edit-btn">${svg.edit} <span>Edit Pack</span></button>` : ""}
      <button type="button" class="btn btn-primary flex-1" id="pack-detail-close">Done</button>
    `,
    onMount: () => {
      document.getElementById("pack-detail-close")?.addEventListener("click", closeModal);
      document.getElementById("pack-edit-btn")?.addEventListener("click", () => {
        closeModal();
        openPackEditorModal(pack, actions);
      });
    }
  });
}

function openPackEditorModal(existingPack, actions) {
  let title = existingPack?.title ?? "";
  let description = existingPack?.description ?? "";
  let categoryLabel =
    existingPack?.wordItems?.[0]?.category ??
    existingPack?.questionItems?.[0]?.category ??
    "";
  let targetGame = existingPack?.targetGame ?? PackTargetGame.IMPOSTER;
  let mode = existingPack?.mode ?? GameMode.WORDS;
  let wordLines = (existingPack?.wordItems ?? []).map((w) => w.word).join("\n");
  let qLines = (existingPack?.questionItems ?? [])
    .map((q) => `${q.mainQuestion} | ${q.imposterQuestion}`)
    .join("\n");

  const render = () => {
    const isAgeTarget = targetGame === PackTargetGame.ACT_YOUR_AGE;
    const isHerdTarget = targetGame === PackTargetGame.HERD_MENTALITY;
    const isBlankSlateTarget = targetGame === PackTargetGame.BLANK_SLATE;
    const isJustOneTarget = targetGame === PackTargetGame.JUST_ONE;
    const isSharedTarget = targetGame === PackTargetGame.SHARED;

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
            <label class="field-label" for="ed-cat">Category Label (optional)</label>
            <input id="ed-cat" class="field" type="text" value="${escapeHtml(categoryLabel)}" placeholder="Defaults to pack title" />
          </div>
          <div>
            <div class="field-label">Target Game</div>
            <div class="flow-row">
              <button type="button" class="chip ${targetGame === PackTargetGame.IMPOSTER ? "selected" : ""}" data-ed-tg="IMPOSTER">Imposter</button>
              <button type="button" class="chip ${isJustOneTarget ? "selected-secondary" : ""}" data-ed-tg="JUST_ONE">Just One</button>
              <button type="button" class="chip ${isSharedTarget ? "selected" : ""}" data-ed-tg="SHARED">Both Games</button>
              <button type="button" class="chip ${isAgeTarget ? "selected-secondary" : ""}" data-ed-tg="ACT_YOUR_AGE">Act Your Age</button>
              <button type="button" class="chip ${isHerdTarget ? "selected-pink" : ""}" data-ed-tg="HERD_MENTALITY">Herd Mentality</button>
              <button type="button" class="chip ${isBlankSlateTarget ? "selected-secondary" : ""}" data-ed-tg="BLANK_SLATE">Blank Slate</button>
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
            mode === GameMode.QUESTIONS
              ? `
            <div>
              <label class="field-label" for="ed-qs">Question Pairs (Crew Question | Imposter Question, one per line)</label>
              <textarea id="ed-qs" class="field textarea-field" placeholder="Best pizza topping? | Worst pizza topping?">${escapeHtml(qLines)}</textarea>
            </div>
          `
              : isAgeTarget
              ? `
            <div>
              <label class="field-label" for="ed-words">Act Your Age Questions (one per line, no direct age giveaways)</label>
              <textarea id="ed-words" class="field textarea-field" placeholder="What does your ideal Saturday morning look like?&#10;What was your favorite way to get around town?">${escapeHtml(wordLines)}</textarea>
            </div>
          `
              : isHerdTarget
              ? `
            <div>
              <label class="field-label" for="ed-words">Herd Mentality Prompts (one per line, 10–150 characters)</label>
              <textarea id="ed-words" class="field textarea-field" placeholder="Name a food people eat with ketchup.&#10;What is the best movie snack?">${escapeHtml(wordLines)}</textarea>
            </div>
          `
              : isBlankSlateTarget
              ? `
            <div>
              <label class="field-label" for="ed-words">Blank Slate Word Cues (include ______ blank, one per line)</label>
              <textarea id="ed-words" class="field textarea-field" placeholder="Cream ______&#10;______ Out">${escapeHtml(wordLines)}</textarea>
            </div>
          `
              : `
            <div>
              <label class="field-label" for="ed-words">Words (one per line)</label>
              <textarea id="ed-words" class="field textarea-field" placeholder="Telescope&#10;Volcano&#10;Croissant">${escapeHtml(wordLines)}</textarea>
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
          categoryLabel = document.getElementById("ed-cat")?.value ?? categoryLabel;
          if (mode === GameMode.QUESTIONS) {
            qLines = document.getElementById("ed-qs")?.value ?? qLines;
          } else {
            wordLines = document.getElementById("ed-words")?.value ?? wordLines;
          }
        };
        document.querySelectorAll("[data-ed-tg]").forEach((btn) => {
          btn.addEventListener("click", () => {
            syncInputs();
            targetGame = btn.getAttribute("data-ed-tg");
            if (targetGame === PackTargetGame.JUST_ONE || targetGame === PackTargetGame.SHARED) {
              mode = GameMode.WORDS;
            } else if (targetGame === PackTargetGame.ACT_YOUR_AGE) {
              mode = GameMode.AGE_QUESTIONS;
            } else if (targetGame === PackTargetGame.HERD_MENTALITY) {
              mode = GameMode.HERD_QUESTIONS;
            } else if (targetGame === PackTargetGame.BLANK_SLATE) {
              mode = GameMode.BLANK_SLATE_CUES;
            } else if (
              mode === GameMode.AGE_QUESTIONS ||
              mode === GameMode.HERD_QUESTIONS ||
              mode === GameMode.BLANK_SLATE_CUES
            ) {
              mode = GameMode.WORDS;
            }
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
          const cleanCategory = categoryLabel.trim() || cleanTitle;
          const errEl = document.getElementById("ed-error");
          if (!cleanTitle) {
            errEl.textContent = "Enter a pack title.";
            return;
          }
          const stamp = Date.now();
          if (mode === GameMode.QUESTIONS) {
            const pairs = qLines
              .split(/\n/)
              .map((line) => line.split("|").map((p) => p.trim()))
              .filter((parts) => parts.length >= 2 && parts[0] && parts[1]);
            if (!pairs.length) {
              errEl.textContent =
                "Add at least one pair formatted as: Crew Question | Imposter Question";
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
                category: cleanCategory,
                mainQuestion,
                imposterQuestion
              }))
            };
            if (existingPack) actions.packsUpdateCustom(packObj);
            else actions.packsCreateCustom(packObj);
          } else {
            const rawLines = wordLines
              .split(/\n/)
              .map((s) => s.trim())
              .filter(Boolean);
            const filtered =
              mode === GameMode.AGE_QUESTIONS
                ? rawLines.filter(isActYourAgeQuestionValid)
                : mode === GameMode.HERD_QUESTIONS
                ? rawLines.filter(isHerdMentalityQuestionValid)
                : mode === GameMode.BLANK_SLATE_CUES
                ? rawLines.filter(isBlankSlateCueValid)
                : rawLines;
            if (!filtered.length) {
              errEl.textContent =
                mode === GameMode.AGE_QUESTIONS
                  ? "Add valid non-giveaway Act Your Age questions (10–150 characters)."
                  : mode === GameMode.HERD_QUESTIONS
                  ? "Add valid Herd Mentality prompts (10–150 characters)."
                  : mode === GameMode.BLANK_SLATE_CUES
                  ? "Add valid Blank Slate cues with ___ blanks (e.g. \"Cream ______\")."
                  : "Add at least one word.";
              return;
            }
            const prefix =
              mode === GameMode.AGE_QUESTIONS
                ? "ca"
                : mode === GameMode.HERD_QUESTIONS
                ? "chm"
                : mode === GameMode.BLANK_SLATE_CUES
                ? "cbs"
                : "cw";
            const packObj = {
              id: existingPack?.id ?? `custom_${stamp}`,
              title: cleanTitle,
              description:
                description.trim() ||
                (mode === GameMode.AGE_QUESTIONS
                  ? `Custom ${cleanTitle} age deck.`
                  : mode === GameMode.HERD_QUESTIONS
                  ? `Custom ${cleanTitle} herd prompts.`
                  : mode === GameMode.BLANK_SLATE_CUES
                  ? `Custom ${cleanTitle} word cues.`
                  : `Custom ${cleanTitle} pack.`),
              mode,
              targetGame,
              wordItems: filtered.map((word, idx) => ({
                id: `${prefix}_${stamp}_${idx}`,
                category: cleanCategory,
                word
              })),
              questionItems: []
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
