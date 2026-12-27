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

export function showAyaOverrideModal({ playerName, initialAge = null, minAge = 1, maxAge = 100, onSave }) {
  const startVal = Number.isInteger(initialAge) ? String(initialAge) : "";
  showModal({
    title: startVal ? `Edit ${playerName}'s Guess` : `Enter ${playerName}'s Guess`,
    badgeHtml: `<span class="pill secondary">Host Override</span>`,
    bodyHtml: `
      <div style="display:flex; flex-direction:column; gap:10px;">
        <p class="muted-text" style="margin:0; font-size:14px;">Enter an age from ${minAge} to ${maxAge}. Turn results and scores recalculate immediately.</p>
        <input id="aya-override-age-input" class="field secondary" type="number" inputmode="numeric" min="${minAge}" max="${maxAge}" placeholder="${minAge}–${maxAge}" value="${escapeHtml(startVal)}" style="font-size:22px; font-weight:800; text-align:center;" />
        <div id="aya-override-age-error" class="error-text" style="display:none;"></div>
      </div>
    `,
    actionsHtml: `
      <button type="button" class="btn btn-outline flex-1" id="aya-override-cancel">Cancel</button>
      <button type="button" class="btn btn-secondary flex-1" id="aya-override-save">Save &amp; Recalculate</button>
    `,
    onMount: () => {
      const input = document.getElementById("aya-override-age-input");
      const errEl = document.getElementById("aya-override-age-error");
      input?.focus();
      input?.select?.();
      const submit = () => {
        const parsed = Number.parseInt((input?.value ?? "").trim(), 10);
        if (!Number.isInteger(parsed) || parsed < minAge || parsed > maxAge) {
          if (errEl) {
            errEl.textContent = `Enter a whole number from ${minAge} to ${maxAge}.`;
            errEl.style.display = "block";
          }
          return;
        }
        closeModal();
        onSave?.(parsed);
      };
      document.getElementById("aya-override-cancel")?.addEventListener("click", closeModal);
      document.getElementById("aya-override-save")?.addEventListener("click", submit);
      input?.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
          e.preventDefault();
          submit();
        }
      });
    }
  });
}

