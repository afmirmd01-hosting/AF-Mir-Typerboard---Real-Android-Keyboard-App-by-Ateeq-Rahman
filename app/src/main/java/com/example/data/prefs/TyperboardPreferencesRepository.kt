package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.typerboardDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "typerboard_settings"
)

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "typerboard_session"
)

enum class KeyboardAccentTheme(val displayName: String) {
    NEON_GREEN("Neon Green"),
    CYBER_CYAN("Cyber Cyan"),
    CORAL_PULSE("Coral Pulse"),
    SOLAR_AMBER("Solar Amber")
}

data class TyperboardSettings(
    val masterEnabled: Boolean = true,
    val smartAutoTyping: Boolean = true,
    val fastTypingMode: Boolean = true,
    val autoDropEnabled: Boolean = true,
    val autoNumsEnabled: Boolean = false,
    val autoAlphaEnabled: Boolean = false,
    val autoWordsEnabled: Boolean = false,
    val iphoneDropEnabled: Boolean = false,
    val simpleTypeEnabled: Boolean = false,
    val dropGapMs: Long = 100L, // Default 0.1s Ultra Fast
    val emojiPanelEnabled: Boolean = true,
    val floatingPanelEnabled: Boolean = false,
    val hapticFeedback: Boolean = true,
    val accentTheme: KeyboardAccentTheme = KeyboardAccentTheme.NEON_GREEN
)

data class AuthSessionState(
    val accessToken: String = "",
    val refreshToken: String = "",
    val email: String = "",
    val activePlan: String = "1_MOBILE",
    val isProApproved: Boolean = false,
    val isAccountBlocked: Boolean = false,
    val isAdmin: Boolean = false,
    val hasPendingPayment: Boolean = false,
    val isDeviceUnlocked: Boolean = false,
    val blockedMessage: String? = null
)

