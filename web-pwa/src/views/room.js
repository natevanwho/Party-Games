import {
  ageBracketBadgeHtml,
  badgeActYourAge,
  badgeBlankSlate,
  badgeHerdMentality,
  badgeImposter,
  badgeJustOne,
  susSpySvg,
  svg
} from "../icons.js";
import {
  BLANK_SLATE_DEFAULT_WIN_TARGET,
  BLANK_SLATE_MAX_ANSWER_LEN,
  BLANK_SLATE_MIN_PLAYERS,
  GameMode,
  HERD_DEFAULT_WIN_TARGET,
  HERD_MAX_ANSWER_LEN,
  HERD_MIN_PLAYERS,
  JustOneDeckLengthMode,
  JustOneOutcome,
  MAX_ACT_YOUR_AGE,
  MIN_ACT_YOUR_AGE,
  MIN_ACT_YOUR_AGE_PLAYERS,
  areJustOneWordsSimilar,
  cluesMatchMysteryWord,
  doesJustOneClueContainMysteryWord,
  getBlankSlateAnswerValidationError,
  getJustOneClueValidationError,
  getPackItemCount,
  isHyphenatedJustOneClue,
  isPackForImposter,
  isSingleWordClueValid,
  resolveJustOneDeckSize
} from "../logic.js";
import { renderQrSvg } from "../qr.js";
import {
  DEFAULT_GUEST_PWA_BASE_URL,
  DEFAULT_ROOM_RELAY_URL,
  buildGuestJoinUrl
} from "../room-client.js";
import { isWebHapticsSupported, needsRoomAudioUnlock } from "../room-chime.js";
import {
  attachHoldToReveal,
  bindQuickAddRecentEvents,
  closeModal,
  escapeHtml,
  renderQuickAddRecentSection,
  showAyaOverrideModal,
  showConfirmModal,
  showModal,
  showToast
} from "./components.js";
import {
  extractBlankSlateCues,
  renderBlankSlateCueBannerHtml,
  renderBlankSlateEvaluationBannerHtml,
  renderBlankSlateGroupCardsHtml,
  renderBlankSlateScoreboardHud,
  showBlankSlateStandingsModal
} from "./blank-slate.js";
import {
  extractHerdMentalityQuestions,
  renderCowStackHud,
  renderHerdEvaluationBannerHtml,
  renderHerdGroupCardsHtml,
  renderPinkCowStatusBanner,
  showHerdStandingsModal
} from "./herd-mentality.js";

function effectiveRelayUrl(state) {
  return (
    state.room.overrideRelayUrl ||
    state.persisted.roomConfig?.relayUrl ||
    DEFAULT_ROOM_RELAY_URL
  ).trim();
}

function effectiveGuestBaseUrl(state) {
  return (
    state.persisted.roomConfig?.guestBaseUrl ||
    (typeof window !== "undefined" && /^https?:$/i.test(window.location.protocol)
      ? `${window.location.origin}${window.location.pathname}`
      : DEFAULT_GUEST_PWA_BASE_URL)
  ).trim();
}

export function showRoomRelaySettingsModal(state, actions) {
  const currentRelay =
    state.persisted.roomConfig?.relayUrl || state.room.overrideRelayUrl || DEFAULT_ROOM_RELAY_URL;
  const currentBase = state.persisted.roomConfig?.guestBaseUrl || "";
  showModal({
    title: "Room Relay Settings",
    badgeHtml: `<span class="pill primary">Built-In Ready</span>`,
    bodyHtml: `
      <div class="muted-text" style="font-size:13px; line-height:1.45;">
        The built-in Cloudflare relay is pre-configured out of the box—no setup needed. Edit only if switching to a custom Worker.
      </div>
      <div>
        <label class="field-label" for="relay-url-input">Cloudflare Worker URL</label>
        <input id="relay-url-input" class="field" type="url" placeholder="${escapeHtml(DEFAULT_ROOM_RELAY_URL)}" value="${escapeHtml(currentRelay)}" autocomplete="off" />
      </div>
      <div>
        <label class="field-label" for="guest-base-input">Guest Web PWA Link (for QR Code)</label>
        <input id="guest-base-input" class="field" type="url" placeholder="${escapeHtml(DEFAULT_GUEST_PWA_BASE_URL)}" value="${escapeHtml(currentBase)}" autocomplete="off" />
        <div class="muted-text" style="margin-top:4px; font-size:12px;">Leave blank to use this page's live HTTPS address automatically.</div>
      </div>
    `,
    actionsHtml: `
      <button type="button" class="btn btn-outline" id="relay-reset-btn">Reset</button>
      <button type="button" class="btn btn-outline flex-1" id="relay-cancel-btn">Cancel</button>
      <button type="button" class="btn btn-primary flex-1" id="relay-save-btn">Save</button>
    `,
    onMount: () => {
      document.getElementById("relay-reset-btn")?.addEventListener("click", () => {
        const relayEl = document.getElementById("relay-url-input");
        const baseEl = document.getElementById("guest-base-input");
        if (relayEl) relayEl.value = DEFAULT_ROOM_RELAY_URL;
        if (baseEl) baseEl.value = "";
      });
      document.getElementById("relay-cancel-btn")?.addEventListener("click", closeModal);
      document.getElementById("relay-save-btn")?.addEventListener("click", () => {
        const relayVal = document.getElementById("relay-url-input")?.value ?? "";
        const baseVal = document.getElementById("guest-base-input")?.value ?? "";
        actions.roomSaveConfig(relayVal, baseVal);
        closeModal();
      });
    }
  });
}

function buildInviteLinkForRoom(state, roomCode) {
  return buildGuestJoinUrl({
    guestBaseUrl: effectiveGuestBaseUrl(state),
    roomCode,
    relayUrl: effectiveRelayUrl(state)
  });
}

async function copyTextWithFeedback(text, label = "Invite link copied!") {
  try {
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(text);
      showToast(label);
      return;
    }
  } catch {
    // Fallback below
  }
  showToast(text);
}

export function showRoomQrModal(state) {
  const rs = state.room.roomState;
  if (!rs) return;
  const inviteUrl = buildInviteLinkForRoom(state, rs.roomCode);
  let qrHtml = "";
  try {
    qrHtml = renderQrSvg(inviteUrl, 224);
  } catch {
    qrHtml = `<div class="muted-text">QR URL too long — share Room Code <strong>${escapeHtml(rs.roomCode)}</strong> instead.</div>`;
  }
  showModal({
    title: `Room ${rs.roomCode}`,
    badgeHtml: `<span class="pill secondary">${rs.seats.filter((s) => s.connected).length}/${rs.seats.length} online</span>`,
    bodyHtml: `
      <div style="display:flex; flex-direction:column; align-items:center; gap:12px;">
        <div class="qr-frame">${qrHtml}</div>
        <div class="muted-text" style="text-align:center;">
          Point any phone camera at this QR code to join instantly in the browser—no app install needed.
        </div>
        <div class="room-code-banner">
          <span class="muted-text" style="font-size:12px; font-weight:700;">ROOM CODE</span>
          <span class="room-code-text">${escapeHtml(rs.roomCode)}</span>
        </div>
      </div>
    `,
    actionsHtml: `
      <button type="button" class="btn btn-outline flex-1" id="qr-copy-btn">${svg.copy} <span>Copy Link</span></button>
      <button type="button" class="btn btn-primary flex-1" id="qr-done-btn">Done</button>
    `,
    onMount: () => {
      document.getElementById("qr-done-btn")?.addEventListener("click", closeModal);
      document.getElementById("qr-copy-btn")?.addEventListener("click", () => copyTextWithFeedback(inviteUrl));
    }
  });
}

export function showRoomHostControlsModal(state, actions) {
  const rs = state.room.roomState;
  if (!rs || !rs.isHost) return;
  const jo = rs.justOne;
  const aya = rs.actYourAge;

  let overrideHtml = "";
  if (rs.gameType === "just_one" && jo) {
    if (jo.phase !== "ROUND_OUTCOME" && jo.phase !== "GAME_OVER") {
      overrideHtml += `
        <div style="display:flex; flex-direction:column; gap:8px;">
          <div class="muted-text" style="font-size:13px;">Skip ${escapeHtml(jo.guesserName)} for this turn without removing them. They stay in the circle for later turns.</div>
          <button type="button" class="btn btn-outline full" id="host-jo-skip-guesser">Skip Guesser → Next</button>
        </div>
      `;
    }
    if (jo.phase === "WRITE_CLUES") {
      const pendingWriters = jo.writerStatuses.filter((w) => !w.cluesSubmitted && !w.skipped);
      overrideHtml += `
        <div style="font-weight:750; font-size:15px; margin-top:8px;">Skip Clue Writer (This Round)</div>
        <div style="display:flex; flex-direction:column; gap:8px;">
          ${
            pendingWriters.length
              ? pendingWriters
                  .map(
                    (w) => `
                  <div class="list-row">
                    <span style="flex:1; font-weight:650;">${escapeHtml(w.name)}</span>
                    <button type="button" class="btn btn-outline btn-sm" data-host-skip-writer="${escapeHtml(w.playerId)}">Skip Round</button>
                  </div>
                `
                  )
                  .join("")
              : `<div class="muted-text">All writers are ready or skipped.</div>`
          }
          <button type="button" class="btn btn-secondary full" id="host-force-review">Force Advance to Review</button>
        </div>
      `;
    } else if (jo.phase === "REVIEW_CLUES") {
      overrideHtml += `
        <div style="display:flex; flex-direction:column; gap:8px; margin-top:8px;">
          <div class="muted-text" style="font-size:13px;">${
            jo.isGuesser
              ? `Since you're guessing, your teammates can filter duplicates and submit clues to you. Use this only as an emergency override if everyone's phone sleeps.`
              : `Only the Host can cancel clues and submit them to ${escapeHtml(jo.guesserName)}. Tap below to confirm &amp; submit now.`
          }</div>
          <button type="button" class="btn btn-outline full" id="host-force-confirm-clues">${
            jo.isGuesser
              ? `Emergency: Send Auto-Checked Clues`
              : `Confirm &amp; Submit Clues to ${escapeHtml(jo.guesserName)}`
          }</button>
        </div>
      `;
    }
  } else if (rs.gameType === "act_your_age" && aya) {
    if (aya.phase !== "TURN_RESULTS" && aya.phase !== "GAME_OVER") {
      overrideHtml += `
        <div style="display:flex; flex-direction:column; gap:8px;">
          <div class="muted-text" style="font-size:13px;">Skip ${escapeHtml(aya.actorName)}'s turn as Actor without kicking them. They return next rotation.</div>
          <button type="button" class="btn btn-outline full" id="host-aya-skip-actor">Skip Actor → Next</button>
        </div>
      `;
    }
    if (aya.phase === "PICK_QUESTIONS") {
      const pending = (aya.questionProgress ?? []).filter((g) => !g.submitted && !g.skipped);
      overrideHtml += `
        ${
          pending.length
            ? `<div style="font-weight:750; font-size:15px; margin-top:8px;">Skip Guesser (This Round)</div>
               <div style="display:flex; flex-direction:column; gap:8px;">
                 ${pending
                   .map(
                     (g) => `
                   <div class="list-row">
                     <span style="flex:1; font-weight:650;">${escapeHtml(g.playerName)}</span>
                     <button type="button" class="btn btn-outline btn-sm" data-host-aya-skip-player="${escapeHtml(g.playerId)}">Skip Round</button>
                   </div>`
                   )
                   .join("")}
               </div>`
            : ""
        }
        <button type="button" class="btn btn-secondary full" style="margin-top:8px;" id="host-force-readout">Force Advance to Circle Q&amp;A</button>
      `;
    } else if (aya.phase === "SUBMIT_GUESSES") {
      const pending = (aya.guessProgress ?? []).filter((g) => !g.submitted && !g.skipped);
      const hasAny = aya.guessProgress.some((g) => g.submitted);
      overrideHtml += `
        ${
          pending.length
            ? `<div style="font-weight:750; font-size:15px; margin-top:8px;">Skip Guesser (This Round)</div>
               <div style="display:flex; flex-direction:column; gap:8px;">
                 ${pending
                   .map(
                     (g) => `
                   <div class="list-row">
                     <span style="flex:1; font-weight:650;">${escapeHtml(g.playerName)}</span>
                     <button type="button" class="btn btn-outline btn-sm" data-host-aya-skip-player="${escapeHtml(g.playerId)}">Skip Round</button>
                   </div>`
                   )
                   .join("")}
               </div>`
            : ""
        }
        <button type="button" class="btn btn-secondary full" style="margin-top:8px;" id="host-force-score" ${hasAny ? "" : "disabled"}>Force Score Turn Now</button>
      `;
    }
  } else if (rs.gameType === "herd_mentality" && rs.herdMentality) {
    const hm = rs.herdMentality;
    if (hm.phase === "WRITE_ANSWERS") {
      const statuses = hm.submissionStatuses ?? [];
      const submittedCount = statuses.filter((s) => s.submitted).length;
      const pending = statuses.filter((s) => !s.submitted && !s.skipped);
      overrideHtml = `
        <div style="display:flex; flex-direction:column; gap:8px;">
          <div class="muted-text" style="font-size:13px;">Skipped players sit out this round only (immune to Pink Cow) and return next round.</div>
          ${
            pending.length
              ? pending
                  .map(
                    (s) => `
                  <div class="list-row">
                    <span style="flex:1; font-weight:650;">${escapeHtml(s.name)}</span>
                    <button type="button" class="btn btn-outline btn-sm" data-host-hm-skip-player="${escapeHtml(s.playerId)}">Skip Round</button>
                  </div>`
                  )
                  .join("")
              : `<div class="muted-text">All players have submitted or been skipped.</div>`
          }
          <button type="button" class="btn btn-pink-cow full" id="host-hm-force-review" ${submittedCount >= 2 ? "" : "disabled"}>Force Advance to Review (${submittedCount} ready)</button>
        </div>
      `;
    }
  } else if (rs.gameType === "blank_slate" && rs.blankSlate) {
    const bs = rs.blankSlate;
    if (bs.phase === "WRITE_ANSWERS") {
      const statuses = bs.submissionStatuses ?? [];
      const submittedCount = statuses.filter((s) => s.submitted).length;
      const pending = statuses.filter((s) => !s.submitted && !s.skipped);
      overrideHtml = `
        <div style="display:flex; flex-direction:column; gap:8px;">
          <div class="muted-text" style="font-size:13px;">Skipped players sit out this cue only and return automatically next round.</div>
          ${
            pending.length
              ? pending
                  .map(
                    (s) => `
                  <div class="list-row">
                    <span style="flex:1; font-weight:650;">${escapeHtml(s.name)}</span>
                    <button type="button" class="btn btn-outline btn-sm" data-host-bs-skip-player="${escapeHtml(s.playerId)}">Skip Round</button>
                  </div>`
                  )
                  .join("")
              : `<div class="muted-text">All players have submitted or been skipped.</div>`
          }
          <button type="button" class="btn btn-secondary full" id="host-bs-force-review" ${submittedCount >= 2 ? "" : "disabled"}>Force Advance to Review (${submittedCount} ready)</button>
        </div>
      `;
    }
  } else if (rs.gameType === "imposter" && rs.imposter) {
    const imp = rs.imposter;
    const statuses = imp.playerStatuses ?? [];
    if (imp.phase === "ROLE_VIEW") {
      const pending = statuses.filter((p) => !p.ready && !p.skipped);
      overrideHtml = `
        <div style="display:flex; flex-direction:column; gap:8px;">
          ${
            pending.length
              ? `<div class="muted-text" style="font-size:13px;">Skip a player who needs to step away this round—they return automatically next round.</div>
                 ${pending
                   .map(
                     (p) => `
                   <div class="list-row">
                     <span style="flex:1; font-weight:650;">${escapeHtml(p.playerName)}</span>
                     <button type="button" class="btn btn-outline btn-sm" data-host-imp-skip-player="${escapeHtml(p.playerId)}">Skip Round</button>
                   </div>`
                   )
                   .join("")}`
              : `<div class="muted-text">All players are ready or skipped.</div>`
          }
          <button type="button" class="btn btn-primary full" id="host-imp-force-discussion">Force Start Circle Discussion</button>
        </div>
      `;
    } else if (imp.phase === "DISCUSSION") {
      overrideHtml = `
        <button type="button" class="btn btn-primary full" id="host-imp-force-voting">Force Start Voting</button>
      `;
    } else if (imp.phase === "VOTING") {
      const pending = statuses.filter((p) => !p.hasVoted && !p.skipped);
      overrideHtml = `
        <div style="display:flex; flex-direction:column; gap:8px;">
          ${
            pending.length
              ? `<div class="muted-text" style="font-size:13px;">Skip a player who is away for voting this round—they return next round.</div>
                 ${pending
                   .map(
                     (p) => `
                   <div class="list-row">
                     <span style="flex:1; font-weight:650;">${escapeHtml(p.playerName)}</span>
                     <button type="button" class="btn btn-outline btn-sm" data-host-imp-skip-player="${escapeHtml(p.playerId)}">Skip Round</button>
                   </div>`
                   )
                   .join("")}`
              : `<div class="muted-text">All players have voted or been skipped.</div>`
          }
          <button type="button" class="btn btn-primary full" id="host-imp-force-results">Lock Votes &amp; Reveal Now</button>
        </div>
      `;
    }
  }

  const skipInfo =
    rs.gameType === "just_one" && jo && jo.phase !== "ROUND_OUTCOME" && jo.phase !== "GAME_OVER"
      ? { type: "JO_SKIP_CARD", label: "Skip to Next Word" }
      : rs.gameType === "act_your_age" && aya && aya.phase !== "TURN_RESULTS" && aya.phase !== "GAME_OVER"
      ? { type: "AYA_SKIP_QUESTION", label: aya.phase === "PICK_QUESTIONS" ? "Redraw New Questions" : "Skip & Redraw All Questions" }
      : rs.gameType === "herd_mentality" && rs.herdMentality && (rs.herdMentality.phase === "WRITE_ANSWERS" || rs.herdMentality.phase === "REVIEW_ANSWERS")
      ? { type: "HM_SKIP_QUESTION", label: "Skip to Next Question" }
      : rs.gameType === "blank_slate" && rs.blankSlate && (rs.blankSlate.phase === "WRITE_ANSWERS" || rs.blankSlate.phase === "REVIEW_ANSWERS")
      ? { type: "BS_SKIP_CUE", label: "Skip to Next Cue" }
      : rs.gameType === "imposter" && rs.imposter && (rs.imposter.phase === "ROLE_VIEW" || rs.imposter.phase === "DISCUSSION" || rs.imposter.phase === "VOTING")
      ? { type: "IMP_SKIP_PROMPT", label: rs.imposter.mode === GameMode.QUESTIONS ? "Skip to Next Question" : "Skip to Next Word" }
      : null;

  if (skipInfo) {
    overrideHtml += `
      <div style="margin-top:8px;">
        <button type="button" class="btn btn-outline full" id="host-skip-prompt-btn">${svg.shuffle} <span>${escapeHtml(skipInfo.label)}</span></button>
      </div>
    `;
  }

  const guests = rs.seats.filter((s) => !s.isHost);
  showModal({
    title: "Host Room Controls",
    badgeHtml: `<span class="pill primary">${escapeHtml(rs.roomCode)}</span>`,
    bodyHtml: `
      ${overrideHtml ? `${overrideHtml}<div class="divider"></div>` : ""}
      <div style="font-weight:750; font-size:15px;">Switch Game (Same Room &amp; Players)</div>
      <div class="muted-text" style="font-size:12px;">Keep everyone connected and jump right into another game's lobby.</div>
      <button type="button" class="btn btn-outline full" id="host-switch-game-btn">${svg.shuffle} <span>Switch Game</span></button>
      <div class="divider"></div>
      <div style="font-weight:750; font-size:15px;">Players in Room (${rs.seats.length})</div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${
          guests.length
            ? guests
                .map(
                  (s) => `
                <div class="list-row">
                  <span class="status-dot ${s.connected ? "online" : "offline"}"></span>
                  <span style="flex:1; font-weight:650;">${escapeHtml(s.playerName)}</span>
                  <button type="button" class="btn btn-outline btn-sm" data-host-kick="${escapeHtml(s.playerId)}" style="color:var(--danger);">Remove</button>
                </div>
              `
                )
                .join("")
            : `<div class="muted-text">No guests joined yet.</div>`
        }
      </div>
    `,
    actionsHtml: `
      <button type="button" class="btn btn-tertiary flex-1" id="host-end-room-btn">End Room for All</button>
      <button type="button" class="btn btn-outline flex-1" id="host-ctrl-close">Close</button>
    `,
    onMount: (root) => {
      document.getElementById("host-ctrl-close")?.addEventListener("click", closeModal);
      document.getElementById("host-force-review")?.addEventListener("click", () => {
        actions.roomSend({ type: "JO_FORCE_TO_REVIEW" });
        closeModal();
      });
      document.getElementById("host-force-confirm-clues")?.addEventListener("click", () => {
        actions.roomSend({ type: "JO_CONFIRM_CLUES" });
        closeModal();
      });
      document.getElementById("host-force-readout")?.addEventListener("click", () => {
        actions.roomSend({ type: "AYA_FORCE_TO_READOUT" });
        closeModal();
      });
      document.getElementById("host-force-score")?.addEventListener("click", () => {
        actions.roomSend({ type: "AYA_FORCE_SCORE_TURN" });
        closeModal();
      });
      document.getElementById("host-hm-force-review")?.addEventListener("click", () => {
        actions.roomSend({ type: "HM_FORCE_TO_REVIEW" });
        closeModal();
      });
      document.getElementById("host-bs-force-review")?.addEventListener("click", () => {
        actions.roomSend({ type: "BS_FORCE_TO_REVIEW" });
        closeModal();
      });
      document.getElementById("host-imp-force-discussion")?.addEventListener("click", () => {
        actions.roomSend({ type: "IMP_START_DISCUSSION" });
        closeModal();
      });
      document.getElementById("host-imp-force-voting")?.addEventListener("click", () => {
        actions.roomSend({ type: "IMP_START_VOTING" });
        closeModal();
      });
      document.getElementById("host-imp-force-results")?.addEventListener("click", () => {
        actions.roomSend({ type: "IMP_LOCK_RESULTS" });
        closeModal();
      });
      document.getElementById("host-skip-prompt-btn")?.addEventListener("click", () => {
        if (skipInfo) {
          actions.roomRecordSkippedPrompt(rs);
          if (skipInfo.type === "JO_SKIP_CARD") {
            state.room.unlockedSecretKey = null;
            state.room.joClueDrafts = ["", ""];
          } else if (skipInfo.type === "IMP_SKIP_PROMPT") {
            state.room.unlockedSecretKey = null;
            state.room.impAnswerDraft = "";
            state.room.impVoteSuspectIds = [];
            state.room.impVoteNoImposters = false;
          } else if (skipInfo.type === "HM_SKIP_QUESTION") {
            state.room.hmAnswerDraft = "";
          } else if (skipInfo.type === "BS_SKIP_CUE") {
            state.room.bsAnswerDraft = "";
          }
          actions.roomSend({ type: skipInfo.type });
        }
        closeModal();
      });
      document.getElementById("host-switch-game-btn")?.addEventListener("click", () => {
        closeModal();
        showRoomSwitchGameModal(state, actions);
      });
      root.querySelectorAll("[data-host-skip-writer]").forEach((btn) => {
        btn.addEventListener("click", () => {
          actions.roomSend({ type: "JO_SKIP_WRITER", playerId: btn.getAttribute("data-host-skip-writer") });
          closeModal();
        });
      });
      document.getElementById("host-jo-skip-guesser")?.addEventListener("click", () => {
        state.room.unlockedSecretKey = null;
        state.room.joClueDrafts = ["", ""];
        actions.roomSend({ type: "JO_SKIP_GUESSER" });
        closeModal();
      });
      document.getElementById("host-aya-skip-actor")?.addEventListener("click", () => {
        state.room.unlockedSecretKey = null;
        state.room.ayaSelectedCardId = null;
        state.room.ayaGuessDraft = "";
        actions.roomSend({ type: "AYA_SKIP_ACTOR" });
        closeModal();
      });
      root.querySelectorAll("[data-host-aya-skip-player]").forEach((btn) => {
        btn.addEventListener("click", () => {
          actions.roomSend({ type: "AYA_SKIP_PLAYER", playerId: btn.getAttribute("data-host-aya-skip-player") });
          closeModal();
        });
      });
      root.querySelectorAll("[data-host-hm-skip-player]").forEach((btn) => {
        btn.addEventListener("click", () => {
          actions.roomSend({ type: "HM_SKIP_PLAYER", playerId: btn.getAttribute("data-host-hm-skip-player") });
          closeModal();
        });
      });
      root.querySelectorAll("[data-host-bs-skip-player]").forEach((btn) => {
        btn.addEventListener("click", () => {
          actions.roomSend({ type: "BS_SKIP_PLAYER", playerId: btn.getAttribute("data-host-bs-skip-player") });
          closeModal();
        });
      });
      root.querySelectorAll("[data-host-imp-skip-player]").forEach((btn) => {
        btn.addEventListener("click", () => {
          actions.roomSend({ type: "IMP_SKIP_PLAYER", playerId: btn.getAttribute("data-host-imp-skip-player") });
          closeModal();
        });
      });
      root.querySelectorAll("[data-host-kick]").forEach((btn) => {
        btn.addEventListener("click", () => {
          actions.roomSend({ type: "KICK_SEAT", playerId: btn.getAttribute("data-host-kick") });
          closeModal();
        });
      });
      document.getElementById("host-end-room-btn")?.addEventListener("click", () => {
        closeModal();
        showConfirmModal({
          title: "End Room for Everyone?",
          body: "All connected guests will be disconnected and the room code will close.",
          confirmLabel: "End Room",
          onConfirm: () => actions.roomEndForAll()
        });
      });
    }
  });
}

