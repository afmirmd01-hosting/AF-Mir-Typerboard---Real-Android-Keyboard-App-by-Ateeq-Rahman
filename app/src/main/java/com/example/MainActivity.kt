package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.TyperboardViewModel
import com.example.ui.components.FloatingTypingPanelOverlay
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.DeviceBlockedScreen
import com.example.ui.screens.LoginSignupAuthScreen
import com.example.ui.screens.PaymentScreen
import com.example.ui.screens.SandboxScreen
import com.example.ui.screens.ShortcutsScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.theme.AfMirTyperboardTheme
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PitchBlackBg
import kotlinx.coroutines.launch

const val ROUTE_STUDIO = "studio"
const val ROUTE_SANDBOX = "sandbox"
const val ROUTE_SHORTCUTS = "shortcuts"
const val ROUTE_PAYMENT = "payment"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TyperboardViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            AfMirTyperboardTheme(
                darkTheme = true,
                accentTheme = settings.accentTheme
            ) {
                AfMirTyperboardApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AfMirTyperboardApp(viewModel: TyperboardViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val authUi by viewModel.authUi.collectAsStateWithLifecycle()
    val adminUi by viewModel.adminUi.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val receipts by viewModel.receipts.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val sandboxInput by viewModel.sandboxInput.collectAsStateWithLifecycle()
    val sandboxMessages by viewModel.sandboxMessages.collectAsStateWithLifecycle()
    val keyboardBanner by viewModel.keyboardBanner.collectAsStateWithLifecycle()
    val isAutoTypingDemo by viewModel.isAutoTypingDemo.collectAsStateWithLifecycle()

    val sandboxCallbacks = remember(viewModel) { viewModel.createSandboxCallbacks() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshImeStatus()
                viewModel.refreshUserAccessStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun showToast(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    // ==================== STRICT PRE-UNLOCK GATES ====================
    // Gate 1: Not logged in yet -> Login + Signup + Forget Password + Admin Login
    if (session.accessToken.isBlank() || session.email.isBlank()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = PitchBlackBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            LoginSignupAuthScreen(
                deviceId = viewModel.deviceId,
                isSupabaseConfigured = viewModel.isSupabaseConfigured,
                authUi = authUi,
                onSwitchMode = viewModel::switchAuthMode,
                onLogin = viewModel::loginWithPassword,
                onSignup = viewModel::signupWithEmailPassword,
                onVerifySignupOtp = viewModel::verifySignupOtp,
                onSendRecoveryOtp = viewModel::sendRecoveryOtp,
                onVerifyRecoveryOtp = viewModel::verifyRecoveryOtp,
                onSaveNewPassword = viewModel::saveNewPassword,
                onAdminLogin = viewModel::signInAdmin,
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    // Gate 2: Admin Panel
    if (session.isAdmin) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = PitchBlackBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            AdminDashboardScreen(
                adminEmail = session.email,
                adminUi = adminUi,
                onRefresh = { viewModel.loadAdminDashboard() },
                onApprovePayment = viewModel::approvePayment,
                onRejectPayment = viewModel::rejectPayment,
                onTogglePro = viewModel::toggleUserPro,
                onTogglePlan = viewModel::toggleUserPlan,
                onToggleBlocked = viewModel::toggleUserBlocked,
                onDeleteDevice = viewModel::deleteDeviceAsAdmin,
                onResetUserPassword = viewModel::resetUserPasswordAsAdmin,
                onSendResetOtpEmail = viewModel::sendResetOtpAsAdmin,
                onLogout = { viewModel.logoutDevice() },
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    // Gate 3: Account Blocked or Device Limit Blocked
    if (session.isAccountBlocked || session.blockedMessage != null) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = PitchBlackBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            DeviceBlockedScreen(
                email = session.email,
                deviceId = viewModel.deviceId,
                blockMessage = session.blockedMessage.orEmpty(),
                isLoading = authUi.isLoading,
                onRetryCheck = viewModel::refreshUserAccessStatus,
                onSwitchAccount = { viewModel.logoutDevice() },
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    // Gate 4: STRICT PAYMENT LOCK - Without Admin Approval, ONLY Payment Screen is shown!
    if (!session.isProApproved || !session.isDeviceUnlocked) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = PitchBlackBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            PaymentScreen(
                isLockedGate = true,
                userEmail = session.email,
                hasPendingPayment = session.hasPendingPayment,
                isCheckingApproval = authUi.isLoading,
                receipts = receipts,
                onSubmitSupabasePayment = viewModel::submitPaymentToSupabase,
                onCheckApprovalStatus = viewModel::refreshUserAccessStatus,
                onLogout = { viewModel.logoutDevice() },
                onShowMessage = ::showToast,
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    // ==================== UNLOCKED KEYBOARD & STUDIO APP ====================
    val destinations = remember {
        listOf(
            NavDestinationItem(
                route = ROUTE_STUDIO,
                labelRes = R.string.nav_studio,
                selectedIcon = Icons.Filled.Tune,
                unselectedIcon = Icons.Outlined.Tune,
                testTag = "nav_studio"
            ),
            NavDestinationItem(
                route = ROUTE_SANDBOX,
                labelRes = R.string.nav_sandbox,
                selectedIcon = Icons.Filled.Keyboard,
                unselectedIcon = Icons.Outlined.Keyboard,
                testTag = "nav_sandbox"
            ),
            NavDestinationItem(
                route = ROUTE_SHORTCUTS,
                labelRes = R.string.nav_shortcuts,
                selectedIcon = Icons.Filled.Bolt,
                unselectedIcon = Icons.Outlined.Bolt,
                testTag = "nav_shortcuts"
            ),
            NavDestinationItem(
                route = ROUTE_PAYMENT,
                labelRes = R.string.nav_pro_pay,
                selectedIcon = Icons.Filled.AccountBalanceWallet,
                unselectedIcon = Icons.Outlined.AccountBalanceWallet,
                testTag = "nav_payment"
            )
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_STUDIO

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = PitchBlackBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = CarbonSurface) {
                        destinations.forEach { item ->
                            val selected = currentRoute == item.route
                            val label = stringResource(item.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color(0xFF031A0E),
                                    selectedTextColor = EmeraldGreen,
                                    indicatorColor = EmeraldGreen,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = CarbonSurface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            destinations.forEach { item ->
                                val selected = currentRoute == item.route
                                val label = stringResource(item.labelRes)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_STUDIO,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(ROUTE_STUDIO) {
                            StudioHomeScreen(
                                settings = settings,
                                session = session,
                                deviceId = viewModel.deviceId,
                                imeStatus = imeStatus,
                                shortcutCount = shortcuts.size,
                                onOpenKeyboardSettings = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    }.onFailure {
                                        showToast("Open Phone Settings > Keyboard to enable AF Mir Typerboard")
                                    }
                                },
                                onShowInputMethodPicker = {
                                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                    imm?.showInputMethodPicker()
                                },
                                onOpenSandbox = { navigateTo(ROUTE_SANDBOX) },
                                onToggleAutoDrop = viewModel::setAutoDropEnabled,
                                onToggleSimpleType = viewModel::setSimpleTypeEnabled,
                                onToggleAutoNums = viewModel::setAutoNumsEnabled,
                                onToggleAutoAlpha = viewModel::setAutoAlphaEnabled,
                                onToggleAutoWords = viewModel::setAutoWordsEnabled,
                                onToggleIphoneDrop = viewModel::setIphoneDropEnabled,
                                onSelectGapMs = viewModel::setDropGapMs,
                                onToggleEmojiPanel = viewModel::setEmojiPanelEnabled,
                                onToggleFloatingPanel = viewModel::setFloatingPanelEnabled,
                                onRestartKeyboard = {
                                    sandboxCallbacks.onRestartKeyboard()
                                    showToast("AF Mir Typerboard Refreshed ✓")
                                },
                                onLogout = {
                                    viewModel.logoutDevice {
                                        showToast("Device released from Supabase lock")
                                    }
                                }
                            )
                        }

                        composable(ROUTE_SANDBOX) {
                            SandboxScreen(
                                settings = settings,
                                shortcuts = shortcuts,
                                sandboxInput = sandboxInput,
                                messages = sandboxMessages,
                                keyboardBanner = keyboardBanner,
                                isAutoTypingDemo = isAutoTypingDemo,
                                callbacks = sandboxCallbacks,
                                onInputChanged = viewModel::updateSandboxInput,
                                onSendClicked = { viewModel.sendSandboxMessage() },
                                onRunSmartBurstDemo = viewModel::runSmartAutoTypingBurst,
                                onClearMessages = viewModel::clearSandboxMessages
                            )
                        }

                        composable(ROUTE_SHORTCUTS) {
                            ShortcutsScreen(
                                shortcuts = shortcuts,
                                onSaveShortcut = { id, trigger, expansion, cat, autoDrop ->
                                    viewModel.saveShortcut(id, trigger, expansion, cat, autoDrop)
                                    showToast("Shortcut '$trigger' saved!")
                                },
                                onDeleteShortcut = { id ->
                                    viewModel.deleteShortcut(id)
                                    showToast("Shortcut deleted")
                                },
                                onTestDropShortcut = { shortcut ->
                                    viewModel.dropPhraseToSandbox(shortcut.expansion, shortcut.id)
                                    navigateTo(ROUTE_SANDBOX)
                                }
                            )
                        }

                        composable(ROUTE_PAYMENT) {
                            PaymentScreen(
                                isLockedGate = false,
                                userEmail = session.email,
                                hasPendingPayment = session.hasPendingPayment,
                                isCheckingApproval = authUi.isLoading,
                                receipts = receipts,
                                onSubmitSupabasePayment = viewModel::submitPaymentToSupabase,
                                onCheckApprovalStatus = viewModel::refreshUserAccessStatus,
                                onLogout = { viewModel.logoutDevice() },
                                onShowMessage = ::showToast
                            )
                        }
                    }
                }

                FloatingTypingPanelOverlay(
                    settings = settings,
                    shortcuts = shortcuts,
                    onToggleAutoDrop = viewModel::setAutoDropEnabled,
                    onToggleFastMode = viewModel::setFastTypingMode,
                    onToggleAutoNums = viewModel::setAutoNumsEnabled,
                    onQuickDropPhrase = { text, shortcutId ->
                        viewModel.dropPhraseToSandbox(text, shortcutId)
                        if (currentRoute != ROUTE_SANDBOX) {
                            showToast("Auto-Dropped: $text")
                        }
                    },
                    onDismissPanel = { viewModel.setFloatingPanelEnabled(false) }
                )
            }
        }
    }
}
