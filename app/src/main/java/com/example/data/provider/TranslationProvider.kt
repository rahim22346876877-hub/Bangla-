package com.example.data.provider

import com.example.data.model.Language
import com.example.data.model.RewriteResult
import com.example.data.model.ToneStyle
import com.example.data.model.TranslationResult

/**
 * Abstracts all translation, grammar correction, and tone rewriting operations.
 *
 * Implementations:
 * - [LocalTranslationProvider]: Default offline-friendly sample provider backed by local JSON dictionary.
 * - [RestTranslationProvider]: Pluggable Retrofit client targeting your own backend proxy (no client API keys).
 */
interface TranslationProvider {
    val providerName: String
    val isOfflineSampleMode: Boolean

    suspend fun translate(
        text: String,
        source: Language,
        target: Language
    ): Result<TranslationResult>

    suspend fun fixGrammar(text: String): Result<RewriteResult>

    suspend fun rewriteTone(text: String, tone: ToneStyle): Result<RewriteResult>
}