export function showRoomSwitchGameModal(state, actions) {
  const rs = state.room.roomState;
  if (!rs || !rs.isHost) return;
  const games = [
    { type: "imposter", title: "Imposter", desc: "Social Deduction · Words & Questions", badge: badgeImposter(true) },
    { type: "just_one", title: "Just One", desc: "Cooperative Word Guessing", badge: badgeJustOne(true) },
    { type: "act_your_age", title: "Act Your Age", desc: "Secret Age 1–100 · Character Improv", badge: badgeActYourAge(true) },
    { type: "herd_mentality", title: "Herd Mentality", desc: "Think Like the Herd · Avoid Pink Cow", badge: badgeHerdMentality(true) },
    { type: "blank_slate", title: "Blank Slate", desc: "Exact Pair +3 · Crowd Match +1", badge: badgeBlankSlate(true) }
  ];
  showModal({
    title: "Switch Room Game",
    badgeHtml: `<span class="pill primary">Room ${escapeHtml(rs.roomCode)}</span>`,
    bodyHtml: `
      <div class="muted-text" style="font-size:13px;">
        Keep all ${rs.seats.length} players in the same QR room and switch right to a new game lobby.
      </div>
      <div class="switch-game-grid">
        ${games
          .map((g) => {
            const current = rs.gameType === g.type;
            return `
              <button type="button" class="switch-game-btn ${current ? "current" : ""}" data-switch-game="${g.type}">
                ${g.badge}
                <div style="flex:1; min-width:0;">
                  <div style="font-weight:800; font-size:15px;">${escapeHtml(g.title)}</div>
                  <div class="muted-text" style="font-size:12px;">${escapeHtml(g.desc)}</div>
                </div>
                ${current ? `<span class="pill primary">Current</span>` : `<span class="muted-text">${svg.forward}</span>`}
              </button>
            `;
          })
          .join("")}
      </div>
    `,
    actionsHtml: `<button type="button" class="btn btn-outline full" id="switch-game-cancel">Cancel</button>`,
    onMount: (root) => {
      document.getElementById("switch-game-cancel")?.addEventListener("click", closeModal);
      root.querySelectorAll("[data-switch-game]").forEach((btn) => {
        btn.addEventListener("click", () => {
          const target = btn.getAttribute("data-switch-game");
          closeModal();
          if (target) actions.roomSwitchGame(target);
        });
      });
    }
  });
}

function renderSoundToggleButton(state, compact = false) {
  const soundEnabled = state.persisted.roomConfig?.soundEnabled !== false;
  if (compact) {
    return `<button type="button" class="btn btn-outline btn-sm" data-room-sound-toggle aria-label="${soundEnabled ? "Mute room chimes" : "Enable room chimes"}" title="${soundEnabled ? "Chimes On (tap to mute)" : "Chimes Muted (tap to enable)"}" style="padding:6px 10px; min-width:42px;">${soundEnabled ? svg.volumeUp : svg.volumeOff}</button>`;
  }
  return `<button type="button" class="icon-btn" data-room-sound-toggle aria-label="${soundEnabled ? "Mute room chimes" : "Enable room chimes"}" title="${soundEnabled ? "Chimes On" : "Chimes Muted"}">${soundEnabled ? svg.volumeUp : svg.volumeOff}</button>`;
}

function renderHapticsToggleButton(state, compact = false) {
  if (!isWebHapticsSupported()) return "";
  const hapticsEnabled = state.persisted.roomConfig?.hapticsEnabled !== false;
  if (compact) {
    return `<button type="button" class="btn btn-outline btn-sm" data-room-haptics-toggle aria-label="${hapticsEnabled ? "Turn off room vibration" : "Enable room vibration"}" title="${hapticsEnabled ? "Vibration On (tap to turn off)" : "Vibration Off (tap to enable)"}" style="padding:6px 10px; min-width:42px;">${hapticsEnabled ? svg.vibrateOn : svg.vibrateOff}</button>`;
  }
  return `<button type="button" class="icon-btn" data-room-haptics-toggle aria-label="${hapticsEnabled ? "Turn off room vibration" : "Enable room vibration"}" title="${hapticsEnabled ? "Vibration On" : "Vibration Off"}">${hapticsEnabled ? svg.vibrateOn : svg.vibrateOff}</button>`;
}

function renderHostTopBar(state, rs) {
  const onlineCount = rs.seats.filter((s) => s.connected).length;
  return `
    <div class="room-host-bar">
      <span class="pill primary" style="font-weight:800;">Room ${escapeHtml(rs.roomCode)}</span>
      <span class="muted-text" style="flex:1; font-weight:650; font-size:13px; white-space:nowrap;">${onlineCount}/${rs.seats.length}</span>
      ${renderSoundToggleButton(state, true)}
      ${renderHapticsToggleButton(state, true)}
      <button type="button" class="btn btn-outline btn-sm" id="room-show-qr-btn">${svg.qrCode} <span>QR</span></button>
      ${
        rs.isHost
          ? `<button type="button" class="btn btn-outline btn-sm" id="room-host-controls-btn">${svg.settings} <span>Host</span></button>`
          : ""
      }
    </div>
  `;
}

function renderConnectionBanner(room) {
  if (room.connectionStatus === "connected" || room.connectionStatus === "idle") return "";
  const isError = room.connectionStatus === "error";
  return `
    <div class="card ${isError ? "tertiary-tint" : "primary-tint"}" style="padding:10px 14px; flex-direction:row; align-items:center; justify-content:space-between;">
      <span style="font-size:13px; font-weight:650;">${escapeHtml(room.connectionMessage || "Reconnecting to room...")}</span>
      <button type="button" class="btn btn-outline btn-sm" id="room-retry-conn">Retry</button>
    </div>
  `;
}

function renderIosAudioUnlockBanner(state) {
  if (state.persisted.roomConfig?.soundEnabled === false) return "";
  if (!needsRoomAudioUnlock()) return "";
  return `
    <button type="button" class="ios-audio-unlock-banner" id="room-enable-sound-banner">
      <span class="order-badge primary" style="width:40px; height:40px; border-radius:12px;">${svg.volumeUp}</span>
      <div style="flex:1; min-width:0; text-align:left;">
        <div style="font-weight:800; font-size:14px;">Tap to Enable Sound</div>
        <div class="muted-text" style="font-size:12px;">Tap once so iOS Safari &amp; PWAs play chimes, Pink Cow moos, and all game result sounds.</div>
      </div>
      <span class="pill primary">Enable</span>
    </button>
  `;
}

