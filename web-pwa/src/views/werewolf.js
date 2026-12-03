import { badgeWerewolf, svg } from "../icons.js";
import {
  MAX_WEREWOLF_PLAYERS,
  MIN_WEREWOLF_PLAYERS,
  WEREWOLF_NIGHT_BUFFER_SECONDS,
  WEREWOLF_ROLE_LIST,
  WerewolfRole,
  WerewolfTeam,
  WerewolfWinningSide,
  getWerewolfDeckTotal,
  validateWerewolfSetup
} from "../logic.js";
import { closeModal, escapeHtml, showConfirmModal, showModal } from "./components.js";

function formatClock(totalSeconds) {
  const m = Math.floor(totalSeconds / 60);
  const s = totalSeconds % 60;
  return `${m}:${String(s).padStart(2, "0")}`;
}

function teamPillClass(team) {
  if (team === WerewolfTeam.EVIL) return "tertiary";
  if (team === WerewolfTeam.VILLAGE) return "secondary";
  return "primary";
}

function teamCardTintClass(team) {
  if (team === WerewolfTeam.EVIL) return "tertiary-tint";
  if (team === WerewolfTeam.VILLAGE) return "secondary-tint";
  return "primary-tint";
}

function nightTeamPillStyle(team) {
  if (team === WerewolfTeam.EVIL) return "background:#56281E; color:#F2A18F;";
  if (team === WerewolfTeam.VILLAGE) return "background:#214738; color:#8FD0B4;";
  return "background:#3A3463; color:#BDB5F4;";
}

function showRoleReferenceModal(roundState) {
  const rowsHtml = WEREWOLF_ROLE_LIST.map((role) => {
    const count = Math.max(0, Math.min(role.maxCards, Number(roundState.startingDeckCounts?.[role.id] ?? 0)));
    if (count <= 0) return "";
    return `
      <div class="card low" style="padding:12px 14px; gap:4px;">
        <div class="row-between">
          <div style="font-weight:750; font-size:14px;">${count}× ${escapeHtml(role.displayName)}</div>
          <span class="pill ${teamPillClass(role.team)}">${escapeHtml(role.teamLabel)}</span>
        </div>
        <div class="muted-text" style="font-size:12px;">${escapeHtml(role.summary)}</div>
      </div>
    `;
  }).join("");

  const total = getWerewolfDeckTotal(roundState.startingDeckCounts);
  showModal({
    title: "Starting Deck Reference",
    badgeHtml: `<span class="pill primary">${total} Cards</span>`,
    bodyHtml: `
      <div class="muted-text" style="margin-bottom:10px;">
        These ${total} cards were shuffled (${roundState.players.length} players + 3 face-down Center cards).
      </div>
      <div style="display:flex; flex-direction:column; gap:8px;">${rowsHtml}</div>
    `,
    actionsHtml: `<button type="button" class="btn btn-primary full" id="onuw-ref-close">Close</button>`,
    onMount: () => {
      document.getElementById("onuw-ref-close")?.addEventListener("click", closeModal);
    }
  });
}

function renderNightRevealedBox(headline, role) {
  return `
    <div class="night-card-elevated" style="border:1.5px solid #BDB5F4;">
      <div class="night-muted" style="font-weight:700; margin-bottom:6px;">${escapeHtml(headline)}</div>
      <div class="row-between" style="margin-bottom:6px;">
        <div style="font-size:24px; font-weight:800;">${escapeHtml(role.displayName)}</div>
        <span class="pill" style="${nightTeamPillStyle(role.team)}">${escapeHtml(role.teamLabel)}</span>
      </div>
      <div class="night-muted">${escapeHtml(role.summary)}</div>
    </div>
  `;
}

function renderNightCenterGrid(revealedIndices, centerCards, enabled, attrPrefix) {
  return `
    <div class="center-cards-grid">
      ${centerCards
        .map((role, idx) => {
          const isRevealed = revealedIndices.includes(idx);
          if (isRevealed) {
            return `
              <div class="night-card-elevated" style="border:1px solid #BDB5F4; background:#3A3463; text-align:center; padding:12px 8px; display:flex; flex-direction:column; align-items:center; gap:6px;">
                <div class="night-muted" style="font-size:11px;">Center ${idx + 1}</div>
                <div style="font-weight:800; font-size:14px;">${escapeHtml(role.displayName)}</div>
                <span class="pill" style="${nightTeamPillStyle(role.team)} font-size:11px; padding:3px 8px;">
                  ${escapeHtml(role.teamLabel.replace(" Team", ""))}
                </span>
              </div>
            `;
          }
          return `
            <button
              type="button"
              class="night-btn"
              style="height:82px; flex-direction:column;"
              ${attrPrefix}="${idx}"
              ${enabled ? "" : "disabled"}
            >
              ${svg.style}
              <span>Center ${idx + 1}</span>
            </button>
          `;
        })
        .join("")}
    </div>
  `;
}

