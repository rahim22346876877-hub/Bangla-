package com.example.data.provider

/**
 * Provides fast on-device autocorrect and next-word suggestion chips for English typing mode.
 */
object EnglishSuggestionEngine {

    private val commonMisspellings = mapOf(
        "teh" to listOf("the", "then", "they"),
        "recieve" to listOf("receive", "received"),
        "seperate" to listOf("separate", "separated"),
        "definately" to listOf("definitely", "definite"),
        "dont" to listOf("don't", "do"),
        "cant" to listOf("can't", "can"),
        "wont" to listOf("won't", "want"),
        "im" to listOf("I'm", "in"),
        "plz" to listOf("please", "plus"),
        "thx" to listOf("thanks", "thank you"),
        "u" to listOf("you", "your"),
        "ur" to listOf("your", "you're"),
        "bcz" to listOf("because"),
        "msg" to listOf("message"),
        "gonna" to listOf("going to"),
        "wanna" to listOf("want to"),
        "wich" to listOf("which", "with"),
        "occured" to listOf("occurred"),
        "beleive" to listOf("believe"),
        "untill" to listOf("until"),
        "adress" to listOf("address")
    )

    private val nextWordMap = mapOf(
        "i" to listOf("am", "will", "would", "think"),
        "how" to listOf("are", "is", "about", "do"),
        "are" to listOf("you", "we", "they"),
        "thank" to listOf("you", "you so much"),
        "thanks" to listOf("for", "a lot"),
        "good" to listOf("morning", "afternoon", "evening", "luck"),
        "please" to listOf("let", "send", "share", "check"),
        "see" to listOf("you", "you soon", "you later"),
        "let" to listOf("me", "us", "you"),
        "have" to listOf("a great day", "time", "been"),
        "looking" to listOf("forward", "good", "for"),
        "on" to listOf("my way", "time", "the"),
        "sorry" to listOf("for", "about", "to"),
        "can" to listOf("you", "we", "I"),
        "would" to listOf("you", "love", "like"),
        "happy" to listOf("birthday", "to help", "with")
    )

    private val defaultStarters = listOf("Hello", "Thank you", "Please", "I am")

    fun suggestFor(fullText: String): List<String> {
        if (fullText.isBlank()) return defaultStarters

        val trailingSpace = fullText.last().isWhitespace()
        val words = fullText.trim().split(Regex("\\s+"))
        val lastWord = words.lastOrNull()?.lowercase()?.trim(',', '.', '!', '?').orEmpty()

        if (trailingSpace) {
            return nextWordMap[lastWord] ?: listOf("the", "and", "to", "for")
        }

        val correction = commonMisspellings[lastWord]
        if (correction != null) return correction

        val prefixMatches = nextWordMap.keys
            .filter { it.startsWith(lastWord) && it != lastWord }
            .take(2)
        val extra = listOf("please", "thanks", "tomorrow", "today", "really", "actually", "because")
            .filter { it.startsWith(lastWord) && it != lastWord }

        val combined = (prefixMatches + extra).distinct().take(4)
        return if (combined.isNotEmpty()) combined else (nextWordMap[lastWord] ?: listOf("please", "thanks", "soon"))
    }
}
