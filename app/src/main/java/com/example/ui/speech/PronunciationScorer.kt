package com.example.ui.speech

import java.util.Locale

object PronunciationScorer {
    
    data class WordFeedback(
        val word: String,
        val status: WordStatus
    )
    
    enum class WordStatus {
        CORRECT, ERROR, MISSED
    }

    data class ScoreResult(
        val score: Int,
        val feedbackWords: List<WordFeedback>
    )

    fun scoreAndCompare(expected: String, spoken: String): ScoreResult {
        // Clean phrases - remove symbols, punctuation, double spaces, and convert to lower
        val expectedCleanObj = expected.replace(Regex("[.,!?¿¡()\":;\\-]"), " ").trim().lowercase(Locale.getDefault())
        val spokenCleanObj = spoken.replace(Regex("[.,!?¿¡()\":;\\-]"), " ").trim().lowercase(Locale.getDefault())

        val expectedWords = expectedCleanObj.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val spokenWords = spokenCleanObj.split(Regex("\\s+")).filter { it.isNotEmpty() }

        if (expectedWords.isEmpty()) {
            return ScoreResult(100, emptyList())
        }
        if (spokenWords.isEmpty()) {
            return ScoreResult(0, expectedWords.map { WordFeedback(it, WordStatus.MISSED) })
        }

        var matches = 0
        val feedbackList = mutableListOf<WordFeedback>()

        // Look for occurrences of expected words in the spoken phrase
        for (i in expectedWords.indices) {
            val expWord = expectedWords[i]
            
            // Search in a sliding window in spoken words to allow user to add or skip some filler words
            var foundWordIndex = -1
            val startSearch = maxOf(0, i - 2)
            val endSearch = minOf(spokenWords.size - 1, i + 3)
            
            for (j in startSearch..endSearch) {
                if (spokenWords[j] == expWord) {
                    foundWordIndex = j
                    break
                }
            }
            
            if (foundWordIndex != -1) {
                matches++
                feedbackList.add(WordFeedback(expWord, WordStatus.CORRECT))
            } else {
                // Check if there is a highly similar sounding word matching spelling similarity 
                var closeMatch = false
                for (j in startSearch..endSearch) {
                    val sim = levenshteinSimilarity(expWord, spokenWords[j])
                    if (sim >= 0.70) {
                        closeMatch = true
                        break
                    }
                }
                
                if (closeMatch) {
                    matches++
                    feedbackList.add(WordFeedback(expWord, WordStatus.CORRECT))
                } else {
                    feedbackList.add(WordFeedback(expWord, WordStatus.ERROR))
                }
            }
        }

        val percentage = (matches.toFloat() / expectedWords.size.toFloat() * 100).toInt()
        val score = minOf(100, maxOf(0, percentage))

        return ScoreResult(score, feedbackList)
    }

    private fun levenshteinSimilarity(s1: String, s2: String): Double {
        val len1 = s1.length
        val len2 = s2.length
        val dp = Array(len1 + 1) { IntArray(len2 + 1) }

        for (i in 0..len1) dp[i][0] = i
        for (j in 0..len2) dp[0][j] = j

        for (i in 1..len1) {
            for (j in 1..len2) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,      // deletion
                    dp[i][j - 1] + 1,      // insertion
                    dp[i - 1][j - 1] + cost // substitution
                )
            }
        }

        val distance = dp[len1][len2]
        val maxLen = maxOf(len1, len2)
        if (maxLen == 0) return 1.0
        return (maxLen - distance).toDouble() / maxLen.toDouble()
    }
}
