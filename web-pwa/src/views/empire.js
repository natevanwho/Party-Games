import { badgeEmpire, svg } from "../icons.js";
import { orderEmpireEntriesForBoard, validateEmpireFakeNames } from "../logic.js";
import { escapeHtml, showConfirmModal, showGuideModal } from "./components.js";

export function renderEmpireScreen(state) {
  const emp = state.empire;
  const subtitle =
    emp.phase === "ENTER_PLAYER_NAMES"
      ? "Step 1 of 2 · Player-Given Names"
      : emp.phase === "ENTER_FAKE_NAMES"
      ? "Step 2 of 2 · Host's 3 Fake Names"
      : "Shuffled List · Tap to Mark Off";

  if (emp.phase === "ENTER_PLAYER_NAMES") {
    const canProceed = emp.realNames.length >= 3;
    const remainingNeeded = Math.max(0, 3 - emp.realNames.length);
    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="emp-back" aria-label="Back">${svg.back}</button>
          ${badgeEmpire(true)}
          <div class="top-header-text">
            <h1>Empire</h1>
            <div class="subtitle">${subtitle}</div>
          </div>
          <button type="button" class="icon-btn" id="emp-help" aria-label="How to play Empire">${svg.help}</button>
        </div>

        <div class="screen-scroll with-sticky-footer">
          <div class="card">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Player-Given Names</div>
              <span class="pill tertiary">${emp.realNames.length} added</span>
            </div>
            <div class="muted-text">Each person tells the host a famous or fictional name to add to the list.</div>
            <div class="input-row">
              <input id="emp-player-input" class="field tertiary" type="text" placeholder="Person or character" value="${escapeHtml(emp.playerNameInput)}" autocomplete="off" />
              <button type="button" class="btn btn-tertiary" id="emp-add-name">${svg.add} <span>Add</span></button>
            </div>
            ${emp.inputError ? `<div class="error-text">${escapeHtml(emp.inputError)}</div>` : ""}
          </div>

          ${
            emp.realNames.length === 0
              ? `
            <div class="card low">
              <div style="font-weight:700;">Ready for names</div>
              <div class="muted-text">Go around the room and have each person whisper or tell you a name. Add at least 3 names to continue.</div>
            </div>
          `
              : `
            <div class="row-between">
              <span class="muted-text" style="font-weight:650;">Collected Names (${emp.realNames.length})</span>
              <div class="row-gap">
                <button type="button" class="btn-text" id="emp-mask-toggle" style="color:var(--tertiary);">${emp.maskPlayerNames ? svg.eye : svg.eyeOff} <span>${emp.maskPlayerNames ? "Show List" : "Mask List"}</span></button>
                <button type="button" class="btn-text" id="emp-clear-names" style="color:var(--tertiary);">Clear</button>
              </div>
            </div>
            <div style="display:flex; flex-direction:column; gap:8px;">
              ${emp.realNames
                .map(
                  (name, idx) => `
                <div class="list-row">
                  <span class="order-badge tertiary">${idx + 1}</span>
                  <span style="flex:1; font-weight:650;">${emp.maskPlayerNames ? "••••••••" : escapeHtml(name)}</span>
                  <button type="button" class="icon-btn" data-emp-del="${idx}" aria-label="Remove">${svg.close}</button>
                </div>
              `
                )
                .join("")}
            </div>
          `
          }
        </div>

        <div class="sticky-footer">
          ${!canProceed ? `<div class="muted-text">Add ${remainingNeeded} more ${remainingNeeded === 1 ? "name" : "names"} to unlock the 3 fake names step.</div>` : ""}
          <button type="button" class="btn btn-tertiary full" id="emp-to-fakes" ${canProceed ? "" : "disabled"}>
            <span>Done Entering · Add 3 Fake Names</span> ${svg.forward}
          </button>
        </div>
      </div>
    `;
  }

  if (emp.phase === "ENTER_FAKE_NAMES") {
    const fakeError = validateEmpireFakeNames(emp.realNames, [emp.fakeName1, emp.fakeName2, emp.fakeName3]);
    const canShuffle = fakeError === null;
    const totalCount = emp.realNames.length + 3;

    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="emp-back-to-real" aria-label="Back to player names">${svg.back}</button>
          ${badgeEmpire(true)}
          <div class="top-header-text">
            <h1>Empire</h1>
            <div class="subtitle">${subtitle}</div>
          </div>
          <button type="button" class="icon-btn" id="emp-help" aria-label="How to play Empire">${svg.help}</button>
        </div>

        <div class="screen-scroll with-sticky-footer">
          <div class="card tertiary-tint">
            <div class="row-between">
              <span class="pill tertiary-solid">Host Only</span>
              <span class="pill">${emp.realNames.length} player names locked</span>
            </div>
            <div style="font-size:21px; font-weight:800;">Add 3 Fake Names</div>
            <div class="muted-text">Enter 3 decoy names to mix into the shuffled read-out list.</div>
          </div>

          <div class="card">
            <div>
              <label class="field-label" for="emp-fake-1">Fake Name #1</label>
              <input id="emp-fake-1" class="field tertiary" type="text" placeholder="Decoy name 1" value="${escapeHtml(emp.fakeName1)}" autocomplete="off" />
            </div>
            <div>
              <label class="field-label" for="emp-fake-2">Fake Name #2</label>
              <input id="emp-fake-2" class="field tertiary" type="text" placeholder="Decoy name 2" value="${escapeHtml(emp.fakeName2)}" autocomplete="off" />
            </div>
            <div>
              <label class="field-label" for="emp-fake-3">Fake Name #3</label>
              <input id="emp-fake-3" class="field tertiary" type="text" placeholder="Decoy name 3" value="${escapeHtml(emp.fakeName3)}" autocomplete="off" />
            </div>
            ${emp.inputError ? `<div class="error-text">${escapeHtml(emp.inputError)}</div>` : `<div class="muted-text">On the board, your 3 fake names will appear in a distinct coral color so only you know which ones they are.</div>`}
          </div>
        </div>

        <div class="sticky-footer">
          <div class="sticky-footer-row">
            <button type="button" class="btn btn-outline" id="emp-fake-back">Back</button>
            <button type="button" class="btn btn-tertiary flex-1" id="emp-shuffle-start" ${canShuffle ? "" : "disabled"}>
              ${svg.shuffle} <span>Shuffle ${totalCount} Names</span>
            </button>
          </div>
        </div>
      </div>
    `;
  }

  // PLAY_BOARD
  const totalCount = emp.shuffledEntries.length;
  const markedCount = emp.shuffledEntries.filter((e) => e.isMarkedOff).length;
  const remainingCount = totalCount - markedCount;
  const fakeLeft = emp.shuffledEntries.filter((e) => e.isFake && !e.isMarkedOff).length;
  const displayed = orderEmpireEntriesForBoard(emp.shuffledEntries, emp.boardFilter);
  const remainingEntries = displayed.filter(({ entry }) => !entry.isMarkedOff);
  const markedOffEntries = displayed.filter(({ entry }) => entry.isMarkedOff);
  const renderEntryButton = ({ entry, readOrder }) => {
    const showFake = entry.isFake && emp.showFakeHighlight;
    const isSkipped = !entry.isMarkedOff && Boolean(emp.skippedIds?.has?.(entry.id));
    return `
      <button type="button" class="empire-entry ${showFake ? "fake" : ""} ${entry.isMarkedOff ? "marked" : ""}" data-emp-toggle="${escapeHtml(entry.id)}">
        <span style="color:${entry.isMarkedOff ? (showFake ? "var(--tertiary)" : "var(--secondary)") : showFake ? "var(--tertiary)" : "var(--muted)"}; display:inline-flex;">
          ${entry.isMarkedOff ? svg.checkCircle : svg.circle}
        </span>
        <span style="width:26px; font-weight:700; font-size:13px; opacity:0.7;">${readOrder}.</span>
        <span class="empire-entry-name">${escapeHtml(entry.name)}</span>
        ${showFake ? `<span class="pill tertiary-solid">FAKE</span>` : isSkipped ? `<span class="pill">Skipped</span>` : entry.isMarkedOff ? `<span class="pill">Out</span>` : ""}
      </button>
    `;
  };

  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="emp-back" aria-label="Leave Empire">${svg.back}</button>
        ${badgeEmpire(true)}
        <div class="top-header-text">
          <h1>Empire</h1>
          <div class="subtitle">${subtitle}</div>
        </div>
        <button type="button" class="icon-btn" id="emp-help" aria-label="How to play Empire">${svg.help}</button>
      </div>

      <div class="screen-scroll with-sticky-footer">
        <div class="card">
          <div class="muted-text">Read every name aloud in this locked shuffled order. Tap any name to mark it off—checked-off names move to the bottom while everything left stays in original order at the top.</div>
          <div class="stat-grid">
            <div class="stat-box primary"><div class="stat-value">${remainingCount}</div><div class="stat-label">Remaining</div></div>
            <div class="stat-box"><div class="stat-value">${markedCount}</div><div class="stat-label">Marked Off</div></div>
            <div class="stat-box tertiary"><div class="stat-value">${fakeLeft}</div><div class="stat-label">Fake Left</div></div>
          </div>
          <div class="flow-row">
            <button type="button" class="chip ${emp.boardFilter === "ALL" ? "selected" : ""}" id="emp-filter-all">All (${totalCount})</button>
            <button type="button" class="chip ${emp.boardFilter === "REMAINING" ? "selected" : ""}" id="emp-filter-rem">Remaining (${remainingCount})</button>
            <button type="button" class="chip ${emp.showFakeHighlight ? "selected-tertiary" : ""}" id="emp-toggle-fake-color">
              ${emp.showFakeHighlight ? svg.eye : svg.eyeOff} <span>${emp.showFakeHighlight ? "Fake Color On" : "Fake Hidden"}</span>
            </button>
            ${
              remainingEntries.length >= 2
                ? `<button type="button" class="chip" id="emp-skip-current">${svg.skipNext} <span>Skip Current</span></button>`
                : ""
            }
          </div>
        </div>

        ${
          remainingCount === 0 && totalCount > 0
            ? `
          <div class="card secondary-tint">
            <div style="font-weight:750; font-size:16px;">All Names Marked Off!</div>
            <div class="muted-text">Tap any name below to unmark it or start a new Empire game.</div>
          </div>
        `
            : ""
        }

        <div style="display:flex; flex-direction:column; gap:10px;">
          ${
            displayed.length === 0
              ? `<div class="card low"><div class="muted-text">No remaining names. Switch to "All" to view marked-off entries.</div></div>`
              : `
                ${remainingEntries.map(renderEntryButton).join("")}
                ${
                  markedOffEntries.length > 0
                    ? `<div class="muted-text" style="font-weight:700; font-size:12px; padding:6px 4px 0;">Checked Off (${markedOffEntries.length}) · Original Order</div>${markedOffEntries.map(renderEntryButton).join("")}`
                    : ""
                }
              `
          }
        </div>
      </div>

      <div class="sticky-footer">
        <button type="button" class="btn btn-tertiary full" id="emp-new-game">New Game</button>
      </div>
    </div>
  `;
}

export function bindEmpireEvents(container, state, actions) {
  const emp = state.empire;

  document.getElementById("emp-help")?.addEventListener("click", () => showGuideModal("empire"));
  document.getElementById("emp-back")?.addEventListener("click", () => {
    const hasProgress = emp.realNames.length > 0 || emp.shuffledEntries.length > 0 || emp.fakeName1 || emp.fakeName2 || emp.fakeName3;
    if (!hasProgress) {
      actions.navigate("home");
      return;
    }
    showConfirmModal({
      title: "Leave Empire?",
      body: "Returning to the home screen will clear the entered names and current board.",
      confirmLabel: "Leave",
      onConfirm: () => {
        actions.empireResetNewGame();
        actions.navigate("home");
      }
    });
  });

  if (emp.phase === "ENTER_PLAYER_NAMES") {
    const input = document.getElementById("emp-player-input");
    input?.addEventListener("input", (e) => actions.empireSetPlayerInput(e.target.value, false));
    input?.addEventListener("keydown", (e) => {
      if (e.key === "Enter") {
        e.preventDefault();
        actions.empireAddPlayerName();
      }
    });
    document.getElementById("emp-add-name")?.addEventListener("click", () => actions.empireAddPlayerName());
    document.getElementById("emp-mask-toggle")?.addEventListener("click", () => actions.empireToggleMask());
    document.getElementById("emp-clear-names")?.addEventListener("click", () => actions.empireClearNames());
    container.querySelectorAll("[data-emp-del]").forEach((btn) => {
      btn.addEventListener("click", () => actions.empireRemoveName(Number(btn.getAttribute("data-emp-del"))));
    });
    document.getElementById("emp-to-fakes")?.addEventListener("click", () => actions.empireProceedToFakes());
  }

  if (emp.phase === "ENTER_FAKE_NAMES") {
    const goBack = () => actions.empireBackToRealNames();
    document.getElementById("emp-back-to-real")?.addEventListener("click", goBack);
    document.getElementById("emp-fake-back")?.addEventListener("click", goBack);
    [1, 2, 3].forEach((slot) => {
      const el = document.getElementById(`emp-fake-${slot}`);
      el?.addEventListener("input", (e) => actions.empireSetFakeName(slot - 1, e.target.value, false));
      el?.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
          e.preventDefault();
          if (slot < 3) {
            document.getElementById(`emp-fake-${slot + 1}`)?.focus();
          } else {
            actions.empireSubmitFakesAndShuffle();
          }
        }
      });
    });
    document.getElementById("emp-shuffle-start")?.addEventListener("click", () => actions.empireSubmitFakesAndShuffle());
  }

  if (emp.phase === "PLAY_BOARD") {
    document.getElementById("emp-filter-all")?.addEventListener("click", () => actions.empireSetFilter("ALL"));
    document.getElementById("emp-filter-rem")?.addEventListener("click", () => actions.empireSetFilter("REMAINING"));
    document.getElementById("emp-toggle-fake-color")?.addEventListener("click", () => actions.empireToggleFakeHighlight());
    document.getElementById("emp-skip-current")?.addEventListener("click", () => actions.empireSkipNextEntry());
    container.querySelectorAll("[data-emp-toggle]").forEach((btn) => {
      btn.addEventListener("click", () => actions.empireToggleMarked(btn.getAttribute("data-emp-toggle")));
    });
    document.getElementById("emp-new-game")?.addEventListener("click", () => {
      showConfirmModal({
        title: "Start a New Empire Game?",
        body: "This will clear the current names and let everyone submit new names.",
        confirmLabel: "New Game",
        onConfirm: () => actions.empireResetNewGame()
      });
    });
  }
}