function renderNightInteractiveBody(onuw, role) {
  if (role.id === WerewolfRole.WEREWOLF.id) {
    const wolves = onuw.players.filter((p) => p.initialRole.id === WerewolfRole.WEREWOLF.id);
    if (wolves.length >= 2) {
      return `
        <div style="font-weight:750; font-size:16px;">Werewolves at the table:</div>
        <div class="flow-row">
          ${wolves
            .map(
              (w) =>
                `<span class="pill" style="background:#56281E; color:#F2A18F; font-size:14px; padding:6px 14px;">${escapeHtml(w.name)}</span>`
            )
            .join("")}
        </div>
        <div class="night-muted">Acknowledge your partner(s) silently before the timer ends.</div>
      `;
    }
    if (wolves.length === 1) {
      const revealed = onuw.loneWolfCenterIndex !== null ? [onuw.loneWolfCenterIndex] : [];
      return `
        <div style="font-weight:750; font-size:16px;">Lone Wolf Bonus (${escapeHtml(wolves[0].name)})</div>
        <div class="night-muted">You are the only Werewolf among players. Tap 1 Center card to peek at it:</div>
        ${renderNightCenterGrid(revealed, onuw.centerCards, onuw.loneWolfCenterIndex === null, "data-onuw-wolf-center")}
      `;
    }
    return `
      <div class="night-card-elevated" style="text-align:center;">
        <div style="font-weight:750; font-size:16px; margin-bottom:4px;">Keep Eyes Closed</div>
        <div class="night-muted">Wait calmly for the countdown to finish.</div>
      </div>
    `;
  }

  if (role.id === WerewolfRole.MINION.id) {
    const minion = onuw.players.find((p) => p.initialRole.id === WerewolfRole.MINION.id);
    if (!minion) {
      return `
        <div class="night-card-elevated" style="text-align:center;">
          <div style="font-weight:750; font-size:16px; margin-bottom:4px;">Keep Eyes Closed</div>
          <div class="night-muted">Wait calmly for the countdown to finish.</div>
        </div>
      `;
    }
    const wolves = onuw.players.filter((p) => p.initialRole.id === WerewolfRole.WEREWOLF.id);
    return `
      <div style="font-weight:750; font-size:16px;">Werewolf Identities for ${escapeHtml(minion.name)}:</div>
      ${
        wolves.length === 0
          ? `<div class="night-card-elevated">No players hold a Werewolf card — all Werewolves are in the Center! Protect yourself and misdirect the Village.</div>`
          : `
            <div class="flow-row">
              ${wolves
                .map(
                  (w) =>
                    `<span class="pill" style="background:#56281E; color:#F2A18F; font-size:14px; padding:6px 14px;">${escapeHtml(w.name)}</span>`
                )
                .join("")}
            </div>
            <div class="night-muted">Help these Werewolves escape elimination! (They do not know you are the Minion.)</div>
          `
      }
    `;
  }

  if (role.id === WerewolfRole.SEER.id) {
    const seer = onuw.players.find((p) => p.initialRole.id === WerewolfRole.SEER.id);
    const pickedPlayer = onuw.players.find((p) => p.id === onuw.seerRevealedPlayerId);
    const pickedCenters = onuw.seerRevealedCenterIndices ?? [];
    const playerBtnsEnabled = pickedCenters.length === 0 && !pickedPlayer;
    const centerBtnsEnabled = !pickedPlayer && pickedCenters.length < 2;

    return `
      <div style="font-weight:750; font-size:16px;">
        ${seer ? `${escapeHtml(seer.name)}, choose ONE action:` : "Seer Action:"}
      </div>
      ${
        pickedPlayer
          ? renderNightRevealedBox(`${pickedPlayer.name}'s Card`, pickedPlayer.currentRole)
          : `
            <div style="font-size:13px; font-weight:700; color:#BDB5F4;">Option A · View 1 Player's Card</div>
            <div class="flow-row">
              ${onuw.players
                .filter((p) => p.initialRole.id !== WerewolfRole.SEER.id)
                .map(
                  (target) => `
                <button
                  type="button"
                  class="night-btn"
                  data-onuw-seer-player="${escapeHtml(target.id)}"
                  ${playerBtnsEnabled ? "" : "disabled"}
                >
                  ${svg.eye}
                  <span>${escapeHtml(target.name)}</span>
                </button>
              `
                )
                .join("")}
            </div>
          `
      }
      <div style="font-size:13px; font-weight:700; color:#8FD0B4; margin-top:4px;">
        Option B · View 2 Center Cards (${pickedCenters.length}/2)
      </div>
      ${renderNightCenterGrid(pickedCenters, onuw.centerCards, centerBtnsEnabled, "data-onuw-seer-center")}
    `;
  }

  if (role.id === WerewolfRole.ROBBER.id) {
    const robber = onuw.players.find((p) => p.initialRole.id === WerewolfRole.ROBBER.id);
    const target = onuw.players.find((p) => p.id === onuw.robberTargetPlayerId);
    if (target && onuw.robberNewRole) {
      return `
        <div style="font-weight:750; font-size:16px;">You robbed ${escapeHtml(target.name)}!</div>
        ${renderNightRevealedBox("Your New Role", onuw.robberNewRole)}
      `;
    }
    return `
      <div class="night-muted">Tap 1 player to swap cards with them and view your new role (optional):</div>
      <div class="flow-row">
        ${onuw.players
          .filter((p) => !robber || p.id !== robber.id)
          .map(
            (candidate) => `
          <button type="button" class="night-btn accent" data-onuw-robber-player="${escapeHtml(candidate.id)}">
            ${svg.repeat}
            <span>${escapeHtml(candidate.name)}</span>
          </button>
        `
          )
          .join("")}
      </div>
    `;
  }

  if (role.id === WerewolfRole.TROUBLEMAKER.id) {
    const tm = onuw.players.find((p) => p.initialRole.id === WerewolfRole.TROUBLEMAKER.id);
    if (onuw.troublemakerConfirmed) {
      const names = onuw.troublemakerSelectedIds
        .map((id) => onuw.players.find((p) => p.id === id)?.name)
        .filter(Boolean);
      return `
        <div class="night-card-elevated" style="background:#214738; display:flex; align-items:center; gap:10px;">
          <span style="color:#8FD0B4; display:inline-flex;">${svg.checkCircle}</span>
          <div style="font-weight:650;">Silently swapped ${escapeHtml(names.join(" & "))}'s cards without looking!</div>
        </div>
      `;
    }
    return `
      <div class="night-muted">Select 2 other players, then tap Confirm Swap (${onuw.troublemakerSelectedIds.length}/2):</div>
      <div class="flow-row">
        ${onuw.players
          .filter((p) => !tm || p.id !== tm.id)
          .map((candidate) => {
            const isSel = onuw.troublemakerSelectedIds.includes(candidate.id);
            return `
              <button
                type="button"
                class="night-btn ${isSel ? "selected" : ""}"
                data-onuw-tm-player="${escapeHtml(candidate.id)}"
              >
                ${escapeHtml(candidate.name)}
              </button>
            `;
          })
          .join("")}
      </div>
      <button
        type="button"
        class="btn full"
        id="onuw-tm-confirm"
        style="background:#8FD0B4; color:#191820; margin-top:4px;"
        ${onuw.troublemakerSelectedIds.length === 2 ? "" : "disabled"}
      >
        ${svg.repeat} <span>Confirm Silent Swap</span>
      </button>
    `;
  }

  if (role.id === WerewolfRole.DRUNK.id) {
    if (onuw.drunkSwappedCenterIndex !== null) {
      return `
        <div class="night-card-elevated" style="background:#214738; display:flex; align-items:center; gap:10px;">
          <span style="color:#8FD0B4; display:inline-flex;">${svg.checkCircle}</span>
          <div style="font-weight:650;">Swapped your card with Center ${onuw.drunkSwappedCenterIndex + 1} without looking!</div>
        </div>
      `;
    }
    return `
      <div class="night-muted">Tap 1 Center card to blindly swap your card with it:</div>
      <div class="center-cards-grid">
        ${[0, 1, 2]
          .map(
            (idx) => `
          <button type="button" class="night-btn" style="height:64px;" data-onuw-drunk-center="${idx}">
            Center ${idx + 1}
          </button>
        `
          )
          .join("")}
      </div>
    `;
  }

  if (role.id === WerewolfRole.INSOMNIAC.id) {
    const insomniac = onuw.players.find((p) => p.initialRole.id === WerewolfRole.INSOMNIAC.id);
    if (!insomniac) {
      return `
        <div class="night-card-elevated" style="text-align:center;">
          <div style="font-weight:750; font-size:16px; margin-bottom:4px;">Keep Eyes Closed</div>
          <div class="night-muted">Wait calmly for the countdown to finish.</div>
        </div>
      `;
    }
    const stayedSame = insomniac.currentRole.id === WerewolfRole.INSOMNIAC.id;
    return `
      <div style="font-weight:750; font-size:16px;">${escapeHtml(insomniac.name)}, check your final role card:</div>
      ${renderNightRevealedBox(
        stayedSame ? "Unchanged — Still Insomniac" : "Swapped! Your Current Role",
        insomniac.currentRole
      )}
    `;
  }

  return "";
}

export function renderWerewolfScreen(state) {
  const onuw = state.werewolf;
  const recent = state.persisted.recentPlayers ?? [];

  if (onuw.phase === "SETUP") {
    const count = onuw.circlePlayers.length;
    const quickNames = recent.filter(
      (r) => !onuw.circlePlayers.some((p) => p.toLowerCase() === r.toLowerCase())
    );
    const totalDeck = getWerewolfDeckTotal(onuw.deckCounts);
    const requiredCards = count > 0 ? count + 3 : 0;
    const isDeckExact = requiredCards > 0 && totalDeck === requiredCards;
    const validationErr = validateWerewolfSetup(count, onuw.deckCounts);
    const presetCount = Math.max(MIN_WEREWOLF_PLAYERS, Math.min(MAX_WEREWOLF_PLAYERS, count || MIN_WEREWOLF_PLAYERS));

    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="onuw-back-hub" aria-label="Back to games hub">${svg.back}</button>
          ${badgeWerewolf(true)}
          <div class="top-header-text">
            <h1>One Night Werewolf</h1>
            <div class="subtitle">No-moderator audio host · N + 3 deck</div>
          </div>
          <button type="button" class="icon-btn" id="onuw-setup-mute" aria-label="${onuw.isMuted ? "Unmute announcer" : "Mute announcer"}">
            ${onuw.isMuted ? svg.volumeOff : svg.volumeUp}
          </button>
          <button type="button" class="icon-btn" data-open-guide="werewolf" aria-label="How to play One Night Ultimate Werewolf">${svg.help}</button>
        </div>

        <div class="screen-scroll with-sticky-footer">
          <div class="card">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Players (${MIN_WEREWOLF_PLAYERS}–${MAX_WEREWOLF_PLAYERS})</div>
              <span class="pill tertiary">${count} / ${MAX_WEREWOLF_PLAYERS}</span>
            </div>
            <div class="muted-text">Everyone plays! No moderator is needed—place the phone in the center of the table during the Night Phase.</div>
            ${
              count === 0 && recent.length >= MIN_WEREWOLF_PLAYERS
                ? `<button type="button" class="btn btn-outline btn-sm" id="onuw-load-all-recent">${svg.groups} <span>Use Recent Circle (${Math.min(MAX_WEREWOLF_PLAYERS, recent.length)} players)</span></button>`
                : ""
            }
            <div class="input-row">
              <input id="onuw-player-input" class="field tertiary" type="text" placeholder="Enter player name" value="${escapeHtml(onuw.playerNameInput)}" autocomplete="off" />
              <button type="button" class="btn btn-tertiary" id="onuw-add-player">${svg.add} <span>Add</span></button>
            </div>
            ${onuw.inputError ? `<div class="error-text">${escapeHtml(onuw.inputError)}</div>` : ""}

            ${
              quickNames.length && count < MAX_WEREWOLF_PLAYERS
                ? `
              <div class="flow-row">
                ${quickNames
                  .slice(0, 8)
                  .map((n) => `<button type="button" class="chip" data-onuw-quick="${escapeHtml(n)}">+ ${escapeHtml(n)}</button>`)
                  .join("")}
              </div>
            `
                : ""
            }

            ${
              count > 0
                ? `
              <div style="display:flex; flex-direction:column; gap:8px;">
                <div class="row-between">
                  <span class="muted-text">Circle order</span>
                  <button type="button" class="btn-text" id="onuw-clear-players" style="padding:2px 6px; min-height:32px;">Clear</button>
                </div>
                ${onuw.circlePlayers
                  .map(
                    (name, idx) => `
                  <div class="list-row">
                    <span class="order-badge tertiary">${idx + 1}</span>
                    <span style="flex:1; font-weight:650;">${escapeHtml(name)}</span>
                    <button type="button" class="icon-btn" data-onuw-up="${idx}" ${idx === 0 ? "disabled" : ""} aria-label="Move up">${svg.up}</button>
                    <button type="button" class="icon-btn" data-onuw-down="${idx}" ${idx === count - 1 ? "disabled" : ""} aria-label="Move down">${svg.down}</button>
                    <button type="button" class="icon-btn" data-onuw-del="${idx}" aria-label="Remove">${svg.close}</button>
                  </div>
                `
                  )
                  .join("")}
              </div>
            `
                : ""
            }
          </div>

          <div class="card">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Role Deck Builder</div>
              <span class="pill ${isDeckExact ? "secondary" : "tertiary"}">
                ${requiredCards > 0 ? `${totalDeck} / ${requiredCards} cards` : `${totalDeck} cards`}
              </span>
            </div>
            <div class="muted-text">Always select Player Count + 3 cards so 3 extra cards sit face-down in the Center.</div>
            <button type="button" class="btn btn-outline btn-sm" id="onuw-preset-btn">
              ${svg.sparkle} <span>Load Recommended Preset (${presetCount} Players)</span>
            </button>
            <div class="divider"></div>
            ${WEREWOLF_ROLE_LIST.map((role, idx) => {
              const roleCount = Math.max(0, Math.min(role.maxCards, Number(onuw.deckCounts?.[role.id] ?? 0)));
              const metaRow = `
                <div class="flow-row" style="gap:6px;">
                  <span style="font-weight:750; font-size:15px;">${escapeHtml(role.displayName)}</span>
                  <span class="pill ${teamPillClass(role.team)}">${escapeHtml(role.teamLabel)}</span>
                  ${role.wakeOrder ? `<span class="pill">Night #${role.wakeOrder}</span>` : ""}
                </div>
                <div class="muted-text" style="font-size:12px; margin-top:3px;">${escapeHtml(role.summary)}</div>
              `;
              const control =
                role.maxCards > 1
                  ? `
                  <div class="row-gap" style="gap:6px; flex-shrink:0;">
                    <button type="button" class="stepper-btn" data-onuw-role-dec="${role.id}" ${roleCount <= 0 ? "disabled" : ""} aria-label="Decrease ${escapeHtml(role.displayName)}">−</button>
                    <span style="min-width:20px; text-align:center; font-weight:800; font-size:16px;">${roleCount}</span>
                    <button type="button" class="stepper-btn tertiary" data-onuw-role-inc="${role.id}" ${roleCount >= role.maxCards ? "disabled" : ""} aria-label="Increase ${escapeHtml(role.displayName)}">+</button>
                  </div>
                `
                  : `
                  <button type="button" data-onuw-role-toggle="${role.id}" class="switch-btn ${roleCount > 0 ? "on" : ""}" role="switch" aria-checked="${roleCount > 0}" aria-label="Toggle ${escapeHtml(role.displayName)}">
                    <span class="switch-knob"></span>
                  </button>
                `;
              return `
                ${idx > 0 ? '<div class="divider"></div>' : ""}
                <div class="row-between" style="align-items:center;">
                  <div style="flex:1; padding-right:8px;">${metaRow}</div>
                  ${control}
                </div>
              `;
            }).join("")}
          </div>

          <div class="card">
            <div style="font-weight:750; font-size:16px;">Night Action Duration</div>
            <div class="muted-text">Time each active role has to peek or swap cards (plus 3s eye-close buffers between roles).</div>
            <div class="flow-row">
              ${[
                [5, "5s Fast"],
                [8, "8s Standard"],
                [12, "12s Relaxed"]
              ]
                .map(
                  ([sec, lbl]) =>
                    `<button type="button" class="chip ${onuw.nightActionSeconds === sec ? "selected" : ""}" data-onuw-night-sec="${sec}">${lbl}</button>`
                )
                .join("")}
            </div>

            <div class="divider"></div>

            <div style="font-weight:750; font-size:16px;">Day Discussion Timer</div>
            <div class="flow-row">
              ${[
                [0, "Off"],
                [180, "3m"],
                [300, "5m"],
                [420, "7m"],
                [600, "10m"]
              ]
                .map(
                  ([sec, lbl]) =>
                    `<button type="button" class="chip ${onuw.dayDiscussionSecondsOption === sec ? "selected-secondary" : ""}" data-onuw-day-sec="${sec}">${lbl}</button>`
                )
                .join("")}
            </div>

            <div class="divider"></div>

            <div class="row-between">
              <div style="flex:1;">
                <div style="font-weight:750; font-size:15px;">Voice Audio Announcer</div>
                <div class="muted-text">Speaks wake prompts and 3-second eye-close cues aloud during Night Phase.</div>
              </div>
              <button type="button" id="onuw-voice-switch" class="switch-btn ${!onuw.isMuted ? "on" : ""}" role="switch" aria-checked="${!onuw.isMuted}" aria-label="Toggle voice audio announcer">
                <span class="switch-knob"></span>
              </button>
            </div>
          </div>
        </div>

        <div class="sticky-footer">
          ${validationErr ? `<div class="error-text">${escapeHtml(validationErr)}</div>` : ""}
          <button type="button" class="btn btn-tertiary full" id="onuw-start-game" ${validationErr ? "disabled" : ""}>
            ${svg.play} <span>Deal Roles</span>
          </button>
        </div>
      </div>
    `;
  }

  if (onuw.phase === "NIGHT_BUFFER" || onuw.phase === "NIGHT_ROLE_ACTIVE") {
    const totalSteps = onuw.nightQueue.length;
    const stepText =
      totalSteps > 0 && onuw.currentNightRole
        ? `Role ${Math.min(totalSteps, onuw.currentNightQueueIndex + 1)} of ${totalSteps}`
        : "Everyone Close Your Eyes";

    let stageContent = "";
    if (onuw.phase === "NIGHT_BUFFER") {
      const shownSec = Math.max(0, Math.min(WEREWOLF_NIGHT_BUFFER_SECONDS, onuw.nightCountdownSeconds));
      stageContent = `
        <div class="screen-scroll" style="justify-content:center; align-items:center; text-align:center; gap:20px;">
          <div style="width:92px; height:92px; border-radius:50%; background:#3A3463; color:#BDB5F4; display:inline-flex; align-items:center; justify-content:center;">
            ${svg.moon}
          </div>
          <div>
            <div style="font-size:24px; font-weight:800; line-height:1.2;">Night Phase — Everyone Close Your Eyes</div>
            <div class="night-muted" style="font-size:15px; margin-top:8px;">${escapeHtml(onuw.nightBufferMessage)}</div>
          </div>
          <div class="night-countdown-ring" id="onuw-night-countdown">${shownSec}</div>
        </div>
      `;
    } else {
      const activeRole = onuw.currentNightRole;
      const pct =
        onuw.nightActionTotalSeconds > 0
          ? Math.max(0, Math.min(100, (onuw.nightCountdownSeconds / onuw.nightActionTotalSeconds) * 100))
          : 0;
      stageContent = `
        <div class="screen-scroll">
          ${
            activeRole
              ? `
            <div class="night-card">
              <div class="row-between">
                <span class="pill" style="${nightTeamPillStyle(activeRole.team)}">${escapeHtml(activeRole.teamLabel)}</span>
                <span class="pill" id="onuw-night-countdown" style="background:#3A3463; color:#F2EFF6;">${onuw.nightCountdownSeconds}s left</span>
              </div>
              <div style="font-size:28px; font-weight:850; line-height:1.15;">${escapeHtml(activeRole.displayName)}, Wake Up</div>
              <div class="night-muted" style="font-size:14px;">${escapeHtml(activeRole.nightPrompt)}</div>
              <div class="night-progress-track">
                <div class="night-progress-fill" id="onuw-night-progress" style="width:${pct}%;"></div>
              </div>
            </div>
            <div class="night-card">
              ${renderNightInteractiveBody(onuw, activeRole)}
            </div>
          `
              : ""
          }
        </div>
      `;
    }

    return `
      <div class="night-stage">
        <div class="screen-frame">
          <div class="top-header">
            <button type="button" class="icon-btn" id="onuw-exit-game" style="color:#F2EFF6;" aria-label="Leave round">${svg.close}</button>
            <div class="top-header-text">
              <h1 style="color:#F2EFF6;">Night Phase</h1>
              <div class="night-muted">${escapeHtml(stepText)}</div>
            </div>
            <button type="button" class="icon-btn" id="onuw-play-mute" style="color:${onuw.isMuted ? "#B3AEBF" : "#BDB5F4"};" aria-label="${onuw.isMuted ? "Unmute voice announcer" : "Mute voice announcer"}">
              ${onuw.isMuted ? svg.volumeOff : svg.volumeUp}
            </button>
          </div>
          ${stageContent}
        </div>
      </div>
    `;
  }

  // Day, Reveal, Voting, Results shared header
  const headerTitles = {
    ROLE_REVEAL_HANDOFF: "Secret Role Reveal",
    ROLE_REVEAL_CARD: "Secret Role Reveal",
    NIGHT_READY: "Ready for Night",
    DAY_DISCUSSION: "Day Discussion",
    VOTE_HANDOFF: "Private Village Vote",
    VOTE_PICK: "Private Village Vote",
    RESULTS: "Final Results"
  };

  let bodyHtml = "";

  if (onuw.phase === "ROLE_REVEAL_HANDOFF" || onuw.phase === "ROLE_REVEAL_CARD") {
    const player = onuw.players[onuw.revealPlayerIndex];
    const isCardVisible = onuw.phase === "ROLE_REVEAL_CARD";
    if (player) {
      if (!isCardVisible) {
        bodyHtml = `
          <div class="screen-scroll" style="justify-content:center; align-items:center;">
            <span class="pill primary">Player ${onuw.revealPlayerIndex + 1} of ${onuw.players.length}</span>
            <div class="card" style="width:100%; align-items:center; text-align:center; padding:24px; gap:14px;">
              <div style="width:72px; height:72px; border-radius:50%; background:var(--tertiary-container); color:var(--on-tertiary-container); display:inline-flex; align-items:center; justify-content:center;">
                ${svg.eyeOff}
              </div>
              <div style="font-size:24px; font-weight:800;">Pass the device to ${escapeHtml(player.name)}</div>
              <div class="muted-text" style="font-size:14px;">Make sure nobody else can see the screen before tapping reveal.</div>
              <button type="button" class="btn btn-tertiary full" id="onuw-tap-reveal">
                ${svg.eye} <span>Tap to Reveal Secret Role</span>
              </button>
            </div>
          </div>
        `;
      } else {
        const role = player.initialRole;
        const nextLabel =
          onuw.revealPlayerIndex + 1 < onuw.players.length
            ? "Got It / Hide Role"
            : "Got It / Finish Reveals";
        bodyHtml = `
          <div class="screen-scroll" style="justify-content:center; align-items:center;">
            <span class="pill primary">Player ${onuw.revealPlayerIndex + 1} of ${onuw.players.length}</span>
            <div class="card ${teamCardTintClass(role.team)}" style="width:100%; align-items:center; text-align:center; padding:24px; gap:12px;">
              <span class="pill" style="background:var(--surface); color:var(--ink);">${escapeHtml(player.name)}'s Starting Role</span>
              <div style="font-size:34px; font-weight:850; line-height:1.15;">${escapeHtml(role.displayName)}</div>
              <span class="pill ${teamPillClass(role.team)}">${escapeHtml(role.teamLabel)}</span>
              <div style="font-size:15px; line-height:1.45;">${escapeHtml(role.summary)}</div>
              <button type="button" class="btn btn-primary full" id="onuw-confirm-reveal" style="margin-top:6px;">
                ${svg.eyeOff} <span>${escapeHtml(nextLabel)}</span>
              </button>
            </div>
          </div>
        `;
      }
    }
  } else if (onuw.phase === "NIGHT_READY") {
    bodyHtml = `
      <div class="screen-scroll" style="justify-content:center; align-items:center;">
        <div class="card" style="width:100%; align-items:center; text-align:center; padding:24px; gap:14px;">
          <div class="hero-circle">${svg.moon}</div>
          <div style="font-size:24px; font-weight:800;">Place Device in Center</div>
          <div class="muted-text" style="font-size:14px;">
            Set the device face-up within reach of everyone. When you tap Begin Night Phase, everyone closes their eyes while the automated host wakes active roles in order.
          </div>
          <span class="pill secondary">
            ${onuw.nightQueue.length} waking role${onuw.nightQueue.length === 1 ? "" : "s"} · ${onuw.nightActionTotalSeconds}s each + 3s buffers
          </span>
          <button type="button" class="btn btn-outline btn-sm" id="onuw-ready-mute">
            ${onuw.isMuted ? svg.volumeOff : svg.volumeUp}
            <span>${onuw.isMuted ? "Voice Announcer Muted (Tap to Enable)" : "Voice Announcer Active"}</span>
          </button>
          <button type="button" class="btn btn-primary full" id="onuw-begin-night" style="margin-top:4px;">
            ${svg.play} <span>Begin Night Phase</span>
          </button>
        </div>
      </div>
    `;
  } else if (onuw.phase === "DAY_DISCUSSION") {
    bodyHtml = `
      <div class="screen-scroll">
        <div class="card secondary-tint" style="align-items:center; text-align:center; padding:22px; gap:10px;">
          <div style="color:var(--secondary);">${svg.sun}</div>
          <div style="font-size:24px; font-weight:800;">Everyone Wake Up!</div>
          <div class="muted-text" style="font-size:14px;">Compare night stories, sniff out bluffs, and figure out if swaps changed anyone's final card.</div>
          ${
            onuw.dayTotalSeconds > 0
              ? `
            <div id="onuw-day-timer-display" style="font-size:48px; font-weight:850; font-variant-numeric:tabular-nums; color:${onuw.dayRemainingSeconds === 0 ? "var(--danger)" : "var(--ink)"}; margin-top:4px;">
              ${formatClock(onuw.dayRemainingSeconds)}
            </div>
            <div class="row-gap">
              <button type="button" class="btn btn-outline btn-sm" id="onuw-day-timer-toggle">
                ${onuw.isDayTimerRunning ? svg.pause : svg.play}
                <span>${onuw.isDayTimerRunning ? "Pause" : "Resume"}</span>
              </button>
              <button type="button" class="btn btn-outline btn-sm" id="onuw-day-timer-reset">
                ${svg.refresh} <span>Reset</span>
              </button>
            </div>
          `
              : ""
          }
        </div>

        <button type="button" class="btn btn-outline full" id="onuw-open-role-ref">
          ${svg.book} <span>View Role Reference (${getWerewolfDeckTotal(onuw.startingDeckCounts)} Cards in Game)</span>
        </button>

        <button type="button" class="btn btn-tertiary full" id="onuw-vote-now">
          ${svg.gavel} <span>Vote Now</span>
        </button>
      </div>
    `;
  } else if (onuw.phase === "VOTE_HANDOFF") {
    const voter = onuw.players[onuw.voterIndex];
    bodyHtml = `
      <div class="screen-scroll" style="justify-content:center; align-items:center;">
        <span class="pill tertiary">Voter ${onuw.voterIndex + 1} of ${onuw.players.length}</span>
        <div class="card" style="width:100%; align-items:center; text-align:center; padding:24px; gap:14px;">
          <div style="font-size:24px; font-weight:800;">Pass to ${escapeHtml(voter?.name ?? "")}</div>
          <div class="muted-text" style="font-size:14px;">Vote secretly to eliminate a suspect (you cannot vote for yourself).</div>
          <button type="button" class="btn btn-tertiary full" id="onuw-open-ballot">
            ${svg.gavel} <span>Open Secret Ballot</span>
          </button>
        </div>
      </div>
    `;
  } else if (onuw.phase === "VOTE_PICK") {
    const voter = onuw.players[onuw.voterIndex];
    const nextLabel =
      onuw.voterIndex + 1 < onuw.players.length
        ? "Lock In Vote & Pass"
        : "Lock In Final Vote & Reveal";
    bodyHtml = `
      <div class="screen-scroll with-sticky-footer">
        <div>
          <h2 style="margin:0; font-size:22px; font-weight:800;">${escapeHtml(voter?.name ?? "")}, cast your vote</h2>
          <div class="muted-text" style="margin-top:4px;">Who do you want to eliminate? (Cannot pick yourself)</div>
        </div>
        ${onuw.players
          .filter((p) => p.id !== voter?.id)
          .map((target) => {
            const selected = onuw.selectedVoteTargetId === target.id;
            return `
              <button type="button" class="list-row clickable ${selected ? "tertiary-tint" : ""}" data-onuw-vote-target="${escapeHtml(target.id)}" style="${selected ? "border-width:2px; border-color:var(--tertiary);" : ""}">
                <span style="flex:1; font-size:16px; font-weight:${selected ? "750" : "600"};">${escapeHtml(target.name)}</span>
                ${selected ? `<span style="color:var(--tertiary); display:inline-flex;">${svg.checkCircle}</span>` : ""}
              </button>
            `;
          })
          .join("")}
      </div>
      <div class="sticky-footer">
        <button type="button" class="btn btn-tertiary full" id="onuw-lock-vote" ${onuw.selectedVoteTargetId ? "" : "disabled"}>
          ${escapeHtml(nextLabel)}
        </button>
      </div>
    `;
  } else if (onuw.phase === "RESULTS" && onuw.resultSummary) {
    const summary = onuw.resultSummary;
    let bannerClass = "primary-tint";
    if (summary.winningSide === WerewolfWinningSide.VILLAGE) bannerClass = "secondary-tint";
    else if (
      summary.winningSide === WerewolfWinningSide.WEREWOLVES ||
      summary.winningSide === WerewolfWinningSide.MINION_EVIL ||
      summary.winningSide === WerewolfWinningSide.NOBODY_ALL_LOSE
    ) {
      bannerClass = "tertiary-tint";
    }

    const eliminatedList = onuw.players.filter((p) => summary.eliminatedPlayerIds.has(p.id));
    const hunterNames = onuw.players
      .filter((p) => summary.hunterTriggeredByIds.has(p.id))
      .map((p) => p.name);

    bodyHtml = `
      <div class="screen-scroll">
        <div class="card ${bannerClass}" style="align-items:center; text-align:center; padding:22px; gap:8px;">
          <div>${svg.trophy}</div>
          <div style="font-size:24px; font-weight:850;">${escapeHtml(summary.winningSide)}</div>
          <div style="font-size:14px; line-height:1.45;">${escapeHtml(summary.winReason)}</div>
        </div>

        <div class="card">
          <div style="font-weight:750; font-size:17px;">Eliminations &amp; Votes</div>
          ${
            eliminatedList.length === 0
              ? `<div class="muted-text">Nobody was eliminated (everyone received at most 1 vote).</div>`
              : `<div class="flow-row">${eliminatedList
                  .map(
                    (dead) =>
                      `<span class="pill tertiary">${escapeHtml(dead.name)} (${escapeHtml(dead.currentRole.displayName)})</span>`
                  )
                  .join("")}</div>`
          }
          ${
            hunterNames.length
              ? `<div style="font-size:13px; font-weight:650; color:var(--tertiary);">Hunter Rule Triggered: ${escapeHtml(hunterNames.join(", "))} dragged their vote target down with them!</div>`
              : ""
          }
          <div class="divider"></div>
          ${onuw.players
            .map((p) => {
              const votesReceived = summary.voteCountsByPlayerId[p.id] ?? 0;
              const votedForName =
                onuw.players.find((x) => x.id === summary.votesByVoterId[p.id])?.name ?? "—";
              const isDead = summary.eliminatedPlayerIds.has(p.id);
              return `
                <div class="row-between">
                  <div style="flex:1;">
                    <div style="font-weight:650; color:${isDead ? "var(--tertiary)" : "var(--ink)"};">
                      ${escapeHtml(p.name)}${isDead ? " · Eliminated" : ""}
                    </div>
                    <div class="muted-text">Voted for: ${escapeHtml(votedForName)}</div>
                  </div>
                  <span class="pill ${isDead ? "tertiary" : ""}">${votesReceived} vote${votesReceived === 1 ? "" : "s"}</span>
                </div>
              `;
            })
            .join("")}
        </div>

        <div class="card">
          <div style="font-weight:750; font-size:17px;">Night Swap Timeline (Start → Final)</div>
          ${onuw.players
            .map((p) => {
              const changed = p.initialRole.id !== p.currentRole.id;
              return `
                <div class="list-row" style="justify-content:space-between;">
                  <div style="flex:1;">
                    <div style="font-weight:750;">${escapeHtml(p.name)}</div>
                    <div style="font-size:13px; display:flex; align-items:center; gap:6px; flex-wrap:wrap;">
                      <span class="muted-text">${escapeHtml(p.initialRole.displayName)}</span>
                      <span class="muted-text">→</span>
                      <span style="font-weight:750; color:${changed ? "var(--primary)" : "var(--ink)"};">${escapeHtml(p.currentRole.displayName)}</span>
                    </div>
                  </div>
                  <span class="pill ${teamPillClass(p.currentRole.team)}">${escapeHtml(p.currentRole.teamLabel.replace(" Team", ""))}</span>
                </div>
              `;
            })
            .join("")}

          <div class="divider"></div>
          <div style="font-weight:750; font-size:15px;">Final Center Cards</div>
          <div class="center-cards-grid">
            ${onuw.centerCards
              .map(
                (role, idx) => `
              <div class="card low" style="padding:10px 8px; text-align:center; gap:2px; align-items:center;">
                <div class="muted-text" style="font-size:11px;">Center ${idx + 1}</div>
                <div style="font-weight:750; font-size:13px;">${escapeHtml(role.displayName)}</div>
              </div>
            `
              )
              .join("")}
          </div>
        </div>

        <div style="display:flex; flex-direction:column; gap:10px;">
          <button type="button" class="btn btn-tertiary full" id="onuw-play-again">
            ${svg.refresh} <span>Play Again (Same Players)</span>
          </button>
          <div class="sticky-footer-row">
            <button type="button" class="btn btn-outline flex-1" id="onuw-edit-setup">Edit Setup</button>
            <button type="button" class="btn btn-outline flex-1" id="onuw-back-menu">Back to Menu</button>
          </div>
        </div>
      </div>
    `;
  }

  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="onuw-exit-game" aria-label="Exit round">${svg.close}</button>
        <div class="top-header-text">
          <h1>${escapeHtml(headerTitles[onuw.phase] ?? "One Night Werewolf")}</h1>
          <div class="subtitle">${onuw.players.length} players · 3 Center cards</div>
        </div>
        <button type="button" class="icon-btn" id="onuw-play-mute" aria-label="${onuw.isMuted ? "Unmute announcer" : "Mute announcer"}">
          ${onuw.isMuted ? svg.volumeOff : svg.volumeUp}
        </button>
        <button type="button" class="icon-btn" data-open-guide="werewolf" aria-label="How to play One Night Ultimate Werewolf">${svg.help}</button>
      </div>
      ${bodyHtml}
    </div>
  `;
}

export function bindWerewolfEvents(container, state, actions) {
  const onuw = state.werewolf;

  if (onuw.phase === "SETUP") {
    document.getElementById("onuw-back-hub")?.addEventListener("click", () => actions.navigate("home"));
    document.getElementById("onuw-setup-mute")?.addEventListener("click", actions.onuwToggleMute);
    document.getElementById("onuw-voice-switch")?.addEventListener("click", actions.onuwToggleMute);

    const input = document.getElementById("onuw-player-input");
    input?.addEventListener("input", (e) => actions.onuwSetPlayerInput(e.target.value));
    input?.addEventListener("keydown", (e) => {
      if (e.key === "Enter") {
        e.preventDefault();
        actions.onuwAddPlayerFromInput();
      }
    });
    document.getElementById("onuw-add-player")?.addEventListener("click", actions.onuwAddPlayerFromInput);
    document.getElementById("onuw-load-all-recent")?.addEventListener("click", actions.onuwLoadAllRecent);
    document.getElementById("onuw-clear-players")?.addEventListener("click", actions.onuwClearPlayers);

    container.querySelectorAll("[data-onuw-quick]").forEach((btn) => {
      btn.addEventListener("click", () => actions.onuwAddPlayer(btn.getAttribute("data-onuw-quick"), false));
    });
    container.querySelectorAll("[data-onuw-up]").forEach((btn) => {
      btn.addEventListener("click", () => actions.onuwMovePlayer(Number(btn.getAttribute("data-onuw-up")), -1));
    });
    container.querySelectorAll("[data-onuw-down]").forEach((btn) => {
      btn.addEventListener("click", () => actions.onuwMovePlayer(Number(btn.getAttribute("data-onuw-down")), 1));
    });
    container.querySelectorAll("[data-onuw-del]").forEach((btn) => {
      btn.addEventListener("click", () => actions.onuwRemovePlayer(Number(btn.getAttribute("data-onuw-del"))));
    });

    document.getElementById("onuw-preset-btn")?.addEventListener("click", actions.onuwApplyPreset);
    container.querySelectorAll("[data-onuw-role-inc]").forEach((btn) => {
      btn.addEventListener("click", () => actions.onuwAdjustRole(btn.getAttribute("data-onuw-role-inc"), 1));
    });
    container.querySelectorAll("[data-onuw-role-dec]").forEach((btn) => {
      btn.addEventListener("click", () => actions.onuwAdjustRole(btn.getAttribute("data-onuw-role-dec"), -1));
    });
    container.querySelectorAll("[data-onuw-role-toggle]").forEach((btn) => {
      btn.addEventListener("click", () => actions.onuwToggleRole(btn.getAttribute("data-onuw-role-toggle")));
    });
    container.querySelectorAll("[data-onuw-night-sec]").forEach((btn) => {
      btn.addEventListener("click", () => actions.onuwSetNightSeconds(Number(btn.getAttribute("data-onuw-night-sec"))));
    });
    container.querySelectorAll("[data-onuw-day-sec]").forEach((btn) => {
      btn.addEventListener("click", () => actions.onuwSetDaySeconds(Number(btn.getAttribute("data-onuw-day-sec"))));
    });
    document.getElementById("onuw-start-game")?.addEventListener("click", actions.onuwStartGame);
    return;
  }

  document.getElementById("onuw-play-mute")?.addEventListener("click", actions.onuwToggleMute);
  document.getElementById("onuw-ready-mute")?.addEventListener("click", actions.onuwToggleMute);
  document.getElementById("onuw-exit-game")?.addEventListener("click", () => {
    if (onuw.phase === "RESULTS") {
      actions.onuwResetToSetup();
      return;
    }
    showConfirmModal({
      title: "Leave Werewolf Round?",
      body: "Returning to Setup will stop the current Night/Day round.",
      confirmLabel: "End Game",
      onConfirm: actions.onuwResetToSetup
    });
  });

  if (onuw.phase === "ROLE_REVEAL_HANDOFF") {
    document.getElementById("onuw-tap-reveal")?.addEventListener("click", actions.onuwRevealActiveRole);
  } else if (onuw.phase === "ROLE_REVEAL_CARD") {
    document.getElementById("onuw-confirm-reveal")?.addEventListener("click", actions.onuwConfirmRoleAndPass);
  } else if (onuw.phase === "NIGHT_READY") {
    document.getElementById("onuw-begin-night")?.addEventListener("click", actions.onuwBeginNight);
  } else if (onuw.phase === "NIGHT_ROLE_ACTIVE") {
    container.querySelectorAll("[data-onuw-wolf-center]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.onuwLoneWolfPeekCenter(Number(btn.getAttribute("data-onuw-wolf-center")))
      );
    });
    container.querySelectorAll("[data-onuw-seer-player]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.onuwSeerInspectPlayer(btn.getAttribute("data-onuw-seer-player"))
      );
    });
    container.querySelectorAll("[data-onuw-seer-center]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.onuwSeerInspectCenter(Number(btn.getAttribute("data-onuw-seer-center")))
      );
    });
    container.querySelectorAll("[data-onuw-robber-player]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.onuwRobberSwapPlayer(btn.getAttribute("data-onuw-robber-player"))
      );
    });
    container.querySelectorAll("[data-onuw-tm-player]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.onuwTroublemakerTogglePlayer(btn.getAttribute("data-onuw-tm-player"))
      );
    });
    document.getElementById("onuw-tm-confirm")?.addEventListener("click", actions.onuwTroublemakerConfirm);
    container.querySelectorAll("[data-onuw-drunk-center]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.onuwDrunkSwapCenter(Number(btn.getAttribute("data-onuw-drunk-center")))
      );
    });
  } else if (onuw.phase === "DAY_DISCUSSION") {
    document.getElementById("onuw-day-timer-toggle")?.addEventListener("click", actions.onuwToggleDayTimer);
    document.getElementById("onuw-day-timer-reset")?.addEventListener("click", actions.onuwResetDayTimer);
    document.getElementById("onuw-open-role-ref")?.addEventListener("click", () => showRoleReferenceModal(onuw));
    document.getElementById("onuw-vote-now")?.addEventListener("click", actions.onuwBeginVoting);
  } else if (onuw.phase === "VOTE_HANDOFF") {
    document.getElementById("onuw-open-ballot")?.addEventListener("click", actions.onuwOpenBallot);
  } else if (onuw.phase === "VOTE_PICK") {
    container.querySelectorAll("[data-onuw-vote-target]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.onuwSelectVoteTarget(btn.getAttribute("data-onuw-vote-target"))
      );
    });
    document.getElementById("onuw-lock-vote")?.addEventListener("click", actions.onuwLockVote);
  } else if (onuw.phase === "RESULTS") {
    document.getElementById("onuw-play-again")?.addEventListener("click", actions.onuwStartGame);
    document.getElementById("onuw-edit-setup")?.addEventListener("click", actions.onuwResetToSetup);
    document.getElementById("onuw-back-menu")?.addEventListener("click", () => {
      actions.onuwResetToSetup();
      actions.navigate("home");
    });
  }
}
