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

export function showConfirmModal({ title, body, confirmLabel = "Confirm", cancelLabel = "Stay", onConfirm }) {
  showModal({
    title,
    bodyHtml: `<p class="muted-text" style="margin:0; font-size:15px;">${escapeHtml(body)}</p>`,
    actionsHtml: `
      <button type="button" class="btn btn-outline flex-1" id="confirm-cancel-btn">${escapeHtml(cancelLabel)}</button>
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
      title: "Imposter · How to Play",
      badge: "3+ Players",
      overviewTitle: "How It Plays (Quick Overview)",
      introText:
        "Pass one phone around the circle so each player secretly sees the prompt—everyone gets the real word or question except the hidden Imposter(s). Give clues or read your answers in circle order, discuss who sounds suspicious, and vote out every Imposter together.",
      flowSummary: "Setup → Pass & Hold Reveal → Circle Clues/Answers → Group Vote → Reveal",
      rows: [
        [
          svg.touch,
          "1. Setup & Secret Pass-and-Hold",
          "Enter players in exact seating order, pick how many Imposters are hidden (even 0 Imposters for a surprise all-crew twist!), and choose Words Mode or Questions Mode. Pass the device around so each player taps their name and holds briefly to unlock their card."
        ],
        [
          svg.sparkle,
          "2. Words Mode vs. Questions Mode",
          "Words Mode: Crew members see the Secret Word and Category; Imposters see only the Category. Questions Mode: Crew members quietly type their answer to the real prompt; Imposters get a subtly different prompt without knowing they are the Imposter!"
        ],
        [
          svg.forum,
          "3. Circle Clues & Speaking Order",
          "A random starting player is chosen, then turns proceed clockwise in seating order. In Words Mode, give a 1-word or short clue without saying the secret word directly. In Questions Mode, reveal the main question and share answers aloud."
        ],
        [
          svg.howToVote,
          "4. Discussion Timer, Voting & Winning",
          "Debate freely before the discussion timer runs out, then lock in the group's accusation (or vote \"No Imposters\"). Crew wins ONLY if every Imposter is caught (or everyone correctly picks \"No Imposters\" when 0 exist); missing even 1 Imposter gives Evil the win!"
        ]
      ]
    },
    just_one: {
      title: "Just One · How to Play",
      badge: "3+ Players",
      overviewTitle: "How It Plays (Quick Overview)",
      introText:
        "Work together as one team to get a high score across a 13-card word deck! Each round, the game assigns a random Mystery Word for the active Guesser while everyone else secretly writes a single-word clue—any duplicate or matching clues cancel out before the Guesser sees them.",
      flowSummary: "Random Mystery Word → Secret 1-Word Clues → Cancel Duplicates → 1 Guess → Score",
      rows: [
        [
          svg.touch,
          "1. Rotate Guesser & Deal Word",
          "The Guesser changes clockwise each card. A random Mystery Word is automatically assigned for everyone else—only the Guesser looks away!"
        ],
        [
          svg.sparkle,
          "2. Secret One-Word Clues (Pass & Play or Paper)",
          "Every other player holds to reveal the Mystery Word and submits 1 single word (no spaces, translations, or variants of the word). Official 3-player rule: with 3 players, each clue writer submits 2 separate clues!"
        ],
        [
          svg.forum,
          "3. Auto-Cancel Matching & Invalid Clues",
          "Identical words, plurals, same word roots, minor spelling variants, and clues matching the Mystery Word cancel automatically. Writers review together and tap any borderline clue to toggle it off or back on."
        ],
        [
          svg.howToVote,
          "4. Final Guess & Official Deck Scoring",
          "The Guesser sees only the surviving clues and gets 1 guess (or can skip safely). Correct scores +1! Wrong or Skipped loses only that card (no extra penalty). With 8+ players, Auto mode scales to 2 turns per player."
        ]
      ]
    },
    empire: {
      title: "Empire · How to Play",
      badge: "3+ Players + Host",
      overviewTitle: "How It Plays (Quick Overview)",
      introText:
        "Everyone secretly feeds the host one famous or fictional identity, the host mixes in 3 fake decoy names, and reads the full shuffled list aloud twice. Take turns guessing who belongs to which identity—correct guesses capture opponents into your growing Empire!",
      flowSummary: "Secret Names → +3 Host Fakes → Read Aloud Twice → Guess & Merge Empires",
      rows: [
        [
          svg.touch,
          "1. Collect Secret Identities",
          "Each player privately tells the host one famous person or fictional character (anything everyone at the table will recognize). Use \"Mask List\" while typing so nobody else peeks at submitted names."
        ],
        [
          svg.sparkle,
          "2. Add 3 Host Decoy Names",
          "Once all player names are added, the host secretly enters 3 extra fake decoy names that fit the group's vibe. The app shuffles all real and fake names together."
        ],
        [
          svg.forum,
          "3. Read Aloud Twice (No Notes!)",
          "The host reads the entire shuffled board aloud two times in a row—players must rely purely on memory! On your turn, guess any uncaptured player's secret name."
        ],
        [
          svg.howToVote,
          "4. Capture Empires & Cross Off Names",
          "Guess right and that player (plus their whole team!) joins your Empire, and you keep guessing. Guess a wrong person—or accidentally guess one of the 3 highlighted fakes—and your turn ends. Tap names on the board to cross them off until one Empire rules all!"
        ]
      ]
    },
    mafia: {
      title: "Mafia · How to Play",
      badge: "4+ Players + Mod",
      overviewTitle: "How It Plays (Quick Overview)",
      introText:
        "A hidden-team showdown led by one neutral Moderator who runs the console. After players privately peek at their secret roles, alternate between secret Night actions (Mafia kills, Doctor saves, Detective checks) and lively Day debates to vote suspects out.",
      flowSummary: "Setup → Secret Hold-Reveal → Hand to Moderator → Night / Morning / Day Vote Loop",
      rows: [
        [
          svg.touch,
          "1. Roles, Moderator & Pass-and-Hold",
          "Pick Mafia count plus optional Doctor, Detective, Godfather, Jester, or Mayor. Pass the phone so players press & hold to learn their role (Mafia see fellow Mafia), then hand the device solely to the Moderator."
        ],
        [
          svg.sparkle,
          "2. Night Phase (Moderator Guided)",
          "Everyone closes eyes. Mafia quietly point to 1 elimination target. Doctor chooses 1 living player to protect (cannot protect the same player two nights in a row). Detective inspects 1 player—Godfather reads as Innocent!"
        ],
        [
          svg.forum,
          "3. Morning News & Day Discussion",
          "Moderator reveals overnight news (who died and their role, or if Doctor saved them). Living players debate within the timer; an active Mayor can reveal their badge to count as 2 votes."
        ],
        [
          svg.gavel,
          "4. Eliminations & Win Conditions",
          "Day ends with a majority vote elimination (or a Skip/Tie). Town wins when all Mafia are eliminated. Mafia win when living Mafia equal or outnumber remaining players. Jester wins solo immediately if Town votes them out during the Day!"
        ]
      ]
    },
    act_your_age: {
      title: "Act Your Age · How to Play",
      badge: "3+ Players",
      overviewTitle: "How It Plays (Quick Overview)",
      introText:
        "One Actor gets a secret age from 1 to 100 and acts that age through a rapid-fire Q&A! Each guesser secretly picks 1 question card from their 5-card hand, the group reads every question aloud, and everyone secretly guesses the Actor's exact age.",
      flowSummary: "Secret Age → Pick 1 Question From Hand → Group Q&A → Secret Guesses → Score",
      rows: [
        [
          svg.touch,
          "1. Rotations & Secret Age (1–100)",
          "Choose 1, 2, or 3 full circle rotations (everyone acts once per rotation using a non-repeating 1–100 deck). The active Actor holds to see their secret age and responds in character without ever stating the number."
        ],
        [
          svg.sparkle,
          "2. Private 5-Card Question Hands",
          "Every player holds a persistent 5-card hand. Pass the phone so each guesser secretly chooses 1 question card to ask (keeping their other 4 cards and drawing 1 new replacement card immediately)."
        ],
        [
          svg.forum,
          "3. Group Read-Out & Secret Guesses",
          "All chosen questions appear in a shared list—read them aloud while the Actor answers in character! Next, pass the phone around for private 1–100 guesses via the keypad."
        ],
        [
          svg.howToVote,
          "4. Official Scoring & Exact Bonus",
          "Closest guesser(s) to the Actor's secret age earn +1 point (if tied for closest, every tied player scores +1!). If any player nails the exact age, the Actor ALSO receives +1 bonus point!"
        ]
      ]
    },
    werewolf: {
      title: "One Night Ultimate Werewolf · How to Play",
      badge: "3–10 Players · Male Voice Host",
      overviewTitle: "How It Plays (Quick Overview)",
      introText:
        "No moderator or movement tells! Everyone peeks at a secret role, then the phone passes around the circle so every player takes a private Night turn—including decoy Night Watch taps for Villagers, Tanner, and Hunter—guided by a male voice host with built-in pauses before Day debate and voting.",
      flowSummary: "Setup (N+3 Deck) → Hold Role Reveal → Pass-Around Night (With Decoys) → Day Debate → Hold Vote",
      rows: [
        [
          svg.touch,
          "1. Setup (N + 3 Role Deck)",
          "Add 3 to 10 players and pick exactly Player Count + 3 role cards (use a Recommended Preset or customize freely). Three cards will remain face-down in the Center (Center 1, 2, 3). Pass the phone so everyone presses & holds to view their initial role."
        ],
        [
          svg.moon,
          "2. Blind Pass-Around Night & Decoys",
          "The voice host introduces Night with a brief pause before each player takes a private turn in circle order. Active roles peek or swap (swaps still resolve strictly in canonical order: Werewolves → Minion → Seer → Robber → Troublemaker → Drunk → Insomniac), while passive roles tap 2 Night Watch decoy seals so nobody hears who has an ability! If Insomniac is in play, everyone does a quick 1-tap Morning Check right before dawn."
        ],
        [
          svg.forum,
          "3. Day Debate & Night Swap Secrets",
          "The voice host announces dawn with a brief settle pause before the Day timer begins. Discuss claims before the timer expires (use View Role Reference anytime to see which cards started in play). Watch out: Robber, Troublemaker, and Drunk swaps change your true team—and you win or lose by your FINAL card!"
        ],
        [
          svg.gavel,
          "4. Pass-and-Hold Voting & Win Conditions",
          "Press & hold to vote privately (you cannot vote for yourself). Highest votes (2+ required) are eliminated; tied top players all die, and if everyone gets 1 vote, nobody dies. Hunter takes their vote target down with them! Village wins if a Werewolf dies (or if no Werewolves are in players' hands & nobody dies). Tanner wins if killed (sharing with Village if a Wolf also dies). Otherwise Werewolves win!"
        ]
      ]
    }
  };

  const info = guides[game];
  if (!info) return;

  const introHtml = `
    <div class="card primary-tint" style="padding:14px; gap:8px; margin-bottom:14px;">
      <div class="row-gap" style="gap:6px; color:var(--primary); font-weight:750; font-size:13px;">
        <span style="display:inline-flex;">${svg.book}</span>
        <span>${escapeHtml(info.overviewTitle)}</span>
      </div>
      <div style="font-size:14px; line-height:1.45;">${escapeHtml(info.introText)}</div>
      <div class="pill primary" style="margin-top:2px; white-space:normal; line-height:1.35;">${escapeHtml(info.flowSummary)}</div>
    </div>
    <div style="font-weight:750; font-size:16px; margin-bottom:10px;">Detailed Rules</div>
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

export function renderQuickAddRecentSection({ quickNames, gamePrefix, accentColorVar = "var(--primary)" }) {
  if (!quickNames || !quickNames.length) return "";
  return `
    <div style="display:flex; flex-direction:column; gap:6px;">
      <div class="row-between">
        <span class="muted-text">Quick Add Recent</span>
        <button type="button" class="btn-text" data-clear-recent style="padding:2px 6px; min-height:36px; font-size:13px; color:${accentColorVar};">Clear saved</button>
      </div>
      <div class="flow-row">
        ${quickNames
          .map(
            (n) => `
          <div class="chip-group">
            <button type="button" class="chip-group-add" data-${gamePrefix}-quick="${escapeHtml(n)}">+ ${escapeHtml(n)}</button>
            <span class="chip-group-divider" aria-hidden="true"></span>
            <button type="button" class="chip-group-remove" data-remove-recent="${escapeHtml(n)}" aria-label="Remove ${escapeHtml(n)} from saved names">${svg.close}</button>
          </div>
        `
          )
          .join("")}
      </div>
    </div>
  `;
}

export function bindQuickAddRecentEvents(container, { gamePrefix, onAdd, actions }) {
  container.querySelectorAll(`[data-${gamePrefix}-quick]`).forEach((btn) => {
    btn.addEventListener("click", () => onAdd(btn.getAttribute(`data-${gamePrefix}-quick`)));
  });
  container.querySelectorAll("[data-remove-recent]").forEach((btn) => {
    btn.addEventListener("click", () => actions.removeRecentPlayer(btn.getAttribute("data-remove-recent")));
  });
  container.querySelector("[data-clear-recent]")?.addEventListener("click", () => {
    showConfirmModal({
      title: "Clear Saved Names?",
      body: "Remove all saved quick-add player names from this browser?",
      confirmLabel: "Clear Saved",
      cancelLabel: "Cancel",
      onConfirm: () => actions.clearRecentPlayers()
    });
  });
}
