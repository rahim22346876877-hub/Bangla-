package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.HistoryEntity
import com.example.data.local.KeyboardPreferences
import com.example.data.local.LipiDatabase
import com.example.data.local.LipiRepository
import com.example.data.local.PreferencesManager
import com.example.data.model.AsyncUiState
import com.example.data.model.HistoryType
import com.example.data.model.KeyLayer
import com.example.data.model.KeyboardMode
import com.example.data.model.Language
import com.example.data.model.Proverb
import com.example.data.model.RewriteResult
import com.example.data.model.ShiftState
import com.example.data.model.ToneStyle
import com.example.data.model.TranslationError
import com.example.data.model.TranslationResult
import com.example.data.provider.EnglishSuggestionEngine
import com.example.data.provider.LocalTranslationProvider
import com.example.data.provider.PhoneticEngine
import com.example.data.provider.RestTranslationProvider
import com.example.data.provider.TranslationProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LipiUiState(
    val activeMode: KeyboardMode = KeyboardMode.TRANSLATION,
    val editorText: String = "",
    val isAvroBangla: Boolean = false,
    val phoneticBuffer: String = "",
    val shiftState: ShiftState = ShiftState.ONCE,
    val keyLayer: KeyLayer = KeyLayer.ALPHA,
    val showKeyGrid: Boolean = true,
    val sourceLanguage: Language = Language.ENGLISH,
    val targetLanguage: Language = Language.BENGALI,
    val translationState: AsyncUiState<TranslationResult> = AsyncUiState.Idle,
    val rewriteState: AsyncUiState<RewriteResult> = AsyncUiState.Idle,
    val selectedTone: ToneStyle? = null,
    val proverbQuery: String = "",
    val selectedProverbCategory: String = "All",
    val allProverbs: List<Proverb> = emptyList(),
    val candidates: List<String> = emptyList(),
    val englishSuggestions: List<String> = EnglishSuggestionEngine.suggestFor("")
) {
    val filteredProverbs: List<Proverb>
        get() = allProverbs // filtered externally via favoriteIds in combine
}

class LipiViewModel(application: Application) : AndroidViewModel(application) {

    private val database = LipiDatabase.getInstance(application)
    private val repository = LipiRepository(application, database.lipiDao())
    private val preferencesManager = PreferencesManager(application)

    private val localProvider: TranslationProvider = LocalTranslationProvider {
        repository.loadDictionary()
    }
    private val restProvider: TranslationProvider = RestTranslationProvider {
        preferencesManager.preferences.value.proxyBaseUrl
    }

    private fun currentProvider(): TranslationProvider {
        val prefs = preferencesManager.preferences.value
        return if (prefs.useRestProxy && prefs.proxyBaseUrl.isNotBlank()) {
            restProvider
        } else {
            localProvider
        }
    }

    private val _uiState = MutableStateFlow(LipiUiState())
    val uiState: StateFlow<LipiUiState> = _uiState.asStateFlow()

    val preferences: StateFlow<KeyboardPreferences> = preferencesManager.preferences

