package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiAnomalyFinding
import com.example.data.AiAppAuditItem
import com.example.data.AiAppAuditSummary
import com.example.data.AiFinanceRepository
import com.example.data.AppPreferencesState
import com.example.data.ExportManager
import com.example.data.FinanceRepository
import com.example.data.FloatingButtonPref
import com.example.data.LocalDocumentOcrParser
import com.example.data.LocalFinanceAnalyzer
import com.example.data.MarketRateService
import com.example.data.MarketRateSource
import com.example.data.PreferencesRepository
import com.example.data.StatementScannerHelper
import com.example.data.SummaryBoxTimeSelection
import com.example.data.SummaryTimeFilter
import com.example.model.BankAccount
import com.example.model.ChatMessage
import com.example.model.CustomCategory
import com.example.model.DebtRecord
import com.example.model.ExportFormat
import com.example.model.ExportScope
import com.example.model.FamilyMember
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.FloatingActionId
import com.example.model.FxAlertDirection
import com.example.model.FxRateAlert
import com.example.model.FxRateAlertEvaluator
import com.example.model.MarketQuote
import com.example.model.ParsedLoanPlanResult
import com.example.model.ParsedReceiptResult
import com.example.model.ParsedSalaryImportEntry
import com.example.model.PayrollCalculator
import com.example.model.PowerSavingMode
import com.example.model.ReminderItem
import com.example.model.ReminderType
import com.example.notifications.FxRateAlertNotifier
import com.example.notifications.FxRateAlertScheduler
import com.example.model.SalaryExportRow
import com.example.model.SalaryHistoryEntry
import com.example.model.SmartReminderSuggestion
import com.example.model.TxKind
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VirtualCardInfo
import com.example.model.calculateCurrentCardCycleDebt
import com.example.model.currentCycleStartEpoch
import com.example.model.shouldTxAffectAccountBalance
import com.example.notifications.DebtReminderScheduler
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.ThemeMode
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID

private const val TAG = "FinanceViewModel"
private const val STOP_TIMEOUT_MS = 5000L

enum class ReceiptBatchKind { IMAGE, PDF, HTML }

data class BatchReceiptItem(
    val id: String,
    val sourceName: String,
    val result: ParsedReceiptResult,
    val selected: Boolean = !result.isDuplicate,
    val assignedAccountId: String? = null,
    val assignedFamilyMember: String? = null
)

sealed interface ReceiptScanUiState {
    data object Idle : ReceiptScanUiState
    data class Scanning(
        val current: Int = 1,
        val total: Int = 1,
        val currentLabel: String = ""
    ) : ReceiptScanUiState
    data class Success(val result: ParsedReceiptResult) : ReceiptScanUiState
    data class BatchSuccess(
        val items: List<BatchReceiptItem>,
        val failedCount: Int = 0
    ) : ReceiptScanUiState
    data class Error(val message: String) : ReceiptScanUiState
}

sealed interface LoanPlanScanUiState {
    data object Idle : LoanPlanScanUiState
    data class Scanning(val label: String = "") : LoanPlanScanUiState
    data class Success(val plan: ParsedLoanPlanResult, val sourceName: String) : LoanPlanScanUiState
    data class Error(val message: String) : LoanPlanScanUiState
}

sealed interface SalaryImportUiState {
    data object Idle : SalaryImportUiState
    data class Scanning(val label: String = "") : SalaryImportUiState
    data class Saving(val count: Int) : SalaryImportUiState
    data class Success(val entries: List<ParsedSalaryImportEntry>, val sourceName: String) : SalaryImportUiState
    data class Error(val message: String) : SalaryImportUiState
}

data class UndoActionState(
    val itemId: String,
    val itemType: String, // "TX", "DEBT", "ACCOUNT"
    val actionType: String, // "TRASH", "ARCHIVE"
    val message: String
)

