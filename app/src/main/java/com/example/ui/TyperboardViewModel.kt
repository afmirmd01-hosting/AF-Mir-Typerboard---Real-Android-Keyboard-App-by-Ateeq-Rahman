package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.TyperboardRepository
import com.example.data.local.PaymentReceiptEntity
import com.example.data.local.ShortcutEntity
import com.example.data.local.TyperboardDatabase
import com.example.data.prefs.AuthSessionState
import com.example.data.prefs.KeyboardAccentTheme
import com.example.data.prefs.TyperboardPreferencesRepository
import com.example.data.prefs.TyperboardSettings
import com.example.data.remote.AccessEvaluation
import com.example.data.remote.AdminDashboardData
import com.example.data.remote.AdminPaymentRequest
import com.example.data.remote.AdminUserRecord
import com.example.data.remote.DeviceIdProvider
import com.example.data.remote.PaymentMethodOption
import com.example.data.remote.SubscriptionPlan
import com.example.data.remote.SupabaseClient
import com.example.ime.KeyboardActionCallbacks
import com.example.ime.TyperboardImeService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SandboxMessage(
    val id: Long,
    val text: String,
    val tag: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class ImeStatus(
    val isEnabled: Boolean = false,
    val isSelected: Boolean = false
)

enum class AuthScreenMode {
    LOGIN,
    SIGNUP,
    SIGNUP_OTP,
    FORGET_PASSWORD_EMAIL,
    FORGET_PASSWORD_OTP,
    FORGET_PASSWORD_NEW,
    ADMIN_LOGIN
}

data class AuthUiState(
    val mode: AuthScreenMode = AuthScreenMode.LOGIN,
    val isLoading: Boolean = false,
    val pendingEmail: String = "",
    val signupVerifyType: String = "signup",
    val recoveryAccessToken: String = "",
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

data class AdminUiState(
    val isLoading: Boolean = false,
    val dashboard: AdminDashboardData? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class TyperboardViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = TyperboardPreferencesRepository(application)
    private val dao = TyperboardDatabase.getInstance(application).typerboardDao()
    private val repository = TyperboardRepository(dao)
    private val supabaseClient = SupabaseClient()

    val deviceId: String = DeviceIdProvider.getUniqueDeviceId(application)
    val isSupabaseConfigured: Boolean get() = supabaseClient.isConfigured()

    val settings: StateFlow<TyperboardSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TyperboardSettings())

    val sessionState: StateFlow<AuthSessionState> = prefsRepo.sessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthSessionState())

    val shortcuts: StateFlow<List<ShortcutEntity>> = repository.shortcuts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val receipts: StateFlow<List<PaymentReceiptEntity>> = repository.receipts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _authUi = MutableStateFlow(AuthUiState())
    val authUi: StateFlow<AuthUiState> = _authUi.asStateFlow()

    private val _adminUi = MutableStateFlow(AdminUiState())
    val adminUi: StateFlow<AdminUiState> = _adminUi.asStateFlow()

    private val _imeStatus = MutableStateFlow(ImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    private val _sandboxInput = MutableStateFlow("")
    val sandboxInput: StateFlow<String> = _sandboxInput.asStateFlow()

    private val _keyboardBanner = MutableStateFlow<String?>(null)
    val keyboardBanner: StateFlow<String?> = _keyboardBanner.asStateFlow()

    private val _sandboxMessages = MutableStateFlow(
        listOf(
            SandboxMessage(
                id = 1L,
                text = "AF Mir Typerboard Ready! Test AUTO DROP, Auto Nums, Auto Alpha, Auto Words, iPhone Drop ✦, and 0.1s Gap.",
                tag = "AF Mir Studio"
            )
        )
    )
    val sandboxMessages: StateFlow<List<SandboxMessage>> = _sandboxMessages.asStateFlow()

    private val _isAutoTypingDemo = MutableStateFlow(false)
    val isAutoTypingDemo: StateFlow<Boolean> = _isAutoTypingDemo.asStateFlow()

    init {
        refreshImeStatus()
        viewModelScope.launch {
            val saved = prefsRepo.sessionFlow.first()
            if (saved.accessToken.isNotBlank() && saved.email.isNotBlank()) {
                if (saved.isAdmin) {
                    loadAdminDashboard(saved.accessToken)
                } else {
                    refreshUserAccessStatus()
                }
            }
        }
    }

    fun refreshImeStatus() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val targetComponent = ComponentName(ctx, TyperboardImeService::class.java)
        val targetId = targetComponent.flattenToShortString()
        val enabled = imm?.enabledInputMethodList?.any {
            it.component == targetComponent || it.id == targetId
        } == true
        val currentDefault = runCatching {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull()
        val selected = currentDefault == targetId ||
            currentDefault == targetComponent.flattenToString()

        _imeStatus.value = ImeStatus(isEnabled = enabled, isSelected = selected)
    }

    // ==================== LOGIN, SIGNUP OTP, FORGET PASSWORD & LOCK ====================

    fun switchAuthMode(newMode: AuthScreenMode) {
        _authUi.update {
            it.copy(
                mode = newMode,
                isLoading = false,
                errorMessage = null,
                infoMessage = null
            )
        }
    }

    fun loginWithPassword(email: String, password: String) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            _authUi.update { it.copy(errorMessage = "Sahi Email address likho.") }
            return
        }
        if (password.isBlank()) {
            _authUi.update { it.copy(errorMessage = "Password likho.") }
            return
        }
        viewModelScope.launch {
            _authUi.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val loginRes = supabaseClient.signInUserWithPassword(cleanEmail, password)
            loginRes.fold(
                onSuccess = { session ->
                    applyAccessEvaluation(
                        accessToken = session.accessToken,
                        refreshToken = session.refreshToken,
                        email = session.email
                    )
                },
                onFailure = { err ->
                    _authUi.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Password Galat Hai, Dobara Likho"
                        )
                    }
                }
            )
        }
    }

    fun signupWithEmailPassword(email: String, password: String, confirmPassword: String) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            _authUi.update { it.copy(errorMessage = "Sahi Email address likho.") }
            return
        }
        if (password.length < 6) {
            _authUi.update { it.copy(errorMessage = "Password kam se kam 6 letters ka hona chahiye.") }
            return
        }
        if (password != confirmPassword) {
            _authUi.update { it.copy(errorMessage = "Password aur Confirm Password match nahi kar rahe.") }
            return
        }
        viewModelScope.launch {
            _authUi.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val res = supabaseClient.signUpWithEmailPassword(cleanEmail, password)
            res.fold(
                onSuccess = { challenge ->
                    _authUi.value = AuthUiState(
                        mode = AuthScreenMode.SIGNUP_OTP,
                        isLoading = false,
                        pendingEmail = challenge.email,
                        signupVerifyType = challenge.verifyType,
                        infoMessage = "6 Digit OTP ${challenge.email} par bhej diya gaya hai. Email check karke OTP likho."
                    )
                },
                onFailure = { err ->
                    _authUi.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Signup failed")
                    }
                }
            )
        }
    }

    fun verifySignupOtp(otpCode: String) {
        val state = _authUi.value
        val cleanOtp = otpCode.trim()
        if (cleanOtp.length < 6) {
            _authUi.update { it.copy(errorMessage = "6 Digit ka OTP likho.") }
            return
        }
        viewModelScope.launch {
            _authUi.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val res = supabaseClient.verifySignupOtp(
                email = state.pendingEmail,
                otpCode = cleanOtp,
                preferredType = state.signupVerifyType
            )
            res.fold(
                onSuccess = {
                    _authUi.value = AuthUiState(
                        mode = AuthScreenMode.LOGIN,
                        isLoading = false,
                        pendingEmail = state.pendingEmail,
                        infoMessage = "Account Ban Gaya! Ab Email aur Password se Login Karo."
                    )
                },
                onFailure = { err ->
                    _authUi.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "OTP galat ya expire ho gaya")
                    }
                }
            )
        }
    }

    fun sendRecoveryOtp(email: String) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            _authUi.update { it.copy(errorMessage = "Apni registered Email likho.") }
            return
        }
        viewModelScope.launch {
            _authUi.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val res = supabaseClient.sendPasswordRecoveryOtp(cleanEmail)
            res.fold(
                onSuccess = {
                    _authUi.value = AuthUiState(
                        mode = AuthScreenMode.FORGET_PASSWORD_OTP,
                        isLoading = false,
                        pendingEmail = cleanEmail,
                        infoMessage = "OTP $cleanEmail par bhej diya gaya hai. Email check karo."
                    )
                },
                onFailure = { err ->
                    _authUi.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "OTP send nahi ho saka")
                    }
                }
            )
        }
    }

    fun verifyRecoveryOtp(otpCode: String) {
        val state = _authUi.value
        val cleanOtp = otpCode.trim()
        if (cleanOtp.length < 6) {
            _authUi.update { it.copy(errorMessage = "6 Digit ka OTP likho.") }
            return
        }
        viewModelScope.launch {
            _authUi.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val res = supabaseClient.verifyRecoveryOtp(state.pendingEmail, cleanOtp)
            res.fold(
                onSuccess = { recoveryToken ->
                    _authUi.update {
                        it.copy(
                            mode = AuthScreenMode.FORGET_PASSWORD_NEW,
                            isLoading = false,
                            recoveryAccessToken = recoveryToken,
                            infoMessage = "OTP Verify ho gaya! Ab Naya Password set karein."
                        )
                    }
                },
                onFailure = { err ->
                    _authUi.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "OTP galat hai")
                    }
                }
            )
        }
    }

    fun saveNewPassword(newPassword: String, confirmPassword: String) {
        val state = _authUi.value
        if (newPassword.length < 6) {
            _authUi.update { it.copy(errorMessage = "Password kam se kam 6 letters ka hona chahiye.") }
            return
        }
        if (newPassword != confirmPassword) {
            _authUi.update { it.copy(errorMessage = "Naya Password aur Confirm Password match nahi kar rahe.") }
            return
        }
        viewModelScope.launch {
            _authUi.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val res = supabaseClient.updatePasswordWithRecoveryToken(state.recoveryAccessToken, newPassword)
            res.fold(
                onSuccess = {
                    _authUi.value = AuthUiState(
                        mode = AuthScreenMode.LOGIN,
                        isLoading = false,
                        pendingEmail = state.pendingEmail,
                        infoMessage = "Password Change Ho Gaya, Ab Login Karo"
                    )
                },
                onFailure = { err ->
                    _authUi.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Password change nahi ho saka")
                    }
                }
            )
        }
    }

    fun refreshUserAccessStatus() {
        val current = sessionState.value
        if (current.email.isBlank() || current.accessToken.isBlank() || current.isAdmin) return
        viewModelScope.launch {
            _authUi.update { it.copy(isLoading = true, errorMessage = null) }
            var token = current.accessToken
            var refresh = current.refreshToken
            var result = supabaseClient.evaluateUserAccess(token, current.email, deviceId)
            if (result is AccessEvaluation.Error && refresh.isNotBlank()) {
                val refreshed = supabaseClient.refreshSession(refresh).getOrNull()
                if (refreshed != null) {
                    token = refreshed.accessToken
                    refresh = refreshed.refreshToken
                    result = supabaseClient.evaluateUserAccess(token, current.email, deviceId)
                }
            }
            persistEvaluation(token, refresh, current.email, result)
            _authUi.update { it.copy(isLoading = false) }
        }
    }

    private suspend fun applyAccessEvaluation(
        accessToken: String,
        refreshToken: String,
        email: String
    ) {
        val result = supabaseClient.evaluateUserAccess(accessToken, email, deviceId)
        persistEvaluation(accessToken, refreshToken, email, result)
        _authUi.update { it.copy(isLoading = false) }
    }

    private suspend fun persistEvaluation(
        accessToken: String,
        refreshToken: String,
        email: String,
        result: AccessEvaluation
    ) {
        when (result) {
            is AccessEvaluation.Unlocked -> {
                prefsRepo.saveSession(
                    AuthSessionState(
                        accessToken = accessToken,
                        refreshToken = refreshToken,
                        email = email,
                        activePlan = result.plan,
                        isProApproved = true,
                        isAccountBlocked = false,
                        isAdmin = result.isAdmin,
                        hasPendingPayment = false,
                        isDeviceUnlocked = true,
                        blockedMessage = null
                    )
                )
                if (result.isAdmin) {
                    loadAdminDashboard(accessToken)
                }
            }
            is AccessEvaluation.PaymentRequired -> {
                prefsRepo.saveSession(
                    AuthSessionState(
                        accessToken = accessToken,
                        refreshToken = refreshToken,
                        email = email,
                        activePlan = result.plan,
                        isProApproved = false,
                        isAccountBlocked = false,
                        isAdmin = false,
                        hasPendingPayment = result.hasPendingPayment,
                        isDeviceUnlocked = false,
                        blockedMessage = null
                    )
                )
            }
            is AccessEvaluation.DeviceBlocked -> {
                prefsRepo.saveSession(
                    AuthSessionState(
                        accessToken = accessToken,
                        refreshToken = refreshToken,
                        email = email,
                        activePlan = result.plan,
                        isProApproved = true,
                        isAccountBlocked = false,
                        isAdmin = false,
                        hasPendingPayment = false,
                        isDeviceUnlocked = false,
                        blockedMessage = result.message
                    )
                )
            }
            is AccessEvaluation.AccountBlocked -> {
                prefsRepo.saveSession(
                    AuthSessionState(
                        accessToken = accessToken,
                        refreshToken = refreshToken,
                        email = email,
                        activePlan = "1_MOBILE",
                        isProApproved = false,
                        isAccountBlocked = true,
                        isAdmin = false,
                        hasPendingPayment = false,
                        isDeviceUnlocked = false,
                        blockedMessage = result.message
                    )
                )
            }
            is AccessEvaluation.Error -> {
                _authUi.update { it.copy(errorMessage = result.message) }
            }
        }
    }

    fun logoutDevice(onDone: (() -> Unit)? = null) {
        val current = sessionState.value
        viewModelScope.launch {
            if (current.email.isNotBlank() && current.accessToken.isNotBlank()) {
                supabaseClient.logoutDevice(current.accessToken, current.email, deviceId)
            }
            prefsRepo.clearSession()
            _authUi.value = AuthUiState()
            _adminUi.value = AdminUiState()
            onDone?.invoke()
        }
    }

    fun submitPaymentToSupabase(
        plan: SubscriptionPlan,
        method: PaymentMethodOption,
        senderNumber: String,
        trxId: String,
        screenshotUri: String?,
        onResult: (Boolean, String) -> Unit
    ) {
        val session = sessionState.value
        val email = session.email
        if (email.isBlank()) {
            onResult(false, "Please verify your Email OTP first.")
            return
        }
        viewModelScope.launch {
            val res = supabaseClient.submitPaymentRequest(
                accessToken = session.accessToken,
                email = email,
                deviceId = deviceId,
                plan = plan,
                method = method,
                senderNumber = senderNumber,
                trxId = trxId
            )
            repository.submitReceipt(
                transactionId = trxId,
                amountNote = "${plan.title} • ${method.label} • $senderNumber",
                screenshotUri = screenshotUri
            )
            res.fold(
                onSuccess = {
                    prefsRepo.markPendingPaymentSubmitted()
                    onResult(true, "WAIT KARO - Ateeq Rahman Payment Check Kar Rahe Hain")
                },
                onFailure = { err ->
                    onResult(false, err.message ?: "Failed to submit payment request.")
                }
            )
        }
    }

    // ==================== ADMIN PANEL AUTH & ACTIONS ====================

    fun signInAdmin(email: String, password: String) {
        viewModelScope.launch {
            _authUi.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val res = supabaseClient.signInAdminWithPassword(email, password)
            res.fold(
                onSuccess = { session ->
                    prefsRepo.saveSession(
                        AuthSessionState(
                            accessToken = session.accessToken,
                            refreshToken = session.refreshToken,
                            email = session.email,
                            activePlan = SubscriptionPlan.FOUR_MOBILE.code,
                            isProApproved = true,
                            isAccountBlocked = false,
                            isAdmin = true,
                            hasPendingPayment = false,
                            isDeviceUnlocked = false,
                            blockedMessage = null
                        )
                    )
                    _authUi.value = AuthUiState(isLoading = false)
                    loadAdminDashboard(session.accessToken)
                },
                onFailure = { err ->
                    _authUi.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Admin login failed")
                    }
                }
            )
        }
    }

    fun loadAdminDashboard(tokenOverride: String? = null) {
        val token = tokenOverride ?: sessionState.value.accessToken
        if (token.isBlank()) return
        viewModelScope.launch {
            _adminUi.update { it.copy(isLoading = true, errorMessage = null) }
            val res = supabaseClient.fetchAdminDashboard(token)
            res.fold(
                onSuccess = { data ->
                    _adminUi.update { it.copy(isLoading = false, dashboard = data) }
                },
                onFailure = { err ->
                    _adminUi.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Failed to load Admin dashboard")
                    }
                }
            )
        }
    }

    fun approvePayment(payment: AdminPaymentRequest) {
        val token = sessionState.value.accessToken
        viewModelScope.launch {
            _adminUi.update { it.copy(isLoading = true, statusMessage = null) }
            val res = supabaseClient.approvePaymentRequest(token, payment)
            res.fold(
                onSuccess = {
                    _adminUi.update { it.copy(statusMessage = "Approved & PRO ON for ${payment.email}") }
                    loadAdminDashboard(token)
                },
                onFailure = { err ->
                    _adminUi.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun rejectPayment(paymentId: String) {
        val token = sessionState.value.accessToken
        viewModelScope.launch {
            _adminUi.update { it.copy(isLoading = true, statusMessage = null) }
            val res = supabaseClient.rejectPaymentRequest(token, paymentId)
            res.fold(
                onSuccess = {
                    _adminUi.update { it.copy(statusMessage = "Payment rejected") }
                    loadAdminDashboard(token)
                },
                onFailure = { err ->
                    _adminUi.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun toggleUserPro(user: AdminUserRecord) {
        val token = sessionState.value.accessToken
        viewModelScope.launch {
            _adminUi.update { it.copy(isLoading = true) }
            supabaseClient.setUserProStatus(token, user.email, !user.isPro)
                .onSuccess {
                    _adminUi.update { it.copy(statusMessage = "${user.email} PRO = ${!user.isPro}") }
                    loadAdminDashboard(token)
                }
                .onFailure { err ->
                    _adminUi.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun toggleUserPlan(user: AdminUserRecord) {
        val token = sessionState.value.accessToken
        val nextPlan = if (user.plan == SubscriptionPlan.FOUR_MOBILE.code) {
            SubscriptionPlan.ONE_MOBILE.code
        } else {
            SubscriptionPlan.FOUR_MOBILE.code
        }
        viewModelScope.launch {
            _adminUi.update { it.copy(isLoading = true) }
            supabaseClient.setUserPlan(token, user.email, nextPlan)
                .onSuccess {
                    _adminUi.update { it.copy(statusMessage = "${user.email} Plan -> $nextPlan") }
                    loadAdminDashboard(token)
                }
                .onFailure { err ->
                    _adminUi.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun toggleUserBlocked(user: AdminUserRecord) {
        val token = sessionState.value.accessToken
        viewModelScope.launch {
            _adminUi.update { it.copy(isLoading = true) }
            supabaseClient.setUserBlocked(token, user.email, !user.isBlocked)
                .onSuccess {
                    _adminUi.update {
                        it.copy(statusMessage = if (!user.isBlocked) "${user.email} BLOCKED" else "${user.email} UNBLOCKED")
                    }
                    loadAdminDashboard(token)
                }
                .onFailure { err ->
                    _adminUi.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun deleteDeviceAsAdmin(email: String, targetDeviceId: String) {
        val token = sessionState.value.accessToken
        viewModelScope.launch {
            _adminUi.update { it.copy(isLoading = true) }
            supabaseClient.adminDeleteDevice(token, email, targetDeviceId)
                .onSuccess {
                    _adminUi.update { it.copy(statusMessage = "Device $targetDeviceId deleted") }
                    loadAdminDashboard(token)
                }
                .onFailure { err ->
                    _adminUi.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun resetUserPasswordAsAdmin(targetEmail: String, newPassword: String, onDone: (Boolean, String) -> Unit) {
        if (newPassword.length < 6) {
            onDone(false, "Password kam se kam 6 letters ka hona chahiye.")
            return
        }
        val token = sessionState.value.accessToken
        viewModelScope.launch {
            _adminUi.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            supabaseClient.adminResetUserPassword(token, targetEmail, newPassword)
                .onSuccess {
                    _adminUi.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = "$targetEmail ka Password change ho gaya ✓"
                        )
                    }
                    onDone(true, "$targetEmail ka Password change ho gaya ✓")
                }
                .onFailure { err ->
                    val msg = err.message ?: "Direct reset failed"
                    _adminUi.update { it.copy(isLoading = false, errorMessage = msg) }
                    onDone(false, msg)
                }
        }
    }

    fun sendResetOtpAsAdmin(targetEmail: String, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _adminUi.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            supabaseClient.sendPasswordRecoveryOtp(targetEmail)
                .onSuccess {
                    val msg = "Reset OTP $targetEmail par bhej diya gaya ✓"
                    _adminUi.update { it.copy(isLoading = false, statusMessage = msg) }
                    onDone(true, msg)
                }
                .onFailure { err ->
                    val msg = err.message ?: "Failed to send recovery OTP"
                    _adminUi.update { it.copy(isLoading = false, errorMessage = msg) }
                    onDone(false, msg)
                }
        }
    }

    // ==================== KEYBOARD SETTINGS & SANDBOX ====================

    fun setAutoDropEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setAutoDropEnabled(v) }
    fun setAutoNumsEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setAutoNumsEnabled(v) }
    fun setAutoAlphaEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setAutoAlphaEnabled(v) }
    fun setAutoWordsEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setAutoWordsEnabled(v) }
    fun setIphoneDropEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setIphoneDropEnabled(v) }
    fun setSimpleTypeEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setSimpleTypeEnabled(v) }
    fun setDropGapMs(gapMs: Long) = viewModelScope.launch { prefsRepo.setDropGapMs(gapMs) }
    fun setEmojiPanelEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setEmojiPanelEnabled(v) }
    fun setFloatingPanelEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setFloatingPanelEnabled(v) }
    fun setFastTypingMode(v: Boolean) = viewModelScope.launch { prefsRepo.setFastTypingMode(v) }

    fun saveShortcut(
        id: Int = 0,
        trigger: String,
        expansion: String,
        category: String,
        autoDropSend: Boolean
    ) {
        if (trigger.isBlank() || expansion.isBlank()) return
        viewModelScope.launch {
            repository.saveShortcut(id, trigger, expansion, category, autoDropSend)
        }
    }

    fun deleteShortcut(id: Int) {
        viewModelScope.launch { repository.deleteShortcut(id) }
    }

    fun updateSandboxInput(value: String) {
        _sandboxInput.value = value
    }

    fun sendSandboxMessage(tag: String = if (settings.value.autoDropEnabled && !settings.value.simpleTypeEnabled) "AutoDrop ⚡" else "Sent") {
        val text = _sandboxInput.value.trim()
        if (text.isEmpty()) return
        _sandboxMessages.update { list ->
            list + SandboxMessage(
                id = System.nanoTime(),
                text = text,
                tag = tag
            )
        }
        _sandboxInput.value = ""
    }

    fun dropPhraseToSandbox(text: String, shortcutId: Int? = null) {
        val s = settings.value
        if (shortcutId != null) {
            viewModelScope.launch { repository.recordShortcutUsed(shortcutId) }
        }
        val canAutoSend = !s.simpleTypeEnabled && s.autoDropEnabled
        val formatted = TyperboardRepository.applyDropStyle(text, canAutoSend && s.iphoneDropEnabled)
        if (canAutoSend) {
            viewModelScope.launch {
                val combined = (_sandboxInput.value.trim() + " " + formatted).trim()
                _sandboxInput.value = combined
                delay(s.dropGapMs)
                sendSandboxMessage(tag = if (s.iphoneDropEnabled) "✦ iPhone Drop ✦" else "AutoDrop ⚡")
            }
        } else {
            _sandboxInput.update { current ->
                if (current.isEmpty()) "$formatted " else "$current$formatted "
            }
        }
    }

    fun runSmartAutoTypingBurst() {
        if (_isAutoTypingDemo.value) return
        viewModelScope.launch {
            _isAutoTypingDemo.value = true
            val s = settings.value
            val phrase = shortcuts.value.firstOrNull()?.expansion ?: "Ateeq Rahman"
            val canAutoSend = !s.simpleTypeEnabled && s.autoDropEnabled
            val formatted = TyperboardRepository.applyDropStyle(phrase, canAutoSend && s.iphoneDropEnabled)
            _sandboxInput.value = ""
            for (ch in formatted) {
                _sandboxInput.update { it + ch }
                delay(18L)
            }
            if (canAutoSend) {
                delay(s.dropGapMs)
                sendSandboxMessage(tag = "Ultra Fast ${s.dropGapMs / 1000.0}s ⚡")
            }
            _isAutoTypingDemo.value = false
        }
    }

    fun clearSandboxMessages() {
        _sandboxMessages.value = emptyList()
    }

    fun createSandboxCallbacks(): KeyboardActionCallbacks = object : KeyboardActionCallbacks {
        override fun onAlphaKey(ch: String) {
            val s = settings.value
            val canAutoAlpha = !s.simpleTypeEnabled && s.autoDropEnabled && s.autoAlphaEnabled
            if (canAutoAlpha) {
                viewModelScope.launch {
                    val match = repository.findShortcutByTrigger(ch)
                    val raw = match?.expansion ?: ch
                    if (match != null) repository.recordShortcutUsed(match.id)
                    val styled = TyperboardRepository.applyDropStyle(raw, s.iphoneDropEnabled)
                    _sandboxInput.update { it + styled }
                    delay(s.dropGapMs)
                    sendSandboxMessage(tag = "Auto Alpha ⚡")
                }
            } else {
                _sandboxInput.update { it + ch }
            }
        }

        override fun onNumKey(digit: String) {
            val s = settings.value
            val canAutoNums = !s.simpleTypeEnabled && s.autoDropEnabled && s.autoNumsEnabled
            if (canAutoNums) {
                viewModelScope.launch {
                    val styled = TyperboardRepository.applyDropStyle(digit, s.iphoneDropEnabled)
                    _sandboxInput.update { it + styled }
                    delay(s.dropGapMs)
                    sendSandboxMessage(tag = "Auto Nums ⚡")
                }
            } else {
                _sandboxInput.update { it + digit }
            }
        }

        override fun onSymbolKey(symbol: String) {
            _sandboxInput.update { it + symbol }
        }

        override fun onSpaceKey() {
            val s = settings.value
            val current = _sandboxInput.value
            val token = current.takeLastWhile { !it.isWhitespace() }

            if (!s.simpleTypeEnabled && token.isNotEmpty()) {
                viewModelScope.launch {
                    val match = if (s.smartAutoTyping) repository.findShortcutByTrigger(token) else null
                    if (match != null) {
                        val prefix = current.dropLast(token.length)
                        val canAutoSend = s.autoDropEnabled && (s.autoWordsEnabled || match.autoDropSend)
                        val styled = TyperboardRepository.applyDropStyle(
                            match.expansion,
                            canAutoSend && s.iphoneDropEnabled
                        )
                        _sandboxInput.value = prefix + styled
                        repository.recordShortcutUsed(match.id)
                        if (canAutoSend) {
                            delay(s.dropGapMs)
                            sendSandboxMessage(tag = "Shortcut Drop ⚡")
                        } else {
                            _sandboxInput.update { "$it " }
                        }
                        return@launch
                    }

                    if (s.autoDropEnabled && s.autoWordsEnabled) {
                        if (s.iphoneDropEnabled) {
                            val prefix = current.dropLast(token.length)
                            _sandboxInput.value = prefix + TyperboardRepository.applyDropStyle(token, true)
                        }
                        delay(s.dropGapMs)
                        sendSandboxMessage(tag = "Auto Words ⚡")
                    } else {
                        _sandboxInput.update { "$it " }
                    }
                }
                return
            }
            _sandboxInput.update { "$it " }
        }

        override fun onCommitAutoDrop(text: String, shortcutId: Int?) {
            dropPhraseToSandbox(text, shortcutId)
        }

        override fun onReplaceCurrentWord(replacement: String, autoSendIfEnabled: Boolean) {
            val s = settings.value
            val current = _sandboxInput.value
            val token = current.takeLastWhile { !it.isWhitespace() }
            val prefix = current.dropLast(token.length)
            val canAutoSend = autoSendIfEnabled && !s.simpleTypeEnabled && s.autoDropEnabled
            val styled = TyperboardRepository.applyDropStyle(replacement, canAutoSend && s.iphoneDropEnabled)
            _sandboxInput.value = prefix + styled + if (canAutoSend) "" else " "
            if (canAutoSend) {
                viewModelScope.launch {
                    delay(s.dropGapMs)
                    sendSandboxMessage(tag = "AutoWord Drop ⚡")
                }
            }
        }

        override fun onBackspace() {
            _sandboxInput.update { if (it.isNotEmpty()) it.dropLast(1) else it }
        }

        override fun onSendOrEnter() {
            sendSandboxMessage()
        }

        override fun onToggleAutoDrop(enabled: Boolean) { setAutoDropEnabled(enabled) }
        override fun onToggleSimpleType(enabled: Boolean) { setSimpleTypeEnabled(enabled) }
        override fun onToggleAutoNums(enabled: Boolean) { setAutoNumsEnabled(enabled) }
        override fun onToggleAutoAlpha(enabled: Boolean) { setAutoAlphaEnabled(enabled) }
        override fun onToggleAutoWords(enabled: Boolean) { setAutoWordsEnabled(enabled) }
        override fun onToggleIphoneDrop(enabled: Boolean) { setIphoneDropEnabled(enabled) }
        override fun onSelectGapMs(gapMs: Long) { setDropGapMs(gapMs) }

        override fun onRestartKeyboard() {
            viewModelScope.launch {
                _keyboardBanner.value = "Keyboard Refreshed ✓"
                delay(1500L)
                _keyboardBanner.value = null
            }
        }

        override fun onLogoutFromKeyboard() {
            logoutDevice()
        }
    }
}
