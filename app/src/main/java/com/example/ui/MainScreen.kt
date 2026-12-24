package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.KeyboardMode
import com.example.data.provider.PhoneticEngine
import com.example.ui.components.EnglishHelperPanel
import com.example.ui.components.HistoryBottomSheet
import com.example.ui.components.KeyboardKeyGrid
import com.example.ui.components.KeyboardTopBar
import com.example.ui.components.ProverbsPanel
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.components.TranslationPanel
import com.example.ui.theme.LocalLipiDeckColors
import com.example.ui.theme.NotoSansBengali

@Composable
fun MainScreen(viewModel: LipiViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val filteredProverbs by viewModel.filteredProverbs.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val deck = LocalLipiDeckColors.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Handle back button cleanly when browsing secondary panels
    BackHandler(enabled = showHistorySheet || showSettingsSheet || state.activeMode != KeyboardMode.TRANSLATION) {
        when {
            showHistorySheet -> showHistorySheet = false
            showSettingsSheet -> showSettingsSheet = false
            state.activeMode != KeyboardMode.TRANSLATION -> viewModel.selectMode(KeyboardMode.TRANSLATION)
        }
    }

    fun copyToClipboard(text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("Lipi Keyboard", text))
        viewModel.notifyCopied()
    }

    fun openImeSettings() {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
    }

    fun showImePicker() {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Compact Editorial Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "ক",
                                fontFamily = NotoSansBengali,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (viewModel.isOfflineSampleMode) {
                                    "Offline & Sample Mode · Ready"
                                } else {
                                    "Custom Proxy Connected"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    AssistChip(
                        onClick = { showSettingsSheet = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Keyboard,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "IME",
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier.testTag("ime_setup_chip")
                    )
                }

                // Live Compose Sandbox Field
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                            RoundedCornerShape(18.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (state.isAvroBangla) "LIVE INPUT · বাংলা (Avro)" else "LIVE INPUT · English",
                                fontFamily = if (state.isAvroBangla) NotoSansBengali else MaterialTheme.typography.labelMedium.fontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.isAvroBangla) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (state.editorText.isNotEmpty()) {
                                    IconButton(
                                        onClick = { copyToClipboard(state.editorText) },
                                        modifier = Modifier.testTag("copy_editor_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.cd_copy),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = viewModel::clearEditor,
                                        modifier = Modifier.testTag("clear_editor_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = stringResource(R.string.cd_clear_input),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = viewModel::toggleKeyGrid,
                                    modifier = Modifier.testTag("toggle_keys_button")
                                ) {
                                    Icon(
                                        imageVector = if (state.showKeyGrid) {
                                            Icons.Rounded.KeyboardArrowDown
                                        } else {
                                            Icons.Rounded.KeyboardArrowUp
                                        },
                                        contentDescription = stringResource(R.string.cd_toggle_keyboard),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        val livePreview = if (state.isAvroBangla && state.phoneticBuffer.isNotEmpty()) {
                            val bnPreview = PhoneticEngine.candidatesFor(state.phoneticBuffer).firstOrNull().orEmpty()
                            "${state.editorText}$bnPreview"
                        } else {
                            state.editorText
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .verticalScroll(rememberScrollState())
                                .testTag("live_editor_display")
                        ) {
                            if (livePreview.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.empty_editor_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                )
                            } else {
                                Text(
                                    text = "$livePreview|",
                                    fontFamily = NotoSansBengali,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 17.sp,
                                        lineHeight = 25.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Active Mode Panel + Docked Keyboard Area
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        // Top 3-Mode Bar sits directly above active mode panel & keys
                        KeyboardTopBar(
                            activeMode = state.activeMode,
                            isAvroBangla = state.isAvroBangla,
                            showUtilityIcons = true,
                            onModeSelected = viewModel::selectMode,
                            onToggleAvro = viewModel::toggleAvroBangla,
                            onOpenHistory = { showHistorySheet = true },
                            onOpenSettings = { showSettingsSheet = true }
                        )

                        // Animated Mode Surface
                        AnimatedContent(
                            targetState = state.activeMode,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "mode_panel_switch",
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                        ) { mode ->
                            when (mode) {
                                KeyboardMode.TRANSLATION -> {
                                    TranslationPanel(
                                        sourceLanguage = state.sourceLanguage,
                                        targetLanguage = state.targetLanguage,
                                        inputText = state.editorText,
                                        state = state.translationState,
                                        isOfflineMode = viewModel.isOfflineSampleMode,
                                        onSourceLanguageChange = viewModel::setSourceLanguage,
                                        onTargetLanguageChange = viewModel::setTargetLanguage,
                                        onSwapLanguages = viewModel::swapLanguages,
                                        onTranslateNow = viewModel::translateNow,
                                        onInsertOutput = { viewModel.insertTextIntoEditor(it, replaceAll = false) },
                                        onCopyOutput = ::copyToClipboard,
                                        onTrySamplePhrase = viewModel::trySamplePhrase
                                    )
                                }

                                KeyboardMode.PROVERBS -> {
                                    ProverbsPanel(
                                        proverbs = filteredProverbs,
                                        favoriteIds = favoriteIds,
                                        query = state.proverbQuery,
                                        selectedCategory = state.selectedProverbCategory,
                                        categories = viewModel.proverbCategories,
                                        onQueryChange = viewModel::onProverbQueryChange,
                                        onCategorySelected = viewModel::onProverbCategorySelected,
                                        onToggleFavorite = viewModel::toggleFavoriteProverb,
                                        onInsertPhrase = { proverb, withMeaning ->
                                            viewModel.insertProverb(proverb, withMeaning)
                                        }
                                    )
                                }

                                KeyboardMode.ENGLISH -> {
                                    EnglishHelperPanel(
                                        inputText = state.editorText,
                                        suggestions = state.englishSuggestions,
                                        selectedTone = state.selectedTone,
                                        rewriteState = state.rewriteState,
                                        isOfflineMode = viewModel.isOfflineSampleMode,
                                        onSuggestionClick = viewModel::onCandidateSelected,
                                        onFixGrammar = viewModel::fixGrammar,
                                        onRewriteTone = viewModel::rewriteTone,
                                        onApplyRewrite = { viewModel.insertTextIntoEditor(it, replaceAll = true) },
                                        onCopyRewrite = ::copyToClipboard
                                    )
                                }
                            }
                        }

                        // Custom Tactile Key Grid (respecting gesture/nav bar insets at bottom)
                        AnimatedVisibility(visible = state.showKeyGrid) {
                            KeyboardKeyGrid(
                                shiftState = state.shiftState,
                                keyLayer = state.keyLayer,
                                isAvroBangla = state.isAvroBangla,
                                hapticsEnabled = preferences.hapticsEnabled,
                                candidates = state.candidates,
                                phoneticBuffer = state.phoneticBuffer,
                                onCandidateSelected = viewModel::onCandidateSelected,
                                onKeyPress = viewModel::onKeyPress,
                                onBackspace = viewModel::onBackspace,
                                onShiftToggle = viewModel::onShiftToggle,
                                onLayerChange = viewModel::onLayerChange,
                                onSpace = viewModel::onSpace,
                                onEnter = viewModel::onEnter,
                                onSwitchLanguage = viewModel::toggleAvroBangla,
                                modifier = Modifier
                                    .background(deck.deckBackground)
                                    .navigationBarsPadding()
                            )
                        }

                        if (!state.showKeyGrid) {
                            Spacer(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets(bottom = 0.dp))
                                    .navigationBarsPadding()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        HistoryBottomSheet(
            history = history,
            onInsertItem = { viewModel.insertTextIntoEditor(it, replaceAll = false) },
            onDeleteItem = viewModel::deleteHistoryItem,
            onClearAll = viewModel::clearHistory,
            onDismiss = { showHistorySheet = false }
        )
    }

    if (showSettingsSheet) {
        SettingsBottomSheet(
            preferences = preferences,
            onToggleHaptics = viewModel::setHapticsEnabled,
            onToggleKeyPreview = viewModel::setKeyPreviewEnabled,
            onSaveProxy = viewModel::saveProxyConfig,
            onOpenImeSettings = ::openImeSettings,
            onShowImePicker = ::showImePicker,
            onDismiss = { showSettingsSheet = false }
        )
    }
}