export function showGuideModal(game) {
  const guides = {
    imposter: {
      title: "Imposter · How to Play",
      badge: "3+ Players",
      overviewTitle: "What Is Imposter? (Game Overview)",
      introText:
        "Inspired by classic hidden-word deduction party games (like Spyfall and Undercover). Almost everyone shares the same secret word or prompt—except one or more hidden Imposters who don't know it and have to bluff their way through!",
      goalText:
        "Goal & Basic Rules: Crew players give short, clever clues to prove they know the secret without making it too obvious. Imposters listen carefully and try to blend in. Afterward, debate who sounded suspicious and vote to catch every Imposter.",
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
      overviewTitle: "What Is Just One? (Game Overview)",
      introText:
        "Based on the hit cooperative board game Just One. There are no traitors—everyone plays together on the same team to help one rotating Guesser identify a secret Mystery Word across a 13-card deck.",
      goalText:
        "Goal & Golden Rule: Each teammate writes only 1-word clues in secret—no spaces, no acronyms (like NASA, USA, or LOL), and no unnatural hyphenated words (like fast-food or fire-truck). Before the Guesser looks, duplicate, same-root, hyphenated, or invalid clues cancel out!",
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
          "Every other player holds to reveal the Mystery Word and submits only 1-word clues (no spaces, no acronyms, no unnatural hyphenated words, and no translations or variants of the word). Official 3-player rule: with 3 players, each clue writer submits 2 separate clues!"
        ],
        [
          svg.forum,
          "3. Auto-Cancel Matching, Hyphenated & Invalid Clues",
          "Identical words, plurals, same word roots, minor spelling variants, hyphenated compounds, and clues matching the Mystery Word cancel automatically. Writers review together and tap any borderline clue to toggle it off or back on."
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
      overviewTitle: "What Is Empire? (Game Overview)",
      introText:
        "A classic spoken memory-and-deduction party game (sometimes played as Celebrities or Fishbowl) that needs nothing more than secret names and sharp memory.",
      goalText:
        "Goal & Basic Rules: Everyone privately submits a famous person or fictional character, and the host reads the full shuffled list aloud twice—no writing anything down! On your turn, guess who submitted a name. Guess right to capture them (and their whole team) into your Empire; guess wrong and your turn ends. Last Empire standing wins!",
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
          "Guess right and that player (plus their whole team!) joins your Empire, and you keep guessing. Guess a wrong person—or accidentally guess one of the 3 highlighted fakes—and your turn ends. Tap names on the board to cross them off: checked-off names move to the bottom while remaining names stay in their original read order at the top."
        ]
      ]
    },
    mafia: {
      title: "Mafia · How to Play",
      badge: "4+ Players + Mod",
      overviewTitle: "What Is Mafia? (Game Overview)",
      introText:
        "The classic social-deduction party game where an uninformed majority (Town) tries to uncover a secret minority (Mafia), led by one neutral Moderator who keeps the Night and Day rounds flowing.",
      goalText:
        "Goal & Basic Rules: Everyone closes their eyes each Night while Mafia secretly choose someone to eliminate and Town specialists (Doctor, Detective) save or inspect players. Each Day, everyone wakes up, debates who is lying, and votes someone out. Town wins when all Mafia are out; Mafia win if they equal or outnumber Town.",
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
      overviewTitle: "What Is Act Your Age? (Game Overview)",
      introText:
        "A fast, hilarious improv-and-guessing game where one player takes the hot seat as the Actor and receives a secret random age from 1 to 100.",
      goalText:
        "Goal & Basic Rules: Everyone else asks everyday lifestyle questions (\"What's in your fridge?\" or \"How was your Friday night?\"), and the Actor answers completely in character without ever saying the number. Players secretly lock in an age guess 1–100—the closest guesser(s) score points, and an exact guess scores a bonus for the Actor!",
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
          "Questions always read in circle order starting with the player to the Actor's left. Next, everyone locks in a private 1–100 guess."
        ],
        [
          svg.howToVote,
          "4. Official Scoring & Exact Bonus",
          "Closest non-exact guesser(s) earn +1 pt (ties each get +1). An exact guess earns +2 pts, and the Actor gets +1 pt per exact guess! If nobody is within 10 years, the Actor loses 1 pt."
        ]
      ]
    },
    herd_mentality: {
      title: "Herd Mentality · How to Play",
      badge: "3–20 Players",
      overviewTitle: "What Is Herd Mentality? (Game Overview)",
      introText:
        "A hilarious think-alike party game where the goal isn't to be right—it's to guess what everyone else in your group will write! If your answer matches the biggest group, you earn a Cow token. Be the odd one out and you get stuck with the Silly Pink Cow.",
      goalText:
        "Goal & Official Rules: Everyone secretly writes one answer to the same prompt. The single largest matching group (size 2+) earns +1 Cow each. If there is only 1 sole odd-one-out player, they take the Pink Cow (which moos randomly!). You CANNOT win while holding the Pink Cow—first Pink-Cow-free player to reach 8 Cows wins!",
      flowSummary: "Prompt → Secret Answers → Group & Merge → +1 Cow / Pink Cow → First to 8 Wins",
      rows: [
        [
          svg.touch,
          "1. Own-Device QR Room or Pass & Play",
          "Play on everyone's own phone via QR Room (recommended) or pass one phone around the circle. Everyone answers the exact same prompt simultaneously in secret."
        ],
        [
          svg.sparkle,
          "2. Smart Grouping & Host Merge/Split",
          "Close matches like \"Fries\" and \"French fries\" auto-group together. During Review, the Host can tap two groups to merge them or tap any player chip in a multi-person group to split them out."
        ],
        [
          svg.forum,
          "3. Majority Cows & The Pink Cow",
          "Only the strictly largest group of 2+ players gets +1 Cow each (ties or all-unique answers award 0 Cows). The Pink Cow only moves when there is exactly ONE lone solo answer—0 or 2+ odd ones out leave the Pink Cow where it stays!"
        ],
        [
          svg.howToVote,
          "4. Winning at 8 Cows & Tiebreaker",
          "Even with 8+ Cows, you cannot win if you hold the Pink Cow! Keep playing until someone without the Pink Cow hits 8 Cows—or if multiple Pink-Cow-free players tie at the top, sudden-death extends the target by +1 Cow."
        ]
      ]
    },
    blank_slate: {
      title: "Blank Slate · How to Play",
      badge: "3–20 Players",
      overviewTitle: "What Is Blank Slate? (Game Overview)",
      introText:
        "The snappy mind-reading party game! Each round reveals a two-part word cue with a blank space—like \"Cream ______\" or \"______ Out\". Secretly write ONE word to complete the phrase and hope you match just ONE other player!",
      goalText:
        "Goal & Official Rules: You earn +3 POINTS if you match with EXACTLY ONE other player (a duo!), +1 POINT if 3 or more players write the same word, and 0 POINTS for a unique word. First player to 25 points (with sudden-death tiebreakers if tied) wins!",
      flowSummary: "Reveal Cue → Secret 1-Word Slate → Auto-Group & Merge → +3 Pair / +1 Crowd / 0 Solo → First to 25 Wins",
      rows: [
        [
          svg.edit,
          "1. Secret 1-Word Completion",
          "Write ONE single word (no spaces, not a single letter, and don't repeat a word already on the cue card) to fill the blank on your own phone via QR Room or Pass & Play."
        ],
        [
          svg.sparkle,
          "2. Auto-Match & Host Merge",
          "Close variations like plurals or minor spelling typos auto-group together. During Review, the Host can tap any 2 groups to merge them—or tap a split icon on any chip to separate them."
        ],
        [
          svg.forum,
          "3. Exact Pair (+3) vs. Crowd (+1)",
          "Pair of 2 matching players: +3 points each! Group of 3+ matching players: +1 point each. Solo unique word: 0 points. Reading the table for an exact pair is the fastest way to win!"
        ],
        [
          svg.howToVote,
          "4. Reaching 25 Points & Tiebreaker",
          "Play continues until someone reaches the target score (25 points default). If two or more players tie at the top >= target, play a sudden-death round (target bumps by +1) until one champion stands alone!"
        ]
      ]
    },
    werewolf: {
      title: "One Night Ultimate Werewolf · How to Play",
      badge: "3–10 Players · Male Voice Host",
      overviewTitle: "What Is One Night Werewolf? (Game Overview)",
      introText:
        "Based on the hit 10-minute card game One Night Ultimate Werewolf. Unlike classic Mafia/Werewolf, nobody gets eliminated early and there is no Moderator—everyone plays through one chaotic Night followed by one quick Day debate and single final vote!",
      goalText:
        "Goal & Basic Rules: Deal 1 secret role per player plus 3 extra cards face-down in the Center. During Night, special roles secretly peek at or swap cards—meaning your team can change while you sleep! After a brief debate, vote all at once: Village wins if a Werewolf dies (or if no Werewolves are in players' hands & nobody dies); Werewolves win if they survive.",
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
      <div class="muted-text" style="font-size:13px; line-height:1.45;">${escapeHtml(info.goalText)}</div>
      <div class="pill primary" style="margin-top:2px; white-space:normal; line-height:1.35;">${escapeHtml(info.flowSummary)}</div>
    </div>
    <div style="font-weight:750; font-size:16px; margin-bottom:10px;">Step-by-Step in This App</div>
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
