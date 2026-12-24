package com.example.data.model

import androidx.compose.runtime.Immutable

enum class KeyboardMode(val label: String, val bnLabel: String) {
    TRANSLATION("Translation", "ট্রান্সলেশন"),
    PROVERBS("Proverbs", "প্রবাদ"),
    ENGLISH("English", "ইংলিশ")
}

enum class Language(val code: String, val displayName: String, val nativeName: String) {
    ENGLISH("en", "English", "English"),
    BENGALI("bn", "Bengali", "বাংলা"),
    ARABIC("ar", "Arabic", "العربية"),
    HINDI("hi", "Hindi", "हिन्दी"),
    SPANISH("es", "Spanish", "Español")
}

enum class ToneStyle(val label: String, val hint: String) {
    CASUAL("Casual", "Friendly & relaxed"),
    FORMAL("Formal", "Polished & professional"),
    CONCISE("Concise", "Short & direct"),
    POLITE("Polite", "Warm & courteous")
}

enum class ShiftState {
    OFF, ONCE, CAPS_LOCK
}

enum class KeyLayer {
    ALPHA, SYMBOLS_1, SYMBOLS_2
}

enum class HistoryType {
    TRANSLATION, REWRITE, PROVERB
}

@Immutable
data class Proverb(
    val id: String,
    val language: String,
    val category: String,
    val original: String,
    val transliteration: String = "",
    val literalMeaning: String,
    val contextualMeaning: String,
    val counterpart: String,
    val counterpartMeaning: String
)

@Immutable
data class DictionaryEntry(
    val en: String,
    val bn: String,
    val ar: String,
    val hi: String,
    val es: String
) {
    fun valueFor(code: String): String = when (code) {
        "en" -> en
        "bn" -> bn
        "ar" -> ar
        "hi" -> hi
        "es" -> es
        else -> en
    }
}

@Immutable
data class TranslationResult(
    val sourceText: String,
    val translatedText: String,
    val sourceLanguage: Language,
    val targetLanguage: Language,
    val providerNote: String,
    val isOfflineSample: Boolean
)

@Immutable
data class RewriteResult(
    val originalText: String,
    val rewrittenText: String,
    val label: String,
    val explanation: String,
    val isOfflineSample: Boolean
)

sealed class TranslationError(open val userMessage: String) : Exception(userMessage) {
    data class RateLimited(
        override val userMessage: String = "Rate limit reached. Please wait a moment and try again."
    ) : TranslationError(userMessage)

    data class Network(
        override val userMessage: String = "Unable to reach translation proxy. Showing offline mode options."
    ) : TranslationError(userMessage)

    data class Misconfigured(
        override val userMessage: String = "Proxy URL is missing or invalid. Configure it in Settings."
    ) : TranslationError(userMessage)

    data class EmptyInput(
        override val userMessage: String = "Type or paste a phrase first."
    ) : TranslationError(userMessage)
}

sealed interface AsyncUiState<out T> {
    data object Idle : AsyncUiState<Nothing>
    data object Loading : AsyncUiState<Nothing>
    data class Success<T>(val data: T) : AsyncUiState<T>
    data class Error(val message: String, val isRateLimit: Boolean = false) : AsyncUiState<Nothing>
}
