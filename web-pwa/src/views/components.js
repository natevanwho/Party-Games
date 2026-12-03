import { svg } from "../icons.js";

export function escapeHtml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

export function renderBottomNav(activeTab) {
  return `
    <nav class="bottom-nav" aria-label="Primary navigation">
      <button type="button" class="nav-tab ${activeTab === "home" ? "active" : ""}" data-nav="home">
        <span class="nav-pill">${svg.gamepad}</span>
        <span>Games</span>
      </button>
      <button type="button" class="nav-tab ${activeTab === "packs" ? "active" : ""}" data-nav="packs">
        <span class="nav-pill">${svg.packs}</span>
        <span>Packs</span>
      </button>
    </nav>
  `;
}

export function showToast(message) {
  const root = document.getElementById("toast-root");
  if (!root) return;
  root.innerHTML = `<div class="toast">${escapeHtml(message)}</div>`;
  clearTimeout(showToast._timer);
  showToast._timer = setTimeout(() => {
    root.innerHTML = "";
  }, 2600);
}

export function closeModal() {
  const root = document.getElementById("modal-root");
  if (root) root.innerHTML = "";
}

export function showModal({ title, badgeHtml = "", bodyHtml, actionsHtml, onMount }) {
  const root = document.getElementById("modal-root");
  if (!root) return;
  root.innerHTML = `
    <div class="modal-backdrop" id="modal-backdrop">
      <div class="modal-sheet" role="dialog" aria-modal="true">
        <div class="row-between">
          <div style="display:flex; align-items:center; gap:8px; flex:1; min-width:0;">
            <h2 style="margin:0; font-size:21px; font-weight:750;">${escapeHtml(title)}</h2>
            ${badgeHtml}
          </div>
          <button type="button" class="icon-btn" id="modal-close-btn" aria-label="Close">${svg.close}</button>
        </div>
        <div>${bodyHtml}</div>
        ${actionsHtml ? `<div class="sticky-footer-row" style="margin-top:4px;">${actionsHtml}</div>` : ""}
      </div>
    </div>
  `;
  const backdrop = document.getElementById("modal-backdrop");
  const closeBtn = document.getElementById("modal-close-btn");
  closeBtn?.addEventListener("click", closeModal);
  backdrop?.addEventListener("click", (e) => {
    if (e.target === backdrop) closeModal();
  });
  onMount?.(root);
}

export function showConfirmModal({ title, body, confirmLabel = "Confirm", onConfirm }) {
  showModal({
    title,
    bodyHtml: `<p class="muted-text" style="margin:0; font-size:15px;">${escapeHtml(body)}</p>`,
    actionsHtml: `
      <button type="button" class="btn btn-outline flex-1" id="confirm-cancel-btn">Stay</button>
      <button type="button" class="btn btn-primary flex-1" id="confirm-ok-btn">${escapeHtml(confirmLabel)}</button>
    `,
    onMount: () => {
      document.getElementById("confirm-cancel-btn")?.addEventListener("click", closeModal);
      document.getElementById("confirm-ok-btn")?.addEventListener("click", () => {
        closeModal();
        onConfirm();
      });
    }
  });
}

