import { svg } from "../icons.js";
import {
  GROUPING_MODES,
  GROUPING_REMAINDER_MODES,
  computeGroupSizePreview,
  formatGroupsForSharing,
  hasUnevenGroupDivision,
  parsePlayerNamesList
} from "../logic.js";
import { closeModal, escapeHtml, showModal, showToast } from "./components.js";

export function renderGroupingToolScreen(state) {
  const gt = state.persisted.groupingToolState || {
    rawNamesText: "",
    mode: GROUPING_MODES.SIZE,
    value: 2,
    remainderMode: GROUPING_REMAINDER_MODES.BALANCE,
    groups: []
  };
  const parsedNames = parsePlayerNamesList(gt.rawNamesText);
  const hasUneven = hasUnevenGroupDivision(parsedNames.length, gt.mode, gt.value);
  const previewSizes = computeGroupSizePreview(parsedNames.length, gt.mode, gt.value, gt.remainderMode);
  const recentPlayers = state.persisted.recentPlayers || [];
  const existingLower = new Set(parsedNames.map((n) => n.toLowerCase()));
  const hasUnaddedRecent = recentPlayers.some((n) => !existingLower.has(String(n).trim().toLowerCase()));
  const hasContent = gt.rawNamesText.trim().length > 0 || gt.groups.length > 0;

  const groupsHtml = gt.groups
    .map((members, idx) => {
      const isRemainderCard =
        gt.remainderMode === GROUPING_REMAINDER_MODES.REMAINDER &&
        idx === gt.groups.length - 1 &&
        gt.groups.length > 1 &&
        members.length < gt.groups[0].length;
      const tone = idx % 3;
      return `
        <div class="card group-tone-${tone}" style="padding:16px; gap:10px;">
          <div class="row-between">
            <div class="row-gap">
              <span class="group-result-num">${idx + 1}</span>
              <div style="font-size:16px; font-weight:750;">${isRemainderCard ? "Remainder" : `Group ${idx + 1}`}</div>
            </div>
            <span class="pill group-count-pill">${members.length === 1 ? "1 person" : `${members.length} people`}</span>
          </div>
          <div class="flow-row">
            ${members.map((m) => `<span class="group-member-chip">${escapeHtml(m)}</span>`).join("")}
          </div>
        </div>
      `;
    })
    .join("");

  return `
    <div class="screen-frame">
      <div class="top-bar">
        <button type="button" class="icon-btn" data-nav="home" aria-label="Back to Games">${svg.back}</button>
        <div class="top-bar-title" style="display:flex; align-items:center; gap:8px;">
          <span>Grouping Tool</span>
          <span class="pill primary">Auto-saved</span>
        </div>
        ${
          hasContent
            ? `<button type="button" class="icon-btn" id="gt-clear-top-btn" aria-label="Clear names and groups">${svg.trash}</button>`
            : `<button type="button" class="icon-btn" id="gt-clear-top-btn" aria-label="Clear names and groups" style="visibility:hidden; pointer-events:none;">${svg.trash}</button>`
        }
      </div>

      <div class="screen-scroll">
        <div class="card" style="padding:16px;">
          <div class="row-between">
            <div style="font-size:16px; font-weight:750;">Names</div>
            <span class="pill" id="gt-name-count-pill">${parsedNames.length === 1 ? "1 name" : `${parsedNames.length} names`}</span>
          </div>
          <textarea
            id="gt-names-input"
            class="sc-textarea"
            autocapitalize="words"
            placeholder="Type one name per line, or separate with commas…"
          >${escapeHtml(gt.rawNamesText)}</textarea>
          ${
            recentPlayers.length > 0
              ? `
            <div id="gt-recent-wrap" style="${hasUnaddedRecent ? "" : "display:none;"}">
              <button type="button" class="chip" id="gt-use-recent-btn" style="min-height:44px;">
                ${svg.groups} <span>Optional: Import last game (${recentPlayers.length})</span>
              </button>
            </div>
          `
              : ""
          }
        </div>

        <div class="card" style="padding:16px; gap:14px;">
          <div style="font-size:16px; font-weight:750;">Split By</div>
          <div class="seg-row">
            <button type="button" class="seg-btn ${gt.mode === GROUPING_MODES.SIZE ? "active" : ""}" data-gt-mode="size">Group size</button>
            <button type="button" class="seg-btn ${gt.mode === GROUPING_MODES.COUNT ? "active" : ""}" data-gt-mode="count">Number of groups</button>
          </div>

          <div class="row-between">
            <div>
              <div style="font-size:14px; font-weight:700;">
                ${gt.mode === GROUPING_MODES.SIZE ? "People per group" : "Total groups"}
              </div>
              <div class="muted-text" id="gt-split-preview" style="font-size:12px;${previewSizes.length > 0 ? "" : " display:none;"}">${previewSizes.length > 0 ? `Split preview: ${previewSizes.join(", ")}` : ""}</div>
            </div>
            <div class="row-gap" style="gap:10px;">
              <button type="button" class="stepper-btn" id="gt-step-minus" ${gt.value <= 1 ? "disabled" : ""} aria-label="Decrease">${svg.minus}</button>
              <div style="min-width:32px; text-align:center; font-size:22px; font-weight:800; font-variant-numeric:tabular-nums;">${gt.value}</div>
              <button type="button" class="stepper-btn" id="gt-step-plus" ${gt.value >= 50 ? "disabled" : ""} aria-label="Increase">${svg.add}</button>
            </div>
          </div>

          <div style="display:flex; flex-direction:column; gap:8px;">
            <div id="gt-uneven-label" style="font-size:13px; font-weight:700; color:${hasUneven ? "var(--primary)" : "var(--muted)"};">
              ${hasUneven ? "Uneven extra names" : "If names don't divide evenly"}
            </div>
            <div class="seg-row">
              <button type="button" class="seg-btn ${gt.remainderMode === GROUPING_REMAINDER_MODES.BALANCE ? "active" : ""}" data-gt-remainder="balance">Balance evenly</button>
              <button type="button" class="seg-btn ${gt.remainderMode === GROUPING_REMAINDER_MODES.REMAINDER ? "active" : ""}" data-gt-remainder="remainder">Leave remainder</button>
            </div>
          </div>
        </div>

        <button type="button" class="btn btn-primary full" id="gt-randomize-btn" ${parsedNames.length === 0 ? "disabled" : ""}>
          ${svg.shuffle} <span>${gt.groups.length === 0 ? "Randomize Groups" : "Reshuffle Groups"}</span>
        </button>

        ${
          gt.groups.length > 0
            ? `
          <div class="row-gap">
            <button type="button" class="btn btn-outline flex-1" id="gt-copy-btn">${svg.copy} <span>Copy</span></button>
            <button type="button" class="btn btn-outline flex-1" id="gt-clear-inline-btn" style="color:var(--danger);">${svg.trash} <span>Clear</span></button>
          </div>
          ${groupsHtml}
        `
            : `
          <div class="card low" style="text-align:center; padding:28px 20px; align-items:center;">
            <div class="order-badge" style="width:52px; height:52px; border-radius:16px;">${svg.shuffle}</div>
            <div style="font-size:17px; font-weight:750;">Ready to randomize</div>
            <div class="muted-text">Add names above, pick a group size or number of groups, then tap Randomize.</div>
          </div>
        `
        }
      </div>
    </div>
  `;
}

