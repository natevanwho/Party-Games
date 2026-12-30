package com.example.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.model.ActYourAgePhase
import com.example.ui.screens.ActYourAgeGameOverScreen
import com.example.ui.screens.ActYourAgePlayScreen
import com.example.ui.screens.ActYourAgeSetupScreen
import com.example.ui.screens.ActYourAgeTurnResultsScreen
import com.example.ui.screens.BlankSlatePlayScreen
import com.example.ui.screens.BlankSlateSetupScreen
import com.example.ui.screens.EmpireScreen
import com.example.ui.screens.GroupingToolScreen
import com.example.ui.screens.HerdMentalityPlayScreen
import com.example.ui.screens.HerdMentalitySetupScreen
import com.example.ui.screens.HoldRevealScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.JustOneClueEntryScreen
import com.example.ui.screens.JustOnePlayScreen
import com.example.ui.screens.JustOneSetupScreen
import com.example.ui.screens.MafiaHoldRevealScreen
import com.example.ui.screens.MafiaModeratorConsoleScreen
import com.example.ui.screens.MafiaModeratorHandoffScreen
import com.example.ui.screens.MafiaPassRosterScreen
import com.example.ui.screens.MafiaResultsScreen
import com.example.ui.screens.MafiaSetupScreen
import com.example.ui.screens.OneNightWerewolfPlayScreen
import com.example.ui.screens.OneNightWerewolfSetupScreen
import com.example.ui.screens.PacksScreen
import com.example.ui.screens.PassAndPlayScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.RoomHostScreen
import com.example.ui.screens.ScorecardScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.SpeakingOrderScreen
import com.example.ui.screens.VotingScreen
import com.example.ui.viewmodel.ActYourAgeViewModel
import com.example.ui.viewmodel.BlankSlateViewModel
import com.example.ui.viewmodel.EmpireViewModel
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.GroupingToolViewModel
import com.example.ui.viewmodel.HerdMentalityViewModel
import com.example.ui.viewmodel.JustOneViewModel
import com.example.ui.viewmodel.MafiaViewModel
import com.example.ui.viewmodel.OneNightWerewolfViewModel
import com.example.ui.viewmodel.PacksViewModel
import com.example.ui.viewmodel.RoomHostViewModel
import com.example.ui.viewmodel.ScorecardViewModel

object AppRoutes {
    const val HOME = "home"
    const val SETUP = "setup"
    const val PACKS = "packs"
    const val PASS_AND_PLAY = "pass_and_play"
    const val HOLD_REVEAL = "hold_reveal/{playerId}"
    const val SPEAKING_ORDER = "speaking_order"
    const val VOTING = "voting"
    const val RESULTS = "results"

    const val JUST_ONE_SETUP = "just_one_setup"
    const val JUST_ONE_PLAY = "just_one_play"
    const val JUST_ONE_CLUE_ENTRY = "just_one_clue/{seatIndex}"

    const val EMPIRE = "empire"

    const val MAFIA_SETUP = "mafia_setup"
    const val MAFIA_PASS = "mafia_pass"
    const val MAFIA_HOLD_REVEAL = "mafia_hold/{playerId}"
    const val MAFIA_HANDOFF = "mafia_handoff"
    const val MAFIA_CONSOLE = "mafia_console"
    const val MAFIA_RESULTS = "mafia_results"

    const val ACT_YOUR_AGE_SETUP = "act_your_age_setup"
    const val ACT_YOUR_AGE_PLAY = "act_your_age_play"

    const val HERD_MENTALITY_SETUP = "herd_mentality_setup"
    const val HERD_MENTALITY_PLAY = "herd_mentality_play"

    const val BLANK_SLATE_SETUP = "blank_slate_setup"
    const val BLANK_SLATE_PLAY = "blank_slate_play"

    const val WEREWOLF_SETUP = "werewolf_setup"
    const val WEREWOLF_PLAY = "werewolf_play"

    const val SCORECARD = "scorecard"
    const val GROUPING_TOOL = "grouping_tool"

    const val ROOM_HOST = "room_host"

    fun holdReveal(playerId: String): String = "hold_reveal/$playerId"
    fun justOneClueEntry(seatIndex: Int): String = "just_one_clue/$seatIndex"
    fun mafiaHoldReveal(playerId: String): String = "mafia_hold/$playerId"
}