function renderJoinLookupScreen(state) {
  const room = state.room;
  const recent = state.persisted.recentPlayers ?? [];
  const relayUrl = effectiveRelayUrl(state);
  const canJoin =
    room.joinCodeInput.trim().length === 4 &&
    room.joinNameInput.trim().length > 0 &&
    Boolean(relayUrl) &&
    !room.isConnecting;

  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="room-back-home" aria-label="Back to games hub">${svg.back}</button>
        <div class="top-header-text">
          <h1>Join QR Room</h1>
          <div class="subtitle">Play on your own phone · No install required</div>
        </div>
        <button type="button" class="icon-btn" id="room-open-relay-settings" aria-label="Room relay settings">${svg.settings}</button>
      </div>

      <div class="screen-scroll with-sticky-footer">
        <div class="card primary-tint">
          <div class="row-gap">
            <span class="order-badge">${svg.qrCode}</span>
            <div style="flex:1;">
              <div style="font-weight:800; font-size:16px;">Enter Room Code &amp; Name</div>
              <div class="muted-text">Ask the Host for the 4-letter code or scan their QR code with your camera.</div>
            </div>
          </div>
          <div>
            <label class="field-label" for="room-join-code">Room Code</label>
            <input id="room-join-code" class="field room-code-input" type="text" maxlength="4" placeholder="ABCD" value="${escapeHtml(room.joinCodeInput)}" autocomplete="off" />
          </div>
          <div>
            <label class="field-label" for="room-join-name">Your Name</label>
            <input id="room-join-name" class="field" type="text" maxlength="24" placeholder="Enter your name" value="${escapeHtml(room.joinNameInput)}" autocomplete="off" />
          </div>

          ${
            recent.length
              ? renderQuickAddRecentSection({
                  quickNames: recent,
                  gamePrefix: "roomjoin",
                  accentColorVar: "var(--primary)"
                })
              : ""
          }

          <label class="row-gap" style="cursor:pointer; font-size:13px;">
            <input type="checkbox" id="room-reclaim-check" ${room.reclaimSeat ? "checked" : ""} />
            <span>Reclaiming my previous seat after refreshing or losing signal</span>
          </label>

          ${room.joinError ? `<div class="error-text">${escapeHtml(room.joinError)}</div>` : ""}
        </div>

        <div class="card low">
          <div class="row-between">
            <div style="font-weight:750; font-size:15px;">Relay Server</div>
            <button type="button" class="btn-text" id="room-edit-relay-inline" style="min-height:36px; padding:4px 8px;">Configure</button>
          </div>
          <div class="muted-text" style="word-break:break-all;">
            ${relayUrl ? escapeHtml(relayUrl) : "Not configured yet — scan a Host QR code or tap Configure to paste your Cloudflare Worker URL."}
          </div>
        </div>
      </div>

      <div class="sticky-footer">
        <button type="button" class="btn btn-primary full" id="room-join-submit" ${canJoin ? "" : "disabled"}>
          ${svg.play} <span>${room.isConnecting ? "Joining Room..." : "Join Circle"}</span>
        </button>
      </div>
    </div>
  `;
}

function renderLobbyScreen(state) {
  const rs = state.room.roomState;
  const isJustOne = rs.gameType === "just_one";
  const isHerdMentality = rs.gameType === "herd_mentality";
  const isBlankSlate = rs.gameType === "blank_slate";
  const isImposter = rs.gameType === "imposter";
  const inviteUrl = buildInviteLinkForRoom(state, rs.roomCode);
  let qrHtml = "";
  try {
    qrHtml = renderQrSvg(inviteUrl, 200);
  } catch {
    qrHtml = "";
  }

  const deckSize = resolveJustOneDeckSize(Math.max(3, rs.seats.length), state.justOne.deckLengthMode);
  const wordCount = new Set(
    state.allPacks
      .filter((p) => state.justOne.selectedWordPackIds.has(p.id))
      .flatMap((p) => (p.wordItems ?? []).map((w) => w.word.trim().toLowerCase()))
  ).size;
  const ayaCardCount = state.allPacks
    .filter((p) => p.targetGame === "ACT_YOUR_AGE")
    .reduce((sum, p) => sum + (p.wordItems?.length ?? 0), 0);
  const herdPromptCount = extractHerdMentalityQuestions(
    state.allPacks,
    state.herdMentality?.selectedPackIds
  ).length;
  const bsCueCount = extractBlankSlateCues(
    state.allPacks,
    state.blankSlate?.selectedPackIds
  ).length;
  const impSelectedIds =
    state.imposter.selectedMode === GameMode.WORDS
      ? state.imposter.selectedWordPackIds
      : state.imposter.selectedQuestionPackIds;
  const impPromptCount = state.allPacks
    .filter((p) => isPackForImposter(p) && p.mode === state.imposter.selectedMode && impSelectedIds.has(p.id))
    .reduce((sum, p) => sum + getPackItemCount(p), 0);

  const minPlayers = isHerdMentality
    ? HERD_MIN_PLAYERS
    : isBlankSlate
    ? BLANK_SLATE_MIN_PLAYERS
    : 3;
  const canHostStart =
    rs.isHost &&
    rs.seats.length >= minPlayers &&
    (isJustOne
      ? wordCount >= 5
      : isHerdMentality
      ? herdPromptCount >= 1
      : isBlankSlate
      ? bsCueCount >= 1
      : isImposter
      ? impPromptCount >= 1
      : ayaCardCount >= rs.seats.length * 5);

  const badgeHtml = isJustOne
    ? badgeJustOne(true)
    : isHerdMentality
    ? badgeHerdMentality(true)
    : isBlankSlate
    ? badgeBlankSlate(true)
    : isImposter
    ? badgeImposter(true)
    : badgeActYourAge(true);
  const roomTitle = isJustOne
    ? "Just One Room"
    : isHerdMentality
    ? "Herd Mentality Room"
    : isBlankSlate
    ? "Blank Slate Room"
    : isImposter
    ? "Imposter Room"
    : "Act Your Age Room";
  const guideKey = isJustOne
    ? "just_one"
    : isHerdMentality
    ? "herd_mentality"
    : isBlankSlate
    ? "blank_slate"
    : isImposter
    ? "imposter"
    : "act_your_age";

  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="room-leave-btn" aria-label="Leave room">${svg.back}</button>
        ${badgeHtml}
        <div class="top-header-text">
          <h1>${roomTitle}</h1>
          <div class="subtitle">Own-Device Lobby · ${rs.isHost ? "You are Hosting &amp; Playing" : `Joined as ${escapeHtml(rs.myName)}`}</div>
        </div>
        ${renderSoundToggleButton(state, false)}
        ${renderHapticsToggleButton(state, false)}
        <button type="button" class="icon-btn" data-open-guide="${guideKey}" aria-label="Rules">${svg.help}</button>
      </div>

      <div class="screen-scroll with-sticky-footer">
        ${renderConnectionBanner(state.room)}
        ${renderIosAudioUnlockBanner(state)}

        <div class="card ${isJustOne || isBlankSlate ? "secondary-tint" : "primary-tint"}" style="align-items:center; text-align:center;">
          <div class="room-code-banner">
            <span class="muted-text" style="font-size:12px; font-weight:750;">ROOM CODE</span>
            <span class="room-code-text">${escapeHtml(rs.roomCode)}</span>
          </div>
          ${qrHtml ? `<div class="qr-frame">${qrHtml}</div>` : ""}
          <div class="muted-text" style="font-size:13px;">
            Guests scan this QR code with their phone camera to join directly in the browser.
          </div>
          <button type="button" class="btn btn-outline btn-sm" id="room-copy-invite-btn">
            ${svg.copy} <span>Copy Invite Link</span>
          </button>
        </div>

        ${
          rs.isHost
            ? `
          <div class="card low">
            <div style="font-weight:750; font-size:15px;">Your Circle Name (Host Plays Too)</div>
            <div class="input-row">
              <input id="room-host-name-input" class="field" type="text" maxlength="24" value="${escapeHtml(state.room.hostNameEdit)}" autocomplete="off" />
              <button type="button" class="btn btn-primary" id="room-host-name-save">Update</button>
            </div>
          </div>
        `
            : ""
        }

        <div class="card">
          <div class="row-between">
            <div style="font-weight:750; font-size:17px;">Circle Seating Order</div>
            <span class="pill secondary">${rs.seats.length} seated</span>
          </div>
          <div class="muted-text">Turns rotate clockwise in this order.</div>
          <div style="display:flex; flex-direction:column; gap:8px;">
            ${rs.seats
              .map(
                (s, idx) => `
              <div class="list-row ${s.playerId === rs.myPlayerId ? "secondary-tint" : ""}">
                <span class="order-badge secondary">${idx + 1}</span>
                <span class="status-dot ${s.connected ? "online" : "offline"}" title="${s.connected ? "Online" : "Offline"}"></span>
                <div style="flex:1; min-width:0;">
                  <div style="font-weight:700;">${escapeHtml(s.playerName)}</div>
                  <div class="muted-text" style="font-size:12px;">
                    ${s.isHost ? "Host" : "Player"}${s.playerId === rs.myPlayerId ? " · You" : ""}${s.connected ? "" : " · Reconnecting"}
                  </div>
                </div>
                ${
                  rs.isHost
                    ? `
                  <button type="button" class="icon-btn" data-seat-up="${idx}" ${idx === 0 ? "disabled" : ""} aria-label="Move up">${svg.up}</button>
                  <button type="button" class="icon-btn" data-seat-down="${idx}" ${idx === rs.seats.length - 1 ? "disabled" : ""} aria-label="Move down">${svg.down}</button>
                  ${
                    !s.isHost
                      ? `<button type="button" class="icon-btn" data-seat-kick="${escapeHtml(s.playerId)}" aria-label="Remove">${svg.close}</button>`
                      : ""
                  }
                `
                    : ""
                }
              </div>
            `
              )
              .join("")}
          </div>
        </div>

        <div class="card low">
          <div class="row-between">
            <div style="font-weight:750; font-size:15px;">Room Settings</div>
            ${
              rs.isHost
                ? `<button type="button" class="btn btn-outline btn-sm" id="room-lobby-switch-game-btn">${svg.shuffle} <span>Switch Game</span></button>`
                : ""
            }
          </div>
          <div class="muted-text">
            ${
              isJustOne
                ? `Just One · ${deckSize}-card deck · ${wordCount} unique words selected`
                : isHerdMentality
                ? `Herd Mentality · First to ${HERD_DEFAULT_WIN_TARGET} Cows · ${herdPromptCount} prompts selected`
                : isBlankSlate
                ? `Blank Slate · First to ${state.blankSlate?.winTargetOption ?? BLANK_SLATE_DEFAULT_WIN_TARGET} pts · ${bsCueCount} cues selected`
                : isImposter
                ? `Imposter · ${state.imposter.selectedMode === GameMode.WORDS ? "Words" : "Questions"} · ${state.imposter.isRandomImposterCount ? "Random imposters" : `${state.imposter.imposterCount} imposter${state.imposter.imposterCount === 1 ? "" : "s"}`} · ${impPromptCount} prompts`
                : `Act Your Age · ${state.actYourAge.rotationsCount} circle rotations · 5-card question hands`
            }
          </div>
          ${
            rs.isHost && isImposter
              ? `
            <div class="flow-row" style="margin-top:4px;">
              <button type="button" class="chip ${state.imposter.selectedMode === GameMode.WORDS ? "selected" : ""}" data-lobby-imp-mode="WORDS">Words</button>
              <button type="button" class="chip ${state.imposter.selectedMode === GameMode.QUESTIONS ? "selected" : ""}" data-lobby-imp-mode="QUESTIONS">Questions</button>
              <button type="button" class="chip ${state.imposter.isRandomImposterCount ? "selected" : ""}" id="lobby-imp-random">${svg.shuffle} <span>Random Imposters</span></button>
            </div>
            <div class="row-between" style="margin-top:4px;">
              <span class="muted-text" style="font-size:13px;">Imposters:</span>
              <div class="row-gap" style="gap:6px;">
                <button type="button" class="btn btn-outline btn-sm" id="lobby-imp-dec" ${state.imposter.isRandomImposterCount || state.imposter.imposterCount <= 0 ? "disabled" : ""}>−</button>
                <span style="min-width:20px; text-align:center; font-weight:800;">${state.imposter.isRandomImposterCount ? "?" : state.imposter.imposterCount}</span>
                <button type="button" class="btn btn-outline btn-sm" id="lobby-imp-inc" ${state.imposter.isRandomImposterCount || state.imposter.imposterCount >= Math.max(2, rs.seats.length) ? "disabled" : ""}>+</button>
              </div>
            </div>
          `
              : rs.isHost && isActYourAgeCheck(rs.gameType)
              ? `
            <div class="flow-row" style="margin-top:4px;">
              ${[1, 2, 3]
                .map(
                  (r) => `<button type="button" class="chip ${state.actYourAge.rotationsCount === r ? "selected-secondary" : ""}" data-lobby-aya-rot="${r}">${r} ${r === 1 ? "Round" : "Rounds"}</button>`
                )
                .join("")}
            </div>
          `
              : rs.isHost && isBlankSlate
              ? `
            <div class="flow-row" style="margin-top:4px;">
              ${[15, 25, 35]
                .map(
                  (pts) => `<button type="button" class="chip ${(state.blankSlate?.winTargetOption ?? 25) === pts ? "selected-secondary" : ""}" data-lobby-bs-target="${pts}">Goal ${pts} pts</button>`
                )
                .join("")}
            </div>
          `
              : ""
          }
        </div>
      </div>

      <div class="sticky-footer">
        ${
          rs.isHost
            ? `
          ${rs.seats.length < minPlayers ? `<div class="muted-text">Waiting for at least ${minPlayers} players (${minPlayers - rs.seats.length} more needed)...</div>` : ""}
          <button type="button" class="btn ${isHerdMentality ? "btn-pink-cow" : isImposter ? "btn-primary" : "btn-secondary"} full" id="room-host-start-btn" ${canHostStart ? "" : "disabled"}>
            ${svg.play} <span>${isJustOne ? `Start ${deckSize}-Card Just One` : isHerdMentality ? "Start Herd Mentality" : isBlankSlate ? "Start Blank Slate" : isImposter ? "Start Imposter" : "Start Act Your Age"}</span>
          </button>
        `
            : `
          <div class="muted-text" style="text-align:center;">Waiting for the Host to start the game...</div>
        `
        }
      </div>
    </div>
  `;
}

function isActYourAgeCheck(gameType) {
  return gameType === "act_your_age";
}

function computeRoomJoClueFeedbackHtml(drafts, cluesRequired, mysteryWord) {
  const activeDrafts = (drafts ?? []).slice(0, cluesRequired).map((c) => String(c ?? "").trim());
  const errors = activeDrafts
    .map((c) => (c.length ? getJustOneClueValidationError(c, mysteryWord) : null))
    .filter(Boolean);

  if (errors.length) {
    return `<div class="error-text">${escapeHtml(errors[0])}</div>`;
  }

  if (
    cluesRequired >= 2 &&
    activeDrafts[0] &&
    activeDrafts[1] &&
    isSingleWordClueValid(activeDrafts[0], mysteryWord) &&
    isSingleWordClueValid(activeDrafts[1], mysteryWord) &&
    areJustOneWordsSimilar(activeDrafts[0], activeDrafts[1])
  ) {
    return `<div class="error-text">Not allowed: Your two clues match each other! Enter two different legal 1-word clues.</div>`;
  }

  if (
    mysteryWord &&
    activeDrafts.some((c) => isSingleWordClueValid(c, mysteryWord) && cluesMatchMysteryWord(c, mysteryWord))
  ) {
    return `<div style="font-size:13px; font-weight:650; color:var(--tertiary);">Heads up: matches the mystery word and will auto-cancel in Review! Enter a different legal clue.</div>`;
  }

  return "";
}

function renderRoomClueBreakdownRows(clues, mysteryWord = "") {
  return clues
    .map((c) => {
      const badge =
        c.isCanceled && isHyphenatedJustOneClue(c.rawText)
          ? "Hyphenated"
          : c.isCanceled && doesJustOneClueContainMysteryWord(c.rawText, mysteryWord)
          ? "Contains Word"
          : c.isCanceled && getJustOneClueValidationError(c.rawText, mysteryWord)
          ? "Invalid/Acronym"
          : c.isCanceled
          ? "Canceled"
          : "Shown";
      return `
        <div class="empire-entry ${c.isCanceled ? "fake marked" : ""}" style="cursor:default;">
          <span class="empire-entry-name" style="font-size:17px;">${escapeHtml(c.rawText)}</span>
          ${c.writerName ? `<span class="muted-text">${escapeHtml(c.writerName)}</span>` : ""}
          ${c.isCanceled ? `<span class="canceled-stamp">CANCELED!</span>` : ""}
          <span class="pill ${c.isCanceled ? "tertiary-solid" : "secondary"}">${badge}</span>
        </div>
      `;
    })
    .join("");
}

