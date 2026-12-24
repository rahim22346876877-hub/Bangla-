package com.example.ime

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.data.local.LipiDatabase
import com.example.data.local.LipiRepository
import com.example.data.local.PreferencesManager
import com.example.data.model.KeyLayer
import com.example.data.model.KeyboardMode
import com.example.data.model.ShiftState
import com.example.data.provider.EnglishSuggestionEngine
import com.example.data.provider.PhoneticEngine
import com.example.ui.components.KeyboardKeyGrid
import com.example.ui.components.KeyboardTopBar
import com.example.ui.theme.LipiKeyboardTheme

/**
 * Real Android InputMethodService hosting the Jetpack Compose Lipi key grid.
 * Bridges Lifecycle, SavedState, and ViewModelStore onto the IME window decor view
 * so Compose runs cleanly inside any external text field.
 */
class LipiInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private lateinit var preferencesManager: PreferencesManager
    private lateinit var repository: LipiRepository

    private var activeMode by mutableStateOf(KeyboardMode.ENGLISH)
    private var shiftState by mutableStateOf(ShiftState.ONCE)
    private var keyLayer by mutableStateOf(KeyLayer.ALPHA)
    private var isAvroBangla by mutableStateOf(false)
    private var phoneticBuffer by mutableStateOf("")
    private var lastContextText by mutableStateOf("")

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        preferencesManager = PreferencesManager(this)
        repository = LipiRepository(this, LipiDatabase.getInstance(this).lipiDao())
    }

    override fun onCreateInputView(): View {
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val prefs = preferencesManager.preferences.value
                val candidates = if (isAvroBangla && phoneticBuffer.isNotEmpty()) {
                    PhoneticEngine.candidatesFor(phoneticBuffer)
                } else {
                    EnglishSuggestionEngine.suggestFor(lastContextText)
                }

                LipiKeyboardTheme {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        KeyboardTopBar(
                            activeMode = activeMode,
                            isAvroBangla = isAvroBangla,
                            showUtilityIcons = false,
                            onModeSelected = { mode ->
                                activeMode = mode
                            },
                            onToggleAvro = {
                                flushPhoneticBuffer()
                                isAvroBangla = !isAvroBangla
                            },
                            onOpenHistory = {},
                            onOpenSettings = {}
                        )
                        KeyboardKeyGrid(
                            shiftState = shiftState,
                            keyLayer = keyLayer,
                            isAvroBangla = isAvroBangla,
                            hapticsEnabled = prefs.hapticsEnabled,
                            candidates = candidates,
                            phoneticBuffer = phoneticBuffer,
                            onCandidateSelected = { chosen ->
                                if (isAvroBangla && phoneticBuffer.isNotEmpty()) {
                                    currentInputConnection?.commitText("$chosen ", 1)
                                    phoneticBuffer = ""
                                } else {
                                    commitSuggestion(chosen)
                                }
                            },
                            onKeyPress = { key -> handleKeyPress(key) },
                            onBackspace = { handleBackspace() },
                            onShiftToggle = {
                                shiftState = when (shiftState) {
                                    ShiftState.OFF -> ShiftState.ONCE
                                    ShiftState.ONCE -> ShiftState.CAPS_LOCK
                                    ShiftState.CAPS_LOCK -> ShiftState.OFF
                                }
                            },
                            onLayerChange = { keyLayer = it },
                            onSpace = {
                                if (isAvroBangla && phoneticBuffer.isNotEmpty()) {
                                    val transliterated = PhoneticEngine.candidatesFor(phoneticBuffer)
                                        .firstOrNull() ?: phoneticBuffer
                                    currentInputConnection?.commitText("$transliterated ", 1)
                                    phoneticBuffer = ""
                                } else {
                                    currentInputConnection?.commitText(" ", 1)
                                    lastContextText += " "
                                }
                            },
                            onEnter = {
                                flushPhoneticBuffer()
                                currentInputConnection?.sendKeyEvent(
                                    KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER)
                                )
                                currentInputConnection?.sendKeyEvent(
                                    KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER)
                                )
                            },
                            onSwitchLanguage = {
                                flushPhoneticBuffer()
                                isAvroBangla = !isAvroBangla
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        flushPhoneticBuffer()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    private fun handleKeyPress(rawKey: String) {
        val output = if (keyLayer == KeyLayer.ALPHA && shiftState != ShiftState.OFF) {
            rawKey.uppercase()
        } else {
            rawKey
        }
        if (isAvroBangla && keyLayer == KeyLayer.ALPHA && output.length == 1 && output[0].isLetter()) {
            phoneticBuffer += output
        } else {
            flushPhoneticBuffer()
            currentInputConnection?.commitText(output, 1)
            lastContextText = (lastContextText + output).takeLast(60)
        }
        if (shiftState == ShiftState.ONCE) {
            shiftState = ShiftState.OFF
        }
    }

    private fun handleBackspace() {
        if (isAvroBangla && phoneticBuffer.isNotEmpty()) {
            phoneticBuffer = phoneticBuffer.dropLast(1)
            return
        }
        currentInputConnection?.deleteSurroundingText(1, 0)
        if (lastContextText.isNotEmpty()) {
            lastContextText = lastContextText.dropLast(1)
        }
    }

    private fun flushPhoneticBuffer() {
        if (phoneticBuffer.isNotEmpty()) {
            val transliterated = PhoneticEngine.candidatesFor(phoneticBuffer)
                .firstOrNull() ?: phoneticBuffer
            currentInputConnection?.commitText(transliterated, 1)
            phoneticBuffer = ""
        }
    }

    private fun commitSuggestion(suggestion: String) {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(24, 0)?.toString().orEmpty()
        if (before.isNotEmpty() && !before.last().isWhitespace()) {
            val lastTokenLen = before.takeLastWhile { !it.isWhitespace() }.length
            ic.deleteSurroundingText(lastTokenLen, 0)
        }
        ic.commitText("$suggestion ", 1)
        lastContextText = "$suggestion "
    }
}
