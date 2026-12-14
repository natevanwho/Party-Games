import {
  badgeHerdMentality,
  cowTokenSvg,
  miniPinkCowSvg,
  sillyPinkCowSvg,
  svg
} from "../icons.js";
import {
  HERD_DEFAULT_WIN_TARGET,
  HERD_MAX_ANSWER_LEN,
  HERD_MIN_PLAYERS,
  evaluateHerdRound,
  getPackItemCount,
  getPackUnplayedCount,
  isPackForHerdMentality,
  resolveItemAddedAtMs
} from "../logic.js";
import { DEFAULT_ROOM_RELAY_URL } from "../room-client.js";
import { isMooAudioSuspended, normalizeMooStyle } from "../room-chime.js";
import {
  bindQuickAddRecentEvents,
  closeModal,
  escapeHtml,
  renderQuickAddRecentSection,
  showConfirmModal,
  showModal
} from "./components.js";

export function extractHerdMentalityQuestions(allPacks, selectedPackIds = null) {
  const seen = new Set();
  const questions = [];
  allPacks
    .filter((p) => isPackForHerdMentality(p) && (!selectedPackIds || selectedPackIds.has(p.id)))
    .forEach((pack) => {
      (pack.wordItems ?? []).forEach((w) => {
        const q = (w.word ?? "").trim();
        const norm = q.toLowerCase();
        if (q && seen.add(norm)) {
          questions.push({
            id: w.id,
            category: w.category || pack.title,
            question: q,
            addedAtMs: resolveItemAddedAtMs(w)
          });
        }
      });
    });
  return questions;
}

const MOO_STYLE_OPTIONS = [
  { value: "mixed", label: "Mixed", hint: "Randomly mixes realistic cows and funny digital moos." },
  { value: "realistic", label: "Realistic", hint: "Organic throaty pasture & barn cow moos only." },
  { value: "digital", label: "Digital", hint: "Goofy cartoon synth cow moos only." }
];

export function renderPinkCowSoundSettingsRow({
  mooEnabled = true,
  mooStyle = "mixed",
  compact = false
} = {}) {
  const normalized = normalizeMooStyle(mooStyle);
  const activeOption = MOO_STYLE_OPTIONS.find((opt) => opt.value === normalized) || MOO_STYLE_OPTIONS[0];
  return `
    <div style="display:flex; flex-direction:column; gap:${compact ? "8px" : "10px"};">
      <div class="row-between" style="gap:8px;">
        <div style="font-weight:750; font-size:${compact ? "14px" : "16px"};">Pink Cow Moo Sounds</div>
        <button
          type="button"
          class="chip ${mooEnabled ? "selected-pink" : ""}"
          data-hm-moo-toggle="1"
          style="min-height:44px;"
          aria-pressed="${mooEnabled ? "true" : "false"}"
        >
          ${mooEnabled ? svg.volumeUp : svg.volumeOff}
          <span>${mooEnabled ? "Moo On" : "Muted"}</span>
        </button>
      </div>
      <div class="flow-row" style="gap:8px;">
        ${MOO_STYLE_OPTIONS.map(
          (opt) => `
            <button
              type="button"
              class="chip ${normalized === opt.value ? "selected-pink" : ""}"
              data-hm-moo-style="${opt.value}"
              style="min-height:44px; flex:1 1 auto; justify-content:center;"
              aria-pressed="${normalized === opt.value ? "true" : "false"}"
            >
              ${escapeHtml(opt.label)}
            </button>
          `
        ).join("")}
      </div>
      ${
        compact
          ? ""
          : `<div class="muted-text" style="font-size:12px;">${escapeHtml(activeOption.hint)}</div>`
      }
    </div>
  `;
}

