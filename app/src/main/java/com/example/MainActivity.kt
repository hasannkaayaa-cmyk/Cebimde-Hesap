package com.example

import android.content.res.Configuration
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.example.ui.components.AppHaptics
import com.example.ui.components.AppMotion
import com.example.ui.components.standalonePageTransition
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.AiFinanceRepository
import com.example.data.AppPreferencesState
import com.example.data.DeviceBridge
import com.example.data.FinanceRepository
import com.example.data.MarketRateService
import com.example.data.PreferencesRepository
import com.example.data.configureAppCheck
import com.example.model.AppLanguage
import com.example.model.FloatingActionId
import com.example.model.PowerSavingMode
import com.example.model.UiState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.zIndex
import com.example.model.BankAccount
import com.example.model.DebtRecord
import com.example.model.ReminderItem
import com.example.ui.components.BackgroundPrivacyOverlay
import com.example.ui.components.BottomNavDockItem
import com.example.ui.components.CollapsibleBottomNavDock
import com.example.ui.components.DebtDetailDialog
import com.example.ui.components.FloatingNotificationBanner
import com.example.ui.components.FloatingRadialHub
import com.example.ui.components.FullScreenAppLockOverlay
import com.example.ui.components.LocalAutoGroupNumbers
import com.example.ui.components.LoanInstallmentPickerDialog
import com.example.ui.components.ReassignAccountInstructionsDialog
import com.example.ui.components.ReminderPaymentDialog
import com.example.ui.components.RentRaisePromptDialog
import com.example.ui.components.SecurityVerifyDialog
import com.example.ui.components.TopMarketTickerBar
import com.example.ui.components.TransactionDetailDialog
import com.example.ui.components.parseLocalizedDouble
import com.example.ui.components.rememberTurkishNumberVisualTransformation
import com.example.ui.components.sanitizeDecimalInput
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalSalaryVisible
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AccountSettingsScreen
import com.example.ui.screens.BugNotesStandalonePage
import com.example.ui.screens.ExpenseDebtScreen
import com.example.ui.screens.IncomeBudgetScreen
import com.example.ui.screens.ReportAiScreen
import com.example.ui.screens.SummaryScreen
import com.example.ui.sheets.AiAssistantSheet
import com.example.data.LocalFinanceAnalyzer
import com.example.model.ReminderType
import com.example.ui.sheets.BankAccountEditorDialog
import com.example.ui.sheets.BankAccountStatementDialog
import com.example.ui.sheets.BugNotesSheet
import com.example.ui.sheets.CalculatorSheet
import com.example.ui.sheets.DebtEditorDialog
import com.example.ui.sheets.ExportSheet
import com.example.ui.sheets.QuickAddMode
import com.example.ui.sheets.QuickAddSheet
import com.example.ui.sheets.SearchSheet
import com.example.ui.sheets.TransactionEditorDialog
import com.example.ui.sheets.TrashAndArchiveSheet
import com.example.ui.sheets.TrashArchiveStandalonePage
import com.example.ui.theme.CebimdeHesapTheme
import com.example.ui.viewmodel.FinanceViewModel
import com.example.widget.WidgetSnapshotStore
import com.example.widget.WidgetSummarySnapshot
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface ActiveSheet {
    data class QuickAdd(val mode: QuickAddMode = QuickAddMode.MENU) : ActiveSheet
    data object AiChat : ActiveSheet
    data object Search : ActiveSheet
    data object Calculator : ActiveSheet
    data object Export : ActiveSheet
    data object BugNotes : ActiveSheet
    data class TrashArchive(val initialTab: Int = 0) : ActiveSheet
}

private data class NavTab(
    val index: Int,
    val label: String,
    val icon: ImageVector,
    val tag: String,
    val lightColor: Color,
    val darkColor: Color
)

private class TabNavController {
    var activeJob: Job? = null
    var isProgrammatic: Boolean = false
}

private val TabTransitionEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

class MainActivity : FragmentActivity() {

    private val isPrivacyObscured = mutableStateOf(false)
    private var nativePrivacyVeil: FrameLayout? = null
    @Volatile
    private var appLockEnabled: Boolean = false

