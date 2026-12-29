import { badgeMafia, svg } from "../icons.js";
import {
  MIN_MAFIA_PLAYERS,
  MafiaFaction,
  MafiaRole,
  maxAllowedMafiaCount,
  recommendedMafiaCount,
  validateMafiaRoleConfig
} from "../logic.js";
import {
  attachHoldToReveal,
  bindQuickAddRecentEvents,
  escapeHtml,
  renderQuickAddRecentSection,
  showConfirmModal
} from "./components.js";

function formatClock(totalSeconds) {
  const m = Math.floor(totalSeconds / 60);
  const s = totalSeconds % 60;
  return `${m}:${String(s).padStart(2, "0")}`;
}

function factionPillClass(faction) {
  if (faction === MafiaFaction.MAFIA) return "tertiary-solid";
  if (faction === MafiaFaction.TOWN) return "secondary";
  return "buttercream";
}

function buildMasterRosterCard(players) {
  return `
    <div class="card low" style="padding:12px 14px; gap:8px;">
      <div class="row-between">
        <div style="font-weight:750; font-size:14px;">Moderator Master Roster</div>
        <span class="pill">Eyes Only</span>
      </div>
      <div style="display:flex; flex-direction:column; gap:6px;">
        ${players
          .map(
            (p) => `
          <div class="row-between" style="opacity:${p.isAlive ? "1" : "0.55"}; font-size:13px;">
            <span style="font-weight:650; ${p.isAlive ? "" : "text-decoration:line-through;"}">
              ${escapeHtml(p.name)}${p.isMayorRevealed ? " (Mayor 2×)" : ""}
            </span>
            <span class="pill ${factionPillClass(p.role.faction)}">${escapeHtml(p.role.displayName)}</span>
          </div>
        `
          )
          .join("")}
      </div>
    </div>
  `;
}