export function renderPinkCowStatusBanner({
  isMePinkCowHolder,
  pinkCowHolderName,
  isMooing = false,
  mooEnabled = true,
  mooStyle = "mixed",
  isPassAndPlay = false,
  tapId = "hm-tap-cow-btn",
  muteId = "hm-toggle-moo-btn"
}) {
  if (isMePinkCowHolder) {
    const audioSuspended = isMooAudioSuspended();
    const normalizedStyle = normalizeMooStyle(mooStyle);
    return `
      <div class="pink-cow-companion-banner ${isMooing ? "is-mooing" : ""}">
        <div class="pink-cow-companion-top">
          <span class="pink-cow-moo-pill">${isMooing ? "MOOOOO!" : "PINK COW HOLDER"}</span>
          <button
            type="button"
            class="icon-btn"
            id="${escapeHtml(muteId)}"
            style="color:inherit; min-width:44px; min-height:44px;"
            aria-label="${mooEnabled ? "Mute Moo sounds" : "Unmute Moo sounds"}"
            title="${mooEnabled ? "Moo Sounds On" : "Moo Sounds Muted"}"
          >
            ${mooEnabled ? svg.volumeUp : svg.volumeOff}
          </button>
        </div>
        <button type="button" class="pink-cow-companion-tap" id="${escapeHtml(tapId)}">
          <span class="pink-cow-avatar">${sillyPinkCowSvg(isMooing, 104)}</span>
          <div style="font-weight:850; font-size:17px;">
            ${isPassAndPlay ? `${escapeHtml(pinkCowHolderName)} Has the Pink Cow!` : "You Have the Silly Pink Cow!"}
          </div>
          <div style="font-size:13px; opacity:0.9; font-weight:650;">
            ${
              audioSuspended
                ? "Tap the cow to unlock loud moos!"
                : isMooing
                ? "MOOOOO! (Tap cow to moo again!)"
                : "Tap cow to moo! You can't win while holding it."
            }
          </div>
        </button>
        ${
          mooEnabled
            ? `
          <div class="flow-row" style="justify-content:center; gap:6px; margin-top:4px;">
            ${MOO_STYLE_OPTIONS.map(
              (opt) => `
                <button
                  type="button"
                  class="chip ${normalizedStyle === opt.value ? "selected-pink" : ""}"
                  data-hm-moo-style="${opt.value}"
                  style="min-height:44px; padding:6px 12px; font-size:12px;"
                  aria-pressed="${normalizedStyle === opt.value ? "true" : "false"}"
                >
                  ${escapeHtml(opt.label)}
                </button>
              `
            ).join("")}
          </div>
        `
            : ""
        }
      </div>
    `;
  }

  return `
    <div class="pink-cow-holder-pill">
      <div class="row-gap" style="gap:8px; min-width:0;">
        ${miniPinkCowSvg(22)}
        <span style="overflow:hidden; text-overflow:ellipsis; white-space:nowrap;">
          ${
            pinkCowHolderName
              ? `Pink Cow: ${escapeHtml(pinkCowHolderName)}`
              : "Pink Cow: In the Barn (safe!)"
          }
        </span>
      </div>
      <span class="pill pink-cow" style="padding:3px 9px; font-size:11px;">
        ${pinkCowHolderName ? "Blocked from winning" : "No holder"}
      </span>
    </div>
  `;
}

export function renderCowStackHud({
  myCows = 0,
  winTargetCows = HERD_DEFAULT_WIN_TARGET,
  hasPinkCow = false,
  playerLabel = "Your Cow Stack",
  leaderName = "",
  leaderCows = 0,
  buttonId = "hm-open-standings-btn"
}) {
  const tokenCount = Math.min(Math.max(0, myCows), Math.max(winTargetCows, myCows));
  const tokens = Array.from({ length: tokenCount }, () => cowTokenSvg(20)).join("");
  const emptyTokens =
    tokenCount === 0
      ? `<span class="muted-text" style="font-size:12px;">0 cows yet — match the herd!</span>`
      : "";

  return `
    <button type="button" class="cow-stack-hud" id="${escapeHtml(buttonId)}">
      <div style="flex:1; min-width:0; display:flex; flex-direction:column; gap:4px;">
        <div class="row-gap" style="gap:8px;">
          <span style="font-weight:800; font-size:14px;">${escapeHtml(playerLabel)}</span>
          ${hasPinkCow ? `<span class="pill pink-cow" style="padding:2px 8px; font-size:11px;">Pink Cow</span>` : ""}
        </div>
        <div class="cow-token-row">
          ${tokens}${emptyTokens}
        </div>
      </div>
      <div style="text-align:right; flex-shrink:0;">
        <div style="font-size:18px; font-weight:900; color:var(--primary);">${myCows} / ${winTargetCows}</div>
        <div class="muted-text" style="font-size:11px; font-weight:650;">
          ${leaderName ? `Top: ${escapeHtml(leaderName)} (${leaderCows})` : "Tap for Herd"}
        </div>
      </div>
    </button>
  `;
}

export function showHerdStandingsModal({ players, winTargetCows, pinkCowHolderId, myPlayerId = null }) {
  const sorted = [...(players ?? [])].sort(
    (a, b) =>
      b.cows - a.cows ||
      Number(Boolean(a.id === pinkCowHolderId || a.hasPinkCow)) -
        Number(Boolean(b.id === pinkCowHolderId || b.hasPinkCow)) ||
      (a.circleIndex ?? 0) - (b.circleIndex ?? 0)
  );
  showModal({
    title: "Herd Standings",
    badgeHtml: `<span class="pill pink-cow">Goal: ${winTargetCows} Cows</span>`,
    bodyHtml: `
      <div class="muted-text" style="margin-bottom:10px;">
        First player to reach <strong>${winTargetCows} Cows</strong> without holding the Pink Cow wins!
      </div>
      <div style="display:flex; flex-direction:column; gap:8px;">
        ${sorted
          .map((p, idx) => {
            const holdsPink = p.hasPinkCow || p.id === pinkCowHolderId;
            const isMe = myPlayerId && p.id === myPlayerId;
            const miniCows = Array.from({ length: Math.min(p.cows, 12) }, () => cowTokenSvg(15)).join("");
            return `
              <div class="list-row ${isMe ? "secondary-tint" : holdsPink ? "tertiary-tint" : ""}">
                <span class="order-badge">${idx + 1}</span>
                <div style="flex:1; min-width:0;">
                  <div class="row-gap" style="gap:6px; flex-wrap:wrap;">
                    <span style="font-weight:750;">${escapeHtml(p.name)}</span>
                    ${isMe ? `<span class="pill primary" style="padding:2px 8px; font-size:11px;">You</span>` : ""}
                    ${holdsPink ? `<span class="pill pink-cow" style="padding:2px 8px; font-size:11px;">Pink Cow</span>` : ""}
                  </div>
                  <div class="cow-token-row" style="margin-top:4px;">
                    ${miniCows || `<span class="muted-text" style="font-size:12px;">No cows yet</span>`}
                  </div>
                </div>
                <span class="pill ${p.cows >= winTargetCows && !holdsPink ? "secondary" : ""}" style="font-weight:800;">
                  ${p.cows} / ${winTargetCows}
                </span>
              </div>
            `;
          })
          .join("")}
      </div>
    `,
    actionsHtml: `<button type="button" class="btn btn-primary full" id="hm-standings-close">Back to Game</button>`,
    onMount: () => {
      document.getElementById("hm-standings-close")?.addEventListener("click", closeModal);
    }
  });
}

