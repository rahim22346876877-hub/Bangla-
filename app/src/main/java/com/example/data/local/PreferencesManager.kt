package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class KeyboardPreferences(
    val hapticsEnabled: Boolean = true,
    val keyPreviewEnabled: Boolean = true,
    val useRestProxy: Boolean = false,
    val proxyBaseUrl: String = ""
)

class PreferencesManager(context: Context) {
    private val prefs = context.getSharedPreferences("lipi_keyboard_prefs", Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(readPreferences())
    val preferences: StateFlow<KeyboardPreferences> = _preferences.asStateFlow()

    private fun readPreferences(): KeyboardPreferences = KeyboardPreferences(
        hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
        keyPreviewEnabled = prefs.getBoolean(KEY_PREVIEW, true),
        useRestProxy = prefs.getBoolean(KEY_USE_PROXY, false),
        proxyBaseUrl = prefs.getString(KEY_PROXY_URL, "").orEmpty()
    )

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
        _preferences.value = _preferences.value.copy(hapticsEnabled = enabled)
    }

    fun setKeyPreviewEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PREVIEW, enabled).apply()
        _preferences.value = _preferences.value.copy(keyPreviewEnabled = enabled)
    }

    fun setProxyConfig(useProxy: Boolean, baseUrl: String) {
        val trimmed = baseUrl.trim()
        prefs.edit()
            .putBoolean(KEY_USE_PROXY, useProxy)
            .putString(KEY_PROXY_URL, trimmed)
            .apply()
        _preferences.value = _preferences.value.copy(
            useRestProxy = useProxy,
            proxyBaseUrl = trimmed
        )
    }

    companion object {
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_PREVIEW = "key_preview_enabled"
        private const val KEY_USE_PROXY = "use_rest_proxy"
        private const val KEY_PROXY_URL = "proxy_base_url"
    }
}
