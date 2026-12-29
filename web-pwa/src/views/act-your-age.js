import { ageBracketBadgeHtml, badgeActYourAge, svg } from "../icons.js";
import {
  ACT_YOUR_AGE_HAND_SIZE,
  MAX_ACT_YOUR_AGE,
  MIN_ACT_YOUR_AGE,
  MIN_ACT_YOUR_AGE_PLAYERS,
  ageBracketLabelAndTip,
  getOrderedActYourAgeGuessers,
  isPackForActYourAge,
  resolveItemAddedAtMs
} from "../logic.js";
import { DEFAULT_ROOM_RELAY_URL } from "../room-client.js";
import {
  attachHoldToReveal,
  bindQuickAddRecentEvents,
  escapeHtml,
  renderQuickAddRecentSection,
  showAyaOverrideModal,
  showConfirmModal
} from "./components.js";

export function extractActYourAgeCards(allPacks) {
  const seen = new Set();
  const cards = [];
  allPacks.filter(isPackForActYourAge).forEach((pack) => {
    (pack.wordItems ?? []).forEach((w) => {
      const q = (w.word ?? "").trim();
      const norm = q.toLowerCase();
      if (q && seen.add(norm)) {
        cards.push({
          id: w.id,
          category: w.category || pack.title,
          question: q,
          addedAtMs: resolveItemAddedAtMs(w)
        });
      }
    });
  });
  return cards;
}

