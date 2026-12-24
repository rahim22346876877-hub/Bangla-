package com.example.data.provider

import com.example.data.model.DictionaryEntry
import com.example.data.model.Language
import com.example.data.model.RewriteResult
import com.example.data.model.ToneStyle
import com.example.data.model.TranslationError
import com.example.data.model.TranslationResult
import kotlinx.coroutines.delay

/**
 * Default offline-friendly translation and English helper provider.
 * Uses the bundled offline_dictionary.json for accurate exact/word matches and clearly labeled
 * sample transformations when live AI (Firebase AI Logic or a backend proxy) is not connected.
 */
class LocalTranslationProvider(
    private val dictionaryLoader: suspend () -> List<DictionaryEntry>
) : TranslationProvider {

    override val providerName: String = "Offline Dictionary & Sample Engine"
    override val isOfflineSampleMode: Boolean = true

    override suspend fun translate(
        text: String,
        source: Language,
        target: Language
    ): Result<TranslationResult> {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            return Result.failure(TranslationError.EmptyInput())
        }

        // Brief realistic delay so loading skeleton & request cancellation are observable.
        delay(280L)

        if (source == target) {
            return Result.success(
                TranslationResult(
                    sourceText = cleaned,
                    translatedText = cleaned,
                    sourceLanguage = source,
                    targetLanguage = target,
                    providerNote = "Same source & target language",
                    isOfflineSample = true
                )
            )
        }

        val entries = dictionaryLoader()
        val normalized = cleaned.lowercase().trimEnd('.', '?', '!', '।')

        // 1. Exact phrase match in bundled dictionary
        val exactMatch = entries.firstOrNull { entry ->
            entry.valueFor(source.code).lowercase().trimEnd('.', '?', '!', '।') == normalized
        }
        if (exactMatch != null) {
            return Result.success(
                TranslationResult(
                    sourceText = cleaned,
                    translatedText = exactMatch.valueFor(target.code),
                    sourceLanguage = source,
                    targetLanguage = target,
                    providerNote = "Offline dictionary match",
                    isOfflineSample = false
                )
            )
        }

        // 2. Partial word-by-word lookup if multiple known words appear
        val lookupMap = entries.associate { entry ->
            entry.valueFor(source.code).lowercase().trimEnd('.', '?', '!', '।') to
                entry.valueFor(target.code)
        }

        val tokens = cleaned.split(Regex("\\s+"))
        var matchedWords = 0
        val mapped = tokens.joinToString(" ") { raw ->
            val key = raw.lowercase().trim(',', '.', '?', '!', '।')
            val replacement = lookupMap[key]
            if (replacement != null) {
                matchedWords++
                replacement
            } else {
                raw
            }
        }

        val output = when {
            matchedWords > 0 && matchedWords == tokens.size -> mapped
            matchedWords > 0 -> "$mapped  [sample]"
            source == Language.ENGLISH && target == Language.BENGALI -> {
                val phonetic = PhoneticEngine.transliterate(cleaned)
                "$phonetic  [offline phonetic sample]"
            }
            else -> "[${target.displayName} sample] $cleaned"
        }

        val note = when {
            matchedWords == tokens.size -> "Offline dictionary phrase"
            matchedWords > 0 -> "Partial offline match — connect Firebase AI Logic or proxy for full AI translation"
            else -> "Sample output — connect Firebase AI Logic or proxy API for live translation"
        }

        return Result.success(
            TranslationResult(
                sourceText = cleaned,
                translatedText = output,
                sourceLanguage = source,
                targetLanguage = target,
                providerNote = note,
                isOfflineSample = matchedWords < tokens.size
            )
        )
    }

    override suspend fun fixGrammar(text: String): Result<RewriteResult> {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            return Result.failure(TranslationError.EmptyInput())
        }
        delay(260L)

        val rules = listOf(
            Regex("\\bi\\b") to "I",
            Regex("\\bim\\b", RegexOption.IGNORE_CASE) to "I'm",
            Regex("\\bdont\\b", RegexOption.IGNORE_CASE) to "don't",
            Regex("\\bcant\\b", RegexOption.IGNORE_CASE) to "can't",
            Regex("\\bwont\\b", RegexOption.IGNORE_CASE) to "won't",
            Regex("\\bdoesnt\\b", RegexOption.IGNORE_CASE) to "doesn't",
            Regex("\\bdidnt\\b", RegexOption.IGNORE_CASE) to "didn't",
            Regex("\\brecieve\\b", RegexOption.IGNORE_CASE) to "receive",
            Regex("\\bseperate\\b", RegexOption.IGNORE_CASE) to "separate",
            Regex("\\bteh\\b", RegexOption.IGNORE_CASE) to "the",
            Regex("\\bplz\\b", RegexOption.IGNORE_CASE) to "please",
            Regex("\\bu\\b", RegexOption.IGNORE_CASE) to "you",
            Regex("\\bur\\b", RegexOption.IGNORE_CASE) to "your",
            Regex("\\bthx\\b", RegexOption.IGNORE_CASE) to "thanks",
            Regex("\\bbcz\\b", RegexOption.IGNORE_CASE) to "because",
            Regex("\\bmsg\\b", RegexOption.IGNORE_CASE) to "message",
            Regex("\\bdefinately\\b", RegexOption.IGNORE_CASE) to "definitely",
            Regex("\\boccured\\b", RegexOption.IGNORE_CASE) to "occurred",
            Regex("\\bwich\\b", RegexOption.IGNORE_CASE) to "which",
            Regex("\\bgoing to\\b", RegexOption.IGNORE_CASE) to "going to",
            Regex("\\bgonna\\b", RegexOption.IGNORE_CASE) to "going to",
            Regex("\\bwanna\\b", RegexOption.IGNORE_CASE) to "want to",
            Regex("\\bgotta\\b", RegexOption.IGNORE_CASE) to "have to",
            Regex("\\s{2,}") to " "
        )

        var fixed = cleaned
        var changeCount = 0
        for ((regex, replacement) in rules) {
            val next = regex.replace(fixed, replacement)
            if (next != fixed) {
                fixed = next
                changeCount++
            }
        }

        if (fixed.isNotEmpty() && fixed.first().isLowerCase()) {
            fixed = fixed.replaceFirstChar { it.uppercaseChar() }
            changeCount++
        }
        if (fixed.isNotEmpty() && fixed.last() !in listOf('.', '!', '?')) {
            fixed = "$fixed."
            changeCount++
        }

        val explanation = if (changeCount > 0) {
            "Applied $changeCount offline rule fix(es). Live grammar AI requires Firebase AI Logic or a proxy API."
        } else {
            "Looks clean by offline rules. Connect Firebase AI Logic or a proxy API for deep grammar checks."
        }

        return Result.success(
            RewriteResult(
                originalText = cleaned,
                rewrittenText = fixed,
                label = "Grammar Fix",
                explanation = explanation,
                isOfflineSample = true
            )
        )
    }

    override suspend fun rewriteTone(text: String, tone: ToneStyle): Result<RewriteResult> {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            return Result.failure(TranslationError.EmptyInput())
        }
        delay(280L)

        val base = cleaned.trimEnd('.', '!', '?').replaceFirstChar { it.uppercaseChar() }
        val lowerStart = base.replaceFirstChar { it.lowercaseChar() }

        val rewritten = when (tone) {
            ToneStyle.CASUAL -> "Hey! Just wanted to say: $lowerStart"
            ToneStyle.FORMAL -> "I am writing to inform you that $lowerStart."
            ToneStyle.CONCISE -> {
                val filler = listOf("just ", "really ", "very ", "actually ", "basically ", "kind of ")
                var shortText = base
                filler.forEach { shortText = shortText.replace(it, "", ignoreCase = true) }
                shortText.trim() + "."
            }
            ToneStyle.POLITE -> "Whenever you have a moment, $lowerStart. Thank you so much!"
        }

        return Result.success(
            RewriteResult(
                originalText = cleaned,
                rewrittenText = rewritten,
                label = tone.label,
                explanation = "Offline ${tone.label.lowercase()} sample template. Live AI rewriting requires Firebase AI Logic or a proxy API.",
                isOfflineSample = true
            )
        )
    }
}
