import { badgeImposter, susSpySvg, svg } from "../icons.js";
import {
  GameMode,
  getPackItemCount,
  getPackUnplayedCount,
  getSpeakingOrder,
  getTurnPositionFor,
  isPackForImposter
} from "../logic.js";
import { DEFAULT_ROOM_RELAY_URL } from "../room-client.js";
import {
  attachHoldToReveal,
  bindQuickAddRecentEvents,
  escapeHtml,
  renderQuickAddRecentSection,
  showConfirmModal
} from "./components.js";

export function renderImposterScreen(state) {
  const imp = state.imposter;
  const recent = state.persisted.recentPlayers ?? [];
  const playedSet = new Set(state.persisted.playedKeys);
  const availablePacks = state.allPacks.filter(isPackForImposter);

  if (imp.phase === "SETUP") {
    const modePacks = availablePacks.filter((p) => p.mode === imp.selectedMode && getPackItemCount(p) > 0);
    const selectedIds = imp.selectedMode === GameMode.WORDS ? imp.selectedWordPackIds : imp.selectedQuestionPackIds;
    const totalPrompts = modePacks.filter((p) => selectedIds.has(p.id)).reduce((sum, p) => sum + getPackItemCount(p), 0);
    const isOwnDevice = imp.playStyle === "OWN_DEVICE";
    const relayUrl = (
      state.room?.overrideRelayUrl ||
      state.persisted.roomConfig?.relayUrl ||
      DEFAULT_ROOM_RELAY_URL
    ).trim();
    const canStart = isOwnDevice
      ? (imp.hostNameInput || "").trim().length > 0 && totalPrompts > 0 && Boolean(relayUrl) && !state.room?.isConnecting
      : imp.circlePlayers.length >= 3 && totalPrompts > 0;
    const quickNames = recent.filter((r) => !imp.circlePlayers.some((p) => p.toLowerCase() === r.toLowerCase()));
    const maxImposters = isOwnDevice ? 3 : Math.max(1, imp.circlePlayers.length);

    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="imp-back-hub" aria-label="Back to games hub">${svg.back}</button>
          ${badgeImposter(true)}
          <div class="top-header-text">
            <h1>Imposter</h1>
            <div class="subtitle">Social deduction · Words &amp; Questions</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="imposter" aria-label="How to play Imposter">${svg.help}</button>
        </div>

        <div class="screen-scroll with-sticky-footer">
          <div class="card primary-tint">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Play Style</div>
              <button type="button" class="btn-text" id="imp-room-settings-btn" style="min-height:36px; padding:4px 8px; color:var(--primary);">${svg.settings} <span>Relay</span></button>
            </div>
            <div class="flow-row">
              <button type="button" class="chip ${isOwnDevice ? "selected" : ""}" data-imp-play-style="OWN_DEVICE">${svg.qrCode} <span>Own-Device Room (QR)</span></button>
              <button type="button" class="chip ${!isOwnDevice ? "selected" : ""}" data-imp-play-style="PASS_AND_PLAY">Pass &amp; Play (1 Phone)</button>
            </div>
            <div class="muted-text">
              ${
                isOwnDevice
                  ? "Host opens a QR room &amp; plays in the circle too—every phone gets its own secret word or private question."
                  : "Pass one device around the circle (works 100% offline)."
              }
            </div>
          </div>

          ${
            isOwnDevice
              ? `
            <div class="card">
              <div style="font-weight:750; font-size:17px;">Your Host Name (Plays in Circle)</div>
              <input id="imp-host-name" class="field" type="text" maxlength="24" placeholder="Enter your name" value="${escapeHtml(imp.hostNameInput)}" autocomplete="off" />
              <div class="row-between">
                <span class="muted-text">${relayUrl ? "Cloudflare relay ready" : "Configure Cloudflare Worker URL first"}</span>
                <button type="button" class="btn btn-outline btn-sm" id="imp-open-relay-modal">${relayUrl ? "Edit Relay" : "Set Relay URL"}</button>
              </div>
            </div>
          `
              : `
          <div class="card">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Players (Circle Order)</div>
              <span class="pill primary">${imp.circlePlayers.length} players</span>
            </div>
            <div class="muted-text">Enter players in the order they sit around the circle.</div>
            ${
              imp.circlePlayers.length === 0 && recent.length >= 3
                ? `<button type="button" class="btn btn-outline btn-sm" id="imp-load-all-recent">${svg.groups} <span>Use Recent Circle (${recent.length} players)</span></button>`
                : ""
            }
            <div class="input-row">
              <input id="imp-player-input" class="field" type="text" placeholder="Enter player name" value="${escapeHtml(imp.playerNameInput)}" autocomplete="off" />
              <button type="button" class="btn btn-primary" id="imp-add-player">${svg.add} <span>Add</span></button>
            </div>
            ${imp.inputError ? `<div class="error-text">${escapeHtml(imp.inputError)}</div>` : ""}

            ${renderQuickAddRecentSection({
              quickNames,
              gamePrefix: "imp",
              accentColorVar: "var(--primary)"
            })}

            ${
              imp.circlePlayers.length
                ? `
              <div style="display:flex; flex-direction:column; gap:8px;">
                <div class="row-between">
                  <span class="muted-text">Seating order</span>
                  <button type="button" class="btn-text" id="imp-clear-players" style="padding:2px 6px; min-height:32px;">Clear</button>
                </div>
                ${imp.circlePlayers
                  .map(
                    (name, idx) => `
                  <div class="list-row">
                    <span class="order-badge">${idx + 1}</span>
                    <span style="flex:1; font-weight:650;">${escapeHtml(name)}</span>
                    <button type="button" class="icon-btn" data-imp-up="${idx}" ${idx === 0 ? "disabled" : ""} aria-label="Move up">${svg.up}</button>
                    <button type="button" class="icon-btn" data-imp-down="${idx}" ${idx === imp.circlePlayers.length - 1 ? "disabled" : ""} aria-label="Move down">${svg.down}</button>
                    <button type="button" class="icon-btn" data-imp-del="${idx}" aria-label="Remove">${svg.close}</button>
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
              <div>
                <div style="font-weight:750; font-size:17px;">Imposters</div>
                <div class="muted-text">${
                  imp.isRandomImposterCount
                    ? "Surprise count picked randomly each round (0 to 2)"
                    : imp.imposterCount === 0
                    ? "Sneaky 0-imposter round!"
                    : "Randomly picked in secret"
                }</div>
              </div>
              <div class="row-gap">
                <button type="button" class="btn btn-outline btn-sm" id="imp-dec-imposters" ${imp.isRandomImposterCount || imp.imposterCount <= 0 ? "disabled" : ""}>−</button>
                <span style="min-width:26px; text-align:center; font-weight:800; font-size:18px;">${imp.isRandomImposterCount ? "?" : imp.imposterCount}</span>
                <button type="button" class="btn btn-outline btn-sm" id="imp-inc-imposters" ${imp.isRandomImposterCount || imp.imposterCount >= maxImposters ? "disabled" : ""}>+</button>
              </div>
            </div>
            <div class="flow-row">
              <button type="button" class="chip ${imp.isRandomImposterCount ? "selected" : ""}" id="imp-random-count">
                ${svg.shuffle} <span>Random Imposter Count</span>
              </button>
            </div>
          </div>

          <div class="card">
            <div style="font-weight:750; font-size:17px;">Game Mode</div>
            <div class="flow-row">
              <button type="button" class="chip ${imp.selectedMode === GameMode.WORDS ? "selected" : ""}" data-imp-mode="WORDS">Words (Secret Word + Category)</button>
              <button type="button" class="chip ${imp.selectedMode === GameMode.QUESTIONS ? "selected" : ""}" data-imp-mode="QUESTIONS">Questions (Private Answers)</button>
            </div>
          </div>

          <div class="card">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Choose Packs</div>
              <div class="row-gap">
                <button type="button" class="btn-text" id="imp-select-all-packs" style="padding:2px 6px; min-height:32px;">All</button>
                <button type="button" class="btn-text" id="imp-clear-packs" style="padding:2px 6px; min-height:32px;">None</button>
              </div>
            </div>
            <div class="flow-row">
              ${modePacks
                .map((pack) => {
                  const selected = selectedIds.has(pack.id);
                  const total = getPackItemCount(pack);
                  const unplayed = getPackUnplayedCount(pack, playedSet);
                  return `<button type="button" class="chip ${selected ? "selected" : ""}" data-imp-pack="${escapeHtml(pack.id)}">${selected ? svg.check : ""} ${escapeHtml(pack.title)} (${unplayed}/${total} fresh)</button>`;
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
                      : !(imp.hostNameInput || "").trim()
                      ? "Enter your Host name to open the room."
                      : "Select at least 1 pack."
                    : imp.circlePlayers.length < 3
                    ? "Add at least 3 players to start."
                    : "Select at least 1 pack."
                }</div>`
              : ""
          }
          ${
            isOwnDevice
              ? `<button type="button" class="btn btn-primary full" id="imp-open-qr-room" ${canStart ? "" : "disabled"}>
                  ${svg.qrCode} <span>${state.room?.isConnecting ? "Creating Room..." : "Open QR Room"}</span>
                </button>`
              : `<button type="button" class="btn btn-primary full" id="imp-start-round" ${canStart ? "" : "disabled"}>
                  ${svg.play} <span>Start Round (${totalPrompts} prompts)</span>
                </button>`
          }
        </div>
      </div>
    `;
  }

  if (imp.phase === "PASS_AND_REVEAL") {
    const allViewed = imp.players.every((p) => p.hasViewedRole);
    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="imp-exit-round" aria-label="End round">${svg.back}</button>
          ${badgeImposter(true)}
          <div class="top-header-text">
            <h1>Pass the Phone</h1>
            <div class="subtitle">Tap your name, then press &amp; hold to peek</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="imposter" aria-label="How to play Imposter">${svg.help}</button>
        </div>
        <div class="screen-scroll with-sticky-footer">
          <button type="button" class="btn btn-outline full" id="imp-skip-prompt">${svg.skipNext} <span>${imp.mode === GameMode.QUESTIONS ? "Skip Question (New Question)" : "Skip Word (New Word)"}</span></button>
          <div class="card low">
            <div class="row-between">
              <span class="pill primary">${imp.mode === GameMode.WORDS ? "Words Mode" : "Questions Mode"}</span>
              <span class="pill">${escapeHtml(imp.selectedPrompt?.packTitle ?? "")}</span>
            </div>
            <div class="muted-text">Checked ${imp.players.filter((p) => p.hasViewedRole).length} of ${imp.players.length} players.</div>
          </div>

          <div style="display:flex; flex-direction:column; gap:10px;">
            ${imp.players
              .map(
                (player, idx) => `
              <div class="list-row card ${player.hasViewedRole ? "low" : ""}" style="flex-direction:row; padding:8px 12px; gap:8px; align-items:center;">
                <button type="button" class="btn-text" style="flex:1; display:flex; flex-direction:row; align-items:center; gap:10px; justify-content:flex-start; padding:6px 4px; min-height:48px;" data-imp-reveal="${escapeHtml(player.id)}">
                  <span class="order-badge">${idx + 1}</span>
                  <span style="flex:1; font-weight:700; text-align:left; font-size:16px; color:var(--on-surface);">${escapeHtml(player.name)}</span>
                  <span class="pill ${player.skippedThisRound ? "" : player.hasViewedRole ? "secondary" : "primary"}">${player.skippedThisRound ? "Skipped" : player.hasViewedRole ? "Checked" : "Ready"}</span>
                </button>
                ${
                  !player.hasViewedRole
                    ? `<button type="button" class="btn btn-outline btn-sm" style="min-height:44px;" data-imp-skip="${escapeHtml(player.id)}">${svg.skipNext} <span>Skip</span></button>`
                    : ""
                }
              </div>
            `
              )
              .join("")}
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-primary full" id="imp-to-discussion" ${allViewed ? "" : "disabled"}>
            <span>Everyone Checked — Show Order</span> ${svg.forward}
          </button>
        </div>
      </div>
    `;
  }

  if (imp.phase === "HOLD_REVEAL") {
    const player = imp.players.find((p) => p.id === imp.activeRevealPlayerId);
    const prompt = imp.selectedPrompt;
    if (!player || !prompt) return "";
    const unlocked = imp.revealUnlocked;

    let unlockedHtml = "";
    if (unlocked) {
      if (prompt.type === GameMode.WORDS) {
        unlockedHtml = player.isImposter
          ? `
            <div class="card tertiary-tint" style="text-align:center; align-items:center; padding:24px; gap:12px;">
              <span class="pill tertiary-solid">IMPOSTER</span>
              <div style="font-size:20px; font-weight:800;">Blend in carefully!</div>
              <div style="width:100%; background:var(--surface); border:2px solid var(--tertiary); border-radius:16px; padding:14px 16px;">
                <div style="font-size:12px; font-weight:800; letter-spacing:0.06em; text-transform:uppercase; color:var(--tertiary);">Category Hint</div>
                <div style="font-size:32px; font-weight:900; line-height:1.15; color:var(--on-surface); margin-top:4px;">${escapeHtml(prompt.category)}</div>
              </div>
            </div>
          `
          : `
            <div class="card primary-tint" style="text-align:center; align-items:center; padding:24px; gap:12px;">
              <span class="pill primary">CREW MEMBER</span>
              <div style="background:var(--surface); border:1.5px solid var(--primary); border-radius:12px; padding:6px 14px; font-size:18px; font-weight:800; color:var(--on-surface);">Category: ${escapeHtml(prompt.category)}</div>
              <div class="muted-text" style="margin-top:4px;">Secret Word</div>
              <div style="font-size:32px; font-weight:900; color:var(--primary);">${escapeHtml(prompt.word)}</div>
            </div>
          `;
      } else {
        const questionText = player.isImposter ? prompt.imposterQuestion : prompt.mainQuestion;
        unlockedHtml = `
          <div class="card primary-tint" style="padding:20px;">
            <span class="pill primary">Your Question · ${escapeHtml(prompt.category)}</span>
            <div style="font-size:20px; font-weight:750; line-height:1.3;">${escapeHtml(questionText)}</div>
            <label class="field-label" for="imp-answer-input" style="margin-top:8px;">Type your private answer (optional or read aloud):</label>
            <input id="imp-answer-input" class="field" type="text" placeholder="Your short answer" value="${escapeHtml(imp.revealAnswerDraft)}" autocomplete="off" />
          </div>
        `;
      }
    }

    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="imp-reveal-back" aria-label="Back without marking">${svg.back}</button>
          <div class="top-header-text">
            <h1>${escapeHtml(player.name)}</h1>
            <div class="subtitle">Keep the screen angled away from others</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="imposter" aria-label="How to play Imposter">${svg.help}</button>
        </div>
        <div class="screen-scroll with-sticky-footer">
          <div class="row-gap" style="gap:8px;">
            <button type="button" class="btn btn-outline flex-1" id="imp-skip-prompt">${svg.skipNext} <span>${imp.mode === GameMode.QUESTIONS ? "Skip Question" : "Skip Word"}</span></button>
            <button type="button" class="btn btn-outline flex-1" id="imp-reveal-skip">${svg.skipNext} <span>Skip ${escapeHtml(player.name)}</span></button>
          </div>
          <div class="card primary-tint" style="text-align:center; align-items:center; padding:14px 16px;">
            <span class="pill primary">Now Viewing</span>
            <div style="font-size:30px; font-weight:900; line-height:1.1; color:var(--on-surface);">${escapeHtml(player.name)}</div>
          </div>
          ${
            !unlocked
              ? `
            <div class="hold-card" id="imp-hold-card" role="button" tabindex="0">
              <div style="font-size:22px; font-weight:800;">Press &amp; Hold to Reveal</div>
              <div class="muted-text">Hold briefly to unlock — stays visible until you tap Done</div>
              <div class="hold-progress-bar" id="imp-hold-bar" style="width:0%;"></div>
            </div>
          `
              : unlockedHtml
          }
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-primary full" id="imp-reveal-done" ${unlocked ? "" : "disabled"}>
            ${svg.check} <span>${prompt.type === GameMode.QUESTIONS ? "Save Answer & Hide" : "Done, Hide & Pass"}</span>
          </button>
        </div>
      </div>
    `;
  }

  if (imp.phase === "DISCUSSION_ORDER") {
    const orderPlayers = getSpeakingOrder(imp.players, imp.starterIndex);
    const starter = orderPlayers[0];
    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="imp-exit-round" aria-label="End round">${svg.back}</button>
          <div class="top-header-text">
            <h1>Circle Discussion</h1>
            <div class="subtitle">Speaking order starts with ${escapeHtml(starter?.name ?? "")}</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="imposter" aria-label="How to play Imposter">${svg.help}</button>
        </div>
        <div class="screen-scroll with-sticky-footer">
          <button type="button" class="btn btn-outline full" id="imp-skip-prompt">${svg.skipNext} <span>${imp.mode === GameMode.QUESTIONS ? "Skip Question (Clear Answers)" : "Skip Word (New Word)"}</span></button>
          <div class="card primary-tint">
            <div class="row-between">
              <div>
                <span class="pill primary">Starts First</span>
                <div style="font-size:30px; font-weight:900; line-height:1.15; margin-top:6px;">${escapeHtml(starter?.name ?? "")}</div>
              </div>
              <button type="button" class="btn btn-outline btn-sm" id="imp-reroll-starter">${svg.shuffle} <span>Reroll</span></button>
            </div>
          </div>

          ${
            imp.selectedPrompt?.category
              ? `
            <div class="card" style="text-align:center; align-items:center; border:2px solid var(--primary); padding:14px 16px;">
              <div style="font-size:12px; font-weight:800; letter-spacing:0.06em; text-transform:uppercase; color:var(--primary);">Category</div>
              <div style="font-size:24px; font-weight:900; color:var(--on-surface); margin-top:2px;">${escapeHtml(imp.selectedPrompt.category)}</div>
            </div>
          `
              : ""
          }

          ${
            imp.mode === GameMode.QUESTIONS && imp.selectedPrompt
              ? `
            <div class="card">
              <div class="row-between">
                <div style="font-weight:750;">Group Question</div>
                <button type="button" class="btn btn-outline btn-sm" id="imp-toggle-main-q">${imp.isMainQuestionRevealedInDiscussion ? "Hide" : "Reveal"}</button>
              </div>
              ${
                imp.isMainQuestionRevealedInDiscussion
                  ? `<div style="font-size:17px; font-weight:700;">${escapeHtml(imp.selectedPrompt.mainQuestion)}</div>`
                  : `<div class="muted-text">Tap Reveal once everyone is ready to compare answers aloud.</div>`
              }
            </div>
          `
              : ""
          }

          <div style="display:flex; flex-direction:column; gap:8px;">
            ${imp.players
              .map((player) => {
                const turn = getTurnPositionFor(imp.players, imp.starterIndex, player.circleIndex);
                const isStarter = turn === 1;
                const isSkipped = Boolean(player.skippedThisRound);
                return `
                  <div class="list-row ${isStarter && !isSkipped ? "highlight" : ""}" style="${isSkipped ? "opacity:0.65;" : ""}">
                    <span class="order-badge">${turn}</span>
                    <div style="flex:1;">
                      <div style="font-weight:700;">${escapeHtml(player.name)}</div>
                      ${
                        imp.mode === GameMode.QUESTIONS && player.submittedAnswer
                          ? `<div class="muted-text">Answer: "${escapeHtml(player.submittedAnswer)}"</div>`
                          : ""
                      }
                    </div>
                    ${isSkipped ? `<span class="pill">Skipped</span>` : isStarter ? `<span class="pill primary">First</span>` : `<span class="muted-text">Turn ${turn}</span>`}
                    <button type="button" class="btn btn-outline btn-sm" style="min-height:40px;" data-imp-skip="${escapeHtml(player.id)}">${isSkipped ? "Return" : "Skip"}</button>
                  </div>
                `;
              })
              .join("")}
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-primary full" id="imp-start-vote">
            <span>Start Group Vote</span> ${svg.forward}
          </button>
        </div>
      </div>
    `;
  }

  if (imp.phase === "VOTING") {
    const canLock = imp.selectedSuspectIds.size > 0 || imp.votedNoImposters;
    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="imp-vote-back" aria-label="Back to discussion">${svg.back}</button>
          <div class="top-header-text">
            <h1>Who Is the Imposter?</h1>
            <div class="subtitle">Select everyone the group accuses</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="imposter" aria-label="How to play Imposter">${svg.help}</button>
        </div>
        <div class="screen-scroll with-sticky-footer">
          <button type="button" class="btn btn-outline full" id="imp-skip-prompt">${svg.skipNext} <span>${imp.mode === GameMode.QUESTIONS ? "Skip Question (Clear Answers)" : "Skip Word (New Word)"}</span></button>
          ${
            imp.mode === GameMode.QUESTIONS && imp.selectedPrompt?.mainQuestion
              ? `
            <div class="card primary-tint">
              <span class="pill primary">Group Question</span>
              <div style="font-size:18px; font-weight:800; line-height:1.3;">${escapeHtml(imp.selectedPrompt.mainQuestion)}</div>
            </div>
          `
              : ""
          }
          <div style="display:flex; flex-direction:column; gap:10px;">
            ${imp.players
              .map((player, idx) => {
                const picked = imp.selectedSuspectIds.has(player.id);
                return `
                  <button type="button" class="list-row clickable ${picked ? "highlight" : ""}" data-imp-suspect="${escapeHtml(player.id)}">
                    <span class="order-badge">${idx + 1}</span>
                    <div style="flex:1; min-width:0; text-align:left;">
                      <div style="font-weight:750;">${escapeHtml(player.name)}</div>
                      ${
                        imp.mode === GameMode.QUESTIONS && player.submittedAnswer
                          ? `<div class="muted-text" style="font-size:13px; margin-top:2px;">Answer: "${escapeHtml(player.submittedAnswer)}"</div>`
                          : ""
                      }
                    </div>
                    <span class="pill ${picked ? "tertiary-solid" : ""}">${picked ? "Accused" : "Tap to vote"}</span>
                  </button>
                `;
              })
              .join("")}

            <button type="button" class="list-row clickable ${imp.votedNoImposters ? "highlight" : ""}" id="imp-vote-none">
              <span style="flex:1; font-weight:750; text-align:left;">No Imposters (Zero-Imposter Round)</span>
              <span class="pill ${imp.votedNoImposters ? "secondary" : ""}">${imp.votedNoImposters ? "Selected" : "Tap"}</span>
            </button>
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-primary full" id="imp-lock-vote" ${canLock ? "" : "disabled"}>
            ${svg.check} <span>Lock In Vote</span>
          </button>
        </div>
      </div>
    `;
  }

  // RESULTS
  const actualImposters = imp.players.filter((p) => p.isImposter);
  const actualIds = new Set(actualImposters.map((p) => p.id));
  const accusedIds = imp.selectedSuspectIds;
  const crewWon =
    (actualIds.size === 0 && imp.votedNoImposters) ||
    (actualIds.size > 0 && actualIds.size === accusedIds.size && [...actualIds].every((id) => accusedIds.has(id)));
  const prompt = imp.selectedPrompt;

  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="imp-results-home" aria-label="Back to setup">${svg.back}</button>
        <div class="top-header-text">
          <h1>Round Results</h1>
          <div class="subtitle">${crewWon ? "Crew spotted the truth!" : "Imposter slipped away!"}</div>
        </div>
        <button type="button" class="icon-btn" data-open-guide="imposter" aria-label="How to play Imposter">${svg.help}</button>
      </div>
      <div class="screen-scroll with-sticky-footer">
        <div class="card ${crewWon ? "secondary-tint" : "tertiary-tint"}" style="align-items:center; text-align:center;">
          ${susSpySvg(crewWon ? "caught" : "escaped", 74)}
          <span class="pill ${crewWon ? "secondary" : "tertiary-solid"}">${crewWon ? "Crew Victory" : "Imposter Victory"}</span>
          <div style="font-size:24px; font-weight:850;">
            ${
              actualImposters.length === 0
                ? "There were NO Imposters!"
                : `${actualImposters.map((p) => escapeHtml(p.name)).join(", ")} ${actualImposters.length === 1 ? "was the Imposter" : "were Imposters"}`
            }
          </div>
        </div>

        ${
          prompt
            ? `
          <div class="card">
            ${
              prompt.type === GameMode.WORDS
                ? `
              <div style="font-size:18px; font-weight:800; color:var(--primary);">Category: ${escapeHtml(prompt.category)}</div>
              <div style="font-size:24px; font-weight:850;">Secret Word: ${escapeHtml(prompt.word)}</div>
            `
                : `
              <div>
                <span class="pill primary">Crew Question</span>
                <div style="font-weight:700; margin-top:6px;">${escapeHtml(prompt.mainQuestion)}</div>
              </div>
              <div class="divider"></div>
              <div>
                <span class="pill tertiary">Imposter Question</span>
                <div style="font-weight:700; margin-top:6px;">${escapeHtml(prompt.imposterQuestion)}</div>
              </div>
            `
            }
          </div>
        `
            : ""
        }

        <div style="display:flex; flex-direction:column; gap:8px;">
          ${imp.players
            .map(
              (p) => `
            <div class="list-row ${p.isImposter ? "tertiary-tint" : ""}">
              <div style="flex:1;">
                <div style="font-weight:700;">${escapeHtml(p.name)}</div>
                ${p.submittedAnswer ? `<div class="muted-text">Answer: "${escapeHtml(p.submittedAnswer)}"</div>` : ""}
              </div>
              <span class="pill ${p.isImposter ? "tertiary-solid" : "secondary"}">${p.isImposter ? "Imposter" : "Crew"}</span>
            </div>
          `
            )
            .join("")}
        </div>
      </div>
      <div class="sticky-footer">
        <div class="sticky-footer-row">
          <button type="button" class="btn btn-outline" id="imp-edit-setup">Edit Setup</button>
          <button type="button" class="btn btn-primary flex-1" id="imp-next-round">${svg.play} <span>Next Round</span></button>
        </div>
      </div>
    </div>
  `;
}

export function bindImposterEvents(container, state, actions) {
  const imp = state.imposter;

  document.getElementById("imp-back-hub")?.addEventListener("click", () => actions.navigate("home"));
  document.getElementById("imp-exit-round")?.addEventListener("click", () => {
    showConfirmModal({
      title: "Leave Current Round?",
      body: "Returning to Setup will end this round and clear current role assignments.",
      confirmLabel: "End Round",
      onConfirm: () => actions.imposterResetToSetup()
    });
  });

  if (imp.phase === "SETUP") {
    container.querySelectorAll("[data-imp-play-style]").forEach((btn) => {
      btn.addEventListener("click", () => actions.imposterSetPlayStyle(btn.getAttribute("data-imp-play-style")));
    });
    document.getElementById("imp-room-settings-btn")?.addEventListener("click", () => actions.roomOpenRelaySettings());
    document.getElementById("imp-open-relay-modal")?.addEventListener("click", () => actions.roomOpenRelaySettings());
    const hostInput = document.getElementById("imp-host-name");
    hostInput?.addEventListener("input", (e) => {
      imp.hostNameInput = e.target.value;
      const openBtn = document.getElementById("imp-open-qr-room");
      if (openBtn) {
        const relayUrl = (
          state.room?.overrideRelayUrl ||
          state.persisted.roomConfig?.relayUrl ||
          DEFAULT_ROOM_RELAY_URL
        ).trim();
        const modePacks = state.allPacks.filter(
          (p) => isPackForImposter(p) && p.mode === imp.selectedMode && getPackItemCount(p) > 0
        );
        const selectedIds = imp.selectedMode === GameMode.WORDS ? imp.selectedWordPackIds : imp.selectedQuestionPackIds;
        const totalPrompts = modePacks.filter((p) => selectedIds.has(p.id)).reduce((sum, p) => sum + getPackItemCount(p), 0);
        openBtn.disabled = !imp.hostNameInput.trim() || !relayUrl || totalPrompts <= 0 || Boolean(state.room?.isConnecting);
      }
    });
    document.getElementById("imp-open-qr-room")?.addEventListener("click", () => actions.imposterOpenQrRoom());

    const input = document.getElementById("imp-player-input");
    input?.addEventListener("input", (e) => actions.imposterSetPlayerInput(e.target.value, false));
    input?.addEventListener("keydown", (e) => {
      if (e.key === "Enter") {
        e.preventDefault();
        actions.imposterAddPlayerFromInput();
      }
    });
    document.getElementById("imp-add-player")?.addEventListener("click", () => actions.imposterAddPlayerFromInput());
    document.getElementById("imp-load-all-recent")?.addEventListener("click", () => actions.imposterLoadAllRecent());
    bindQuickAddRecentEvents(container, {
      gamePrefix: "imp",
      onAdd: (name) => actions.imposterAddPlayer(name),
      actions
    });
    container.querySelectorAll("[data-imp-up]").forEach((btn) => {
      btn.addEventListener("click", () => actions.imposterMovePlayer(Number(btn.getAttribute("data-imp-up")), -1));
    });
    container.querySelectorAll("[data-imp-down]").forEach((btn) => {
      btn.addEventListener("click", () => actions.imposterMovePlayer(Number(btn.getAttribute("data-imp-down")), 1));
    });
    container.querySelectorAll("[data-imp-del]").forEach((btn) => {
      btn.addEventListener("click", () => actions.imposterRemovePlayer(Number(btn.getAttribute("data-imp-del"))));
    });
    document.getElementById("imp-clear-players")?.addEventListener("click", () => actions.imposterClearPlayers());
    document.getElementById("imp-dec-imposters")?.addEventListener("click", () => actions.imposterAdjustCount(-1));
    document.getElementById("imp-inc-imposters")?.addEventListener("click", () => actions.imposterAdjustCount(1));
    document.getElementById("imp-random-count")?.addEventListener("click", () => actions.imposterToggleRandomCount());
    container.querySelectorAll("[data-imp-mode]").forEach((btn) => {
      btn.addEventListener("click", () => actions.imposterSelectMode(btn.getAttribute("data-imp-mode")));
    });
    container.querySelectorAll("[data-imp-pack]").forEach((btn) => {
      btn.addEventListener("click", () => actions.imposterTogglePack(btn.getAttribute("data-imp-pack")));
    });
    document.getElementById("imp-select-all-packs")?.addEventListener("click", () => actions.imposterSelectAllPacks());
    document.getElementById("imp-clear-packs")?.addEventListener("click", () => actions.imposterClearPacks());
    document.getElementById("imp-start-round")?.addEventListener("click", () => actions.imposterStartRound());
  }

  if (imp.phase === "PASS_AND_REVEAL") {
    document.getElementById("imp-skip-prompt")?.addEventListener("click", () => actions.imposterSkipPrompt());
    container.querySelectorAll("[data-imp-reveal]").forEach((btn) => {
      btn.addEventListener("click", () => actions.imposterOpenReveal(btn.getAttribute("data-imp-reveal")));
    });
    container.querySelectorAll("[data-imp-skip]").forEach((btn) => {
      btn.addEventListener("click", () => actions.imposterSkipPlayer(btn.getAttribute("data-imp-skip")));
    });
    document.getElementById("imp-to-discussion")?.addEventListener("click", () => actions.imposterToDiscussion());
  }

  if (imp.phase === "HOLD_REVEAL") {
    const holdCard = document.getElementById("imp-hold-card");
    const holdBar = document.getElementById("imp-hold-bar");
    attachHoldToReveal(holdCard, holdBar, () => actions.imposterUnlockReveal());
    document.getElementById("imp-skip-prompt")?.addEventListener("click", () => actions.imposterSkipPrompt());
    document.getElementById("imp-answer-input")?.addEventListener("input", (e) => actions.imposterSetAnswerDraft(e.target.value, false));
    document.getElementById("imp-reveal-back")?.addEventListener("click", () => actions.imposterCloseRevealWithoutSave());
    document.getElementById("imp-reveal-skip")?.addEventListener("click", () => {
      if (imp.activeRevealPlayerId) actions.imposterSkipPlayer(imp.activeRevealPlayerId);
    });
    document.getElementById("imp-reveal-done")?.addEventListener("click", () => actions.imposterConfirmReveal());
  }

  if (imp.phase === "DISCUSSION_ORDER") {
    document.getElementById("imp-skip-prompt")?.addEventListener("click", () => actions.imposterSkipPrompt());
    document.getElementById("imp-reroll-starter")?.addEventListener("click", () => actions.imposterRerollStarter());
    document.getElementById("imp-toggle-main-q")?.addEventListener("click", () => actions.imposterToggleMainQuestion());
    container.querySelectorAll("[data-imp-skip]").forEach((btn) => {
      btn.addEventListener("click", () => actions.imposterSkipPlayer(btn.getAttribute("data-imp-skip")));
    });
    document.getElementById("imp-start-vote")?.addEventListener("click", () => actions.imposterToVoting());
  }

  if (imp.phase === "VOTING") {
    document.getElementById("imp-skip-prompt")?.addEventListener("click", () => actions.imposterSkipPrompt());
    document.getElementById("imp-vote-back")?.addEventListener("click", () => actions.imposterBackToDiscussion());
    container.querySelectorAll("[data-imp-suspect]").forEach((btn) => {
      btn.addEventListener("click", () => actions.imposterToggleSuspect(btn.getAttribute("data-imp-suspect")));
    });
    document.getElementById("imp-vote-none")?.addEventListener("click", () => actions.imposterToggleNoImposters());
    document.getElementById("imp-lock-vote")?.addEventListener("click", () => actions.imposterLockVote());
  }

  if (imp.phase === "RESULTS") {
    document.getElementById("imp-results-home")?.addEventListener("click", () => actions.imposterResetToSetup());
    document.getElementById("imp-edit-setup")?.addEventListener("click", () => actions.imposterResetToSetup());
    document.getElementById("imp-next-round")?.addEventListener("click", () => actions.imposterStartRound());
  }
}