export function renderActYourAgeScreen(state) {
  const aya = state.actYourAge;
  const recent = state.persisted.recentPlayers ?? [];
  const allCards = extractActYourAgeCards(state.allPacks);

  if (aya.phase === "SETUP") {
    const count = aya.circlePlayers.length;
    const isOwnDevice = aya.playStyle === "OWN_DEVICE";
    const relayUrl = (
      state.room?.overrideRelayUrl ||
      state.persisted.roomConfig?.relayUrl ||
      DEFAULT_ROOM_RELAY_URL
    ).trim();
    const minCardsNeeded = Math.max(MIN_ACT_YOUR_AGE_PLAYERS, isOwnDevice ? MIN_ACT_YOUR_AGE_PLAYERS : count) * ACT_YOUR_AGE_HAND_SIZE;
    const hasEnoughCards = allCards.length >= minCardsNeeded;
    const canStart = isOwnDevice
      ? (aya.hostNameInput || "").trim().length > 0 && hasEnoughCards && Boolean(relayUrl) && !state.room?.isConnecting
      : count >= MIN_ACT_YOUR_AGE_PLAYERS && hasEnoughCards;
    const quickNames = recent.filter(
      (r) => !aya.circlePlayers.some((p) => p.toLowerCase() === r.toLowerCase())
    );
    const totalTurns = count * aya.rotationsCount;

    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="aya-back-hub" aria-label="Back to games hub">${svg.back}</button>
          ${badgeActYourAge(true)}
          <div class="top-header-text">
            <h1>Act Your Age</h1>
            <div class="subtitle">Secret age 1–100 · Character improv</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="act_your_age" aria-label="How to play Act Your Age">${svg.help}</button>
        </div>

        <div class="screen-scroll with-sticky-footer">
          <div class="card secondary-tint">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Play Style</div>
              <button type="button" class="btn-text" id="aya-room-settings-btn" style="min-height:36px; padding:4px 8px; color:var(--secondary);">${svg.settings} <span>Relay</span></button>
            </div>
            <div class="flow-row">
              <button type="button" class="chip ${isOwnDevice ? "selected-secondary" : ""}" data-aya-play-style="OWN_DEVICE">${svg.qrCode} <span>Own-Device Room (QR)</span></button>
              <button type="button" class="chip ${!isOwnDevice ? "selected-secondary" : ""}" data-aya-play-style="PASS_AND_PLAY">Pass &amp; Play (1 Phone)</button>
            </div>
            <div class="muted-text">
              ${
                isOwnDevice
                  ? "Everyone holds their own 5-card hand, picks secretly at once, reads aloud around the circle, and submits secret guesses simultaneously."
                  : "Pass one device around the circle (works 100% offline)."
              }
            </div>
          </div>

          ${
            isOwnDevice
              ? `
            <div class="card">
              <div style="font-weight:750; font-size:17px;">Your Host Name (Plays in Circle)</div>
              <input id="aya-host-name" class="field secondary" type="text" maxlength="24" placeholder="Enter your name" value="${escapeHtml(aya.hostNameInput)}" autocomplete="off" />
              <div class="row-between">
                <span class="muted-text">${relayUrl ? "Cloudflare relay ready" : "Configure Cloudflare Worker URL first"}</span>
                <button type="button" class="btn btn-outline btn-sm" id="aya-open-relay-modal">${relayUrl ? "Edit Relay" : "Set Relay URL"}</button>
              </div>
            </div>
          `
              : `
          <div class="card">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Players (Circle Order)</div>
              <span class="pill secondary">${count} players</span>
            </div>
            <div class="muted-text">Everyone gets 5 question cards and acts a secret age (1–100) in circle order.</div>
            ${
              count === 0 && recent.length >= MIN_ACT_YOUR_AGE_PLAYERS
                ? `<button type="button" class="btn btn-outline btn-sm" id="aya-load-all-recent">${svg.groups} <span>Use Recent Circle (${recent.length} players)</span></button>`
                : ""
            }
            <div class="input-row">
              <input id="aya-player-input" class="field secondary" type="text" placeholder="Enter player name" value="${escapeHtml(aya.playerNameInput)}" autocomplete="off" />
              <button type="button" class="btn btn-secondary" id="aya-add-player">${svg.add} <span>Add</span></button>
            </div>
            ${aya.inputError ? `<div class="error-text">${escapeHtml(aya.inputError)}</div>` : ""}

            ${renderQuickAddRecentSection({
              quickNames,
              gamePrefix: "aya",
              accentColorVar: "var(--secondary)"
            })}

            ${
              count > 0
                ? `
              <div style="display:flex; flex-direction:column; gap:8px;">
                <div class="row-between">
                  <span class="muted-text">Seating order</span>
                  <button type="button" class="btn-text" id="aya-clear-players" style="padding:2px 6px; min-height:32px; color:var(--secondary);">Clear</button>
                </div>
                ${aya.circlePlayers
                  .map(
                    (name, idx) => `
                  <div class="list-row">
                    <span class="order-badge secondary">${idx + 1}</span>
                    <span style="flex:1; font-weight:650;">${escapeHtml(name)}</span>
                    <button type="button" class="icon-btn" data-aya-up="${idx}" ${idx === 0 ? "disabled" : ""} aria-label="Move up">${svg.up}</button>
                    <button type="button" class="icon-btn" data-aya-down="${idx}" ${idx === count - 1 ? "disabled" : ""} aria-label="Move down">${svg.down}</button>
                    <button type="button" class="icon-btn" data-aya-del="${idx}" aria-label="Remove">${svg.close}</button>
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
              <div class="row-gap" style="gap:8px;">
                <span style="color:var(--secondary); display:inline-flex;">${svg.repeat}</span>
                <div style="font-weight:750; font-size:17px;">Rounds (Circle Rotations)</div>
              </div>
              ${!isOwnDevice && count >= MIN_ACT_YOUR_AGE_PLAYERS ? `<span class="pill secondary">${totalTurns} total turns</span>` : ""}
            </div>
            <div class="muted-text">Each player becomes the Actor once per round.</div>
            <div class="flow-row">
              ${[1, 2, 3]
                .map(
                  (r) =>
                    `<button type="button" class="chip ${aya.rotationsCount === r ? "selected-secondary" : ""}" data-aya-rot="${r}">${r} ${r === 1 ? "Round" : "Rounds"}</button>`
                )
                .join("")}
            </div>
          </div>

          <div class="card low">
            <div class="row-between">
              <div style="font-weight:750; font-size:16px;">Mixed Question Deck</div>
              <span class="pill secondary">${allCards.length} cards</span>
            </div>
            <div class="muted-text">Auto-updates from GitHub weekly drops. Each player holds 5 cards and draws 1 replacement after asking.</div>
          </div>
        </div>

        <div class="sticky-footer">
          ${
            !canStart
              ? `<div class="muted-text">${
                  isOwnDevice
                    ? !relayUrl
                      ? "Set your Cloudflare Worker URL in Relay Settings to open a QR room."
                      : !(aya.hostNameInput || "").trim()
                      ? "Enter your Host name to open the room."
                      : `Need at least ${minCardsNeeded} Act Your Age questions in Packs.`
                    : count < MIN_ACT_YOUR_AGE_PLAYERS
                    ? `Add at least ${MIN_ACT_YOUR_AGE_PLAYERS} players to start.`
                    : `Need at least ${minCardsNeeded} Act Your Age questions in Packs.`
                }</div>`
              : ""
          }
          ${
            isOwnDevice
              ? `<button type="button" class="btn btn-secondary full" id="aya-open-qr-room" ${canStart ? "" : "disabled"}>
                  ${svg.qrCode} <span>${state.room?.isConnecting ? "Creating Room..." : "Open QR Room"}</span>
                </button>`
              : `<button type="button" class="btn btn-secondary full" id="aya-start-game" ${canStart ? "" : "disabled"}>
                  ${svg.play} <span>Start Game</span>
                </button>`
          }
        </div>
      </div>
    `;
  }

  const activeTurnHeader = (title) => `
    <div class="top-header">
      <button type="button" class="icon-btn" id="aya-exit-game" aria-label="Leave Act Your Age">${svg.back}</button>
      ${badgeActYourAge(true)}
      <div class="top-header-text">
        <h1>${escapeHtml(title)}</h1>
        <div class="subtitle">Rotation ${aya.currentRotation}/${aya.rotationsCount} · Turn ${aya.turnIndexInGame + 1}/${aya.totalTurnsInGame}</div>
      </div>
      <button type="button" class="icon-btn" data-open-guide="act_your_age" aria-label="How to play Act Your Age">${svg.help}</button>
    </div>
  `;

  const currentActor = aya.players[aya.actorIndex];
  const guessers = getOrderedActYourAgeGuessers(aya.players, aya.actorIndex);
  const currentGuesser = guessers[aya.guesserProgressIndex];

  if (aya.phase === "ACTOR_REVEAL") {
    const [bracketTitle, bracketTip] = ageBracketLabelAndTip(aya.currentSecretAge);
    return `
      <div class="screen-frame">
        ${activeTurnHeader(`Actor: ${currentActor?.name ?? ""}`)}
        <div class="screen-scroll with-sticky-footer">
          <button type="button" class="btn btn-outline full" id="aya-skip-actor">
            ${svg.skipNext} <span>Skip Actor (Stays in Circle)</span>
          </button>
          <div class="card secondary-tint" style="text-align:center; align-items:center; padding:14px 16px;">
            <span class="pill secondary">Actor This Turn</span>
            <div style="font-size:30px; font-weight:900; line-height:1.15;">${escapeHtml(currentActor?.name ?? "")}</div>
          </div>
          ${
            !aya.actorAgeUnlocked
              ? `
            <div class="card low" style="padding:12px 14px;">
              <span class="pill secondary">Private for ${escapeHtml(currentActor?.name ?? "")}</span>
              <div class="muted-text">Pass the phone to ${escapeHtml(currentActor?.name ?? "")} alone. Hold below to peek at your secret age (1–100).</div>
            </div>
            <div class="hold-card secondary" id="aya-hold-card" role="button" tabindex="0">
              <div style="font-size:22px; font-weight:800;">Press &amp; Hold to See Secret Age</div>
              <div class="muted-text">Stay in character—never state your number or birth year!</div>
              <div class="hold-progress-bar" id="aya-hold-bar" style="width:0%;"></div>
            </div>
          `
              : `
            <div class="card secondary-tint" style="text-align:center; align-items:center; padding:26px 20px;">
              <span class="pill secondary">Your Secret Age</span>
              ${ageBracketBadgeHtml(aya.currentSecretAge)}
              <div class="age-hero-num" style="color:var(--secondary);">${aya.currentSecretAge}</div>
              <div style="font-size:19px; font-weight:800;">${escapeHtml(bracketTitle)}</div>
              <div class="muted-text" style="font-size:14px; line-height:1.45;">${escapeHtml(bracketTip)}</div>
              <div class="pill primary" style="margin-top:6px;">+1 pt per exact guess · −1 pt if nobody within 10</div>
            </div>
          `
          }
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="aya-actor-done" ${aya.actorAgeUnlocked ? "" : "disabled"}>
            ${svg.check} <span>Hide Age &amp; Start Questions</span>
          </button>
        </div>
      </div>
    `;
  }

  if (aya.phase === "QUESTION_HANDOFF") {
    return `
      <div class="screen-frame">
        ${activeTurnHeader("Secret Question Pick")}
        <div class="screen-scroll" style="justify-content:center;">
          <div class="row-gap" style="gap:8px;">
            <button type="button" class="btn btn-outline flex-1" id="aya-redraw-questions">
              ${svg.shuffle} <span>Redraw Hands</span>
            </button>
            <button type="button" class="btn btn-outline flex-1" id="aya-skip-guesser">
              ${svg.skipNext} <span>Skip ${escapeHtml(currentGuesser?.name ?? "Player")}</span>
            </button>
          </div>
          <div class="card secondary-tint" style="text-align:center; align-items:center; padding:24px 20px;">
            <div class="hero-circle secondary">${svg.lock}</div>
            <span class="pill secondary">Secret Pick ${aya.guesserProgressIndex + 1} of ${guessers.length}</span>
            <div style="font-size:28px; font-weight:900; line-height:1.15;">${escapeHtml(currentGuesser?.name ?? "")}</div>
            <div class="muted-text" style="font-size:14px; line-height:1.45;">
              Pass phone to ${escapeHtml(currentGuesser?.name ?? "")} to lock in 1 question card in secret!
            </div>
          </div>
          <div class="hold-card secondary compact" id="aya-show-hand" role="button" tabindex="0">
            <div style="font-size:17px; font-weight:850;">Press &amp; Hold: View My 5 Question Cards</div>
            <div class="muted-text" style="font-size:12px;">Confirm you are ${escapeHtml(currentGuesser?.name ?? "")} before unlocking</div>
            <div class="hold-progress-bar" id="aya-show-hand-bar" style="width:0%;"></div>
          </div>
        </div>
      </div>
    `;
  }

  if (aya.phase === "QUESTION_PICK") {
    const hand = currentGuesser ? aya.handsByPlayerId[currentGuesser.id] ?? [] : [];
    const newCardId = currentGuesser ? aya.lastDrawnCardIdByPlayer[currentGuesser.id] : null;
    return `
      <div class="screen-frame">
        ${activeTurnHeader(`${currentGuesser?.name ?? ""}'s 5 Cards`)}
        <div class="screen-scroll with-sticky-footer">
          <div class="row-gap" style="gap:8px;">
            <button type="button" class="btn btn-outline flex-1" id="aya-redraw-questions">
              ${svg.shuffle} <span>Redraw Hands</span>
            </button>
            <button type="button" class="btn btn-outline flex-1" id="aya-skip-guesser">
              ${svg.skipNext} <span>Skip ${escapeHtml(currentGuesser?.name ?? "Player")}</span>
            </button>
          </div>
          <div class="card secondary-tint" style="padding:14px 16px;">
            <div class="row-between">
              <span class="pill secondary">Picking Question for ${escapeHtml(currentActor?.name ?? "")}</span>
              <span class="pill">Deck: ${aya.drawPile.length} left</span>
            </div>
            <div style="font-size:28px; font-weight:900; line-height:1.15; margin-top:4px;">${escapeHtml(currentGuesser?.name ?? "")}</div>
          </div>
          <div style="display:flex; flex-direction:column; gap:10px;">
            ${hand
              .map((card) => {
                const selected = aya.selectedCardIdForTurn === card.id;
                const isNew = card.id === newCardId;
                return `
                  <button type="button" class="list-row card clickable ${selected ? "secondary-tint" : ""}" style="align-items:flex-start; gap:8px; padding:14px;" data-aya-pick-card="${escapeHtml(card.id)}">
                    <div class="row-between" style="width:100%;">
                      <span class="pill">${escapeHtml(card.category || "Mixed")}</span>
                      <div class="row-gap" style="gap:6px;">
                        ${isNew ? `<span class="pill buttercream">New Draw</span>` : ""}
                        ${selected ? `<span class="pill secondary">${svg.check} Selected</span>` : ""}
                      </div>
                    </div>
                    <div style="font-weight:700; font-size:15px; line-height:1.35; text-align:left;">${escapeHtml(card.question)}</div>
                  </button>
                `;
              })
              .join("")}
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="aya-lock-question" ${aya.selectedCardIdForTurn ? "" : "disabled"}>
            ${svg.check} <span>Lock In Secret Question — Keep 4 &amp; Draw 1</span>
          </button>
        </div>
      </div>
    `;
  }

  if (aya.phase === "QUESTION_READOUT") {
    const asked = aya.askedQuestionsThisTurn ?? [];
    const checkedCount = aya.readCheckedIndices.size;
    return `
      <div class="screen-frame">
        ${activeTurnHeader("Group Q&A Read-Out")}
        <div class="screen-scroll with-sticky-footer">
          <button type="button" class="btn btn-outline full" id="aya-redraw-questions">
            ${svg.shuffle} <span>Skip &amp; Redraw All Questions</span>
          </button>
          <div class="card secondary-tint">
            <div class="row-between">
              <span class="pill secondary">Actor Answering</span>
              <span class="pill">${checkedCount}/${asked.length} read</span>
            </div>
            <div style="font-size:28px; font-weight:900; line-height:1.15;">${escapeHtml(currentActor?.name ?? "")}</div>
            <div class="muted-text">Start with the player to ${escapeHtml(currentActor?.name ?? "the Actor")}'s left and go around the circle while ${escapeHtml(currentActor?.name ?? "")} answers in character. Tap each card once answered.</div>
          </div>

          <div style="display:flex; flex-direction:column; gap:10px;">
            ${asked
              .map((entry, idx) => {
                const done = aya.readCheckedIndices.has(idx);
                return `
                  <button type="button" class="list-row card clickable ${done ? "secondary-tint" : ""}" style="align-items:flex-start; gap:8px; padding:14px;" data-aya-read="${idx}">
                    <div class="row-between" style="width:100%;">
                      <div class="row-gap" style="gap:8px;">
                        <span class="order-badge secondary">${idx + 1}</span>
                        <span style="font-weight:750;">${escapeHtml(entry.askerName)} asks:</span>
                      </div>
                      <span class="pill ${done ? "secondary" : ""}">${done ? "Answered" : "Tap"}</span>
                    </div>
                    <div style="font-size:16px; font-weight:650; line-height:1.35; text-align:left;">"${escapeHtml(entry.question)}"</div>
                  </button>
                  <div style="display:flex; justify-content:flex-end; margin-top:-4px;">
                    <button type="button" class="btn btn-outline btn-sm" data-aya-swap-q="${escapeHtml(entry.askerId)}">${svg.shuffle} <span>Swap Question</span></button>
                  </div>
                `;
              })
              .join("")}
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="aya-to-guesses">
            <span>Everyone Answered — Start Secret Guesses</span> ${svg.forward}
          </button>
        </div>
      </div>
    `;
  }

  if (aya.phase === "GUESS_HANDOFF") {
    const asked = aya.askedQuestionsThisTurn ?? [];
    return `
      <div class="screen-frame">
        ${activeTurnHeader("Secret Age Guesses")}
        <div class="screen-scroll">
          <button type="button" class="btn btn-outline full" id="aya-skip-guesser">
            ${svg.skipNext} <span>Skip ${escapeHtml(currentGuesser?.name ?? "Player")} (This Turn)</span>
          </button>
          <div class="card secondary-tint" style="text-align:center; align-items:center; padding:22px 20px;">
            <div class="hero-circle secondary">${svg.cake}</div>
            <span class="pill secondary">Guess ${aya.guesserProgressIndex + 1} of ${guessers.length}</span>
            <div style="font-size:28px; font-weight:900; line-height:1.15;">${escapeHtml(currentGuesser?.name ?? "")}</div>
            <div class="muted-text" style="font-size:14px;">Pass phone to ${escapeHtml(currentGuesser?.name ?? "")} to enter a private age guess from 1–100!</div>
          </div>

          <div class="hold-card secondary compact" id="aya-open-guess" role="button" tabindex="0">
            <div style="font-size:17px; font-weight:850;">Press &amp; Hold: Enter Secret Age Guess</div>
            <div class="muted-text" style="font-size:12px;">Confirm you are ${escapeHtml(currentGuesser?.name ?? "")} before guessing</div>
            <div class="hold-progress-bar" id="aya-open-guess-bar" style="width:0%;"></div>
          </div>

          <div class="card low" style="padding:12px 14px; gap:8px;">
            <button type="button" class="row-between" id="aya-toggle-recap" style="background:none; border:none; padding:0; width:100%; cursor:pointer; color:var(--ink);">
              <span style="font-weight:750; font-size:14px;">Questions Asked This Turn (${asked.length})</span>
              <span style="display:inline-flex;">${aya.recapExpanded ? svg.expandLess : svg.expandMore}</span>
            </button>
            ${
              aya.recapExpanded
                ? `<div style="display:flex; flex-direction:column; gap:6px; padding-top:4px;">
                    ${asked
                      .map(
                        (e) =>
                          `<div class="muted-text" style="font-size:13px;"><strong>${escapeHtml(e.askerName)}:</strong> ${escapeHtml(e.question)}</div>`
                      )
                      .join("")}
                  </div>`
                : ""
            }
          </div>
        </div>
      </div>
    `;
  }

  if (aya.phase === "GUESS_INPUT") {
    const parsed = parseInt(aya.guessDraft, 10);
    const isValid = Number.isInteger(parsed) && parsed >= MIN_ACT_YOUR_AGE && parsed <= MAX_ACT_YOUR_AGE;
    return `
      <div class="screen-frame">
        ${activeTurnHeader(`${currentGuesser?.name ?? ""}'s Guess`)}
        <div class="screen-scroll with-sticky-footer" style="align-items:center;">
          <button type="button" class="btn btn-outline full" id="aya-skip-guesser">
            ${svg.skipNext} <span>Skip ${escapeHtml(currentGuesser?.name ?? "Player")} (This Turn)</span>
          </button>
          <div class="card secondary-tint" style="width:100%; text-align:center; align-items:center; padding:16px;">
            <span class="pill secondary">Guesser · Secret Guess (1–100)</span>
            <div style="font-size:26px; font-weight:900; line-height:1.15;">${escapeHtml(currentGuesser?.name ?? "")}</div>
            <div class="age-hero-num" style="color:var(--secondary);">${escapeHtml(aya.guessDraft || "—")}</div>
            <div class="muted-text">How old is ${escapeHtml(currentActor?.name ?? "the Actor")} acting?</div>
          </div>

          <div class="nudge-row">
            ${[-5, -1, 1, 5]
              .map(
                (d) =>
                  `<button type="button" class="chip" style="justify-content:center; font-weight:750;" data-aya-nudge="${d}">${d > 0 ? `+${d}` : d}</button>`
              )
              .join("")}
          </div>

          <div class="keypad-grid">
            ${["1", "2", "3", "4", "5", "6", "7", "8", "9"]
              .map((d) => `<button type="button" class="keypad-btn" data-aya-key="${d}">${d}</button>`)
              .join("")}
            <button type="button" class="keypad-btn muted" data-aya-key="CLEAR">Clear</button>
            <button type="button" class="keypad-btn" data-aya-key="0">0</button>
            <button type="button" class="keypad-btn muted" data-aya-key="BACK" aria-label="Backspace">${svg.backspace}</button>
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="aya-lock-guess" ${isValid ? "" : "disabled"}>
            ${svg.check} <span>Lock In Guess (${isValid ? parsed : "—"})</span>
          </button>
        </div>
      </div>
    `;
  }

  if (aya.phase === "TURN_RESULTS") {
    const res = aya.lastTurnResult;
    if (!res) return "";
    const [bracketTitle] = ageBracketLabelAndTip(res.secretAge);
    const isTie = res.closestPlayerIds.size > 1;
    const isLastTurn = aya.turnIndexInGame + 1 >= aya.totalTurnsInGame;
    const nextActor = !isLastTurn ? aya.players[(aya.actorIndex + 1) % aya.players.length] : null;
    const sortedStandings = [...aya.players].sort(
      (a, b) =>
        b.score - a.score ||
        b.exactHitsAsGuesser - a.exactHitsAsGuesser ||
        b.closestWins - a.closestWins ||
        a.circleIndex - b.circleIndex
    );

    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="aya-exit-game" aria-label="Leave Act Your Age">${svg.back}</button>
          ${badgeActYourAge(true)}
          <div class="top-header-text">
            <h1>Turn ${res.turnNumber} Results</h1>
            <div class="subtitle">Rotation ${res.rotationNumber} of ${aya.rotationsCount}</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="act_your_age" aria-label="How to play Act Your Age">${svg.help}</button>
        </div>

        <div class="screen-scroll with-sticky-footer">
          <div class="card secondary-tint" style="text-align:center; align-items:center; padding:22px;">
            <span class="pill secondary">${escapeHtml(res.actorName)}'s Secret Age</span>
            ${ageBracketBadgeHtml(res.secretAge)}
            <div class="age-hero-num" style="color:var(--secondary);">${res.secretAge}</div>
            <div style="font-weight:750;">${escapeHtml(bracketTitle)}</div>
          </div>

          ${
            (() => {
              const exactCount = Number.isInteger(res.exactMatchCount)
                ? res.exactMatchCount
                : res.exactMatchAwardedToActor
                ? 1
                : 0;
              if (exactCount > 0) {
                return `
            <div class="card primary-tint">
              <div style="font-weight:800; font-size:16px;">Spot-On Acting! Exact Match Bonus</div>
              <div class="muted-text">${escapeHtml(res.actorName)} earns <strong>+${exactCount} bonus ${exactCount === 1 ? "point" : "points"}</strong> (${exactCount} exact ${exactCount === 1 ? "guess" : "guesses"})!</div>
            </div>
          `;
              }
              if (res.actorMissedPenalty) {
                return `
            <div class="card" style="background:var(--error-container, #fce8e6); border-color:var(--error, #b3261e);">
              <div style="font-weight:800; font-size:16px; color:var(--on-error-container, #410e0b);">Nobody Within 10 Years (−1 pt)</div>
              <div class="muted-text" style="color:var(--on-error-container, #410e0b);">The closest guess was off by ${res.minDistance} years. ${escapeHtml(res.actorName)} loses <strong>1 point</strong>!</div>
            </div>
          `;
              }
              return "";
            })()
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
                <button type="button" class="btn btn-outline btn-sm" data-aya-edit-guess="${escapeHtml(g.playerId)}" data-aya-edit-name="${escapeHtml(g.playerName)}" data-aya-existing-age="${g.guessedAge}" aria-label="Edit ${escapeHtml(g.playerName)}'s guess">${svg.edit} <span>Edit</span></button>
              </div>
            `
              )
              .join("")}
            ${guessers
              .filter((p) => !res.guessOutcomes.some((o) => o.playerId === p.id))
              .map(
                (p) => `
              <div class="list-row" style="border-style:dashed;">
                <div style="flex:1; min-width:0;">
                  <div style="font-weight:700;">${escapeHtml(p.name)}</div>
                  <div class="muted-text">No guess recorded</div>
                </div>
                <button type="button" class="btn btn-outline btn-sm" data-aya-edit-guess="${escapeHtml(p.id)}" data-aya-edit-name="${escapeHtml(p.name)}" data-aya-existing-age="" aria-label="Enter guess for ${escapeHtml(p.name)}">${svg.edit} <span>Enter Guess</span></button>
              </div>
            `
              )
              .join("")}
          </div>

          <div style="font-weight:750; font-size:16px; margin-top:4px;">Live Scoreboard</div>
          <div style="display:flex; flex-direction:column; gap:8px;">
            ${sortedStandings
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
        </div>

        <div class="sticky-footer">
          <button type="button" class="btn btn-secondary full" id="aya-next-turn">
            <span>${isLastTurn ? "See Final Winner" : `Next Turn: ${escapeHtml(nextActor?.name ?? "")}`}</span> ${svg.forward}
          </button>
        </div>
      </div>
    `;
  }

  // GAME_OVER
  const standings = [...aya.players].sort(
    (a, b) =>
      b.score - a.score ||
      b.exactHitsAsGuesser - a.exactHitsAsGuesser ||
      b.closestWins - a.closestWins ||
      a.circleIndex - b.circleIndex
  );
  const topScore = standings[0]?.score ?? 0;
  const winners = standings.filter((p) => p.score === topScore);
  const winnerHeadline =
    winners.length > 1
      ? `Tie Win: ${winners.map((w) => w.name).join(" & ")}!`
      : `${winners[0]?.name ?? "Winner"} Wins!`;

  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="aya-over-setup" aria-label="Back to setup">${svg.back}</button>
        ${badgeActYourAge(true)}
        <div class="top-header-text">
          <h1>Final Standings</h1>
          <div class="subtitle">${aya.rotationsCount} ${aya.rotationsCount === 1 ? "round" : "rounds"} · ${aya.totalTurnsInGame} turns</div>
        </div>
        <button type="button" class="icon-btn" data-open-guide="act_your_age" aria-label="How to play Act Your Age">${svg.help}</button>
      </div>
      <div class="screen-scroll with-sticky-footer">
        <div class="card secondary-tint" style="text-align:center; align-items:center; padding:24px;">
          <div style="color:var(--secondary);">${svg.trophy}</div>
          <span class="pill secondary">${topScore} ${Math.abs(topScore) === 1 ? "point" : "points"}</span>
          <div style="font-size:26px; font-weight:900;">${escapeHtml(winnerHeadline)}</div>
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
              <span class="pill ${p.score === topScore ? "secondary" : ""}">${p.score} ${Math.abs(p.score) === 1 ? "pt" : "pts"}</span>
            </div>
          `
            )
            .join("")}
        </div>
      </div>

      <div class="sticky-footer">
        <div class="sticky-footer-row">
          <button type="button" class="btn btn-outline" id="aya-edit-setup">Edit Setup</button>
          <button type="button" class="btn btn-outline" id="aya-all-games">All Games</button>
          <button type="button" class="btn btn-secondary flex-1" id="aya-play-again">${svg.play} <span>Play Again</span></button>
        </div>
      </div>
    </div>
  `;
}

export function bindActYourAgeEvents(container, state, actions) {
  const aya = state.actYourAge;

  document.getElementById("aya-back-hub")?.addEventListener("click", () => actions.navigate("home"));
  document.getElementById("aya-exit-game")?.addEventListener("click", () => {
    showConfirmModal({
      title: "Leave Act Your Age?",
      body: "Returning to Setup will end the current game and reset turn scores.",
      confirmLabel: "End Game",
      onConfirm: () => actions.ayaResetToSetup()
    });
  });

  if (aya.phase === "SETUP") {
    container.querySelectorAll("[data-aya-play-style]").forEach((btn) => {
      btn.addEventListener("click", () => actions.ayaSetPlayStyle(btn.getAttribute("data-aya-play-style")));
    });
    document.getElementById("aya-room-settings-btn")?.addEventListener("click", () => actions.roomOpenRelaySettings());
    document.getElementById("aya-open-relay-modal")?.addEventListener("click", () => actions.roomOpenRelaySettings());
    const hostInput = document.getElementById("aya-host-name");
    hostInput?.addEventListener("input", (e) => {
      aya.hostNameInput = e.target.value;
      const openBtn = document.getElementById("aya-open-qr-room");
      if (openBtn) {
        const relayUrl = (
          state.room?.overrideRelayUrl ||
          state.persisted.roomConfig?.relayUrl ||
          DEFAULT_ROOM_RELAY_URL
        ).trim();
        openBtn.disabled = !aya.hostNameInput.trim() || !relayUrl || Boolean(state.room?.isConnecting);
      }
    });
    document.getElementById("aya-open-qr-room")?.addEventListener("click", () => actions.ayaOpenQrRoom());

    const input = document.getElementById("aya-player-input");
    input?.addEventListener("input", (e) => actions.ayaSetPlayerInput(e.target.value));
    input?.addEventListener("keydown", (e) => {
      if (e.key === "Enter") {
        e.preventDefault();
        actions.ayaAddPlayerFromInput();
      }
    });
    document.getElementById("aya-add-player")?.addEventListener("click", () => actions.ayaAddPlayerFromInput());
    document.getElementById("aya-load-all-recent")?.addEventListener("click", () => actions.ayaLoadAllRecent());
    bindQuickAddRecentEvents(container, {
      gamePrefix: "aya",
      onAdd: (name) => actions.ayaAddPlayer(name),
      actions
    });
    container.querySelectorAll("[data-aya-up]").forEach((btn) => {
      btn.addEventListener("click", () => actions.ayaMovePlayer(Number(btn.getAttribute("data-aya-up")), -1));
    });
    container.querySelectorAll("[data-aya-down]").forEach((btn) => {
      btn.addEventListener("click", () => actions.ayaMovePlayer(Number(btn.getAttribute("data-aya-down")), 1));
    });
    container.querySelectorAll("[data-aya-del]").forEach((btn) => {
      btn.addEventListener("click", () => actions.ayaRemovePlayer(Number(btn.getAttribute("data-aya-del"))));
    });
    document.getElementById("aya-clear-players")?.addEventListener("click", () => actions.ayaClearPlayers());
    container.querySelectorAll("[data-aya-rot]").forEach((btn) => {
      btn.addEventListener("click", () => actions.ayaSetRotations(Number(btn.getAttribute("data-aya-rot"))));
    });
    document.getElementById("aya-start-game")?.addEventListener("click", () => actions.ayaStartGame());
  }

  if (aya.phase === "ACTOR_REVEAL") {
    attachHoldToReveal(document.getElementById("aya-hold-card"), document.getElementById("aya-hold-bar"), () => actions.ayaUnlockActorAge());
    document.getElementById("aya-actor-done")?.addEventListener("click", () => actions.ayaProceedFromActorReveal());
    document.getElementById("aya-skip-actor")?.addEventListener("click", () => actions.ayaSkipActor());
  }

  if (aya.phase === "QUESTION_HANDOFF") {
    attachHoldToReveal(document.getElementById("aya-show-hand"), document.getElementById("aya-show-hand-bar"), () => actions.ayaOpenQuestionPick());
    document.getElementById("aya-redraw-questions")?.addEventListener("click", () => actions.ayaSkipAndRedrawQuestions());
    document.getElementById("aya-skip-guesser")?.addEventListener("click", () => actions.ayaSkipActiveGuesser());
  }

  if (aya.phase === "QUESTION_PICK") {
    container.querySelectorAll("[data-aya-pick-card]").forEach((btn) => {
      btn.addEventListener("click", () => actions.ayaSelectQuestionCard(btn.getAttribute("data-aya-pick-card")));
    });
    document.getElementById("aya-redraw-questions")?.addEventListener("click", () => actions.ayaSkipAndRedrawQuestions());
    document.getElementById("aya-lock-question")?.addEventListener("click", () => actions.ayaLockQuestionCard());
    document.getElementById("aya-skip-guesser")?.addEventListener("click", () => actions.ayaSkipActiveGuesser());
  }

  if (aya.phase === "QUESTION_READOUT") {
    document.getElementById("aya-redraw-questions")?.addEventListener("click", () => actions.ayaSkipAndRedrawQuestions());
    container.querySelectorAll("[data-aya-swap-q]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const askerId = btn.getAttribute("data-aya-swap-q");
        if (askerId) actions.ayaSwapAskedQuestion(askerId);
      });
    });
    container.querySelectorAll("[data-aya-read]").forEach((btn) => {
      btn.addEventListener("click", () => actions.ayaToggleReadChecked(Number(btn.getAttribute("data-aya-read"))));
    });
    document.getElementById("aya-to-guesses")?.addEventListener("click", () => actions.ayaProceedToGuesses());
  }

  if (aya.phase === "GUESS_HANDOFF") {
    document.getElementById("aya-toggle-recap")?.addEventListener("click", () => actions.ayaToggleRecap());
    attachHoldToReveal(document.getElementById("aya-open-guess"), document.getElementById("aya-open-guess-bar"), () => actions.ayaOpenGuessInput());
    document.getElementById("aya-skip-guesser")?.addEventListener("click", () => actions.ayaSkipActiveGuesser());
  }

  if (aya.phase === "GUESS_INPUT") {
    container.querySelectorAll("[data-aya-nudge]").forEach((btn) => {
      btn.addEventListener("click", () => actions.ayaNudgeGuess(Number(btn.getAttribute("data-aya-nudge"))));
    });
    container.querySelectorAll("[data-aya-key]").forEach((btn) => {
      btn.addEventListener("click", () => actions.ayaPressKeypad(btn.getAttribute("data-aya-key")));
    });
    document.getElementById("aya-lock-guess")?.addEventListener("click", () => actions.ayaLockGuess());
    document.getElementById("aya-skip-guesser")?.addEventListener("click", () => actions.ayaSkipActiveGuesser());
  }

  if (aya.phase === "TURN_RESULTS") {
    document.getElementById("aya-next-turn")?.addEventListener("click", () => actions.ayaAdvanceAfterTurn());
    container.querySelectorAll("[data-aya-edit-guess]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const playerId = btn.getAttribute("data-aya-edit-guess");
        const playerName = btn.getAttribute("data-aya-edit-name") || "Player";
        const existingRaw = btn.getAttribute("data-aya-existing-age") || "";
        const existingAge = existingRaw ? Number.parseInt(existingRaw, 10) : null;
        if (!playerId) return;
        showAyaOverrideModal({
          playerName,
          initialAge: Number.isInteger(existingAge) ? existingAge : null,
          minAge: MIN_ACT_YOUR_AGE,
          maxAge: MAX_ACT_YOUR_AGE,
          onSave: (age) => actions.ayaOverrideTurnGuess(playerId, age)
        });
      });
    });
  }

  if (aya.phase === "GAME_OVER") {
    document.getElementById("aya-over-setup")?.addEventListener("click", () => actions.ayaResetToSetup());
    document.getElementById("aya-edit-setup")?.addEventListener("click", () => actions.ayaResetToSetup());
    document.getElementById("aya-all-games")?.addEventListener("click", () => {
      actions.ayaResetToSetup();
      actions.navigate("home");
    });
    document.getElementById("aya-play-again")?.addEventListener("click", () => actions.ayaStartGame());
  }
}
