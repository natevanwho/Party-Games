import { badgeJustOne, svg } from "../icons.js";
import {
  JustOneDeckLengthMode,
  JustOneInputMode,
  JustOneOutcome,
  areJustOneWordsSimilar,
  cluesMatchMysteryWord,
  computeJustOneTierTitle,
  doesJustOneClueContainMysteryWord,
  getJustOneClueValidationError,
  getPackItemCount,
  getPackUnplayedCount,
  isHyphenatedJustOneClue,
  isJustOneClueCanceled,
  isPackForJustOne,
  isSingleWordClueValid,
  resolveJustOneDeckSize
} from "../logic.js";
import { DEFAULT_ROOM_RELAY_URL } from "../room-client.js";
import {
  attachHoldToReveal,
  bindQuickAddRecentEvents,
  escapeHtml,
  renderQuickAddRecentSection,
  showConfirmModal
} from "./components.js";

export function computeJustOneClueFeedbackHtml(drafts, cluesRequired, mysteryWord) {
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

export function renderJustOneScreen(state) {
  const jo = state.justOne;
  const recent = state.persisted.recentPlayers ?? [];
  const playedSet = new Set(state.persisted.playedKeys);
  const wordPacks = state.allPacks.filter((p) => isPackForJustOne(p) && getPackItemCount(p) > 0);

  if (jo.phase === "SETUP") {
    const selectedPacks = wordPacks.filter((p) => jo.selectedWordPackIds.has(p.id));
    const uniqueWords = new Set(selectedPacks.flatMap((p) => p.wordItems.map((w) => w.word.trim().toLowerCase()))).size;
    const deckSize = resolveJustOneDeckSize(jo.circlePlayers.length || 3, jo.deckLengthMode);
    const isOwnDevice = jo.playStyle === "OWN_DEVICE";
    const relayUrl = (
      state.room?.overrideRelayUrl ||
      state.persisted.roomConfig?.relayUrl ||
      DEFAULT_ROOM_RELAY_URL
    ).trim();
    const canStart = isOwnDevice
      ? (jo.hostNameInput || "").trim().length > 0 && uniqueWords >= 5 && Boolean(relayUrl) && !state.room?.isConnecting
      : jo.circlePlayers.length >= 3 && uniqueWords >= 5;
    const quickNames = recent.filter((r) => !jo.circlePlayers.some((p) => p.toLowerCase() === r.toLowerCase()));

    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="jo-back-hub" aria-label="Back to games hub">${svg.back}</button>
          ${badgeJustOne(true)}
          <div class="top-header-text">
            <h1>Just One</h1>
            <div class="subtitle">Cooperative word guessing · Separate word deck</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="just_one" aria-label="How to play Just One">${svg.help}</button>
        </div>

        <div class="screen-scroll with-sticky-footer">
          <div class="card secondary-tint">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Play Style</div>
              <button type="button" class="btn-text" id="jo-room-settings-btn" style="min-height:36px; padding:4px 8px; color:var(--secondary);">${svg.settings} <span>Relay</span></button>
            </div>
            <div class="flow-row">
              <button type="button" class="chip ${isOwnDevice ? "selected-secondary" : ""}" data-jo-play-style="OWN_DEVICE">${svg.qrCode} <span>Own-Device Room (QR)</span></button>
              <button type="button" class="chip ${!isOwnDevice ? "selected-secondary" : ""}" data-jo-play-style="PASS_AND_PLAY">Pass &amp; Play (1 Phone)</button>
            </div>
            <div class="muted-text">
              ${
                isOwnDevice
                  ? "Host opens a QR room &amp; plays in the circle too—guests scan the QR code to join in their browser."
                  : "Pass one device around the circle (works 100% offline)."
              }
            </div>
          </div>

          ${
            isOwnDevice
              ? `
            <div class="card">
              <div style="font-weight:750; font-size:17px;">Your Host Name (Plays in Circle)</div>
              <input id="jo-host-name" class="field secondary" type="text" maxlength="24" placeholder="Enter your name" value="${escapeHtml(jo.hostNameInput)}" autocomplete="off" />
              <div class="row-between">
                <span class="muted-text">${relayUrl ? "Cloudflare relay ready" : "Configure Cloudflare Worker URL first"}</span>
                <button type="button" class="btn btn-outline btn-sm" id="jo-open-relay-modal">${relayUrl ? "Edit Relay" : "Set Relay URL"}</button>
              </div>
            </div>
          `
              : `
          <div class="card">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Players (Circle Order)</div>
              <span class="pill secondary">${jo.circlePlayers.length} players</span>
            </div>
            <div class="muted-text">Guesser rotates clockwise around this circle each card.</div>
            ${
              jo.circlePlayers.length === 0 && recent.length >= 3
                ? `<button type="button" class="btn btn-outline btn-sm" id="jo-load-all-recent">${svg.groups} <span>Use Recent Circle (${recent.length} players)</span></button>`
                : ""
            }
            <div class="input-row">
              <input id="jo-player-input" class="field secondary" type="text" placeholder="Enter player name" value="${escapeHtml(jo.playerNameInput)}" autocomplete="off" />
              <button type="button" class="btn btn-secondary" id="jo-add-player">${svg.add} <span>Add</span></button>
            </div>
            ${jo.inputError ? `<div class="error-text">${escapeHtml(jo.inputError)}</div>` : ""}

            ${
              jo.circlePlayers.length === 3
                ? `<div class="card secondary-tint" style="padding:10px 12px;"><div style="font-size:13px; font-weight:650;">3-Player Rule: Both writers give 2 separate clues per card!</div></div>`
                : ""
            }

            ${renderQuickAddRecentSection({
              quickNames,
              gamePrefix: "jo",
              accentColorVar: "var(--secondary)"
            })}

            ${
              jo.circlePlayers.length
                ? `
              <div style="display:flex; flex-direction:column; gap:8px;">
                <div class="row-between">
                  <span class="muted-text">Seating order</span>
                  <button type="button" class="btn-text" id="jo-clear-players" style="padding:2px 6px; min-height:32px; color:var(--secondary);">Clear</button>
                </div>
                ${jo.circlePlayers
                  .map(
                    (name, idx) => `
                  <div class="list-row">
                    <span class="order-badge secondary">${idx + 1}</span>
                    <span style="flex:1; font-weight:650;">${escapeHtml(name)}</span>
                    <button type="button" class="icon-btn" data-jo-up="${idx}" ${idx === 0 ? "disabled" : ""} aria-label="Move up">${svg.up}</button>
                    <button type="button" class="icon-btn" data-jo-down="${idx}" ${idx === jo.circlePlayers.length - 1 ? "disabled" : ""} aria-label="Move down">${svg.down}</button>
                    <button type="button" class="icon-btn" data-jo-del="${idx}" aria-label="Remove">${svg.close}</button>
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
            ${
              !isOwnDevice
                ? `
              <div style="font-weight:750; font-size:17px;">Clue Style</div>
              <div class="flow-row">
                <button type="button" class="chip ${jo.inputMode === JustOneInputMode.PASS_AND_PLAY ? "selected-secondary" : ""}" data-jo-input-mode="PASS_AND_PLAY">Pass &amp; Play on Device</button>
                <button type="button" class="chip ${jo.inputMode === JustOneInputMode.PAPER ? "selected-secondary" : ""}" data-jo-input-mode="PAPER">Paper Mode (Reveal for Writers)</button>
              </div>
              <div class="divider"></div>
            `
                : ""
            }
            <div style="font-weight:750; font-size:17px;">Deck Length</div>
            <div class="flow-row">
              <button type="button" class="chip ${jo.deckLengthMode === JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS ? "selected-secondary" : ""}" data-jo-deck-mode="AUTO_13_OR_TWO_TURNS">Auto (13 min · 1× if 14+)</button>
              <button type="button" class="chip ${jo.deckLengthMode === JustOneDeckLengthMode.CLASSIC_13 ? "selected-secondary" : ""}" data-jo-deck-mode="CLASSIC_13">Classic 13</button>
              <button type="button" class="chip ${jo.deckLengthMode === JustOneDeckLengthMode.ONE_TURN_EACH ? "selected-secondary" : ""}" data-jo-deck-mode="ONE_TURN_EACH">1 Turn Each</button>
              <button type="button" class="chip ${jo.deckLengthMode === JustOneDeckLengthMode.TWO_TURNS_EACH ? "selected-secondary" : ""}" data-jo-deck-mode="TWO_TURNS_EACH">2 Turns Each</button>
            </div>
            <div class="muted-text">${
              isOwnDevice
                ? "Deck adjusts automatically when all guests join (13-card minimum on Auto)."
                : jo.deckLengthMode === JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS && (jo.circlePlayers.length || 3) >= 14
                ? `${jo.circlePlayers.length} players seated → <strong>${deckSize} cards</strong> (1 turn each).`
                : jo.deckLengthMode === JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS && (jo.circlePlayers.length || 3) > 7
                ? `${jo.circlePlayers.length} players seated → <strong>${deckSize} cards</strong> (13-card minimum so everyone gets a turn).`
                : `Active deck for ${jo.circlePlayers.length || 3} players: <strong>${deckSize} cards</strong>`
            }</div>
          </div>

          <div class="card">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Just One Word Packs</div>
              <div class="row-gap">
                <button type="button" class="btn-text" id="jo-select-all-packs" style="padding:2px 6px; min-height:32px; color:var(--secondary);">All</button>
                <button type="button" class="btn-text" id="jo-clear-packs" style="padding:2px 6px; min-height:32px; color:var(--secondary);">None</button>
              </div>
            </div>
            <div class="flow-row">
              ${wordPacks
                .map((pack) => {
                  const selected = jo.selectedWordPackIds.has(pack.id);
                  const total = getPackItemCount(pack);
                  const unplayed = getPackUnplayedCount(pack, playedSet);
                  return `<button type="button" class="chip ${selected ? "selected-secondary" : ""}" data-jo-pack="${escapeHtml(pack.id)}">${selected ? svg.check : ""} ${escapeHtml(pack.title)} (${unplayed}/${total} fresh)</button>`;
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
                      : !(jo.hostNameInput || "").trim()
                      ? "Enter your Host name to open the room."
                      : "Select packs with at least 5 words."
                    : jo.circlePlayers.length < 3
                    ? "Add at least 3 players to start."
                    : "Select packs with at least 5 words."
                }</div>`
              : ""
          }
          ${
            isOwnDevice
              ? `<button type="button" class="btn btn-secondary full" id="jo-open-qr-room" ${canStart ? "" : "disabled"}>
                  ${svg.qrCode} <span>${state.room?.isConnecting ? "Creating Room..." : "Open QR Room"}</span>
                </button>`
              : `<button type="button" class="btn btn-secondary full" id="jo-start-game" ${canStart ? "" : "disabled"}>
                  ${svg.play} <span>Start ${deckSize}-Card Game</span>
                </button>`
          }
        </div>
      </div>
    `;
  }

  const guesserName = jo.players[jo.guesserIndex] ?? "";
  const chosenWord = jo.currentCard?.words?.[jo.currentCard?.chosenIndex ?? -1];

  const hud = `
    <div class="stat-grid" style="margin-bottom:2px;">
      <div class="stat-box secondary"><div class="stat-value">${jo.wonCount}</div><div class="stat-label">Won</div></div>
      <div class="stat-box primary"><div class="stat-value">${jo.deckRemaining}</div><div class="stat-label">Cards Left</div></div>
      <div class="stat-box"><div class="stat-value">#${jo.cardNumberInGame}</div><div class="stat-label">of ${jo.deckTotalCards}</div></div>
    </div>
  `;

  if (jo.phase === "PICK_NUMBER") {
    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="jo-exit-game" aria-label="End game">${svg.back}</button>
          ${badgeJustOne(true)}
          <div class="top-header-text">
            <h1>Card #${jo.cardNumberInGame}</h1>
            <div class="subtitle">Guesser: ${escapeHtml(guesserName)}</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="just_one" aria-label="How to play Just One">${svg.help}</button>
        </div>
        <div class="screen-scroll">
          ${hud}
          <div class="row-gap" style="gap:8px;">
            <button type="button" class="btn btn-outline flex-1" id="jo-skip-card">${svg.shuffle} <span>Skip Word</span></button>
            <button type="button" class="btn btn-outline flex-1" id="jo-skip-guesser">${svg.skipNext} <span>Skip Guesser</span></button>
          </div>
          <div class="card secondary-tint">
            <span class="pill secondary" style="align-self:flex-start;">Guesser This Turn</span>
            <div style="font-size:28px; font-weight:900; line-height:1.15;">${escapeHtml(guesserName)}</div>
            <div class="muted-text">Pick a number 1–5! Another player should hold the phone and tap the number chosen.</div>
          </div>
          <div style="display:flex; flex-direction:column; gap:10px;">
            ${[1, 2, 3, 4, 5]
              .map(
                (num, idx) => `
              <button type="button" class="word-slot-btn" data-jo-slot="${idx}">
                <span class="order-badge secondary">${num}</span>
                <span style="flex:1; font-weight:700; font-size:17px;">Mystery Word #${num}</span>
                <span class="muted-text">Tap to pick</span>
              </button>
            `
              )
              .join("")}
          </div>
        </div>
      </div>
    `;
  }

  if (jo.phase === "CLUE_ENTRY") {
    const writer = jo.writerStatuses.find((w) => w.seatIndex === jo.activeWriterSeat);
    const cluesRequired = jo.players.length === 3 ? 2 : 1;
    const mysteryText = chosenWord?.word ?? "";
    const activeDrafts = jo.clueDrafts.slice(0, cluesRequired).map((c) => String(c ?? "").trim());
    const twoCluesSameStem =
      cluesRequired >= 2 &&
      isSingleWordClueValid(activeDrafts[0], mysteryText) &&
      isSingleWordClueValid(activeDrafts[1], mysteryText) &&
      areJustOneWordsSimilar(activeDrafts[0], activeDrafts[1]);
    const feedbackHtml = computeJustOneClueFeedbackHtml(jo.clueDrafts, cluesRequired, mysteryText);
    const canSubmit =
      jo.clueUnlocked &&
      activeDrafts.every((c) => isSingleWordClueValid(c, mysteryText)) &&
      !twoCluesSameStem;

    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="jo-clue-cancel" aria-label="Back">${svg.back}</button>
          <div class="top-header-text">
            <h1>${escapeHtml(writer?.name ?? "")}'s Clue</h1>
            <div class="subtitle">Keep hidden from ${escapeHtml(guesserName)}</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="just_one" aria-label="How to play Just One">${svg.help}</button>
        </div>
        <div class="screen-scroll with-sticky-footer">
          <div class="card secondary-tint" style="padding:14px 16px;">
            <span class="pill secondary" style="align-self:flex-start;">Clue Writer</span>
            <div style="font-size:28px; font-weight:900; line-height:1.15;">${escapeHtml(writer?.name ?? "")}</div>
            <div class="muted-text">Guesser: ${escapeHtml(guesserName)} (do not let them peek)</div>
          </div>
          ${
            !jo.clueUnlocked
              ? `
            <div class="hold-card secondary" id="jo-hold-card">
              <div style="font-size:22px; font-weight:800;">Press &amp; Hold to See Word</div>
              <div class="muted-text">${escapeHtml(guesserName)} is guessing this turn</div>
              <div class="hold-progress-bar" id="jo-hold-bar" style="width:0%;"></div>
            </div>
          `
              : `
            <div class="card secondary-tint" style="text-align:center; align-items:center; padding:22px;">
              <span class="pill secondary">Mystery Word (${escapeHtml(chosenWord?.category ?? "")})</span>
              <div style="font-size:32px; font-weight:850; color:var(--secondary);">${escapeHtml(chosenWord?.word ?? "")}</div>
            </div>
            <div class="card">
              <div style="font-weight:750;">Write ${cluesRequired === 2 ? "2 single-word clues" : "1 single-word clue"}</div>
              <div class="muted-text" style="font-size:13px;">Rules: Only 1-word clues · No spaces, acronyms (NASA/USA), or unnatural hyphenated words.</div>
              ${Array.from({ length: cluesRequired }, (_, idx) => `
                <input class="field secondary" data-jo-clue-draft="${idx}" type="text" placeholder="1 legal word ${cluesRequired === 2 ? `#${idx + 1} ` : ""}(no acronyms/hyphens)" value="${escapeHtml(jo.clueDrafts[idx] ?? "")}" autocomplete="off" />
              `).join("")}
              <div id="jo-clue-feedback">${feedbackHtml}</div>
            </div>
          `
          }
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="jo-submit-clue" ${canSubmit ? "" : "disabled"}>
            ${svg.check} <span>Save Clue &amp; Hide</span>
          </button>
        </div>
      </div>
    `;
  }

  if (jo.phase === "WRITE_CLUES") {
    const allSubmitted = jo.writerStatuses.every((w) => w.cluesSubmitted);
    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="jo-exit-game" aria-label="End game">${svg.back}</button>
          ${badgeJustOne(true)}
          <div class="top-header-text">
            <h1>Secret Clues</h1>
            <div class="subtitle">${escapeHtml(guesserName)} must not peek!</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="just_one" aria-label="How to play Just One">${svg.help}</button>
        </div>
        <div class="screen-scroll with-sticky-footer">
          ${hud}
          <div class="row-gap" style="gap:8px;">
            <button type="button" class="btn btn-outline flex-1" id="jo-skip-card">${svg.shuffle} <span>Skip Word</span></button>
            <button type="button" class="btn btn-outline flex-1" id="jo-skip-guesser">${svg.skipNext} <span>Skip Guesser</span></button>
          </div>
          <div class="card secondary-tint">
            <span class="pill secondary" style="align-self:flex-start;">Guesser This Turn</span>
            <div style="font-size:28px; font-weight:900; line-height:1.15;">${escapeHtml(guesserName)}</div>
            <div class="muted-text">A mystery word was assigned automatically—keep the screen hidden from ${escapeHtml(guesserName)} while each writer taps their name to enter ${jo.players.length === 3 ? "2 legal 1-word clues (official 3-player rule)" : "1 legal 1-word clue"} (no spaces, acronyms, or unnatural hyphenated words).</div>
          </div>
          <div style="display:flex; flex-direction:column; gap:10px;">
            ${jo.writerStatuses
              .map(
                (w, idx) => `
              <div class="list-row card ${w.cluesSubmitted ? "low" : ""}" style="flex-direction:row; padding:10px 12px; gap:8px;">
                <button type="button" style="display:flex; align-items:center; gap:10px; flex:1; background:none; border:none; padding:4px 0; cursor:pointer; color:inherit;" data-jo-writer="${w.seatIndex}">
                  <span class="order-badge secondary">${idx + 1}</span>
                  <span style="flex:1; font-weight:700; text-align:left;">${escapeHtml(w.name)}</span>
                  <span class="pill ${w.cluesSubmitted ? "secondary" : "primary"}">${w.skipped ? "Skipped" : w.cluesSubmitted ? "Submitted" : "Write Clue"}</span>
                </button>
                ${
                  !w.cluesSubmitted
                    ? `<button type="button" class="btn btn-outline btn-sm" data-jo-skip-writer="${w.seatIndex}" style="min-height:40px; padding:4px 10px;">Skip</button>`
                    : ""
                }
              </div>
            `
              )
              .join("")}
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="jo-to-review" ${allSubmitted ? "" : "disabled"}>
            <span>Review Clues (Keep Guesser Away)</span> ${svg.forward}
          </button>
        </div>
      </div>
    `;
  }

  if (jo.phase === "PAPER_REVEAL") {
    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="jo-exit-game" aria-label="End game">${svg.back}</button>
          <div class="top-header-text">
            <h1>Paper Mode</h1>
            <div class="subtitle">Keep hidden from ${escapeHtml(guesserName)}</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="just_one" aria-label="How to play Just One">${svg.help}</button>
        </div>
        <div class="screen-scroll with-sticky-footer">
          ${hud}
          <div class="row-gap" style="gap:8px;">
            <button type="button" class="btn btn-outline flex-1" id="jo-skip-card">${svg.shuffle} <span>Skip Word</span></button>
            <button type="button" class="btn btn-outline flex-1" id="jo-skip-guesser">${svg.skipNext} <span>Skip Guesser</span></button>
          </div>
          <div class="card secondary-tint" style="text-align:center; align-items:center; padding:24px;">
            <span class="pill secondary">Guesser: ${escapeHtml(guesserName)}</span>
            <div style="font-size:26px; font-weight:900; line-height:1.15;">${escapeHtml(guesserName)}</div>
            <div class="muted-text" style="font-size:12px;">Mystery Word (keep hidden from ${escapeHtml(guesserName)})</div>
            <div style="font-size:34px; font-weight:850; color:var(--secondary);">${escapeHtml(chosenWord?.word ?? "")}</div>
            <div class="muted-text">Keep hidden while writers write clues on paper${jo.players.length === 3 ? " (2 clues each for 3 players)" : ""}, cancel any matching ones, then tap Ready.</div>
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="jo-paper-to-guess">
            <span>Ready for ${escapeHtml(guesserName)}</span> ${svg.forward}
          </button>
        </div>
      </div>
    `;
  }

  if (jo.phase === "REVIEW_CLUES") {
    const surviving = jo.submittedClues.filter((c) => !isJustOneClueCanceled(c)).length;
    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="jo-exit-game" aria-label="End game">${svg.back}</button>
          <div class="top-header-text">
            <h1>Clue Review</h1>
            <div class="subtitle">Mystery word: ${escapeHtml(chosenWord?.word ?? "")}</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="just_one" aria-label="How to play Just One">${svg.help}</button>
        </div>
        <div class="screen-scroll with-sticky-footer">
          ${hud}
          <button type="button" class="btn btn-outline full" id="jo-skip-card">${svg.shuffle} <span>Skip Word (Clear Clues &amp; Replace)</span></button>
          <div class="card secondary-tint" style="padding:14px 16px;">
            <span class="pill secondary" style="align-self:flex-start;">Guesser This Turn</span>
            <div style="font-size:26px; font-weight:900; line-height:1.15;">${escapeHtml(guesserName)}</div>
          </div>
          <div class="card primary-tint" style="border:1.5px solid var(--primary); gap:6px;">
            <span class="pill primary-solid" style="align-self:flex-start;">HOST ACTION REQUIRED</span>
            <div style="font-size:13.5px; font-weight:600; line-height:1.45;">
              1. Tap any matching or invalid clue below to cancel or restore it<br>
              2. Double-check auto-canceled duplicates &amp; spelling<br>
              3. Tap <strong>&ldquo;Confirm &amp; Submit Clues to ${escapeHtml(guesserName)}&rdquo;</strong> below
            </div>
          </div>
          <div style="display:flex; flex-direction:column; gap:10px;">
            ${jo.submittedClues
              .map((clue) => {
                const canceled = isJustOneClueCanceled(clue);
                const mysteryText = chosenWord?.word ?? "";
                const autoReason =
                  canceled && clue.isAutoCanceled && isHyphenatedJustOneClue(clue.rawText)
                    ? "Hyphenated"
                    : canceled && clue.isAutoCanceled && doesJustOneClueContainMysteryWord(clue.rawText, mysteryText)
                    ? "Contains Word"
                    : canceled && clue.isAutoCanceled && getJustOneClueValidationError(clue.rawText, mysteryText)
                    ? "Invalid/Acronym"
                    : canceled
                    ? "Canceled"
                    : "Valid";
                return `
                  <button type="button" class="empire-entry ${canceled ? "fake marked" : ""}" data-jo-toggle-clue="${escapeHtml(clue.id)}">
                    <span class="empire-entry-name" style="font-size:18px;">${escapeHtml(clue.rawText)}</span>
                    <span class="muted-text">${escapeHtml(clue.writerName)}</span>
                    ${canceled ? `<span class="canceled-stamp">CANCELED!</span>` : ""}
                    <span class="pill ${canceled ? "tertiary-solid" : "secondary"}">${autoReason}</span>
                  </button>
                `;
              })
              .join("")}
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="jo-confirm-clues">
            <span>Confirm &amp; Submit ${surviving} Clues to ${escapeHtml(guesserName)}</span> ${svg.forward}
          </button>
        </div>
      </div>
    `;
  }

  if (jo.phase === "GUESS_WORD") {
    const validClues = jo.submittedClues.filter((c) => !isJustOneClueCanceled(c));
    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="jo-exit-game" aria-label="End game">${svg.back}</button>
          <div class="top-header-text">
            <h1>Your Clues, ${escapeHtml(guesserName)}</h1>
            <div class="subtitle">One guess, or skip to play it safe!</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="just_one" aria-label="How to play Just One">${svg.help}</button>
        </div>
        <div class="screen-scroll with-sticky-footer">
          ${hud}
          ${
            jo.inputMode === JustOneInputMode.PAPER
              ? `
            <div class="card secondary-tint">
              <div style="font-weight:750;">Paper Mode Active</div>
              <div class="muted-text">${escapeHtml(guesserName)}, look at everyone's surviving paper clues and make your guess!</div>
            </div>
          `
              : validClues.length
              ? `
            <div class="card secondary-tint">
              <div style="font-weight:750;">Surviving Clues (${validClues.length})</div>
              <div class="flow-row">
                ${validClues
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
              <div style="font-weight:750;">All clues canceled!</div>
              <div class="muted-text">Zero clues survived—take a wild guess or Skip!</div>
            </div>
          `
          }
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" data-jo-outcome="CORRECT">${svg.check} <span>Correct! (+1 Card)</span></button>
          <div class="sticky-footer-row">
            <button type="button" class="btn btn-outline flex-1" data-jo-outcome="SKIPPED">Skip (0)</button>
            <button type="button" class="btn btn-tertiary flex-1" data-jo-outcome="WRONG">Wrong (0)</button>
          </div>
        </div>
      </div>
    `;
  }

  if (jo.phase === "ROUND_OUTCOME") {
    const label =
      jo.lastOutcome === JustOneOutcome.CORRECT
        ? "Nice Guess! (+1)"
        : jo.lastOutcome === JustOneOutcome.SKIPPED
        ? "Card Skipped"
        : "Wrong Guess";
    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="jo-exit-game" aria-label="End game">${svg.back}</button>
          <div class="top-header-text">
            <h1>${label}</h1>
            <div class="subtitle">Card #${jo.cardNumberInGame} Summary</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="just_one" aria-label="How to play Just One">${svg.help}</button>
        </div>
        <div class="screen-scroll with-sticky-footer">
          ${hud}
          <div class="card ${jo.lastOutcome === JustOneOutcome.CORRECT ? "secondary-tint" : "tertiary-tint"}" style="text-align:center; align-items:center; padding:24px;">
            <span class="pill">${escapeHtml(chosenWord?.category ?? "")}</span>
            <div class="muted-text">The mystery word was</div>
            <div style="font-size:32px; font-weight:850;">${escapeHtml(chosenWord?.word ?? "")}</div>
          </div>
          ${
            jo.inputMode !== JustOneInputMode.PAPER && jo.submittedClues.length
              ? `
            <div class="card">
              <div style="font-weight:750;">Full Clue List (${jo.submittedClues.length})</div>
              <div style="display:flex; flex-direction:column; gap:8px;">
                ${jo.submittedClues
                  .map((clue) => {
                    const canceled = isJustOneClueCanceled(clue);
                    const mysteryText = chosenWord?.word ?? "";
                    const badge =
                      canceled && clue.isAutoCanceled && isHyphenatedJustOneClue(clue.rawText)
                        ? "Hyphenated"
                        : canceled && clue.isAutoCanceled && doesJustOneClueContainMysteryWord(clue.rawText, mysteryText)
                        ? "Contains Word"
                        : canceled && clue.isAutoCanceled && getJustOneClueValidationError(clue.rawText, mysteryText)
                        ? "Invalid/Acronym"
                        : canceled
                        ? "Canceled"
                        : "Valid";
                    return `
                      <div class="empire-entry ${canceled ? "fake marked" : ""}" style="cursor:default;">
                        <span class="empire-entry-name" style="font-size:17px;">${escapeHtml(clue.rawText)}</span>
                        <span class="muted-text">${escapeHtml(clue.writerName)}</span>
                        ${canceled ? `<span class="canceled-stamp">CANCELED!</span>` : ""}
                        <span class="pill ${canceled ? "tertiary-solid" : "secondary"}">${badge}</span>
                      </div>
                    `;
                  })
                  .join("")}
              </div>
            </div>
          `
              : ""
          }
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="jo-next-card">
            <span>${jo.deckRemaining > 0 ? "Next Card" : "See Final Score"}</span> ${svg.forward}
          </button>
        </div>
      </div>
    `;
  }

  // GAME_OVER
  const tier = computeJustOneTierTitle(jo.wonCount, jo.deckTotalCards);
  const correctCount = jo.history.filter((h) => h.outcome === JustOneOutcome.CORRECT).length;
  const skippedCount = jo.history.filter((h) => h.outcome === JustOneOutcome.SKIPPED).length;
  const wrongCount = jo.history.filter((h) => h.outcome === JustOneOutcome.WRONG).length;

  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="jo-over-setup" aria-label="Back to setup">${svg.back}</button>
        ${badgeJustOne(true)}
        <div class="top-header-text">
          <h1>Final Score</h1>
          <div class="subtitle">${escapeHtml(tier)}</div>
        </div>
        <button type="button" class="icon-btn" data-open-guide="just_one" aria-label="How to play Just One">${svg.help}</button>
      </div>
      <div class="screen-scroll with-sticky-footer">
        <div class="card secondary-tint" style="text-align:center; align-items:center; padding:24px;">
          <div style="font-size:44px; font-weight:900; color:var(--secondary);">${jo.wonCount} / ${jo.deckTotalCards}</div>
          <div style="font-weight:750; font-size:18px;">${escapeHtml(tier)}</div>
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
      </div>
      <div class="sticky-footer">
        <div class="sticky-footer-row">
          <button type="button" class="btn btn-outline" id="jo-over-setup-btn">Edit Setup</button>
          <button type="button" class="btn btn-secondary flex-1" id="jo-play-again">${svg.play} <span>Play Again</span></button>
        </div>
      </div>
    </div>
  `;
}

export function bindJustOneEvents(container, state, actions) {
  const jo = state.justOne;

  document.getElementById("jo-back-hub")?.addEventListener("click", () => actions.navigate("home"));
  document.getElementById("jo-exit-game")?.addEventListener("click", () => {
    showConfirmModal({
      title: "End Just One Game?",
      body: "Returning to setup will end the current deck.",
      confirmLabel: "End Game",
      onConfirm: () => actions.joResetToSetup()
    });
  });

  if (jo.phase === "SETUP") {
    container.querySelectorAll("[data-jo-play-style]").forEach((btn) => {
      btn.addEventListener("click", () => actions.joSetPlayStyle(btn.getAttribute("data-jo-play-style")));
    });
    document.getElementById("jo-room-settings-btn")?.addEventListener("click", () => actions.roomOpenRelaySettings());
    document.getElementById("jo-open-relay-modal")?.addEventListener("click", () => actions.roomOpenRelaySettings());
    const hostInput = document.getElementById("jo-host-name");
    hostInput?.addEventListener("input", (e) => {
      jo.hostNameInput = e.target.value;
      const openBtn = document.getElementById("jo-open-qr-room");
      if (openBtn) {
        const relayUrl = (
          state.room?.overrideRelayUrl ||
          state.persisted.roomConfig?.relayUrl ||
          DEFAULT_ROOM_RELAY_URL
        ).trim();
        openBtn.disabled = !jo.hostNameInput.trim() || !relayUrl || Boolean(state.room?.isConnecting);
      }
    });
    document.getElementById("jo-open-qr-room")?.addEventListener("click", () => actions.joOpenQrRoom());

    const input = document.getElementById("jo-player-input");
    input?.addEventListener("input", (e) => actions.joSetPlayerInput(e.target.value, false));
    input?.addEventListener("keydown", (e) => {
      if (e.key === "Enter") {
        e.preventDefault();
        actions.joAddPlayerFromInput();
      }
    });
    document.getElementById("jo-add-player")?.addEventListener("click", () => actions.joAddPlayerFromInput());
    document.getElementById("jo-load-all-recent")?.addEventListener("click", () => actions.joLoadAllRecent());
    bindQuickAddRecentEvents(container, {
      gamePrefix: "jo",
      onAdd: (name) => actions.joAddPlayer(name),
      actions
    });
    container.querySelectorAll("[data-jo-up]").forEach((btn) => {
      btn.addEventListener("click", () => actions.joMovePlayer(Number(btn.getAttribute("data-jo-up")), -1));
    });
    container.querySelectorAll("[data-jo-down]").forEach((btn) => {
      btn.addEventListener("click", () => actions.joMovePlayer(Number(btn.getAttribute("data-jo-down")), 1));
    });
    container.querySelectorAll("[data-jo-del]").forEach((btn) => {
      btn.addEventListener("click", () => actions.joRemovePlayer(Number(btn.getAttribute("data-jo-del"))));
    });
    document.getElementById("jo-clear-players")?.addEventListener("click", () => actions.joClearPlayers());
    container.querySelectorAll("[data-jo-input-mode]").forEach((btn) => {
      btn.addEventListener("click", () => actions.joSetInputMode(btn.getAttribute("data-jo-input-mode")));
    });
    container.querySelectorAll("[data-jo-deck-mode]").forEach((btn) => {
      btn.addEventListener("click", () => actions.joSetDeckLengthMode(btn.getAttribute("data-jo-deck-mode")));
    });
    container.querySelectorAll("[data-jo-pack]").forEach((btn) => {
      btn.addEventListener("click", () => actions.joTogglePack(btn.getAttribute("data-jo-pack")));
    });
    document.getElementById("jo-select-all-packs")?.addEventListener("click", () => actions.joSelectAllPacks());
    document.getElementById("jo-clear-packs")?.addEventListener("click", () => actions.joClearPacks());
    document.getElementById("jo-start-game")?.addEventListener("click", () => actions.joStartGame());
  }

  if (jo.phase === "PICK_NUMBER") {
    document.getElementById("jo-skip-card")?.addEventListener("click", () => actions.joSkipCard());
    document.getElementById("jo-skip-guesser")?.addEventListener("click", () => actions.joSkipGuesser());
    container.querySelectorAll("[data-jo-slot]").forEach((btn) => {
      btn.addEventListener("click", () => actions.joSelectSlot(Number(btn.getAttribute("data-jo-slot"))));
    });
  }

  if (jo.phase === "WRITE_CLUES") {
    document.getElementById("jo-skip-card")?.addEventListener("click", () => actions.joSkipCard());
    document.getElementById("jo-skip-guesser")?.addEventListener("click", () => actions.joSkipGuesser());
    container.querySelectorAll("[data-jo-writer]").forEach((btn) => {
      btn.addEventListener("click", () => actions.joOpenWriterClue(Number(btn.getAttribute("data-jo-writer"))));
    });
    container.querySelectorAll("[data-jo-skip-writer]").forEach((btn) => {
      btn.addEventListener("click", (e) => {
        e.stopPropagation();
        actions.joSkipWriter(Number(btn.getAttribute("data-jo-skip-writer")));
      });
    });
    document.getElementById("jo-to-review")?.addEventListener("click", () => actions.joProceedToReview());
  }

  if (jo.phase === "CLUE_ENTRY") {
    attachHoldToReveal(document.getElementById("jo-hold-card"), document.getElementById("jo-hold-bar"), () => actions.joUnlockClueView());
    container.querySelectorAll("[data-jo-clue-draft]").forEach((el) => {
      el.addEventListener("input", (e) => {
        actions.joUpdateClueDraft(Number(el.getAttribute("data-jo-clue-draft")), e.target.value);
      });
    });
    document.getElementById("jo-clue-cancel")?.addEventListener("click", () => actions.joCloseWriterClue());
    document.getElementById("jo-submit-clue")?.addEventListener("click", () => actions.joSubmitWriterClue());
  }

  if (jo.phase === "PAPER_REVEAL") {
    document.getElementById("jo-skip-card")?.addEventListener("click", () => actions.joSkipCard());
    document.getElementById("jo-skip-guesser")?.addEventListener("click", () => actions.joSkipGuesser());
    document.getElementById("jo-paper-to-guess")?.addEventListener("click", () => actions.joPaperToGuess());
  }

  if (jo.phase === "REVIEW_CLUES") {
    document.getElementById("jo-skip-card")?.addEventListener("click", () => actions.joSkipCard());
    container.querySelectorAll("[data-jo-toggle-clue]").forEach((btn) => {
      btn.addEventListener("click", () => actions.joToggleClueCanceled(btn.getAttribute("data-jo-toggle-clue")));
    });
    document.getElementById("jo-confirm-clues")?.addEventListener("click", () => actions.joConfirmCluesForGuesser());
  }

  if (jo.phase === "GUESS_WORD") {
    container.querySelectorAll("[data-jo-outcome]").forEach((btn) => {
      btn.addEventListener("click", () => actions.joRecordOutcome(btn.getAttribute("data-jo-outcome")));
    });
  }

  if (jo.phase === "ROUND_OUTCOME") {
    document.getElementById("jo-next-card")?.addEventListener("click", () => actions.joAdvanceAfterOutcome());
  }

  if (jo.phase === "GAME_OVER") {
    document.getElementById("jo-over-setup")?.addEventListener("click", () => actions.joResetToSetup());
    document.getElementById("jo-over-setup-btn")?.addEventListener("click", () => actions.joResetToSetup());
    document.getElementById("jo-play-again")?.addEventListener("click", () => actions.joStartGame());
  }
}