@Composable
fun ImposterPartyApp(
    gameViewModel: GameViewModel,
    justOneViewModel: JustOneViewModel,
    empireViewModel: EmpireViewModel,
    mafiaViewModel: MafiaViewModel,
    actYourAgeViewModel: ActYourAgeViewModel,
    herdMentalityViewModel: HerdMentalityViewModel,
    blankSlateViewModel: BlankSlateViewModel,
    oneNightWerewolfViewModel: OneNightWerewolfViewModel,
    scorecardViewModel: ScorecardViewModel,
    groupingToolViewModel: GroupingToolViewModel,
    packsViewModel: PacksViewModel,
    roomHostViewModel: RoomHostViewModel
) {
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = currentRoute == AppRoutes.HOME || currentRoute == AppRoutes.PACKS

    val setupState by gameViewModel.setupState.collectAsStateWithLifecycle()
    val roundState by gameViewModel.roundState.collectAsStateWithLifecycle()
    val imposterPacks by gameViewModel.allPacks.collectAsStateWithLifecycle()
    val recentPlayers by gameViewModel.recentPlayers.collectAsStateWithLifecycle()

    val justOneSetupState by justOneViewModel.setupState.collectAsStateWithLifecycle()
    val justOneActiveState by justOneViewModel.activeState.collectAsStateWithLifecycle()
    val justOneWordPacks by justOneViewModel.wordPacks.collectAsStateWithLifecycle()
    val justOneRecentPlayers by justOneViewModel.recentPlayers.collectAsStateWithLifecycle()

    val empireUiState by empireViewModel.uiState.collectAsStateWithLifecycle()

    val mafiaSetupState by mafiaViewModel.setupState.collectAsStateWithLifecycle()
    val mafiaRoundState by mafiaViewModel.roundState.collectAsStateWithLifecycle()
    val mafiaRecentPlayers by mafiaViewModel.recentPlayers.collectAsStateWithLifecycle()

    val actYourAgeSetupState by actYourAgeViewModel.setupState.collectAsStateWithLifecycle()
    val actYourAgeRoundState by actYourAgeViewModel.roundState.collectAsStateWithLifecycle()
    val actYourAgeRecentPlayers by actYourAgeViewModel.recentPlayers.collectAsStateWithLifecycle()

    val herdSetupState by herdMentalityViewModel.setupState.collectAsStateWithLifecycle()
    val herdRoundState by herdMentalityViewModel.roundState.collectAsStateWithLifecycle()
    val herdPacks by herdMentalityViewModel.herdPacks.collectAsStateWithLifecycle()
    val herdRecentPlayers by herdMentalityViewModel.recentPlayers.collectAsStateWithLifecycle()

    val blankSlateSetupState by blankSlateViewModel.setupState.collectAsStateWithLifecycle()
    val blankSlateRoundState by blankSlateViewModel.roundState.collectAsStateWithLifecycle()
    val blankSlatePacks by blankSlateViewModel.blankSlatePacks.collectAsStateWithLifecycle()
    val blankSlateRecentPlayers by blankSlateViewModel.recentPlayers.collectAsStateWithLifecycle()

    val werewolfSetupState by oneNightWerewolfViewModel.setupState.collectAsStateWithLifecycle()
    val werewolfRoundState by oneNightWerewolfViewModel.roundState.collectAsStateWithLifecycle()
    val werewolfRecentPlayers by oneNightWerewolfViewModel.recentPlayers.collectAsStateWithLifecycle()

    val scorecardState by scorecardViewModel.state.collectAsStateWithLifecycle()
    val groupingToolState by groupingToolViewModel.state.collectAsStateWithLifecycle()

    val allPacks by packsViewModel.allPacks.collectAsStateWithLifecycle()
    val editorState by packsViewModel.editorState.collectAsStateWithLifecycle()
    val catalogSyncStatus by packsViewModel.catalogSyncStatus.collectAsStateWithLifecycle()
    val sourceDialogState by packsViewModel.sourceDialogState.collectAsStateWithLifecycle()
    val syncPreferences by packsViewModel.syncPreferences.collectAsStateWithLifecycle()
    val hasPlayedHistory by packsViewModel.hasPlayedHistory.collectAsStateWithLifecycle()

    val roomHostUiState by roomHostViewModel.uiState.collectAsStateWithLifecycle()
    val roomState by roomHostViewModel.roomState.collectAsStateWithLifecycle()
    val roomConnectionStatus by roomHostViewModel.connectionStatus.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    val isHomeSelected = currentRoute == AppRoutes.HOME
                    NavigationBarItem(
                        selected = isHomeSelected,
                        onClick = {
                            navController.navigate(AppRoutes.HOME) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (isHomeSelected) {
                                    Icons.Rounded.SportsEsports
                                } else {
                                    Icons.Outlined.SportsEsports
                                },
                                contentDescription = stringResource(R.string.nav_play)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_play)) },
                        modifier = Modifier.testTag("nav_play_tab")
                    )

                    val isPacksSelected = currentRoute == AppRoutes.PACKS
                    NavigationBarItem(
                        selected = isPacksSelected,
                        onClick = {
                            navController.navigate(AppRoutes.PACKS) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (isPacksSelected) {
                                    Icons.Rounded.CollectionsBookmark
                                } else {
                                    Icons.Outlined.CollectionsBookmark
                                },
                                contentDescription = stringResource(R.string.nav_packs)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_packs)) },
                        modifier = Modifier.testTag("nav_packs_tab")
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoutes.HOME,
            modifier = if (showBottomBar) Modifier.padding(innerPadding) else Modifier
        ) {
            composable(AppRoutes.HOME) {
                HomeDashboardScreen(
                    allPacks = allPacks,
                    recentPlayers = recentPlayers,
                    onOpenImposterParty = {
                        navController.navigate(AppRoutes.SETUP)
                    },
                    onOpenJustOne = {
                        navController.navigate(AppRoutes.JUST_ONE_SETUP)
                    },
                    onOpenEmpire = {
                        navController.navigate(AppRoutes.EMPIRE)
                    },
                    onOpenMafia = {
                        navController.navigate(AppRoutes.MAFIA_SETUP)
                    },
                    onOpenActYourAge = {
                        navController.navigate(AppRoutes.ACT_YOUR_AGE_SETUP)
                    },
                    onOpenHerdMentality = {
                        navController.navigate(AppRoutes.HERD_MENTALITY_SETUP)
                    },
                    onOpenBlankSlate = {
                        navController.navigate(AppRoutes.BLANK_SLATE_SETUP)
                    },
                    onOpenWerewolf = {
                        navController.navigate(AppRoutes.WEREWOLF_SETUP)
                    },
                    onOpenScorecard = {
                        navController.navigate(AppRoutes.SCORECARD)
                    },
                    onOpenGroupingTool = {
                        navController.navigate(AppRoutes.GROUPING_TOOL)
                    },
                    onOpenPacks = {
                        navController.navigate(AppRoutes.PACKS) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(AppRoutes.SETUP) {
                SetupScreen(
                    setupState = setupState,
                    allPacks = imposterPacks,
                    recentPlayers = recentPlayers,
                    onNameInputChange = gameViewModel::updatePlayerNameInput,
                    onAddPlayerFromInput = gameViewModel::addPlayerFromInput,
                    onAddQuickPlayer = { name -> gameViewModel.addPlayerName(name) },
                    onRemoveRecentPlayer = gameViewModel::removeRecentPlayer,
                    onClearRecentPlayers = gameViewModel::clearRecentPlayers,
                    onRemovePlayerAt = gameViewModel::removePlayerAt,
                    onMovePlayerUp = gameViewModel::movePlayerUp,
                    onMovePlayerDown = gameViewModel::movePlayerDown,
                    onClearPlayers = gameViewModel::clearPlayers,
                    onIncrementImposters = gameViewModel::incrementImposters,
                    onDecrementImposters = gameViewModel::decrementImposters,
                    onSelectMode = gameViewModel::selectMode,
                    onTogglePack = gameViewModel::togglePackSelection,
                    onSelectAllPacks = gameViewModel::selectAllPacksForCurrentMode,
                    onClearPacks = gameViewModel::clearPackSelectionForCurrentMode,
                    onSelectTimerSeconds = gameViewModel::setDiscussionTimerOption,
                    onStartRound = {
                        if (gameViewModel.startRound()) {
                            navController.navigate(AppRoutes.PASS_AND_PLAY)
                        }
                    },
                    onBackToHub = {
                        navController.popBackStack()
                    },
                    onToggleRandomImposters = gameViewModel::toggleRandomImposterCount,
                    roomHostName = roomHostUiState.hostNameDraft,
                    onRoomHostNameChange = roomHostViewModel::updateHostNameDraft,
                    roomRelayUrl = roomHostUiState.relayUrl,
                    roomGuestBaseUrl = roomHostUiState.guestBaseUrl,
                    roomError = roomHostUiState.errorMessage,
                    isOpeningRoom = roomHostUiState.isCreatingRoom,
                    onSaveRelayConfig = roomHostViewModel::saveRelayConfig,
                    onPrefillHostName = { roomHostViewModel.prefillHostNameIfBlank(recentPlayers) },
                    onOpenQrRoom = {
                        val hostName = roomHostUiState.hostNameDraft.trim()
                            .ifEmpty { recentPlayers.firstOrNull().orEmpty() }
                            .ifEmpty { "Host" }
                        val prompts = gameViewModel.getSelectedImposterRoomPrompts(setupState.selectedMode)
                        coroutineScope.launch {
                            val opened = roomHostViewModel.openImposterRoom(
                                hostName = hostName,
                                mode = setupState.selectedMode,
                                imposterCount = setupState.imposterCount,
                                isRandomImposterCount = setupState.isRandomImposterCount,
                                discussionSeconds = setupState.discussionSecondsOption,
                                prompts = prompts
                            )
                            if (opened) {
                                navController.navigate(AppRoutes.ROOM_HOST)
                            }
                        }
                    }
                )
            }

            composable(AppRoutes.PACKS) {
                PacksScreen(
                    packs = allPacks,
                    editorState = editorState,
                    catalogSyncStatus = catalogSyncStatus,
                    sourceDialogState = sourceDialogState,
                    syncPreferences = syncPreferences,
                    hasPlayedHistory = hasPlayedHistory,
                    onCreateNewPack = packsViewModel::openCreatePack,
                    onEditCustomPack = packsViewModel::openEditPack,
                    onDeleteCustomPack = packsViewModel::deleteCustomPack,
                    onSyncCatalogNow = packsViewModel::syncCatalogNow,
                    onSetAutoSync = packsViewModel::setAutoSyncEnabled,
                    onOpenSourceDialog = packsViewModel::openCatalogSourceDialog,
                    onCloseSourceDialog = packsViewModel::closeCatalogSourceDialog,
                    onSourceInputChange = packsViewModel::updateCatalogSourceInput,
                    onResetSourceDefault = packsViewModel::resetCatalogSourceToDefault,
                    onSaveSourceAndSync = packsViewModel::saveCatalogSourceAndSync,
                    onResetPlayedHistory = packsViewModel::resetAllPlayedHistory,
                    onEditorClose = packsViewModel::closeEditor,
                    onEditorTitleChange = packsViewModel::updateTitle,
                    onEditorDescriptionChange = packsViewModel::updateDescription,
                    onEditorModeChange = packsViewModel::updateMode,
                    onEditorTargetGameChange = packsViewModel::updateEditorTargetGame,
                    onEditorCategoryChange = packsViewModel::updateDefaultCategory,
                    onEditorWordInputChange = packsViewModel::updateNewWordInput,
                    onEditorAddWord = packsViewModel::addWordDraft,
                    onEditorRemoveWord = packsViewModel::removeWordDraft,
                    onEditorMainQuestionChange = packsViewModel::updateNewMainQuestionInput,
                    onEditorImposterQuestionChange = packsViewModel::updateNewImposterQuestionInput,
                    onEditorAddQuestion = packsViewModel::addQuestionDraft,
                    onEditorRemoveQuestion = packsViewModel::removeQuestionDraft,
                    onEditorSave = packsViewModel::savePack
                )
            }

            composable(AppRoutes.PASS_AND_PLAY) {
                PassAndPlayScreen(
                    roundState = roundState,
                    onSelectPlayer = { playerId ->
                        navController.navigate(AppRoutes.holdReveal(playerId))
                    },
                    onSkipPlayer = gameViewModel::skipPlayerRoleReveal,
                    onProceedToOrder = {
                        gameViewModel.proceedToDiscussionOrder()
                        navController.navigate(AppRoutes.SPEAKING_ORDER)
                    },
                    onConfirmExitRound = {
                        gameViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.SETUP, inclusive = false)
                    },
                    onSkipPrompt = {
                        gameViewModel.skipPromptInRound()
                    }
                )
            }

            composable(
                route = AppRoutes.HOLD_REVEAL,
                arguments = listOf(navArgument("playerId") { type = NavType.StringType })
            ) { entry ->
                val playerId = entry.arguments?.getString("playerId").orEmpty()
                val player = gameViewModel.getPlayerById(playerId)
                val prompt = roundState.selectedPrompt
                if (player != null && prompt != null) {
                    HoldRevealScreen(
                        player = player,
                        prompt = prompt,
                        promptRevision = roundState.promptRevision,
                        onDoneAndPass = { submittedAnswer ->
                            gameViewModel.markPlayerViewed(player.id, submittedAnswer)
                            navController.popBackStack()
                        },
                        onSkipPlayer = {
                            gameViewModel.skipPlayerRoleReveal(player.id)
                            navController.popBackStack()
                        },
                        onSkipPrompt = {
                            gameViewModel.skipPromptInRound()
                            navController.popBackStack(AppRoutes.PASS_AND_PLAY, inclusive = false)
                        },
                        onBackWithoutDone = {
                            navController.popBackStack()
                        }
                    )
                }
            }

            composable(AppRoutes.SPEAKING_ORDER) {
                SpeakingOrderScreen(
                    roundState = roundState,
                    onRerollStarter = gameViewModel::rerollRandomStarter,
                    onToggleSkipPlayer = gameViewModel::togglePlayerSkippedThisRound,
                    onToggleTimer = gameViewModel::toggleTimerRunning,
                    onResetTimer = gameViewModel::resetTimer,
                    onToggleRevealQuestion = gameViewModel::toggleMainQuestionInDiscussion,
                    onStartVote = {
                        gameViewModel.proceedToVoting()
                        navController.navigate(AppRoutes.VOTING)
                    },
                    onConfirmExitRound = {
                        gameViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.SETUP, inclusive = false)
                    },
                    onSkipPrompt = {
                        gameViewModel.skipPromptInRound()
                        navController.popBackStack(AppRoutes.PASS_AND_PLAY, inclusive = false)
                    }
                )
            }

            composable(AppRoutes.VOTING) {
                VotingScreen(
                    roundState = roundState,
                    onToggleSuspect = gameViewModel::toggleSuspectSelection,
                    onToggleNoImposters = gameViewModel::toggleNoImpostersVote,
                    onLockInVote = {
                        gameViewModel.lockInVote()
                        navController.navigate(AppRoutes.RESULTS)
                    },
                    onBackToOrder = {
                        navController.popBackStack()
                    }
                )
            }

            composable(AppRoutes.RESULTS) {
                ResultsScreen(
                    roundState = roundState,
                    onPlayAgainSameCircle = {
                        if (gameViewModel.nextRoundSameCircle()) {
                            navController.navigate(AppRoutes.PASS_AND_PLAY) {
                                popUpTo(AppRoutes.SETUP) { inclusive = false }
                            }
                        }
                    },
                    onEditSetup = {
                        gameViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.SETUP, inclusive = false)
                    }
                )
            }

            // ==================== JUST ONE ROUTES ====================

            composable(AppRoutes.JUST_ONE_SETUP) {
                JustOneSetupScreen(
                    setupState = justOneSetupState,
                    wordPacks = justOneWordPacks,
                    recentPlayers = justOneRecentPlayers,
                    onNameInputChange = justOneViewModel::updatePlayerNameInput,
                    onAddPlayerFromInput = justOneViewModel::addPlayerFromInput,
                    onAddQuickPlayer = { name -> justOneViewModel.addPlayerName(name) },
                    onRemoveRecentPlayer = gameViewModel::removeRecentPlayer,
                    onClearRecentPlayers = gameViewModel::clearRecentPlayers,
                    onUseRecentCircle = { justOneViewModel.loadPlayersIfEmpty(justOneRecentPlayers) },
                    onRemovePlayerAt = justOneViewModel::removePlayerAt,
                    onMovePlayerUp = justOneViewModel::movePlayerUp,
                    onMovePlayerDown = justOneViewModel::movePlayerDown,
                    onClearPlayers = justOneViewModel::clearPlayers,
                    onSelectInputMode = justOneViewModel::setInputMode,
                    onSelectDeckLengthMode = justOneViewModel::setDeckLengthMode,
                    onTogglePack = justOneViewModel::togglePackSelection,
                    onSelectAllPacks = justOneViewModel::selectAllPacks,
                    onClearPacks = justOneViewModel::clearPackSelection,
                    onStartGame = {
                        if (justOneViewModel.startGame()) {
                            navController.navigate(AppRoutes.JUST_ONE_PLAY)
                        }
                    },
                    onBackToHub = {
                        navController.popBackStack()
                    },
                    roomHostName = roomHostUiState.hostNameDraft,
                    onRoomHostNameChange = roomHostViewModel::updateHostNameDraft,
                    roomRelayUrl = roomHostUiState.relayUrl,
                    roomGuestBaseUrl = roomHostUiState.guestBaseUrl,
                    roomError = roomHostUiState.errorMessage,
                    isOpeningRoom = roomHostUiState.isCreatingRoom,
                    onSaveRelayConfig = roomHostViewModel::saveRelayConfig,
                    onPrefillHostName = { roomHostViewModel.prefillHostNameIfBlank(justOneRecentPlayers) },
                    onOpenQrRoom = {
                        val hostName = roomHostUiState.hostNameDraft.trim()
                            .ifEmpty { justOneRecentPlayers.firstOrNull().orEmpty() }
                            .ifEmpty { "Host" }
                        val pool = justOneViewModel.getSelectedWordPool()
                        coroutineScope.launch {
                            val opened = roomHostViewModel.openJustOneRoom(
                                hostName = hostName,
                                deckLengthMode = justOneSetupState.deckLengthMode,
                                words = pool
                            )
                            if (opened) {
                                navController.navigate(AppRoutes.ROOM_HOST)
                            }
                        }
                    }
                )
            }

            composable(AppRoutes.JUST_ONE_PLAY) {
                JustOnePlayScreen(
                    activeState = justOneActiveState,
                    onSelectCardSlot = justOneViewModel::selectCardSlot,
                    onOpenWriterClueEntry = { seatIndex ->
                        navController.navigate(AppRoutes.justOneClueEntry(seatIndex))
                    },
                    onSkipWriter = justOneViewModel::skipWriter,
                    onSkipGuesser = justOneViewModel::skipGuesser,
                    onSkipCard = { justOneViewModel.skipCardInRound() },
                    onProceedToReview = justOneViewModel::proceedToClueReview,
                    onToggleClueCanceled = justOneViewModel::toggleClueCanceled,
                    onConfirmCluesForGuesser = justOneViewModel::confirmCluesForGuesser,
                    onProceedFromPaperToGuess = justOneViewModel::proceedFromPaperRevealToGuess,
                    onRecordOutcome = justOneViewModel::recordOutcome,
                    onAdvanceAfterOutcome = justOneViewModel::advanceAfterOutcome,
                    onPlayAgainSameCircle = {
                        justOneViewModel.startGame()
                    },
                    onBackToSetup = {
                        justOneViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.JUST_ONE_SETUP, inclusive = false)
                    },
                    onBackToHub = {
                        justOneViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.HOME, inclusive = false)
                    }
                )
            }

            composable(
                route = AppRoutes.JUST_ONE_CLUE_ENTRY,
                arguments = listOf(navArgument("seatIndex") { type = NavType.IntType })
            ) { entry ->
                val seatIndex = entry.arguments?.getInt("seatIndex") ?: -1
                val writer = justOneActiveState.writerStatuses.firstOrNull { it.seatIndex == seatIndex }
                val chosenWord = justOneActiveState.currentCard?.chosenWord
                val chosenSlotNumber = (justOneActiveState.currentCard?.chosenIndex ?: 0) + 1
                if (writer != null && chosenWord != null) {
                    JustOneClueEntryScreen(
                        writerName = writer.name,
                        seatIndex = seatIndex,
                        guesserName = justOneActiveState.activeGuesserName,
                        cardNumber = justOneActiveState.cardNumberInGame,
                        promptRevision = justOneActiveState.promptRevision,
                        chosenSlotNumber = chosenSlotNumber,
                        mysteryWord = chosenWord.word,
                        mysteryCategory = chosenWord.category,
                        cluesRequired = justOneActiveState.cluesPerWriter,
                        existingClues = justOneViewModel.getCluesForWriter(seatIndex),
                        onSubmitClues = { clues ->
                            justOneViewModel.submitWriterClues(seatIndex, clues)
                            navController.popBackStack()
                        },
                        onBackWithoutSaving = {
                            navController.popBackStack()
                        }
                    )
                }
            }

            // ==================== EMPIRE ROUTE ====================

            composable(AppRoutes.EMPIRE) {
                EmpireScreen(
                    uiState = empireUiState,
                    onPlayerNameInputChange = empireViewModel::updatePlayerNameInput,
                    onAddPlayerName = empireViewModel::addPlayerNameFromInput,
                    onRemovePlayerNameAt = empireViewModel::removePlayerNameAt,
                    onClearPlayerNames = empireViewModel::clearPlayerNames,
                    onToggleMaskPlayerNames = empireViewModel::toggleMaskPlayerNames,
                    onProceedToFakeNames = empireViewModel::proceedToFakeNames,
                    onBackToPlayerNames = empireViewModel::backToPlayerNames,
                    onFakeNameChange = empireViewModel::updateFakeName,
                    onSubmitFakeNamesAndShuffle = { empireViewModel.submitFakeNamesAndShuffle() },
                    onToggleEntryMarkedOff = empireViewModel::toggleEntryMarkedOff,
                    onSkipCurrentEntry = empireViewModel::skipCurrentEntry,
                    onSetBoardFilter = empireViewModel::setBoardFilter,
                    onToggleFakeHighlight = empireViewModel::toggleFakeHighlight,
                    onResetNewGame = empireViewModel::resetNewGame,
                    onBackToHub = {
                        navController.popBackStack(AppRoutes.HOME, inclusive = false)
                    }
                )
            }

            // ==================== MAFIA ROUTES ====================

            composable(AppRoutes.MAFIA_SETUP) {
                MafiaSetupScreen(
                    setupState = mafiaSetupState,
                    recentPlayers = mafiaRecentPlayers,
                    onNameInputChange = mafiaViewModel::updatePlayerNameInput,
                    onModeratorNameChange = mafiaViewModel::updateModeratorName,
                    onAddPlayerFromInput = mafiaViewModel::addPlayerFromInput,
                    onAddQuickPlayer = { name -> mafiaViewModel.addPlayerName(name) },
                    onRemoveRecentPlayer = gameViewModel::removeRecentPlayer,
                    onClearRecentPlayers = gameViewModel::clearRecentPlayers,
                    onUseRecentCircle = { mafiaViewModel.loadRecentCircleIfEmpty(mafiaRecentPlayers) },
                    onRemovePlayerAt = mafiaViewModel::removePlayerAt,
                    onMovePlayerUp = mafiaViewModel::movePlayerUp,
                    onMovePlayerDown = mafiaViewModel::movePlayerDown,
                    onClearPlayers = mafiaViewModel::clearPlayers,
                    onIncrementMafia = mafiaViewModel::incrementMafiaCount,
                    onDecrementMafia = mafiaViewModel::decrementMafiaCount,
                    onToggleDoctor = mafiaViewModel::toggleDoctor,
                    onToggleDetective = mafiaViewModel::toggleDetective,
                    onToggleGodfather = mafiaViewModel::toggleGodfather,
                    onToggleJester = mafiaViewModel::toggleJester,
                    onToggleMayor = mafiaViewModel::toggleMayor,
                    onSelectTimerSeconds = mafiaViewModel::setDiscussionTimerOption,
                    onDealRoles = {
                        if (mafiaViewModel.startRound()) {
                            navController.navigate(AppRoutes.MAFIA_PASS)
                        }
                    },
                    onBackToHub = {
                        navController.popBackStack()
                    }
                )
            }

            composable(AppRoutes.MAFIA_PASS) {
                MafiaPassRosterScreen(
                    roundState = mafiaRoundState,
                    onSelectPlayer = { playerId ->
                        navController.navigate(AppRoutes.mafiaHoldReveal(playerId))
                    },
                    onSkipPlayer = mafiaViewModel::skipRevealPlayer,
                    onProceedToModeratorHandoff = {
                        mafiaViewModel.proceedToModeratorHandoff()
                        navController.navigate(AppRoutes.MAFIA_HANDOFF)
                    },
                    onConfirmExitRound = {
                        mafiaViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.MAFIA_SETUP, inclusive = false)
                    }
                )
            }

            composable(
                route = AppRoutes.MAFIA_HOLD_REVEAL,
                arguments = listOf(navArgument("playerId") { type = NavType.StringType })
            ) { entry ->
                val playerId = entry.arguments?.getString("playerId").orEmpty()
                val player = mafiaViewModel.getPlayerById(playerId)
                if (player != null) {
                    MafiaHoldRevealScreen(
                        player = player,
                        teammates = mafiaViewModel.getMafiaTeammatesFor(player),
                        onDoneAndPass = {
                            mafiaViewModel.markPlayerViewed(player.id)
                            navController.popBackStack()
                        },
                        onSkipPlayer = {
                            mafiaViewModel.skipRevealPlayer(player.id)
                            navController.popBackStack()
                        },
                        onBackWithoutDone = {
                            navController.popBackStack()
                        }
                    )
                }
            }

            composable(AppRoutes.MAFIA_HANDOFF) {
                MafiaModeratorHandoffScreen(
                    roundState = mafiaRoundState,
                    onBeginNightOne = {
                        mafiaViewModel.beginNightPhase()
                        navController.navigate(AppRoutes.MAFIA_CONSOLE)
                    },
                    onConfirmExitRound = {
                        mafiaViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.MAFIA_SETUP, inclusive = false)
                    }
                )
            }

            composable(AppRoutes.MAFIA_CONSOLE) {
                MafiaModeratorConsoleScreen(
                    roundState = mafiaRoundState,
                    onToggleRoster = mafiaViewModel::toggleModeratorRoster,
                    onConfirmMafiaTarget = mafiaViewModel::selectMafiaTarget,
                    onConfirmDoctorSave = mafiaViewModel::selectDoctorSave,
                    onSkipDoctorSave = mafiaViewModel::skipDoctorSave,
                    onSelectDetectiveTarget = mafiaViewModel::selectDetectiveTarget,
                    onSkipDetectiveCheck = mafiaViewModel::skipDetectiveCheck,
                    onFinishDetectiveNight = mafiaViewModel::finishDetectiveAndOpenMorning,
                    onProceedFromMorning = {
                        val ended = mafiaRoundState.winner != null
                        mafiaViewModel.proceedFromMorning()
                        if (ended) {
                            navController.navigate(AppRoutes.MAFIA_RESULTS)
                        }
                    },
                    onToggleTimer = mafiaViewModel::toggleTimerRunning,
                    onResetTimer = mafiaViewModel::resetTimer,
                    onRevealMayor = mafiaViewModel::revealMayor,
                    onConfirmDayElimination = mafiaViewModel::confirmDayElimination,
                    onProceedFromDayResolution = {
                        val ended = mafiaRoundState.winner != null
                        mafiaViewModel.proceedFromDayResolution()
                        if (ended) {
                            navController.navigate(AppRoutes.MAFIA_RESULTS)
                        }
                    },
                    onConfirmExitRound = {
                        mafiaViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.MAFIA_SETUP, inclusive = false)
                    }
                )
            }

            composable(AppRoutes.MAFIA_RESULTS) {
                MafiaResultsScreen(
                    roundState = mafiaRoundState,
                    onPlayAgainSameCircle = {
                        mafiaViewModel.playAgainSameCircle()
                        navController.navigate(AppRoutes.MAFIA_PASS) {
                            popUpTo(AppRoutes.MAFIA_SETUP) { inclusive = false }
                        }
                    },
                    onEditSetup = {
                        mafiaViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.MAFIA_SETUP, inclusive = false)
                    },
                    onBackToHub = {
                        mafiaViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.HOME, inclusive = false)
                    }
                )
            }

            // ==================== ACT YOUR AGE ROUTES ====================

            composable(AppRoutes.ACT_YOUR_AGE_SETUP) {
                ActYourAgeSetupScreen(
                    setupState = actYourAgeSetupState,
                    recentPlayers = actYourAgeRecentPlayers,
                    onNameInputChange = actYourAgeViewModel::updatePlayerNameInput,
                    onAddPlayerFromInput = actYourAgeViewModel::addPlayerFromInput,
                    onAddQuickPlayer = { name -> actYourAgeViewModel.addPlayerName(name) },
                    onRemoveRecentPlayer = gameViewModel::removeRecentPlayer,
                    onClearRecentPlayers = gameViewModel::clearRecentPlayers,
                    onUseRecentCircle = { actYourAgeViewModel.loadRecentCircleIfEmpty(actYourAgeRecentPlayers) },
                    onRemovePlayerAt = actYourAgeViewModel::removePlayerAt,
                    onMovePlayerUp = actYourAgeViewModel::movePlayerUp,
                    onMovePlayerDown = actYourAgeViewModel::movePlayerDown,
                    onClearPlayers = actYourAgeViewModel::clearPlayers,
                    onSelectRotations = actYourAgeViewModel::selectRotations,
                    onStartGame = {
                        if (actYourAgeViewModel.startGame()) {
                            navController.navigate(AppRoutes.ACT_YOUR_AGE_PLAY)
                        }
                    },
                    onBackToHub = {
                        navController.popBackStack()
                    },
                    roomHostName = roomHostUiState.hostNameDraft,
                    onRoomHostNameChange = roomHostViewModel::updateHostNameDraft,
                    roomRelayUrl = roomHostUiState.relayUrl,
                    roomGuestBaseUrl = roomHostUiState.guestBaseUrl,
                    roomError = roomHostUiState.errorMessage,
                    isOpeningRoom = roomHostUiState.isCreatingRoom,
                    onSaveRelayConfig = roomHostViewModel::saveRelayConfig,
                    onPrefillHostName = { roomHostViewModel.prefillHostNameIfBlank(actYourAgeRecentPlayers) },
                    onOpenQrRoom = {
                        val hostName = roomHostUiState.hostNameDraft.trim()
                            .ifEmpty { actYourAgeRecentPlayers.firstOrNull().orEmpty() }
                            .ifEmpty { "Host" }
                        val cards = actYourAgeViewModel.getQuestionDeckSnapshot()
                        coroutineScope.launch {
                            val opened = roomHostViewModel.openActYourAgeRoom(
                                hostName = hostName,
                                rotations = actYourAgeSetupState.rotations,
                                cards = cards
                            )
                            if (opened) {
                                navController.navigate(AppRoutes.ROOM_HOST)
                            }
                        }
                    }
                )
            }

            composable(AppRoutes.ACT_YOUR_AGE_PLAY) {
                when (actYourAgeRoundState.phase) {
                    ActYourAgePhase.TURN_RESULTS -> {
                        ActYourAgeTurnResultsScreen(
                            roundState = actYourAgeRoundState,
                            onAdvanceNextTurn = actYourAgeViewModel::advanceAfterTurnResults,
                            onOverrideTurnGuess = actYourAgeViewModel::overrideTurnGuess,
                            onConfirmExitGame = {
                                actYourAgeViewModel.resetToSetup()
                                navController.popBackStack(AppRoutes.ACT_YOUR_AGE_SETUP, inclusive = false)
                            }
                        )
                    }
                    ActYourAgePhase.GAME_OVER -> {
                        ActYourAgeGameOverScreen(
                            roundState = actYourAgeRoundState,
                            onPlayAgainSameCircle = {
                                actYourAgeViewModel.playAgainSameCircle()
                            },
                            onEditSetup = {
                                actYourAgeViewModel.resetToSetup()
                                navController.popBackStack(AppRoutes.ACT_YOUR_AGE_SETUP, inclusive = false)
                            },
                            onBackToHub = {
                                actYourAgeViewModel.resetToSetup()
                                navController.popBackStack(AppRoutes.HOME, inclusive = false)
                            }
                        )
                    }
                    else -> {
                        ActYourAgePlayScreen(
                            roundState = actYourAgeRoundState,
                            onReadyForQuestions = actYourAgeViewModel::proceedFromActorRevealToQuestions,
                            onSkipActor = actYourAgeViewModel::skipActor,
                            onOpenGuesserHand = actYourAgeViewModel::openActiveGuesserHand,
                            onSelectQuestionCard = actYourAgeViewModel::selectQuestionCard,
                            onConfirmQuestionAsked = actYourAgeViewModel::confirmQuestionAskedAndDrawReplacement,
                            onSkipActiveGuesser = actYourAgeViewModel::skipActiveGuesser,
                            onSkipAndRedrawQuestions = actYourAgeViewModel::skipAndRedrawQuestions,
                            onSwapAskedQuestion = actYourAgeViewModel::swapAskedQuestion,
                            onToggleReadoutChecked = actYourAgeViewModel::toggleQuestionReadoutChecked,
                            onStartGuessing = actYourAgeViewModel::proceedFromReadoutToGuessing,
                            onOpenGuesserInput = actYourAgeViewModel::openActiveGuesserInput,
                            onAppendDigit = actYourAgeViewModel::appendGuessDigit,
                            onBackspaceDigit = actYourAgeViewModel::backspaceGuessDigit,
                            onClearGuess = actYourAgeViewModel::clearGuessInput,
                            onNudgeGuess = actYourAgeViewModel::nudgeGuessAge,
                            onSubmitGuess = actYourAgeViewModel::submitActivePlayerGuess,
                            onConfirmExitGame = {
                                actYourAgeViewModel.resetToSetup()
                                navController.popBackStack(AppRoutes.ACT_YOUR_AGE_SETUP, inclusive = false)
                            }
                        )
                    }
                }
            }

            // ==================== ONE NIGHT ULTIMATE WEREWOLF ROUTES ====================

            composable(AppRoutes.WEREWOLF_SETUP) {
                OneNightWerewolfSetupScreen(
                    setupState = werewolfSetupState,
                    recentPlayers = werewolfRecentPlayers,
                    onNameInputChange = oneNightWerewolfViewModel::updatePlayerNameInput,
                    onAddPlayerFromInput = oneNightWerewolfViewModel::addPlayerFromInput,
                    onAddQuickPlayer = { name -> oneNightWerewolfViewModel.addPlayerName(name) },
                    onRemoveRecentPlayer = gameViewModel::removeRecentPlayer,
                    onClearRecentPlayers = gameViewModel::clearRecentPlayers,
                    onUseRecentCircle = { oneNightWerewolfViewModel.loadRecentCircleIfEmpty(werewolfRecentPlayers) },
                    onRemovePlayerAt = oneNightWerewolfViewModel::removePlayerAt,
                    onMovePlayerUp = oneNightWerewolfViewModel::movePlayerUp,
                    onMovePlayerDown = oneNightWerewolfViewModel::movePlayerDown,
                    onClearPlayers = oneNightWerewolfViewModel::clearPlayers,
                    onSetRoleCount = oneNightWerewolfViewModel::setRoleCount,
                    onToggleSingleRole = oneNightWerewolfViewModel::toggleSingleRole,
                    onApplyRecommendedPreset = oneNightWerewolfViewModel::applyRecommendedPreset,
                    onSelectCuePauseSeconds = oneNightWerewolfViewModel::setCuePauseSeconds,
                    onSelectDayDiscussionSeconds = oneNightWerewolfViewModel::setDayDiscussionSeconds,
                    onToggleMute = oneNightWerewolfViewModel::toggleMute,
                    onStartGame = {
                        if (oneNightWerewolfViewModel.startGame()) {
                            navController.navigate(AppRoutes.WEREWOLF_PLAY)
                        }
                    },
                    onBackToHub = {
                        navController.popBackStack()
                    }
                )
            }

            composable(AppRoutes.WEREWOLF_PLAY) {
                OneNightWerewolfPlayScreen(
                    roundState = werewolfRoundState,
                    onRevealActivePlayerRole = oneNightWerewolfViewModel::openActivePlayerRoleCard,
                    onConfirmRoleAndPass = oneNightWerewolfViewModel::confirmRoleViewedAndPass,
                    onSkipRevealPlayer = oneNightWerewolfViewModel::skipRevealPlayer,
                    onBeginNightPhase = oneNightWerewolfViewModel::beginPassAroundNightPhase,
                    onToggleMute = oneNightWerewolfViewModel::toggleMute,
                    onSkipCuePause = oneNightWerewolfViewModel::skipCurrentCuePause,
                    onOpenNightTurn = oneNightWerewolfViewModel::openActiveNightTurn,
                    onConfirmNightTurnAndPass = oneNightWerewolfViewModel::confirmNightTurnAndPass,
                    onSkipNightTurnPlayer = oneNightWerewolfViewModel::skipNightTurnPlayer,
                    onToggleDecoySeal = oneNightWerewolfViewModel::toggleDecoySeal,
                    onLoneWolfPeekCenter = oneNightWerewolfViewModel::loneWolfPeekCenter,
                    onSeerInspectPlayer = oneNightWerewolfViewModel::seerInspectPlayer,
                    onSeerInspectCenter = oneNightWerewolfViewModel::seerInspectCenterCard,
                    onRobberSwapPlayer = oneNightWerewolfViewModel::robberSwapWithPlayer,
                    onRobberSkipSwap = oneNightWerewolfViewModel::robberSkipSwap,
                    onTroublemakerTogglePlayer = oneNightWerewolfViewModel::troublemakerTogglePlayer,
                    onTroublemakerConfirmSwap = oneNightWerewolfViewModel::troublemakerConfirmSwap,
                    onTroublemakerSkipSwap = oneNightWerewolfViewModel::troublemakerSkipSwap,
                    onDrunkSwapCenter = oneNightWerewolfViewModel::drunkSwapWithCenter,
                    onToggleRoleReference = oneNightWerewolfViewModel::toggleRoleReferenceDrawer,
                    onToggleDayTimer = oneNightWerewolfViewModel::toggleDayTimerRunning,
                    onResetDayTimer = oneNightWerewolfViewModel::resetDayTimer,
                    onBeginVoting = oneNightWerewolfViewModel::beginVotingPhase,
                    onOpenVotePicker = oneNightWerewolfViewModel::openVotePicker,
                    onSelectVoteTarget = oneNightWerewolfViewModel::selectVoteTarget,
                    onLockInVote = oneNightWerewolfViewModel::lockInCurrentPlayerVote,
                    onSkipVoter = oneNightWerewolfViewModel::skipVoter,
                    onPlayAgainSamePlayers = {
                        oneNightWerewolfViewModel.playAgainSamePlayers()
                    },
                    onEditSetup = {
                        oneNightWerewolfViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.WEREWOLF_SETUP, inclusive = false)
                    },
                    onBackToHub = {
                        oneNightWerewolfViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.HOME, inclusive = false)
                    }
                )
            }

            // ==================== HERD MENTALITY ROUTES ====================

            composable(AppRoutes.HERD_MENTALITY_SETUP) {
                HerdMentalitySetupScreen(
                    setupState = herdSetupState,
                    herdPacks = herdPacks,
                    recentPlayers = herdRecentPlayers,
                    onNameInputChange = herdMentalityViewModel::updatePlayerNameInput,
                    onAddPlayerFromInput = herdMentalityViewModel::addPlayerFromInput,
                    onAddQuickPlayer = { name -> herdMentalityViewModel.addPlayerName(name) },
                    onRemoveRecentPlayer = gameViewModel::removeRecentPlayer,
                    onClearRecentPlayers = gameViewModel::clearRecentPlayers,
                    onUseRecentCircle = { herdMentalityViewModel.loadRecentCircleIfEmpty(herdRecentPlayers) },
                    onRemovePlayerAt = herdMentalityViewModel::removePlayerAt,
                    onMovePlayerUp = herdMentalityViewModel::movePlayerUp,
                    onMovePlayerDown = herdMentalityViewModel::movePlayerDown,
                    onClearPlayers = herdMentalityViewModel::clearPlayers,
                    onTogglePack = herdMentalityViewModel::togglePackSelection,
                    onSelectAllPacks = herdMentalityViewModel::selectAllPacks,
                    onClearPacks = herdMentalityViewModel::clearPackSelection,
                    onStartPassAndPlay = {
                        if (herdMentalityViewModel.startPassAndPlayGame()) {
                            navController.navigate(AppRoutes.HERD_MENTALITY_PLAY)
                        }
                    },
                    onBackToHub = {
                        navController.popBackStack()
                    },
                    roomHostName = roomHostUiState.hostNameDraft,
                    onRoomHostNameChange = roomHostViewModel::updateHostNameDraft,
                    roomRelayUrl = roomHostUiState.relayUrl,
                    roomGuestBaseUrl = roomHostUiState.guestBaseUrl,
                    roomError = roomHostUiState.errorMessage,
                    isOpeningRoom = roomHostUiState.isCreatingRoom,
                    onSaveRelayConfig = roomHostViewModel::saveRelayConfig,
                    onPrefillHostName = { roomHostViewModel.prefillHostNameIfBlank(herdRecentPlayers) },
                    onOpenQrRoom = {
                        val hostName = roomHostUiState.hostNameDraft.trim()
                            .ifEmpty { herdRecentPlayers.firstOrNull().orEmpty() }
                            .ifEmpty { "Host" }
                        val questions = herdMentalityViewModel.getSelectedQuestionDeckSnapshot()
                        coroutineScope.launch {
                            val opened = roomHostViewModel.openHerdMentalityRoom(
                                hostName = hostName,
                                questions = questions
                            )
                            if (opened) {
                                navController.navigate(AppRoutes.ROOM_HOST)
                            }
                        }
                    }
                )
            }

            composable(AppRoutes.HERD_MENTALITY_PLAY) {
                HerdMentalityPlayScreen(
                    roundState = herdRoundState,
                    onOpenAnswerInput = herdMentalityViewModel::openActivePlayerAnswerInput,
                    onDraftAnswerChange = herdMentalityViewModel::updateDraftAnswerInput,
                    onSubmitAnswer = herdMentalityViewModel::submitActivePlayerAnswer,
                    onSkipActivePlayer = herdMentalityViewModel::skipActivePlayer,
                    onSkipQuestion = herdMentalityViewModel::skipQuestion,
                    onTapGroupForMerge = herdMentalityViewModel::tapGroupForMerge,
                    onClearMergeSelection = herdMentalityViewModel::clearMergeSelection,
                    onSplitMember = herdMentalityViewModel::splitMemberFromGroup,
                    onLockInRound = herdMentalityViewModel::lockInRoundResults,
                    onNextRound = herdMentalityViewModel::nextRound,
                    onPlayAgain = herdMentalityViewModel::playAgainSameCircle,
                    onEditSetup = {
                        herdMentalityViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.HERD_MENTALITY_SETUP, inclusive = false)
                    },
                    onBackToHub = {
                        herdMentalityViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.HOME, inclusive = false)
                    }
                )
            }

            // ==================== BLANK SLATE ROUTES ====================

            composable(AppRoutes.BLANK_SLATE_SETUP) {
                BlankSlateSetupScreen(
                    setupState = blankSlateSetupState,
                    blankSlatePacks = blankSlatePacks,
                    recentPlayers = blankSlateRecentPlayers,
                    onNameInputChange = blankSlateViewModel::updatePlayerNameInput,
                    onAddPlayerFromInput = blankSlateViewModel::addPlayerFromInput,
                    onAddQuickPlayer = { name -> blankSlateViewModel.addPlayerName(name) },
                    onRemoveRecentPlayer = gameViewModel::removeRecentPlayer,
                    onClearRecentPlayers = gameViewModel::clearRecentPlayers,
                    onUseRecentCircle = { blankSlateViewModel.loadRecentCircleIfEmpty(blankSlateRecentPlayers) },
                    onRemovePlayerAt = blankSlateViewModel::removePlayerAt,
                    onMovePlayerUp = blankSlateViewModel::movePlayerUp,
                    onMovePlayerDown = blankSlateViewModel::movePlayerDown,
                    onClearPlayers = blankSlateViewModel::clearPlayers,
                    onSelectWinTarget = blankSlateViewModel::setWinTargetPoints,
                    onTogglePack = blankSlateViewModel::togglePackSelection,
                    onSelectAllPacks = blankSlateViewModel::selectAllPacks,
                    onClearPacks = blankSlateViewModel::clearPackSelection,
                    onStartPassAndPlay = {
                        if (blankSlateViewModel.startPassAndPlayGame()) {
                            navController.navigate(AppRoutes.BLANK_SLATE_PLAY)
                        }
                    },
                    onBackToHub = {
                        navController.popBackStack()
                    },
                    roomHostName = roomHostUiState.hostNameDraft,
                    onRoomHostNameChange = roomHostViewModel::updateHostNameDraft,
                    roomRelayUrl = roomHostUiState.relayUrl,
                    roomGuestBaseUrl = roomHostUiState.guestBaseUrl,
                    roomError = roomHostUiState.errorMessage,
                    isOpeningRoom = roomHostUiState.isCreatingRoom,
                    onSaveRelayConfig = roomHostViewModel::saveRelayConfig,
                    onPrefillHostName = { roomHostViewModel.prefillHostNameIfBlank(blankSlateRecentPlayers) },
                    onOpenQrRoom = {
                        val hostName = roomHostUiState.hostNameDraft.trim()
                            .ifEmpty { blankSlateRecentPlayers.firstOrNull().orEmpty() }
                            .ifEmpty { "Host" }
                        val cues = blankSlateViewModel.getSelectedCueDeckSnapshot()
                        coroutineScope.launch {
                            val opened = roomHostViewModel.openBlankSlateRoom(
                                hostName = hostName,
                                cues = cues,
                                winTargetPoints = blankSlateSetupState.winTargetPoints
                            )
                            if (opened) {
                                navController.navigate(AppRoutes.ROOM_HOST)
                            }
                        }
                    }
                )
            }

            composable(AppRoutes.BLANK_SLATE_PLAY) {
                BlankSlatePlayScreen(
                    roundState = blankSlateRoundState,
                    onOpenAnswerInput = blankSlateViewModel::openActivePlayerAnswerInput,
                    onDraftAnswerChange = blankSlateViewModel::updateDraftAnswerInput,
                    onSubmitAnswer = blankSlateViewModel::submitActivePlayerAnswer,
                    onSkipActivePlayer = blankSlateViewModel::skipActivePlayer,
                    onSkipCue = blankSlateViewModel::skipCue,
                    onTapGroupForMerge = blankSlateViewModel::tapGroupForMerge,
                    onClearMergeSelection = blankSlateViewModel::clearMergeSelection,
                    onSplitMember = blankSlateViewModel::splitMemberFromGroup,
                    onLockInRound = blankSlateViewModel::lockInRoundResults,
                    onNextRound = blankSlateViewModel::nextRound,
                    onPlayAgain = blankSlateViewModel::playAgainSameCircle,
                    onEditSetup = {
                        blankSlateViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.BLANK_SLATE_SETUP, inclusive = false)
                    },
                    onBackToHub = {
                        blankSlateViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.HOME, inclusive = false)
                    }
                )
            }

            // ==================== UTILITY TOOL ROUTES ====================

            composable(AppRoutes.SCORECARD) {
                ScorecardScreen(
                    state = scorecardState,
                    recentPlayers = recentPlayers,
                    onAddPlayersFromText = scorecardViewModel::addPlayersFromText,
                    onLoadRecentCircle = scorecardViewModel::loadRecentCircle,
                    onRenamePlayer = scorecardViewModel::renamePlayer,
                    onRemovePlayer = scorecardViewModel::removePlayer,
                    onMovePlayer = scorecardViewModel::movePlayer,
                    onSetTargetScoreFromText = scorecardViewModel::setTargetScoreFromText,
                    onClearTargetScore = scorecardViewModel::clearTargetScore,
                    onSetTargetRoundsFromText = scorecardViewModel::setTargetRoundsFromText,
                    onClearTargetRounds = scorecardViewModel::clearTargetRounds,
                    onSetWinMode = scorecardViewModel::setWinMode,
                    onSetSortMode = scorecardViewModel::setSortMode,
                    onSetFillZerosOnNextRound = scorecardViewModel::setFillZerosOnNextRound,
                    onNextRound = scorecardViewModel::advanceToNextRound,
                    onRemoveLastRound = scorecardViewModel::removeLastRound,
                    onSetScore = scorecardViewModel::setScore,
                    onResetScoresWithPlayers = scorecardViewModel::resetScoresWithPlayers,
                    onClearAll = scorecardViewModel::clearAll,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.GROUPING_TOOL) {
                GroupingToolScreen(
                    state = groupingToolState,
                    recentPlayers = recentPlayers,
                    onNamesTextChange = groupingToolViewModel::updateNamesText,
                    onAppendRecentCircle = groupingToolViewModel::appendRecentCircle,
                    onSelectMode = groupingToolViewModel::setMode,
                    onValueChange = groupingToolViewModel::setValue,
                    onSelectRemainderMode = groupingToolViewModel::setRemainderMode,
                    onRandomize = groupingToolViewModel::randomizeGroups,
                    onClearGroupsOnly = groupingToolViewModel::clearGroupsOnly,
                    onClearAll = groupingToolViewModel::clearAll,
                    onBack = { navController.popBackStack() }
                )
            }

            // ==================== OWN-DEVICE QR ROOM HOST ROUTE ====================

            composable(AppRoutes.ROOM_HOST) {
                RoomHostScreen(
                    roomState = roomState,
                    connectionStatus = roomConnectionStatus,
                    uiState = roomHostUiState,
                    viewModel = roomHostViewModel,
                    onExitRoomToSetup = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
