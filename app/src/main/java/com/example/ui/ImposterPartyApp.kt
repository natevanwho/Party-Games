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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.ui.screens.EmpireScreen
import com.example.ui.screens.HoldRevealScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.JustOneClueEntryScreen
import com.example.ui.screens.JustOnePlayScreen
import com.example.ui.screens.JustOneSetupScreen
import com.example.ui.screens.PacksScreen
import com.example.ui.screens.PassAndPlayScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.SpeakingOrderScreen
import com.example.ui.screens.VotingScreen
import com.example.ui.viewmodel.EmpireViewModel
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.JustOneViewModel
import com.example.ui.viewmodel.PacksViewModel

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

    fun holdReveal(playerId: String): String = "hold_reveal/$playerId"
    fun justOneClueEntry(seatIndex: Int): String = "just_one_clue/$seatIndex"
}

@Composable
fun ImposterPartyApp(
    gameViewModel: GameViewModel,
    justOneViewModel: JustOneViewModel,
    empireViewModel: EmpireViewModel,
    packsViewModel: PacksViewModel
) {
    val navController = rememberNavController()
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

    val allPacks by packsViewModel.allPacks.collectAsStateWithLifecycle()
    val editorState by packsViewModel.editorState.collectAsStateWithLifecycle()
    val catalogSyncStatus by packsViewModel.catalogSyncStatus.collectAsStateWithLifecycle()
    val sourceDialogState by packsViewModel.sourceDialogState.collectAsStateWithLifecycle()
    val syncPreferences by packsViewModel.syncPreferences.collectAsStateWithLifecycle()
    val hasPlayedHistory by packsViewModel.hasPlayedHistory.collectAsStateWithLifecycle()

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
                    onProceedToOrder = {
                        gameViewModel.proceedToDiscussionOrder()
                        navController.navigate(AppRoutes.SPEAKING_ORDER)
                    },
                    onConfirmExitRound = {
                        gameViewModel.resetToSetup()
                        navController.popBackStack(AppRoutes.SETUP, inclusive = false)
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
                        onDoneAndPass = { submittedAnswer ->
                            gameViewModel.markPlayerViewed(player.id, submittedAnswer)
                            navController.popBackStack()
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
                    onReshuffleBoard = empireViewModel::reshuffleBoard,
                    onToggleEntryMarkedOff = empireViewModel::toggleEntryMarkedOff,
                    onSetBoardFilter = empireViewModel::setBoardFilter,
                    onToggleFakeHighlight = empireViewModel::toggleFakeHighlight,
                    onResetMarksAndReshuffle = empireViewModel::resetMarksAndReshuffle,
                    onResetNewGame = empireViewModel::resetNewGame,
                    onBackToHub = {
                        navController.popBackStack(AppRoutes.HOME, inclusive = false)
                    }
                )
            }
        }
    }
}
