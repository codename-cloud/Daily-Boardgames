package com.example.wordconnect

import android.content.Context
import com.example.R

data class WordDefinition(
    val word: String,
    val partOfSpeech: String,
    val definition: String,
    val derivedFrom: String? = null
) {
    val expandedPartOfSpeech: String
        get() = when (partOfSpeech) {
            "n" -> "noun"
            "v" -> "verb"
            "adj" -> "adjective"
            "adv" -> "adverb"
            "pron" -> "pronoun"
            "prep" -> "preposition"
            "conj" -> "conjunction"
            "det" -> "determiner"
            "int" -> "exclamation"
            else -> partOfSpeech
        }
}

/**
 * Loads bundled offline English definitions from res/raw once on demand,
 * with light inflection resolution (e.g. STARS -> STAR, BAKED -> BAKE)
 * strictly backed by real dictionary entries.
 */
object WordDefinitionRepository {
    private val lock = Any()

    @Volatile
    private var cachedDefinitions: Map<String, WordDefinition>? = null

    private fun ensureLoaded(context: Context): Map<String, WordDefinition> {
        cachedDefinitions?.let { return it }
        synchronized(lock) {
            cachedDefinitions?.let { return it }
            val resources = context.applicationContext.resources
            val rawResIds = listOf(
                R.raw.word_defs_a_d,
                R.raw.word_defs_e_l,
                R.raw.word_defs_m_r,
                R.raw.word_defs_s_z,
                R.raw.word_defs_wordguess,
                R.raw.word_defs_extra_1,
                R.raw.word_defs_extra_2,
                R.raw.word_defs_extra_3,
                R.raw.word_defs_extra_4,
                R.raw.word_defs_extra_5
            )
            val map = HashMap<String, WordDefinition>(6500)
            for (resId in rawResIds) {
                resources.openRawResource(resId).bufferedReader().useLines { lines ->
                    lines.forEach { rawLine ->
                        val line = rawLine.trim()
                        if (line.isEmpty()) return@forEach
                        val firstPipe = line.indexOf('|')
                        val secondPipe = if (firstPipe >= 0) line.indexOf('|', firstPipe + 1) else -1
                        if (firstPipe > 0 && secondPipe > firstPipe + 1) {
                            val word = line.substring(0, firstPipe).trim().uppercase()
                            val pos = line.substring(firstPipe + 1, secondPipe).trim()
                            val def = line.substring(secondPipe + 1).trim()
                            if (word.isNotEmpty() && def.isNotEmpty()) {
                                map[word] = WordDefinition(word = word, partOfSpeech = pos, definition = def)
                            }
                        }
                    }
                }
            }
            cachedDefinitions = map
            return map
        }
    }

    fun lookupCached(rawWord: String): WordDefinition? {
        val dict = cachedDefinitions ?: return null
        val word = rawWord.trim().uppercase()
        if (word.isEmpty()) return null
        return resolveLookup(dict, word)
    }

    fun lookup(context: Context, rawWord: String): WordDefinition? {
        val word = rawWord.trim().uppercase()
        if (word.isEmpty()) return null
        val dict = ensureLoaded(context)
        return resolveLookup(dict, word)
    }

    private fun resolveLookup(dict: Map<String, WordDefinition>, word: String): WordDefinition? {
        dict[word]?.let { return it }

        // Inflection fallback strictly referencing an existing real base definition
        val candidates = buildList {
            if (word.length >= 4 && word.endsWith("S") && !word.endsWith("SS")) {
                add(word.dropLast(1) to "Plural or verb form")
            }
            if (word.length >= 5 && word.endsWith("ES")) {
                add(word.dropLast(2) to "Plural or verb form")
            }
            if (word.length >= 5 && word.endsWith("IES")) {
                add(word.dropLast(3) + "Y" to "Plural or verb form")
            }
            if (word.length >= 5 && word.endsWith("ED")) {
                add(word.dropLast(2) to "Past tense")
                add(word.dropLast(1) to "Past tense")
                if (word.length >= 6 && word[word.length - 3] == word[word.length - 4]) {
                    add(word.dropLast(3) to "Past tense")
                }
            }
            if (word.length >= 5 && word.endsWith("IED")) {
                add(word.dropLast(3) + "Y" to "Past tense")
            }
            if (word.length >= 6 && word.endsWith("ING")) {
                add(word.dropLast(3) to "Present participle")
                add(word.dropLast(3) + "E" to "Present participle")
                if (word.length >= 7 && word[word.length - 4] == word[word.length - 5]) {
                    add(word.dropLast(4) to "Present participle")
                }
            }
            if (word.length >= 6 && word.endsWith("EST")) {
                add(word.dropLast(3) to "Superlative form")
                add(word.dropLast(2) to "Superlative form")
            }
            if (word.length >= 5 && word.endsWith("ER")) {
                add(word.dropLast(2) to "Comparative or agent form")
                add(word.dropLast(1) to "Comparative or agent form")
                if (word.length >= 6 && word[word.length - 3] == word[word.length - 4]) {
                    add(word.dropLast(3) to "Comparative or agent form")
                }
            }
            if (word.length >= 5 && word.endsWith("IER")) {
                add(word.dropLast(3) + "Y" to "Comparative form")
            }
            if (word.length >= 5 && word.endsWith("LY")) {
                add(word.dropLast(2) to "Adverb form")
                if (word.length >= 6 && word.endsWith("ILY")) {
                    add(word.dropLast(3) + "Y" to "Adverb form")
                }
            }
        }

        for ((base, formLabel) in candidates) {
            val baseDef = dict[base]
            if (baseDef != null) {
                return WordDefinition(
                    word = word,
                    partOfSpeech = baseDef.partOfSpeech,
                    definition = baseDef.definition,
                    derivedFrom = "$formLabel of ${base.lowercase()}"
                )
            }
        }
        return null
    }
}