function openClearGroupingModal(actions) {
  showModal({
    title: "Clear Grouping Tool?",
    bodyHtml: `<p class="muted-text" style="margin:0; font-size:15px;">Clear only the randomized groups (keeping your names), or clear everything.</p>`,
    actionsHtml: `
      <button type="button" class="btn btn-outline" id="gt-clear-all-btn" style="color:var(--danger);">Clear All</button>
      <button type="button" class="btn btn-outline flex-1" id="gt-clear-cancel-btn">Cancel</button>
      <button type="button" class="btn btn-primary flex-1" id="gt-clear-groups-btn">Clear Groups</button>
    `,
    onMount: (root) => {
      root.querySelector("#gt-clear-cancel-btn")?.addEventListener("click", closeModal);
      root.querySelector("#gt-clear-groups-btn")?.addEventListener("click", () => {
        closeModal();
        actions.groupingClearGroupsOnly();
      });
      root.querySelector("#gt-clear-all-btn")?.addEventListener("click", () => {
        closeModal();
        actions.groupingClearAll();
      });
    }
  });
}

export function bindGroupingToolEvents(container, state, actions) {
  const namesInput = container.querySelector("#gt-names-input");
  const countPill = container.querySelector("#gt-name-count-pill");
  const previewEl = container.querySelector("#gt-split-preview");
  const unevenLabel = container.querySelector("#gt-uneven-label");
  const randomizeBtn = container.querySelector("#gt-randomize-btn");
  const clearTopBtn = container.querySelector("#gt-clear-top-btn");
  const recentWrap = container.querySelector("#gt-recent-wrap");

  namesInput?.addEventListener("input", () => {
    const raw = namesInput.value;
    actions.groupingUpdateNames(raw, false);
    const gt = state.persisted.groupingToolState;
    const parsed = parsePlayerNamesList(raw);
    const hasUneven = hasUnevenGroupDivision(parsed.length, gt.mode, gt.value);
    const preview = computeGroupSizePreview(parsed.length, gt.mode, gt.value, gt.remainderMode);
    if (countPill) {
      countPill.textContent = parsed.length === 1 ? "1 name" : `${parsed.length} names`;
    }
    if (previewEl) {
      if (preview.length > 0) {
        previewEl.textContent = `Split preview: ${preview.join(", ")}`;
        previewEl.style.display = "";
      } else {
        previewEl.textContent = "";
        previewEl.style.display = "none";
      }
    }
    if (unevenLabel) {
      unevenLabel.textContent = hasUneven ? "Uneven extra names" : "If names don't divide evenly";
      unevenLabel.style.color = hasUneven ? "var(--primary)" : "var(--muted)";
    }
    if (randomizeBtn) {
      randomizeBtn.disabled = parsed.length === 0;
    }
    if (clearTopBtn) {
      const hasAny = raw.trim().length > 0 || (gt.groups?.length || 0) > 0;
      clearTopBtn.style.visibility = hasAny ? "visible" : "hidden";
      clearTopBtn.style.pointerEvents = hasAny ? "auto" : "none";
    }
    if (recentWrap) {
      const existingLower = new Set(parsed.map((n) => n.toLowerCase()));
      const unadded = (state.persisted.recentPlayers || []).some(
        (n) => !existingLower.has(String(n).trim().toLowerCase())
      );
      recentWrap.style.display = unadded ? "" : "none";
    }
  });

  container.querySelector("#gt-use-recent-btn")?.addEventListener("click", () => {
    actions.groupingAppendRecent();
  });

  container.querySelectorAll("[data-gt-mode]").forEach((btn) => {
    btn.addEventListener("click", () => {
      actions.groupingSetMode(btn.getAttribute("data-gt-mode"));
    });
  });

  container.querySelector("#gt-step-minus")?.addEventListener("click", () => {
    const cur = state.persisted.groupingToolState?.value ?? 2;
    actions.groupingSetValue(cur - 1);
  });
  container.querySelector("#gt-step-plus")?.addEventListener("click", () => {
    const cur = state.persisted.groupingToolState?.value ?? 2;
    actions.groupingSetValue(cur + 1);
  });

  container.querySelectorAll("[data-gt-remainder]").forEach((btn) => {
    btn.addEventListener("click", () => {
      actions.groupingSetRemainderMode(btn.getAttribute("data-gt-remainder"));
    });
  });

  container.querySelector("#gt-randomize-btn")?.addEventListener("click", () => {
    if (!actions.groupingRandomize()) {
      showToast("Enter at least one name first");
    }
  });

  container.querySelector("#gt-copy-btn")?.addEventListener("click", async () => {
    const text = formatGroupsForSharing(state.persisted.groupingToolState?.groups || []);
    if (!text) return;
    try {
      await navigator.clipboard.writeText(text);
      showToast("Groups copied to clipboard");
    } catch {
      showToast("Could not copy automatically");
    }
  });

  container.querySelector("#gt-clear-top-btn")?.addEventListener("click", () => {
    openClearGroupingModal(actions);
  });
  container.querySelector("#gt-clear-inline-btn")?.addEventListener("click", () => {
    openClearGroupingModal(actions);
  });
}
