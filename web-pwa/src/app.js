import {
  GameMode,
  JustOneDeckLengthMode,
  JustOneInputMode,
  applyJustOneScoreStep,
  autoFlagDuplicateClues,
  buildShuffledEmpireList,
  getPackItemCount,
  isPackForImposter,
  isPackForJustOne,
  pickImposterPrompt,
  resolveJustOneDeckSize,
  shuffleArray,
  validateEmpireFakeNames
} from "./logic.js";
import { buildAllPacks, loadPersistedData, savePersistedData } from "./storage.js";
import { showToast } from "./views/components.js";
import { bindEmpireEvents, renderEmpireScreen } from "./views/empire.js";
import { bindHomeEvents, renderHomeScreen } from "./views/home.js";
import { bindImposterEvents, renderImposterScreen } from "./views/imposter.js";
import { bindJustOneEvents, renderJustOneScreen } from "./views/just-one.js";
import { bindPacksEvents, renderPacksScreen } from "./views/packs.js";

const appRoot = document.getElementById("app");
let timerIntervalId = null;

const state = {
  route: "home", // "home" | "packs" | "imposter" | "just-one" | "empire"
  packsFilter: "ALL",
  persisted: {
    packOverlays: {},
    customPacks: [],
    playedKeys: [],
    recentPlayers: [],
    aiConfig: { apiKey: "", proxyUrl: "/api/gemini", mode: "auto" },
    installDismissed: false
  },
  allPacks: [],
  recentlyUsedImposterKeys: [],
  imposter: {
    phase: "SETUP",
    circlePlayers: [],
    playerNameInput: "",
    imposterCount: 1,
    selectedMode: GameMode.WORDS,
    selectedWordPackIds: new Set(),
    selectedQuestionPackIds: new Set(),
    discussionSecondsOption: 90,
    inputError: null,
    mode: GameMode.WORDS,
    players: [],
    selectedPrompt: null,
    starterIndex: 0,
    activeRevealPlayerId: null,
    revealUnlocked: false,
    revealAnswerDraft: "",
    timerTotalSeconds: 90,
    timerRemainingSeconds: 90,
    isTimerRunning: false,
    isMainQuestionRevealedInDiscussion: false,
    selectedSuspectIds: new Set(),
    votedNoImposters: false
  },
  justOne: {
    phase: "SETUP",
    circlePlayers: [],
    playerNameInput: "",
    inputMode: JustOneInputMode.PASS_AND_PLAY,
    deckLengthMode: JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS,
    selectedWordPackIds: new Set(),
    inputError: null,
    players: [],
    guesserIndex: 0,
    deckTotalCards: 13,
    deckRemaining: 13,
    wonCount: 0,
    cardNumberInGame: 1,
    currentCard: null,
    writerStatuses: [],
    submittedClues: [],
    activeWriterSeat: null,
    clueUnlocked: false,
    clueDrafts: ["", ""],
    usedWordIds: new Set(),
    lastOutcome: null,
    history: []
  },
  empire: {
    phase: "ENTER_PLAYER_NAMES",
    realNames: [],
    playerNameInput: "",
    maskPlayerNames: false,
    fakeName1: "",
    fakeName2: "",
    fakeName3: "",
    inputError: null,
    shuffledEntries: [],
    boardFilter: "ALL",
    showFakeHighlight: true
  }
};

function syncPackSelections() {
  state.allPacks = buildAllPacks(state.persisted);
  const impWordIds = state.allPacks
    .filter((p) => isPackForImposter(p) && p.mode === GameMode.WORDS && getPackItemCount(p) > 0)
    .map((p) => p.id);
  const impQIds = state.allPacks
    .filter((p) => isPackForImposter(p) && p.mode === GameMode.QUESTIONS && getPackItemCount(p) > 0)
    .map((p) => p.id);
  const joIds = state.allPacks.filter((p) => isPackForJustOne(p) && getPackItemCount(p) > 0).map((p) => p.id);

  const keepValid = (current, validList) => {
    const validSet = new Set(validList);
    const kept = [...current].filter((id) => validSet.has(id));
    return new Set(kept.length ? kept : validList);
  };

  state.imposter.selectedWordPackIds = keepValid(state.imposter.selectedWordPackIds, impWordIds);
  state.imposter.selectedQuestionPackIds = keepValid(state.imposter.selectedQuestionPackIds, impQIds);
  state.justOne.selectedWordPackIds = keepValid(state.justOne.selectedWordPackIds, joIds);
}

