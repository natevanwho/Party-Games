package com.example

import com.example.data.catalog.BLANK_SLATE_STARTER_CUES
import com.example.data.catalog.BuiltInContentCatalog
import com.example.data.catalog.HERD_MENTALITY_STARTER_PROMPTS
import com.example.data.local.ImposterDao
import com.example.data.local.PackExpansionItemEntity
import com.example.data.model.ACT_YOUR_AGE_HAND_SIZE
import com.example.data.model.ActYourAgePhase
import com.example.data.model.ActYourAgePlayer
import com.example.data.model.ActYourAgeQuestionCard
import com.example.data.model.BLANK_SLATE_DEFAULT_WIN_TARGET
import com.example.data.model.BlankSlateAnswerEntry
import com.example.data.model.BlankSlatePlayer
import com.example.data.model.ContentPack
import com.example.data.model.DatedCandidate
import com.example.data.model.EmpireBoardFilter
import com.example.data.model.EmpireEntry
import com.example.data.model.EmpirePhase
import com.example.data.model.GameMode
import com.example.data.model.HERD_MENTALITY_DEFAULT_WIN_TARGET
import com.example.data.model.HerdAnswerEntry
import com.example.data.model.HerdMentalityPlayer
import com.example.data.model.JustOneClue
import com.example.data.model.JustOneDeckLengthMode
import com.example.data.model.JustOneOutcome
import com.example.data.model.MafiaEliminationReason
import com.example.data.model.MafiaPlayer
import com.example.data.model.MafiaRole
import com.example.data.model.MafiaRoleConfig
import com.example.data.model.MafiaWinner
import com.example.data.model.PackTargetGame
import com.example.data.model.PlayerRole
import com.example.data.model.QuestionItem
import com.example.data.model.WordItem
import com.example.data.model.buildMafiaRolePool
import com.example.data.model.dealMafiaPlayers
import com.example.data.model.evaluateMafiaWinner
import com.example.data.model.resolveMafiaNight
import com.example.data.model.validateMafiaRoleConfig
import com.example.data.model.WerewolfDeckCounts
import com.example.data.model.WerewolfPlayer
import com.example.data.model.WerewolfRole
import com.example.data.model.WerewolfWinningSide
import com.example.data.model.applyDrunkSwap
import com.example.data.model.applyRobberSwap
import com.example.data.model.applyTroublemakerSwap
import com.example.data.model.areBlankSlateAnswersSimilar
import com.example.data.model.areHerdAnswersSimilar
import com.example.data.model.areJustOneWordsSimilar
import com.example.data.model.autoFlagDuplicateClues
import com.example.data.model.buildInitialBlankSlateGroups
import com.example.data.model.buildInitialHerdAnswerGroups
import com.example.data.model.buildShuffledEmpireList
import com.example.data.model.clueStemKey
import com.example.data.model.cluesMatchMysteryWord
import com.example.data.model.dealWerewolfGame
import com.example.data.model.evaluateBlankSlateRound
import com.example.data.model.evaluateHerdRound
import com.example.data.model.evaluateWerewolfGameResult
import com.example.data.model.getBlankSlateAnswerValidationError
import com.example.data.model.getJustOneClueValidationError
import com.example.data.model.isActYourAgeQuestionValid
import com.example.data.model.isBlankSlateCueValid
import com.example.data.model.isHerdMentalityQuestionValid
import com.example.data.model.isHyphenatedJustOneClue
import com.example.data.model.mergeBlankSlateGroups
import com.example.data.model.mergeHerdGroups
import com.example.data.model.orderByOldestDateBlocksShuffled
import com.example.data.model.orderEmpireEntriesForBoard
import com.example.data.model.isSimpleNumberQuestion
import com.example.data.model.isSingleWordClueValid
import com.example.data.model.parseRemoteCatalogTimestampMs
import com.example.data.model.pickOldestDateBlockCandidate
import com.example.data.model.playCardAndDrawReplacement
import com.example.data.model.recommendedWerewolfCounts
import com.example.data.model.resolveCanonicalNightSwaps
import com.example.data.model.resolveJustOneDeckSize
import com.example.data.model.scoreActYourAgeTurn
import com.example.data.model.splitBlankSlateMemberFromGroup
import com.example.data.model.splitHerdMemberFromGroup
import com.example.data.model.GroupingMode
import com.example.data.model.GroupingRemainderMode
import com.example.data.model.GroupingToolState
import com.example.data.model.ScorecardEndReason
import com.example.data.model.ScorecardPlayer
import com.example.data.model.ScorecardSortMode
import com.example.data.model.ScorecardState
import com.example.data.model.ScorecardWinMode
import com.example.data.model.advanceScorecardToNextRound
import com.example.data.model.computeGroupSizePreview
import com.example.data.model.evaluateScorecard
import com.example.data.model.formatGroupsForSharing
import com.example.data.model.generateShuffledGroups
import com.example.data.model.hasUnevenGroupDivision
import com.example.data.model.parsePlayerNamesList
import com.example.data.model.parsePositiveIntInput
import com.example.data.model.parseSignedScoreInput
import com.example.data.model.validateEmpireFakeNames
import com.example.data.model.validateWerewolfSetup
import com.example.audio.PinkCowMooPlayer
import com.example.audio.PinkCowMooVariant
import com.example.audio.RoomChimeType
import com.example.audio.determineRoomChimeType
import com.example.audio.selectNextPinkCowMooVariant
import com.example.data.model.doesJustOneClueContainMysteryWord
import com.example.data.room.ImposterRoomProjection
import com.example.data.room.RoomGameType
import com.example.data.room.RoomStateProjection
import com.example.data.repository.GameRepository
import com.example.data.repository.filterUnseenRemoteAgeQuestions
import com.example.data.repository.filterUnseenRemoteBlankSlateCues
import com.example.data.repository.filterUnseenRemoteHerdQuestions
import com.example.data.repository.filterUnseenRemoteQuestions
import com.example.data.repository.filterUnseenRemoteWords
import com.example.data.repository.selectPlayedRotatedExpansionsToPurge
import com.example.data.sync.RemoteCatalogPack
import com.example.data.sync.formatCatalogSourceDisplay
import com.example.data.sync.resolveGitHubCatalogUrl
import com.example.ui.screens.computeJustOneTierTitle
import com.example.ui.viewmodel.ActYourAgeViewModel
import com.example.ui.viewmodel.ActiveRoundState
import com.example.ui.viewmodel.EmpireViewModel
import com.example.ui.viewmodel.applyJustOneScoreStep
import java.lang.reflect.Proxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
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

        assertTrue(imposterWordPacks.size >= 7)
        assertTrue(imposterWordPacks.any { it.id == "builtin_words_movies" && it.wordItems.size >= 18 })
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
    fun `just one enforces 1-word clues, blocks acronyms and hyphens, and prompts rules`() {
        assertTrue(isSingleWordClueValid("Telescope"))
        assertNull(getJustOneClueValidationError("Ocean"))

        for (multiWord in listOf("ice cream", "two words")) {
            assertFalse(isSingleWordClueValid(multiWord))
            assertTrue(getJustOneClueValidationError(multiWord)!!.contains("Not allowed"))
        }

        for (acronym in listOf("NASA", "USA", "LOL", "TV", "U.S.A.")) {
            assertFalse(isSingleWordClueValid(acronym))
            assertTrue(getJustOneClueValidationError(acronym)!!.contains("Acronyms"))
        }

        for (hyphenated in listOf("fast-food", "X-Ray", "jack-in-the-box", "-word")) {
            assertFalse(isSingleWordClueValid(hyphenated))
            assertTrue(isHyphenatedJustOneClue(hyphenated))
            assertTrue(getJustOneClueValidationError(hyphenated)!!.contains("Hyphenated"))
        }

        val flagged = autoFlagDuplicateClues(
            listOf(
                JustOneClue("h1", 1, "Alice", 1, "fast-food"),
                JustOneClue("a1", 2, "Bob", 1, "NASA"),
                JustOneClue("ok", 3, "Cara", 1, "Kitchen")
            ),
            mysteryWord = "Burger"
        )
        assertTrue(flagged[0].isCanceled)
        assertTrue(flagged[1].isCanceled)
        assertFalse(flagged[2].isCanceled)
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
    fun `just one deck length uses 1 turn per player for large groups with 13 minimum`() {
        assertEquals(13, resolveJustOneDeckSize(5, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS))
        assertEquals(13, resolveJustOneDeckSize(7, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS))
        assertEquals(13, resolveJustOneDeckSize(8, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS))
        assertEquals(13, resolveJustOneDeckSize(10, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS))
        assertEquals(14, resolveJustOneDeckSize(14, JustOneDeckLengthMode.AUTO_13_OR_TWO_TURNS))

        assertEquals(13, resolveJustOneDeckSize(9, JustOneDeckLengthMode.CLASSIC_13))
        assertEquals(9, resolveJustOneDeckSize(9, JustOneDeckLengthMode.ONE_TURN_EACH))
        assertEquals(6, resolveJustOneDeckSize(3, JustOneDeckLengthMode.TWO_TURNS_EACH))
        assertEquals(14, resolveJustOneDeckSize(7, JustOneDeckLengthMode.TWO_TURNS_EACH))
        assertEquals(18, resolveJustOneDeckSize(9, JustOneDeckLengthMode.TWO_TURNS_EACH))

        assertEquals("Perfect score! Can you do it again?", computeJustOneTierTitle(13, 13))
        assertEquals("Incredible! Your friends must be impressed?", computeJustOneTierTitle(12, 13))
        assertEquals("Awesome! That's a score worth celebrating!", computeJustOneTierTitle(11, 13))
        assertEquals("Wow, not bad at all!", computeJustOneTierTitle(10, 13))
        assertEquals("Wow, not bad at all!", computeJustOneTierTitle(9, 13))
        assertEquals("You're in the average. Can you do better?", computeJustOneTierTitle(8, 13))
        assertEquals("You're in the average. Can you do better?", computeJustOneTierTitle(7, 13))
        assertEquals("That's a good start. Try again!", computeJustOneTierTitle(6, 13))
        assertEquals("That's a good start. Try again!", computeJustOneTierTitle(4, 13))
        assertEquals("Try again, and again, and again.", computeJustOneTierTitle(3, 13))
        assertEquals("Try again, and again, and again.", computeJustOneTierTitle(0, 13))

        assertEquals("Perfect score! Can you do it again?", computeJustOneTierTitle(16, 16))
        assertEquals("Awesome! That's a score worth celebrating!", computeJustOneTierTitle(14, 16))
        assertEquals("Wow, not bad at all!", computeJustOneTierTitle(11, 16))
        assertEquals("You're in the average. Can you do better?", computeJustOneTierTitle(8, 16))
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

        val originalOrderIds = boardState.shuffledEntries.map { it.id }
        val firstFake = boardState.shuffledEntries.first { it.isFake }
        val secondEntry = boardState.shuffledEntries[1]
        vm.toggleEntryMarkedOff(secondEntry.id)
        if (firstFake.id != secondEntry.id) {
            vm.toggleEntryMarkedOff(firstFake.id)
        }
        assertEquals(originalOrderIds, vm.uiState.value.shuffledEntries.map { it.id })

        val orderedAll = orderEmpireEntriesForBoard(
            vm.uiState.value.shuffledEntries,
            EmpireBoardFilter.ALL
        )
        assertTrue(orderedAll.first().entry.isMarkedOff.not())
        assertTrue(orderedAll.last().entry.isMarkedOff)
        // Unmarked items at top keep original relative order; checked-off items at bottom keep original relative order
        val topReadOrders = orderedAll.filter { !it.entry.isMarkedOff }.map { it.readOrder }
        val bottomReadOrders = orderedAll.filter { it.entry.isMarkedOff }.map { it.readOrder }
        assertEquals(topReadOrders.sorted(), topReadOrders)
        assertEquals(bottomReadOrders.sorted(), bottomReadOrders)

        // Tapping marked entries unmarks them and preserves exact original shuffled order
        vm.toggleEntryMarkedOff(secondEntry.id)
        if (firstFake.id != secondEntry.id) {
            vm.toggleEntryMarkedOff(firstFake.id)
        }
        assertEquals(7, vm.uiState.value.remainingCount)
        assertEquals(0, vm.uiState.value.markedOffCount)
        assertEquals(originalOrderIds, vm.uiState.value.shuffledEntries.map { it.id })

        vm.resetNewGame()
        assertEquals(EmpirePhase.ENTER_PLAYER_NAMES, vm.uiState.value.phase)
        assertTrue(vm.uiState.value.realNames.isEmpty())
    }

    @Test
    fun `empire board ordering moves checked off names to bottom while preserving original read order`() {
        val sample = listOf(
            EmpireEntry("e1", "Einstein", isFake = false, isMarkedOff = false),
            EmpireEntry("e2", "Cleopatra", isFake = true, isMarkedOff = true),
            EmpireEntry("e3", "Mozart", isFake = false, isMarkedOff = false),
            EmpireEntry("e4", "Sherlock", isFake = true, isMarkedOff = true),
            EmpireEntry("e5", "Beyonce", isFake = false, isMarkedOff = false)
        )

        val allOrdered = orderEmpireEntriesForBoard(sample, EmpireBoardFilter.ALL)
        assertEquals(listOf("e1", "e3", "e5", "e2", "e4"), allOrdered.map { it.entry.id })
        assertEquals(listOf(1, 3, 5, 2, 4), allOrdered.map { it.readOrder })

        val remainingOrdered = orderEmpireEntriesForBoard(sample, EmpireBoardFilter.REMAINING)
        assertEquals(listOf("e1", "e3", "e5"), remainingOrdered.map { it.entry.id })
        assertEquals(listOf(1, 3, 5), remainingOrdered.map { it.readOrder })

        // Unmarking e2 returns it between e1 and e3 in its original slot
        val restored = sample.map { if (it.id == "e2") it.copy(isMarkedOff = false) else it }
        val restoredOrder = orderEmpireEntriesForBoard(restored, EmpireBoardFilter.ALL)
        assertEquals(listOf("e1", "e2", "e3", "e5", "e4"), restoredOrder.map { it.entry.id })
        assertEquals(listOf(1, 2, 3, 5, 4), restoredOrder.map { it.readOrder })
    }

    @Test
    fun `mafia role pool validates counts and builds core plus optional roles`() {
        val coreConfig = MafiaRoleConfig(mafiaCount = 2, includeDoctor = true, includeDetective = true)
        assertNotNull(validateMafiaRoleConfig(4, coreConfig)) // 2 Mafia + 2 Town violates maxAllowedMafiaCount
        assertNull(validateMafiaRoleConfig(7, coreConfig))

        val expandedConfig = MafiaRoleConfig(
            mafiaCount = 2,
            includeDoctor = true,
            includeDetective = true,
            includeGodfather = true,
            includeJester = true,
            includeMayor = true
        )
        val pool = buildMafiaRolePool(playerCount = 7, config = expandedConfig)
        assertEquals(7, pool.size)
        assertEquals(1, pool.count { it == MafiaRole.GODFATHER })
        assertEquals(1, pool.count { it == MafiaRole.MAFIA })
        assertEquals(1, pool.count { it == MafiaRole.DOCTOR })
        assertEquals(1, pool.count { it == MafiaRole.DETECTIVE })
        assertEquals(1, pool.count { it == MafiaRole.JESTER })
        assertEquals(1, pool.count { it == MafiaRole.MAYOR })
        assertEquals(1, pool.count { it == MafiaRole.VILLAGER })

        assertFalse(MafiaRole.GODFATHER.detectiveResultIsMafia)
        assertTrue(MafiaRole.MAFIA.detectiveResultIsMafia)
    }

    @Test
    fun `mafia night resolution protects saved target and eliminates unsaved target`() {
        val players = dealMafiaPlayers(
            playerNames = listOf("Alice", "Bob", "Cara", "Dan", "Eli"),
            config = MafiaRoleConfig(mafiaCount = 1, includeDoctor = true, includeDetective = true)
        )
        val target = players.first { it.role != MafiaRole.MAFIA }

        val savedResolution = resolveMafiaNight(
            players = players,
            mafiaTargetId = target.id,
            doctorSaveId = target.id,
            roundNumber = 1
        )
        assertTrue(savedResolution.wasSaved)
        assertNull(savedResolution.eliminatedPlayer)
        assertTrue(savedResolution.updatedPlayers.all { it.isAlive })

        val killResolution = resolveMafiaNight(
            players = players,
            mafiaTargetId = target.id,
            doctorSaveId = players.first { it.id != target.id }.id,
            roundNumber = 2
        )
        assertFalse(killResolution.wasSaved)
        assertEquals(target.id, killResolution.eliminatedPlayer?.id)
        val updatedVictim = killResolution.updatedPlayers.first { it.id == target.id }
        assertFalse(updatedVictim.isAlive)
        assertEquals(2, updatedVictim.eliminatedRound)
        assertEquals(MafiaEliminationReason.NIGHT_KILL, updatedVictim.eliminatedReason)
    }

    @Test
    fun `mafia win evaluator detects jester day vote win, town win, and mafia parity win`() {
        val p1 = MafiaPlayer("1", "A", 0, MafiaRole.MAFIA, isAlive = true)
        val p2 = MafiaPlayer("2", "B", 1, MafiaRole.DOCTOR, isAlive = true)
        val p3 = MafiaPlayer("3", "C", 2, MafiaRole.JESTER, isAlive = false, eliminatedReason = MafiaEliminationReason.DAY_VOTE)
        val p4 = MafiaPlayer("4", "D", 3, MafiaRole.VILLAGER, isAlive = true)

        // Jester voted out triggers immediate Jester solo win
        val jesterWin = evaluateMafiaWinner(listOf(p1, p2, p3, p4), justEliminatedDayVotePlayer = p3)
        assertEquals(MafiaWinner.JESTER, jesterWin?.first)

        // Mafia eliminated -> Town wins
        val townWin = evaluateMafiaWinner(listOf(p1.copy(isAlive = false), p2, p4))
        assertEquals(MafiaWinner.TOWN, townWin?.first)

        // 1 living Mafia vs 1 living Villager -> Mafia equals Town -> Mafia wins
        val mafiaWin = evaluateMafiaWinner(listOf(p1, p4))
        assertEquals(MafiaWinner.MAFIA, mafiaWin?.first)
    }

    @Test
    fun `act your age built-in deck has 150 plus valid unique questions isolated from other games`() {
        val agePacks = BuiltInContentCatalog.builtInPacks.filter { it.isForActYourAge() }
        assertEquals(1, agePacks.size)
        val mixedPack = agePacks.first()
        assertEquals("builtin_act_your_age_mixed", mixedPack.id)
        assertEquals(GameMode.AGE_QUESTIONS, mixedPack.mode)
        assertEquals(PackTargetGame.ACT_YOUR_AGE, mixedPack.targetGame)
        assertFalse(mixedPack.isForImposter())
        assertFalse(mixedPack.isForJustOne())

        assertTrue(mixedPack.wordItems.size >= 150)
        assertEquals(
            mixedPack.wordItems.size,
            mixedPack.wordItems.map { it.word.trim().lowercase() }.distinct().size
        )
        assertTrue(mixedPack.wordItems.all { isActYourAgeQuestionValid(it.word) })
    }

    @Test
    fun `act your age question validation filters direct age giveaways`() {
        assertFalse(isActYourAgeQuestionValid("How old are you right now?"))
        assertFalse(isActYourAgeQuestionValid("What year were you born?"))
        assertFalse(isActYourAgeQuestionValid("What grade are you in?"))
        assertFalse(isActYourAgeQuestionValid("Are you a millennial or Gen Z?"))
        assertTrue(isActYourAgeQuestionValid("What is your go-to Saturday morning routine?"))

        val existing = ContentPack(
            id = "builtin_act_your_age_mixed",
            title = "Mixed",
            description = "Desc",
            mode = GameMode.AGE_QUESTIONS,
            targetGame = PackTargetGame.ACT_YOUR_AGE,
            wordItems = listOf(WordItem("aya1", "Act Your Age", "What is your go-to Saturday morning routine?"))
        )
        val filtered = filterUnseenRemoteAgeQuestions(
            existingPack = existing,
            remoteQuestions = listOf(
                WordItem("r1", "Act Your Age", "What is your go-to Saturday morning routine?"),
                WordItem("r2", "Act Your Age", "How old are you?"),
                WordItem("r3", "Act Your Age", "What snack can you never turn down?")
            )
        )
        assertEquals(listOf("What snack can you never turn down?"), filtered.map { it.word })
    }

    @Test
    fun `act your age hand replacement keeps 4 cards, draws 1, and recycles discards safely`() {
        val hand = (1..5).map { ActYourAgeQuestionCard("c$it", "Age", "Question $it?") }
        val drawPile = listOf(ActYourAgeQuestionCard("c6", "Age", "Question 6?"))
        val discardPile = listOf(ActYourAgeQuestionCard("c7", "Age", "Question 7?"))

        val firstDraw = playCardAndDrawReplacement(
            currentHand = hand,
            playedCardId = "c2",
            drawPile = drawPile,
            discardPile = discardPile
        )
        assertEquals(listOf("c1", "c3", "c4", "c5", "c6"), firstDraw.updatedHand.map { it.id })
        assertEquals("c6", firstDraw.drawnReplacementCard?.id)
        assertTrue(firstDraw.updatedDrawPile.isEmpty())
        assertEquals(listOf("c7", "c2"), firstDraw.updatedDiscardPile.map { it.id })

        // Now drawPile is empty; playing another card should recycle prior discards (never cards in hand)
        val secondDraw = playCardAndDrawReplacement(
            currentHand = firstDraw.updatedHand,
            playedCardId = "c4",
            drawPile = firstDraw.updatedDrawPile,
            discardPile = firstDraw.updatedDiscardPile
        )
        assertEquals(5, secondDraw.updatedHand.size)
        assertTrue(secondDraw.drawnReplacementCard?.id in setOf("c7", "c2"))
        assertFalse(secondDraw.updatedHand.any { it.id == "c4" })
    }

    @Test
    fun `act your age scoring awards closest, ties both +1, and gives actor +1 on exact hit`() {
        val alice = ActYourAgePlayer("p1", "Alice", 0)
        val bob = ActYourAgePlayer("p2", "Bob", 1)
        val cara = ActYourAgePlayer("p3", "Cara", 2)

        // Tie case: Bob guesses 35, Cara guesses 45 around secret age 40 (both distance 5) -> both +1, Actor 0
        val tieResult = scoreActYourAgeTurn(
            turnNumber = 1,
            rotationNumber = 1,
            actor = alice,
            secretAge = 40,
            guessers = listOf(bob, cara),
            guesses = mapOf(bob.id to 35, cara.id to 45),
            askedQuestions = emptyList()
        )
        assertEquals(5, tieResult.minDistance)
        assertEquals(setOf(bob.id, cara.id), tieResult.closestPlayerIds)
        assertFalse(tieResult.exactMatchAwardedToActor)
        assertEquals(1, tieResult.guessOutcomes.first { it.playerId == bob.id }.pointsAwarded)
        assertEquals(1, tieResult.guessOutcomes.first { it.playerId == cara.id }.pointsAwarded)

        // Exact hit case: Bob guesses 40 -> Bob +2 AND Actor Alice +1
        val exactResult = scoreActYourAgeTurn(
            turnNumber = 2,
            rotationNumber = 1,
            actor = alice,
            secretAge = 40,
            guessers = listOf(bob, cara),
            guesses = mapOf(bob.id to 40, cara.id to 38),
            askedQuestions = emptyList()
        )
        assertEquals(0, exactResult.minDistance)
        assertTrue(exactResult.exactMatchAwardedToActor)
        assertEquals(1, exactResult.exactMatchCount)
        assertFalse(exactResult.actorMissedPenalty)
        assertEquals(1, exactResult.actorPointsDelta)
        assertEquals(setOf(bob.id), exactResult.closestPlayerIds)
        assertEquals(2, exactResult.guessOutcomes.first { it.playerId == bob.id }.pointsAwarded)
        assertEquals(0, exactResult.guessOutcomes.first { it.playerId == cara.id }.pointsAwarded)

        // Multiple exact hits: Bob & Cara both guess 40 -> both +2, Actor Alice +2
        val multiExactResult = scoreActYourAgeTurn(
            turnNumber = 3,
            rotationNumber = 1,
            actor = alice,
            secretAge = 40,
            guessers = listOf(bob, cara),
            guesses = mapOf(bob.id to 40, cara.id to 40),
            askedQuestions = emptyList()
        )
        assertEquals(0, multiExactResult.minDistance)
        assertEquals(2, multiExactResult.exactMatchCount)
        assertEquals(2, multiExactResult.actorPointsDelta)
        assertEquals(2, multiExactResult.guessOutcomes.first { it.playerId == bob.id }.pointsAwarded)
        assertEquals(2, multiExactResult.guessOutcomes.first { it.playerId == cara.id }.pointsAwarded)

        // Nobody within 10 years: Actor Alice -1, closest non-exact Bob +1
        val farResult = scoreActYourAgeTurn(
            turnNumber = 4,
            rotationNumber = 1,
            actor = alice,
            secretAge = 40,
            guessers = listOf(bob, cara),
            guesses = mapOf(bob.id to 25, cara.id to 10),
            askedQuestions = emptyList()
        )
        assertEquals(15, farResult.minDistance)
        assertTrue(farResult.actorMissedPenalty)
        assertEquals(-1, farResult.actorPointsDelta)
        assertEquals(0, farResult.exactMatchCount)
        assertEquals(1, farResult.guessOutcomes.first { it.playerId == bob.id }.pointsAwarded)
        assertEquals(0, farResult.guessOutcomes.first { it.playerId == cara.id }.pointsAwarded)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `act your age viewmodel plays full 1 rotation session keeping 5 card hands and awarding points`() {
        val dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            val stubDao = Proxy.newProxyInstance(
                ImposterDao::class.java.classLoader,
                arrayOf(ImposterDao::class.java)
            ) { _, method, _ ->
                when (method.name) {
                    "observeCustomPacksWithItems",
                    "observeAllPackExpansions",
                    "observePackOverrideStates",
                    "observePlayedPromptKeys",
                    "observePlayedPrompts",
                    "observePackFreshness",
                    "observeRecentPlayers" -> flowOf(emptyList<Any>())
                    "observeSyncPreferences" -> flowOf(null)
                    else -> Unit
                }
            } as ImposterDao

            val vm = ActYourAgeViewModel(GameRepository(stubDao))
            val sourceCards = (1..40).map {
                ActYourAgeQuestionCard("aya$it", "Act Your Age", "Sample question #$it about daily life?")
            }

            assertTrue(
                vm.startNewSession(
                    playerNames = listOf("Alice", "Bob", "Cara"),
                    rotations = 1,
                    sourceCards = sourceCards
                )
            )

            // 15 cards dealt to 3 hands (5 each), 25 left in drawPile, 3 unique ages from 1..100
            val initial = vm.roundState.value
            assertEquals(ActYourAgePhase.ACTOR_REVEAL, initial.phase)
            assertEquals(3, initial.totalTurns)
            assertEquals(25, initial.drawPile.size)
            assertTrue(initial.players.all { initial.playerHands[it.id]?.size == ACT_YOUR_AGE_HAND_SIZE })
            assertEquals(100, initial.ageDeck.distinct().size)

            // Play all 3 turns
            repeat(3) { turnIdx ->
                assertEquals(ActYourAgePhase.ACTOR_REVEAL, vm.roundState.value.phase)
                val secretAge = vm.roundState.value.currentSecretAge
                vm.proceedFromActorRevealToQuestions()

                // Both guessers pick 1 card and draw replacement
                repeat(2) {
                    assertEquals(ActYourAgePhase.QUESTION_HANDOFF, vm.roundState.value.phase)
                    val guesserId = vm.roundState.value.activeQuestionPlayer!!.id
                    val oldHandIds = vm.roundState.value.playerHands.getValue(guesserId).map { it.id }
                    vm.openActiveGuesserHand()
                    assertEquals(ActYourAgePhase.QUESTION_PICK, vm.roundState.value.phase)
                    val pickedId = oldHandIds.first()
                    vm.selectQuestionCard(pickedId)
                    vm.confirmQuestionAskedAndDrawReplacement()

                    val newHandIds = vm.roundState.value.playerHands.getValue(guesserId).map { it.id }
                    assertEquals(ACT_YOUR_AGE_HAND_SIZE, newHandIds.size)
                    assertFalse(pickedId in newHandIds)
                    assertEquals(4, (oldHandIds.toSet() intersect newHandIds.toSet()).size)
                }

                // All secret picks are done -> enters Group Q&A Read-Out before guessing
                assertEquals(ActYourAgePhase.QUESTION_READOUT, vm.roundState.value.phase)
                assertEquals(2, vm.roundState.value.askedQuestionsThisTurn.size)
                val firstGuesserId = vm.roundState.value.askedQuestionsThisTurn.first().guesserId
                vm.toggleQuestionReadoutChecked(firstGuesserId)
                assertTrue(firstGuesserId in vm.roundState.value.readoutCheckedPlayerIds)
                vm.proceedFromReadoutToGuessing()

                // Both guessers enter secret guesses; first guesser hits exact secretAge on Turn 0
                repeat(2) { guessIdx ->
                    assertEquals(ActYourAgePhase.GUESS_HANDOFF, vm.roundState.value.phase)
                    vm.openActiveGuesserInput()
                    assertEquals(ActYourAgePhase.GUESS_INPUT, vm.roundState.value.phase)
                    if (turnIdx == 0 && guessIdx == 0) {
                        secretAge.toString().forEach { ch -> vm.appendGuessDigit(ch) }
                    } else {
                        vm.nudgeGuessAge(10) // sets default 30 + 10 = 40
                    }
                    vm.submitActivePlayerGuess()
                }

                assertEquals(ActYourAgePhase.TURN_RESULTS, vm.roundState.value.phase)
                if (turnIdx == 0) {
                    // Turn 0 Actor Alice gets +1 bonus, first guesser Bob gets +2 exact
                    assertTrue(vm.roundState.value.lastTurnResult!!.exactMatchAwardedToActor)
                    assertEquals(1, vm.roundState.value.lastTurnResult!!.exactMatchCount)
                    assertEquals(1, vm.roundState.value.players[0].score)
                    assertEquals(2, vm.roundState.value.players[1].score)
                    assertEquals(0, vm.roundState.value.players[2].score)

                    // Override Cara to also hit exact age -> Alice +2, Bob +2, Cara +2 (no double count!)
                    val caraId = vm.roundState.value.players[2].id
                    vm.overrideTurnGuess(caraId, secretAge)
                    assertEquals(2, vm.roundState.value.lastTurnResult!!.exactMatchCount)
                    assertEquals(2, vm.roundState.value.players[0].score)
                    assertEquals(2, vm.roundState.value.players[1].score)
                    assertEquals(2, vm.roundState.value.players[2].score)
                }
                vm.advanceAfterTurnResults()
            }

            assertEquals(ActYourAgePhase.GAME_OVER, vm.roundState.value.phase)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `werewolf presets, validation, deal, and canonical wake order enforce N plus 3`() {
        for (n in 3..10) {
            val deck = WerewolfDeckCounts(recommendedWerewolfCounts(n))
            assertEquals(n + 3, deck.totalCards)
            assertNull(validateWerewolfSetup(n, deck))
        }
        assertNotNull(validateWerewolfSetup(2, WerewolfDeckCounts(recommendedWerewolfCounts(3))))
        assertNotNull(validateWerewolfSetup(3, WerewolfDeckCounts(recommendedWerewolfCounts(4))))

        val customDeck = WerewolfDeckCounts(
            mapOf(
                WerewolfRole.DRUNK to 1,
                WerewolfRole.SEER to 1,
                WerewolfRole.WEREWOLF to 2,
                WerewolfRole.VILLAGER to 2,
                WerewolfRole.TANNER to 1
            )
        )
        assertEquals(
            listOf(WerewolfRole.WEREWOLF, WerewolfRole.SEER, WerewolfRole.DRUNK),
            customDeck.canonicalActiveNightQueue()
        )

        val deal = dealWerewolfGame(listOf("Alice", "Bob", "Cara", "Dan"), customDeck)
        assertEquals(4, deal.players.size)
        assertEquals(3, deal.centerCards.size)
        assertTrue(deal.players.all { it.initialRole == it.currentRole })
    }

    @Test
    fun `werewolf chained night swaps mutate currentRole in canonical order`() {
        val alice = WerewolfPlayer("p1", "Alice", 0, WerewolfRole.ROBBER, WerewolfRole.ROBBER)
        val bob = WerewolfPlayer("p2", "Bob", 1, WerewolfRole.WEREWOLF, WerewolfRole.WEREWOLF)
        val cara = WerewolfPlayer("p3", "Cara", 2, WerewolfRole.TROUBLEMAKER, WerewolfRole.TROUBLEMAKER)
        val dan = WerewolfPlayer("p4", "Dan", 3, WerewolfRole.DRUNK, WerewolfRole.DRUNK)
        val eli = WerewolfPlayer("p5", "Eli", 4, WerewolfRole.INSOMNIAC, WerewolfRole.INSOMNIAC)
        val center = listOf(WerewolfRole.SEER, WerewolfRole.VILLAGER, WerewolfRole.TANNER)

        // 1. Robber (Alice) swaps with Bob (Werewolf) -> Alice becomes Werewolf, Bob becomes Robber
        val (afterRobber, robberNewRole) = applyRobberSwap(listOf(alice, bob, cara, dan, eli), alice.id, bob.id)
        assertEquals(WerewolfRole.WEREWOLF, robberNewRole)

        // 2. Troublemaker (Cara) swaps Bob (Robber) and Eli (Insomniac) -> Eli becomes Robber, Bob becomes Insomniac
        val afterTm = applyTroublemakerSwap(afterRobber, bob.id, eli.id)

        // 3. Drunk (Dan) swaps with Center 2 (Tanner) -> Dan becomes Tanner, Center 2 becomes Drunk
        val (afterDrunk, updatedCenter) = applyDrunkSwap(afterTm, center, dan.id, 2)

        assertEquals(WerewolfRole.WEREWOLF, afterDrunk.first { it.id == alice.id }.currentRole)
        assertEquals(WerewolfRole.INSOMNIAC, afterDrunk.first { it.id == bob.id }.currentRole)
        assertEquals(WerewolfRole.TANNER, afterDrunk.first { it.id == dan.id }.currentRole)
        assertEquals(WerewolfRole.ROBBER, afterDrunk.first { it.id == eli.id }.currentRole)
        assertEquals(WerewolfRole.DRUNK, updatedCenter[2])
    }

    @Test
    fun `werewolf voting rules handle no-kill center wolves, hunter chain, and tanner wins`() {
        val a = WerewolfPlayer("a", "Alice", 0, WerewolfRole.VILLAGER, WerewolfRole.VILLAGER)
        val b = WerewolfPlayer("b", "Bob", 1, WerewolfRole.SEER, WerewolfRole.SEER)
        val c = WerewolfPlayer("c", "Cara", 2, WerewolfRole.ROBBER, WerewolfRole.ROBBER)

        // Everyone receives 1 vote, no Werewolves in hands -> Village wins
        val noWolfVotes = mapOf("a" to "b", "b" to "c", "c" to "a")
        val noWolfRes = evaluateWerewolfGameResult(listOf(a, b, c), noWolfVotes)
        assertTrue(noWolfRes.eliminatedPlayerIds.isEmpty())
        assertEquals(WerewolfWinningSide.VILLAGE, noWolfRes.winningSide)

        // Hunter eliminated drags target Werewolf down -> Village wins!
        val hunter = WerewolfPlayer("h", "Hunter", 0, WerewolfRole.HUNTER, WerewolfRole.HUNTER)
        val wolf = WerewolfPlayer("w", "Wolf", 1, WerewolfRole.WEREWOLF, WerewolfRole.WEREWOLF)
        val vill = WerewolfPlayer("v", "Vill", 2, WerewolfRole.VILLAGER, WerewolfRole.VILLAGER)
        val hunterVotes = mapOf("w" to "h", "v" to "h", "h" to "w")
        val hunterRes = evaluateWerewolfGameResult(listOf(hunter, wolf, vill), hunterVotes)
        assertEquals(setOf("h", "w"), hunterRes.eliminatedPlayerIds)
        assertEquals(setOf("h"), hunterRes.hunterTriggeredByIds)
        assertEquals(WerewolfWinningSide.VILLAGE, hunterRes.winningSide)

        // Tanner dies alone -> TANNER_SOLO; Tanner + Werewolf tie at 2 votes -> TANNER_AND_VILLAGE
        val tanner = WerewolfPlayer("t", "Tanner", 0, WerewolfRole.TANNER, WerewolfRole.TANNER)
        val d = WerewolfPlayer("d", "Dan", 3, WerewolfRole.VILLAGER, WerewolfRole.VILLAGER)
        val tannerSoloRes = evaluateWerewolfGameResult(
            listOf(tanner, wolf, vill, d),
            mapOf("w" to "t", "v" to "t", "d" to "t", "t" to "v")
        )
        assertEquals(WerewolfWinningSide.TANNER_SOLO, tannerSoloRes.winningSide)

        val sharedWinRes = evaluateWerewolfGameResult(
            listOf(tanner, wolf, vill, d),
            mapOf("w" to "t", "v" to "t", "d" to "w", "t" to "w")
        )
        assertEquals(setOf("t", "w"), sharedWinRes.eliminatedPlayerIds)
        assertEquals(WerewolfWinningSide.TANNER_AND_VILLAGE, sharedWinRes.winningSide)
    }

    @Test
    fun `werewolf resolveCanonicalNightSwaps enforces Robber then Troublemaker then Drunk regardless of seating`() {
        // Seated in reverse canonical order: Drunk (0) -> Troublemaker (1) -> Robber (2) -> Werewolf (3) -> Insomniac (4)
        val drunk = WerewolfPlayer("p1", "Dan", 0, WerewolfRole.DRUNK, WerewolfRole.DRUNK)
        val tm = WerewolfPlayer("p2", "Cara", 1, WerewolfRole.TROUBLEMAKER, WerewolfRole.TROUBLEMAKER)
        val robber = WerewolfPlayer("p3", "Alice", 2, WerewolfRole.ROBBER, WerewolfRole.ROBBER)
        val wolf = WerewolfPlayer("p4", "Bob", 3, WerewolfRole.WEREWOLF, WerewolfRole.WEREWOLF)
        val insomniac = WerewolfPlayer("p5", "Eli", 4, WerewolfRole.INSOMNIAC, WerewolfRole.INSOMNIAC)
        val center = listOf(WerewolfRole.SEER, WerewolfRole.VILLAGER, WerewolfRole.TANNER)

        // Robber steals from Wolf, Troublemaker swaps Robber's seat (p3) & Insomniac (p5), Drunk takes Center 0
        val resolved = resolveCanonicalNightSwaps(
            players = listOf(drunk, tm, robber, wolf, insomniac),
            centerCards = center,
            robberTargetPlayerId = wolf.id,
            troublemakerSelectedIds = listOf(robber.id, insomniac.id),
            drunkCenterIndex = 0
        )

        // Step 1 (Robber): p3=WEREWOLF, p4=ROBBER
        // Step 2 (Troublemaker swaps p3 & p5): p3=INSOMNIAC, p5=WEREWOLF
        // Step 3 (Drunk swaps p1 & Center 0): p1=SEER, Center[0]=DRUNK
        assertEquals(WerewolfRole.SEER, resolved.players.first { it.id == drunk.id }.currentRole)
        assertEquals(WerewolfRole.TROUBLEMAKER, resolved.players.first { it.id == tm.id }.currentRole)
        assertEquals(WerewolfRole.INSOMNIAC, resolved.players.first { it.id == robber.id }.currentRole)
        assertEquals(WerewolfRole.ROBBER, resolved.players.first { it.id == wolf.id }.currentRole)
        assertEquals(WerewolfRole.WEREWOLF, resolved.players.first { it.id == insomniac.id }.currentRole)
        assertEquals(listOf(WerewolfRole.DRUNK, WerewolfRole.VILLAGER, WerewolfRole.TANNER), resolved.centerCards)

        // Skipped Robber & Troublemaker keep all other roles intact (only Drunk swaps if chosen, or untouched if null)
        val skipped = resolveCanonicalNightSwaps(
            players = listOf(drunk, tm, robber, wolf, insomniac),
            centerCards = center,
            robberTargetPlayerId = null,
            troublemakerSelectedIds = emptyList(),
            drunkCenterIndex = null
        )
        assertTrue(skipped.players.all { it.currentRole == it.initialRole })
        assertEquals(center, skipped.centerCards)
    }

    @Test
    fun `date-block selection draws oldest unplayed batch first and repeats oldest-played first`() {
        val day1 = 1_761_955_200_000L // 2025-11-01
        val day2 = 1_762_560_000_000L // 2025-11-08
        assertEquals(day2, parseRemoteCatalogTimestampMs("gh_w_movies_${day2}_0"))
        assertEquals(0L, parseRemoteCatalogTimestampMs("wp1", 0L))

        val candidates = listOf(
            DatedCandidate("newest", "W:new", day2),
            DatedCandidate("builtin", "W:built", 0L),
            DatedCandidate("older", "W:old", day1)
        )

        val pick1 = pickOldestDateBlockCandidate(
            candidates = candidates,
            playedKeys = emptySet(),
            random = kotlin.random.Random(1)
        )
        assertEquals("builtin", pick1?.value)

        val pick2 = pickOldestDateBlockCandidate(
            candidates = candidates,
            playedKeys = setOf("W:built"),
            random = kotlin.random.Random(1)
        )
        assertEquals("older", pick2?.value)

        val ordered = orderByOldestDateBlocksShuffled(
            candidates = candidates,
            playedKeys = setOf("W:new", "W:built"),
            playedTimestamps = mapOf("W:new" to 100L, "W:built" to 200L),
            random = kotlin.random.Random(1)
        )
        assertEquals(listOf("older", "newest", "builtin"), ordered)
    }

    @Test
    fun `selectPlayedRotatedExpansionsToPurge removes only played items absent from remote catalog`() {
        val expansions = listOf(
            PackExpansionItemEntity(
                id = 10L,
                packId = "builtin_words_movies",
                mode = GameMode.WORDS.name,
                category = "Movies & Stars",
                primaryText = "Titanic",
                addedAt = 1_761_955_200_000L
            ),
            PackExpansionItemEntity(
                id = 11L,
                packId = "builtin_words_movies",
                mode = GameMode.WORDS.name,
                category = "Movies & Stars",
                primaryText = "Shrek",
                addedAt = 1_761_955_200_000L
            ),
            PackExpansionItemEntity(
                id = 12L,
                packId = "builtin_words_movies",
                mode = GameMode.WORDS.name,
                category = "Movies & Stars",
                primaryText = "Inception",
                addedAt = 1_761_955_200_000L
            )
        )
        val remotePacks = listOf(
            RemoteCatalogPack(
                id = "builtin_words_movies",
                title = "Movies & Stars",
                description = "Desc",
                mode = GameMode.WORDS,
                targetGame = PackTargetGame.IMPOSTER,
                category = "Movies & Stars",
                words = listOf(WordItem("gh_w_mov_1", "Movies & Stars", "Shrek"))
            )
        )
        val plan = selectPlayedRotatedExpansionsToPurge(
            expansions = expansions,
            remotePacks = remotePacks,
            playedKeys = setOf("W:exp_w_10", "W:exp_w_11") // 10=played+absent, 11=played+present, 12=unplayed+absent
        )
        assertEquals(listOf(10L), plan.expansionIds)
        assertEquals(listOf("W:exp_w_10"), plan.orphanedPlayedKeys)
    }

    @Test
    fun `herd mentality starter pack has 150 plus unique valid prompts and remote dedup works`() {
        val herdPacks = BuiltInContentCatalog.builtInPacks.filter { it.isForHerdMentality() }
        assertEquals(1, herdPacks.size)
        val classicPack = herdPacks.first()
        assertEquals("builtin_herd_mentality_classic", classicPack.id)
        assertEquals(GameMode.HERD_QUESTIONS, classicPack.mode)
        assertEquals(PackTargetGame.HERD_MENTALITY, classicPack.targetGame)
        assertFalse(classicPack.isForImposter())
        assertFalse(classicPack.isForJustOne())
        assertFalse(classicPack.isForActYourAge())

        assertTrue(HERD_MENTALITY_STARTER_PROMPTS.size >= 150)
        assertEquals(HERD_MENTALITY_STARTER_PROMPTS.size, classicPack.wordItems.size)
        assertEquals(
            classicPack.wordItems.size,
            classicPack.wordItems.map { it.word.trim().lowercase() }.distinct().size
        )
        assertTrue(classicPack.wordItems.all { isHerdMentalityQuestionValid(it.word) })

        val filtered = filterUnseenRemoteHerdQuestions(
            existingPack = classicPack,
            remoteQuestions = listOf(
                WordItem("r_dup", "Herd Mentality", HERD_MENTALITY_STARTER_PROMPTS.first()),
                WordItem("r_short", "Herd Mentality", "Short?"),
                WordItem("r_new", "Herd Mentality", "Name a classic board game snack everyone reaches for first.")
            )
        )
        assertEquals(
            listOf("Name a classic board game snack everyone reaches for first."),
            filtered.map { it.word }
        )
    }

    @Test
    fun `herd mentality groups similar answers and supports host merge and split`() {
        assertTrue(areHerdAnswersSimilar("the beach", "Beach"))
        assertTrue(areHerdAnswersSimilar("Pizzas", "Pizza"))
        assertTrue(areHerdAnswersSimilar("Ice-Cream", "ice cream"))
        assertTrue(areHerdAnswersSimilar("Restaurant", "Restaraunt"))
        assertFalse(areHerdAnswersSimilar("Pizza", "Sushi"))

        val submissions = listOf(
            HerdAnswerEntry("p1", "Alice", "French fries"),
            HerdAnswerEntry("p2", "Bob", "Fries"),
            HerdAnswerEntry("p3", "Cara", "the beach"),
            HerdAnswerEntry("p4", "Dan", "Beach"),
            HerdAnswerEntry("p5", "Eli", "Tacos")
        )
        val initialGroups = buildInitialHerdAnswerGroups(submissions)
        assertEquals(4, initialGroups.size)

        val beachGroup = initialGroups.first { it.members.any { m -> m.playerId == "p3" } }
        assertEquals(2, beachGroup.size)
        assertTrue(beachGroup.members.any { it.playerId == "p4" })

        val friesGroup = initialGroups.first { it.members.any { m -> m.playerId == "p2" } }
        val frenchFriesGroup = initialGroups.first { it.members.any { m -> m.playerId == "p1" } }
        val merged = mergeHerdGroups(initialGroups, friesGroup.groupId, frenchFriesGroup.groupId)
        assertEquals(3, merged.size)
        val combinedFries = merged.first { it.groupId == frenchFriesGroup.groupId }
        assertEquals(2, combinedFries.size)

        val splitBack = splitHerdMemberFromGroup(merged, combinedFries.groupId, "p2")
        assertEquals(4, splitBack.size)
        assertTrue(splitBack.any { it.size == 1 && it.members.first().playerId == "p2" })
    }

    @Test
    fun `herd mentality scoring enforces majority, sole pink cow, win block, and tiebreaker`() {
        val alice = HerdMentalityPlayer("p1", "Alice", 0, cows = 0)
        val bob = HerdMentalityPlayer("p2", "Bob", 1, cows = 0)
        val cara = HerdMentalityPlayer("p3", "Cara", 2, cows = 0)
        val dan = HerdMentalityPlayer("p4", "Dan", 3, cows = 0)

        // 1. Majority (2) + 1 solo answer + 1 different? Wait: 2 + 1 = 3 players -> Alice & Bob get +1 cow, Cara gets Pink Cow
        val normalRound = evaluateHerdRound(
            groups = buildInitialHerdAnswerGroups(
                listOf(
                    HerdAnswerEntry("p1", "Alice", "Pepperoni"),
                    HerdAnswerEntry("p2", "Bob", "Pepperoni"),
                    HerdAnswerEntry("p3", "Cara", "Pineapple")
                )
            ),
            currentPinkCowHolderId = null,
            players = listOf(alice, bob, cara)
        )
        assertEquals(listOf("p1", "p2"), normalRound.cowWinnerIds)
        assertEquals("p3", normalRound.pinkCowRecipientId)
        assertEquals("p3", normalRound.nextPinkCowHolderId)
        assertTrue(normalRound.pinkCowChanged)
        assertFalse(normalRound.isMajorityTie)

        // 2. Majority tie (2 vs 2) -> 0 cows awarded, 0 solo answers -> Pink Cow stays with Cara
        val tieRound = evaluateHerdRound(
            groups = buildInitialHerdAnswerGroups(
                listOf(
                    HerdAnswerEntry("p1", "Alice", "Dog"),
                    HerdAnswerEntry("p2", "Bob", "Dog"),
                    HerdAnswerEntry("p3", "Cara", "Cat"),
                    HerdAnswerEntry("p4", "Dan", "Cat")
                )
            ),
            currentPinkCowHolderId = "p3",
            players = listOf(alice, bob, cara, dan)
        )
        assertTrue(tieRound.cowWinnerIds.isEmpty())
        assertTrue(tieRound.isMajorityTie)
        assertNull(tieRound.pinkCowRecipientId)
        assertEquals("p3", tieRound.nextPinkCowHolderId)
        assertFalse(tieRound.pinkCowChanged)

        // 3. All unique (4 solo answers) -> 0 cows awarded, multiple solos so Pink Cow stays where it is
        val uniqueRound = evaluateHerdRound(
            groups = buildInitialHerdAnswerGroups(
                listOf(
                    HerdAnswerEntry("p1", "Alice", "Red"),
                    HerdAnswerEntry("p2", "Bob", "Blue"),
                    HerdAnswerEntry("p3", "Cara", "Green"),
                    HerdAnswerEntry("p4", "Dan", "Yellow")
                )
            ),
            currentPinkCowHolderId = "p3",
            players = listOf(alice, bob, cara, dan)
        )
        assertTrue(uniqueRound.allUnique)
        assertTrue(uniqueRound.cowWinnerIds.isEmpty())
        assertNull(uniqueRound.pinkCowRecipientId)
        assertEquals("p3", uniqueRound.nextPinkCowHolderId)

        // 4. Pink Cow holder at 8 cows CANNOT win!
        val blockedHolderRound = evaluateHerdRound(
            groups = buildInitialHerdAnswerGroups(
                listOf(
                    HerdAnswerEntry("p1", "Alice", "Coffee"),
                    HerdAnswerEntry("p2", "Bob", "Tea"),
                    HerdAnswerEntry("p3", "Cara", "Coffee")
                )
            ),
            currentPinkCowHolderId = "p3",
            players = listOf(
                alice.copy(cows = 3),
                bob.copy(cows = 4),
                cara.copy(cows = 7) // Cara gains 8th cow AND holds Pink Cow? Wait: Bob is sole solo so Pink Cow moves to Bob!
            )
        )
        // Because Bob had the sole solo answer, Pink Cow moved from Cara to Bob -> Cara is now free and wins!
        assertEquals("p2", blockedHolderRound.nextPinkCowHolderId)
        assertEquals("p3", blockedHolderRound.winnerPlayerId)

        // Now test when Cara keeps the Pink Cow (e.g., 2+2 tie or Cara has no cows away from holder) at 8 cows:
        val stillBlockedRound = evaluateHerdRound(
            groups = buildInitialHerdAnswerGroups(
                listOf(
                    HerdAnswerEntry("p1", "Alice", "Coffee"),
                    HerdAnswerEntry("p2", "Bob", "Tea"),
                    HerdAnswerEntry("p3", "Cara", "Coffee"),
                    HerdAnswerEntry("p4", "Dan", "Juice")
                )
            ),
            currentPinkCowHolderId = "p3",
            players = listOf(
                alice.copy(cows = 3),
                bob.copy(cows = 4),
                cara.copy(cows = 7),
                dan.copy(cows = 2)
            )
        )
        assertEquals("p3", stillBlockedRound.nextPinkCowHolderId)
        assertNull(stillBlockedRound.winnerPlayerId)

        // 5. Two Pink-Cow-free players reach 8 cows simultaneously -> sudden death target bumps to 9
        val suddenDeathRound = evaluateHerdRound(
            groups = buildInitialHerdAnswerGroups(
                listOf(
                    HerdAnswerEntry("p1", "Alice", "Coffee"),
                    HerdAnswerEntry("p2", "Bob", "Coffee"),
                    HerdAnswerEntry("p3", "Cara", "Tea")
                )
            ),
            currentPinkCowHolderId = "p3",
            players = listOf(
                alice.copy(cows = 7),
                bob.copy(cows = 7),
                cara.copy(cows = 2)
            ),
            winTargetCows = HERD_MENTALITY_DEFAULT_WIN_TARGET
        )
        assertNull(suddenDeathRound.winnerPlayerId)
        assertTrue(suddenDeathRound.tiebreakerTriggered)
        assertEquals(9, suddenDeathRound.nextWinTargetCows)
    }

    @Test
    fun `blank slate starter pack has 160 unique valid cues isolated from other games and remote dedup works`() {
        val bsPacks = BuiltInContentCatalog.builtInPacks.filter { it.isForBlankSlate() }
        assertEquals(1, bsPacks.size)
        val classicPack = bsPacks.first()
        assertEquals("builtin_blank_slate_classic", classicPack.id)
        assertEquals(GameMode.BLANK_SLATE_CUES, classicPack.mode)
        assertEquals(PackTargetGame.BLANK_SLATE, classicPack.targetGame)
        assertFalse(classicPack.isForImposter())
        assertFalse(classicPack.isForJustOne())
        assertFalse(classicPack.isForActYourAge())
        assertFalse(classicPack.isForHerdMentality())

        assertEquals(160, BLANK_SLATE_STARTER_CUES.size)
        assertEquals(160, classicPack.wordItems.size)
        assertEquals(
            classicPack.wordItems.size,
            classicPack.wordItems.map { it.word.trim().lowercase() }.distinct().size
        )
        assertTrue(classicPack.wordItems.all { isBlankSlateCueValid(it.word) })

        val filtered = filterUnseenRemoteBlankSlateCues(
            existingPack = classicPack,
            remoteCues = listOf(
                WordItem("r_dup", "Blank Slate", BLANK_SLATE_STARTER_CUES.first()),
                WordItem("r_no_blank", "Blank Slate", "No Blank Here"),
                WordItem("r_new", "Blank Slate", "Roller ______")
            )
        )
        assertEquals(listOf("Roller ______"), filtered.map { it.word })
    }

    @Test
    fun `blank slate validates single word answers and groups plurals and slight typos cleanly`() {
        assertNull(getBlankSlateAnswerValidationError("Coffee", "Morning ______"))
        assertNotNull(getBlankSlateAnswerValidationError("", "Morning ______"))
        assertNotNull(getBlankSlateAnswerValidationError("Ice cream", "Cream ______"))
        assertNotNull(getBlankSlateAnswerValidationError("A", "Letter ______"))
        assertNotNull(getBlankSlateAnswerValidationError("Morning", "Morning ______"))

        assertTrue(areBlankSlateAnswersSimilar("Coffee", "coffees"))
        assertTrue(areBlankSlateAnswersSimilar("Restuarant", "Restaurant"))
        assertFalse(areBlankSlateAnswersSimilar("Bat", "Cat"))
        assertFalse(areBlankSlateAnswersSimilar("Boat", "Coat"))

        val initialGroups = buildInitialBlankSlateGroups(
            listOf(
                BlankSlateAnswerEntry("p1", "Alice", "Soda"),
                BlankSlateAnswerEntry("p2", "Bob", "sodas"),
                BlankSlateAnswerEntry("p3", "Cara", "Pop"),
                BlankSlateAnswerEntry("p4", "Dan", "Juice")
            )
        )
        assertEquals(3, initialGroups.size)

        val sodaGroup = initialGroups.first { it.members.any { m -> m.playerId == "p1" } }
        val popGroup = initialGroups.first { it.members.any { m -> m.playerId == "p3" } }
        assertEquals(2, sodaGroup.size)

        val merged = mergeBlankSlateGroups(initialGroups, popGroup.groupId, sodaGroup.groupId)
        assertEquals(2, merged.size)
        val combined = merged.first { it.groupId == sodaGroup.groupId }
        assertEquals(3, combined.size)

        val split = splitBlankSlateMemberFromGroup(merged, combined.groupId, "p3")
        assertEquals(3, split.size)
    }

    @Test
    fun `blank slate scoring awards 3 for pairs, 1 for crowds, 0 for solo, and triggers tiebreaker`() {
        val alice = BlankSlatePlayer("p1", "Alice", 0)
        val bob = BlankSlatePlayer("p2", "Bob", 1)
        val cara = BlankSlatePlayer("p3", "Cara", 2)
        val dan = BlankSlatePlayer("p4", "Dan", 3)
        val eli = BlankSlatePlayer("p5", "Eli", 4)
        val fay = BlankSlatePlayer("p6", "Fay", 5)

        val eval = evaluateBlankSlateRound(
            groups = buildInitialBlankSlateGroups(
                listOf(
                    BlankSlateAnswerEntry("p1", "Alice", "Soda"),
                    BlankSlateAnswerEntry("p2", "Bob", "Soda"), // pair -> +3
                    BlankSlateAnswerEntry("p3", "Cara", "Cone"),
                    BlankSlateAnswerEntry("p4", "Dan", "Cone"),
                    BlankSlateAnswerEntry("p5", "Eli", "Cone"), // crowd (3) -> +1
                    BlankSlateAnswerEntry("p6", "Fay", "Cheese") // solo -> 0
                )
            ),
            players = listOf(alice, bob, cara, dan, eli, fay),
            winTargetPoints = BLANK_SLATE_DEFAULT_WIN_TARGET
        )
        assertEquals(3, eval.playerPointsAwarded["p1"])
        assertEquals(3, eval.playerPointsAwarded["p2"])
        assertEquals(1, eval.playerPointsAwarded["p3"])
        assertEquals(1, eval.playerPointsAwarded["p4"])
        assertEquals(1, eval.playerPointsAwarded["p5"])
        assertEquals(0, eval.playerPointsAwarded["p6"])
        assertNull(eval.winnerPlayerId)

        // Two players tie at 25+ -> sudden-death target bumps to highest + 1
        val tieEval = evaluateBlankSlateRound(
            groups = buildInitialBlankSlateGroups(
                listOf(
                    BlankSlateAnswerEntry("p1", "Alice", "Cone"),
                    BlankSlateAnswerEntry("p2", "Bob", "Cone"),
                    BlankSlateAnswerEntry("p3", "Cara", "Tea")
                )
            ),
            players = listOf(
                alice.copy(score = 22),
                bob.copy(score = 22),
                cara.copy(score = 10)
            ),
            winTargetPoints = 25
        )
        assertNull(tieEval.winnerPlayerId)
        assertTrue(tieEval.tiebreakerTriggered)
        assertEquals(26, tieEval.nextWinTargetPoints)
    }

    @Test
    fun `just one disallows clues containing or contained inside mystery word`() {
        assertTrue(doesJustOneClueContainMysteryWord("Sun", "Sunflower"))
        assertTrue(doesJustOneClueContainMysteryWord("Sunflower", "Sun"))
        assertTrue(doesJustOneClueContainMysteryWord("Cream", "Ice Cream"))
        assertFalse(doesJustOneClueContainMysteryWord("Desert", "Camel"))

        assertNotNull(getJustOneClueValidationError("Sun", "Sunflower"))
        assertNull(getJustOneClueValidationError("Desert", "Camel"))

        val flagged = autoFlagDuplicateClues(
            listOf(
                JustOneClue("c1", 1, "Alice", 1, "Sun"),
                JustOneClue("c2", 2, "Bob", 1, "Petal")
            ),
            mysteryWord = "Sunflower"
        )
        assertTrue(flagged[0].isCanceled)
        assertFalse(flagged[1].isCanceled)
    }

    @Test
    fun `room game type wire parsing and imposter chime transitions work cleanly`() {
        assertEquals(RoomGameType.IMPOSTER, RoomGameType.fromWire("imposter"))

        fun makeImposterState(phase: String, status: String = "PLAYING"): RoomStateProjection =
            RoomStateProjection(
                roomCode = "ROOM42",
                gameType = RoomGameType.IMPOSTER,
                status = status,
                myPlayerId = "p1",
                myName = "Alice",
                mySeatIndex = 0,
                isHost = true,
                seats = emptyList(),
                justOne = null,
                actYourAge = null,
                imposter = if (status == "LOBBY") null else ImposterRoomProjection(
                    mode = "WORDS",
                    phase = phase,
                    roundNumber = 1,
                    discussionSeconds = 90,
                    discussionEndsAtMs = null,
                    category = "Food",
                    isMeImposter = false,
                    myWord = "Pizza",
                    myQuestion = null,
                    secretWord = null,
                    mainQuestion = null,
                    imposterQuestion = null,
                    mainQuestionRevealed = false,
                    startingPlayerId = "p1",
                    startingPlayerName = "Alice",
                    isMeReady = false,
                    mySubmittedAnswer = null,
                    myVoteNoImposters = false,
                    myVoteSuspectIds = emptyList(),
                    hasVoted = false,
                    playerStatuses = emptyList(),
                    results = null
                )
            )

        val lobby = makeImposterState("ROLE_VIEW", status = "LOBBY")
        val roleView = makeImposterState("ROLE_VIEW")
        val discussion = makeImposterState("DISCUSSION")
        val voting = makeImposterState("VOTING")
        val results = makeImposterState("RESULTS")

        assertEquals(RoomChimeType.ACTION_READY, determineRoomChimeType(lobby, roleView))
        assertEquals(RoomChimeType.ALL_READY, determineRoomChimeType(roleView, discussion))
        assertEquals(RoomChimeType.ACTION_READY, determineRoomChimeType(discussion, voting))
        assertEquals(RoomChimeType.ROUND_DONE, determineRoomChimeType(voting, results))
    }

    @Test
    fun `pink cow realistic voices cover 7 non-repeating variants and synthesize audible pcm`() {
        val allVariants = PinkCowMooVariant.entries
        assertEquals(7, allVariants.size)
        assertEquals(
            setOf(
                PinkCowMooVariant.REAL_PASTURE_COW,
                PinkCowMooVariant.LONG_MEADOW_MOO,
                PinkCowMooVariant.RASPY_BARN_HEIFER,
                PinkCowMooVariant.DEEP_ANGUS_BULL,
                PinkCowMooVariant.WARM_DAIRY_COW,
                PinkCowMooVariant.LOWING_HERD_CALF,
                PinkCowMooVariant.DOUBLE_PASTURE_MOO
            ),
            allVariants.toSet()
        )

        allVariants.forEach { previous ->
            for (idx in 0 until allVariants.size - 1) {
                val next = selectNextPinkCowMooVariant(
                    lastVariant = previous,
                    randomIndex = { idx }
                )
                assertFalse(
                    "selectNextPinkCowMooVariant repeated $previous",
                    next == previous
                )
            }
        }

        val player = PinkCowMooPlayer()
        try {
            allVariants.forEach { variant ->
                val pcm = player.synthesizeVariantPcm(variant)
                assertTrue("PCM for $variant should exceed 20000 samples", pcm.size > 20_000)
                val peak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
                assertTrue("PCM peak for $variant should be audible ($peak)", peak > 5_000)
            }
        } finally {
            player.release()
        }
    }

    @Test
    fun `scorecard handles negative scores, target win in highest and lowest modes, and ties`() {
        assertEquals(-15, parseSignedScoreInput(" -15 "))
        assertEquals(-7, parseSignedScoreInput("\u22127"))
        assertEquals(42, parseSignedScoreInput("+42"))
        assertNull(parseSignedScoreInput("-"))
        assertNull(parseSignedScoreInput("abc"))
        assertNull(parseSignedScoreInput("12.5"))

        val players = listOf(
            ScorecardPlayer(id = "a", name = "Alex"),
            ScorecardPlayer(id = "b", name = "Sam"),
            ScorecardPlayer(id = "c", name = "Maya")
        )
        val stateHigh = ScorecardState(
            players = players,
            roundCount = 3,
            scores = mapOf(
                "a" to mapOf(0 to 40, 1 to -10, 2 to 20), // 50
                "b" to mapOf(0 to 30, 1 to 20), // 50
                "c" to mapOf(0 to 15, 1 to -25) // -10
            ),
            targetScore = 50,
            winMode = ScorecardWinMode.HIGHEST_WINS
        )
        val evalHigh = evaluateScorecard(stateHigh)
        assertTrue(evalHigh.gameOver)
        assertEquals(listOf("a", "b"), evalHigh.winners.map { it.player.id })
        assertEquals(-10, evalHigh.summaries.first { it.player.id == "c" }.total)

        val stateLow = stateHigh.copy(
            targetScore = 50,
            winMode = ScorecardWinMode.LOWEST_WINS
        )
        val evalLow = evaluateScorecard(stateLow)
        assertTrue(evalLow.gameOver)
        assertEquals(listOf("c"), evalLow.winners.map { it.player.id })

        val stateOpen = stateHigh.copy(targetScore = null, winMode = ScorecardWinMode.LOWEST_WINS)
        val evalOpen = evaluateScorecard(stateOpen)
        assertFalse(evalOpen.gameOver)
        assertTrue(evalOpen.winners.isEmpty())
        assertEquals(listOf("c"), evalOpen.leaders.map { it.player.id })

        val (blankNext, blankFilled) = advanceScorecardToNextRound(stateHigh, fillBlanksWithZero = false)
        assertEquals(4, blankNext.roundCount)
        assertEquals(0, blankFilled)
        assertNull(blankNext.scores["b"]?.get(2))

        val (filledNext, filledCount) = advanceScorecardToNextRound(stateHigh, fillBlanksWithZero = true)
        assertEquals(4, filledNext.roundCount)
        assertEquals(2, filledCount)
        assertEquals(20, filledNext.scores["a"]?.get(2))
        assertEquals(0, filledNext.scores["b"]?.get(2))
        assertEquals(0, filledNext.scores["c"]?.get(2))

        // Positive int parser for max rounds
        assertEquals(5, parsePositiveIntInput(" 5 "))
        assertNull(parsePositiveIntInput("0"))
        assertNull(parsePositiveIntInput("-2"))
        assertNull(parsePositiveIntInput("3.5"))
        assertNull(parsePositiveIntInput(""))

        // Winning vs manual sort order (respects high/low + competition ranks on ties)
        val unsortedPlayers = listOf(
            ScorecardPlayer(id = "c", name = "Maya"),
            ScorecardPlayer(id = "a", name = "Alex"),
            ScorecardPlayer(id = "b", name = "Sam")
        )
        val sortScores = mapOf(
            "c" to mapOf(0 to -10),
            "a" to mapOf(0 to 25),
            "b" to mapOf(0 to 25)
        )
        val manualEval = evaluateScorecard(
            ScorecardState(players = unsortedPlayers, roundCount = 1, scores = sortScores, sortMode = ScorecardSortMode.MANUAL)
        )
        assertEquals(listOf("c", "a", "b"), manualEval.summaries.map { it.player.id })

        val winHighEval = evaluateScorecard(
            ScorecardState(
                players = unsortedPlayers,
                roundCount = 1,
                scores = sortScores,
                winMode = ScorecardWinMode.HIGHEST_WINS,
                sortMode = ScorecardSortMode.WINNING
            )
        )
        assertEquals(listOf("a", "b", "c"), winHighEval.summaries.map { it.player.id })
        assertEquals(listOf(1, 1, 3), winHighEval.summaries.map { it.rank })

        val winLowEval = evaluateScorecard(
            ScorecardState(
                players = unsortedPlayers,
                roundCount = 1,
                scores = sortScores,
                winMode = ScorecardWinMode.LOWEST_WINS,
                sortMode = ScorecardSortMode.WINNING
            )
        )
        assertEquals(listOf("c", "a", "b"), winLowEval.summaries.map { it.player.id })
        assertEquals(listOf(1, 2, 2), winLowEval.summaries.map { it.rank })

        // Round limit only: ends when all players complete targetRounds or roundCount > targetRounds
        val roundsPartial = evaluateScorecard(
            ScorecardState(
                players = players,
                roundCount = 2,
                scores = mapOf(
                    "a" to mapOf(0 to 10, 1 to 15),
                    "b" to mapOf(0 to 12, 1 to 8),
                    "c" to mapOf(0 to 20)
                ),
                targetRounds = 2,
                winMode = ScorecardWinMode.HIGHEST_WINS
            )
        )
        assertFalse(roundsPartial.gameOver)
        assertEquals(ScorecardEndReason.NONE, roundsPartial.endReason)

        val roundsComplete = evaluateScorecard(
            ScorecardState(
                players = players,
                roundCount = 2,
                scores = mapOf(
                    "a" to mapOf(0 to 10, 1 to 15), // 25
                    "b" to mapOf(0 to 12, 1 to 8),  // 20
                    "c" to mapOf(0 to 20, 1 to 10)  // 30
                ),
                targetRounds = 2,
                winMode = ScorecardWinMode.HIGHEST_WINS
            )
        )
        assertTrue(roundsComplete.gameOver)
        assertEquals(ScorecardEndReason.ROUND_LIMIT, roundsComplete.endReason)
        assertEquals(listOf("c"), roundsComplete.winners.map { it.player.id })

        val roundsAdvancedPast = evaluateScorecard(
            ScorecardState(
                players = players,
                roundCount = 3,
                scores = mapOf("a" to mapOf(0 to 10)),
                targetRounds = 2,
                winMode = ScorecardWinMode.HIGHEST_WINS
            )
        )
        assertTrue(roundsAdvancedPast.gameOver)
        assertEquals(ScorecardEndReason.ROUND_LIMIT, roundsAdvancedPast.endReason)

        // Combination of both targetScore and targetRounds: ends when either is hit (or BOTH simultaneously)
        val comboScoreFirst = evaluateScorecard(
            ScorecardState(
                players = players,
                roundCount = 1,
                scores = mapOf("a" to mapOf(0 to 60), "b" to mapOf(0 to 10), "c" to mapOf(0 to 5)),
                targetScore = 50,
                targetRounds = 5,
                winMode = ScorecardWinMode.HIGHEST_WINS
            )
        )
        assertTrue(comboScoreFirst.gameOver)
        assertEquals(ScorecardEndReason.SCORE_TARGET, comboScoreFirst.endReason)

        val comboRoundsFirst = evaluateScorecard(
            ScorecardState(
                players = players,
                roundCount = 2,
                scores = mapOf(
                    "a" to mapOf(0 to 5, 1 to 5),
                    "b" to mapOf(0 to 2, 1 to 3),
                    "c" to mapOf(0 to 4, 1 to 4)
                ),
                targetScore = 50,
                targetRounds = 2,
                winMode = ScorecardWinMode.LOWEST_WINS
            )
        )
        assertTrue(comboRoundsFirst.gameOver)
        assertEquals(ScorecardEndReason.ROUND_LIMIT, comboRoundsFirst.endReason)
        assertEquals(listOf("b"), comboRoundsFirst.winners.map { it.player.id })

        val comboBoth = evaluateScorecard(
            ScorecardState(
                players = players,
                roundCount = 2,
                scores = mapOf(
                    "a" to mapOf(0 to 30, 1 to 25),
                    "b" to mapOf(0 to 10, 1 to 10),
                    "c" to mapOf(0 to 5, 1 to 15)
                ),
                targetScore = 50,
                targetRounds = 2,
                winMode = ScorecardWinMode.HIGHEST_WINS
            )
        )
        assertTrue(comboBoth.gameOver)
        assertEquals(ScorecardEndReason.SCORE_AND_ROUNDS, comboBoth.endReason)
        assertEquals(listOf("a"), comboBoth.winners.map { it.player.id })
    }

    @Test
    fun `grouping tool parses names and supports size and count modes with balance or remainder`() {
        val names = parsePlayerNamesList("Alex, Sam\nMaya; Zoe\n\nLiam, Noah, Emma, Oli, Kai, Tess")
        assertEquals(10, names.size)

        assertTrue(hasUnevenGroupDivision(10, GroupingMode.BY_GROUP_SIZE, 3))
        assertTrue(hasUnevenGroupDivision(10, GroupingMode.BY_GROUP_COUNT, 3))
        assertFalse(hasUnevenGroupDivision(9, GroupingMode.BY_GROUP_SIZE, 3))

        assertEquals(
            listOf(3, 3, 2, 2),
            computeGroupSizePreview(10, GroupingMode.BY_GROUP_SIZE, 3, GroupingRemainderMode.BALANCE_EVENLY)
        )
        assertEquals(
            listOf(3, 3, 3, 1),
            computeGroupSizePreview(10, GroupingMode.BY_GROUP_SIZE, 3, GroupingRemainderMode.LEAVE_REMAINDER)
        )
        assertEquals(
            listOf(4, 3, 3),
            computeGroupSizePreview(10, GroupingMode.BY_GROUP_COUNT, 3, GroupingRemainderMode.BALANCE_EVENLY)
        )
        assertEquals(
            listOf(3, 3, 3, 1),
            computeGroupSizePreview(10, GroupingMode.BY_GROUP_COUNT, 3, GroupingRemainderMode.LEAVE_REMAINDER)
        )

        val groups = generateShuffledGroups(
            names = names,
            mode = GroupingMode.BY_GROUP_COUNT,
            value = 3,
            remainderMode = GroupingRemainderMode.BALANCE_EVENLY,
            random = kotlin.random.Random(42)
        )
        assertEquals(listOf(4, 3, 3), groups.map { it.size })
        assertEquals(names.toSet(), groups.flatten().toSet())
        assertTrue(formatGroupsForSharing(groups).startsWith("Group 1:"))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `skipping prompt word or question clears all entered answers across game viewmodels`() {
        val dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            val stubDao = Proxy.newProxyInstance(
                ImposterDao::class.java.classLoader,
                arrayOf(ImposterDao::class.java)
            ) { _, method, _ ->
                when (method.name) {
                    "observeCustomPacksWithItems",
                    "observeAllPackExpansions",
                    "observePackOverrideStates",
                    "observePlayedPromptKeys",
                    "observePlayedPrompts",
                    "observePackFreshness",
                    "observeRecentPlayers" -> flowOf(emptyList<Any>())
                    "observeSyncPreferences" -> flowOf(null)
                    else -> Unit
                }
            } as ImposterDao
            val repo = GameRepository(stubDao)

            // 1) Imposter Question Mode: keeps submitted answers through VOTING and clears all answers when prompt is skipped
            val impVm = com.example.ui.viewmodel.GameViewModel(repo)
            listOf("Alice", "Bob", "Carol").forEach { impVm.addPlayerName(it) }
            impVm.selectMode(GameMode.QUESTIONS)
            assertTrue(impVm.startRound())
            val firstPromptRevision = impVm.roundState.value.promptRevision
            val pAlice = impVm.roundState.value.players[0]
            val pBob = impVm.roundState.value.players[1]
            val pCarol = impVm.roundState.value.players[2]
            impVm.markPlayerViewed(pAlice.id, submittedAnswer = "Pepperoni")
            impVm.markPlayerViewed(pBob.id, submittedAnswer = "Mint Chip")
            impVm.markPlayerViewed(pCarol.id, submittedAnswer = "Sausage")
            impVm.proceedToDiscussionOrder()
            impVm.proceedToVoting()
            assertEquals("Pepperoni", impVm.roundState.value.players[0].submittedAnswer)
            assertEquals("Mint Chip", impVm.roundState.value.players[1].submittedAnswer)
            assertEquals("Sausage", impVm.roundState.value.players[2].submittedAnswer)
            assertTrue(impVm.skipPromptInRound())
            assertEquals(firstPromptRevision + 1, impVm.roundState.value.promptRevision)
            assertTrue(impVm.roundState.value.players.all { it.submittedAnswer.isEmpty() && !it.hasViewedRole })

            // 2) Just One: skipping card clears submitted clues and increments promptRevision
            val joVm = com.example.ui.viewmodel.JustOneViewModel(repo)
            listOf("Alice", "Bob", "Carol").forEach { joVm.addPlayerName(it) }
            assertTrue(joVm.startGame())
            val joRevBefore = joVm.activeState.value.promptRevision
            val firstWriterSeat = joVm.activeState.value.writerStatuses.first().seatIndex
            joVm.submitWriterClues(firstWriterSeat, listOf("Alpha", "Beta"))
            assertEquals(2, joVm.activeState.value.submittedClues.size)
            assertTrue(joVm.skipCardInRound())
            assertTrue(joVm.activeState.value.submittedClues.isEmpty())
            assertEquals(joRevBefore + 1, joVm.activeState.value.promptRevision)

            // 3) Herd Mentality: skipping question clears submissions & answer groups and bumps promptRevision
            val hmVm = com.example.ui.viewmodel.HerdMentalityViewModel(repo)
            listOf("Alice", "Bob", "Carol").forEach { hmVm.addPlayerName(it) }
            assertTrue(hmVm.startPassAndPlayGame())
            val hmRevBefore = hmVm.roundState.value.promptRevision
            hmVm.openActivePlayerAnswerInput()
            hmVm.updateDraftAnswerInput("Pizza")
            hmVm.submitActivePlayerAnswer()
            assertEquals(1, hmVm.roundState.value.submissions.size)
            hmVm.skipQuestion()
            assertTrue(hmVm.roundState.value.submissions.isEmpty())
            assertEquals("", hmVm.roundState.value.draftAnswerInput)
            assertEquals(hmRevBefore + 1, hmVm.roundState.value.promptRevision)

            // 4) Blank Slate: skipping cue clears submissions & answer groups and bumps promptRevision
            val bsVm = com.example.ui.viewmodel.BlankSlateViewModel(repo)
            listOf("Alice", "Bob", "Carol").forEach { bsVm.addPlayerName(it) }
            assertTrue(bsVm.startPassAndPlayGame())
            val bsRevBefore = bsVm.roundState.value.promptRevision
            bsVm.openActivePlayerAnswerInput()
            bsVm.updateDraftAnswerInput("Cake")
            bsVm.submitActivePlayerAnswer()
            assertEquals(1, bsVm.roundState.value.submissions.size)
            bsVm.skipCue()
            assertTrue(bsVm.roundState.value.submissions.isEmpty())
            assertEquals("", bsVm.roundState.value.draftAnswerInput)
            assertEquals(bsRevBefore + 1, bsVm.roundState.value.promptRevision)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