export function renderHerdGroupCardsHtml({
  groups,
  evaluation,
  selectedMergeGroupId = null,
  canEdit = false,
  mergeAttr = "data-hm-merge-grp",
  splitAttr = "data-hm-split"
}) {
  return (groups ?? [])
    .map((grp) => {
      const isWinner = evaluation?.winningGroupId === grp.groupId;
      const isSolo = grp.members.length === 1;
      const isPinkTarget =
        isSolo && evaluation?.pinkCowRecipientId === grp.members[0]?.playerId;
      const isSelected = canEdit && selectedMergeGroupId === grp.groupId;
      const cardClass = [
        "herd-group-card",
        isWinner ? "winning" : isPinkTarget ? "solo-pink" : "",
        isSelected ? "merge-selected" : ""
      ]
        .filter(Boolean)
        .join(" ");

      const statusBadge = isWinner
        ? `<span class="pill secondary">+1 Cow Each (${grp.members.length})</span>`
        : isPinkTarget
        ? `<span class="pill pink-cow">Gets Pink Cow!</span>`
        : isSolo
        ? `<span class="pill">${evaluation?.soloAnswerPlayerIds?.length >= 2 ? "Safe Solo" : "Solo"}</span>`
        : `<span class="pill">${grp.members.length} matched</span>`;

      const mergeBtn = canEdit
        ? `<button type="button" class="btn btn-sm ${isSelected ? "btn-primary" : "btn-outline"}" ${mergeAttr}="${escapeHtml(grp.groupId)}">
            ${isSelected ? "Tap Another to Merge" : selectedMergeGroupId ? "Merge Here" : "Merge"}
          </button>`
        : "";

      const chipsHtml = grp.members
        .map((m) => {
          if (canEdit && grp.members.length > 1) {
            return `
              <button
                type="button"
                class="herd-member-chip"
                ${splitAttr}="${escapeHtml(grp.groupId)}|${escapeHtml(m.playerId)}"
                title="Tap to split ${escapeHtml(m.playerName)} out into a separate answer"
              >
                <span>${escapeHtml(m.playerName)}</span>
                <span class="muted-text" style="font-size:11px;">(${escapeHtml(m.rawAnswer)})</span>
                <span aria-hidden="true" style="opacity:0.65;">${svg.close}</span>
              </button>
            `;
          }
          return `
            <span class="herd-member-chip">
              <span>${escapeHtml(m.playerName)}</span>
              ${
                m.rawAnswer.trim().toLowerCase() !== grp.displayLabel.trim().toLowerCase()
                  ? `<span class="muted-text" style="font-size:11px;">(${escapeHtml(m.rawAnswer)})</span>`
                  : ""
              }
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

export function renderHerdEvaluationBannerHtml(evaluation, players = []) {
  if (!evaluation) return "";
  const lines = [];
  if (evaluation.winningGroupId && evaluation.winningLabel) {
    const names = (evaluation.cowWinnerIds ?? [])
      .map((id) => players.find((p) => p.id === id)?.name)
      .filter(Boolean)
      .join(", ");
    lines.push(
      `<strong>Herd Winner:</strong> "${escapeHtml(evaluation.winningLabel)}" → +1 Cow for ${escapeHtml(names || `${evaluation.cowWinnerIds.length} players`)}`
    );
  } else if (evaluation.isMajorityTie) {
    lines.push("<strong>Majority Tie!</strong> Two or more top groups tied, so <strong>0 Cows</strong> awarded.");
  } else if (evaluation.allUnique) {
    lines.push("<strong>Zero Matches!</strong> Every answer was unique — <strong>0 Cows</strong> awarded.");
  }

  if (evaluation.pinkCowRecipientId) {
    const recName = players.find((p) => p.id === evaluation.pinkCowRecipientId)?.name || "Someone";
    lines.push(
      `<strong>Pink Cow:</strong> ${escapeHtml(recName)} was the sole odd one out and ${evaluation.pinkCowChanged ? "receives" : "keeps"} the Silly Pink Cow!`
    );
  } else if ((evaluation.soloAnswerPlayerIds?.length ?? 0) >= 2) {
    lines.push("<strong>Pink Cow Safe:</strong> Multiple odd ones out — Pink Cow stays put.");
  } else {
    lines.push("<strong>Pink Cow Safe:</strong> No solo odd-one-out — Pink Cow stays put.");
  }

  return `
    <div class="card low" style="padding:12px 14px; gap:6px; font-size:13px;">
      ${lines.map((l) => `<div>${l}</div>`).join("")}
    </div>
  `;
}

export function renderHerdMentalityScreen(state) {
  const hm = state.herdMentality;
  const recent = state.persisted.recentPlayers ?? [];
  const playedSet = new Set(state.persisted.playedKeys);
  const herdPacks = state.allPacks.filter((p) => isPackForHerdMentality(p) && getPackItemCount(p) > 0);
  const selectedPool = extractHerdMentalityQuestions(state.allPacks, hm.selectedPackIds);

  if (hm.phase === "SETUP") {
    const count = hm.circlePlayers.length;
    const isOwnDevice = hm.playStyle === "OWN_DEVICE";
    const relayUrl = (
      state.room?.overrideRelayUrl ||
      state.persisted.roomConfig?.relayUrl ||
      DEFAULT_ROOM_RELAY_URL
    ).trim();
    const canStart = isOwnDevice
      ? (hm.hostNameInput || "").trim().length > 0 && selectedPool.length >= 1 && Boolean(relayUrl) && !state.room?.isConnecting
      : count >= HERD_MIN_PLAYERS && selectedPool.length >= 1;
    const quickNames = recent.filter(
      (r) => !hm.circlePlayers.some((p) => p.toLowerCase() === r.toLowerCase())
    );

    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="hm-back-hub" aria-label="Back to games hub">${svg.back}</button>
          ${badgeHerdMentality(true)}
          <div class="top-header-text">
            <h1>Herd Mentality</h1>
            <div class="subtitle">Think alike · First to ${HERD_DEFAULT_WIN_TARGET} Cows wins</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="herd_mentality" aria-label="How to play Herd Mentality">${svg.help}</button>
        </div>

        <div class="screen-scroll with-sticky-footer">
          <div class="card primary-tint">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Play Style</div>
              <button type="button" class="btn-text" id="hm-room-settings-btn" style="min-height:36px; padding:4px 8px;">${svg.settings} <span>Relay</span></button>
            </div>
            <div class="flow-row">
              <button type="button" class="chip ${isOwnDevice ? "selected-pink" : ""}" data-hm-play-style="OWN_DEVICE">${svg.qrCode} <span>Own-Device Room (QR)</span></button>
              <button type="button" class="chip ${!isOwnDevice ? "selected-pink" : ""}" data-hm-play-style="PASS_AND_PLAY">Pass &amp; Play (1 Phone)</button>
            </div>
            <div class="muted-text">
              ${
                isOwnDevice
                  ? "Everyone answers secretly on their own phone! Whoever gets stuck with the Pink Cow has it right on their screen and moos out loud."
                  : "Pass one device around the circle so each player enters a secret answer (100% offline)."
              }
            </div>
          </div>

          ${
            isOwnDevice
              ? `
            <div class="card">
              <div style="font-weight:750; font-size:17px;">Your Host Name (Plays in Herd)</div>
              <input id="hm-host-name" class="field" type="text" maxlength="24" placeholder="Enter your name" value="${escapeHtml(hm.hostNameInput)}" autocomplete="off" />
              <div class="row-between">
                <span class="muted-text">${relayUrl ? "Cloudflare relay ready" : "Configure Cloudflare Worker URL first"}</span>
                <button type="button" class="btn btn-outline btn-sm" id="hm-open-relay-modal">${relayUrl ? "Edit Relay" : "Set Relay URL"}</button>
              </div>
            </div>
          `
              : `
            <div class="card">
              <div class="row-between">
                <div style="font-weight:750; font-size:17px;">Players (3–20)</div>
                <span class="pill pink-cow">${count} players</span>
              </div>
              <div class="muted-text">Match the majority answer to earn +1 Cow. First to ${HERD_DEFAULT_WIN_TARGET} Cows without the Pink Cow wins!</div>
              ${
                count === 0 && recent.length >= HERD_MIN_PLAYERS
                  ? `<button type="button" class="btn btn-outline btn-sm" id="hm-load-all-recent">${svg.groups} <span>Use Recent Circle (${recent.length} players)</span></button>`
                  : ""
              }
              <div class="input-row">
                <input id="hm-player-input" class="field" type="text" placeholder="Enter player name" value="${escapeHtml(hm.playerNameInput)}" autocomplete="off" />
                <button type="button" class="btn btn-pink-cow" id="hm-add-player">${svg.add} <span>Add</span></button>
              </div>
              ${hm.inputError ? `<div class="error-text">${escapeHtml(hm.inputError)}</div>` : ""}

              ${renderQuickAddRecentSection({
                quickNames,
                gamePrefix: "hm",
                accentColorVar: "#E94E87"
              })}

              ${
                count > 0
                  ? `
                <div style="display:flex; flex-direction:column; gap:8px;">
                  <div class="row-between">
                    <span class="muted-text">Circle order</span>
                    <button type="button" class="btn-text" id="hm-clear-players" style="padding:2px 6px; min-height:32px; color:#E94E87;">Clear</button>
                  </div>
                  ${hm.circlePlayers
                    .map(
                      (name, idx) => `
                    <div class="list-row">
                      <span class="order-badge">${idx + 1}</span>
                      <span style="flex:1; font-weight:650;">${escapeHtml(name)}</span>
                      <button type="button" class="icon-btn" data-hm-up="${idx}" ${idx === 0 ? "disabled" : ""} aria-label="Move up">${svg.up}</button>
                      <button type="button" class="icon-btn" data-hm-down="${idx}" ${idx === count - 1 ? "disabled" : ""} aria-label="Move down">${svg.down}</button>
                      <button type="button" class="icon-btn" data-hm-del="${idx}" aria-label="Remove">${svg.close}</button>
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
              <div style="font-weight:750; font-size:17px;">Question Packs</div>
              <span class="pill pink-cow">${selectedPool.length} prompts</span>
            </div>
            <div class="muted-text">Unplayed questions appear first &amp; sync weekly from GitHub.</div>
            <div style="display:flex; flex-direction:column; gap:8px;">
              ${herdPacks
                .map((pack) => {
                  const checked = hm.selectedPackIds.has(pack.id);
                  const total = getPackItemCount(pack);
                  const fresh = getPackUnplayedCount(pack, playedSet);
                  return `
                    <button type="button" class="list-row clickable ${checked ? "highlight" : ""}" data-hm-pack="${escapeHtml(pack.id)}">
                      <span style="display:inline-flex; color:${checked ? "var(--primary)" : "var(--muted)"};">${checked ? svg.checkCircle : svg.circle}</span>
                      <div style="flex:1; min-width:0;">
                        <div style="font-weight:700;">${escapeHtml(pack.title)}</div>
                        <div class="muted-text">${escapeHtml(pack.description)}</div>
                      </div>
                      <span class="pill ${fresh > 0 ? "pink-cow" : ""}">${fresh}/${total} fresh</span>
                    </button>
                  `;
                })
                .join("")}
            </div>
          </div>

          <div class="card low">
            ${renderPinkCowSoundSettingsRow({
              mooEnabled: state.persisted.roomConfig?.mooEnabled !== false,
              mooStyle: state.persisted.roomConfig?.mooStyle || "mixed"
            })}
          </div>
        </div>

        <div class="sticky-footer">
          ${
            !canStart
              ? `<div class="muted-text">${
                  isOwnDevice
                    ? !relayUrl
                      ? "Set your Cloudflare Worker URL in Relay Settings to open a QR room."
                      : !(hm.hostNameInput || "").trim()
                      ? "Enter your Host name to open the room."
                      : "Select at least one Herd Mentality question pack."
                    : count < HERD_MIN_PLAYERS
                    ? `Add at least ${HERD_MIN_PLAYERS} players to start.`
                    : "Select at least one Herd Mentality question pack."
                }</div>`
              : ""
          }
          ${
            isOwnDevice
              ? `<button type="button" class="btn btn-pink-cow full" id="hm-open-qr-room" ${canStart ? "" : "disabled"}>
                  ${svg.qrCode} <span>${state.room?.isConnecting ? "Creating Room..." : "Open QR Room"}</span>
                </button>`
              : `<button type="button" class="btn btn-pink-cow full" id="hm-start-game" ${canStart ? "" : "disabled"}>
                  ${svg.play} <span>Start Game</span>
                </button>`
          }
        </div>
      </div>
    `;
  }

  // Shared Pass & Play helpers
  const sortedLeaders = [...hm.players].sort((a, b) => b.cows - a.cows || a.circleIndex - b.circleIndex);
  const topLeader = sortedLeaders[0];
  const pinkHolder = hm.players.find((p) => p.id === hm.pinkCowHolderId) || null;
  const mooEnabled = state.persisted.roomConfig?.mooEnabled !== false;
  const mooStyle = normalizeMooStyle(state.persisted.roomConfig?.mooStyle);

  const activeHeader = (subtitle) => `
    <div class="top-header">
      <button type="button" class="icon-btn" id="hm-exit-game" aria-label="Leave Herd Mentality">${svg.back}</button>
      ${badgeHerdMentality(true)}
      <div class="top-header-text">
        <h1>Herd Mentality · Round ${hm.roundNumber}</h1>
        <div class="subtitle">${escapeHtml(subtitle)}</div>
      </div>
      <button type="button" class="icon-btn" data-open-guide="herd_mentality" aria-label="Rules">${svg.help}</button>
    </div>
  `;

  if (hm.phase === "PASS_HANDOFF") {
    const activePlayer = hm.players[hm.handoffIndex];
    const isThisPlayerPink = activePlayer?.id === hm.pinkCowHolderId;
    return `
      <div class="screen-frame">
        ${activeHeader(`Answer ${hm.handoffIndex + 1} of ${hm.players.length}`)}
        <div class="screen-scroll with-sticky-footer">
          ${renderCowStackHud({
            myCows: activePlayer?.cows ?? 0,
            winTargetCows: hm.winTargetCows,
            hasPinkCow: isThisPlayerPink,
            playerLabel: `${activePlayer?.name ?? "Player"}'s Cows`,
            leaderName: topLeader?.name ?? "",
            leaderCows: topLeader?.cows ?? 0
          })}
          ${renderPinkCowStatusBanner({
            isMePinkCowHolder: Boolean(pinkHolder),
            pinkCowHolderName: pinkHolder?.name ?? "",
            isMooing: hm.isMooing,
            mooEnabled,
            mooStyle,
            isPassAndPlay: true
          })}
          <div class="card primary-tint" style="text-align:center; align-items:center; padding:26px 18px;">
            <span class="pill">${escapeHtml(hm.currentCard?.category ?? "Herd Mentality")}</span>
            <div style="font-size:21px; font-weight:850; line-height:1.3;">"${escapeHtml(hm.currentCard?.question ?? "")}"</div>
            <div class="divider"></div>
            <div style="font-size:22px; font-weight:850;">Pass Phone to ${escapeHtml(activePlayer?.name ?? "")}</div>
            <div class="muted-text">Think like the herd and type your secret answer privately!</div>
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-pink-cow full" id="hm-pass-ready">
            ${svg.lock} <span>I'm ${escapeHtml(activePlayer?.name ?? "")} — Enter My Answer</span>
          </button>
        </div>
      </div>
    `;
  }

  if (hm.phase === "PASS_INPUT") {
    const activePlayer = hm.players[hm.handoffIndex];
    const cleanLen = (hm.answerDraft || "").trim().length;
    return `
      <div class="screen-frame">
        ${activeHeader(`${activePlayer?.name ?? ""}'s Secret Answer`)}
        <div class="screen-scroll with-sticky-footer">
          ${renderCowStackHud({
            myCows: activePlayer?.cows ?? 0,
            winTargetCows: hm.winTargetCows,
            hasPinkCow: activePlayer?.id === hm.pinkCowHolderId,
            playerLabel: `${activePlayer?.name ?? ""}'s Cows`,
            leaderName: topLeader?.name ?? "",
            leaderCows: topLeader?.cows ?? 0
          })}
          <div class="card primary-tint">
            <span class="pill">${escapeHtml(hm.currentCard?.category ?? "Herd Mentality")}</span>
            <div style="font-size:20px; font-weight:800; line-height:1.3;">${escapeHtml(hm.currentCard?.question ?? "")}</div>
          </div>
          <div class="card">
            <label class="field-label" for="hm-answer-input">Your Secret Answer (${cleanLen}/${HERD_MAX_ANSWER_LEN})</label>
            <input
              id="hm-answer-input"
              class="field"
              type="text"
              maxlength="${HERD_MAX_ANSWER_LEN}"
              placeholder="Write what most people will say..."
              value="${escapeHtml(hm.answerDraft)}"
              autocomplete="off"
            />
            <div class="muted-text">Keep it short — matches like "Fries" and "French fries" auto-group!</div>
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-pink-cow full" id="hm-submit-pass-answer" ${cleanLen > 0 ? "" : "disabled"}>
            ${svg.check} <span>Lock In Answer</span>
          </button>
        </div>
      </div>
    `;
  }

  if (hm.phase === "REVIEW_ANSWERS") {
    const liveEval = evaluateHerdRound({
      groups: hm.answerGroups,
      currentPinkCowHolderId: hm.pinkCowHolderId,
      players: hm.players,
      winTargetCows: hm.winTargetCows
    });

    return `
      <div class="screen-frame">
        ${activeHeader("Group Answers & Award Cows")}
        <div class="screen-scroll with-sticky-footer">
          ${renderCowStackHud({
            myCows: topLeader?.cows ?? 0,
            winTargetCows: hm.winTargetCows,
            hasPinkCow: false,
            playerLabel: "Herd Standings",
            leaderName: topLeader?.name ?? "",
            leaderCows: topLeader?.cows ?? 0
          })}
          ${renderPinkCowStatusBanner({
            isMePinkCowHolder: Boolean(pinkHolder),
            pinkCowHolderName: pinkHolder?.name ?? "",
            isMooing: hm.isMooing,
            mooEnabled,
            mooStyle,
            isPassAndPlay: true
          })}
          <div class="card low" style="padding:12px 14px;">
            <div style="font-weight:750; font-size:15px;">"${escapeHtml(hm.currentCard?.question ?? "")}"</div>
            <div class="muted-text">Close answers auto-matched. Tap <strong>Merge</strong> on two cards to combine them, or tap any name chip to split it out.</div>
          </div>
          ${renderHerdEvaluationBannerHtml(liveEval, hm.players)}
          <div style="display:flex; flex-direction:column; gap:10px;">
            ${renderHerdGroupCardsHtml({
              groups: hm.answerGroups,
              evaluation: liveEval,
              selectedMergeGroupId: hm.selectedMergeGroupId,
              canEdit: true,
              mergeAttr: "data-hm-merge-grp",
              splitAttr: "data-hm-split"
            })}
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-pink-cow full" id="hm-confirm-round">
            ${svg.check} <span>Confirm Round &amp; Award Cows</span>
          </button>
        </div>
      </div>
    `;
  }

  if (hm.phase === "ROUND_RESULTS" && hm.lastRoundResult) {
    const res = hm.lastRoundResult;
    return `
      <div class="screen-frame">
        ${activeHeader(`Round ${res.roundNumber} Results`)}
        <div class="screen-scroll with-sticky-footer">
          ${renderCowStackHud({
            myCows: topLeader?.cows ?? 0,
            winTargetCows: hm.winTargetCows,
            hasPinkCow: false,
            playerLabel: "Herd Standings",
            leaderName: topLeader?.name ?? "",
            leaderCows: topLeader?.cows ?? 0
          })}
          ${renderPinkCowStatusBanner({
            isMePinkCowHolder: Boolean(pinkHolder),
            pinkCowHolderName: pinkHolder?.name ?? "",
            isMooing: hm.isMooing,
            mooEnabled,
            mooStyle,
            isPassAndPlay: true
          })}
          ${
            res.tiebreakerTriggered
              ? `<div class="card tertiary-tint" style="padding:12px 14px;">
                  <div style="font-weight:800;">Tiebreaker Sudden Death!</div>
                  <div class="muted-text">Multiple Pink-Cow-free players tied at the top — goal raised to <strong>${res.winTargetAfter} Cows</strong>!</div>
                </div>`
              : ""
          }
          ${renderHerdEvaluationBannerHtml(res, hm.players)}
          <div style="display:flex; flex-direction:column; gap:10px;">
            ${renderHerdGroupCardsHtml({
              groups: hm.answerGroups,
              evaluation: res,
              canEdit: false
            })}
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-pink-cow full" id="hm-next-round">
            <span>Next Question</span> ${svg.forward}
          </button>
        </div>
      </div>
    `;
  }

  // GAME_OVER
  const winner = hm.players.find((p) => p.id === hm.winnerPlayerId) ?? topLeader;
  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="hm-over-setup" aria-label="Back to setup">${svg.back}</button>
        ${badgeHerdMentality(true)}
        <div class="top-header-text">
          <h1>Herd Champion!</h1>
          <div class="subtitle">${hm.history.length} rounds · Goal ${hm.winTargetCows} Cows</div>
        </div>
        <button type="button" class="icon-btn" data-open-guide="herd_mentality" aria-label="Rules">${svg.help}</button>
      </div>
      <div class="screen-scroll with-sticky-footer">
        <div class="card secondary-tint" style="text-align:center; align-items:center; padding:24px;">
          <div style="color:var(--secondary);">${svg.trophy}</div>
          <span class="pill secondary">${winner?.cows ?? 0} Cows · Pink-Cow-Free!</span>
          <div style="font-size:26px; font-weight:900;">${escapeHtml(winner?.name ?? "Winner")} Wins!</div>
        </div>
        <div style="display:flex; flex-direction:column; gap:8px;">
          ${sortedLeaders
            .map((p, idx) => {
              const holdsPink = p.id === hm.pinkCowHolderId;
              return `
                <div class="list-row ${p.id === winner?.id ? "secondary-tint" : holdsPink ? "tertiary-tint" : ""}">
                  <span class="order-badge">${idx + 1}</span>
                  <div style="flex:1;">
                    <div class="row-gap" style="gap:6px;">
                      <span style="font-weight:750;">${escapeHtml(p.name)}</span>
                      ${holdsPink ? `<span class="pill pink-cow">Pink Cow</span>` : ""}
                    </div>
                    <div class="muted-text">${p.roundsWon} rounds matched · ${p.pinkCowPickups} Pink Cow pickups</div>
                  </div>
                  <span class="pill ${p.id === winner?.id ? "secondary" : ""}">${p.cows} Cows</span>
                </div>
              `;
            })
            .join("")}
        </div>
      </div>
      <div class="sticky-footer">
        <div class="sticky-footer-row">
          <button type="button" class="btn btn-outline" id="hm-edit-setup">Edit Setup</button>
          <button type="button" class="btn btn-outline" id="hm-all-games">All Games</button>
          <button type="button" class="btn btn-pink-cow flex-1" id="hm-play-again">${svg.play} <span>Play Again</span></button>
        </div>
      </div>
    </div>
  `;
}

export function bindHerdMentalityEvents(container, state, actions) {
  const hm = state.herdMentality;

  document.getElementById("hm-back-hub")?.addEventListener("click", () => actions.navigate("home"));
  document.getElementById("hm-exit-game")?.addEventListener("click", () => {
    showConfirmModal({
      title: "Leave Herd Mentality?",
      body: "Returning to Setup will reset cow stacks and the Pink Cow.",
      confirmLabel: "End Game",
      onConfirm: () => actions.hmResetToSetup()
    });
  });

  if (hm.phase === "SETUP") {
    container.querySelectorAll("[data-hm-play-style]").forEach((btn) => {
      btn.addEventListener("click", () => actions.hmSetPlayStyle(btn.getAttribute("data-hm-play-style")));
    });
    document.getElementById("hm-room-settings-btn")?.addEventListener("click", () => actions.roomOpenRelaySettings());
    document.getElementById("hm-open-relay-modal")?.addEventListener("click", () => actions.roomOpenRelaySettings());

    const hostInput = document.getElementById("hm-host-name");
    hostInput?.addEventListener("input", (e) => {
      hm.hostNameInput = e.target.value;
      const openBtn = document.getElementById("hm-open-qr-room");
      if (openBtn) {
        const relayUrl = (
          state.room?.overrideRelayUrl ||
          state.persisted.roomConfig?.relayUrl ||
          DEFAULT_ROOM_RELAY_URL
        ).trim();
        openBtn.disabled = !hm.hostNameInput.trim() || !relayUrl || Boolean(state.room?.isConnecting);
      }
    });
    document.getElementById("hm-open-qr-room")?.addEventListener("click", () => actions.hmOpenQrRoom());

    const input = document.getElementById("hm-player-input");
    input?.addEventListener("input", (e) => actions.hmSetPlayerInput(e.target.value));
    input?.addEventListener("keydown", (e) => {
      if (e.key === "Enter") {
        e.preventDefault();
        actions.hmAddPlayerFromInput();
      }
    });
    document.getElementById("hm-add-player")?.addEventListener("click", () => actions.hmAddPlayerFromInput());
    document.getElementById("hm-load-all-recent")?.addEventListener("click", () => actions.hmLoadAllRecent());
    bindQuickAddRecentEvents(container, {
      gamePrefix: "hm",
      onAdd: (name) => actions.hmAddPlayer(name),
      actions
    });
    container.querySelectorAll("[data-hm-up]").forEach((btn) => {
      btn.addEventListener("click", () => actions.hmMovePlayer(Number(btn.getAttribute("data-hm-up")), -1));
    });
    container.querySelectorAll("[data-hm-down]").forEach((btn) => {
      btn.addEventListener("click", () => actions.hmMovePlayer(Number(btn.getAttribute("data-hm-down")), 1));
    });
    container.querySelectorAll("[data-hm-del]").forEach((btn) => {
      btn.addEventListener("click", () => actions.hmRemovePlayer(Number(btn.getAttribute("data-hm-del"))));
    });
    document.getElementById("hm-clear-players")?.addEventListener("click", () => actions.hmClearPlayers());
    container.querySelectorAll("[data-hm-pack]").forEach((btn) => {
      btn.addEventListener("click", () => actions.hmTogglePack(btn.getAttribute("data-hm-pack")));
    });
    container.querySelectorAll("[data-hm-moo-toggle]").forEach((btn) => {
      btn.addEventListener("click", () => actions.roomToggleMoo());
    });
    container.querySelectorAll("[data-hm-moo-style]").forEach((btn) => {
      btn.addEventListener("click", () =>
        actions.roomSetMooStyle(btn.getAttribute("data-hm-moo-style"))
      );
    });
    document.getElementById("hm-start-game")?.addEventListener("click", () => actions.hmStartGame());
    return;
  }

  document.getElementById("hm-open-standings-btn")?.addEventListener("click", () => {
    showHerdStandingsModal({
      players: hm.players,
      winTargetCows: hm.winTargetCows,
      pinkCowHolderId: hm.pinkCowHolderId
    });
  });
  document.getElementById("hm-tap-cow-btn")?.addEventListener("click", () => actions.hmTriggerManualMoo());
  document.getElementById("hm-toggle-moo-btn")?.addEventListener("click", () => actions.roomToggleMoo());
  container.querySelectorAll("[data-hm-moo-style]").forEach((btn) => {
    btn.addEventListener("click", () =>
      actions.roomSetMooStyle(btn.getAttribute("data-hm-moo-style"))
    );
  });

  if (hm.phase === "PASS_HANDOFF") {
    document.getElementById("hm-pass-ready")?.addEventListener("click", () => actions.hmOpenPassInput());
  }

  if (hm.phase === "PASS_INPUT") {
    const ansInput = document.getElementById("hm-answer-input");
    ansInput?.addEventListener("input", (e) => {
      actions.hmSetAnswerDraft(e.target.value);
      const submitBtn = document.getElementById("hm-submit-pass-answer");
      if (submitBtn) submitBtn.disabled = !e.target.value.trim();
    });
    ansInput?.addEventListener("keydown", (e) => {
      if (e.key === "Enter" && state.herdMentality.answerDraft.trim()) {
        e.preventDefault();
        actions.hmSubmitPassAnswer();
      }
    });
    document.getElementById("hm-submit-pass-answer")?.addEventListener("click", () => actions.hmSubmitPassAnswer());
  }

  if (hm.phase === "REVIEW_ANSWERS") {
    container.querySelectorAll("[data-hm-merge-grp]").forEach((btn) => {
      btn.addEventListener("click", () => actions.hmSelectMergeGroup(btn.getAttribute("data-hm-merge-grp")));
    });
    container.querySelectorAll("[data-hm-split]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const raw = btn.getAttribute("data-hm-split") || "";
        const [groupId, playerId] = raw.split("|");
        if (groupId && playerId) actions.hmSplitGroupMember(groupId, playerId);
      });
    });
    document.getElementById("hm-confirm-round")?.addEventListener("click", () => actions.hmConfirmRound());
  }

  if (hm.phase === "ROUND_RESULTS") {
    document.getElementById("hm-next-round")?.addEventListener("click", () => actions.hmNextRound());
  }

  if (hm.phase === "GAME_OVER") {
    document.getElementById("hm-over-setup")?.addEventListener("click", () => actions.hmResetToSetup());
    document.getElementById("hm-edit-setup")?.addEventListener("click", () => actions.hmResetToSetup());
    document.getElementById("hm-all-games")?.addEventListener("click", () => {
      actions.hmResetToSetup();
      actions.navigate("home");
    });
    document.getElementById("hm-play-again")?.addEventListener("click", () => actions.hmStartGame());
  }
}
