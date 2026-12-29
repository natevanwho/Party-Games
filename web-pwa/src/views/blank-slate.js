import { badgeBlankSlate, svg } from "../icons.js";
import {
  BLANK_SLATE_DEFAULT_WIN_TARGET,
  BLANK_SLATE_MAX_ANSWER_LEN,
  BLANK_SLATE_MIN_PLAYERS,
  BLANK_SLATE_WIN_TARGET_PRESETS,
  evaluateBlankSlateRound,
  getBlankSlateAnswerValidationError,
  getPackItemCount,
  getPackUnplayedCount,
  isPackForBlankSlate,
  pointsForBlankSlateGroupSize,
  resolveItemAddedAtMs
} from "../logic.js";
import { DEFAULT_ROOM_RELAY_URL } from "../room-client.js";
import {
  bindQuickAddRecentEvents,
  closeModal,
  escapeHtml,
  renderQuickAddRecentSection,
  showConfirmModal,
  showModal
} from "./components.js";

export function extractBlankSlateCues(allPacks, selectedPackIds = null) {
  const seen = new Set();
  const cues = [];
  allPacks
    .filter((p) => isPackForBlankSlate(p) && (!selectedPackIds || selectedPackIds.has(p.id)))
    .forEach((pack) => {
      (pack.wordItems ?? []).forEach((w) => {
        const cue = (w.word ?? "").trim();
        const norm = cue.toLowerCase();
        if (cue && seen.add(norm)) {
          cues.push({
            id: w.id,
            category: w.category || pack.title,
            cue,
            addedAtMs: resolveItemAddedAtMs(w)
          });
        }
      });
    });
  return cues;
}

export function renderBlankSlateCueBannerHtml({ cue, roundNumber, winTargetPoints }) {
  const raw = String(cue ?? "");
  const match = /_+/.exec(raw);
  let phraseHtml = "";
  if (match) {
    const prefix = raw.slice(0, match.index).trim();
    const suffix = raw.slice(match.index + match[0].length).trim();
    phraseHtml = `
      ${prefix ? `<span>${escapeHtml(prefix)}</span>` : ""}
      <span class="bs-cue-blank">______</span>
      ${suffix ? `<span>${escapeHtml(suffix)}</span>` : ""}
    `;
  } else {
    phraseHtml = `<span>${escapeHtml(raw)}</span>`;
  }

  return `
    <div class="bs-cue-card">
      <div class="row-between">
        <span class="pill" style="background:var(--surface);">Round ${roundNumber}</span>
        <span class="pill" style="background:var(--surface);">Goal ${winTargetPoints} pts</span>
      </div>
      <div class="bs-cue-phrase">${phraseHtml}</div>
    </div>
  `;
}

export function renderBlankSlateScoreboardHud({
  players,
  winTargetPoints = BLANK_SLATE_DEFAULT_WIN_TARGET,
  myPlayerId = null,
  buttonId = "bs-open-standings-btn"
}) {
  const list = players ?? [];
  const focus = (myPlayerId && list.find((p) => p.id === myPlayerId)) || list[0] || null;
  const headerText =
    focus && myPlayerId
      ? `${focus.name}: ${focus.score} / ${winTargetPoints} pts`
      : focus
      ? `Leader: ${focus.name} (${focus.score}/${winTargetPoints} pts)`
      : `Scoreboard · Goal ${winTargetPoints} pts`;

  return `
    <button type="button" class="bs-scoreboard-hud" id="${escapeHtml(buttonId)}">
      <div class="row-between" style="width:100%;">
        <div style="flex:1; min-width:0;">
          <div style="font-weight:800; font-size:14px;">${escapeHtml(headerText)}</div>
          <div class="muted-text" style="font-size:12px;">+3 exact pair · +1 crowd (3+) · 0 solo</div>
        </div>
        <span class="pill secondary" style="gap:4px;">
          ${svg.groups}
          <span>${list.length}</span>
          ${svg.expandMore}
        </span>
      </div>
      ${
        list.length
          ? `
        <div class="flow-row" style="gap:6px;">
          ${list
            .slice(0, 6)
            .map((p) => {
              const isFocus = myPlayerId && p.id === myPlayerId;
              return `<span class="pill ${isFocus ? "secondary" : ""}" style="padding:3px 9px; font-size:12px;">${escapeHtml(p.name)} ${p.score}</span>`;
            })
            .join("")}
          ${list.length > 6 ? `<span class="muted-text" style="font-size:12px;">+${list.length - 6} more</span>` : ""}
        </div>
      `
          : ""
      }
    </button>
  `;
}

