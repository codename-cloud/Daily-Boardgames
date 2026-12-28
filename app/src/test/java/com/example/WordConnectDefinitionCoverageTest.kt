package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.wordconnect.WordConnectDictionary
import com.example.wordconnect.WordDefinitionRepository
import com.example.wordguess.WordGuessDictionary
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WordConnectDefinitionCoverageTest {

    @Test
    fun allValidWordConnectWordsHaveOfflineDefinitions() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val missing = WordConnectDictionary.ALL_WORDS.filter { word ->
            WordDefinitionRepository.lookup(app, word) == null
        }
        assertTrue(
            "Expected 100% offline definition coverage for WordConnectDictionary.ALL_WORDS, missing ${missing.size}: ${missing.take(25)}",
            missing.isEmpty()
        )
    }

    @Test
    fun allWordGuessAnswersHaveOfflineDefinitions() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val missing = WordGuessDictionary.ANSWERS.filter { word ->
            WordDefinitionRepository.lookup(app, word) == null
        }
        assertTrue(
            "Expected 100% offline definition coverage for WordGuessDictionary.ANSWERS, missing: $missing",
            missing.isEmpty()
        )
    }

    @Test
    fun everydayReportedWordsAreDefinedAndObscureUndefinedScrabbleWordsAreExcluded() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        listOf("MATERS", "REM", "TASER", "COPAY", "CHEMO", "UNJAM", "PAYED", "ATOLL", "GIRTH", "TAPAS").forEach { word ->
            assertTrue("Expected $word to be valid in Word Connect", WordConnectDictionary.isValidWord(word))
            assertNotNull("Expected offline definition for $word", WordDefinitionRepository.lookup(app, word))
        }
        listOf("ABRI", "ACYL", "ADIT", "ANLACE").forEach { obscure ->
            assertFalse("Expected obscure undefined word $obscure to be excluded", WordConnectDictionary.isValidWord(obscure))
        }
    }
}