export function showGuideModal(game) {
  const guides = {
    imposter: {
      title: "Imposter · Rules",
      badge: "3+ Players",
      introText:
        "A fast social-deduction party game on one shared device. Crew members know the real prompt while secret Imposters bluff their way through—unless the table sets 0 Imposters as a twist!",
      rows: [
        [
          svg.touch,
          "1. Setup & Secret Pass-and-Hold",
          "Add players in exact seating order, pick the Imposter count (even 0 for a sneaky all-crew round), and choose Words or Questions mode. Pass the phone around—each player taps their name and presses & holds briefly to unlock their card."
        ],
        [
          svg.sparkle,
          "2. Words Mode vs. Questions Mode",
          "Words Mode: Crew see the Secret Word and Category; Imposters see only the Category. Questions Mode: Crew answer the real prompt privately; Imposters receive a subtly altered prompt without knowing it."
        ],
        [
          svg.forum,
          "3. Circle Speaking Order",
          "One player is randomly spotlighted to go first, and clues or read-out answers continue clockwise in seating order. Never say the exact secret word directly."
        ],
        [
          svg.howToVote,
          "4. Discussion, Voting & Winning",
          "Debate before the discussion timer runs out, then accuse every suspect together (or vote \"No Imposters\"). Crew win only if every Imposter is caught cleanly; any missed Imposter lets the Imposters escape!"
        ]
      ]
    },
    just_one: {
      title: "Just One · Rules",
      badge: "3+ Players",
      introText:
        "A cooperative word-guessing game where the whole table teams up to help one Guesser per card—but duplicate clues cancel out before the Guesser ever sees them!",
      rows: [
        [
          svg.touch,
          "1. Pick a Number (1–5)",
          "Each card rotates the Guesser clockwise. Without peeking at the words, the Guesser chooses slot 1 to 5 to pick that round's mystery word."
        ],
        [
          svg.sparkle,
          "2. Secret One-Word Clues",
          "Everyone else holds to reveal the word and enters one single word (no spaces or translations). Official 3-player rule: with 3 players, each writer submits 2 separate clues! Paper Mode is also available."
        ],
        [
          svg.forum,
          "3. Cancel Duplicate & Invalid Clues",
          "Matching clues—including plurals, root forms, slight misspellings, and direct matches to the mystery word—are auto-canceled. Writers review together and tap any borderline clue to toggle it."
        ],
        [
          svg.howToVote,
          "4. Guessing & Deck Scoring",
          "The Guesser makes 1 guess from the surviving clues (or skips if all were canceled). Classic decks have 13 cards (scaling to 2 turns each with 8+ players); score +1 per Correct word."
        ]
      ]
    },
    empire: {
      title: "Empire · Rules",
      badge: "3+ Players + Host",
      introText:
        "A hilarious memory-and-bluffing party game where everyone hides behind a famous or fictional identity—and tries to deduce who chose which name to build the biggest empire!",
      rows: [
        [
          svg.touch,
          "1. Gather Secret Names",
          "Each player privately gives the host one famous or fictional name. Toggle \"Mask List\" anytime so nearby players cannot peek at the screen."
        ],
        [
          svg.sparkle,
          "2. Host Adds 3 Fake Decoy Names",
          "Once all player names are locked in, the host adds 3 extra decoy names. All real and fake names are shuffled together into one pool."
        ],
        [
          svg.forum,
          "3. Read Aloud Twice & Deduce",
          "The host reads the complete shuffled list aloud twice—no writing down! Players take turns guessing which name belongs to which person; a right guess captures that player's team, while a wrong guess passes the turn."
        ],
        [
          svg.howToVote,
          "4. Track Eliminations & Fakes",
          "Fake names stay highlighted for the host so they are never accused by mistake. Tap any name to cross it off as empires merge until one empire captures everyone!"
        ]
      ]
    },
    mafia: {
      title: "Mafia · Rules",
      badge: "4+ Players + Mod",
      introText:
        "The classic hidden-roles showdown between the uninformed Town and the coordinated Mafia, guided by one neutral Dedicated Moderator.",
      rows: [
        [
          svg.touch,
          "1. Roles & Pass-and-Hold Reveal",
          "Set Mafia count plus optional Doctor, Detective, Godfather, Jester, or Mayor. Pass the phone so every player holds to see their role (Mafia also learn their teammates), then hand the phone exclusively to the Moderator."
        ],
        [
          svg.sparkle,
          "2. Night Actions (Moderator Scripted)",
          "Everyone closes eyes. Mafia agree on a target. Doctor protects 1 living player (never the same player two nights in a row). Detective checks 1 player—the Godfather reads Innocent to the Detective!"
        ],
        [
          svg.forum,
          "3. Morning News & Day Discussion",
          "Moderator announces who was saved or eliminated (and reveals eliminated roles). Living players debate within the timer; if Mayor is active, they may claim a 2× Day vote."
        ],
        [
          svg.gavel,
          "4. Official Win Conditions",
          "Town wins when all Mafia are eliminated. Mafia win when living Mafia equal or outnumber remaining players. Jester wins solo immediately if Town votes them out during a Day vote!"
        ]
      ]
    },
    act_your_age: {
      title: "Act Your Age · Rules",
      badge: "3+ Players",
      introText:
        "Can your friends guess whether you're acting 6, 37, or 84? One player adopts a secret age from 1 to 100 while everyone else grills them with question cards.",
      rows: [
        [
          svg.touch,
          "1. Rotations & Secret Age (1–100)",
          "Choose 1, 2, or 3 full circle rotations (everyone acts once per rotation using a non-repeating 1–100 deck). The active Actor holds to peek at their secret age—stay in character and never say the number!"
        ],
        [
          svg.sparkle,
          "2. Secret 5-Card Hand Selection",
          "Every player holds a persistent 5-card hand. Pass the phone so each guesser secretly locks in 1 question without knowing what others chose, keeps their other 4 cards, and immediately draws 1 new card."
        ],
        [
          svg.forum,
          "3. Group Q&A Read-Out & Secret Guesses",
          "Once all guessers have picked, go around the circle reading every chosen question aloud while the Actor answers in character. Then pass the phone around for private 1–100 guesses."
        ],
        [
          svg.howToVote,
          "4. Official Scoring & Ties",
          "The closest guesser earns +1 point. If two or more guessers tie for closest, ALL tied closest players earn +1 point! If anyone guesses the exact age, the Actor ALSO earns +1 bonus point."
        ]
      ]
    }
  };

  const info = guides[game];
  if (!info) return;

  const introHtml = `
    <div class="card primary-tint" style="padding:14px; gap:6px; margin-bottom:12px;">
      <div class="row-gap" style="gap:6px; color:var(--primary); font-weight:750; font-size:13px;">
        <span style="display:inline-flex;">${svg.book}</span>
        <span>Introduction</span>
      </div>
      <div style="font-size:14px; line-height:1.45;">${escapeHtml(info.introText)}</div>
    </div>
    <div style="font-weight:750; font-size:16px; margin-bottom:10px;">Official Rules</div>
  `;

  const rowsHtml = info.rows
    .map(
      ([iconHtml, heading, desc]) => `
        <div class="rules-row">
          <div class="rules-icon">${iconHtml}</div>
          <div style="flex:1;">
            <div style="font-weight:700; font-size:14px;">${escapeHtml(heading)}</div>
            <div class="muted-text" style="font-size:13px; margin-top:2px;">${escapeHtml(desc)}</div>
          </div>
        </div>
      `
    )
    .join("");

  showModal({
    title: info.title,
    badgeHtml: `<span class="pill primary">${escapeHtml(info.badge)}</span>`,
    bodyHtml: `${introHtml}<div style="display:flex; flex-direction:column; gap:12px;">${rowsHtml}</div>`,
    actionsHtml: `<button type="button" class="btn btn-primary full" id="guide-got-it">Got It</button>`,
    onMount: () => {
      document.getElementById("guide-got-it")?.addEventListener("click", closeModal);
    }
  });
}

