import { badgeActYourAge, badgeBlankSlate, badgeHerdMentality, badgeJustOne, svg } from "../icons.js";
import {
  BLANK_SLATE_DEFAULT_WIN_TARGET,
  BLANK_SLATE_MAX_ANSWER_LEN,
  BLANK_SLATE_MIN_PLAYERS,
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
  getBlankSlateAnswerValidationError,
  getJustOneClueValidationError,
  isHyphenatedJustOneClue,
  isSingleWordClueValid,
  resolveJustOneDeckSize
} from "../logic.js";
import { renderQrSvg } from "../qr.js";
import {
  DEFAULT_GUEST_PWA_BASE_URL,
  DEFAULT_ROOM_RELAY_URL,
  buildGuestJoinUrl
} from "../room-client.js";
import { isWebHapticsSupported } from "../room-chime.js";
import {
  attachHoldToReveal,
  bindQuickAddRecentEvents,
  closeModal,
  escapeHtml,
  renderQuickAddRecentSection,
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
    if (jo.phase === "WRITE_CLUES") {
      const pendingWriters = jo.writerStatuses.filter((w) => !w.cluesSubmitted);
      overrideHtml = `
        <div style="font-weight:750; font-size:15px;">Skip Stalled Clue Writer</div>
        <div style="display:flex; flex-direction:column; gap:8px;">
          ${
            pendingWriters.length
              ? pendingWriters
                  .map(
                    (w) => `
                  <div class="list-row">
                    <span style="flex:1; font-weight:650;">${escapeHtml(w.name)}</span>
                    <button type="button" class="btn btn-outline btn-sm" data-host-skip-writer="${escapeHtml(w.playerId)}">Skip Writer</button>
                  </div>
                `
                  )
                  .join("")
              : `<div class="muted-text">All writers have submitted.</div>`
          }
          <button type="button" class="btn btn-secondary full" id="host-force-review">Force Advance to Review</button>
        </div>
      `;
    } else if (jo.phase === "REVIEW_CLUES") {
      overrideHtml = `
        <div style="display:flex; flex-direction:column; gap:8px;">
          <div class="muted-text" style="font-size:13px;">Writers normally tap Reveal Clues on their phones. Use this if someone's phone went to sleep.</div>
          <button type="button" class="btn btn-secondary full" id="host-force-confirm-clues">Force Reveal Clues to ${escapeHtml(jo.guesserName)}</button>
        </div>
      `;
    }
  } else if (rs.gameType === "act_your_age" && aya) {
    if (aya.phase === "PICK_QUESTIONS") {
      overrideHtml = `
        <button type="button" class="btn btn-secondary full" id="host-force-readout">Force Advance to Circle Q&amp;A</button>
      `;
    } else if (aya.phase === "SUBMIT_GUESSES") {
      const hasAny = aya.guessProgress.some((g) => g.submitted);
      overrideHtml = `
        <button type="button" class="btn btn-secondary full" id="host-force-score" ${hasAny ? "" : "disabled"}>Force Score Turn Now</button>
      `;
    }
  } else if (rs.gameType === "herd_mentality" && rs.herdMentality) {
    const hm = rs.herdMentality;
    if (hm.phase === "WRITE_ANSWERS") {
      const submittedCount = (hm.submissionStatuses ?? []).filter((s) => s.submitted).length;
      overrideHtml = `
        <div style="display:flex; flex-direction:column; gap:8px;">
          <div class="muted-text" style="font-size:13px;">Requires at least 2 submitted answers to jump straight into Group Review.</div>
          <button type="button" class="btn btn-pink-cow full" id="host-hm-force-review" ${submittedCount >= 2 ? "" : "disabled"}>Force Advance to Review (${submittedCount} ready)</button>
        </div>
      `;
    }
  } else if (rs.gameType === "blank_slate" && rs.blankSlate) {
    const bs = rs.blankSlate;
    if (bs.phase === "WRITE_ANSWERS") {
      const submittedCount = (bs.submissionStatuses ?? []).filter((s) => s.submitted).length;
      overrideHtml = `
        <div style="display:flex; flex-direction:column; gap:8px;">
          <div class="muted-text" style="font-size:13px;">Requires at least 2 submitted words to jump straight into Match Review.</div>
          <button type="button" class="btn btn-secondary full" id="host-bs-force-review" ${submittedCount >= 2 ? "" : "disabled"}>Force Advance to Review (${submittedCount} ready)</button>
        </div>
      `;
    }
  }

  const guests = rs.seats.filter((s) => !s.isHost);
  showModal({
    title: "Host Room Controls",
    badgeHtml: `<span class="pill primary">${escapeHtml(rs.roomCode)}</span>`,
    bodyHtml: `
      ${overrideHtml ? `${overrideHtml}<div class="divider"></div>` : ""}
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
      root.querySelectorAll("[data-host-skip-writer]").forEach((btn) => {
        btn.addEventListener("click", () => {
          actions.roomSend({ type: "JO_SKIP_WRITER", playerId: btn.getAttribute("data-host-skip-writer") });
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
      : ayaCardCount >= rs.seats.length * 5);

  const badgeHtml = isJustOne
    ? badgeJustOne(true)
    : isHerdMentality
    ? badgeHerdMentality(true)
    : isBlankSlate
    ? badgeBlankSlate(true)
    : badgeActYourAge(true);
  const roomTitle = isJustOne
    ? "Just One Room"
    : isHerdMentality
    ? "Herd Mentality Room"
    : isBlankSlate
    ? "Blank Slate Room"
    : "Act Your Age Room";
  const guideKey = isJustOne
    ? "just_one"
    : isHerdMentality
    ? "herd_mentality"
    : isBlankSlate
    ? "blank_slate"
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
          <div style="font-weight:750; font-size:15px;">Room Settings</div>
          <div class="muted-text">
            ${
              isJustOne
                ? `Just One · ${deckSize}-card deck · ${wordCount} unique words selected`
                : isHerdMentality
                ? `Herd Mentality · First to ${HERD_DEFAULT_WIN_TARGET} Cows · ${herdPromptCount} prompts selected`
                : isBlankSlate
                ? `Blank Slate · First to ${state.blankSlate?.winTargetOption ?? BLANK_SLATE_DEFAULT_WIN_TARGET} pts · ${bsCueCount} cues selected`
                : `Act Your Age · ${state.actYourAge.rotationsCount} circle rotations · 5-card question hands`
            }
          </div>
        </div>
      </div>

      <div class="sticky-footer">
        ${
          rs.isHost
            ? `
          ${rs.seats.length < minPlayers ? `<div class="muted-text">Waiting for at least ${minPlayers} players (${minPlayers - rs.seats.length} more needed)...</div>` : ""}
          <button type="button" class="btn ${isHerdMentality ? "btn-pink-cow" : "btn-secondary"} full" id="room-host-start-btn" ${canHostStart ? "" : "disabled"}>
            ${svg.play} <span>${isJustOne ? `Start ${deckSize}-Card Just One` : isHerdMentality ? "Start Herd Mentality" : isBlankSlate ? "Start Blank Slate" : "Start Act Your Age"}</span>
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

function computeRoomJoClueFeedbackHtml(drafts, cluesRequired, mysteryWord) {
  const activeDrafts = (drafts ?? []).slice(0, cluesRequired).map((c) => String(c ?? "").trim());
  const errors = activeDrafts
    .map((c) => (c.length ? getJustOneClueValidationError(c) : null))
    .filter(Boolean);

  if (errors.length) {
    return `<div class="error-text">${escapeHtml(errors[0])}</div>`;
  }

  if (
    cluesRequired >= 2 &&
    activeDrafts[0] &&
    activeDrafts[1] &&
    isSingleWordClueValid(activeDrafts[0]) &&
    isSingleWordClueValid(activeDrafts[1]) &&
    areJustOneWordsSimilar(activeDrafts[0], activeDrafts[1])
  ) {
    return `<div class="error-text">Not allowed: Your two clues match each other! Enter two different legal 1-word clues.</div>`;
  }

  if (
    mysteryWord &&
    activeDrafts.some((c) => isSingleWordClueValid(c) && cluesMatchMysteryWord(c, mysteryWord))
  ) {
    return `<div style="font-size:13px; font-weight:650; color:var(--tertiary);">Heads up: matches the mystery word and will auto-cancel in Review! Enter a different legal clue.</div>`;
  }

  return "";
}

function renderRoomClueBreakdownRows(clues) {
  return clues
    .map((c) => {
      const badge =
        c.isCanceled && isHyphenatedJustOneClue(c.rawText)
          ? "Hyphenated"
          : c.isCanceled && getJustOneClueValidationError(c.rawText)
          ? "Invalid/Acronym"
          : c.isCanceled
          ? "Canceled"
          : "Shown";
      return `
        <div class="empire-entry ${c.isCanceled ? "fake marked" : ""}" style="cursor:default;">
          <span class="empire-entry-name" style="font-size:17px;">${escapeHtml(c.rawText)}</span>
          ${c.writerName ? `<span class="muted-text">${escapeHtml(c.writerName)}</span>` : ""}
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
  const secretKey = `jo_${jo.cardNumberInGame}_${jo.phase}`;
  const isHostPrivacyUnlocked = !rs.isHost || room.unlockedSecretKey === secretKey;

  const hud = `
    <div class="stat-grid">
      <div class="stat-box secondary"><div class="stat-value">${jo.wonCount}</div><div class="stat-label">Won</div></div>
      <div class="stat-box primary"><div class="stat-value">${jo.deckRemaining}</div><div class="stat-label">Cards Left</div></div>
      <div class="stat-box"><div class="stat-value">#${jo.cardNumberInGame}</div><div class="stat-label">of ${jo.deckTotalCards}</div></div>
    </div>
  `;

  let bodyHtml = "";
  let footerHtml = "";

  if (jo.phase === "PICK_NUMBER") {
    const canPick = jo.isGuesser || rs.isHost;
    bodyHtml = `
      ${hud}
      <div class="card secondary-tint">
        <span class="pill secondary">${jo.isGuesser ? "Your Turn to Guess!" : `Guesser: ${escapeHtml(jo.guesserName)}`}</span>
        <div style="font-size:20px; font-weight:800;">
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
    const submittedCount = jo.writerStatuses.filter((w) => w.cluesSubmitted).length;
    const activeDrafts = room.joClueDrafts.slice(0, req).map((c) => String(c ?? "").trim());
    const twoSame =
      req >= 2 &&
      isSingleWordClueValid(activeDrafts[0]) &&
      isSingleWordClueValid(activeDrafts[1]) &&
      areJustOneWordsSimilar(activeDrafts[0], activeDrafts[1]);
    const myCluesValid = activeDrafts.every((c) => isSingleWordClueValid(c)) && !twoSame;
    const feedbackHtml = computeRoomJoClueFeedbackHtml(room.joClueDrafts, req, jo.mysteryWord ?? "");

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
    bodyHtml = `
      ${hud}
      ${
        jo.isGuesser
          ? `
        <div class="card secondary-tint" style="text-align:center; align-items:center; padding:28px 18px;">
          <div class="hero-circle secondary">${svg.lock}</div>
          <span class="pill secondary">Clues Under Review</span>
          <div style="font-size:21px; font-weight:800;">Writers are reviewing clues!</div>
          <div class="muted-text">Get ready, ${escapeHtml(jo.guesserName)}—any writer can tap Show Valid Clues once duplicates are checked.</div>
        </div>
      `
          : !isHostPrivacyUnlocked
          ? `
        <div class="hold-card secondary" id="room-host-hold-unlock">
          <div style="font-size:21px; font-weight:800;">Hold to Review Clues &amp; Duplicates</div>
          <div class="muted-text">Make sure ${escapeHtml(jo.guesserName)} cannot see your screen first.</div>
          <div class="hold-progress-bar" id="room-host-hold-bar" style="width:0%;"></div>
        </div>
      `
          : `
        <div class="card secondary-tint">
          <div class="row-between">
            <span class="pill secondary">Mystery Word: ${escapeHtml(jo.mysteryWord ?? "")}</span>
            <span class="pill">${survivingCount} surviving</span>
          </div>
          <div class="muted-text">
            Identical, plural, root, close misspelling, invalid, and hyphenated clues auto-cancel. Any writer can tap a clue to toggle cancel/restore, then send surviving clues to ${escapeHtml(jo.guesserName)}.
          </div>
        </div>
        <div style="display:flex; flex-direction:column; gap:10px;">
          ${jo.reviewClues
            .map(
              (c) => `
              <button type="button" data-room-jo-toggle="${escapeHtml(c.id)}" class="empire-entry ${c.isCanceled ? "fake marked" : ""}">
                <span class="empire-entry-name" style="font-size:18px;">${escapeHtml(c.rawText)}</span>
                <span class="muted-text">${escapeHtml(c.writerName)}</span>
                <span class="pill ${c.isCanceled ? "tertiary-solid" : "secondary"}">${
                  c.isCanceled && isHyphenatedJustOneClue(c.rawText)
                    ? "Hyphenated"
                    : c.isCanceled && getJustOneClueValidationError(c.rawText)
                    ? "Invalid/Acronym"
                    : c.isCanceled
                    ? "Canceled"
                    : "Valid"
                }</span>
              </button>
            `
            )
            .join("")}
        </div>
      `
      }
    `;
    if (!jo.isGuesser && isHostPrivacyUnlocked) {
      footerHtml = `
        <button type="button" class="btn btn-secondary full" id="room-jo-confirm-clues">
          <span>Show ${survivingCount} Valid Clues to ${escapeHtml(jo.guesserName)}</span> ${svg.forward}
        </button>
      `;
    }
  } else if (jo.phase === "GUESS_WORD") {
    const canScore = jo.isGuesser || rs.isHost;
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
            ${renderRoomClueBreakdownRows(reviewClues)}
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
    const canAdvance = jo.isGuesser || rs.isHost;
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
            ${renderRoomClueBreakdownRows(outcomeClues)}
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
        <button type="button" class="btn btn-secondary full" id="room-play-again-btn">${svg.play} <span>Play Again</span></button>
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
  const secretKey = `aya_age_${aya.turnNumber}`;
  const isActorAgeUnlocked = !rs.isHost || room.unlockedSecretKey === secretKey;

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
                (g) => `<span class="pill ${g.submitted ? "secondary" : ""}">${escapeHtml(g.playerName)}: ${g.submitted ? "Locked" : "Picking..."}</span>`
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
    const mine = aya.askedQuestionsThisTurn.find((q) => q.isMine);
    const others = aya.askedQuestionsThisTurn.filter((q) => !q.isMine);
    const orderedDisplay = mine ? [mine, ...others] : aya.askedQuestionsThisTurn;

    bodyHtml = `
      <div class="card secondary-tint">
        <span class="pill secondary">Circle Q&amp;A · All Questions Ready!</span>
        <div style="font-size:18px; font-weight:800;">
          ${
            aya.isActor
              ? `Stay in character (Age ${aya.secretAge}) &amp; answer aloud!`
              : `Go clockwise around the circle reading your question aloud to ${escapeHtml(aya.actorName)}`
          }
        </div>
        <div class="muted-text">Listen carefully to every answer before guessing! Tap a question to mark it Answered.</div>
      </div>
      <div style="display:flex; flex-direction:column; gap:10px;">
        ${orderedDisplay
          .map((q) => {
            const circlePos = aya.askedQuestionsThisTurn.findIndex((x) => x.guesserId === q.guesserId) + 1;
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
                  <span class="pill ${q.isRead ? "secondary" : ""}">${q.isRead ? "Answered" : canToggle ? "Tap" : "Up next"}</span>
                </div>
                <div style="font-size:16px; font-weight:650; line-height:1.35; text-align:left;">"${escapeHtml(q.question)}"</div>
              </${tag}>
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
          <div style="display:flex; flex-wrap:wrap; gap:8px;">
            ${aya.guessProgress
              .map(
                (g) => `<span class="pill ${g.submitted ? "secondary" : ""}">${escapeHtml(g.playerName)}: ${g.submitted ? "Locked" : "Thinking..."}</span>`
              )
              .join("")}
          </div>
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
    bodyHtml = `
      <div class="card secondary-tint" style="text-align:center; align-items:center; padding:22px;">
        <span class="pill secondary">${escapeHtml(res.actorName)}'s Secret Age</span>
        <div class="age-hero-num" style="color:var(--secondary);">${res.secretAge}</div>
        <div style="font-weight:750;">${escapeHtml(aya.ageBracketTitle ?? "")}</div>
      </div>
      ${
        res.exactMatchAwardedToActor
          ? `
        <div class="card primary-tint">
          <div style="font-weight:800; font-size:16px;">Spot-On Acting! Exact Match Bonus</div>
          <div class="muted-text">${escapeHtml(res.actorName)} earns <strong>+1 bonus point</strong>!</div>
        </div>
      `
          : ""
      }
      <div class="row-between">
        <div style="font-weight:750; font-size:16px;">Guesses &amp; Distances</div>
        ${isTie ? `<span class="pill primary">Tie! Both +1 pt</span>` : ""}
      </div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${res.guessOutcomes
          .map(
            (g) => `
          <div class="list-row ${g.isClosestWinner ? "secondary-tint" : ""}">
            <div style="flex:1;">
              <div style="font-weight:700;">${escapeHtml(g.playerName)}</div>
              <div class="muted-text">Guessed <strong>${g.guessedAge}</strong> · off by ${g.distance}</div>
            </div>
            ${
              g.isClosestWinner
                ? `<span class="pill secondary">${g.isExactHit ? "Exact +1 pt" : isTie ? "Tied +1 pt" : "Closest +1 pt"}</span>`
                : `<span class="pill">0 pt</span>`
            }
          </div>
        `
          )
          .join("")}
      </div>
      <div style="font-weight:750; font-size:16px; margin-top:4px;">Live Scoreboard</div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${aya.leaderboard
          .map(
            (p, idx) => `
          <div class="list-row">
            <span class="order-badge secondary">${idx + 1}</span>
            <span style="flex:1; font-weight:700;">${escapeHtml(p.name)}</span>
            <span class="pill ${p.score > 0 ? "secondary" : ""}">${p.score} ${p.score === 1 ? "pt" : "pts"}</span>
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
        <button type="button" class="btn btn-secondary full" id="room-play-again-btn">${svg.play} <span>Play Again</span></button>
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
                `<span class="pill ${s.submitted ? "secondary" : ""}">${escapeHtml(s.name)}: ${s.submitted ? "Locked" : "Thinking..."}</span>`
            )
            .join("")}
        </div>
      </div>
    `;
  } else if (hm.phase === "REVIEW_ANSWERS") {
    const liveEval = hm.liveEvaluation;
    bodyHtml = `
      ${statusHud}
      <div class="card low" style="padding:12px 14px;">
        <div style="font-weight:750; font-size:15px;">"${escapeHtml(hm.question)}"</div>
        <div class="muted-text">
          ${
            rs.isHost
              ? "Auto-grouped close answers. Tap Merge on two cards to combine, tap any chip in a multi-person group to split, then Confirm Round."
              : "Host is checking close answers before awarding Cows &amp; the Pink Cow."
          }
        </div>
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
          ${svg.check} <span>Confirm Round &amp; Award Cows</span>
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
        <button type="button" class="btn btn-pink-cow full" id="room-play-again-btn">${svg.play} <span>Play Again</span></button>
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
                `<span class="pill ${s.submitted ? "secondary" : ""}">${escapeHtml(s.name)}: ${s.submitted ? "Locked" : "Thinking..."}</span>`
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
      <div class="card low" style="padding:12px 14px;">
        <div class="muted-text">
          ${
            rs.isHost
              ? "Auto-grouped close words. Tap Merge on two cards to combine variants, tap any chip in a multi-person group to split, then Confirm Round."
              : "Host is checking close words before awarding points (+3 exact pair, +1 crowd)."
          }
        </div>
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
          ${svg.check} <span>Confirm Round &amp; Award Points</span>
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
        <button type="button" class="btn btn-secondary full" id="room-play-again-btn">${svg.play} <span>Play Again</span></button>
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
    document.getElementById("room-host-start-btn")?.addEventListener("click", () => actions.roomHostStartGame());
    return;
  }

  // Playing controls
  if (rs.gameType === "just_one" && rs.justOne) {
    const jo = rs.justOne;
    const secretKey = `jo_${jo.cardNumberInGame}_${jo.phase}`;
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
          isSingleWordClueValid(active[0]) &&
          isSingleWordClueValid(active[1]) &&
          areJustOneWordsSimilar(active[0], active[1]);
        const feedbackEl = document.getElementById("room-jo-clue-feedback");
        if (feedbackEl) {
          feedbackEl.innerHTML = computeRoomJoClueFeedbackHtml(
            state.room.joClueDrafts,
            jo.cluesPerWriter,
            jo.mysteryWord ?? ""
          );
        }
        const submitBtn = document.getElementById("room-jo-submit-clues");
        if (submitBtn) {
          submitBtn.disabled = !(active.every((c) => isSingleWordClueValid(c)) && !twoSame);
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
  }

  if (rs.gameType === "act_your_age" && rs.actYourAge) {
    const aya = rs.actYourAge;
    const secretKey = `aya_age_${aya.turnNumber}`;
    attachHoldToReveal(
      document.getElementById("room-host-hold-unlock"),
      document.getElementById("room-host-hold-bar"),
      () => {
        state.room.unlockedSecretKey = secretKey;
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
  }

  document.getElementById("room-play-again-btn")?.addEventListener("click", () =>
    actions.roomSend({ type: "PLAY_AGAIN" })
  );
}