function renderJustOneRoomPlaying(state) {
  const rs = state.room.roomState;
  const jo = rs.justOne;
  const room = state.room;
  const secretKey = `jo_${jo.cardNumberInGame}_${jo.promptRevision ?? 0}_${jo.phase}`;
  const isHostPrivacyUnlocked = !rs.isHost || room.unlockedSecretKey === secretKey;

  const correctCount = (jo.history ?? []).filter((h) => h.outcome === JustOneOutcome.CORRECT).length;
  const wrongCount = (jo.history ?? []).filter((h) => h.outcome === JustOneOutcome.WRONG).length;
  const skippedCount = (jo.history ?? []).filter((h) => h.outcome === JustOneOutcome.SKIPPED).length;
  const canHostSkipCard =
    rs.isHost && jo.phase !== "ROUND_OUTCOME" && jo.phase !== "GAME_OVER";

  const hud = `
    <div class="stat-grid">
      <div class="stat-box secondary"><div class="stat-value">${correctCount}</div><div class="stat-label">Correct</div></div>
      <div class="stat-box tertiary"><div class="stat-value">${wrongCount}</div><div class="stat-label">Wrong</div></div>
      <div class="stat-box primary"><div class="stat-value">${jo.deckRemaining}</div><div class="stat-label">Left</div></div>
    </div>
    ${
      skippedCount > 0
        ? `<div class="muted-text" style="font-size:12px; text-align:center;">Skipped: ${skippedCount} · Card #${jo.cardNumberInGame} of ${jo.deckTotalCards}</div>`
        : ""
    }
    ${
      canHostSkipCard
        ? `<div class="row-gap" style="gap:8px;">
             <button type="button" class="btn btn-outline flex-1" id="room-jo-skip-card">${svg.shuffle} <span>Skip Word</span></button>
             <button type="button" class="btn btn-outline flex-1" id="room-jo-skip-guesser">${svg.forward} <span>Skip Guesser</span></button>
           </div>`
        : ""
    }
  `;

  let bodyHtml = "";
  let footerHtml = "";

  if (jo.phase === "PICK_NUMBER") {
    const canPick = jo.isGuesser || rs.isHost;
    bodyHtml = `
      ${hud}
      <div class="card secondary-tint">
        <span class="pill secondary" style="align-self:flex-start;">${jo.isGuesser ? "Your Turn to Guess!" : "Guesser This Turn"}</span>
        <div style="font-size:28px; font-weight:900; line-height:1.15;">${escapeHtml(jo.guesserName)}</div>
        <div style="font-size:17px; font-weight:750;">
          ${jo.isGuesser ? "Pick a mystery word slot (1–5)!" : `Waiting for ${escapeHtml(jo.guesserName)} to pick 1–5`}
        </div>
        <div class="muted-text">Nobody can see the words yet—slots reveal once a number is chosen.</div>
      </div>
      ${
        canPick
          ? `
        <div style="display:flex; flex-direction:column; gap:10px;">
          ${[1, 2, 3, 4, 5]
            .map(
              (num, idx) => `
            <button type="button" class="word-slot-btn" data-room-jo-slot="${idx}">
              <span class="order-badge secondary">${num}</span>
              <span style="flex:1; font-weight:700; font-size:17px;">Mystery Word #${num}</span>
              <span class="muted-text">Tap to pick</span>
            </button>
          `
            )
            .join("")}
        </div>
      `
          : `<div class="card low"><div class="muted-text">Your secret clue box will appear as soon as ${escapeHtml(jo.guesserName)} taps a number.</div></div>`
      }
    `;
  } else if (jo.phase === "WRITE_CLUES") {
    const req = jo.cluesPerWriter;
    const mysteryText = jo.mysteryWord ?? "";
    const submittedCount = jo.writerStatuses.filter((w) => w.cluesSubmitted).length;
    const activeDrafts = room.joClueDrafts.slice(0, req).map((c) => String(c ?? "").trim());
    const twoSame =
      req >= 2 &&
      isSingleWordClueValid(activeDrafts[0], mysteryText) &&
      isSingleWordClueValid(activeDrafts[1], mysteryText) &&
      areJustOneWordsSimilar(activeDrafts[0], activeDrafts[1]);
    const myCluesValid = activeDrafts.every((c) => isSingleWordClueValid(c, mysteryText)) && !twoSame;
    const feedbackHtml = computeRoomJoClueFeedbackHtml(room.joClueDrafts, req, mysteryText);

    bodyHtml = `
      ${hud}
      ${
        jo.isGuesser
          ? `
        <div class="card secondary-tint" style="text-align:center; align-items:center; padding:26px 18px;">
          <div class="hero-circle secondary">${svg.lock}</div>
          <span class="pill secondary">Your Turn to Guess</span>
          <div style="font-size:21px; font-weight:800;">You Are Guessing This Turn!</div>
          <div class="muted-text">A mystery word was assigned automatically—don't peek! ${submittedCount} of ${jo.writerStatuses.length} writers ready.</div>
        </div>
      `
          : !isHostPrivacyUnlocked
          ? `
        <div class="hold-card secondary" id="room-host-hold-unlock">
          <div style="font-size:21px; font-weight:800;">Host Privacy Shield: Hold to See Mystery Word</div>
          <div class="muted-text">Keeps the word hidden if ${escapeHtml(jo.guesserName)} can glance at your screen.</div>
          <div class="hold-progress-bar" id="room-host-hold-bar" style="width:0%;"></div>
        </div>
      `
          : `
        <div class="card secondary-tint" style="text-align:center; align-items:center; padding:20px;">
          <span class="pill secondary">Mystery Word · ${escapeHtml(jo.mysteryCategory ?? "")}</span>
          <div style="font-size:32px; font-weight:850; color:var(--secondary);">${escapeHtml(jo.mysteryWord ?? "")}</div>
        </div>
        ${
          jo.myCluesSubmitted
            ? `
          <div class="card primary-tint">
            <div style="font-weight:750;">Clue Locked In!</div>
            <div class="flow-row">
              ${jo.myClues.map((c) => `<span class="pill secondary" style="font-size:15px;">${escapeHtml(c)}</span>`).join("")}
            </div>
            <div class="muted-text">Waiting for remaining writers (${submittedCount}/${jo.writerStatuses.length})...</div>
          </div>
        `
            : `
          <div class="card">
            <div style="font-weight:750;">Write ${req === 2 ? "2 single-word clues (3-player rule)" : "1 single-word clue"}</div>
            <div class="muted-text" style="font-size:13px;">Rules: Only 1-word clues · No spaces, acronyms (NASA/USA), or unnatural hyphenated words.</div>
            ${Array.from(
              { length: req },
              (_, idx) => `
              <input class="field secondary" data-room-jo-clue="${idx}" type="text" placeholder="1 legal word ${req === 2 ? `#${idx + 1} ` : ""}(no acronyms/hyphens)" value="${escapeHtml(room.joClueDrafts[idx] ?? "")}" autocomplete="off" />
            `
            ).join("")}
            <div id="room-jo-clue-feedback">${feedbackHtml}</div>
            <button type="button" class="btn btn-secondary full" id="room-jo-submit-clues" ${myCluesValid ? "" : "disabled"}>
              ${svg.check} <span>Submit Clue${req === 2 ? "s" : ""}</span>
            </button>
          </div>
        `
        }
      `
      }
      <div class="card low">
        <div style="font-weight:750; font-size:14px;">Writer Progress (${submittedCount}/${jo.writerStatuses.length})</div>
        <div class="flow-row">
          ${jo.writerStatuses
            .map(
              (w) => `
            <span class="pill ${w.cluesSubmitted ? "secondary" : ""}">${escapeHtml(w.name)}: ${w.skipped ? "Skipped" : w.cluesSubmitted ? "Ready" : "Writing..."}</span>
          `
            )
            .join("")}
        </div>
      </div>
    `;
  } else if (jo.phase === "REVIEW_CLUES") {
    const survivingCount = jo.reviewClues.filter((c) => !c.isCanceled).length;
    const canReview = Boolean(jo.canReviewClues);
    const isTeamReview = canReview && Boolean(jo.hostIsGuesser);
    bodyHtml = `
      ${hud}
      ${
        jo.isGuesser
          ? `
        <div class="card secondary-tint" style="text-align:center; align-items:center; padding:28px 18px;">
          <div class="hero-circle secondary">${svg.lock}</div>
          <span class="pill secondary">${rs.isHost ? "TEAM IS REVIEWING" : "Clues Under Review"}</span>
          <div style="font-size:21px; font-weight:800;">${rs.isHost ? "Your Team Is Filtering Clues" : "Waiting for the Host…"}</div>
          <div class="muted-text">${
            rs.isHost
              ? "You're guessing this round! Your teammates can filter duplicates and submit the valid clues to you — discuss who's doing it. Your screen will update automatically."
              : `Get ready, ${escapeHtml(jo.guesserName)}—the Host is checking matches and will submit the valid clues to your screen shortly.`
          }</div>
        </div>
      `
          : !isHostPrivacyUnlocked
          ? `
        <div class="hold-card secondary" id="room-host-hold-unlock">
          ${canReview ? `<span class="pill primary-solid" style="margin-bottom:6px;">${isTeamReview ? "TEAM ACTION — PICK 1 REVIEWER" : "HOST ACTION REQUIRED"}</span>` : ""}
          <div style="font-size:21px; font-weight:800;">${
            isTeamReview
              ? "Team Action: Hold to Filter Clues"
              : canReview
              ? "Host Action: Hold to Check Clues"
              : "Hold to Review Clues &amp; Duplicates"
          }</div>
          <div class="muted-text">${
            isTeamReview
              ? `${escapeHtml(jo.guesserName)} (Host) is guessing — pick 1 teammate to cancel duplicates &amp; submit.`
              : canReview
              ? `Check matches &amp; cancel duplicates, then submit to ${escapeHtml(jo.guesserName)}.`
              : `Make sure ${escapeHtml(jo.guesserName)} cannot see your screen first.`
          }</div>
          <div class="hold-progress-bar" id="room-host-hold-bar" style="width:0%;"></div>
        </div>
      `
          : `
        <div class="card ${canReview ? "primary-tint" : "secondary-tint"}" style="${canReview ? "border:1.5px solid var(--primary);" : ""}">
          <div class="row-between">
            <span class="pill secondary">Mystery Word: ${escapeHtml(jo.mysteryWord ?? "")}</span>
            <span class="pill">${survivingCount} surviving</span>
          </div>
          ${
            canReview
              ? `
            <div style="display:flex; flex-direction:column; gap:4px; margin-top:6px;">
              <span class="pill primary-solid" style="align-self:flex-start;">${isTeamReview ? "TEAM ACTION — PICK 1 REVIEWER" : "HOST ACTION REQUIRED"}</span>
              <div style="font-size:13.5px; font-weight:600; line-height:1.45;">
                ${isTeamReview ? `${escapeHtml(jo.guesserName)} (Host) is guessing! Decide who on the team is filtering:<br>` : ""}1. Tap any matching or invalid clue below to cancel or restore it<br>
                2. Double-check duplicates, plurals &amp; spelling<br>
                3. Tap <strong>&ldquo;Confirm &amp; Submit Clues to ${escapeHtml(jo.guesserName)}&rdquo;</strong> below
              </div>
            </div>
          `
              : `<div class="muted-text">Waiting for the Host to check matches and submit surviving clues to ${escapeHtml(jo.guesserName)}.</div>`
          }
        </div>
        <div style="display:flex; flex-direction:column; gap:10px;">
          ${jo.reviewClues
            .map((c) => {
              const mysteryText = jo.mysteryWord ?? "";
              const badge =
                c.isCanceled && isHyphenatedJustOneClue(c.rawText)
                  ? "Hyphenated"
                  : c.isCanceled && doesJustOneClueContainMysteryWord(c.rawText, mysteryText)
                  ? "Contains Word"
                  : c.isCanceled && getJustOneClueValidationError(c.rawText, mysteryText)
                  ? "Invalid/Acronym"
                  : c.isCanceled
                  ? "Canceled"
                  : "Valid";
              if (canReview) {
                return `
              <button type="button" data-room-jo-toggle="${escapeHtml(c.id)}" class="empire-entry ${c.isCanceled ? "fake marked" : ""}">
                <span class="empire-entry-name" style="font-size:18px;">${escapeHtml(c.rawText)}</span>
                <span class="muted-text">${escapeHtml(c.writerName)}</span>
                ${c.isCanceled ? `<span class="canceled-stamp">CANCELED!</span>` : ""}
                <span class="pill ${c.isCanceled ? "tertiary-solid" : "secondary"}">${badge}</span>
              </button>
            `;
              }
              return `
              <div class="empire-entry ${c.isCanceled ? "fake marked" : ""}" style="cursor:default;">
                <span class="empire-entry-name" style="font-size:18px;">${escapeHtml(c.rawText)}</span>
                <span class="muted-text">${escapeHtml(c.writerName)}</span>
                ${c.isCanceled ? `<span class="canceled-stamp">CANCELED!</span>` : ""}
                <span class="pill ${c.isCanceled ? "tertiary-solid" : "secondary"}">${badge}</span>
              </div>
            `;
            })
            .join("")}
        </div>
      `
      }
    `;
    if (canReview && isHostPrivacyUnlocked) {
      footerHtml = `
        <button type="button" class="btn btn-secondary full" id="room-jo-confirm-clues">
          <span>Confirm &amp; Submit ${survivingCount} Clues to ${escapeHtml(jo.guesserName)}</span> ${svg.forward}
        </button>
      `;
    }
  } else if (jo.phase === "GUESS_WORD") {
    const canScore = Boolean(rs.isHost);
    const survivingItems =
      jo.survivingClueDetails && jo.survivingClueDetails.length
        ? jo.survivingClueDetails
        : jo.survivingClues.map((txt) => ({ rawText: txt, writerName: "" }));
    const reviewClues = jo.reviewClues ?? [];

    bodyHtml = `
      ${hud}
      ${
        !jo.isGuesser && jo.mysteryWord
          ? `
        <div class="card low" style="padding:12px 14px;">
          <div class="row-between">
            <span class="muted-text">Mystery Word (hidden from ${escapeHtml(jo.guesserName)})</span>
            <span class="pill secondary">${escapeHtml(jo.mysteryWord)}</span>
          </div>
        </div>
      `
          : ""
      }
      ${
        !jo.isGuesser && reviewClues.length
          ? `
        <div class="card">
          <div class="row-between">
            <div style="font-weight:750;">All Submitted Clues (${reviewClues.length})</div>
            <span class="pill secondary">${survivingItems.length} valid</span>
          </div>
          <div class="muted-text">
            ${
              survivingItems.length === 0
                ? `All clues canceled out! ${escapeHtml(jo.guesserName)} sees 0 clues and can guess blind or skip safely.`
                : `${escapeHtml(jo.guesserName)} only sees the ${survivingItems.length} valid clue(s); canceled words stay visible here for everyone else.`
            }
          </div>
          <div style="display:flex; flex-direction:column; gap:8px;">
            ${renderRoomClueBreakdownRows(reviewClues, jo.mysteryWord ?? "")}
          </div>
        </div>
      `
          : survivingItems.length
          ? `
        <div class="card secondary-tint">
          <div style="font-weight:750;">Surviving Clues for ${escapeHtml(jo.guesserName)} (${survivingItems.length})</div>
          <div class="flow-row">
            ${survivingItems
              .map(
                (c) => `
              <div class="clue-chip">
                <span class="clue-chip-word">${escapeHtml(c.rawText)}</span>
                ${c.writerName ? `<span class="clue-chip-author">${escapeHtml(c.writerName)}</span>` : ""}
              </div>
            `
              )
              .join("")}
          </div>
        </div>
      `
          : `
        <div class="card tertiary-tint">
          <div style="font-weight:750;">All Clues Canceled!</div>
          <div class="muted-text">${escapeHtml(jo.guesserName)} has 0 clues—take a wild guess or skip safely!</div>
        </div>
      `
      }
    `;
    if (canScore) {
      footerHtml = `
        <button type="button" class="btn btn-secondary full" data-room-jo-outcome="CORRECT">${svg.check} <span>Correct! (+1 Card)</span></button>
        <div class="sticky-footer-row">
          <button type="button" class="btn btn-outline flex-1" data-room-jo-outcome="SKIPPED">Skip (0)</button>
          <button type="button" class="btn btn-tertiary flex-1" data-room-jo-outcome="WRONG">Wrong (0)</button>
        </div>
      `;
    }
  } else if (jo.phase === "ROUND_OUTCOME") {
    const label =
      jo.lastOutcome === JustOneOutcome.CORRECT
        ? "Nice Guess! (+1)"
        : jo.lastOutcome === JustOneOutcome.SKIPPED
        ? "Card Skipped"
        : "Wrong Guess";
    const canAdvance = Boolean(rs.isHost);
    const outcomeClues = jo.reviewClues ?? [];
    bodyHtml = `
      ${hud}
      <div class="card ${jo.lastOutcome === JustOneOutcome.CORRECT ? "secondary-tint" : "tertiary-tint"}" style="text-align:center; align-items:center; padding:24px;">
        <span class="pill">${escapeHtml(jo.mysteryCategory ?? "")}</span>
        <div style="font-size:20px; font-weight:800;">${label}</div>
        <div class="muted-text">The mystery word was</div>
        <div style="font-size:32px; font-weight:850;">${escapeHtml(jo.mysteryWord ?? "")}</div>
      </div>
      ${
        outcomeClues.length
          ? `
        <div class="card">
          <div style="font-weight:750;">Full Clue List (${outcomeClues.length})</div>
          <div style="display:flex; flex-direction:column; gap:8px;">
            ${renderRoomClueBreakdownRows(outcomeClues, jo.mysteryWord ?? "")}
          </div>
        </div>
      `
          : ""
      }
    `;
    if (canAdvance) {
      footerHtml = `
        <button type="button" class="btn btn-secondary full" id="room-jo-next-card">
          <span>${jo.deckRemaining > 0 ? "Next Card" : "See Final Score"}</span> ${svg.forward}
        </button>
      `;
    }
  } else {
    // GAME_OVER
    const correctCount = jo.history.filter((h) => h.outcome === JustOneOutcome.CORRECT).length;
    const skippedCount = jo.history.filter((h) => h.outcome === JustOneOutcome.SKIPPED).length;
    const wrongCount = jo.history.filter((h) => h.outcome === JustOneOutcome.WRONG).length;
    bodyHtml = `
      <div class="card secondary-tint" style="text-align:center; align-items:center; padding:24px;">
        <div style="font-size:44px; font-weight:900; color:var(--secondary);">${jo.wonCount} / ${jo.deckTotalCards}</div>
        <div style="font-weight:750; font-size:18px;">${escapeHtml(jo.tierTitle || "")}</div>
        <div class="flow-row" style="justify-content:center;">
          <span class="pill secondary">Correct: ${correctCount}</span>
          <span class="pill">Skipped: ${skippedCount}</span>
          <span class="pill tertiary">Wrong: ${wrongCount}</span>
          <span class="pill primary">Left: ${jo.deckRemaining}</span>
        </div>
      </div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${jo.history
          .map(
            (rec) => `
          <div class="list-row">
            <span class="order-badge secondary">${rec.cardNumber}</span>
            <div style="flex:1;">
              <div style="font-weight:700;">${escapeHtml(rec.mysteryWord)}</div>
              <div class="muted-text">Guesser: ${escapeHtml(rec.guesserName)}</div>
            </div>
            <span class="pill ${rec.outcome === JustOneOutcome.CORRECT ? "secondary" : rec.outcome === JustOneOutcome.WRONG ? "tertiary-solid" : ""}">${rec.outcome}</span>
          </div>
        `
          )
          .join("")}
      </div>
    `;
    if (rs.isHost) {
      footerHtml = `
        <div class="sticky-footer-row">
          <button type="button" class="btn btn-outline" id="room-switch-game-btn">${svg.shuffle} <span>Switch Game</span></button>
          <button type="button" class="btn btn-secondary flex-1" id="room-play-again-btn">${svg.play} <span>Play Again</span></button>
        </div>
      `;
    }
  }

  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="room-leave-btn" aria-label="Leave room">${svg.back}</button>
        ${badgeJustOne(true)}
        <div class="top-header-text">
          <h1>Just One · Card #${jo.cardNumberInGame}</h1>
          <div class="subtitle">Guesser: ${escapeHtml(jo.guesserName)}</div>
        </div>
        <button type="button" class="icon-btn" data-open-guide="just_one" aria-label="Rules">${svg.help}</button>
      </div>
      ${renderHostTopBar(state, rs)}
      <div class="screen-scroll ${footerHtml ? "with-sticky-footer" : ""}">
        ${renderConnectionBanner(room)}
        ${renderIosAudioUnlockBanner(state)}
        ${bodyHtml}
      </div>
      ${footerHtml ? `<div class="sticky-footer">${footerHtml}</div>` : ""}
    </div>
  `;
}

function renderActYourAgeRoomPlaying(state) {
  const rs = state.room.roomState;
  const aya = rs.actYourAge;
  const room = state.room;
  const secretKey = `aya_age_${aya.turnNumber}_${aya.promptRevision ?? 0}`;
  const isActorAgeUnlocked = !rs.isHost || room.unlockedSecretKey === secretKey;

  const canHostSkipAya =
    rs.isHost && aya.phase !== "TURN_RESULTS" && aya.phase !== "GAME_OVER";
  const skipAyaBtnHtml = canHostSkipAya
    ? `<div class="row-gap" style="gap:8px;">
         <button type="button" class="btn btn-outline flex-1" id="room-aya-skip-questions">${svg.shuffle} <span>${aya.phase === "PICK_QUESTIONS" ? "Redraw Qs" : "Redraw All"}</span></button>
         <button type="button" class="btn btn-outline flex-1" id="room-aya-skip-actor">${svg.forward} <span>Skip Actor</span></button>
       </div>`
    : "";

  const actorBannerHtml = aya.phase !== "GAME_OVER"
    ? `<div class="card secondary-tint" style="padding:12px 16px;">
         <div class="row-between">
           <span class="pill secondary">Actor This Turn</span>
           <span class="pill">Rotation ${aya.currentRotation}/${aya.rotationsTotal} · Turn ${aya.turnNumber}/${aya.totalTurns}</span>
         </div>
         <div style="font-size:28px; font-weight:900; line-height:1.15; margin-top:4px;">${escapeHtml(aya.actorName)}</div>
       </div>`
    : "";

  let bodyHtml = "";
  let footerHtml = "";

  if (aya.phase === "PICK_QUESTIONS") {
    const readyCount = aya.questionProgress.filter((q) => q.submitted).length;
    if (aya.isActor) {
      bodyHtml = `
        ${
          !isActorAgeUnlocked
            ? `
          <div class="hold-card secondary" id="room-host-hold-unlock">
            <div style="font-size:21px; font-weight:800;">You Are the Actor! Hold to See Secret Age</div>
            <div class="muted-text">Make sure neighbors cannot glance at your screen while holding.</div>
            <div class="hold-progress-bar" id="room-host-hold-bar" style="width:0%;"></div>
          </div>
        `
            : `
          <div class="card secondary-tint" style="text-align:center; align-items:center; padding:24px 18px;">
            <span class="pill secondary">Your Secret Age</span>
            ${ageBracketBadgeHtml(aya.secretAge)}
            <div class="age-hero-num" style="color:var(--secondary);">${aya.secretAge}</div>
            <div style="font-size:18px; font-weight:800;">${escapeHtml(aya.ageBracketTitle ?? "")}</div>
            <div class="muted-text">${escapeHtml(aya.ageBracketTip ?? "")}</div>
          </div>
        `
        }
        <div class="card low">
          <div class="row-between">
            <div style="font-weight:750;">Guessers Picking Questions</div>
            <span class="pill secondary">${readyCount}/${aya.questionProgress.length} ready</span>
          </div>
          <div class="flow-row">
            ${aya.questionProgress
              .map(
                (g) => `<span class="pill ${g.submitted ? "secondary" : ""}">${escapeHtml(g.playerName)}: ${g.skipped ? "Skipped" : g.submitted ? "Locked" : "Picking..."}</span>`
              )
              .join("")}
          </div>
        </div>
      `;
    } else {
      const selectedId = room.ayaSelectedCardId || aya.myPickedCardId;
      bodyHtml = `
        <div class="card secondary-tint" style="padding:14px;">
          <div class="row-between">
            <span class="pill secondary">Ask ${escapeHtml(aya.actorName)}</span>
            <span class="pill">Deck: ${aya.drawPileRemaining} left</span>
          </div>
          <div style="font-weight:750; font-size:16px;">Pick 1 Question From Your 5-Card Hand</div>
          <div class="muted-text">
            ${
              aya.myPickedCardId
                ? `Question locked! You can still switch before the last guesser finishes (${readyCount}/${aya.questionProgress.length} ready).`
                : `Pick 1 secret question—once everyone picks, you'll read yours aloud around the circle.`
            }
          </div>
        </div>
        <div style="display:flex; flex-direction:column; gap:10px;">
          ${aya.myHand
            .map((card) => {
              const isSelected = selectedId === card.id;
              const isNew = card.id === aya.myNewCardId;
              return `
                <button type="button" class="list-row card clickable ${isSelected ? "secondary-tint" : ""}" style="align-items:flex-start; gap:8px; padding:14px;" data-room-aya-card="${escapeHtml(card.id)}">
                  <div class="row-between" style="width:100%;">
                    <span class="pill">${escapeHtml(card.category || "Mixed")}</span>
                    <div class="row-gap" style="gap:6px;">
                      ${isNew ? `<span class="pill buttercream">New Draw</span>` : ""}
                      ${aya.myPickedCardId === card.id ? `<span class="pill secondary">${svg.check} Locked</span>` : isSelected ? `<span class="pill primary">Selected</span>` : ""}
                    </div>
                  </div>
                  <div style="font-weight:700; font-size:15px; line-height:1.35; text-align:left;">${escapeHtml(card.question)}</div>
                </button>
              `;
            })
            .join("")}
        </div>
      `;
      footerHtml = `
        <button type="button" class="btn btn-secondary full" id="room-aya-lock-question" ${selectedId ? "" : "disabled"}>
          ${svg.check} <span>${aya.myPickedCardId && selectedId === aya.myPickedCardId ? "Question Locked — Waiting for Others" : "Lock In Secret Question"}</span>
        </button>
      `;
    }
  } else if (aya.phase === "QUESTION_READOUT") {
    bodyHtml = `
      <div class="card secondary-tint">
        <span class="pill secondary">Circle Q&amp;A · All Questions Ready!</span>
        <div style="font-size:18px; font-weight:800;">
          ${
            aya.isActor
              ? `Stay in character (Age ${aya.secretAge}) &amp; answer aloud!`
              : `Start with the player to ${escapeHtml(aya.actorName)}'s left and go around the circle`
          }
        </div>
        <div class="muted-text">Listen carefully to every answer before guessing! Tap a question to mark it Answered.</div>
      </div>
      <div style="display:flex; flex-direction:column; gap:10px;">
        ${aya.askedQuestionsThisTurn
          .map((q, idx) => {
            const circlePos = idx + 1;
            const canToggle = rs.isHost || q.isMine || aya.isActor;
            const tag = canToggle ? "button" : "div";
            return `
              <${tag} ${canToggle ? `type="button" data-room-aya-read="${escapeHtml(q.guesserId)}"` : ""} class="list-row card ${canToggle ? "clickable" : ""} ${q.isMine ? "primary-tint" : q.isRead ? "secondary-tint" : ""}" style="align-items:flex-start; gap:8px; padding:14px;">
                <div class="row-between" style="width:100%;">
                  <div class="row-gap" style="gap:8px;">
                    <span class="order-badge secondary">${circlePos}</span>
                    <span style="font-weight:750;">${escapeHtml(q.guesserName)} asks:</span>
                    ${q.isMine ? `<span class="pill primary">Your Question</span>` : ""}
                  </div>
                  <div class="row-gap" style="gap:6px;">
                    <span class="pill ${q.isRead ? "secondary" : ""}">${q.isRead ? "Answered" : canToggle ? "Tap" : "Up next"}</span>
                  </div>
                </div>
                <div style="font-size:16px; font-weight:650; line-height:1.35; text-align:left;">"${escapeHtml(q.question)}"</div>
              </${tag}>
              ${
                rs.isHost
                  ? `<div style="display:flex; justify-content:flex-end; margin-top:-4px;"><button type="button" class="btn btn-outline btn-sm" data-room-aya-swap-q="${escapeHtml(q.guesserId)}">Swap Question</button></div>`
                  : ""
              }
            `;
          })
          .join("")}
      </div>
    `;
    if (rs.isHost) {
      footerHtml = `
        <button type="button" class="btn btn-secondary full" id="room-aya-start-guesses">
          <span>Everyone Answered — Start Secret Guesses</span> ${svg.forward}
        </button>
      `;
    }
  } else if (aya.phase === "SUBMIT_GUESSES") {
    const lockedCount = aya.guessProgress.filter((g) => g.submitted).length;
    if (aya.isActor) {
      bodyHtml = `
        <div class="card secondary-tint" style="text-align:center; align-items:center; padding:22px;">
          <span class="pill secondary">Secret Age: ${aya.secretAge}</span>
          <div style="font-size:21px; font-weight:800;">Guessers Are Locking In Ages!</div>
          <div class="muted-text">${lockedCount} of ${aya.guessProgress.length} guesses submitted.</div>
        </div>
        <div class="card low">
          ${
            rs.isHost
              ? `<div style="display:flex; flex-direction:column; gap:8px;">
                  <div class="muted-text" style="font-size:12px;">Host: enter or override any player's guess if theirs didn't go through.</div>
                  ${aya.guessProgress
                    .map(
                      (g) => `
                    <div class="list-row">
                      <div style="flex:1; min-width:0;">
                        <div style="font-weight:700;">${escapeHtml(g.playerName)}</div>
                        <div class="muted-text">${g.skipped ? "Skipped" : g.submitted ? "Locked" : "Thinking..."}</div>
                      </div>
                      <button type="button" class="btn btn-outline btn-sm" data-room-aya-override="${escapeHtml(g.playerId)}" data-room-aya-override-name="${escapeHtml(g.playerName)}" data-room-aya-existing="">${svg.edit} <span>${g.submitted ? "Edit" : "Set"}</span></button>
                    </div>
                  `
                    )
                    .join("")}
                </div>`
              : `<div style="display:flex; flex-wrap:wrap; gap:8px;">
                  ${aya.guessProgress
                    .map(
                      (g) => `<span class="pill ${g.submitted ? "secondary" : ""}">${escapeHtml(g.playerName)}: ${g.skipped ? "Skipped" : g.submitted ? "Locked" : "Thinking..."}</span>`
                    )
                    .join("")}
                </div>`
          }
        </div>
      `;
    } else {
      const parsed = parseInt(room.ayaGuessDraft, 10);
      const isValid = Number.isInteger(parsed) && parsed >= MIN_ACT_YOUR_AGE && parsed <= MAX_ACT_YOUR_AGE;
      bodyHtml = `
        <div class="card secondary-tint" style="width:100%; text-align:center; align-items:center; padding:16px;">
          <span class="pill secondary">Secret Guess (1–100) · ${lockedCount}/${aya.guessProgress.length} locked</span>
          <div class="age-hero-num" style="color:var(--secondary);">${escapeHtml(room.ayaGuessDraft || "—")}</div>
          <div class="muted-text">How old is ${escapeHtml(aya.actorName)} acting?</div>
          ${aya.mySubmittedGuess !== null ? `<span class="pill primary">Locked guess: ${aya.mySubmittedGuess} (tap below to update)</span>` : ""}
        </div>

        <div class="card low" style="padding:12px 14px; gap:8px;">
          <button type="button" class="row-between" id="room-aya-toggle-recap" style="background:none; border:none; padding:0; width:100%; cursor:pointer; color:var(--ink);">
            <span style="font-weight:750; font-size:14px;">Questions Asked This Turn (${aya.askedQuestionsThisTurn.length})</span>
            <span style="display:inline-flex;">${room.ayaRecapExpanded ? svg.expandLess : svg.expandMore}</span>
          </button>
          ${
            room.ayaRecapExpanded
              ? `<div style="display:flex; flex-direction:column; gap:6px; padding-top:4px;">
                  ${aya.askedQuestionsThisTurn
                    .map(
                      (q) =>
                        `<div class="muted-text" style="font-size:13px;"><strong>${escapeHtml(q.guesserName)}:</strong> ${escapeHtml(q.question)}</div>`
                    )
                    .join("")}
                </div>`
              : ""
          }
        </div>

        <div class="nudge-row">
          ${[-5, -1, 1, 5]
            .map(
              (d) =>
                `<button type="button" class="chip" style="justify-content:center; font-weight:750;" data-room-aya-nudge="${d}">${d > 0 ? `+${d}` : d}</button>`
            )
            .join("")}
        </div>
        <div class="keypad-grid">
          ${["1", "2", "3", "4", "5", "6", "7", "8", "9"]
            .map((d) => `<button type="button" class="keypad-btn" data-room-aya-key="${d}">${d}</button>`)
            .join("")}
          <button type="button" class="keypad-btn muted" data-room-aya-key="CLEAR">Clear</button>
          <button type="button" class="keypad-btn" data-room-aya-key="0">0</button>
          <button type="button" class="keypad-btn muted" data-room-aya-key="BACK" aria-label="Backspace">${svg.backspace}</button>
        </div>

        ${
          rs.isHost
            ? `
          <div class="card low" style="gap:8px; margin-top:4px;">
            <div style="font-weight:750; font-size:14px;">Host: Guess Status</div>
            <div class="muted-text" style="font-size:12px;">Enter or override a player's guess if theirs didn't go through.</div>
            ${aya.guessProgress
              .map(
                (g) => `
              <div class="list-row">
                <div style="flex:1; min-width:0;">
                  <div style="font-weight:700;">${escapeHtml(g.playerName)}</div>
                  <div class="muted-text">${g.skipped ? "Skipped" : g.submitted ? "Locked" : "Thinking..."}</div>
                </div>
                <button type="button" class="btn btn-outline btn-sm" data-room-aya-override="${escapeHtml(g.playerId)}" data-room-aya-override-name="${escapeHtml(g.playerName)}" data-room-aya-existing="">${svg.edit} <span>${g.submitted ? "Edit" : "Set"}</span></button>
              </div>
            `
              )
              .join("")}
          </div>
        `
            : ""
        }
      `;
      footerHtml = `
        <button type="button" class="btn btn-secondary full" id="room-aya-lock-guess" ${isValid ? "" : "disabled"}>
          ${svg.check} <span>Lock In Guess (${isValid ? parsed : "—"})</span>
        </button>
      `;
    }
  } else if (aya.phase === "TURN_RESULTS" && aya.lastTurnResult) {
    const res = aya.lastTurnResult;
    const isTie = (res.closestPlayerIds?.length ?? 0) > 1;
    const isLastTurn = aya.turnNumber >= aya.totalTurns;
    const exactCount = Number.isInteger(res.exactMatchCount)
      ? res.exactMatchCount
      : res.exactMatchAwardedToActor
      ? 1
      : 0;
    const missingGuessers = (aya.guessProgress ?? []).filter(
      (gp) => !res.guessOutcomes.some((o) => o.playerId === gp.playerId)
    );
    bodyHtml = `
      <div class="card secondary-tint" style="text-align:center; align-items:center; padding:22px;">
        <span class="pill secondary">${escapeHtml(res.actorName)}'s Secret Age</span>
        ${ageBracketBadgeHtml(res.secretAge)}
        <div class="age-hero-num" style="color:var(--secondary);">${res.secretAge}</div>
        <div style="font-weight:750;">${escapeHtml(aya.ageBracketTitle ?? "")}</div>
      </div>
      ${
        exactCount > 0
          ? `
        <div class="card primary-tint">
          <div style="font-weight:800; font-size:16px;">Spot-On Acting! Exact Match Bonus</div>
          <div class="muted-text">${escapeHtml(res.actorName)} earns <strong>+${exactCount} bonus ${exactCount === 1 ? "point" : "points"}</strong> (${exactCount} exact ${exactCount === 1 ? "guess" : "guesses"})!</div>
        </div>
      `
          : res.actorMissedPenalty
          ? `
        <div class="card" style="background:var(--error-container, #fce8e6); border-color:var(--error, #b3261e);">
          <div style="font-weight:800; font-size:16px; color:var(--on-error-container, #410e0b);">Nobody Within 10 Years (−1 pt)</div>
          <div class="muted-text" style="color:var(--on-error-container, #410e0b);">The closest guess was off by ${res.minDistance} years. ${escapeHtml(res.actorName)} loses <strong>1 point</strong>!</div>
        </div>
      `
          : ""
      }
      <div class="row-between">
        <div style="font-weight:750; font-size:16px;">Guesses &amp; Distances</div>
        ${isTie ? `<span class="pill primary">${res.minDistance === 0 ? "Tie! Exact +2 pts" : "Tie! Both +1 pt"}</span>` : ""}
      </div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${res.guessOutcomes
          .map(
            (g) => `
          <div class="list-row ${g.isClosestWinner ? "secondary-tint" : ""}">
            <div style="flex:1; min-width:0;">
              <div style="font-weight:700;">${escapeHtml(g.playerName)}</div>
              <div class="muted-text">Guessed <strong>${g.guessedAge}</strong> · off by ${g.distance}</div>
            </div>
            ${
              g.isExactHit
                ? `<span class="pill secondary">Exact +2 pts</span>`
                : g.isClosestWinner
                ? `<span class="pill secondary">${isTie ? "Tied +1 pt" : "Closest +1 pt"}</span>`
                : `<span class="pill">0 pt</span>`
            }
            ${
              rs.isHost
                ? `<button type="button" class="btn btn-outline btn-sm" data-room-aya-override="${escapeHtml(g.playerId)}" data-room-aya-override-name="${escapeHtml(g.playerName)}" data-room-aya-existing="${g.guessedAge}" aria-label="Edit ${escapeHtml(g.playerName)}'s guess">${svg.edit} <span>Edit</span></button>`
                : ""
            }
          </div>
        `
          )
          .join("")}
        ${
          rs.isHost
            ? missingGuessers
                .map(
                  (gp) => `
              <div class="list-row" style="border-style:dashed;">
                <div style="flex:1; min-width:0;">
                  <div style="font-weight:700;">${escapeHtml(gp.playerName)}</div>
                  <div class="muted-text">${gp.skipped ? "Skipped" : "No guess recorded"}</div>
                </div>
                <button type="button" class="btn btn-outline btn-sm" data-room-aya-override="${escapeHtml(gp.playerId)}" data-room-aya-override-name="${escapeHtml(gp.playerName)}" data-room-aya-existing="" aria-label="Enter guess for ${escapeHtml(gp.playerName)}">${svg.edit} <span>Enter Guess</span></button>
              </div>
            `
                )
                .join("")
            : ""
        }
      </div>
      <div style="font-weight:750; font-size:16px; margin-top:4px;">Live Scoreboard</div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${aya.leaderboard
          .map(
            (p, idx) => `
          <div class="list-row">
            <span class="order-badge secondary">${idx + 1}</span>
            <span style="flex:1; font-weight:700;">${escapeHtml(p.name)}</span>
            <span class="pill ${p.score > 0 ? "secondary" : ""}">${p.score} ${Math.abs(p.score) === 1 ? "pt" : "pts"}</span>
          </div>
        `
          )
          .join("")}
      </div>
    `;
    if (rs.isHost) {
      footerHtml = `
        <button type="button" class="btn btn-secondary full" id="room-aya-next-turn">
          <span>${isLastTurn ? "See Final Standings" : "Next Turn"}</span> ${svg.forward}
        </button>
      `;
    }
  } else {
    // GAME_OVER
    const standings = aya.leaderboard ?? [];
    const topScore = standings[0]?.score ?? 0;
    const winners = standings.filter((p) => p.score === topScore);
    const headline =
      winners.length > 1
        ? `Tie Win: ${winners.map((w) => w.name).join(" & ")}!`
        : `${winners[0]?.name ?? "Winner"} Wins!`;

    bodyHtml = `
      <div class="card secondary-tint" style="text-align:center; align-items:center; padding:24px;">
        <div style="color:var(--secondary);">${svg.trophy}</div>
        <span class="pill secondary">${topScore} ${topScore === 1 ? "point" : "points"}</span>
        <div style="font-size:26px; font-weight:900;">${escapeHtml(headline)}</div>
      </div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${standings
          .map(
            (p, idx) => `
          <div class="list-row ${p.score === topScore ? "secondary-tint" : ""}">
            <span class="order-badge secondary">${idx + 1}</span>
            <div style="flex:1;">
              <div style="font-weight:700;">${escapeHtml(p.name)}</div>
              <div class="muted-text">${p.closestWins} closest · ${p.exactHitsAsGuesser} exact · ${p.exactBonusesAsActor} actor bonus</div>
            </div>
            <span class="pill ${p.score === topScore ? "secondary" : ""}">${p.score} ${p.score === 1 ? "pt" : "pts"}</span>
          </div>
        `
          )
          .join("")}
      </div>
    `;
    if (rs.isHost) {
      footerHtml = `
        <div class="sticky-footer-row">
          <button type="button" class="btn btn-outline" id="room-switch-game-btn">${svg.shuffle} <span>Switch Game</span></button>
          <button type="button" class="btn btn-secondary flex-1" id="room-play-again-btn">${svg.play} <span>Play Again</span></button>
        </div>
      `;
    }
  }

  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="room-leave-btn" aria-label="Leave room">${svg.back}</button>
        ${badgeActYourAge(true)}
        <div class="top-header-text">
          <h1>Actor: ${escapeHtml(aya.actorName)}</h1>
          <div class="subtitle">Rotation ${aya.currentRotation}/${aya.rotationsTotal} · Turn ${aya.turnNumber}/${aya.totalTurns}</div>
        </div>
        <button type="button" class="icon-btn" data-open-guide="act_your_age" aria-label="Rules">${svg.help}</button>
      </div>
      ${renderHostTopBar(state, rs)}
      <div class="screen-scroll ${footerHtml ? "with-sticky-footer" : ""}">
        ${renderConnectionBanner(room)}
        ${renderIosAudioUnlockBanner(state)}
        ${skipAyaBtnHtml}
        ${actorBannerHtml}
        ${bodyHtml}
      </div>
      ${footerHtml ? `<div class="sticky-footer">${footerHtml}</div>` : ""}
    </div>
  `;
}

