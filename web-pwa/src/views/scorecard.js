import { svg } from "../icons.js";
import {
  SCORECARD_END_REASONS,
  SCORECARD_SORT_MODES,
  SCORECARD_WIN_MODES,
  evaluateScorecard,
  parsePlayerNamesList,
  parseSignedScoreInput
} from "../logic.js";
import { closeModal, escapeHtml, showModal, showToast } from "./components.js";

function attachVerticalDragReorder({ root, rowSelector, handleSelector, onReorder }) {
  if (!root) return;
  root.querySelectorAll(handleSelector).forEach((handle) => {
    handle.addEventListener("pointerdown", (e) => {
      if (e.button !== undefined && e.button !== 0 && e.pointerType === "mouse") return;
      const row = handle.closest(rowSelector);
      const listParent = row?.parentElement;
      if (!row || !listParent) return;
      const rows = Array.from(listParent.querySelectorAll(`:scope > ${rowSelector}`));
      if (rows.length <= 1) return;

      const fromIdx = rows.indexOf(row);
      if (fromIdx === -1) return;

      e.preventDefault();
      try {
        handle.setPointerCapture(e.pointerId);
      } catch {
        // Fallback if capture unavailable
      }

      const startY = e.clientY;
      let currentIdx = fromIdx;
      const heights = rows.map((r) => r.getBoundingClientRect().height || 50);
      const rowTops = rows.map((r) => r.getBoundingClientRect().top);
      let shiftOffset = 0;

      row.classList.add("sc-row-dragging");
      rows.forEach((r) => {
        if (r !== row) r.style.transition = "transform 120ms ease";
      });

      const onMove = (ev) => {
        const dy = ev.clientY - startY;
        row.style.transform = `translateY(${dy}px)`;

        const draggedCenter = rowTops[fromIdx] + heights[fromIdx] / 2 + dy;
        let nextIdx = fromIdx;
        if (dy > 0) {
          for (let i = fromIdx + 1; i < rows.length; i++) {
            const center = rowTops[i] + heights[i] / 2;
            if (draggedCenter > center) nextIdx = i;
          }
        } else if (dy < 0) {
          for (let i = fromIdx - 1; i >= 0; i--) {
            const center = rowTops[i] + heights[i] / 2;
            if (draggedCenter < center) nextIdx = i;
          }
        }
        currentIdx = nextIdx;
        shiftOffset = heights[fromIdx];

        rows.forEach((r, idx) => {
          if (r === row) return;
          if (fromIdx < currentIdx && idx > fromIdx && idx <= currentIdx) {
            r.style.transform = `translateY(${-shiftOffset}px)`;
          } else if (fromIdx > currentIdx && idx >= currentIdx && idx < fromIdx) {
            r.style.transform = `translateY(${shiftOffset}px)`;
          } else {
            r.style.transform = "";
          }
        });
      };

      const finish = () => {
        handle.removeEventListener("pointermove", onMove);
        handle.removeEventListener("pointerup", finish);
        handle.removeEventListener("pointercancel", finish);
        row.classList.remove("sc-row-dragging");
        rows.forEach((r) => {
          r.style.transform = "";
          r.style.transition = "";
        });
        if (currentIdx !== fromIdx) {
          onReorder(fromIdx, currentIdx);
        }
      };

      handle.addEventListener("pointermove", onMove);
      handle.addEventListener("pointerup", finish);
      handle.addEventListener("pointercancel", finish);
    });
  });
}