    val history: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<Set<String>> = repository.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val filteredProverbs: StateFlow<List<Proverb>> = combine(
        _uiState,
        favoriteIds
    ) { state, favs ->
        val q = state.proverbQuery.trim().lowercase()
        state.allProverbs.filter { p ->
            val matchesCategory = when (state.selectedProverbCategory) {
                "All" -> true
                "Favorites" -> p.id in favs
                "বাংলা প্রবাদ" -> p.language == "bn"
                "English" -> p.language == "en"
                else -> p.category == state.selectedProverbCategory
            }
            val matchesQuery = q.isEmpty() ||
                p.original.lowercase().contains(q) ||
                p.transliteration.lowercase().contains(q) ||
                p.literalMeaning.lowercase().contains(q) ||
                p.contextualMeaning.lowercase().contains(q) ||
                p.counterpart.lowercase().contains(q) ||
                p.category.lowercase().contains(q)
            matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    private var translateJob: Job? = null
    private var rewriteJob: Job? = null

    val proverbCategories = listOf(
        "All",
        "Favorites",
        "বাংলা প্রবাদ",
        "English",
        "Wisdom",
        "Patience",
        "Work & Effort",
        "Caution",
        "Relationships",
        "Perspective"
    )

    init {
        viewModelScope.launch {
            val loaded = repository.loadProverbs()
            _uiState.update { it.copy(allProverbs = loaded) }
        }
    }

    val isOfflineSampleMode: Boolean
        get() = currentProvider().isOfflineSampleMode

    fun selectMode(mode: KeyboardMode) {
        flushPhoneticBuffer()
        _uiState.update { state ->
            state.copy(
                activeMode = mode,
                showKeyGrid = mode != KeyboardMode.PROVERBS
            )
        }
    }

    fun toggleKeyGrid() {
        _uiState.update { it.copy(showKeyGrid = !it.showKeyGrid) }
    }

    fun toggleAvroBangla() {
        flushPhoneticBuffer()
        _uiState.update { state ->
            val next = !state.isAvroBangla
            state.copy(
                isAvroBangla = next,
                candidates = if (next) {
                    listOf("আমি", "কেমন", "ভালো", "ধন্যবাদ")
                } else {
                    EnglishSuggestionEngine.suggestFor(state.editorText)
                }
            )
        }
    }

    fun onKeyPress(rawKey: String) {
        _uiState.update { state ->
            val ch = if (state.keyLayer == KeyLayer.ALPHA && state.shiftState != ShiftState.OFF) {
                rawKey.uppercase()
            } else {
                rawKey
            }
            val nextShift = if (state.shiftState == ShiftState.ONCE) ShiftState.OFF else state.shiftState

            if (state.isAvroBangla && state.keyLayer == KeyLayer.ALPHA && ch.length == 1 && ch[0].isLetter()) {
                val nextBuffer = state.phoneticBuffer + ch
                val candidates = PhoneticEngine.candidatesFor(nextBuffer)
                state.copy(
                    phoneticBuffer = nextBuffer,
                    candidates = candidates,
                    shiftState = nextShift
                )
            } else {
                val committed = if (state.phoneticBuffer.isNotEmpty()) {
                    PhoneticEngine.candidatesFor(state.phoneticBuffer).firstOrNull() ?: state.phoneticBuffer
                } else ""
                val nextEditor = state.editorText + committed + ch
                state.copy(
                    editorText = nextEditor,
                    phoneticBuffer = "",
                    shiftState = nextShift,
                    englishSuggestions = EnglishSuggestionEngine.suggestFor(nextEditor),
                    candidates = if (state.isAvroBangla) emptyList() else EnglishSuggestionEngine.suggestFor(nextEditor)
                )
            }
        }
        scheduleDebouncedTranslationIfNeeded()
    }

    fun onBackspace() {
        _uiState.update { state ->
            if (state.phoneticBuffer.isNotEmpty()) {
                val nextBuffer = state.phoneticBuffer.dropLast(1)
                state.copy(
                    phoneticBuffer = nextBuffer,
                    candidates = if (nextBuffer.isEmpty()) {
                        listOf("আমি", "কেমন", "ভালো", "ধন্যবাদ")
                    } else {
                        PhoneticEngine.candidatesFor(nextBuffer)
                    }
                )
            } else {
                val nextEditor = state.editorText.dropLast(1)
                val nextShift = if (nextEditor.isEmpty()) ShiftState.ONCE else state.shiftState
                state.copy(
                    editorText = nextEditor,
                    shiftState = nextShift,
                    englishSuggestions = EnglishSuggestionEngine.suggestFor(nextEditor),
                    candidates = if (state.isAvroBangla) emptyList() else EnglishSuggestionEngine.suggestFor(nextEditor),
                    translationState = if (nextEditor.isBlank()) AsyncUiState.Idle else state.translationState
                )
            }
        }
        if (_uiState.value.editorText.isNotBlank()) {
            scheduleDebouncedTranslationIfNeeded()
        } else {
            translateJob?.cancel()
        }
    }

    fun onShiftToggle() {
        _uiState.update { state ->
            state.copy(
                shiftState = when (state.shiftState) {
                    ShiftState.OFF -> ShiftState.ONCE
                    ShiftState.ONCE -> ShiftState.CAPS_LOCK
                    ShiftState.CAPS_LOCK -> ShiftState.OFF
                }
            )
        }
    }

    fun onLayerChange(layer: KeyLayer) {
        _uiState.update { it.copy(keyLayer = layer) }
    }

    fun onSpace() {
        _uiState.update { state ->
            val committed = if (state.isAvroBangla && state.phoneticBuffer.isNotEmpty()) {
                PhoneticEngine.candidatesFor(state.phoneticBuffer).firstOrNull() ?: state.phoneticBuffer
            } else ""
            val nextEditor = state.editorText + committed + " "
            state.copy(
                editorText = nextEditor,
                phoneticBuffer = "",
                englishSuggestions = EnglishSuggestionEngine.suggestFor(nextEditor),
                candidates = if (state.isAvroBangla) emptyList() else EnglishSuggestionEngine.suggestFor(nextEditor)
            )
        }
        scheduleDebouncedTranslationIfNeeded()
    }

    fun onEnter() {
        flushPhoneticBuffer()
        if (_uiState.value.activeMode == KeyboardMode.TRANSLATION && _uiState.value.editorText.isNotBlank()) {
            translateNow()
        } else {
            _uiState.update { state ->
                val nextEditor = state.editorText + "\n"
                state.copy(
                    editorText = nextEditor,
                    shiftState = ShiftState.ONCE
                )
            }
        }
    }

    fun onCandidateSelected(chosen: String) {
        _uiState.update { state ->
            val nextEditor = if (state.isAvroBangla && state.phoneticBuffer.isNotEmpty()) {
                state.editorText + chosen + " "
            } else {
                replaceCurrentWord(state.editorText, chosen)
            }
            val nextSuggestions = EnglishSuggestionEngine.suggestFor(nextEditor)
            state.copy(
                editorText = nextEditor,
                phoneticBuffer = "",
                englishSuggestions = nextSuggestions,
                candidates = if (state.isAvroBangla) emptyList() else nextSuggestions
            )
        }
        scheduleDebouncedTranslationIfNeeded()
    }

    private fun replaceCurrentWord(text: String, replacement: String): String {
        if (text.isEmpty() || text.last().isWhitespace()) {
            return "$text$replacement "
        }
        val trimmedBack = text.trimEnd { !it.isWhitespace() }
        return "$trimmedBack$replacement "
    }

    private fun flushPhoneticBuffer() {
        _uiState.update { state ->
            if (state.phoneticBuffer.isEmpty()) return@update state
            val committed = PhoneticEngine.candidatesFor(state.phoneticBuffer).firstOrNull() ?: state.phoneticBuffer
            val nextEditor = state.editorText + committed
            state.copy(
                editorText = nextEditor,
                phoneticBuffer = "",
                englishSuggestions = EnglishSuggestionEngine.suggestFor(nextEditor)
            )
        }
    }

    fun setEditorText(text: String) {
        _uiState.update { state ->
            state.copy(
                editorText = text,
                phoneticBuffer = "",
                englishSuggestions = EnglishSuggestionEngine.suggestFor(text),
                candidates = if (state.isAvroBangla) emptyList() else EnglishSuggestionEngine.suggestFor(text),
                translationState = if (text.isBlank()) AsyncUiState.Idle else state.translationState
            )
        }
        if (text.isNotBlank()) {
            scheduleDebouncedTranslationIfNeeded()
        } else {
            translateJob?.cancel()
        }
    }

    fun clearEditor() {
        translateJob?.cancel()
        rewriteJob?.cancel()
        _uiState.update {
            it.copy(
                editorText = "",
                phoneticBuffer = "",
                shiftState = ShiftState.ONCE,
                translationState = AsyncUiState.Idle,
                rewriteState = AsyncUiState.Idle,
                selectedTone = null,
                englishSuggestions = EnglishSuggestionEngine.suggestFor(""),
                candidates = if (it.isAvroBangla) listOf("আমি", "কেমন", "ভালো", "ধন্যবাদ") else EnglishSuggestionEngine.suggestFor("")
            )
        }
    }

    fun setSourceLanguage(language: Language) {
        _uiState.update { it.copy(sourceLanguage = language) }
        if (_uiState.value.editorText.isNotBlank()) translateNow()
    }

    fun setTargetLanguage(language: Language) {
        _uiState.update { it.copy(targetLanguage = language) }
        if (_uiState.value.editorText.isNotBlank()) translateNow()
    }

    fun swapLanguages() {
        _uiState.update { state ->
            state.copy(
                sourceLanguage = state.targetLanguage,
                targetLanguage = state.sourceLanguage
            )
        }
        if (_uiState.value.editorText.isNotBlank()) translateNow()
    }

    private fun scheduleDebouncedTranslationIfNeeded() {
        if (_uiState.value.activeMode != KeyboardMode.TRANSLATION) return
        val sourceText = _uiState.value.editorText.trim()
        if (sourceText.length < 2) return

        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            delay(520L)
            executeTranslate(sourceText)
        }
    }

    fun translateNow() {
        flushPhoneticBuffer()
        val sourceText = _uiState.value.editorText.trim()
        if (sourceText.isEmpty()) {
            _uiState.update {
                it.copy(translationState = AsyncUiState.Error("Type or paste a phrase first."))
            }
            return
        }
        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            executeTranslate(sourceText)
        }
    }