export function bindGuideButtons(container) {
  container.querySelectorAll("[data-open-guide]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const game = btn.getAttribute("data-open-guide");
      if (game) showGuideModal(game);
    });
  });
}

/**
 * Attaches press-and-hold unlock behavior engineered specifically for iOS Safari:
 * disables context menus & text selection so holding never triggers lookup/copy popups.
 */
export function attachHoldToReveal(element, progressBarEl, onUnlocked, durationMs = 300) {
  if (!element) return;
  let rafId = null;
  let startTime = 0;
  let completed = false;

  const stop = () => {
    if (rafId) {
      cancelAnimationFrame(rafId);
      rafId = null;
    }
    if (!completed && progressBarEl) {
      progressBarEl.style.width = "0%";
    }
  };

  const tick = (now) => {
    const elapsed = now - startTime;
    const pct = Math.min(100, (elapsed / durationMs) * 100);
    if (progressBarEl) progressBarEl.style.width = `${pct}%`;
    if (elapsed >= durationMs) {
      completed = true;
      stop();
      onUnlocked();
      return;
    }
    rafId = requestAnimationFrame(tick);
  };

  const begin = (e) => {
    if (completed) return;
    e.preventDefault();
    startTime = performance.now();
    rafId = requestAnimationFrame(tick);
  };

  element.addEventListener("pointerdown", begin);
  element.addEventListener("pointerup", stop);
  element.addEventListener("pointercancel", stop);
  element.addEventListener("pointerleave", stop);
  element.addEventListener("contextmenu", (e) => e.preventDefault());
}