function persist() {
  savePersistedData(state.persisted);
}

function recordPlayedKey(key) {
  if (!state.persisted.playedKeys.includes(key)) {
    state.persisted.playedKeys = [...state.persisted.playedKeys, key];
    persist();
  }
}

function recordRecentPlayers(players) {
  if (!players.length) return;
  state.persisted.recentPlayers = [...players];
  persist();
}

function stopImposterTimer() {
  if (timerIntervalId) {
    clearInterval(timerIntervalId);
    timerIntervalId = null;
  }
  state.imposter.isTimerRunning = false;
}

const actions = {
  navigate(route) {
    stopImposterTimer();
    state.route = route;
    render();
    window.scrollTo({ top: 0, behavior: "instant" });
  },
  openGame(game) {
    actions.navigate(game);
  },
  dismissInstallBanner() {
    state.persisted.installDismissed = true;
    persist();
    render();
  },

  // ==================== IMPOSTER ====================
  imposterSetPlayerInput(val, rerender = true) {
    state.imposter.playerNameInput = val;
    state.imposter.inputError = null;
    if (rerender) render();
  },
  imposterAddPlayerFromInput() {
    const raw = state.imposter.playerNameInput.trim();
    if (!raw) {
      state.imposter.inputError = "Enter a player name first.";
      render();
      return;
    }
    actions.imposterAddPlayer(raw, true);
  },
  imposterAddPlayer(name, clearInput = false) {
    const clean = (name ?? "").trim();
    if (!clean) return;
    if (state.imposter.circlePlayers.some((p) => p.toLowerCase() === clean.toLowerCase())) {
      state.imposter.inputError = `${clean} is already in the circle.`;
      render();
      return;
    }
    state.imposter.circlePlayers = [...state.imposter.circlePlayers, clean];
    if (clearInput) state.imposter.playerNameInput = "";
    state.imposter.imposterCount = Math.min(state.imposter.imposterCount, state.imposter.circlePlayers.length);
    state.imposter.inputError = null;
    render();
  },
  imposterLoadAllRecent() {
    state.imposter.circlePlayers = [...(state.persisted.recentPlayers ?? [])];
    state.imposter.inputError = null;
    render();
  },
  imposterMovePlayer(index, delta) {
    const next = index + delta;
    if (next < 0 || next >= state.imposter.circlePlayers.length) return;
    const copy = [...state.imposter.circlePlayers];
    const [item] = copy.splice(index, 1);
    copy.splice(next, 0, item);
    state.imposter.circlePlayers = copy;
    render();
  },
  imposterRemovePlayer(index) {
    const copy = [...state.imposter.circlePlayers];
    copy.splice(index, 1);
    state.imposter.circlePlayers = copy;
    state.imposter.imposterCount = Math.min(state.imposter.imposterCount, Math.max(0, copy.length));
    render();
  },
  imposterClearPlayers() {
    state.imposter.circlePlayers = [];
    state.imposter.imposterCount = 1;
    render();
  },
  imposterAdjustCount(delta) {
    const maxAllowed = Math.max(1, state.imposter.circlePlayers.length);
    state.imposter.imposterCount = Math.max(0, Math.min(maxAllowed, state.imposter.imposterCount + delta));
    render();
  },
  imposterSelectMode(mode) {
    state.imposter.selectedMode = mode;
    render();
  },
  imposterSelectTimer(seconds) {
    state.imposter.discussionSecondsOption = seconds;
    render();
  },
  imposterTogglePack(id) {
    const set =
      state.imposter.selectedMode === GameMode.WORDS
        ? state.imposter.selectedWordPackIds
        : state.imposter.selectedQuestionPackIds;
    if (set.has(id)) set.delete(id);
    else set.add(id);
    render();
  },
  imposterSelectAllPacks() {
    const ids = state.allPacks
      .filter((p) => isPackForImposter(p) && p.mode === state.imposter.selectedMode && getPackItemCount(p) > 0)
      .map((p) => p.id);
    if (state.imposter.selectedMode === GameMode.WORDS) state.imposter.selectedWordPackIds = new Set(ids);
    else state.imposter.selectedQuestionPackIds = new Set(ids);
    render();
  },
  imposterClearPacks() {
    if (state.imposter.selectedMode === GameMode.WORDS) state.imposter.selectedWordPackIds = new Set();
    else state.imposter.selectedQuestionPackIds = new Set();
    render();
  },
  imposterStartRound() {
    const imp = state.imposter;
    if (imp.circlePlayers.length < 3) return;
    const selectedIds = imp.selectedMode === GameMode.WORDS ? imp.selectedWordPackIds : imp.selectedQuestionPackIds;
    const picked = pickImposterPrompt(
      state.allPacks,
      selectedIds,
      imp.selectedMode,
      new Set(state.persisted.playedKeys),
      state.recentlyUsedImposterKeys
    );
    if (!picked) {
      showToast("Select at least one non-empty pack.");
      return;
    }
    recordRecentPlayers(imp.circlePlayers);
    recordPlayedKey(picked.promptKey);
    state.recentlyUsedImposterKeys = [...state.recentlyUsedImposterKeys, picked.promptKey].slice(-30);

    const clamped = Math.max(0, Math.min(imp.imposterCount, imp.circlePlayers.length));
    const impIndices = new Set(shuffleArray(imp.circlePlayers.map((_, i) => i)).slice(0, clamped));

    stopImposterTimer();
    imp.phase = "PASS_AND_REVEAL";
    imp.mode = imp.selectedMode;
    imp.selectedPrompt = picked.prompt;
    imp.players = imp.circlePlayers.map((name, idx) => ({
      id: `p_${idx}`,
      name,
      circleIndex: idx,
      isImposter: impIndices.has(idx),
      hasViewedRole: false,
      submittedAnswer: ""
    }));
    imp.starterIndex = Math.floor(Math.random() * imp.players.length);
    imp.timerTotalSeconds = imp.discussionSecondsOption;
    imp.timerRemainingSeconds = imp.discussionSecondsOption;
    imp.isMainQuestionRevealedInDiscussion = false;
    imp.selectedSuspectIds = new Set();
    imp.votedNoImposters = false;
    render();
  },
  imposterOpenReveal(playerId) {
    const p = state.imposter.players.find((x) => x.id === playerId);
    if (!p) return;
    state.imposter.phase = "HOLD_REVEAL";
    state.imposter.activeRevealPlayerId = playerId;
    state.imposter.revealUnlocked = false;
    state.imposter.revealAnswerDraft = p.submittedAnswer ?? "";
    render();
  },
  imposterUnlockReveal() {
    state.imposter.revealUnlocked = true;
    render();
  },
  imposterSetAnswerDraft(val) {
    state.imposter.revealAnswerDraft = val;
  },
  imposterCloseRevealWithoutSave() {
    state.imposter.phase = "PASS_AND_REVEAL";
    state.imposter.activeRevealPlayerId = null;
    state.imposter.revealUnlocked = false;
    render();
  },
  imposterConfirmReveal() {
    const id = state.imposter.activeRevealPlayerId;
    const ans = state.imposter.revealAnswerDraft.trim();
    state.imposter.players = state.imposter.players.map((p) =>
      p.id === id ? { ...p, hasViewedRole: true, submittedAnswer: ans || p.submittedAnswer } : p
    );
    state.imposter.phase = "PASS_AND_REVEAL";
    state.imposter.activeRevealPlayerId = null;
    state.imposter.revealUnlocked = false;
    render();
  },
  imposterToDiscussion() {
    state.imposter.phase = "DISCUSSION_ORDER";
    render();
  },
  imposterRerollStarter() {
    if (state.imposter.players.length <= 1) return;
    const choices = state.imposter.players.map((_, i) => i).filter((i) => i !== state.imposter.starterIndex);
    state.imposter.starterIndex = choices[Math.floor(Math.random() * choices.length)];
    render();
  },
  imposterToggleTimer() {
    const imp = state.imposter;
    if (imp.timerTotalSeconds <= 0) return;
    if (imp.isTimerRunning) {
      stopImposterTimer();
      render();
      return;
    }
    if (imp.timerRemainingSeconds <= 0) imp.timerRemainingSeconds = imp.timerTotalSeconds;
    imp.isTimerRunning = true;
    timerIntervalId = setInterval(() => {
      if (state.imposter.timerRemainingSeconds <= 1) {
        state.imposter.timerRemainingSeconds = 0;
        stopImposterTimer();
        render();
      } else {
        state.imposter.timerRemainingSeconds -= 1;
        const el = document.getElementById("imp-timer-display");
        if (el) {
          const m = Math.floor(state.imposter.timerRemainingSeconds / 60);
          const s = state.imposter.timerRemainingSeconds % 60;
          el.textContent = `${m}:${String(s).padStart(2, "0")}`;
        }
      }
    }, 1000);
    render();
  },
  imposterResetTimer() {
    stopImposterTimer();
    state.imposter.timerRemainingSeconds = state.imposter.timerTotalSeconds;
    render();
  },
  imposterToggleMainQuestion() {
    state.imposter.isMainQuestionRevealedInDiscussion = !state.imposter.isMainQuestionRevealedInDiscussion;
    render();
  },
  imposterToVoting() {
    stopImposterTimer();
    state.imposter.phase = "VOTING";
    state.imposter.selectedSuspectIds = new Set();
    state.imposter.votedNoImposters = false;
    render();
  },
  imposterBackToDiscussion() {
    state.imposter.phase = "DISCUSSION_ORDER";
    render();
  },
  imposterToggleSuspect(id) {
    const set = state.imposter.selectedSuspectIds;
    if (set.has(id)) set.delete(id);
    else set.add(id);
    state.imposter.votedNoImposters = false;
    render();
  },
  imposterToggleNoImposters() {
    state.imposter.votedNoImposters = !state.imposter.votedNoImposters;
    if (state.imposter.votedNoImposters) state.imposter.selectedSuspectIds = new Set();
    render();
  },
  imposterLockVote() {
    state.imposter.phase = "RESULTS";
    render();
  },
  imposterResetToSetup() {
    stopImposterTimer();
    state.imposter.phase = "SETUP";
    render();
  },

  // ==================== JUST ONE ====================
  joSetPlayerInput(val, rerender = true) {
    state.justOne.playerNameInput = val;
    state.justOne.inputError = null;
    if (rerender) render();
  },
  joAddPlayerFromInput() {
    const raw = state.justOne.playerNameInput.trim();
    if (!raw) {
      state.justOne.inputError = "Enter a player name first.";
      render();
      return;
    }
    actions.joAddPlayer(raw, true);
  },
  joAddPlayer(name, clearInput = false) {
    const clean = (name ?? "").trim();
    if (!clean) return;
    if (state.justOne.circlePlayers.some((p) => p.toLowerCase() === clean.toLowerCase())) {
      state.justOne.inputError = `${clean} is already in the circle.`;
      render();
      return;
    }
    state.justOne.circlePlayers = [...state.justOne.circlePlayers, clean];
    if (clearInput) state.justOne.playerNameInput = "";
    state.justOne.inputError = null;
    render();
  },
  joLoadAllRecent() {
    state.justOne.circlePlayers = [...(state.persisted.recentPlayers ?? [])];
    state.justOne.inputError = null;
    render();
  },
  joMovePlayer(index, delta) {
    const next = index + delta;
    if (next < 0 || next >= state.justOne.circlePlayers.length) return;
    const copy = [...state.justOne.circlePlayers];
    const [item] = copy.splice(index, 1);
    copy.splice(next, 0, item);
    state.justOne.circlePlayers = copy;
    render();
  },
  joRemovePlayer(index) {
    const copy = [...state.justOne.circlePlayers];
    copy.splice(index, 1);
    state.justOne.circlePlayers = copy;
    render();
  },
  joClearPlayers() {
    state.justOne.circlePlayers = [];
    render();
  },
  joSetInputMode(mode) {
    state.justOne.inputMode = mode;
    render();
  },
  joSetDeckLengthMode(mode) {
    state.justOne.deckLengthMode = mode;
    render();
  },
  joTogglePack(id) {
    if (state.justOne.selectedWordPackIds.has(id)) state.justOne.selectedWordPackIds.delete(id);
    else state.justOne.selectedWordPackIds.add(id);
    render();
  },
  joSelectAllPacks() {
    state.justOne.selectedWordPackIds = new Set(
      state.allPacks.filter((p) => isPackForJustOne(p) && getPackItemCount(p) > 0).map((p) => p.id)
    );
    render();
  },
  joClearPacks() {
    state.justOne.selectedWordPackIds = new Set();
    render();
  },
  joGetWordPool() {
    const seen = new Set();
    const pool = [];
    state.allPacks
      .filter((p) => isPackForJustOne(p) && state.justOne.selectedWordPackIds.has(p.id))
      .flatMap((p) => p.wordItems)
      .forEach((item) => {
        const key = item.word.trim().toLowerCase();
        if (seen.add(key)) pool.push(item);
      });
    return pool;
  },
  joDealCard(cardNumber, pool) {
    if (pool.length < 5) return null;
    const playedSet = new Set(state.persisted.playedKeys);
    const usedSet = state.justOne.usedWordIds;
    const freshUnused = shuffleArray(pool.filter((w) => !usedSet.has(w.id) && !playedSet.has(`W:${w.id}`)));
    const gameUnused = shuffleArray(pool.filter((w) => !usedSet.has(w.id) && playedSet.has(`W:${w.id}`)));
    let combined = [...freshUnused, ...gameUnused];
    let chosen;
    if (combined.length >= 5) {
      chosen = combined.slice(0, 5);
    } else {
      usedSet.clear();
      const chosenIds = new Set(combined.map((w) => w.id));
      const rest = shuffleArray(pool.filter((w) => !chosenIds.has(w.id)));
      chosen = [...combined, ...rest].slice(0, 5);
    }
    chosen.forEach((w) => usedSet.add(w.id));
    return { cardNumber, words: chosen, chosenIndex: null };
  },
  joStartGame() {
    const jo = state.justOne;
    if (jo.circlePlayers.length < 3) return;
    const pool = actions.joGetWordPool();
    if (pool.length < 5) return;

    jo.usedWordIds = new Set();
    recordRecentPlayers(jo.circlePlayers);
    const deckSize = resolveJustOneDeckSize(jo.circlePlayers.length, jo.deckLengthMode);
    const firstCard = actions.joDealCard(1, pool);
    if (!firstCard) return;

    jo.phase = "PICK_NUMBER";
    jo.players = [...jo.circlePlayers];
    jo.guesserIndex = 0;
    jo.deckTotalCards = deckSize;
    jo.deckRemaining = deckSize;
    jo.wonCount = 0;
    jo.cardNumberInGame = 1;
    jo.currentCard = firstCard;
    jo.writerStatuses = [];
    jo.submittedClues = [];
    jo.history = [];
    jo.lastOutcome = null;
    render();
  },
  joSelectSlot(slotIndex) {
    const jo = state.justOne;
    const word = jo.currentCard?.words?.[slotIndex];
    if (!word) return;
    recordPlayedKey(`W:${word.id}`);
    jo.currentCard = { ...jo.currentCard, chosenIndex: slotIndex };
    jo.writerStatuses = jo.players
      .map((name, idx) => ({ seatIndex: idx, name, cluesSubmitted: false }))
      .filter((w) => w.seatIndex !== jo.guesserIndex);
    jo.submittedClues = [];
    jo.phase = jo.inputMode === JustOneInputMode.PAPER ? "PAPER_REVEAL" : "WRITE_CLUES";
    render();
  },
  joOpenWriterClue(seatIndex) {
    const jo = state.justOne;
    const existing = jo.submittedClues
      .filter((c) => c.writerSeatIndex === seatIndex)
      .sort((a, b) => a.clueNumber - b.clueNumber)
      .map((c) => c.rawText);
    jo.activeWriterSeat = seatIndex;
    jo.clueUnlocked = false;
    jo.clueDrafts = [existing[0] ?? "", existing[1] ?? ""];
    jo.phase = "CLUE_ENTRY";
    render();
  },
  joUnlockClueView() {
    state.justOne.clueUnlocked = true;
    render();
  },
  joUpdateClueDraft(idx, val) {
    state.justOne.clueDrafts[idx] = val;
    const btn = document.getElementById("jo-submit-clue");
    const req = state.justOne.players.length === 3 ? 2 : 1;
    if (btn) {
      btn.disabled = !(
        state.justOne.clueUnlocked &&
        state.justOne.clueDrafts.slice(0, req).every((c) => c.trim() && !/\s+/.test(c.trim()))
      );
    }
  },
  joCloseWriterClue() {
    state.justOne.phase = "WRITE_CLUES";
    state.justOne.activeWriterSeat = null;
    render();
  },
  joSubmitWriterClue() {
    const jo = state.justOne;
    const seat = jo.activeWriterSeat;
    const writer = jo.writerStatuses.find((w) => w.seatIndex === seat);
    if (!writer) return;
    const req = jo.players.length === 3 ? 2 : 1;
    const cleaned = jo.clueDrafts.slice(0, req).map((c) => c.trim()).filter(Boolean);
    const others = jo.submittedClues.filter((c) => c.writerSeatIndex !== seat);
    const added = cleaned.map((text, idx) => ({
      id: `clue_${jo.cardNumberInGame}_${seat}_${idx + 1}`,
      writerSeatIndex: seat,
      writerName: writer.name,
      clueNumber: idx + 1,
      rawText: text,
      isAutoCanceled: false,
      isManuallyOverridden: false
    }));
    jo.submittedClues = [...others, ...added];
    jo.writerStatuses = jo.writerStatuses.map((w) =>
      w.seatIndex === seat ? { ...w, cluesSubmitted: true } : w
    );
    jo.phase = "WRITE_CLUES";
    jo.activeWriterSeat = null;
    render();
  },
  joProceedToReview() {
    const jo = state.justOne;
    const mystery = jo.currentCard?.words?.[jo.currentCard?.chosenIndex ?? -1]?.word ?? "";
    jo.submittedClues = autoFlagDuplicateClues(jo.submittedClues, mystery);
    jo.phase = "REVIEW_CLUES";
    render();
  },
  joToggleClueCanceled(clueId) {
    state.justOne.submittedClues = state.justOne.submittedClues.map((c) =>
      c.id === clueId ? { ...c, isManuallyOverridden: !c.isManuallyOverridden } : c
    );
    render();
  },
  joConfirmCluesForGuesser() {
    state.justOne.phase = "GUESS_WORD";
    render();
  },
  joPaperToGuess() {
    state.justOne.phase = "GUESS_WORD";
    render();
  },
  joRecordOutcome(outcome) {
    const jo = state.justOne;
    const step = applyJustOneScoreStep(jo.wonCount, jo.deckRemaining, outcome);
    const mystery = jo.currentCard?.words?.[jo.currentCard?.chosenIndex ?? -1]?.word ?? "";
    jo.wonCount = step.nextWonCount;
    jo.deckRemaining = step.nextDeckRemaining;
    jo.lastOutcome = outcome;
    jo.history = [
      ...jo.history,
      {
        cardNumber: jo.cardNumberInGame,
        guesserName: jo.players[jo.guesserIndex] ?? "",
        mysteryWord: mystery,
        outcome
      }
    ];
    jo.phase = "ROUND_OUTCOME";
    render();
  },
  joAdvanceAfterOutcome() {
    const jo = state.justOne;
    if (jo.deckRemaining <= 0) {
      jo.phase = "GAME_OVER";
      render();
      return;
    }
    const pool = actions.joGetWordPool();
    const nextNum = jo.cardNumberInGame + 1;
    const nextCard = actions.joDealCard(nextNum, pool);
    if (!nextCard) {
      jo.phase = "GAME_OVER";
      render();
      return;
    }
    jo.guesserIndex = (jo.guesserIndex + 1) % jo.players.length;
    jo.cardNumberInGame = nextNum;
    jo.currentCard = nextCard;
    jo.writerStatuses = [];
    jo.submittedClues = [];
    jo.lastOutcome = null;
    jo.phase = "PICK_NUMBER";
    render();
  },
  joResetToSetup() {
    state.justOne.phase = "SETUP";
    render();
  },

  // ==================== EMPIRE ====================
  empireSetPlayerInput(val, rerender = true) {
    state.empire.playerNameInput = val;
    state.empire.inputError = null;
    if (rerender) render();
  },
  empireAddPlayerName() {
    const trimmed = state.empire.playerNameInput.trim();
    if (!trimmed) {
      state.empire.inputError = "Enter a person's name first.";
      render();
      return;
    }
    if (state.empire.realNames.some((n) => n.toLowerCase() === trimmed.toLowerCase())) {
      state.empire.inputError = `"${trimmed}" is already on the list.`;
      render();
      return;
    }
    state.empire.realNames = [...state.empire.realNames, trimmed];
    state.empire.playerNameInput = "";
    state.empire.inputError = null;
    render();
  },
  empireRemoveName(idx) {
    const copy = [...state.empire.realNames];
    copy.splice(idx, 1);
    state.empire.realNames = copy;
    render();
  },
  empireClearNames() {
    state.empire.realNames = [];
    state.empire.playerNameInput = "";
    state.empire.inputError = null;
    render();
  },
  empireToggleMask() {
    state.empire.maskPlayerNames = !state.empire.maskPlayerNames;
    render();
  },
  empireProceedToFakes() {
    if (state.empire.realNames.length < 3) {
      state.empire.inputError = "Add at least 3 player-given names to continue.";
      render();
      return;
    }
    state.empire.phase = "ENTER_FAKE_NAMES";
    state.empire.inputError = null;
    render();
  },
  empireBackToRealNames() {
    state.empire.phase = "ENTER_PLAYER_NAMES";
    state.empire.inputError = null;
    render();
  },
  empireSetFakeName(slot, val, rerender = true) {
    if (slot === 0) state.empire.fakeName1 = val;
    else if (slot === 1) state.empire.fakeName2 = val;
    else if (slot === 2) state.empire.fakeName3 = val;
    state.empire.inputError = null;
    const btn = document.getElementById("emp-shuffle-start");
    if (btn) {
      const err = validateEmpireFakeNames(state.empire.realNames, [
        state.empire.fakeName1,
        state.empire.fakeName2,
        state.empire.fakeName3
      ]);
      btn.disabled = err !== null;
    }
    if (rerender) render();
  },
  empireSubmitFakesAndShuffle() {
    const fakes = [state.empire.fakeName1, state.empire.fakeName2, state.empire.fakeName3];
    const err = validateEmpireFakeNames(state.empire.realNames, fakes);
    if (err) {
      state.empire.inputError = err;
      render();
      return;
    }
    state.empire.shuffledEntries = buildShuffledEmpireList(state.empire.realNames, fakes);
    state.empire.boardFilter = "ALL";
    state.empire.showFakeHighlight = true;
    state.empire.phase = "PLAY_BOARD";
    state.empire.inputError = null;
    render();
  },
  empireSetFilter(filter) {
    state.empire.boardFilter = filter;
    render();
  },
  empireToggleFakeHighlight() {
    state.empire.showFakeHighlight = !state.empire.showFakeHighlight;
    render();
  },
  empireReshuffle() {
    state.empire.shuffledEntries = shuffleArray(state.empire.shuffledEntries);
    render();
  },
  empireToggleMarked(id) {
    state.empire.shuffledEntries = state.empire.shuffledEntries.map((entry) =>
      entry.id === id ? { ...entry, isMarkedOff: !entry.isMarkedOff } : entry
    );
    render();
  },
  empireReplaySame() {
    state.empire.shuffledEntries = shuffleArray(
      state.empire.shuffledEntries.map((entry) => ({ ...entry, isMarkedOff: false }))
    );
    state.empire.boardFilter = "ALL";
    render();
  },
  empireResetNewGame() {
    state.empire = {
      phase: "ENTER_PLAYER_NAMES",
      realNames: [],
      playerNameInput: "",
      maskPlayerNames: false,
      fakeName1: "",
      fakeName2: "",
      fakeName3: "",
      inputError: null,
      shuffledEntries: [],
      boardFilter: "ALL",
      showFakeHighlight: true
    };
    render();
  },

  // ==================== PACKS ====================
  packsSetFilter(filter) {
    state.packsFilter = filter;
    render();
  },
  packsResetPlayedHistory() {
    state.persisted.playedKeys = [];
    persist();
    render();
    showToast("Played word history cleared.");
  },
  packsSaveAiConfig(aiConfig) {
    state.persisted.aiConfig = aiConfig;
    persist();
    render();
  },
  packsCreateCustom(pack) {
    state.persisted.customPacks = [pack, ...(state.persisted.customPacks ?? [])];
    syncPackSelections();
    persist();
    render();
  },
  packsUpdateCustom(pack) {
    state.persisted.customPacks = (state.persisted.customPacks ?? []).map((p) =>
      p.id === pack.id ? pack : p
    );
    syncPackSelections();
    persist();
    render();
  },
  packsDeleteCustom(id) {
    state.persisted.customPacks = (state.persisted.customPacks ?? []).filter((p) => p.id !== id);
    syncPackSelections();
    persist();
    render();
    showToast("Custom pack deleted.");
  },
  packsAppendItems(packId, wordItems, questionItems) {
    const customIdx = (state.persisted.customPacks ?? []).findIndex((p) => p.id === packId);
    if (customIdx >= 0) {
      const target = state.persisted.customPacks[customIdx];
      state.persisted.customPacks[customIdx] = {
        ...target,
        wordItems: [...(target.wordItems ?? []), ...wordItems],
        questionItems: [...(target.questionItems ?? []), ...questionItems]
      };
    } else {
      const prev = state.persisted.packOverlays[packId] ?? { wordItems: [], questionItems: [] };
      state.persisted.packOverlays[packId] = {
        wordItems: [...(prev.wordItems ?? []), ...wordItems],
        questionItems: [...(prev.questionItems ?? []), ...questionItems]
      };
    }
    syncPackSelections();
    persist();
    render();
  }
};