export function showBlankSlateStandingsModal({ players, winTargetPoints, myPlayerId = null }) {
  const sorted = [...(players ?? [])].sort(
    (a, b) =>
      b.score - a.score ||
      (b.exactPairsCount ?? 0) - (a.exactPairsCount ?? 0) ||
      (a.circleIndex ?? 0) - (b.circleIndex ?? 0)
  );
  showModal({
    title: "Blank Slate Standings",
    badgeHtml: `<span class="pill secondary">Goal: ${winTargetPoints} pts</span>`,
    bodyHtml: `
      <div class="muted-text" style="margin-bottom:10px;">
        First player to reach <strong>${winTargetPoints} points</strong> wins (+3 exact pair, +1 crowd of 3+).
      </div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${sorted
          .map((p, idx) => {
            const isMe = myPlayerId && p.id === myPlayerId;
            return `
              <div class="list-row ${isMe ? "secondary-tint" : ""}">
                <span class="order-badge secondary">${idx + 1}</span>
                <div style="flex:1; min-width:0;">
                  <div class="row-gap" style="gap:6px; flex-wrap:wrap;">
                    <span style="font-weight:750;">${escapeHtml(p.name)}</span>
                    ${isMe ? `<span class="pill primary" style="padding:2px 8px; font-size:11px;">You</span>` : ""}
                  </div>
                  <div class="muted-text" style="font-size:12px;">
                    ${p.exactPairsCount ?? 0} pairs (+3) · ${p.crowdMatchesCount ?? 0} crowd (+1)
                  </div>
                </div>
                <span class="pill ${p.score >= winTargetPoints ? "secondary" : ""}" style="font-weight:800;">
                  ${p.score} / ${winTargetPoints}
                </span>
              </div>
            `;
          })
          .join("")}
      </div>
    `,
    actionsHtml: `<button type="button" class="btn btn-secondary full" id="bs-standings-close">Back to Game</button>`,
    onMount: () => {
      document.getElementById("bs-standings-close")?.addEventListener("click", closeModal);
    }
  });
}

export function renderBlankSlateGroupCardsHtml({
  groups,
  selectedMergeGroupId = null,
  canEdit = false,
  mergeAttr = "data-bs-merge-grp",
  splitAttr = "data-bs-split"
}) {
  return (groups ?? [])
    .map((grp) => {
      const size = grp.members?.length ?? 0;
      const pts = pointsForBlankSlateGroupSize(size);
      const isPair = size === 2;
      const isCrowd = size >= 3;
      const isSelected = canEdit && selectedMergeGroupId === grp.groupId;

      const cardClass = [
        "bs-group-card",
        isPair ? "pair" : isCrowd ? "crowd" : "",
        isSelected ? "merge-selected" : ""
      ]
        .filter(Boolean)
        .join(" ");

      const statusBadge = isPair
        ? `<span class="bs-pair-sparkle">${svg.sparkle} <span>+3 pts · Exact Pair!</span></span>`
        : isCrowd
        ? `<span class="pill secondary">+1 pt · Crowd (${size})</span>`
        : `<span class="pill">0 pts · Solo</span>`;

      const mergeBtn = canEdit
        ? `<button type="button" class="btn btn-sm ${isSelected ? "btn-primary" : "btn-outline"}" ${mergeAttr}="${escapeHtml(grp.groupId)}">
            ${isSelected ? "Tap Another" : selectedMergeGroupId ? "Merge Here" : "Merge"}
          </button>`
        : "";

      const chipsHtml = (grp.members ?? [])
        .map((m) => {
          const diffNote =
            String(m.rawAnswer ?? "").trim().toLowerCase() !==
            String(grp.displayLabel ?? "").trim().toLowerCase()
              ? `<span class="muted-text" style="font-size:11px;">(${escapeHtml(m.rawAnswer)})</span>`
              : "";
          if (canEdit && size > 1) {
            return `
              <button
                type="button"
                class="herd-member-chip"
                ${splitAttr}="${escapeHtml(grp.groupId)}|${escapeHtml(m.playerId)}"
                title="Tap to split ${escapeHtml(m.playerName)} out into a separate answer"
              >
                <span>${escapeHtml(m.playerName)}</span>
                ${diffNote}
                <span aria-hidden="true" style="opacity:0.65;">${svg.close}</span>
              </button>
            `;
          }
          return `
            <span class="herd-member-chip">
              <span>${escapeHtml(m.playerName)}</span>
              ${diffNote}
            </span>
          `;
        })
        .join("");

      return `
        <div class="${cardClass}">
          <div class="row-between">
            <div style="flex:1; min-width:0;">
              <div style="font-size:19px; font-weight:800; word-break:break-word;">${escapeHtml(grp.displayLabel)}</div>
            </div>
            <div class="row-gap" style="gap:6px; flex-wrap:wrap; justify-content:flex-end;">
              ${statusBadge}
              ${mergeBtn}
            </div>
          </div>
          <div class="flow-row">${chipsHtml}</div>
        </div>
      `;
    })
    .join("");
}

