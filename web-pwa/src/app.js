import { BUILT_IN_PACKS } from "./catalog.js";
import {
  ACT_YOUR_AGE_HAND_SIZE,
  BLANK_SLATE_DEFAULT_WIN_TARGET,
  BLANK_SLATE_MIN_PLAYERS,
  GameMode,
  HERD_DEFAULT_WIN_TARGET,
  HERD_MIN_PLAYERS,
  JustOneDeckLengthMode,
  JustOneInputMode,
  MAX_ACT_YOUR_AGE,
  MAX_WEREWOLF_PLAYERS,
  MIN_ACT_YOUR_AGE,
  MIN_ACT_YOUR_AGE_PLAYERS,
  MIN_MAFIA_PLAYERS,
  MIN_WEREWOLF_PLAYERS,
  MafiaEliminationReason,
  MafiaFaction,
  MafiaRole,
  WEREWOLF_DEFAULT_CUE_PAUSE_SECONDS,
  WerewolfRole,
  applyJustOneScoreStep,
  areJustOneWordsSimilar,
  autoFlagDuplicateClues,
  buildInitialBlankSlateGroups,
  buildInitialHerdAnswerGroups,
  buildShuffledAgeDeck,
  buildShuffledEmpireList,
  dealMafiaPlayers,
  dealWerewolfGame,
  evaluateBlankSlateRound,
  evaluateHerdRound,
  evaluateMafiaWinner,
  evaluateWerewolfGameResult,
  getBlankSlateAnswerValidationError,
  getCanonicalWerewolfNightQueue,
  getPackItemCount,
  isPackForBlankSlate,
  isPackForHerdMentality,
  isPackForImposter,
  isPackForJustOne,
  isSingleWordClueValid,
  maxAllowedMafiaCount,
  mergeBlankSlateGroups,
  mergeHerdGroups,
  orderByOldestDateBlocksShuffled,
  pickImposterPrompt,
  playCardAndDrawReplacement,
  recommendedMafiaCount,
  recommendedWerewolfCounts,
  resolveCanonicalNightSwaps,
  resolveItemAddedAtMs,
  resolveJustOneDeckSize,
  resolveMafiaNight,
  getOrderedActYourAgeGuessers,
  scoreActYourAgeTurn,
  shuffleArray,
  splitBlankSlateMemberFromGroup,
  splitHerdMemberFromGroup,
  validateEmpireFakeNames,
  validateMafiaRoleConfig,
  validateWerewolfSetup,
  GROUPING_MODES,
  GROUPING_REMAINDER_MODES,
  SCORECARD_SORT_MODES,
  SCORECARD_WIN_MODES,
  generateShuffledGroups,
  normalizeGroupingMode,
  normalizeGroupingRemainderMode,
  normalizeScorecardSortMode,
  normalizeScorecardWinMode,
  parsePlayerNamesList,
  parsePositiveIntInput,
  advanceScorecardToNextRound,
  parseSignedScoreInput
} from "./logic.js";
import {
  DEFAULT_ROOM_RELAY_URL,
  PartyRoomSocketClient,
  clearRoomSession,
  createCloudflareRoom,
  loadRoomSession,
  lookupCloudflareRoom,
  normalizeRelayHttpUrl,
  saveRoomSession
} from "./room-client.js";
import {
  ageBracketStingKey,
  determineRoomChimeType,
  playGameSting,
  playRandomPinkCowMoo,
  playRoomChime,
  setRoomAudioStateListener,
  triggerRoomHaptic,
  unlockRoomAudio,
  unlockRoomAudioFromTap
} from "./room-chime.js";
import { buildAllPacks, loadPersistedData, savePersistedData } from "./storage.js";
import { fetchAndSyncGitHubCatalog, resolveGitHubCatalogUrl } from "./sync.js";
import {
  bindActYourAgeEvents,
  extractActYourAgeCards,
  renderActYourAgeScreen
} from "./views/act-your-age.js";
import {
  bindBlankSlateEvents,
  extractBlankSlateCues,
  renderBlankSlateScreen
} from "./views/blank-slate.js";
import {
  bindHerdMentalityEvents,
  extractHerdMentalityQuestions,
  renderHerdMentalityScreen
} from "./views/herd-mentality.js";
import { bindGuideButtons, showToast } from "./views/components.js";
import { bindEmpireEvents, renderEmpireScreen } from "./views/empire.js";
import { bindHomeEvents, renderHomeScreen } from "./views/home.js";
import { bindImposterEvents, renderImposterScreen } from "./views/imposter.js";
import { bindJustOneEvents, computeJustOneClueFeedbackHtml, renderJustOneScreen } from "./views/just-one.js";
import { bindMafiaEvents, renderMafiaScreen } from "./views/mafia.js";
import { bindPacksEvents, renderPacksScreen } from "./views/packs.js";
import { bindRoomEvents, renderRoomScreen, showRoomRelaySettingsModal } from "./views/room.js";
import { bindWerewolfEvents, renderWerewolfScreen } from "./views/werewolf.js";
import { bindScorecardEvents, renderScorecardScreen } from "./views/scorecard.js";
import { bindGroupingToolEvents, renderGroupingToolScreen } from "./views/grouping-tool.js";
import {
  ONUW_CUE_DAWN_WAKE,
  ONUW_CUE_MORNING_INTRO,
  ONUW_CUE_NIGHT_INTRO,
  ONUW_CUE_VOTE_START,
  buildWerewolfPrewarmPhrases,
  clearVoiceRuntimeState,
  prewarmWerewolfCharonPhrases,
  setWerewolfVoicesUpdatedListener,
  speakWerewolfText,
  stopWerewolfVoiceAudio,
  testWerewolfCharonVoice,
  testWerewolfSystemVoice,
  unlockWerewolfAudio
} from "./werewolf-voice.js";

const appRoot = document.getElementById("app");
let imposterTimerId = null;
let mafiaTimerId = null;
let werewolfDayTimerId = null;
let werewolfCueToken = 0;
let werewolfSpeechToken = 0;
let werewolfPendingCueContinuation = null;
let roomSocketClient = null;
let lastRoomTurnKey = "";
let pinkCowRandomMooTimerId = null;
let pinkCowAnimTimerId = null;
let roomImpTimerId = null;