export function renderScorecardScreen(state) {
  const sc = state.persisted.scorecardState || {
    players: [],
    roundCount: 1,
    scores: {},
    targetScore: null,
    targetRounds: null,
    winMode: SCORECARD_WIN_MODES.HIGHEST,
    sortMode: SCORECARD_SORT_MODES.MANUAL
  };
  const sortMode = sc.sortMode === SCORECARD_SORT_MODES.WINNING ? SCORECARD_SORT_MODES.WINNING : SCORECARD_SORT_MODES.MANUAL;
  const isWinningSort = sortMode === SCORECARD_SORT_MODES.WINNING;
  const targetRounds =
    typeof sc.targetRounds === "number" && Number.isFinite(sc.targetRounds) && sc.targetRounds >= 1
      ? Math.trunc(sc.targetRounds)
      : null;
  const ui = state.scorecardUi || {
    playerInput: "",
    rulesExpanded: sc.players.length === 0 || sc.targetScore !== null || targetRounds !== null
  };
  const evaluation = evaluateScorecard(sc);
  const recentPlayers = state.persisted.recentPlayers || [];
  const existingLower = new Set(sc.players.map((p) => p.name.trim().toLowerCase()));
  const hasUnaddedRecent = recentPlayers.some((n) => !existingLower.has(String(n).trim().toLowerCase()));
  const hasAnyScore = Object.values(sc.scores || {}).some((rm) => rm && Object.values(rm).some((v) => typeof v === "number"));

  const roundHeaders = Array.from({ length: sc.roundCount }, (_, r) => `<th>R${r + 1}</th>`).join("");
  const rowsHtml = evaluation.summaries
    .map((summary, playerIdx) => {
      const player = summary.player;
      const pScores = sc.scores?.[player.id] || {};
      const cellsHtml = Array.from({ length: sc.roundCount }, (_, r) => {
        const val = typeof pScores[r] === "number" ? pScores[r] : null;
        const pillCls = val === null ? "" : val < 0 ? "filled negative" : "filled";
        return `
          <td>
            <button
              type="button"
              class="sc-cell-btn"
              data-sc-cell="${escapeHtml(player.id)}:${r}"
              aria-label="${escapeHtml(player.name)} Round ${r + 1} score ${val === null ? "empty" : val}"
            >
              <span class="sc-cell-pill ${pillCls}">${val === null ? "—" : val}</span>
            </button>
          </td>
        `;
      }).join("");

      const totalCls = summary.isWinner
        ? "winner"
        : summary.isLeader
          ? "leader"
          : summary.total < 0
            ? "negative"
            : "";

      const canReorder = !isWinningSort && evaluation.summaries.length > 1;
      const showRank = isWinningSort && typeof summary.rank === "number";
      const rankColor = summary.isWinner
        ? "inherit"
        : summary.isLeader
          ? "var(--secondary)"
          : "var(--muted)";
      return `
        <tr data-sc-row="${playerIdx}">
          <td class="sc-sticky-left">
            <div class="sc-player-cell-inner">
              ${
                canReorder
                  ? `<button type="button" class="sc-drag-handle" data-sc-drag-handle="${playerIdx}" aria-label="Drag to reorder ${escapeHtml(player.name)}">${svg.dragHandle}</button>`
                  : showRank
                    ? `<span style="display:inline-flex; align-items:center; justify-content:center; width:30px; flex-shrink:0; font-size:12px; font-weight:800; font-variant-numeric:tabular-nums; color:${rankColor};">#${summary.rank}</span>`
                    : ""
              }
              <button
                type="button"
                class="sc-player-btn"
                data-sc-edit-player="${escapeHtml(player.id)}"
                aria-label="Edit player ${escapeHtml(player.name)}"
                style="${canReorder || showRank ? "" : "padding-left:10px;"}"
              >
                ${summary.isWinner || summary.isLeader ? `<span style="display:inline-flex; flex-shrink:0; color:${summary.isWinner ? "inherit" : "var(--secondary)"};">${svg.trophy.replace('width="26" height="26"', 'width="15" height="15"')}</span>` : ""}
                <span class="sc-player-name">${escapeHtml(player.name)}</span>
                <span style="display:inline-flex; flex-shrink:0; opacity:0.45; margin-left:auto;">${svg.edit.replace('width="18" height="18"', 'width="12" height="12"')}</span>
              </button>
            </div>
          </td>
          ${cellsHtml}
          <td class="sc-sticky-right sc-total-cell ${totalCls}">${summary.total}</td>
        </tr>
      `;
    })
    .join("");

  const winnerNames = evaluation.winners.map((w) => w.player.name).join(" & ");
  const isLowest = sc.winMode === SCORECARD_WIN_MODES.LOWEST;
  const modeLabel = isLowest ? "Lowest wins" : "Highest wins";
  const roundWord = targetRounds === 1 ? "round" : "rounds";
  const summaryParts = [modeLabel];
  if (sc.targetScore !== null) summaryParts.push(`Target: ${sc.targetScore}`);
  if (targetRounds !== null) summaryParts.push(`R${sc.roundCount}/${targetRounds}`);
  if (sc.targetScore === null && targetRounds === null) summaryParts.push("No limit");
  const rulesSummaryText = summaryParts.join(" · ");

  const winnerSubtitle = (() => {
    const winScore = evaluation.winners[0]?.total ?? 0;
    if (evaluation.endReason === SCORECARD_END_REASONS.BOTH) {
      return `Target ${sc.targetScore} & ${targetRounds} ${roundWord} reached — ${isLowest ? "lowest" : "highest"} total wins (${winScore}${isLowest ? "" : " pts"})`;
    }
    if (evaluation.endReason === SCORECARD_END_REASONS.ROUNDS) {
      return `Completed ${targetRounds} ${roundWord} — ${isLowest ? "lowest" : "highest"} total wins (${winScore}${isLowest ? "" : " pts"})`;
    }
    return isLowest
      ? `Target ${sc.targetScore} reached — lowest total wins (${winScore})`
      : `Reached target ${sc.targetScore} with ${winScore} pts`;
  })();

  const ruleExplanation = (() => {
    if (sc.targetScore !== null && targetRounds !== null) {
      return `Game ends as soon as anyone reaches ${sc.targetScore} pts or ${targetRounds} ${roundWord} finish — ${isLowest ? "lowest" : "highest"} total wins.`;
    }
    if (targetRounds !== null) {
      return `Game ends after ${targetRounds} ${roundWord} and crowns the ${isLowest ? "lowest" : "highest"} total.`;
    }
    return isLowest
      ? "Optional: set target pts, max rounds, or both. Reaching either ends the game and lowest total wins (great for Hearts, Uno, or Rummy)."
      : "Optional: set target pts, max rounds, or both. Reaching either ends the game and highest total wins.";
  })();

  return `
    <div class="screen-frame">
      <div class="top-bar">
        <button type="button" class="icon-btn" data-nav="home" aria-label="Back to Games">${svg.back}</button>
        <div class="top-bar-title" style="display:flex; align-items:center; gap:8px;">
          <span>Scorecard</span>
          <span class="pill secondary">Auto-saved</span>
        </div>
        ${
          sc.players.length > 0 || hasAnyScore
            ? `<button type="button" class="icon-btn" id="sc-reset-btn" aria-label="Reset or clear scorecard">${svg.refresh}</button>`
            : `<span style="width:44px;"></span>`
        }
      </div>

      <div class="screen-scroll">
        ${
          evaluation.gameOver && evaluation.winners.length > 0
            ? `
          <div class="card sc-winner-banner" style="padding:16px;">
            <div class="row-gap">
              <span style="display:inline-flex;">${svg.trophy}</span>
              <div style="flex:1;">
                <div style="font-size:17px; font-weight:800;">
                  ${evaluation.winners.length > 1 ? `Tie for Winner: ${escapeHtml(winnerNames)}!` : `Winner: ${escapeHtml(winnerNames)}!`}
                </div>
                <div style="font-size:13px; opacity:0.88;">${escapeHtml(winnerSubtitle)}</div>
              </div>
            </div>
          </div>
        `
            : ""
        }

        <div class="card" style="padding:0; overflow:hidden;">
          <button
            type="button"
            id="sc-rules-toggle"
            class="row-between"
            style="width:100%; padding:14px 16px; border:none; background:transparent; color:var(--ink); text-align:left; cursor:pointer;"
          >
            <div class="row-gap">
              <span style="display:inline-flex; color:var(--secondary);">${svg.tune}</span>
              <div>
                <div style="font-weight:750; font-size:15px;">Target &amp; Win Rule</div>
                <div class="muted-text" id="sc-target-summary">${escapeHtml(rulesSummaryText)}</div>
              </div>
            </div>
            <span style="display:inline-flex; color:var(--muted);">${ui.rulesExpanded ? svg.expandLess : svg.expandMore}</span>
          </button>

          ${
            ui.rulesExpanded
              ? `
            <div class="divider"></div>
            <div style="padding:14px 16px; display:flex; flex-direction:column; gap:12px;">
              <div class="seg-row">
                <button type="button" class="seg-btn ${sc.winMode === SCORECARD_WIN_MODES.HIGHEST ? "active" : ""}" data-sc-win-mode="highest">Highest wins</button>
                <button type="button" class="seg-btn ${sc.winMode === SCORECARD_WIN_MODES.LOWEST ? "active" : ""}" data-sc-win-mode="lowest">Lowest wins</button>
              </div>
              <div class="row-gap" style="align-items:stretch;">
                <div style="flex:1; min-width:0; display:flex; flex-direction:column; gap:4px;">
                  <label for="sc-target-input" class="muted-text" style="font-size:12px; font-weight:700;">Target pts</label>
                  <div class="row-gap" style="gap:6px;">
                    <input
                      type="text"
                      inputmode="numeric"
                      class="text-input"
                      id="sc-target-input"
                      placeholder="e.g. 100"
                      value="${sc.targetScore !== null ? escapeHtml(sc.targetScore) : ""}"
                    />
                    <button
                      type="button"
                      class="btn btn-outline btn-sm"
                      id="sc-clear-target-btn"
                      aria-label="Clear target score"
                      style="min-width:40px; padding:0 10px; ${sc.targetScore !== null ? "" : "display:none;"}"
                    >×</button>
                  </div>
                </div>
                <div style="flex:1; min-width:0; display:flex; flex-direction:column; gap:4px;">
                  <label for="sc-target-rounds-input" class="muted-text" style="font-size:12px; font-weight:700;">Max rounds</label>
                  <div class="row-gap" style="gap:6px;">
                    <input
                      type="text"
                      inputmode="numeric"
                      class="text-input"
                      id="sc-target-rounds-input"
                      placeholder="e.g. 5"
                      value="${targetRounds !== null ? escapeHtml(targetRounds) : ""}"
                    />
                    <button
                      type="button"
                      class="btn btn-outline btn-sm"
                      id="sc-clear-target-rounds-btn"
                      aria-label="Clear round limit"
                      style="min-width:40px; padding:0 10px; ${targetRounds !== null ? "" : "display:none;"}"
                    >×</button>
                  </div>
                </div>
              </div>
              <div class="muted-text" id="sc-rule-explanation" style="font-size:12px;">
                ${escapeHtml(ruleExplanation)}
              </div>
            </div>
          `
              : ""
          }
        </div>

        <div class="card" style="padding:14px 16px;">
          <div class="row-gap">
            <input
              type="text"
              class="text-input"
              id="sc-player-input"
              autocapitalize="words"
              placeholder="Add player(s): Alex, Sam, Maya…"
              value="${escapeHtml(ui.playerInput || "")}"
              enterkeyhint="done"
            />
            <button type="button" class="btn btn-secondary" id="sc-add-player-btn">${svg.add} <span>Add</span></button>
          </div>
          ${
            hasUnaddedRecent
              ? `
            <div style="margin-top:4px;">
              <button type="button" class="chip" id="sc-use-recent-btn" style="min-height:44px;">
                ${svg.groups} <span>Optional: Import last game (${recentPlayers.length})</span>
              </button>
            </div>
          `
              : ""
          }
        </div>

        ${
          sc.players.length === 0
            ? `
          <div class="card low" style="text-align:center; padding:32px 20px; align-items:center;">
            <div class="order-badge secondary" style="width:52px; height:52px; border-radius:16px;">${svg.scoreboard}</div>
            <div style="font-size:17px; font-weight:750;">Add players to start scoring</div>
            <div class="muted-text">Type a name (or comma-separated names), then tap any cell to enter positive or negative scores.</div>
          </div>
        `
            : `
          ${
            sc.players.length > 1
              ? `
            <div class="row-gap" style="align-items:center;">
              <div class="seg-row" style="flex:1;">
                <button type="button" class="seg-btn ${!isWinningSort ? "active" : ""}" data-sc-sort-mode="manual">Manual order</button>
                <button type="button" class="seg-btn ${isWinningSort ? "active" : ""}" data-sc-sort-mode="winning">Winning order</button>
              </div>
              ${
                isWinningSort
                  ? `<span class="pill secondary" style="flex-shrink:0;">${isLowest ? "Low → High" : "High → Low"}</span>`
                  : ""
              }
            </div>
          `
              : ""
          }
          <div class="sc-table-wrap" id="sc-table-wrap">
            <table class="sc-table">
              <thead>
                <tr>
                  <th class="sc-sticky-left">Player</th>
                  ${roundHeaders}
                  <th class="sc-sticky-right">Total</th>
                </tr>
              </thead>
              <tbody id="sc-table-body">
                ${rowsHtml}
              </tbody>
            </table>
          </div>

          <div class="muted-text" style="font-size:12px; padding:0 4px;">
            ${
              isWinningSort
                ? `Sorted by winning order (${isLowest ? "lowest first" : "highest first"}). Switch to Manual order to drag players.`
                : "Drag the grip handle to match your circle order. Tap a name to rename or remove, or tap any round cell for scores."
            }
          </div>

          ${(() => {
            const currentRoundIdx = Math.max(0, (sc.roundCount || 1) - 1);
            const blanksInCurrent = sc.players.filter(
              (p) => typeof sc.scores?.[p.id]?.[currentRoundIdx] !== "number"
            ).length;
            const fillZeros = Boolean(sc.fillZerosOnNextRound);
            const nextBtnLabel =
              fillZeros && blanksInCurrent > 0
                ? `Next Round (Fill ${blanksInCurrent} with 0)`
                : targetRounds !== null && sc.roundCount >= targetRounds
                  ? `Add Round ${sc.roundCount + 1} (Extra)`
                  : targetRounds !== null
                    ? `Next Round (R${sc.roundCount + 1}/${targetRounds})`
                    : fillZeros
                      ? `Next Round (R${sc.roundCount + 1})`
                      : `Add Round ${sc.roundCount + 1}`;
            return `
              <label class="card low row-between" for="sc-fill-zeros-toggle" style="padding:10px 14px; cursor:pointer; gap:12px;">
                <div style="flex:1; min-width:0;">
                  <div style="font-size:14px; font-weight:700;">Fill blanks with 0 on Next Round</div>
                  <div class="muted-text" style="font-size:12px;">Blank cells in R${sc.roundCount} become 0 when advancing</div>
                </div>
                <input
                  type="checkbox"
                  id="sc-fill-zeros-toggle"
                  class="sc-switch-input"
                  ${fillZeros ? "checked" : ""}
                />
              </label>

              <div class="row-gap">
                <button type="button" class="btn btn-primary flex-1" id="sc-add-round-btn">
                  ${svg.add} <span>${nextBtnLabel}</span>
                </button>
                ${
                  sc.roundCount > 1
                    ? `<button type="button" class="btn btn-outline" id="sc-remove-round-btn">${svg.minus} <span>R${sc.roundCount}</span></button>`
                    : ""
                }
              </div>
            `;
          })()}
        `
        }
      </div>
    </div>
  `;
}

function openScoreEntryModal(state, actions, orderedPlayerIds, initialOrderIdx, roundIdx) {
  let activeOrderIdx = initialOrderIdx;
  const sc0 = state.persisted.scorecardState;
  const getPlayer = () => {
    const pid = orderedPlayerIds[activeOrderIdx];
    return state.persisted.scorecardState?.players?.find((p) => p.id === pid) ?? null;
  };
  const firstPlayer = getPlayer();
  if (!firstPlayer) return;

  const getInitialVal = (player) => {
    const sc = state.persisted.scorecardState;
    return player && typeof sc?.scores?.[player.id]?.[roundIdx] === "number"
      ? sc.scores[player.id][roundIdx]
      : null;
  };
  const firstVal = getInitialVal(firstPlayer);
  const firstHasNext = activeOrderIdx < orderedPlayerIds.length - 1;

  showModal({
    title: firstPlayer.name,
    badgeHtml: `<span class="pill">Round ${roundIdx + 1}</span>`,
    bodyHtml: `
      <div style="display:flex; flex-direction:column; gap:12px;">
        <div class="row-gap">
          <input
            type="text"
            inputmode="numeric"
            enterkeyhint="${firstHasNext ? "next" : "done"}"
            autofocus
            class="text-input"
            id="sc-entry-input"
            placeholder="0 (or -5)"
            value="${firstVal !== null ? escapeHtml(firstVal) : ""}"
            style="font-size:20px; font-weight:750; font-variant-numeric:tabular-nums;"
          />
          <button type="button" class="btn btn-outline" id="sc-entry-sign-btn" style="min-width:64px; font-weight:800;">+/−</button>
        </div>

        <button type="button" class="btn btn-outline full" id="sc-entry-next-btn" style="${firstHasNext ? "" : "display:none;"}">Save &amp; Next Player ${svg.forward}</button>
      </div>
    `,
    actionsHtml: `
      <button type="button" class="btn btn-outline" id="sc-entry-clear-btn" style="color:var(--danger); ${firstVal !== null ? "" : "display:none;"}">Clear</button>
      <button type="button" class="btn btn-outline flex-1" id="sc-entry-cancel-btn">Cancel</button>
      <button type="button" class="btn btn-primary flex-1" id="sc-entry-save-btn">Save</button>
    `,
    onMount: (root) => {
      const input = root.querySelector("#sc-entry-input");
      const titleEl = root.querySelector("h2");
      const nextBtn = root.querySelector("#sc-entry-next-btn");
      const clearBtn = root.querySelector("#sc-entry-clear-btn");

      const focusInputNow = () => {
        if (!input) return;
        try {
          input.focus({ preventScroll: true });
        } catch {
          input.focus();
        }
        try {
          input.setSelectionRange(0, input.value.length);
        } catch {
          input.select?.();
        }
      };

      // Focus synchronously inside the tap handler so iOS Safari / Android Chrome open the keyboard right away.
      focusInputNow();

      const syncModalForPlayer = () => {
        const player = getPlayer();
        if (!player) {
          closeModal();
          return;
        }
        const val = getInitialVal(player);
        const hasNext = activeOrderIdx < orderedPlayerIds.length - 1;
        if (titleEl) titleEl.textContent = player.name;
        if (input) {
          input.value = val !== null ? String(val) : "";
          input.setAttribute("enterkeyhint", hasNext ? "next" : "done");
        }
        if (nextBtn) nextBtn.style.display = hasNext ? "" : "none";
        if (clearBtn) clearBtn.style.display = val !== null ? "" : "none";
        // Keep focus on the existing input so the keyboard stays open across players.
        focusInputNow();
      };

      const commit = (goNext) => {
        const player = getPlayer();
        if (!player) {
          closeModal();
          return;
        }
        const hasNext = activeOrderIdx < orderedPlayerIds.length - 1;
        const parsed = parseSignedScoreInput(input?.value ?? "");
        actions.scorecardSetScore(player.id, roundIdx, parsed);
        if (goNext && hasNext) {
          activeOrderIdx += 1;
          syncModalForPlayer();
        } else {
          closeModal();
        }
      };

      root.querySelector("#sc-entry-sign-btn")?.addEventListener("click", () => {
        if (!input) return;
        const t = input.value.trim().replace(/\u2212/g, "-");
        if (t.startsWith("-")) input.value = t.slice(1);
        else if (t.startsWith("+")) input.value = `-${t.slice(1)}`;
        else if (!t) input.value = "-";
        else input.value = `-${t}`;
        focusInputNow();
      });

      input?.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
          e.preventDefault();
          const hasNext = activeOrderIdx < orderedPlayerIds.length - 1;
          commit(hasNext);
        }
      });
      clearBtn?.addEventListener("click", () => {
        const player = getPlayer();
        if (player) actions.scorecardSetScore(player.id, roundIdx, null);
        closeModal();
      });
      root.querySelector("#sc-entry-cancel-btn")?.addEventListener("click", closeModal);
      root.querySelector("#sc-entry-save-btn")?.addEventListener("click", () => commit(false));
      nextBtn?.addEventListener("click", () => commit(true));
    }
  });
}

function openEditPlayerModal(state, actions, playerId) {
  const player = state.persisted.scorecardState?.players?.find((p) => p.id === playerId);
  if (!player) return;
  showModal({
    title: "Edit Player",
    bodyHtml: `
      <div style="display:flex; flex-direction:column; gap:12px;">
        <input type="text" class="text-input" id="sc-rename-input" value="${escapeHtml(player.name)}" />
        <button type="button" class="btn btn-outline full" id="sc-remove-player-btn" style="color:var(--danger);">
          ${svg.trash} <span>Remove ${escapeHtml(player.name)}</span>
        </button>
      </div>
    `,
    actionsHtml: `
      <button type="button" class="btn btn-outline flex-1" id="sc-rename-cancel-btn">Cancel</button>
      <button type="button" class="btn btn-primary flex-1" id="sc-rename-save-btn">Save</button>
    `,
    onMount: (root) => {
      const input = root.querySelector("#sc-rename-input");
      root.querySelector("#sc-rename-cancel-btn")?.addEventListener("click", closeModal);
      root.querySelector("#sc-remove-player-btn")?.addEventListener("click", () => {
        closeModal();
        actions.scorecardRemovePlayer(playerId);
      });
      root.querySelector("#sc-rename-save-btn")?.addEventListener("click", () => {
        const nextName = input?.value?.trim() || "";
        if (!nextName) return;
        closeModal();
        actions.scorecardRenamePlayer(playerId, nextName);
      });
    }
  });
}

function openResetScorecardModal(state, actions) {
  let draftPlayers = (state.persisted.scorecardState?.players || []).map((p) => ({ ...p }));

  showModal({
    title: "Reset Scorecard?",
    bodyHtml: `
      <div style="display:flex; flex-direction:column; gap:12px;">
        <p class="muted-text" style="margin:0; font-size:14px;">Clear all scores back to Round 1. Add or remove players for your rematch below.</p>
        <div class="row-gap">
          <input
            type="text"
            class="text-input"
            id="sc-reset-add-input"
            autocapitalize="words"
            placeholder="Add player(s): Alex, Sam…"
            enterkeyhint="done"
          />
          <button type="button" class="btn btn-secondary" id="sc-reset-add-btn">Add</button>
        </div>
        <div id="sc-reset-players-wrap" style="max-height:220px; overflow-y:auto;"></div>
        <div class="muted-text" id="sc-reset-note" style="font-size:12px;"></div>
      </div>
    `,
    actionsHtml: `
      <button type="button" class="btn btn-outline" id="sc-reset-all-btn" style="color:var(--danger);">Clear All</button>
      <button type="button" class="btn btn-outline flex-1" id="sc-reset-cancel-btn">Cancel</button>
      <button type="button" class="btn btn-primary flex-1" id="sc-reset-scores-btn">Reset Scores</button>
    `,
    onMount: (root) => {
      const addInput = root.querySelector("#sc-reset-add-input");
      const wrap = root.querySelector("#sc-reset-players-wrap");
      const note = root.querySelector("#sc-reset-note");

      const renderDraft = () => {
        if (!wrap) return;
        if (draftPlayers.length === 0) {
          wrap.innerHTML = `<div class="muted-text" style="font-size:13px;">No players in list — resetting will clear the scorecard.</div>`;
          if (note) note.textContent = "";
          return;
        }
        const canDrag = draftPlayers.length > 1;
        wrap.innerHTML = `<div class="sc-reset-list">${draftPlayers
          .map(
            (p) => `
          <div class="sc-reset-row" data-sc-reset-row="${escapeHtml(p.id)}">
            ${
              canDrag
                ? `<button type="button" class="sc-drag-handle" data-sc-reset-drag="${escapeHtml(p.id)}" aria-label="Drag to reorder ${escapeHtml(p.name)}" style="color:inherit; opacity:0.7;">${svg.dragHandle}</button>`
                : `<span style="width:10px;"></span>`
            }
            <span class="sc-reset-row-name">${escapeHtml(p.name)}</span>
            <button type="button" class="sc-reset-chip-remove" data-sc-reset-remove="${escapeHtml(p.id)}" aria-label="Remove ${escapeHtml(p.name)}">${svg.close.replace('width="18" height="18"', 'width="14" height="14"')}</button>
          </div>
        `
          )
          .join("")}</div>`;
        if (note) note.textContent = "Drag to match circle order. This list is saved as your last played group.";

        wrap.querySelectorAll("[data-sc-reset-remove]").forEach((btn) => {
          btn.addEventListener("click", () => {
            const id = btn.getAttribute("data-sc-reset-remove");
            draftPlayers = draftPlayers.filter((p) => p.id !== id);
            renderDraft();
          });
        });

        attachVerticalDragReorder({
          root: wrap,
          rowSelector: ".sc-reset-row",
          handleSelector: "[data-sc-reset-drag]",
          onReorder: (fromIdx, toIdx) => {
            const [moved] = draftPlayers.splice(fromIdx, 1);
            draftPlayers.splice(toIdx, 0, moved);
            renderDraft();
          }
        });
      };

      const addDraft = () => {
        const names = parsePlayerNamesList(addInput?.value ?? "");
        if (names.length === 0) return;
        names.forEach((name, idx) => {
          draftPlayers.push({
            id: `sc_${Date.now()}_${idx}_${Math.random().toString(36).slice(2, 7)}`,
            name
          });
        });
        if (addInput) {
          addInput.value = "";
          addInput.focus();
        }
        renderDraft();
      };

      renderDraft();

      addInput?.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
          e.preventDefault();
          addDraft();
        }
      });
      root.querySelector("#sc-reset-add-btn")?.addEventListener("click", addDraft);
      root.querySelector("#sc-reset-cancel-btn")?.addEventListener("click", closeModal);
      root.querySelector("#sc-reset-scores-btn")?.addEventListener("click", () => {
        const hasPlayers = draftPlayers.length > 0;
        closeModal();
        actions.scorecardResetScores(draftPlayers);
        showToast(hasPlayers ? "Scores reset — group saved" : "Scorecard reset");
      });
      root.querySelector("#sc-reset-all-btn")?.addEventListener("click", () => {
        closeModal();
        actions.scorecardClearAll();
      });
    }
  });
}

export function bindScorecardEvents(container, state, actions) {
  const playerInput = container.querySelector("#sc-player-input");
  const submitPlayers = () => {
    const raw = playerInput?.value ?? state.scorecardUi.playerInput ?? "";
    if (!raw.trim()) {
      showToast("Type a player name first");
      playerInput?.focus();
      return;
    }
    actions.scorecardAddPlayers(raw);
    setTimeout(() => {
      document.getElementById("sc-player-input")?.focus();
    }, 0);
  };
  playerInput?.addEventListener("input", () => {
    state.scorecardUi.playerInput = playerInput.value;
  });
  playerInput?.addEventListener("keydown", (e) => {
    if (e.key === "Enter") {
      e.preventDefault();
      submitPlayers();
    }
  });

  container.querySelector("#sc-add-player-btn")?.addEventListener("click", submitPlayers);

  container.querySelector("#sc-use-recent-btn")?.addEventListener("click", () => {
    actions.scorecardLoadRecent();
  });

  container.querySelector("#sc-rules-toggle")?.addEventListener("click", () => {
    actions.scorecardToggleRules();
  });

  container.querySelectorAll("[data-sc-win-mode]").forEach((btn) => {
    btn.addEventListener("click", () => {
      actions.scorecardSetWinMode(btn.getAttribute("data-sc-win-mode"));
    });
  });

  container.querySelectorAll("[data-sc-sort-mode]").forEach((btn) => {
    btn.addEventListener("click", () => {
      actions.scorecardSetSortMode(btn.getAttribute("data-sc-sort-mode"));
    });
  });

  const targetInput = container.querySelector("#sc-target-input");
  const targetRoundsInput = container.querySelector("#sc-target-rounds-input");
  const targetSummaryEl = container.querySelector("#sc-target-summary");
  const ruleExplanationEl = container.querySelector("#sc-rule-explanation");
  const clearTargetBtn = container.querySelector("#sc-clear-target-btn");
  const clearTargetRoundsBtn = container.querySelector("#sc-clear-target-rounds-btn");
  const syncRuleSummaryDom = () => {
    const scNow = state.persisted.scorecardState;
    const isLow = scNow.winMode === SCORECARD_WIN_MODES.LOWEST;
    const modeLabel = isLow ? "Lowest wins" : "Highest wins";
    const tRounds =
      typeof scNow.targetRounds === "number" && scNow.targetRounds >= 1 ? Math.trunc(scNow.targetRounds) : null;
    const parts = [modeLabel];
    if (scNow.targetScore !== null) parts.push(`Target: ${scNow.targetScore}`);
    if (tRounds !== null) parts.push(`R${scNow.roundCount}/${tRounds}`);
    if (scNow.targetScore === null && tRounds === null) parts.push("No limit");
    if (targetSummaryEl) targetSummaryEl.textContent = parts.join(" · ");
    if (clearTargetBtn) clearTargetBtn.style.display = scNow.targetScore !== null ? "" : "none";
    if (clearTargetRoundsBtn) clearTargetRoundsBtn.style.display = tRounds !== null ? "" : "none";
    if (ruleExplanationEl) {
      const rw = tRounds === 1 ? "round" : "rounds";
      if (scNow.targetScore !== null && tRounds !== null) {
        ruleExplanationEl.textContent = `Game ends as soon as anyone reaches ${scNow.targetScore} pts or ${tRounds} ${rw} finish — ${isLow ? "lowest" : "highest"} total wins.`;
      } else if (tRounds !== null) {
        ruleExplanationEl.textContent = `Game ends after ${tRounds} ${rw} and crowns the ${isLow ? "lowest" : "highest"} total.`;
      } else {
        ruleExplanationEl.textContent = isLow
          ? "Optional: set target pts, max rounds, or both. Reaching either ends the game and lowest total wins (great for Hearts, Uno, or Rummy)."
          : "Optional: set target pts, max rounds, or both. Reaching either ends the game and highest total wins.";
      }
    }
  };
  targetInput?.addEventListener("input", () => {
    actions.scorecardSetTargetFromText(targetInput.value, false);
    syncRuleSummaryDom();
  });
  targetInput?.addEventListener("change", () => {
    actions.scorecardSetTargetFromText(targetInput.value, true);
  });
  targetInput?.addEventListener("keydown", (e) => {
    if (e.key === "Enter") {
      e.preventDefault();
      actions.scorecardSetTargetFromText(targetInput.value, true);
    }
  });
  clearTargetBtn?.addEventListener("click", () => {
    actions.scorecardSetTargetFromText("", true);
  });

  targetRoundsInput?.addEventListener("input", () => {
    const digitsOnly = targetRoundsInput.value.replace(/\D+/g, "");
    if (digitsOnly !== targetRoundsInput.value) targetRoundsInput.value = digitsOnly;
    actions.scorecardSetTargetRoundsFromText(digitsOnly, false);
    syncRuleSummaryDom();
  });
  targetRoundsInput?.addEventListener("change", () => {
    actions.scorecardSetTargetRoundsFromText(targetRoundsInput.value, true);
  });
  targetRoundsInput?.addEventListener("keydown", (e) => {
    if (e.key === "Enter") {
      e.preventDefault();
      actions.scorecardSetTargetRoundsFromText(targetRoundsInput.value, true);
    }
  });
  clearTargetRoundsBtn?.addEventListener("click", () => {
    actions.scorecardSetTargetRoundsFromText("", true);
  });

  container.querySelector("#sc-fill-zeros-toggle")?.addEventListener("change", (e) => {
    actions.scorecardSetFillZerosOnNextRound(Boolean(e.target.checked));
  });

  container.querySelector("#sc-add-round-btn")?.addEventListener("click", () => {
    const result = actions.scorecardAddRound();
    const roundNum = typeof result === "object" ? result.roundCount : result;
    const filled = typeof result === "object" ? result.filledCount : 0;
    if (filled > 0) {
      showToast(`Filled ${filled} ${filled === 1 ? "blank" : "blanks"} with 0 · Round ${roundNum}`);
    } else {
      showToast(`Added Round ${roundNum}`);
    }
    setTimeout(() => {
      const wrap = document.getElementById("sc-table-wrap");
      if (wrap) wrap.scrollLeft = wrap.scrollWidth;
    }, 30);
  });

  container.querySelector("#sc-remove-round-btn")?.addEventListener("click", () => {
    actions.scorecardRemoveLastRound();
  });

  container.querySelector("#sc-reset-btn")?.addEventListener("click", () => {
    openResetScorecardModal(state, actions);
  });

  container.querySelectorAll("[data-sc-cell]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const raw = String(btn.getAttribute("data-sc-cell") || "");
      const sepIdx = raw.lastIndexOf(":");
      if (sepIdx === -1) return;
      const playerId = raw.slice(0, sepIdx);
      const rIdx = Number.parseInt(raw.slice(sepIdx + 1), 10);
      if (!playerId || !Number.isInteger(rIdx)) return;
      const evalNow = evaluateScorecard(state.persisted.scorecardState);
      const orderedIds = evalNow.summaries.map((s) => s.player.id);
      const orderIdx = orderedIds.indexOf(playerId);
      if (orderIdx !== -1) {
        openScoreEntryModal(state, actions, orderedIds, orderIdx, rIdx);
      }
    });
  });

  container.querySelectorAll("[data-sc-edit-player]").forEach((btn) => {
    btn.addEventListener("click", () => {
      openEditPlayerModal(state, actions, btn.getAttribute("data-sc-edit-player"));
    });
  });

  attachVerticalDragReorder({
    root: container.querySelector("#sc-table-body"),
    rowSelector: "tr[data-sc-row]",
    handleSelector: "[data-sc-drag-handle]",
    onReorder: (fromIdx, toIdx) => {
      actions.scorecardReorderPlayers(fromIdx, toIdx);
    }
  });
}