class TyperboardPreferencesRepository(private val context: Context) {

    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val SMART_AUTO_TYPING = booleanPreferencesKey("smart_auto_typing")
        val FAST_TYPING_MODE = booleanPreferencesKey("fast_typing_mode")
        val AUTO_DROP_ENABLED = booleanPreferencesKey("auto_drop_enabled")
        val AUTO_NUMS_ENABLED = booleanPreferencesKey("auto_nums_enabled")
        val AUTO_ALPHA_ENABLED = booleanPreferencesKey("auto_alpha_enabled")
        val AUTO_WORDS_ENABLED = booleanPreferencesKey("auto_words_enabled")
        val IPHONE_DROP_ENABLED = booleanPreferencesKey("iphone_drop_enabled")
        val SIMPLE_TYPE_ENABLED = booleanPreferencesKey("simple_type_enabled")
        val DROP_GAP_MS = longPreferencesKey("drop_gap_ms")
        val EMOJI_PANEL_ENABLED = booleanPreferencesKey("emoji_panel_enabled")
        val FLOATING_PANEL_ENABLED = booleanPreferencesKey("floating_panel_enabled")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
    }

    private object SessionKeys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val EMAIL = stringPreferencesKey("user_email")
        val ACTIVE_PLAN = stringPreferencesKey("active_plan")
        val IS_PRO_APPROVED = booleanPreferencesKey("is_pro_approved")
        val IS_ACCOUNT_BLOCKED = booleanPreferencesKey("is_account_blocked")
        val IS_ADMIN = booleanPreferencesKey("is_admin")
        val HAS_PENDING_PAYMENT = booleanPreferencesKey("has_pending_payment")
        val IS_DEVICE_UNLOCKED = booleanPreferencesKey("is_device_unlocked")
        val BLOCKED_MESSAGE = stringPreferencesKey("blocked_message")
    }

    val settingsFlow: Flow<TyperboardSettings> = context.typerboardDataStore.data.map { prefs ->
        val accentName = prefs[Keys.ACCENT_THEME] ?: KeyboardAccentTheme.NEON_GREEN.name
        val accent = runCatching { KeyboardAccentTheme.valueOf(accentName) }
            .getOrDefault(KeyboardAccentTheme.NEON_GREEN)

        TyperboardSettings(
            masterEnabled = prefs[Keys.MASTER_ENABLED] ?: true,
            smartAutoTyping = prefs[Keys.SMART_AUTO_TYPING] ?: true,
            fastTypingMode = prefs[Keys.FAST_TYPING_MODE] ?: true,
            autoDropEnabled = prefs[Keys.AUTO_DROP_ENABLED] ?: true,
            autoNumsEnabled = prefs[Keys.AUTO_NUMS_ENABLED] ?: false,
            autoAlphaEnabled = prefs[Keys.AUTO_ALPHA_ENABLED] ?: false,
            autoWordsEnabled = prefs[Keys.AUTO_WORDS_ENABLED] ?: false,
            iphoneDropEnabled = prefs[Keys.IPHONE_DROP_ENABLED] ?: false,
            simpleTypeEnabled = prefs[Keys.SIMPLE_TYPE_ENABLED] ?: false,
            dropGapMs = prefs[Keys.DROP_GAP_MS] ?: 100L,
            emojiPanelEnabled = prefs[Keys.EMOJI_PANEL_ENABLED] ?: true,
            floatingPanelEnabled = prefs[Keys.FLOATING_PANEL_ENABLED] ?: false,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            accentTheme = accent
        )
    }

    val sessionFlow: Flow<AuthSessionState> = context.sessionDataStore.data.map { prefs ->
        AuthSessionState(
            accessToken = prefs[SessionKeys.ACCESS_TOKEN].orEmpty(),
            refreshToken = prefs[SessionKeys.REFRESH_TOKEN].orEmpty(),
            email = prefs[SessionKeys.EMAIL].orEmpty(),
            activePlan = prefs[SessionKeys.ACTIVE_PLAN] ?: "1_MOBILE",
            isProApproved = prefs[SessionKeys.IS_PRO_APPROVED] ?: false,
            isAccountBlocked = prefs[SessionKeys.IS_ACCOUNT_BLOCKED] ?: false,
            isAdmin = prefs[SessionKeys.IS_ADMIN] ?: false,
            hasPendingPayment = prefs[SessionKeys.HAS_PENDING_PAYMENT] ?: false,
            isDeviceUnlocked = prefs[SessionKeys.IS_DEVICE_UNLOCKED] ?: false,
            blockedMessage = prefs[SessionKeys.BLOCKED_MESSAGE]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun setMasterEnabled(value: Boolean) = editBoolean(Keys.MASTER_ENABLED, value)
    suspend fun setSmartAutoTyping(value: Boolean) = editBoolean(Keys.SMART_AUTO_TYPING, value)
    suspend fun setFastTypingMode(value: Boolean) = editBoolean(Keys.FAST_TYPING_MODE, value)
    suspend fun setAutoDropEnabled(value: Boolean) = editBoolean(Keys.AUTO_DROP_ENABLED, value)
    suspend fun setAutoNumsEnabled(value: Boolean) = editBoolean(Keys.AUTO_NUMS_ENABLED, value)
    suspend fun setAutoAlphaEnabled(value: Boolean) = editBoolean(Keys.AUTO_ALPHA_ENABLED, value)
    suspend fun setAutoWordsEnabled(value: Boolean) = editBoolean(Keys.AUTO_WORDS_ENABLED, value)
    suspend fun setIphoneDropEnabled(value: Boolean) = editBoolean(Keys.IPHONE_DROP_ENABLED, value)
    suspend fun setSimpleTypeEnabled(value: Boolean) = editBoolean(Keys.SIMPLE_TYPE_ENABLED, value)
    suspend fun setEmojiPanelEnabled(value: Boolean) = editBoolean(Keys.EMOJI_PANEL_ENABLED, value)
    suspend fun setFloatingPanelEnabled(value: Boolean) = editBoolean(Keys.FLOATING_PANEL_ENABLED, value)
    suspend fun setHapticFeedback(value: Boolean) = editBoolean(Keys.HAPTIC_FEEDBACK, value)

    suspend fun setDropGapMs(gapMs: Long) {
        context.typerboardDataStore.edit { it[Keys.DROP_GAP_MS] = gapMs }
    }

    suspend fun setAccentTheme(theme: KeyboardAccentTheme) {
        context.typerboardDataStore.edit { it[Keys.ACCENT_THEME] = theme.name }
    }

    suspend fun saveSession(state: AuthSessionState) {
        context.sessionDataStore.edit { prefs ->
            prefs[SessionKeys.ACCESS_TOKEN] = state.accessToken
            prefs[SessionKeys.REFRESH_TOKEN] = state.refreshToken
            prefs[SessionKeys.EMAIL] = state.email
            prefs[SessionKeys.ACTIVE_PLAN] = state.activePlan
            prefs[SessionKeys.IS_PRO_APPROVED] = state.isProApproved
            prefs[SessionKeys.IS_ACCOUNT_BLOCKED] = state.isAccountBlocked
            prefs[SessionKeys.IS_ADMIN] = state.isAdmin
            prefs[SessionKeys.HAS_PENDING_PAYMENT] = state.hasPendingPayment
            prefs[SessionKeys.IS_DEVICE_UNLOCKED] = state.isDeviceUnlocked
            prefs[SessionKeys.BLOCKED_MESSAGE] = state.blockedMessage.orEmpty()
        }
    }

    suspend fun markPendingPaymentSubmitted() {
        context.sessionDataStore.edit { prefs ->
            prefs[SessionKeys.HAS_PENDING_PAYMENT] = true
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { it.clear() }
    }

    private suspend fun editBoolean(key: Preferences.Key<Boolean>, value: Boolean) {
        context.typerboardDataStore.edit { it[key] = value }
    }
}