export function renderMafiaScreen(state) {
  const maf = state.mafia;
  const recent = state.persisted.recentPlayers ?? [];

  if (maf.phase === "SETUP") {
    const count = maf.circlePlayers.length;
    const quickNames = recent.filter(
      (r) => !maf.circlePlayers.some((p) => p.toLowerCase() === r.toLowerCase())
    );
    const maxMafia = maxAllowedMafiaCount(count);
    const configErr = validateMafiaRoleConfig(count, maf.roleConfig);
    const specialsCount = [
      maf.roleConfig.includeDoctor,
      maf.roleConfig.includeDetective,
      maf.roleConfig.includeJester,
      maf.roleConfig.includeMayor
    ].filter(Boolean).length;
    const villagerCount = Math.max(0, count - maf.roleConfig.mafiaCount - specialsCount);

    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="maf-back-hub" aria-label="Back to games hub">${svg.back}</button>
          ${badgeMafia(true)}
          <div class="top-header-text">
            <h1>Mafia</h1>
            <div class="subtitle">Hidden roles · Dedicated Moderator</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="mafia" aria-label="How to play Mafia">${svg.help}</button>
        </div>

        <div class="screen-scroll with-sticky-footer">
          <div class="card">
            <div class="row-between">
              <div style="font-weight:750; font-size:17px;">Players (Circle Order)</div>
              <span class="pill primary">${count} players</span>
            </div>
            <div class="muted-text">Add at least ${MIN_MAFIA_PLAYERS} playing members (5+ recommended). Moderator does not need a seat in the circle.</div>
            ${
              count === 0 && recent.length >= MIN_MAFIA_PLAYERS
                ? `<button type="button" class="btn btn-outline btn-sm" id="maf-load-all-recent">${svg.groups} <span>Use Recent Circle (${recent.length} players)</span></button>`
                : ""
            }
            <div class="input-row">
              <input id="maf-player-input" class="field" type="text" placeholder="Enter player name" value="${escapeHtml(maf.playerNameInput)}" autocomplete="off" />
              <button type="button" class="btn btn-primary" id="maf-add-player">${svg.add} <span>Add</span></button>
            </div>
            ${maf.inputError ? `<div class="error-text">${escapeHtml(maf.inputError)}</div>` : ""}

            ${renderQuickAddRecentSection({
              quickNames,
              gamePrefix: "maf",
              accentColorVar: "var(--primary)"
            })}

            ${
              count > 0
                ? `
              <div style="display:flex; flex-direction:column; gap:8px;">
                <div class="row-between">
                  <span class="muted-text">Seating order</span>
                  <button type="button" class="btn-text" id="maf-clear-players" style="padding:2px 6px; min-height:32px;">Clear</button>
                </div>
                ${maf.circlePlayers
                  .map(
                    (name, idx) => `
                  <div class="list-row">
                    <span class="order-badge">${idx + 1}</span>
                    <span style="flex:1; font-weight:650;">${escapeHtml(name)}</span>
                    <button type="button" class="icon-btn" data-maf-up="${idx}" ${idx === 0 ? "disabled" : ""} aria-label="Move up">${svg.up}</button>
                    <button type="button" class="icon-btn" data-maf-down="${idx}" ${idx === count - 1 ? "disabled" : ""} aria-label="Move down">${svg.down}</button>
                    <button type="button" class="icon-btn" data-maf-del="${idx}" aria-label="Remove">${svg.close}</button>
                  </div>
                `
                  )
                  .join("")}
              </div>
            `
                : ""
            }
          </div>

          <div class="card">
            <div style="font-weight:750; font-size:17px;">Moderator (Optional Name)</div>
            <input id="maf-mod-input" class="field" type="text" placeholder="e.g. Alex (Neutral Host)" value="${escapeHtml(maf.moderatorName)}" autocomplete="off" />
            <div class="muted-text">The Moderator guides Night &amp; Day turns after everyone privately checks their role.</div>
          </div>

          <div class="card">
            <div class="row-between">
              <div>
                <div style="font-weight:750; font-size:17px;">Mafia Team</div>
                <div class="muted-text">Recommended: ${recommendedMafiaCount(Math.max(4, count))} for ${Math.max(4, count)} players</div>
              </div>
              <div class="row-gap">
                <button type="button" class="btn btn-outline btn-sm" id="maf-dec-count" ${maf.roleConfig.mafiaCount <= 1 ? "disabled" : ""}>−</button>
                <span style="min-width:26px; text-align:center; font-weight:800; font-size:18px;">${maf.roleConfig.mafiaCount}</span>
                <button type="button" class="btn btn-outline btn-sm" id="maf-inc-count" ${maf.roleConfig.mafiaCount >= maxMafia ? "disabled" : ""}>+</button>
              </div>
            </div>

            ${count >= MIN_MAFIA_PLAYERS ? `<span class="pill secondary">${villagerCount} Villager${villagerCount === 1 ? "" : "s"} in pool</span>` : ""}

            <div class="divider"></div>

            <div class="row-between">
              <div style="flex:1;">
                <div style="font-weight:700;">Doctor (Core)</div>
                <div class="muted-text">Saves 1 player per night (never twice in a row)</div>
              </div>
              <button type="button" id="maf-toggle-doctor" class="switch-btn ${maf.roleConfig.includeDoctor ? "on" : ""}" role="switch" aria-checked="${maf.roleConfig.includeDoctor}" aria-label="Toggle Doctor">
                <span class="switch-knob"></span>
              </button>
            </div>

            <div class="row-between">
              <div style="flex:1;">
                <div style="font-weight:700;">Detective (Core)</div>
                <div class="muted-text">Inspects 1 player each night (Mafia vs Innocent)</div>
              </div>
              <button type="button" id="maf-toggle-detective" class="switch-btn ${maf.roleConfig.includeDetective ? "on" : ""}" role="switch" aria-checked="${maf.roleConfig.includeDetective}" aria-label="Toggle Detective">
                <span class="switch-knob"></span>
              </button>
            </div>

            <div class="divider"></div>

            <div style="font-weight:750; font-size:15px;">Optional Add-In Roles</div>
            <div class="flow-row">
              <button type="button" class="chip ${maf.roleConfig.includeGodfather ? "selected-tertiary" : ""}" data-maf-opt="includeGodfather">${maf.roleConfig.includeGodfather ? svg.check : ""} Godfather</button>
              <button type="button" class="chip ${maf.roleConfig.includeJester ? "selected" : ""}" data-maf-opt="includeJester">${maf.roleConfig.includeJester ? svg.check : ""} Jester</button>
              <button type="button" class="chip ${maf.roleConfig.includeMayor ? "selected-secondary" : ""}" data-maf-opt="includeMayor">${maf.roleConfig.includeMayor ? svg.check : ""} Mayor</button>
            </div>
            <div class="muted-text" style="font-size:12px;">
              <strong>Godfather</strong>: Mafia boss who reads Innocent to Detective.<br/>
              <strong>Jester</strong>: Neutral role that wins solo if voted out by Day.<br/>
              <strong>Mayor</strong>: Town role whose Day vote counts 2× when revealed.
            </div>

            <div class="divider"></div>

            <div class="row-between">
              <div style="font-weight:700; font-size:15px;">Day Timer</div>
              <div class="flow-row">
                ${[
                  [0, "Off"],
                  [120, "2m"],
                  [180, "3m"],
                  [300, "5m"]
                ]
                  .map(
                    ([sec, lbl]) =>
                      `<button type="button" class="chip ${maf.dayDiscussionSecondsOption === sec ? "selected" : ""}" data-maf-timer="${sec}">${lbl}</button>`
                  )
                  .join("")}
              </div>
            </div>
          </div>
        </div>

        <div class="sticky-footer">
          ${configErr ? `<div class="muted-text">${escapeHtml(configErr)}</div>` : ""}
          <button type="button" class="btn btn-primary full" id="maf-start-game" ${configErr ? "disabled" : ""}>
            ${svg.play} <span>Deal Roles</span>
          </button>
        </div>
      </div>
    `;
  }

  if (maf.phase === "PASS_AND_REVEAL") {
    const viewedCount = maf.players.filter((p) => p.hasViewedRole).length;
    const allViewed = viewedCount === maf.players.length && maf.players.length > 0;
    const modDisplay = maf.moderatorName.trim() ? `Mod: ${maf.moderatorName.trim()}` : "Moderator Guided";

    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="maf-exit-game" aria-label="Leave Mafia">${svg.back}</button>
          ${badgeMafia(true)}
          <div class="top-header-text">
            <h1>Secret Role Reveal</h1>
            <div class="subtitle">Tap your name, hold to peek</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="mafia" aria-label="How to play Mafia">${svg.help}</button>
        </div>
        <div class="screen-scroll with-sticky-footer">
          <div class="card low">
            <div class="row-between">
              <span class="pill primary">${viewedCount} / ${maf.players.length} checked</span>
              <span class="pill">${escapeHtml(modDisplay)}</span>
            </div>
            <div class="muted-text">Make sure the Moderator does NOT peek until all players hand over the phone!</div>
          </div>

          <div style="display:flex; flex-direction:column; gap:10px;">
            ${maf.players
              .map(
                (p, idx) => `
              <div class="list-row card ${p.hasViewedRole ? "low" : ""}" style="flex-direction:row; padding:8px 12px; gap:8px; align-items:center;">
                <button type="button" class="btn-text" style="flex:1; display:flex; flex-direction:row; align-items:center; gap:10px; justify-content:flex-start; padding:6px 4px; min-height:48px;" data-maf-reveal="${escapeHtml(p.id)}">
                  <span class="order-badge">${idx + 1}</span>
                  <span style="flex:1; font-weight:700; text-align:left; font-size:16px; color:var(--on-surface);">${escapeHtml(p.name)}</span>
                  <span class="pill ${p.skippedThisRound ? "" : p.hasViewedRole ? "secondary" : "primary"}">${p.skippedThisRound ? "Skipped" : p.hasViewedRole ? "Checked" : "Ready"}</span>
                </button>
                ${
                  !p.hasViewedRole
                    ? `<button type="button" class="btn btn-outline btn-sm" style="min-height:44px;" data-maf-skip-reveal="${escapeHtml(p.id)}">${svg.skipNext} <span>Skip</span></button>`
                    : ""
                }
              </div>
            `
              )
              .join("")}
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-primary full" id="maf-to-handoff" ${allViewed ? "" : "disabled"}>
            <span>All Checked — Hand to Moderator</span> ${svg.forward}
          </button>
        </div>
      </div>
    `;
  }

  if (maf.phase === "HOLD_REVEAL") {
    const player = maf.players.find((p) => p.id === maf.activeRevealPlayerId);
    if (!player) return "";
    const teammates = maf.players.filter(
      (p) => p.id !== player.id && p.role.faction === MafiaFaction.MAFIA
    );
    const isMafia = player.role.faction === MafiaFaction.MAFIA;
    const isNeutral = player.role.faction === MafiaFaction.NEUTRAL;

    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="maf-reveal-back" aria-label="Back without marking">${svg.back}</button>
          <div class="top-header-text">
            <h1>${escapeHtml(player.name)}</h1>
            <div class="subtitle">Keep the screen shielded from others</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="mafia" aria-label="How to play Mafia">${svg.help}</button>
        </div>
        <div class="screen-scroll with-sticky-footer">
          <button type="button" class="btn btn-outline full" id="maf-reveal-skip">${svg.skipNext} <span>Skip ${escapeHtml(player.name)}</span></button>
          <div class="card primary-tint" style="text-align:center; align-items:center; padding:14px 16px;">
            <span class="pill primary">Now Viewing</span>
            <div style="font-size:30px; font-weight:900; line-height:1.15;">${escapeHtml(player.name)}</div>
          </div>
          ${
            !maf.revealUnlocked
              ? `
            <div class="hold-card" id="maf-hold-card" role="button" tabindex="0">
              <div style="font-size:22px; font-weight:800;">Press &amp; Hold to See Role</div>
              <div class="muted-text">Hold briefly to unlock — stays visible until you tap Hide</div>
              <div class="hold-progress-bar" id="maf-hold-bar" style="width:0%;"></div>
            </div>
          `
              : `
            <div class="card ${isMafia ? "tertiary-tint" : isNeutral ? "low" : "secondary-tint"}" style="text-align:center; align-items:center; padding:24px;">
              <span class="pill ${factionPillClass(player.role.faction)}">${escapeHtml(player.role.factionLabel)}</span>
              <div style="font-size:32px; font-weight:850; margin-top:4px;">${escapeHtml(player.role.displayName)}</div>
              <div style="font-weight:700; font-size:15px; opacity:0.9;">${escapeHtml(player.role.shortTagline)}</div>
              <div class="muted-text" style="font-size:14px; line-height:1.45;">${escapeHtml(player.role.roleDescription)}</div>
            </div>
            ${
              isMafia
                ? `
              <div class="card tertiary-tint">
                <div style="font-weight:750;">Fellow Mafia Teammates</div>
                ${
                  teammates.length
                    ? `<div class="flow-row">${teammates
                        .map(
                          (t) =>
                            `<span class="pill tertiary-solid">${escapeHtml(t.name)}${t.role.id === MafiaRole.GODFATHER.id ? " (Godfather)" : ""}</span>`
                        )
                        .join("")}</div>`
                    : `<div class="muted-text">You are the only Mafia member in this game.</div>`
                }
              </div>
            `
                : ""
            }
          `
          }
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-primary full" id="maf-reveal-done" ${maf.revealUnlocked ? "" : "disabled"}>
            ${svg.check} <span>Hide &amp; Pass Phone</span>
          </button>
        </div>
      </div>
    `;
  }

  if (maf.phase === "MODERATOR_HANDOFF") {
    const modTarget = maf.moderatorName.trim() || "the Moderator";
    return `
      <div class="screen-frame">
        <div class="top-header">
          <button type="button" class="icon-btn" id="maf-exit-game" aria-label="Leave Mafia">${svg.back}</button>
          ${badgeMafia(true)}
          <div class="top-header-text">
            <h1>Hand to Moderator</h1>
            <div class="subtitle">All ${maf.players.length} roles are hidden</div>
          </div>
          <button type="button" class="icon-btn" data-open-guide="mafia" aria-label="How to play Mafia">${svg.help}</button>
        </div>
        <div class="screen-scroll with-sticky-footer" style="justify-content:center;">
          <div class="card primary-tint" style="text-align:center; align-items:center; padding:28px 22px;">
            <div class="hero-circle">${svg.lock}</div>
            <span class="pill primary">Privacy Gate</span>
            <div style="font-size:24px; font-weight:850;">Hand Phone to ${escapeHtml(modTarget)}</div>
            <div class="muted-text" style="font-size:14px; line-height:1.45;">
              Only the Moderator should view the screen from here forward. You will guide Night kills, Doctor saves, Detective inspections, and Day votes.
            </div>
          </div>
        </div>
        <div class="sticky-footer">
          <button type="button" class="btn btn-primary full" id="maf-start-night1">
            <span>I'm the Moderator — Start Night 1</span> ${svg.forward}
          </button>
        </div>
      </div>
    `;
  }

  // Console phases: NIGHT_MAFIA, NIGHT_DOCTOR, NIGHT_DETECTIVE, MORNING_NEWS, DAY_DISCUSSION_VOTE
  if (
    maf.phase === "NIGHT_MAFIA" ||
    maf.phase === "NIGHT_DOCTOR" ||
    maf.phase === "NIGHT_DETECTIVE" ||
    maf.phase === "MORNING_NEWS" ||
    maf.phase === "DAY_DISCUSSION_VOTE"
  ) {
    const livingPlayers = maf.players.filter((p) => p.isAlive);
    const livingMafiaCount = livingPlayers.filter((p) => p.role.faction === MafiaFaction.MAFIA).length;
    const isNight = maf.phase.startsWith("NIGHT_");
    const phaseTitle =
      maf.phase === "NIGHT_MAFIA"
        ? `Night ${maf.roundNumber} — Mafia`
        : maf.phase === "NIGHT_DOCTOR"
        ? `Night ${maf.roundNumber} — Doctor`
        : maf.phase === "NIGHT_DETECTIVE"
        ? `Night ${maf.roundNumber} — Detective`
        : maf.phase === "MORNING_NEWS"
        ? `Morning ${maf.roundNumber} News`
        : `Day ${maf.roundNumber} Discussion & Vote`;

    let bodyHtml = "";
    let footerHtml = "";

    if (maf.phase === "NIGHT_MAFIA") {
      const livingMafiaNames = livingPlayers
        .filter((p) => p.role.faction === MafiaFaction.MAFIA)
        .map((p) => `${p.name}${p.role.id === MafiaRole.GODFATHER.id ? " (Godfather)" : ""}`);

      bodyHtml = `
        <button type="button" class="btn btn-outline full" id="maf-skip-night-kill">${svg.skipNext} <span>Skip Night Kill (No Kill)</span></button>
        <div class="card primary-tint">
          <div class="row-between">
            <span class="pill tertiary-solid">Moderator Script</span>
          </div>
          <div style="font-size:24px; font-weight:900; line-height:1.2;">Mafia: ${escapeHtml(livingMafiaNames.join(", "))}</div>
          <div style="font-size:16px; font-weight:700;">"Everyone close your eyes. Mafia, wake up and quietly choose one player to eliminate."</div>
        </div>
        <div style="display:flex; flex-direction:column; gap:8px;">
          ${livingPlayers
            .map((p) => {
              const selected = maf.nightMafiaTargetId === p.id;
              const isMafMate = p.role.faction === MafiaFaction.MAFIA;
              return `
                <button type="button" class="list-row clickable ${selected ? "tertiary-tint" : ""}" data-maf-kill="${escapeHtml(p.id)}">
                  <span style="flex:1; font-weight:700;">${escapeHtml(p.name)}${isMafMate ? ` <span class="muted-text">(${escapeHtml(p.role.displayName)})</span>` : ""}</span>
                  <span class="pill ${selected ? "tertiary-solid" : ""}">${selected ? "Targeted" : "Select"}</span>
                </button>
              `;
            })
            .join("")}
        </div>
      `;
      footerHtml = `
        <button type="button" class="btn btn-primary full" id="maf-confirm-mafia" ${maf.nightMafiaTargetId ? "" : "disabled"}>
          <span>Confirm Mafia Target</span> ${svg.forward}
        </button>
      `;
    } else if (maf.phase === "NIGHT_DOCTOR") {
      const doctorPlayer = livingPlayers.find((p) => p.role.id === MafiaRole.DOCTOR.id);
      bodyHtml = `
        <button type="button" class="btn btn-outline full" id="maf-skip-doctor">${svg.skipNext} <span>Skip Doctor Save</span></button>
        <div class="card secondary-tint">
          <div class="row-between">
            <span class="pill secondary">Doctor</span>
            ${maf.lastDoctorSavedPlayerId ? `<span class="pill">No repeat rule active</span>` : ""}
          </div>
          <div style="font-size:26px; font-weight:900; line-height:1.15;">${escapeHtml(doctorPlayer?.name ?? "Doctor")}</div>
          <div style="font-size:16px; font-weight:700;">"Mafia, close your eyes. Doctor, wake up and point to one player to protect tonight."</div>
        </div>
        <div style="display:flex; flex-direction:column; gap:8px;">
          ${livingPlayers
            .map((p) => {
              const isRepeat = p.id === maf.lastDoctorSavedPlayerId;
              const selected = maf.nightDoctorSaveId === p.id;
              return `
                <button type="button" class="list-row clickable ${selected ? "secondary-tint" : ""}" data-maf-save="${escapeHtml(p.id)}" ${isRepeat ? "disabled" : ""}>
                  <div style="flex:1;">
                    <div style="font-weight:700;">${escapeHtml(p.name)}</div>
                    ${isRepeat ? `<div class="muted-text">Protected last night</div>` : ""}
                  </div>
                  <span class="pill ${isRepeat ? "" : selected ? "secondary" : ""}">${isRepeat ? "Last Night" : selected ? "Protected" : "Select"}</span>
                </button>
              `;
            })
            .join("")}
        </div>
      `;
      footerHtml = `
        <button type="button" class="btn btn-secondary full" id="maf-confirm-doctor" ${maf.nightDoctorSaveId ? "" : "disabled"}>
          ${svg.shield} <span>Confirm Protection</span>
        </button>
      `;
    } else if (maf.phase === "NIGHT_DETECTIVE") {
      const detPlayer = livingPlayers.find((p) => p.role.id === MafiaRole.DETECTIVE.id);
      const inspected = livingPlayers.find((p) => p.id === maf.nightDetectiveTargetId);
      const isResultMafia = Boolean(maf.nightDetectiveResultIsMafia);

      bodyHtml = `
        <button type="button" class="btn btn-outline full" id="maf-skip-detective">${svg.skipNext} <span>Skip Detective Inspection</span></button>
        <div class="card primary-tint">
          <span class="pill primary" style="align-self:flex-start;">Detective</span>
          <div style="font-size:26px; font-weight:900; line-height:1.15;">${escapeHtml(detPlayer?.name ?? "Detective")}</div>
          <div style="font-size:16px; font-weight:700;">"Doctor, close your eyes. Detective, wake up and point to one player to inspect."</div>
        </div>
        ${
          inspected
            ? `
          <div class="card ${isResultMafia ? "tertiary-tint" : "secondary-tint"}" style="text-align:center; align-items:center; padding:20px;">
            <span class="pill ${isResultMafia ? "tertiary-solid" : "secondary"}">${isResultMafia ? "MAFIA" : "INNOCENT"}</span>
            <div style="font-size:20px; font-weight:800; margin-top:4px;">${escapeHtml(inspected.name)} reads ${isResultMafia ? "MAFIA" : "INNOCENT"}</div>
            <div class="muted-text">Silently nod thumbs-${isResultMafia ? "down (Mafia)" : "up (Innocent)"} to ${escapeHtml(detPlayer?.name ?? "the Detective")}.</div>
          </div>
        `
            : `
          <div style="display:flex; flex-direction:column; gap:8px;">
            ${livingPlayers
              .map((p) => `
                <button type="button" class="list-row clickable" data-maf-inspect="${escapeHtml(p.id)}">
                  <span style="flex:1; font-weight:700;">${escapeHtml(p.name)}</span>
                  <span class="pill primary">${svg.search} <span>Inspect</span></span>
                </button>
              `)
              .join("")}
          </div>
        `
        }
      `;
      footerHtml = `
        <button type="button" class="btn btn-primary full" id="maf-confirm-detective" ${inspected ? "" : "disabled"}>
          <span>Continue to Morning News</span> ${svg.forward}
        </button>
      `;
    } else if (maf.phase === "MORNING_NEWS") {
      const elim = maf.lastMorningEliminatedPlayer;
      let newsCard = "";
      if (maf.lastMorningSaved) {
        newsCard = `
          <div class="card secondary-tint">
            <span class="pill secondary">Morning Announcement</span>
            <div style="font-size:22px; font-weight:850;">Saved by the Doctor!</div>
            <div class="muted-text">Everyone survived the night—nobody was eliminated.</div>
          </div>
        `;
      } else if (elim) {
        newsCard = `
          <div class="card tertiary-tint">
            <span class="pill tertiary-solid">Morning Announcement</span>
            <div style="font-size:22px; font-weight:850;">${escapeHtml(elim.name)} Was Eliminated</div>
            <div style="font-weight:700;">Revealed Role: ${escapeHtml(elim.role.displayName)}</div>
          </div>
        `;
      } else {
        newsCard = `
          <div class="card low">
            <span class="pill">Morning Announcement</span>
            <div style="font-size:22px; font-weight:850;">A Quiet Night</div>
            <div class="muted-text">No one was eliminated overnight.</div>
          </div>
        `;
      }

      bodyHtml = `
        ${newsCard}
        <div class="card">
          <div style="font-weight:750;">Table Status (${livingPlayers.length} Alive)</div>
          <div class="flow-row">
            ${livingPlayers
              .map((p) => `<span class="pill">${escapeHtml(p.name)}${p.isMayorRevealed ? " (Mayor 2×)" : ""}</span>`)
              .join("")}
          </div>
        </div>
      `;
      footerHtml = maf.winnerState
        ? `<button type="button" class="btn btn-primary full" id="maf-to-results"><span>Reveal Final Winner</span> ${svg.forward}</button>`
        : `<button type="button" class="btn btn-primary full" id="maf-to-day"><span>Start Day ${maf.roundNumber} Discussion</span> ${svg.forward}</button>`;
    } else if (maf.phase === "DAY_DISCUSSION_VOTE") {
      if (!maf.dayVerdictRecorded) {
        const unrevealedMayor = livingPlayers.find(
          (p) => p.role.id === MafiaRole.MAYOR.id && !p.isMayorRevealed
        );
        bodyHtml = `
          ${
            maf.dayTimerTotalSeconds > 0
              ? `
            <div class="card">
              <div class="row-between">
                <div>
                  <div class="muted-text">Day Discussion Timer</div>
                  <div id="maf-timer-display" style="font-size:30px; font-weight:850; font-variant-numeric:tabular-nums;">${formatClock(maf.dayTimerRemainingSeconds)}</div>
                </div>
                <div class="row-gap">
                  <button type="button" class="btn btn-primary btn-sm" id="maf-timer-toggle">${maf.isDayTimerRunning ? "Pause" : "Start"}</button>
                  <button type="button" class="btn btn-outline btn-sm" id="maf-timer-reset">Reset</button>
                </div>
              </div>
            </div>
          `
              : ""
          }
          ${
            unrevealedMayor
              ? `
            <button type="button" class="btn btn-secondary full" id="maf-reveal-mayor">
              ${svg.gavel} <span>Mayor Reveal: ${escapeHtml(unrevealedMayor.name)} claims 2× Vote</span>
            </button>
          `
              : ""
          }
          <button type="button" class="btn btn-outline full" id="maf-skip-vote">${svg.skipNext} <span>Skip / Tie Day Vote</span></button>
          <div class="card low" style="padding:12px 14px;">
            <div style="font-weight:700; font-size:14px;">Day Vote — Select Player to Eliminate</div>
            <div class="muted-text">Tap a player below or tap Skip / Tie above if Town does not reach a majority.</div>
          </div>
          <div style="display:flex; flex-direction:column; gap:8px;">
            ${livingPlayers
              .map((p) => {
                const selected = maf.dayVoteTargetId === p.id;
                return `
                  <button type="button" class="list-row clickable ${selected ? "tertiary-tint" : ""}" data-maf-vote="${escapeHtml(p.id)}">
                    <div style="flex:1;">
                      <div style="font-weight:700;">${escapeHtml(p.name)}</div>
                      ${p.isMayorRevealed ? `<span class="pill secondary" style="margin-top:4px;">Alive · Mayor 2×</span>` : ""}
                    </div>
                    <span class="pill ${selected ? "tertiary-solid" : ""}">${selected ? "Eliminate" : "Select"}</span>
                  </button>
                `;
              })
              .join("")}
          </div>
        `;
        footerHtml = `
          <button type="button" class="btn btn-primary full" id="maf-confirm-vote" ${maf.dayVoteTargetId ? "" : "disabled"}>
            ${svg.gavel} <span>Vote Out Selected</span>
          </button>
        `;
      } else {
        const elim = maf.lastDayEliminatedPlayer;
        bodyHtml = `
          <div class="card ${elim ? "tertiary-tint" : "low"}">
            <span class="pill ${elim ? "tertiary-solid" : ""}">${elim ? "Town Verdict" : "No Elimination"}</span>
            <div style="font-size:22px; font-weight:850;">
              ${elim ? `${escapeHtml(elim.name)} Was Voted Out` : "Town Tied or Skipped the Vote"}
            </div>
            ${elim ? `<div style="font-weight:700;">Revealed Role: ${escapeHtml(elim.role.displayName)}</div>` : `<div class="muted-text">Night falls with everyone still alive from Day ${maf.roundNumber}.</div>`}
          </div>
          <div class="card">
            <div style="font-weight:750;">Remaining Living Players (${livingPlayers.length})</div>
            <div class="flow-row">
              ${livingPlayers
                .map((p) => `<span class="pill">${escapeHtml(p.name)}${p.isMayorRevealed ? " (Mayor 2×)" : ""}</span>`)
                .join("")}
            </div>
          </div>
        `;
        footerHtml = maf.winnerState
          ? `<button type="button" class="btn btn-primary full" id="maf-to-results"><span>Reveal Final Winner</span> ${svg.forward}</button>`
          : `<button type="button" class="btn btn-primary full" id="maf-next-night"><span>Begin Night ${maf.roundNumber + 1}</span> ${svg.forward}</button>`;
      }
    }

    return `
      <div class="screen-frame">
        <div class="top-header">
          <div class="order-badge" style="width:38px; height:38px; border-radius:12px;">${isNight ? svg.moon : svg.sun}</div>
          <div class="top-header-text">
            <h1>${escapeHtml(phaseTitle)}</h1>
            <div class="subtitle">${livingPlayers.length}/${maf.players.length} alive · ${livingMafiaCount} Mafia left</div>
          </div>
          <button type="button" class="chip ${maf.moderatorRosterExpanded ? "selected" : ""}" id="maf-toggle-peek" style="min-height:36px; padding:4px 10px;">
            ${maf.moderatorRosterExpanded ? svg.eyeOff : svg.eye} <span>${maf.moderatorRosterExpanded ? "Hide" : "Roles"}</span>
          </button>
          <button type="button" class="icon-btn" data-open-guide="mafia" aria-label="How to play Mafia">${svg.help}</button>
          <button type="button" class="icon-btn" id="maf-exit-game" aria-label="End Mafia game">${svg.close}</button>
        </div>

        <div class="screen-scroll with-sticky-footer">
          ${maf.moderatorRosterExpanded ? buildMasterRosterCard(maf.players) : ""}
          ${bodyHtml}
        </div>

        <div class="sticky-footer">${footerHtml}</div>
      </div>
    `;
  }

  // GAME_OVER
  const winner = maf.winnerState?.winner;
  const winClass =
    winner?.id === "MAFIA" ? "tertiary-tint" : winner?.id === "TOWN" ? "secondary-tint" : "primary-tint";
  const winPillClass =
    winner?.id === "MAFIA" ? "tertiary-solid" : winner?.id === "TOWN" ? "secondary" : "buttercream";

  return `
    <div class="screen-frame">
      <div class="top-header">
        <button type="button" class="icon-btn" id="maf-over-setup" aria-label="Back to setup">${svg.back}</button>
        ${badgeMafia(true)}
        <div class="top-header-text">
          <h1>Mafia Complete</h1>
          <div class="subtitle">All roles revealed</div>
        </div>
        <button type="button" class="icon-btn" data-open-guide="mafia" aria-label="How to play Mafia">${svg.help}</button>
      </div>
      <div class="screen-scroll with-sticky-footer">
        <div class="card ${winClass}" style="text-align:center; align-items:center; padding:24px;">
          <div style="color:var(--primary);">${svg.trophy}</div>
          <span class="pill ${winPillClass}">Winner</span>
          <div style="font-size:28px; font-weight:900;">${escapeHtml(winner?.title ?? "Game Over")}</div>
          <div class="muted-text" style="font-size:14px;">${escapeHtml(maf.winnerState?.reason ?? "")}</div>
        </div>

        <div style="font-weight:750; font-size:16px;">Full Role Reveal</div>
        <div style="display:flex; flex-direction:column; gap:8px;">
          ${maf.players
            .map((p) => {
              const statusText = p.isAlive
                ? "Survived"
                : p.eliminatedReason === "NIGHT_KILL"
                ? `Eliminated (Night ${p.eliminatedRound})`
                : `Eliminated (Day ${p.eliminatedRound} vote)`;
              return `
                <div class="list-row">
                  <div style="flex:1;">
                    <div style="font-weight:700;">${escapeHtml(p.name)}${p.isMayorRevealed ? " (Mayor 2×)" : ""}</div>
                    <div class="muted-text">${escapeHtml(statusText)}</div>
                  </div>
                  <span class="pill ${factionPillClass(p.role.faction)}">${escapeHtml(p.role.displayName)}</span>
                </div>
              `;
            })
            .join("")}
        </div>

        ${
          maf.roundLog.length
            ? `
          <div style="font-weight:750; font-size:16px; margin-top:4px;">Round Timeline</div>
          <div class="card low" style="gap:6px;">
            ${maf.roundLog
              .map((entry) => `<div class="muted-text" style="font-size:13px;">• ${escapeHtml(entry)}</div>`)
              .join("")}
          </div>
        `
            : ""
        }
      </div>

      <div class="sticky-footer">
        <div class="sticky-footer-row">
          <button type="button" class="btn btn-outline" id="maf-edit-setup">Edit Setup</button>
          <button type="button" class="btn btn-outline" id="maf-all-games">All Games</button>
          <button type="button" class="btn btn-primary flex-1" id="maf-play-again">${svg.play} <span>Play Again</span></button>
        </div>
      </div>
    </div>
  `;
}

export function bindMafiaEvents(container, state, actions) {
  const maf = state.mafia;

  document.getElementById("maf-back-hub")?.addEventListener("click", () => actions.navigate("home"));
  document.getElementById("maf-exit-game")?.addEventListener("click", () => {
    showConfirmModal({
      title: "Leave Current Mafia Game?",
      body: "Returning to Setup will end this round and clear hidden role assignments.",
      confirmLabel: "End Game",
      onConfirm: () => actions.mafiaResetToSetup()
    });
  });

  if (maf.phase === "SETUP") {
    const input = document.getElementById("maf-player-input");
    input?.addEventListener("input", (e) => actions.mafiaSetPlayerInput(e.target.value));
    input?.addEventListener("keydown", (e) => {
      if (e.key === "Enter") {
        e.preventDefault();
        actions.mafiaAddPlayerFromInput();
      }
    });
    document.getElementById("maf-add-player")?.addEventListener("click", () => actions.mafiaAddPlayerFromInput());
    document.getElementById("maf-load-all-recent")?.addEventListener("click", () => actions.mafiaLoadAllRecent());
    bindQuickAddRecentEvents(container, {
      gamePrefix: "maf",
      onAdd: (name) => actions.mafiaAddPlayer(name),
      actions
    });
    container.querySelectorAll("[data-maf-up]").forEach((btn) => {
      btn.addEventListener("click", () => actions.mafiaMovePlayer(Number(btn.getAttribute("data-maf-up")), -1));
    });
    container.querySelectorAll("[data-maf-down]").forEach((btn) => {
      btn.addEventListener("click", () => actions.mafiaMovePlayer(Number(btn.getAttribute("data-maf-down")), 1));
    });
    container.querySelectorAll("[data-maf-del]").forEach((btn) => {
      btn.addEventListener("click", () => actions.mafiaRemovePlayer(Number(btn.getAttribute("data-maf-del"))));
    });
    document.getElementById("maf-clear-players")?.addEventListener("click", () => actions.mafiaClearPlayers());
    document.getElementById("maf-mod-input")?.addEventListener("input", (e) => actions.mafiaSetModeratorName(e.target.value));
    document.getElementById("maf-dec-count")?.addEventListener("click", () => actions.mafiaAdjustCount(-1));
    document.getElementById("maf-inc-count")?.addEventListener("click", () => actions.mafiaAdjustCount(1));
    document.getElementById("maf-toggle-doctor")?.addEventListener("click", () => actions.mafiaToggleOption("includeDoctor"));
    document.getElementById("maf-toggle-detective")?.addEventListener("click", () => actions.mafiaToggleOption("includeDetective"));
    container.querySelectorAll("[data-maf-opt]").forEach((btn) => {
      btn.addEventListener("click", () => actions.mafiaToggleOption(btn.getAttribute("data-maf-opt")));
    });
    container.querySelectorAll("[data-maf-timer]").forEach((btn) => {
      btn.addEventListener("click", () => actions.mafiaSelectTimer(Number(btn.getAttribute("data-maf-timer"))));
    });
    document.getElementById("maf-start-game")?.addEventListener("click", () => actions.mafiaStartGame());
  }

  if (maf.phase === "PASS_AND_REVEAL") {
    container.querySelectorAll("[data-maf-reveal]").forEach((btn) => {
      btn.addEventListener("click", () => actions.mafiaOpenReveal(btn.getAttribute("data-maf-reveal")));
    });
    container.querySelectorAll("[data-maf-skip-reveal]").forEach((btn) => {
      btn.addEventListener("click", () => actions.mafiaSkipRevealPlayer(btn.getAttribute("data-maf-skip-reveal")));
    });
    document.getElementById("maf-to-handoff")?.addEventListener("click", () => actions.mafiaToModeratorHandoff());
  }

  if (maf.phase === "HOLD_REVEAL") {
    attachHoldToReveal(document.getElementById("maf-hold-card"), document.getElementById("maf-hold-bar"), () => actions.mafiaUnlockReveal());
    document.getElementById("maf-reveal-back")?.addEventListener("click", () => actions.mafiaCloseRevealWithoutSave());
    document.getElementById("maf-reveal-skip")?.addEventListener("click", () => {
      if (maf.activeRevealPlayerId) actions.mafiaSkipRevealPlayer(maf.activeRevealPlayerId);
    });
    document.getElementById("maf-reveal-done")?.addEventListener("click", () => actions.mafiaConfirmReveal());
  }

  if (maf.phase === "MODERATOR_HANDOFF") {
    document.getElementById("maf-start-night1")?.addEventListener("click", () => actions.mafiaStartNight1());
  }

  document.getElementById("maf-toggle-peek")?.addEventListener("click", () => actions.mafiaTogglePeekRoster());

  if (maf.phase === "NIGHT_MAFIA") {
    container.querySelectorAll("[data-maf-kill]").forEach((btn) => {
      btn.addEventListener("click", () => actions.mafiaSelectNightMafiaTarget(btn.getAttribute("data-maf-kill")));
    });
    document.getElementById("maf-skip-night-kill")?.addEventListener("click", () => actions.mafiaConfirmNightMafia(true));
    document.getElementById("maf-confirm-mafia")?.addEventListener("click", () => actions.mafiaConfirmNightMafia(false));
  }

  if (maf.phase === "NIGHT_DOCTOR") {
    container.querySelectorAll("[data-maf-save]").forEach((btn) => {
      btn.addEventListener("click", () => actions.mafiaSelectNightDoctorSave(btn.getAttribute("data-maf-save")));
    });
    document.getElementById("maf-skip-doctor")?.addEventListener("click", () => actions.mafiaConfirmNightDoctor(true));
    document.getElementById("maf-confirm-doctor")?.addEventListener("click", () => actions.mafiaConfirmNightDoctor(false));
  }

  if (maf.phase === "NIGHT_DETECTIVE") {
    container.querySelectorAll("[data-maf-inspect]").forEach((btn) => {
      btn.addEventListener("click", () => actions.mafiaInspectPlayer(btn.getAttribute("data-maf-inspect")));
    });
    document.getElementById("maf-skip-detective")?.addEventListener("click", () => actions.mafiaConfirmNightDetective(true));
    document.getElementById("maf-confirm-detective")?.addEventListener("click", () => actions.mafiaConfirmNightDetective(false));
  }

  if (maf.phase === "MORNING_NEWS") {
    document.getElementById("maf-to-day")?.addEventListener("click", () => actions.mafiaStartDayDiscussion());
    document.getElementById("maf-to-results")?.addEventListener("click", () => actions.mafiaGoToGameOver());
  }

  if (maf.phase === "DAY_DISCUSSION_VOTE") {
    document.getElementById("maf-timer-toggle")?.addEventListener("click", () => actions.mafiaToggleDayTimer());
    document.getElementById("maf-timer-reset")?.addEventListener("click", () => actions.mafiaResetDayTimer());
    document.getElementById("maf-reveal-mayor")?.addEventListener("click", () => actions.mafiaRevealMayor());
    container.querySelectorAll("[data-maf-vote]").forEach((btn) => {
      btn.addEventListener("click", () => actions.mafiaSelectDayVoteTarget(btn.getAttribute("data-maf-vote")));
    });
    document.getElementById("maf-skip-vote")?.addEventListener("click", () => actions.mafiaRecordDayVerdict(true));
    document.getElementById("maf-confirm-vote")?.addEventListener("click", () => actions.mafiaRecordDayVerdict(false));
    document.getElementById("maf-next-night")?.addEventListener("click", () => actions.mafiaAdvanceToNextNight());
    document.getElementById("maf-to-results")?.addEventListener("click", () => actions.mafiaGoToGameOver());
  }

  if (maf.phase === "GAME_OVER") {
    document.getElementById("maf-over-setup")?.addEventListener("click", () => actions.mafiaResetToSetup());
    document.getElementById("maf-edit-setup")?.addEventListener("click", () => actions.mafiaResetToSetup());
    document.getElementById("maf-all-games")?.addEventListener("click", () => {
      actions.mafiaResetToSetup();
      actions.navigate("home");
    });
    document.getElementById("maf-play-again")?.addEventListener("click", () => actions.mafiaStartGame());
  }
}
