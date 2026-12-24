package com.example.data.provider

import com.example.data.model.Language
import com.example.data.model.RewriteResult
import com.example.data.model.ToneStyle
import com.example.data.model.TranslationError
import com.example.data.model.TranslationResult
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.io.IOException
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class TranslateProxyRequest(
    val text: String,
    val source: String,
    val target: String
)

@JsonClass(generateAdapter = true)
data class TranslateProxyResponse(
    val translatedText: String,
    val providerNote: String? = null
)

@JsonClass(generateAdapter = true)
data class RewriteProxyRequest(
    val text: String,
    val mode: String,
    val tone: String? = null
)

@JsonClass(generateAdapter = true)
data class RewriteProxyResponse(
    val rewrittenText: String,
    val explanation: String? = null
)

interface TranslationProxyApi {
    @POST("v1/translate")
    suspend fun translate(@Body request: TranslateProxyRequest): TranslateProxyResponse

    @POST("v1/rewrite")
    suspend fun rewrite(@Body request: RewriteProxyRequest): RewriteProxyResponse
}

/**
 * Pluggable REST client targeting a user-operated backend proxy.
 * Never embeds provider API keys in client code — your server attaches credentials safely.
 */
class RestTranslationProvider(
    private val baseUrlProvider: () -> String
) : TranslationProvider {

    override val providerName: String = "Custom Proxy API"
    override val isOfflineSampleMode: Boolean = false

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    private var cachedBaseUrl: String? = null
    private var cachedApi: TranslationProxyApi? = null

    private fun getApiOrNull(): TranslationProxyApi? {
        val raw = baseUrlProvider().trim()
        if (raw.isEmpty() || (!raw.startsWith("https://") && !raw.startsWith("http://"))) {
            return null
        }
        val normalized = if (raw.endsWith("/")) raw else "$raw/"
        if (normalized == cachedBaseUrl && cachedApi != null) {
            return cachedApi
        }
        return runCatching {
            Retrofit.Builder()
                .baseUrl(normalized)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(TranslationProxyApi::class.java)
                .also {
                    cachedBaseUrl = normalized
                    cachedApi = it
                }
        }.getOrNull()
    }

    override suspend fun translate(
        text: String,
        source: Language,
        target: Language
    ): Result<TranslationResult> {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return Result.failure(TranslationError.EmptyInput())
        val api = getApiOrNull() ?: return Result.failure(TranslationError.Misconfigured())

        return try {
            val response = api.translate(
                TranslateProxyRequest(
                    text = cleaned,
                    source = source.code,
                    target = target.code
                )
            )
            Result.success(
                TranslationResult(
                    sourceText = cleaned,
                    translatedText = response.translatedText,
                    sourceLanguage = source,
                    targetLanguage = target,
                    providerNote = response.providerNote ?: "Translated via proxy API",
                    isOfflineSample = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 429) {
                Result.failure(TranslationError.RateLimited())
            } else {
                Result.failure(TranslationError.Network("Proxy returned HTTP ${e.code()}."))
            }
        } catch (e: IOException) {
            Result.failure(TranslationError.Network())
        } catch (e: Exception) {
            Result.failure(TranslationError.Network(e.localizedMessage ?: "Translation failed."))
        }
    }

    override suspend fun fixGrammar(text: String): Result<RewriteResult> {
        return callRewrite(text = text, mode = "grammar", tone = null, label = "Grammar Fix")
    }

    override suspend fun rewriteTone(text: String, tone: ToneStyle): Result<RewriteResult> {
        return callRewrite(text = text, mode = "tone", tone = tone.name.lowercase(), label = tone.label)
    }

    private suspend fun callRewrite(
        text: String,
        mode: String,
        tone: String?,
        label: String
    ): Result<RewriteResult> {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return Result.failure(TranslationError.EmptyInput())
        val api = getApiOrNull() ?: return Result.failure(TranslationError.Misconfigured())

        return try {
            val response = api.rewrite(RewriteProxyRequest(text = cleaned, mode = mode, tone = tone))
            Result.success(
                RewriteResult(
                    originalText = cleaned,
                    rewrittenText = response.rewrittenText,
                    label = label,
                    explanation = response.explanation ?: "Rewritten via proxy API",
                    isOfflineSample = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 429) {
                Result.failure(TranslationError.RateLimited())
            } else {
                Result.failure(TranslationError.Network("Proxy returned HTTP ${e.code()}."))
            }
        } catch (e: IOException) {
            Result.failure(TranslationError.Network())
        } catch (e: Exception) {
            Result.failure(TranslationError.Network(e.localizedMessage ?: "Rewrite failed."))
        }
    }
}