class FinanceViewModel(
    private val financeRepo: FinanceRepository,
    private val prefsRepo: PreferencesRepository,
    private val marketService: MarketRateService,
    private val aiRepo: AiFinanceRepository,
    val currentUserId: String,
    private val initialEmail: String,
    private val initialDisplayName: String,
    private val appContext: Context? = null
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(errorLabel: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, errorLabel, root)
                emit(UiState.Error(root.localizedMessage ?: errorLabel))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val prefsState: StateFlow<AppPreferencesState> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferencesState())

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        financeRepo.observeUserProfile(currentUserId).toUiStateFlow("Profil yüklenemedi")

    val accountsState: StateFlow<UiState<List<BankAccount>>> =
        financeRepo.observeAccounts(currentUserId).toUiStateFlow("Hesaplar yüklenemedi")

    val transactionsState: StateFlow<UiState<List<FinanceTransaction>>> =
        financeRepo.observeTransactions(currentUserId).toUiStateFlow("İşlemler yüklenemedi")

    val debtsState: StateFlow<UiState<List<DebtRecord>>> =
        financeRepo.observeDebts(currentUserId).toUiStateFlow("Borçlar yüklenemedi")

    val remindersState: StateFlow<UiState<List<ReminderItem>>> =
        financeRepo.observeReminders(currentUserId).toUiStateFlow("Hatırlatıcılar yüklenemedi")

    val salaryHistoryState: StateFlow<UiState<List<SalaryHistoryEntry>>> =
        financeRepo.observeSalaryHistory(currentUserId).toUiStateFlow("Maaş geçmişi yüklenemedi")

    val familyMembersState: StateFlow<UiState<List<FamilyMember>>> =
        financeRepo.observeFamilyMembers(currentUserId).toUiStateFlow("Aile kişileri yüklenemedi")

    private val _quotes = MutableStateFlow(marketService.defaultQuotes())
    val quotes: StateFlow<List<MarketQuote>> = _quotes.asStateFlow()

    private val _isRefreshingRates = MutableStateFlow(false)
    val isRefreshingRates: StateFlow<Boolean> = _isRefreshingRates.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Ephemeral notification banner that auto-dismisses after 10s if untouched
    private val _activeBanner = MutableStateFlow<ReminderItem?>(null)
    val activeBanner: StateFlow<ReminderItem?> = _activeBanner.asStateFlow()
    private var bannerJob: Job? = null
    private val surfacedBannerIds = mutableSetOf<String>()
    private var staleRateSnoozedUntilEpoch: Long = 0L

    // AI Anomaly banner & unresolved history list (kept visible in Notifications until acted on)
    private val _aiAnomaly = MutableStateFlow<AiAnomalyFinding?>(null)
    val aiAnomaly: StateFlow<AiAnomalyFinding?> = _aiAnomaly.asStateFlow()
    private val _aiAnomalyHistory = MutableStateFlow<List<AiAnomalyFinding>>(emptyList())
    val aiAnomalyHistory: StateFlow<List<AiAnomalyFinding>> = _aiAnomalyHistory.asStateFlow()

    // Transient auto-lock bypass while an external Camera / Photo Picker / Document Picker is active
    @Volatile private var suppressAutoLockUntilEpoch: Long = 0L
    fun beginExternalActivity(timeoutMs: Long = 120_000L) {
        suppressAutoLockUntilEpoch = System.currentTimeMillis() + timeoutMs
    }
    fun endExternalActivity() {
        suppressAutoLockUntilEpoch = 0L
    }
    fun isAutoLockSuppressed(): Boolean = System.currentTimeMillis() < suppressAutoLockUntilEpoch

    private fun anomalySignatureForTx(tx: FinanceTransaction): String =
        LocalFinanceAnalyzer.anomalySignatureForTx(tx)

    private fun anomalySignatureForFinding(finding: AiAnomalyFinding): String =
        LocalFinanceAnalyzer.anomalySignatureForFinding(finding)

    private fun isAnomalyDismissed(targetId: String): Boolean {
        if (targetId.isBlank()) return false
        return targetId in dismissedAnomalyTargetIds || targetId in prefsState.value.dismissedAnomalyIds
    }

    private fun isTxAnomalyDismissed(tx: FinanceTransaction): Boolean {
        if (tx.aiFlagged) return true
        return isAnomalyDismissed(tx.id) || isAnomalyDismissed(anomalySignatureForTx(tx))
    }

    private fun isFindingDismissed(finding: AiAnomalyFinding): Boolean {
        if (isAnomalyDismissed(finding.transactionId)) return true
        if (isAnomalyDismissed(anomalySignatureForFinding(finding))) return true
        if (finding.targetType == "TX") {
            val tx = (transactionsState.value as? UiState.Success)?.data
                ?.firstOrNull { it.id == finding.transactionId }
            if (tx != null && isTxAnomalyDismissed(tx)) return true
        }
        return false
    }

    private fun recordAiAnomaly(finding: AiAnomalyFinding) {
        if (isFindingDismissed(finding)) return
        _aiAnomaly.value = finding
        _aiAnomalyHistory.value = (listOf(finding) + _aiAnomalyHistory.value.filterNot { it.transactionId == finding.transactionId }).take(25)
    }

    // AI Chat state
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = "welcome",
                isUser = false,
                text = "Merhaba! Ben Cebimde Hesap Yapay Zekâ asistanınım. Harcamalarını, borçlarını, KDV yükünü ve bütçe planını analiz edip sana özel öneriler sunabilirim."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()
    private var chatHistoryHydrated = false

    private val _lastStandingOrderMatch = MutableStateFlow<com.example.model.StandingOrderMatch?>(null)
    val lastStandingOrderMatch: StateFlow<com.example.model.StandingOrderMatch?> = _lastStandingOrderMatch.asStateFlow()

    private val _streamingAiReply = MutableStateFlow<String?>(null)
    val streamingAiReply: StateFlow<String?> = _streamingAiReply.asStateFlow()

    private val _isAiBusy = MutableStateFlow(false)
    val isAiBusy: StateFlow<Boolean> = _isAiBusy.asStateFlow()

    private val _lastAppAuditSummary = MutableStateFlow<AiAppAuditSummary?>(null)
    val lastAppAuditSummary: StateFlow<AiAppAuditSummary?> = _lastAppAuditSummary.asStateFlow()

    val lastAiFromCache: StateFlow<Boolean> = aiRepo.lastResponseFromCache

    private val _preferOfflineScan = MutableStateFlow(false)
    val preferOfflineScan: StateFlow<Boolean> = _preferOfflineScan.asStateFlow()

    private val _lastScanEngineLabel = MutableStateFlow<String?>(null)
    val lastScanEngineLabel: StateFlow<String?> = _lastScanEngineLabel.asStateFlow()

    private val _lastReceiptScanEngine = MutableStateFlow<String?>(null)
    val lastReceiptScanEngine: StateFlow<String?> = _lastReceiptScanEngine.asStateFlow()

    fun setPreferOfflineScan(offline: Boolean) {
        _preferOfflineScan.value = offline
        showMessage(
            if (offline) {
                "Tarama modu: Çevrimdışı Yerel Analiz (Limitsiz)"
            } else {
                "Tarama modu: Otomatik (Online Gemini + Offline Yedek)"
            }
        )
    }

    private fun isOnlineAvailable(): Boolean =
        appContext?.let { LocalFinanceAnalyzer.isNetworkAvailable(it) } ?: true

    private fun shouldUseOfflineScan(): Boolean =
        _preferOfflineScan.value || !isOnlineAvailable()

    // Receipt scanner state
    private val _receiptScanState = MutableStateFlow<ReceiptScanUiState>(ReceiptScanUiState.Idle)
    val receiptScanState: StateFlow<ReceiptScanUiState> = _receiptScanState.asStateFlow()
    private var receiptScanJob: kotlinx.coroutines.Job? = null

    // Loan payment plan scanner state
    private val _loanPlanScanState = MutableStateFlow<LoanPlanScanUiState>(LoanPlanScanUiState.Idle)
    val loanPlanScanState: StateFlow<LoanPlanScanUiState> = _loanPlanScanState.asStateFlow()
    private var loanPlanScanJob: kotlinx.coroutines.Job? = null

    // Salary & raise table import state
    private val _salaryImportState = MutableStateFlow<SalaryImportUiState>(SalaryImportUiState.Idle)
    val salaryImportState: StateFlow<SalaryImportUiState> = _salaryImportState.asStateFlow()
    private var salaryImportJob: kotlinx.coroutines.Job? = null

    // AI smart recurring / auto-bill reminder suggestions
    private val _smartReminderSuggestions = MutableStateFlow<List<SmartReminderSuggestion>>(emptyList())
    val smartReminderSuggestions: StateFlow<List<SmartReminderSuggestion>> = _smartReminderSuggestions.asStateFlow()
    private val dismissedSmartReminderIds = mutableSetOf<String>()

    // Privacy & Security
    private val _hiddenBoxes = MutableStateFlow<Set<String>>(emptySet())
    val hiddenBoxes: StateFlow<Set<String>> = _hiddenBoxes.asStateFlow()
    private var hiddenBoxSeq = 0
    private val pendingHiddenBoxes = mutableMapOf<String, Pair<Int, Boolean>>()

    private val _isSensitiveUnlocked = MutableStateFlow(true)
    val isSensitiveUnlocked: StateFlow<Boolean> = _isSensitiveUnlocked.asStateFlow()

    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _isPrefsLoaded = MutableStateFlow(false)
    val isPrefsLoaded: StateFlow<Boolean> = _isPrefsLoaded.asStateFlow()
    private var startupLockEvaluated = false

    // Navigation & global search filter jump
    private val _highlightTransactionId = MutableStateFlow<String?>(null)
    val highlightTransactionId: StateFlow<String?> = _highlightTransactionId.asStateFlow()

    private val _openEditTransactionId = MutableStateFlow<String?>(null)
    val openEditTransactionId: StateFlow<String?> = _openEditTransactionId.asStateFlow()

    private val _openEditDebtId = MutableStateFlow<String?>(null)
    val openEditDebtId: StateFlow<String?> = _openEditDebtId.asStateFlow()

    private val _openEditAccountId = MutableStateFlow<String?>(null)
    val openEditAccountId: StateFlow<String?> = _openEditAccountId.asStateFlow()

    private val _undoAction = MutableStateFlow<UndoActionState?>(null)
    val undoAction: StateFlow<UndoActionState?> = _undoAction.asStateFlow()

    private val _pendingRentRaiseTx = MutableStateFlow<FinanceTransaction?>(null)
    val pendingRentRaiseTx: StateFlow<FinanceTransaction?> = _pendingRentRaiseTx.asStateFlow()
    private val dismissedRentRaiseIds = mutableSetOf<String>()

    private val _statementScanBusy = MutableStateFlow(false)
    val statementScanBusy: StateFlow<Boolean> = _statementScanBusy.asStateFlow()

    private val _isCloudSyncBusy = MutableStateFlow(false)
    val isCloudSyncBusy: StateFlow<Boolean> = _isCloudSyncBusy.asStateFlow()

    private val _startupSyncReady = MutableStateFlow(currentUserId.isBlank())
    @Volatile private var cloudPrefsHydrated = false
    @Volatile private var lastSyncedCloudPrefsJson: String? = null
    private var cloudPrefsUploadJob: Job? = null
    private var lastAutoAnomalyScanHash: Int = 0
    private var lastAutoAnomalyScanMs: Long = System.currentTimeMillis()
    private var lastUnassignedAlertSig: String = ""
    private val dismissedAnomalyTargetIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val pendingReviewedTxIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    init {
        viewModelScope.launch {
            financeRepo.ensureUserProfile(initialDisplayName, initialEmail)
            if (currentUserId.isNotBlank()) {
                financeRepo.syncLocalToCloudIfCloudEmpty(initialDisplayName, initialEmail)
                // Hydrate preferences (pins, locks, ordering, customizations, bug notes, budget limits, etc.)
                // BEFORE enabling local->cloud uploads so a fresh reinstall NEVER overwrites cloud data.
                financeRepo.fetchCloudPrefsJson(currentUserId)
                    .onSuccess { remoteJson ->
                        if (remoteJson != null) {
                            lastSyncedCloudPrefsJson = remoteJson
                            val localJson = prefsRepo.exportCloudBackupJson()
                            if (remoteJson != localJson) {
                                prefsRepo.applyCloudBackupJson(remoteJson, currentUserId)
                            } else {
                                prefsRepo.setLastSyncedCloudUid(currentUserId)
                            }
                            cloudPrefsHydrated = true
                        } else {
                            val previousUid = prefsRepo.getLastSyncedCloudUid()
                            if (previousUid.isNotBlank() && previousUid != currentUserId) {
                                // Different Google account with no cloud backup yet: avoid leaking previous user's prefs
                                prefsRepo.resetSyncedPrefsForNewUser(currentUserId)
                            } else {
                                prefsRepo.setLastSyncedCloudUid(currentUserId)
                            }
                            val localJson = prefsRepo.exportCloudBackupJson()
                            financeRepo.saveCloudPrefsJson(currentUserId, localJson).onSuccess {
                                lastSyncedCloudPrefsJson = localJson
                                cloudPrefsHydrated = true
                            }
                        }
                    }
                    .onFailure { err ->
                        Log.w(TAG, "Cloud prefs initial fetch failed", err)
                    }
            }
            _startupSyncReady.value = true
        }
        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                financeRepo.observeCloudPrefsJson(currentUserId)
                    .catch { error ->
                        if (error is CancellationException) throw error
                        Log.w(TAG, "Cloud prefs stream error", error)
                    }
                    .collect { remoteJson ->
                        if (remoteJson != null && remoteJson != lastSyncedCloudPrefsJson) {
                            lastSyncedCloudPrefsJson = remoteJson
                            val localJson = prefsRepo.exportCloudBackupJson()
                            if (remoteJson != localJson) {
                                prefsRepo.applyCloudBackupJson(remoteJson, currentUserId)
                            }
                            cloudPrefsHydrated = true
                        }
                    }
            }
            viewModelScope.launch {
                prefsRepo.cloudBackupJsonFlow.collect { localJson ->
                    if (!cloudPrefsHydrated || localJson == lastSyncedCloudPrefsJson) return@collect
                    cloudPrefsUploadJob?.cancel()
                    cloudPrefsUploadJob = viewModelScope.launch {
                        delay(250L)
                        if (!cloudPrefsHydrated || localJson == lastSyncedCloudPrefsJson) return@launch
                        financeRepo.saveCloudPrefsJson(currentUserId, localJson).onSuccess {
                            lastSyncedCloudPrefsJson = localJson
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                if (!startupLockEvaluated) {
                    startupLockEvaluated = true
                    if ((prefs.hasPin || prefs.biometricEnabled) &&
                        (prefs.autoLockSeconds >= 0 || prefs.biometricEnabled)
                    ) {
                        _isSensitiveUnlocked.value = false
                        _isAppLocked.value = true
                    }
                    _isPrefsLoaded.value = true
                }
                val mergedHiddenBoxes = prefs.hiddenBoxes.toMutableSet()
                pendingHiddenBoxes.forEach { (key, pair) ->
                    if (pair.second) mergedHiddenBoxes.add(key) else mergedHiddenBoxes.remove(key)
                }
                _hiddenBoxes.value = mergedHiddenBoxes
                if (!chatHistoryHydrated) {
                    chatHistoryHydrated = true
                    if (prefs.aiChatHistory.isNotEmpty() && _chatMessages.value.size <= 1) {
                        val saved = prefs.aiChatHistory
                        _chatMessages.value = if (saved.firstOrNull()?.id == "welcome") {
                            saved
                        } else {
                            listOf(_chatMessages.value.first()) + saved
                        }
                    }
                }
                if (prefs.cachedRatesJson.isNotBlank()) {
                    _quotes.value = marketService.parseCachedQuotes(prefs.cachedRatesJson)
                }
                val staleMs = 4 * 3600 * 1000L
                val now = System.currentTimeMillis()
                val isStale = prefs.lastRatesUpdateEpoch == 0L ||
                    (now - prefs.lastRatesUpdateEpoch > staleMs)
                if (isStale &&
                    !_isAppLocked.value &&
                    now >= staleRateSnoozedUntilEpoch &&
                    _activeBanner.value == null &&
                    prefs.powerSavingMode != PowerSavingMode.ULTRA &&
                    "stale_rates_local" !in surfacedBannerIds
                ) {
                    surfacedBannerIds.add("stale_rates_local")
                    showEphemeralBanner(
                        ReminderItem(
                            id = "stale_rates_local",
                            userId = currentUserId,
                            title = "Kurlar Güncel Değil",
                            message = "Döviz ve altın kurlarının son güncelleme saati eski. Güncellemek ister misiniz?",
                            reminderType = ReminderType.RATE_STALE.name,
                            dueDateEpoch = now
                        )
                    )
                }
            }
        }
        // Check timed reminders periodically and pop up 10s interactive notification banner
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                if (_isAppLocked.value) continue
                val now = System.currentTimeMillis()
                val tz = java.util.TimeZone.getTimeZone(prefsState.value.timeZoneId)
                val todayCal = Calendar.getInstance(tz).apply { timeInMillis = now }
                val todayYear = todayCal.get(Calendar.YEAR)
                val todayMonth = todayCal.get(Calendar.MONTH)
                val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
                val allTxs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
                val reminders = (remindersState.value as? UiState.Success)?.data.orEmpty()

                val dueCandidates = reminders
                    .filter { !it.resolved && !it.read && it.dueDateEpoch <= now && it.id !in surfacedBannerIds }
                    .sortedBy { it.dueDateEpoch }

                var validDue: ReminderItem? = null
                for (candidate in dueCandidates) {
                    val linkedTx = if (candidate.reminderType == ReminderType.PAYMENT.name && !candidate.relatedId.isNullOrBlank()) {
                        allTxs.firstOrNull { it.id == candidate.relatedId && !it.deleted && !it.archived }
                    } else null
                    val txDueDay = linkedTx?.takeIf { it.regular && it.dueDay != null && it.dueDay > 0 }?.dueDay
                    if (linkedTx != null && txDueDay != null) {
                        val safeTodayDue = txDueDay.coerceIn(1, todayCal.getActualMaximum(Calendar.DAY_OF_MONTH))
                        val remCal = Calendar.getInstance(tz).apply { timeInMillis = candidate.dueDateEpoch }
                        val sameDateToday = remCal.get(Calendar.YEAR) == todayYear &&
                            remCal.get(Calendar.MONTH) == todayMonth &&
                            remCal.get(Calendar.DAY_OF_MONTH) == todayDay
                        if (!sameDateToday || todayDay != safeTodayDue) {
                            // Stale/misaligned recurring monthly reminder (e.g., due on the 5th fired on the 29th):
                            // reschedule silently to the next upcoming monthly occurrence instead of spamming today.
                            val rescheduledEpoch = nextDayOfMonthEpoch(
                                day = txDueDay,
                                hour = remCal.get(Calendar.HOUR_OF_DAY),
                                minute = remCal.get(Calendar.MINUTE),
                                timeZoneId = prefsState.value.timeZoneId
                            )
                            if (rescheduledEpoch > now + 60_000L) {
                                financeRepo.saveReminder(candidate.copy(dueDateEpoch = rescheduledEpoch, read = false, resolved = false))
                                surfacedBannerIds.remove(candidate.id)
                                continue
                            }
                        }
                    }
                    validDue = candidate
                    break
                }

                if (validDue != null && _activeBanner.value == null && !_isAppLocked.value) {
                    surfacedBannerIds.add(validDue.id)
                    showEphemeralBanner(validDue)
                }
            }
        }
        refreshMarketRates(silent = true)
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                _startupSyncReady,
                prefsRepo.preferencesFlow,
                accountsState,
                transactionsState,
                debtsState
            ) { syncReady, prefs, accSt, txSt, debtSt ->
                listOf(syncReady, prefs.sampleDataSeeded, accSt, txSt, debtSt)
            }.collect { parts ->
                val syncReady = parts[0] as Boolean
                val alreadySeeded = parts[1] as Boolean
                val accSt = parts[2] as? UiState.Success<*>
                val txSt = parts[3] as? UiState.Success<*>
                val debtSt = parts[4] as? UiState.Success<*>
                if (syncReady && !alreadySeeded && accSt != null && txSt != null && debtSt != null) {
                    val emptyAll = (accSt.data as List<*>).isEmpty() &&
                        (txSt.data as List<*>).isEmpty() &&
                        (debtSt.data as List<*>).isEmpty()
                    prefsRepo.setSampleDataSeeded(true)
                    if (emptyAll) {
                        seedSampleDataInternal(silent = true)
                    }
                }
            }
        }
        // One-time demo debt upgrade so users also see favorable (green) & unfavorable (red) FX borrowed debts
        viewModelScope.launch {
            combine(
                _startupSyncReady,
                prefsRepo.preferencesFlow,
                debtsState,
                quotes
            ) { syncReady, prefs, debtSt, quoteList ->
                listOf(syncReady, prefs, debtSt, quoteList)
            }.collect { parts ->
                val syncReady = parts[0] as Boolean
                val prefs = parts[1] as AppPreferencesState
                val debtSt = parts[2] as? UiState.Success<*>
                @Suppress("UNCHECKED_CAST")
                val quoteList = parts[3] as List<MarketQuote>
                if (syncReady && _isPrefsLoaded.value && !prefs.fxDemoDebtMigrated && debtSt != null && quoteList.isNotEmpty()) {
                    prefsRepo.setFxDemoDebtMigrated(true)
                    @Suppress("UNCHECKED_CAST")
                    val currentDebts = (debtSt.data as List<DebtRecord>).filter { !it.deleted && !it.archived }
                    val ceyrekRate = quoteList.firstOrNull { it.code == "CEYREK_ALTIN" }?.priceTry ?: 9992.0
                    val usdRate = quoteList.firstOrNull { it.code == "USD" }?.priceTry ?: 42.5
                    val weddingDebt = currentDebts.firstOrNull {
                        it.direction == "BORROWED" &&
                            it.personOrBank == "Mehmet Yılmaz" &&
                            it.title == "Düğün Altın Borcu" &&
                            it.currency == "CEYREK_ALTIN"
                    }
                    if (weddingDebt != null) {
                        val ratio = kotlin.math.abs(weddingDebt.rateAtBorrowDate - ceyrekRate) / ceyrekRate.coerceAtLeast(1.0)
                        if (ratio < 0.015) {
                            financeRepo.saveDebt(weddingDebt.copy(rateAtBorrowDate = ceyrekRate * 0.92))
                        }
                        val hasUsdBorrowed = currentDebts.any { it.direction == "BORROWED" && it.currency == "USD" }
                        if (!hasUsdBorrowed) {
                            val dayMs = 86_400_000L
                            val now = System.currentTimeMillis()
                            financeRepo.saveDebt(
                                DebtRecord(
                                    userId = currentUserId,
                                    direction = "BORROWED",
                                    regular = false,
                                    title = "Kısa Vadeli Döviz Borcu",
                                    personOrBank = "Eren Kaya",
                                    currency = "USD",
                                    originalAmount = 500.0,
                                    remainingAmount = 500.0,
                                    rateAtBorrowDate = usdRate * 1.09,
                                    borrowDateEpoch = now - 35 * dayMs,
                                    dueDateEpoch = now + 25 * dayMs
                                )
                            )
                        }
                    }
                }
            }
        }
        // Automatic background AI anomaly detection across ALL active transactions, debts & accounts (throttled)
        viewModelScope.launch {
            combine(transactionsState, debtsState, accountsState, prefsState, _startupSyncReady) { txSt, dSt, aSt, prefs, ready ->
                listOf(txSt, dSt, aSt, prefs, ready)
            }.collect { parts ->
                @Suppress("UNCHECKED_CAST")
                val txSt = parts[0] as UiState<List<FinanceTransaction>>
                @Suppress("UNCHECKED_CAST")
                val dSt = parts[1] as UiState<List<DebtRecord>>
                @Suppress("UNCHECKED_CAST")
                val aSt = parts[2] as UiState<List<BankAccount>>
                val prefs = parts[3] as AppPreferencesState
                val ready = parts[4] as Boolean

                val txs = (txSt as? UiState.Success)?.data ?: return@collect
                val debts = (dSt as? UiState.Success)?.data.orEmpty()
                val accs = (aSt as? UiState.Success)?.data.orEmpty()
                val profile = (userProfileState.value as? UiState.Success)?.data

                appContext?.let { ctx ->
                    DebtReminderScheduler.syncScheduledNotifications(ctx, debts, txs, accs, profile)
                }

                // Wait until persisted/cloud preferences finish hydrating so approved anomalies are never re-flagged on cold start
                if (!ready) return@collect

                if (prefs.dismissedAnomalyIds.isNotEmpty()) {
                    dismissedAnomalyTargetIds.addAll(prefs.dismissedAnomalyIds)
                }
                val currentAnomaly = _aiAnomaly.value
                if (currentAnomaly != null && isFindingDismissed(currentAnomaly)) {
                    _aiAnomaly.value = null
                }
                if (_aiAnomalyHistory.value.any { isFindingDismissed(it) }) {
                    _aiAnomalyHistory.value = _aiAnomalyHistory.value.filterNot { isFindingDismissed(it) }
                }

                // Check annual rent raise date (only trigger if the record existed before this year's raise date)
                val tz = java.util.TimeZone.getTimeZone(prefs.timeZoneId)
                val nowCal = Calendar.getInstance(tz)
                val curYear = nowCal.get(Calendar.YEAR)
                val dueRent = txs.firstOrNull { tx ->
                    if (tx.deleted || tx.archived || tx.hidden || !tx.regular) return@firstOrNull false
                    if (tx.kind != "INCOME" || !tx.category.contains("Kira", ignoreCase = true)) return@firstOrNull false
                    val rMonth = tx.rentRaiseMonth?.coerceIn(1, 12) ?: return@firstOrNull false
                    val rDay = tx.rentRaiseDay?.coerceIn(1, 31) ?: return@firstOrNull false
                    if ((tx.lastRaiseAppliedYear ?: 0) >= curYear) return@firstOrNull false
                    if (tx.id in dismissedRentRaiseIds) return@firstOrNull false

                    val raiseCal = Calendar.getInstance(tz).apply {
                        set(Calendar.YEAR, curYear)
                        set(Calendar.MONTH, rMonth - 1)
                        set(Calendar.DAY_OF_MONTH, 1)
                        val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                        set(Calendar.DAY_OF_MONTH, rDay.coerceAtMost(maxDay))
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val thisYearRaiseStart = raiseCal.timeInMillis
                    if (nowCal.timeInMillis < thisYearRaiseStart) return@firstOrNull false

                    val createdEpoch = tx.createdAt?.toDate()?.time
                        ?: tx.recordDateEpoch?.takeIf { it > 0L }
                        ?: tx.paymentDateEpoch
                    // If the record was created on or after this year's raise date, the target raise date is NEXT year
                    createdEpoch < thisYearRaiseStart
                }
                if (dueRent != null && _pendingRentRaiseTx.value == null) {
                    _pendingRentRaiseTx.value = dueRent
                }

                val activeTxs = txs.filter { !it.deleted && !it.archived && !isTxAnomalyDismissed(it) }
                val activeDebts = debts.filter { !it.deleted && !it.archived && !isAnomalyDismissed(it.id) }
                val activeAccs = accs.filter { !it.deleted && !it.archived && !isAnomalyDismissed(it.id) }
                if (activeTxs.isEmpty() && activeDebts.isEmpty() && activeAccs.isEmpty()) return@collect

                // Instant, zero-quota notification when any income/expense has no assigned card or account
                runCatching {
                    checkAndNotifyUnassignedTransactions(txs, accs, forceBanner = false)
                }

                val sig = (
                    activeTxs.joinToString("|") { "${it.id}:${it.amountTry}:${it.category}:${it.kind}:${it.accountId.orEmpty()}:${it.cardLast4.orEmpty()}" } +
                        activeDebts.joinToString("|") { "${it.id}:${it.remainingAmount}:${it.originalAmount}" } +
                        activeAccs.joinToString("|") { "${it.id}:${it.balance}:${it.currentDebt}" }
                    ).hashCode()
                val now = System.currentTimeMillis()
                if (sig != lastAutoAnomalyScanHash && now - lastAutoAnomalyScanMs > 5 * 60_000L && !_isAiBusy.value && _aiAnomaly.value == null) {
                    lastAutoAnomalyScanHash = sig
                    lastAutoAnomalyScanMs = now
                    runCatching {
                        val useOffline = shouldUseOfflineScan() || aiRepo.isInQuotaCooldown()
                        val found = if (useOffline) {
                            LocalFinanceAnalyzer.detectWrongEntryOffline(activeTxs, activeDebts, activeAccs)
                        } else {
                            aiRepo.detectWrongEntry(activeTxs, activeDebts, activeAccs, maxChunks = 1)
                                .getOrElse {
                                    LocalFinanceAnalyzer.detectWrongEntryOffline(activeTxs, activeDebts, activeAccs)
                                }
                        }
                        if (found != null && !isFindingDismissed(found)) {
                            recordAiAnomaly(found)
                        }
                    }
                }
            }
        }
    }

    private val _lastCapturedError = MutableStateFlow<String?>(null)
    val lastCapturedError: StateFlow<String?> = _lastCapturedError.asStateFlow()

    fun showMessage(msg: String) {
        val lower = msg.lowercase()
        val isErrorLike = listOf(
            "hata", "edilemedi", "başarısız", "permission", "denied",
            "exception", "failed", "error", "geçersiz", "uyuşmuyor", "kaydedilemedi",
            "bulunamadı", "silinemedi", "güncellenemedi"
        ).any { lower.contains(it) }
        if (isErrorLike) {
            _lastCapturedError.value = msg
        }
        _statusMessage.value = msg
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun showEphemeralBanner(item: ReminderItem) {
        _activeBanner.value = item
        if (!_isAppLocked.value) {
            startBannerCountdown(10_000L)
        } else {
            bannerJob?.cancel()
        }
    }

    private fun startBannerCountdown(durationMs: Long) {
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(durationMs)
            _activeBanner.value = null
        }
    }

    fun pauseBannerTimer() {
        bannerJob?.cancel()
    }

    fun resumeBannerTimer(durationMs: Long = 10_000L) {
        if (_activeBanner.value != null) {
            startBannerCountdown(durationMs)
        }
    }

    fun dismissBanner() {
        bannerJob?.cancel()
        _activeBanner.value = null
    }

    fun snoozeReminder(reminder: ReminderItem, hours: Int = prefsState.value.snoozeReminderHours) {
        val safeHours = hours.coerceIn(1, 168)
        val nextEpoch = System.currentTimeMillis() + safeHours * 3_600_000L
        dismissBanner()
        if (reminder.id == "stale_rates_local") {
            staleRateSnoozedUntilEpoch = nextEpoch
            surfacedBannerIds.remove("stale_rates_local")
            showMessage("Kur bildirimi $safeHours saat sonraya ertelendi.")
            return
        }
        viewModelScope.launch {
            surfacedBannerIds.remove(reminder.id)
            financeRepo.saveReminder(
                reminder.copy(
                    dueDateEpoch = nextEpoch,
                    read = false,
                    resolved = false
                )
            )
            showMessage("Hatırlatıcı $safeHours saat sonra tekrar gösterilecek.")
        }
    }

    fun markPaymentPaidFromReminder(reminder: ReminderItem) {
        payReminderWithSelection(reminder, sourceAccountId = null, customAmount = null)
    }

    fun payLoanInstallments(
        debt: DebtRecord,
        installmentsToPay: Int,
        sourceAccountId: String? = null,
        reminderId: String? = null
    ) {
        if (debt.isCompletedLoan()) return
        dismissBanner()
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val instCount = (debt.installmentCount ?: 0).coerceAtLeast(1)
            val currentPaid = (debt.paidInstallments ?: 0).coerceAtLeast(0)
            val remainingInst = (instCount - currentPaid).coerceAtLeast(1)
            val payCount = installmentsToPay.coerceIn(1, remainingInst)
            val instAmt = (debt.installmentAmount ?: 0.0).coerceAtLeast(0.0)
            val payInDebtCurrency = if (payCount >= remainingInst || instAmt <= 0.0) {
                debt.remainingAmount.coerceAtLeast(0.0)
            } else {
                (instAmt * payCount).coerceAtMost(debt.remainingAmount)
            }
            val rate = if (debt.currency == "TRY") 1.0 else tryRateFor(debt.currency).coerceAtLeast(0.01)
            val payTry = payInDebtCurrency * rate

            val effectiveAccountId = sourceAccountId ?: debt.autoPayAccountId
            val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
            val sourceAcc = effectiveAccountId?.let { id -> accounts.firstOrNull { it.id == id && !it.deleted && !it.archived && !it.disabled } }
            if (sourceAcc != null && payTry > 0.0) {
                if (debt.directionEnum == com.example.model.DebtDirection.LENT) {
                    applyAccountDeposit(sourceAcc, payTry)
                } else {
                    applyAccountExpense(sourceAcc, payTry)
                }
            }

            val nextPaid = (currentPaid + payCount).coerceAtMost(instCount)
            val nextRemainingRaw = (debt.remainingAmount - payInDebtCurrency).coerceAtLeast(0.0)
            val completed = nextPaid >= instCount || nextRemainingRaw <= 0.01
            val nextDueEpoch = if (!completed && debt.dueDateEpoch != null) {
                Calendar.getInstance().apply {
                    timeInMillis = debt.dueDateEpoch
                    add(Calendar.MONTH, payCount)
                }.timeInMillis
            } else {
                debt.dueDateEpoch
            }
            val updatedDebt = debt.copy(
                userId = currentUserId,
                remainingAmount = if (completed) 0.0 else nextRemainingRaw,
                paidInstallments = if (completed) instCount else nextPaid,
                dueDateEpoch = nextDueEpoch,
                notificationEnabled = if (completed) false else debt.notificationEnabled,
                archived = if (completed) true else debt.archived,
                archivedAtEpoch = if (completed) now else debt.archivedAtEpoch
            )
            financeRepo.saveDebt(updatedDebt)
            financeRepo.saveTransaction(
                FinanceTransaction(
                    userId = currentUserId,
                    kind = if (debt.directionEnum == com.example.model.DebtDirection.LENT) "INCOME" else "EXPENSE",
                    regular = true,
                    title = if (payCount == 1) "${debt.title} (${nextPaid}. Taksit)" else "${debt.title} ($payCount Taksit)",
                    category = if (debt.directionEnum == com.example.model.DebtDirection.LOAN) "Kredi Taksidi" else "Borç Ödemesi",
                    amount = payInDebtCurrency,
                    currency = debt.currency,
                    amountTry = payTry,
                    accountId = sourceAcc?.id,
                    paymentDateEpoch = now,
                    invoiceDateEpoch = now,
                    recordDateEpoch = now,
                    notes = if (payCount == 1) "debt_id:${debt.id} • ${nextPaid}. Taksit ödemesi" else "debt_id:${debt.id} • $payCount taksit ödemesi"
                )
            )
            if (!reminderId.isNullOrBlank() && reminderId != "stale_rates_local") {
                financeRepo.resolveReminder(reminderId)
                surfacedBannerIds.remove(reminderId)
            }
            if (completed) {
                resolveRemindersForRelatedId(debt.id)
                showMessage("${debt.title}: Tüm taksitler ödendi! Kayıt kapatıldı ve arşive taşındı.")
            } else {
                syncDebtReminder(updatedDebt, debt.id)
                showMessage("${debt.title}: $payCount taksit (${FinanceFormatters.formatMoney(payInDebtCurrency, debt.currency)}) ödendi. Kalan: ${instCount - nextPaid} taksit.")
            }
        }
    }

    fun payReminderWithSelection(
        reminder: ReminderItem,
        sourceAccountId: String?,
        customAmount: Double?
    ) {
        dismissBanner()
        viewModelScope.launch {
            if (reminder.id.isNotBlank() && reminder.id != "stale_rates_local") {
                financeRepo.resolveReminder(reminder.id)
                surfacedBannerIds.remove(reminder.id)
            }
            val now = System.currentTimeMillis()
            val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
            val payAmtTry = (customAmount ?: reminder.amount ?: 0.0).coerceAtLeast(0.0)

            // Deduct from selected paying account (supports KMH overdraft automatically)
            val sourceAcc = sourceAccountId?.let { sId -> accounts.firstOrNull { it.id == sId } }
            if (sourceAcc != null && payAmtTry > 0.0) {
                applyAccountExpense(sourceAcc, payAmtTry)
            }

            val relatedId = reminder.relatedId
            if (!relatedId.isNullOrBlank()) {
                val debts = (debtsState.value as? UiState.Success)?.data.orEmpty()
                val debt = debts.firstOrNull { it.id == relatedId }
                if (debt != null) {
                    val rate = if (debt.currency == "TRY") 1.0 else tryRateFor(debt.currency).coerceAtLeast(0.01)
                    val payInDebtCurrency = if (customAmount != null) {
                        if (debt.currency == "TRY") payAmtTry else (payAmtTry / rate)
                    } else {
                        debt.duePaymentAmount()
                    }
                    val instCount = debt.installmentCount ?: 0
                    val paid = if (instCount > 0) ((debt.paidInstallments ?: 0) + 1).coerceAtMost(instCount) else debt.paidInstallments
                    val nextRemainingRaw = (debt.remainingAmount - payInDebtCurrency).coerceAtLeast(0.0)
                    val completed = nextRemainingRaw <= 0.01 || (instCount > 0 && (paid ?: 0) >= instCount)
                    val nextDueEpoch = if (!completed && instCount > 0 && debt.dueDateEpoch != null) {
                        Calendar.getInstance().apply {
                            timeInMillis = debt.dueDateEpoch
                            add(Calendar.MONTH, 1)
                        }.timeInMillis
                    } else {
                        debt.dueDateEpoch
                    }
                    val updatedDebt = debt.copy(
                        userId = currentUserId,
                        remainingAmount = if (completed) 0.0 else nextRemainingRaw,
                        paidInstallments = if (completed && instCount > 0) instCount else paid,
                        dueDateEpoch = nextDueEpoch,
                        notificationEnabled = if (completed) false else debt.notificationEnabled,
                        archived = if (completed) true else debt.archived,
                        archivedAtEpoch = if (completed) now else debt.archivedAtEpoch
                    )
                    financeRepo.saveDebt(updatedDebt)
                    if (completed) {
                        resolveRemindersForRelatedId(debt.id)
                        showMessage("${debt.title} tamamen ödendi! Kayıt kapatıldı ve arşive taşındı.")
                    } else {
                        syncDebtReminder(updatedDebt, debt.id)
                        showMessage("${debt.title} ödemesi işlendi.")
                    }
                    return@launch
                }
                val targetAcc = accounts.firstOrNull { it.id == relatedId }
                if (targetAcc != null) {
                    if (targetAcc.accountType == "KREDI_KARTI") {
                        val effectivePay = if (payAmtTry > 0.0) payAmtTry else targetAcc.payableDebt()
                        if (effectivePay > 0.0) applyAccountDeposit(targetAcc, effectivePay)
                        showMessage("${targetAcc.accountName} kart borcu güncellendi.")
                        return@launch
                    } else if (targetAcc.payableDebt() > 0.0) {
                        val effectivePay = if (payAmtTry > 0.0) payAmtTry else targetAcc.payableDebt()
                        applyAccountDeposit(targetAcc, effectivePay)
                        showMessage("${targetAcc.accountName} esnek hesap borcu ödendi.")
                        return@launch
                    }
                }
                val linkedTx = (transactionsState.value as? UiState.Success)?.data.orEmpty()
                    .firstOrNull { it.id == relatedId && !it.deleted && !it.archived && !it.contractEnded }
                val txDueDay = linkedTx?.takeIf { it.regular && it.dueDay != null && it.dueDay > 0 }?.dueDay
                if (linkedTx != null && txDueDay != null) {
                    val tz = prefsState.value.timeZoneId
                    val remCal = Calendar.getInstance(java.util.TimeZone.getTimeZone(tz)).apply {
                        timeInMillis = linkedTx.reminderEpoch ?: reminder.dueDateEpoch
                    }
                    val nextEpoch = nextDayOfMonthEpoch(
                        day = txDueDay,
                        hour = remCal.get(Calendar.HOUR_OF_DAY),
                        minute = remCal.get(Calendar.MINUTE),
                        timeZoneId = tz,
                        forceNextMonthIfToday = true
                    )
                    financeRepo.saveReminder(
                        reminder.copy(
                            id = "",
                            dueDateEpoch = nextEpoch,
                            read = false,
                            resolved = false
                        )
                    )
                    showMessage("${linkedTx.title} ödendi; bir sonraki hatırlatma ayın $txDueDay. gününe kuruldu.")
                    return@launch
                }
            }
            showMessage("Ödeme tamamlandı olarak işaretlendi.")
        }
    }

    fun payDebtWithAccount(debt: DebtRecord, sourceAccountId: String?, paymentAmountInDebtCurrency: Double) {
        if (paymentAmountInDebtCurrency <= 0.0) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val rate = if (debt.currency == "TRY") 1.0 else tryRateFor(debt.currency).coerceAtLeast(0.01)
            val payTry = paymentAmountInDebtCurrency * rate
            val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
            val sourceAcc = sourceAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
            if (sourceAcc != null) {
                if (debt.directionEnum == com.example.model.DebtDirection.LENT) {
                    applyAccountDeposit(sourceAcc, payTry)
                } else {
                    applyAccountExpense(sourceAcc, payTry)
                }
            }
            val nextRemainingRaw = (debt.remainingAmount - paymentAmountInDebtCurrency).coerceAtLeast(0.0)
            val instCount = debt.installmentCount ?: 0
            val instAmt = debt.installmentAmount ?: 0.0
            val paidDelta = if (instCount > 0 && instAmt > 0.0) {
                kotlin.math.round(paymentAmountInDebtCurrency / instAmt).toInt().coerceAtLeast(1)
            } else 1
            val nextPaid = if (instCount > 0) ((debt.paidInstallments ?: 0) + paidDelta).coerceAtMost(instCount) else debt.paidInstallments
            val completed = nextRemainingRaw <= 0.01 || (instCount > 0 && (nextPaid ?: 0) >= instCount)
            val nextDueEpoch = if (!completed && instCount > 0 && debt.dueDateEpoch != null) {
                Calendar.getInstance().apply {
                    timeInMillis = debt.dueDateEpoch
                    add(Calendar.MONTH, paidDelta)
                }.timeInMillis
            } else debt.dueDateEpoch

            val updatedDebt = debt.copy(
                userId = currentUserId,
                remainingAmount = if (completed) 0.0 else nextRemainingRaw,
                paidInstallments = if (completed && instCount > 0) instCount else nextPaid,
                dueDateEpoch = nextDueEpoch,
                notificationEnabled = if (completed) false else debt.notificationEnabled,
                archived = if (completed) true else debt.archived,
                archivedAtEpoch = if (completed) now else debt.archivedAtEpoch
            )
            financeRepo.saveDebt(updatedDebt)
            financeRepo.saveTransaction(
                FinanceTransaction(
                    userId = currentUserId,
                    kind = if (debt.directionEnum == com.example.model.DebtDirection.LENT) "INCOME" else "EXPENSE",
                    regular = debt.regular,
                    title = "${debt.title} Ödemesi",
                    category = if (debt.directionEnum == com.example.model.DebtDirection.LOAN) "Kredi Taksidi" else "Borç Ödemesi",
                    amount = paymentAmountInDebtCurrency,
                    currency = debt.currency,
                    amountTry = payTry,
                    accountId = sourceAccountId,
                    paymentDateEpoch = now,
                    invoiceDateEpoch = now,
                    recordDateEpoch = now,
                    notes = "debt_id:${debt.id} • ${debt.personOrBank}"
                )
            )
            if (completed) {
                resolveRemindersForRelatedId(debt.id)
                showMessage("${debt.title} tamamen ödendi! Kayıt kapatıldı ve arşive taşındı.")
            } else {
                syncDebtReminder(updatedDebt, debt.id)
                showMessage("${debt.title} için ${FinanceFormatters.formatMoney(paymentAmountInDebtCurrency, debt.currency)} işlendi.")
            }
        }
    }

    /**
     * Banking-style debt payment for Credit Card or Checking/KMH Overdraft.
     * Creates a single TRANSFER transaction from sourceAccountId -> targetAccountId (or deposit/expense if external),
     * atomically updating balances so both statements reflect the payment (`-` on source, `+` on card/KMH).
     */
    fun payCardOrAccountDebt(
        targetAccountId: String,
        sourceAccountId: String?,
        amountInTargetCurrency: Double,
        payFull: Boolean = false,
        dateEpoch: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
            val targetAcc = accounts.firstOrNull { it.id == targetAccountId } ?: run {
                showMessage("Hedef kart veya hesap bulunamadı.")
                return@launch
            }
            val currentDebt = targetAcc.payableDebt()
            val actualAmount = if (payFull) currentDebt else amountInTargetCurrency.coerceAtLeast(0.0)
            if (actualAmount <= 0.0) {
                showMessage("Ödenecek borç tutarı sıfırdan büyük olmalıdır.")
                return@launch
            }
            val sourceAcc = sourceAccountId?.takeIf { it.isNotBlank() && it != targetAccountId }
                ?.let { id -> accounts.firstOrNull { it.id == id } }
            val rate = if (targetAcc.currency == "TRY") 1.0 else tryRateFor(targetAcc.currency).coerceAtLeast(0.01)
            val amountTry = actualAmount * rate
            val titleLabel = if (targetAcc.typeEnum == com.example.model.AccountType.KREDI_KARTI) {
                "${targetAcc.bankName} Kart Borcu Ödemesi"
            } else {
                "${targetAcc.bankName} KMH / Esnek Hesap Ödemesi"
            }
            val tx = FinanceTransaction(
                userId = currentUserId,
                kind = if (sourceAcc != null) "TRANSFER" else "INCOME",
                regular = false,
                title = titleLabel,
                category = "Borç Ödemesi",
                amount = actualAmount,
                currency = targetAcc.currency,
                amountTry = amountTry,
                accountId = sourceAcc?.id ?: targetAcc.id,
                targetAccountId = if (sourceAcc != null) targetAcc.id else null,
                cardLast4 = targetAcc.last4Digits,
                paymentDateEpoch = dateEpoch,
                invoiceDateEpoch = dateEpoch,
                recordDateEpoch = System.currentTimeMillis(),
                notes = if (sourceAcc != null) {
                    "debt_payment:${targetAcc.id} • ${sourceAcc.bankName} → ${targetAcc.bankName}"
                } else {
                    "debt_payment:${targetAcc.id} • Dış ödeme"
                }
            )
            saveTransactionInternal(tx, updateAccountBalance = true)
            if (targetAcc.typeEnum == com.example.model.AccountType.KREDI_KARTI && (payFull || actualAmount >= currentDebt - 0.01)) {
                resolveRemindersForRelatedId(targetAcc.id)
            }
            showMessage("${titleLabel} (${FinanceFormatters.formatMoney(actualAmount, targetAcc.currency)}) kaydedildi.")
        }
    }

    private suspend fun resolveRemindersForRelatedId(relatedId: String) {
        if (relatedId.isBlank()) return
        val existingReminders = (remindersState.value as? UiState.Success)?.data.orEmpty()
        existingReminders
            .filter { it.relatedId == relatedId && (!it.resolved || !it.read) }
            .forEach { rem ->
                financeRepo.resolveReminder(rem.id)
                surfacedBannerIds.remove(rem.id)
            }
    }

    private suspend fun syncDebtReminder(debt: DebtRecord, debtId: String) {
        if (debtId.isBlank()) return
        val existingList = (remindersState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.relatedId == debtId && it.reminderType == ReminderType.PAYMENT.name && !it.resolved }
            .sortedByDescending { it.dueDateEpoch }

        if (debt.deleted || debt.archived || debt.hidden || debt.isCompletedLoan() || debt.dueDateEpoch == null || !debt.notificationEnabled) {
            existingList.forEach { rem ->
                financeRepo.resolveReminder(rem.id)
                surfacedBannerIds.remove(rem.id)
            }
            return
        }

        val leadDays = (debt.reminderDaysBefore ?: 0).coerceIn(0, 30)
        val triggerEpoch = Calendar.getInstance().apply {
            timeInMillis = debt.dueDateEpoch
            add(Calendar.DAY_OF_YEAR, -leadDays)
        }.timeInMillis
        val payAmt = debt.duePaymentAmount()
        val remInst = debt.remainingInstallmentsCount()
        val messageText = if (debt.isInstallmentLoan()) {
            val dueStr = FinanceFormatters.formatDate(debt.dueDateEpoch)
            "${debt.directionEnum.label} taksit ödeme zamanı (${FinanceFormatters.formatMoney(payAmt, debt.currency)}) • Vade: $dueStr • Kalan: $remInst taksit"
        } else {
            "${debt.directionEnum.label} ödeme zamanı (${FinanceFormatters.formatMoney(payAmt, debt.currency)})."
        }

        // Reuse the latest existing unresolved reminder and resolve any duplicates
        val primaryExisting = existingList.firstOrNull()
        existingList.drop(1).forEach { dup ->
            financeRepo.resolveReminder(dup.id)
            surfacedBannerIds.remove(dup.id)
        }
        val reminder = ReminderItem(
            id = primaryExisting?.id.orEmpty(),
            userId = currentUserId,
            title = "${debt.personOrBank} - ${debt.title}",
            message = messageText,
            reminderType = ReminderType.PAYMENT.name,
            relatedId = debtId,
            amount = payAmt,
            currency = debt.currency,
            dueDateEpoch = triggerEpoch,
            read = false,
            resolved = false
        )
        if (primaryExisting != null) {
            surfacedBannerIds.remove(primaryExisting.id)
        }
        financeRepo.saveReminder(reminder)
    }

    private fun amountInAccountCurrency(amountTry: Double, account: BankAccount): Double {
        if (account.currency.equals("TRY", ignoreCase = true)) return amountTry
        val rate = tryRateFor(account.currency).takeIf { it > 0.0 } ?: 1.0
        return amountTry / rate
    }

    private fun resolveAccountMatchingLast4(last4: String?, accounts: List<BankAccount>): BankAccount? {
        val clean = last4?.filter { it.isDigit() }?.takeLast(4).orEmpty()
        if (clean.length != 4) return null
        accounts.firstOrNull { !it.deleted && it.last4Digits?.trim() == clean }?.let { return it }
        val vCard = prefsState.value.virtualCards.firstOrNull { it.last4Digits == clean } ?: return null
        return accounts.firstOrNull { !it.deleted && it.id == vCard.parentAccountId }
    }

    private suspend fun markCardCycleTransactionsPaidIfCovered(card: BankAccount, paymentAmountTry: Double, nextDebt: Double) {
        if (card.accountType != "KREDI_KARTI" || paymentAmountTry <= 0.0) return
        val allTxs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val tzId = prefsState.value.timeZoneId
        val cycleStart = currentCycleStartEpoch(card.statementDay, timeZoneId = tzId)
        val vLast4s = prefsState.value.virtualCards
            .filter { it.parentAccountId == card.id }
            .map { it.last4Digits }
            .toSet()
        val cardLast4 = card.last4Digits?.trim().orEmpty()
        val unpaidCardTxs = allTxs.filter { tx ->
            !tx.deleted && !tx.archived && !tx.isPaid && tx.kind == "EXPENSE" &&
                (
                    tx.accountId == card.id ||
                        (cardLast4.length == 4 && tx.cardLast4?.trim() == cardLast4) ||
                        (!tx.cardLast4.isNullOrBlank() && tx.cardLast4.trim() in vLast4s)
                    ) &&
                tx.effectiveBillingDateEpoch() >= cycleStart
        }.sortedBy { it.effectiveBillingDateEpoch() }
        if (unpaidCardTxs.isEmpty()) return

        if (nextDebt <= 0.01) {
            unpaidCardTxs.forEach { tx ->
                financeRepo.saveTransaction(tx.copy(isPaid = true))
            }
        } else {
            var remaining = paymentAmountTry
            for (tx in unpaidCardTxs) {
                if (tx.amountTry <= remaining + 0.01) {
                    financeRepo.saveTransaction(tx.copy(isPaid = true))
                    remaining -= tx.amountTry
                } else {
                    break
                }
            }
        }
    }

    private suspend fun applyAccountDeposit(
        account: BankAccount,
        amountTry: Double,
        cache: MutableMap<String, BankAccount>? = null
    ): BankAccount {
        val rawBase = cache?.get(account.id) ?: account
        val base = rawBase.normalizedBalances()
        val delta = amountInAccountCurrency(amountTry, base)
        if (!delta.isFinite() || delta <= 0.0) return rawBase
        if (base.accountType == "KREDI_KARTI") {
            val nextNet = base.netCardBalance() + delta
            val updated = base.copy(
                balance = if (nextNet > 0.009) nextNet else 0.0,
                currentDebt = if (nextNet < -0.009) -nextNet else 0.0
            )
            financeRepo.saveAccount(updated)
            cache?.put(updated.id, updated)
            markCardCycleTransactionsPaidIfCovered(base, amountTry, updated.currentDebt)
            return updated
        }
        // Auto-settle KMH (flexDebt) first when deposit arrives in a VADESIZ checking account
        if (base.accountType == "VADESIZ") {
            val updated = base.copy(balance = base.balance + delta).normalizedBalances()
            financeRepo.saveAccount(updated)
            cache?.put(updated.id, updated)
            return updated
        }
        val updated = base.copy(balance = base.balance + delta)
        financeRepo.patchAccountFlags(base.id, balance = updated.balance)
        cache?.put(updated.id, updated)
        return updated
    }

    private suspend fun applyAccountExpense(
        account: BankAccount,
        amountTry: Double,
        cache: MutableMap<String, BankAccount>? = null
    ): BankAccount {
        val rawBase = cache?.get(account.id) ?: account
        val base = rawBase.normalizedBalances()
        val delta = amountInAccountCurrency(amountTry, base)
        if (!delta.isFinite() || delta <= 0.0) return rawBase
        if (base.accountType == "KREDI_KARTI") {
            val nextNet = base.netCardBalance() - delta
            val updated = base.copy(
                balance = if (nextNet > 0.009) nextNet else 0.0,
                currentDebt = if (nextNet < -0.009) -nextNet else 0.0
            )
            financeRepo.saveAccount(updated)
            cache?.put(updated.id, updated)
            return updated
        }
        if (base.accountType == "VADESIZ") {
            val updated = base.copy(balance = base.balance - delta).normalizedBalances()
            financeRepo.saveAccount(updated)
            cache?.put(updated.id, updated)
            return updated
        }
        val updated = base.copy(balance = base.balance - delta)
        financeRepo.patchAccountFlags(base.id, balance = updated.balance)
        cache?.put(updated.id, updated)
        return updated
    }

    private suspend fun reverseTransactionBalanceImpact(
        tx: FinanceTransaction,
        cache: MutableMap<String, BankAccount>? = null
    ) {
        if (!tx.amountTry.isFinite() || tx.amountTry <= 0.0) return
        val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
        val timeZoneId = prefsState.value.timeZoneId
        val src = (tx.accountId?.let { id -> cache?.get(id) ?: accounts.firstOrNull { it.id == id } }
            ?: tx.cardLast4?.takeIf { it.length == 4 }?.let { l4 ->
                cache?.values?.firstOrNull { it.last4Digits == l4 } ?: accounts.firstOrNull { it.last4Digits == l4 }
            })
        val tgt = tx.targetAccountId?.let { id -> cache?.get(id) ?: accounts.firstOrNull { it.id == id } }

        when (tx.kind) {
            "EXPENSE" -> {
                if (src != null && shouldTxAffectAccountBalance(tx, src, timeZoneId = timeZoneId)) {
                    applyAccountDeposit(src, tx.amountTry, cache)
                }
            }
            "INCOME" -> {
                if (src != null && shouldTxAffectAccountBalance(tx, src, timeZoneId = timeZoneId)) {
                    applyAccountExpense(src, tx.amountTry, cache)
                }
            }
            "TRANSFER" -> {
                val updatedSrc = if (src != null) {
                    applyAccountDeposit(src, tx.amountTry, cache)
                } else null
                if (tgt != null) {
                    val freshTgt = if (updatedSrc != null && tgt.id == updatedSrc.id) updatedSrc else (cache?.get(tgt.id) ?: tgt)
                    applyAccountExpense(freshTgt, tx.amountTry, cache)
                }
            }
        }
    }

    private suspend fun reapplyTransactionBalanceImpact(
        tx: FinanceTransaction,
        cache: MutableMap<String, BankAccount>? = null
    ) {
        if (!tx.amountTry.isFinite() || tx.amountTry <= 0.0) return
        val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
        val timeZoneId = prefsState.value.timeZoneId
        val src = (tx.accountId?.let { id -> cache?.get(id) ?: accounts.firstOrNull { it.id == id } }
            ?: tx.cardLast4?.takeIf { it.length == 4 }?.let { l4 ->
                cache?.values?.firstOrNull { it.last4Digits == l4 } ?: accounts.firstOrNull { it.last4Digits == l4 }
            })
        val tgt = tx.targetAccountId?.let { id -> cache?.get(id) ?: accounts.firstOrNull { it.id == id } }

        when (tx.kind) {
            "EXPENSE" -> {
                if (src != null && shouldTxAffectAccountBalance(tx, src, timeZoneId = timeZoneId)) {
                    applyAccountExpense(src, tx.amountTry, cache)
                }
            }
            "INCOME" -> {
                if (src != null && shouldTxAffectAccountBalance(tx, src, timeZoneId = timeZoneId)) {
                    applyAccountDeposit(src, tx.amountTry, cache)
                }
            }
            "TRANSFER" -> {
                val updatedSrc = if (src != null) {
                    applyAccountExpense(src, tx.amountTry, cache)
                } else null
                if (tgt != null) {
                    val freshTgt = if (updatedSrc != null && tgt.id == updatedSrc.id) updatedSrc else (cache?.get(tgt.id) ?: tgt)
                    applyAccountDeposit(freshTgt, tx.amountTry, cache)
                }
            }
        }
    }

    fun refreshMarketRates(silent: Boolean = false) {
        if (_isRefreshingRates.value) return
        viewModelScope.launch {
            _isRefreshingRates.value = true
            val res = marketService.fetchLiveRates(prefsState.value.rateSource)
            _isRefreshingRates.value = false
            res.onSuccess { list ->
                _quotes.value = list
                val now = System.currentTimeMillis()
                prefsRepo.saveCachedRates(now, marketService.serializeQuotes(list))
                if (_activeBanner.value?.reminderType == ReminderType.RATE_STALE.name) {
                    dismissBanner()
                }
                evaluateAndNotifyRateAlerts(list)
                if (!silent) showMessage("Döviz ve emtia kurları güncellendi.")
            }.onFailure { err ->
                if (!silent) {
                    showMessage("Kurlar ağdan güncellenemedi: ${err.localizedMessage ?: "Bağlantı hatası"}")
                }
            }
        }
    }

    suspend fun lookupHistoricalRate(currencyCode: String, dateEpochMillis: Long): Double =
        marketService.fetchHistoricalRateForDate(currencyCode, dateEpochMillis, _quotes.value)

    suspend fun lookupHistoricalRateOrNull(currencyCode: String, dateEpochMillis: Long): Double? =
        marketService.fetchHistoricalRateOrNull(currencyCode, dateEpochMillis, _quotes.value)

    suspend fun fetchQuoteHistory(
        quote: MarketQuote,
        range: com.example.data.MarketChartRange
    ): com.example.data.MarketHistoryResult =
        marketService.fetchQuoteHistory(quote, range, _quotes.value)

    fun quoteFor(code: String): MarketQuote? {
        val normalized = code.trim().uppercase()
        return _quotes.value.firstOrNull { it.code.equals(normalized, ignoreCase = true) }
    }

    fun tryRateOrNull(code: String): Double? {
        val normalized = code.trim().uppercase()
        if (normalized.isEmpty() || normalized == "TRY") return 1.0
        return quoteFor(normalized)?.priceTry?.takeIf { it > 0.0 }
    }

    fun tryRateFor(code: String): Double = tryRateOrNull(code) ?: 1.0

    // Summary box visibility
    private fun applyAndPersistBoxVisibility(boxKey: String, hidden: Boolean) {
        val seq = ++hiddenBoxSeq
        pendingHiddenBoxes[boxKey] = seq to hidden
        _hiddenBoxes.value = if (hidden) {
            _hiddenBoxes.value + boxKey
        } else {
            _hiddenBoxes.value - boxKey
        }
        viewModelScope.launch {
            prefsRepo.setHiddenBox(boxKey, hidden)
            if (pendingHiddenBoxes[boxKey]?.first == seq) {
                pendingHiddenBoxes.remove(boxKey)
            }
        }
    }

    fun toggleBoxVisibility(boxKey: String, requireAuthIfRevealing: () -> Unit) {
        val currentlyHidden = boxKey in _hiddenBoxes.value
        if (currentlyHidden && (prefsState.value.hasPin || prefsState.value.biometricEnabled)) {
            requireAuthIfRevealing()
        } else {
            applyAndPersistBoxVisibility(boxKey, hidden = !currentlyHidden)
        }
    }

    fun revealBoxAfterAuth(boxKey: String) {
        applyAndPersistBoxVisibility(boxKey, hidden = false)
        _isSensitiveUnlocked.value = true
    }

    fun lockSensitiveOrApp(lockApp: Boolean = false) {
        _isSensitiveUnlocked.value = false
        if (lockApp && (prefsState.value.hasPin || prefsState.value.biometricEnabled)) {
            _isAppLocked.value = true
            pauseBannerTimer()
        }
    }

    fun unlockAfterAuth() {
        _isSensitiveUnlocked.value = true
        _isAppLocked.value = false
        resumeBannerTimer(10_000L)
    }

    // CRUD Operations
    fun saveAccount(account: BankAccount, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val normalizedAccount = account.normalizedBalances()
            val stampedAccount = if (normalizedAccount.entryRate == null && normalizedAccount.currency != "TRY" &&
                (normalizedAccount.accountType == "DOVIZ_EMTIA" || normalizedAccount.accountType == "YATIRIM")
            ) {
                normalizedAccount.copy(entryRate = tryRateFor(normalizedAccount.currency))
            } else {
                normalizedAccount
            }
            val res = financeRepo.saveAccount(stampedAccount)
            res.onSuccess { newId ->
                if (stampedAccount.accountType == "KREDI_KARTI" && (stampedAccount.dueDay ?: 0) > 0 && !stampedAccount.disabled) {
                    financeRepo.saveReminder(
                        ReminderItem(
                            userId = currentUserId,
                            title = "${stampedAccount.bankName} *${stampedAccount.last4Digits ?: ""} Son Ödeme",
                            message = "${stampedAccount.accountName} kartınızın son ödeme günü ayın ${stampedAccount.dueDay}. günüdür.",
                            reminderType = ReminderType.CARD_DUE.name,
                            relatedId = newId,
                            amount = stampedAccount.currentDebt,
                            currency = stampedAccount.currency,
                            dueDateEpoch = nextDayOfMonthEpoch(stampedAccount.dueDay ?: 15)
                        )
                    )
                }
                if (stampedAccount.accountType == "VADELI" && stampedAccount.maturityDateEpoch != null && !stampedAccount.disabled) {
                    financeRepo.saveReminder(
                        ReminderItem(
                            userId = currentUserId,
                            title = "${stampedAccount.bankName} Vadeli Hesap Vadesi",
                            message = "${stampedAccount.accountName} vadeli hesabınızın vade sonu tarihi yaklaşıyor.",
                            reminderType = ReminderType.MATURITY.name,
                            relatedId = newId,
                            amount = stampedAccount.balance,
                            currency = stampedAccount.currency,
                            dueDateEpoch = stampedAccount.maturityDateEpoch
                        )
                    )
                }
                if (stampedAccount.salaryAccount && !stampedAccount.deleted && !stampedAccount.archived) {
                    val currentProfile = (userProfileState.value as? UiState.Success)?.data
                    val allAccounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
                    val existingSalaryId = currentProfile?.salaryAccountId
                    val hasValidSalaryLink = !existingSalaryId.isNullOrBlank() &&
                        allAccounts.any { it.id == existingSalaryId && !it.deleted && !it.archived }
                    if (currentProfile != null && !hasValidSalaryLink) {
                        financeRepo.updateUserProfile(currentProfile.copy(salaryAccountId = newId))
                    }
                }
                showMessage("Hesap / kart kaydedildi.")
                onDone()
            }.onFailure {
                showMessage("Hesap kaydedilemedi: ${it.localizedMessage}")
            }
        }
    }

    private suspend fun saveTransactionInternal(
        tx: FinanceTransaction,
        updateAccountBalance: Boolean? = null,
        skipReminderSync: Boolean = false
    ): Pair<Result<String>, Boolean> {
        val rate = tryRateFor(tx.currency)
        val computedTry = if (tx.currency == "TRY") tx.amount else tx.amount * rate
        val incomingVatTry = if (tx.currency == "TRY") tx.vatAmount else tx.vatAmount * rate
        val computedVat = when {
            incomingVatTry > 0.0 && incomingVatTry < computedTry -> incomingVatTry
            tx.vatRate > 0.0 -> computedTry * tx.vatRate / (100.0 + tx.vatRate)
            else -> 0.0
        }
        val computedVatRate = when {
            tx.vatRate > 0.0 -> tx.vatRate
            computedVat > 0.0 && computedTry > computedVat -> Math.round((computedVat / (computedTry - computedVat)) * 10000.0) / 100.0
            else -> 0.0
        }

        // Match card by last 4 digits if accountId not explicitly chosen
        val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
        val matchedAccount = tx.accountId?.let { id -> accounts.firstOrNull { it.id == id } }
            ?: resolveAccountMatchingLast4(tx.cardLast4, accounts)
        val matchedTarget = tx.targetAccountId?.let { id -> accounts.firstOrNull { it.id == id } }

        val existingTx = if (tx.id.isNotBlank()) {
            (transactionsState.value as? UiState.Success)?.data.orEmpty().firstOrNull { it.id == tx.id }
        } else null
        val baseTx = if (tx.id.isBlank()) enrichUtilityTransaction(tx) else tx
        val forceAiReviewed = baseTx.aiFlagged ||
            existingTx?.aiFlagged == true ||
            (baseTx.id.isNotBlank() && (baseTx.id in pendingReviewedTxIds || baseTx.id in dismissedAnomalyTargetIds))
        val enriched = baseTx.copy(
            userId = currentUserId,
            amountTry = computedTry,
            vatRate = computedVatRate,
            vatAmount = computedVat,
            accountId = matchedAccount?.id ?: baseTx.accountId,
            targetAccountId = matchedTarget?.id ?: baseTx.targetAccountId,
            aiFlagged = forceAiReviewed
        )
        val res = financeRepo.saveTransaction(enriched)
        var skippedBalanceForPastCycle = false
        res.onSuccess { newId ->
            val accountCache = mutableMapOf<String, BankAccount>()
            if (tx.id.isBlank() && enriched.amountTry > 0) {
                val shouldUpdateBalance = updateAccountBalance ?: (
                    enriched.kind == "TRANSFER" ||
                        matchedAccount == null ||
                        shouldTxAffectAccountBalance(
                            tx = enriched,
                            account = matchedAccount,
                            timeZoneId = prefsState.value.timeZoneId
                        )
                )
                if (shouldUpdateBalance) {
                    when (enriched.kind) {
                        "EXPENSE" -> if (matchedAccount != null) {
                            applyAccountExpense(matchedAccount, enriched.amountTry, accountCache)
                        }
                        "INCOME" -> if (matchedAccount != null) {
                            applyAccountDeposit(matchedAccount, enriched.amountTry, accountCache)
                        }
                        "TRANSFER" -> {
                            val updatedSource = if (matchedAccount != null) {
                                applyAccountExpense(matchedAccount, enriched.amountTry, accountCache)
                            } else null
                            if (matchedTarget != null) {
                                val tgtBase = if (updatedSource != null && updatedSource.id == matchedTarget.id) updatedSource else matchedTarget
                                applyAccountDeposit(tgtBase, enriched.amountTry, accountCache)
                            }
                        }
                    }
                } else {
                    skippedBalanceForPastCycle = true
                }
            } else if (existingTx != null) {
                val balanceRelevantChanged =
                    existingTx.kind != enriched.kind ||
                        existingTx.accountId != enriched.accountId ||
                        existingTx.targetAccountId != enriched.targetAccountId ||
                        existingTx.cardLast4 != enriched.cardLast4 ||
                        kotlin.math.abs(existingTx.amountTry - enriched.amountTry) >= 0.0001 ||
                        existingTx.isPaid != enriched.isPaid ||
                        existingTx.paymentDateEpoch != enriched.paymentDateEpoch ||
                        existingTx.deleted != enriched.deleted ||
                        existingTx.archived != enriched.archived ||
                        updateAccountBalance != null
                if (balanceRelevantChanged) {
                    if (!existingTx.deleted && !existingTx.archived) {
                        reverseTransactionBalanceImpact(existingTx, accountCache)
                    }
                    if (!enriched.deleted && !enriched.archived && enriched.amountTry > 0.0) {
                        val shouldUpdateBalance = updateAccountBalance ?: (
                            enriched.kind == "TRANSFER" ||
                                matchedAccount == null ||
                                shouldTxAffectAccountBalance(
                                    tx = enriched,
                                    account = matchedAccount,
                                    timeZoneId = prefsState.value.timeZoneId
                                )
                        )
                        if (shouldUpdateBalance) {
                            reapplyTransactionBalanceImpact(enriched, accountCache)
                        } else {
                            skippedBalanceForPastCycle = true
                        }
                    }
                }
            }
            if (enriched.contractEnded) {
                val existingRems = (remindersState.value as? UiState.Success)?.data.orEmpty()
                existingRems
                    .filter { it.relatedId == newId && !it.resolved && it.reminderType == ReminderType.PAYMENT.name }
                    .forEach { financeRepo.resolveReminder(it.id) }
            } else if (!skipReminderSync && enriched.reminderEpoch != null) {
                val existingRems = (remindersState.value as? UiState.Success)?.data.orEmpty()
                val existingPaymentRem = existingRems.firstOrNull {
                    it.relatedId == newId && !it.resolved && it.reminderType == ReminderType.PAYMENT.name
                }
                val tz = prefsState.value.timeZoneId
                val effectiveDueEpoch = if (enriched.regular && enriched.dueDay != null && enriched.dueDay > 0) {
                    val remCal = Calendar.getInstance(java.util.TimeZone.getTimeZone(tz)).apply {
                        timeInMillis = enriched.reminderEpoch
                    }
                    nextDayOfMonthEpoch(
                        day = enriched.dueDay,
                        hour = remCal.get(Calendar.HOUR_OF_DAY),
                        minute = remCal.get(Calendar.MINUTE),
                        timeZoneId = tz,
                        forceNextMonthIfToday = enriched.isPaid
                    )
                } else {
                    enriched.reminderEpoch
                }
                val dueChangedForward = existingPaymentRem != null && effectiveDueEpoch > existingPaymentRem.dueDateEpoch + 60_000L
                val remTitle = if (enriched.variableBill) "${enriched.title} Fatura Tutarı" else "${enriched.title} Ödeme Hatırlatması"
                val remMessage = if (enriched.variableBill && enriched.amount <= 0.0) {
                    "${enriched.category} • Tutarı girip onaylayabilirsiniz."
                } else {
                    "${enriched.category} • ${FinanceFormatters.formatMoney(enriched.amount, enriched.currency)} hatırlatma zamanı geldi."
                }
                if (existingPaymentRem != null && dueChangedForward) {
                    surfacedBannerIds.remove(existingPaymentRem.id)
                }
                financeRepo.saveReminder(
                    ReminderItem(
                        id = existingPaymentRem?.id.orEmpty(),
                        userId = currentUserId,
                        title = remTitle,
                        message = remMessage,
                        reminderType = ReminderType.PAYMENT.name,
                        relatedId = newId,
                        amount = enriched.amount,
                        currency = enriched.currency,
                        dueDateEpoch = effectiveDueEpoch,
                        read = if (dueChangedForward) false else (existingPaymentRem?.read ?: false),
                        resolved = false
                    )
                )
            } else if (!skipReminderSync && enriched.reminderEpoch == null) {
                val existingRems = (remindersState.value as? UiState.Success)?.data.orEmpty()
                existingRems
                    .filter { it.relatedId == newId && !it.resolved && it.reminderType == ReminderType.PAYMENT.name }
                    .forEach { financeRepo.resolveReminder(it.id) }
            }
        }
        return res to skippedBalanceForPastCycle
    }

    fun saveTransaction(
        tx: FinanceTransaction,
        updateAccountBalance: Boolean? = null,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val (res, skippedBalanceForPastCycle) = saveTransactionInternal(tx, updateAccountBalance)
            res.onSuccess { savedId ->
                val budgetWarning = evaluateBudgetAlertAfterSave(tx, savedId)
                val baseMsg = if (skippedBalanceForPastCycle) {
                    if (tx.isPaid) {
                        "Ödenmiş fatura olarak kaydedildi (güncel kart borcu/bakiye değişmedi)."
                    } else {
                        "İşlem geçmiş dönem olarak kaydedildi (güncel kart borcu/bakiye değişmedi)."
                    }
                } else {
                    "İşlem kaydedildi."
                }
                showMessage(budgetWarning ?: baseMsg)
                onDone()
            }.onFailure {
                showMessage("İşlem kaydedilemedi: ${it.localizedMessage}")
            }
        }
    }

    private fun evaluateBudgetAlertAfterSave(tx: FinanceTransaction, savedId: String): String? {
        val prefs = prefsState.value
        if (!prefs.budgetAlertsEnabled || tx.deleted || tx.archived || tx.kind != TxKind.EXPENSE.name) return null
        val category = tx.category.trim()
        if (category.isBlank()) return null
        val limits = prefs.categoryBudgetLimits
        val matchedEntry = limits.entries.firstOrNull { it.key.equals(category, ignoreCase = true) } ?: return null
        val limitTry = matchedEntry.value
        if (limitTry <= 0.0) return null
        val rate = tryRateFor(tx.currency)
        val savedTry = if (tx.currency == "TRY") tx.amount else tx.amount * rate
        val currentList = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val effectiveTx = tx.copy(id = savedId, amountTry = savedTry)
        val merged = if (currentList.any { it.id == savedId }) {
            currentList.map { if (it.id == savedId) effectiveTx else it }
        } else {
            currentList + effectiveTx
        }
        val spendMap = com.example.model.computeMonthlyCategorySpend(merged, prefs.timeZoneId)
        val spent = spendMap[category.lowercase(java.util.Locale("tr", "TR"))] ?: 0.0
        val ratio = spent / limitTry
        val pct = kotlin.math.round(ratio * 100).toInt()
        return when {
            ratio >= 1.0 -> "Bütçe Aşıldı! ${matchedEntry.key}: ${FinanceFormatters.formatMoney(spent, "TRY")} / ${FinanceFormatters.formatMoney(limitTry, "TRY")} (%$pct)"
            ratio >= 0.80 -> "Bütçe Limitine Yaklaşıldı! ${matchedEntry.key}: ${FinanceFormatters.formatMoney(spent, "TRY")} / ${FinanceFormatters.formatMoney(limitTry, "TRY")} (%$pct)"
            else -> null
        }
    }

    fun recalculateCardDebtToCurrentCycle(accountId: String, onDone: (Double) -> Unit = {}) {
        viewModelScope.launch {
            val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
            val account = accounts.firstOrNull { it.id == accountId && it.accountType == "KREDI_KARTI" }
                ?: return@launch
            val allTxs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
            val cycleTotal = calculateCurrentCardCycleDebt(
                account = account,
                transactions = allTxs,
                timeZoneId = prefsState.value.timeZoneId
            )
            val oldDebt = account.currentDebt
            financeRepo.patchAccountFlags(account.id, currentDebt = cycleTotal)
                .onSuccess {
                    showMessage(
                        "Güncel kart borcu ${FinanceFormatters.formatMoney(oldDebt)} → ${FinanceFormatters.formatMoney(cycleTotal)} olarak güncel ödenmemiş döneme eşitlendi."
                    )
                    onDone(cycleTotal)
                }
                .onFailure {
                    showMessage("Kart borcu eşitlenemedi: ${it.localizedMessage}")
                }
        }
    }

    fun saveDebt(debt: DebtRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val instCount = debt.installmentCount ?: 0
            val completed = debt.isCompletedLoan()
            val normalizedDebt = debt.copy(
                userId = currentUserId,
                remainingAmount = if (completed) 0.0 else debt.remainingAmount,
                paidInstallments = if (completed && instCount > 0) instCount else debt.paidInstallments,
                notificationEnabled = if (completed) false else debt.notificationEnabled,
                archived = if (completed && !debt.deleted) true else debt.archived,
                archivedAtEpoch = if (completed && !debt.deleted) (debt.archivedAtEpoch ?: now) else debt.archivedAtEpoch
            )
            val res = financeRepo.saveDebt(normalizedDebt)
            res.onSuccess { newId ->
                syncDebtReminder(normalizedDebt.copy(id = newId), newId)
                val msg = when {
                    completed -> "${normalizedDebt.title}: Tüm taksitler tamamlandı! Kayıt kapatıldı ve arşive taşındı."
                    debt.id.isBlank() -> "Borç / Kredi kaydı eklendi."
                    else -> "Borç / Kredi kaydı güncellendi."
                }
                showMessage(msg)
                onDone()
            }.onFailure {
                showMessage("Kayıt başarısız: ${it.localizedMessage}")
            }
        }
    }

    fun toggleHideTransaction(tx: FinanceTransaction, requireAuthIfUnhiding: () -> Unit) {
        if (tx.hidden && (prefsState.value.hasPin || prefsState.value.biometricEnabled)) {
            requireAuthIfUnhiding()
            return
        }
        val targetHidden = !tx.hidden
        viewModelScope.launch {
            financeRepo.patchTransactionFlags(tx.id, hidden = targetHidden)
                .onFailure { err ->
                    showMessage("Gizlilik durumu kaydedilemedi: ${err.localizedMessage ?: "Hata"}")
                }
        }
    }

    fun forceUnhideTransaction(txId: String) {
        viewModelScope.launch {
            financeRepo.patchTransactionFlags(txId, hidden = false)
                .onFailure { err ->
                    showMessage("Gizlilik durumu kaydedilemedi: ${err.localizedMessage ?: "Hata"}")
                }
        }
    }

    fun toggleHideDebt(debt: DebtRecord, requireAuthIfUnhiding: () -> Unit) {
        if (debt.hidden && (prefsState.value.hasPin || prefsState.value.biometricEnabled)) {
            requireAuthIfUnhiding()
            return
        }
        val targetHidden = !debt.hidden
        viewModelScope.launch {
            financeRepo.patchDebtFlags(debt.id, hidden = targetHidden)
                .onFailure { err ->
                    showMessage("Gizlilik durumu kaydedilemedi: ${err.localizedMessage ?: "Hata"}")
                }
        }
    }

    fun forceUnhideDebt(debtId: String) {
        viewModelScope.launch {
            financeRepo.patchDebtFlags(debtId, hidden = false)
                .onFailure { err ->
                    showMessage("Gizlilik durumu kaydedilemedi: ${err.localizedMessage ?: "Hata"}")
                }
        }
    }

    fun archiveTransaction(txId: String, archived: Boolean = true) {
        viewModelScope.launch {
            financeRepo.patchTransactionFlags(txId, archived = archived)
            if (archived) {
                _undoAction.value = UndoActionState(txId, "TX", "ARCHIVE", "Kayıt arşive taşındı.")
            } else {
                showMessage("Arşivden çıkarıldı.")
            }
        }
    }

    fun trashTransaction(txId: String, deleted: Boolean = true) {
        viewModelScope.launch {
            val allTxs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
            val tx = allTxs.firstOrNull { it.id == txId }
            val res = financeRepo.patchTransactionFlags(txId, deleted = deleted)
            res.onSuccess {
                if (tx != null) {
                    if (deleted && !tx.deleted) {
                        reverseTransactionBalanceImpact(tx)
                    } else if (!deleted && tx.deleted) {
                        reapplyTransactionBalanceImpact(tx)
                    }
                }
                if (deleted) {
                    _undoAction.value = UndoActionState(txId, "TX", "TRASH", "Kayıt çöp kutusuna taşındı.")
                } else {
                    showMessage("Çöp kutusundan geri yüklendi.")
                }
            }.onFailure {
                showMessage("İşlem güncellenemedi: ${it.localizedMessage}")
            }
        }
    }

    fun deleteTransactionPermanently(txId: String) {
        viewModelScope.launch {
            val allTxs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
            val tx = allTxs.firstOrNull { it.id == txId }
            val res = financeRepo.deleteTransactionPermanently(txId)
            res.onSuccess {
                if (tx != null && !tx.deleted) {
                    reverseTransactionBalanceImpact(tx)
                }
                showMessage("Kayıt kalıcı olarak silindi.")
            }.onFailure {
                showMessage("Kayıt silinemedi: ${it.localizedMessage}")
            }
        }
    }

    fun archiveDebt(debtId: String, archived: Boolean = true) {
        viewModelScope.launch {
            financeRepo.patchDebtFlags(debtId, archived = archived)
            if (archived) {
                _undoAction.value = UndoActionState(debtId, "DEBT", "ARCHIVE", "Borç kaydı arşivlendi.")
            } else {
                showMessage("Arşivden çıkarıldı.")
            }
        }
    }

    fun trashDebt(debtId: String, deleted: Boolean = true) {
        viewModelScope.launch {
            financeRepo.patchDebtFlags(debtId, deleted = deleted)
            if (deleted) {
                _undoAction.value = UndoActionState(debtId, "DEBT", "TRASH", "Borç çöp kutusuna taşındı.")
            } else {
                showMessage("Geri yüklendi.")
            }
        }
    }

    fun deleteDebtPermanently(debtId: String) {
        viewModelScope.launch {
            financeRepo.deleteDebtPermanently(debtId)
            showMessage("Borç kaydı kalıcı olarak silindi.")
        }
    }

    fun setAccountDisabled(accountId: String, disabled: Boolean) {
        viewModelScope.launch {
            financeRepo.patchAccountFlags(accountId, disabled = disabled)
            showMessage(if (disabled) "Kart / hesap kullanıma kapatıldı." else "Kart / hesap tekrar kullanıma açıldı.")
        }
    }

    fun archiveAccount(accountId: String, archived: Boolean = true) {
        viewModelScope.launch {
            financeRepo.patchAccountFlags(accountId, archived = archived)
            if (archived) {
                _undoAction.value = UndoActionState(accountId, "ACCOUNT", "ARCHIVE", "Hesap / kart arşivlendi.")
            } else {
                showMessage("Hesap arşivden çıkarıldı.")
            }
        }
    }

    fun trashAccount(accountId: String, deleted: Boolean = true) {
        viewModelScope.launch {
            financeRepo.patchAccountFlags(accountId, deleted = deleted)
            if (deleted) {
                _undoAction.value = UndoActionState(accountId, "ACCOUNT", "TRASH", "Hesap çöp kutusuna taşındı.")
            } else {
                showMessage("Hesap geri yüklendi.")
            }
        }
    }

    fun deleteAccountPermanently(accountId: String) {
        viewModelScope.launch {
            financeRepo.deleteAccountPermanently(accountId)
        }
    }

    /**
     * Returns active recurring/bill instructions currently tied to [accountId].
     * Used when closing/archiving/trashing a card or bank account to ask how future bills should be paid.
     */
    fun activeInstructionsForAccount(accountId: String): List<FinanceTransaction> {
        val txs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        return txs.filter { tx ->
            !tx.deleted &&
                !tx.archived &&
                !tx.contractEnded &&
                tx.kind == "EXPENSE" &&
                tx.accountId == accountId &&
                (tx.autoPay || tx.variableBill || tx.regular)
        }.groupBy { tx ->
            listOf(
                tx.title.trim().lowercase(),
                tx.category.trim().lowercase(),
                tx.contractNo?.trim()?.lowercase().orEmpty()
            ).joinToString("|")
        }.mapNotNull { (_, groupItems) ->
            groupItems.maxByOrNull { it.effectiveBillingDateEpoch() }
        }
    }

    /**
     * Ends a bill instruction contract: preserves all past paid bills in card/account statements,
     * stops auto-pay and reminders, and marks contractEnded = true.
     */
    fun endBillContract(items: List<FinanceTransaction>, onDone: () -> Unit = {}) {
        if (items.isEmpty()) return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val allRems = (remindersState.value as? UiState.Success)?.data.orEmpty()
            val itemIds = items.map { it.id }.toSet()
            items.forEach { tx ->
                financeRepo.saveTransaction(
                    tx.copy(
                        contractEnded = true,
                        contractEndedAtEpoch = now,
                        autoPay = false,
                        reminderEpoch = null
                    )
                )
            }
            allRems
                .filter { it.relatedId in itemIds && !it.resolved && it.reminderType == ReminderType.PAYMENT.name }
                .forEach { financeRepo.resolveReminder(it.id) }
            val isEn = prefsState.value.appLanguage == "EN"
            showMessage(
                if (isEn) "Contract ended. Past bills remain in statements and reminders are stopped."
                else "Sözleşme sonlandırıldı. Geçmiş faturalar ekstrede korundu, yeni hatırlatmalar durduruldu."
            )
            onDone()
        }
    }

    /**
     * Reassigns future/unpaid bills from a closing [accountId] to [newAccountId] (or manual/ended),
     * while preserving all past paid bills on the closed account's statement history.
     */
    fun reassignInstructionsAndCloseAccount(
        accountId: String,
        closeAction: String, // "DISABLE", "ARCHIVE", "TRASH"
        newAccountId: String?,
        endContracts: Boolean
    ) {
        viewModelScope.launch {
            val instructions = activeInstructionsForAccount(accountId)
            val allTxs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
            val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
            val newAccount = newAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
            val now = System.currentTimeMillis()
            val tz = java.util.TimeZone.getTimeZone(prefsState.value.timeZoneId)

            if (endContracts) {
                val relatedItems = allTxs.filter { tx ->
                    !tx.deleted && !tx.archived && !tx.contractEnded &&
                        tx.kind == "EXPENSE" && tx.accountId == accountId &&
                        (tx.autoPay || tx.variableBill || tx.regular)
                }
                val ids = relatedItems.map { it.id }.toSet()
                relatedItems.forEach { tx ->
                    financeRepo.saveTransaction(
                        tx.copy(
                            contractEnded = true,
                            contractEndedAtEpoch = now,
                            autoPay = false,
                            reminderEpoch = null
                        )
                    )
                }
                val allRems = (remindersState.value as? UiState.Success)?.data.orEmpty()
                allRems.filter { it.relatedId in ids && !it.resolved && it.reminderType == ReminderType.PAYMENT.name }
                    .forEach { financeRepo.resolveReminder(it.id) }
            } else {
                instructions.forEach { latest ->
                    if (!latest.isPaid) {
                        // Unpaid current/upcoming bill -> point this open record to the new payment method
                        saveTransactionInternal(
                            tx = latest.copy(
                                accountId = newAccount?.id,
                                cardLast4 = newAccount?.last4Digits,
                                autoPay = newAccount != null && latest.autoPay
                            ),
                            skipReminderSync = false
                        )
                    } else {
                        // Already paid -> keep old record untouched on closed card's statement history!
                        // Spawn the next month's bill instruction template on the newly chosen payment method.
                        val cal = Calendar.getInstance(tz).apply {
                            timeInMillis = latest.effectiveBillingDateEpoch().coerceAtLeast(now)
                            add(Calendar.MONTH, 1)
                            val targetDay = (latest.dueDay ?: get(Calendar.DAY_OF_MONTH))
                                .coerceIn(1, getActualMaximum(Calendar.DAY_OF_MONTH))
                            set(Calendar.DAY_OF_MONTH, targetDay)
                            set(Calendar.HOUR_OF_DAY, 9)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        val nextDueEpoch = cal.timeInMillis
                        val nextAmount = if (latest.variableBill) 0.0 else latest.amount
                        val nextRate = tryRateFor(latest.currency)
                        val nextAmountTry = if (latest.currency == "TRY") nextAmount else nextAmount * nextRate
                        financeRepo.saveTransaction(
                            latest.copy(
                                id = "",
                                accountId = newAccount?.id,
                                cardLast4 = newAccount?.last4Digits,
                                autoPay = newAccount != null && latest.autoPay,
                                isPaid = false,
                                amount = nextAmount,
                                amountTry = nextAmountTry,
                                invoiceDateEpoch = nextDueEpoch,
                                paymentDateEpoch = nextDueEpoch,
                                recordDateEpoch = now,
                                reminderEpoch = nextDueEpoch,
                                invoiceNo = null,
                                receiptHash = null,
                                lineItemsJson = null
                            )
                        )
                        // Disable autoPay on old paid record so it stays strictly as historical statement item
                        financeRepo.saveTransaction(
                            latest.copy(
                                autoPay = false,
                                reminderEpoch = null
                            )
                        )
                    }
                }
            }

            when (closeAction) {
                "DISABLE" -> setAccountDisabled(accountId, true)
                "ARCHIVE" -> archiveAccount(accountId, true)
                "TRASH" -> trashAccount(accountId, true)
            }
        }
    }

    fun saveProfilePhotoFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@runCatching null
                    val boundsOpts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
                    var sample = 1
                    val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                    while (maxDim / sample > 768) {
                        sample *= 2
                    }
                    val decodeOpts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                    val bmp = android.graphics.BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                        ?: return@runCatching null
                    // Delete previous custom avatars
                    context.filesDir.listFiles { f -> f.name.startsWith("profile_avatar_") }?.forEach { it.delete() }
                    val outFile = java.io.File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
                    java.io.FileOutputStream(outFile).use { out ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
                    }
                    bmp.recycle()
                    outFile.absolutePath
                }.getOrNull()
            }
            if (!savedPath.isNullOrBlank()) {
                prefsRepo.setLocalProfilePhotoPath(savedPath)
                val isEn = prefsState.value.appLanguage == "EN"
                showMessage(if (isEn) "Profile photo updated." else "Profil fotoğrafı güncellendi.")
            } else {
                val isEn = prefsState.value.appLanguage == "EN"
                showMessage(if (isEn) "Could not load selected photo." else "Seçilen fotoğraf yüklenemedi.")
            }
        }
    }

    fun clearLocalProfilePhoto(context: Context) {
        viewModelScope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    context.filesDir.listFiles { f -> f.name.startsWith("profile_avatar_") }?.forEach { it.delete() }
                }
            }
            prefsRepo.setLocalProfilePhotoPath("")
            val isEn = prefsState.value.appLanguage == "EN"
            showMessage(if (isEn) "Profile photo removed." else "Profil fotoğrafı kaldırıldı.")
        }
    }

    fun undoLastAction() {
        val action = _undoAction.value ?: return
        _undoAction.value = null
        viewModelScope.launch {
            when (action.itemType) {
                "TX" -> if (action.actionType == "TRASH") {
                    val tx = (transactionsState.value as? UiState.Success)?.data.orEmpty().firstOrNull { it.id == action.itemId }
                    financeRepo.patchTransactionFlags(action.itemId, deleted = false).onSuccess {
                        if (tx != null && tx.deleted) {
                            reapplyTransactionBalanceImpact(tx)
                        }
                    }
                } else {
                    financeRepo.patchTransactionFlags(action.itemId, archived = false)
                }
                "DEBT" -> if (action.actionType == "TRASH") {
                    financeRepo.patchDebtFlags(action.itemId, deleted = false)
                } else {
                    financeRepo.patchDebtFlags(action.itemId, archived = false)
                }
                "ACCOUNT" -> if (action.actionType == "TRASH") {
                    financeRepo.patchAccountFlags(action.itemId, deleted = false)
                } else {
                    financeRepo.patchAccountFlags(action.itemId, archived = false)
                }
            }
            showMessage("İşlem geri alındı.")
        }
    }

    fun clearUndo() {
        _undoAction.value = null
    }

    fun applyRentRaise(txId: String, newAmount: Double) {
        if (!newAmount.isFinite() || newAmount <= 0.0) {
            showMessage("Lütfen geçerli ve pozitif bir kira tutarı girin.")
            return
        }
        val txs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val tx = txs.firstOrNull { it.id == txId } ?: return
        val curYear = Calendar.getInstance(java.util.TimeZone.getTimeZone(prefsState.value.timeZoneId)).get(Calendar.YEAR)
        val rate = tryRateFor(tx.currency)
        val newTry = if (tx.currency == "TRY") newAmount else newAmount * rate
        viewModelScope.launch {
            financeRepo.saveTransaction(
                tx.copy(
                    amount = newAmount,
                    amountTry = newTry,
                    lastRaiseAppliedYear = curYear
                )
            )
            _pendingRentRaiseTx.value = null
            showMessage("Yeni kira tutarı (${FinanceFormatters.formatMoney(newAmount, tx.currency)}) güncellendi.")
        }
    }

    fun dismissRentRaisePrompt(txId: String? = null) {
        txId?.let { dismissedRentRaiseIds.add(it) }
        _pendingRentRaiseTx.value = null
    }

    fun dismissReminderToHistory(reminderId: String) {
        viewModelScope.launch {
            financeRepo.dismissReminderToHistory(reminderId)
        }
    }

    fun resolveReminder(reminderId: String) {
        viewModelScope.launch {
            financeRepo.resolveReminder(reminderId)
        }
    }

    fun restoreReminderFromHistory(reminderId: String) {
        val isEn = prefsState.value.appLanguage == "EN"
        surfacedBannerIds.remove(reminderId)
        viewModelScope.launch {
            financeRepo.restoreReminderFromHistory(reminderId).onSuccess {
                showMessage(if (isEn) "Notification restored to active notifications." else "Bildirim aktif bildirimlere geri yüklendi.")
            }
        }
    }

    fun editFromReminder(
        reminder: ReminderItem,
        onNavigateTab: (Int) -> Unit,
        onOpenBugNotes: (() -> Unit)? = null
    ) {
        val isEn = prefsState.value.appLanguage == "EN"
        val relatedId = reminder.relatedId
        val debts = (debtsState.value as? UiState.Success)?.data.orEmpty()
        val txs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val accs = (accountsState.value as? UiState.Success)?.data.orEmpty()

        if (!relatedId.isNullOrBlank()) {
            if (relatedId.startsWith(LocalFinanceAnalyzer.UNASSIGNED_ACCOUNT_REMINDER_PREFIX)) {
                val unassigned = LocalFinanceAnalyzer.detectUnassignedAccountTransactions(
                    transactions = txs,
                    accounts = accs,
                    virtualCards = prefsState.value.virtualCards
                )
                val target = unassigned.firstOrNull()
                if (target != null) {
                    onNavigateTab(if (target.kind == "INCOME") 2 else 1)
                    _highlightTransactionId.value = target.id
                    _openEditTransactionId.value = target.id
                    if (unassigned.size > 1) {
                        showMessage(
                            if (isEn) "Opened first unassigned record (${unassigned.size} remaining)."
                            else "İlk hesapsız işlem açıldı (kalan: ${unassigned.size})."
                        )
                    }
                } else {
                    if (reminder.id.isNotBlank() && !reminder.id.startsWith("banner_")) {
                        resolveReminder(reminder.id)
                    }
                    showMessage(
                        if (isEn) "All transactions are now assigned to a card or account."
                        else "Tüm işlemler bir karta veya hesaba atanmış."
                    )
                }
                return
            }
            if (relatedId.startsWith("bug_note:")) {
                val lowerText = "${reminder.title} ${reminder.message}".lowercase()
                when {
                    lowerText.contains("bütçe limiti") ||
                        lowerText.contains("butce limiti") ||
                        lowerText.contains("budget limit") ||
                        lowerText.contains("aylık bütçe") -> onNavigateTab(2)
                    lowerText.contains("pin / biyometrik") ||
                        lowerText.contains("uygulama kilidi") ||
                        lowerText.contains("biometric") -> onNavigateTab(4)
                    lowerText.contains("limit kullanımı") ||
                        lowerText.contains("limit utilization") -> onNavigateTab(2)
                    onOpenBugNotes != null -> onOpenBugNotes()
                    else -> onNavigateTab(3)
                }
                return
            }
            val matchedDebt = debts.firstOrNull { it.id == relatedId && !it.deleted }
            if (matchedDebt != null) {
                onNavigateTab(1)
                _openEditDebtId.value = matchedDebt.id
                return
            }
            val matchedTx = txs.firstOrNull { it.id == relatedId && !it.deleted }
            if (matchedTx != null) {
                onNavigateTab(if (matchedTx.kind == "INCOME") 2 else 1)
                _openEditTransactionId.value = matchedTx.id
                return
            }
            val matchedAcc = accs.firstOrNull { it.id == relatedId && !it.deleted }
            if (matchedAcc != null) {
                onNavigateTab(2)
                _openEditAccountId.value = matchedAcc.id
                return
            }
        }

        when (reminder.reminderType) {
            ReminderType.SALARY_CHECK.name,
            ReminderType.AUTO_TRANSFER.name,
            ReminderType.RAISE_CHECK.name -> onNavigateTab(4)
            ReminderType.CARD_DUE.name,
            ReminderType.MATURITY.name -> onNavigateTab(2)
            else -> {
                onNavigateTab(1)
                showMessage(
                    if (isEn) "Original record not found; showing Expenses & Debts."
                    else "İlgili kayıt bulunamadı, Gider/Borç ekranı açıldı."
                )
            }
        }
    }

    fun reorderTransactions(orderedIds: List<String>) {
        viewModelScope.launch {
            financeRepo.updateTransactionSortOrders(orderedIds)
        }
    }

    fun reorderDebts(orderedIds: List<String>) {
        viewModelScope.launch {
            financeRepo.updateDebtSortOrders(orderedIds)
        }
    }

    fun reorderAccounts(orderedIds: List<String>) {
        viewModelScope.launch {
            financeRepo.updateAccountSortOrders(orderedIds)
        }
    }

    fun updateGroupInstruction(
        groupItems: List<FinanceTransaction>,
        accountId: String?,
        autoPay: Boolean,
        dueDay: Int?,
        contractNo: String?,
        installationNo: String?,
        tenantName: String?,
        rentRaiseDay: Int?,
        rentRaiseMonth: Int?,
        applyToAll: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val targetIds = if (applyToAll) {
                groupItems.map { it.id }
            } else {
                listOfNotNull(
                    groupItems.maxByOrNull {
                        if (it.kind == "EXPENSE") it.effectiveBillingDateEpoch() else it.paymentDateEpoch
                    }?.id
                )
            }.filter { it.isNotBlank() }.distinct()
            if (targetIds.isEmpty()) {
                onDone()
                return@launch
            }
            val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
            val selectedAcc = accountId?.takeIf { it.isNotBlank() }?.let { id ->
                accounts.firstOrNull { it.id == id }
            }
            val resolvedLast4 = selectedAcc?.last4Digits?.takeIf { it.isNotBlank() }
            financeRepo.updateGroupInstruction(
                txIds = targetIds,
                accountId = selectedAcc?.id,
                cardLast4 = resolvedLast4,
                autoPay = autoPay,
                dueDay = dueDay,
                contractNo = contractNo,
                installationNo = installationNo,
                tenantName = tenantName,
                rentRaiseDay = rentRaiseDay,
                rentRaiseMonth = rentRaiseMonth,
                markRegular = autoPay
            ).onSuccess {
                showMessage(
                    if (applyToAll && targetIds.size > 1) {
                        "Talimat bilgileri ${targetIds.size} kayıtta güncellendi."
                    } else {
                        "Talimat bilgileri güncellendi."
                    }
                )
                onDone()
            }.onFailure {
                showMessage("Talimat güncellenemedi: ${it.localizedMessage}")
            }
        }
    }

    fun restoreAllTrash() {
        viewModelScope.launch {
            financeRepo.restoreAllFromTrash().onSuccess { count ->
                showMessage(if (count > 0) "$count kayıt çöp kutusundan geri yüklendi." else "Çöp kutusu zaten boş.")
            }
        }
    }

    fun restoreAllArchive() {
        viewModelScope.launch {
            financeRepo.restoreAllFromArchive().onSuccess { count ->
                showMessage(if (count > 0) "$count kayıt arşivden geri yüklendi." else "Arşiv zaten boş.")
            }
        }
    }

    fun restoreTrashArchiveItems(keys: Set<String>, fromTrash: Boolean) {
        if (keys.isEmpty()) return
        viewModelScope.launch {
            val allTxs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
            var count = 0
            keys.forEach { key ->
                when {
                    key.startsWith("tx_") -> {
                        val id = key.removePrefix("tx_")
                        val tx = allTxs.firstOrNull { it.id == id }
                        val res = if (fromTrash) {
                            financeRepo.patchTransactionFlags(id, deleted = false)
                        } else {
                            financeRepo.patchTransactionFlags(id, archived = false)
                        }
                        res.onSuccess {
                            if (fromTrash && tx != null && tx.deleted) {
                                reapplyTransactionBalanceImpact(tx)
                            }
                            count++
                        }
                    }
                    key.startsWith("debt_") -> {
                        val id = key.removePrefix("debt_")
                        val res = if (fromTrash) {
                            financeRepo.patchDebtFlags(id, deleted = false)
                        } else {
                            financeRepo.patchDebtFlags(id, archived = false)
                        }
                        if (res.isSuccess) count++
                    }
                    key.startsWith("acc_") -> {
                        val id = key.removePrefix("acc_")
                        val res = if (fromTrash) {
                            financeRepo.patchAccountFlags(id, deleted = false)
                        } else {
                            financeRepo.patchAccountFlags(id, archived = false)
                        }
                        if (res.isSuccess) count++
                    }
                }
            }
            if (count > 0) {
                showMessage(
                    if (fromTrash) "$count kayıt çöp kutusundan geri yüklendi."
                    else "$count kayıt arşivden geri yüklendi."
                )
            }
        }
    }

    fun deleteTrashArchiveItemsPermanently(keys: Set<String>) {
        if (keys.isEmpty()) return
        viewModelScope.launch {
            val allTxs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
            var count = 0
            keys.forEach { key ->
                when {
                    key.startsWith("tx_") -> {
                        val id = key.removePrefix("tx_")
                        val tx = allTxs.firstOrNull { it.id == id }
                        financeRepo.deleteTransactionPermanently(id).onSuccess {
                            if (tx != null && !tx.deleted) {
                                reverseTransactionBalanceImpact(tx)
                            }
                            count++
                        }
                    }
                    key.startsWith("debt_") -> {
                        val id = key.removePrefix("debt_")
                        if (financeRepo.deleteDebtPermanently(id).isSuccess) count++
                    }
                    key.startsWith("acc_") -> {
                        val id = key.removePrefix("acc_")
                        if (financeRepo.deleteAccountPermanently(id).isSuccess) count++
                    }
                }
            }
            if (count > 0) {
                showMessage("$count kayıt kalıcı olarak silindi.")
            }
        }
    }

    fun updateVariableBillFromReminder(
        reminder: ReminderItem,
        newAmount: Double,
        markPaid: Boolean = false
    ) {
        val txId = reminder.relatedId ?: return
        if (!newAmount.isFinite() || newAmount <= 0.0) {
            val isEn = prefsState.value.appLanguage == "EN"
            showMessage(if (isEn) "Please enter a valid bill amount." else "Lütfen geçerli bir fatura tutarı girin.")
            return
        }
        viewModelScope.launch {
            val txs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
            val existing = txs.firstOrNull { it.id == txId }
            val now = System.currentTimeMillis()
            if (existing != null) {
                val updatedTx = if (markPaid) {
                    existing.copy(
                        amount = newAmount,
                        isPaid = true,
                        paymentDateEpoch = now
                    )
                } else {
                    existing.copy(amount = newAmount)
                }
                val (res, _) = saveTransactionInternal(
                    tx = updatedTx,
                    skipReminderSync = true
                )
                if (res.isFailure) {
                    showMessage("Fatura tutarı güncellenemedi: ${res.exceptionOrNull()?.localizedMessage}")
                    return@launch
                }
                if (markPaid) {
                    financeRepo.resolveReminder(reminder.id)
                    showMessage(
                        "${existing.title} (${FinanceFormatters.formatMoney(newAmount, existing.currency)}) ödendi olarak kaydedildi."
                    )
                } else {
                    // Update the SAME reminder in place — never spawn a second notification!
                    financeRepo.saveReminder(
                        reminder.copy(
                            amount = newAmount,
                            message = "${existing.category} • ${FinanceFormatters.formatMoney(newAmount, existing.currency)} ödeme bekliyor.",
                            resolved = false
                        )
                    )
                    showMessage("Fatura tutarı ${FinanceFormatters.formatMoney(newAmount, existing.currency)} olarak güncellendi.")
                }
            } else {
                financeRepo.patchTransactionFlags(txId, amount = newAmount, amountTry = newAmount)
                financeRepo.resolveReminder(reminder.id)
                showMessage("Fatura tutarı ${FinanceFormatters.formatMoney(newAmount)} olarak güncellendi.")
            }
        }
    }

    // Employment, Salary, Auto-Transfer & Raise Flows
    fun saveProfile(profile: UserProfile) {
        val prevProfile = (userProfileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            financeRepo.updateUserProfile(profile).onSuccess {
                val timingChanged = prevProfile == null ||
                    prevProfile.salaryPayDay != profile.salaryPayDay ||
                    prevProfile.salaryPaidNextMonth != profile.salaryPaidNextMonth ||
                    prevProfile.salaryPayHour != profile.salaryPayHour ||
                    prevProfile.salaryPayMinute != profile.salaryPayMinute
                val entries = (salaryHistoryState.value as? UiState.Success)?.data.orEmpty()
                if (timingChanged && entries.isNotEmpty()) {
                    recalculateSalaryTimeline(entries, profileOverride = profile)
                }
                showMessage("Kişisel ve maaş bilgileri kaydedildi.")
            }.onFailure {
                showMessage("Profil güncellenemedi: ${it.localizedMessage}")
            }
        }
    }

    fun triggerSalaryCheckReminder() {
        val profile = (userProfileState.value as? UiState.Success)?.data ?: return
        val salary = profile.currentSalary ?: 0.0
        if (salary <= 0.0) {
            showMessage("Önce güncel maaş tutarınızı kaydedin.")
            return
        }
        val reminder = ReminderItem(
            userId = currentUserId,
            title = "Maaşınız Yattı mı?",
            message = "Maaşınız hesabınıza işlensin mi? (Tutar gizlilik nedeniyle maskelenmiştir)",
            reminderType = ReminderType.SALARY_CHECK.name,
            relatedId = profile.salaryAccountId,
            amount = salary,
            currency = profile.salaryCurrency ?: "TRY",
            dueDateEpoch = System.currentTimeMillis()
        )
        viewModelScope.launch {
            financeRepo.saveReminder(reminder).onSuccess { newId ->
                showEphemeralBanner(reminder.copy(id = newId))
            }
        }
    }

    private val latestSalaryAccountOverrides = mutableMapOf<String, BankAccount>()

    private fun resolveSalaryAccount(
        accounts: List<BankAccount>,
        preferredId: String?
    ): BankAccount? {
        val active = accounts.filter { !it.deleted && !it.archived }
        if (!preferredId.isNullOrBlank()) {
            active.firstOrNull { it.id == preferredId }?.let { return it }
        }
        return active.firstOrNull { it.salaryAccount }
    }

    fun linkTransactionsToAccount(txs: List<FinanceTransaction>, accountId: String) {
        if (txs.isEmpty() || accountId.isBlank()) return
        viewModelScope.launch {
            val allAccounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
            val acc = allAccounts.firstOrNull { it.id == accountId && !it.deleted && !it.archived } ?: run {
                showMessage("Hedef hesap bulunamadı.")
                return@launch
            }
            var linkedCount = 0
            txs.forEach { tx ->
                if (!tx.accountId.isNullOrBlank()) return@forEach
                val updated = tx.copy(
                    accountId = acc.id,
                    cardLast4 = acc.last4Digits
                )
                val (res, _) = saveTransactionInternal(updated, updateAccountBalance = false)
                if (res.isSuccess) {
                    linkedCount++
                }
            }
            if (linkedCount > 0) {
                showMessage("$linkedCount işlem ${acc.bankName} • ${acc.accountName} ekstresine bağlandı.")
            } else {
                showMessage("Bağlanabilecek işlem bulunamadı.")
            }
        }
    }

    fun confirmSalaryPaid(reminder: ReminderItem) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val amount = reminder.amount ?: profile?.currentSalary ?: 0.0
        if (!amount.isFinite() || amount <= 0.0) {
            showMessage("Maaş tutarı geçerli değil. Lütfen profilinizden güncel maaşı girin.")
            return
        }
        val currency = reminder.currency ?: profile?.salaryCurrency ?: "TRY"
        viewModelScope.launch {
            val rate = tryRateFor(currency)
            val amountTry = if (currency.equals("TRY", ignoreCase = true)) amount else amount * rate
            val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
            val preferredAccountId = reminder.relatedId ?: profile?.salaryAccountId
            val salaryAcc = resolveSalaryAccount(accounts, preferredAccountId)
            val resolvedAccountId = salaryAcc?.id
            val now = System.currentTimeMillis()
            val salaryTx = FinanceTransaction(
                userId = currentUserId,
                kind = "INCOME",
                regular = true,
                title = "Maaş Ödemesi",
                category = "Maaş",
                amount = amount,
                currency = currency,
                amountTry = amountTry,
                accountId = resolvedAccountId,
                cardLast4 = salaryAcc?.last4Digits,
                recordDateEpoch = now,
                invoiceDateEpoch = now,
                paymentDateEpoch = now,
                dueDay = profile?.salaryPayDay,
                hidden = false
            )
            val saveRes = financeRepo.saveTransaction(salaryTx)
            if (saveRes.isFailure) {
                showMessage("Maaş kaydı eklenemedi: ${saveRes.exceptionOrNull()?.localizedMessage}")
                return@launch
            }
            financeRepo.resolveReminder(reminder.id)
            if (salaryAcc != null && amountTry > 0.0) {
                // Apply deposit directly & keep updated account snapshot so chained auto-transfer never reads stale 0 balance
                val updated = applyAccountDeposit(salaryAcc, amountTry)
                latestSalaryAccountOverrides[updated.id] = updated
                showMessage("Maaş ödemesi ${salaryAcc.bankName} • ${salaryAcc.accountName} hesabına işlendi.")
            } else {
                showMessage("Maaş kaydı eklendi ancak maaş hesabı seçilmediği için ekstreye bağlanmadı.")
            }
            val transferAmount = profile?.autoTransferAmount ?: 0.0
            val targetId = profile?.autoTransferTargetId
            val targetAcc = targetId?.let { id -> accounts.firstOrNull { !it.deleted && !it.archived && it.id == id } }
            if (targetAcc != null && transferAmount.isFinite() && transferAmount > 0.0) {
                val transferReminder = ReminderItem(
                    userId = currentUserId,
                    title = "Otomatik Aktarım Yapıldı mı?",
                    message = "Maaş hesabınızdan ${targetAcc.bankName} • ${targetAcc.accountName} hesabına tanımlı ${FinanceFormatters.formatMoney(transferAmount)} otomatik aktarımı onaylıyor musunuz?",
                    reminderType = ReminderType.AUTO_TRANSFER.name,
                    relatedId = targetAcc.id,
                    amount = transferAmount,
                    currency = "TRY",
                    dueDateEpoch = System.currentTimeMillis()
                )
                financeRepo.saveReminder(transferReminder).onSuccess { newId ->
                    showEphemeralBanner(transferReminder.copy(id = newId))
                }
            } else if (!targetId.isNullOrBlank() && transferAmount > 0.0 && targetAcc == null) {
                showMessage("Otomatik aktarım hedef hesabı aktif değil. Lütfen Kariyer & Maaş ayarlarından güncelleyin.")
            }
        }
    }

    fun confirmAutoTransfer(reminder: ReminderItem) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val amount = reminder.amount ?: profile?.autoTransferAmount ?: 0.0
        if (!amount.isFinite() || amount <= 0.0) {
            showMessage("Aktarım tutarı geçerli değil.")
            return
        }
        val currency = reminder.currency ?: "TRY"
        val rate = tryRateFor(currency)
        val amountTry = if (currency.equals("TRY", ignoreCase = true)) amount else amount * rate
        val preferredTargetId = reminder.relatedId ?: profile?.autoTransferTargetId
        viewModelScope.launch {
            val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
            val sourceAcc = resolveSalaryAccount(accounts, profile?.salaryAccountId)
            val targetAcc = preferredTargetId?.let { id ->
                accounts.firstOrNull { !it.deleted && !it.archived && it.id == id }
            }
            if (sourceAcc == null && targetAcc == null) {
                showMessage("Aktarım için kaynak veya hedef hesap bulunamadı. Lütfen Kariyer & Maaş ayarlarından hesapları seçin.")
                return@launch
            }
            if (sourceAcc != null && targetAcc != null && sourceAcc.id == targetAcc.id) {
                showMessage("Kaynak ve hedef hesap aynı olamaz. Lütfen Kariyer & Maaş ayarlarını kontrol edin.")
                return@launch
            }
            val now = System.currentTimeMillis()
            val txRes = financeRepo.saveTransaction(
                FinanceTransaction(
                    userId = currentUserId,
                    kind = "TRANSFER",
                    regular = true,
                    title = "Maaştan Otomatik Aktarım",
                    category = "Otomatik Aktarım",
                    amount = amount,
                    currency = currency,
                    amountTry = amountTry,
                    accountId = sourceAcc?.id,
                    targetAccountId = targetAcc?.id,
                    cardLast4 = sourceAcc?.last4Digits,
                    recordDateEpoch = now,
                    invoiceDateEpoch = now,
                    paymentDateEpoch = now,
                    isPaid = true,
                    autoPay = true,
                    hidden = false
                )
            )
            if (txRes.isFailure) {
                showMessage("Aktarım kaydedilemedi: ${txRes.exceptionOrNull()?.localizedMessage}")
                return@launch
            }
            financeRepo.resolveReminder(reminder.id)
            var updatedSrc: BankAccount? = null
            if (sourceAcc != null) {
                val baseSrc = latestSalaryAccountOverrides.remove(sourceAcc.id) ?: sourceAcc
                updatedSrc = applyAccountExpense(baseSrc, amountTry)
            }
            if (targetAcc != null) {
                val baseTgt = if (updatedSrc != null && updatedSrc.id == targetAcc.id) {
                    updatedSrc
                } else {
                    targetAcc
                }
                applyAccountDeposit(baseTgt, amountTry)
            }
            val msg = when {
                sourceAcc != null && targetAcc != null ->
                    "${sourceAcc.bankName} → ${targetAcc.bankName} aktarımı işlendi ve ekstreye eklendi."
                sourceAcc != null ->
                    "${sourceAcc.bankName} hesabından aktarım işlendi (hedef hesap bulunamadı)."
                targetAcc != null ->
                    "${targetAcc.bankName} hesabına aktarım işlendi (kaynak maaş hesabı bulunamadı)."
                else -> "Otomatik aktarım işlendi."
            }
            showMessage(msg)
        }
    }

    fun firstPaydayEpochForSalaryTier(
        effectiveDateEpoch: Long,
        profileOverride: UserProfile? = null
    ): Long {
        val profile = profileOverride ?: (userProfileState.value as? UiState.Success)?.data
        val payDay = (profile?.salaryPayDay ?: 5).coerceIn(1, 31)
        val payHour = (profile?.salaryPayHour ?: 21).coerceIn(0, 23)
        val payMinute = (profile?.salaryPayMinute ?: 0).coerceIn(0, 59)
        val paidNextMonth = profile?.salaryPaidNextMonth ?: true
        val timeZoneId = prefsState.value.timeZoneId
        return com.example.model.PayrollCalculator.firstPaydayEpochForEffectiveDate(
            effectiveDateEpoch = effectiveDateEpoch,
            payDay = payDay,
            payHour = payHour,
            payMinute = payMinute,
            paidNextMonth = paidNextMonth,
            timeZoneId = timeZoneId
        )
    }

    fun recordSalaryEntry(
        periodLabel: String,
        newSalaryTry: Double,
        effectiveDateEpoch: Long = System.currentTimeMillis(),
        entryId: String = "",
        entryType: String = com.example.model.SalaryEntryType.SALARY.name
    ) {
        viewModelScope.launch {
            val isBonus = entryType.equals(com.example.model.SalaryEntryType.BONUS.name, ignoreCase = true)
            val rateRefEpoch = if (isBonus) effectiveDateEpoch else firstPaydayEpochForSalaryTier(effectiveDateEpoch)
            val rateLookupEpoch = minOf(rateRefEpoch, System.currentTimeMillis())
            val existingEntry = if (entryId.isNotBlank()) {
                (salaryHistoryState.value as? UiState.Success)?.data?.firstOrNull { it.id == entryId }
            } else null
            val usdRate = (lookupHistoricalRateOrNull("USD", rateLookupEpoch)
                ?: existingEntry?.usdRate?.takeIf { it > 0.01 }
                ?: tryRateFor("USD")).coerceAtLeast(1.0)
            val newEntry = SalaryHistoryEntry(
                id = entryId,
                userId = currentUserId,
                periodLabel = periodLabel.ifBlank { FinanceFormatters.formatDate(effectiveDateEpoch) },
                entryType = if (isBonus) com.example.model.SalaryEntryType.BONUS.name else com.example.model.SalaryEntryType.SALARY.name,
                amountTry = newSalaryTry,
                usdRate = usdRate,
                amountUsd = newSalaryTry / usdRate,
                effectiveDateEpoch = effectiveDateEpoch
            )
            financeRepo.saveSalaryHistory(newEntry).onSuccess { savedId ->
                val currentList = (salaryHistoryState.value as? UiState.Success)?.data.orEmpty()
                    .filterNot { it.id == savedId }
                    .plus(newEntry.copy(id = savedId))
                recalculateSalaryTimeline(currentList)
                val msg = when {
                    isBonus && entryId.isBlank() -> "İkramiye kaydı eklendi."
                    isBonus -> "İkramiye kaydı güncellendi."
                    entryId.isBlank() -> "Maaş / zam kaydı eklendi."
                    else -> "Maaş / zam kaydı güncellendi."
                }
                showMessage(msg)
            }.onFailure { err ->
                showMessage("Kayıt başarısız: ${err.localizedMessage}")
            }
        }
    }

    fun deleteSalaryEntry(entryId: String) {
        viewModelScope.launch {
            financeRepo.deleteSalaryHistory(entryId).onSuccess {
                runCatching { financeRepo.deleteTransactionPermanently("salary_sync_$entryId") }
                val remaining = (salaryHistoryState.value as? UiState.Success)?.data.orEmpty()
                    .filterNot { it.id == entryId }
                recalculateSalaryTimeline(remaining)
                showMessage("Kayıt silindi.")
            }
        }
    }

    private suspend fun recalculateSalaryTimeline(
        entries: List<SalaryHistoryEntry>,
        profileOverride: UserProfile? = null
    ) {
        val sorted = entries.sortedBy { it.effectiveDateEpoch }
        var prevTry: Double? = null
        var prevUsd: Double? = null
        val now = System.currentTimeMillis()
        val profile = profileOverride ?: (userProfileState.value as? UiState.Success)?.data
        val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
        val resolvedSalaryAccId = resolveSalaryAccount(accounts, profile?.salaryAccountId)?.id
        sorted.forEach { entry ->
            val bonus = entry.isBonus()
            val txDateEpoch = if (bonus) entry.effectiveDateEpoch else firstPaydayEpochForSalaryTier(entry.effectiveDateEpoch, profileOverride)
            val refreshedRate = (lookupHistoricalRateOrNull("USD", minOf(txDateEpoch, now))
                ?: entry.usdRate.takeIf { it > 0.01 }
                ?: tryRateFor("USD")).coerceAtLeast(1.0)
            val usdAmt = entry.amountTry / refreshedRate
            val prevTryVal = prevTry
            val prevUsdVal = prevUsd
            val pctTry = if (!bonus && prevTryVal != null && prevTryVal > 0.0) ((entry.amountTry - prevTryVal) / prevTryVal) * 100.0 else 0.0
            val pctUsd = if (!bonus && prevUsdVal != null && prevUsdVal > 0.0) ((usdAmt - prevUsdVal) / prevUsdVal) * 100.0 else 0.0
            financeRepo.saveSalaryHistory(
                entry.copy(
                    usdRate = refreshedRate,
                    amountUsd = usdAmt,
                    raisePercentTry = pctTry,
                    raisePercentUsd = pctUsd
                )
            )
            if (entry.id.isNotBlank() && entry.amountTry > 0.0) {
                financeRepo.saveTransaction(
                    FinanceTransaction(
                        id = "salary_sync_${entry.id}",
                        userId = currentUserId,
                        kind = "INCOME",
                        regular = !bonus,
                        title = if (bonus) "İkramiye • ${entry.periodLabel}" else "Maaş • ${entry.periodLabel}",
                        category = if (bonus) "İkramiye" else "Maaş",
                        amount = entry.amountTry,
                        currency = "TRY",
                        amountTry = entry.amountTry,
                        accountId = resolvedSalaryAccId,
                        paymentDateEpoch = txDateEpoch,
                        dueDay = if (bonus) null else profile?.salaryPayDay,
                        hidden = false,
                        notes = if (bonus) "[BONUS_SYNC:${entry.id}]" else "[SALARY_SYNC:${entry.id}]"
                    )
                )
            }
            if (!bonus) {
                prevTry = entry.amountTry
                prevUsd = usdAmt
            }
        }
        val latestSalary = sorted.lastOrNull { !it.isBonus() }
        if (latestSalary != null && profile != null) {
            financeRepo.updateUserProfile(profile.copy(currentSalary = latestSalary.amountTry))
        }
    }

    fun addFamilyMember(name: String, relation: String) {
        viewModelScope.launch {
            financeRepo.addFamilyMember(name, relation)
            showMessage("$name aile listesine eklendi.")
        }
    }

    fun deleteFamilyMember(id: String) {
        viewModelScope.launch { financeRepo.deleteFamilyMember(id) }
    }

    private fun customExpenseCategoryNames(): List<String> =
        prefsState.value.customCategories
            .filter { it.kind == TxKind.EXPENSE.name }
            .map { it.name }

    fun updateTransactionLineItems(
        tx: FinanceTransaction,
        items: List<com.example.model.ReceiptLineItem>
    ) {
        val encoded = com.example.model.ReceiptLineItemCodec.encode(items)
        val updated = tx.copy(lineItemsJson = encoded)
        viewModelScope.launch {
            financeRepo.saveTransaction(updated).onSuccess {
                showMessage("Fiş ürün satırları güncellendi.")
            }.onFailure { err ->
                showMessage("Fiş satırları kaydedilemedi: ${err.localizedMessage ?: "Bilinmeyen hata"}")
            }
        }
    }

    private suspend fun refineOnlineReceiptVat(
        onlineRes: Result<ParsedReceiptResult>,
        bitmaps: List<Bitmap>? = null,
        rawText: String? = null
    ): Result<ParsedReceiptResult> {
        val parsed = onlineRes.getOrNull() ?: return onlineRes
        val standardRates = listOf(1.0, 8.0, 10.0, 18.0, 20.0)
        val looksLikeSingleRateGuess = parsed.currency == "TRY" && parsed.totalAmount > 0.0 && (
            parsed.vatAmount <= 0.0 || standardRates.any { rate ->
                kotlin.math.abs(parsed.vatRate - rate) <= 0.05 &&
                    kotlin.math.abs(parsed.vatAmount - (parsed.totalAmount * rate / (100.0 + rate))) <= 0.25
            }
        )
        val needsLineItems = parsed.lineItems.isEmpty()
        val needsCardLast4 = parsed.cardLast4.filter { it.isDigit() }.length != 4
        if (!looksLikeSingleRateGuess && !needsLineItems && !needsCardLast4) return onlineRes
        val hint = when {
            !bitmaps.isNullOrEmpty() -> LocalDocumentOcrParser.extractSummaryVatHintFromBitmaps(bitmaps)
            !rawText.isNullOrBlank() -> LocalDocumentOcrParser.extractExplicitSummaryVatHint(rawText)
            else -> null
        } ?: return onlineRes
        var refined = parsed
        if (looksLikeSingleRateGuess &&
            hint.vatAmount > 0.0 &&
            hint.vatAmount < parsed.totalAmount &&
            kotlin.math.abs(hint.totalAmount - parsed.totalAmount) <= 0.05 &&
            kotlin.math.abs(hint.vatAmount - parsed.vatAmount) > 0.05
        ) {
            refined = refined.copy(
                vatAmount = hint.vatAmount,
                vatRate = hint.effectiveRate
            )
        }
        if (needsLineItems && hint.lineItems.isNotEmpty()) {
            refined = refined.copy(lineItems = hint.lineItems)
        }
        if (needsCardLast4 && hint.cardLast4.length == 4) {
            refined = refined.copy(cardLast4 = hint.cardLast4)
        }
        return Result.success(refined)
    }

    private suspend fun learnFromOnlineReceiptScan(
        parsed: ParsedReceiptResult,
        bitmaps: List<Bitmap>? = null,
        rawText: String? = null
    ) {
        val ocrText = when {
            !rawText.isNullOrBlank() -> rawText
            !bitmaps.isNullOrEmpty() -> runCatching { LocalDocumentOcrParser.recognizeTextFromBitmaps(bitmaps) }.getOrNull().orEmpty()
            else -> ""
        }
        if (ocrText.isBlank()) return
        val learned = LocalDocumentOcrParser.learnTemplateFromOnlineScan(ocrText, parsed) ?: return
        val updated = com.example.model.ScanLearningCodec.upsertTemplate(
            existing = prefsState.value.learnedScanTemplates,
            incoming = learned
        )
        prefsRepo.saveLearnedScanTemplates(updated)
    }

    private suspend fun recordScanHistoryEntry(
        parsed: ParsedReceiptResult,
        engineCode: String,
        isDuplicate: Boolean,
        matchedAccountLabel: String = "",
        detail: String = ""
    ) {
        val statusCode = when {
            isDuplicate -> "DUPLICATE"
            matchedAccountLabel.isNotBlank() -> "MATCHED_ORDER"
            engineCode == "ONLINE" -> "LEARNED_RULE"
            else -> "OK"
        }
        val entry = com.example.model.ScanHistoryEntry(
            id = UUID.randomUUID().toString(),
            timestampEpoch = System.currentTimeMillis(),
            merchant = parsed.merchant.ifBlank { "Fiş / Fatura" },
            amount = parsed.totalAmount,
            currency = parsed.currency.ifBlank { "TRY" },
            engine = engineCode,
            status = statusCode,
            detail = detail,
            invoiceNo = parsed.invoiceNo,
            contractNo = parsed.contractNo,
            matchedAccountLabel = matchedAccountLabel
        )
        val updated = (listOf(entry) + prefsState.value.scanHistory).take(40)
        prefsRepo.saveScanHistory(updated)
    }

    fun clearScanHistory() {
        viewModelScope.launch {
            prefsRepo.saveScanHistory(emptyList())
            showMessage("Tarama geçmişi temizlendi.")
        }
    }

    fun clearLearnedScanTemplates() {
        viewModelScope.launch {
            prefsRepo.saveLearnedScanTemplates(emptyList())
            showMessage("Öğrenilen tarama kuralları sıfırlandı.")
        }
    }

    private fun applyStandingOrderMatch(
        parsed: ParsedReceiptResult
    ): Pair<ParsedReceiptResult, com.example.model.StandingOrderMatch?> {
        val existingTx = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
        val match = com.example.model.StandingOrderAccountMatcher.matchForParsedReceipt(
            parsed = parsed,
            existingTransactions = existingTx,
            accounts = accounts
        ) ?: return parsed to null

        val enriched = parsed.copy(
            cardLast4 = parsed.cardLast4.takeIf { it.filter(Char::isDigit).length == 4 }
                ?: match.cardLast4.orEmpty(),
            isRegular = parsed.isRegular || match.regular || match.autoPay,
            utilityProvider = parsed.utilityProvider.ifBlank { match.utilityProvider.orEmpty() },
            category = if (parsed.category.isBlank() || parsed.category == "Diğer") {
                match.category ?: parsed.category
            } else parsed.category
        )
        return enriched to match
    }

    // AI Assistant & Receipt Scanner (Online Gemini + Unlimited Offline On-Device OCR)
    fun scanReceiptBitmaps(bitmaps: List<Bitmap>, sourceHint: String = "") {
        receiptScanJob?.cancel()
        receiptScanJob = viewModelScope.launch {
            _receiptScanState.value = ReceiptScanUiState.Scanning(current = 1, total = 1, currentLabel = sourceHint)
            _lastStandingOrderMatch.value = null
            val customCats = customExpenseCategoryNames()
            val templates = prefsState.value.learnedScanTemplates
            var engineCode = "OFFLINE"
            val result = if (shouldUseOfflineScan()) {
                engineCode = "OFFLINE"
                _lastReceiptScanEngine.value = "Çevrimdışı Yerel OCR (Limitsiz)"
                LocalDocumentOcrParser.parseReceiptFromBitmaps(
                    bitmaps = bitmaps,
                    sourceHint = sourceHint,
                    customCategories = customCats,
                    learnedTemplates = templates
                )
            } else {
                val onlineRes = aiRepo.scanReceiptBitmaps(bitmaps, customCats)
                if (onlineRes.isSuccess) {
                    engineCode = "ONLINE"
                    _lastReceiptScanEngine.value = "Çevrimiçi (Gemini)"
                    val refinedRes = refineOnlineReceiptVat(onlineRes, bitmaps = bitmaps)
                    refinedRes.getOrNull()?.let { learnFromOnlineReceiptScan(it, bitmaps = bitmaps) }
                    refinedRes
                } else {
                    engineCode = "FALLBACK"
                    _lastReceiptScanEngine.value = "Çevrimdışı Yerel OCR (Otomatik Yedek)"
                    LocalDocumentOcrParser.parseReceiptFromBitmaps(
                        bitmaps = bitmaps,
                        sourceHint = sourceHint,
                        customCategories = customCats,
                        learnedTemplates = templates
                    )
                }
            }
            handleReceiptScanResult(result, engineCode = engineCode)
        }
    }

    fun scanReceiptHtmlText(htmlText: String, sourceHint: String = "") {
        receiptScanJob?.cancel()
        receiptScanJob = viewModelScope.launch {
            _receiptScanState.value = ReceiptScanUiState.Scanning(current = 1, total = 1, currentLabel = sourceHint)
            _lastStandingOrderMatch.value = null
            val customCats = customExpenseCategoryNames()
            val templates = prefsState.value.learnedScanTemplates
            var engineCode = "OFFLINE"
            val result = if (shouldUseOfflineScan()) {
                engineCode = "OFFLINE"
                _lastReceiptScanEngine.value = "Çevrimdışı Yerel Analiz (Limitsiz)"
                LocalDocumentOcrParser.parseReceiptFromText(
                    rawText = htmlText,
                    sourceHint = sourceHint,
                    customCategories = customCats,
                    learnedTemplates = templates
                )
            } else {
                val onlineRes = aiRepo.scanReceiptHtmlText(htmlText, customCats)
                if (onlineRes.isSuccess) {
                    engineCode = "ONLINE"
                    _lastReceiptScanEngine.value = "Çevrimiçi (Gemini)"
                    val refinedRes = refineOnlineReceiptVat(onlineRes, rawText = htmlText)
                    refinedRes.getOrNull()?.let { learnFromOnlineReceiptScan(it, rawText = htmlText) }
                    refinedRes
                } else {
                    engineCode = "FALLBACK"
                    _lastReceiptScanEngine.value = "Çevrimdışı Yerel Analiz (Otomatik Yedek)"
                    LocalDocumentOcrParser.parseReceiptFromText(
                        rawText = htmlText,
                        sourceHint = sourceHint,
                        customCategories = customCats,
                        learnedTemplates = templates
                    )
                }
            }
            handleReceiptScanResult(result, engineCode = engineCode)
        }
    }

    fun scanReceiptBatchUris(
        context: Context,
        uris: List<android.net.Uri>,
        kind: ReceiptBatchKind
    ) {
        if (uris.isEmpty()) return
        receiptScanJob?.cancel()
        receiptScanJob = viewModelScope.launch {
            val total = uris.size
            val existingTx = (transactionsState.value as? UiState.Success)?.data.orEmpty()
            val duplicatePool = existingTx
                .filter { !it.deleted && it.kind == "EXPENSE" }
                .map { it.toReceiptCandidate() }
                .toMutableList()
            val scannedItems = mutableListOf<BatchReceiptItem>()
            var failedCount = 0
            var usedOnline = false
            var usedOffline = false
            var usedFallback = false
            val customCats = customExpenseCategoryNames()
            val learnedTemplates = prefsState.value.learnedScanTemplates

            uris.forEachIndexed { idx, uri ->
                val displayName = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.data.DeviceBridge.getDisplayName(context, uri)
                } ?: "${kind.name} #${idx + 1}"
                _receiptScanState.value = ReceiptScanUiState.Scanning(
                    current = idx + 1,
                    total = total,
                    currentLabel = displayName
                )
                val preferLocalNow = shouldUseOfflineScan() || aiRepo.isInQuotaCooldown()
                var itemEngine = "OFFLINE"
                val scanResult = try {
                    when (kind) {
                        ReceiptBatchKind.IMAGE -> {
                            val bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                com.example.data.DeviceBridge.decodeScaledBitmap(context, uri, maxDim = 2048)
                            }
                            if (bmp == null) {
                                Result.failure(IllegalStateException("Görsel okunamadı."))
                            } else if (preferLocalNow) {
                                usedOffline = true
                                itemEngine = "OFFLINE"
                                LocalDocumentOcrParser.parseReceiptFromBitmaps(listOf(bmp), sourceHint = displayName, customCategories = customCats, learnedTemplates = learnedTemplates)
                            } else {
                                val online = aiRepo.scanReceiptBitmaps(listOf(bmp), customCats)
                                if (online.isSuccess) {
                                    usedOnline = true
                                    itemEngine = "ONLINE"
                                    val refinedRes = refineOnlineReceiptVat(online, bitmaps = listOf(bmp))
                                    refinedRes.getOrNull()?.let { learnFromOnlineReceiptScan(it, bitmaps = listOf(bmp)) }
                                    refinedRes
                                } else {
                                    usedFallback = true
                                    usedOffline = true
                                    itemEngine = "FALLBACK"
                                    LocalDocumentOcrParser.parseReceiptFromBitmaps(listOf(bmp), sourceHint = displayName, customCategories = customCats, learnedTemplates = learnedTemplates)
                                }
                            }
                        }
                        ReceiptBatchKind.PDF -> {
                            val pages = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                com.example.data.DeviceBridge.renderPdfPagesToBitmaps(context, uri, maxPages = 4)
                            }
                            if (pages.isEmpty()) {
                                Result.failure(IllegalStateException("PDF işlenemedi."))
                            } else if (preferLocalNow) {
                                usedOffline = true
                                itemEngine = "OFFLINE"
                                LocalDocumentOcrParser.parseReceiptFromBitmaps(pages, sourceHint = displayName, customCategories = customCats, learnedTemplates = learnedTemplates)
                            } else {
                                val online = aiRepo.scanReceiptBitmaps(pages, customCats)
                                if (online.isSuccess) {
                                    usedOnline = true
                                    itemEngine = "ONLINE"
                                    val refinedRes = refineOnlineReceiptVat(online, bitmaps = pages)
                                    refinedRes.getOrNull()?.let { learnFromOnlineReceiptScan(it, bitmaps = pages) }
                                    refinedRes
                                } else {
                                    usedFallback = true
                                    usedOffline = true
                                    itemEngine = "FALLBACK"
                                    LocalDocumentOcrParser.parseReceiptFromBitmaps(pages, sourceHint = displayName, customCategories = customCats, learnedTemplates = learnedTemplates)
                                }
                            }
                        }
                        ReceiptBatchKind.HTML -> {
                            val text = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                com.example.data.DeviceBridge.readHtmlInvoiceText(context, uri)
                            }
                            if (text.isNullOrBlank()) {
                                Result.failure(IllegalStateException("HTML okunamadı."))
                            } else if (preferLocalNow) {
                                usedOffline = true
                                itemEngine = "OFFLINE"
                                LocalDocumentOcrParser.parseReceiptFromText(text, sourceHint = displayName, customCategories = customCats, learnedTemplates = learnedTemplates)
                            } else {
                                val online = aiRepo.scanReceiptHtmlText(text, customCats)
                                if (online.isSuccess) {
                                    usedOnline = true
                                    itemEngine = "ONLINE"
                                    val refinedRes = refineOnlineReceiptVat(online, rawText = text)
                                    refinedRes.getOrNull()?.let { learnFromOnlineReceiptScan(it, rawText = text) }
                                    refinedRes
                                } else {
                                    usedFallback = true
                                    usedOffline = true
                                    itemEngine = "FALLBACK"
                                    LocalDocumentOcrParser.parseReceiptFromText(text, sourceHint = displayName, customCategories = customCats, learnedTemplates = learnedTemplates)
                                }
                            }
                        }
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.failure(e)
                }

                val rawParsed = scanResult.getOrNull()
                if (rawParsed != null) {
                    val (parsed, orderMatch) = applyStandingOrderMatch(rawParsed)
                    val candidate = parsed.toReceiptCandidate()
                    val dupMatch = com.example.model.ReceiptDuplicateMatcher.findDuplicate(
                        candidate = candidate,
                        existing = duplicatePool,
                        timeZoneId = prefsState.value.timeZoneId
                    )
                    duplicatePool.add(candidate)
                    val stamped = parsed.copy(
                        isDuplicate = dupMatch != null,
                        duplicateReason = dupMatch?.reasonTr.orEmpty(),
                        duplicateReasonEn = dupMatch?.reasonEn.orEmpty()
                    )
                    recordScanHistoryEntry(
                        parsed = stamped,
                        engineCode = itemEngine,
                        isDuplicate = dupMatch != null,
                        matchedAccountLabel = orderMatch?.accountLabel.orEmpty(),
                        detail = dupMatch?.reasonTr ?: orderMatch?.matchReasonTr.orEmpty()
                    )
                    if (total == 1) {
                        _lastStandingOrderMatch.value = orderMatch
                    }
                    scannedItems += BatchReceiptItem(
                        id = UUID.randomUUID().toString(),
                        sourceName = displayName,
                        result = stamped,
                        assignedAccountId = orderMatch?.accountId,
                        assignedFamilyMember = orderMatch?.familyMember
                    )
                } else {
                    failedCount++
                }
            }

            _lastReceiptScanEngine.value = when {
                usedOnline && usedOffline -> "Çevrimiçi + Yerel OCR Yedeği (Limitsiz)"
                usedFallback -> "Çevrimdışı Yerel OCR (Otomatik Yedek)"
                usedOffline -> "Çevrimdışı Yerel OCR (Limitsiz)"
                usedOnline -> "Çevrimiçi (Gemini)"
                else -> null
            }

            when {
                scannedItems.isEmpty() -> {
                    _receiptScanState.value = ReceiptScanUiState.Error(
                        if (total == 1) "Seçilen fiş/fatura okunamadı. Daha net bir görsel veya metin içeren PDF/HTML deneyin."
                        else "Seçilen $total dosya okunamadı veya taranamadı."
                    )
                }
                scannedItems.size == 1 && failedCount == 0 && total == 1 -> {
                    _receiptScanState.value = ReceiptScanUiState.Success(scannedItems.first().result)
                }
                else -> {
                    _receiptScanState.value = ReceiptScanUiState.BatchSuccess(
                        items = scannedItems,
                        failedCount = failedCount
                    )
                }
            }
        }
    }

    fun toggleBatchReceiptSelection(itemId: String) {
        val current = _receiptScanState.value as? ReceiptScanUiState.BatchSuccess ?: return
        _receiptScanState.value = current.copy(
            items = current.items.map {
                if (it.id == itemId) it.copy(selected = !it.selected) else it
            }
        )
    }

    fun setAllBatchReceiptsSelected(selected: Boolean) {
        val current = _receiptScanState.value as? ReceiptScanUiState.BatchSuccess ?: return
        _receiptScanState.value = current.copy(
            items = current.items.map { it.copy(selected = selected) }
        )
    }

    fun removeBatchReceiptItem(itemId: String) {
        val current = _receiptScanState.value as? ReceiptScanUiState.BatchSuccess ?: return
        val remaining = current.items.filterNot { it.id == itemId }
        _receiptScanState.value = if (remaining.isEmpty()) {
            ReceiptScanUiState.Idle
        } else {
            current.copy(items = remaining)
        }
    }

    fun updateBatchReceiptAccount(itemId: String, accountId: String?) {
        val current = _receiptScanState.value as? ReceiptScanUiState.BatchSuccess ?: return
        _receiptScanState.value = current.copy(
            items = current.items.map {
                if (it.id == itemId) it.copy(assignedAccountId = accountId) else it
            }
        )
    }

    fun applyAccountToSelectedBatchReceipts(accountId: String?) {
        val current = _receiptScanState.value as? ReceiptScanUiState.BatchSuccess ?: return
        _receiptScanState.value = current.copy(
            items = current.items.map {
                if (it.selected) it.copy(assignedAccountId = accountId) else it
            }
        )
    }

    fun updateBatchReceiptFamily(itemId: String, familyMember: String?) {
        val current = _receiptScanState.value as? ReceiptScanUiState.BatchSuccess ?: return
        _receiptScanState.value = current.copy(
            items = current.items.map {
                if (it.id == itemId) it.copy(assignedFamilyMember = familyMember) else it
            }
        )
    }

    fun applyFamilyToSelectedBatchReceipts(familyMember: String?) {
        val current = _receiptScanState.value as? ReceiptScanUiState.BatchSuccess ?: return
        _receiptScanState.value = current.copy(
            items = current.items.map {
                if (it.selected) it.copy(assignedFamilyMember = familyMember) else it
            }
        )
    }

    fun updateBatchReceiptItem(
        itemId: String,
        updatedResult: ParsedReceiptResult,
        accountId: String?,
        familyMember: String?
    ) {
        val current = _receiptScanState.value as? ReceiptScanUiState.BatchSuccess ?: return
        val existingCandidates = (transactionsState.value as? UiState.Success)?.data.orEmpty()
            .filter { !it.deleted && it.kind == "EXPENSE" }
            .map { it.toReceiptCandidate() }
        val otherBatchCandidates = current.items
            .filter { it.id != itemId }
            .map { it.result.toReceiptCandidate(id = "batch_${it.id}") }
        val dupMatch = com.example.model.ReceiptDuplicateMatcher.findDuplicate(
            candidate = updatedResult.toReceiptCandidate(id = "batch_$itemId"),
            existing = existingCandidates + otherBatchCandidates,
            timeZoneId = prefsState.value.timeZoneId
        )
        val stampedResult = updatedResult.copy(
            isDuplicate = dupMatch != null,
            duplicateReason = dupMatch?.reasonTr.orEmpty(),
            duplicateReasonEn = dupMatch?.reasonEn.orEmpty()
        )
        _receiptScanState.value = current.copy(
            items = current.items.map {
                if (it.id == itemId) {
                    it.copy(
                        result = stampedResult,
                        assignedAccountId = accountId,
                        assignedFamilyMember = familyMember
                    )
                } else it
            }
        )
    }

    fun scanLoanPaymentPlanUri(
        context: Context,
        uri: Uri,
        isImage: Boolean
    ) {
        loanPlanScanJob?.cancel()
        loanPlanScanJob = viewModelScope.launch {
            val displayName = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.example.data.DeviceBridge.getDisplayName(context, uri)
            } ?: "ödeme_planı"
            _loanPlanScanState.value = LoanPlanScanUiState.Scanning(displayName)

            val useOffline = shouldUseOfflineScan()
            val result = try {
                val lowerName = displayName.lowercase()
                val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
                when {
                    isImage || mime.startsWith("image/") -> {
                        val bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            com.example.data.DeviceBridge.decodeScaledBitmap(context, uri, maxDim = 1600)
                        }
                        if (bmp == null) {
                            Result.failure(IllegalStateException("Seçilen görsel okunamadı."))
                        } else if (useOffline) {
                            LocalDocumentOcrParser.parseLoanPaymentPlanOffline("Dosya Adı: $displayName", listOf(bmp))
                        } else {
                            aiRepo.parseLoanPaymentPlan("Dosya Adı: $displayName", listOf(bmp)).recoverCatching {
                                LocalDocumentOcrParser.parseLoanPaymentPlanOffline("Dosya Adı: $displayName", listOf(bmp)).getOrThrow()
                            }
                        }
                    }
                    mime.contains("html") || lowerName.endsWith(".html") || lowerName.endsWith(".htm") -> {
                        val htmlText = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            com.example.data.DeviceBridge.readHtmlInvoiceText(context, uri)
                        }
                        if (htmlText.isNullOrBlank()) {
                            Result.failure(IllegalStateException("HTML ödeme planı okunamadı."))
                        } else if (useOffline) {
                            LocalDocumentOcrParser.parseLoanPaymentPlanOffline("Dosya Adı: $displayName\n\n$htmlText", emptyList())
                        } else {
                            aiRepo.parseLoanPaymentPlan("Dosya Adı: $displayName\n\n$htmlText", emptyList()).recoverCatching {
                                LocalDocumentOcrParser.parseLoanPaymentPlanOffline("Dosya Adı: $displayName\n\n$htmlText", emptyList()).getOrThrow()
                            }
                        }
                    }
                    mime.contains("pdf") || lowerName.endsWith(".pdf") -> {
                        val (pdfBytes, fallbackPages) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            val bytes = com.example.data.DeviceBridge.readPdfBytes(context, uri)
                            val pages = com.example.data.DeviceBridge.renderPdfPagesToBitmaps(context, uri, maxPages = 8)
                            bytes to pages
                        }
                        if (pdfBytes == null && fallbackPages.isEmpty()) {
                            Result.failure(IllegalStateException("PDF ödeme planı okunamadı."))
                        } else if (useOffline) {
                            LocalDocumentOcrParser.parseLoanPaymentPlanOffline("Dosya Adı: $displayName", fallbackPages)
                        } else {
                            aiRepo.parseLoanPaymentPlan(
                                rawText = "Dosya Adı: $displayName",
                                bitmaps = fallbackPages,
                                pdfBytes = pdfBytes
                            ).recoverCatching {
                                LocalDocumentOcrParser.parseLoanPaymentPlanOffline("Dosya Adı: $displayName", fallbackPages).getOrThrow()
                            }
                        }
                    }
                    else -> {
                        val payloadResult = StatementScannerHelper.extractStatementPayload(
                            context = context,
                            uri = uri,
                            maxPages = 8
                        )
                        val payload = payloadResult.getOrNull()
                        if (payload == null) {
                            Result.failure(
                                payloadResult.exceptionOrNull()
                                    ?: IllegalStateException("Ödeme planı dosyası okunamadı.")
                            )
                        } else if (useOffline) {
                            LocalDocumentOcrParser.parseLoanPaymentPlanOffline(payload.rawText, payload.bitmaps)
                        } else {
                            aiRepo.parseLoanPaymentPlan(payload.rawText, payload.bitmaps).recoverCatching {
                                LocalDocumentOcrParser.parseLoanPaymentPlanOffline(payload.rawText, payload.bitmaps).getOrThrow()
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Loan plan scan error", e)
                Result.failure(e)
            }

            result.onSuccess { plan ->
                _loanPlanScanState.value = LoanPlanScanUiState.Success(plan = plan, sourceName = displayName)
            }.onFailure { err ->
                _loanPlanScanState.value = LoanPlanScanUiState.Error(
                    err.localizedMessage ?: "Kredi ödeme planı analiz edilemedi."
                )
            }
        }
    }

    fun clearLoanPlanScan() {
        loanPlanScanJob?.cancel()
        _loanPlanScanState.value = LoanPlanScanUiState.Idle
    }

    fun scanSalaryHistoryUri(context: Context, uri: Uri, isImage: Boolean = false) {
        salaryImportJob?.cancel()
        salaryImportJob = viewModelScope.launch {
            val displayName = com.example.data.DeviceBridge.getDisplayName(context, uri)
                ?.ifBlank { "Maaş Tablosu" } ?: "Maaş Tablosu"
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
            val lowerName = displayName.lowercase()
            _salaryImportState.value = SalaryImportUiState.Scanning(displayName)
            val useOffline = shouldUseOfflineScan()
            val result = try {
                when {
                    isImage || mime.startsWith("image/") || lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") || lowerName.endsWith(".png") || lowerName.endsWith(".webp") -> {
                        val bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            com.example.data.DeviceBridge.decodeScaledBitmap(context, uri, maxDim = 1800)
                        }
                        if (bmp == null) {
                            Result.failure(IllegalStateException("Görsel okunamadı."))
                        } else if (useOffline) {
                            LocalDocumentOcrParser.parseSalaryHistoryOffline(rawText = "Dosya: $displayName", bitmaps = listOf(bmp))
                        } else {
                            aiRepo.parseSalaryHistoryDocument(rawText = "Dosya: $displayName", bitmaps = listOf(bmp)).recoverCatching {
                                LocalDocumentOcrParser.parseSalaryHistoryOffline(rawText = "Dosya: $displayName", bitmaps = listOf(bmp)).getOrThrow()
                            }
                        }
                    }
                    mime.contains("pdf") || lowerName.endsWith(".pdf") -> {
                        val (pdfBytes, fallbackPages) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            val bytes = com.example.data.DeviceBridge.readPdfBytes(context, uri)
                            val pages = com.example.data.DeviceBridge.renderPdfPagesToBitmaps(context, uri, maxPages = 10)
                            bytes to pages
                        }
                        if (pdfBytes == null && fallbackPages.isEmpty()) {
                            Result.failure(IllegalStateException("PDF dosyası okunamadı. Dosya şifreli veya bozuk olabilir."))
                        } else if (useOffline) {
                            LocalDocumentOcrParser.parseSalaryHistoryOffline(rawText = "Dosya Adı: $displayName", bitmaps = fallbackPages)
                        } else {
                            aiRepo.parseSalaryHistoryDocument(
                                rawText = "Dosya Adı: $displayName",
                                bitmaps = fallbackPages,
                                pdfBytes = pdfBytes
                            ).recoverCatching {
                                LocalDocumentOcrParser.parseSalaryHistoryOffline(rawText = "Dosya Adı: $displayName", bitmaps = fallbackPages).getOrThrow()
                            }
                        }
                    }
                    else -> {
                        val payloadResult = StatementScannerHelper.extractStatementPayload(
                            context = context,
                            uri = uri,
                            maxPages = 10
                        )
                        val payload = payloadResult.getOrNull()
                        if (payload == null) {
                            Result.failure(
                                payloadResult.exceptionOrNull()
                                    ?: IllegalStateException("Dosya okunamadı.")
                            )
                        } else if (useOffline) {
                            LocalDocumentOcrParser.parseSalaryHistoryOffline(payload.rawText, payload.bitmaps)
                        } else {
                            aiRepo.parseSalaryHistoryDocument(payload.rawText, payload.bitmaps).recoverCatching {
                                LocalDocumentOcrParser.parseSalaryHistoryOffline(payload.rawText, payload.bitmaps).getOrThrow()
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Salary import scan error", e)
                Result.failure(e)
            }
            result.onSuccess { entries ->
                _salaryImportState.value = SalaryImportUiState.Success(entries = entries, sourceName = displayName)
            }.onFailure { err ->
                _salaryImportState.value = SalaryImportUiState.Error(
                    err.localizedMessage ?: "Maaş tablosu analiz edilemedi."
                )
            }
        }
    }

    fun importSalaryEntriesBatch(entries: List<ParsedSalaryImportEntry>, onDone: () -> Unit = {}) {
        if (entries.isEmpty()) return
        viewModelScope.launch {
            _salaryImportState.value = SalaryImportUiState.Saving(entries.size)
            val existing = (salaryHistoryState.value as? UiState.Success)?.data.orEmpty().toMutableList()
            val fallbackUsd = tryRateFor("USD").coerceAtLeast(1.0)
            var savedCount = 0
            var firstError: Throwable? = null

            entries.sortedBy { it.effectiveDateEpoch }.forEach { item ->
                val newEntry = SalaryHistoryEntry(
                    userId = currentUserId,
                    periodLabel = item.periodLabel.ifBlank { FinanceFormatters.formatDate(item.effectiveDateEpoch) },
                    amountTry = item.amountTry,
                    usdRate = fallbackUsd,
                    amountUsd = item.amountTry / fallbackUsd,
                    effectiveDateEpoch = item.effectiveDateEpoch
                )
                financeRepo.saveSalaryHistory(newEntry).onSuccess { savedId ->
                    existing.removeAll { it.id == savedId }
                    existing += newEntry.copy(id = savedId)
                    savedCount++
                }.onFailure { err ->
                    if (firstError == null) firstError = err
                }
            }

            if (savedCount == 0) {
                val msg = firstError?.localizedMessage ?: "Maaş kayıtları kaydedilemedi."
                _salaryImportState.value = SalaryImportUiState.Error(msg)
                showMessage(msg)
                return@launch
            }

            recalculateSalaryTimeline(existing)
            _salaryImportState.value = SalaryImportUiState.Idle
            val suffix = if (savedCount < entries.size) " (${entries.size - savedCount} kayıt eklenemedi)" else ""
            showMessage("$savedCount maaş/zam dönemi içe aktarıldı ve düzenli gelirlere eklendi.$suffix")
            onDone()
        }
    }

    fun clearSalaryImportScan() {
        salaryImportJob?.cancel()
        _salaryImportState.value = SalaryImportUiState.Idle
    }

    fun saveTransactionsBatch(
        txs: List<FinanceTransaction>,
        updateAccountBalance: Boolean? = null,
        onDone: (Int) -> Unit = {}
    ) {
        if (txs.isEmpty()) return
        viewModelScope.launch {
            var savedCount = 0
            var skippedBalanceCount = 0
            val accountsSnapshot = (accountsState.value as? UiState.Success)?.data.orEmpty()
            val expenseTotalsByAccountId = mutableMapOf<String, Double>()
            txs.forEach { tx ->
                val rate = tryRateFor(tx.currency)
                val computedTry = if (tx.currency == "TRY") tx.amount else tx.amount * rate
                val incomingVatTry = if (tx.currency == "TRY") tx.vatAmount else tx.vatAmount * rate
                val computedVat = when {
                    incomingVatTry > 0.0 && incomingVatTry < computedTry -> incomingVatTry
                    tx.vatRate > 0.0 -> computedTry * tx.vatRate / (100.0 + tx.vatRate)
                    else -> 0.0
                }
                val computedVatRate = when {
                    tx.vatRate > 0.0 -> tx.vatRate
                    computedVat > 0.0 && computedTry > computedVat -> Math.round((computedVat / (computedTry - computedVat)) * 10000.0) / 100.0
                    else -> 0.0
                }
                val matchedAccount = tx.accountId?.let { id -> accountsSnapshot.firstOrNull { it.id == id } }
                    ?: tx.cardLast4?.takeIf { it.length == 4 }?.let { last4 ->
                        accountsSnapshot.firstOrNull { it.last4Digits == last4 }
                    }
                val utilityReady = enrichUtilityTransaction(tx)
                val enriched = utilityReady.copy(
                    userId = currentUserId,
                    amountTry = computedTry,
                    vatRate = computedVatRate,
                    vatAmount = computedVat,
                    accountId = matchedAccount?.id ?: utilityReady.accountId
                )
                financeRepo.saveTransaction(enriched).onSuccess {
                    savedCount++
                    if (matchedAccount != null && enriched.amountTry > 0 && enriched.kind == "EXPENSE") {
                        val shouldUpdate = updateAccountBalance ?: shouldTxAffectAccountBalance(
                            tx = enriched,
                            account = matchedAccount,
                            timeZoneId = prefsState.value.timeZoneId
                        )
                        if (shouldUpdate) {
                            expenseTotalsByAccountId[matchedAccount.id] =
                                (expenseTotalsByAccountId[matchedAccount.id] ?: 0.0) + enriched.amountTry
                        } else {
                            skippedBalanceCount++
                        }
                    }
                }
            }
            expenseTotalsByAccountId.forEach { (accountId, totalExpense) ->
                accountsSnapshot.firstOrNull { it.id == accountId }?.let { account ->
                    applyAccountExpense(account, totalExpense)
                }
            }
            if (savedCount > 0) {
                if (skippedBalanceCount > 0) {
                    showMessage("$savedCount adet fatura kaydedildi ($skippedBalanceCount geçmiş dönem borca yansıtılmadı).")
                } else {
                    showMessage("$savedCount adet fatura / gider kaydedildi.")
                }
            } else {
                showMessage("Kayıtlar eklenemedi.")
            }
            onDone(savedCount)
        }
    }

    private fun handleReceiptScanResult(res: Result<ParsedReceiptResult>, engineCode: String = "OFFLINE") {
        res.onSuccess { rawParsed ->
            val (parsed, orderMatch) = applyStandingOrderMatch(rawParsed)
            _lastStandingOrderMatch.value = orderMatch
            val dupMatch = findDuplicateForParsed(parsed)
            val stamped = parsed.copy(
                isDuplicate = dupMatch != null,
                duplicateReason = dupMatch?.reasonTr.orEmpty(),
                duplicateReasonEn = dupMatch?.reasonEn.orEmpty()
            )
            _receiptScanState.value = ReceiptScanUiState.Success(stamped)
            viewModelScope.launch {
                recordScanHistoryEntry(
                    parsed = stamped,
                    engineCode = engineCode,
                    isDuplicate = dupMatch != null,
                    matchedAccountLabel = orderMatch?.accountLabel.orEmpty(),
                    detail = dupMatch?.reasonTr ?: orderMatch?.matchReasonTr.orEmpty()
                )
            }
        }.onFailure { err ->
            _lastStandingOrderMatch.value = null
            _receiptScanState.value = ReceiptScanUiState.Error(
                err.localizedMessage ?: "Fiş/fatura taranamadı."
            )
        }
    }

    fun findDuplicateForParsed(
        parsed: ParsedReceiptResult,
        overrideDateEpoch: Long? = null
    ): com.example.model.DuplicateMatchResult? = findDuplicateReceipt(
        parsed.toReceiptCandidate(overrideDateEpoch = overrideDateEpoch)
    )

    fun findDuplicateReceipt(
        candidate: com.example.model.ReceiptCandidate,
        excludeTxId: String? = null
    ): com.example.model.DuplicateMatchResult? {
        val existingTx = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val existingCandidates = existingTx
            .filter { !it.deleted && it.kind == "EXPENSE" && (excludeTxId == null || it.id != excludeTxId) }
            .map { it.toReceiptCandidate() }
        return com.example.model.ReceiptDuplicateMatcher.findDuplicate(
            candidate = candidate,
            existing = existingCandidates,
            timeZoneId = prefsState.value.timeZoneId
        )
    }

    private fun FinanceTransaction.toReceiptCandidate(): com.example.model.ReceiptCandidate =
        com.example.model.ReceiptCandidate(
            id = id,
            merchant = title,
            totalAmount = amount,
            currency = currency,
            invoiceNo = invoiceNo.orEmpty(),
            receiptHash = receiptHash.orEmpty(),
            dateEpoch = invoiceDateEpoch ?: recordDateEpoch ?: paymentDateEpoch,
            timeText = invoiceTime.orEmpty(),
            lineItems = parsedLineItems(),
            contractNo = contractNo.orEmpty(),
            isRecurring = regular || autoPay || variableBill ||
                com.example.ui.components.UtilityBrandCatalog.isUtilityCategory(category)
        )

    private fun ParsedReceiptResult.toReceiptCandidate(
        id: String = "",
        overrideDateEpoch: Long? = null
    ): com.example.model.ReceiptCandidate =
        com.example.model.ReceiptCandidate(
            id = id,
            merchant = merchant,
            totalAmount = totalAmount,
            currency = currency,
            invoiceNo = invoiceNo,
            receiptHash = buildReceiptHash(this),
            dateEpoch = overrideDateEpoch ?: if (dateText.isNotBlank()) {
                parseInvoiceDateEpoch(dateText, timeText, 0L).takeIf { it > 0L }
            } else null,
            timeText = timeText,
            lineItems = lineItems,
            contractNo = contractNo,
            isRecurring = isRegular || utilityProvider.isNotBlank() ||
                com.example.ui.components.UtilityBrandCatalog.isUtilityCategory(category)
        )

    fun clearReceiptScan() {
        receiptScanJob?.cancel()
        _lastStandingOrderMatch.value = null
        _receiptScanState.value = ReceiptScanUiState.Idle
    }

    fun buildReceiptHash(parsed: ParsedReceiptResult): String =
        "${parsed.merchant.lowercase().trim()}|${"%.2f".format(parsed.totalAmount)}|${parsed.invoiceNo.trim()}|${parsed.dateText.trim()}"

    fun parseInvoiceDateEpoch(dateText: String?, timeText: String?, fallbackEpoch: Long): Long =
        FinanceFormatters.parseInvoiceDateTimeEpoch(
            dateText = dateText,
            timeText = timeText,
            fallbackEpoch = fallbackEpoch,
            timeZoneId = prefsState.value.timeZoneId
        )

    private fun enrichUtilityTransaction(tx: FinanceTransaction): FinanceTransaction {
        if (tx.kind != "EXPENSE") return tx
        val detected = com.example.ui.components.UtilityBrandCatalog.detectUtility(
            merchantOrTitle = tx.title,
            categoryHint = tx.category,
            explicitProvider = tx.utilityProvider
        ) ?: return tx
        val resolvedCat = detected.category
        val resolvedProvider = tx.utilityProvider?.takeIf { it.isNotBlank() }?.let {
            com.example.ui.components.UtilityBrandCatalog.detectUtility(it, resolvedCat, it)?.provider ?: it.trim()
        } ?: detected.provider
        val resolvedUnit = if (tx.consumptionAmount != null && tx.consumptionAmount > 0.0) {
            com.example.ui.components.UtilityBrandCatalog.normalizeUnit(tx.consumptionUnit, resolvedCat)
        } else {
            tx.consumptionUnit?.takeIf { it.isNotBlank() } ?: detected.defaultUnit
        }
        return tx.copy(
            regular = true,
            category = resolvedCat,
            utilityProvider = resolvedProvider,
            consumptionUnit = resolvedUnit
        )
    }

    fun clearAiChatHistory() {
        val welcome = _chatMessages.value.firstOrNull { it.id == "welcome" }
            ?: ChatMessage(
                id = "welcome",
                isUser = false,
                text = "Merhaba! Ben Cebimde Hesap finans asistanınızım. Harcamalarınız, borçlarınız veya bütçeniz hakkında soru sorabilirsiniz."
            )
        _chatMessages.value = listOf(welcome)
        viewModelScope.launch {
            prefsRepo.clearAiChatHistory()
            showMessage("Sohbet geçmişi temizlendi.")
        }
    }

    fun sendAiChatMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isBlank() || _isAiBusy.value) return

        val historyContents = _chatMessages.value.drop(1).takeLast(8).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }
        val userMsg = ChatMessage(UUID.randomUUID().toString(), true, trimmed)
        _chatMessages.value = _chatMessages.value + userMsg
        _isAiBusy.value = true
        _streamingAiReply.value = ""

        val txs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val debts = (debtsState.value as? UiState.Success)?.data.orEmpty()
        val accs = (accountsState.value as? UiState.Success)?.data.orEmpty()
        val contextPrompt = aiRepo.buildFinancialContextPrompt(txs, debts, accs)

        viewModelScope.launch {
            var latest = ""
            try {
                if (shouldUseOfflineScan()) {
                    val offlineReply = LocalFinanceAnalyzer.buildOfflineChatReply(trimmed, txs, debts, accs)
                    _lastScanEngineLabel.value = "Çevrimdışı Yerel Analiz (Limitsiz)"
                    _chatMessages.value = _chatMessages.value + ChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = offlineReply
                    )
                    return@launch
                }
                aiRepo.streamFinancialChat(historyContents, trimmed, contextPrompt).collect { chunk ->
                    latest = chunk
                    _streamingAiReply.value = chunk
                }
                _lastScanEngineLabel.value = if (aiRepo.lastResponseFromCache.value) {
                    "Önbellek (Kota Kullanılmadı)"
                } else {
                    "Çevrimiçi (Gemini)"
                }
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = latest
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "AI Chat online failed, falling back to local analyzer", e)
                val offlineReply = LocalFinanceAnalyzer.buildOfflineChatReply(trimmed, txs, debts, accs)
                _lastScanEngineLabel.value = "Çevrimdışı Yerel Analiz (Otomatik Yedek)"
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = offlineReply
                )
            } finally {
                _streamingAiReply.value = null
                _isAiBusy.value = false
                prefsRepo.saveAiChatHistory(_chatMessages.value)
            }
        }
    }

    fun importScannedStatement(context: Context, uri: Uri, onDone: (String) -> Unit = {}) {
        if (_statementScanBusy.value) return
        viewModelScope.launch {
            _statementScanBusy.value = true
            try {
                val payload = StatementScannerHelper.extractStatementPayload(context, uri).getOrElse { err ->
                    val msg = "Ekstre okunamadı: ${err.localizedMessage ?: "Desteklenmeyen dosya"}"
                    showMessage(msg)
                    onDone(msg)
                    return@launch
                }
                val accounts = (accountsState.value as? UiState.Success)?.data.orEmpty()
                val customCats = customExpenseCategoryNames()
                val parseResult = if (shouldUseOfflineScan()) {
                    LocalDocumentOcrParser.parseBankStatementOffline(payload.rawText, payload.bitmaps, accounts, customCats)
                } else {
                    aiRepo.parseBankStatement(payload.rawText, payload.bitmaps, accounts, customCats)
                        .recoverCatching {
                            LocalDocumentOcrParser.parseBankStatementOffline(payload.rawText, payload.bitmaps, accounts, customCats)
                                .getOrThrow()
                        }
                }
                val parsed = parseResult.getOrElse { err ->
                    val msg = "Ekstre analiz edilemedi: ${err.localizedMessage ?: "Desteklenmeyen içerik"}"
                    showMessage(msg)
                    onDone(msg)
                    return@launch
                }

                // 1. Match existing card/account or create a new one automatically
                val existing = accounts.filter { !it.deleted }.firstOrNull { acc ->
                    (!parsed.cardLast4.isNullOrBlank() && acc.last4Digits == parsed.cardLast4) ||
                        (acc.bankName.equals(parsed.bankName, ignoreCase = true) &&
                            acc.accountType == parsed.accountType &&
                            (acc.accountName.equals(parsed.accountName, ignoreCase = true) ||
                                acc.accountName.contains(parsed.accountName, ignoreCase = true)))
                } ?: accounts.filter { !it.deleted }.firstOrNull { acc ->
                    acc.bankName.equals(parsed.bankName, ignoreCase = true) && acc.accountType == parsed.accountType
                }

                val targetAccountId = if (existing != null) {
                    if (existing.accountType == "KREDI_KARTI" && parsed.totalAmount > 0.0 && existing.currentDebt <= 0.0) {
                        financeRepo.patchAccountFlags(existing.id, currentDebt = parsed.totalAmount)
                    }
                    existing.id
                } else {
                    val createdAccount = BankAccount(
                        userId = currentUserId,
                        bankName = parsed.bankName,
                        accountName = parsed.accountName,
                        accountType = parsed.accountType,
                        currency = "TRY",
                        balance = 0.0,
                        creditLimit = if (parsed.accountType == "KREDI_KARTI") maxOf(parsed.totalAmount * 2.0, 50000.0) else 0.0,
                        currentDebt = if (parsed.accountType == "KREDI_KARTI") parsed.totalAmount else 0.0,
                        last4Digits = parsed.cardLast4
                    )
                    financeRepo.saveAccount(createdAccount).getOrThrow()
                }

                // 2. Insert all extracted transactions into the detected statement month/year
                val cal = Calendar.getInstance()
                var savedCount = 0
                parsed.transactions.forEach { item ->
                    cal.set(parsed.statementYear, (parsed.statementMonth - 1).coerceIn(0, 11), item.dayOfMonth.coerceIn(1, 28), 12, 0, 0)
                    val rate = tryRateFor(item.currency)
                    val amtTry = if (item.currency == "TRY") item.amount else item.amount * rate
                    financeRepo.saveTransaction(
                        FinanceTransaction(
                            userId = currentUserId,
                            kind = item.kind,
                            regular = item.isInstallment,
                            title = item.title,
                            category = item.category,
                            amount = item.amount,
                            currency = item.currency,
                            amountTry = amtTry,
                            vatRate = 20.0,
                            vatAmount = amtTry * 20.0 / 120.0,
                            accountId = targetAccountId,
                            cardLast4 = parsed.cardLast4,
                            paymentDateEpoch = cal.timeInMillis,
                            notes = "Ekstre Taraması (${parsed.statementMonth}/${parsed.statementYear})"
                        )
                    )
                    savedCount++
                }
                val actionWord = if (existing == null) "yeni kart/hesap oluşturularak" else "mevcut hesaba"
                val resultMsg = "${parsed.bankName} (${parsed.statementMonth}/${parsed.statementYear}) ekstresinden $savedCount işlem $actionWord eklendi."
                showMessage(resultMsg)
                onDone(resultMsg)
            } finally {
                _statementScanBusy.value = false
            }
        }
    }

    private suspend fun persistAiAnomalyReminder(title: String, message: String, relatedId: String?) {
        if (!relatedId.isNullOrBlank() && isAnomalyDismissed(relatedId)) return
        val existing = (remindersState.value as? UiState.Success)?.data.orEmpty()
        val duplicate = existing.any {
            !it.resolved &&
                it.reminderType == ReminderType.AI_ANOMALY.name &&
                ((!relatedId.isNullOrBlank() && it.relatedId == relatedId) || it.title.equals(title, ignoreCase = true))
        }
        if (duplicate) return
        financeRepo.saveReminder(
            ReminderItem(
                userId = currentUserId,
                title = title,
                message = message,
                reminderType = ReminderType.AI_ANOMALY.name,
                relatedId = relatedId,
                dueDateEpoch = System.currentTimeMillis()
            )
        )
    }

    private suspend fun checkAndNotifyUnassignedTransactions(
        txs: List<FinanceTransaction>,
        accs: List<BankAccount>,
        forceBanner: Boolean = false
    ): Int {
        val alert = LocalFinanceAnalyzer.buildUnassignedAccountAlert(
            transactions = txs,
            accounts = accs,
            virtualCards = prefsState.value.virtualCards
        )
        val existing = (remindersState.value as? UiState.Success)?.data.orEmpty()
        val existingUnassignedReminders = existing.filter {
            !it.resolved &&
                it.reminderType == ReminderType.AI_ANOMALY.name &&
                it.relatedId?.startsWith(LocalFinanceAnalyzer.UNASSIGNED_ACCOUNT_REMINDER_PREFIX) == true
        }
        if (alert == null) {
            existingUnassignedReminders.forEach { rem ->
                financeRepo.resolveReminder(rem.id)
                surfacedBannerIds.remove(rem.id)
            }
            lastUnassignedAlertSig = ""
            return 0
        }
        val alreadySame = alert.relatedId == lastUnassignedAlertSig &&
            existingUnassignedReminders.any { it.relatedId == alert.relatedId }
        if (alreadySame && !forceBanner) return alert.count

        // Resolve outdated grouped alert before posting the updated one
        existingUnassignedReminders
            .filter { it.relatedId != alert.relatedId }
            .forEach { rem ->
                financeRepo.resolveReminder(rem.id)
                surfacedBannerIds.remove(rem.id)
            }

        val reminderTitle = "YZ: ${alert.title}"
        val alreadyPersisted = existingUnassignedReminders.any { it.relatedId == alert.relatedId }
        if (!alreadyPersisted) {
            financeRepo.saveReminder(
                ReminderItem(
                    userId = currentUserId,
                    title = reminderTitle,
                    message = alert.message,
                    reminderType = ReminderType.AI_ANOMALY.name,
                    relatedId = alert.relatedId,
                    dueDateEpoch = System.currentTimeMillis()
                )
            )
        }
        if (forceBanner || alert.relatedId != lastUnassignedAlertSig) {
            showEphemeralBanner(
                ReminderItem(
                    id = "banner_${alert.relatedId}",
                    userId = currentUserId,
                    title = reminderTitle,
                    message = alert.message,
                    reminderType = ReminderType.AI_ANOMALY.name,
                    relatedId = alert.relatedId,
                    dueDateEpoch = System.currentTimeMillis()
                )
            )
        }
        lastUnassignedAlertSig = alert.relatedId
        return alert.count
    }

    private suspend fun handleSmartReminderSuggestions(
        suggestions: List<SmartReminderSuggestion>,
        titlePrefix: String
    ): Int {
        val filtered = suggestions.filterNot { it.id in dismissedSmartReminderIds }
        _smartReminderSuggestions.value = filtered
        filtered.forEach { s ->
            persistAiAnomalyReminder(
                title = "$titlePrefix: ${s.title}",
                message = s.reason.ifBlank { "${s.category} için aylık hatırlatma/talimat önerildi." },
                relatedId = s.matchingTxIds.firstOrNull() ?: s.id
            )
        }
        return filtered.size
    }

    private suspend fun runOfflineAnomalyBundle(
        txs: List<FinanceTransaction>,
        debts: List<DebtRecord>,
        accs: List<BankAccount>,
        rems: List<ReminderItem>,
        engineLabel: String,
        fallbackReason: String? = null
    ) {
        _lastScanEngineLabel.value = engineLabel
        val eligibleTxs = txs.filter { !isTxAnomalyDismissed(it) }
        val eligibleDebts = debts.filter { !isAnomalyDismissed(it.id) }
        val eligibleAccs = accs.filter { !isAnomalyDismissed(it.id) }
        val finding = LocalFinanceAnalyzer.detectWrongEntryOffline(eligibleTxs, eligibleDebts, eligibleAccs)
            ?.takeUnless { isFindingDismissed(it) }
        if (finding != null) {
            recordAiAnomaly(finding)
            persistAiAnomalyReminder(
                title = "Yerel YZ: ${finding.title}",
                message = "${finding.summaryLine} — ${finding.reason}",
                relatedId = finding.transactionId
            )
        }
        val offlineSuggestions = LocalFinanceAnalyzer.detectMissingRecurringRemindersOffline(txs, accs, rems)
        val reminderCount = handleSmartReminderSuggestions(offlineSuggestions, titlePrefix = "Yerel Öneri")
        val unassignedCount = checkAndNotifyUnassignedTransactions(txs, accs, forceBanner = true)
        val prefix = if (fallbackReason != null) "Çevrimiçi tarama yerine yerel analiz çalıştırıldı. " else "Çevrimdışı yerel tarama tamamlandı. "
        val parts = buildList {
            if (finding != null) add("1 şüpheli kayıt (${finding.title})")
            if (unassignedCount > 0) add("$unassignedCount hesaba atanmamış işlem")
            if (reminderCount > 0) add("$reminderCount hatırlatma önerisi")
        }
        val detail = if (parts.isNotEmpty()) "${parts.joinToString(", ")} bulundu."
        else "Hata veya eksik hatırlatma tespit edilmedi."
        showMessage("$prefix$detail")
    }

    fun runAiAnomalyScan() {
        if (_isAiBusy.value) return
        val txs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val debts = (debtsState.value as? UiState.Success)?.data.orEmpty()
        val accs = (accountsState.value as? UiState.Success)?.data.orEmpty()
        val rems = (remindersState.value as? UiState.Success)?.data.orEmpty()
        if (txs.isEmpty() && debts.isEmpty() && accs.isEmpty()) {
            showMessage("Taranacak kayıt henüz yok.")
            return
        }
        viewModelScope.launch {
            _isAiBusy.value = true
            try {
                if (shouldUseOfflineScan()) {
                    runOfflineAnomalyBundle(
                        txs = txs,
                        debts = debts,
                        accs = accs,
                        rems = rems,
                        engineLabel = "Çevrimdışı Yerel Analiz (Limitsiz)"
                    )
                    return@launch
                }

                var foundSomething = false
                var anomalyFromCache = false
                var fellBackToOffline = false

                val eligibleTxs = txs.filter { !isTxAnomalyDismissed(it) }
                val eligibleDebts = debts.filter { !isAnomalyDismissed(it.id) }
                val eligibleAccs = accs.filter { !isAnomalyDismissed(it.id) }
                val anomalyResult = aiRepo.detectWrongEntry(eligibleTxs, eligibleDebts, eligibleAccs)
                if (anomalyResult.isFailure) {
                    val errText = anomalyResult.exceptionOrNull()?.localizedMessage
                    runOfflineAnomalyBundle(
                        txs = txs,
                        debts = debts,
                        accs = accs,
                        rems = rems,
                        engineLabel = "Çevrimdışı Yerel Analiz (Otomatik Yedek)",
                        fallbackReason = errText
                    )
                    return@launch
                }

                anomalyFromCache = aiRepo.lastResponseFromCache.value
                val finding = anomalyResult.getOrNull()?.takeUnless { isFindingDismissed(it) }
                if (finding != null) {
                    recordAiAnomaly(finding)
                    persistAiAnomalyReminder(
                        title = "YZ: ${finding.title}",
                        message = "${finding.summaryLine} — ${finding.reason}",
                        relatedId = finding.transactionId
                    )
                    foundSomething = true
                }

                var reminderCount = 0
                var reminderFromCache = false
                if (!aiRepo.isInQuotaCooldown()) {
                    aiRepo.detectMissingRecurringReminders(txs, accs, rems).onSuccess { suggestions ->
                        reminderFromCache = aiRepo.lastResponseFromCache.value
                        reminderCount = handleSmartReminderSuggestions(suggestions, titlePrefix = "YZ Öneri")
                    }.onFailure {
                        fellBackToOffline = true
                        val offlineSuggestions = LocalFinanceAnalyzer.detectMissingRecurringRemindersOffline(txs, accs, rems)
                        reminderCount = handleSmartReminderSuggestions(offlineSuggestions, titlePrefix = "Yerel Öneri")
                    }
                } else {
                    fellBackToOffline = true
                    val offlineSuggestions = LocalFinanceAnalyzer.detectMissingRecurringRemindersOffline(txs, accs, rems)
                    reminderCount = handleSmartReminderSuggestions(offlineSuggestions, titlePrefix = "Yerel Öneri")
                }

                val unassignedCount = checkAndNotifyUnassignedTransactions(txs, accs, forceBanner = true)
                if (reminderCount > 0 || unassignedCount > 0) {
                    foundSomething = true
                }

                _lastScanEngineLabel.value = when {
                    fellBackToOffline -> "Çevrimiçi + Yerel Yedek"
                    anomalyFromCache && reminderFromCache -> "Önbellek (Kota Kullanılmadı)"
                    else -> "Çevrimiçi (Gemini)"
                }

                val summaryParts = buildList {
                    if (finding != null) add("1 şüpheli kayıt (${finding.title})")
                    if (unassignedCount > 0) add("$unassignedCount hesaba atanmamış işlem")
                    if (reminderCount > 0) add("$reminderCount hatırlatma önerisi")
                }
                if (summaryParts.isNotEmpty()) {
                    showMessage("${summaryParts.joinToString(", ")} bulundu.")
                } else if (!foundSomething) {
                    showMessage("Tarama tamamlandı, hata veya eksik hatırlatma tespit edilmedi.")
                }
            } finally {
                _isAiBusy.value = false
            }
        }
    }

    private fun buildAppAuditRuntimeSnapshot(): String {
        val prefs = prefsState.value
        val activeTxs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
            .filter { !it.deleted && !it.archived }
        val activeDebts = (debtsState.value as? UiState.Success)?.data.orEmpty()
            .filter { !it.deleted && !it.archived }
        val activeAccs = (accountsState.value as? UiState.Success)?.data.orEmpty()
            .filter { !it.deleted && !it.archived }
        val activeRems = (remindersState.value as? UiState.Success)?.data.orEmpty()
            .filter { !it.resolved }
        val familyCount = (familyMembersState.value as? UiState.Success)?.data.orEmpty().size
        val quotesCount = quotes.value.size
        val openBugNotes = prefs.bugNotes.filter { !it.archived && !it.resolved }
        val uncategorizedCount = activeTxs.count { it.category.isBlank() || it.category.equals("Diğer", ignoreCase = true) }
        val noAccountTxCount = activeTxs.count { it.accountId.isNullOrBlank() }
        val overdueRemCount = activeRems.count { it.dueDateEpoch < System.currentTimeMillis() }
        val activeBudgetLimitCount = prefs.categoryBudgetLimits.count { it.value > 0.0 }
        val flexAccounts = activeAccs.filter { it.flexLimit > 0.0 || it.flexDebt > 0.0 }
        val negativeBalanceCards = activeAccs.count { it.accountType == "KREDI_KARTI" && it.currentDebt > 0.0 }
        val errorLog = _lastCapturedError.value?.trim().orEmpty()
        val staleRates = (System.currentTimeMillis() - prefs.lastRatesUpdateEpoch) > 6L * 3600L * 1000L

        return buildString {
            appendLine("Ekranlar: Özet, Gider / Borç, Gelir / Bütçe, Banka & Kart, Aile, Rapor / YZ, Hesap & Ayarlar, Bildirimler, Döviz & Emtia, Hızlı Ekle, Fiş Tarama, Yüzen Buton, Çöp Kutusu & Arşiv, Hata & Öneri Listesi")
            appendLine("Görünüm & Ayarlar: tema=${prefs.themeMode}, vurgu=${prefs.accentPreset}, dil=${prefs.appLanguage}, paraBirimi=${prefs.displayCurrency}, güçTasarrufu=${prefs.powerSavingMode}, saat24=${prefs.use24HourFormat}, maaşGenelGörünür=${prefs.showSalaryGlobally}")
            appendLine("Güvenlik & Otomasyon: pinAyarlı=${prefs.pinHash.isNotBlank()}, biyometrik=${prefs.biometricEnabled}, bütçeUyarıları=${prefs.budgetAlertsEnabled}, bütçeLimitiSayısı=$activeBudgetLimitCount, otomatikHatırlatma=${activeRems.size}")
            appendLine("Veri Yoğunluğu: işlem=${activeTxs.size} (kategorisiz/Diğer=$uncategorizedCount, hesabaBağlıDeğil=$noAccountTxCount), borç/kredi=${activeDebts.size}, hesap/kart=${activeAccs.size} (esnekHesap=${flexAccounts.size}, borçluKart=$negativeBalanceCards), aileÜyesi=$familyCount, kurSayısı=$quotesCount, kurGüncelDeğil=$staleRates")
            appendLine("Hatırlatma & Bildirim: aktifHatırlatma=${activeRems.size}, gecikmişHatırlatma=$overdueRemCount, bekleyenYZAnomali=${_aiAnomalyHistory.value.size}")
            appendLine("Son Yakalanan Hata Mesajı: ${if (errorLog.isNotBlank()) errorLog else "Yok"}")
            appendLine("Mevcut Açık Hata ve Öneriler (TEKRARLAMA):")
            if (openBugNotes.isEmpty()) {
                appendLine("- (kayıt yok)")
            } else {
                openBugNotes.take(20).forEach { note ->
                    val shortText = note.text.replace("\n", " ").take(120)
                    appendLine("- [${note.category}] (${note.screenName.ifBlank { "Diğer" }}) $shortText")
                }
            }
        }
    }

    private suspend fun persistAuditFindings(
        findings: List<AiAppAuditItem>,
        noteTag: String,
        engineLabel: String,
        isFromCache: Boolean = false,
        usedFallback: Boolean = false
    ) {
        _lastScanEngineLabel.value = engineLabel
        if (findings.isEmpty()) {
            val emptyMsg = if (usedFallback) {
                "Çevrimiçi inceleme kullanılamadı; yerel analizde yeni öneri veya hata bulunmadı."
            } else {
                "İnceleme tamamlandı, yeni öneri veya hata kaydı bulunmadı."
            }
            showMessage(emptyMsg)
            return
        }
        val existingNotes = prefsState.value.bugNotes.filter { !it.archived && !it.resolved }
        var addedIdeas = 0
        var addedBugs = 0
        var skipped = 0
        val highlights = mutableListOf<String>()

        findings.forEach { item ->
            val normTitle = item.title.lowercase().trim()
            val isDup = existingNotes.any { note ->
                val nt = note.text.lowercase()
                normTitle.length >= 6 && nt.contains(normTitle)
            }
            if (isDup) {
                skipped++
                return@forEach
            }
            val noteId = java.util.UUID.randomUUID().toString()
            val fullText = buildString {
                append(noteTag)
                append(" ")
                append(item.title)
                if (item.detail.isNotBlank()) {
                    append("\n")
                    append(item.detail)
                }
            }
            val categoryCode = if (item.category == "HATA") "HATA" else "ONERI"
            prefsRepo.addBugNote(
                text = fullText,
                category = categoryCode,
                screenName = item.screenName,
                errorMessage = item.errorMessage,
                entryId = noteId
            )
            val sourceWord = if (noteTag.contains("Yerel")) "Yerel YZ" else "YZ"
            val notifTitle = if (categoryCode == "HATA") {
                "Yeni $sourceWord Hata Kaydı: ${item.title}"
            } else {
                "Yeni $sourceWord Önerisi: ${item.title}"
            }
            val notifMessage = "${item.screenName} — ${item.detail.take(180)}"
            persistAiAnomalyReminder(
                title = notifTitle,
                message = notifMessage,
                relatedId = "bug_note:$noteId"
            )
            if (categoryCode == "HATA") addedBugs++ else addedIdeas++
            highlights += "${if (categoryCode == "HATA") "Hata" else "Öneri"}: ${item.title}"
        }

        _lastAppAuditSummary.value = AiAppAuditSummary(
            addedIdeas = addedIdeas,
            addedBugs = addedBugs,
            skippedDuplicates = skipped,
            highlights = highlights.take(5)
        )

        val suffix = when {
            usedFallback -> " (yerel analiz yedeği)"
            isFromCache -> " (önbellekten)"
            noteTag.contains("Yerel") -> " (çevrimdışı yerel analiz)"
            else -> ""
        }
        val msg = when {
            addedIdeas > 0 && addedBugs > 0 ->
                "$addedIdeas iyileştirme önerisi ve $addedBugs hata kaydı eklendi, bildirim ziline gönderildi$suffix."
            addedIdeas > 0 ->
                "$addedIdeas yeni iyileştirme önerisi Hata & Öneri sayfasına kaydedildi ve bildirim gönderildi$suffix."
            addedBugs > 0 ->
                "$addedBugs yeni hata kaydı Hata & Öneri sayfasına kaydedildi ve bildirim gönderildi$suffix."
            else ->
                "Bulunan öneriler zaten açık listede mevcut ($skipped tekrar atlandı)$suffix."
        }
        showMessage(msg)
    }

    private fun runLocalAppAudit(): List<AiAppAuditItem> {
        val txs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val debts = (debtsState.value as? UiState.Success)?.data.orEmpty()
        val accs = (accountsState.value as? UiState.Success)?.data.orEmpty()
        val rems = (remindersState.value as? UiState.Success)?.data.orEmpty()
        return LocalFinanceAnalyzer.auditAppHealthAndIdeasOffline(
            prefs = prefsState.value,
            transactions = txs,
            debts = debts,
            accounts = accs,
            reminders = rems,
            lastCapturedError = _lastCapturedError.value
        )
    }

    fun runAiAppImprovementAudit() {
        if (_isAiBusy.value) return
        viewModelScope.launch {
            _isAiBusy.value = true
            try {
                if (shouldUseOfflineScan()) {
                    val offlineFindings = runLocalAppAudit()
                    persistAuditFindings(
                        findings = offlineFindings,
                        noteTag = "[YZ • Yerel]",
                        engineLabel = "Çevrimdışı Yerel Analiz (Limitsiz)"
                    )
                    return@launch
                }

                val snapshot = buildAppAuditRuntimeSnapshot()
                aiRepo.auditAppDesignAndFeatures(snapshot).onSuccess { findings ->
                    val fromCache = aiRepo.lastResponseFromCache.value
                    persistAuditFindings(
                        findings = findings,
                        noteTag = "[YZ]",
                        engineLabel = if (fromCache) "Önbellek (Kota Kullanılmadı)" else "Çevrimiçi (Gemini)",
                        isFromCache = fromCache
                    )
                }.onFailure {
                    val offlineFindings = runLocalAppAudit()
                    persistAuditFindings(
                        findings = offlineFindings,
                        noteTag = "[YZ • Yerel]",
                        engineLabel = "Çevrimdışı Yerel Analiz (Otomatik Yedek)",
                        usedFallback = true
                    )
                }
            } finally {
                _isAiBusy.value = false
            }
        }
    }

    fun runAiSmartReminderScan() {
        if (_isAiBusy.value) return
        val txs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val accs = (accountsState.value as? UiState.Success)?.data.orEmpty()
        val rems = (remindersState.value as? UiState.Success)?.data.orEmpty()
        if (txs.isEmpty()) {
            showMessage("Taranacak işlem henüz yok.")
            return
        }
        viewModelScope.launch {
            _isAiBusy.value = true
            try {
                if (shouldUseOfflineScan()) {
                    _lastScanEngineLabel.value = "Çevrimdışı Yerel Analiz (Limitsiz)"
                    val offlineSuggestions = LocalFinanceAnalyzer.detectMissingRecurringRemindersOffline(txs, accs, rems)
                    val count = handleSmartReminderSuggestions(offlineSuggestions, titlePrefix = "Yerel Öneri")
                    showMessage(
                        if (count == 0) {
                            "Çevrimdışı tarama tamamlandı: tüm düzenli işlemlerinizde hatırlatma veya talimat mevcut."
                        } else {
                            "$count hatırlatma / talimat önerisi yerel analizle hazırlandı."
                        }
                    )
                    return@launch
                }

                aiRepo.detectMissingRecurringReminders(txs, accs, rems).onSuccess { suggestions ->
                    val fromCache = aiRepo.lastResponseFromCache.value
                    _lastScanEngineLabel.value = if (fromCache) "Önbellek (Kota Kullanılmadı)" else "Çevrimiçi (Gemini)"
                    val count = handleSmartReminderSuggestions(suggestions, titlePrefix = "YZ Öneri")
                    if (count == 0) {
                        showMessage("Tüm düzenli işlemleriniz için hatırlatma veya talimat zaten mevcut.")
                    } else {
                        val suffix = if (fromCache) " (önbellekten)" else ""
                        showMessage("$count hatırlatma / talimat önerisi hazır$suffix (bildirim ziline de eklendi).")
                    }
                }.onFailure {
                    _lastScanEngineLabel.value = "Çevrimdışı Yerel Analiz (Otomatik Yedek)"
                    val offlineSuggestions = LocalFinanceAnalyzer.detectMissingRecurringRemindersOffline(txs, accs, rems)
                    val count = handleSmartReminderSuggestions(offlineSuggestions, titlePrefix = "Yerel Öneri")
                    showMessage(
                        if (count == 0) {
                            "Çevrimiçi tarama kullanılamadı; yerel analizde eksik hatırlatma bulunmadı."
                        } else {
                            "Çevrimiçi tarama kullanılamadı; yerel analizle $count hatırlatma önerisi bulundu."
                        }
                    )
                }
            } finally {
                _isAiBusy.value = false
            }
        }
    }

    fun applySmartReminderSuggestion(suggestion: SmartReminderSuggestion) {
        viewModelScope.launch {
            val allTxs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
            val allAccs = (accountsState.value as? UiState.Success)?.data.orEmpty()
            val resolvedAcc = suggestion.accountId?.let { id -> allAccs.firstOrNull { it.id == id } }
                ?: suggestion.cardLast4?.let { l4 -> allAccs.firstOrNull { it.last4Digits == l4 } }

            // Compute next monthly due date epoch at 10:00
            val dueCal = Calendar.getInstance().apply {
                val targetDay = suggestion.suggestedDueDay.coerceIn(1, getActualMaximum(Calendar.DAY_OF_MONTH))
                if (get(Calendar.DAY_OF_MONTH) > targetDay) {
                    add(Calendar.MONTH, 1)
                }
                set(Calendar.DAY_OF_MONTH, suggestion.suggestedDueDay.coerceIn(1, getActualMaximum(Calendar.DAY_OF_MONTH)))
                set(Calendar.HOUR_OF_DAY, 10)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dueEpoch = dueCal.timeInMillis

            val detailParts = buildList {
                if (suggestion.autoPaySuggested) add("Otomatik fatura talimatı önerisi")
                suggestion.provider?.let { add("Kurum: $it") }
                suggestion.contractNo?.let { add("Sözleşme: $it") }
                suggestion.installationNo?.let { add("Tesisat: $it") }
                resolvedAcc?.let { add("Kart/Hesap: ${it.bankName} ${it.last4Digits?.let { l4 -> "*$l4" } ?: it.accountName}") }
                    ?: suggestion.cardLast4?.let { add("Kart: *$it") }
                add("Her ay ${suggestion.suggestedDueDay}. gün")
            }

            val rem = ReminderItem(
                userId = currentUserId,
                title = suggestion.title,
                message = detailParts.joinToString(" • "),
                reminderType = ReminderType.PAYMENT.name,
                relatedId = resolvedAcc?.id ?: suggestion.matchingTxIds.firstOrNull(),
                amount = suggestion.averageAmount.takeIf { it > 0.0 },
                currency = "TRY",
                dueDateEpoch = dueEpoch
            )
            financeRepo.saveReminder(rem)

            // Tag matching transactions as regular with inferred autoPay/dueDay/contract/account
            allTxs.filter { it.id in suggestion.matchingTxIds }.forEach { tx ->
                financeRepo.saveTransaction(
                    tx.copy(
                        regular = true,
                        autoPay = tx.autoPay || suggestion.autoPaySuggested,
                        dueDay = tx.dueDay ?: suggestion.suggestedDueDay,
                        accountId = tx.accountId ?: resolvedAcc?.id,
                        cardLast4 = tx.cardLast4 ?: resolvedAcc?.last4Digits ?: suggestion.cardLast4,
                        contractNo = tx.contractNo ?: suggestion.contractNo,
                        installationNo = tx.installationNo ?: suggestion.installationNo,
                        utilityProvider = tx.utilityProvider ?: suggestion.provider,
                        reminderEpoch = tx.reminderEpoch ?: dueEpoch
                    )
                )
            }

            dismissedSmartReminderIds.add(suggestion.id)
            _smartReminderSuggestions.value = _smartReminderSuggestions.value.filterNot { it.id == suggestion.id }
            showMessage("\"${suggestion.title}\" için talimat ve hatırlatma kuruldu.")
        }
    }

    fun dismissSmartReminderSuggestion(id: String) {
        dismissedSmartReminderIds.add(id)
        _smartReminderSuggestions.value = _smartReminderSuggestions.value.filterNot { it.id == id }
    }

    fun markAnomalyAsValid(
        transactionId: String,
        silent: Boolean = false,
        explicitFinding: AiAnomalyFinding? = null
    ) {
        val finding = explicitFinding
            ?: _aiAnomalyHistory.value.firstOrNull { it.transactionId == transactionId }
            ?: _aiAnomaly.value?.takeIf { it.transactionId == transactionId }
        val targetType = finding?.targetType ?: "TX"
        val txForTarget = if (targetType == "TX" && transactionId.isNotBlank()) {
            (transactionsState.value as? UiState.Success)?.data
                ?.firstOrNull { it.id == transactionId }
        } else null

        val dismissKeys = linkedSetOf<String>()
        if (transactionId.isNotBlank()) dismissKeys.add(transactionId)
        val findingSig = finding?.let { anomalySignatureForFinding(it) }
        if (findingSig != null) dismissKeys.add(findingSig)
        if (txForTarget != null) dismissKeys.add(anomalySignatureForTx(txForTarget))

        dismissedAnomalyTargetIds.addAll(dismissKeys)
        if (targetType == "TX" && transactionId.isNotBlank()) {
            pendingReviewedTxIds.add(transactionId)
        }
        _aiAnomalyHistory.value = _aiAnomalyHistory.value.filterNot {
            it.transactionId == transactionId || (findingSig != null && anomalySignatureForFinding(it) == findingSig)
        }
        if (_aiAnomaly.value?.transactionId == transactionId ||
            (findingSig != null && _aiAnomaly.value?.let { anomalySignatureForFinding(it) == findingSig } == true)
        ) {
            _aiAnomaly.value = null
        }
        viewModelScope.launch {
            prefsRepo.addDismissedAnomalyIds(dismissKeys)
            if (currentUserId.isNotBlank() && cloudPrefsHydrated) {
                val localJson = prefsRepo.exportCloudBackupJson()
                financeRepo.saveCloudPrefsJson(currentUserId, localJson).onSuccess {
                    lastSyncedCloudPrefsJson = localJson
                }.onFailure { err ->
                    Log.w(TAG, "Immediate dismissed anomaly cloud sync failed", err)
                }
            }
            if (targetType == "TX" && transactionId.isNotBlank()) {
                financeRepo.patchTransactionFlags(transactionId, aiFlagged = true)
                    .onSuccess {
                        pendingReviewedTxIds.remove(transactionId)
                    }
                    .onFailure { err ->
                        Log.w(TAG, "Failed to persist aiFlagged=true for tx=$transactionId", err)
                    }
            }
            val summaryKey = finding?.summaryLine?.trim().orEmpty()
            val txTitleKey = txForTarget?.title?.trim().orEmpty()
            val txAmountKey = txForTarget?.let { FinanceFormatters.formatMoney(it.amountTry) }.orEmpty()
            val linkedReminders = (remindersState.value as? UiState.Success)?.data.orEmpty()
                .filter {
                    !it.resolved &&
                        it.reminderType == ReminderType.AI_ANOMALY.name &&
                        (it.relatedId == transactionId ||
                            (summaryKey.isNotBlank() && it.message.contains(summaryKey, ignoreCase = true)) ||
                            (txTitleKey.length >= 3 && txAmountKey.isNotBlank() &&
                                it.message.contains(txTitleKey, ignoreCase = true) &&
                                it.message.contains(txAmountKey, ignoreCase = true)))
                }
            linkedReminders.forEach { rem ->
                financeRepo.resolveReminder(rem.id)
                surfacedBannerIds.remove(rem.id)
            }
            if (!silent) {
                showMessage("Kayıt doğru olarak onaylandı.")
            }
        }
    }

    fun jumpToTransaction(transactionId: String, openEdit: Boolean = false) {
        val type = _aiAnomalyHistory.value.firstOrNull { it.transactionId == transactionId }?.targetType
            ?: _aiAnomaly.value?.targetType ?: "TX"
        when (type) {
            "DEBT" -> if (openEdit) _openEditDebtId.value = transactionId else _highlightTransactionId.value = transactionId
            "ACCOUNT" -> if (openEdit) _openEditAccountId.value = transactionId else _highlightTransactionId.value = transactionId
            else -> {
                _highlightTransactionId.value = transactionId
                if (openEdit) _openEditTransactionId.value = transactionId
            }
        }
        if (_aiAnomaly.value?.transactionId == transactionId) {
            _aiAnomaly.value = null
        }
    }

    fun clearHighlightedTransaction() {
        _highlightTransactionId.value = null
    }

    fun clearOpenEditTransaction() {
        _openEditTransactionId.value = null
    }

    fun clearOpenEditDebt() {
        _openEditDebtId.value = null
    }

    fun clearOpenEditAccount() {
        _openEditAccountId.value = null
    }

    // Preferences updates
    fun updateThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun updateAccentPreset(preset: AccentColorPreset) = viewModelScope.launch { prefsRepo.setAccentPreset(preset) }
    fun updateDarkSchedule(sh: Int, sm: Int, eh: Int, em: Int) =
        viewModelScope.launch { prefsRepo.setDarkSchedule(sh, sm, eh, em) }
    fun updatePowerSaving(mode: PowerSavingMode) = viewModelScope.launch { prefsRepo.setPowerSavingMode(mode) }
    fun updateTimeSettings(tz: String, use24h: Boolean) = viewModelScope.launch { prefsRepo.setTimeSettings(tz, use24h) }
    fun updateAppLanguage(langCode: String) = viewModelScope.launch { prefsRepo.setAppLanguage(langCode) }
    fun updateFirstDayOfWeek(day: Int) = viewModelScope.launch { prefsRepo.setFirstDayOfWeek(day) }
    fun updateBottomBarPinned(pinned: Boolean) = viewModelScope.launch { prefsRepo.setBottomBarPinned(pinned) }
    fun updateHeroBgTheme(themeKey: String) = viewModelScope.launch { prefsRepo.setHeroBgTheme(themeKey) }
    fun updateHeroBgDynamicByDebt(enabled: Boolean) = viewModelScope.launch { prefsRepo.setHeroBgDynamicByDebt(enabled) }
    fun updateHeroBgAnimated(enabled: Boolean) = viewModelScope.launch { prefsRepo.setHeroBgAnimated(enabled) }
    fun setAutoGroupNumbers(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAutoGroupNumbers(enabled) }
    fun updateRateSource(source: MarketRateSource) = viewModelScope.launch { prefsRepo.setRateSource(source) }
    fun updateHiddenSummaryCards(hidden: Set<String>) = viewModelScope.launch { prefsRepo.setHiddenSummaryCards(hidden) }
    fun updateSummaryBoxTimeFilter(boxKey: String, filter: SummaryTimeFilter) =
        viewModelScope.launch { prefsRepo.setSummaryBoxTimeFilter(boxKey, filter) }
    fun updateSummaryBoxTimeSelection(boxKey: String, selection: SummaryBoxTimeSelection) =
        viewModelScope.launch { prefsRepo.setSummaryBoxTimeSelection(boxKey, selection) }
    fun updateSelectedTickers(codes: List<String>) = viewModelScope.launch { prefsRepo.setSelectedTickers(codes) }
    fun saveHubPosition(xRatio: Float, yRatio: Float) = viewModelScope.launch { prefsRepo.saveHubPosition(xRatio, yRatio) }
    fun updateButtonPref(id: FloatingActionId, pref: FloatingButtonPref) {
        viewModelScope.launch {
            val updated = prefsState.value.buttonPrefs.toMutableMap()
            updated[id] = pref
            prefsRepo.saveButtonPrefs(updated)
        }
    }
    fun resetFloatingButtons() = viewModelScope.launch {
        prefsRepo.saveButtonPrefs(com.example.data.defaultFloatingButtons())
        prefsRepo.saveHubPosition(0.86f, 0.78f)
    }
    fun setPin(pin: String) = viewModelScope.launch { prefsRepo.setPin(pin) }
    fun verifyPin(pin: String): Boolean = prefsRepo.verifyPin(pin, prefsState.value.pinHash)
    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setBiometricEnabled(enabled) }
    fun setLockSalarySectionWithBiometric(enabled: Boolean) =
        viewModelScope.launch { prefsRepo.setLockSalarySectionWithBiometric(enabled) }
    fun addBugNote(
        text: String,
        category: String = "HATA",
        screenName: String = "",
        errorMessage: String = "",
        screenshotPath: String? = null
    ) = viewModelScope.launch {
        prefsRepo.addBugNote(
            text = text,
            category = category,
            screenName = screenName,
            errorMessage = errorMessage,
            screenshotPath = screenshotPath
        )
    }
    fun toggleBugNoteResolved(id: String) = viewModelScope.launch { prefsRepo.toggleBugNoteResolved(id) }
    fun setBugNoteArchived(id: String, archived: Boolean) = viewModelScope.launch { prefsRepo.setBugNoteArchived(id, archived) }
    fun updateBugNote(id: String, text: String, category: String, screenName: String, errorMessage: String) =
        viewModelScope.launch { prefsRepo.updateBugNote(id, text, category, screenName, errorMessage) }
    fun removeBugNote(id: String) = viewModelScope.launch { prefsRepo.removeBugNote(id) }
    fun clearBugNotes() = viewModelScope.launch { prefsRepo.clearBugNotes() }

    fun setCategoryBudgetLimit(category: String, limitTry: Double?) =
        viewModelScope.launch { prefsRepo.setCategoryBudgetLimit(category, limitTry) }
    fun setBudgetAlertsEnabled(enabled: Boolean) =
        viewModelScope.launch { prefsRepo.setBudgetAlertsEnabled(enabled) }
    fun setShowSalaryGlobally(visible: Boolean) =
        viewModelScope.launch { prefsRepo.setShowSalaryGlobally(visible) }

    fun setDisplayCurrency(code: String) = viewModelScope.launch { prefsRepo.setDisplayCurrency(code) }
    fun setLauncherIconKey(key: String) = viewModelScope.launch { prefsRepo.setLauncherIconKey(key) }
    fun setMasterHubColorHex(colorHex: Long) = viewModelScope.launch { prefsRepo.setMasterHubColorHex(colorHex) }
    fun setUpdateCheckUrl(url: String) = viewModelScope.launch { prefsRepo.setUpdateCheckUrl(url) }
    fun recordUpdateCheckTimestamp(epoch: Long = System.currentTimeMillis()) =
        viewModelScope.launch { prefsRepo.setLastUpdateCheckEpoch(epoch) }
    fun setAutoCheckUpdates(enabled: Boolean) =
        viewModelScope.launch { prefsRepo.setAutoCheckUpdates(enabled) }
    fun setFabButtonOrder(order: List<FloatingActionId>) = viewModelScope.launch { prefsRepo.setFabButtonOrder(order) }
    fun addCustomCategory(category: CustomCategory) = viewModelScope.launch { prefsRepo.addCustomCategory(category) }
    fun removeCustomCategory(id: String) = viewModelScope.launch { prefsRepo.removeCustomCategory(id) }
    fun saveVirtualCard(card: VirtualCardInfo) = viewModelScope.launch { prefsRepo.saveVirtualCard(card) }
    fun removeVirtualCard(id: String) = viewModelScope.launch { prefsRepo.removeVirtualCard(id) }

    fun togglePinTx(id: String) = viewModelScope.launch { prefsRepo.toggleIdInSet("PIN_TX", id) }
    fun toggleLockTx(id: String) = viewModelScope.launch { prefsRepo.toggleIdInSet("LOCK_TX", id) }
    fun setTxLockedBulk(ids: Collection<String>, lock: Boolean) = viewModelScope.launch { prefsRepo.setIdsInSet("LOCK_TX", ids.toSet(), lock) }
    fun setTxPinnedBulk(ids: List<String>, pin: Boolean) = viewModelScope.launch { prefsRepo.setIdsInSetOrdered("PIN_TX", ids, pin) }
    fun togglePinDebt(id: String) = viewModelScope.launch { prefsRepo.toggleIdInSet("PIN_DEBT", id) }
    fun toggleLockDebt(id: String) = viewModelScope.launch { prefsRepo.toggleIdInSet("LOCK_DEBT", id) }
    fun setDebtLockedBulk(ids: Collection<String>, lock: Boolean) = viewModelScope.launch { prefsRepo.setIdsInSet("LOCK_DEBT", ids.toSet(), lock) }
    fun setDebtPinnedBulk(ids: List<String>, pin: Boolean) = viewModelScope.launch { prefsRepo.setIdsInSetOrdered("PIN_DEBT", ids, pin) }
    val topMultiSelectState = MutableStateFlow<com.example.ui.components.TopMultiSelectState?>(null)
    fun setTopMultiSelectState(state: com.example.ui.components.TopMultiSelectState?) {
        topMultiSelectState.value = state
    }

    fun togglePinAccount(id: String) = viewModelScope.launch { prefsRepo.toggleIdInSet("PIN_ACC", id) }
    fun toggleLockAccount(id: String) = viewModelScope.launch { prefsRepo.toggleIdInSet("LOCK_ACC", id) }
    fun setAccountsPinnedBulk(ids: List<String>, pin: Boolean) = viewModelScope.launch { prefsRepo.setIdsInSetOrdered("PIN_ACC", ids, pin) }
    fun setAccountsLockedBulk(ids: Collection<String>, lock: Boolean) = viewModelScope.launch { prefsRepo.setIdsInSet("LOCK_ACC", ids.toSet(), lock) }

    fun togglePinFamily(id: String) = viewModelScope.launch { prefsRepo.toggleIdInSet("PIN_FAMILY", id) }
    fun toggleLockFamily(id: String) = viewModelScope.launch { prefsRepo.toggleIdInSet("LOCK_FAMILY", id) }
    fun setFamilyPinnedBulk(ids: List<String>, pin: Boolean) = viewModelScope.launch { prefsRepo.setIdsInSetOrdered("PIN_FAMILY", ids, pin) }
    fun setFamilyLockedBulk(ids: Collection<String>, lock: Boolean) = viewModelScope.launch { prefsRepo.setIdsInSet("LOCK_FAMILY", ids.toSet(), lock) }

    fun togglePinBugNote(id: String) = viewModelScope.launch { prefsRepo.toggleIdInSet("PIN_BUGNOTE", id) }
    fun toggleLockBugNote(id: String) = viewModelScope.launch { prefsRepo.toggleIdInSet("LOCK_BUGNOTE", id) }
    fun setBugNotesPinnedBulk(ids: List<String>, pin: Boolean) = viewModelScope.launch { prefsRepo.setIdsInSetOrdered("PIN_BUGNOTE", ids, pin) }
    fun setBugNotesLockedBulk(ids: Collection<String>, lock: Boolean) = viewModelScope.launch { prefsRepo.setIdsInSet("LOCK_BUGNOTE", ids.toSet(), lock) }

    fun togglePinSalary(id: String) = viewModelScope.launch { prefsRepo.toggleIdInSet("PIN_SALARY", id) }
    fun toggleLockSalary(id: String) = viewModelScope.launch { prefsRepo.toggleIdInSet("LOCK_SALARY", id) }

    fun setSummaryCardOrder(order: List<String>) = viewModelScope.launch {
        prefsRepo.setSummaryCardOrder(order)
        val currentPinned = prefsState.value.pinnedSummaryCards
        if (currentPinned.isNotEmpty()) {
            val reorderedPinned = order.filter { it in currentPinned } +
                currentPinned.filterNot { it in order }
            if (reorderedPinned != currentPinned) {
                prefsRepo.setIdsInSetOrdered("PIN_SUMMARY", reorderedPinned, true)
            }
        }
    }
    fun togglePinSummaryCard(cardKey: String) = viewModelScope.launch { prefsRepo.toggleIdInSet("PIN_SUMMARY", cardKey) }
    fun setSummaryCardLocked(cardKey: String, locked: Boolean, snapshotValue: Double? = null) =
        viewModelScope.launch { prefsRepo.setSummaryCardLocked(cardKey, locked, snapshotValue) }
    fun setSummaryCardCurrency(cardKey: String, currencyCode: String?) =
        viewModelScope.launch { prefsRepo.setSummaryCardCurrency(cardKey, currencyCode) }
    fun setSummaryCardCustomization(cardKey: String, customTitle: String?, colorHex: Long?) =
        viewModelScope.launch { prefsRepo.setSummaryCardCustomization(cardKey, customTitle, colorHex) }

    fun setTransactionsHiddenBulk(ids: Collection<String>, hidden: Boolean) {
        viewModelScope.launch {
            ids.forEach { id -> financeRepo.patchTransactionFlags(id, hidden = hidden) }
        }
    }

    fun setDebtsHiddenBulk(ids: Collection<String>, hidden: Boolean) {
        viewModelScope.launch {
            ids.forEach { id -> financeRepo.patchDebtFlags(id, hidden = hidden) }
        }
    }

    fun markLentInstallmentUnpaidWithReminder(debt: DebtRecord, reminderEpoch: Long) {
        viewModelScope.launch {
            val reminderText = "Ödenmeyen taksit hatırlatması: ${FinanceFormatters.formatDate(reminderEpoch)}"
            val nextNotes = listOfNotNull(debt.notes?.takeIf { it.isNotBlank() }, reminderText).joinToString("\n")
            financeRepo.saveDebt(debt.copy(notes = nextNotes, notificationEnabled = true, dueDateEpoch = reminderEpoch))
            financeRepo.saveReminder(
                ReminderItem(
                    userId = currentUserId,
                    title = "${debt.title} • Ödenmeyen Taksit",
                    message = "${debt.personOrBank} taksit ödemesi alınmadı olarak işaretlendi.",
                    reminderType = ReminderType.PAYMENT.name,
                    relatedId = debt.id,
                    amount = debt.duePaymentAmount(),
                    currency = debt.currency,
                    dueDateEpoch = reminderEpoch
                )
            )
            showMessage("Taksit ödenmedi olarak işaretlendi ve hatırlatma eklendi.")
        }
    }

    fun exportSalaryHistory(context: Context, format: ExportFormat) {
        val entries = (salaryHistoryState.value as? UiState.Success)?.data.orEmpty().sortedBy { it.effectiveDateEpoch }
        if (entries.isEmpty()) {
            showMessage("Dışa aktarılacak maaş geçmişi bulunmuyor.")
            return
        }
        viewModelScope.launch {
            showMessage("Ara aylar ve yatış günü USD kurları hesaplanıyor...")
            val profile = (userProfileState.value as? UiState.Success)?.data
            val payDay = (profile?.salaryPayDay ?: 5).coerceIn(1, 31)
            val payHour = (profile?.salaryPayHour ?: 21).coerceIn(0, 23)
            val payMin = (profile?.salaryPayMinute ?: 0).coerceIn(0, 59)
            val paidNext = profile?.salaryPaidNextMonth ?: true
            val tzId = prefsState.value.timeZoneId
            val tz = TimeZone.getTimeZone(tzId)
            val now = System.currentTimeMillis()
            val monthNamesTr = listOf("Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara")
            val salaryTiers = entries.filter { !it.isBonus() }
            val bonusEntries = entries.filter { it.isBonus() }
            val entryByYm = salaryTiers.associateBy {
                val c = Calendar.getInstance(tz).apply { timeInMillis = it.effectiveDateEpoch }
                c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH)
            }
            val bonusesByYm = bonusEntries.groupBy {
                val c = Calendar.getInstance(tz).apply { timeInMillis = it.effectiveDateEpoch }
                c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH)
            }
            val startCal = Calendar.getInstance(tz).apply { timeInMillis = entries.first().effectiveDateEpoch }
            val endCal = Calendar.getInstance(tz).apply { timeInMillis = now }
            val startYm = startCal.get(Calendar.YEAR) * 12 + startCal.get(Calendar.MONTH)
            val endYm = endCal.get(Calendar.YEAR) * 12 + endCal.get(Calendar.MONTH)
            val rows = mutableListOf<SalaryExportRow>()
            var activeSalary = salaryTiers.firstOrNull()?.amountTry ?: 0.0
            val fallbackUsd = tryRateFor("USD").coerceAtLeast(1.0)
            for (ym in startYm..endYm) {
                val year = ym / 12
                val monthIdx = ym % 12
                val exactEntry = entryByYm[ym]
                if (exactEntry != null) {
                    activeSalary = exactEntry.amountTry
                }
                if (salaryTiers.isNotEmpty() && activeSalary > 0.0) {
                    val paydayEpoch = PayrollCalculator.payoutEpochForWorkMonth(
                        workYear = year,
                        workMonth1Based = monthIdx + 1,
                        payDay = payDay,
                        payHour = payHour,
                        payMinute = payMin,
                        paidNextMonth = paidNext,
                        timeZoneId = tzId
                    )
                    val lookupEpoch = minOf(paydayEpoch, now)
                    val usdRate = lookupHistoricalRateOrNull("USD", lookupEpoch)
                        ?.takeIf { it.isFinite() && it > 0.01 }
                        ?: exactEntry?.usdRate?.takeIf { it > 0.01 }
                        ?: fallbackUsd
                    rows += SalaryExportRow(
                        periodLabel = exactEntry?.periodLabel ?: "${monthNamesTr[monthIdx]} $year",
                        paydayEpoch = paydayEpoch,
                        amountTry = activeSalary,
                        usdRate = usdRate,
                        amountUsd = if (usdRate > 0.01) activeSalary / usdRate else 0.0,
                        isInterpolated = exactEntry == null
                    )
                }
                bonusesByYm[ym].orEmpty().forEach { bonus ->
                    val lookupEpoch = minOf(bonus.effectiveDateEpoch, now)
                    val bonusUsdRate = lookupHistoricalRateOrNull("USD", lookupEpoch)
                        ?.takeIf { it.isFinite() && it > 0.01 }
                        ?: bonus.usdRate.takeIf { it > 0.01 }
                        ?: fallbackUsd
                    rows += SalaryExportRow(
                        periodLabel = "[İkramiye] ${bonus.periodLabel}",
                        paydayEpoch = bonus.effectiveDateEpoch,
                        amountTry = bonus.amountTry,
                        usdRate = bonusUsdRate,
                        amountUsd = if (bonusUsdRate > 0.01) bonus.amountTry / bonusUsdRate else 0.0,
                        isInterpolated = false
                    )
                }
            }
            ExportManager.exportSalaryHistoryAndShare(
                context = context,
                format = format,
                rows = rows,
                storageTreeUri = prefsState.value.storageTreeUri
            ).onSuccess { uri ->
                ExportManager.launchShareIntent(context, uri, format, ExportScope.INCOMES)
            }.onFailure { err ->
                showMessage("Maaş tablosu dışa aktarılamadı: ${err.localizedMessage}")
            }
        }
    }
    fun setAccountRequireAuth(accountId: String, requireAuth: Boolean) {
        viewModelScope.launch {
            financeRepo.patchAccountFlags(accountId, requireAuthToView = requireAuth)
                .onSuccess {
                    showMessage(if (requireAuth) "Hesap/kart güvenlik kilidi açıldı." else "Hesap/kart güvenlik kilidi kapatıldı.")
                }
                .onFailure {
                    showMessage("Güvenlik ayarı güncellenemedi: ${it.localizedMessage}")
                }
        }
    }
    fun setAutoLockSeconds(sec: Int) = viewModelScope.launch { prefsRepo.setAutoLockSeconds(sec) }
    fun markInitialPermissionsRequested() = viewModelScope.launch { prefsRepo.markInitialPermissionsRequested() }
    fun setStorageTreeGranted(granted: Boolean, treeUri: String = "") =
        viewModelScope.launch { prefsRepo.setStorageTreeGranted(granted, treeUri) }
    fun updateMasterHubIcon(iconKey: String) =
        viewModelScope.launch { prefsRepo.setMasterHubIcon(iconKey) }
    fun addSearchHistory(q: String) = viewModelScope.launch { prefsRepo.addSearchHistory(q) }
    fun toggleFavoriteQuery(q: String) = viewModelScope.launch { prefsRepo.toggleFavoriteQuery(q) }
    fun setSnoozeReminderHours(hours: Int) = viewModelScope.launch { prefsRepo.setSnoozeReminderHours(hours) }

    fun applySettingsDraft(
        themeMode: ThemeMode,
        accentPreset: AccentColorPreset,
        darkStartHour: Int,
        darkEndHour: Int,
        powerSavingMode: PowerSavingMode,
        timeZoneId: String,
        use24HourFormat: Boolean,
        selectedTickerCodes: List<String>,
        biometricEnabled: Boolean,
        autoLockSeconds: Int,
        masterHubIconKey: String,
        snoozeReminderHours: Int,
        appLanguage: String,
        firstDayOfWeek: Int,
        autoGroupNumbers: Boolean,
        rateSource: MarketRateSource = MarketRateSource.AUTO,
        hiddenSummaryCards: Set<String>? = null,
        lockSalarySectionWithBiometric: Boolean? = null,
        bottomBarPinned: Boolean? = null,
        heroBgTheme: String? = null,
        heroBgDynamicByDebt: Boolean? = null,
        heroBgAnimated: Boolean? = null,
        launcherIconKey: String? = null,
        displayCurrency: String? = null,
        successMessage: String
    ) {
        viewModelScope.launch {
            prefsRepo.applySettings(
                themeMode = themeMode,
                accentPreset = accentPreset,
                darkStartHour = darkStartHour,
                darkEndHour = darkEndHour,
                powerSavingMode = powerSavingMode,
                timeZoneId = timeZoneId,
                use24HourFormat = use24HourFormat,
                selectedTickerCodes = selectedTickerCodes,
                biometricEnabled = biometricEnabled,
                autoLockSeconds = autoLockSeconds,
                masterHubIconKey = masterHubIconKey,
                snoozeReminderHours = snoozeReminderHours,
                appLanguage = appLanguage,
                firstDayOfWeek = firstDayOfWeek,
                autoGroupNumbers = autoGroupNumbers,
                rateSource = rateSource,
                hiddenSummaryCards = hiddenSummaryCards,
                lockSalarySectionWithBiometric = lockSalarySectionWithBiometric,
                bottomBarPinned = bottomBarPinned,
                heroBgTheme = heroBgTheme,
                heroBgDynamicByDebt = heroBgDynamicByDebt,
                heroBgAnimated = heroBgAnimated,
                launcherIconKey = launcherIconKey,
                displayCurrency = displayCurrency
            )
            showMessage(successMessage)
        }
    }

    fun resetAppDesign(successMessage: String = "Uygulama tasarımı ilk haline sıfırlandı.") {
        viewModelScope.launch {
            pendingHiddenBoxes.clear()
            _hiddenBoxes.value = emptySet()
            prefsRepo.resetDesignPreferences()
            showMessage(successMessage)
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            seedSampleDataInternal(silent = false)
        }
    }

    private suspend fun seedSampleDataInternal(silent: Boolean) {
        if (_isCloudSyncBusy.value) return
        _isCloudSyncBusy.value = true
        financeRepo.seedSampleData(
            displayName = initialDisplayName,
            email = initialEmail,
            gramGoldRate = tryRateFor("GRAM_ALTIN"),
            ceyrekGoldRate = tryRateFor("CEYREK_ALTIN"),
            usdRate = tryRateFor("USD")
        ).onSuccess { count ->
            prefsRepo.setSampleDataSeeded(true)
            if (!silent) showMessage("$count adet örnek finansal kayıt eklendi.")
        }.onFailure { err ->
            if (!silent) showMessage("Örnek veriler eklenemedi: ${err.localizedMessage ?: "Hata"}")
        }
        _isCloudSyncBusy.value = false
    }

    fun setCloudSyncBusy(busy: Boolean) {
        _isCloudSyncBusy.value = busy
    }

    suspend fun buildDriveBackupJson(): Result<String> =
        financeRepo.exportBackupJson()

    suspend fun buildOfflineBackupJson(scope: ExportScope): Result<String> =
        financeRepo.exportBackupJson().mapCatching { rawJson ->
            val root = org.json.JSONObject(rawJson)
            root.put("appFormat", "cebimde_hesap_offline_v1")
            root.put("scope", scope.name)
            if (scope != ExportScope.ALL) {
                val txArr = root.optJSONArray("transactions") ?: org.json.JSONArray()
                val debtArr = root.optJSONArray("debts") ?: org.json.JSONArray()
                val accArr = root.optJSONArray("accounts") ?: org.json.JSONArray()
                fun filterTx(predicate: (org.json.JSONObject) -> Boolean): org.json.JSONArray {
                    val out = org.json.JSONArray()
                    for (i in 0 until txArr.length()) {
                        val o = txArr.getJSONObject(i)
                        if (predicate(o)) out.put(o)
                    }
                    return out
                }
                fun filterAcc(predicate: (org.json.JSONObject) -> Boolean): org.json.JSONArray {
                    val out = org.json.JSONArray()
                    for (i in 0 until accArr.length()) {
                        val o = accArr.getJSONObject(i)
                        if (predicate(o)) out.put(o)
                    }
                    return out
                }
                root.remove("profile")
                root.remove("reminders")
                root.remove("salaryHistory")
                root.remove("familyMembers")
                when (scope) {
                    ExportScope.DEBTS -> {
                        root.put("accounts", org.json.JSONArray())
                        root.put("transactions", org.json.JSONArray())
                        root.put("debts", debtArr)
                    }
                    ExportScope.INCOMES -> {
                        root.put("accounts", org.json.JSONArray())
                        root.put("debts", org.json.JSONArray())
                        root.put("transactions", filterTx { it.optString("kind") == "INCOME" })
                    }
                    ExportScope.EXPENSES -> {
                        root.put("accounts", org.json.JSONArray())
                        root.put("debts", org.json.JSONArray())
                        root.put("transactions", filterTx { it.optString("kind") == "EXPENSE" })
                    }
                    ExportScope.CARD_STATEMENT -> {
                        val cardIds = mutableSetOf<String>()
                        val cards = filterAcc {
                            val match = it.optString("accountType") == "KREDI_KARTI"
                            if (match) cardIds.add(it.optString("id"))
                            match
                        }
                        root.put("accounts", cards)
                        root.put("debts", org.json.JSONArray())
                        root.put("transactions", filterTx { it.optString("accountId") in cardIds })
                    }
                    ExportScope.ALL -> Unit
                }
            }
            root.toString()
        }

    fun restoreDriveBackupJson(jsonStr: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isCloudSyncBusy.value = true
            financeRepo.restoreBackupJson(jsonStr, initialDisplayName, initialEmail)
                .onSuccess { count ->
                    showMessage("Yedek dosyasından $count kayıt başarıyla geri yüklendi.")
                    onComplete()
                }
                .onFailure { err ->
                    showMessage("Yedek geri yükleme hatası: ${err.localizedMessage ?: "Geçersiz yedek"}")
                }
            _isCloudSyncBusy.value = false
        }
    }

    fun deleteAllUserData(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isCloudSyncBusy.value = true
            financeRepo.deleteAllUserData(initialDisplayName, initialEmail)
                .onSuccess {
                    cloudPrefsUploadJob?.cancel()
                    cloudPrefsHydrated = false
                    lastSyncedCloudPrefsJson = null
                    prefsRepo.setSampleDataSeeded(true)
                    prefsRepo.clearUserDataPreferences()
                    if (currentUserId.isNotBlank()) {
                        val cleanJson = prefsRepo.exportCloudBackupJson()
                        lastSyncedCloudPrefsJson = cleanJson
                        cloudPrefsHydrated = true
                    }
                    pendingHiddenBoxes.clear()
                    _hiddenBoxes.value = emptySet()
                    _aiAnomaly.value = null
                    showMessage("Hesabınızdaki tüm finansal veriler kalıcı olarak silindi.")
                    onComplete()
                }
                .onFailure { err ->
                    showMessage("Veriler silinemedi: ${err.localizedMessage ?: "Bilinmeyen hata"}")
                }
            _isCloudSyncBusy.value = false
        }
    }

    fun findTransactionById(id: String): FinanceTransaction? =
        (transactionsState.value as? UiState.Success)?.data?.firstOrNull { it.id == id }

    fun saveFxRateAlert(alert: FxRateAlert) {
        viewModelScope.launch {
            val current = prefsState.value.fxRateAlerts.toMutableList()
            val existingIdx = current.indexOfFirst { it.id == alert.id }
            if (existingIdx >= 0) {
                current[existingIdx] = alert
            } else {
                current.add(0, alert)
            }
            prefsRepo.saveFxRateAlerts(current)
            appContext?.let { FxRateAlertScheduler.syncSchedule(it, current.any { a -> a.enabled }) }
            val isEn = prefsState.value.appLanguage.equals("EN", ignoreCase = true)
            showMessage(if (isEn) "Rate alert saved." else "Kur alarmı kaydedildi ve takibe alındı.")
            if (_quotes.value.isNotEmpty()) {
                evaluateAndNotifyRateAlerts(_quotes.value)
            }
        }
    }

    fun toggleFxRateAlert(alertId: String, enabled: Boolean) {
        viewModelScope.launch {
            val updated = prefsState.value.fxRateAlerts.map {
                if (it.id == alertId) it.copy(enabled = enabled, triggered = if (enabled) it.triggered else false) else it
            }
            prefsRepo.saveFxRateAlerts(updated)
            appContext?.let { FxRateAlertScheduler.syncSchedule(it, updated.any { a -> a.enabled }) }
        }
    }

    fun rearmFxRateAlert(alertId: String) {
        viewModelScope.launch {
            val updated = prefsState.value.fxRateAlerts.map {
                if (it.id == alertId) it.copy(triggered = false, enabled = true) else it
            }
            prefsRepo.saveFxRateAlerts(updated)
            appContext?.let { FxRateAlertScheduler.syncSchedule(it, updated.any { a -> a.enabled }) }
            val isEn = prefsState.value.appLanguage.equals("EN", ignoreCase = true)
            showMessage(if (isEn) "Alert re-armed." else "Alarm yeniden kuruldu.")
        }
    }

    fun deleteFxRateAlert(alertId: String) {
        viewModelScope.launch {
            val updated = prefsState.value.fxRateAlerts.filterNot { it.id == alertId }
            prefsRepo.saveFxRateAlerts(updated)
            appContext?.let { FxRateAlertScheduler.syncSchedule(it, updated.any { a -> a.enabled }) }
            val isEn = prefsState.value.appLanguage.equals("EN", ignoreCase = true)
            showMessage(if (isEn) "Rate alert deleted." else "Kur alarmı silindi.")
        }
    }

    private fun evaluateAndNotifyRateAlerts(quotes: List<MarketQuote>) {
        val currentAlerts = prefsState.value.fxRateAlerts
        appContext?.let { FxRateAlertScheduler.syncSchedule(it, currentAlerts.any { a -> a.enabled }) }
        if (currentAlerts.isEmpty() || quotes.isEmpty()) return
        val eval = FxRateAlertEvaluator.evaluate(currentAlerts, quotes)
        if (eval.updatedAlerts != currentAlerts) {
            viewModelScope.launch {
                prefsRepo.saveFxRateAlerts(eval.updatedAlerts)
            }
        }
        val quoteByCode = quotes.associateBy { it.code.uppercase() }
        val isEn = prefsState.value.appLanguage.equals("EN", ignoreCase = true)
        eval.newlyTriggered.forEach { (alert, currentRate) ->
            val displayName = quoteByCode[alert.code.uppercase()]?.displayName ?: alert.code
            appContext?.let { ctx ->
                FxRateAlertNotifier.showTriggeredNotification(
                    context = ctx,
                    alert = alert,
                    currentRate = currentRate,
                    displayName = displayName,
                    isEn = isEn
                )
            }
            val currentStr = "${FinanceFormatters.formatTickerRate(currentRate)} ₺"
            val targetStr = "${FinanceFormatters.formatTickerRate(alert.targetRate)} ₺"
            val title = if (alert.directionEnum == FxAlertDirection.ABOVE) {
                if (isEn) "$displayName crossed $targetStr!" else "$displayName $targetStr üstüne çıktı!"
            } else {
                if (isEn) "$displayName dropped below $targetStr!" else "$displayName $targetStr altına düştü!"
            }
            val msg = buildString {
                append(if (isEn) "Current rate: $currentStr" else "Güncel kur: $currentStr")
                if (alert.note.isNotBlank()) append(" • ${alert.note}")
            }
            val bannerRem = ReminderItem(
                id = "rate_alert_${alert.id}_${System.currentTimeMillis()}",
                title = title,
                message = msg,
                dueDateEpoch = System.currentTimeMillis(),
                reminderType = ReminderType.RATE_ALERT.name,
                relatedId = alert.code,
                amount = currentRate,
                read = false,
                resolved = false
            )
            viewModelScope.launch {
                financeRepo.saveReminder(bannerRem)
            }
            showEphemeralBanner(bannerRem)
        }
    }

    private fun nextDayOfMonthEpoch(
        day: Int,
        hour: Int = 9,
        minute: Int = 0,
        timeZoneId: String = prefsState.value.timeZoneId,
        forceNextMonthIfToday: Boolean = false
    ): Long {
        val tz = java.util.TimeZone.getTimeZone(timeZoneId)
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val safeTodayMax = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, safeTodayMax))
        }
        val shouldRoll = if (forceNextMonthIfToday) {
            val todayCal = Calendar.getInstance(tz).apply { timeInMillis = now }
            cal.timeInMillis <= now || (
                cal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                    cal.get(Calendar.MONTH) == todayCal.get(Calendar.MONTH) &&
                    cal.get(Calendar.DAY_OF_MONTH) == todayCal.get(Calendar.DAY_OF_MONTH)
                )
        } else {
            cal.timeInMillis <= now
        }
        if (shouldRoll) {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.add(Calendar.MONTH, 1)
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            cal.set(Calendar.DAY_OF_MONTH, day.coerceIn(1, maxDay))
        }
        return cal.timeInMillis
    }
}