function renderHerdMentalityRoomPlaying(state) {
  const rs = state.room.roomState;
  const hm = rs.herdMentality;
  const room = state.room;
  const players = hm.players ?? [];
  const me = players.find((p) => p.id === rs.myPlayerId) || null;
  const sortedLeaders = [...players].sort(
    (a, b) => b.cows - a.cows || (a.circleIndex ?? 0) - (b.circleIndex ?? 0)
  );
  const topLeader = sortedLeaders[0];
  const mooEnabled = state.persisted.roomConfig?.mooEnabled !== false;

  const statusHud = `
    ${renderCowStackHud({
      myCows: me?.cows ?? 0,
      winTargetCows: hm.winTargetCows,
      hasPinkCow: hm.isMePinkCowHolder,
      playerLabel: "Your Cow Stack",
      leaderName: topLeader?.name ?? "",
      leaderCows: topLeader?.cows ?? 0,
      buttonId: "room-hm-open-standings"
    })}
    ${renderPinkCowStatusBanner({
      isMePinkCowHolder: hm.isMePinkCowHolder,
      pinkCowHolderName: hm.pinkCowHolderName ?? "",
      isMooing: room.isMooing,
      mooEnabled,
      isPassAndPlay: false,
      tapId: "room-hm-tap-cow",
      muteId: "room-hm-toggle-moo"
    })}
  `;

  let bodyHtml = "";
  let footerHtml = "";

  if (hm.phase === "WRITE_ANSWERS") {
    const statuses = hm.submissionStatuses ?? [];
    const submittedCount = statuses.filter((s) => s.submitted).length;
    const cleanLen = (room.hmAnswerDraft || "").trim().length;

    bodyHtml = `
      ${statusHud}
      <div class="card primary-tint">
        <span class="pill">${escapeHtml(hm.questionCategory || "Herd Mentality")}</span>
        <div style="font-size:21px; font-weight:850; line-height:1.3;">${escapeHtml(hm.question)}</div>
      </div>
      ${
        hm.hasSubmitted
          ? `
        <div class="card secondary-tint">
          <div style="font-weight:800;">Answer Locked In!</div>
          <div class="pill secondary" style="font-size:15px;">"${escapeHtml(hm.mySubmittedAnswer ?? "")}"</div>
          <div class="muted-text">Waiting for remaining players (${submittedCount}/${statuses.length})...</div>
        </div>
      `
          : `
        <div class="card">
          <label class="field-label" for="room-hm-answer-input">Your Secret Answer (${cleanLen}/${HERD_MAX_ANSWER_LEN})</label>
          <input
            id="room-hm-answer-input"
            class="field"
            type="text"
            maxlength="${HERD_MAX_ANSWER_LEN}"
            placeholder="Write what most people will say..."
            value="${escapeHtml(room.hmAnswerDraft)}"
            autocomplete="off"
          />
          <div class="muted-text">Matches like "Fries" and "French fries" auto-group!</div>
          <button type="button" class="btn btn-pink-cow full" id="room-hm-submit-answer" ${cleanLen > 0 ? "" : "disabled"}>
            ${svg.check} <span>Lock In Answer</span>
          </button>
        </div>
      `
      }
      <div class="card low">
        <div style="font-weight:750; font-size:14px;">Herd Progress (${submittedCount}/${statuses.length})</div>
        <div class="flow-row">
          ${statuses
            .map(
              (s) =>
                `<span class="pill ${s.submitted ? "secondary" : ""}">${escapeHtml(s.name)}: ${s.skipped ? "Skipped" : s.submitted ? "Locked" : "Thinking..."}</span>`
            )
            .join("")}
        </div>
      </div>
    `;
  } else if (hm.phase === "REVIEW_ANSWERS") {
    const liveEval = hm.liveEvaluation;
    bodyHtml = `
      ${statusHud}
      <div class="card ${rs.isHost ? "primary-tint" : "low"}" style="padding:12px 14px; ${rs.isHost ? "border:1.5px solid var(--primary);" : ""}">
        <div style="font-weight:750; font-size:15px;">"${escapeHtml(hm.question)}"</div>
        ${
          rs.isHost
            ? `
          <div style="display:flex; flex-direction:column; gap:4px; margin-top:6px;">
            <span class="pill primary-solid" style="align-self:flex-start;">${room.hmSelectedMergeGroupId ? "TAP 2ND CARD TO MERGE" : "HOST ACTION REQUIRED"}</span>
            <div style="font-size:13.5px; font-weight:600; line-height:1.45;">
              ${
                room.hmSelectedMergeGroupId
                  ? "Now tap a second group card to merge matching answers together."
                  : `1. Tap <strong>Merge</strong> on 2 cards to combine matching answers<br>2. Tap a name chip to split it out<br>3. Tap <strong>&ldquo;Confirm &amp; Award Cows&rdquo;</strong> below to submit results`
              }
            </div>
          </div>
        `
            : `<div class="muted-text" style="margin-top:4px;">Waiting for the Host to merge/split matches and confirm this round's cows.</div>`
        }
      </div>
      ${renderHerdEvaluationBannerHtml(liveEval, players)}
      <div style="display:flex; flex-direction:column; gap:10px;">
        ${renderHerdGroupCardsHtml({
          groups: hm.answerGroups,
          evaluation: liveEval,
          selectedMergeGroupId: room.hmSelectedMergeGroupId,
          canEdit: rs.isHost,
          mergeAttr: "data-room-hm-merge-grp",
          splitAttr: "data-room-hm-split"
        })}
      </div>
    `;
    if (rs.isHost) {
      footerHtml = `
        <button type="button" class="btn btn-pink-cow full" id="room-hm-confirm-round">
          ${svg.check} <span>Confirm &amp; Award Cows</span>
        </button>
      `;
    }
  } else if (hm.phase === "ROUND_RESULTS" && hm.lastRoundResult) {
    const res = hm.lastRoundResult;
    bodyHtml = `
      ${statusHud}
      ${
        res.tiebreakerTriggered
          ? `<div class="card tertiary-tint" style="padding:12px 14px;">
              <div style="font-weight:800;">Tiebreaker Sudden Death!</div>
              <div class="muted-text">Multiple Pink-Cow-free players tied at the top — winning target raised to <strong>${res.winTargetAfter} Cows</strong>!</div>
            </div>`
          : ""
      }
      ${renderHerdEvaluationBannerHtml(res, players)}
      <div style="display:flex; flex-direction:column; gap:10px;">
        ${renderHerdGroupCardsHtml({
          groups: hm.answerGroups,
          evaluation: res,
          canEdit: false
        })}
      </div>
    `;
    if (rs.isHost) {
      footerHtml = `
        <button type="button" class="btn btn-pink-cow full" id="room-hm-next-round">
          <span>Next Question</span> ${svg.forward}
        </button>
      `;
    }
  } else {
    // GAME_OVER
    const winner = players.find((p) => p.id === hm.winnerPlayerId) ?? topLeader;
    bodyHtml = `
      <div class="card secondary-tint" style="text-align:center; align-items:center; padding:24px;">
        <div style="color:var(--secondary);">${svg.trophy}</div>
        <span class="pill secondary">${winner?.cows ?? 0} Cows · Pink-Cow-Free!</span>
        <div style="font-size:26px; font-weight:900;">${escapeHtml(hm.winnerName || winner?.name || "Winner")} Wins!</div>
      </div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${sortedLeaders
          .map(
            (p, idx) => `
            <div class="list-row ${p.id === hm.winnerPlayerId ? "secondary-tint" : p.hasPinkCow ? "tertiary-tint" : ""}">
              <span class="order-badge">${idx + 1}</span>
              <div style="flex:1;">
                <div class="row-gap" style="gap:6px;">
                  <span style="font-weight:750;">${escapeHtml(p.name)}</span>
                  ${p.hasPinkCow ? `<span class="pill pink-cow">Pink Cow</span>` : ""}
                </div>
                <div class="muted-text">${p.roundsWon} rounds matched · ${p.pinkCowPickups} Pink Cow pickups</div>
              </div>
              <span class="pill ${p.id === hm.winnerPlayerId ? "secondary" : ""}">${p.cows} Cows</span>
            </div>
          `
          )
          .join("")}
      </div>
    `;
    if (rs.isHost) {
      footerHtml = `
        <div class="sticky-footer-row">
          <button type="button" class="btn btn-outline" id="room-switch-game-btn">${svg.shuffle} <span>Switch Game</span></button>
          <button type="button" class="btn btn-pink-cow flex-1" id="room-play-again-btn">${svg.play} <span>Play Again</span></button>
        </div>
      `;
    }
  }

  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="room-leave-btn" aria-label="Leave room">${svg.back}</button>
        ${badgeHerdMentality(true)}
        <div class="top-header-text">
          <h1>Herd Mentality · Round ${hm.roundNumber}</h1>
          <div class="subtitle">Goal: ${hm.winTargetCows} Cows · ${players.length} players</div>
        </div>
        <button type="button" class="icon-btn" data-open-guide="herd_mentality" aria-label="Rules">${svg.help}</button>
      </div>
      ${renderHostTopBar(state, rs)}
      <div class="screen-scroll ${footerHtml ? "with-sticky-footer" : ""}">
        ${renderConnectionBanner(room)}
        ${renderIosAudioUnlockBanner(state)}
        ${
          rs.isHost && (hm.phase === "WRITE_ANSWERS" || hm.phase === "REVIEW_ANSWERS")
            ? `<button type="button" class="btn btn-outline full" id="room-hm-skip-question">${svg.shuffle} <span>Skip to Next Question</span></button>`
            : ""
        }
        ${bodyHtml}
      </div>
      ${footerHtml ? `<div class="sticky-footer">${footerHtml}</div>` : ""}
    </div>
  `;
}