export function renderBlankSlateEvaluationBannerHtml(groups, evaluation) {
  const nonEmpty = (groups ?? []).filter((g) => (g.members?.length ?? 0) > 0);
  const pairs = nonEmpty.filter((g) => g.members.length === 2);
  const crowds = nonEmpty.filter((g) => g.members.length >= 3);
  const lines = [];
  if (pairs.length) {
    lines.push(
      `<strong>+3 Exact Pair${pairs.length === 1 ? "" : "s"}:</strong> ${pairs
        .map((g) => `"${escapeHtml(g.displayLabel)}"`)
        .join(", ")}`
    );
  }
  if (crowds.length) {
    lines.push(
      `<strong>+1 Crowd Match${crowds.length === 1 ? "" : "es"}:</strong> ${crowds
        .map((g) => `"${escapeHtml(g.displayLabel)}" (${g.members.length})`)
        .join(", ")}`
    );
  }
  if (!pairs.length && !crowds.length) {
    lines.push("<strong>No Matches This Round:</strong> Every answer was unique — 0 points awarded.");
  }
  if (evaluation?.tiebreakerTriggered) {
    lines.push(
      `<strong>Sudden-Death Tiebreaker:</strong> Two or more leaders tied — target raised to <strong>${evaluation.nextWinTargetPoints} pts</strong>!`
    );
  }
  return `
    <div class="card low" style="padding:12px 14px; gap:6px; font-size:13px;">
      ${lines.map((l) => `<div>${l}</div>`).join("")}
    </div>
  `;
}