function render() {
  if (!appRoot) return;
  let html = "";
  if (state.route === "home") html = renderHomeScreen(state);
  else if (state.route === "packs") html = renderPacksScreen(state);
  else if (state.route === "imposter") html = renderImposterScreen(state);
  else if (state.route === "just-one") html = renderJustOneScreen(state);
  else if (state.route === "empire") html = renderEmpireScreen(state);

  appRoot.innerHTML = html;

  appRoot.querySelectorAll("[data-nav]").forEach((btn) => {
    btn.addEventListener("click", () => actions.navigate(btn.getAttribute("data-nav")));
  });

  if (state.route === "home") bindHomeEvents(appRoot, actions);
  else if (state.route === "packs") bindPacksEvents(appRoot, state, actions);
  else if (state.route === "imposter") bindImposterEvents(appRoot, state, actions);
  else if (state.route === "just-one") bindJustOneEvents(appRoot, state, actions);
  else if (state.route === "empire") bindEmpireEvents(appRoot, state, actions);
}

async function init() {
  state.persisted = await loadPersistedData();
  syncPackSelections();
  render();

  window.addEventListener("online", () => {
    if (state.route === "packs") render();
  });
  window.addEventListener("offline", () => {
    if (state.route === "packs") render();
  });

  if ("serviceWorker" in navigator) {
    navigator.serviceWorker.register("./sw.js").catch(() => {
      // Service worker requires HTTPS or localhost
    });
  }
}

init();