function renderBlankSlateRoomPlaying(state) {
  const rs = state.room.roomState;
  const bs = rs.blankSlate;
  const room = state.room;
  const players = bs.players ?? [];
  const sortedLeaders = [...players].sort(
    (a, b) =>
      b.score - a.score ||
      (b.exactPairsCount ?? 0) - (a.exactPairsCount ?? 0) ||
      (a.circleIndex ?? 0) - (b.circleIndex ?? 0)
  );

  const statusHud = renderBlankSlateScoreboardHud({
    players: sortedLeaders,
    winTargetPoints: bs.winTargetPoints,
    myPlayerId: rs.myPlayerId,
    buttonId: "room-bs-open-standings"
  });

  let bodyHtml = "";
  let footerHtml = "";

  if (bs.phase === "WRITE_ANSWERS") {
    const statuses = bs.submissionStatuses ?? [];
    const submittedCount = statuses.filter((s) => s.submitted).length;
    const draft = room.bsAnswerDraft || "";
    const validationError = getBlankSlateAnswerValidationError(draft, bs.cue);

    bodyHtml = `
      ${statusHud}
      ${renderBlankSlateCueBannerHtml({
        cue: bs.cue,
        roundNumber: bs.roundNumber,
        winTargetPoints: bs.winTargetPoints
      })}
      ${
        bs.hasSubmitted
          ? `
        <div class="card secondary-tint">
          <div style="font-weight:800;">Slate Locked In!</div>
          <div class="pill secondary" style="font-size:15px;">"${escapeHtml(bs.mySubmittedAnswer ?? "")}"</div>
          <div class="muted-text">Waiting for remaining players (${submittedCount}/${statuses.length})...</div>
        </div>
      `
          : `
        <div class="card">
          <label class="field-label" for="room-bs-answer-input">Your 1-Word Slate (max ${BLANK_SLATE_MAX_ANSWER_LEN})</label>
          <input
            id="room-bs-answer-input"
            class="field"
            type="text"
            maxlength="${BLANK_SLATE_MAX_ANSWER_LEN}"
            placeholder="Write 1 word (no spaces)..."
            value="${escapeHtml(draft)}"
            autocomplete="off"
          />
          <div id="room-bs-answer-feedback">
            ${
              draft.trim().length > 0 && validationError
                ? `<div class="error-text">${escapeHtml(validationError)}</div>`
                : `<div class="muted-text">Don't repeat a word already on the cue card. Aim for an exact pair (+3 pts)!</div>`
            }
          </div>
          <button type="button" class="btn btn-secondary full" id="room-bs-submit-answer" ${validationError ? "disabled" : ""}>
            ${svg.check} <span>Lock In Word</span>
          </button>
        </div>
      `
      }
      <div class="card low">
        <div style="font-weight:750; font-size:14px;">Slate Progress (${submittedCount}/${statuses.length})</div>
        <div class="flow-row">
          ${statuses
            .map(
              (s) =>
                `<span class="pill ${s.submitted ? "secondary" : ""}">${escapeHtml(s.name)}: ${s.skipped ? "Skipped" : s.submitted ? "Locked" : "Thinking..."}</span>`
            )
            .join("")}
        </div>
      </div>
    `;
  } else if (bs.phase === "REVIEW_ANSWERS") {
    const liveEval = bs.liveEvaluation;
    bodyHtml = `
      ${statusHud}
      ${renderBlankSlateCueBannerHtml({
        cue: bs.cue,
        roundNumber: bs.roundNumber,
        winTargetPoints: bs.winTargetPoints
      })}
      <div class="card ${rs.isHost ? "primary-tint" : "low"}" style="padding:12px 14px; ${rs.isHost ? "border:1.5px solid var(--primary);" : ""}">
        ${
          rs.isHost
            ? `
          <div style="display:flex; flex-direction:column; gap:4px;">
            <span class="pill primary-solid" style="align-self:flex-start;">${room.bsSelectedMergeGroupId ? "TAP 2ND WORD TO MERGE" : "HOST ACTION REQUIRED"}</span>
            <div style="font-size:13.5px; font-weight:600; line-height:1.45;">
              ${
                room.bsSelectedMergeGroupId
                  ? "Now tap a second word card to merge matching words together."
                  : `1. Tap <strong>Merge</strong> on 2 cards to combine matching words<br>2. Tap a name chip to split it out<br>3. Tap <strong>&ldquo;Confirm &amp; Award Points&rdquo;</strong> below to submit results`
              }
            </div>
          </div>
        `
            : `<div class="muted-text">Waiting for the Host to merge/split matches and confirm this round's points (+3 exact pair, +1 crowd).</div>`
        }
      </div>
      ${renderBlankSlateEvaluationBannerHtml(bs.answerGroups, liveEval)}
      <div style="display:flex; flex-direction:column; gap:10px;">
        ${renderBlankSlateGroupCardsHtml({
          groups: bs.answerGroups,
          selectedMergeGroupId: room.bsSelectedMergeGroupId,
          canEdit: rs.isHost,
          mergeAttr: "data-room-bs-merge-grp",
          splitAttr: "data-room-bs-split"
        })}
      </div>
    `;
    if (rs.isHost) {
      footerHtml = `
        <button type="button" class="btn btn-secondary full" id="room-bs-confirm-round">
          ${svg.check} <span>Confirm &amp; Award Points</span>
        </button>
      `;
    }
  } else if (bs.phase === "ROUND_RESULTS" && bs.lastRoundResult) {
    const res = bs.lastRoundResult;
    bodyHtml = `
      ${statusHud}
      ${renderBlankSlateCueBannerHtml({
        cue: bs.cue,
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
    `;
    if (rs.isHost) {
      footerHtml = `
        <button type="button" class="btn btn-secondary full" id="room-bs-next-round">
          <span>Next Cue Card</span> ${svg.forward}
        </button>
      `;
    }
  } else {
    // GAME_OVER
    const winner = players.find((p) => p.id === bs.winnerPlayerId) ?? sortedLeaders[0];
    bodyHtml = `
      <div class="card secondary-tint" style="text-align:center; align-items:center; padding:24px;">
        <div style="color:var(--secondary);">${svg.trophy}</div>
        <span class="pill secondary">${winner?.score ?? 0} Points</span>
        <div style="font-size:26px; font-weight:900;">${escapeHtml(bs.winnerName || winner?.name || "Winner")} Wins!</div>
      </div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${sortedLeaders
          .map(
            (p, idx) => `
            <div class="list-row ${p.id === bs.winnerPlayerId ? "secondary-tint" : ""}">
              <span class="order-badge secondary">${idx + 1}</span>
              <div style="flex:1;">
                <div style="font-weight:750;">${escapeHtml(p.name)}</div>
                <div class="muted-text">${p.exactPairsCount ?? 0} exact pairs (+3) · ${p.crowdMatchesCount ?? 0} crowd (+1)</div>
              </div>
              <span class="pill ${p.id === bs.winnerPlayerId ? "secondary" : ""}">${p.score} pts</span>
            </div>
          `
          )
          .join("")}
      </div>
    `;
    if (rs.isHost) {
      footerHtml = `
        <div class="sticky-footer-row">
          <button type="button" class="btn btn-outline" id="room-switch-game-btn">${svg.shuffle} <span>Switch Game</span></button>
          <button type="button" class="btn btn-secondary flex-1" id="room-play-again-btn">${svg.play} <span>Play Again</span></button>
        </div>
      `;
    }
  }

  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="room-leave-btn" aria-label="Leave room">${svg.back}</button>
        ${badgeBlankSlate(true)}
        <div class="top-header-text">
          <h1>Blank Slate · Round ${bs.roundNumber}</h1>
          <div class="subtitle">Goal: ${bs.winTargetPoints} pts · ${players.length} players</div>
        </div>
        <button type="button" class="icon-btn" data-open-guide="blank_slate" aria-label="Rules">${svg.help}</button>
      </div>
      ${renderHostTopBar(state, rs)}
      <div class="screen-scroll ${footerHtml ? "with-sticky-footer" : ""}">
        ${renderConnectionBanner(room)}
        ${renderIosAudioUnlockBanner(state)}
        ${
          rs.isHost && (bs.phase === "WRITE_ANSWERS" || bs.phase === "REVIEW_ANSWERS")
            ? `<button type="button" class="btn btn-outline full" id="room-bs-skip-cue">${svg.shuffle} <span>Skip to Next Cue</span></button>`
            : ""
        }
        ${bodyHtml}
      </div>
      ${footerHtml ? `<div class="sticky-footer">${footerHtml}</div>` : ""}
    </div>
  `;
}

function formatCountdownClock(endsAtMs) {
  if (!endsAtMs) return "0:00";
  const rem = Math.max(0, Math.ceil((endsAtMs - Date.now()) / 1000));
  const m = Math.floor(rem / 60);
  const s = rem % 60;
  return `${m}:${String(s).padStart(2, "0")}`;
}

function renderImposterRoomPlaying(state) {
  const rs = state.room.roomState;
  const imp = rs.imposter;
  const room = state.room;
  const secretKey = `imp_${imp.roundNumber}_${imp.promptRevision ?? 0}_${imp.phase}`;
  const isHostPrivacyUnlocked = !rs.isHost || room.unlockedSecretKey === secretKey;

  let bodyHtml = "";
  let footerHtml = "";

  if (imp.phase === "ROLE_VIEW") {
    const statuses = imp.playerStatuses ?? [];
    const readyCount = statuses.filter((p) => p.ready).length;
    const isQuestions = imp.mode === GameMode.QUESTIONS;

    let roleCardHtml = "";
    if (!isHostPrivacyUnlocked) {
      roleCardHtml = `
        <div class="hold-card" id="room-host-hold-unlock">
          <div style="font-size:21px; font-weight:800;">Host Privacy Shield: Hold to See Secret Role</div>
          <div class="muted-text">Keeps your role or question hidden if anyone glances at your phone.</div>
          <div class="hold-progress-bar" id="room-host-hold-bar" style="width:0%;"></div>
        </div>
      `;
    } else if (!isQuestions) {
      roleCardHtml = imp.isMeImposter
        ? `
          <div class="card tertiary-tint" style="text-align:center; align-items:center; padding:24px; gap:12px;">
            ${susSpySvg("investigate", 68)}
            <span class="pill tertiary-solid">IMPOSTER</span>
            <div style="font-size:20px; font-weight:800;">Blend in carefully!</div>
            <div style="width:100%; background:var(--surface); border:2px solid var(--tertiary); border-radius:16px; padding:14px 16px;">
              <div style="font-size:12px; font-weight:800; letter-spacing:0.06em; text-transform:uppercase; color:var(--tertiary);">Category Hint</div>
              <div style="font-size:32px; font-weight:900; line-height:1.15; color:var(--on-surface); margin-top:4px;">${escapeHtml(imp.category)}</div>
            </div>
          </div>
        `
        : `
          <div class="card primary-tint" style="text-align:center; align-items:center; padding:24px; gap:12px;">
            <span class="pill primary">CREW MEMBER</span>
            <div style="background:var(--surface); border:1.5px solid var(--primary); border-radius:12px; padding:6px 14px; font-size:18px; font-weight:800; color:var(--on-surface);">Category: ${escapeHtml(imp.category)}</div>
            <div class="muted-text" style="margin-top:4px;">Secret Word</div>
            <div style="font-size:32px; font-weight:900; color:var(--primary);">${escapeHtml(imp.myWord ?? "")}</div>
          </div>
        `;
    } else {
      const draftVal = room.impAnswerDraft ?? imp.mySubmittedAnswer ?? "";
      roleCardHtml = `
        <div class="card primary-tint" style="padding:20px;">
          <span class="pill primary">Your Secret Question · ${escapeHtml(imp.category)}</span>
          <div style="font-size:20px; font-weight:750; line-height:1.3;">${escapeHtml(imp.myQuestion ?? "")}</div>
          <div class="muted-text" style="font-size:12px;">Keep this secret! Everyone else answers their own question, then answers are compared.</div>
          <label class="field-label" for="room-imp-answer-input" style="margin-top:8px;">Type your private answer:</label>
          <div class="input-row">
            <input id="room-imp-answer-input" class="field" type="text" maxlength="120" placeholder="Your short answer..." value="${escapeHtml(draftVal)}" autocomplete="off" />
            <button type="button" class="btn btn-primary" id="room-imp-submit-answer">${imp.mySubmittedAnswer ? "Update" : "Save"}</button>
          </div>
          ${imp.mySubmittedAnswer ? `<div class="muted-text" style="font-size:12px;">Saved: "${escapeHtml(imp.mySubmittedAnswer)}"</div>` : ""}
        </div>
      `;
    }

    bodyHtml = `
      ${roleCardHtml}
      ${
        isHostPrivacyUnlocked
          ? `
        <button type="button" class="btn ${imp.isMeReady ? "btn-secondary" : "btn-outline"} full" id="room-imp-ready-btn">
          ${svg.check} <span>${imp.isMeReady ? "Marked Ready (Tap to Undo)" : "I'm Ready for Discussion"}</span>
        </button>
      `
          : ""
      }
      <div class="card low">
        <div class="row-between">
          <div style="font-weight:750; font-size:14px;">Players Ready (${readyCount}/${statuses.length})</div>
          <span class="pill primary">${isQuestions ? "Questions Mode" : "Words Mode"}</span>
        </div>
        <div class="flow-row">
          ${statuses
            .map(
              (p) => `<span class="pill ${p.ready ? "secondary" : ""}">${escapeHtml(p.playerName)}: ${p.skipped ? "Skipped" : p.ready ? "Ready" : isQuestions && p.answerSubmitted ? "Answered" : "Peeking..."}</span>`
            )
            .join("")}
        </div>
      </div>
    `;
    if (rs.isHost) {
      footerHtml = `
        <button type="button" class="btn btn-primary full" id="room-imp-start-discussion">
          <span>Start Circle Discussion (${readyCount}/${statuses.length} ready)</span> ${svg.forward}
        </button>
      `;
    }
  } else if (imp.phase === "DISCUSSION") {
    const statuses = [...(imp.playerStatuses ?? [])].sort((a, b) => a.seatIndex - b.seatIndex);
    const startIdx = Math.max(
      0,
      statuses.findIndex((p) => p.playerId === imp.startingPlayerId)
    );
    const ordered = statuses.length
      ? [...statuses.slice(startIdx), ...statuses.slice(0, startIdx)]
      : [];

    bodyHtml = `
      <div class="card primary-tint">
        <div class="row-between">
          <div>
            <span class="pill primary">Starts First</span>
            <div style="font-size:30px; font-weight:900; line-height:1.15; margin-top:6px;">${escapeHtml(imp.startingPlayerName ?? "")}</div>
          </div>
          ${
            rs.isHost
              ? `<button type="button" class="btn btn-outline btn-sm" id="room-imp-reroll-starter">${svg.shuffle} <span>Reroll</span></button>`
              : ""
          }
        </div>
      </div>

      ${
        imp.mode === GameMode.QUESTIONS
          ? `
        <div class="card">
          <div class="row-between">
            <div style="font-weight:750;">Group Question</div>
            ${
              rs.isHost
                ? `<button type="button" class="btn btn-outline btn-sm" id="room-imp-toggle-main-q">${imp.mainQuestionRevealed ? "Hide" : "Reveal"}</button>`
                : ""
            }
          </div>
          ${
            imp.mainQuestionRevealed && imp.mainQuestion
              ? `<div style="font-size:17px; font-weight:700;">${escapeHtml(imp.mainQuestion)}</div>`
              : `<div class="muted-text">${rs.isHost ? "Tap Reveal once everyone is ready to compare answers aloud." : "Host can reveal the group question once everyone has shared."}</div>`
          }
        </div>
      `
          : ""
      }

      <div style="font-weight:800; font-size:15px;">Order of Play</div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${ordered
          .map(
            (p, turnIdx) => `
          <div class="list-row ${turnIdx === 0 ? "highlight" : ""}">
            <span class="order-badge">${turnIdx + 1}</span>
            <div style="flex:1;">
              <div style="font-weight:700;">${escapeHtml(p.playerName)}</div>
              ${
                imp.mode === GameMode.QUESTIONS && p.submittedAnswer
                  ? `<div class="muted-text">Answer: "${escapeHtml(p.submittedAnswer)}"</div>`
                  : ""
              }
            </div>
            ${turnIdx === 0 ? `<span class="pill primary">First</span>` : `<span class="muted-text">Turn ${turnIdx + 1}</span>`}
          </div>
        `
          )
          .join("")}
      </div>
    `;
    if (rs.isHost) {
      footerHtml = `
        <button type="button" class="btn btn-primary full" id="room-imp-start-voting">
          <span>Open Secret Ballot</span> ${svg.forward}
        </button>
      `;
    }
  } else if (imp.phase === "VOTING") {
    const statuses = imp.playerStatuses ?? [];
    const votedCount = statuses.filter((p) => p.hasVoted).length;
    const suspectSet = new Set(room.impVoteSuspectIds ?? []);
    const noImp = Boolean(room.impVoteNoImposters);
    const canCast = suspectSet.size > 0 || noImp;

    bodyHtml = `
      <div class="card primary-tint">
        <div class="row-between">
          <div style="font-weight:800; font-size:17px;">Who Is the Imposter?</div>
          <span class="pill primary">${votedCount}/${statuses.length} voted</span>
        </div>
        <div class="muted-text">Select everyone you accuse (or No Imposters if you think all are Crew), then Lock In Vote.</div>
      </div>

      ${
        imp.mode === GameMode.QUESTIONS && imp.mainQuestion
          ? `
        <div class="card primary-tint">
          <span class="pill primary" style="align-self:flex-start;">Group Question</span>
          <div style="font-size:18px; font-weight:800; line-height:1.3;">${escapeHtml(imp.mainQuestion)}</div>
        </div>
      `
          : ""
      }

      <div style="display:flex; flex-direction:column; gap:10px;">
        ${statuses
          .map((p, idx) => {
            const picked = suspectSet.has(p.playerId);
            return `
              <button type="button" class="list-row clickable ${picked ? "highlight" : ""}" data-room-imp-suspect="${escapeHtml(p.playerId)}">
                <span class="order-badge">${idx + 1}</span>
                <div style="flex:1; min-width:0; text-align:left;">
                  <div style="font-weight:750;">${escapeHtml(p.playerName)}</div>
                  ${
                    imp.mode === GameMode.QUESTIONS && p.submittedAnswer
                      ? `<div class="muted-text" style="font-size:13px; margin-top:2px;">Answer: "${escapeHtml(p.submittedAnswer)}"</div>`
                      : ""
                  }
                </div>
                <span class="pill ${picked ? "tertiary-solid" : ""}">${picked ? "Accused" : "Tap to vote"}</span>
              </button>
            `;
          })
          .join("")}

        <button type="button" class="list-row clickable ${noImp ? "highlight" : ""}" id="room-imp-vote-none">
          <span style="flex:1; font-weight:750; text-align:left;">No Imposters (Zero-Imposter Round)</span>
          <span class="pill ${noImp ? "secondary" : ""}">${noImp ? "Selected" : "Tap"}</span>
        </button>
      </div>

      <button type="button" class="btn ${imp.hasVoted ? "btn-secondary" : "btn-primary"} full" id="room-imp-cast-vote" ${canCast ? "" : "disabled"}>
        ${svg.check} <span>${imp.hasVoted ? "Vote Locked (Tap to Update)" : "Lock In My Vote"}</span>
      </button>

      <div class="card low">
        <div class="flow-row">
          ${statuses
            .map(
              (p) => `<span class="pill ${p.hasVoted ? "secondary" : ""}">${escapeHtml(p.playerName)}: ${p.skipped ? "Skipped" : p.hasVoted ? "Voted" : "Voting..."}</span>`
            )
            .join("")}
        </div>
      </div>
    `;
    if (rs.isHost) {
      footerHtml = `
        <button type="button" class="btn btn-primary full" id="room-imp-lock-results">
          ${svg.check} <span>Reveal Results (${votedCount}/${statuses.length} voted)</span>
        </button>
      `;
    }
  } else {
    // RESULTS
    const res = imp.results ?? {};
    const crewWon = Boolean(res.crewWon);
    const statuses = imp.playerStatuses ?? [];
    bodyHtml = `
      <div class="card ${crewWon ? "secondary-tint" : "tertiary-tint"}" style="align-items:center; text-align:center;">
        ${susSpySvg(crewWon ? "caught" : "escaped", 74)}
        <span class="pill ${crewWon ? "secondary" : "tertiary-solid"}">${crewWon ? "Crew Victory" : "Imposter Victory"}</span>
        <div style="font-size:23px; font-weight:850;">${escapeHtml(res.headline || "Round Results")}</div>
        ${res.subline ? `<div class="muted-text" style="font-size:13px;">${escapeHtml(res.subline)}</div>` : ""}
      </div>

      <div class="card">
        ${
          imp.mode === GameMode.WORDS
            ? `
          <div style="font-size:18px; font-weight:800; color:var(--primary);">Category: ${escapeHtml(imp.category)}</div>
          <div style="font-size:24px; font-weight:850;">Secret Word: ${escapeHtml(imp.secretWord ?? "")}</div>
        `
            : `
          <div>
            <span class="pill primary">Crew Question</span>
            <div style="font-weight:700; margin-top:6px;">${escapeHtml(imp.mainQuestion ?? "")}</div>
          </div>
          <div class="divider"></div>
          <div>
            <span class="pill tertiary">Imposter Question</span>
            <div style="font-weight:700; margin-top:6px;">${escapeHtml(imp.imposterQuestion ?? "")}</div>
          </div>
        `
        }
      </div>

      <div style="display:flex; flex-direction:column; gap:8px;">
        ${statuses
          .map(
            (p) => `
          <div class="list-row ${p.isImposter ? "tertiary-tint" : ""}">
            <div style="flex:1;">
              <div class="row-gap" style="gap:6px; flex-wrap:wrap;">
                <span style="font-weight:750;">${escapeHtml(p.playerName)}</span>
                ${p.wasAccused ? `<span class="pill tertiary">Accused</span>` : ""}
              </div>
              ${p.submittedAnswer ? `<div class="muted-text">Answer: "${escapeHtml(p.submittedAnswer)}"</div>` : ""}
              ${
                p.voteCount > 0 && p.voters?.length
                  ? `<div class="muted-text" style="font-size:12px;">Votes (${p.voteCount}): ${escapeHtml(p.voters.join(", "))}</div>`
                  : ""
              }
            </div>
            <span class="pill ${p.isImposter ? "tertiary-solid" : "secondary"}">${p.isImposter ? "Imposter" : "Crew"}</span>
          </div>
        `
          )
          .join("")}
      </div>
    `;
    if (rs.isHost) {
      footerHtml = `
        <div class="sticky-footer-row">
          <button type="button" class="btn btn-outline" id="room-switch-game-btn">${svg.shuffle} <span>Switch Game</span></button>
          <button type="button" class="btn btn-outline" id="room-play-again-btn">Lobby</button>
          <button type="button" class="btn btn-primary flex-1" id="room-imp-next-round">${svg.play} <span>Next Round</span></button>
        </div>
      `;
    }
  }

  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="room-leave-btn" aria-label="Leave room">${svg.back}</button>
        ${badgeImposter(true)}
        <div class="top-header-text">
          <h1>Imposter · Round ${imp.roundNumber}</h1>
          <div class="subtitle">${imp.mode === GameMode.QUESTIONS ? "Questions Mode" : "Words Mode"}</div>
        </div>
        <button type="button" class="icon-btn" data-open-guide="imposter" aria-label="Rules">${svg.help}</button>
      </div>
      ${renderHostTopBar(state, rs)}
      <div class="screen-scroll ${footerHtml ? "with-sticky-footer" : ""}">
        ${renderConnectionBanner(room)}
        ${renderIosAudioUnlockBanner(state)}
        <div class="card" style="text-align:center; align-items:center; border:2px solid var(--primary); padding:12px 16px;">
          <div style="font-size:12px; font-weight:800; letter-spacing:0.06em; text-transform:uppercase; color:var(--primary);">Category</div>
          <div style="font-size:24px; font-weight:900; line-height:1.15; color:var(--on-surface); margin-top:2px;">${escapeHtml(imp.category || "Mixed")}</div>
        </div>
        ${
          rs.isHost && (imp.phase === "ROLE_VIEW" || imp.phase === "DISCUSSION" || imp.phase === "VOTING")
            ? `<button type="button" class="btn btn-outline full" id="room-imp-skip-prompt">${svg.shuffle} <span>${imp.mode === GameMode.QUESTIONS ? "Skip to Next Question" : "Skip to Next Word"}</span></button>`
            : ""
        }
        ${bodyHtml}
      </div>
      ${footerHtml ? `<div class="sticky-footer">${footerHtml}</div>` : ""}
    </div>
  `;
}

export function renderRoomScreen(state) {
  const rs = state.room.roomState;
  if (!rs) {
    return renderJoinLookupScreen(state);
  }
  if (rs.status === "LOBBY") {
    return renderLobbyScreen(state);
  }
  if (rs.gameType === "just_one" && rs.justOne) {
    return renderJustOneRoomPlaying(state);
  }
  if (rs.gameType === "act_your_age" && rs.actYourAge) {
    return renderActYourAgeRoomPlaying(state);
  }
  if (rs.gameType === "herd_mentality" && rs.herdMentality) {
    return renderHerdMentalityRoomPlaying(state);
  }
  if (rs.gameType === "blank_slate" && rs.blankSlate) {
    return renderBlankSlateRoomPlaying(state);
  }
  if (rs.gameType === "imposter" && rs.imposter) {
    return renderImposterRoomPlaying(state);
  }
  return renderLobbyScreen(state);
}

export function bindRoomEvents(container, state, actions) {
  const rs = state.room.roomState;

  document.getElementById("room-back-home")?.addEventListener("click", () => actions.navigate("home"));
  document.getElementById("room-open-relay-settings")?.addEventListener("click", () =>
    showRoomRelaySettingsModal(state, actions)
  );
  document.getElementById("room-edit-relay-inline")?.addEventListener("click", () =>
    showRoomRelaySettingsModal(state, actions)
  );

  if (!rs) {
    const codeInput = document.getElementById("room-join-code");
    const nameInput = document.getElementById("room-join-name");
    const syncJoinBtn = () => {
      const btn = document.getElementById("room-join-submit");
      if (!btn) return;
      btn.disabled = !(
        state.room.joinCodeInput.trim().length === 4 &&
        state.room.joinNameInput.trim().length > 0 &&
        Boolean(effectiveRelayUrl(state)) &&
        !state.room.isConnecting
      );
    };
    codeInput?.addEventListener("input", (e) => {
      const upper = e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, "").slice(0, 4);
      e.target.value = upper;
      state.room.joinCodeInput = upper;
      state.room.joinError = null;
      syncJoinBtn();
    });
    nameInput?.addEventListener("input", (e) => {
      state.room.joinNameInput = e.target.value;
      state.room.joinError = null;
      syncJoinBtn();
    });
    nameInput?.addEventListener("keydown", (e) => {
      if (e.key === "Enter") {
        e.preventDefault();
        actions.roomJoinGuest();
      }
    });
    document.getElementById("room-reclaim-check")?.addEventListener("change", (e) => {
      state.room.reclaimSeat = Boolean(e.target.checked);
    });
    bindQuickAddRecentEvents(container, {
      gamePrefix: "roomjoin",
      onAdd: (name) => {
        state.room.joinNameInput = name;
        state.room.joinError = null;
        actions.roomRerender();
      },
      actions
    });
    document.getElementById("room-join-submit")?.addEventListener("click", () => actions.roomJoinGuest());
    return;
  }

  document.getElementById("room-leave-btn")?.addEventListener("click", () => {
    showConfirmModal({
      title: rs.isHost ? "Leave & End Room?" : "Leave This Room?",
      body: rs.isHost
        ? "As Host, leaving ends this room for all connected guests."
        : "You can rejoin later with the room code and reclaim your seat.",
      confirmLabel: rs.isHost ? "End Room" : "Leave Room",
      onConfirm: () => actions.roomLeave(rs.isHost)
    });
  });

  document.getElementById("room-show-qr-btn")?.addEventListener("click", () => showRoomQrModal(state));
  container.querySelectorAll("[data-room-sound-toggle]").forEach((btn) => {
    btn.addEventListener("click", () => actions.roomToggleSound());
  });
  container.querySelectorAll("[data-room-haptics-toggle]").forEach((btn) => {
    btn.addEventListener("click", () => actions.roomToggleHaptics());
  });
  document.getElementById("room-host-controls-btn")?.addEventListener("click", () =>
    showRoomHostControlsModal(state, actions)
  );
  document.getElementById("room-retry-conn")?.addEventListener("click", () => actions.roomRetryConnection());
  const soundBanner = document.getElementById("room-enable-sound-banner");
  if (soundBanner) {
    soundBanner.addEventListener("click", () => actions.roomUnlockSoundWithFeedback());
  }

  if (rs.status === "LOBBY") {
    document.getElementById("room-copy-invite-btn")?.addEventListener("click", () => {
      copyTextWithFeedback(buildInviteLinkForRoom(state, rs.roomCode));
    });
    const hostInput = document.getElementById("room-host-name-input");
    hostInput?.addEventListener("input", (e) => {
      state.room.hostNameEdit = e.target.value;
    });
    document.getElementById("room-host-name-save")?.addEventListener("click", () => {
      const clean = (state.room.hostNameEdit || "").trim();
      if (clean) actions.roomSend({ type: "HOST_UPDATE_NAME", name: clean });
    });
    container.querySelectorAll("[data-seat-up]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const idx = Number(btn.getAttribute("data-seat-up"));
        actions.roomSend({ type: "REORDER_SEAT", fromIndex: idx, toIndex: idx - 1 });
      });
    });
    container.querySelectorAll("[data-seat-down]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const idx = Number(btn.getAttribute("data-seat-down"));
        actions.roomSend({ type: "REORDER_SEAT", fromIndex: idx, toIndex: idx + 1 });
      });
    });
    container.querySelectorAll("[data-seat-kick]").forEach((btn) => {
      btn.addEventListener("click", () => {
        actions.roomSend({ type: "KICK_SEAT", playerId: btn.getAttribute("data-seat-kick") });
      });
    });
    document.getElementById("room-lobby-switch-game-btn")?.addEventListener("click", () =>
      showRoomSwitchGameModal(state, actions)
    );
    container.querySelectorAll("[data-lobby-imp-mode]").forEach((btn) => {
      btn.addEventListener("click", () => actions.imposterSelectMode(btn.getAttribute("data-lobby-imp-mode")));
    });
    document.getElementById("lobby-imp-random")?.addEventListener("click", () =>
      actions.imposterToggleRandomCount()
    );
    document.getElementById("lobby-imp-dec")?.addEventListener("click", () => actions.imposterAdjustCount(-1));
    document.getElementById("lobby-imp-inc")?.addEventListener("click", () => actions.imposterAdjustCount(1));
    container.querySelectorAll("[data-lobby-aya-rot]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.ayaSetRotations(Number(btn.getAttribute("data-lobby-aya-rot")))
      );
    });
    container.querySelectorAll("[data-lobby-bs-target]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.bsSetWinTarget(Number(btn.getAttribute("data-lobby-bs-target")))
      );
    });
    document.getElementById("room-host-start-btn")?.addEventListener("click", () => actions.roomHostStartGame());
    return;
  }

  // Playing controls
  if (rs.gameType === "just_one" && rs.justOne) {
    const jo = rs.justOne;
    const mysteryText = jo.mysteryWord ?? "";
    const secretKey = `jo_${jo.cardNumberInGame}_${jo.promptRevision ?? 0}_${jo.phase}`;
    attachHoldToReveal(
      document.getElementById("room-host-hold-unlock"),
      document.getElementById("room-host-hold-bar"),
      () => {
        state.room.unlockedSecretKey = secretKey;
        actions.roomRerender();
      }
    );
    container.querySelectorAll("[data-room-jo-slot]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.roomSend({ type: "JO_PICK_SLOT", slotIndex: Number(btn.getAttribute("data-room-jo-slot")) })
      );
    });
    container.querySelectorAll("[data-room-jo-clue]").forEach((el) => {
      el.addEventListener("input", (e) => {
        const idx = Number(el.getAttribute("data-room-jo-clue"));
        state.room.joClueDrafts[idx] = e.target.value;
        const active = state.room.joClueDrafts.slice(0, jo.cluesPerWriter).map((c) => String(c ?? "").trim());
        const twoSame =
          jo.cluesPerWriter >= 2 &&
          isSingleWordClueValid(active[0], mysteryText) &&
          isSingleWordClueValid(active[1], mysteryText) &&
          areJustOneWordsSimilar(active[0], active[1]);
        const feedbackEl = document.getElementById("room-jo-clue-feedback");
        if (feedbackEl) {
          feedbackEl.innerHTML = computeRoomJoClueFeedbackHtml(
            state.room.joClueDrafts,
            jo.cluesPerWriter,
            mysteryText
          );
        }
        const submitBtn = document.getElementById("room-jo-submit-clues");
        if (submitBtn) {
          submitBtn.disabled = !(active.every((c) => isSingleWordClueValid(c, mysteryText)) && !twoSame);
        }
      });
    });
    document.getElementById("room-jo-submit-clues")?.addEventListener("click", () => {
      actions.roomSend({
        type: "JO_SUBMIT_CLUES",
        clues: state.room.joClueDrafts.slice(0, jo.cluesPerWriter).map((c) => c.trim())
      });
    });
    container.querySelectorAll("[data-room-jo-toggle]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.roomSend({ type: "JO_TOGGLE_CLUE", clueId: btn.getAttribute("data-room-jo-toggle") })
      );
    });
    document.getElementById("room-jo-confirm-clues")?.addEventListener("click", () =>
      actions.roomSend({ type: "JO_CONFIRM_CLUES" })
    );
    container.querySelectorAll("[data-room-jo-outcome]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.roomSend({ type: "JO_RECORD_OUTCOME", outcome: btn.getAttribute("data-room-jo-outcome") })
      );
    });
    document.getElementById("room-jo-next-card")?.addEventListener("click", () =>
      actions.roomSend({ type: "JO_NEXT_CARD" })
    );
    document.getElementById("room-jo-skip-card")?.addEventListener("click", () => {
      actions.roomRecordSkippedPrompt(rs);
      state.room.unlockedSecretKey = null;
      state.room.joClueDrafts = ["", ""];
      actions.roomSend({ type: "JO_SKIP_CARD" });
    });
    document.getElementById("room-jo-skip-guesser")?.addEventListener("click", () => {
      state.room.unlockedSecretKey = null;
      state.room.joClueDrafts = ["", ""];
      actions.roomSend({ type: "JO_SKIP_GUESSER" });
    });
  }

  if (rs.gameType === "act_your_age" && rs.actYourAge) {
    const aya = rs.actYourAge;
    const secretKey = `aya_age_${aya.turnNumber}_${aya.promptRevision ?? 0}`;
    attachHoldToReveal(
      document.getElementById("room-host-hold-unlock"),
      document.getElementById("room-host-hold-bar"),
      () => {
        state.room.unlockedSecretKey = secretKey;
        actions.roomPlayAgeSting(aya.secretAge);
        actions.roomRerender();
      }
    );
    container.querySelectorAll("[data-room-aya-card]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.room.ayaSelectedCardId = btn.getAttribute("data-room-aya-card");
        actions.roomRerender();
      });
    });
    document.getElementById("room-aya-lock-question")?.addEventListener("click", () => {
      const cardId = state.room.ayaSelectedCardId || aya.myPickedCardId;
      if (cardId) actions.roomSend({ type: "AYA_SUBMIT_QUESTION", cardId });
    });
    container.querySelectorAll("[data-room-aya-read]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.roomSend({ type: "AYA_TOGGLE_READOUT", guesserId: btn.getAttribute("data-room-aya-read") })
      );
    });
    document.getElementById("room-aya-start-guesses")?.addEventListener("click", () =>
      actions.roomSend({ type: "AYA_START_GUESSING" })
    );
    document.getElementById("room-aya-toggle-recap")?.addEventListener("click", () => {
      state.room.ayaRecapExpanded = !state.room.ayaRecapExpanded;
      actions.roomRerender();
    });
    container.querySelectorAll("[data-room-aya-nudge]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const d = Number(btn.getAttribute("data-room-aya-nudge"));
        const cur = parseInt(state.room.ayaGuessDraft, 10);
        const base = Number.isInteger(cur) ? cur : 30;
        state.room.ayaGuessDraft = String(Math.max(MIN_ACT_YOUR_AGE, Math.min(MAX_ACT_YOUR_AGE, base + d)));
        actions.roomRerender();
      });
    });
    container.querySelectorAll("[data-room-aya-key]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const key = btn.getAttribute("data-room-aya-key");
        if (key === "CLEAR") state.room.ayaGuessDraft = "";
        else if (key === "BACK") state.room.ayaGuessDraft = state.room.ayaGuessDraft.slice(0, -1);
        else {
          if (!state.room.ayaGuessDraft && key === "0") return;
          const candidate = state.room.ayaGuessDraft + key;
          const num = parseInt(candidate, 10);
          if (Number.isInteger(num) && num <= MAX_ACT_YOUR_AGE) state.room.ayaGuessDraft = candidate;
        }
        actions.roomRerender();
      });
    });
    document.getElementById("room-aya-lock-guess")?.addEventListener("click", () => {
      const age = parseInt(state.room.ayaGuessDraft, 10);
      if (Number.isInteger(age) && age >= MIN_ACT_YOUR_AGE && age <= MAX_ACT_YOUR_AGE) {
        actions.roomSend({ type: "AYA_SUBMIT_GUESS", age });
      }
    });
    document.getElementById("room-aya-next-turn")?.addEventListener("click", () =>
      actions.roomSend({ type: "AYA_NEXT_TURN" })
    );
    document.getElementById("room-aya-skip-questions")?.addEventListener("click", () => {
      actions.roomRecordSkippedPrompt(rs);
      actions.roomSend({ type: "AYA_SKIP_QUESTION" });
    });
    document.getElementById("room-aya-skip-actor")?.addEventListener("click", () => {
      state.room.unlockedSecretKey = null;
      state.room.ayaSelectedCardId = null;
      state.room.ayaGuessDraft = "";
      actions.roomSend({ type: "AYA_SKIP_ACTOR" });
    });
    container.querySelectorAll("[data-room-aya-swap-q]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const guesserId = btn.getAttribute("data-room-aya-swap-q");
        if (guesserId) {
          actions.roomRecordSkippedPrompt(rs, guesserId);
          actions.roomSend({ type: "AYA_SKIP_QUESTION", guesserId });
        }
      });
    });
    container.querySelectorAll("[data-room-aya-override]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const playerId = btn.getAttribute("data-room-aya-override");
        const playerName = btn.getAttribute("data-room-aya-override-name") || "Player";
        const existingRaw = btn.getAttribute("data-room-aya-existing") || "";
        const existingAge = existingRaw ? Number.parseInt(existingRaw, 10) : null;
        if (!playerId) return;
        showAyaOverrideModal({
          playerName,
          initialAge: Number.isInteger(existingAge) ? existingAge : null,
          minAge: MIN_ACT_YOUR_AGE,
          maxAge: MAX_ACT_YOUR_AGE,
          onSave: (age) => actions.roomSend({ type: "AYA_OVERRIDE_GUESS", playerId, age })
        });
      });
    });
  }

  if (rs.gameType === "herd_mentality" && rs.herdMentality) {
    const hm = rs.herdMentality;
    document.getElementById("room-hm-open-standings")?.addEventListener("click", () => {
      showHerdStandingsModal({
        players: hm.players,
        winTargetCows: hm.winTargetCows,
        pinkCowHolderId: hm.pinkCowHolderId,
        myPlayerId: rs.myPlayerId
      });
    });
    document.getElementById("room-hm-tap-cow")?.addEventListener("click", () =>
      actions.roomTriggerManualMoo()
    );
    document.getElementById("room-hm-toggle-moo")?.addEventListener("click", () =>
      actions.roomToggleMoo()
    );

    const ansInput = document.getElementById("room-hm-answer-input");
    ansInput?.addEventListener("input", (e) => {
      state.room.hmAnswerDraft = e.target.value;
      const submitBtn = document.getElementById("room-hm-submit-answer");
      if (submitBtn) submitBtn.disabled = !e.target.value.trim();
    });
    ansInput?.addEventListener("keydown", (e) => {
      if (e.key === "Enter" && state.room.hmAnswerDraft.trim()) {
        e.preventDefault();
        actions.roomSend({
          type: "HM_SUBMIT_ANSWER",
          answer: state.room.hmAnswerDraft.trim()
        });
      }
    });
    document.getElementById("room-hm-submit-answer")?.addEventListener("click", () => {
      const clean = (state.room.hmAnswerDraft || "").trim();
      if (clean) actions.roomSend({ type: "HM_SUBMIT_ANSWER", answer: clean });
    });

    container.querySelectorAll("[data-room-hm-merge-grp]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.roomSelectHmMergeGroup(btn.getAttribute("data-room-hm-merge-grp"))
      );
    });
    container.querySelectorAll("[data-room-hm-split]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const raw = btn.getAttribute("data-room-hm-split") || "";
        const [groupId, playerId] = raw.split("|");
        if (groupId && playerId) {
          actions.roomSend({ type: "HM_SPLIT_ANSWER", groupId, playerId });
        }
      });
    });
    document.getElementById("room-hm-confirm-round")?.addEventListener("click", () =>
      actions.roomSend({ type: "HM_CONFIRM_ROUND" })
    );
    document.getElementById("room-hm-next-round")?.addEventListener("click", () =>
      actions.roomSend({ type: "HM_NEXT_ROUND" })
    );
    document.getElementById("room-hm-skip-question")?.addEventListener("click", () => {
      actions.roomRecordSkippedPrompt(rs);
      state.room.hmAnswerDraft = "";
      actions.roomSend({ type: "HM_SKIP_QUESTION" });
    });
  }

  if (rs.gameType === "blank_slate" && rs.blankSlate) {
    const bs = rs.blankSlate;
    document.getElementById("room-bs-open-standings")?.addEventListener("click", () => {
      showBlankSlateStandingsModal({
        players: bs.players,
        winTargetPoints: bs.winTargetPoints,
        myPlayerId: rs.myPlayerId
      });
    });

    const bsInput = document.getElementById("room-bs-answer-input");
    bsInput?.addEventListener("input", (e) => {
      const val = e.target.value;
      state.room.bsAnswerDraft = val;
      const err = getBlankSlateAnswerValidationError(val, bs.cue);
      const feedbackEl = document.getElementById("room-bs-answer-feedback");
      if (feedbackEl) {
        feedbackEl.innerHTML =
          val.trim().length > 0 && err
            ? `<div class="error-text">${escapeHtml(err)}</div>`
            : `<div class="muted-text">Don't repeat a word already on the cue card. Aim for an exact pair (+3 pts)!</div>`;
      }
      const submitBtn = document.getElementById("room-bs-submit-answer");
      if (submitBtn) submitBtn.disabled = Boolean(err);
    });
    bsInput?.addEventListener("keydown", (e) => {
      if (
        e.key === "Enter" &&
        !getBlankSlateAnswerValidationError(state.room.bsAnswerDraft, bs.cue)
      ) {
        e.preventDefault();
        actions.roomSend({
          type: "BS_SUBMIT_ANSWER",
          answer: state.room.bsAnswerDraft.trim()
        });
      }
    });
    document.getElementById("room-bs-submit-answer")?.addEventListener("click", () => {
      if (!getBlankSlateAnswerValidationError(state.room.bsAnswerDraft, bs.cue)) {
        actions.roomSend({
          type: "BS_SUBMIT_ANSWER",
          answer: state.room.bsAnswerDraft.trim()
        });
      }
    });

    container.querySelectorAll("[data-room-bs-merge-grp]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.roomSelectBsMergeGroup(btn.getAttribute("data-room-bs-merge-grp"))
      );
    });
    container.querySelectorAll("[data-room-bs-split]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const raw = btn.getAttribute("data-room-bs-split") || "";
        const [groupId, playerId] = raw.split("|");
        if (groupId && playerId) {
          actions.roomSend({ type: "BS_SPLIT_ANSWER", groupId, playerId });
        }
      });
    });
    document.getElementById("room-bs-confirm-round")?.addEventListener("click", () =>
      actions.roomSend({ type: "BS_CONFIRM_ROUND" })
    );
    document.getElementById("room-bs-next-round")?.addEventListener("click", () =>
      actions.roomSend({ type: "BS_NEXT_ROUND" })
    );
    document.getElementById("room-bs-skip-cue")?.addEventListener("click", () => {
      actions.roomRecordSkippedPrompt(rs);
      state.room.bsAnswerDraft = "";
      actions.roomSend({ type: "BS_SKIP_CUE" });
    });
  }

  if (rs.gameType === "imposter" && rs.imposter) {
    const imp = rs.imposter;
    const secretKey = `imp_${imp.roundNumber}_${imp.promptRevision ?? 0}_${imp.phase}`;
    attachHoldToReveal(
      document.getElementById("room-host-hold-unlock"),
      document.getElementById("room-host-hold-bar"),
      () => {
        state.room.unlockedSecretKey = secretKey;
        actions.roomRerender();
      }
    );

    const ansInput = document.getElementById("room-imp-answer-input");
    ansInput?.addEventListener("input", (e) => {
      state.room.impAnswerDraft = e.target.value;
    });
    ansInput?.addEventListener("keydown", (e) => {
      if (e.key === "Enter") {
        e.preventDefault();
        actions.roomSend({ type: "IMP_SUBMIT_ANSWER", answer: (state.room.impAnswerDraft || "").trim() });
      }
    });
    document.getElementById("room-imp-submit-answer")?.addEventListener("click", () => {
      actions.roomSend({ type: "IMP_SUBMIT_ANSWER", answer: (state.room.impAnswerDraft || "").trim() });
    });
    document.getElementById("room-imp-ready-btn")?.addEventListener("click", () => {
      actions.roomSend({ type: "IMP_MARK_READY", ready: !imp.isMeReady });
    });
    document.getElementById("room-imp-start-discussion")?.addEventListener("click", () => {
      actions.roomSend({ type: "IMP_START_DISCUSSION" });
    });
    document.getElementById("room-imp-reroll-starter")?.addEventListener("click", () => {
      actions.roomSend({ type: "IMP_REROLL_STARTER" });
    });
    document.getElementById("room-imp-toggle-main-q")?.addEventListener("click", () => {
      actions.roomSend({ type: "IMP_TOGGLE_MAIN_QUESTION" });
    });
    document.getElementById("room-imp-start-voting")?.addEventListener("click", () => {
      actions.roomSend({ type: "IMP_START_VOTING" });
    });
    container.querySelectorAll("[data-room-imp-suspect]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const pid = btn.getAttribute("data-room-imp-suspect");
        if (!pid) return;
        const cur = new Set(state.room.impVoteSuspectIds ?? []);
        if (cur.has(pid)) cur.delete(pid);
        else cur.add(pid);
        state.room.impVoteSuspectIds = [...cur];
        state.room.impVoteNoImposters = false;
        actions.roomRerender();
      });
    });
    document.getElementById("room-imp-vote-none")?.addEventListener("click", () => {
      state.room.impVoteNoImposters = !state.room.impVoteNoImposters;
      if (state.room.impVoteNoImposters) {
        state.room.impVoteSuspectIds = [];
      }
      actions.roomRerender();
    });
    document.getElementById("room-imp-cast-vote")?.addEventListener("click", () => {
      actions.roomSend({
        type: "IMP_CAST_VOTE",
        noImposters: Boolean(state.room.impVoteNoImposters),
        suspectIds: state.room.impVoteNoImposters ? [] : [...(state.room.impVoteSuspectIds ?? [])]
      });
    });
    document.getElementById("room-imp-lock-results")?.addEventListener("click", () => {
      actions.roomSend({ type: "IMP_LOCK_RESULTS" });
    });
    document.getElementById("room-imp-next-round")?.addEventListener("click", () => {
      actions.roomSend({ type: "IMP_NEXT_ROUND" });
    });
    document.getElementById("room-imp-skip-prompt")?.addEventListener("click", () => {
      actions.roomRecordSkippedPrompt(rs);
      state.room.unlockedSecretKey = null;
      state.room.impAnswerDraft = "";
      state.room.impVoteSuspectIds = [];
      state.room.impVoteNoImposters = false;
      actions.roomSend({ type: "IMP_SKIP_PROMPT" });
    });
  }

  document.getElementById("room-switch-game-btn")?.addEventListener("click", () =>
    showRoomSwitchGameModal(state, actions)
  );
  document.getElementById("room-play-again-btn")?.addEventListener("click", () =>
    actions.roomSend({ type: "PLAY_AGAIN" })
  );
}