export function renderBlankSlateScreen(state) {
  const bs = state.blankSlate;
  const recent = state.persisted.recentPlayers ?? [];
  const playedSet = new Set(state.persisted.playedKeys);
  const bsPacks = state.allPacks.filter((p) => isPackForBlankSlate(p) && getPackItemCount(p) > 0);
  const selectedPool = extractBlankSlateCues(state.allPacks, bs.selectedPackIds);

  if (bs.phase === "SETUP") {
    const count = bs.circlePlayers.length;
    const isOwnDevice = bs.playStyle === "OWN_DEVICE";
    const relayUrl = (
      state.room?.overrideRelayUrl ||
      state.persisted.roomConfig?.relayUrl ||
      DEFAULT_ROOM_RELAY_URL
    ).trim();
    const canStart = isOwnDevice
      ? (bs.hostNameInput || "").trim().length > 0 &&
        selectedPool.length >= 1 &&
        Boolean(relayUrl) &&
        !state.room?.isConnecting
      : count >= BLANK_SLATE_MIN_PLAYERS && selectedPool.length >= 1;
    const quickNames = recent.filter(
      (r) => !bs.circlePlayers.some((p) => p.toLowerCase() === r.toLowerCase())
    );

    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="bs-back-hub" aria-label="Back to games hub">${svg.back}</button>
          ${badgeBlankSlate(true)}
          <div class="top-header-text">
            <h1>Blank Slate</h1>
            <div class="subtitle">Complete the phrase · First to ${bs.winTargetOption} pts</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="blank_slate" aria-label="How to play Blank Slate">${svg.help}</button>
        </div>

        <div class="screen-scroll with-sticky-footer">
          <div class="card primary-tint">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Play Style</div>
              <button type="button" class="btn-text" id="bs-room-settings-btn" style="min-height:36px; padding:4px 8px;">${svg.settings} <span>Relay</span></button>
            </div>
            <div class="flow-row">
              <button type="button" class="chip ${isOwnDevice ? "selected-secondary" : ""}" data-bs-play-style="OWN_DEVICE">${svg.qrCode} <span>Own-Device Room (QR)</span></button>
              <button type="button" class="chip ${!isOwnDevice ? "selected-secondary" : ""}" data-bs-play-style="PASS_AND_PLAY">Pass &amp; Play (1 Phone)</button>
            </div>
            <div class="muted-text">
              ${
                isOwnDevice
                  ? "Everyone writes 1 word secretly on their own phone via QR code! Match 1 player for +3 pts, or 2+ players for +1 pt."
                  : "Pass one phone around the circle so each player types 1 word privately (100% offline)."
              }
            </div>
          </div>

          <div class="card low">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Target Score &amp; Quick Rules</div>
              <button type="button" class="btn-text" data-open-guide="blank_slate" style="min-height:36px; padding:4px 8px;">Full Rules</button>
            </div>
            <div class="flow-row">
              ${BLANK_SLATE_WIN_TARGET_PRESETS.map((target) => {
                const label = target === 25 ? "25 pts (Official)" : `${target} pts (${target === 15 ? "Quick" : "Long"})`;
                return `<button type="button" class="chip ${bs.winTargetOption === target ? "selected-secondary" : ""}" data-bs-target="${target}">${label}</button>`;
              }).join("")}
            </div>
            <div class="muted-text">
              +3 pts for an exact pair (2 players), +1 pt for matching 2+ others, 0 pts for a unique word. Sudden-death tiebreaker if tied at ${bs.winTargetOption}+.
            </div>
          </div>

          ${
            isOwnDevice
              ? `
            <div class="card">
              <div style="font-weight:750; font-size:17px;">Your Host Name (Plays in Circle)</div>
              <input id="bs-host-name" class="field" type="text" maxlength="24" placeholder="Enter your name" value="${escapeHtml(bs.hostNameInput)}" autocomplete="off" />
              <div class="row-between">
                <span class="muted-text">${relayUrl ? "Cloudflare relay ready" : "Configure Cloudflare Worker URL first"}</span>
                <button type="button" class="btn btn-outline btn-sm" id="bs-open-relay-modal">${relayUrl ? "Edit Relay" : "Set Relay URL"}</button>
              </div>
            </div>
          `
              : `
            <div class="card">
              <div class="row-between">
                <div style="font-weight:750; font-size:17px;">Players (3–20)</div>
                <span class="pill secondary">${count} players</span>
              </div>
              ${
                count === 0 && recent.length >= BLANK_SLATE_MIN_PLAYERS
                  ? `<button type="button" class="btn btn-outline btn-sm" id="bs-load-all-recent">${svg.groups} <span>Use Recent Circle (${recent.length} players)</span></button>`
                  : ""
              }
              <div class="input-row">
                <input id="bs-player-input" class="field" type="text" placeholder="Enter player name" value="${escapeHtml(bs.playerNameInput)}" autocomplete="off" />
                <button type="button" class="btn btn-secondary" id="bs-add-player">${svg.add} <span>Add</span></button>
              </div>
              ${bs.inputError ? `<div class="error-text">${escapeHtml(bs.inputError)}</div>` : ""}

              ${renderQuickAddRecentSection({
                quickNames,
                gamePrefix: "bs",
                accentColorVar: "var(--secondary)"
              })}

              ${
                count > 0
                  ? `
                <div style="display:flex; flex-direction:column; gap:8px;">
                  <div class="row-between">
                    <span class="muted-text">Circle order</span>
                    <button type="button" class="btn-text" id="bs-clear-players" style="padding:2px 6px; min-height:32px; color:var(--secondary);">Clear</button>
                  </div>
                  ${bs.circlePlayers
                    .map(
                      (name, idx) => `
                    <div class="list-row">
                      <span class="order-badge secondary">${idx + 1}</span>
                      <span style="flex:1; font-weight:650;">${escapeHtml(name)}</span>
                      <button type="button" class="icon-btn" data-bs-up="${idx}" ${idx === 0 ? "disabled" : ""} aria-label="Move up">${svg.up}</button>
                      <button type="button" class="icon-btn" data-bs-down="${idx}" ${idx === count - 1 ? "disabled" : ""} aria-label="Move down">${svg.down}</button>
                      <button type="button" class="icon-btn" data-bs-del="${idx}" aria-label="Remove">${svg.close}</button>
                    </div>
                  `
                    )
                    .join("")}
                </div>
              `
                  : ""
              }
            </div>
          `
          }

          <div class="card">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Word Cue Packs</div>
              <span class="pill secondary">${selectedPool.length} cues</span>
            </div>
            <div class="muted-text">Unplayed cues appear first &amp; refresh weekly from GitHub.</div>
            <div style="display:flex; flex-direction:column; gap:8px;">
              ${bsPacks
                .map((pack) => {
                  const checked = bs.selectedPackIds.has(pack.id);
                  const total = getPackItemCount(pack);
                  const fresh = getPackUnplayedCount(pack, playedSet);
                  return `
                    <button type="button" class="list-row clickable ${checked ? "highlight" : ""}" data-bs-pack="${escapeHtml(pack.id)}">
                      <span style="display:inline-flex; color:${checked ? "var(--secondary)" : "var(--muted)"};">${checked ? svg.checkCircle : svg.circle}</span>
                      <div style="flex:1; min-width:0;">
                        <div style="font-weight:700;">${escapeHtml(pack.title)}</div>
                        <div class="muted-text">${escapeHtml(pack.description)}</div>
                      </div>
                      <span class="pill ${fresh > 0 ? "secondary" : ""}">${fresh}/${total} fresh</span>
                    </button>
                  `;
                })
                .join("")}
            </div>
          </div>
        </div>

        <div class="sticky-footer">
          ${
            !canStart
              ? `<div class="muted-text">${
                  isOwnDevice
                    ? !relayUrl
                      ? "Set your Cloudflare Worker URL in Relay Settings to open a QR room."
                      : !(bs.hostNameInput || "").trim()
                      ? "Enter your Host name to open the room."
                      : "Select at least one Blank Slate cue pack."
                    : count < BLANK_SLATE_MIN_PLAYERS
                    ? `Add at least ${BLANK_SLATE_MIN_PLAYERS} players to start.`
                    : "Select at least one Blank Slate cue pack."
                }</div>`
              : ""
          }
          ${
            isOwnDevice
              ? `<button type="button" class="btn btn-secondary full" id="bs-open-qr-room" ${canStart ? "" : "disabled"}>
                  ${svg.qrCode} <span>${state.room?.isConnecting ? "Creating Room..." : "Open QR Room"}</span>
                </button>`
              : `<button type="button" class="btn btn-secondary full" id="bs-start-game" ${canStart ? "" : "disabled"}>
                  ${svg.play} <span>Start Game</span>
                </button>`
          }
        </div>
      </div>
    `;
  }

  const sortedLeaders = [...bs.players].sort(
    (a, b) => b.score - a.score || b.exactPairsCount - a.exactPairsCount || a.circleIndex - b.circleIndex
  );

  const activeHeader = (subtitle) => `
    <div class="top-header">
      <button type="button" class="icon-btn" id="bs-exit-game" aria-label="Leave Blank Slate">${svg.back}</button>
      ${badgeBlankSlate(true)}
      <div class="top-header-text">
        <h1>Blank Slate · Round ${bs.roundNumber}</h1>
        <div class="subtitle">${escapeHtml(subtitle)}</div>
      </div>
      <button type="button" class="icon-btn" data-open-guide="blank_slate" aria-label="Rules">${svg.help}</button>
    </div>
  `;

  if (bs.phase === "PASS_HANDOFF") {
    const activePlayer = bs.players[bs.handoffIndex];
    return `
      <div class="screen-frame">
        ${activeHeader(`Slate ${bs.handoffIndex + 1} of ${bs.players.length}`)}
        <div class="screen-scroll with-sticky-footer">
          <div class="row-gap" style="gap:8px;">
            <button type="button" class="btn btn-outline flex-1" id="bs-skip-cue">
              ${svg.shuffle} <span>Skip Cue</span>
            </button>
            <button type="button" class="btn btn-outline flex-1" id="bs-skip-pass-player">
              ${svg.skipNext} <span>Skip ${escapeHtml(activePlayer?.name ?? "Player")}</span>
            </button>
          </div>
          ${renderBlankSlateScoreboardHud({
            players: sortedLeaders,
            winTargetPoints: bs.winTargetPoints,
            myPlayerId: activePlayer?.id ?? null
          })}
          ${renderBlankSlateCueBannerHtml({
            cue: bs.currentCard?.cue ?? "",
            roundNumber: bs.roundNumber,
            winTargetPoints: bs.winTargetPoints
          })}
          <div class="card primary-tint" style="text-align:center; align-items:center; padding:26px 18px;">
            <span class="pill primary">Now Writing</span>
            <div style="font-size:28px; font-weight:900; line-height:1.15;">${escapeHtml(activePlayer?.name ?? "")}</div>
            <div class="muted-text">Secretly write ONE word to fill the blank and aim for an exact pair (+3 pts)!</div>
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="bs-pass-ready">
            ${svg.lock} <span>I'm ${escapeHtml(activePlayer?.name ?? "")} — Write My Word</span>
          </button>
        </div>
      </div>
    `;
  }

  if (bs.phase === "PASS_INPUT") {
    const activePlayer = bs.players[bs.handoffIndex];
    const cuePrompt = bs.currentCard?.cue ?? "";
    const draft = bs.answerDraft || "";
    const validationError = getBlankSlateAnswerValidationError(draft, cuePrompt);
    return `
      <div class="screen-frame">
        ${activeHeader(`${activePlayer?.name ?? ""}'s Secret Word`)}
        <div class="screen-scroll with-sticky-footer">
          <div class="row-gap" style="gap:8px;">
            <button type="button" class="btn btn-outline flex-1" id="bs-skip-cue">
              ${svg.shuffle} <span>Skip Cue</span>
            </button>
            <button type="button" class="btn btn-outline flex-1" id="bs-skip-pass-player">
              ${svg.skipNext} <span>Skip ${escapeHtml(activePlayer?.name ?? "Player")}</span>
            </button>
          </div>
          <div class="card primary-tint" style="padding:14px 16px;">
            <span class="pill primary" style="align-self:flex-start;">Writing Now</span>
            <div style="font-size:28px; font-weight:900; line-height:1.15;">${escapeHtml(activePlayer?.name ?? "")}</div>
          </div>
          ${renderBlankSlateScoreboardHud({
            players: sortedLeaders,
            winTargetPoints: bs.winTargetPoints,
            myPlayerId: activePlayer?.id ?? null
          })}
          ${renderBlankSlateCueBannerHtml({
            cue: cuePrompt,
            roundNumber: bs.roundNumber,
            winTargetPoints: bs.winTargetPoints
          })}
          <div class="card">
            <label class="field-label" for="bs-answer-input">Your 1-Word Slate (max ${BLANK_SLATE_MAX_ANSWER_LEN})</label>
            <input
              id="bs-answer-input"
              class="field"
              type="text"
              maxlength="${BLANK_SLATE_MAX_ANSWER_LEN}"
              placeholder="Write 1 word (no spaces)..."
              value="${escapeHtml(draft)}"
              autocomplete="off"
            />
            <div id="bs-answer-feedback">
              ${
                draft.trim().length > 0 && validationError
                  ? `<div class="error-text">${escapeHtml(validationError)}</div>`
                  : `<div class="muted-text">Don't repeat a word already on the cue card.</div>`
              }
            </div>
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="bs-submit-pass-answer" ${validationError ? "disabled" : ""}>
            ${svg.check} <span>Lock In Word</span>
          </button>
        </div>
      </div>
    `;
  }

  if (bs.phase === "REVIEW_ANSWERS") {
    const liveEval = evaluateBlankSlateRound({
      groups: bs.answerGroups,
      players: bs.players,
      winTargetPoints: bs.winTargetPoints
    });

    return `
      <div class="screen-frame">
        ${activeHeader("Review Matches & Score")}
        <div class="screen-scroll with-sticky-footer">
          <button type="button" class="btn btn-outline full" id="bs-skip-cue">
            ${svg.shuffle} <span>Skip Cue (Clear Words &amp; Redraw)</span>
          </button>
          ${renderBlankSlateScoreboardHud({
            players: sortedLeaders,
            winTargetPoints: bs.winTargetPoints
          })}
          ${renderBlankSlateCueBannerHtml({
            cue: bs.currentCard?.cue ?? "",
            roundNumber: bs.roundNumber,
            winTargetPoints: bs.winTargetPoints
          })}
          <div class="card primary-tint" style="padding:12px 14px; border:1.5px solid var(--primary); gap:6px;">
            <span class="pill primary-solid" style="align-self:flex-start;">${bs.selectedMergeGroupId ? "TAP 2ND WORD TO MERGE" : "HOST ACTION REQUIRED"}</span>
            <div style="font-size:13.5px; font-weight:600; line-height:1.45;">
              ${
                bs.selectedMergeGroupId
                  ? "Now tap a second word card to merge matching words together."
                  : `1. Tap <strong>Merge</strong> on 2 cards to combine matching words<br>2. Tap a name chip to split it out<br>3. Tap <strong>&ldquo;Confirm &amp; Award Points&rdquo;</strong> below to submit results`
              }
            </div>
          </div>
          ${renderBlankSlateEvaluationBannerHtml(bs.answerGroups, liveEval)}
          <div style="display:flex; flex-direction:column; gap:10px;">
            ${renderBlankSlateGroupCardsHtml({
              groups: bs.answerGroups,
              selectedMergeGroupId: bs.selectedMergeGroupId,
              canEdit: true,
              mergeAttr: "data-bs-merge-grp",
              splitAttr: "data-bs-split"
            })}
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="bs-confirm-round">
            ${svg.check} <span>Confirm &amp; Award Points</span>
          </button>
        </div>
      </div>
    `;
  }

  if (bs.phase === "ROUND_RESULTS" && bs.lastRoundResult) {
    const res = bs.lastRoundResult;
    return `
      <div class="screen-frame">
        ${activeHeader(`Round ${res.roundNumber} Results`)}
        <div class="screen-scroll with-sticky-footer">
          ${renderBlankSlateScoreboardHud({
            players: sortedLeaders,
            winTargetPoints: bs.winTargetPoints
          })}
          ${renderBlankSlateCueBannerHtml({
            cue: bs.currentCard?.cue ?? "",
            roundNumber: res.roundNumber,
            winTargetPoints: bs.winTargetPoints
          })}
          ${renderBlankSlateEvaluationBannerHtml(bs.answerGroups, res)}
          <div style="display:flex; flex-direction:column; gap:10px;">
            ${renderBlankSlateGroupCardsHtml({
              groups: bs.answerGroups,
              canEdit: false
            })}
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="bs-next-round">
            <span>Next Cue Card</span> ${svg.forward}
          </button>
        </div>
      </div>
    `;
  }

  // GAME_OVER
  const winner = bs.players.find((p) => p.id === bs.winnerPlayerId) ?? sortedLeaders[0];
  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="bs-over-setup" aria-label="Back to setup">${svg.back}</button>
        ${badgeBlankSlate(true)}
        <div class="top-header-text">
          <h1>Blank Slate Champion!</h1>
          <div class="subtitle">${bs.history.length} rounds · Goal ${bs.winTargetPoints} pts</div>
        </div>
        <button type="button" class="icon-btn" data-open-guide="blank_slate" aria-label="Rules">${svg.help}</button>
      </div>
      <div class="screen-scroll with-sticky-footer">
        <div class="card secondary-tint" style="text-align:center; align-items:center; padding:24px;">
          <div style="color:var(--secondary);">${svg.trophy}</div>
          <span class="pill secondary">${winner?.score ?? 0} Points</span>
          <div style="font-size:26px; font-weight:900;">${escapeHtml(winner?.name ?? "Winner")} Wins!</div>
        </div>
        <div style="display:flex; flex-direction:column; gap:8px;">
          ${sortedLeaders
            .map(
              (p, idx) => `
              <div class="list-row ${p.id === winner?.id ? "secondary-tint" : ""}">
                <span class="order-badge secondary">${idx + 1}</span>
                <div style="flex:1;">
                  <div style="font-weight:750;">${escapeHtml(p.name)}</div>
                  <div class="muted-text">${p.exactPairsCount} exact pairs (+3) · ${p.crowdMatchesCount} crowd (+1)</div>
                </div>
                <span class="pill ${p.id === winner?.id ? "secondary" : ""}">${p.score} pts</span>
              </div>
            `
            )
            .join("")}
        </div>
      </div>
      <div class="sticky-footer">
        <div class="sticky-footer-row">
          <button type="button" class="btn btn-outline" id="bs-edit-setup">Edit Setup</button>
          <button type="button" class="btn btn-outline" id="bs-all-games">All Games</button>
          <button type="button" class="btn btn-secondary flex-1" id="bs-play-again">${svg.play} <span>Play Again</span></button>
        </div>
      </div>
    </div>
  `;
}

export function bindBlankSlateEvents(container, state, actions) {
  const bs = state.blankSlate;

  document.getElementById("bs-back-hub")?.addEventListener("click", () => actions.navigate("home"));
  document.getElementById("bs-exit-game")?.addEventListener("click", () => {
    showConfirmModal({
      title: "Leave Blank Slate?",
      body: "Returning to Setup will reset current scores.",
      confirmLabel: "End Game",
      onConfirm: () => actions.bsResetToSetup()
    });
  });

  if (bs.phase === "SETUP") {
    container.querySelectorAll("[data-bs-play-style]").forEach((btn) => {
      btn.addEventListener("click", () => actions.bsSetPlayStyle(btn.getAttribute("data-bs-play-style")));
    });
    container.querySelectorAll("[data-bs-target]").forEach((btn) => {
      btn.addEventListener("click", () => actions.bsSetWinTarget(Number(btn.getAttribute("data-bs-target"))));
    });
    document.getElementById("bs-room-settings-btn")?.addEventListener("click", () => actions.roomOpenRelaySettings());
    document.getElementById("bs-open-relay-modal")?.addEventListener("click", () => actions.roomOpenRelaySettings());

    const hostInput = document.getElementById("bs-host-name");
    hostInput?.addEventListener("input", (e) => {
      bs.hostNameInput = e.target.value;
      const openBtn = document.getElementById("bs-open-qr-room");
      if (openBtn) {
        const relayUrl = (
          state.room?.overrideRelayUrl ||
          state.persisted.roomConfig?.relayUrl ||
          DEFAULT_ROOM_RELAY_URL
        ).trim();
        openBtn.disabled = !bs.hostNameInput.trim() || !relayUrl || Boolean(state.room?.isConnecting);
      }
    });
    document.getElementById("bs-open-qr-room")?.addEventListener("click", () => actions.bsOpenQrRoom());

    const input = document.getElementById("bs-player-input");
    input?.addEventListener("input", (e) => actions.bsSetPlayerInput(e.target.value));
    input?.addEventListener("keydown", (e) => {
      if (e.key === "Enter") {
        e.preventDefault();
        actions.bsAddPlayerFromInput();
      }
    });
    document.getElementById("bs-add-player")?.addEventListener("click", () => actions.bsAddPlayerFromInput());
    document.getElementById("bs-load-all-recent")?.addEventListener("click", () => actions.bsLoadAllRecent());
    bindQuickAddRecentEvents(container, {
      gamePrefix: "bs",
      onAdd: (name) => actions.bsAddPlayer(name),
      actions
    });
    container.querySelectorAll("[data-bs-up]").forEach((btn) => {
      btn.addEventListener("click", () => actions.bsMovePlayer(Number(btn.getAttribute("data-bs-up")), -1));
    });
    container.querySelectorAll("[data-bs-down]").forEach((btn) => {
      btn.addEventListener("click", () => actions.bsMovePlayer(Number(btn.getAttribute("data-bs-down")), 1));
    });
    container.querySelectorAll("[data-bs-del]").forEach((btn) => {
      btn.addEventListener("click", () => actions.bsRemovePlayer(Number(btn.getAttribute("data-bs-del"))));
    });
    document.getElementById("bs-clear-players")?.addEventListener("click", () => actions.bsClearPlayers());
    container.querySelectorAll("[data-bs-pack]").forEach((btn) => {
      btn.addEventListener("click", () => actions.bsTogglePack(btn.getAttribute("data-bs-pack")));
    });
    document.getElementById("bs-start-game")?.addEventListener("click", () => actions.bsStartGame());
    return;
  }

  document.getElementById("bs-open-standings-btn")?.addEventListener("click", () => {
    showBlankSlateStandingsModal({
      players: bs.players,
      winTargetPoints: bs.winTargetPoints
    });
  });

  if (bs.phase === "PASS_HANDOFF") {
    document.getElementById("bs-skip-cue")?.addEventListener("click", () => actions.bsSkipCue());
    document.getElementById("bs-pass-ready")?.addEventListener("click", () => actions.bsOpenPassInput());
    document.getElementById("bs-skip-pass-player")?.addEventListener("click", () => actions.bsSkipPassPlayer());
  }

  if (bs.phase === "PASS_INPUT") {
    document.getElementById("bs-skip-cue")?.addEventListener("click", () => actions.bsSkipCue());
    const ansInput = document.getElementById("bs-answer-input");
    const cuePrompt = bs.currentCard?.cue ?? "";
    ansInput?.addEventListener("input", (e) => {
      const val = e.target.value;
      actions.bsSetAnswerDraft(val);
      const err = getBlankSlateAnswerValidationError(val, cuePrompt);
      const feedbackEl = document.getElementById("bs-answer-feedback");
      if (feedbackEl) {
        feedbackEl.innerHTML =
          val.trim().length > 0 && err
            ? `<div class="error-text">${escapeHtml(err)}</div>`
            : `<div class="muted-text">Don't repeat a word already on the cue card.</div>`;
      }
      const submitBtn = document.getElementById("bs-submit-pass-answer");
      if (submitBtn) submitBtn.disabled = Boolean(err);
    });
    ansInput?.addEventListener("keydown", (e) => {
      if (e.key === "Enter" && !getBlankSlateAnswerValidationError(state.blankSlate.answerDraft, cuePrompt)) {
        e.preventDefault();
        actions.bsSubmitPassAnswer();
      }
    });
    document.getElementById("bs-submit-pass-answer")?.addEventListener("click", () => actions.bsSubmitPassAnswer());
    document.getElementById("bs-skip-pass-player")?.addEventListener("click", () => actions.bsSkipPassPlayer());
  }

  if (bs.phase === "REVIEW_ANSWERS") {
    document.getElementById("bs-skip-cue")?.addEventListener("click", () => actions.bsSkipCue());
    container.querySelectorAll("[data-bs-merge-grp]").forEach((btn) => {
      btn.addEventListener("click", () => actions.bsSelectMergeGroup(btn.getAttribute("data-bs-merge-grp")));
    });
    container.querySelectorAll("[data-bs-split]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const raw = btn.getAttribute("data-bs-split") || "";
        const [groupId, playerId] = raw.split("|");
        if (groupId && playerId) actions.bsSplitGroupMember(groupId, playerId);
      });
    });
    document.getElementById("bs-confirm-round")?.addEventListener("click", () => actions.bsConfirmRound());
  }

  if (bs.phase === "ROUND_RESULTS") {
    document.getElementById("bs-next-round")?.addEventListener("click", () => actions.bsNextRound());
  }

  if (bs.phase === "GAME_OVER") {
    document.getElementById("bs-over-setup")?.addEventListener("click", () => actions.bsResetToSetup());
    document.getElementById("bs-edit-setup")?.addEventListener("click", () => actions.bsResetToSetup());
    document.getElementById("bs-all-games")?.addEventListener("click", () => {
      actions.bsResetToSetup();
      actions.navigate("home");
    });
    document.getElementById("bs-play-again")?.addEventListener("click", () => actions.bsStartGame());
  }
}
