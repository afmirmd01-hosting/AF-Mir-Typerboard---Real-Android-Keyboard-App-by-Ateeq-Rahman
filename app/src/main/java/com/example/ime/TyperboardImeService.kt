package com.example.ime

import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.data.TyperboardRepository
import com.example.data.local.TyperboardDatabase
import com.example.data.prefs.AuthSessionState
import com.example.data.prefs.TyperboardPreferencesRepository
import com.example.data.prefs.TyperboardSettings
import com.example.data.remote.DeviceIdProvider
import com.example.data.remote.SupabaseClient
import com.example.ui.theme.AfMirTyperboardTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TyperboardImeService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var prefsRepo: TyperboardPreferencesRepository
    private lateinit var repository: TyperboardRepository
    private val supabaseClient = SupabaseClient()

    private var currentWordToken by mutableStateOf("")
    private var latestSettings by mutableStateOf(TyperboardSettings())
    private var latestSession by mutableStateOf(AuthSessionState())
    private var statusBanner by mutableStateOf<String?>(null)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        prefsRepo = TyperboardPreferencesRepository(applicationContext)
        val dao = TyperboardDatabase.getInstance(applicationContext).typerboardDao()
        repository = TyperboardRepository(dao)

        serviceScope.launch {
            prefsRepo.settingsFlow.collect { latestSettings = it }
        }
        serviceScope.launch {
            prefsRepo.sessionFlow.collect { latestSession = it }
        }
    }

    override fun onCreateInputView(): View {
        val decorView = window?.window?.decorView
        decorView?.setViewTreeLifecycleOwner(this)
        decorView?.setViewTreeViewModelStoreOwner(this)
        decorView?.setViewTreeSavedStateRegistryOwner(this)

        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@TyperboardImeService)
            setViewTreeViewModelStoreOwner(this@TyperboardImeService)
            setViewTreeSavedStateRegistryOwner(this@TyperboardImeService)

            setContent {
                val settings by prefsRepo.settingsFlow.collectAsStateWithLifecycle(
                    initialValue = TyperboardSettings()
                )
                val session by prefsRepo.sessionFlow.collectAsStateWithLifecycle(
                    initialValue = AuthSessionState()
                )
                val shortcuts by repository.shortcuts.collectAsStateWithLifecycle(
                    initialValue = emptyList()
                )

                val unlocked = session.isDeviceUnlocked && session.isProApproved && !session.isAccountBlocked

                AfMirTyperboardTheme(
                    darkTheme = true,
                    accentTheme = settings.accentTheme
                ) {
                    if (!unlocked) {
                        val lockReason = when {
                            session.blockedMessage != null -> session.blockedMessage
                            session.email.isNotBlank() && !session.isProApproved ->
                                "🔒 APP LOCK HAI - Payment Approve hone par Keyboard khulega"
                            else -> "Please Login in AF Mir Typerboard App to unlock this keyboard."
                        }
                        LockedImeKeyboardView(
                            blockedMessage = lockReason,
                            onOpenAppToVerify = {
                                val intent = Intent(applicationContext, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                }
                                startActivity(intent)
                            }
                        )
                    } else {
                        TyperboardKeyboardLayout(
                            settings = settings,
                            shortcuts = shortcuts,
                            currentWordToken = currentWordToken,
                            statusBanner = statusBanner,
                            callbacks = createCallbacks()
                        )
                    }
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        refreshCurrentWordToken()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        currentWordToken = ""
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun refreshCurrentWordToken() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        currentWordToken = before.takeLastWhile { !it.isWhitespace() }
    }

    private fun scheduleAutoDropSend() {
        val gapMs = latestSettings.dropGapMs
        serviceScope.launch {
            delay(gapMs)
            triggerSendAction()
        }
    }

    private fun triggerSendAction() {
        val ic = currentInputConnection ?: return
        val editorInfo = currentInputEditorInfo
        val imeAction = editorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val handled = when (imeAction) {
            EditorInfo.IME_ACTION_SEND,
            EditorInfo.IME_ACTION_SEARCH,
            EditorInfo.IME_ACTION_GO,
            EditorInfo.IME_ACTION_DONE -> ic.performEditorAction(imeAction)
            else -> ic.performEditorAction(EditorInfo.IME_ACTION_SEND)
        }
        if (!handled) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
        currentWordToken = ""
    }

    private fun showTransientBanner(msg: String) {
        statusBanner = msg
        serviceScope.launch {
            delay(1500L)
            if (statusBanner == msg) statusBanner = null
        }
    }

    private fun createCallbacks(): KeyboardActionCallbacks = object : KeyboardActionCallbacks {
        override fun onAlphaKey(ch: String) {
            val ic = currentInputConnection ?: return
            val s = latestSettings
            // Master Rule: AUTO DROP must be ON and SIMPLE TYPE must be OFF
            val canAutoAlpha = !s.simpleTypeEnabled && s.autoDropEnabled && s.autoAlphaEnabled

            if (canAutoAlpha) {
                serviceScope.launch {
                    val match = repository.findShortcutByTrigger(ch)
                    val rawText = match?.expansion ?: ch
                    if (match != null) repository.recordShortcutUsed(match.id)
                    val outText = TyperboardRepository.applyDropStyle(rawText, s.iphoneDropEnabled)
                    ic.commitText(outText, 1)
                    currentWordToken = ""
                    scheduleAutoDropSend()
                }
                return
            }

            ic.commitText(ch, 1)
            refreshCurrentWordToken()
        }

        override fun onNumKey(digit: String) {
            val ic = currentInputConnection ?: return
            val s = latestSettings
            // Master Rule: AUTO DROP must be ON and SIMPLE TYPE must be OFF
            val canAutoNums = !s.simpleTypeEnabled && s.autoDropEnabled && s.autoNumsEnabled

            if (canAutoNums) {
                val outText = TyperboardRepository.applyDropStyle(digit, s.iphoneDropEnabled)
                ic.commitText(outText, 1)
                currentWordToken = ""
                scheduleAutoDropSend()
            } else {
                ic.commitText(digit, 1)
                refreshCurrentWordToken()
            }
        }

        override fun onSymbolKey(symbol: String) {
            val ic = currentInputConnection ?: return
            ic.commitText(symbol, 1)
            refreshCurrentWordToken()
        }

        override fun onSpaceKey() {
            val ic = currentInputConnection ?: return
            val s = latestSettings
            val token = currentWordToken

            if (!s.simpleTypeEnabled && token.isNotEmpty()) {
                serviceScope.launch {
                    val match = if (s.smartAutoTyping) repository.findShortcutByTrigger(token) else null
                    if (match != null) {
                        ic.deleteSurroundingText(token.length, 0)
                        val canAutoSend = s.autoDropEnabled && (s.autoWordsEnabled || match.autoDropSend)
                        val styled = TyperboardRepository.applyDropStyle(
                            match.expansion,
                            canAutoSend && s.iphoneDropEnabled
                        )
                        ic.commitText(if (canAutoSend) styled else "$styled ", 1)
                        repository.recordShortcutUsed(match.id)
                        currentWordToken = ""
                        if (canAutoSend) {
                            scheduleAutoDropSend()
                        }
                        return@launch
                    }

                    // AUTO DROP ON + AUTO WORDS ON -> Space sends full word
                    if (s.autoDropEnabled && s.autoWordsEnabled) {
                        if (s.iphoneDropEnabled) {
                            ic.deleteSurroundingText(token.length, 0)
                            ic.commitText(TyperboardRepository.applyDropStyle(token, true), 1)
                        }
                        currentWordToken = ""
                        scheduleAutoDropSend()
                    } else {
                        ic.commitText(" ", 1)
                        currentWordToken = ""
                    }
                }
                return
            }

            ic.commitText(" ", 1)
            currentWordToken = ""
        }

        override fun onCommitAutoDrop(text: String, shortcutId: Int?) {
            val ic = currentInputConnection ?: return
            val s = latestSettings
            val canAutoSend = !s.simpleTypeEnabled && s.autoDropEnabled

            if (shortcutId != null) {
                serviceScope.launch { repository.recordShortcutUsed(shortcutId) }
            }

            val styled = TyperboardRepository.applyDropStyle(text, canAutoSend && s.iphoneDropEnabled)
            ic.commitText(if (canAutoSend) styled else "$styled ", 1)
            currentWordToken = ""
            if (canAutoSend) {
                scheduleAutoDropSend()
            }
        }

        override fun onReplaceCurrentWord(replacement: String, autoSendIfEnabled: Boolean) {
            val ic = currentInputConnection ?: return
            val s = latestSettings
            if (currentWordToken.isNotEmpty()) {
                ic.deleteSurroundingText(currentWordToken.length, 0)
            }
            val canAutoSend = autoSendIfEnabled && !s.simpleTypeEnabled && s.autoDropEnabled
            val styled = TyperboardRepository.applyDropStyle(replacement, canAutoSend && s.iphoneDropEnabled)
            ic.commitText(if (canAutoSend) styled else "$styled ", 1)
            currentWordToken = ""
            if (canAutoSend) {
                scheduleAutoDropSend()
            }
        }

        override fun onBackspace() {
            val ic = currentInputConnection ?: return
            val selected = ic.getSelectedText(0)
            if (selected != null && selected.isNotEmpty()) {
                ic.commitText("", 1)
            } else {
                ic.deleteSurroundingText(1, 0)
            }
            refreshCurrentWordToken()
        }

        override fun onSendOrEnter() {
            triggerSendAction()
        }

        override fun onToggleAutoDrop(enabled: Boolean) {
            serviceScope.launch { prefsRepo.setAutoDropEnabled(enabled) }
        }

        override fun onToggleSimpleType(enabled: Boolean) {
            serviceScope.launch { prefsRepo.setSimpleTypeEnabled(enabled) }
        }

        override fun onToggleAutoNums(enabled: Boolean) {
            serviceScope.launch { prefsRepo.setAutoNumsEnabled(enabled) }
        }

        override fun onToggleAutoAlpha(enabled: Boolean) {
            serviceScope.launch { prefsRepo.setAutoAlphaEnabled(enabled) }
        }

        override fun onToggleAutoWords(enabled: Boolean) {
            serviceScope.launch { prefsRepo.setAutoWordsEnabled(enabled) }
        }

        override fun onToggleIphoneDrop(enabled: Boolean) {
            serviceScope.launch { prefsRepo.setIphoneDropEnabled(enabled) }
        }

        override fun onSelectGapMs(gapMs: Long) {
            serviceScope.launch { prefsRepo.setDropGapMs(gapMs) }
        }

        override fun onRestartKeyboard() {
            currentWordToken = ""
            refreshCurrentWordToken()
            showTransientBanner("AF Mir Typerboard Refreshed ✓")
        }

        override fun onLogoutFromKeyboard() {
            val session = latestSession
            val deviceId = DeviceIdProvider.getUniqueDeviceId(applicationContext)
            serviceScope.launch {
                if (session.email.isNotBlank() && session.accessToken.isNotBlank()) {
                    supabaseClient.logoutDevice(session.accessToken, session.email, deviceId)
                }
                prefsRepo.clearSession()
            }
        }
    }
}
