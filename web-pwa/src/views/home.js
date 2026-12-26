import {
  badgeActYourAge,
  badgeBlankSlate,
  badgeEmpire,
  badgeGroupingTool,
  badgeHerdMentality,
  badgeImposter,
  badgeJustOne,
  badgeMafia,
  badgeScorecard,
  badgeWerewolf,
  svg
} from "../icons.js";
import {
  getPackItemCount,
  getPackUnplayedCount,
  isPackForActYourAge,
  isPackForBlankSlate,
  isPackForHerdMentality,
  isPackForImposter,
  isPackForJustOne
} from "../logic.js";
import { escapeHtml, renderBottomNav } from "./components.js";

export function isIosSafariNotStandalone() {
  if (typeof window === "undefined" || typeof navigator === "undefined") return false;
  const ua = navigator.userAgent || "";
  const isIos =
    /iPad|iPhone|iPod/.test(ua) ||
    (navigator.platform === "MacIntel" && navigator.maxTouchPoints > 1);
  const isStandalone =
    window.navigator.standalone === true ||
    window.matchMedia?.("(display-mode: standalone)")?.matches;
  return isIos && !isStandalone;
}

export function renderHomeScreen(state) {
  const playedSet = new Set(state.persisted.playedKeys);
  const freshImposter = state.allPacks
    .filter(isPackForImposter)
    .reduce((sum, p) => sum + getPackUnplayedCount(p, playedSet), 0);
  const freshJustOne = state.allPacks
    .filter(isPackForJustOne)
    .reduce((sum, p) => sum + getPackUnplayedCount(p, playedSet), 0);
  const totalActYourAgeCards = state.allPacks
    .filter(isPackForActYourAge)
    .reduce((sum, p) => sum + getPackItemCount(p), 0);
  const freshHerdMentality = state.allPacks
    .filter(isPackForHerdMentality)
    .reduce((sum, p) => sum + getPackUnplayedCount(p, playedSet), 0);
  const freshBlankSlate = state.allPacks
    .filter(isPackForBlankSlate)
    .reduce((sum, p) => sum + getPackUnplayedCount(p, playedSet), 0);

  const recent = state.persisted.recentPlayers ?? [];
  const showInstallBanner = isIosSafariNotStandalone() && !state.persisted.installDismissed;

  return `
    <div class="screen-frame">
      <div class="screen-scroll with-bottom-nav">
        <div>
          <span class="pill primary">Pass &amp; Play · All Ages</span>
          <h1 class="display-title" style="margin-top:8px;">Party Games</h1>
          <p class="subtitle">Pick a pass-and-play game for your circle</p>
          ${
            recent.length
              ? `<p class="muted-text" style="margin:6px 0 0;">Last circle saved: ${escapeHtml(recent.slice(0, 5).join(", "))}${recent.length > 5 ? ` +${recent.length - 5}` : ""}</p>`
              : ""
          }
        </div>

        ${
          showInstallBanner
            ? `
          <div class="card primary-tint" style="padding:14px 16px;">
            <div class="row-between">
              <div style="font-weight:700; font-size:14px;">Install on iPhone Home Screen</div>
              <button type="button" class="icon-btn" id="dismiss-ios-install" style="min-width:36px; min-height:36px;" aria-label="Dismiss">${svg.close}</button>
            </div>
            <div class="muted-text" style="font-size:13px;">
              In Safari, tap <span style="display:inline-flex; vertical-align:middle;">${svg.shareIos}</span> <strong>Share</strong>, then <strong>Add to Home Screen</strong> for full-screen offline play.
            </div>
          </div>
        `
            : ""
        }

        <div class="card primary-tint" style="padding:14px 16px;">
          <div class="row-gap">
            <div class="order-badge" style="width:42px; height:42px; border-radius:14px;">${svg.qrCode}</div>
            <div style="flex:1;">
              <div style="font-weight:800; font-size:16px;">Own-Device QR Room</div>
              <div class="muted-text" style="font-size:13px;">Join an Imposter, Just One, Act Your Age, Herd Mentality, or Blank Slate room hosted on another phone.</div>
            </div>
            <button type="button" class="btn btn-primary btn-sm" id="home-join-qr-room">Join</button>
          </div>
        </div>

        <div class="card clickable" data-open-game="imposter">
          <div class="row-gap">
            ${badgeImposter()}
            <div style="flex:1;">
              <div style="font-size:21px; font-weight:800;">Imposter</div>
              <div class="muted-text" style="font-weight:600;">Social Deduction · Words &amp; Questions</div>
            </div>
          </div>
          <div class="muted-text" style="font-size:14px;">
            Join a QR room on everyone's own phone (or pass 1 device), give subtle clues or private answers, and vote out the hidden imposter.
          </div>
          <div class="flow-row">
            <span class="pill">3+ Players</span>
            <span class="pill">QR Room + Pass</span>
            <span class="pill">Words &amp; Questions</span>
            <span class="pill">${freshImposter} fresh prompts</span>
          </div>
          <button type="button" class="btn btn-primary full" data-open-game="imposter">
            ${svg.play} <span>Play Imposter</span>
          </button>
        </div>

        <div class="card clickable" data-open-game="just-one">
          <div class="row-gap">
            ${badgeJustOne()}
            <div style="flex:1;">
              <div style="font-size:21px; font-weight:800;">Just One</div>
              <div class="muted-text" style="font-weight:600;">Cooperative Word Guessing · Separate Word Deck</div>
            </div>
          </div>
          <div class="muted-text" style="font-size:14px;">
            Pick 1 of 5 hidden words, secretly write a one-word clue, cancel matching clues together, and play a 13-card min deck (1 turn each at 14+ players)!
          </div>
          <div class="flow-row">
            <span class="pill">3+ Players</span>
            <span class="pill">13+ Card Deck</span>
            <span class="pill">Separate Word Set</span>
            <span class="pill">${freshJustOne} fresh words</span>
          </div>
          <button type="button" class="btn btn-secondary full" data-open-game="just-one">
            ${svg.play} <span>Play Just One</span>
          </button>
        </div>

        <div class="card clickable" data-open-game="act-your-age">
          <div class="row-gap">
            ${badgeActYourAge()}
            <div style="flex:1;">
              <div style="font-size:21px; font-weight:800;">Act Your Age</div>
              <div class="muted-text" style="font-weight:600;">Secret Age 1–100 · Character Improv</div>
            </div>
          </div>
          <div class="muted-text" style="font-size:14px;">
            Adopt a secret age from 1–100, everyone secretly picks a question from their 5-card hand, then read them aloud and guess the closest age!
          </div>
          <div class="flow-row">
            <span class="pill">3+ Players</span>
            <span class="pill">1–100 Age Deck</span>
            <span class="pill">5-Card Hands</span>
            <span class="pill">${totalActYourAgeCards} questions</span>
          </div>
          <button type="button" class="btn btn-tertiary full" data-open-game="act-your-age">
            ${svg.play} <span>Play Act Your Age</span>
          </button>
        </div>

        <div class="card clickable" data-open-game="herd-mentality">
          <div class="row-gap">
            ${badgeHerdMentality()}
            <div style="flex:1;">
              <div style="font-size:21px; font-weight:800;">Herd Mentality</div>
              <div class="muted-text" style="font-weight:600;">Think Like the Herd · Avoid the Pink Cow</div>
            </div>
          </div>
          <div class="muted-text" style="font-size:14px;">
            Write what everyone else is thinking to win Cow tokens—stand out alone and the loud Pink Cow lands on your screen! First to 8 wins.
          </div>
          <div class="flow-row">
            <span class="pill">3–20 Players</span>
            <span class="pill">QR Room + Pass</span>
            <span class="pill pink-cow">Pink Cow Audio</span>
            <span class="pill">${freshHerdMentality} fresh prompts</span>
          </div>
          <button type="button" class="btn btn-pink-cow full" data-open-game="herd-mentality">
            ${svg.play} <span>Play Herd Mentality</span>
          </button>
        </div>

        <div class="card clickable" data-open-game="blank-slate">
          <div class="row-gap">
            ${badgeBlankSlate()}
            <div style="flex:1;">
              <div style="font-size:21px; font-weight:800;">Blank Slate</div>
              <div class="muted-text" style="font-weight:600;">Predict the Match · Complete the Phrase</div>
            </div>
          </div>
          <div class="muted-text" style="font-size:14px;">
            Secretly write 1 word to fill in the blank—score +3 for matching just one player or +1 for matching the crowd! First to 25 wins.
          </div>
          <div class="flow-row">
            <span class="pill">3–20 Players</span>
            <span class="pill">QR Room + Pass</span>
            <span class="pill">+3 Pair / +1 Crowd</span>
            <span class="pill">${freshBlankSlate} fresh cues</span>
          </div>
          <button type="button" class="btn btn-secondary full" data-open-game="blank-slate">
            ${svg.play} <span>Play Blank Slate</span>
          </button>
        </div>

        <div class="card clickable" data-open-game="empire">
          <div class="row-gap">
            ${badgeEmpire()}
            <div style="flex:1;">
              <div style="font-size:21px; font-weight:800;">Empire</div>
              <div class="muted-text" style="font-weight:600;">Memory &amp; Bluffing · Real + 3 Fake Names</div>
            </div>
          </div>
          <div class="muted-text" style="font-size:14px;">
            Each player secretly gives a person name, the host mixes in 3 fake names, shuffles the list to read aloud, and marks names off as players guess.
          </div>
          <div class="flow-row">
            <span class="pill">3+ Players</span>
            <span class="pill">+3 Host Fakes</span>
            <span class="pill">Shuffled Read-Out</span>
            <span class="pill">Tap to Mark Off</span>
          </div>
          <button type="button" class="btn btn-primary full" data-open-game="empire">
            ${svg.play} <span>Play Empire</span>
          </button>
        </div>

        <div class="card clickable" data-open-game="mafia">
          <div class="row-gap">
            ${badgeMafia()}
            <div style="flex:1;">
              <div style="font-size:21px; font-weight:800;">Mafia</div>
              <div class="muted-text" style="font-weight:600;">Hidden Roles · Dedicated Moderator Console</div>
            </div>
          </div>
          <div class="muted-text" style="font-size:14px;">
            Night kills, Doctor saves, Detective checks, and Day votes guided cleanly by a neutral Moderator.
          </div>
          <div class="flow-row">
            <span class="pill">4+ Players</span>
            <span class="pill">Moderator Console</span>
            <span class="pill">Doctor &amp; Detective</span>
            <span class="pill">Optional Roles</span>
          </div>
          <button type="button" class="btn btn-secondary full" data-open-game="mafia">
            ${svg.play} <span>Play Mafia</span>
          </button>
        </div>

        <div class="card clickable" data-open-game="werewolf">
          <div class="row-gap">
            ${badgeWerewolf()}
            <div style="flex:1;">
              <div style="font-size:21px; font-weight:800;">One Night Werewolf</div>
              <div class="muted-text" style="font-weight:600;">Blind Night Swaps · Voice + Sound Cues</div>
            </div>
          </div>
          <div class="muted-text" style="font-size:14px;">
            Deal secret roles plus 3 Center cards, pass the phone for sneaky Night swaps with decoy taps for passive roles, debate, and vote once!
          </div>
          <div class="flow-row">
            <span class="pill">3–10 Players</span>
            <span class="pill">N+3 Deck</span>
            <span class="pill">Voice + Sound Cues</span>
            <span class="pill">No Eliminations</span>
          </div>
          <button type="button" class="btn btn-primary full" data-open-game="werewolf">
            ${svg.play} <span>Play One Night Werewolf</span>
          </button>
        </div>

        <div class="card clickable" data-open-game="scorecard">
          <div class="row-gap">
            ${badgeScorecard()}
            <div style="flex:1;">
              <div style="font-size:21px; font-weight:800;">Scorecard</div>
              <div class="muted-text" style="font-weight:600;">Round-by-Round · Negative Scores &amp; Target Win</div>
            </div>
          </div>
          <div class="muted-text" style="font-size:14px;">
            Track scores for any game round by round with automatic totals, negative number entry, optional target win score, and highest/lowest wins toggle.
          </div>
          <div class="flow-row">
            <span class="pill">Any Game</span>
            <span class="pill">Negative Scores</span>
            <span class="pill">Target to Win</span>
            <span class="pill">Auto-Saved</span>
          </div>
          <button type="button" class="btn btn-secondary full" data-open-game="scorecard">
            ${svg.play} <span>Open Scorecard</span>
          </button>
        </div>

        <div class="card clickable" data-open-game="grouping-tool">
          <div class="row-gap">
            ${badgeGroupingTool()}
            <div style="flex:1;">
              <div style="font-size:21px; font-weight:800;">Grouping Tool</div>
              <div class="muted-text" style="font-weight:600;">Random Team Splitter · Size or Group Count</div>
            </div>
          </div>
          <div class="muted-text" style="font-size:14px;">
            Paste or type a list of names, pick a group size or number of groups, choose balanced or remainder splits, and reshuffle or clear anytime.
          </div>
          <div class="flow-row">
            <span class="pill">Size or Count</span>
            <span class="pill">Balance / Remainder</span>
            <span class="pill">Reshuffle &amp; Clear</span>
            <span class="pill">Auto-Saved</span>
          </div>
          <button type="button" class="btn btn-primary full" data-open-game="grouping-tool">
            ${svg.play} <span>Open Grouping Tool</span>
          </button>
        </div>

        <button type="button" class="card low clickable" style="text-align:left;" data-nav="packs">
          <div class="row-gap" style="width:100%;">
            <div class="order-badge tertiary" style="width:44px; height:44px; border-radius:14px;">${svg.packs}</div>
            <div style="flex:1;">
              <div style="font-weight:750; font-size:15px;">Shared Word &amp; Question Packs</div>
              <div class="muted-text">Your ${state.allPacks.length} packs auto-sync from GitHub and stay no-repeat on this device.</div>
            </div>
            <span>${svg.forward}</span>
          </div>
        </button>
      </div>
      ${renderBottomNav("home")}
    </div>
  `;
}

export function bindHomeEvents(container, actions) {
  document.getElementById("home-join-qr-room")?.addEventListener("click", () => {
    actions.navigate("room");
  });
  container.querySelectorAll("[data-open-game]").forEach((el) => {
    el.addEventListener("click", (e) => {
      e.stopPropagation();
      const game = el.getAttribute("data-open-game");
      actions.openGame(game);
    });
  });
  document.getElementById("dismiss-ios-install")?.addEventListener("click", (e) => {
    e.stopPropagation();
    actions.dismissInstallBanner();
  });
}
