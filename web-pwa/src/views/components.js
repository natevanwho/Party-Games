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

export function showModal({ title, bodyHtml, actionsHtml, onMount }) {
  const root = document.getElementById("modal-root");
  if (!root) return;
  root.innerHTML = `
    <div class="modal-backdrop" id="modal-backdrop">
      <div class="modal-sheet" role="dialog" aria-modal="true">
        <div class="row-between">
          <h2 style="margin:0; font-size:21px; font-weight:750;">${escapeHtml(title)}</h2>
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
      title: "How to Play Imposter",
      rows: [
        ["1. Pass & Hold to Reveal", "Enter players in circle seating order. Pass the iPhone around—tap your name, press and hold briefly to unlock your card, then tap Done."],
        ["2. Words vs. Questions Mode", "In Words mode, crew see the Secret Word while Imposters see only the Category hint. In Questions mode, everyone saves a private answer and reads aloud together!"],
        ["3. Circle Order & Vote", "The randomly picked starter goes first around the circle. Discuss, vote on suspects (or No Imposters), and reveal!"]
      ]
    },
    just_one: {
      title: "How to Play Just One",
      rows: [
        ["1. Pick a Number (1–5)", "The Guesser picks 1 to 5 without looking. Rotate the Guesser clockwise each card."],
        ["2. Secret One-Word Clues", "Everyone else holds to view the mystery word and writes one single-word clue (2 clues each with 3 players), or switch to Paper Mode."],
        ["3. Cancel Matching Clues", "Identical, plural, and slightly misspelled clues are auto-canceled before the Guesser looks!"],
        ["4. Dynamic 13+ Card Deck", "Classic uses 13 cards, or auto-scales to 2 turns each for 8+ players. Each card counts as Correct, Skipped, or Wrong."]
      ]
    },
    empire: {
      title: "How to Play Empire",
      rows: [
        ["1. Gather Player Names", "Each player tells the host a famous or fictional person to add to the list. Toggle Mask List anytime if people are nearby."],
        ["2. Host Adds 3 Fake Names", "Once everyone has given a name, the host enters 3 decoy names to mix into the pool."],
        ["3. Shuffle & Read Out Loud", "All real and fake names are shuffled together so the host can read the entire list aloud."],
        ["4. Tap to Mark Off", "Fake names stay highlighted in coral with a FAKE badge so only the host knows them. Tap any name to mark it off!"]
      ]
    }
  };

  const info = guides[game];
  if (!info) return;
  const rowsHtml = info.rows
    .map(
      ([heading, desc]) => `
        <div class="card low" style="padding:14px; gap:4px;">
          <div style="font-weight:700; font-size:15px;">${escapeHtml(heading)}</div>
          <div class="muted-text" style="font-size:14px;">${escapeHtml(desc)}</div>
        </div>
      `
    )
    .join("");

  showModal({
    title: info.title,
    bodyHtml: `<div style="display:flex; flex-direction:column; gap:10px;">${rowsHtml}</div>`,
    actionsHtml: `<button type="button" class="btn btn-primary full" id="guide-got-it">Got It</button>`,
    onMount: () => {
      document.getElementById("guide-got-it")?.addEventListener("click", closeModal);
    }
  });
}

/**
 * Attaches press-and-hold unlock behavior engineered specifically for iOS Safari:
 * disables context menus & text selection so holding never triggers lookup/copy popups.
 */
export function attachHoldToReveal(element, progressBarEl, onUnlocked, durationMs = 450) {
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
