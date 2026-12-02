package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EmpireBoardFilter
import com.example.data.model.EmpirePhase
import com.example.ui.components.CircleOrderBadge
import com.example.ui.components.EmpireGameBadge
import com.example.ui.components.EmpireHowToPlaySheet
import com.example.ui.components.EndRoundConfirmDialog
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelPill
import com.example.ui.viewmodel.EmpireUiState

@Composable
fun EmpireScreen(
    uiState: EmpireUiState,
    onPlayerNameInputChange: (String) -> Unit,
    onAddPlayerName: () -> Unit,
    onRemovePlayerNameAt: (Int) -> Unit,
    onClearPlayerNames: () -> Unit,
    onToggleMaskPlayerNames: () -> Unit,
    onProceedToFakeNames: () -> Unit,
    onBackToPlayerNames: () -> Unit,
    onFakeNameChange: (Int, String) -> Unit,
    onSubmitFakeNamesAndShuffle: () -> Unit,
    onReshuffleBoard: () -> Unit,
    onToggleEntryMarkedOff: (String) -> Unit,
    onSetBoardFilter: (EmpireBoardFilter) -> Unit,
    onToggleFakeHighlight: () -> Unit,
    onResetMarksAndReshuffle: () -> Unit,
    onResetNewGame: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showGuideSheet by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var showNewGameConfirm by remember { mutableStateOf(false) }

    val handleBackNavigation: () -> Unit = {
        when (uiState.phase) {
            EmpirePhase.ENTER_FAKE_NAMES -> onBackToPlayerNames()
            EmpirePhase.PLAY_BOARD -> showLeaveConfirm = true
            EmpirePhase.ENTER_PLAYER_NAMES -> {
                if (uiState.hasActiveSession) {
                    showLeaveConfirm = true
                } else {
                    onBackToHub()
                }
            }
        }
    }

    BackHandler(onBack = handleBackNavigation)

    if (showGuideSheet) {
        EmpireHowToPlaySheet(onDismiss = { showGuideSheet = false })
    }

    if (showLeaveConfirm) {
        EndRoundConfirmDialog(
            onConfirmLeave = {
                showLeaveConfirm = false
                onResetNewGame()
                onBackToHub()
            },
            onDismiss = { showLeaveConfirm = false },
            title = "Leave Empire?",
            body = "Returning to the home screen will clear the entered names and current board."
        )
    }

    if (showNewGameConfirm) {
        EndRoundConfirmDialog(
            onConfirmLeave = {
                showNewGameConfirm = false
                onResetNewGame()
            },
            onDismiss = { showNewGameConfirm = false },
            title = "Start a New Empire Game?",
            body = "This will clear the current names and let everyone submit new names."
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            EmpireTopHeader(
                phase = uiState.phase,
                onBack = handleBackNavigation,
                onShowGuide = { showGuideSheet = true }
            )

            when (uiState.phase) {
                EmpirePhase.ENTER_PLAYER_NAMES -> {
                    EmpirePlayerNamesPhase(
                        uiState = uiState,
                        onPlayerNameInputChange = onPlayerNameInputChange,
                        onAddPlayerName = onAddPlayerName,
                        onRemovePlayerNameAt = onRemovePlayerNameAt,
                        onClearPlayerNames = onClearPlayerNames,
                        onToggleMaskPlayerNames = onToggleMaskPlayerNames,
                        onProceedToFakeNames = onProceedToFakeNames,
                        modifier = Modifier.weight(1f)
                    )
                }

                EmpirePhase.ENTER_FAKE_NAMES -> {
                    EmpireFakeNamesPhase(
                        uiState = uiState,
                        onFakeNameChange = onFakeNameChange,
                        onBackToPlayerNames = onBackToPlayerNames,
                        onSubmitFakeNamesAndShuffle = onSubmitFakeNamesAndShuffle,
                        modifier = Modifier.weight(1f)
                    )
                }

                EmpirePhase.PLAY_BOARD -> {
                    EmpirePlayBoard(
                        uiState = uiState,
                        onReshuffleBoard = onReshuffleBoard,
                        onToggleEntryMarkedOff = onToggleEntryMarkedOff,
                        onSetBoardFilter = onSetBoardFilter,
                        onToggleFakeHighlight = onToggleFakeHighlight,
                        onResetMarksAndReshuffle = onResetMarksAndReshuffle,
                        onRequestNewGame = { showNewGameConfirm = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmpireTopHeader(
    phase: EmpirePhase,
    onBack: () -> Unit,
    onShowGuide: () -> Unit
) {
    val subtitle = when (phase) {
        EmpirePhase.ENTER_PLAYER_NAMES -> "Step 1 of 2 · Player-Given Names"
        EmpirePhase.ENTER_FAKE_NAMES -> "Step 2 of 2 · Host's 3 Fake Names"
        EmpirePhase.PLAY_BOARD -> "Shuffled List · Tap to Mark Off"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("empire_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back"
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        EmpireGameBadge(size = 42.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.empire_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(
            onClick = onShowGuide,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("empire_help_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                contentDescription = "How to play Empire"
            )
        }
    }
}

@Composable
private fun EmpirePlayerNamesPhase(
    uiState: EmpireUiState,
    onPlayerNameInputChange: (String) -> Unit,
    onAddPlayerName: () -> Unit,
    onRemovePlayerNameAt: (Int) -> Unit,
    onClearPlayerNames: () -> Unit,
    onToggleMaskPlayerNames: () -> Unit,
    onProceedToFakeNames: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                PastelCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.empire_player_names_heading),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            PastelPill(
                                text = "${uiState.realNames.size} added",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }

                        Text(
                            text = stringResource(R.string.empire_player_names_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = uiState.playerNameInput,
                                onValueChange = onPlayerNameInputChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("empire_player_name_input"),
                                label = { Text("Person or character") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { onAddPlayerName() }
                                ),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                                    focusedLabelColor = MaterialTheme.colorScheme.tertiary
                                )
                            )
                            Button(
                                onClick = onAddPlayerName,
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("empire_add_name_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add")
                            }
                        }

                        if (!uiState.inputError.isNullOrBlank()) {
                            Text(
                                text = uiState.inputError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            if (uiState.realNames.isEmpty()) {
                item {
                    PastelCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        cornerRadius = 20.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Ready for names",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Go around the room and have each person whisper or tell you a famous or fictional name. Add at least ${EmpireUiState.MIN_EMPIRE_PLAYER_NAMES} names to continue.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Collected Names (${uiState.realNames.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = onToggleMaskPlayerNames,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("empire_mask_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (uiState.maskPlayerNames) {
                                        Icons.Rounded.Visibility
                                    } else {
                                        Icons.Rounded.VisibilityOff
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (uiState.maskPlayerNames) "Show List" else "Mask List")
                            }
                            TextButton(
                                onClick = onClearPlayerNames,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("empire_clear_names_button")
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = uiState.realNames,
                    key = { index, name -> "${index}_$name" }
                ) { index, name ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircleOrderBadge(
                                number = index + 1,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (uiState.maskPlayerNames) "••••••••" else name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onRemovePlayerNameAt(index) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("empire_remove_name_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove $name",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!uiState.canProceedToFakeNames) {
                    val remaining = EmpireUiState.MIN_EMPIRE_PLAYER_NAMES - uiState.realNames.size
                    Text(
                        text = "Add $remaining more ${if (remaining == 1) "name" else "names"} to unlock the 3 fake names step.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onProceedToFakeNames,
                    enabled = uiState.canProceedToFakeNames,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("empire_to_fake_names_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Text(
                        text = "Done Entering · Add 3 Fake Names",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmpireFakeNamesPhase(
    uiState: EmpireUiState,
    onFakeNameChange: (Int, String) -> Unit,
    onBackToPlayerNames: () -> Unit,
    onSubmitFakeNamesAndShuffle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val totalCount = uiState.realNames.size + EmpireUiState.REQUIRED_FAKE_NAMES

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                PastelCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                    borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PastelPill(
                                text = "Host Only",
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            )
                            PastelPill(
                                text = "${uiState.realNames.size} player names locked",
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = stringResource(R.string.empire_fake_names_heading),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = stringResource(R.string.empire_fake_names_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PastelCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.fakeName1,
                            onValueChange = { onFakeNameChange(0, it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empire_fake_name_1"),
                            label = { Text("Fake Name #1") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                                focusedLabelColor = MaterialTheme.colorScheme.tertiary
                            )
                        )

                        OutlinedTextField(
                            value = uiState.fakeName2,
                            onValueChange = { onFakeNameChange(1, it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empire_fake_name_2"),
                            label = { Text("Fake Name #2") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                                focusedLabelColor = MaterialTheme.colorScheme.tertiary
                            )
                        )

                        OutlinedTextField(
                            value = uiState.fakeName3,
                            onValueChange = { onFakeNameChange(2, it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empire_fake_name_3"),
                            label = { Text("Fake Name #3") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    onSubmitFakeNamesAndShuffle()
                                }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                                focusedLabelColor = MaterialTheme.colorScheme.tertiary
                            )
                        )

                        if (!uiState.inputError.isNullOrBlank()) {
                            Text(
                                text = uiState.inputError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Text(
                                text = "On the next screen, these 3 fake names will be highlighted in a different color so only you know which ones are fake.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToPlayerNames,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("empire_fake_back_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Back")
                }
                Button(
                    onClick = onSubmitFakeNamesAndShuffle,
                    enabled = uiState.canSubmitFakeNames,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("empire_shuffle_start_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Shuffle $totalCount Names",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