    private suspend fun executeTranslate(text: String) {
        val state = _uiState.value
        _uiState.update { it.copy(translationState = AsyncUiState.Loading) }
        val result = currentProvider().translate(text, state.sourceLanguage, state.targetLanguage)
        result.fold(
            onSuccess = { translation ->
                _uiState.update { it.copy(translationState = AsyncUiState.Success(translation)) }
                repository.recordHistory(
                    type = HistoryType.TRANSLATION,
                    sourceText = translation.sourceText,
                    outputText = translation.translatedText,
                    metaLabel = "${translation.sourceLanguage.code.uppercase()}→${translation.targetLanguage.code.uppercase()}"
                )
            },
            onFailure = { err ->
                val isRateLimit = err is TranslationError.RateLimited
                val message = (err as? TranslationError)?.userMessage
                    ?: (err.localizedMessage ?: "Translation failed.")
                _uiState.update {
                    it.copy(translationState = AsyncUiState.Error(message, isRateLimit = isRateLimit))
                }
            }
        )
    }

    fun trySamplePhrase(phrase: String) {
        _uiState.update {
            it.copy(
                editorText = phrase,
                englishSuggestions = EnglishSuggestionEngine.suggestFor(phrase)
            )
        }
        translateNow()
    }

    fun fixGrammar() {
        flushPhoneticBuffer()
        val text = _uiState.value.editorText.trim()
        if (text.isEmpty()) return
        rewriteJob?.cancel()
        rewriteJob = viewModelScope.launch {
            _uiState.update { it.copy(selectedTone = null, rewriteState = AsyncUiState.Loading) }
            val result = currentProvider().fixGrammar(text)
            handleRewriteResult(result, text, "Grammar Fix")
        }
    }

