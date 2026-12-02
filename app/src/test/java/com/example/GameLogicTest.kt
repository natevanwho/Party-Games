package com.example

import com.example.data.catalog.BuiltInContentCatalog
import com.example.data.model.ContentPack
import com.example.data.model.EmpirePhase
import com.example.data.model.GameMode
import com.example.data.model.JustOneClue
import com.example.data.model.JustOneDeckLengthMode
import com.example.data.model.JustOneOutcome
import com.example.data.model.PackTargetGame
import com.example.data.model.PlayerRole
import com.example.data.model.QuestionItem
import com.example.data.model.WordItem
import com.example.data.model.areJustOneWordsSimilar
import com.example.data.model.autoFlagDuplicateClues
import com.example.data.model.buildShuffledEmpireList
import com.example.data.model.clueStemKey
import com.example.data.model.cluesMatchMysteryWord
import com.example.data.model.isSimpleNumberQuestion
import com.example.data.model.isSingleWordClueValid
import com.example.data.model.resolveJustOneDeckSize
import com.example.data.model.validateEmpireFakeNames
import com.example.data.repository.filterUnseenRemoteQuestions
import com.example.data.repository.filterUnseenRemoteWords
import com.example.data.sync.formatCatalogSourceDisplay
import com.example.data.sync.resolveGitHubCatalogUrl
import com.example.ui.screens.computeJustOneTierTitle
import com.example.ui.viewmodel.ActiveRoundState
import com.example.ui.viewmodel.EmpireViewModel
import com.example.ui.viewmodel.applyJustOneScoreStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameLogicTest {

    @Test
    fun `speaking order preserves exact circle sequence from random starter`() {
        val players = listOf("Alice", "Bob", "Charlie", "Diana", "Eli").mapIndexed { i, name ->
            PlayerRole(id = "p$i", name = name, circleIndex = i, isImposter = i == 1)
        }
        val state = ActiveRoundState(
            players = players,
            starterIndex = 3 // Diana
        )

        val orderNames = state.speakingOrder.map { it.name }
        assertEquals(listOf("Diana", "Eli", "Alice", "Bob", "Charlie"), orderNames)
    }

    @Test
    fun `supports more than 16 players in circle order`() {
        val players = (1..25).map { num ->
            PlayerRole(id = "p$num", name = "Player $num", circleIndex = num - 1, isImposter = num <= 5)
        }
        val state = ActiveRoundState(
            players = players,
            starterIndex = 23 // Player 24
        )
        assertEquals(25, state.speakingOrder.size)
        assertEquals("Player 24", state.speakingOrder.first().name)
        assertEquals("Player 23", state.speakingOrder.last().name)
    }

    @Test
    fun `turnPositionFor maps circle seats without reordering players list`() {
        val players = listOf("Alice", "Bob", "Charlie", "Diana", "Eli").mapIndexed { i, name ->
            PlayerRole(id = "p$i", name = name, circleIndex = i, isImposter = i == 1, submittedAnswer = "Ans $name")
        }
        val state = ActiveRoundState(
            players = players,
            starterIndex = 3 // Diana (Seat #4)
        )

        // List stays in exact entered order: Alice, Bob, Charlie, Diana, Eli
        assertEquals(listOf("Alice", "Bob", "Charlie", "Diana", "Eli"), state.players.map { it.name })
        // Turns follow circle from starter Diana: Alice=3, Bob=4, Charlie=5, Diana=1, Eli=2
        assertEquals(listOf(3, 4, 5, 1, 2), state.players.map { state.turnPositionFor(it) })
        assertEquals("Ans Diana", state.players[3].submittedAnswer)
    }

    @Test
    fun `built-in catalog has clean non-empty words and questions packs including holidays`() {
        val wordPacks = BuiltInContentCatalog.builtInPacks.filter { it.mode == GameMode.WORDS }
        val questionPacks = BuiltInContentCatalog.builtInPacks.filter { it.mode == GameMode.QUESTIONS }

        assertTrue(wordPacks.isNotEmpty())
        assertTrue(questionPacks.isNotEmpty())
        assertTrue(wordPacks.any { it.id == "builtin_words_holidays" && it.wordItems.size >= 15 })
        assertTrue(questionPacks.any { it.id == "builtin_q_gettogethers" && it.questionItems.size >= 15 })
        assertTrue(wordPacks.all { it.wordItems.isNotEmpty() })
        assertTrue(questionPacks.all { pack ->
            pack.questionItems.isNotEmpty() && pack.questionItems.all {
                it.mainQuestion.isNotBlank() &&
                    it.imposterQuestion.isNotBlank() &&
                    it.mainQuestion != it.imposterQuestion &&
                    !isSimpleNumberQuestion(it.mainQuestion) &&
                    !isSimpleNumberQuestion(it.imposterQuestion)
            }
        })
    }

    @Test
    fun `isSimpleNumberQuestion flags number-answer prompts and allows descriptive ones`() {
        assertTrue(isSimpleNumberQuestion("How many slices of pizza can you eat?"))
        assertTrue(isSimpleNumberQuestion("On a scale of 1 to 10, how spicy do you like food?"))
        assertTrue(isSimpleNumberQuestion("What number are you thinking of right now?"))
        assertFalse(isSimpleNumberQuestion("What's a small purchase under $10 that always brightens your day?"))
        assertFalse(isSimpleNumberQuestion("What topping belongs on your ideal pizza?"))
    }

    @Test
    fun `content pack unplayedCount defaults to itemCount and clamps overrides`() {
        val words = (1..10).map { WordItem(id = "w$it", category = "Test", word = "Word$it") }
        val defaultPack = ContentPack(
            id = "p_default",
            title = "Default",
            description = "Desc",
            mode = GameMode.WORDS,
            wordItems = words
        )
        assertEquals(10, defaultPack.unplayedCount)
        assertEquals(0, defaultPack.copy(unplayedCountOverride = -3).unplayedCount)
        assertEquals(10, defaultPack.copy(unplayedCountOverride = 25).unplayedCount)
        assertEquals(4, defaultPack.copy(unplayedCountOverride = 4).unplayedCount)
    }

    @Test
    fun `resolveGitHubCatalogUrl and formatCatalogSourceDisplay normalize repo and URL inputs`() {
        assertEquals(
            "https://raw.githubusercontent.com/natevanwho/Party-Games/main/catalog.json",
            resolveGitHubCatalogUrl("")
        )
        assertEquals(
            "https://raw.githubusercontent.com/natevanwho/Party-Games/main/catalog.json",
            resolveGitHubCatalogUrl("natevanwho/Party-Games")
        )
        assertEquals(
            "https://raw.githubusercontent.com/natevanwho/Party-Games/main/catalog.json",
            resolveGitHubCatalogUrl("https://github.com/natevanwho/Party-Games")
        )
        assertEquals(
            "https://example.com/custom/catalog.json",
            resolveGitHubCatalogUrl("https://example.com/custom/catalog.json")
        )
        assertEquals(
            "natevanwho/Party-Games",
            formatCatalogSourceDisplay("https://raw.githubusercontent.com/natevanwho/Party-Games/main/catalog.json")
        )
    }

    @Test
    fun `just one built-in word packs are single-word and strictly disjoint from imposter words`() {
        val imposterWordPacks = BuiltInContentCatalog.builtInPacks
            .filter { it.mode == GameMode.WORDS && it.targetGame == PackTargetGame.IMPOSTER }
        val justOneWordPacks = BuiltInContentCatalog.builtInPacks
            .filter { it.mode == GameMode.WORDS && it.targetGame == PackTargetGame.JUST_ONE }

        assertTrue(imposterWordPacks.size >= 6)
        assertTrue(justOneWordPacks.size >= 6)

        val imposterWordsLower = imposterWordPacks.flatMap { it.wordItems }
            .map { it.word.trim().lowercase() }
            .toSet()
        val justOneWords = justOneWordPacks.flatMap { it.wordItems }

        assertTrue(justOneWords.all { isSingleWordClueValid(it.word) })
        assertTrue(justOneWords.none { it.word.trim().lowercase() in imposterWordsLower })
        assertTrue(imposterWordPacks.all { it.isForImposter() && !it.isForJustOne() })
        assertTrue(justOneWordPacks.all { it.isForJustOne() && !it.isForImposter() })
    }

    @Test
    fun `filterUnseenRemoteWords and Questions deduplicate plurals, cross-game words, and number prompts`() {
        val existingJustOnePack = ContentPack(
            id = "builtin_jo_everyday",
            title = "Everyday",
            description = "Desc",
            mode = GameMode.WORDS,
            targetGame = PackTargetGame.JUST_ONE,
            wordItems = listOf(WordItem("w1", "Everyday", "Lantern"))
        )

        val filteredWords = filterUnseenRemoteWords(
            existingPack = existingJustOnePack,
            remoteWords = listOf(
                WordItem("r1", "Everyday", "lanterns"), // plural duplicate of existing
                WordItem("r2", "Everyday", "Ice Cream"), // multi-word invalid for Just One
                WordItem("r3", "Everyday", "Espresso"), // matches crossGameWords
                WordItem("r4", "Everyday", "Compass"), // valid new
                WordItem("r5", "Everyday", "Compasses") // plural duplicate inside incoming batch
            ),
            crossGameWords = listOf("Espresso", "Pizza")
        )
        assertEquals(listOf("Compass"), filteredWords.map { it.word })

        val existingQuestionPack = ContentPack(
            id = "builtin_q_gettogethers",
            title = "Get-Togethers",
            description = "Desc",
            mode = GameMode.QUESTIONS,
            targetGame = PackTargetGame.IMPOSTER,
            questionItems = listOf(
                QuestionItem(
                    id = "q1",
                    category = "Get-Togethers",
                    mainQuestion = "What appetizer disappears first?",
                    imposterQuestion = "What chore do you put off longest?"
                )
            )
        )

        val filteredQuestions = filterUnseenRemoteQuestions(
            existingPack = existingQuestionPack,
            remoteQuestions = listOf(
                QuestionItem("rq1", "Get-Togethers", "What appetizer disappears first?", "Different imposter"), // duplicate
                QuestionItem("rq2", "Get-Togethers", "How many tacos can you eat?", "What is your favorite taco?"), // number prompt
                QuestionItem("rq3", "Get-Togethers", "What board game starts friendly debates?", "What household appliance confuses guests?")
            )
        )
        assertEquals(
            listOf("What board game starts friendly debates?"),
            filteredQuestions.map { it.mainQuestion }
        )
    }

    @Test
    fun `just one duplicate clue flagging catches plurals suffixes and mystery word matches`() {
        assertEquals("boat", clueStemKey("Boats"))
        assertEquals("story", clueStemKey("Stories"))
        assertEquals("run", clueStemKey("Running"))

        val clues = listOf(
            JustOneClue("c1", 1, "Alice", 1, "Ship"),
            JustOneClue("c2", 2, "Bob", 1, "ships"),
            JustOneClue("c3", 3, "Cara", 1, "Sailboat"),
            JustOneClue("c4", 4, "Dan", 1, "Ocean")
        )
        val flagged = autoFlagDuplicateClues(clues, mysteryWord = "Sailboat")

        assertTrue(flagged[0].isCanceled) // Ship matches ships
        assertTrue(flagged[1].isCanceled) // ships matches Ship
        assertTrue(flagged[2].isCanceled) // Sailboat matches mystery word
        assertFalse(flagged[3].isCanceled) // Ocean survives
    }

    @Test
    fun `just one scoring counts correct skip and wrong one card at a time without penalty`() {
        val correctStep = applyJustOneScoreStep(wonCount = 4, deckRemaining = 10, outcome = JustOneOutcome.CORRECT)
        assertEquals(5, correctStep.nextWonCount)
        assertEquals(9, correctStep.nextDeckRemaining)
        assertEquals(1, correctStep.deckCardsConsumed)
        assertFalse(correctStep.extraPenaltyFromWonPile)

        val skipStep = applyJustOneScoreStep(wonCount = 5, deckRemaining = 9, outcome = JustOneOutcome.SKIPPED)
        assertEquals(5, skipStep.nextWonCount)
        assertEquals(8, skipStep.nextDeckRemaining)
        assertEquals(1, skipStep.deckCardsConsumed)

        val wrongStep = applyJustOneScoreStep(wonCount = 5, deckRemaining = 8, outcome = JustOneOutcome.WRONG)
        assertEquals(5, wrongStep.nextWonCount)
        assertEquals(7, wrongStep.nextDeckRemaining)
        assertEquals(1, wrongStep.deckCardsConsumed)
        assertFalse(wrongStep.extraPenaltyFromWonPile)

        val lastCardWrong = applyJustOneScoreStep(wonCount = 5, deckRemaining = 1, outcome = JustOneOutcome.WRONG)
        assertEquals(5, lastCardWrong.nextWonCount)
        assertEquals(0, lastCardWrong.nextDeckRemaining)
        assertEquals(1, lastCardWrong.deckCardsConsumed)
        assertFalse(lastCardWrong.extraPenaltyFromWonPile)
    }

    @Test
    fun `just one deck length scales to 2 turns per player for 8 plus players`() {
        assertEquals(13, resolveJustOneDeckSize(5, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS))
        assertEquals(13, resolveJustOneDeckSize(7, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS))
        assertEquals(16, resolveJustOneDeckSize(8, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS))
        assertEquals(20, resolveJustOneDeckSize(10, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS))

        assertEquals(13, resolveJustOneDeckSize(9, JustOneDeckLengthMode.CLASSIC_13))
        assertEquals(6, resolveJustOneDeckSize(3, JustOneDeckLengthMode.TWO_TURNS_EACH))
        assertEquals(14, resolveJustOneDeckSize(7, JustOneDeckLengthMode.TWO_TURNS_EACH))
        assertEquals(18, resolveJustOneDeckSize(9, JustOneDeckLengthMode.TWO_TURNS_EACH))

        assertEquals("Perfect Score! Unbeatable!", computeJustOneTierTitle(16, 16))
        assertEquals("Incredible! Just One Masters!", computeJustOneTierTitle(14, 16))
        assertEquals("Great Team! Solid Score!", computeJustOneTierTitle(11, 16))
        assertEquals("Good Effort! Try Higher!", computeJustOneTierTitle(8, 16))
    }

    @Test
    fun `just one duplicate matching catches slight misspellings without flagging unrelated words`() {
        // Double letters, ph/f, adjacent swaps, missing/wrong vowels
        assertTrue(areJustOneWordsSimilar("Pizza", "Piza"))
        assertTrue(areJustOneWordsSimilar("Dolphin", "Dolfin"))
        assertTrue(areJustOneWordsSimilar("Restaurant", "Restaraunt"))
        assertTrue(areJustOneWordsSimilar("Restuarant", "Restaurant"))
        assertTrue(areJustOneWordsSimilar("Marshmallow", "Marshmellow"))
        assertTrue(areJustOneWordsSimilar("Weird", "Wierd"))
        assertTrue(areJustOneWordsSimilar("Octopus", "Octapus"))
        assertTrue(areJustOneWordsSimilar("Giraffe", "Girafe"))
        assertTrue(cluesMatchMysteryWord("Flamenngo", "Flamingo"))

        // Distinct short or rhyming words should NOT auto-cancel
        assertFalse(areJustOneWordsSimilar("Cat", "Car"))
        assertFalse(areJustOneWordsSimilar("Boat", "Coat"))
        assertFalse(areJustOneWordsSimilar("Cake", "Bake"))
        assertFalse(areJustOneWordsSimilar("Good", "God"))
        assertFalse(areJustOneWordsSimilar("Mountain", "Fountain"))

        val clues = listOf(
            JustOneClue("c1", 1, "Alice", 1, "Balloons"),
            JustOneClue("c2", 2, "Bob", 1, "Baloon"),
            JustOneClue("c3", 3, "Cara", 1, "Flamengo"),
            JustOneClue("c4", 4, "Dan", 1, "Beach")
        )
        val flagged = autoFlagDuplicateClues(clues, mysteryWord = "Flamingo")
        assertTrue(flagged[0].isCanceled) // Balloons matches Baloon
        assertTrue(flagged[1].isCanceled) // Baloon matches Balloons
        assertTrue(flagged[2].isCanceled) // Flamengo matches mystery word Flamingo
        assertFalse(flagged[3].isCanceled) // Beach survives
    }

    @Test
    fun `empire validation rejects blank or duplicate fake names and accepts 3 unique fakes`() {
        val realNames = listOf("Einstein", "Taylor Swift", "Spider-Man", "Beyonce")

        assertNotNull(validateEmpireFakeNames(realNames, listOf("Cleopatra", "Sherlock", "")))
        assertNotNull(validateEmpireFakeNames(realNames, listOf("Cleopatra", "cleopatra", "Mozart")))
        assertNotNull(validateEmpireFakeNames(realNames, listOf("Cleopatra", "einstein", "Mozart")))
        assertNull(validateEmpireFakeNames(realNames, listOf("Cleopatra", "Sherlock Holmes", "Mozart")))
    }

    @Test
    fun `empire shuffle combines real names and 3 fake names preserving fake flags`() {
        val realNames = listOf("Einstein", "Taylor Swift", "Spider-Man", "Beyonce")
        val fakeNames = listOf("Cleopatra", "Sherlock Holmes", "Mozart")

        val entries = buildShuffledEmpireList(realNames, fakeNames)

        assertEquals(7, entries.size)
        assertEquals(4, entries.count { !it.isFake })
        assertEquals(3, entries.count { it.isFake })
        assertTrue(entries.all { !it.isMarkedOff })
        assertEquals(
            (realNames + fakeNames).toSet(),
            entries.map { it.name }.toSet()
        )
        assertEquals(
            fakeNames.toSet(),
            entries.filter { it.isFake }.map { it.name }.toSet()
        )
    }

    @Test
    fun `empire view model steps through names, 3 fakes, shuffle, and mark off`() {
        val vm = EmpireViewModel()

        listOf("Einstein", "Taylor Swift", "einstein", "Spider-Man", "Darth Vader").forEach { name ->
            vm.updatePlayerNameInput(name)
            vm.addPlayerNameFromInput()
        }
        // Duplicate "einstein" rejected, 4 unique real names kept
        assertEquals(4, vm.uiState.value.realNames.size)

        vm.proceedToFakeNames()
        assertEquals(EmpirePhase.ENTER_FAKE_NAMES, vm.uiState.value.phase)

        vm.updateFakeName(0, "Cleopatra")
        vm.updateFakeName(1, "Mozart")
        vm.updateFakeName(2, "Sherlock Holmes")
        assertTrue(vm.submitFakeNamesAndShuffle())

        val boardState = vm.uiState.value
        assertEquals(EmpirePhase.PLAY_BOARD, boardState.phase)
        assertEquals(7, boardState.totalCount)
        assertEquals(7, boardState.remainingCount)
        assertEquals(3, boardState.remainingFakeCount)
        assertTrue(boardState.showFakeHighlight)

        val firstFake = boardState.shuffledEntries.first { it.isFake }
        vm.toggleEntryMarkedOff(firstFake.id)
        assertEquals(6, vm.uiState.value.remainingCount)
        assertEquals(1, vm.uiState.value.markedOffCount)
        assertEquals(2, vm.uiState.value.remainingFakeCount)

        // Tap again unmarks
        vm.toggleEntryMarkedOff(firstFake.id)
        assertEquals(7, vm.uiState.value.remainingCount)
        assertEquals(3, vm.uiState.value.remainingFakeCount)

        vm.resetNewGame()
        assertEquals(EmpirePhase.ENTER_PLAYER_NAMES, vm.uiState.value.phase)
        assertTrue(vm.uiState.value.realNames.isEmpty())
    }
}
