package com.example

import com.example.wordconnect.GridCoord
import com.example.wordconnect.WordConnectDictionary
import com.example.wordconnect.WordConnectDifficulty
import com.example.wordconnect.WordConnectEngine
import com.example.wordconnect.WordConnectSavedBoard
import com.example.wordconnect.WordConnectSubmitResult
import com.example.wordconnect.WordOrientation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WordConnectGameTest {

    @Test
    fun testCrosswordGenerationAcrossAllDifficultiesAndSeeds() {
        val difficulties = listOf(
            WordConnectDifficulty.FOUR_LETTERS to WordConnectDictionary.SEEDS_4.size,
            WordConnectDifficulty.FIVE_LETTERS to WordConnectDictionary.SEEDS_5.size,
            WordConnectDifficulty.SIX_LETTERS to WordConnectDictionary.SEEDS_6.size,
            WordConnectDifficulty.SEVEN_LETTERS to WordConnectDictionary.SEEDS_7.size,
            WordConnectDifficulty.EIGHT_LETTERS to WordConnectDictionary.SEEDS_8.size
        )

        for ((difficulty, count) in difficulties) {
            for (n in 1..count) {
                val puzzle = WordConnectEngine.generatePuzzle(puzzleNumber = n, difficulty = difficulty)
                assertTrue(
                    "Expected at least 3 placed words for $difficulty puzzle $n (${puzzle.seedWord})",
                    puzzle.placedWords.size >= 3
                )
                assertTrue(
                    "Expected placed words to come from PREFERRED_TARGET_WORDS for ${puzzle.seedWord}: ${puzzle.targetWords}",
                    puzzle.targetWords.all { it in WordConnectDictionary.PREFERRED_TARGET_WORDS }
                )
                assertEquals(puzzle.seedWord.length, puzzle.wheelLetters.size)
                assertValidCrosswordGeometry(puzzle.placedWords)
            }
        }
    }

    @Test
    fun testDictionaryIncludesEverydayWordsAndExcludesObscureScrabbleTerms() {
        listOf(
            "TEARS", "TARES", "HER", "HERS", "HEROS", "LOUDER", "NEWS", "RATES", "STARS", "TREASURE",
            "HOUSED", "HURLED", "RUSHED", "ROUSED", "HORDES", "SHORED", "SOURED", "SOULED", "DOUSER", "RESOLD",
            "OTHERS", "ROUTES", "HERONS", "THORNS", "TONSURE", "GIANTS", "GRANTS", "GRAINS", "TRIALS",
            "CRUMPET", "CRUMPETS", "SPRUCE", "SCORED", "VIDEOS", "VOICES", "INSECT", "NICEST",
            "COMPUTE", "TROUPE", "LINEAR", "ALIGNER", "QUIETS", "QUOTES", "UNITES", "PANELS", "PETALS", "PLANES",
            "TWANGIER", "SHOED", "AHOY", "OOPS", "ABS", "MEH"
        ).forEach { word ->
            assertTrue("Expected $word to be valid", WordConnectDictionary.isValidWord(word))
        }
        assertTrue(
            "Expected ALL_WORDS to contain strictly 3..8 letter uppercase A-Z words",
            WordConnectDictionary.ALL_WORDS.all { it.length in 3..8 && it.all { ch -> ch in 'A'..'Z' } }
        )
        listOf("TELA", "TELD", "TEFF", "SYCE", "VROW", "VUGG", "XYST").forEach { obscure ->
            assertFalse("Expected $obscure to be excluded", WordConnectDictionary.isValidWord(obscure))
        }
        val starlingSubs = WordConnectDictionary.subWordsFor("STARLING")
        assertTrue("Expected STARLING subwords to include STAIR", "STAIR" in starlingSubs)
        assertTrue("Expected STARLING subwords to include TRAIL", "TRAIL" in starlingSubs)
        assertTrue("Expected STARLING subwords to include GIANTS", "GIANTS" in starlingSubs)
        assertTrue("Expected STARLING subwords to include GRANTS", "GRANTS" in starlingSubs)

        val shoulderSubs = WordConnectDictionary.subWordsFor("SHOULDER")
        listOf("LOUDER", "HOUSED", "HURLED", "RUSHED", "ROUSED", "HORDES", "SHORED", "SOURED", "SHOED", "RUED", "RUES").forEach { w ->
            assertTrue("Expected SHOULDER subwords to include $w", w in shoulderSubs)
        }

        val treasureSubs = WordConnectDictionary.subWordsFor("TREASURE")
        assertTrue("Expected TREASURE subwords to include TEARS", "TEARS" in treasureSubs)
        assertTrue("Expected TREASURE subwords to include TARES", "TARES" in treasureSubs)
        assertTrue("Expected TREASURE subwords to include SERRATE", "SERRATE" in treasureSubs)
    }

    @Test
    fun testSeedPoolsHaveNoAnagramOrPluralRepeats() {
        val pools = listOf(
            WordConnectDictionary.SEEDS_4,
            WordConnectDictionary.SEEDS_5,
            WordConnectDictionary.SEEDS_6,
            WordConnectDictionary.SEEDS_7,
            WordConnectDictionary.SEEDS_8
        )
        val allSeeds = pools.flatten()
        assertEquals("Expected all seeds across pools to be unique", allSeeds.size, allSeeds.toSet().size)

        pools.forEach { pool ->
            val signatures = pool.map { it.toCharArray().sorted().joinToString("") }
            assertEquals("Expected no same-pool anagrams in $pool", pool.size, signatures.toSet().size)
        }

        val allSeedSet = allSeeds.toSet()
        for (seed in allSeeds) {
            assertFalse("Plural repeat found for $seed", "${seed}S" in allSeedSet)
            assertFalse("Derived -ER repeat found for $seed", "${seed}ER" in allSeedSet)
            assertFalse("Derived -LY repeat found for $seed", "${seed}LY" in allSeedSet)
            assertFalse("Derived -ING repeat found for $seed", "${seed}ING" in allSeedSet)
        }
    }

    @Test
    fun testProgressiveDifficultyScalesUpToSevenAndEightLetters() {
        val p1 = WordConnectEngine.generatePuzzle(1, WordConnectDifficulty.PROGRESSIVE)
        val p4 = WordConnectEngine.generatePuzzle(4, WordConnectDifficulty.PROGRESSIVE)
        val p7 = WordConnectEngine.generatePuzzle(7, WordConnectDifficulty.PROGRESSIVE)
        val p11 = WordConnectEngine.generatePuzzle(11, WordConnectDifficulty.PROGRESSIVE)
        val p16 = WordConnectEngine.generatePuzzle(16, WordConnectDifficulty.PROGRESSIVE)

        assertEquals(4, p1.wheelLetters.size)
        assertEquals(5, p4.wheelLetters.size)
        assertEquals(6, p7.wheelLetters.size)
        assertEquals(7, p11.wheelLetters.size)
        assertEquals(8, p16.wheelLetters.size)
    }

    @Test
    fun testSubmitTargetWordsAndWinDetection() {
        var state = WordConnectEngine.createGame(
            puzzleNumber = 1,
            difficulty = WordConnectDifficulty.FOUR_LETTERS,
            hintsRemaining = 5,
            bonusProgressTowardHint = 0,
            unlimitedHints = false
        )
        val targets = state.puzzle.targetWords.toList()
        assertTrue(targets.size >= 3)

        targets.dropLast(1).forEach { word ->
            val res = WordConnectEngine.submitWord(state, word.lowercase())
            assertTrue(res is WordConnectSubmitResult.TargetWordFound)
            state = (res as WordConnectSubmitResult.TargetWordFound).nextState
            assertFalse(state.isWon)
            assertTrue(word in state.foundWords)
        }

        // Duplicate target word
        val dup = WordConnectEngine.submitWord(state, targets.first())
        assertTrue(dup is WordConnectSubmitResult.AlreadyFound)
        assertFalse((dup as WordConnectSubmitResult.AlreadyFound).isBonus)

        // Final target word wins puzzle
        val finalRes = WordConnectEngine.submitWord(state, targets.last())
        assertTrue(finalRes is WordConnectSubmitResult.TargetWordFound)
        state = (finalRes as WordConnectSubmitResult.TargetWordFound).nextState
        assertTrue(state.isWon)
        assertEquals(0, state.wordsRemaining)
    }

    @Test
    fun testBonusWordsEarnHintEveryThreeBonusWords() {
        var state = WordConnectEngine.createGame(
            puzzleNumber = 1,
            difficulty = WordConnectDifficulty.FIVE_LETTERS,
            hintsRemaining = 2,
            bonusProgressTowardHint = 0,
            unlimitedHints = false
        )
        val bonusCandidates = state.puzzle.validBonusWords.toList()
        assertTrue("Expected at least 3 bonus words", bonusCandidates.size >= 3)

        // 1st bonus word
        val res1 = WordConnectEngine.submitWord(state, bonusCandidates[0])
        assertTrue(res1 is WordConnectSubmitResult.BonusWordFound)
        val b1 = res1 as WordConnectSubmitResult.BonusWordFound
        assertFalse(b1.earnedHint)
        state = b1.nextState
        assertEquals(2, state.hintsRemaining)
        assertEquals(1, state.bonusProgressTowardHint)

        // Duplicate bonus word
        val dup = WordConnectEngine.submitWord(state, bonusCandidates[0])
        assertTrue(dup is WordConnectSubmitResult.AlreadyFound)
        assertTrue((dup as WordConnectSubmitResult.AlreadyFound).isBonus)

        // 2nd bonus word
        val res2 = WordConnectEngine.submitWord(state, bonusCandidates[1]) as WordConnectSubmitResult.BonusWordFound
        assertFalse(res2.earnedHint)
        state = res2.nextState
        assertEquals(2, state.hintsRemaining)
        assertEquals(2, state.bonusProgressTowardHint)

        // 3rd bonus word grants +1 hint and wraps progress
        val res3 = WordConnectEngine.submitWord(state, bonusCandidates[2]) as WordConnectSubmitResult.BonusWordFound
        assertTrue(res3.earnedHint)
        state = res3.nextState
        assertEquals(3, state.hintsRemaining)
        assertEquals(0, state.bonusProgressTowardHint)
    }

    @Test
    fun testInvalidAndTooShortWords() {
        val state = WordConnectEngine.createGame(
            puzzleNumber = 1,
            difficulty = WordConnectDifficulty.FOUR_LETTERS,
            hintsRemaining = 5,
            bonusProgressTowardHint = 0,
            unlimitedHints = false
        )
        val tooShort = WordConnectEngine.submitWord(state, "AB")
        assertTrue(tooShort is WordConnectSubmitResult.Invalid)

        val nonsense = WordConnectEngine.submitWord(state, "ZZZZ")
        assertTrue(nonsense is WordConnectSubmitResult.Invalid)
    }

    @Test
    fun testRandomHintAndUnlimitedHints() {
        val base = WordConnectEngine.createGame(
            puzzleNumber = 1,
            difficulty = WordConnectDifficulty.SEVEN_LETTERS,
            hintsRemaining = 1,
            bonusProgressTowardHint = 0,
            unlimitedHints = false
        )

        val afterRandom = WordConnectEngine.useRandomHint(base, Random(42))
        assertNotNull(afterRandom)
        assertEquals(1, afterRandom!!.revealedCells.size)
        assertEquals(0, afterRandom.hintsRemaining)

        // Out of hints when unlimitedHints = false
        assertNull(WordConnectEngine.useRandomHint(afterRandom))

        // Unlimited hints reveals additional cell without decrementing hint count
        val unlimitedState = afterRandom.copy(unlimitedHints = true)
        val afterUnlimited = WordConnectEngine.useRandomHint(unlimitedState, Random(7))
        assertNotNull(afterUnlimited)
        assertEquals(2, afterUnlimited!!.revealedCells.size)
        assertEquals(0, afterUnlimited.hintsRemaining)
    }

    @Test
    fun testShuffleWheelChangesOrderWhilePreservingLetters() {
        val state = WordConnectEngine.createGame(
            puzzleNumber = 2,
            difficulty = WordConnectDifficulty.EIGHT_LETTERS,
            hintsRemaining = 5,
            bonusProgressTowardHint = 0,
            unlimitedHints = false
        )
        val shuffled = WordConnectEngine.shuffleWheel(state, Random(7))
        assertNotEquals(state.wheelOrder, shuffled.wheelOrder)
        assertEquals(state.wheelOrder.sorted(), shuffled.wheelOrder.sorted())
    }

    @Test
    fun testNewGameResetsHintsAndBonusProgress() {
        val game = WordConnectEngine.createGame(
            puzzleNumber = 3,
            difficulty = WordConnectDifficulty.FIVE_LETTERS
        )
        assertEquals(0, game.hintsRemaining)
        assertEquals(0, game.bonusProgressTowardHint)
        assertTrue(game.bonusWordsFound.isEmpty())
    }

    @Test
    fun testRestoreGamePreservesProgressAndReturnsNullWhenInvalidOrWon() {
        var game = WordConnectEngine.createGame(
            puzzleNumber = 2,
            difficulty = WordConnectDifficulty.FIVE_LETTERS,
            hintsRemaining = 2,
            bonusProgressTowardHint = 0,
            unlimitedHints = false
        )
        val targets = game.puzzle.targetWords.toList()
        val firstTarget = targets.first()
        game = (WordConnectEngine.submitWord(game, firstTarget) as WordConnectSubmitResult.TargetWordFound).nextState

        val bonus = game.puzzle.validBonusWords.firstOrNull()
        if (bonus != null) {
            game = (WordConnectEngine.submitWord(game, bonus) as WordConnectSubmitResult.BonusWordFound).nextState
        }

        game = WordConnectEngine.useRandomHint(game, Random(11))!!
        game = WordConnectEngine.shuffleWheel(game, Random(19))

        val saved = WordConnectSavedBoard(
            puzzleNumber = game.puzzle.puzzleNumber,
            difficulty = WordConnectDifficulty.FIVE_LETTERS,
            seedWord = game.puzzle.seedWord,
            wheelOrder = game.wheelOrder,
            foundWords = game.foundWords,
            revealedCells = game.revealedCells,
            bonusWordsFound = game.bonusWordsFound,
            hintsRemaining = game.hintsRemaining,
            bonusProgressTowardHint = game.bonusProgressTowardHint,
            timerSeconds = 47
        )

        val restored = WordConnectEngine.restoreGame(saved, unlimitedHints = false)
        assertNotNull(restored)
        assertEquals(game.puzzle.seedWord, restored!!.puzzle.seedWord)
        assertEquals(game.wheelOrder, restored.wheelOrder)
        assertEquals(game.foundWords, restored.foundWords)
        assertEquals(game.revealedCells, restored.revealedCells)
        assertEquals(game.bonusWordsFound, restored.bonusWordsFound)
        assertEquals(game.hintsRemaining, restored.hintsRemaining)
        assertEquals(game.bonusProgressTowardHint, restored.bonusProgressTowardHint)
        assertFalse(restored.isWon)

        val wrongSeed = saved.copy(seedWord = "WRONG")
        assertNull(WordConnectEngine.restoreGame(wrongSeed))

        val alreadyWon = saved.copy(foundWords = game.puzzle.targetWords)
        assertNull(WordConnectEngine.restoreGame(alreadyWon))
    }

    private fun assertValidCrosswordGeometry(placed: List<com.example.wordconnect.PlacedWord>) {
        val cellMap = mutableMapOf<GridCoord, Char>()
        val dirsMap = mutableMapOf<GridCoord, MutableSet<WordOrientation>>()

        for (pw in placed) {
            val dr = if (pw.orientation == WordOrientation.VERTICAL) 1 else 0
            val dc = if (pw.orientation == WordOrientation.HORIZONTAL) 1 else 0
            val before = GridCoord(pw.startRow - dr, pw.startCol - dc)
            val after = GridCoord(pw.startRow + dr * pw.word.length, pw.startCol + dc * pw.word.length)

            for ((coord, ch) in pw.cells()) {
                val prev = cellMap[coord]
                if (prev != null) {
                    assertEquals("Mismatched intersection at $coord", prev, ch)
                    val dirs = dirsMap[coord].orEmpty()
                    assertFalse("Collinear overlap at $coord", pw.orientation in dirs)
                }
                cellMap[coord] = ch
                dirsMap.getOrPut(coord) { mutableSetOf() }.add(pw.orientation)
            }

            assertFalse("Occupied cell before $pw at $before", before in cellMap)
            assertFalse("Occupied cell after $pw at $after", after in cellMap)
        }

        // Verify connectivity via BFS
        if (placed.isNotEmpty()) {
            val start = placed.first().coords().first()
            val visited = mutableSetOf(start)
            val queue = ArrayDeque(listOf(start))
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                val neighbors = listOf(
                    GridCoord(cur.row - 1, cur.col),
                    GridCoord(cur.row + 1, cur.col),
                    GridCoord(cur.row, cur.col - 1),
                    GridCoord(cur.row, cur.col + 1)
                )
                neighbors.forEach { n ->
                    if (n in cellMap && visited.add(n)) {
                        queue.addLast(n)
                    }
                }
            }
            assertEquals("Crossword graph should be single connected component", cellMap.size, visited.size)
        }
    }
}