    fun rewriteTone(tone: ToneStyle) {
        flushPhoneticBuffer()
        val text = _uiState.value.editorText.trim()
        if (text.isEmpty()) return
        rewriteJob?.cancel()
        rewriteJob = viewModelScope.launch {
            _uiState.update { it.copy(selectedTone = tone, rewriteState = AsyncUiState.Loading) }
            val result = currentProvider().rewriteTone(text, tone)
            handleRewriteResult(result, text, tone.label)
        }
    }

    private suspend fun handleRewriteResult(
        result: Result<RewriteResult>,
        sourceText: String,
        label: String
    ) {
        result.fold(
            onSuccess = { rewritten ->
                _uiState.update { it.copy(rewriteState = AsyncUiState.Success(rewritten)) }
                repository.recordHistory(
                    type = HistoryType.REWRITE,
                    sourceText = sourceText,
                    outputText = rewritten.rewrittenText,
                    metaLabel = label
                )
            },
            onFailure = { err ->
                val isRateLimit = err is TranslationError.RateLimited
                val message = (err as? TranslationError)?.userMessage
                    ?: (err.localizedMessage ?: "Rewrite failed.")
                _uiState.update {
                    it.copy(rewriteState = AsyncUiState.Error(message, isRateLimit = isRateLimit))
                }
            }
        )
    }

    fun insertTextIntoEditor(text: String, replaceAll: Boolean = false) {
        _uiState.update { state ->
            val next = if (replaceAll || state.editorText.isBlank()) {
                text
            } else {
                val sep = if (state.editorText.endsWith(" ") || state.editorText.endsWith("\n")) "" else " "
                "${state.editorText}$sep$text"
            }
            state.copy(
                editorText = next,
                phoneticBuffer = "",
                englishSuggestions = EnglishSuggestionEngine.suggestFor(next)
            )
        }
        viewModelScope.launch { _events.emit("Inserted into input") }
    }

    fun insertProverb(proverb: Proverb, includeMeaning: Boolean) {
        val text = if (includeMeaning) {
            "${proverb.original} — ${proverb.counterpart} (${proverb.contextualMeaning})"
        } else {
            proverb.original
        }
        insertTextIntoEditor(text, replaceAll = false)
        viewModelScope.launch {
            repository.recordHistory(
                type = HistoryType.PROVERB,
                sourceText = proverb.category,
                outputText = text,
                metaLabel = if (proverb.language == "bn") "বাংলা প্রবাদ" else "English Idiom"
            )
        }
    }

    fun onProverbQueryChange(query: String) {
        _uiState.update { it.copy(proverbQuery = query) }
    }

    fun onProverbCategorySelected(category: String) {
        _uiState.update { it.copy(selectedProverbCategory = category) }
    }

    fun toggleFavoriteProverb(proverbId: String) {
        val isFav = proverbId in favoriteIds.value
        viewModelScope.launch {
            repository.toggleFavorite(proverbId, currentlyFavorite = isFav)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _events.emit("History cleared")
        }
    }

    fun setHapticsEnabled(enabled: Boolean) = preferencesManager.setHapticsEnabled(enabled)
    fun setKeyPreviewEnabled(enabled: Boolean) = preferencesManager.setKeyPreviewEnabled(enabled)
    fun saveProxyConfig(useProxy: Boolean, baseUrl: String) {
        preferencesManager.setProxyConfig(useProxy, baseUrl)
        viewModelScope.launch {
            _events.emit(
                if (useProxy && baseUrl.isNotBlank()) {
                    "Switched to custom proxy provider"
                } else {
                    "Using offline dictionary & sample mode"
                }
            )
        }
    }

    fun notifyCopied() {
        viewModelScope.launch { _events.emit("Copied to clipboard") }
    }
}