const state = {
  route: "home", // "home" | "packs" | "imposter" | "just-one" | "act-your-age" | "herd-mentality" | "blank-slate" | "empire" | "mafia" | "room"
  packsFilterTarget: "ALL",
  packsFilterMode: "ALL",
  syncStatus: {
    type: "idle", // "idle" | "syncing" | "synced" | "uptodate" | "error"
    addedItems: 0,
    updatedPacks: 0,
    message: ""
  },
  persisted: {
    packOverlays: {},
    customPacks: [],
    playedKeys: [],
    recentPlayers: [],
    syncConfig: {
      customUrl: "",
      autoSync: true,
      lastSyncedAt: null,
      catalogVersion: null,
      lastAddedCount: 0,
      lastUpdatedPacksCount: 0,
      lastSourceUsed: null
    },
    roomConfig: {
      relayUrl: DEFAULT_ROOM_RELAY_URL,
      guestBaseUrl: "",
      soundEnabled: true,
      hapticsEnabled: true,
      mooEnabled: true
    },
    werewolfVoiceConfig: {
      preferredVoiceURI: "",
      geminiVoiceEnabled: false,
      geminiApiKey: ""
    },
    scorecardState: {
      players: [],
      roundCount: 1,
      scores: {},
      targetScore: null,
      targetRounds: null,
      winMode: SCORECARD_WIN_MODES.HIGHEST,
      sortMode: SCORECARD_SORT_MODES.MANUAL,
      fillZerosOnNextRound: false
    },
    groupingToolState: {
      rawNamesText: "",
      mode: GROUPING_MODES.SIZE,
      value: 2,
      remainderMode: GROUPING_REMAINDER_MODES.BALANCE,
      groups: []
    },
    installDismissed: false
  },
  scorecardUi: {
    playerInput: "",
    rulesExpanded: true
  },
  room: {
    overrideRelayUrl: "",
    joinCodeInput: "",
    joinNameInput: "",
    reclaimSeat: false,
    joinError: null,
    isConnecting: false,
    connectionStatus: "idle", // "idle" | "connecting" | "reconnecting" | "connected" | "error"
    connectionMessage: "",
    hostNameEdit: "",
    roomState: null,
    unlockedSecretKey: "",
    joClueDrafts: ["", ""],
    ayaSelectedCardId: null,
    ayaGuessDraft: "",
    ayaRecapExpanded: false,
    hmAnswerDraft: "",
    hmSelectedMergeGroupId: null,
    bsAnswerDraft: "",
    bsSelectedMergeGroupId: null,
    impAnswerDraft: "",
    impVoteSuspectIds: [],
    impVoteNoImposters: false,
    isMooing: false
  },
  allPacks: [],
  recentlyUsedImposterKeys: [],
  imposter: {
    phase: "SETUP",
    playStyle: "OWN_DEVICE",
    hostNameInput: "",
    circlePlayers: [],
    playerNameInput: "",
    imposterCount: 1,
    isRandomImposterCount: false,
    selectedMode: GameMode.WORDS,
    selectedWordPackIds: new Set(),
    selectedQuestionPackIds: new Set(),
    discussionSecondsOption: 0,
    inputError: null,
    mode: GameMode.WORDS,
    players: [],
    selectedPrompt: null,
    starterIndex: 0,
    activeRevealPlayerId: null,
    revealUnlocked: false,
    revealAnswerDraft: "",
    timerTotalSeconds: 0,
    timerRemainingSeconds: 0,
    isTimerRunning: false,
    isMainQuestionRevealedInDiscussion: false,
    selectedSuspectIds: new Set(),
    votedNoImposters: false
  },
  justOne: {
    phase: "SETUP",
    playStyle: "OWN_DEVICE",
    hostNameInput: "",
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
  },
  mafia: {
    phase: "SETUP",
    circlePlayers: [],
    playerNameInput: "",
    moderatorName: "",
    hasCustomMafiaCount: false,
    roleConfig: {
      mafiaCount: 1,
      includeDoctor: true,
      includeDetective: true,
      includeGodfather: false,
      includeJester: false,
      includeMayor: false
    },
    dayDiscussionSecondsOption: 180,
    inputError: null,
    players: [],
    activeRevealPlayerId: null,
    revealUnlocked: false,
    roundNumber: 1,
    nightMafiaTargetId: null,
    nightDoctorSaveId: null,
    lastDoctorSavedPlayerId: null,
    nightDetectiveTargetId: null,
    nightDetectiveResultIsMafia: null,
    lastMorningEliminatedPlayer: null,
    lastMorningSaved: false,
    dayVoteTargetId: null,
    dayVerdictRecorded: false,
    lastDayEliminatedPlayer: null,
    dayTimerTotalSeconds: 180,
    dayTimerRemainingSeconds: 180,
    isDayTimerRunning: false,
    moderatorRosterExpanded: false,
    winnerState: null,
    roundLog: []
  },
  actYourAge: {
    phase: "SETUP",
    playStyle: "OWN_DEVICE",
    hostNameInput: "",
    circlePlayers: [],
    playerNameInput: "",
    rotationsCount: 3,
    inputError: null,
    players: [],
    handsByPlayerId: {},
    lastDrawnCardIdByPlayer: {},
    drawPile: [],
    discardPile: [],
    ageDeck: [],
    totalTurnsInGame: 0,
    turnIndexInGame: 0,
    currentRotation: 1,
    actorIndex: 0,
    currentSecretAge: 30,
    actorAgeUnlocked: false,
    guesserProgressIndex: 0,
    selectedCardIdForTurn: null,
    askedQuestionsThisTurn: [],
    readCheckedIndices: new Set(),
    guessesThisTurn: {},
    guessDraft: "",
    recapExpanded: false,
    lastTurnResult: null
  },
  herdMentality: {
    phase: "SETUP",
    playStyle: "OWN_DEVICE",
    hostNameInput: "",
    circlePlayers: [],
    playerNameInput: "",
    selectedPackIds: new Set(),
    inputError: null,
    players: [],
    winTargetCows: HERD_DEFAULT_WIN_TARGET,
    pinkCowHolderId: null,
    deckQueue: [],
    roundNumber: 1,
    currentCard: null,
    handoffIndex: 0,
    submittedAnswersByPlayerId: {},
    answerDraft: "",
    answerGroups: [],
    selectedMergeGroupId: null,
    lastRoundResult: null,
    winnerPlayerId: null,
    history: [],
    isMooing: false
  },
  blankSlate: {
    phase: "SETUP",
    playStyle: "OWN_DEVICE",
    hostNameInput: "",
    circlePlayers: [],
    playerNameInput: "",
    selectedPackIds: new Set(),
    inputError: null,
    players: [],
    winTargetOption: BLANK_SLATE_DEFAULT_WIN_TARGET,
    winTargetPoints: BLANK_SLATE_DEFAULT_WIN_TARGET,
    deckQueue: [],
    roundNumber: 1,
    currentCard: null,
    handoffIndex: 0,
    submittedAnswersByPlayerId: {},
    answerDraft: "",
    answerGroups: [],
    selectedMergeGroupId: null,
    lastRoundResult: null,
    winnerPlayerId: null,
    history: []
  },
  werewolf: {
    phase: "SETUP",
    circlePlayers: [],
    playerNameInput: "",
    deckCounts: recommendedWerewolfCounts(MIN_WEREWOLF_PLAYERS),
    hasCustomDeck: false,
    cuePauseSeconds: WEREWOLF_DEFAULT_CUE_PAUSE_SECONDS,
    dayDiscussionSecondsOption: 300,
    isMuted: false,
    preferredVoiceURI: "",
    showAdvancedVoice: false,
    geminiVoiceEnabled: false,
    geminiApiKey: "",
    showGeminiKey: false,
    voiceEngineState: "NATURAL",
    voiceTestState: "idle", // "idle" | "testing" | "ok" | "error"
    voiceTestMessage: "",
    inputError: null,
    players: [],
    centerCards: [],
    startingDeckCounts: {},
    nightQueue: [],
    nightStage: "PASS_ONE_ACTIONS", // "PASS_ONE_ACTIONS" | "MORNING_CHECK"
    nightPassPlayerIndex: 0,
    isSpeakingCue: false,
    cuePauseRemainingSeconds: 0,
    activeCueCaption: "",
    revealPlayerIndex: 0,
    loneWolfCenterIndex: null,
    seerRevealedPlayerId: null,
    seerRevealedCenterIndices: [],
    robberTargetPlayerId: null,
    robberNewRole: null,
    robberSkippedSwap: false,
    troublemakerSelectedIds: [],
    troublemakerConfirmed: false,
    troublemakerSkippedSwap: false,
    drunkSwappedCenterIndex: null,
    decoyTappedIndices: [],
    dayTotalSeconds: 300,
    dayRemainingSeconds: 300,
    isDayTimerRunning: false,
    voterIndex: 0,
    selectedVoteTargetId: null,
    votesByVoterId: {},
    resultSummary: null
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
  const hmIds = state.allPacks.filter((p) => isPackForHerdMentality(p) && getPackItemCount(p) > 0).map((p) => p.id);
  const bsIds = state.allPacks.filter((p) => isPackForBlankSlate(p) && getPackItemCount(p) > 0).map((p) => p.id);

  const keepValid = (current, validList) => {
    const validSet = new Set(validList);
    const kept = [...current].filter((id) => validSet.has(id));
    return new Set(kept.length ? kept : validList);
  };

  state.imposter.selectedWordPackIds = keepValid(state.imposter.selectedWordPackIds, impWordIds);
  state.imposter.selectedQuestionPackIds = keepValid(state.imposter.selectedQuestionPackIds, impQIds);
  state.justOne.selectedWordPackIds = keepValid(state.justOne.selectedWordPackIds, joIds);
  state.herdMentality.selectedPackIds = keepValid(state.herdMentality.selectedPackIds, hmIds);
  state.blankSlate.selectedPackIds = keepValid(state.blankSlate.selectedPackIds, bsIds);
}

function persist() {
  savePersistedData(state.persisted);
}

function recordPlayedKey(key) {
  if (!key) return;
  const filtered = (state.persisted.playedKeys ?? []).filter((k) => k !== key);
  state.persisted.playedKeys = [...filtered, key];
  persist();
}

function recordRecentPlayers(players) {
  if (!players.length) return;
  state.persisted.recentPlayers = [...players];
  persist();
}

function stopImposterTimer() {
  if (imposterTimerId) {
    clearInterval(imposterTimerId);
    imposterTimerId = null;
  }
  state.imposter.isTimerRunning = false;
}

function stopMafiaTimer() {
  if (mafiaTimerId) {
    clearInterval(mafiaTimerId);
    mafiaTimerId = null;
  }
  state.mafia.isDayTimerRunning = false;
}

function stopWerewolfNightTimer() {
  werewolfCueToken += 1;
  werewolfPendingCueContinuation = null;
}

function stopWerewolfDayTimer() {
  if (werewolfDayTimerId) {
    clearInterval(werewolfDayTimerId);
    werewolfDayTimerId = null;
  }
  state.werewolf.isDayTimerRunning = false;
}

function stopWerewolfSpeech() {
  werewolfSpeechToken += 1;
  stopWerewolfVoiceAudio();
}

function handleWerewolfVoiceEngineChange(engineState) {
  if (state.werewolf.voiceEngineState !== engineState) {
    state.werewolf.voiceEngineState = engineState;
    if (state.route === "werewolf" && state.werewolf.phase !== "SETUP") {
      render();
    }
  }
}

function speakWerewolf(text, cueTone = null) {
  const onuw = state.werewolf;
  if (!text || onuw.isMuted) return;
  speakWerewolfText(text, {
    apiKey: onuw.geminiApiKey,
    enabled: onuw.geminiVoiceEnabled,
    isMuted: onuw.isMuted,
    wait: false,
    preferredVoiceURI: onuw.preferredVoiceURI,
    cueTone,
    onStateChange: handleWerewolfVoiceEngineChange
  });
}

function speakWerewolfAndWait(text, cueTone = null) {
  const onuw = state.werewolf;
  if (!text || onuw.isMuted) return Promise.resolve();
  return speakWerewolfText(text, {
    apiKey: onuw.geminiApiKey,
    enabled: onuw.geminiVoiceEnabled,
    isMuted: onuw.isMuted,
    wait: true,
    preferredVoiceURI: onuw.preferredVoiceURI,
    cueTone,
    onStateChange: handleWerewolfVoiceEngineChange
  });
}

function prewarmWerewolfVoiceForRound(players) {
  const onuw = state.werewolf;
  if (onuw.isMuted || !onuw.geminiVoiceEnabled || !String(onuw.geminiApiKey || "").trim()) {
    return;
  }
  const phrases = buildWerewolfPrewarmPhrases(players);
  prewarmWerewolfCharonPhrases(phrases, {
    apiKey: onuw.geminiApiKey,
    enabled: onuw.geminiVoiceEnabled,
    isMuted: onuw.isMuted,
    onStateChange: handleWerewolfVoiceEngineChange
  });
}

function sleepMs(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

async function runWerewolfCueAndPause(
  phaseDuringCue,
  caption,
  spokenText,
  pauseSeconds,
  onComplete,
  cueTone = null
) {
  stopWerewolfNightTimer();
  stopWerewolfSpeech();
  const token = ++werewolfCueToken;
  werewolfPendingCueContinuation = onComplete;

  const onuw = state.werewolf;
  onuw.phase = phaseDuringCue;
  onuw.activeCueCaption = caption;
  onuw.isSpeakingCue = !onuw.isMuted;
  onuw.cuePauseRemainingSeconds = pauseSeconds;
  render();

  if (!onuw.isMuted) {
    await speakWerewolfAndWait(spokenText, cueTone);
    if (token !== werewolfCueToken) return;
  }

  onuw.isSpeakingCue = false;
  if (state.werewolf.phase === phaseDuringCue) {
    render();
  }

  for (let sec = pauseSeconds; sec >= 1; sec--) {
    if (token !== werewolfCueToken) return;
    onuw.cuePauseRemainingSeconds = sec;
    const ringEl = document.getElementById("onuw-cue-countdown");
    if (ringEl) {
      ringEl.textContent = String(sec);
      ringEl.style.fontSize = "42px";
    }
    await sleepMs(1000);
  }

  if (token !== werewolfCueToken) return;
  const done = werewolfPendingCueContinuation;
  werewolfPendingCueContinuation = null;
  done?.();
}

function startWerewolfNightPass(stage, playerIndex) {
  const onuw = state.werewolf;
  const player = onuw.players[playerIndex];
  if (!player) return;
  onuw.phase = "NIGHT_PASS_HANDOFF";
  onuw.nightStage = stage;
  onuw.nightPassPlayerIndex = playerIndex;
  onuw.decoyTappedIndices = [];
  onuw.isSpeakingCue = false;
  onuw.cuePauseRemainingSeconds = 0;
  render();
  speakWerewolf(`Pass the device to ${player.name}.`);
}

function stopPinkCowMooTimer() {
  if (pinkCowRandomMooTimerId) {
    clearTimeout(pinkCowRandomMooTimerId);
    pinkCowRandomMooTimerId = null;
  }
  if (pinkCowAnimTimerId) {
    clearTimeout(pinkCowAnimTimerId);
    pinkCowAnimTimerId = null;
  }
  state.room.isMooing = false;
  state.herdMentality.isMooing = false;
}

function triggerPinkCowMooUi(target = "room") {
  const mooAllowed = state.persisted.roomConfig?.mooEnabled !== false;
  const haptics = state.persisted.roomConfig?.hapticsEnabled !== false;
  const res = mooAllowed
    ? playRandomPinkCowMoo({ haptics })
    : { played: false, durationMs: 900 };

  if (target === "room") state.room.isMooing = true;
  else state.herdMentality.isMooing = true;
  render();

  if (pinkCowAnimTimerId) clearTimeout(pinkCowAnimTimerId);
  pinkCowAnimTimerId = setTimeout(() => {
    state.room.isMooing = false;
    state.herdMentality.isMooing = false;
    if (state.route === "room" || state.route === "herd-mentality") render();
  }, Math.max(900, Math.min(2000, (res.durationMs ?? 1100) + 150)));
}

function scheduleRandomRoomMooLoop() {
  if (pinkCowRandomMooTimerId) clearTimeout(pinkCowRandomMooTimerId);
  const rs = state.room.roomState;
  const hm = rs?.herdMentality;
  const mooEnabled = state.persisted.roomConfig?.mooEnabled !== false;
  if (
    !hm ||
    !hm.isMePinkCowHolder ||
    hm.phase === "GAME_OVER" ||
    rs.status !== "PLAYING" ||
    !mooEnabled
  ) {
    return;
  }
  const delayMs = 12000 + Math.floor(Math.random() * 14000);
  pinkCowRandomMooTimerId = setTimeout(() => {
    const curHm = state.room.roomState?.herdMentality;
    if (
      curHm &&
      curHm.isMePinkCowHolder &&
      curHm.phase !== "GAME_OVER" &&
      state.persisted.roomConfig?.mooEnabled !== false
    ) {
      triggerPinkCowMooUi("room");
      scheduleRandomRoomMooLoop();
    }
  }, delayMs);
}

function stopRoomImpTimer() {
  if (roomImpTimerId) {
    clearInterval(roomImpTimerId);
    roomImpTimerId = null;
  }
}

function startRoomImpTimerIfNeeded(rs) {
  stopRoomImpTimer();
  const endsAtMs = rs?.status === "PLAYING" && rs?.gameType === "imposter" && rs?.imposter?.phase === "DISCUSSION"
    ? rs.imposter.discussionEndsAtMs
    : null;
  if (!endsAtMs) return;
  const tick = () => {
    const el = document.getElementById("room-imp-timer-display");
    if (!el) return;
    const rem = Math.max(0, Math.ceil((endsAtMs - Date.now()) / 1000));
    const m = Math.floor(rem / 60);
    const s = rem % 60;
    el.textContent = `${m}:${String(s).padStart(2, "0")}`;
    if (rem <= 0) {
      stopRoomImpTimer();
    }
  };
  tick();
  roomImpTimerId = setInterval(tick, 500);
}

function stopAllTimers() {
  stopImposterTimer();
  stopMafiaTimer();
  stopWerewolfNightTimer();
  stopWerewolfDayTimer();
  stopWerewolfSpeech();
  stopPinkCowMooTimer();
  stopRoomImpTimer();
}

function startWerewolfDayTimerInterval() {
  stopWerewolfDayTimer();
  const onuw = state.werewolf;
  if (onuw.dayTotalSeconds <= 0) return;
  onuw.isDayTimerRunning = true;
  werewolfDayTimerId = setInterval(() => {
    if (state.werewolf.dayRemainingSeconds <= 1) {
      state.werewolf.dayRemainingSeconds = 0;
      stopWerewolfDayTimer();
      render();
    } else {
      state.werewolf.dayRemainingSeconds -= 1;
      const el = document.getElementById("onuw-day-timer-display");
      if (el) {
        const m = Math.floor(state.werewolf.dayRemainingSeconds / 60);
        const s = state.werewolf.dayRemainingSeconds % 60;
        el.textContent = `${m}:${String(s).padStart(2, "0")}`;
      }
    }
  }, 1000);
}

function enterWerewolfDayFromNight() {
  stopWerewolfNightTimer();
  const onuw = state.werewolf;
  onuw.phase = "DAY_DISCUSSION";
  onuw.isSpeakingCue = false;
  onuw.cuePauseRemainingSeconds = 0;
  onuw.dayRemainingSeconds = onuw.dayTotalSeconds;
  onuw.isDayTimerRunning = onuw.dayTotalSeconds > 0;
  if (onuw.dayTotalSeconds > 0) {
    startWerewolfDayTimerInterval();
  }
  render();
}

function resolveMafiaNightAndShowMorning() {
  const maf = state.mafia;
  const res = resolveMafiaNight(
    maf.players,
    maf.nightMafiaTargetId,
    maf.nightDoctorSaveId,
    maf.roundNumber
  );
  maf.players = res.updatedPlayers;
  maf.lastMorningEliminatedPlayer = res.eliminatedPlayer;
  maf.lastMorningSaved = res.wasSaved;
  maf.lastDoctorSavedPlayerId = maf.nightDoctorSaveId;
  maf.roundLog = [...maf.roundLog, res.logEntry];
  maf.winnerState = evaluateMafiaWinner(maf.players, null);
  maf.phase = "MORNING_NEWS";
  render();
}

function proceedAfterMafiaTarget() {
  const maf = state.mafia;
  const living = maf.players.filter((p) => p.isAlive);
  if (living.some((p) => p.role.id === MafiaRole.DOCTOR.id)) {
    maf.nightDoctorSaveId = null;
    maf.phase = "NIGHT_DOCTOR";
    render();
    return;
  }
  if (living.some((p) => p.role.id === MafiaRole.DETECTIVE.id)) {
    maf.nightDetectiveTargetId = null;
    maf.nightDetectiveResultIsMafia = null;
    maf.phase = "NIGHT_DETECTIVE";
    render();
    return;
  }
  resolveMafiaNightAndShowMorning();
}

function proceedAfterMafiaDoctor() {
  const maf = state.mafia;
  const living = maf.players.filter((p) => p.isAlive);
  if (living.some((p) => p.role.id === MafiaRole.DETECTIVE.id)) {
    maf.nightDetectiveTargetId = null;
    maf.nightDetectiveResultIsMafia = null;
    maf.phase = "NIGHT_DETECTIVE";
    render();
    return;
  }
  resolveMafiaNightAndShowMorning();
}

function dealNextActYourAgeSecretAge() {
  const aya = state.actYourAge;
  if (!aya.ageDeck.length) {
    aya.ageDeck = buildShuffledAgeDeck();
  }
  aya.currentSecretAge = aya.ageDeck[0];
  aya.ageDeck = aya.ageDeck.slice(1);
}

const actions = {
  navigate(route) {
    stopAllTimers();
    state.route = route;
    render();
    window.scrollTo({ top: 0, behavior: "instant" });
  },
  openGame(game) {
    if (game === "scorecard") {
      const sc = state.persisted.scorecardState;
      state.scorecardUi.rulesExpanded =
        (sc?.players?.length ?? 0) === 0 || sc?.targetScore !== null || sc?.targetRounds !== null;
    }
    actions.navigate(game);
  },
  dismissInstallBanner() {
    state.persisted.installDismissed = true;
    persist();
    render();
  },
  removeRecentPlayer(name) {
    const target = (name ?? "").trim().toLowerCase();
    if (!target) return;
    state.persisted.recentPlayers = (state.persisted.recentPlayers ?? []).filter(
      (n) => n.trim().toLowerCase() !== target
    );
    persist();
    render();
  },
  clearRecentPlayers() {
    state.persisted.recentPlayers = [];
    persist();
    render();
  },

  // ==================== SCORECARD ====================
  scorecardAddPlayers(raw) {
    const names = parsePlayerNamesList(raw);
    if (names.length === 0) return;
    const sc = state.persisted.scorecardState;
    const added = names.map((name, idx) => ({
      id: `sc_${Date.now()}_${idx}_${Math.random().toString(36).slice(2, 7)}`,
      name
    }));
    state.persisted.scorecardState = {
      ...sc,
      players: [...(sc.players || []), ...added],
      roundCount: Math.max(1, sc.roundCount || 1)
    };
    state.scorecardUi.playerInput = "";
    const allNames = state.persisted.scorecardState.players.map((p) => p.name.trim()).filter(Boolean);
    if (allNames.length > 0) recordRecentPlayers(allNames);
    else persist();
    render();
  },
  scorecardLoadRecent() {
    const recent = state.persisted.recentPlayers || [];
    if (recent.length === 0) return;
    const sc = state.persisted.scorecardState;
    const existingLower = new Set((sc.players || []).map((p) => p.name.trim().toLowerCase()));
    const toAdd = recent
      .map((n) => String(n ?? "").trim())
      .filter((n) => n && !existingLower.has(n.toLowerCase()))
      .map((name, idx) => ({
        id: `sc_${Date.now()}_${idx}_${Math.random().toString(36).slice(2, 7)}`,
        name
      }));
    if (toAdd.length === 0) return;
    state.persisted.scorecardState = {
      ...sc,
      players: [...(sc.players || []), ...toAdd]
    };
    persist();
    render();
  },
  scorecardRenamePlayer(playerId, newName) {
    const clean = String(newName ?? "").trim();
    if (!clean) return;
    const sc = state.persisted.scorecardState;
    state.persisted.scorecardState = {
      ...sc,
      players: (sc.players || []).map((p) => (p.id === playerId ? { ...p, name: clean } : p))
    };
    const allNames = state.persisted.scorecardState.players.map((p) => p.name.trim()).filter(Boolean);
    if (allNames.length > 0) recordRecentPlayers(allNames);
    else persist();
    render();
  },
  scorecardRemovePlayer(playerId) {
    const sc = state.persisted.scorecardState;
    const nextScores = { ...(sc.scores || {}) };
    delete nextScores[playerId];
    state.persisted.scorecardState = {
      ...sc,
      players: (sc.players || []).filter((p) => p.id !== playerId),
      scores: nextScores
    };
    persist();
    render();
  },
  scorecardReorderPlayers(fromIndex, toIndex) {
    const sc = state.persisted.scorecardState;
    const players = [...(sc.players || [])];
    if (
      fromIndex === toIndex ||
      fromIndex < 0 ||
      toIndex < 0 ||
      fromIndex >= players.length ||
      toIndex >= players.length
    ) {
      return;
    }
    const [moved] = players.splice(fromIndex, 1);
    players.splice(toIndex, 0, moved);
    state.persisted.scorecardState = { ...sc, players };
    const allNames = players.map((p) => p.name.trim()).filter(Boolean);
    if (allNames.length > 0) recordRecentPlayers(allNames);
    else persist();
    render();
  },
  scorecardToggleRules() {
    state.scorecardUi.rulesExpanded = !state.scorecardUi.rulesExpanded;
    render();
  },
  scorecardSetWinMode(mode) {
    state.persisted.scorecardState = {
      ...state.persisted.scorecardState,
      winMode: normalizeScorecardWinMode(mode)
    };
    persist();
    render();
  },
  scorecardSetSortMode(mode) {
    state.persisted.scorecardState = {
      ...state.persisted.scorecardState,
      sortMode: normalizeScorecardSortMode(mode)
    };
    persist();
    render();
  },
  scorecardSetTargetFromText(raw, shouldRender = true) {
    const trimmed = String(raw ?? "").trim();
    const sc = state.persisted.scorecardState;
    if (!trimmed) {
      state.persisted.scorecardState = { ...sc, targetScore: null };
      persist();
      if (shouldRender) render();
      return;
    }
    const parsed = parseSignedScoreInput(trimmed);
    if (parsed === null) return;
    state.persisted.scorecardState = { ...sc, targetScore: parsed };
    persist();
    if (shouldRender) render();
  },
  scorecardSetTargetRoundsFromText(raw, shouldRender = true) {
    const trimmed = String(raw ?? "").trim();
    const sc = state.persisted.scorecardState;
    if (!trimmed) {
      state.persisted.scorecardState = { ...sc, targetRounds: null };
      persist();
      if (shouldRender) render();
      return;
    }
    const parsed = parsePositiveIntInput(trimmed);
    if (parsed === null) return;
    state.persisted.scorecardState = { ...sc, targetRounds: parsed };
    persist();
    if (shouldRender) render();
  },
  scorecardSetFillZerosOnNextRound(enabled) {
    state.persisted.scorecardState = {
      ...state.persisted.scorecardState,
      fillZerosOnNextRound: Boolean(enabled)
    };
    persist();
    render();
  },
  scorecardAddRound() {
    const sc = state.persisted.scorecardState;
    const { state: next, filledCount } = advanceScorecardToNextRound(sc, Boolean(sc.fillZerosOnNextRound));
    state.persisted.scorecardState = next;
    const allNames = (next.players || []).map((p) => p.name.trim()).filter(Boolean);
    if (filledCount > 0 && allNames.length > 0) recordRecentPlayers(allNames);
    else persist();
    render();
    return { roundCount: next.roundCount, filledCount };
  },
  scorecardRemoveLastRound() {
    const sc = state.persisted.scorecardState;
    if ((sc.roundCount || 1) <= 1) return;
    const lastIdx = sc.roundCount - 1;
    const nextScores = {};
    for (const [pId, rm] of Object.entries(sc.scores || {})) {
      const copy = { ...rm };
      delete copy[lastIdx];
      if (Object.keys(copy).length > 0) nextScores[pId] = copy;
    }
    state.persisted.scorecardState = { ...sc, roundCount: lastIdx, scores: nextScores };
    persist();
    render();
  },
  scorecardSetScore(playerId, roundIndex, score) {
    const sc = state.persisted.scorecardState;
    if (!playerId || roundIndex < 0) return;
    const nextScores = { ...(sc.scores || {}) };
    const pMap = { ...(nextScores[playerId] || {}) };
    if (score === null || score === undefined) {
      delete pMap[roundIndex];
    } else {
      pMap[roundIndex] = Math.trunc(score);
    }
    if (Object.keys(pMap).length > 0) nextScores[playerId] = pMap;
    else delete nextScores[playerId];
    state.persisted.scorecardState = {
      ...sc,
      roundCount: Math.max(sc.roundCount || 1, roundIndex + 1),
      scores: nextScores
    };
    const allNames = (state.persisted.scorecardState.players || []).map((p) => p.name.trim()).filter(Boolean);
    if (score !== null && score !== undefined && allNames.length > 0) recordRecentPlayers(allNames);
    else persist();
    render();
  },
  scorecardResetScores(updatedPlayers = null) {
    const sc = state.persisted.scorecardState;
    const nextPlayers = Array.isArray(updatedPlayers)
      ? updatedPlayers
          .map((p, idx) => ({
            id: p?.id || `sc_${Date.now()}_${idx}_${Math.random().toString(36).slice(2, 7)}`,
            name: String(p?.name ?? "").trim()
          }))
          .filter((p) => p.name.length > 0)
      : sc.players || [];
    state.persisted.scorecardState = { ...sc, players: nextPlayers, roundCount: 1, scores: {} };
    const allNames = nextPlayers.map((p) => p.name);
    if (allNames.length > 0) recordRecentPlayers(allNames);
    else persist();
    render();
  },
  scorecardClearAll() {
    state.persisted.scorecardState = {
      players: [],
      roundCount: 1,
      scores: {},
      targetScore: null,
      targetRounds: null,
      winMode: SCORECARD_WIN_MODES.HIGHEST,
      sortMode: SCORECARD_SORT_MODES.MANUAL,
      fillZerosOnNextRound: false
    };
    state.scorecardUi = { playerInput: "", rulesExpanded: true };
    persist();
    render();
  },

  // ==================== GROUPING TOOL ====================
  groupingUpdateNames(raw, shouldRender = false) {
    state.persisted.groupingToolState = {
      ...state.persisted.groupingToolState,
      rawNamesText: String(raw ?? "")
    };
    persist();
    if (shouldRender) render();
  },
  groupingAppendRecent() {
    const recent = state.persisted.recentPlayers || [];
    if (recent.length === 0) return;
    const gt = state.persisted.groupingToolState;
    const existing = parsePlayerNamesList(gt.rawNamesText);
    const existingLower = new Set(existing.map((n) => n.toLowerCase()));
    const added = recent.map((n) => String(n ?? "").trim()).filter((n) => n && !existingLower.has(n.toLowerCase()));
    state.persisted.groupingToolState = {
      ...gt,
      rawNamesText: [...existing, ...added].join("\n")
    };
    persist();
    render();
  },
  groupingSetMode(mode) {
    const gt = state.persisted.groupingToolState;
    const nextMode = normalizeGroupingMode(mode);
    const names = parsePlayerNamesList(gt.rawNamesText);
    const nextGroups =
      gt.groups.length > 0 && names.length > 0
        ? generateShuffledGroups(names, nextMode, gt.value, gt.remainderMode)
        : gt.groups;
    state.persisted.groupingToolState = { ...gt, mode: nextMode, groups: nextGroups };
    persist();
    render();
  },
  groupingSetValue(val) {
    const gt = state.persisted.groupingToolState;
    const nextVal = Math.max(1, Math.min(50, Math.trunc(Number(val) || 1)));
    const names = parsePlayerNamesList(gt.rawNamesText);
    const nextGroups =
      gt.groups.length > 0 && names.length > 0
        ? generateShuffledGroups(names, gt.mode, nextVal, gt.remainderMode)
        : gt.groups;
    state.persisted.groupingToolState = { ...gt, value: nextVal, groups: nextGroups };
    persist();
    render();
  },
  groupingSetRemainderMode(remainderMode) {
    const gt = state.persisted.groupingToolState;
    const nextRem = normalizeGroupingRemainderMode(remainderMode);
    const names = parsePlayerNamesList(gt.rawNamesText);
    const nextGroups =
      gt.groups.length > 0 && names.length > 0
        ? generateShuffledGroups(names, gt.mode, gt.value, nextRem)
        : gt.groups;
    state.persisted.groupingToolState = { ...gt, remainderMode: nextRem, groups: nextGroups };
    persist();
    render();
  },
  groupingRandomize() {
    const gt = state.persisted.groupingToolState;
    const names = parsePlayerNamesList(gt.rawNamesText);
    if (names.length === 0) return false;
    const groups = generateShuffledGroups(names, gt.mode, gt.value, gt.remainderMode);
    state.persisted.groupingToolState = { ...gt, groups };
    persist();
    render();
    return true;
  },
  groupingClearGroupsOnly() {
    state.persisted.groupingToolState = {
      ...state.persisted.groupingToolState,
      groups: []
    };
    persist();
    render();
  },
  groupingClearAll() {
    state.persisted.groupingToolState = {
      rawNamesText: "",
      mode: GROUPING_MODES.SIZE,
      value: 2,
      remainderMode: GROUPING_REMAINDER_MODES.BALANCE,
      groups: []
    };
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
  imposterSetPlayStyle(style) {
    state.imposter.playStyle = style;
    if (style === "OWN_DEVICE" && !state.imposter.hostNameInput.trim()) {
      state.imposter.hostNameInput = state.persisted.recentPlayers?.[0] ?? "";
    }
    render();
  },
  imposterToggleRandomCount() {
    state.imposter.isRandomImposterCount = !state.imposter.isRandomImposterCount;
    render();
  },
  imposterGetPromptPool(modeOverride = null) {
    const mode = modeOverride || state.imposter.selectedMode;
    const selectedIds = mode === GameMode.WORDS ? state.imposter.selectedWordPackIds : state.imposter.selectedQuestionPackIds;
    const activePacks = state.allPacks.filter(
      (p) => isPackForImposter(p) && p.mode === mode && selectedIds.has(p.id)
    );
    const candidates =
      mode === GameMode.WORDS
        ? activePacks.flatMap((pack) =>
            (pack.wordItems ?? []).map((item) => ({
              value: { id: item.id, category: item.category || pack.title, word: item.word },
              promptKey: `W:${item.id}`,
              addedAtMs: resolveItemAddedAtMs(item)
            }))
          )
        : activePacks.flatMap((pack) =>
            (pack.questionItems ?? []).map((item) => ({
              value: {
                id: item.id,
                category: item.category || pack.title,
                mainQuestion: item.mainQuestion,
                imposterQuestion: item.imposterQuestion
              },
              promptKey: `Q:${item.id}`,
              addedAtMs: resolveItemAddedAtMs(item)
            }))
          );
    return orderByOldestDateBlocksShuffled({
      candidates,
      playedKeys: state.persisted.playedKeys
    });
  },
  async imposterOpenQrRoom() {
    const relayUrl = getEffectiveRoomRelayUrl();
    const hostName = (state.imposter.hostNameInput || "").trim();
    const pool = actions.imposterGetPromptPool();
    if (!relayUrl || !hostName || pool.length < 1 || state.room.isConnecting) return;
    await hostCreateAndConnectRoom({ gameType: "imposter", hostName, relayUrl });
  },
  imposterAdjustCount(delta) {
    const maxAllowed = Math.max(3, state.imposter.circlePlayers.length);
    state.imposter.isRandomImposterCount = false;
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
      state.persisted.playedKeys,
      state.recentlyUsedImposterKeys
    );
    if (!picked) {
      showToast("Select at least one non-empty pack.");
      return;
    }
    recordRecentPlayers(imp.circlePlayers);
    recordPlayedKey(picked.promptKey);
    state.recentlyUsedImposterKeys = [...state.recentlyUsedImposterKeys, picked.promptKey].slice(-30);

    const maxRandom = Math.min(2, imp.circlePlayers.length);
    const desiredCount = imp.isRandomImposterCount
      ? Math.floor(Math.random() * (maxRandom + 1))
      : imp.imposterCount;
    const clamped = Math.max(0, Math.min(desiredCount, imp.circlePlayers.length));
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
      skippedThisRound: false,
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
  imposterSkipPrompt() {
    const imp = state.imposter;
    const selectedIds = imp.mode === GameMode.WORDS ? imp.selectedWordPackIds : imp.selectedQuestionPackIds;
    const picked = pickImposterPrompt(
      state.allPacks,
      selectedIds,
      imp.mode,
      state.persisted.playedKeys,
      state.recentlyUsedImposterKeys
    );
    if (!picked) {
      showToast("No other prompt available in selected packs.");
      return;
    }
    recordPlayedKey(picked.promptKey);
    state.recentlyUsedImposterKeys = [...state.recentlyUsedImposterKeys, picked.promptKey].slice(-30);
    stopImposterTimer();
    imp.selectedPrompt = picked.prompt;
    imp.players = imp.players.map((p) => ({
      ...p,
      hasViewedRole: false,
      skippedThisRound: false,
      submittedAnswer: ""
    }));
    imp.starterIndex = Math.floor(Math.random() * Math.max(1, imp.players.length));
    imp.timerRemainingSeconds = imp.timerTotalSeconds;
    imp.isMainQuestionRevealedInDiscussion = false;
    imp.selectedSuspectIds = new Set();
    imp.votedNoImposters = false;
    imp.activeRevealPlayerId = null;
    imp.revealUnlocked = false;
    imp.revealAnswerDraft = "";
    imp.phase = "PASS_AND_REVEAL";
    showToast(
      imp.mode === GameMode.QUESTIONS
        ? "Skipped question — cleared all answers for the new question."
        : "Skipped word — roles & clues reset for the new word."
    );
    render();
  },
  imposterSkipPlayer(playerId) {
    const imp = state.imposter;
    const target = imp.players.find((p) => p.id === playerId);
    if (!target) return;
    const wasSkipped = Boolean(target.skippedThisRound);
    const inReveal = imp.phase === "PASS_AND_REVEAL" || imp.phase === "HOLD_REVEAL";
    imp.players = imp.players.map((p) => {
      if (p.id !== playerId) return p;
      return {
        ...p,
        hasViewedRole: inReveal ? true : p.hasViewedRole,
        skippedThisRound: imp.phase === "DISCUSSION_ORDER" ? !wasSkipped : true,
        submittedAnswer: inReveal ? "" : p.submittedAnswer
      };
    });
    if (imp.phase === "HOLD_REVEAL" && imp.activeRevealPlayerId === playerId) {
      imp.phase = "PASS_AND_REVEAL";
      imp.activeRevealPlayerId = null;
      imp.revealUnlocked = false;
      imp.revealAnswerDraft = "";
    }
    if (imp.phase === "DISCUSSION_ORDER" && wasSkipped) {
      showToast(`${target.name} is back in this round's discussion.`);
    } else {
      showToast(`Skipped ${target.name} for this round (back next round).`);
    }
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
      p.id === id ? { ...p, hasViewedRole: true, skippedThisRound: false, submittedAnswer: ans || p.submittedAnswer } : p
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
    imposterTimerId = setInterval(() => {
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
    const imp = state.imposter;
    imp.phase = "RESULTS";
    const actualIds = new Set(imp.players.filter((p) => p.isImposter).map((p) => p.id));
    const accusedIds = imp.selectedSuspectIds;
    const crewWon =
      (actualIds.size === 0 && imp.votedNoImposters) ||
      (actualIds.size > 0 && actualIds.size === accusedIds.size && [...actualIds].every((id) => accusedIds.has(id)));
    if (state.persisted.roomConfig?.soundEnabled !== false) {
      playGameSting(crewWon ? "imposter_caught" : "imposter_escaped");
    }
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
  joSetPlayStyle(style) {
    state.justOne.playStyle = style;
    if (style === "OWN_DEVICE" && !state.justOne.hostNameInput.trim()) {
      state.justOne.hostNameInput = state.persisted.recentPlayers?.[0] ?? "";
    }
    render();
  },
  async joOpenQrRoom() {
    const relayUrl = getEffectiveRoomRelayUrl();
    const hostName = (state.justOne.hostNameInput || "").trim();
    const pool = actions.joGetWordPool();
    if (!relayUrl || !hostName || pool.length < 5 || state.room.isConnecting) return;
    await hostCreateAndConnectRoom({ gameType: "just_one", hostName, relayUrl });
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
    const deduped = [];
    state.allPacks
      .filter((p) => isPackForJustOne(p) && state.justOne.selectedWordPackIds.has(p.id))
      .flatMap((p) => p.wordItems)
      .forEach((item) => {
        const key = item.word.trim().toLowerCase();
        if (seen.add(key)) deduped.push(item);
      });
    return orderByOldestDateBlocksShuffled({
      candidates: deduped.map((item) => ({
        value: item,
        promptKey: `W:${item.id}`,
        addedAtMs: resolveItemAddedAtMs(item)
      })),
      playedKeys: state.persisted.playedKeys
    });
  },
  joDealCard(cardNumber, pool) {
    if (pool.length < 5) return null;
    const usedSet = state.justOne.usedWordIds;
    const toCandidate = (item) => ({
      value: item,
      promptKey: `W:${item.id}`,
      addedAtMs: resolveItemAddedAtMs(item)
    });
    const combined = orderByOldestDateBlocksShuffled({
      candidates: pool.filter((w) => !usedSet.has(w.id)).map(toCandidate),
      playedKeys: state.persisted.playedKeys
    });
    let chosen;
    if (combined.length >= 5) {
      chosen = combined.slice(0, 5);
    } else {
      usedSet.clear();
      const chosenIds = new Set(combined.map((w) => w.id));
      const rest = orderByOldestDateBlocksShuffled({
        candidates: pool.filter((w) => !chosenIds.has(w.id)).map(toCandidate),
        playedKeys: state.persisted.playedKeys
      });
      chosen = [...combined, ...rest].slice(0, 5);
    }
    chosen.forEach((w) => usedSet.add(w.id));
    const chosenIndex = Math.floor(Math.random() * chosen.length);
    return { cardNumber, words: chosen, chosenIndex };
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
    const chosenWord = firstCard.words?.[firstCard.chosenIndex];
    if (chosenWord) recordPlayedKey(`W:${chosenWord.id}`);

    jo.phase = jo.inputMode === JustOneInputMode.PAPER ? "PAPER_REVEAL" : "WRITE_CLUES";
    jo.players = [...jo.circlePlayers];
    jo.guesserIndex = 0;
    jo.deckTotalCards = deckSize;
    jo.deckRemaining = deckSize;
    jo.wonCount = 0;
    jo.cardNumberInGame = 1;
    jo.currentCard = firstCard;
    jo.writerStatuses = jo.players
      .map((name, idx) => ({ seatIndex: idx, name, cluesSubmitted: false }))
      .filter((w) => w.seatIndex !== 0);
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
    const req = state.justOne.players.length === 3 ? 2 : 1;
    const mysteryWord =
      state.justOne.currentCard?.words?.[state.justOne.currentCard?.chosenIndex ?? -1]?.word ?? "";
    const active = state.justOne.clueDrafts.slice(0, req).map((c) => String(c ?? "").trim());
    const twoSame =
      req >= 2 &&
      isSingleWordClueValid(active[0], mysteryWord) &&
      isSingleWordClueValid(active[1], mysteryWord) &&
      areJustOneWordsSimilar(active[0], active[1]);
    const feedbackEl = document.getElementById("jo-clue-feedback");
    if (feedbackEl) {
      feedbackEl.innerHTML = computeJustOneClueFeedbackHtml(
        state.justOne.clueDrafts,
        req,
        mysteryWord
      );
    }
    const btn = document.getElementById("jo-submit-clue");
    if (btn) {
      btn.disabled = !(
        state.justOne.clueUnlocked &&
        active.every((c) => isSingleWordClueValid(c, mysteryWord)) &&
        !twoSame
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
      w.seatIndex === seat ? { ...w, cluesSubmitted: true, skipped: false } : w
    );
    jo.phase = "WRITE_CLUES";
    jo.activeWriterSeat = null;
    render();
  },
  joSkipCard() {
    const jo = state.justOne;
    const pool = actions.joGetWordPool();
    const nextCard = actions.joDealCard(jo.cardNumberInGame, pool);
    if (!nextCard) {
      showToast("No replacement word available.");
      return;
    }
    const chosenWord = nextCard.words?.[nextCard.chosenIndex];
    if (chosenWord) recordPlayedKey(`W:${chosenWord.id}`);
    jo.currentCard = nextCard;
    jo.writerStatuses = jo.players
      .map((name, idx) => ({ seatIndex: idx, name, cluesSubmitted: false, skipped: false }))
      .filter((w) => w.seatIndex !== jo.guesserIndex);
    jo.submittedClues = [];
    jo.clueDrafts = ["", ""];
    jo.activeWriterSeat = null;
    jo.clueUnlocked = false;
    jo.phase = jo.inputMode === JustOneInputMode.PAPER ? "PAPER_REVEAL" : "WRITE_CLUES";
    showToast("Skipped word — cleared all clues for the replacement word.");
    render();
  },
  joSkipGuesser() {
    const jo = state.justOne;
    if (jo.players.length < 2) return;
    const prevName = jo.players[jo.guesserIndex] ?? "Player";
    const nextGuesser = (jo.guesserIndex + 1) % jo.players.length;
    const nextName = jo.players[nextGuesser] ?? "Next player";
    jo.guesserIndex = nextGuesser;
    jo.writerStatuses = jo.players
      .map((name, idx) => ({ seatIndex: idx, name, cluesSubmitted: false, skipped: false }))
      .filter((w) => w.seatIndex !== nextGuesser);
    jo.submittedClues = [];
    jo.clueDrafts = ["", ""];
    jo.activeWriterSeat = null;
    jo.clueUnlocked = false;
    showToast(`Skipped ${prevName} → ${nextName} guesses (${prevName} stays in circle).`);
    render();
  },
  joSkipWriter(seatIndex) {
    const jo = state.justOne;
    const writer = jo.writerStatuses.find((w) => w.seatIndex === seatIndex);
    if (!writer) return;
    jo.submittedClues = jo.submittedClues.filter((c) => c.writerSeatIndex !== seatIndex);
    jo.writerStatuses = jo.writerStatuses.map((w) =>
      w.seatIndex === seatIndex ? { ...w, cluesSubmitted: true, skipped: true } : w
    );
    showToast(`Skipped ${writer.name} for this card (back next card).`);
    render();
  },
  joProceedToReview() {
    const jo = state.justOne;
    const mystery = jo.currentCard?.words?.[jo.currentCard?.chosenIndex ?? -1]?.word ?? "";
    jo.submittedClues = autoFlagDuplicateClues(jo.submittedClues, mystery);
    jo.phase = "REVIEW_CLUES";
    if (
      state.persisted.roomConfig?.soundEnabled !== false &&
      jo.submittedClues.some((c) => c.isAutoCanceled)
    ) {
      playGameSting("just_one_cancel");
    }
    render();
  },
  joToggleClueCanceled(clueId) {
    let becameCanceled = false;
    state.justOne.submittedClues = state.justOne.submittedClues.map((c) => {
      if (c.id !== clueId) return c;
      const updated = { ...c, isManuallyOverridden: !c.isManuallyOverridden };
      becameCanceled = Boolean(updated.isAutoCanceled !== updated.isManuallyOverridden);
      return updated;
    });
    if (becameCanceled && state.persisted.roomConfig?.soundEnabled !== false) {
      playGameSting("just_one_cancel");
    }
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
    if (state.persisted.roomConfig?.soundEnabled !== false) {
      if (outcome === "CORRECT") playGameSting("just_one_sparkle");
      else if (outcome === "SKIPPED") playGameSting("just_one_skip");
      else playGameSting("just_one_wrong");
    }
    render();
  },
  joAdvanceAfterOutcome() {
    const jo = state.justOne;
    if (jo.deckRemaining <= 0) {
      jo.phase = "GAME_OVER";
      if (state.persisted.roomConfig?.soundEnabled !== false) {
        playGameSting("game_over_fanfare");
      }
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
    const nextGuesser = (jo.guesserIndex + 1) % jo.players.length;
    const chosenWord = nextCard.words?.[nextCard.chosenIndex];
    if (chosenWord) recordPlayedKey(`W:${chosenWord.id}`);
    jo.guesserIndex = nextGuesser;
    jo.cardNumberInGame = nextNum;
    jo.currentCard = nextCard;
    jo.writerStatuses = jo.players
      .map((name, idx) => ({ seatIndex: idx, name, cluesSubmitted: false }))
      .filter((w) => w.seatIndex !== nextGuesser);
    jo.submittedClues = [];
    jo.lastOutcome = null;
    jo.phase = jo.inputMode === JustOneInputMode.PAPER ? "PAPER_REVEAL" : "WRITE_CLUES";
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
  empireToggleMarked(id) {
    state.empire.shuffledEntries = state.empire.shuffledEntries.map((entry) =>
      entry.id === id ? { ...entry, isMarkedOff: !entry.isMarkedOff } : entry
    );
    if (state.empire.skippedIds?.has?.(id)) {
      state.empire.skippedIds.delete(id);
    }
    render();
  },
  empireSkipNextEntry() {
    const emp = state.empire;
    const remaining = emp.shuffledEntries.filter((e) => !e.isMarkedOff);
    if (remaining.length < 2) return;
    if (!emp.skippedIds) emp.skippedIds = new Set();
    const current = remaining.find((e) => !emp.skippedIds.has(e.id)) ?? remaining[0];
    if (current) {
      if (emp.skippedIds.size >= remaining.length - 1) {
        emp.skippedIds.clear();
      } else {
        emp.skippedIds.add(current.id);
      }
      showToast(`Skipped "${current.name}" for now (still active).`);
    }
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
      showFakeHighlight: true,
      skippedIds: new Set()
    };
    render();
  },

  // ==================== MAFIA ====================
  mafiaSetPlayerInput(val) {
    state.mafia.playerNameInput = val;
    state.mafia.inputError = null;
  },
  mafiaAddPlayerFromInput() {
    const raw = state.mafia.playerNameInput.trim();
    if (!raw) {
      state.mafia.inputError = "Enter a player name first.";
      render();
      return;
    }
    actions.mafiaAddPlayer(raw, true);
  },
  mafiaAddPlayer(name, clearInput = false) {
    const clean = (name ?? "").trim();
    if (!clean) return;
    if (state.mafia.circlePlayers.some((p) => p.toLowerCase() === clean.toLowerCase())) {
      state.mafia.inputError = `${clean} is already in the circle.`;
      render();
      return;
    }
    const nextPlayers = [...state.mafia.circlePlayers, clean];
    state.mafia.circlePlayers = nextPlayers;
    if (clearInput) state.mafia.playerNameInput = "";
    state.mafia.inputError = null;
    if (!state.mafia.hasCustomMafiaCount) {
      state.mafia.roleConfig.mafiaCount = recommendedMafiaCount(nextPlayers.length);
    } else {
      state.mafia.roleConfig.mafiaCount = Math.min(
        state.mafia.roleConfig.mafiaCount,
        maxAllowedMafiaCount(nextPlayers.length)
      );
    }
    render();
  },
  mafiaLoadAllRecent() {
    const recent = [...(state.persisted.recentPlayers ?? [])];
    state.mafia.circlePlayers = recent;
    state.mafia.inputError = null;
    if (!state.mafia.hasCustomMafiaCount) {
      state.mafia.roleConfig.mafiaCount = recommendedMafiaCount(recent.length);
    }
    render();
  },
  mafiaMovePlayer(index, delta) {
    const next = index + delta;
    if (next < 0 || next >= state.mafia.circlePlayers.length) return;
    const copy = [...state.mafia.circlePlayers];
    const [item] = copy.splice(index, 1);
    copy.splice(next, 0, item);
    state.mafia.circlePlayers = copy;
    render();
  },
  mafiaRemovePlayer(index) {
    const copy = [...state.mafia.circlePlayers];
    copy.splice(index, 1);
    state.mafia.circlePlayers = copy;
    if (!state.mafia.hasCustomMafiaCount) {
      state.mafia.roleConfig.mafiaCount = recommendedMafiaCount(copy.length);
    } else {
      state.mafia.roleConfig.mafiaCount = Math.min(
        state.mafia.roleConfig.mafiaCount,
        maxAllowedMafiaCount(copy.length)
      );
    }
    render();
  },
  mafiaClearPlayers() {
    state.mafia.circlePlayers = [];
    state.mafia.hasCustomMafiaCount = false;
    state.mafia.roleConfig.mafiaCount = 1;
    render();
  },
  mafiaSetModeratorName(val) {
    state.mafia.moderatorName = val;
  },
  mafiaAdjustCount(delta) {
    const maxMafia = maxAllowedMafiaCount(state.mafia.circlePlayers.length);
    state.mafia.hasCustomMafiaCount = true;
    state.mafia.roleConfig.mafiaCount = Math.max(1, Math.min(maxMafia, state.mafia.roleConfig.mafiaCount + delta));
    render();
  },
  mafiaToggleOption(key) {
    state.mafia.roleConfig[key] = !state.mafia.roleConfig[key];
    render();
  },
  mafiaSelectTimer(seconds) {
    state.mafia.dayDiscussionSecondsOption = seconds;
    render();
  },
  mafiaStartGame() {
    const maf = state.mafia;
    const err = validateMafiaRoleConfig(maf.circlePlayers.length, maf.roleConfig);
    if (err) {
      showToast(err);
      return;
    }
    stopMafiaTimer();
    recordRecentPlayers(maf.circlePlayers);
    maf.players = dealMafiaPlayers(maf.circlePlayers, maf.roleConfig);
    maf.phase = "PASS_AND_REVEAL";
    maf.activeRevealPlayerId = null;
    maf.revealUnlocked = false;
    maf.roundNumber = 1;
    maf.nightMafiaTargetId = null;
    maf.nightDoctorSaveId = null;
    maf.lastDoctorSavedPlayerId = null;
    maf.nightDetectiveTargetId = null;
    maf.nightDetectiveResultIsMafia = null;
    maf.lastMorningEliminatedPlayer = null;
    maf.lastMorningSaved = false;
    maf.dayVoteTargetId = null;
    maf.dayVerdictRecorded = false;
    maf.lastDayEliminatedPlayer = null;
    maf.dayTimerTotalSeconds = maf.dayDiscussionSecondsOption;
    maf.dayTimerRemainingSeconds = maf.dayDiscussionSecondsOption;
    maf.moderatorRosterExpanded = false;
    maf.winnerState = null;
    maf.roundLog = [];
    render();
  },
  mafiaOpenReveal(playerId) {
    state.mafia.activeRevealPlayerId = playerId;
    state.mafia.revealUnlocked = false;
    state.mafia.phase = "HOLD_REVEAL";
    render();
  },
  mafiaUnlockReveal() {
    state.mafia.revealUnlocked = true;
    render();
  },
  mafiaCloseRevealWithoutSave() {
    state.mafia.activeRevealPlayerId = null;
    state.mafia.revealUnlocked = false;
    state.mafia.phase = "PASS_AND_REVEAL";
    render();
  },
  mafiaConfirmReveal() {
    const id = state.mafia.activeRevealPlayerId;
    state.mafia.players = state.mafia.players.map((p) =>
      p.id === id ? { ...p, hasViewedRole: true, skippedThisRound: false } : p
    );
    state.mafia.activeRevealPlayerId = null;
    state.mafia.revealUnlocked = false;
    state.mafia.phase = "PASS_AND_REVEAL";
    render();
  },
  mafiaSkipRevealPlayer(playerId) {
    const maf = state.mafia;
    const target = maf.players.find((p) => p.id === playerId);
    if (!target) return;
    maf.players = maf.players.map((p) =>
      p.id === playerId ? { ...p, hasViewedRole: true, skippedThisRound: true } : p
    );
    if (maf.activeRevealPlayerId === playerId) {
      maf.activeRevealPlayerId = null;
      maf.revealUnlocked = false;
      maf.phase = "PASS_AND_REVEAL";
    }
    showToast(`Skipped ${target.name} (still alive & in game).`);
    render();
  },
  mafiaToModeratorHandoff() {
    state.mafia.phase = "MODERATOR_HANDOFF";
    render();
  },
  mafiaStartNight1() {
    state.mafia.roundNumber = 1;
    state.mafia.nightMafiaTargetId = null;
    state.mafia.nightDoctorSaveId = null;
    state.mafia.nightDetectiveTargetId = null;
    state.mafia.nightDetectiveResultIsMafia = null;
    state.mafia.phase = "NIGHT_MAFIA";
    render();
  },
  mafiaTogglePeekRoster() {
    state.mafia.moderatorRosterExpanded = !state.mafia.moderatorRosterExpanded;
    render();
  },
  mafiaSelectNightMafiaTarget(playerId) {
    state.mafia.nightMafiaTargetId = playerId;
    render();
  },
  mafiaConfirmNightMafia(skipKill = false) {
    if (skipKill) state.mafia.nightMafiaTargetId = null;
    proceedAfterMafiaTarget();
  },
  mafiaSelectNightDoctorSave(playerId) {
    if (playerId === state.mafia.lastDoctorSavedPlayerId) return;
    state.mafia.nightDoctorSaveId = playerId;
    render();
  },
  mafiaConfirmNightDoctor(skip = false) {
    if (skip) {
      state.mafia.nightDoctorSaveId = null;
      proceedAfterMafiaDoctor();
      return;
    }
    if (!state.mafia.nightDoctorSaveId) return;
    proceedAfterMafiaDoctor();
  },
  mafiaInspectPlayer(playerId) {
    const target = state.mafia.players.find((p) => p.id === playerId && p.isAlive);
    if (!target) return;
    state.mafia.nightDetectiveTargetId = target.id;
    state.mafia.nightDetectiveResultIsMafia = Boolean(target.role.detectiveResultIsMafia);
    render();
  },
  mafiaConfirmNightDetective(skip = false) {
    if (skip) {
      state.mafia.nightDetectiveTargetId = null;
      state.mafia.nightDetectiveResultIsMafia = null;
      resolveMafiaNightAndShowMorning();
      return;
    }
    if (!state.mafia.nightDetectiveTargetId) return;
    resolveMafiaNightAndShowMorning();
  },
  mafiaStartDayDiscussion() {
    const maf = state.mafia;
    stopMafiaTimer();
    maf.dayVerdictRecorded = false;
    maf.dayVoteTargetId = null;
    maf.lastDayEliminatedPlayer = null;
    maf.dayTimerTotalSeconds = maf.dayDiscussionSecondsOption;
    maf.dayTimerRemainingSeconds = maf.dayDiscussionSecondsOption;
    maf.phase = "DAY_DISCUSSION_VOTE";
    render();
  },
  mafiaToggleDayTimer() {
    const maf = state.mafia;
    if (maf.dayTimerTotalSeconds <= 0) return;
    if (maf.isDayTimerRunning) {
      stopMafiaTimer();
      render();
      return;
    }
    if (maf.dayTimerRemainingSeconds <= 0) maf.dayTimerRemainingSeconds = maf.dayTimerTotalSeconds;
    maf.isDayTimerRunning = true;
    mafiaTimerId = setInterval(() => {
      if (state.mafia.dayTimerRemainingSeconds <= 1) {
        state.mafia.dayTimerRemainingSeconds = 0;
        stopMafiaTimer();
        render();
      } else {
        state.mafia.dayTimerRemainingSeconds -= 1;
        const el = document.getElementById("maf-timer-display");
        if (el) {
          const m = Math.floor(state.mafia.dayTimerRemainingSeconds / 60);
          const s = state.mafia.dayTimerRemainingSeconds % 60;
          el.textContent = `${m}:${String(s).padStart(2, "0")}`;
        }
      }
    }, 1000);
    render();
  },
  mafiaResetDayTimer() {
    stopMafiaTimer();
    state.mafia.dayTimerRemainingSeconds = state.mafia.dayTimerTotalSeconds;
    render();
  },
  mafiaRevealMayor() {
    const mayor = state.mafia.players.find(
      (p) => p.isAlive && p.role.id === MafiaRole.MAYOR.id && !p.isMayorRevealed
    );
    if (!mayor) return;
    state.mafia.players = state.mafia.players.map((p) =>
      p.id === mayor.id ? { ...p, isMayorRevealed: true } : p
    );
    state.mafia.roundLog = [
      ...state.mafia.roundLog,
      `Day ${state.mafia.roundNumber}: ${mayor.name} revealed as Mayor (2× vote)!`
    ];
    render();
  },
  mafiaSelectDayVoteTarget(playerId) {
    state.mafia.dayVoteTargetId =
      state.mafia.dayVoteTargetId === playerId ? null : playerId;
    render();
  },
  mafiaRecordDayVerdict(skipVote = false) {
    const maf = state.mafia;
    stopMafiaTimer();
    const targetId = skipVote ? null : maf.dayVoteTargetId;
    if (!targetId) {
      maf.dayVerdictRecorded = true;
      maf.lastDayEliminatedPlayer = null;
      maf.roundLog = [
        ...maf.roundLog,
        `Day ${maf.roundNumber}: No one was eliminated (vote tied or skipped).`
      ];
      maf.winnerState = evaluateMafiaWinner(maf.players, null);
      render();
      return;
    }

    let eliminated = null;
    maf.players = maf.players.map((p) => {
      if (p.id === targetId && p.isAlive) {
        eliminated = {
          ...p,
          isAlive: false,
          eliminatedRound: maf.roundNumber,
          eliminatedReason: MafiaEliminationReason.DAY_VOTE
        };
        return eliminated;
      }
      return p;
    });
    maf.lastDayEliminatedPlayer = eliminated;
    maf.dayVerdictRecorded = true;
    if (eliminated) {
      maf.roundLog = [
        ...maf.roundLog,
        `Day ${maf.roundNumber}: ${eliminated.name} was voted out (${eliminated.role.displayName}).`
      ];
    }
    maf.winnerState = evaluateMafiaWinner(maf.players, eliminated);
    render();
  },
  mafiaAdvanceToNextNight() {
    const maf = state.mafia;
    maf.roundNumber += 1;
    maf.nightMafiaTargetId = null;
    maf.nightDoctorSaveId = null;
    maf.nightDetectiveTargetId = null;
    maf.nightDetectiveResultIsMafia = null;
    maf.dayVoteTargetId = null;
    maf.dayVerdictRecorded = false;
    maf.lastDayEliminatedPlayer = null;
    maf.phase = "NIGHT_MAFIA";
    render();
  },
  mafiaGoToGameOver() {
    stopMafiaTimer();
    state.mafia.phase = "GAME_OVER";
    render();
  },
  mafiaResetToSetup() {
    stopMafiaTimer();
    state.mafia.phase = "SETUP";
    render();
  },

  // ==================== ACT YOUR AGE ====================
  ayaSetPlayerInput(val) {
    state.actYourAge.playerNameInput = val;
    state.actYourAge.inputError = null;
  },
  ayaAddPlayerFromInput() {
    const raw = state.actYourAge.playerNameInput.trim();
    if (!raw) {
      state.actYourAge.inputError = "Enter a player name first.";
      render();
      return;
    }
    actions.ayaAddPlayer(raw, true);
  },
  ayaAddPlayer(name, clearInput = false) {
    const clean = (name ?? "").trim();
    if (!clean) return;
    if (state.actYourAge.circlePlayers.some((p) => p.toLowerCase() === clean.toLowerCase())) {
      state.actYourAge.inputError = `${clean} is already in the circle.`;
      render();
      return;
    }
    state.actYourAge.circlePlayers = [...state.actYourAge.circlePlayers, clean];
    if (clearInput) state.actYourAge.playerNameInput = "";
    state.actYourAge.inputError = null;
    render();
  },
  ayaLoadAllRecent() {
    state.actYourAge.circlePlayers = [...(state.persisted.recentPlayers ?? [])];
    state.actYourAge.inputError = null;
    render();
  },
  ayaMovePlayer(index, delta) {
    const next = index + delta;
    if (next < 0 || next >= state.actYourAge.circlePlayers.length) return;
    const copy = [...state.actYourAge.circlePlayers];
    const [item] = copy.splice(index, 1);
    copy.splice(next, 0, item);
    state.actYourAge.circlePlayers = copy;
    render();
  },
  ayaRemovePlayer(index) {
    const copy = [...state.actYourAge.circlePlayers];
    copy.splice(index, 1);
    state.actYourAge.circlePlayers = copy;
    render();
  },
  ayaClearPlayers() {
    state.actYourAge.circlePlayers = [];
    render();
  },
  ayaSetRotations(rot) {
    state.actYourAge.rotationsCount = Math.max(1, Math.min(3, rot));
    render();
  },
  ayaSetPlayStyle(style) {
    state.actYourAge.playStyle = style;
    if (style === "OWN_DEVICE" && !state.actYourAge.hostNameInput.trim()) {
      state.actYourAge.hostNameInput = state.persisted.recentPlayers?.[0] ?? "";
    }
    render();
  },
  async ayaOpenQrRoom() {
    const relayUrl = getEffectiveRoomRelayUrl();
    const hostName = (state.actYourAge.hostNameInput || "").trim();
    const cards = extractActYourAgeCards(state.allPacks);
    if (!relayUrl || !hostName || cards.length < MIN_ACT_YOUR_AGE_PLAYERS * ACT_YOUR_AGE_HAND_SIZE || state.room.isConnecting) {
      return;
    }
    await hostCreateAndConnectRoom({ gameType: "act_your_age", hostName, relayUrl });
  },
  ayaStartGame() {
    const aya = state.actYourAge;
    if (aya.circlePlayers.length < MIN_ACT_YOUR_AGE_PLAYERS) return;
    const rawCards = extractActYourAgeCards(state.allPacks);
    const needed = aya.circlePlayers.length * ACT_YOUR_AGE_HAND_SIZE;
    if (rawCards.length < needed) {
      showToast(`Need at least ${needed} Act Your Age questions.`);
      return;
    }
    const allCards = orderByOldestDateBlocksShuffled({
      candidates: rawCards.map((c) => ({
        value: c,
        promptKey: `W:${c.id}`,
        addedAtMs: resolveItemAddedAtMs(c)
      })),
      playedKeys: state.persisted.playedKeys
    });
    recordRecentPlayers(aya.circlePlayers);

    const players = aya.circlePlayers.map((name, idx) => ({
      id: `aya_p_${idx}`,
      name,
      circleIndex: idx,
      score: 0,
      exactHitsAsGuesser: 0,
      closestWins: 0,
      exactBonusesAsActor: 0
    }));

    const hands = {};
    let cursor = 0;
    players.forEach((p) => {
      hands[p.id] = allCards.slice(cursor, cursor + ACT_YOUR_AGE_HAND_SIZE);
      cursor += ACT_YOUR_AGE_HAND_SIZE;
    });

    aya.players = players;
    aya.handsByPlayerId = hands;
    aya.lastDrawnCardIdByPlayer = {};
    aya.drawPile = allCards.slice(cursor);
    aya.discardPile = [];
    aya.ageDeck = buildShuffledAgeDeck();
    dealNextActYourAgeSecretAge();
    aya.totalTurnsInGame = players.length * aya.rotationsCount;
    aya.turnIndexInGame = 0;
    aya.currentRotation = 1;
    aya.actorIndex = 0;
    aya.actorAgeUnlocked = false;
    aya.guesserProgressIndex = 0;
    aya.selectedCardIdForTurn = null;
    aya.askedQuestionsThisTurn = [];
    aya.readCheckedIndices = new Set();
    aya.guessesThisTurn = {};
    aya.guessDraft = "";
    aya.recapExpanded = false;
    aya.lastTurnResult = null;
    aya.skippedPlayerIds = new Set();
    aya.phase = "ACTOR_REVEAL";
    render();
  },
  ayaSkipActor() {
    const aya = state.actYourAge;
    if (aya.players.length < 2) return;
    const prevName = aya.players[aya.actorIndex]?.name ?? "Actor";
    aya.actorIndex = (aya.actorIndex + 1) % aya.players.length;
    const nextName = aya.players[aya.actorIndex]?.name ?? "Next player";
    dealNextActYourAgeSecretAge();
    aya.actorAgeUnlocked = false;
    aya.guesserProgressIndex = 0;
    aya.selectedCardIdForTurn = null;
    aya.askedQuestionsThisTurn = [];
    aya.readCheckedIndices = new Set();
    aya.guessesThisTurn = {};
    aya.guessDraft = "";
    aya.recapExpanded = false;
    aya.skippedPlayerIds = new Set();
    aya.phase = "ACTOR_REVEAL";
    showToast(`Skipped ${prevName} → ${nextName} acts (${prevName} stays in circle).`);
    render();
  },
  ayaSkipAndRedrawQuestions() {
    const aya = state.actYourAge;
    const pool = shuffleArray([
      ...(aya.drawPile ?? []),
      ...(aya.discardPile ?? []),
      ...Object.values(aya.handsByPlayerId ?? {}).flat()
    ]);
    const needed = aya.players.length * ACT_YOUR_AGE_HAND_SIZE;
    if (pool.length < needed) {
      showToast("Not enough question cards to redraw hands.");
      return;
    }
    const hands = {};
    let cursor = 0;
    aya.players.forEach((p) => {
      hands[p.id] = pool.slice(cursor, cursor + ACT_YOUR_AGE_HAND_SIZE);
      cursor += ACT_YOUR_AGE_HAND_SIZE;
    });
    aya.handsByPlayerId = hands;
    aya.drawPile = pool.slice(cursor);
    aya.discardPile = [];
    aya.lastDrawnCardIdByPlayer = {};
    aya.skippedPlayerIds = new Set();
    aya.guesserProgressIndex = 0;
    aya.selectedCardIdForTurn = null;
    aya.askedQuestionsThisTurn = [];
    aya.readCheckedIndices = new Set();
    aya.guessesThisTurn = {};
    aya.guessDraft = "";
    aya.recapExpanded = false;
    aya.phase = "QUESTION_HANDOFF";
    showToast("Redrew fresh question hands and cleared turn answers.");
    render();
  },
  ayaSwapAskedQuestion(askerId) {
    const aya = state.actYourAge;
    const entryIdx = (aya.askedQuestionsThisTurn ?? []).findIndex((q) => q.askerId === askerId);
    if (entryIdx < 0) return;
    let drawPile = [...(aya.drawPile ?? [])];
    let discardPile = [...(aya.discardPile ?? [])];
    if (drawPile.length === 0 && discardPile.length > 0) {
      drawPile = shuffleArray(discardPile);
      discardPile = [];
    }
    if (drawPile.length === 0) {
      showToast("No spare question cards left to swap.");
      return;
    }
    const oldEntry = aya.askedQuestionsThisTurn[entryIdx];
    const [replacement, ...restDraw] = drawPile;
    discardPile.push({
      id: oldEntry.cardId,
      category: oldEntry.category,
      question: oldEntry.question
    });
    recordPlayedKey(`W:${replacement.id}`);
    aya.drawPile = restDraw;
    aya.discardPile = discardPile;
    aya.askedQuestionsThisTurn = aya.askedQuestionsThisTurn.map((q, idx) =>
      idx === entryIdx
        ? {
            ...q,
            cardId: replacement.id,
            category: replacement.category,
            question: replacement.question
          }
        : q
    );
    const nextRead = new Set(aya.readCheckedIndices ?? []);
    nextRead.delete(entryIdx);
    aya.readCheckedIndices = nextRead;
    aya.guessesThisTurn = {};
    aya.guessDraft = "";
    showToast(`Swapped ${oldEntry.askerName}'s question and cleared guesses.`);
    render();
  },
  ayaSkipActiveGuesser() {
    const aya = state.actYourAge;
    const actor = aya.players[aya.actorIndex];
    const guessers = getOrderedActYourAgeGuessers(aya.players, aya.actorIndex);
    const guesser = guessers[aya.guesserProgressIndex];
    if (!actor || !guesser) return;
    if (!aya.skippedPlayerIds) aya.skippedPlayerIds = new Set();
    aya.skippedPlayerIds.add(guesser.id);
    const nextGuesses = { ...aya.guessesThisTurn };
    delete nextGuesses[guesser.id];
    aya.guessesThisTurn = nextGuesses;
    aya.selectedCardIdForTurn = null;
    aya.guessDraft = "";
    aya.recapExpanded = false;
    showToast(`Skipped ${guesser.name} for this turn (back next turn).`);

    if (aya.phase === "QUESTION_HANDOFF" || aya.phase === "QUESTION_PICK") {
      if (aya.guesserProgressIndex + 1 < guessers.length) {
        aya.guesserProgressIndex += 1;
        aya.phase = "QUESTION_HANDOFF";
      } else {
        aya.guesserProgressIndex = 0;
        aya.readCheckedIndices = new Set();
        aya.phase = "QUESTION_READOUT";
      }
      render();
      return;
    }

    if (aya.phase === "GUESS_HANDOFF" || aya.phase === "GUESS_INPUT") {
      if (aya.guesserProgressIndex + 1 < guessers.length) {
        aya.guesserProgressIndex += 1;
        aya.phase = "GUESS_HANDOFF";
        render();
        return;
      }
      this.ayaFinalizeTurnResults({ recalculate: false });
      if (state.persisted.roomConfig?.soundEnabled !== false && aya.lastTurnResult) {
        playGameSting(ageBracketStingKey(aya.lastTurnResult.secretAge));
      }
      render();
    }
  },
  ayaUnlockActorAge() {
    state.actYourAge.actorAgeUnlocked = true;
    if (state.persisted.roomConfig?.soundEnabled !== false) {
      playGameSting(ageBracketStingKey(state.actYourAge.currentSecretAge));
    }
    render();
  },
  ayaProceedFromActorReveal() {
    const aya = state.actYourAge;
    if (!aya.actorAgeUnlocked) return;
    aya.guesserProgressIndex = 0;
    aya.selectedCardIdForTurn = null;
    aya.askedQuestionsThisTurn = [];
    aya.readCheckedIndices = new Set();
    aya.phase = "QUESTION_HANDOFF";
    render();
  },
  ayaOpenQuestionPick() {
    state.actYourAge.selectedCardIdForTurn = null;
    state.actYourAge.phase = "QUESTION_PICK";
    render();
  },
  ayaSelectQuestionCard(cardId) {
    state.actYourAge.selectedCardIdForTurn = cardId;
    render();
  },
  ayaLockQuestionCard() {
    const aya = state.actYourAge;
    const actor = aya.players[aya.actorIndex];
    const guessers = getOrderedActYourAgeGuessers(aya.players, aya.actorIndex);
    const guesser = guessers[aya.guesserProgressIndex];
    const hand = guesser ? aya.handsByPlayerId[guesser.id] ?? [] : [];
    const chosenCard = hand.find((c) => c.id === aya.selectedCardIdForTurn);
    if (!guesser || !chosenCard) return;

    recordPlayedKey(`W:${chosenCard.id}`);
    const dealRes = playCardAndDrawReplacement(
      hand,
      chosenCard.id,
      aya.drawPile,
      aya.discardPile
    );
    aya.handsByPlayerId = {
      ...aya.handsByPlayerId,
      [guesser.id]: dealRes.updatedHand
    };
    aya.drawPile = dealRes.updatedDrawPile;
    aya.discardPile = dealRes.updatedDiscardPile;
    aya.lastDrawnCardIdByPlayer = {
      ...aya.lastDrawnCardIdByPlayer,
      [guesser.id]: dealRes.drawnReplacementCard?.id ?? null
    };
    aya.askedQuestionsThisTurn = [
      ...aya.askedQuestionsThisTurn,
      {
        askerId: guesser.id,
        askerName: guesser.name,
        cardId: chosenCard.id,
        category: chosenCard.category,
        question: chosenCard.question
      }
    ];
    aya.selectedCardIdForTurn = null;

    if (aya.guesserProgressIndex + 1 < guessers.length) {
      aya.guesserProgressIndex += 1;
      aya.phase = "QUESTION_HANDOFF";
    } else {
      aya.guesserProgressIndex = 0;
      aya.readCheckedIndices = new Set();
      aya.phase = "QUESTION_READOUT";
    }
    render();
  },
  ayaToggleReadChecked(idx) {
    const next = new Set(state.actYourAge.readCheckedIndices);
    if (next.has(idx)) next.delete(idx);
    else next.add(idx);
    state.actYourAge.readCheckedIndices = next;
    render();
  },
  ayaProceedToGuesses() {
    const aya = state.actYourAge;
    const actor = aya.players[aya.actorIndex];
    const guessers = aya.players.filter((p) => p.id !== actor?.id);
    const firstActive = guessers.findIndex((p) => !aya.skippedPlayerIds?.has?.(p.id));
    aya.guesserProgressIndex = firstActive >= 0 ? firstActive : 0;
    aya.guessesThisTurn = {};
    aya.guessDraft = "";
    aya.recapExpanded = false;
    aya.phase = "GUESS_HANDOFF";
    render();
  },
  ayaToggleRecap() {
    state.actYourAge.recapExpanded = !state.actYourAge.recapExpanded;
    render();
  },
  ayaOpenGuessInput() {
    state.actYourAge.guessDraft = "";
    state.actYourAge.phase = "GUESS_INPUT";
    render();
  },
  ayaNudgeGuess(delta) {
    const current = parseInt(state.actYourAge.guessDraft, 10);
    const base = Number.isInteger(current) ? current : 30;
    const clamped = Math.max(MIN_ACT_YOUR_AGE, Math.min(MAX_ACT_YOUR_AGE, base + delta));
    state.actYourAge.guessDraft = String(clamped);
    render();
  },
  ayaPressKeypad(key) {
    const aya = state.actYourAge;
    if (key === "CLEAR") {
      aya.guessDraft = "";
    } else if (key === "BACK") {
      aya.guessDraft = aya.guessDraft.slice(0, -1);
    } else {
      if (!aya.guessDraft && key === "0") return;
      const candidate = aya.guessDraft + key;
      const num = parseInt(candidate, 10);
      if (Number.isInteger(num) && num <= MAX_ACT_YOUR_AGE) {
        aya.guessDraft = candidate;
      }
    }
    render();
  },
  ayaLockGuess() {
    const aya = state.actYourAge;
    const parsed = parseInt(aya.guessDraft, 10);
    if (!Number.isInteger(parsed) || parsed < MIN_ACT_YOUR_AGE || parsed > MAX_ACT_YOUR_AGE) return;
    const actor = aya.players[aya.actorIndex];
    const guessers = getOrderedActYourAgeGuessers(aya.players, aya.actorIndex);
    const guesser = guessers[aya.guesserProgressIndex];
    if (!actor || !guesser) return;

    if (aya.skippedPlayerIds?.has?.(guesser.id)) {
      aya.skippedPlayerIds.delete(guesser.id);
    }
    aya.guessesThisTurn = { ...aya.guessesThisTurn, [guesser.id]: parsed };
    if (aya.guesserProgressIndex + 1 < guessers.length) {
      aya.guesserProgressIndex += 1;
      aya.guessDraft = "";
      aya.recapExpanded = false;
      aya.phase = "GUESS_HANDOFF";
      render();
      return;
    }

    this.ayaFinalizeTurnResults({ recalculate: false });
    if (state.persisted.roomConfig?.soundEnabled !== false && aya.lastTurnResult) {
      playGameSting(ageBracketStingKey(aya.lastTurnResult.secretAge));
    }
    render();
  },
  ayaFinalizeTurnResults({ recalculate = false } = {}) {
    const aya = state.actYourAge;
    const basePlayers =
      recalculate && Array.isArray(aya.playersBeforeTurnSnapshot) && aya.playersBeforeTurnSnapshot.length === aya.players.length
        ? aya.playersBeforeTurnSnapshot.map((p) => ({ ...p }))
        : aya.players.map((p) => ({ ...p }));
    if (!recalculate) {
      aya.playersBeforeTurnSnapshot = basePlayers.map((p) => ({ ...p }));
    }
    const actor = basePlayers[aya.actorIndex];
    const guessers = getOrderedActYourAgeGuessers(basePlayers, aya.actorIndex);
    const activeGuessers = guessers.filter(
      (p) => !aya.skippedPlayerIds?.has?.(p.id) || Number.isFinite(aya.guessesThisTurn[p.id])
    );
    const result = scoreActYourAgeTurn({
      turnNumber: aya.turnIndexInGame + 1,
      rotationNumber: aya.currentRotation,
      actor,
      secretAge: aya.currentSecretAge,
      guessers: activeGuessers,
      guesses: aya.guessesThisTurn,
      askedQuestions: aya.askedQuestionsThisTurn
    });
    aya.players = basePlayers.map((p) => {
      if (p.id === actor.id && result.actorPointsDelta !== 0) {
        return {
          ...p,
          score: p.score + result.actorPointsDelta,
          exactBonusesAsActor: p.exactBonusesAsActor + (result.exactMatchCount ?? 0)
        };
      }
      const outcome = result.guessOutcomes.find((o) => o.playerId === p.id);
      if (outcome) {
        return {
          ...p,
          score: p.score + outcome.pointsAwarded,
          closestWins: p.closestWins + (outcome.isClosestWinner ? 1 : 0),
          exactHitsAsGuesser: p.exactHitsAsGuesser + (outcome.isExactHit ? 1 : 0)
        };
      }
      return p;
    });
    aya.lastTurnResult = result;
    aya.phase = "TURN_RESULTS";
  },
  ayaOverrideTurnGuess(playerId, age) {
    const aya = state.actYourAge;
    if (aya.phase !== "TURN_RESULTS") return;
    const num = Number(age);
    if (!Number.isInteger(num) || num < MIN_ACT_YOUR_AGE || num > MAX_ACT_YOUR_AGE) return;
    const actor = aya.players[aya.actorIndex];
    if (!actor || playerId === actor.id) return;
    aya.guessesThisTurn = { ...aya.guessesThisTurn, [playerId]: num };
    aya.skippedPlayerIds?.delete?.(playerId);
    this.ayaFinalizeTurnResults({ recalculate: true });
    showToast("Guess updated & points recalculated!");
    render();
  },
  ayaAdvanceAfterTurn() {
    const aya = state.actYourAge;
    if (aya.turnIndexInGame + 1 >= aya.totalTurnsInGame) {
      aya.phase = "GAME_OVER";
      if (state.persisted.roomConfig?.soundEnabled !== false) {
        playGameSting("game_over_fanfare");
      }
      render();
      return;
    }
    aya.turnIndexInGame += 1;
    aya.actorIndex = aya.turnIndexInGame % aya.players.length;
    aya.currentRotation = Math.floor(aya.turnIndexInGame / aya.players.length) + 1;
    dealNextActYourAgeSecretAge();
    aya.actorAgeUnlocked = false;
    aya.guesserProgressIndex = 0;
    aya.selectedCardIdForTurn = null;
    aya.askedQuestionsThisTurn = [];
    aya.readCheckedIndices = new Set();
    aya.guessesThisTurn = {};
    aya.guessDraft = "";
    aya.recapExpanded = false;
    aya.lastTurnResult = null;
    aya.skippedPlayerIds = new Set();
    aya.phase = "ACTOR_REVEAL";
    render();
  },
  ayaResetToSetup() {
    state.actYourAge.phase = "SETUP";
    render();
  },

  // ==================== HERD MENTALITY ====================
  hmSetPlayStyle(style) {
    state.herdMentality.playStyle = style;
    if (style === "OWN_DEVICE" && !state.herdMentality.hostNameInput.trim()) {
      state.herdMentality.hostNameInput = state.persisted.recentPlayers?.[0] ?? "";
    }
    render();
  },
  async hmOpenQrRoom() {
    const relayUrl = getEffectiveRoomRelayUrl();
    const hostName = (state.herdMentality.hostNameInput || "").trim();
    const pool = extractHerdMentalityQuestions(state.allPacks, state.herdMentality.selectedPackIds);
    if (!relayUrl || !hostName || pool.length < 1 || state.room.isConnecting) return;
    await hostCreateAndConnectRoom({ gameType: "herd_mentality", hostName, relayUrl });
  },
  hmSetPlayerInput(val) {
    state.herdMentality.playerNameInput = val;
    state.herdMentality.inputError = null;
  },
  hmAddPlayerFromInput() {
    const raw = state.herdMentality.playerNameInput.trim();
    if (!raw) {
      state.herdMentality.inputError = "Enter a player name first.";
      render();
      return;
    }
    actions.hmAddPlayer(raw, true);
  },
  hmAddPlayer(name, clearInput = false) {
    const clean = (name ?? "").trim();
    if (!clean) return;
    if (state.herdMentality.circlePlayers.some((p) => p.toLowerCase() === clean.toLowerCase())) {
      state.herdMentality.inputError = `${clean} is already in the herd.`;
      render();
      return;
    }
    if (state.herdMentality.circlePlayers.length >= 20) {
      state.herdMentality.inputError = "Maximum 20 players reached.";
      render();
      return;
    }
    state.herdMentality.circlePlayers = [...state.herdMentality.circlePlayers, clean];
    if (clearInput) state.herdMentality.playerNameInput = "";
    state.herdMentality.inputError = null;
    render();
  },
  hmLoadAllRecent() {
    state.herdMentality.circlePlayers = [...(state.persisted.recentPlayers ?? [])].slice(0, 20);
    state.herdMentality.inputError = null;
    render();
  },
  hmMovePlayer(index, delta) {
    const next = index + delta;
    if (next < 0 || next >= state.herdMentality.circlePlayers.length) return;
    const copy = [...state.herdMentality.circlePlayers];
    const [item] = copy.splice(index, 1);
    copy.splice(next, 0, item);
    state.herdMentality.circlePlayers = copy;
    render();
  },
  hmRemovePlayer(index) {
    const copy = [...state.herdMentality.circlePlayers];
    copy.splice(index, 1);
    state.herdMentality.circlePlayers = copy;
    render();
  },
  hmClearPlayers() {
    state.herdMentality.circlePlayers = [];
    render();
  },
  hmTogglePack(id) {
    if (state.herdMentality.selectedPackIds.has(id)) {
      state.herdMentality.selectedPackIds.delete(id);
    } else {
      state.herdMentality.selectedPackIds.add(id);
    }
    render();
  },
  hmGetOrderedQuestions() {
    const raw = extractHerdMentalityQuestions(state.allPacks, state.herdMentality.selectedPackIds);
    return orderByOldestDateBlocksShuffled({
      candidates: raw.map((q) => ({
        value: q,
        promptKey: `W:${q.id}`,
        addedAtMs: resolveItemAddedAtMs(q)
      })),
      playedKeys: state.persisted.playedKeys
    });
  },
  hmStartGame() {
    const hm = state.herdMentality;
    if (hm.circlePlayers.length < HERD_MIN_PLAYERS) return;
    const ordered = actions.hmGetOrderedQuestions();
    if (!ordered.length) {
      showToast("Select at least one Herd Mentality question pack.");
      return;
    }
    unlockRoomAudio();
    stopPinkCowMooTimer();
    recordRecentPlayers(hm.circlePlayers);

    const firstCard = ordered[0];
    recordPlayedKey(`W:${firstCard.id}`);
    hm.players = hm.circlePlayers.map((name, idx) => ({
      id: `hm_p_${idx}`,
      name,
      circleIndex: idx,
      cows: 0,
      roundsWon: 0,
      pinkCowPickups: 0
    }));
    hm.winTargetCows = HERD_DEFAULT_WIN_TARGET;
    hm.pinkCowHolderId = null;
    hm.deckQueue = ordered.slice(1);
    hm.roundNumber = 1;
    hm.currentCard = firstCard;
    hm.handoffIndex = 0;
    hm.submittedAnswersByPlayerId = {};
    hm.skippedPlayerIds = new Set();
    hm.answerDraft = "";
    hm.answerGroups = [];
    hm.selectedMergeGroupId = null;
    hm.lastRoundResult = null;
    hm.winnerPlayerId = null;
    hm.history = [];
    hm.phase = "PASS_HANDOFF";
    render();
  },
  hmOpenPassInput() {
    unlockRoomAudio();
    state.herdMentality.answerDraft = "";
    state.herdMentality.phase = "PASS_INPUT";
    render();
  },
  hmSetAnswerDraft(val) {
    state.herdMentality.answerDraft = val;
  },
  hmSubmitPassAnswer() {
    const hm = state.herdMentality;
    const active = hm.players[hm.handoffIndex];
    const clean = (hm.answerDraft || "").trim();
    if (!active || !clean) return;
    if (hm.skippedPlayerIds?.has?.(active.id)) hm.skippedPlayerIds.delete(active.id);
    hm.submittedAnswersByPlayerId = {
      ...hm.submittedAnswersByPlayerId,
      [active.id]: clean
    };
    hm.answerDraft = "";
    if (hm.handoffIndex + 1 < hm.players.length) {
      hm.handoffIndex += 1;
      hm.phase = "PASS_HANDOFF";
    } else {
      const submissions = hm.players
        .filter((p) => !hm.skippedPlayerIds?.has?.(p.id) && (hm.submittedAnswersByPlayerId[p.id] ?? "").trim())
        .map((p) => ({
          playerId: p.id,
          playerName: p.name,
          rawAnswer: hm.submittedAnswersByPlayerId[p.id] ?? ""
        }));
      hm.answerGroups = buildInitialHerdAnswerGroups(submissions);
      hm.selectedMergeGroupId = null;
      hm.phase = "REVIEW_ANSWERS";
    }
    render();
  },
  hmSkipPassPlayer() {
    const hm = state.herdMentality;
    const active = hm.players[hm.handoffIndex];
    if (!active) return;
    if (!hm.skippedPlayerIds) hm.skippedPlayerIds = new Set();
    hm.skippedPlayerIds.add(active.id);
    const nextMap = { ...hm.submittedAnswersByPlayerId };
    delete nextMap[active.id];
    hm.submittedAnswersByPlayerId = nextMap;
    hm.answerDraft = "";
    showToast(`Skipped ${active.name} for this round (immune to Pink Cow, back next round).`);
    if (hm.handoffIndex + 1 < hm.players.length) {
      hm.handoffIndex += 1;
      hm.phase = "PASS_HANDOFF";
    } else {
      const submissions = hm.players
        .filter((p) => !hm.skippedPlayerIds.has(p.id) && (hm.submittedAnswersByPlayerId[p.id] ?? "").trim())
        .map((p) => ({
          playerId: p.id,
          playerName: p.name,
          rawAnswer: hm.submittedAnswersByPlayerId[p.id] ?? ""
        }));
      hm.answerGroups = buildInitialHerdAnswerGroups(submissions);
      hm.selectedMergeGroupId = null;
      hm.phase = "REVIEW_ANSWERS";
    }
    render();
  },
  hmSelectMergeGroup(groupId) {
    const hm = state.herdMentality;
    if (!hm.selectedMergeGroupId) {
      hm.selectedMergeGroupId = groupId;
      render();
      return;
    }
    if (hm.selectedMergeGroupId === groupId) {
      hm.selectedMergeGroupId = null;
      render();
      return;
    }
    hm.answerGroups = mergeHerdGroups(hm.answerGroups, hm.selectedMergeGroupId, groupId);
    hm.selectedMergeGroupId = null;
    render();
  },
  hmSplitGroupMember(groupId, playerId) {
    const hm = state.herdMentality;
    hm.answerGroups = splitHerdMemberFromGroup(hm.answerGroups, groupId, playerId);
    hm.selectedMergeGroupId = null;
    render();
  },
  hmConfirmRound() {
    const hm = state.herdMentality;
    unlockRoomAudio();
    const res = evaluateHerdRound({
      groups: hm.answerGroups,
      currentPinkCowHolderId: hm.pinkCowHolderId,
      players: hm.players,
      winTargetCows: hm.winTargetCows
    });
    const winnerSet = new Set(res.cowWinnerIds);
    hm.players = hm.players.map((p) => ({
      ...p,
      cows: p.cows + (winnerSet.has(p.id) ? 1 : 0),
      roundsWon: p.roundsWon + (winnerSet.has(p.id) ? 1 : 0),
      pinkCowPickups: p.pinkCowPickups + (res.pinkCowChanged && p.id === res.pinkCowRecipientId ? 1 : 0)
    }));
    hm.pinkCowHolderId = res.nextPinkCowHolderId;
    hm.winTargetCows = res.nextWinTargetCows;
    hm.winnerPlayerId = res.winnerPlayerId;
    hm.lastRoundResult = {
      ...res,
      roundNumber: hm.roundNumber,
      winTargetAfter: res.nextWinTargetCows
    };
    hm.history = [...hm.history, hm.lastRoundResult];
    hm.phase = res.winnerPlayerId ? "GAME_OVER" : "ROUND_RESULTS";
    if (res.pinkCowChanged) {
      triggerPinkCowMooUi("pass");
    } else {
      if (state.persisted.roomConfig?.soundEnabled !== false) {
        if (res.winnerPlayerId) {
          playGameSting("game_over_fanfare");
        } else if (res.cowWinnerIds?.length > 0) {
          playGameSting("herd_win_round");
        }
      }
      render();
    }
  },
  hmNextRound() {
    const hm = state.herdMentality;
    if (hm.deckQueue.length === 0) {
      hm.deckQueue = actions.hmGetOrderedQuestions();
    }
    const nextCard = hm.deckQueue[0];
    hm.deckQueue = hm.deckQueue.slice(1);
    if (nextCard) recordPlayedKey(`W:${nextCard.id}`);
    hm.roundNumber += 1;
    hm.currentCard = nextCard;
    hm.handoffIndex = 0;
    hm.submittedAnswersByPlayerId = {};
    hm.skippedPlayerIds = new Set();
    hm.answerDraft = "";
    hm.answerGroups = [];
    hm.selectedMergeGroupId = null;
    hm.lastRoundResult = null;
    hm.phase = "PASS_HANDOFF";
    render();
  },
  hmSkipQuestion() {
    const hm = state.herdMentality;
    if (hm.deckQueue.length === 0) {
      hm.deckQueue = actions.hmGetOrderedQuestions();
    }
    const nextCard = hm.deckQueue[0];
    if (!nextCard) {
      showToast("No other question available in selected packs.");
      return;
    }
    hm.deckQueue = hm.deckQueue.slice(1);
    recordPlayedKey(`W:${nextCard.id}`);
    hm.currentCard = nextCard;
    hm.handoffIndex = 0;
    hm.submittedAnswersByPlayerId = {};
    hm.skippedPlayerIds = new Set();
    hm.answerDraft = "";
    hm.answerGroups = [];
    hm.selectedMergeGroupId = null;
    hm.lastRoundResult = null;
    hm.phase = "PASS_HANDOFF";
    showToast("Skipped question — cleared all answers for the new question.");
    render();
  },
  hmTriggerManualMoo() {
    unlockRoomAudio();
    triggerPinkCowMooUi("pass");
  },
  hmResetToSetup() {
    stopPinkCowMooTimer();
    state.herdMentality.phase = "SETUP";
    render();
  },

  // ==================== BLANK SLATE ====================
  bsSetPlayStyle(style) {
    state.blankSlate.playStyle = style;
    if (style === "OWN_DEVICE" && !state.blankSlate.hostNameInput.trim()) {
      state.blankSlate.hostNameInput = state.persisted.recentPlayers?.[0] ?? "";
    }
    render();
  },
  bsSetWinTarget(points) {
    if (!Number.isInteger(points) || points < 5) return;
    state.blankSlate.winTargetOption = points;
    render();
  },
  async bsOpenQrRoom() {
    const relayUrl = getEffectiveRoomRelayUrl();
    const hostName = (state.blankSlate.hostNameInput || "").trim();
    const pool = extractBlankSlateCues(state.allPacks, state.blankSlate.selectedPackIds);
    if (!relayUrl || !hostName || pool.length < 1 || state.room.isConnecting) return;
    await hostCreateAndConnectRoom({ gameType: "blank_slate", hostName, relayUrl });
  },
  bsSetPlayerInput(val) {
    state.blankSlate.playerNameInput = val;
    state.blankSlate.inputError = null;
  },
  bsAddPlayerFromInput() {
    const raw = state.blankSlate.playerNameInput.trim();
    if (!raw) {
      state.blankSlate.inputError = "Enter a player name first.";
      render();
      return;
    }
    actions.bsAddPlayer(raw, true);
  },
  bsAddPlayer(name, clearInput = false) {
    const clean = (name ?? "").trim();
    if (!clean) return;
    if (state.blankSlate.circlePlayers.some((p) => p.toLowerCase() === clean.toLowerCase())) {
      state.blankSlate.inputError = `${clean} is already in the circle.`;
      render();
      return;
    }
    if (state.blankSlate.circlePlayers.length >= 20) {
      state.blankSlate.inputError = "Maximum 20 players reached.";
      render();
      return;
    }
    state.blankSlate.circlePlayers = [...state.blankSlate.circlePlayers, clean];
    if (clearInput) state.blankSlate.playerNameInput = "";
    state.blankSlate.inputError = null;
    render();
  },
  bsLoadAllRecent() {
    state.blankSlate.circlePlayers = [...(state.persisted.recentPlayers ?? [])].slice(0, 20);
    state.blankSlate.inputError = null;
    render();
  },
  bsMovePlayer(index, delta) {
    const next = index + delta;
    if (next < 0 || next >= state.blankSlate.circlePlayers.length) return;
    const copy = [...state.blankSlate.circlePlayers];
    const [item] = copy.splice(index, 1);
    copy.splice(next, 0, item);
    state.blankSlate.circlePlayers = copy;
    render();
  },
  bsRemovePlayer(index) {
    const copy = [...state.blankSlate.circlePlayers];
    copy.splice(index, 1);
    state.blankSlate.circlePlayers = copy;
    render();
  },
  bsClearPlayers() {
    state.blankSlate.circlePlayers = [];
    render();
  },
  bsTogglePack(id) {
    if (state.blankSlate.selectedPackIds.has(id)) {
      state.blankSlate.selectedPackIds.delete(id);
    } else {
      state.blankSlate.selectedPackIds.add(id);
    }
    render();
  },
  bsGetOrderedCues() {
    const raw = extractBlankSlateCues(state.allPacks, state.blankSlate.selectedPackIds);
    return orderByOldestDateBlocksShuffled({
      candidates: raw.map((c) => ({
        value: c,
        promptKey: `W:${c.id}`,
        addedAtMs: resolveItemAddedAtMs(c)
      })),
      playedKeys: state.persisted.playedKeys
    });
  },
  bsStartGame() {
    const bs = state.blankSlate;
    if (bs.circlePlayers.length < BLANK_SLATE_MIN_PLAYERS) return;
    const ordered = actions.bsGetOrderedCues();
    if (!ordered.length) {
      showToast("Select at least one Blank Slate cue pack.");
      return;
    }
    unlockRoomAudio();
    recordRecentPlayers(bs.circlePlayers);

    const firstCard = ordered[0];
    recordPlayedKey(`W:${firstCard.id}`);
    bs.players = bs.circlePlayers.map((name, idx) => ({
      id: `bs_p_${idx}`,
      name,
      circleIndex: idx,
      score: 0,
      exactPairsCount: 0,
      crowdMatchesCount: 0
    }));
    bs.winTargetPoints = bs.winTargetOption || BLANK_SLATE_DEFAULT_WIN_TARGET;
    bs.deckQueue = ordered.slice(1);
    bs.roundNumber = 1;
    bs.currentCard = firstCard;
    bs.handoffIndex = 0;
    bs.submittedAnswersByPlayerId = {};
    bs.skippedPlayerIds = new Set();
    bs.answerDraft = "";
    bs.answerGroups = [];
    bs.selectedMergeGroupId = null;
    bs.lastRoundResult = null;
    bs.winnerPlayerId = null;
    bs.history = [];
    bs.phase = "PASS_HANDOFF";
    render();
  },
  bsOpenPassInput() {
    unlockRoomAudio();
    state.blankSlate.answerDraft = "";
    state.blankSlate.phase = "PASS_INPUT";
    render();
  },
  bsSetAnswerDraft(val) {
    state.blankSlate.answerDraft = val;
  },
  bsSubmitPassAnswer() {
    const bs = state.blankSlate;
    const active = bs.players[bs.handoffIndex];
    const cuePrompt = bs.currentCard?.cue ?? "";
    const err = getBlankSlateAnswerValidationError(bs.answerDraft, cuePrompt);
    if (!active || err) return;
    if (bs.skippedPlayerIds?.has?.(active.id)) bs.skippedPlayerIds.delete(active.id);
    const clean = (bs.answerDraft || "").trim();
    bs.submittedAnswersByPlayerId = {
      ...bs.submittedAnswersByPlayerId,
      [active.id]: clean
    };
    bs.answerDraft = "";
    if (bs.handoffIndex + 1 < bs.players.length) {
      bs.handoffIndex += 1;
      bs.phase = "PASS_HANDOFF";
    } else {
      const submissions = bs.players
        .filter((p) => !bs.skippedPlayerIds?.has?.(p.id) && (bs.submittedAnswersByPlayerId[p.id] ?? "").trim())
        .map((p) => ({
          playerId: p.id,
          playerName: p.name,
          rawAnswer: bs.submittedAnswersByPlayerId[p.id] ?? ""
        }));
      bs.answerGroups = buildInitialBlankSlateGroups(submissions);
      bs.selectedMergeGroupId = null;
      bs.phase = "REVIEW_ANSWERS";
    }
    render();
  },
  bsSkipPassPlayer() {
    const bs = state.blankSlate;
    const active = bs.players[bs.handoffIndex];
    if (!active) return;
    if (!bs.skippedPlayerIds) bs.skippedPlayerIds = new Set();
    bs.skippedPlayerIds.add(active.id);
    const nextMap = { ...bs.submittedAnswersByPlayerId };
    delete nextMap[active.id];
    bs.submittedAnswersByPlayerId = nextMap;
    bs.answerDraft = "";
    showToast(`Skipped ${active.name} for this round (back next round).`);
    if (bs.handoffIndex + 1 < bs.players.length) {
      bs.handoffIndex += 1;
      bs.phase = "PASS_HANDOFF";
    } else {
      const submissions = bs.players
        .filter((p) => !bs.skippedPlayerIds.has(p.id) && (bs.submittedAnswersByPlayerId[p.id] ?? "").trim())
        .map((p) => ({
          playerId: p.id,
          playerName: p.name,
          rawAnswer: bs.submittedAnswersByPlayerId[p.id] ?? ""
        }));
      bs.answerGroups = buildInitialBlankSlateGroups(submissions);
      bs.selectedMergeGroupId = null;
      bs.phase = "REVIEW_ANSWERS";
    }
    render();
  },
  bsSelectMergeGroup(groupId) {
    const bs = state.blankSlate;
    if (!bs.selectedMergeGroupId) {
      bs.selectedMergeGroupId = groupId;
      render();
      return;
    }
    if (bs.selectedMergeGroupId === groupId) {
      bs.selectedMergeGroupId = null;
      render();
      return;
    }
    bs.answerGroups = mergeBlankSlateGroups(bs.answerGroups, bs.selectedMergeGroupId, groupId);
    bs.selectedMergeGroupId = null;
    render();
  },
  bsSplitGroupMember(groupId, playerId) {
    const bs = state.blankSlate;
    bs.answerGroups = splitBlankSlateMemberFromGroup(bs.answerGroups, groupId, playerId);
    bs.selectedMergeGroupId = null;
    render();
  },
  bsConfirmRound() {
    const bs = state.blankSlate;
    unlockRoomAudio();
    const res = evaluateBlankSlateRound({
      groups: bs.answerGroups,
      players: bs.players,
      winTargetPoints: bs.winTargetPoints
    });
    bs.players = bs.players.map((p) => {
      const pts = res.playerPointsAwarded[p.id] ?? 0;
      return {
        ...p,
        score: p.score + pts,
        exactPairsCount: p.exactPairsCount + (pts === 3 ? 1 : 0),
        crowdMatchesCount: p.crowdMatchesCount + (pts === 1 ? 1 : 0)
      };
    });
    bs.winTargetPoints = res.nextWinTargetPoints;
    bs.winnerPlayerId = res.winnerPlayerId;
    bs.lastRoundResult = {
      ...res,
      roundNumber: bs.roundNumber,
      winTargetAfter: res.nextWinTargetPoints
    };
    bs.history = [...bs.history, bs.lastRoundResult];
    bs.phase = res.winnerPlayerId ? "GAME_OVER" : "ROUND_RESULTS";
    if (state.persisted.roomConfig?.soundEnabled !== false) {
      if (res.winnerPlayerId) {
        playGameSting("game_over_fanfare");
      } else if (bs.answerGroups.some((g) => (g.members?.length ?? 0) === 2)) {
        playGameSting("blank_slate_pair");
      } else if (bs.answerGroups.some((g) => (g.members?.length ?? 0) >= 3)) {
        playGameSting("blank_slate_match");
      } else {
        playGameSting("blank_slate_miss");
      }
    }
    render();
  },
  bsNextRound() {
    const bs = state.blankSlate;
    if (bs.deckQueue.length === 0) {
      bs.deckQueue = actions.bsGetOrderedCues();
    }
    const nextCard = bs.deckQueue[0];
    bs.deckQueue = bs.deckQueue.slice(1);
    if (nextCard) recordPlayedKey(`W:${nextCard.id}`);
    bs.roundNumber += 1;
    bs.currentCard = nextCard;
    bs.handoffIndex = 0;
    bs.submittedAnswersByPlayerId = {};
    bs.skippedPlayerIds = new Set();
    bs.answerDraft = "";
    bs.answerGroups = [];
    bs.selectedMergeGroupId = null;
    bs.lastRoundResult = null;
    bs.phase = "PASS_HANDOFF";
    render();
  },
  bsSkipCue() {
    const bs = state.blankSlate;
    if (bs.deckQueue.length === 0) {
      bs.deckQueue = actions.bsGetOrderedCues();
    }
    const nextCard = bs.deckQueue[0];
    if (!nextCard) {
      showToast("No other cue available in selected packs.");
      return;
    }
    bs.deckQueue = bs.deckQueue.slice(1);
    recordPlayedKey(`W:${nextCard.id}`);
    bs.currentCard = nextCard;
    bs.handoffIndex = 0;
    bs.submittedAnswersByPlayerId = {};
    bs.skippedPlayerIds = new Set();
    bs.answerDraft = "";
    bs.answerGroups = [];
    bs.selectedMergeGroupId = null;
    bs.lastRoundResult = null;
    bs.phase = "PASS_HANDOFF";
    showToast("Skipped cue — cleared all words for the new cue.");
    render();
  },
  bsResetToSetup() {
    state.blankSlate.phase = "SETUP";
    render();
  },

  // ==================== ONE NIGHT ULTIMATE WEREWOLF ====================
  onuwSetPlayerInput(val) {
    state.werewolf.playerNameInput = val;
    state.werewolf.inputError = null;
  },
  onuwAddPlayerFromInput() {
    const raw = state.werewolf.playerNameInput.trim();
    if (!raw) {
      state.werewolf.inputError = "Enter a player name first.";
      render();
      return;
    }
    actions.onuwAddPlayer(raw, true);
  },
  onuwAddPlayer(name, clearInput = false) {
    const onuw = state.werewolf;
    const clean = (name ?? "").trim();
    if (!clean) return;
    if (onuw.circlePlayers.length >= MAX_WEREWOLF_PLAYERS) {
      onuw.inputError = `Maximum ${MAX_WEREWOLF_PLAYERS} players allowed.`;
      render();
      return;
    }
    if (onuw.circlePlayers.some((p) => p.toLowerCase() === clean.toLowerCase())) {
      onuw.inputError = `${clean} is already in the circle.`;
      render();
      return;
    }
    onuw.circlePlayers = [...onuw.circlePlayers, clean];
    if (clearInput) onuw.playerNameInput = "";
    onuw.inputError = null;
    if (!onuw.hasCustomDeck) {
      onuw.deckCounts = recommendedWerewolfCounts(onuw.circlePlayers.length);
    }
    render();
  },
  onuwLoadAllRecent() {
    const onuw = state.werewolf;
    const recent = (state.persisted.recentPlayers ?? []).slice(0, MAX_WEREWOLF_PLAYERS);
    onuw.circlePlayers = [...recent];
    onuw.inputError = null;
    if (!onuw.hasCustomDeck) {
      onuw.deckCounts = recommendedWerewolfCounts(recent.length);
    }
    render();
  },
  onuwMovePlayer(index, delta) {
    const onuw = state.werewolf;
    const next = index + delta;
    if (next < 0 || next >= onuw.circlePlayers.length) return;
    const copy = [...onuw.circlePlayers];
    const [item] = copy.splice(index, 1);
    copy.splice(next, 0, item);
    onuw.circlePlayers = copy;
    render();
  },
  onuwRemovePlayer(index) {
    const onuw = state.werewolf;
    const copy = [...onuw.circlePlayers];
    copy.splice(index, 1);
    onuw.circlePlayers = copy;
    onuw.inputError = null;
    if (!onuw.hasCustomDeck) {
      onuw.deckCounts = recommendedWerewolfCounts(copy.length);
    }
    render();
  },
  onuwClearPlayers() {
    const onuw = state.werewolf;
    onuw.circlePlayers = [];
    onuw.hasCustomDeck = false;
    onuw.deckCounts = recommendedWerewolfCounts(MIN_WEREWOLF_PLAYERS);
    onuw.inputError = null;
    render();
  },
  onuwApplyPreset() {
    const onuw = state.werewolf;
    onuw.deckCounts = recommendedWerewolfCounts(onuw.circlePlayers.length);
    onuw.hasCustomDeck = false;
    render();
  },
  onuwAdjustRole(roleId, delta) {
    const onuw = state.werewolf;
    const role = Object.values(WerewolfRole).find((r) => r.id === roleId);
    if (!role) return;
    const current = Number(onuw.deckCounts?.[roleId] ?? 0);
    const next = Math.max(0, Math.min(role.maxCards, current + delta));
    onuw.deckCounts = { ...onuw.deckCounts, [roleId]: next };
    onuw.hasCustomDeck = true;
    render();
  },
  onuwToggleRole(roleId) {
    const onuw = state.werewolf;
    const current = Number(onuw.deckCounts?.[roleId] ?? 0);
    onuw.deckCounts = { ...onuw.deckCounts, [roleId]: current > 0 ? 0 : 1 };
    onuw.hasCustomDeck = true;
    render();
  },
  onuwSetCueSeconds(seconds) {
    state.werewolf.cuePauseSeconds = seconds;
    render();
  },
  onuwSetDaySeconds(seconds) {
    state.werewolf.dayDiscussionSecondsOption = seconds;
    render();
  },
  onuwToggleMute() {
    const next = !state.werewolf.isMuted;
    state.werewolf.isMuted = next;
    if (next) {
      stopWerewolfSpeech();
      state.werewolf.isSpeakingCue = false;
    } else {
      unlockWerewolfAudio();
    }
    render();
  },
  onuwSetPreferredVoiceURI(voiceURI) {
    const clean = String(voiceURI || "").trim();
    state.werewolf.preferredVoiceURI = clean;
    state.werewolf.voiceTestState = "idle";
    state.werewolf.voiceTestMessage = "";
    unlockWerewolfAudio();
    state.persisted.werewolfVoiceConfig = {
      ...state.persisted.werewolfVoiceConfig,
      preferredVoiceURI: clean
    };
    persist();
    render();
  },
  onuwToggleAdvancedVoice() {
    state.werewolf.showAdvancedVoice = !state.werewolf.showAdvancedVoice;
    render();
  },
  async onuwTestSystemVoice() {
    const onuw = state.werewolf;
    onuw.isMuted = false;
    onuw.voiceTestState = "testing";
    onuw.voiceTestMessage = "";
    render();
    const res = await testWerewolfSystemVoice(onuw.preferredVoiceURI, (engineState) => {
      onuw.voiceEngineState = engineState;
    });
    onuw.voiceTestState = res.ok ? "ok" : "error";
    onuw.voiceTestMessage = res.message;
    render();
  },
  onuwToggleGeminiVoice() {
    const onuw = state.werewolf;
    const next = !onuw.geminiVoiceEnabled;
    onuw.geminiVoiceEnabled = next;
    onuw.voiceTestState = "idle";
    onuw.voiceTestMessage = "";
    onuw.voiceEngineState = next && String(onuw.geminiApiKey || "").trim() ? "CHARON" : "NATURAL";
    state.persisted.werewolfVoiceConfig = {
      ...state.persisted.werewolfVoiceConfig,
      geminiVoiceEnabled: next
    };
    persist();
    render();
  },
  onuwSetGeminiApiKey(value) {
    const prevKey = String(state.werewolf.geminiApiKey || "").trim();
    const hadMessage = Boolean(state.werewolf.voiceTestMessage);
    const clean = String(value || "").trim();
    state.werewolf.geminiApiKey = clean;
    state.werewolf.voiceTestState = "idle";
    state.werewolf.voiceTestMessage = "";
    state.werewolf.voiceEngineState =
      state.werewolf.geminiVoiceEnabled && clean ? "CHARON" : "NATURAL";
    clearVoiceRuntimeState();
    state.persisted.werewolfVoiceConfig = {
      ...state.persisted.werewolfVoiceConfig,
      geminiApiKey: clean
    };
    persist();
    if (Boolean(prevKey) !== Boolean(clean) || hadMessage) {
      render();
    }
  },
  onuwToggleShowGeminiKey() {
    state.werewolf.showGeminiKey = !state.werewolf.showGeminiKey;
    render();
  },
  onuwClearGeminiApiKey() {
    stopWerewolfSpeech();
    clearVoiceRuntimeState();
    state.werewolf.geminiApiKey = "";
    state.werewolf.showGeminiKey = false;
    state.werewolf.voiceTestState = "idle";
    state.werewolf.voiceTestMessage = "";
    state.werewolf.voiceEngineState = "NATURAL";
    state.persisted.werewolfVoiceConfig = {
      ...state.persisted.werewolfVoiceConfig,
      geminiApiKey: ""
    };
    persist();
    render();
  },
  async onuwTestGeminiVoice() {
    const onuw = state.werewolf;
    onuw.voiceTestState = "testing";
    onuw.voiceTestMessage = "";
    render();
    const res = await testWerewolfCharonVoice(onuw.geminiApiKey, (engineState) => {
      onuw.voiceEngineState = engineState;
    });
    onuw.voiceTestState = res.ok ? "ok" : "error";
    onuw.voiceTestMessage = res.message;
    render();
  },
  onuwStartGame() {
    const onuw = state.werewolf;
    const err = validateWerewolfSetup(onuw.circlePlayers.length, onuw.deckCounts);
    if (err) {
      showToast(err);
      return;
    }
    unlockWerewolfAudio();
    stopWerewolfNightTimer();
    stopWerewolfDayTimer();
    stopWerewolfSpeech();
    recordRecentPlayers(onuw.circlePlayers);

    const deal = dealWerewolfGame(onuw.circlePlayers, onuw.deckCounts);
    onuw.phase = "ROLE_REVEAL_HANDOFF";
    onuw.players = deal.players;
    onuw.centerCards = deal.centerCards;
    onuw.startingDeckCounts = { ...onuw.deckCounts };
    onuw.nightQueue = getCanonicalWerewolfNightQueue(onuw.deckCounts);
    onuw.nightStage = "PASS_ONE_ACTIONS";
    onuw.nightPassPlayerIndex = 0;
    onuw.isSpeakingCue = false;
    onuw.cuePauseRemainingSeconds = 0;
    onuw.activeCueCaption = "";
    onuw.revealPlayerIndex = 0;
    onuw.loneWolfCenterIndex = null;
    onuw.seerRevealedPlayerId = null;
    onuw.seerRevealedCenterIndices = [];
    onuw.robberTargetPlayerId = null;
    onuw.robberNewRole = null;
    onuw.robberSkippedSwap = false;
    onuw.troublemakerSelectedIds = [];
    onuw.troublemakerConfirmed = false;
    onuw.troublemakerSkippedSwap = false;
    onuw.drunkSwappedCenterIndex = null;
    onuw.decoyTappedIndices = [];
    onuw.dayTotalSeconds = onuw.dayDiscussionSecondsOption;
    onuw.dayRemainingSeconds = onuw.dayDiscussionSecondsOption;
    onuw.isDayTimerRunning = false;
    onuw.voterIndex = 0;
    onuw.selectedVoteTargetId = null;
    onuw.votesByVoterId = {};
    onuw.resultSummary = null;
    render();
    prewarmWerewolfVoiceForRound(onuw.players);
  },
  onuwRevealActiveRole() {
    if (state.werewolf.phase !== "ROLE_REVEAL_HANDOFF") return;
    state.werewolf.phase = "ROLE_REVEAL_CARD";
    render();
  },
  onuwConfirmRoleAndPass() {
    const onuw = state.werewolf;
    if (onuw.phase !== "ROLE_REVEAL_CARD") return;
    if (onuw.revealPlayerIndex + 1 < onuw.players.length) {
      onuw.revealPlayerIndex += 1;
      onuw.phase = "ROLE_REVEAL_HANDOFF";
    } else {
      onuw.phase = "NIGHT_READY";
    }
    render();
  },
  onuwSkipRevealPlayer() {
    const onuw = state.werewolf;
    const player = onuw.players[onuw.revealPlayerIndex];
    if (!player) return;
    showToast(`Skipped ${player.name}'s peek (still in game).`);
    if (onuw.revealPlayerIndex + 1 < onuw.players.length) {
      onuw.revealPlayerIndex += 1;
      onuw.phase = "ROLE_REVEAL_HANDOFF";
    } else {
      onuw.phase = "NIGHT_READY";
    }
    render();
  },
  onuwBeginNight() {
    const onuw = state.werewolf;
    unlockWerewolfAudio();
    stopWerewolfNightTimer();
    stopWerewolfDayTimer();
    prewarmWerewolfVoiceForRound(onuw.players);
    runWerewolfCueAndPause(
      "NIGHT_INTRO_PAUSE",
      ONUW_CUE_NIGHT_INTRO,
      ONUW_CUE_NIGHT_INTRO,
      onuw.cuePauseSeconds,
      () => startWerewolfNightPass("PASS_ONE_ACTIONS", 0),
      "night"
    );
  },
  onuwSkipCuePause() {
    const cont = werewolfPendingCueContinuation;
    if (!cont) return;
    unlockWerewolfAudio();
    stopWerewolfNightTimer();
    stopWerewolfSpeech();
    state.werewolf.isSpeakingCue = false;
    state.werewolf.cuePauseRemainingSeconds = 0;
    cont();
  },
  onuwOpenNightTurn() {
    const onuw = state.werewolf;
    if (onuw.phase !== "NIGHT_PASS_HANDOFF") return;
    unlockWerewolfAudio();
    stopWerewolfSpeech();
    onuw.phase = "NIGHT_PASS_TURN";
    onuw.decoyTappedIndices = [];
    render();
  },
  onuwConfirmNightTurnAndPass() {
    const onuw = state.werewolf;
    if (onuw.phase !== "NIGHT_PASS_TURN") return;
    unlockWerewolfAudio();

    const nextIdx = onuw.nightPassPlayerIndex + 1;
    if (nextIdx < onuw.players.length) {
      startWerewolfNightPass(onuw.nightStage, nextIdx);
      return;
    }

    if (onuw.nightStage === "PASS_ONE_ACTIONS") {
      const resolved = resolveCanonicalNightSwaps({
        players: onuw.players,
        centerCards: onuw.centerCards,
        robberTargetPlayerId: onuw.robberTargetPlayerId,
        troublemakerSelectedIds: onuw.troublemakerSelectedIds,
        drunkCenterIndex: onuw.drunkSwappedCenterIndex
      });
      onuw.players = resolved.players;
      onuw.centerCards = resolved.centerCards;

      const hasInsomniac = (onuw.startingDeckCounts?.[WerewolfRole.INSOMNIAC.id] ?? 0) > 0;
      if (hasInsomniac) {
        runWerewolfCueAndPause(
          "NIGHT_MORNING_INTRO",
          ONUW_CUE_MORNING_INTRO,
          ONUW_CUE_MORNING_INTRO,
          onuw.cuePauseSeconds,
          () => startWerewolfNightPass("MORNING_CHECK", 0),
          "morning"
        );
        return;
      }
    }

    runWerewolfCueAndPause(
      "NIGHT_DAWN_PAUSE",
      ONUW_CUE_DAWN_WAKE,
      ONUW_CUE_DAWN_WAKE,
      onuw.cuePauseSeconds,
      () => enterWerewolfDayFromNight(),
      "dawn"
    );
  },
  onuwSkipNightTurnPlayer() {
    const onuw = state.werewolf;
    if (onuw.phase !== "NIGHT_PASS_HANDOFF" && onuw.phase !== "NIGHT_PASS_TURN") return;
    const player = onuw.players[onuw.nightPassPlayerIndex];
    if (player) showToast(`Skipped ${player.name}'s night turn (still in game).`);
    onuw.phase = "NIGHT_PASS_TURN";
    actions.onuwConfirmNightTurnAndPass();
  },
  onuwToggleDecoySeal(sealIndex) {
    const onuw = state.werewolf;
    if (onuw.phase !== "NIGHT_PASS_TURN" || onuw.nightStage !== "PASS_ONE_ACTIONS") return;
    if (sealIndex < 0 || sealIndex > 2) return;
    const current = onuw.decoyTappedIndices ?? [];
    if (current.includes(sealIndex)) {
      onuw.decoyTappedIndices = current.filter((i) => i !== sealIndex);
    } else if (current.length < 2) {
      onuw.decoyTappedIndices = [...current, sealIndex];
    }
    render();
  },
  onuwLoneWolfPeekCenter(centerIndex) {
    const onuw = state.werewolf;
    const active = onuw.players[onuw.nightPassPlayerIndex];
    if (
      onuw.phase !== "NIGHT_PASS_TURN" ||
      onuw.nightStage !== "PASS_ONE_ACTIONS" ||
      active?.initialRole.id !== WerewolfRole.WEREWOLF.id
    ) {
      return;
    }
    if (onuw.loneWolfCenterIndex !== null || centerIndex < 0 || centerIndex >= onuw.centerCards.length) return;
    const wolvesCount = onuw.players.filter((p) => p.initialRole.id === WerewolfRole.WEREWOLF.id).length;
    if (wolvesCount !== 1) return;
    onuw.loneWolfCenterIndex = centerIndex;
    render();
  },
  onuwSeerInspectPlayer(targetId) {
    const onuw = state.werewolf;
    const active = onuw.players[onuw.nightPassPlayerIndex];
    if (
      onuw.phase !== "NIGHT_PASS_TURN" ||
      onuw.nightStage !== "PASS_ONE_ACTIONS" ||
      active?.initialRole.id !== WerewolfRole.SEER.id
    ) {
      return;
    }
    if (onuw.seerRevealedPlayerId || onuw.seerRevealedCenterIndices.length > 0) return;
    const target = onuw.players.find((p) => p.id === targetId && p.id !== active.id);
    if (!target) return;
    onuw.seerRevealedPlayerId = target.id;
    render();
  },
  onuwSeerInspectCenter(centerIndex) {
    const onuw = state.werewolf;
    const active = onuw.players[onuw.nightPassPlayerIndex];
    if (
      onuw.phase !== "NIGHT_PASS_TURN" ||
      onuw.nightStage !== "PASS_ONE_ACTIONS" ||
      active?.initialRole.id !== WerewolfRole.SEER.id
    ) {
      return;
    }
    if (onuw.seerRevealedPlayerId || onuw.seerRevealedCenterIndices.length >= 2) return;
    if (centerIndex < 0 || centerIndex >= onuw.centerCards.length || onuw.seerRevealedCenterIndices.includes(centerIndex)) {
      return;
    }
    onuw.seerRevealedCenterIndices = [...onuw.seerRevealedCenterIndices, centerIndex];
    render();
  },
  onuwRobberSwapPlayer(targetId) {
    const onuw = state.werewolf;
    const active = onuw.players[onuw.nightPassPlayerIndex];
    if (
      onuw.phase !== "NIGHT_PASS_TURN" ||
      onuw.nightStage !== "PASS_ONE_ACTIONS" ||
      active?.initialRole.id !== WerewolfRole.ROBBER.id
    ) {
      return;
    }
    if (onuw.robberTargetPlayerId || onuw.robberSkippedSwap) return;
    const target = onuw.players.find((p) => p.id === targetId && p.id !== active.id);
    if (!target) return;
    onuw.robberTargetPlayerId = target.id;
    onuw.robberNewRole = target.initialRole;
    render();
  },
  onuwRobberSkipSwap() {
    const onuw = state.werewolf;
    const active = onuw.players[onuw.nightPassPlayerIndex];
    if (
      onuw.phase !== "NIGHT_PASS_TURN" ||
      active?.initialRole.id !== WerewolfRole.ROBBER.id ||
      onuw.robberTargetPlayerId
    ) {
      return;
    }
    onuw.robberSkippedSwap = true;
    render();
  },
  onuwTroublemakerTogglePlayer(targetId) {
    const onuw = state.werewolf;
    const active = onuw.players[onuw.nightPassPlayerIndex];
    if (
      onuw.phase !== "NIGHT_PASS_TURN" ||
      onuw.nightStage !== "PASS_ONE_ACTIONS" ||
      active?.initialRole.id !== WerewolfRole.TROUBLEMAKER.id
    ) {
      return;
    }
    if (onuw.troublemakerConfirmed || onuw.troublemakerSkippedSwap || active.id === targetId) return;
    if (onuw.troublemakerSelectedIds.includes(targetId)) {
      onuw.troublemakerSelectedIds = onuw.troublemakerSelectedIds.filter((id) => id !== targetId);
    } else if (onuw.troublemakerSelectedIds.length < 2) {
      onuw.troublemakerSelectedIds = [...onuw.troublemakerSelectedIds, targetId];
    }
    render();
  },
  onuwTroublemakerConfirm() {
    const onuw = state.werewolf;
    const active = onuw.players[onuw.nightPassPlayerIndex];
    if (
      onuw.phase !== "NIGHT_PASS_TURN" ||
      onuw.nightStage !== "PASS_ONE_ACTIONS" ||
      active?.initialRole.id !== WerewolfRole.TROUBLEMAKER.id
    ) {
      return;
    }
    if (onuw.troublemakerConfirmed || onuw.troublemakerSelectedIds.length !== 2) return;
    onuw.troublemakerConfirmed = true;
    render();
  },
  onuwTroublemakerSkipSwap() {
    const onuw = state.werewolf;
    const active = onuw.players[onuw.nightPassPlayerIndex];
    if (
      onuw.phase !== "NIGHT_PASS_TURN" ||
      active?.initialRole.id !== WerewolfRole.TROUBLEMAKER.id ||
      onuw.troublemakerConfirmed
    ) {
      return;
    }
    onuw.troublemakerSelectedIds = [];
    onuw.troublemakerSkippedSwap = true;
    render();
  },
  onuwDrunkSwapCenter(centerIndex) {
    const onuw = state.werewolf;
    const active = onuw.players[onuw.nightPassPlayerIndex];
    if (
      onuw.phase !== "NIGHT_PASS_TURN" ||
      onuw.nightStage !== "PASS_ONE_ACTIONS" ||
      active?.initialRole.id !== WerewolfRole.DRUNK.id
    ) {
      return;
    }
    if (onuw.drunkSwappedCenterIndex !== null || centerIndex < 0 || centerIndex >= onuw.centerCards.length) return;
    onuw.drunkSwappedCenterIndex = centerIndex;
    render();
  },
  onuwToggleDayTimer() {
    const onuw = state.werewolf;
    if (onuw.dayTotalSeconds <= 0) return;
    if (onuw.isDayTimerRunning) {
      stopWerewolfDayTimer();
      render();
      return;
    }
    if (onuw.dayRemainingSeconds <= 0) {
      onuw.dayRemainingSeconds = onuw.dayTotalSeconds;
    }
    startWerewolfDayTimerInterval();
    render();
  },
  onuwResetDayTimer() {
    stopWerewolfDayTimer();
    state.werewolf.dayRemainingSeconds = state.werewolf.dayTotalSeconds;
    render();
  },
  onuwBeginVoting() {
    unlockWerewolfAudio();
    stopWerewolfDayTimer();
    const onuw = state.werewolf;
    onuw.phase = "VOTE_HANDOFF";
    onuw.voterIndex = 0;
    onuw.selectedVoteTargetId = null;
    onuw.votesByVoterId = {};
    render();
    speakWerewolf(ONUW_CUE_VOTE_START, "vote");
  },
  onuwOpenBallot() {
    if (state.werewolf.phase !== "VOTE_HANDOFF") return;
    stopWerewolfSpeech();
    state.werewolf.phase = "VOTE_PICK";
    state.werewolf.selectedVoteTargetId = null;
    render();
  },
  onuwSelectVoteTarget(targetId) {
    const onuw = state.werewolf;
    const voter = onuw.players[onuw.voterIndex];
    if (!voter || voter.id === targetId) return;
    onuw.selectedVoteTargetId = targetId;
    render();
  },
  onuwLockVote() {
    const onuw = state.werewolf;
    const voter = onuw.players[onuw.voterIndex];
    const targetId = onuw.selectedVoteTargetId;
    if (!voter || !targetId || targetId === voter.id) return;
    onuw.votesByVoterId = { ...onuw.votesByVoterId, [voter.id]: targetId };
    onuw.selectedVoteTargetId = null;
    if (onuw.voterIndex + 1 < onuw.players.length) {
      onuw.voterIndex += 1;
      onuw.phase = "VOTE_HANDOFF";
    } else {
      onuw.resultSummary = evaluateWerewolfGameResult(onuw.players, onuw.votesByVoterId);
      onuw.phase = "RESULTS";
    }
    render();
  },
  onuwSkipVoter() {
    const onuw = state.werewolf;
    const voter = onuw.players[onuw.voterIndex];
    if (!voter) return;
    const nextVotes = { ...onuw.votesByVoterId };
    delete nextVotes[voter.id];
    onuw.votesByVoterId = nextVotes;
    onuw.selectedVoteTargetId = null;
    showToast(`Skipped ${voter.name}'s vote (still in game).`);
    if (onuw.voterIndex + 1 < onuw.players.length) {
      onuw.voterIndex += 1;
      onuw.phase = "VOTE_HANDOFF";
    } else {
      onuw.resultSummary = evaluateWerewolfGameResult(onuw.players, onuw.votesByVoterId);
      onuw.phase = "RESULTS";
    }
    render();
  },
  onuwResetToSetup() {
    stopWerewolfNightTimer();
    stopWerewolfDayTimer();
    stopWerewolfSpeech();
    state.werewolf.phase = "SETUP";
    state.werewolf.isSpeakingCue = false;
    state.werewolf.cuePauseRemainingSeconds = 0;
    render();
  },

  // ==================== PACKS & GITHUB SYNC ====================
  packsSetFilterTarget(target) {
    state.packsFilterTarget = target;
    if (target === "ACT_YOUR_AGE" || target === "HERD_MENTALITY" || target === "BLANK_SLATE") {
      state.packsFilterMode = "ALL";
    }
    render();
  },
  packsToggleFilterMode(mode) {
    state.packsFilterMode = state.packsFilterMode === mode ? "ALL" : mode;
    render();
  },
  packsResetPlayedHistory() {
    state.persisted.playedKeys = [];
    persist();
    render();
    showToast("Played word history cleared.");
  },
  packsToggleAutoSync() {
    state.persisted.syncConfig.autoSync = !state.persisted.syncConfig.autoSync;
    persist();
    render();
  },
  async packsSaveSyncSourceAndSync(rawUrl) {
    if (rawUrl) resolveGitHubCatalogUrl(rawUrl); // validates before saving
    state.persisted.syncConfig.customUrl = rawUrl;
    persist();
    render();
    await actions.packsSyncNow(true);
  },
  async packsSyncNow(showFeedback = false) {
    if (state.syncStatus.type === "syncing") return;
    state.syncStatus = {
      type: "syncing",
      addedItems: 0,
      updatedPacks: 0,
      message: "Syncing weekly packs from GitHub..."
    };
    if (state.route === "packs") render();
    try {
      const result = await fetchAndSyncGitHubCatalog({
        customUrl: state.persisted.syncConfig?.customUrl ?? "",
        builtInPacks: BUILT_IN_PACKS,
        existingOverlays: state.persisted.packOverlays,
        playedKeys: state.persisted.playedKeys
      });
      state.persisted.packOverlays = result.nextOverlays;
      if (result.purgedPlayedKeys?.length) {
        const purgedSet = new Set(result.purgedPlayedKeys);
        state.persisted.playedKeys = (state.persisted.playedKeys ?? []).filter(
          (k) => !purgedSet.has(k)
        );
      }
      state.persisted.syncConfig = {
        ...state.persisted.syncConfig,
        lastSyncedAt: result.syncedAt,
        catalogVersion: result.catalogVersion ?? state.persisted.syncConfig.catalogVersion,
        lastAddedCount: result.addedCount,
        lastUpdatedPacksCount: result.updatedPacksCount,
        lastSourceUsed: result.sourceUsed
      };
      syncPackSelections();
      persist();
      if (result.addedCount > 0 || result.purgedCount > 0) {
        const packWord = result.updatedPacksCount === 1 ? "pack" : "packs";
        const msg =
          result.addedCount > 0 && result.purgedCount > 0
            ? `Added ${result.addedCount} new prompts & cleaned up ${result.purgedCount} retired prompts!`
            : result.addedCount > 0
              ? `Added ${result.addedCount} new prompts across ${result.updatedPacksCount} ${packWord}!`
              : `Cleaned up ${result.purgedCount} retired ${result.purgedCount === 1 ? "prompt" : "prompts"}.`;
        state.syncStatus = {
          type: "synced",
          addedItems: result.addedCount,
          updatedPacks: result.updatedPacksCount,
          message: msg
        };
        if (showFeedback) showToast(msg);
      } else {
        state.syncStatus = {
          type: "uptodate",
          addedItems: 0,
          updatedPacks: 0,
          message: "All packs are up to date."
        };
        if (showFeedback) showToast("All packs are up to date.");
      }
      render();
    } catch (err) {
      const msg = err?.message || "Unable to sync from GitHub right now.";
      state.syncStatus = { type: "error", addedItems: 0, updatedPacks: 0, message: msg };
      if (showFeedback) showToast(msg);
      if (state.route === "packs") render();
    }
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

  // ==================== OWN-DEVICE QR ROOMS ====================
  roomOpenRelaySettings() {
    showRoomRelaySettingsModal(state, actions);
  },
  roomSaveConfig(relayUrl, guestBaseUrl) {
    const cleanRelay = normalizeRelayHttpUrl(relayUrl) || DEFAULT_ROOM_RELAY_URL;
    const cleanBase = String(guestBaseUrl || "").trim();
    state.persisted.roomConfig = {
      ...state.persisted.roomConfig,
      relayUrl: cleanRelay,
      guestBaseUrl: cleanBase
    };
    state.room.overrideRelayUrl = "";
    persist();
    render();
    showToast("Room relay settings saved.");
  },
  roomToggleSound() {
    const next = state.persisted.roomConfig?.soundEnabled === false;
    state.persisted.roomConfig = {
      ...state.persisted.roomConfig,
      soundEnabled: next
    };
    persist();
    unlockRoomAudio();
    if (next) {
      playRoomChime("action_ready");
    }
    showToast(next ? "Room chimes enabled" : "Room chimes muted");
    render();
  },
  roomToggleHaptics() {
    const next = state.persisted.roomConfig?.hapticsEnabled === false;
    state.persisted.roomConfig = {
      ...state.persisted.roomConfig,
      hapticsEnabled: next
    };
    persist();
    if (next) {
      triggerRoomHaptic("action_ready");
    }
    showToast(next ? "Room vibration enabled" : "Room vibration off");
    render();
  },
  roomToggleMoo() {
    const next = state.persisted.roomConfig?.mooEnabled === false;
    state.persisted.roomConfig = {
      ...state.persisted.roomConfig,
      mooEnabled: next
    };
    persist();
    unlockRoomAudio();
    if (next) {
      if (state.route === "room" && state.room.roomState?.herdMentality?.isMePinkCowHolder) {
        triggerPinkCowMooUi("room");
        scheduleRandomRoomMooLoop();
      } else if (state.route === "herd-mentality" && state.herdMentality.pinkCowHolderId) {
        triggerPinkCowMooUi("pass");
      }
    } else {
      stopPinkCowMooTimer();
    }
    showToast(next ? "Pink Cow Moo sounds enabled" : "Pink Cow Moo sounds muted");
    render();
  },
  roomUnlockSoundWithFeedback() {
    unlockRoomAudioFromTap();
    if (state.persisted.roomConfig?.soundEnabled !== false) {
      playRoomChime("action_ready");
    }
    showToast("Sound enabled for this session");
    render();
  },
  roomPlayAgeSting(age) {
    if (state.persisted.roomConfig?.soundEnabled !== false) {
      playGameSting(ageBracketStingKey(age));
    }
  },
  roomSwitchGame(gameType) {
    if (!gameType) return;
    actions.roomSend({ type: "SWITCH_GAME", gameType });
  },
  roomTriggerManualMoo() {
    unlockRoomAudioFromTap();
    triggerPinkCowMooUi("room");
  },
  roomSelectHmMergeGroup(groupId) {
    const prev = state.room.hmSelectedMergeGroupId;
    if (!prev) {
      state.room.hmSelectedMergeGroupId = groupId;
      render();
      return;
    }
    if (prev === groupId) {
      state.room.hmSelectedMergeGroupId = null;
      render();
      return;
    }
    state.room.hmSelectedMergeGroupId = null;
    actions.roomSend({
      type: "HM_MERGE_GROUPS",
      sourceGroupId: prev,
      targetGroupId: groupId
    });
  },
  roomSelectBsMergeGroup(groupId) {
    const prev = state.room.bsSelectedMergeGroupId;
    if (!prev) {
      state.room.bsSelectedMergeGroupId = groupId;
      render();
      return;
    }
    if (prev === groupId) {
      state.room.bsSelectedMergeGroupId = null;
      render();
      return;
    }
    state.room.bsSelectedMergeGroupId = null;
    actions.roomSend({
      type: "BS_MERGE_GROUPS",
      sourceGroupId: prev,
      targetGroupId: groupId
    });
  },
  roomRerender() {
    render();
  },
  roomSend(payload) {
    unlockRoomAudio();
    const ok = roomSocketClient?.send(payload);
    if (!ok) {
      showToast("Reconnecting to room...");
      roomSocketClient?.reconnectNowIfNeeded();
    }
  },
  async roomJoinGuest() {
    const relayUrl = getEffectiveRoomRelayUrl();
    const roomCode = state.room.joinCodeInput.trim().toUpperCase();
    const joinName = state.room.joinNameInput.trim();
    if (!relayUrl || roomCode.length !== 4 || !joinName || state.room.isConnecting) return;

    state.room.isConnecting = true;
    state.room.joinError = null;
    render();
    try {
      await lookupCloudflareRoom({ relayUrl, roomCode });
      ensureRoomClient().connect({
        relayUrl,
        roomCode,
        joinName,
        reclaim: state.room.reclaimSeat
      });
    } catch (err) {
      state.room.isConnecting = false;
      state.room.joinError = err?.message || "Could not join room.";
      render();
    }
  },
  roomRetryConnection() {
    roomSocketClient?.reconnectNowIfNeeded();
  },
  roomHostStartGame() {
    const rs = state.room.roomState;
    if (!rs || !rs.isHost) return;
    if (rs.gameType === "just_one") {
      const words = actions.joGetWordPool().map((w) => ({
        id: w.id,
        category: w.category,
        word: w.word
      }));
      actions.roomSend({
        type: "START_JUST_ONE",
        deckLengthMode: state.justOne.deckLengthMode,
        words
      });
    } else if (rs.gameType === "act_your_age") {
      const cards = orderByOldestDateBlocksShuffled({
        candidates: extractActYourAgeCards(state.allPacks).map((c) => ({
          value: c,
          promptKey: `W:${c.id}`,
          addedAtMs: resolveItemAddedAtMs(c)
        })),
        playedKeys: state.persisted.playedKeys
      }).map((c) => ({
        id: c.id,
        category: c.category,
        question: c.question
      }));
      actions.roomSend({
        type: "START_ACT_YOUR_AGE",
        rotations: state.actYourAge.rotationsCount,
        cards
      });
    } else if (rs.gameType === "herd_mentality") {
      const questions = actions.hmGetOrderedQuestions().map((q) => ({
        id: q.id,
        category: q.category,
        question: q.question,
        addedAtMs: q.addedAtMs
      }));
      actions.roomSend({
        type: "START_HERD_MENTALITY",
        questions
      });
    } else if (rs.gameType === "blank_slate") {
      const cues = actions.bsGetOrderedCues().map((c) => ({
        id: c.id,
        category: c.category,
        cue: c.cue,
        addedAtMs: c.addedAtMs
      }));
      actions.roomSend({
        type: "START_BLANK_SLATE",
        winTargetPoints: state.blankSlate.winTargetOption || BLANK_SLATE_DEFAULT_WIN_TARGET,
        cues
      });
    } else if (rs.gameType === "imposter") {
      const prompts = actions.imposterGetPromptPool(state.imposter.selectedMode);
      actions.roomSend({
        type: "START_IMPOSTER",
        mode: state.imposter.selectedMode,
        imposterCountOption: state.imposter.imposterCount,
        isRandomImposterCount: Boolean(state.imposter.isRandomImposterCount),
        discussionSeconds: 0,
        prompts
      });
    }
  },
  roomRecordSkippedPrompt(rs, guesserId = null) {
    if (!rs) return;
    if (rs.gameType === "just_one" && rs.justOne) {
      const jo = rs.justOne;
      if (jo.mysteryWordId) {
        recordPlayedKey(`W:${jo.mysteryWordId}`);
        return;
      }
      const wText = (jo.mysteryWord || "").trim().toLowerCase();
      if (wText) {
        for (const pack of state.allPacks) {
          const hit = (pack.wordItems || []).find((w) => (w.word || "").trim().toLowerCase() === wText);
          if (hit?.id) {
            recordPlayedKey(`W:${hit.id}`);
            return;
          }
        }
      }
      return;
    }
    if (rs.gameType === "act_your_age" && rs.actYourAge) {
      const aya = rs.actYourAge;
      const items =
        aya.phase === "PICK_QUESTIONS"
          ? (aya.myHand || []).map((c) => ({ id: c.id, text: c.question }))
          : (aya.askedQuestionsThisTurn || [])
              .filter((q) => !guesserId || q.guesserId === guesserId)
              .map((q) => ({ id: q.cardId, text: q.question }));
      for (const item of items) {
        if (item.id) {
          recordPlayedKey(`W:${item.id}`);
          continue;
        }
        const qText = (item.text || "").trim().toLowerCase();
        if (qText) {
          for (const pack of state.allPacks) {
            const hit = (pack.wordItems || []).find((w) => (w.word || "").trim().toLowerCase() === qText);
            if (hit?.id) {
              recordPlayedKey(`W:${hit.id}`);
              break;
            }
          }
        }
      }
      return;
    }
    if (rs.gameType === "herd_mentality" && rs.herdMentality) {
      const id = rs.herdMentality.questionId;
      if (id) {
        recordPlayedKey(`W:${id}`);
        return;
      }
      const qText = (rs.herdMentality.question || "").trim().toLowerCase();
      if (qText) {
        for (const pack of state.allPacks) {
          const hit = (pack.wordItems || []).find((w) => (w.word || "").trim().toLowerCase() === qText);
          if (hit?.id) {
            recordPlayedKey(`W:${hit.id}`);
            return;
          }
        }
      }
      return;
    }
    if (rs.gameType === "blank_slate" && rs.blankSlate) {
      const id = rs.blankSlate.cueId;
      if (id) {
        recordPlayedKey(`W:${id}`);
        return;
      }
      const cText = (rs.blankSlate.cue || "").trim().toLowerCase();
      if (cText) {
        for (const pack of state.allPacks) {
          const hit = (pack.wordItems || []).find((w) => (w.word || "").trim().toLowerCase() === cText);
          if (hit?.id) {
            recordPlayedKey(`W:${hit.id}`);
            return;
          }
        }
      }
      return;
    }
    if (rs.gameType === "imposter" && rs.imposter) {
      const imp = rs.imposter;
      if (imp.promptId) {
        const prefix = imp.mode === "QUESTIONS" ? "Q" : "W";
        recordPlayedKey(`${prefix}:${imp.promptId}`);
      }
    }
  },
  roomLeave(asHostEnd = false) {
    if (asHostEnd) {
      roomSocketClient?.send({ type: "END_ROOM" });
    }
    resetRoomClientState(true);
    state.route = "home";
    render();
  },
  roomEndForAll() {
    roomSocketClient?.send({ type: "END_ROOM" });
    resetRoomClientState(true);
    state.route = "home";
    render();
  }
};

function getEffectiveRoomRelayUrl() {
  return normalizeRelayHttpUrl(
    state.room.overrideRelayUrl || state.persisted.roomConfig?.relayUrl || DEFAULT_ROOM_RELAY_URL
  );
}

function resetRoomClientState(clearSavedSession = false) {
  stopPinkCowMooTimer();
  stopRoomImpTimer();
  roomSocketClient?.disconnect({ keepIntentional: true });
  if (clearSavedSession) clearRoomSession();
  state.room.isConnecting = false;
  state.room.connectionStatus = "idle";
  state.room.connectionMessage = "";
  state.room.roomState = null;
  state.room.unlockedSecretKey = "";
  state.room.joClueDrafts = ["", ""];
  state.room.ayaSelectedCardId = null;
  state.room.ayaGuessDraft = "";
  state.room.ayaRecapExpanded = false;
  state.room.hmAnswerDraft = "";
  state.room.hmSelectedMergeGroupId = null;
  state.room.bsAnswerDraft = "";
  state.room.bsSelectedMergeGroupId = null;
  state.room.impAnswerDraft = "";
  state.room.impVoteSuspectIds = [];
  state.room.impVoteNoImposters = false;
  lastRoomTurnKey = "";
}

function ensureRoomClient() {
  if (roomSocketClient) return roomSocketClient;
  roomSocketClient = new PartyRoomSocketClient({
    onStatusChange(status, message) {
      state.room.connectionStatus = status;
      state.room.connectionMessage = message || "";
      if (state.route === "room") render();
    },
    onWelcome(msg) {
      state.room.isConnecting = false;
      state.room.joinError = null;
      const relayUrl = getEffectiveRoomRelayUrl();
      if (msg.roomCode && msg.token && relayUrl) {
        saveRoomSession({
          relayUrl,
          roomCode: msg.roomCode,
          token: msg.token,
          playerId: msg.playerId,
          isHost: Boolean(msg.isHost)
        });
      }
      if (!msg.isHost && state.room.joinNameInput.trim()) {
        const clean = state.room.joinNameInput.trim();
        const existing = state.persisted.recentPlayers ?? [];
        if (!existing.some((p) => p.toLowerCase() === clean.toLowerCase())) {
          state.persisted.recentPlayers = [clean, ...existing].slice(0, 16);
          persist();
        }
      }
      if (state.route !== "room") {
        state.route = "room";
      }
      render();
    },
    onState(rs) {
      const prevRs = state.room.roomState;
      state.room.isConnecting = false;
      state.room.roomState = rs;
      if (!state.room.hostNameEdit && rs?.isHost) {
        state.room.hostNameEdit = rs.myName || "";
      }
      const chime = determineRoomChimeType(prevRs, rs);
      const soundOn = state.persisted.roomConfig?.soundEnabled !== false;
      let playedSting = false;

      // Game-specific rich procedural PCM SFX stings (never music)
      if (soundOn && rs?.status === "PLAYING") {
        if (
          rs.gameType === "imposter" &&
          rs.imposter?.phase === "RESULTS" &&
          prevRs?.imposter?.phase !== "RESULTS"
        ) {
          playGameSting(rs.imposter.results?.crewWon ? "imposter_caught" : "imposter_escaped");
          playedSting = true;
        } else if (rs.gameType === "just_one" && rs.justOne) {
          const prevCanceled = (prevRs?.justOne?.reviewClues ?? []).filter((c) => c.isCanceled).length;
          const nextCanceled = (rs.justOne.reviewClues ?? []).filter((c) => c.isCanceled).length;
          if (
            rs.justOne.phase === "REVIEW_CLUES" &&
            (prevRs?.justOne?.phase !== "REVIEW_CLUES" ? nextCanceled > 0 : nextCanceled > prevCanceled)
          ) {
            playGameSting("just_one_cancel");
            playedSting = true;
          } else if (
            rs.justOne.phase === "ROUND_OUTCOME" &&
            prevRs?.justOne?.phase !== "ROUND_OUTCOME"
          ) {
            if (rs.justOne.lastOutcome === "CORRECT") playGameSting("just_one_sparkle");
            else if (rs.justOne.lastOutcome === "SKIPPED") playGameSting("just_one_skip");
            else playGameSting("just_one_wrong");
            playedSting = true;
          } else if (
            rs.justOne.phase === "GAME_OVER" &&
            prevRs?.justOne?.phase !== "GAME_OVER"
          ) {
            playGameSting("game_over_fanfare");
            playedSting = true;
          }
        } else if (rs.gameType === "act_your_age" && rs.actYourAge) {
          if (
            rs.actYourAge.phase === "TURN_RESULTS" &&
            prevRs?.actYourAge?.phase !== "TURN_RESULTS" &&
            rs.actYourAge.lastTurnResult
          ) {
            playGameSting(ageBracketStingKey(rs.actYourAge.lastTurnResult.secretAge));
            playedSting = true;
          } else if (
            rs.actYourAge.phase === "GAME_OVER" &&
            prevRs?.actYourAge?.phase !== "GAME_OVER"
          ) {
            playGameSting("game_over_fanfare");
            playedSting = true;
          }
        } else if (rs.gameType === "herd_mentality" && rs.herdMentality) {
          if (
            rs.herdMentality.phase === "ROUND_RESULTS" &&
            prevRs?.herdMentality?.phase !== "ROUND_RESULTS" &&
            !rs.herdMentality.isMePinkCowHolder &&
            (rs.herdMentality.lastRoundResult?.cowWinnerNames?.length ?? 0) > 0
          ) {
            playGameSting("herd_win_round");
            playedSting = true;
          } else if (
            rs.herdMentality.phase === "GAME_OVER" &&
            prevRs?.herdMentality?.phase !== "GAME_OVER"
          ) {
            playGameSting("game_over_fanfare");
            playedSting = true;
          }
        } else if (rs.gameType === "blank_slate" && rs.blankSlate) {
          if (
            rs.blankSlate.phase === "GAME_OVER" &&
            prevRs?.blankSlate?.phase !== "GAME_OVER"
          ) {
            playGameSting("game_over_fanfare");
            playedSting = true;
          } else if (
            prevRs?.blankSlate?.phase === "REVIEW_ANSWERS" &&
            rs.blankSlate.phase === "ROUND_RESULTS"
          ) {
            if (rs.blankSlate.answerGroups?.some((g) => (g.members?.length ?? 0) === 2)) {
              playGameSting("blank_slate_pair");
            } else if (rs.blankSlate.answerGroups?.some((g) => (g.members?.length ?? 0) >= 3)) {
              playGameSting("blank_slate_match");
            } else {
              playGameSting("blank_slate_miss");
            }
            playedSting = true;
          }
        }
      }

      if (chime) {
        if (soundOn && !(chime === "round_done" && playedSting)) {
          playRoomChime(chime);
        }
        if (state.persisted.roomConfig?.hapticsEnabled !== false) {
          triggerRoomHaptic(chime);
        }
      }

      const turnKey = rs?.justOne
        ? `jo_${rs.justOne.cardNumberInGame}_${rs.justOne.promptRevision ?? 0}_${rs.justOne.phase}`
        : rs?.actYourAge
        ? `aya_${rs.actYourAge.turnNumber}_${rs.actYourAge.promptRevision ?? 0}_${rs.actYourAge.phase}`
        : rs?.herdMentality
        ? `hm_${rs.herdMentality.roundNumber}_${rs.herdMentality.promptRevision ?? 0}_${rs.herdMentality.phase}`
        : rs?.blankSlate
        ? `bs_${rs.blankSlate.roundNumber}_${rs.blankSlate.promptRevision ?? 0}_${rs.blankSlate.phase}`
        : rs?.imposter
        ? `imp_${rs.imposter.roundNumber}_${rs.imposter.promptRevision ?? 0}_${rs.imposter.phase}`
        : rs?.status || "";
      if (turnKey && turnKey !== lastRoomTurnKey) {
        lastRoomTurnKey = turnKey;
        state.room.unlockedSecretKey = null;
        state.room.joClueDrafts = ["", ""];
        state.room.ayaSelectedCardId = null;
        state.room.ayaGuessDraft =
          rs?.actYourAge?.mySubmittedGuess != null ? String(rs.actYourAge.mySubmittedGuess) : "";
        state.room.ayaRecapExpanded = false;
        state.room.hmAnswerDraft = rs?.herdMentality?.mySubmittedAnswer ?? "";
        state.room.hmSelectedMergeGroupId = null;
        state.room.bsAnswerDraft = rs?.blankSlate?.mySubmittedAnswer ?? "";
        state.room.bsSelectedMergeGroupId = null;
        state.room.impAnswerDraft = rs?.imposter?.mySubmittedAnswer ?? "";
        state.room.impVoteSuspectIds = [...(rs?.imposter?.myVoteSuspectIds ?? [])];
        state.room.impVoteNoImposters = Boolean(rs?.imposter?.myVoteNoImposters);
      }

      const wasPinkHolder = Boolean(prevRs?.herdMentality?.isMePinkCowHolder);
      const isNowPinkHolder = Boolean(rs?.herdMentality?.isMePinkCowHolder);
      const hmPlaying = rs?.status === "PLAYING" && rs?.herdMentality && rs.herdMentality.phase !== "GAME_OVER";
      if (!hmPlaying || !isNowPinkHolder) {
        stopPinkCowMooTimer();
      } else if (!wasPinkHolder && isNowPinkHolder) {
        triggerPinkCowMooUi("room");
        scheduleRandomRoomMooLoop();
      } else if (isNowPinkHolder && !pinkCowRandomMooTimerId) {
        scheduleRandomRoomMooLoop();
      }

      if (state.route === "room") {
        render();
        startRoomImpTimerIfNeeded(rs);
      } else {
        stopRoomImpTimer();
      }
    },
    onError(message) {
      state.room.isConnecting = false;
      if (!state.room.roomState) {
        state.room.joinError = message;
      }
      showToast(message);
      if (state.route === "room") render();
    },
    onRoomEnded(reason) {
      resetRoomClientState(true);
      showToast(reason || "The Host ended the room.");
      if (state.route === "room") {
        state.route = "home";
        render();
      }
    }
  });
  return roomSocketClient;
}

async function hostCreateAndConnectRoom({ gameType, hostName, relayUrl }) {
  state.room.isConnecting = true;
  state.room.hostNameEdit = hostName;
  render();
  try {
    const created = await createCloudflareRoom({ relayUrl, gameType, hostName });
    state.room.overrideRelayUrl = relayUrl;
    state.route = "room";
    ensureRoomClient().connect({
      relayUrl,
      roomCode: created.roomCode,
      token: created.hostToken
    });
    render();
  } catch (err) {
    state.room.isConnecting = false;
    showToast(err?.message || "Could not create Cloudflare room.");
    render();
  }
}

function render() {
  if (!appRoot) return;
  const activeEl = document.activeElement;
  const focusedId = activeEl && appRoot.contains(activeEl) ? activeEl.id : null;
  const focusedClueAttr =
    !focusedId && activeEl && appRoot.contains(activeEl)
      ? activeEl.getAttribute?.("data-room-jo-clue") ?? activeEl.getAttribute?.("data-jo-clue-draft")
      : null;
  const selStart = typeof activeEl?.selectionStart === "number" ? activeEl.selectionStart : null;
  const selEnd = typeof activeEl?.selectionEnd === "number" ? activeEl.selectionEnd : null;

  let html = "";
  if (state.route === "home") html = renderHomeScreen(state);
  else if (state.route === "packs") html = renderPacksScreen(state);
  else if (state.route === "imposter") html = renderImposterScreen(state);
  else if (state.route === "just-one") html = renderJustOneScreen(state);
  else if (state.route === "empire") html = renderEmpireScreen(state);
  else if (state.route === "mafia") html = renderMafiaScreen(state);
  else if (state.route === "act-your-age") html = renderActYourAgeScreen(state);
  else if (state.route === "herd-mentality") html = renderHerdMentalityScreen(state);
  else if (state.route === "blank-slate") html = renderBlankSlateScreen(state);
  else if (state.route === "werewolf") html = renderWerewolfScreen(state);
  else if (state.route === "scorecard") html = renderScorecardScreen(state);
  else if (state.route === "grouping-tool") html = renderGroupingToolScreen(state);
  else if (state.route === "room") html = renderRoomScreen(state);

  appRoot.innerHTML = html;

  appRoot.querySelectorAll("[data-nav]").forEach((btn) => {
    btn.addEventListener("click", () => actions.navigate(btn.getAttribute("data-nav")));
  });
  bindGuideButtons(appRoot);

  if (state.route === "home") bindHomeEvents(appRoot, actions);
  else if (state.route === "packs") bindPacksEvents(appRoot, state, actions);
  else if (state.route === "imposter") bindImposterEvents(appRoot, state, actions);
  else if (state.route === "just-one") bindJustOneEvents(appRoot, state, actions);
  else if (state.route === "empire") bindEmpireEvents(appRoot, state, actions);
  else if (state.route === "mafia") bindMafiaEvents(appRoot, state, actions);
  else if (state.route === "act-your-age") bindActYourAgeEvents(appRoot, state, actions);
  else if (state.route === "herd-mentality") bindHerdMentalityEvents(appRoot, state, actions);
  else if (state.route === "blank-slate") bindBlankSlateEvents(appRoot, state, actions);
  else if (state.route === "werewolf") bindWerewolfEvents(appRoot, state, actions);
  else if (state.route === "scorecard") bindScorecardEvents(appRoot, state, actions);
  else if (state.route === "grouping-tool") bindGroupingToolEvents(appRoot, state, actions);
  else if (state.route === "room") bindRoomEvents(appRoot, state, actions);

  if (focusedId) {
    const nextEl = document.getElementById(focusedId);
    if (nextEl) {
      nextEl.focus({ preventScroll: true });
      if (selStart !== null && typeof nextEl.setSelectionRange === "function") {
        try {
          nextEl.setSelectionRange(selStart, selEnd ?? selStart);
        } catch {
          // Ignore non-selectable inputs
        }
      }
    }
  } else if (focusedClueAttr !== null) {
    const nextEl =
      appRoot.querySelector(`[data-room-jo-clue="${focusedClueAttr}"]`) ||
      appRoot.querySelector(`[data-jo-clue-draft="${focusedClueAttr}"]`);
    if (nextEl) {
      nextEl.focus({ preventScroll: true });
      if (selStart !== null && typeof nextEl.setSelectionRange === "function") {
        try {
          nextEl.setSelectionRange(selStart, selEnd ?? selStart);
        } catch {
          // Ignore
        }
      }
    }
  }
}

async function init() {
  state.persisted = await loadPersistedData();
  const voiceCfg = state.persisted.werewolfVoiceConfig || {};
  state.werewolf.preferredVoiceURI =
    typeof voiceCfg.preferredVoiceURI === "string" ? voiceCfg.preferredVoiceURI.trim() : "";
  state.werewolf.geminiVoiceEnabled = Boolean(voiceCfg.geminiVoiceEnabled);
  state.werewolf.geminiApiKey = typeof voiceCfg.geminiApiKey === "string" ? voiceCfg.geminiApiKey.trim() : "";
  state.werewolf.voiceEngineState =
    state.werewolf.geminiVoiceEnabled && state.werewolf.geminiApiKey ? "CHARON" : "NATURAL";
  setWerewolfVoicesUpdatedListener(() => {
    if (state.route === "werewolf" && state.werewolf.phase === "SETUP") {
      render();
    }
  });
  syncPackSelections();
  const defaultHost = state.persisted.recentPlayers?.[0] ?? "";
  if (defaultHost) {
    if (!state.imposter.hostNameInput) state.imposter.hostNameInput = defaultHost;
    if (!state.justOne.hostNameInput) state.justOne.hostNameInput = defaultHost;
    if (!state.actYourAge.hostNameInput) state.actYourAge.hostNameInput = defaultHost;
    if (!state.herdMentality.hostNameInput) state.herdMentality.hostNameInput = defaultHost;
    if (!state.blankSlate.hostNameInput) state.blankSlate.hostNameInput = defaultHost;
  }

  setRoomAudioStateListener(() => {
    if (state.route === "room" || state.route === "herd-mentality") {
      render();
    }
  });

  const urlParams =
    typeof window !== "undefined" ? new URLSearchParams(window.location.search) : null;
  const queryRoom = urlParams?.get("room")?.trim().toUpperCase().replace(/[^A-Z0-9]/g, "") || "";
  const queryRelay = urlParams?.get("r")?.trim() || "";
  if (queryRelay) {
    const normalized = normalizeRelayHttpUrl(queryRelay);
    state.room.overrideRelayUrl = normalized;
    if (!state.persisted.roomConfig?.relayUrl) {
      state.persisted.roomConfig = {
        ...state.persisted.roomConfig,
        relayUrl: normalized
      };
      persist();
    }
  }

  const savedSession = loadRoomSession();
  if (queryRoom && queryRoom.length === 4) {
    state.room.joinCodeInput = queryRoom;
    state.route = "room";
    if (savedSession && savedSession.roomCode === queryRoom && (savedSession.relayUrl || getEffectiveRoomRelayUrl())) {
      ensureRoomClient().connect({
        relayUrl: savedSession.relayUrl || getEffectiveRoomRelayUrl(),
        roomCode: savedSession.roomCode,
        token: savedSession.token
      });
    }
  } else if (savedSession && savedSession.token && savedSession.relayUrl) {
    state.route = "room";
    ensureRoomClient().connect({
      relayUrl: savedSession.relayUrl,
      roomCode: savedSession.roomCode,
      token: savedSession.token
    });
  }

  render();

  window.addEventListener("online", () => {
    roomSocketClient?.reconnectNowIfNeeded();
    if (state.route === "packs" || state.route === "room") render();
  });
  window.addEventListener("offline", () => {
    if (state.route === "packs" || state.route === "room") render();
  });
  const handleAudioGesture = () => {
    if (
      state.route === "room" ||
      state.route === "herd-mentality" ||
      state.route === "imposter" ||
      state.route === "just-one" ||
      state.route === "act-your-age" ||
      state.route === "blank-slate"
    ) {
      unlockRoomAudioFromTap();
    }
  };
  document.addEventListener("touchend", handleAudioGesture, { passive: true, capture: true });
  document.addEventListener("pointerdown", handleAudioGesture, { passive: true, capture: true });
  document.addEventListener("click", handleAudioGesture, { passive: true, capture: true });
  document.addEventListener("visibilitychange", () => {
    if (document.visibilityState === "visible") {
      roomSocketClient?.reconnectNowIfNeeded();
    }
  });

  if ("serviceWorker" in navigator) {
    let swReloaded = false;
    navigator.serviceWorker.addEventListener("controllerchange", () => {
      if (swReloaded) return;
      swReloaded = true;
      window.location.reload();
    });
    navigator.serviceWorker
      .register("./sw.js", { updateViaCache: "none" })
      .then((reg) => {
        reg.update().catch(() => {});
        document.addEventListener("visibilitychange", () => {
          if (document.visibilityState === "visible") {
            reg.update().catch(() => {});
            const last = state.persisted.syncConfig?.lastSyncedAt
              ? Date.parse(state.persisted.syncConfig.lastSyncedAt)
              : 0;
            if (
              state.persisted.syncConfig?.autoSync &&
              navigator.onLine !== false &&
              Date.now() - last > 3600_000
            ) {
              actions.packsSyncNow(false);
            }
          }
        });
      })
      .catch(() => {
        // Service worker requires HTTPS or localhost
      });
  }

  if (state.persisted.syncConfig?.autoSync && (typeof navigator === "undefined" || navigator.onLine !== false)) {
    actions.packsSyncNow(false);
  }
}

init();