    private fun ensureNativePrivacyVeil(): FrameLayout {
        nativePrivacyVeil?.let { return it }
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val topColor = if (isNight) 0xF50B1220.toInt() else 0xF5F4F6FA.toInt()
        val midColor = if (isNight) 0xFA111C31.toInt() else 0xFAE9EEF6.toInt()
        val textColor = if (isNight) 0xFFFFFFFF.toInt() else 0xFF0F172A.toInt()
        val subColor = if (isNight) 0xB3CBD5E1.toInt() else 0xB3475569.toInt()

        return FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(topColor, midColor, topColor)
            )
            isClickable = true
            isFocusable = true
            val title = TextView(this@MainActivity).apply {
                text = "Cebimde Hesap\nGizliliğiniz için içerik bulanıklaştırıldı"
                textSize = 16f
                setTextColor(textColor)
                gravity = Gravity.CENTER
                setLineSpacing(6f, 1.15f)
                setShadowLayer(0f, 0f, 0f, subColor)
            }
            addView(
                title,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            )
            elevation = 9999f
            visibility = View.GONE
            nativePrivacyVeil = this
        }
    }

    private fun engagePrivacyShield() {
        if (!appLockEnabled) {
            releasePrivacyShield()
            return
        }
        isPrivacyObscured.value = true
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val decor = window.decorView as? ViewGroup
        if (decor != null) {
            val veil = ensureNativePrivacyVeil()
            if (veil.parent == null) {
                decor.addView(
                    veil,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }
            veil.visibility = View.VISIBLE
            veil.bringToFront()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val contentChild = (window.decorView as? ViewGroup)?.getChildAt(0)
            (contentChild ?: window.decorView).setRenderEffect(
                RenderEffect.createBlurEffect(75f, 75f, Shader.TileMode.CLAMP)
            )
        }
    }

    private fun releasePrivacyShield() {
        isPrivacyObscured.value = false
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        nativePrivacyVeil?.visibility = View.GONE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val contentChild = (window.decorView as? ViewGroup)?.getChildAt(0)
            contentChild?.setRenderEffect(null)
            window.decorView.setRenderEffect(null)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)

        setContent {
            val context = LocalContext.current
            val prefsRepo = remember(context) { PreferencesRepository(context.applicationContext) }
            val rootPrefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = AppPreferencesState())
            val lockActive = rootPrefs.hasPin || rootPrefs.biometricEnabled
            LaunchedEffect(lockActive) {
                appLockEnabled = lockActive
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    setRecentsScreenshotEnabled(!lockActive)
                }
                if (!lockActive) {
                    releasePrivacyShield()
                }
            }
            LaunchedEffect(rootPrefs.customCategories) {
                com.example.ui.components.CategoryIconCatalog.updateCustomIcons(rootPrefs.customCategories)
            }

            val appLang = AppLanguage.fromCode(rootPrefs.appLanguage)
            val fwTag = if (rootPrefs.firstDayOfWeek == Calendar.SUNDAY) "sun" else "mon"
            val targetLocale = remember(appLang, fwTag) {
                Locale.Builder()
                    .setLanguage(if (appLang == AppLanguage.EN) "en" else "tr")
                    .setRegion(if (appLang == AppLanguage.EN) "US" else "TR")
                    .setUnicodeLocaleKeyword("fw", fwTag)
                    .build()
            }
            LaunchedEffect(targetLocale) {
                Locale.setDefault(targetLocale)
            }
            val baseConfig = LocalConfiguration.current
            val localizedConfig = remember(baseConfig, targetLocale) {
                Configuration(baseConfig).apply { setLocale(targetLocale) }
            }

            CompositionLocalProvider(
                LocalConfiguration provides localizedConfig,
                LocalAppLanguage provides appLang,
                LocalAutoGroupNumbers provides rootPrefs.autoGroupNumbers,
                LocalSalaryVisible provides rootPrefs.showSalaryGlobally,
                com.example.ui.components.LocalFloatingHubPosition provides (rootPrefs.hubOffsetXRatio to rootPrefs.hubOffsetYRatio)
            ) {
                CebimdeHesapTheme(
                    themeMode = rootPrefs.themeMode,
                    accentPreset = rootPrefs.accentPreset,
                    darkScheduleStartHour = rootPrefs.darkStartHour,
                    darkScheduleStartMinute = rootPrefs.darkStartMinute,
                    darkScheduleEndHour = rootPrefs.darkEndHour,
                    darkScheduleEndMinute = rootPrefs.darkEndMinute
                ) {
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }
                var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose { Firebase.auth.removeAuthStateListener(listener) }
                }

                val user = currentUser
                val scopeKey = user?.uid ?: "guest"
                key(scopeKey) {
                    val db = remember(scopeKey) {
                        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                    }
                    val marketService = remember { MarketRateService() }
                    val aiRepo = remember { AiFinanceRepository() }
                    val financeRepo = remember(db, context) { FinanceRepository(db, context.applicationContext) }

                    val viewModel: FinanceViewModel = viewModel(
                        key = scopeKey,
                        factory = viewModelFactory {
                            initializer {
                                FinanceViewModel(
                                    financeRepo = financeRepo,
                                    prefsRepo = prefsRepo,
                                    marketService = marketService,
                                    aiRepo = aiRepo,
                                    currentUserId = user?.uid.orEmpty(),
                                    initialEmail = user?.email.orEmpty(),
                                    initialDisplayName = user?.displayName ?: "Yerel Kullanıcı",
                                    appContext = context.applicationContext
                                )
                            }
                        }
                    )

                    val obscured by isPrivacyObscured
                    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (obscured && supportsBlur) {
                                        Modifier.blur(
                                            radius = 36.dp,
                                            edgeTreatment = BlurredEdgeTreatment.Rectangle
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            CebimdeHesapMainApp(
                                viewModel = viewModel,
                                isSignedIn = user != null,
                                userEmail = user?.email.orEmpty(),
                                userName = user?.displayName.orEmpty(),
                                onGoogleSignedIn = { currentUser = Firebase.auth.currentUser },
                                onSignOut = {
                                    signOut(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = { currentUser = null }
                                    )
                                }
                            )
                        }
                        if (obscured) {
                            BackgroundPrivacyOverlay(useFrostedAlpha = supportsBlur)
                        }
                    }
                }
            }
            }
        }
    }

    override fun onTopResumedActivityChanged(isTopResumedActivity: Boolean) {
        super.onTopResumedActivityChanged(isTopResumedActivity)
        if (!isTopResumedActivity) {
            if (!isChangingConfigurations) {
                engagePrivacyShield()
            }
        } else {
            releasePrivacyShield()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!isChangingConfigurations) {
            engagePrivacyShield()
        }
    }

    override fun onPause() {
        if (!isChangingConfigurations) {
            engagePrivacyShield()
        }
        super.onPause()
    }

    override fun onStop() {
        if (!isChangingConfigurations) {
            engagePrivacyShield()
        }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        releasePrivacyShield()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CebimdeHesapMainApp(
    viewModel: FinanceViewModel,
    isSignedIn: Boolean,
    userEmail: String,
    userName: String,
    onGoogleSignedIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val prefs by viewModel.prefsState.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val accountsState by viewModel.accountsState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val debtsState by viewModel.debtsState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val salaryHistoryState by viewModel.salaryHistoryState.collectAsStateWithLifecycle()
    val familyState by viewModel.familyMembersState.collectAsStateWithLifecycle()

    val quotes by viewModel.quotes.collectAsStateWithLifecycle()
    val isRefreshingRates by viewModel.isRefreshingRates.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val lastCapturedError by viewModel.lastCapturedError.collectAsStateWithLifecycle()
    val activeBanner by viewModel.activeBanner.collectAsStateWithLifecycle()
    val aiAnomaly by viewModel.aiAnomaly.collectAsStateWithLifecycle()
    val aiAnomalyHistory by viewModel.aiAnomalyHistory.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val streamingAiReply by viewModel.streamingAiReply.collectAsStateWithLifecycle()
    val isAiBusy by viewModel.isAiBusy.collectAsStateWithLifecycle()
    val lastAppAuditSummary by viewModel.lastAppAuditSummary.collectAsStateWithLifecycle()
    val lastAiFromCache by viewModel.lastAiFromCache.collectAsStateWithLifecycle()
    val preferOfflineScan by viewModel.preferOfflineScan.collectAsStateWithLifecycle()
    val lastScanEngineLabel by viewModel.lastScanEngineLabel.collectAsStateWithLifecycle()
    val receiptScanState by viewModel.receiptScanState.collectAsStateWithLifecycle()
    val hiddenBoxes by viewModel.hiddenBoxes.collectAsStateWithLifecycle()
    val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
    val isPrefsLoaded by viewModel.isPrefsLoaded.collectAsStateWithLifecycle()
    val highlightTxId by viewModel.highlightTransactionId.collectAsStateWithLifecycle()
    val openEditTxId by viewModel.openEditTransactionId.collectAsStateWithLifecycle()
    val openEditDebtId by viewModel.openEditDebtId.collectAsStateWithLifecycle()
    val openEditAccountId by viewModel.openEditAccountId.collectAsStateWithLifecycle()
    val undoAction by viewModel.undoAction.collectAsStateWithLifecycle()
    val pendingRentRaiseTx by viewModel.pendingRentRaiseTx.collectAsStateWithLifecycle()
    val topMultiSelectState by viewModel.topMultiSelectState.collectAsStateWithLifecycle()
    val strings = stringsFor(LocalAppLanguage.current)

    val accounts = (accountsState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val debts = (debtsState as? UiState.Success)?.data.orEmpty()
    val reminders = (remindersState as? UiState.Success)?.data.orEmpty()
    val salaryHistory = (salaryHistoryState as? UiState.Success)?.data.orEmpty()
    val familyMembers = (familyState as? UiState.Success)?.data.orEmpty()
    val userProfile = (profileState as? UiState.Success)?.data

    // Keep Android Home Screen Summary Widget synchronized with latest financial snapshot
    LaunchedEffect(accounts, transactions, debts, quotes, prefs.appLanguage) {
        val visTx = transactions.filter { !it.deleted && !it.archived && !it.hidden }
        val visDebts = debts.filter { !it.deleted && !it.archived && !it.hidden }
        val activeAcc = accounts.filter { !it.deleted && !it.archived }
        val totalDebtTry = visDebts.filter { it.direction != "LENT" }.sumOf {
            it.remainingAmount * viewModel.tryRateFor(it.currency)
        } + activeAcc.filter { it.accountType == "KREDI_KARTI" }.sumOf {
            (-it.netCardBalance()).coerceAtLeast(0.0) * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency))
        }
        val totalReceivableTry = visDebts.filter { it.direction == "LENT" }.sumOf {
            it.remainingAmount * viewModel.tryRateFor(it.currency)
        }
        val totalIncomeTry = visTx.filter { it.kind == "INCOME" }.sumOf { it.amountTry }
        val totalExpenseTry = visTx.filter { it.kind == "EXPENSE" }.sumOf { it.amountTry }
        val totalInvestmentsTry = activeAcc.filter {
            it.accountType == "YATIRIM" || it.accountType == "DOVIZ_EMTIA" || it.accountType == "VADELI"
        }.sumOf { it.balance * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency)) }
        val liquidBalanceTry = activeAcc.filter { it.accountType == "VADESIZ" }.sumOf {
            it.netCheckingBalance() * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency))
        } + activeAcc.filter { it.accountType == "KREDI_KARTI" }.sumOf {
            it.netCardBalance().coerceAtLeast(0.0) * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency))
        }
        val netWorthTry = liquidBalanceTry + totalInvestmentsTry + totalReceivableTry - totalDebtTry
        WidgetSnapshotStore.saveAndUpdate(
            context = context,
            snapshot = WidgetSummarySnapshot(
                netWorthTry = netWorthTry,
                totalIncomeTry = totalIncomeTry,
                totalExpenseTry = totalExpenseTry,
                totalDebtTry = totalDebtTry,
                languageCode = prefs.appLanguage
            )
        )
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 5 })
    val pagerScope = rememberCoroutineScope()
    val tabNav = remember { TabNavController() }
    val density = LocalDensity.current
    val jumpOffsetPx = remember(density) { with(density) { 26.dp.toPx() } }
    val jumpAlpha = remember { Animatable(1f) }
    val jumpTranslateX = remember { Animatable(0f) }
    val jumpScale = remember { Animatable(1f) }
    val selectedTab by remember { derivedStateOf { pagerState.targetPage } }
    var embeddedTrashArchiveTab by remember { mutableStateOf<Int?>(null) }
    var embeddedBugNotesOpen by remember { mutableStateOf(false) }
    var bugNotesSourceScreen by remember { mutableStateOf("") }
    var bugNotesInitialError by remember { mutableStateOf("") }
    var payingReminderTarget by remember { mutableStateOf<ReminderItem?>(null) }
    var installmentPickerTarget by remember { mutableStateOf<Pair<ReminderItem, DebtRecord>?>(null) }
    var bannerVariableBillTarget by remember { mutableStateOf<ReminderItem?>(null) }
    var searchDetailTxId by remember { mutableStateOf<String?>(null) }
    var searchDetailDebtId by remember { mutableStateOf<String?>(null) }
    var searchDetailAccountId by remember { mutableStateOf<String?>(null) }
    var pendingCloseAccountReassign by remember { mutableStateOf<Pair<BankAccount, String>?>(null) }
    var searchEditTxId by remember { mutableStateOf<String?>(null) }
    var searchEditDebtId by remember { mutableStateOf<String?>(null) }
    var searchEditAccountId by remember { mutableStateOf<String?>(null) }
    var pendingDetailSecurityAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    var dismissedPopupAnomalyId by remember { mutableStateOf<String?>(null) }
    var activeSheet by remember { mutableStateOf<ActiveSheet?>(null) }
    var availableUpdateRelease by remember { mutableStateOf<com.example.data.AppReleaseInfo?>(null) }
    var autoUpdateCheckedInSession by remember { mutableStateOf(false) }
    var showFxRateAlertsSheet by remember { mutableStateOf(false) }
    var fxRateAlertsInitialCode by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isPrefsLoaded, isAppLocked, prefs.updateCheckUrl, prefs.autoCheckUpdates) {
        if (!isPrefsLoaded || isAppLocked || autoUpdateCheckedInSession) return@LaunchedEffect
        val targetUrl = prefs.updateCheckUrl.trim()
        if (!prefs.autoCheckUpdates || targetUrl.isBlank()) return@LaunchedEffect
        val now = System.currentTimeMillis()
        if (now - prefs.lastUpdateCheckEpoch < com.example.data.AppUpdateChecker.AUTO_CHECK_INTERVAL_MS) return@LaunchedEffect
        autoUpdateCheckedInSession = true
        val res = com.example.data.AppUpdateChecker.checkForUpdates(
            rawUrl = targetUrl,
            currentVersionCode = com.example.BuildConfig.VERSION_CODE,
            currentVersionName = com.example.BuildConfig.VERSION_NAME
        )
        viewModel.recordUpdateCheckTimestamp(System.currentTimeMillis())
        if (res is com.example.data.AppUpdateCheckResult.UpdateAvailable) {
            availableUpdateRelease = res.release
        }
    }
    var lastSheetOrigin by remember { mutableStateOf(Offset(0.86f, 0.78f)) }
    var lastTouchEpoch by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastBackgroundEpoch by remember { mutableLongStateOf(0L) }

    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Subtle haptic tick when user manually swipes and settles onto a different page
    var lastSettledPage by remember { mutableStateOf(pagerState.settledPage) }
    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage != lastSettledPage) {
            lastSettledPage = pagerState.settledPage
            if (!tabNav.isProgrammatic) {
                AppHaptics.tick(view)
            }
        }
    }

    val navigateToTab: (Int) -> Unit = remember(pagerState, pagerScope, jumpOffsetPx, view) {
        { target ->
            val wasEmbedded = embeddedTrashArchiveTab != null || embeddedBugNotesOpen
            embeddedTrashArchiveTab = null
            embeddedBugNotesOpen = false
            viewModel.setTopMultiSelectState(null)
            val safeTarget = target.coerceIn(0, 4)
            val fromPage = pagerState.currentPage
            val offset = abs(pagerState.currentPageOffsetFraction)
            if (fromPage != safeTarget || offset > 0.005f || wasEmbedded) {
                AppHaptics.tick(view)
            }
            if (fromPage != safeTarget || offset > 0.005f) {
                tabNav.activeJob?.cancel()
                val job = pagerScope.launch {
                    tabNav.isProgrammatic = true
                    try {
                        val distance = abs(safeTarget - fromPage)
                        if (distance <= 1) {
                            jumpAlpha.snapTo(1f)
                            jumpTranslateX.snapTo(0f)
                            jumpScale.snapTo(1f)
                            pagerState.animateScrollToPage(
                                page = safeTarget,
                                animationSpec = tween(
                                    durationMillis = 240,
                                    easing = TabTransitionEasing
                                )
                            )
                        } else {
                            // Non-adjacent jump: avoid dragging heavy intermediate pages across the viewport.
                            val dir = if (safeTarget > fromPage) 1f else -1f
                            pagerState.scrollToPage(safeTarget)
                            jumpAlpha.snapTo(0.22f)
                            jumpTranslateX.snapTo(dir * jumpOffsetPx)
                            jumpScale.snapTo(0.982f)
                            coroutineScope {
                                launch {
                                    jumpAlpha.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(durationMillis = 210, easing = TabTransitionEasing)
                                    )
                                }
                                launch {
                                    jumpTranslateX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = tween(durationMillis = 240, easing = TabTransitionEasing)
                                    )
                                }
                                launch {
                                    jumpScale.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(durationMillis = 240, easing = TabTransitionEasing)
                                    )
                                }
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } finally {
                        tabNav.isProgrammatic = false
                    }
                }
                tabNav.activeJob = job
            }
        }
    }

    // Settle guard: if any touch interruption stops a manual fling mid-page, snap cleanly to nearest page
    LaunchedEffect(pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress && !tabNav.isProgrammatic && abs(pagerState.currentPageOffsetFraction) > 0.005f) {
            pagerState.animateScrollToPage(
                page = pagerState.currentPage,
                animationSpec = tween(durationMillis = 160, easing = TabTransitionEasing)
            )
        }
    }
    LaunchedEffect(undoAction) {
        if (undoAction != null) {
            delay(6_000L)
            viewModel.clearUndo()
        }
    }
    LaunchedEffect(aiAnomaly?.transactionId) {
        if (aiAnomaly != null) {
            dismissedPopupAnomalyId = null
            delay(14_000L)
            dismissedPopupAnomalyId = aiAnomaly?.transactionId
        }
    }

    // Initial startup permission request (ask once at start; never bother again after granted/handled)
    val initialPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.markInitialPermissionsRequested()
    }

    LaunchedEffect(prefs.initialPermissionsRequested) {
        if (!prefs.initialPermissionsRequested) {
            val status = DeviceBridge.checkPermissions(context, prefs.storageTreeGranted)
            if (!status.cameraGranted || !status.contactsGranted || !status.calendarGranted || !status.notificationsGranted) {
                initialPermLauncher.launch(DeviceBridge.requiredInitialPermissions())
            } else {
                viewModel.markInitialPermissionsRequested()
            }
        }
    }

    // Accelerometer shake to refresh market quotes (disabled in Ultra Power Saving mode)
    LaunchedEffect(prefs.powerSavingMode) {
        if (prefs.powerSavingMode != PowerSavingMode.ULTRA) {
            DeviceBridge.shakeEvents(context).collect {
                viewModel.refreshMarketRates()
            }
        }
    }

    // Auto-lock timer based on configured autoLockSeconds + app background pause
    LaunchedEffect(prefs.autoLockSeconds, prefs.hasPin, prefs.biometricEnabled) {
        val lockSec = prefs.autoLockSeconds
        if (lockSec > 0 && (prefs.hasPin || prefs.biometricEnabled)) {
            while (true) {
                delay(5_000L)
                if (!isAppLocked && !viewModel.isAutoLockSuppressed() && System.currentTimeMillis() - lastTouchEpoch > lockSec * 1000L) {
                    viewModel.lockSensitiveOrApp(lockApp = true)
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, prefs.autoLockSeconds, prefs.hasPin, prefs.biometricEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            val hasLock = prefs.hasPin || prefs.biometricEnabled
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    val isRotating = (context as? android.app.Activity)?.isChangingConfigurations == true
                    if (!isRotating) {
                        lastBackgroundEpoch = System.currentTimeMillis()
                        if (hasLock && prefs.autoLockSeconds == 0 && !viewModel.isAutoLockSuppressed()) {
                            viewModel.lockSensitiveOrApp(lockApp = true)
                        }
                    }
                }
                Lifecycle.Event.ON_START -> {
                    val now = System.currentTimeMillis()
                    val bg = lastBackgroundEpoch
                    if (hasLock && prefs.autoLockSeconds >= 0 && bg > 0L && !viewModel.isAutoLockSuppressed()) {
                        val elapsedMs = now - bg
                        if (prefs.autoLockSeconds == 0 || elapsedMs >= prefs.autoLockSeconds * 1000L) {
                            viewModel.lockSensitiveOrApp(lockApp = true)
                        }
                    }
                    lastBackgroundEpoch = 0L
                    lastTouchEpoch = now
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openBugNotesScreen: (String, String) -> Unit = { screen, errorMsg ->
        activeSheet = null
        embeddedTrashArchiveTab = null
        bugNotesSourceScreen = screen
        bugNotesInitialError = errorMsg
        embeddedBugNotesOpen = true
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            val lower = msg.lowercase()
            val isErrorMsg = listOf(
                "hata", "edilemedi", "başarısız", "permission", "denied",
                "exception", "failed", "error", "geçersiz", "uyuşmuyor", "kaydedilemedi",
                "bulunamadı", "silinemedi", "güncellenemedi"
            ).any { lower.contains(it) }
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = if (isErrorMsg) "Hata Kaydet" else null,
                duration = SnackbarDuration.Short
            )
            if (isErrorMsg && result == SnackbarResult.ActionPerformed) {
                val curTabLabel = when (selectedTab) {
                    0 -> strings.tabSummary
                    1 -> strings.tabExpenseDebt
                    2 -> strings.tabIncomeBudget
                    3 -> strings.tabReportAi
                    else -> strings.tabAccount
                }
                openBugNotesScreen(curTabLabel, msg)
            }
            viewModel.clearMessage()
        }
    }

    BackHandler(enabled = (embeddedBugNotesOpen || embeddedTrashArchiveTab != null || selectedTab != 0) && activeSheet == null) {
        when {
            embeddedBugNotesOpen -> {
                embeddedBugNotesOpen = false
                bugNotesInitialError = ""
            }
            embeddedTrashArchiveTab != null -> embeddedTrashArchiveTab = null
            else -> navigateToTab(0)
        }
    }

    val tabs = remember(strings) {
        listOf(
            NavTab(0, strings.tabSummary, Icons.Rounded.Dashboard, "nav_tab_summary", Color(0xFF1D4ED8), Color(0xFF60A5FA)),
            NavTab(1, strings.tabExpenseDebt, Icons.Rounded.ReceiptLong, "nav_tab_expense", Color(0xFFDC2626), Color(0xFFF87171)),
            NavTab(2, strings.tabIncomeBudget, Icons.Rounded.AccountBalanceWallet, "nav_tab_income", Color(0xFF059669), Color(0xFF34D399)),
            NavTab(3, strings.tabReportAi, Icons.Rounded.Analytics, "nav_tab_report", Color(0xFF7C3AED), Color(0xFFA78BFA)),
            NavTab(4, strings.tabAccount, Icons.Filled.ManageAccounts, "nav_tab_account", Color(0xFFD97706), Color(0xFFFBBF24))
        )
    }
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    if (!isPrefsLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed != it.previousPressed }) {
                            lastTouchEpoch = System.currentTimeMillis()
                        }
                    }
                }
            }
    ) {
        val isWideScreen = maxWidth >= 600.dp
        val isCompactHeight = maxHeight < 480.dp

        Scaffold(
            snackbarHost = {
                // Keep snackbars & undo banner clear of the draggable FAB hub and bottom bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (!isWideScreen && !prefs.bottomBarPinned) Modifier.navigationBarsPadding() else Modifier)
                        .padding(
                            start = 12.dp,
                            end = 78.dp,
                            bottom = if (!isWideScreen && !prefs.bottomBarPinned) 76.dp else 12.dp
                        )
                ) {
                    undoAction?.let { undo ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .padding(vertical = 6.dp)
                                .fillMaxWidth()
                                .testTag("undo_action_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.undoLastAction() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("undo_restore_button")
                                ) {
                                    Text(
                                        text = if (LocalAppLanguage.current == AppLanguage.EN) "Restore" else "Geri Yükle",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = undo.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    SnackbarHost(snackbarHostState)
                }
            },
            topBar = {
                val multiState = topMultiSelectState
                val currentLang = LocalAppLanguage.current
                val budgetAlerts = remember(transactions, prefs.categoryBudgetLimits, prefs.budgetAlertsEnabled, prefs.timeZoneId, currentLang) {
                    if (!prefs.budgetAlertsEnabled) emptyList()
                    else com.example.model.computeMonthlyBudgetAlerts(
                        transactions = transactions,
                        limitsMap = prefs.categoryBudgetLimits,
                        timeZoneId = prefs.timeZoneId,
                        locale = if (currentLang == AppLanguage.EN) java.util.Locale.ENGLISH else java.util.Locale("tr", "TR")
                    )
                }
                if (multiState != null) {
                    com.example.ui.components.TopMultiSelectActionBar(state = multiState)
                } else {
                    TopMarketTickerBar(
                        quotes = quotes,
                        selectedCodes = prefs.selectedTickerCodes,
                        lastUpdateEpoch = prefs.lastRatesUpdateEpoch,
                        isRefreshing = isRefreshingRates,
                        timeZoneId = prefs.timeZoneId,
                        use24h = prefs.use24HourFormat,
                        debts = debts,
                        reminders = reminders,
                        activeBanner = activeBanner,
                        defaultSnoozeHours = prefs.snoozeReminderHours,
                        onRefreshClick = { viewModel.refreshMarketRates() },
                        onSaveSelectedCodes = { viewModel.updateSelectedTickers(it) },
                        onResolveReminder = { viewModel.resolveReminder(it.id) },
                        onConfirmSalary = { viewModel.confirmSalaryPaid(it) },
                        onConfirmAutoTransfer = { viewModel.confirmAutoTransfer(it) },
                        onUpdateVariableBill = { rem, amt -> viewModel.updateVariableBillFromReminder(rem, amt, markPaid = false) },
                        onPayVariableBill = { rem, amt -> viewModel.updateVariableBillFromReminder(rem, amt, markPaid = true) },
                        onMarkPaymentPaid = { rem -> payingReminderTarget = rem },
                        onPayOneInstallment = { rem, debt ->
                            viewModel.payLoanInstallments(
                                debt = debt,
                                installmentsToPay = 1,
                                sourceAccountId = debt.autoPayAccountId,
                                reminderId = rem.id
                            )
                        },
                        onPayMoreInstallments = { rem, debt ->
                            installmentPickerTarget = rem to debt
                        },
                        onSnoozeReminder = { rem, hrs -> viewModel.snoozeReminder(rem, hrs) },
                        onPauseBannerTimer = { viewModel.pauseBannerTimer() },
                        onResumeBannerTimer = { viewModel.resumeBannerTimer() },
                        onDismissBanner = { viewModel.dismissBanner() },
                        onFetchQuoteHistory = { quote, range -> viewModel.fetchQuoteHistory(quote, range) },
                        onDismissToHistory = { viewModel.dismissReminderToHistory(it.id) },
                        onEditReminder = { rem ->
                            viewModel.editFromReminder(
                                reminder = rem,
                                onNavigateTab = navigateToTab,
                                onOpenBugNotes = { openBugNotesScreen(strings.tabReportAi, "") }
                            )
                        },
                        onOpenReminderDetail = { rem ->
                            val rid = rem.relatedId
                            when {
                                !rid.isNullOrBlank() && rid.startsWith(LocalFinanceAnalyzer.UNASSIGNED_ACCOUNT_REMINDER_PREFIX) -> {
                                    val unassigned = LocalFinanceAnalyzer.detectUnassignedAccountTransactions(
                                        transactions = transactions,
                                        accounts = accounts,
                                        virtualCards = prefs.virtualCards
                                    )
                                    val target = unassigned.firstOrNull()
                                    if (target != null) searchDetailTxId = target.id
                                    else viewModel.editFromReminder(rem, navigateToTab) { openBugNotesScreen(strings.tabReportAi, "") }
                                }
                                !rid.isNullOrBlank() && debts.any { it.id == rid && !it.deleted } -> {
                                    searchDetailDebtId = rid
                                }
                                !rid.isNullOrBlank() && transactions.any { it.id == rid && !it.deleted } -> {
                                    searchDetailTxId = rid
                                }
                                !rid.isNullOrBlank() && accounts.any { it.id == rid && !it.deleted } -> {
                                    searchDetailAccountId = rid
                                }
                                rem.reminderType == ReminderType.RATE_STALE.name -> viewModel.refreshMarketRates()
                                else -> viewModel.editFromReminder(
                                    reminder = rem,
                                    onNavigateTab = navigateToTab,
                                    onOpenBugNotes = { openBugNotesScreen(strings.tabReportAi, "") }
                                )
                            }
                        },
                        onRestoreFromHistory = { rem -> viewModel.restoreReminderFromHistory(rem.id) },
                        aiAnomalies = aiAnomalyHistory,
                        onOpenAiAnomaly = { finding ->
                            viewModel.jumpToTransaction(finding.transactionId, openEdit = true)
                            when (finding.targetType) {
                                "ACCOUNT" -> navigateToTab(2)
                                "TX" -> {
                                    val isIncome = transactions.firstOrNull { it.id == finding.transactionId }?.kind == "INCOME"
                                    navigateToTab(if (isIncome) 2 else 1)
                                }
                                else -> navigateToTab(1)
                            }
                            viewModel.markAnomalyAsValid(
                                transactionId = finding.transactionId,
                                silent = true,
                                explicitFinding = finding
                            )
                        },
                        onApproveAiAnomaly = { finding ->
                            viewModel.markAnomalyAsValid(
                                transactionId = finding.transactionId,
                                explicitFinding = finding
                            )
                        },
                        budgetAlerts = budgetAlerts,
                        onOpenBudgetAlerts = { navigateToTab(2) },
                        onOpenRateAlerts = { code ->
                            AppHaptics.tick(view)
                            fxRateAlertsInitialCode = code
                            showFxRateAlertsSheet = true
                        },
                        onOpenBugNotes = {
                            AppHaptics.tick(view)
                            openBugNotesScreen(strings.tabReportAi, "")
                        },
                        onOpenSettings = {
                            AppHaptics.tick(view)
                            navigateToTab(4)
                        },
                        onBarHeightPxChanged = { topBarHeightPx = it }
                    )
                }
            },
            bottomBar = {
                if (!isWideScreen && prefs.bottomBarPinned) {
                    val targetTabColor = tabs.getOrNull(selectedTab)?.let {
                        if (isDarkSurface) it.darkColor else it.lightColor
                    } ?: MaterialTheme.colorScheme.primary
                    val activeTabColor by animateColorAsState(
                        targetValue = targetTabColor,
                        animationSpec = tween(durationMillis = 220, easing = TabTransitionEasing),
                        label = "active_tab_color"
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        activeTabColor.copy(alpha = 0.08f),
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                                        activeTabColor.copy(alpha = 0.08f)
                                    )
                                )
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = tabs.map { (if (isDarkSurface) it.darkColor else it.lightColor).copy(alpha = 0.72f) }
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .height(62.dp)
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                tabs.forEach { tab ->
                                    val selected = selectedTab == tab.index
                                    val tabColor = if (isDarkSurface) tab.darkColor else tab.lightColor
                                    val pillBg by animateColorAsState(
                                        targetValue = if (selected) tabColor else tabColor.copy(alpha = 0.14f),
                                        animationSpec = tween(durationMillis = 200, easing = TabTransitionEasing),
                                        label = "tab_pill_bg_${tab.index}"
                                    )
                                    val containerBg by animateColorAsState(
                                        targetValue = if (selected) tabColor.copy(alpha = 0.11f) else Color.Transparent,
                                        animationSpec = tween(durationMillis = 200, easing = TabTransitionEasing),
                                        label = "tab_container_bg_${tab.index}"
                                    )
                                    val iconTint by animateColorAsState(
                                        targetValue = if (selected) {
                                            if (tabColor.luminance() > 0.55f) Color(0xFF0A1428) else Color.White
                                        } else {
                                            tabColor
                                        },
                                        animationSpec = tween(durationMillis = 180, easing = TabTransitionEasing),
                                        label = "tab_icon_tint_${tab.index}"
                                    )
                                    val labelColor by animateColorAsState(
                                        targetValue = if (selected) tabColor else tabColor.copy(alpha = 0.85f),
                                        animationSpec = tween(durationMillis = 180, easing = TabTransitionEasing),
                                        label = "tab_label_color_${tab.index}"
                                    )
                                    val pillScale by animateFloatAsState(
                                        targetValue = if (selected) 1.0f else 0.90f,
                                        animationSpec = spring(
                                            dampingRatio = 0.72f,
                                            stiffness = Spring.StiffnessMedium
                                        ),
                                        label = "tab_pill_scale_${tab.index}"
                                    )

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(containerBg)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = ripple(bounded = true),
                                                onClick = {
                                                    navigateToTab(tab.index)
                                                }
                                            )
                                            .testTag(tab.tag)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .graphicsLayer {
                                                        scaleX = pillScale
                                                        scaleY = pillScale
                                                    }
                                                    .clip(RoundedCornerShape(50))
                                                    .background(pillBg)
                                                    .padding(horizontal = 13.dp, vertical = 4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = tab.label,
                                                    tint = iconTint,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            Text(
                                                text = tab.label,
                                                color = labelColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                lineHeight = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    val railScrollState = rememberScrollState()
                    if (isCompactHeight) {
                        Row(modifier = Modifier.fillMaxHeight()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(80.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(railScrollState)
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    tabs.forEach { tab ->
                                        val isSelected = selectedTab == tab.index
                                        val tabColor = if (isDarkSurface) tab.darkColor else tab.lightColor
                                        val onTabColor = if (tabColor.luminance() > 0.55f) Color(0xFF0A1428) else Color.White
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .width(72.dp)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = ripple(bounded = true, color = tabColor),
                                                    onClick = { navigateToTab(tab.index) }
                                                )
                                                .padding(vertical = 3.dp, horizontal = 2.dp)
                                                .testTag(tab.tag)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(width = 48.dp, height = 26.dp)
                                                    .clip(RoundedCornerShape(13.dp))
                                                    .background(if (isSelected) tabColor else Color.Transparent)
                                            ) {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = tab.label,
                                                    tint = if (isSelected) onTabColor else tabColor.copy(alpha = 0.85f),
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = tab.label,
                                                color = if (isSelected) tabColor else tabColor.copy(alpha = 0.82f),
                                                fontSize = 10.sp,
                                                lineHeight = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            )
                        }
                    } else {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .verticalScroll(railScrollState)
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                tabs.forEach { tab ->
                                    val isSelected = selectedTab == tab.index
                                    val tabColor = if (isDarkSurface) tab.darkColor else tab.lightColor
                                    val onTabColor = if (tabColor.luminance() > 0.55f) Color(0xFF0A1428) else Color.White
                                    NavigationRailItem(
                                        selected = isSelected,
                                        onClick = { navigateToTab(tab.index) },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = {
                                            Text(
                                                tab.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = onTabColor,
                                            selectedTextColor = tabColor,
                                            indicatorColor = tabColor,
                                            unselectedIconColor = tabColor.copy(alpha = 0.85f),
                                            unselectedTextColor = tabColor.copy(alpha = 0.82f)
                                        ),
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }

                // Pull down anywhere on any page to refresh live currency & commodity rates
                PullToRefreshBox(
                    isRefreshing = isRefreshingRates,
                    onRefresh = { viewModel.refreshMarketRates() },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    val activeContentKey = when {
                        embeddedBugNotesOpen -> "bug_notes"
                        embeddedTrashArchiveTab != null -> "trash_${embeddedTrashArchiveTab}"
                        else -> "main_pager"
                    }
                    AnimatedContent(
                        targetState = activeContentKey,
                        transitionSpec = {
                            val enteringStandalone = targetState != "main_pager" && initialState == "main_pager"
                            standalonePageTransition(enteringStandalone)
                        },
                        label = "main_or_standalone_page",
                        modifier = Modifier.fillMaxSize()
                    ) { pageKey ->
                        when {
                            pageKey == "bug_notes" -> {
                                BugNotesStandalonePage(
                                    bugNotes = prefs.bugNotes,
                                    initialScreenName = bugNotesSourceScreen,
                                    initialErrorMessage = bugNotesInitialError,
                                    lastCapturedError = lastCapturedError,
                                    pinnedIds = prefs.pinnedBugNoteIds,
                                    lockedIds = prefs.lockedBugNoteIds,
                                    onTogglePin = { viewModel.togglePinBugNote(it) },
                                    onToggleLock = { viewModel.toggleLockBugNote(it) },
                                    onSetPinnedBulk = { ids, pinned -> viewModel.setBugNotesPinnedBulk(ids, pinned) },
                                    onSetLockedBulk = { ids, locked -> viewModel.setBugNotesLockedBulk(ids, locked) },
                                    onAddNote = { text, cat, screen, err, imgPath ->
                                        viewModel.addBugNote(
                                            text = text,
                                            category = cat,
                                            screenName = screen,
                                            errorMessage = err,
                                            screenshotPath = imgPath
                                        )
                                    },
                                    onToggleResolved = { viewModel.toggleBugNoteResolved(it) },
                                    onToggleArchive = { id, archived -> viewModel.setBugNoteArchived(id, archived) },
                                    onUpdateNote = { id, text, cat, screen, err ->
                                        viewModel.updateBugNote(id, text, cat, screen, err)
                                    },
                                    onRemoveNote = { viewModel.removeBugNote(it) },
                                    onClearNotes = { viewModel.clearBugNotes() },
                                    onShowMessage = { viewModel.showMessage(it) },
                                    onBack = {
                                        AppHaptics.tick(view)
                                        embeddedBugNotesOpen = false
                                        bugNotesInitialError = ""
                                    }
                                )
                            }
                            pageKey.startsWith("trash_") -> {
                                val resolvedTab = pageKey.removePrefix("trash_").toIntOrNull() ?: 0
                                TrashArchiveStandalonePage(
                                    viewModel = viewModel,
                                    transactions = transactions,
                                    debts = debts,
                                    accounts = accounts,
                                    initialTab = resolvedTab,
                                    onBack = {
                                        AppHaptics.tick(view)
                                        embeddedTrashArchiveTab = null
                                    }
                                )
                            }
                            else -> {
                                HorizontalPager(
                                    state = pagerState,
                                    beyondViewportPageCount = 1,
                                    key = { it },
                                    flingBehavior = PagerDefaults.flingBehavior(
                                        state = pagerState,
                                        snapAnimationSpec = tween(
                                            durationMillis = 220,
                                            easing = TabTransitionEasing
                                        )
                                    ),
                                    modifier = Modifier.fillMaxSize()
                                ) { page ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val pageOffset = pagerState.getOffsetDistanceInPages(page).coerceIn(-1f, 1f)
                                        val absOffset = abs(pageOffset)
                                        val depthScale = 1f - (absOffset * 0.03f)
                                        val isCurrent = page == pagerState.currentPage
                                        val extraScale = if (isCurrent) jumpScale.value else 1f
                                        scaleX = depthScale * extraScale
                                        scaleY = depthScale * extraScale
                                        alpha = (1f - (absOffset * 0.22f)) * (if (isCurrent) jumpAlpha.value else 1f)
                                        translationX = if (isCurrent) jumpTranslateX.value else 0f
                                    }
                            ) {
                                when (page) {
                                    0 -> {
                                        val currentLang = LocalAppLanguage.current
                                        val summaryBudgetAlerts = remember(transactions, prefs.categoryBudgetLimits, prefs.budgetAlertsEnabled, prefs.timeZoneId, currentLang) {
                                            if (!prefs.budgetAlertsEnabled) emptyList()
                                            else com.example.model.computeMonthlyBudgetAlerts(
                                                transactions = transactions,
                                                limitsMap = prefs.categoryBudgetLimits,
                                                timeZoneId = prefs.timeZoneId,
                                                locale = if (currentLang == AppLanguage.EN) java.util.Locale.ENGLISH else java.util.Locale("tr", "TR")
                                            )
                                        }
                                        SummaryScreen(
                                            viewModel = viewModel,
                                            prefs = prefs,
                                            transactions = transactions,
                                            debts = debts,
                                            accounts = accounts,
                                            reminders = reminders,
                                            hiddenBoxes = hiddenBoxes,
                                            familyMembers = familyMembers,
                                            isSignedIn = isSignedIn,
                                            budgetAlerts = summaryBudgetAlerts,
                                            onNavigateTab = navigateToTab,
                                            onOpenTrashArchive = { tabIdx ->
                                                lastSheetOrigin = Offset(0.5f, 0.45f)
                                                activeSheet = ActiveSheet.TrashArchive(tabIdx)
                                            },
                                            onOpenTrashPage = { embeddedTrashArchiveTab = 0 },
                                            onOpenArchivePage = { embeddedTrashArchiveTab = 1 }
                                        )
                                    }
                                    1 -> ExpenseDebtScreen(
                                        viewModel = viewModel,
                                        transactions = transactions,
                                        debts = debts,
                                        accounts = accounts,
                                        familyMembers = familyMembers,
                                        highlightedTxId = highlightTxId,
                                        onClearHighlight = { viewModel.clearHighlightedTransaction() },
                                        onOpenQuickAdd = { mode ->
                                            lastSheetOrigin = Offset(prefs.hubOffsetXRatio, prefs.hubOffsetYRatio)
                                            activeSheet = ActiveSheet.QuickAdd(mode)
                                        }
                                    )
                                    2 -> IncomeBudgetScreen(
                                        viewModel = viewModel,
                                        transactions = transactions,
                                        accounts = accounts,
                                        familyMembers = familyMembers,
                                        debts = debts,
                                        onOpenQuickAdd = { mode ->
                                            lastSheetOrigin = Offset(prefs.hubOffsetXRatio, prefs.hubOffsetYRatio)
                                            activeSheet = ActiveSheet.QuickAdd(mode)
                                        }
                                    )
                                    3 -> ReportAiScreen(
                                        viewModel = viewModel,
                                        transactions = transactions,
                                        debts = debts,
                                        accounts = accounts,
                                        familyMembers = familyMembers,
                                        chatMessages = chatMessages,
                                        streamingAiReply = streamingAiReply,
                                        isAiBusy = isAiBusy,
                                        aiAnomaly = aiAnomaly,
                                        onOpenAiChat = {
                                            lastSheetOrigin = Offset(prefs.hubOffsetXRatio, prefs.hubOffsetYRatio)
                                            activeSheet = ActiveSheet.AiChat
                                        },
                                        onOpenExport = {
                                            lastSheetOrigin = Offset(prefs.hubOffsetXRatio, prefs.hubOffsetYRatio)
                                            activeSheet = ActiveSheet.Export
                                        },
                                        onJumpToTransaction = { txId ->
                                            viewModel.jumpToTransaction(txId, openEdit = true)
                                            val targetType = aiAnomaly?.takeIf { it.transactionId == txId }?.targetType
                                                ?: aiAnomalyHistory.firstOrNull { it.transactionId == txId }?.targetType
                                            when (targetType) {
                                                "ACCOUNT" -> navigateToTab(2)
                                                "TX" -> {
                                                    val isIncome = transactions.firstOrNull { it.id == txId }?.kind == "INCOME"
                                                    navigateToTab(if (isIncome) 2 else 1)
                                                }
                                                else -> {
                                                    val isIncome = transactions.firstOrNull { it.id == txId }?.kind == "INCOME"
                                                    navigateToTab(if (isIncome) 2 else 1)
                                                }
                                            }
                                        }
                                    )
                                    else -> AccountSettingsScreen(
                                        viewModel = viewModel,
                                        userProfile = userProfile,
                                        accounts = accounts,
                                        transactions = transactions,
                                        debts = debts,
                                        salaryHistory = salaryHistory,
                                        quotes = quotes,
                                        prefs = prefs,
                                        isSignedIn = isSignedIn,
                                        userEmail = userEmail,
                                        userName = userName,
                                        onGoogleSignedIn = onGoogleSignedIn,
                                        onSignOut = onSignOut,
                                        onOpenTrashArchive = { tabIdx ->
                                            embeddedBugNotesOpen = false
                                            AppHaptics.tick(view)
                                            embeddedTrashArchiveTab = tabIdx
                                        },
                                        onOpenExport = {
                                            lastSheetOrigin = Offset(0.5f, 0.72f)
                                            activeSheet = ActiveSheet.Export
                                        },
                                        onOpenBugNotes = {
                                            AppHaptics.tick(view)
                                            openBugNotesScreen(strings.tabAccount, "")
                                        },
                                        onOpenRateAlerts = {
                                            AppHaptics.tick(view)
                                            fxRateAlertsInitialCode = null
                                            showFxRateAlertsSheet = true
                                        }
                                    )
                                }
                            }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Thin disappearing AI Anomaly notification toast with smooth slide/fade transition
        val activeAnomaly = aiAnomaly
        val showAnomalyPopup = activeAnomaly != null &&
            activeSheet !is ActiveSheet.AiChat &&
            dismissedPopupAnomalyId != activeAnomaly.transactionId
        AnimatedVisibility(
            visible = showAnomalyPopup,
            enter = fadeIn(tween(220, easing = AppMotion.CrispEasing)) +
                slideInVertically(tween(240, easing = AppMotion.CrispEasing)) { it / 2 } +
                scaleIn(initialScale = 0.96f, animationSpec = AppMotion.snappySpring()),
            exit = fadeOut(tween(180, easing = AppMotion.CrispEasing)) +
                slideOutVertically(tween(180, easing = AppMotion.CrispEasing)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 14.dp, end = 14.dp, bottom = 92.dp)
                .fillMaxWidth()
        ) {
            if (activeAnomaly != null) {
                val finding = activeAnomaly
                val violetAccent = Color(0xFF7C3AED)
                val isEn = LocalAppLanguage.current == AppLanguage.EN
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    border = BorderStroke(1.5.dp, violetAccent.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_anomaly_popup")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(violetAccent.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = violetAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isEn) "AI Check Alert" else "Yapay Zekâ Kontrol Bildirimi",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = violetAccent
                            )
                        }
                        Text(
                            text = finding.summaryLine.ifBlank { "${finding.title} • ${finding.reason}" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    AppHaptics.tap(view)
                                    viewModel.jumpToTransaction(finding.transactionId, openEdit = true)
                                    when (finding.targetType) {
                                        "ACCOUNT" -> navigateToTab(2)
                                        "TX" -> {
                                            val isIncome = transactions.firstOrNull { it.id == finding.transactionId }?.kind == "INCOME"
                                            navigateToTab(if (isIncome) 2 else 1)
                                        }
                                        else -> navigateToTab(1)
                                    }
                                    viewModel.markAnomalyAsValid(
                                        transactionId = finding.transactionId,
                                        silent = true,
                                        explicitFinding = finding
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = violetAccent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("ai_anomaly_edit_button")
                            ) {
                                Text(if (isEn) "Detail" else "Detay")
                            }
                            OutlinedButton(
                                onClick = {
                                    AppHaptics.tick(view)
                                    viewModel.markAnomalyAsValid(
                                        transactionId = finding.transactionId,
                                        explicitFinding = finding
                                    )
                                },
                                modifier = Modifier.testTag("ai_anomaly_correct_button")
                            ) {
                                Text(strings.correctButton)
                            }
                        }
                    }
                }
            }
        }

        // Single Master Draggable Radial Floating Hub Button
        FloatingRadialHub(
            xRatio = prefs.hubOffsetXRatio,
            yRatio = prefs.hubOffsetYRatio,
            masterIconKey = prefs.masterHubIconKey,
            masterColorHex = prefs.masterHubColorHex,
            buttonOrder = prefs.fabButtonOrder,
            buttonPrefs = prefs.buttonPrefs,
            powerSavingEnabled = prefs.powerSavingMode != PowerSavingMode.OFF,
            onSavePosition = { xr, yr -> viewModel.saveHubPosition(xr, yr) },
            onActionClicked = { actionId, origin ->
                lastSheetOrigin = origin
                activeSheet = when (actionId) {
                    FloatingActionId.QUICK_ADD -> ActiveSheet.QuickAdd(QuickAddMode.MENU)
                    FloatingActionId.AI_ASSISTANT -> ActiveSheet.AiChat
                    FloatingActionId.SEARCH -> ActiveSheet.Search
                    FloatingActionId.CALCULATOR -> ActiveSheet.Calculator
                    FloatingActionId.EXPORT -> ActiveSheet.Export
                    FloatingActionId.BUG_NOTE -> ActiveSheet.BugNotes
                }
            },
            onUpdateButtonPref = { id, pref -> viewModel.updateButtonPref(id, pref) },
            onUpdateMasterHub = { iconKey, colorHex ->
                viewModel.updateMasterHubIcon(iconKey)
                viewModel.setMasterHubColorHex(colorHex)
            },
            onUpdateButtonOrder = { order -> viewModel.setFabButtonOrder(order) }
        )

        if (!isWideScreen && !prefs.bottomBarPinned) {
            val dockItems = remember(tabs) {
                tabs.map { tab ->
                    BottomNavDockItem(
                        index = tab.index,
                        label = tab.label,
                        icon = tab.icon,
                        tag = tab.tag,
                        lightColor = tab.lightColor,
                        darkColor = tab.darkColor
                    )
                }
            }
            CollapsibleBottomNavDock(
                items = dockItems,
                selectedIndex = selectedTab,
                isDarkSurface = isDarkSurface,
                isEn = LocalAppLanguage.current == AppLanguage.EN,
                onSelectTab = navigateToTab,
                onPinToBar = {
                    AppHaptics.tick(view)
                    viewModel.updateBottomBarPinned(true)
                }
            )
        }

        // Origin-anchored expand/collapse sheets
        when (val sheet = activeSheet) {
            is ActiveSheet.QuickAdd -> QuickAddSheet(
                initialMode = sheet.mode,
                viewModel = viewModel,
                accounts = accounts,
                debts = debts,
                familyMembers = familyMembers,
                quotes = quotes,
                receiptScanState = receiptScanState,
                bugNoteCount = prefs.bugNotes.count { !it.archived },
                onOpenBugNotes = {
                    val curTabLabel = tabs.getOrNull(selectedTab)?.label.orEmpty()
                    openBugNotesScreen(curTabLabel, "")
                },
                expandOrigin = lastSheetOrigin,
                onDismiss = { activeSheet = null }
            )
            is ActiveSheet.AiChat -> AiAssistantSheet(
                viewModel = viewModel,
                messages = chatMessages,
                streamingReply = streamingAiReply,
                isBusy = isAiBusy,
                anomalyFinding = aiAnomaly,
                auditSummary = lastAppAuditSummary,
                isFromCache = lastAiFromCache,
                preferOfflineScan = preferOfflineScan,
                lastScanEngineLabel = lastScanEngineLabel,
                expandOrigin = lastSheetOrigin,
                onJumpToTransaction = { txId ->
                    viewModel.jumpToTransaction(txId, openEdit = true)
                    val targetType = aiAnomaly?.takeIf { it.transactionId == txId }?.targetType
                        ?: aiAnomalyHistory.firstOrNull { it.transactionId == txId }?.targetType
                    when (targetType) {
                        "ACCOUNT" -> navigateToTab(2)
                        "TX" -> {
                            val isIncome = transactions.firstOrNull { it.id == txId }?.kind == "INCOME"
                            navigateToTab(if (isIncome) 2 else 1)
                        }
                        else -> {
                            val isIncome = transactions.firstOrNull { it.id == txId }?.kind == "INCOME"
                            navigateToTab(if (isIncome) 2 else 1)
                        }
                    }
                },
                onOpenBugNotes = {
                    openBugNotesScreen(strings.tabReportAi, "")
                },
                onDismiss = { activeSheet = null }
            )
            is ActiveSheet.Search -> SearchSheet(
                viewModel = viewModel,
                transactions = transactions,
                debts = debts,
                accounts = accounts,
                searchHistory = prefs.searchHistory,
                favorites = prefs.favoriteQueries,
                expandOrigin = lastSheetOrigin,
                onQuickNavigateTab = navigateToTab,
                onOpenTransactionDetail = { txId -> searchDetailTxId = txId },
                onOpenDebtDetail = { debtId -> searchDetailDebtId = debtId },
                onOpenAccountEdit = { accId -> searchEditAccountId = accId },
                onOpenTrashArchive = { activeSheet = ActiveSheet.TrashArchive(0) },
                onDismiss = { activeSheet = null }
            )
            is ActiveSheet.Calculator -> CalculatorSheet(
                usdRate = viewModel.tryRateFor("USD"),
                eurRate = viewModel.tryRateFor("EUR"),
                gramGoldRate = viewModel.tryRateFor("GRAM_ALTIN"),
                expandOrigin = lastSheetOrigin,
                onDismiss = { activeSheet = null }
            )
            is ActiveSheet.Export -> ExportSheet(
                transactions = transactions,
                debts = debts,
                accounts = accounts,
                storageTreeUri = prefs.storageTreeUri,
                expandOrigin = lastSheetOrigin,
                onMessage = { viewModel.showMessage(it) },
                onDismiss = { activeSheet = null }
            )
            is ActiveSheet.TrashArchive -> TrashAndArchiveSheet(
                viewModel = viewModel,
                transactions = transactions,
                debts = debts,
                accounts = accounts,
                initialTab = sheet.initialTab,
                expandOrigin = lastSheetOrigin,
                onDismiss = { activeSheet = null }
            )
            is ActiveSheet.BugNotes -> BugNotesSheet(
                bugNotes = prefs.bugNotes,
                expandOrigin = lastSheetOrigin,
                onAddNote = { text, screen -> viewModel.addBugNote(text = text, screenName = screen) },
                onRemoveNote = { viewModel.removeBugNote(it) },
                onToggleArchiveNote = { id, archived -> viewModel.setBugNoteArchived(id, archived) },
                onClearNotes = { viewModel.clearBugNotes() },
                onShowMessage = { viewModel.showMessage(it) },
                onDismiss = { activeSheet = null }
            )
            null -> Unit
        }

        // Global Transaction / Debt / Account Details & Editors opened from Search / AI Anomaly / Notifications
        val activeDetailTx = searchDetailTxId?.let { txId ->
            transactions.firstOrNull { it.id == txId && !it.deleted }
        }
        activeDetailTx?.let { tx ->
            TransactionDetailDialog(
                tx = tx,
                accounts = accounts,
                timeZoneId = prefs.timeZoneId,
                onDismiss = { searchDetailTxId = null },
                onEdit = {
                    searchDetailTxId = null
                    searchEditTxId = tx.id
                },
                onArchive = {
                    viewModel.archiveTransaction(tx.id)
                    searchDetailTxId = null
                },
                onTrash = {
                    viewModel.trashTransaction(tx.id)
                    searchDetailTxId = null
                },
                onToggleHide = {
                    viewModel.toggleHideTransaction(tx) {
                        pendingDetailSecurityAction = { viewModel.forceUnhideTransaction(tx.id) }
                    }
                },
                familyMembers = familyMembers,
                onUpdateLineItems = { updatedItems ->
                    viewModel.updateTransactionLineItems(tx, updatedItems)
                },
                onEndContract = {
                    viewModel.endBillContract(listOf(tx))
                    searchDetailTxId = null
                }
            )
        }

        val activeDetailDebt = searchDetailDebtId?.let { dId ->
            debts.firstOrNull { it.id == dId && !it.deleted }
        }
        activeDetailDebt?.let { debt ->
            DebtDetailDialog(
                debt = debt,
                liveQuote = viewModel.quoteFor(debt.currency),
                timeZoneId = prefs.timeZoneId,
                accounts = accounts,
                transactions = transactions,
                onDismiss = { searchDetailDebtId = null },
                onEdit = {
                    searchDetailDebtId = null
                    searchEditDebtId = debt.id
                },
                onArchive = {
                    viewModel.archiveDebt(debt.id)
                    searchDetailDebtId = null
                },
                onTrash = {
                    viewModel.trashDebt(debt.id)
                    searchDetailDebtId = null
                },
                onPayWithAccount = { sourceAccountId, amount ->
                    viewModel.payDebtWithAccount(debt, sourceAccountId, amount)
                    searchDetailDebtId = null
                }
            )
        }

        val effectiveEditTxId = searchEditTxId ?: openEditTxId
        effectiveEditTxId?.let { txId ->
            val targetTx = transactions.firstOrNull { it.id == txId }
            if (targetTx != null) {
                TransactionEditorDialog(
                    tx = targetTx,
                    accounts = accounts,
                    familyMembers = familyMembers,
                    customCategories = prefs.customCategories,
                    onAddCustomCategory = { viewModel.addCustomCategory(it) },
                    onSave = { updated ->
                        viewModel.saveTransaction(updated)
                        searchEditTxId = null
                        viewModel.clearOpenEditTransaction()
                    },
                    onCreateNewTx = { newTx ->
                        viewModel.saveTransaction(newTx)
                    },
                    onDismiss = {
                        searchEditTxId = null
                        viewModel.clearOpenEditTransaction()
                    }
                )
            }
        }

        val effectiveEditDebtId = searchEditDebtId ?: openEditDebtId
        effectiveEditDebtId?.let { debtId ->
            val targetDebt = debts.firstOrNull { it.id == debtId }
            if (targetDebt != null) {
                DebtEditorDialog(
                    debt = targetDebt,
                    accounts = accounts,
                    familyMembers = familyMembers,
                    onSave = { updated ->
                        viewModel.saveDebt(updated)
                        searchEditDebtId = null
                        viewModel.clearOpenEditDebt()
                    },
                    onDismiss = {
                        searchEditDebtId = null
                        viewModel.clearOpenEditDebt()
                    }
                )
            }
        }

        val activeDetailAccount = searchDetailAccountId?.let { accId ->
            accounts.firstOrNull { it.id == accId && !it.deleted }
        }
        activeDetailAccount?.let { acc ->
            BankAccountStatementDialog(
                acc = acc,
                transactions = transactions,
                debts = debts,
                onEditAccount = {
                    searchDetailAccountId = null
                    searchEditAccountId = acc.id
                },
                onToggleDisabled = { disabled ->
                    if (disabled && viewModel.activeInstructionsForAccount(acc.id).isNotEmpty()) {
                        searchDetailAccountId = null
                        pendingCloseAccountReassign = acc to "DISABLE"
                    } else {
                        viewModel.setAccountDisabled(acc.id, disabled)
                        searchDetailAccountId = null
                    }
                },
                onArchiveAccount = {
                    if (viewModel.activeInstructionsForAccount(acc.id).isNotEmpty()) {
                        searchDetailAccountId = null
                        pendingCloseAccountReassign = acc to "ARCHIVE"
                    } else {
                        viewModel.archiveAccount(acc.id, true)
                        searchDetailAccountId = null
                    }
                },
                onDeleteAccount = {
                    if (viewModel.activeInstructionsForAccount(acc.id).isNotEmpty()) {
                        searchDetailAccountId = null
                        pendingCloseAccountReassign = acc to "TRASH"
                    } else {
                        viewModel.trashAccount(acc.id, true)
                        searchDetailAccountId = null
                    }
                },
                onSelectTransaction = { tx ->
                    searchDetailAccountId = null
                    searchDetailTxId = tx.id
                },
                onEditTransaction = { tx ->
                    searchDetailAccountId = null
                    searchEditTxId = tx.id
                },
                onDeleteTransaction = { tx ->
                    viewModel.trashTransaction(tx.id, true)
                },
                onSelectLoanDebt = { debt ->
                    searchDetailAccountId = null
                    searchDetailDebtId = debt.id
                },
                timeZoneId = prefs.timeZoneId,
                virtualCards = prefs.virtualCards,
                onSaveVirtualCard = { viewModel.saveVirtualCard(it) },
                onRemoveVirtualCard = { viewModel.removeVirtualCard(it) },
                onSyncDebtToCurrentCycle = {
                    viewModel.recalculateCardDebtToCurrentCycle(acc.id)
                },
                allAccounts = accounts.filter { !it.deleted && !it.archived },
                onPayDebt = { sourceAccountId, amount, payFull ->
                    viewModel.payCardOrAccountDebt(
                        targetAccountId = acc.id,
                        sourceAccountId = sourceAccountId,
                        amountInTargetCurrency = amount,
                        payFull = payFull
                    )
                },
                onDismiss = { searchDetailAccountId = null }
            )
        }

        pendingCloseAccountReassign?.let { (closingAcc, closeAction) ->
            ReassignAccountInstructionsDialog(
                closingAccount = closingAcc,
                activeInstructions = viewModel.activeInstructionsForAccount(closingAcc.id),
                candidateAccounts = accounts,
                closeAction = closeAction,
                onConfirm = { newAccountId, endContracts ->
                    viewModel.reassignInstructionsAndCloseAccount(
                        accountId = closingAcc.id,
                        closeAction = closeAction,
                        newAccountId = newAccountId,
                        endContracts = endContracts
                    )
                    pendingCloseAccountReassign = null
                },
                onDismiss = { pendingCloseAccountReassign = null }
            )
        }

        val effectiveEditAccountId = searchEditAccountId ?: openEditAccountId
        effectiveEditAccountId?.let { accId ->
            val targetAcc = accounts.firstOrNull { it.id == accId }
            if (targetAcc != null) {
                BankAccountEditorDialog(
                    existingAccount = targetAcc,
                    onSave = { updated ->
                        viewModel.saveAccount(updated)
                        searchEditAccountId = null
                        viewModel.clearOpenEditAccount()
                    },
                    onDismiss = {
                        searchEditAccountId = null
                        viewModel.clearOpenEditAccount()
                    }
                )
            }
        }

        pendingDetailSecurityAction?.let { action ->
            SecurityVerifyDialog(
                hasPin = prefs.hasPin,
                biometricEnabled = prefs.biometricEnabled,
                verifyPin = { viewModel.verifyPin(it) },
                onVerified = {
                    action()
                    pendingDetailSecurityAction = null
                },
                onDismiss = { pendingDetailSecurityAction = null }
            )
        }

        payingReminderTarget?.let { rem ->
            ReminderPaymentDialog(
                reminder = rem,
                accounts = accounts,
                debts = debts,
                onDismiss = { payingReminderTarget = null },
                onConfirmPay = { sourceAccountId, paidAmount ->
                    viewModel.payReminderWithSelection(rem, sourceAccountId, paidAmount)
                    payingReminderTarget = null
                }
            )
        }

        installmentPickerTarget?.let { (rem, debt) ->
            LoanInstallmentPickerDialog(
                debt = debt,
                accounts = accounts,
                onDismiss = { installmentPickerTarget = null },
                onConfirm = { count, sourceAccountId ->
                    viewModel.payLoanInstallments(
                        debt = debt,
                        installmentsToPay = count,
                        sourceAccountId = sourceAccountId,
                        reminderId = rem.id
                    )
                    installmentPickerTarget = null
                }
            )
        }

        pendingRentRaiseTx?.let { rentTx ->
            RentRaisePromptDialog(
                tx = rentTx,
                onDismiss = { viewModel.dismissRentRaisePrompt(rentTx.id) },
                onApply = { newAmount -> viewModel.applyRentRaise(rentTx.id, newAmount) }
            )
        }

        bannerVariableBillTarget?.let { target ->
            var amountStr by remember(target.id) { mutableStateOf("") }
            val numberTransformation = rememberTurkishNumberVisualTransformation()
            val isEn = LocalAppLanguage.current == AppLanguage.EN
            AlertDialog(
                onDismissRequest = { bannerVariableBillTarget = null },
                title = { Text(target.title) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (isEn) "Enter the bill amount for this period:" else "Bu döneme ait fatura tutarını girin:")
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = sanitizeDecimalInput(it) },
                            label = { Text(if (isEn) "Amount (TRY)" else "Tutar (TL)") },
                            visualTransformation = numberTransformation,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val v = parseLocalizedDouble(amountStr) ?: 0.0
                        if (v > 0) {
                            viewModel.updateVariableBillFromReminder(target, v)
                            bannerVariableBillTarget = null
                        }
                    }) { Text(strings.save) }
                },
                dismissButton = {
                    TextButton(onClick = { bannerVariableBillTarget = null }) { Text(strings.cancel) }
                }
            )
        }

        // True dynamic overlay banner floating strictly above all screens without pushing content down
        val topOverlayOffsetDp = with(density) { topBarHeightPx.toDp() }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .zIndex(50f)
                .then(
                    if (topBarHeightPx > 0) Modifier.padding(top = topOverlayOffsetDp)
                    else Modifier.statusBarsPadding().padding(top = 56.dp)
                )
        ) {
            FloatingNotificationBanner(
                activeBanner = activeBanner,
                debts = debts,
                timeZoneId = prefs.timeZoneId,
                use24h = prefs.use24HourFormat,
                defaultSnoozeHours = prefs.snoozeReminderHours,
                onRefreshRates = { viewModel.refreshMarketRates() },
                onConfirmSalary = { viewModel.confirmSalaryPaid(it) },
                onConfirmAutoTransfer = { viewModel.confirmAutoTransfer(it) },
                onMarkPaymentPaid = { rem -> payingReminderTarget = rem },
                onPayOneInstallment = { rem, debt ->
                    viewModel.payLoanInstallments(
                        debt = debt,
                        installmentsToPay = 1,
                        sourceAccountId = debt.autoPayAccountId,
                        reminderId = rem.id
                    )
                },
                onPayMoreInstallments = { rem, debt ->
                    installmentPickerTarget = rem to debt
                },
                onSnoozeWithHours = { rem, hrs -> viewModel.snoozeReminder(rem, hrs) },
                onSwipeUpToBell = { banner -> viewModel.snoozeReminder(banner, prefs.snoozeReminderHours) },
                onEditReminder = { rem ->
                    viewModel.editFromReminder(
                        reminder = rem,
                        onNavigateTab = navigateToTab,
                        onOpenBugNotes = { openBugNotesScreen(strings.tabReportAi, "") }
                    )
                },
                onResolveReminder = { viewModel.resolveReminder(it.id) },
                onOpenBudgetLimits = { navigateToTab(2) },
                onOpenRateAlerts = { code ->
                    AppHaptics.tick(view)
                    fxRateAlertsInitialCode = code
                    showFxRateAlertsSheet = true
                },
                onOpenBugNotes = {
                    AppHaptics.tick(view)
                    openBugNotesScreen(strings.tabReportAi, "")
                },
                onOpenSettings = {
                    AppHaptics.tick(view)
                    navigateToTab(4)
                },
                onOpenDetail = { rem ->
                    val rid = rem.relatedId
                    when {
                        !rid.isNullOrBlank() && rid.startsWith(LocalFinanceAnalyzer.UNASSIGNED_ACCOUNT_REMINDER_PREFIX) -> {
                            val unassigned = LocalFinanceAnalyzer.detectUnassignedAccountTransactions(
                                transactions = transactions,
                                accounts = accounts,
                                virtualCards = prefs.virtualCards
                            )
                            val target = unassigned.firstOrNull()
                            if (target != null) searchDetailTxId = target.id
                            else viewModel.editFromReminder(rem, navigateToTab) { openBugNotesScreen(strings.tabReportAi, "") }
                        }
                        !rid.isNullOrBlank() && debts.any { it.id == rid && !it.deleted } -> searchDetailDebtId = rid
                        !rid.isNullOrBlank() && transactions.any { it.id == rid && !it.deleted } -> searchDetailTxId = rid
                        !rid.isNullOrBlank() && accounts.any { it.id == rid && !it.deleted } -> searchDetailAccountId = rid
                        rem.reminderType == ReminderType.RATE_STALE.name -> viewModel.refreshMarketRates()
                        else -> viewModel.editFromReminder(
                            reminder = rem,
                            onNavigateTab = navigateToTab,
                            onOpenBugNotes = { openBugNotesScreen(strings.tabReportAi, "") }
                        )
                    }
                },
                onEnterVariableBill = { rem -> bannerVariableBillTarget = rem },
                onPayVariableBill = { rem, amt -> viewModel.updateVariableBillFromReminder(rem, amt, markPaid = true) },
                onPauseTimer = { viewModel.pauseBannerTimer() },
                onResumeTimer = { viewModel.resumeBannerTimer() },
                onDismiss = { viewModel.dismissBanner() }
            )
        }

        // Automatic Update Available Prompt
        availableUpdateRelease?.let { release ->
            com.example.ui.screens.AppUpdateAvailableDialog(
                release = release,
                currentVersionName = com.example.BuildConfig.VERSION_NAME,
                onDismiss = { availableUpdateRelease = null },
                onShowMessage = { msg -> viewModel.showMessage(msg) }
            )
        }

        if (showFxRateAlertsSheet) {
            com.example.ui.sheets.FxRateAlertsSheet(
                quotes = quotes,
                alerts = prefs.fxRateAlerts,
                initialCode = fxRateAlertsInitialCode,
                isRefreshing = isRefreshingRates,
                onRefreshRates = { viewModel.refreshMarketRates() },
                onSaveAlert = { alert -> viewModel.saveFxRateAlert(alert) },
                onToggleAlert = { id, enabled -> viewModel.toggleFxRateAlert(id, enabled) },
                onRearmAlert = { id -> viewModel.rearmFxRateAlert(id) },
                onDeleteAlert = { id -> viewModel.deleteFxRateAlert(id) },
                onDismiss = { showFxRateAlertsSheet = false }
            )
        }

        // Full-Screen App Lock Overlay
        if (isAppLocked && (prefs.hasPin || prefs.biometricEnabled)) {
            FullScreenAppLockOverlay(
                hasPin = prefs.hasPin,
                biometricEnabled = prefs.biometricEnabled,
                verifyPin = { viewModel.verifyPin(it) },
                onUnlocked = { viewModel.unlockAfterAuth() }
            )
        }
    }
}
