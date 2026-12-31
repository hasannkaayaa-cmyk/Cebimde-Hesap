package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.findActivity
import com.example.auth.onGoogleSignInClicked
import com.example.data.AppPreferencesState
import com.example.data.DeviceBridge
import com.example.data.DriveAuthState
import com.example.data.ExportManager
import com.example.data.GoogleDriveBackupManager
import com.example.data.MarketRateSource
import com.example.data.PendingDriveOperation
import com.example.model.BankAccount
import com.example.model.DebtRecord
import com.example.model.ExportFormat
import com.example.model.ExportScope
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.MarketQuote
import com.example.model.PowerSavingMode
import com.example.model.SalaryHistoryEntry
import com.example.model.UserProfile
import com.example.ui.components.UserProfileAvatar
import com.google.firebase.auth.FirebaseAuth
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.model.AppLanguage
import com.example.ui.components.CompactMultiSelectDropdown
import com.example.ui.components.HeroBgTheme
import com.example.ui.components.HeroDynamicBackground
import com.example.ui.components.HeroFinancialMood
import com.example.ui.components.MarketAssetIcon
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.UiStrings
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedQuoteName
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private data class EditableSettingsDraft(
    val biometricEnabled: Boolean,
    val lockSalarySectionWithBiometric: Boolean,
    val autoLockSeconds: Int,
    val themeMode: ThemeMode,
    val darkStartHour: Int,
    val darkEndHour: Int,
    val accentPreset: AccentColorPreset,
    val powerSavingMode: PowerSavingMode,
    val appLanguage: String,
    val firstDayOfWeek: Int,
    val timeZoneId: String,
    val use24HourFormat: Boolean,
    val autoGroupNumbers: Boolean,
    val snoozeReminderHours: Int,
    val selectedTickerCodes: List<String>,
    val masterHubIconKey: String,
    val masterHubColorHex: Long,
    val rateSource: MarketRateSource,
    val hiddenSummaryCards: Set<String>,
    val bottomBarPinned: Boolean,
    val heroBgTheme: String,
    val heroBgDynamicByDebt: Boolean,
    val heroBgAnimated: Boolean,
    val launcherIconKey: String,
    val displayCurrency: String
) {
    companion object {
        fun from(prefs: AppPreferencesState) = EditableSettingsDraft(
            biometricEnabled = prefs.biometricEnabled,
            lockSalarySectionWithBiometric = prefs.lockSalarySectionWithBiometric,
            autoLockSeconds = prefs.autoLockSeconds,
            themeMode = prefs.themeMode,
            darkStartHour = prefs.darkStartHour,
            darkEndHour = prefs.darkEndHour,
            accentPreset = prefs.accentPreset,
            powerSavingMode = prefs.powerSavingMode,
            appLanguage = prefs.appLanguage,
            firstDayOfWeek = prefs.firstDayOfWeek,
            timeZoneId = prefs.timeZoneId,
            use24HourFormat = prefs.use24HourFormat,
            autoGroupNumbers = prefs.autoGroupNumbers,
            snoozeReminderHours = prefs.snoozeReminderHours,
            selectedTickerCodes = prefs.selectedTickerCodes,
            masterHubIconKey = prefs.masterHubIconKey,
            masterHubColorHex = prefs.masterHubColorHex,
            rateSource = prefs.rateSource,
            hiddenSummaryCards = prefs.hiddenSummaryCards,
            bottomBarPinned = prefs.bottomBarPinned,
            heroBgTheme = prefs.heroBgTheme,
            heroBgDynamicByDebt = prefs.heroBgDynamicByDebt,
            heroBgAnimated = prefs.heroBgAnimated,
            launcherIconKey = prefs.launcherIconKey,
            displayCurrency = prefs.displayCurrency
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AccountSettingsScreen(
    viewModel: FinanceViewModel,
    userProfile: UserProfile?,
    accounts: List<BankAccount>,
    transactions: List<FinanceTransaction> = emptyList(),
    debts: List<DebtRecord> = emptyList(),
    salaryHistory: List<SalaryHistoryEntry>,
    quotes: List<MarketQuote>,
    prefs: AppPreferencesState,
    isSignedIn: Boolean,
    userEmail: String,
    userName: String,
    onGoogleSignedIn: () -> Unit,
    onSignOut: () -> Unit,
    onOpenTrashArchive: (Int) -> Unit,
    onOpenExport: () -> Unit,
    onOpenBugNotes: () -> Unit = {},
    onOpenRateAlerts: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    var isSigningIn by remember { mutableStateOf(false) }

    val savedDraft = remember(prefs) { EditableSettingsDraft.from(prefs) }
    var previousSavedDraft by remember { mutableStateOf(savedDraft) }
    var draft by remember { mutableStateOf(savedDraft) }
    LaunchedEffect(savedDraft) {
        if (draft == previousSavedDraft) {
            draft = savedDraft
        }
        previousSavedDraft = savedDraft
    }
    val hasPendingChanges = draft != savedDraft
    var showUnsavedDialog by remember { mutableStateOf(false) }
    val applyAllDraft: () -> Unit = {
        val targetLang = AppLanguage.fromCode(draft.appLanguage)
        val iconChanged = draft.launcherIconKey != savedDraft.launcherIconKey
        val hubColorChanged = draft.masterHubColorHex != savedDraft.masterHubColorHex
        viewModel.applySettingsDraft(
            themeMode = draft.themeMode,
            accentPreset = draft.accentPreset,
            darkStartHour = draft.darkStartHour,
            darkEndHour = draft.darkEndHour,
            powerSavingMode = draft.powerSavingMode,
            timeZoneId = draft.timeZoneId,
            use24HourFormat = draft.use24HourFormat,
            selectedTickerCodes = draft.selectedTickerCodes,
            biometricEnabled = draft.biometricEnabled,
            autoLockSeconds = draft.autoLockSeconds,
            masterHubIconKey = draft.masterHubIconKey,
            snoozeReminderHours = draft.snoozeReminderHours,
            appLanguage = draft.appLanguage,
            firstDayOfWeek = draft.firstDayOfWeek,
            autoGroupNumbers = draft.autoGroupNumbers,
            rateSource = draft.rateSource,
            hiddenSummaryCards = draft.hiddenSummaryCards,
            lockSalarySectionWithBiometric = draft.lockSalarySectionWithBiometric,
            bottomBarPinned = draft.bottomBarPinned,
            heroBgTheme = draft.heroBgTheme,
            heroBgDynamicByDebt = draft.heroBgDynamicByDebt,
            heroBgAnimated = draft.heroBgAnimated,
            launcherIconKey = draft.launcherIconKey,
            displayCurrency = draft.displayCurrency,
            successMessage = stringsFor(targetLang).settingsAppliedMsg
        )
        if (hubColorChanged) {
            viewModel.setMasterHubColorHex(draft.masterHubColorHex)
        }
        if (iconChanged) {
            com.example.ui.components.LauncherIconManager.applyIcon(context, draft.launcherIconKey)
        }
    }
    BackHandler(enabled = hasPendingChanges) {
        showUnsavedDialog = true
    }
    var pendingSecurityConfirmAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showSecurityConfirmPinDialog by remember { mutableStateOf(false) }
    var activeExportKindDialog by remember { mutableStateOf<SettingsExportKind?>(null) }
    var pendingOfflineExportScope by remember { mutableStateOf(ExportScope.ALL) }

    val localBackupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            val exportScope = pendingOfflineExportScope
            scope.launch {
                viewModel.setCloudSyncBusy(true)
                viewModel.buildOfflineBackupJson(exportScope)
                    .onSuccess { payload ->
                        runCatching {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(payload.toByteArray(Charsets.UTF_8))
                            } ?: error(if (isEn) "Could not open target file." else "Hedef dosya açılamadı.")
                        }.onSuccess {
                            viewModel.showMessage(
                                if (isEn) "Offline backup saved successfully."
                                else "Çevrimdışı yedek dosyası başarıyla kaydedildi."
                            )
                        }.onFailure { err ->
                            viewModel.showMessage(
                                if (isEn) "Offline backup failed: ${err.localizedMessage}"
                                else "Çevrimdışı yedek kaydedilemedi: ${err.localizedMessage}"
                            )
                        }
                    }
                    .onFailure { err ->
                        viewModel.showMessage(
                            if (isEn) "Could not prepare backup data: ${err.localizedMessage}"
                            else "Yedek verisi hazırlanamadı: ${err.localizedMessage}"
                        )
                    }
                viewModel.setCloudSyncBusy(false)
            }
        }
    }

    val localBackupImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val readRes = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                }.orEmpty()
            }
            readRes.onSuccess { jsonText ->
                if (jsonText.isBlank()) {
                    viewModel.showMessage(if (isEn) "Selected backup file is empty or unreadable." else "Seçilen yedek dosyası boş veya okunamadı.")
                } else {
                    viewModel.restoreDriveBackupJson(jsonText)
                }
            }.onFailure { err ->
                viewModel.showMessage(
                    if (isEn) "Could not read backup file: ${err.localizedMessage}" else "Yedek dosyası okunamadı: ${err.localizedMessage}"
                )
            }
        }
    }

    var permRefreshTick by remember { mutableIntStateOf(0) }
    val permStatus = remember(permRefreshTick, prefs.storageTreeGranted) {
        DeviceBridge.checkPermissions(context, prefs.storageTreeGranted)
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permRefreshTick++
    }

    val safFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            DeviceBridge.persistSafTreePermission(context, uri)
                .onSuccess { folderName ->
                    viewModel.setStorageTreeGranted(true, uri.toString())
                    viewModel.showMessage(
                        if (isEn) "Storage folder selected: $folderName" else "Depolama klasörü seçildi: $folderName"
                    )
                    permRefreshTick++
                }
                .onFailure { err ->
                    viewModel.setStorageTreeGranted(false, "")
                    viewModel.showMessage(err.localizedMessage ?: (if (isEn) "Could not get folder access." else "Klasör erişimi alınamadı."))
                    permRefreshTick++
                }
        } else {
            permRefreshTick++
        }
    }

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showForgotPinDialog by remember { mutableStateOf(false) }
    var showTickerFilterDialog by remember { mutableStateOf(false) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showResetDesignDialog by remember { mutableStateOf(false) }
    var showRestoreDriveDialog by remember { mutableStateOf(false) }
    var pendingDriveOp by remember { mutableStateOf<PendingDriveOperation?>(null) }

    val isCloudSyncBusy by viewModel.isCloudSyncBusy.collectAsStateWithLifecycle()

    suspend fun executeDriveOperationWithToken(op: PendingDriveOperation, token: String) {
        viewModel.setCloudSyncBusy(true)
        when (op) {
            PendingDriveOperation.BACKUP -> {
                val jsonRes = viewModel.buildDriveBackupJson()
                jsonRes.onSuccess { payload ->
                    GoogleDriveBackupManager.uploadBackupJson(token, payload)
                        .onSuccess {
                            viewModel.showMessage(if (isEn) "All data backed up to Google Drive." else "Tüm verileriniz Google Drive'a yedeklendi.")
                        }
                        .onFailure { err ->
                            viewModel.showMessage(
                                if (isEn) "Drive backup error: ${err.localizedMessage ?: "Unknown error"}"
                                else "Drive yedekleme hatası: ${err.localizedMessage ?: "Bilinmeyen hata"}"
                            )
                        }
                }.onFailure { err ->
                    viewModel.showMessage(
                        if (isEn) "Could not prepare backup data: ${err.localizedMessage}" else "Yedek verisi hazırlanamadı: ${err.localizedMessage}"
                    )
                }
                viewModel.setCloudSyncBusy(false)
            }
            PendingDriveOperation.RESTORE -> {
                GoogleDriveBackupManager.downloadLatestBackupJson(token)
                    .onSuccess { downloadedJson ->
                        viewModel.restoreDriveBackupJson(downloadedJson)
                    }
                    .onFailure { err ->
                        viewModel.setCloudSyncBusy(false)
                        viewModel.showMessage(
                            if (isEn) "Drive download error: ${err.localizedMessage ?: "Backup not found"}"
                            else "Drive'dan indirme hatası: ${err.localizedMessage ?: "Yedek bulunamadı"}"
                        )
                    }
            }
        }
    }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val op = pendingDriveOp
        pendingDriveOp = null
        if (result.resultCode == Activity.RESULT_OK && op != null) {
            GoogleDriveBackupManager.extractTokenFromResult(context, result.data)
                .onSuccess { token ->
                    scope.launch { executeDriveOperationWithToken(op, token) }
                }
                .onFailure { err ->
                    viewModel.setCloudSyncBusy(false)
                    viewModel.showMessage(err.localizedMessage ?: (if (isEn) "Could not get Google Drive permission." else "Google Drive izni alınamadı."))
                }
        } else {
            viewModel.setCloudSyncBusy(false)
            viewModel.showMessage(if (isEn) "Google Drive authorization canceled." else "Google Drive yetkilendirmesi iptal edildi.")
        }
    }

    fun startDriveOperation(op: PendingDriveOperation) {
        val activity = context.findActivity()
        if (activity == null) {
            viewModel.showMessage(if (isEn) "Activity context not found." else "Aktivite bağlamı bulunamadı.")
            return
        }
        viewModel.setCloudSyncBusy(true)
        scope.launch {
            when (val authState = GoogleDriveBackupManager.authorizeDrive(activity)) {
                is DriveAuthState.Authorized -> {
                    executeDriveOperationWithToken(op, authState.accessToken)
                }
                is DriveAuthState.NeedsConsent -> {
                    pendingDriveOp = op
                    driveAuthLauncher.launch(
                        IntentSenderRequest.Builder(authState.pendingIntent.intentSender).build()
                    )
                }
                is DriveAuthState.Error -> {
                    viewModel.setCloudSyncBusy(false)
                    viewModel.showMessage(authState.message)
                }
            }
        }
    }

    val salaryPreviewSummary = if (isEn) {
        "${userProfile?.workplace.orEmpty().ifBlank { "Payroll" }} • Biometric protected"
    } else {
        "${userProfile?.workplace.orEmpty().ifBlank { "Maaş & Kariyer" }} • Parmak izi korumalı"
    }
    var salarySectionExpanded by remember { mutableStateOf(false) }
    var showSalaryPinFallback by remember { mutableStateOf(false) }
    val salaryLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val biometricCapableGlobal = remember(context) {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }
    androidx.compose.runtime.DisposableEffect(salaryLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                salarySectionExpanded = false
            }
        }
        salaryLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { salaryLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 12.dp,
                bottom = if (hasPendingChanges) 168.dp else 110.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Kullanıcı Girişi (Google Girişi & Yerel Kullanım için Kullanıcı Girişi)
            item {
                ExpandableSettingsCard(
                    title = if (isEn) "User Sign-In" else "Kullanıcı Girişi",
                    subtitle = if (isSignedIn) {
                        val nm = userName.ifBlank { userProfile?.displayName.orEmpty() }
                        val em = userEmail.ifBlank { userProfile?.email.orEmpty() }
                        listOf(nm, em).filter { it.isNotBlank() }.joinToString(" • ")
                            .ifBlank { if (isEn) "Google session active" else "Google oturumu aktif" }
                    } else {
                        if (isEn) "Google Sign-In & Local Usage" else "Google girişi ve yerel kullanım"
                    },
                    icon = Icons.Rounded.AccountCircle,
                    initiallyExpanded = true,
                    accentColor = MaterialTheme.colorScheme.primary,
                    testTag = "section_profile"
                ) {
                    val firebaseUser = remember(isSignedIn) {
                        runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
                    }
                    val isGoogleUser = remember(firebaseUser) {
                        firebaseUser?.providerData?.any { it.providerId == "google.com" } == true
                    }
                    val googlePhotoUrl = if (isSignedIn && isGoogleUser) firebaseUser?.photoUrl?.toString() else null
                    val canCustomizeLocalPhoto = !isSignedIn || !isGoogleUser || googlePhotoUrl.isNullOrBlank()
                    val profilePhotoPicker = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.PickVisualMedia()
                    ) { uri ->
                        if (uri != null) {
                            viewModel.saveProfilePhotoFromUri(context, uri)
                        }
                    }
                    val launchProfilePhotoPicker = {
                        profilePhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }

                    // Sub-section 1A: Google Girişi
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (isEn) "Google Sign-In" else "Google Girişi",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (!isSignedIn) {
                                Text(
                                    text = if (isEn) {
                                        "Sign in with Google anytime to enable cloud sync and Google Drive backup."
                                    } else {
                                        "Dilediğiniz zaman Google hesabınızla giriş yaparak bulut senkronizasyonu ve Google Drive yedeklemesini açabilirsiniz."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    enabled = !isSigningIn,
                                    onClick = {
                                        isSigningIn = true
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                isSigningIn = false
                                                onGoogleSignedIn()
                                                viewModel.showMessage(
                                                    if (isEn) "Google account connected. Syncing your data."
                                                    else "Google hesabınız bağlandı. Verileriniz senkronize ediliyor."
                                                )
                                            },
                                            onAuthError = { msg ->
                                                isSigningIn = false
                                                viewModel.showMessage(msg)
                                            },
                                            scope = scope,
                                            onAuthCancelled = { isSigningIn = false }
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("optional_google_sign_in_button")
                                ) {
                                    if (isSigningIn) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.size(8.dp))
                                    Text(if (isEn) "Sign in with Google" else "Google ile Giriş Yap")
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    UserProfileAvatar(
                                        googlePhotoUrl = googlePhotoUrl,
                                        localPhotoPath = prefs.localProfilePhotoPath,
                                        displayName = userName.ifBlank { userProfile?.displayName.orEmpty() },
                                        size = 52.dp,
                                        editable = canCustomizeLocalPhoto,
                                        onEditClick = if (canCustomizeLocalPhoto) launchProfilePhotoPicker else null
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = userName.ifBlank { userProfile?.displayName ?: (if (isEn) "User" else "Kullanıcı") },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = userEmail.ifBlank { userProfile?.email.orEmpty() },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onSignOut,
                                        modifier = Modifier.testTag("sign_out_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, Modifier.size(18.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(if (isEn) "Sign Out" else "Çıkış")
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        enabled = !isCloudSyncBusy,
                                        onClick = { startDriveOperation(PendingDriveOperation.BACKUP) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("drive_backup_button")
                                    ) {
                                        if (isCloudSyncBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        } else {
                                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.size(6.dp))
                                        Text(
                                            text = if (isEn) "Backup to Drive" else "Drive'a Yedekle",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    OutlinedButton(
                                        enabled = !isCloudSyncBusy,
                                        onClick = { showRestoreDriveDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("drive_restore_button")
                                    ) {
                                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(
                                            text = if (isEn) "Restore Drive" else "Drive'dan Yükle",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Sub-section 1B: Yerel Kullanım için Kullanıcı Girişi
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isEn) "Local Usage Profile" else "Yerel Kullanım için Kullanıcı Girişi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                UserProfileAvatar(
                                    googlePhotoUrl = if (isSignedIn) googlePhotoUrl else null,
                                    localPhotoPath = prefs.localProfilePhotoPath,
                                    displayName = userName.ifBlank { userProfile?.displayName.orEmpty() },
                                    size = 54.dp,
                                    editable = canCustomizeLocalPhoto,
                                    onEditClick = if (canCustomizeLocalPhoto) launchProfilePhotoPicker else null
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (isSignedIn) {
                                            if (isEn) "Google account active (local profile photo optional)"
                                            else "Google oturumu aktif (yerel profil fotoğrafı opsiyonel)"
                                        } else {
                                            if (isEn) "Active without sign-in — stored safely on device"
                                            else "Giriş yapmadan kullanım aktif — veriler cihazda saklanır"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (canCustomizeLocalPhoto) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(
                                                onClick = launchProfilePhotoPicker,
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("local_add_profile_photo_button")
                                            ) {
                                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text(
                                                    text = if (prefs.localProfilePhotoPath.isNotBlank()) {
                                                        if (isEn) "Change" else "Değiştir"
                                                    } else {
                                                        if (isEn) "Add Photo" else "Fotoğraf Ekle"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                            if (prefs.localProfilePhotoPath.isNotBlank()) {
                                                TextButton(
                                                    onClick = { viewModel.clearLocalProfilePhoto(context) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                    modifier = Modifier.testTag("local_remove_profile_photo_button")
                                                ) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.size(2.dp))
                                                    Text(if (isEn) "Remove" else "Kaldır", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

        // 2. Employment, Salary, Payday, Auto-Transfer & Raise History (Biometric Protected)
        item {
            ExpandableSettingsCard(
                title = if (isEn) "Work, Salary & Auto-Transfer" else "İş, Maaş & Otomatik Aktarım",
                subtitle = salaryPreviewSummary,
                icon = Icons.Rounded.Work,
                accentColor = Color(0xFF2563EB),
                expandedOverride = salarySectionExpanded,
                onToggleOverride = {
                    if (salarySectionExpanded) {
                        salarySectionExpanded = false
                    } else if (!prefs.lockSalarySectionWithBiometric) {
                        salarySectionExpanded = true
                    } else {
                        val hostActivity = context.findActivity() as? androidx.fragment.app.FragmentActivity
                        when {
                            biometricCapableGlobal && hostActivity != null -> {
                                com.example.ui.components.launchBiometricPrompt(
                                    activity = hostActivity,
                                    lang = lang,
                                    title = if (isEn) "Work & Salary Protection" else "İş & Maaş Koruması",
                                    subtitle = if (isEn) {
                                        "Verify with your fingerprint to view salary & auto-transfer details"
                                    } else {
                                        "Maaş ve otomatik aktarım bilgilerini görmek için parmak izi doğrulayın"
                                    },
                                    negativeButtonText = if (prefs.hasPin) (if (isEn) "Use PIN" else "PIN Kullan") else (if (isEn) "Cancel" else "Vazgeç"),
                                    onSuccess = { salarySectionExpanded = true },
                                    onError = { err ->
                                        if (prefs.hasPin) {
                                            showSalaryPinFallback = true
                                        } else {
                                            viewModel.showMessage(err)
                                        }
                                    }
                                )
                            }
                            prefs.hasPin -> showSalaryPinFallback = true
                            else -> {
                                salarySectionExpanded = true
                                viewModel.showMessage(
                                    if (isEn) "Tip: Enroll fingerprint or set a PIN to lock Work & Salary."
                                    else "İpucu: Bu bölümü kilitlemek için cihazda parmak izi veya uygulama PIN'i tanımlayın."
                                )
                            }
                        }
                    }
                },
                testTag = "section_salary"
            ) {
                if (salarySectionExpanded) {
                    CareerAndSalarySection(
                        viewModel = viewModel,
                        userProfile = userProfile,
                        accounts = accounts,
                        salaryHistory = salaryHistory,
                        userName = userName,
                        userEmail = userEmail
                    )
                }
            }
        }

        // 3. Ayarlar (Nested subsections: Security, Theme, Power Saving, Time, Language, Calendar, FX, Permissions, Floating Hub, Delete/Reset/Sample)
        item {
            val biometricCapable = remember {
                BiometricManager.from(context).canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
                ) == BiometricManager.BIOMETRIC_SUCCESS
            }
            val securityDirty = draft.biometricEnabled != savedDraft.biometricEnabled ||
                draft.lockSalarySectionWithBiometric != savedDraft.lockSalarySectionWithBiometric ||
                draft.autoLockSeconds != savedDraft.autoLockSeconds
            val themeDirty = draft.themeMode != savedDraft.themeMode ||
                draft.darkStartHour != savedDraft.darkStartHour ||
                draft.darkEndHour != savedDraft.darkEndHour ||
                draft.accentPreset != savedDraft.accentPreset ||
                draft.bottomBarPinned != savedDraft.bottomBarPinned ||
                draft.heroBgTheme != savedDraft.heroBgTheme ||
                draft.heroBgDynamicByDebt != savedDraft.heroBgDynamicByDebt ||
                draft.heroBgAnimated != savedDraft.heroBgAnimated ||
                draft.launcherIconKey != savedDraft.launcherIconKey ||
                draft.hiddenSummaryCards != savedDraft.hiddenSummaryCards
            val powerDirty = draft.powerSavingMode != savedDraft.powerSavingMode
            val timeDirty = draft.timeZoneId != savedDraft.timeZoneId ||
                draft.use24HourFormat != savedDraft.use24HourFormat ||
                draft.autoGroupNumbers != savedDraft.autoGroupNumbers ||
                draft.snoozeReminderHours != savedDraft.snoozeReminderHours
            val langDirty = draft.appLanguage != savedDraft.appLanguage
            val calDirty = draft.firstDayOfWeek != savedDraft.firstDayOfWeek
            val fxDirty = draft.selectedTickerCodes != savedDraft.selectedTickerCodes ||
                draft.rateSource != savedDraft.rateSource ||
                draft.displayCurrency != savedDraft.displayCurrency
            val hubDirty = draft.masterHubIconKey != savedDraft.masterHubIconKey ||
                draft.masterHubColorHex != savedDraft.masterHubColorHex
            val anySettingsDirty = hasPendingChanges

            val timeZones = if (isEn) {
                listOf(
                    "Europe/Istanbul" to "Istanbul (UTC+3)",
                    "UTC" to "UTC (Universal Time)",
                    "Europe/London" to "London (GMT/BST)",
                    "Europe/Berlin" to "Berlin (CET)",
                    "America/New_York" to "New York (EST)",
                    "Asia/Dubai" to "Dubai (GST)"
                )
            } else {
                listOf(
                    "Europe/Istanbul" to "İstanbul (UTC+3)",
                    "UTC" to "UTC (Evrensel Saat)",
                    "Europe/London" to "Londra (GMT/BST)",
                    "Europe/Berlin" to "Berlin (CET)",
                    "America/New_York" to "New York (EST)",
                    "Asia/Dubai" to "Dubai (GST)"
                )
            }
            val snoozeOptions = if (isEn) {
                listOf(
                    1 to "After 1 Hour",
                    3 to "After 3 Hours",
                    6 to "After 6 Hours",
                    12 to "After 12 Hours",
                    24 to "After 24 Hours (1 Day)",
                    48 to "After 48 Hours (2 Days)",
                    72 to "After 72 Hours (3 Days)"
                )
            } else {
                listOf(
                    1 to "1 Saat Sonra",
                    3 to "3 Saat Sonra",
                    6 to "6 Saat Sonra",
                    12 to "12 Saat Sonra",
                    24 to "24 Saat (1 Gün) Sonra",
                    48 to "48 Saat (2 Gün) Sonra",
                    72 to "72 Saat (3 Gün) Sonra"
                )
            }
            val langOptions = listOf(
                AppLanguage.TR.code to "Türkçe",
                AppLanguage.EN.code to "English"
            )
            val weekStartOptions = listOf(
                Calendar.MONDAY to strings.monday,
                Calendar.SUNDAY to strings.sunday
            )
            val currentLangLabel = langOptions.firstOrNull {
                it.first.equals(draft.appLanguage, ignoreCase = true)
            }?.second ?: "Türkçe"
            val currentWeekStartLabel = weekStartOptions.firstOrNull {
                it.first == draft.firstDayOfWeek
            }?.second ?: strings.monday
            val grantedPermCount = listOf(
                permStatus.cameraGranted,
                permStatus.storageAccessGranted,
                permStatus.calendarGranted,
                permStatus.contactsGranted,
                permStatus.notificationsGranted
            ).count { it }

            ExpandableSettingsCard(
                title = if (isEn) "Settings" else "Ayarlar",
                subtitle = buildString {
                    append(
                        if (isEn) "Security, theme, time, language, FX, permissions"
                        else "Güvenlik, tema, enerji, saat, dil, takvim, döviz, izinler"
                    )
                    if (anySettingsDirty) append(if (isEn) " • Pending" else " • Bekleyen")
                },
                icon = Icons.Rounded.Settings,
                accentColor = Color(0xFF0D9488),
                testTag = "section_settings"
            ) {
                // 3.1 Uygulama Güvenliği
                SettingsSubSectionCard(
                    title = if (isEn) "App Security" else "Uygulama Güvenliği",
                    subtitle = buildString {
                        append(if (prefs.hasPin) (if (isEn) "PIN Active" else "PIN Aktif") else (if (isEn) "No PIN" else "PIN Yok"))
                        if (draft.biometricEnabled) append(if (isEn) " • Biometric On" else " • Parmak İzi Açık")
                        if (securityDirty) append(if (isEn) " • Pending" else " • Bekleyen")
                    },
                    icon = Icons.Rounded.Security,
                    accentColor = Color(0xFF0D9488),
                    testTag = "section_security"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(if (isEn) "App Passcode (PIN)" else "Uygulama Şifresi (PIN)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (prefs.hasPin) {
                                    if (isEn) "Active (Used for hidden boxes and lock screen)" else "Aktif (Gizli kutular ve kilit ekranında kullanılır)"
                                } else {
                                    if (isEn) "Not set yet" else "Henüz belirlenmedi"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = { showPinSetupDialog = true }) {
                            Text(if (prefs.hasPin) (if (isEn) "Change" else "Değiştir") else (if (isEn) "Set PIN" else "Belirle"))
                        }
                    }

                    if (prefs.hasPin) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { showForgotPinDialog = true }) {
                                Text(if (isEn) "Forgot PIN (Google Verify)" else "Şifremi Unuttum (Google Doğrula)")
                            }
                            TextButton(onClick = {
                                viewModel.setPin("")
                                viewModel.showMessage(if (isEn) "App PIN removed." else "Uygulama şifresi kaldırıldı.")
                            }) {
                                Text(if (isEn) "Remove PIN" else "Şifreyi Kaldır", color = ExpenseRed)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(if (isEn) "Fingerprint Unlock" else "Parmak İzi ile Giriş / Kilit Aç", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (biometricCapable) {
                                        if (isEn) "Device biometrics ready" else "Cihaz parmak izi hazır"
                                    } else {
                                        if (isEn) "No biometrics enrolled on device" else "Cihazda parmak izi tanımlı değil"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = draft.biometricEnabled,
                            onCheckedChange = { wantEnable ->
                                val hostActivity = context.findActivity() as? androidx.fragment.app.FragmentActivity
                                val applyChange = { draft = draft.copy(biometricEnabled = wantEnable) }
                                when {
                                    biometricCapable && hostActivity != null -> {
                                        com.example.ui.components.launchBiometricPrompt(
                                            activity = hostActivity,
                                            lang = lang,
                                            title = if (wantEnable) {
                                                if (isEn) "Enable Fingerprint" else "Parmak İzini Aç"
                                            } else {
                                                if (isEn) "Disable Fingerprint" else "Parmak İzini Kapat"
                                            },
                                            subtitle = if (wantEnable) {
                                                if (isEn) "Verify your fingerprint to enable biometric lock" else "Parmak izi kilidini açmak için doğrulayın"
                                            } else {
                                                if (isEn) "Verify your identity to turn off fingerprint unlock" else "Parmak izi kilidini kapatmak için doğrulayın"
                                            },
                                            negativeButtonText = if (prefs.hasPin) (if (isEn) "Use PIN" else "PIN Kullan") else (if (isEn) "Cancel" else "Vazgeç"),
                                            onSuccess = applyChange,
                                            onError = { err ->
                                                if (prefs.hasPin) {
                                                    pendingSecurityConfirmAction = applyChange
                                                    showSecurityConfirmPinDialog = true
                                                } else {
                                                    viewModel.showMessage(err)
                                                }
                                            }
                                        )
                                    }
                                    !wantEnable && prefs.hasPin -> {
                                        pendingSecurityConfirmAction = applyChange
                                        showSecurityConfirmPinDialog = true
                                    }
                                    else -> applyChange()
                                }
                            },
                            modifier = Modifier.testTag("switch_biometric_unlock")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Work, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    if (isEn) "Lock Work & Salary Section" else "İş & Maaş Bölümünü Parmak İziyle Kilitle",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    if (isEn) "Optional fingerprint/PIN protection for salary & auto-transfer"
                                    else "Maaş ve otomatik aktarım bölümünü isteğe bağlı korur",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = draft.lockSalarySectionWithBiometric,
                            onCheckedChange = { wantLock ->
                                val hostActivity = context.findActivity() as? androidx.fragment.app.FragmentActivity
                                val applyChange = { draft = draft.copy(lockSalarySectionWithBiometric = wantLock) }
                                when {
                                    biometricCapable && hostActivity != null -> {
                                        com.example.ui.components.launchBiometricPrompt(
                                            activity = hostActivity,
                                            lang = lang,
                                            title = if (wantLock) {
                                                if (isEn) "Lock Work & Salary" else "İş & Maaş Bölümünü Kilitle"
                                            } else {
                                                if (isEn) "Unlock Work & Salary" else "İş & Maaş Kilidini Kaldır"
                                            },
                                            subtitle = if (wantLock) {
                                                if (isEn) "Verify your fingerprint to protect salary section" else "Maaş bölümünü kilitlemek için parmak izi doğrulayın"
                                            } else {
                                                if (isEn) "Verify your identity to remove the lock" else "Kilidi kaldırmak için parmak izi veya şifre doğrulayın"
                                            },
                                            negativeButtonText = if (prefs.hasPin) (if (isEn) "Use PIN" else "PIN Kullan") else (if (isEn) "Cancel" else "Vazgeç"),
                                            onSuccess = applyChange,
                                            onError = { err ->
                                                if (prefs.hasPin) {
                                                    pendingSecurityConfirmAction = applyChange
                                                    showSecurityConfirmPinDialog = true
                                                } else {
                                                    viewModel.showMessage(err)
                                                }
                                            }
                                        )
                                    }
                                    !wantLock && prefs.hasPin -> {
                                        pendingSecurityConfirmAction = applyChange
                                        showSecurityConfirmPinDialog = true
                                    }
                                    else -> applyChange()
                                }
                            },
                            modifier = Modifier.testTag("switch_lock_salary_section")
                        )
                    }

                    val lockOptions = if (isEn) {
                        listOf(0 to "Immediately", 30 to "30 Seconds", 60 to "1 Minute", 300 to "5 Minutes", -1 to "Off")
                    } else {
                        listOf(0 to "Anında", 30 to "30 Saniye", 60 to "1 Dakika", 300 to "5 Dakika", -1 to "Kapalı")
                    }
                    SettingsDropdownField(
                        label = if (isEn) "Auto-Lock Timeout" else "Otomatik Kilit Süresi",
                        selectedLabel = lockOptions.firstOrNull { it.first == draft.autoLockSeconds }?.second
                            ?: (if (isEn) "Off" else "Kapalı"),
                        options = lockOptions,
                        onSelect = { draft = draft.copy(autoLockSeconds = it) },
                        testTag = "dropdown_auto_lock"
                    )
                }

                // 3.2 Tema (Uygulama teması, Net Varlık Arka Planı, Alt Menü Görünümü, Ana Ekran Uygulama Simgesi)
                SettingsSubSectionCard(
                    title = if (isEn) "Theme" else "Tema",
                    subtitle = buildString {
                        append(draft.themeMode.localizedLabel(lang))
                        if (themeDirty) append(if (isEn) " • Pending" else " • Bekleyen")
                    },
                    icon = Icons.Rounded.Palette,
                    accentColor = Color(0xFF6D28D9),
                    testTag = "section_theme"
                ) {
                    Text(
                        text = if (isEn) "App Theme" else "Uygulama Teması",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    SettingsDropdownField(
                        label = if (isEn) "Theme Mode" else "Tema Modu",
                        selectedLabel = draft.themeMode.localizedLabel(lang),
                        options = ThemeMode.entries.map { it to it.localizedLabel(lang) },
                        onSelect = { draft = draft.copy(themeMode = it) },
                        testTag = "dropdown_theme_mode"
                    )
                    if (draft.themeMode == ThemeMode.AUTO_SCHEDULED) {
                        var startH by remember(draft.darkStartHour) { mutableStateOf(draft.darkStartHour.toString()) }
                        var endH by remember(draft.darkEndHour) { mutableStateOf(draft.darkEndHour.toString()) }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = startH,
                                onValueChange = { raw ->
                                    val digits = raw.filter { c -> c.isDigit() }.take(2)
                                    startH = digits
                                    digits.toIntOrNull()?.let { parsed ->
                                        draft = draft.copy(darkStartHour = parsed.coerceIn(0, 23))
                                    }
                                },
                                label = { Text(if (isEn) "Dark Start Hour" else "Başlangıç Saati") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = endH,
                                onValueChange = { raw ->
                                    val digits = raw.filter { c -> c.isDigit() }.take(2)
                                    endH = digits
                                    digits.toIntOrNull()?.let { parsed ->
                                        draft = draft.copy(darkEndHour = parsed.coerceIn(0, 23))
                                    }
                                },
                                label = { Text(if (isEn) "Dark End Hour" else "Bitiş Saati") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text(if (isEn) "App Accent Color" else "Uygulama Vurgu Rengi", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AccentColorPreset.entries.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(preset.lightPrimary)
                                    .border(
                                        width = if (draft.accentPreset == preset) 3.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        shape = CircleShape
                                    )
                                    .clickable { draft = draft.copy(accentPreset = preset) }
                            )
                        }
                    }

                    val allBoxTitles = remember(lang) {
                        SummaryBoxType.entries.map { it.localizedTitle(lang) }
                    }
                    val visibleBoxTitles = remember(draft.hiddenSummaryCards, lang) {
                        SummaryBoxType.entries
                            .filter { it.key !in draft.hiddenSummaryCards }
                            .map { it.localizedTitle(lang) }
                    }
                    val visibleBoxesSummary = when {
                        visibleBoxTitles.isEmpty() -> if (isEn) "All hidden" else "Tümü gizli"
                        visibleBoxTitles.size == SummaryBoxType.entries.size -> if (isEn) "All (${visibleBoxTitles.size})" else "Tümü (${visibleBoxTitles.size})"
                        visibleBoxTitles.size <= 2 -> visibleBoxTitles.joinToString(", ")
                        else -> if (isEn) "${visibleBoxTitles.size}/${SummaryBoxType.entries.size} visible" else "${visibleBoxTitles.size}/${SummaryBoxType.entries.size} görünür"
                    }
                    CompactMultiSelectDropdown(
                        label = if (isEn) "Visible Summary Cards" else "Özet Sayfası Görünür Kutular",
                        summaryText = visibleBoxesSummary,
                        items = allBoxTitles,
                        selectedItems = visibleBoxTitles,
                        onToggleItem = { title, visible ->
                            val box = SummaryBoxType.entries.firstOrNull { it.localizedTitle(lang) == title } ?: return@CompactMultiSelectDropdown
                            val next = if (visible) {
                                draft.hiddenSummaryCards - box.key
                            } else {
                                draft.hiddenSummaryCards + box.key
                            }
                            draft = draft.copy(hiddenSummaryCards = next)
                        },
                        onSelectAll = { draft = draft.copy(hiddenSummaryCards = emptySet()) },
                        onClearAll = {
                            draft = draft.copy(
                                hiddenSummaryCards = SummaryBoxType.entries.map { it.key }.toSet()
                            )
                        },
                        selectAllLabel = if (isEn) "Show All" else "Tümünü Göster",
                        clearLabel = if (isEn) "Hide All" else "Tümünü Gizle",
                        accentColor = Color(0xFF6D28D9),
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "dropdown_visible_summary_cards"
                    )

                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isEn) "Net Wealth Card Background" else "Net Varlık Arka Planı",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    val selectedHeroTheme = remember(draft.heroBgTheme) { HeroBgTheme.fromKey(draft.heroBgTheme) }
                    var previewMood by remember { mutableStateOf(HeroFinancialMood.HEALTHY_POSITIVE) }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            HeroDynamicBackground(
                                theme = selectedHeroTheme,
                                mood = previewMood,
                                dynamicByDebt = draft.heroBgDynamicByDebt,
                                animated = draft.heroBgAnimated && draft.powerSavingMode == PowerSavingMode.OFF,
                                modifier = Modifier.matchParentSize()
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = selectedHeroTheme.label(isEn),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = selectedHeroTheme.desc(isEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (draft.heroBgDynamicByDebt) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = previewMood == HeroFinancialMood.DEBT,
                                onClick = { previewMood = HeroFinancialMood.DEBT },
                                label = { Text(if (isEn) "Debt" else "Borçlu") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = previewMood == HeroFinancialMood.HEALTHY_POSITIVE,
                                onClick = { previewMood = HeroFinancialMood.HEALTHY_POSITIVE },
                                label = { Text(if (isEn) "Positive" else "Pozitif") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = previewMood == HeroFinancialMood.DEBT_FREE_GRAY,
                                onClick = { previewMood = HeroFinancialMood.DEBT_FREE_GRAY },
                                label = { Text(if (isEn) "No Debt" else "Borçsuz") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    SettingsDropdownField(
                        label = if (isEn) "Background Design" else "Arka Plan Tasarımı",
                        selectedLabel = selectedHeroTheme.label(isEn),
                        options = HeroBgTheme.entries.map { it to it.label(isEn) },
                        onSelect = { draft = draft.copy(heroBgTheme = it.key) },
                        testTag = "dropdown_hero_bg_theme"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEn) "Color by Debt Status" else "Borç Durumuna Göre Renk Değiştir",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isEn) "Red when in debt, green when net positive, gray when debt-free."
                                else "Borçlu ise kırmızı, net pozitif ise yeşil, hiç borç yoksa gri dalgalar gösterilir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = draft.heroBgDynamicByDebt,
                            onCheckedChange = { draft = draft.copy(heroBgDynamicByDebt = it) },
                            modifier = Modifier.testTag("switch_hero_dynamic_debt")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (isEn) "Live Animation" else "Canlı Hareket (Animasyon)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isEn) "Automatically pauses when Power Saving Mode is active."
                                else "Enerji tasarrufu modu açıkken pil korumak için otomatik durur.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = draft.heroBgAnimated,
                            onCheckedChange = { draft = draft.copy(heroBgAnimated = it) },
                            modifier = Modifier.testTag("switch_hero_bg_animated")
                        )
                    }

                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isEn) "Bottom Navigation Style" else "Alt Menü Görünümü",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = draft.bottomBarPinned,
                            onClick = { draft = draft.copy(bottomBarPinned = true) },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = {
                                Text(
                                    text = if (isEn) "Pinned Bar" else "Sabit Alt Çubuk",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("nav_mode_pinned")
                        )
                        FilterChip(
                            selected = !draft.bottomBarPinned,
                            onClick = { draft = draft.copy(bottomBarPinned = false) },
                            leadingIcon = { Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = {
                                Text(
                                    text = if (isEn) "Single Button" else "Tek Buton (Sol)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("nav_mode_collapsible")
                        )
                    }

                    HorizontalDivider()
                    val iconOptions = com.example.ui.components.LauncherIconManager.options
                    val selectedIconOpt = iconOptions.firstOrNull { it.key == draft.launcherIconKey } ?: iconOptions.first()
                    SettingsDropdownField(
                        label = if (isEn) "Home-Screen App Icon" else "Ana Ekran Uygulama Simgesi",
                        selectedLabel = if (isEn) selectedIconOpt.labelEn else selectedIconOpt.labelTr,
                        options = iconOptions.map { opt -> opt.key to (if (isEn) opt.labelEn else opt.labelTr) },
                        onSelect = { key -> draft = draft.copy(launcherIconKey = key) },
                        selectedLeadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(selectedIconOpt.swatchColor)
                            )
                        },
                        optionLeadingIcon = { key ->
                            val swatch = iconOptions.firstOrNull { it.key == key }?.swatchColor ?: MaterialTheme.colorScheme.primary
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                            )
                        },
                        testTag = "dropdown_launcher_icon"
                    )
                }

                // 3.3 Enerji Tasarrufu
                SettingsSubSectionCard(
                    title = if (isEn) "Power Saving" else "Enerji Tasarrufu",
                    subtitle = buildString {
                        append(draft.powerSavingMode.localizedLabel(lang))
                        if (powerDirty) append(if (isEn) " • Pending" else " • Bekleyen")
                    },
                    icon = Icons.Rounded.BatterySaver,
                    accentColor = Color(0xFF16A34A),
                    testTag = "section_power_saving"
                ) {
                    SettingsDropdownField(
                        label = if (isEn) "Power Saving Mode" else "Enerji Tasarruf Modu",
                        selectedLabel = draft.powerSavingMode.localizedLabel(lang),
                        options = PowerSavingMode.entries.map { it to it.localizedLabel(lang) },
                        onSelect = { draft = draft.copy(powerSavingMode = it) },
                        testTag = "dropdown_power_saving"
                    )
                    Text(
                        text = when (draft.powerSavingMode) {
                            PowerSavingMode.OFF -> if (isEn) {
                                "Full performance: animations, shake gesture, and live banners active."
                            } else {
                                "Tam performans: animasyonlar, sallama sensörü ve anlık bannerlar aktif."
                            }
                            PowerSavingMode.BALANCED -> if (isEn) {
                                "Balanced: background checks and UI transitions are optimized."
                            } else {
                                "Dengeli: arka plan bildirimleri ve animasyonlar optimize edilir."
                            }
                            PowerSavingMode.ULTRA -> if (isEn) {
                                "Ultra saver: shake sensor and decorative animations are paused."
                            } else {
                                "Ultra tasarruf: ivmeölçer sallama dinleyicisi ve görsel animasyonlar durdurulur."
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 3.4 Saat (Saat Dilimi, Saat Formatı)
                SettingsSubSectionCard(
                    title = if (isEn) "Clock & Format" else "Saat",
                    subtitle = buildString {
                        append(draft.timeZoneId.substringAfter("/"))
                        append(if (draft.use24HourFormat) " • 24s" else " • 12s")
                        if (timeDirty) append(if (isEn) " • Pending" else " • Bekleyen")
                    },
                    icon = Icons.Rounded.Schedule,
                    accentColor = Color(0xFF0284C7),
                    testTag = "section_time"
                ) {
                    SettingsDropdownField(
                        label = if (isEn) "Time Zone" else "Saat Dilimi",
                        selectedLabel = timeZones.firstOrNull { it.first == draft.timeZoneId }?.second
                            ?: draft.timeZoneId.substringAfter("/"),
                        options = timeZones,
                        onSelect = { tz -> draft = draft.copy(timeZoneId = tz) },
                        testTag = "dropdown_timezone"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isEn) "24-Hour Format (HH:mm)" else "Saat Formatı (24 Saat - HH:mm)", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = draft.use24HourFormat,
                            onCheckedChange = { draft = draft.copy(use24HourFormat = it) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                if (isEn) "Group Digits with Dots (100.000,00)" else "Rakamları Nokta ile Ayır (100.000,00)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = if (isEn) "Automatically separates thousands with dots while typing amounts."
                                else "Tutar girerken binlik basamakları otomatik olarak nokta ile ayırır.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = draft.autoGroupNumbers,
                            onCheckedChange = { draft = draft.copy(autoGroupNumbers = it) },
                            modifier = Modifier.testTag("switch_auto_group_numbers")
                        )
                    }
                    SettingsDropdownField(
                        label = if (isEn) "Swiped Reminder Snooze Interval" else "Kaydırılan Hatırlatma Tekrar Süresi",
                        selectedLabel = snoozeOptions.firstOrNull { it.first == draft.snoozeReminderHours }?.second
                            ?: (if (isEn) "After ${draft.snoozeReminderHours} Hours" else "${draft.snoozeReminderHours} Saat Sonra"),
                        options = snoozeOptions,
                        onSelect = { hrs -> draft = draft.copy(snoozeReminderHours = hrs) },
                        testTag = "dropdown_snooze_hours"
                    )
                }

                // 3.5 Dil
                SettingsSubSectionCard(
                    title = if (isEn) "Language" else "Dil",
                    subtitle = buildString {
                        append(currentLangLabel)
                        if (langDirty) append(if (isEn) " • Pending" else " • Bekleyen")
                    },
                    icon = Icons.Rounded.Language,
                    accentColor = Color(0xFF2563EB),
                    testTag = "section_language"
                ) {
                    SettingsDropdownField(
                        label = strings.settingsLanguage,
                        selectedLabel = currentLangLabel,
                        options = langOptions,
                        onSelect = { code -> draft = draft.copy(appLanguage = code) },
                        testTag = "dropdown_app_language"
                    )
                }

                // 3.6 Takvim
                SettingsSubSectionCard(
                    title = if (isEn) "Calendar" else "Takvim",
                    subtitle = buildString {
                        append(currentWeekStartLabel)
                        if (calDirty) append(if (isEn) " • Pending" else " • Bekleyen")
                    },
                    icon = Icons.Rounded.CalendarMonth,
                    accentColor = Color(0xFF4F46E5),
                    testTag = "section_calendar"
                ) {
                    SettingsDropdownField(
                        label = strings.settingsCalendarStart,
                        selectedLabel = currentWeekStartLabel,
                        options = weekStartOptions,
                        onSelect = { day -> draft = draft.copy(firstDayOfWeek = day) },
                        testTag = "dropdown_first_day_of_week"
                    )
                }

                // 3.7 Döviz ve Emtia Ayarları
                SettingsSubSectionCard(
                    title = if (isEn) "FX & Commodity Settings" else "Döviz ve Emtia Ayarları",
                    subtitle = buildString {
                        append("${draft.displayCurrency} • ${draft.selectedTickerCodes.joinToString(", ")}")
                        if (fxDirty) append(if (isEn) " • Pending" else " • Bekleyen")
                    },
                    icon = Icons.Rounded.CurrencyExchange,
                    accentColor = Color(0xFF0F766E),
                    testTag = "section_fx_settings"
                ) {
                    OutlinedButton(
                        onClick = { showTickerFilterDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (isEn) "Select FX & Commodities (${draft.selectedTickerCodes.joinToString(", ")})"
                            else "Döviz ve Emtia Seçimi (${draft.selectedTickerCodes.joinToString(", ")})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val activeAlertCount = prefs.fxRateAlerts.count { it.enabled }
                    OutlinedButton(
                        onClick = onOpenRateAlerts,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_fx_rate_alerts_button")
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (isEn) {
                                if (activeAlertCount > 0) "Rate Alerts & Tracking ($activeAlertCount active)"
                                else "Rate Alerts & Tracking"
                            } else {
                                if (activeAlertCount > 0) "Kur Alarmları & Takip ($activeAlertCount aktif)"
                                else "Kur Alarmları & Takip"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SettingsDropdownField(
                        label = if (isEn) "Rate Source" else "Kur Kaynağı",
                        selectedLabel = if (isEn) draft.rateSource.labelEn else draft.rateSource.labelTr,
                        options = MarketRateSource.entries.map { src -> src to (if (isEn) src.labelEn else src.labelTr) },
                        onSelect = { src -> draft = draft.copy(rateSource = src) },
                        testTag = "dropdown_rate_source"
                    )
                    val displayCurrencies = listOf(
                        "TRY" to (if (isEn) "TRY (₺) - Turkish Lira" else "TRY (₺) - Türk Lirası"),
                        "USD" to (if (isEn) "USD ($) - US Dollar" else "USD ($) - Amerikan Doları"),
                        "EUR" to (if (isEn) "EUR (€) - Euro" else "EUR (€) - Euro"),
                        "GBP" to (if (isEn) "GBP (£) - British Pound" else "GBP (£) - İngiliz Sterlini"),
                        "GRAM_ALTIN" to (if (isEn) "Gram Gold (gr)" else "Gram Altın (gr)")
                    )
                    SettingsDropdownField(
                        label = if (isEn) "App Display Currency" else "Genel Görüntüleme Para Birimi",
                        selectedLabel = displayCurrencies.firstOrNull { it.first == draft.displayCurrency }?.second
                            ?: displayCurrencies.first().second,
                        options = displayCurrencies,
                        onSelect = { code -> draft = draft.copy(displayCurrency = code) },
                        selectedLeadingIcon = {
                            MarketAssetIcon(
                                code = draft.displayCurrency,
                                shortSymbol = FinanceFormatters.currencySymbol(draft.displayCurrency),
                                size = 22.dp
                            )
                        },
                        optionLeadingIcon = { code ->
                            MarketAssetIcon(
                                code = code,
                                shortSymbol = FinanceFormatters.currencySymbol(code),
                                size = 22.dp
                            )
                        },
                        testTag = "dropdown_display_currency"
                    )
                }

                // 3.8 Dosya Erişim İzin Durumları
                SettingsSubSectionCard(
                    title = if (isEn) "File Access & Permissions" else "Dosya Erişim İzin Durumları",
                    subtitle = if (isEn) "$grantedPermCount / 5 permissions active" else "$grantedPermCount / 5 cihaz izni aktif",
                    icon = Icons.Rounded.VerifiedUser,
                    accentColor = Color(0xFFD97706),
                    testTag = "section_permissions"
                ) {
                    PermissionStatusRow(if (isEn) "Camera (Receipt / Invoice Scan)" else "Kamera (Fiş / Fatura Tarama)", permStatus.cameraGranted, isEn)
                    PermissionStatusRow(if (isEn) "Storage / Folder Access" else "Depolama / Klasör Erişimi", permStatus.storageAccessGranted, isEn)
                    if (permStatus.storageAccessGranted && prefs.storageTreeUri.isNotBlank()) {
                        Text(
                            text = if (isEn) {
                                "Selected folder: ${DeviceBridge.formatSafFolderName(Uri.parse(prefs.storageTreeUri))}"
                            } else {
                                "Seçili klasör: ${DeviceBridge.formatSafFolderName(Uri.parse(prefs.storageTreeUri))}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = IncomeGreen
                        )
                    } else if (!permStatus.storageAccessGranted) {
                        Text(
                            text = if (isEn) "Note: Per Android security rules, pick a folder under Documents."
                            else "Not: Android güvenlik kuralları gereği Belgeler (Documents) içinde bir klasör seçin.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PermissionStatusRow(if (isEn) "Calendar (Due Date Reminders)" else "Takvim (Ödeme & Vade Hatırlatma)", permStatus.calendarGranted, isEn)
                    PermissionStatusRow(if (isEn) "Contacts (Debt Person Picker)" else "Rehber (Borç / Alacak Kişi Seçimi)", permStatus.contactsGranted, isEn)
                    PermissionStatusRow(if (isEn) "Notifications" else "Bildirimler", permStatus.notificationsGranted, isEn)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { permLauncher.launch(DeviceBridge.requiredInitialPermissions()) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isEn) "Grant Permissions" else "İzinleri İsteyin")
                        }
                        OutlinedButton(
                            onClick = {
                                try {
                                    safFolderLauncher.launch(DeviceBridge.defaultDocumentsInitialUri())
                                } catch (_: Exception) {
                                    try {
                                        safFolderLauncher.launch(null)
                                    } catch (_: Exception) {
                                        viewModel.showMessage(if (isEn) "Folder picker not found on device." else "Cihazda klasör seçici bulunamadı.")
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isEn) "Storage Folder" else "Depolama Klasörü")
                        }
                    }
                    TextButton(
                        onClick = { DeviceBridge.openAppSettings(context) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(if (isEn) "Open Device App Settings" else "Cihaz Uygulama Ayarlarını Aç")
                    }
                }

                // 3.9 Yüzen Ana Buton Simge ve Renkleri
                SettingsSubSectionCard(
                    title = if (isEn) "Floating Hub Icon & Colors" else "Yüzen Ana Buton Simge ve Renkleri",
                    subtitle = if (hubDirty) (if (isEn) "Pending changes" else "Bekleyen değişiklik") else (if (isEn) "Customize icon, color & position" else "Simge, renk ve konumu özelleştir"),
                    icon = Icons.Rounded.Widgets,
                    accentColor = MaterialTheme.colorScheme.primary,
                    testTag = "section_floating_hub"
                ) {
                    val hubIcons = if (isEn) {
                        listOf(
                            "LIRA" to "₺ Symbol",
                            "BANK_WALLET" to "Wallet",
                            "WALLET" to "Purse",
                            "BANK" to "Bank",
                            "SAVINGS" to "Savings",
                            "CREDIT_CARD" to "Card",
                            "RECEIPT" to "Receipt",
                            "CHART" to "Reports",
                            "TRENDING" to "Markets",
                            "BOLT" to "Quick",
                            "WIDGETS" to "Tools",
                            "AI" to "Assistant",
                            "CALC" to "Calculator",
                            "SCAN" to "Scan",
                            "HOME" to "Home",
                            "STAR" to "Star"
                        )
                    } else {
                        listOf(
                            "LIRA" to "₺ Simge",
                            "BANK_WALLET" to "Cüzdan",
                            "WALLET" to "Portföy",
                            "BANK" to "Banka",
                            "SAVINGS" to "Birikim",
                            "CREDIT_CARD" to "Kart",
                            "RECEIPT" to "Fiş / Fatura",
                            "CHART" to "Rapor",
                            "TRENDING" to "Piyasa",
                            "BOLT" to "Hızlı",
                            "WIDGETS" to "Araçlar",
                            "AI" to "Asistan",
                            "CALC" to "Hesap Mak.",
                            "SCAN" to "Tarayıcı",
                            "HOME" to "Ev",
                            "STAR" to "Yıldız"
                        )
                    }
                    SettingsDropdownField(
                        label = if (isEn) "Floating Hub Main Icon" else "Yüzen Ana Buton Simgesi",
                        selectedLabel = hubIcons.firstOrNull { it.first == draft.masterHubIconKey }?.second ?: hubIcons.first().second,
                        options = hubIcons,
                        onSelect = { key -> draft = draft.copy(masterHubIconKey = key) },
                        selectedLeadingIcon = {
                            Icon(
                                imageVector = com.example.ui.components.resolveButtonIcon(draft.masterHubIconKey),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        optionLeadingIcon = { key ->
                            Icon(
                                imageVector = com.example.ui.components.resolveButtonIcon(key),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        testTag = "dropdown_master_hub_icon"
                    )
                    Text(
                        text = if (isEn) "Floating Hub Color" else "Yüzen Ana Buton Rengi",
                        style = MaterialTheme.typography.titleSmall
                    )
                    val hubColorChoices = listOf(0L, 0xFF0B6E4F, 0xFF1D4ED8, 0xFFD4A017, 0xFF5B21B6, 0xFFDC2626, 0xFF0F766E, 0xFFEA580C)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        hubColorChoices.forEach { hex ->
                            val swatch = if (hex == 0L) MaterialTheme.colorScheme.primary else Color(hex)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (draft.masterHubColorHex == hex) 3.dp else 1.dp,
                                        color = if (draft.masterHubColorHex == hex) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable { draft = draft.copy(masterHubColorHex = hex) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.resetFloatingButtons()
                            draft = draft.copy(masterHubIconKey = "LIRA", masterHubColorHex = 0L)
                            viewModel.showMessage(if (isEn) "Floating buttons and positions reset." else "Yüzen butonlar ve konumları sıfırlandı.")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isEn) "Reset Buttons & Positions" else "Butonları Sıfırla")
                    }
                }

                // 3.95 Uygulama Güncellemeleri (Otomatik sürüm kontrolü + APK indir & kur)
                AppUpdatesSettingsSubSection(
                    savedUrl = prefs.updateCheckUrl,
                    lastCheckedEpoch = prefs.lastUpdateCheckEpoch,
                    autoCheckEnabled = prefs.autoCheckUpdates,
                    onSaveUrl = { url -> viewModel.setUpdateCheckUrl(url) },
                    onToggleAutoCheck = { enabled -> viewModel.setAutoCheckUpdates(enabled) },
                    onCheckCompleted = { epoch -> viewModel.recordUpdateCheckTimestamp(epoch) },
                    onShowMessage = { msg -> viewModel.showMessage(msg) }
                )

                // 3.10 Tüm Verileri Sil, Sıfırla & Örnek Verileri Yükle
                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                OutlinedButton(
                    enabled = !isCloudSyncBusy,
                    onClick = { viewModel.loadSampleData() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("load_sample_data_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (isEn) "Load Sample Data" else "Örnek Verileri Yükle")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        enabled = !isCloudSyncBusy,
                        onClick = { showDeleteAllDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpenseRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.35f)
                            .heightIn(min = 48.dp)
                            .testTag("delete_all_data_button")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = if (isEn) "Delete All Data" else "Tüm Verileri Sil",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        enabled = !isCloudSyncBusy,
                        onClick = { showResetDesignDialog = true },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("reset_design_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = strings.designResetButton,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4. Dışa Aktar / Yükle (PDF, Excel, Çevrimdışı JSON Backup + Yedekten Yükle)
        item {
            ExpandableSettingsCard(
                title = if (isEn) "Export / Import" else "Dışa Aktar / Yükle",
                subtitle = if (isEn) "PDF, Excel, offline phone-to-phone backup" else "PDF, Excel, çevrimdışı yedek ve geri yükleme",
                icon = Icons.Rounded.FileDownload,
                accentColor = Color(0xFF0284C7),
                testTag = "section_export_import"
            ) {
                Text(
                    text = if (isEn) {
                        "Choose a format below. A dropdown will ask whether to export a specific section or all app data."
                    } else {
                        "Bir format seçin; açılan listeden belirli bir sayfa/bölümü veya tüm uygulama verilerini dışa aktarabilirsiniz."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = !isCloudSyncBusy,
                        onClick = { activeExportKindDialog = SettingsExportKind.PDF },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, Modifier.size(18.dp), tint = ExpenseRed)
                        Spacer(Modifier.size(4.dp))
                        Text("PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        enabled = !isCloudSyncBusy,
                        onClick = { activeExportKindDialog = SettingsExportKind.EXCEL },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_export_excel_button")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, Modifier.size(18.dp), tint = IncomeGreen)
                        Spacer(Modifier.size(4.dp))
                        Text("Excel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Button(
                    enabled = !isCloudSyncBusy,
                    onClick = { activeExportKindDialog = SettingsExportKind.OFFLINE_JSON },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("local_backup_export_button")
                ) {
                    Icon(Icons.Rounded.DataObject, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = if (isEn) "Offline Transfer Backup (.json)" else "Çevrimdışı Yedek Dışa Aktar (.json)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    enabled = !isCloudSyncBusy,
                    onClick = {
                        localBackupImportLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("local_backup_import_button")
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = if (isEn) "Import Backup File (Offline)" else "Yedek Dosyasından Yükle (İnternetsiz)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 5. Veri Yönetimi (Çöp Kutusu ve Arşiv)
        item {
            ExpandableSettingsCard(
                title = if (isEn) "Data Management" else "Veri Yönetimi",
                subtitle = if (isEn) "Trash and Archive" else "Çöp kutusu ve arşiv sayfaları",
                icon = Icons.Rounded.Storage,
                accentColor = Color(0xFF7C3AED),
                testTag = "section_data_management"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenTrashArchive(0) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_trash_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(strings.trashButtonLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onOpenTrashArchive(1) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_archive_button")
                    ) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(strings.archiveButtonLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // 8. In-App Bug & Note List (synced with BugNotesStandalonePage: active/resolved/archived counts, colors, pinned order & actions)
        item {
            var newBugText by remember { mutableStateOf("") }
            var inlineBugFilter by remember { mutableIntStateOf(0) } // 0=Aktif, 1=Bekleyen, 2=Çözüldü, 3=Arşiv
            val bugNotes = prefs.bugNotes
            val pinnedIds = prefs.pinnedBugNoteIds
            val activeNotes = remember(bugNotes) { bugNotes.filter { !it.archived } }
            val archivedNotes = remember(bugNotes) { bugNotes.filter { it.archived } }
            val openCount = remember(activeNotes) { activeNotes.count { !it.resolved } }
            val resolvedCount = remember(activeNotes) { activeNotes.count { it.resolved } }
            val visibleInlineNotes = remember(bugNotes, inlineBugFilter, pinnedIds) {
                bugNotes.filter { entry ->
                    when (inlineBugFilter) {
                        1 -> !entry.archived && !entry.resolved
                        2 -> !entry.archived && entry.resolved
                        3 -> entry.archived
                        else -> !entry.archived
                    }
                }.sortedWith(
                    compareBy<com.example.model.BugNoteEntry> {
                        val pos = pinnedIds.indexOf(it.id)
                        if (pos >= 0) pos else Int.MAX_VALUE
                    }
                )
            }
            val syncedSubtitle = if (bugNotes.isEmpty()) {
                if (isEn) "Log bugs or ideas anytime without leaving the app"
                else "Karşılaştığınız hataları unutmadan kaydedin"
            } else {
                buildString {
                    if (isEn) {
                        append("$openCount open • $resolvedCount resolved")
                        if (archivedNotes.isNotEmpty()) append(" • ${archivedNotes.size} archived")
                    } else {
                        append("$openCount açık • $resolvedCount çözüldü")
                        if (archivedNotes.isNotEmpty()) append(" • ${archivedNotes.size} arşivde")
                    }
                }
            }
            ExpandableSettingsCard(
                title = if (isEn) "Bug & Note List" else "Hata & Not Listesi",
                subtitle = syncedSubtitle,
                icon = Icons.Rounded.BugReport,
                accentColor = Color(0xFFEA580C),
                testTag = "section_bug_notes"
            ) {
                OutlinedButton(
                    onClick = onOpenBugNotes,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_open_bug_screen_button")
                ) {
                    Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        if (isEn) "Open Full Screen (Screenshot & Error Log)"
                        else "Tam Ekranı Aç (Ekran Görüntüsü & Hata Kaydı)"
                    )
                }
                OutlinedTextField(
                    value = newBugText,
                    onValueChange = { newBugText = it },
                    label = { Text(if (isEn) "Describe bug or note" else "Hata veya not yazın") },
                    placeholder = { Text(if (isEn) "e.g., Screen name & what happened..." else "Örn: Kart detayında şu oldu...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("bug_note_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        enabled = newBugText.isNotBlank(),
                        onClick = {
                            viewModel.addBugNote(newBugText)
                            newBugText = ""
                            inlineBugFilter = 0
                            viewModel.showMessage(if (isEn) "Saved to list." else "Listeye eklendi.")
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("bug_note_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (isEn) "Add to List" else "Listeye Ekle")
                    }
                    if (bugNotes.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                val targetList = visibleInlineNotes.ifEmpty { bugNotes }
                                com.example.ui.sheets.copyPlainTextToClipboard(
                                    context = context,
                                    label = "Cebimde Hesap Hata Listesi",
                                    text = com.example.ui.sheets.formatBugNotesForShare(targetList)
                                )
                                viewModel.showMessage(if (isEn) "Notes copied." else "Hata notları kopyalandı.")
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("bug_note_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = if (isEn) "Copy list" else "Listeyi kopyala", modifier = Modifier.size(18.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                val targetList = visibleInlineNotes.ifEmpty { bugNotes }
                                val text = com.example.ui.sheets.formatBugNotesForShare(targetList)
                                val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_SUBJECT, "Cebimde Hesap - Hata Listesi")
                                    putExtra(android.content.Intent.EXTRA_TEXT, text)
                                }
                                runCatching {
                                    context.startActivity(
                                        android.content.Intent.createChooser(sendIntent, if (isEn) "Share bug list" else "Hata listesini paylaş")
                                    )
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("bug_note_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = if (isEn) "Share" else "Paylaş", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (bugNotes.isNotEmpty()) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val tabs = listOf(
                            0 to (if (isEn) "Active (${activeNotes.size})" else "Aktif (${activeNotes.size})"),
                            1 to (if (isEn) "Open ($openCount)" else "Bekleyen ($openCount)"),
                            2 to (if (isEn) "Resolved ($resolvedCount)" else "Çözüldü ($resolvedCount)"),
                            3 to (if (isEn) "Archive (${archivedNotes.size})" else "Arşiv (${archivedNotes.size})")
                        )
                        tabs.forEach { (idx, label) ->
                            FilterChip(
                                selected = inlineBugFilter == idx,
                                onClick = { inlineBugFilter = idx },
                                label = { Text(label) },
                                modifier = Modifier.testTag("settings_bug_filter_$idx")
                            )
                        }
                    }
                    if (visibleInlineNotes.isEmpty()) {
                        Text(
                            text = if (isEn) "No items in this filter." else "Bu filtrede kayıt bulunmuyor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            visibleInlineNotes.forEach { entry ->
                                val isPinned = entry.id in pinnedIds
                                val statusAccent = when {
                                    entry.archived -> MaterialTheme.colorScheme.outline
                                    entry.resolved -> IncomeGreen
                                    else -> WarningAmber
                                }
                                val cardBg = when {
                                    entry.archived -> MaterialTheme.colorScheme.surfaceContainerLow
                                    entry.resolved -> IncomeGreen.copy(alpha = 0.10f)
                                    else -> WarningAmber.copy(alpha = 0.10f)
                                }
                                val catLabel = when (entry.category.uppercase()) {
                                    "ONERI" -> if (isEn) "Idea" else "Öneri"
                                    "NOT" -> if (isEn) "Note" else "Not"
                                    else -> if (isEn) "Bug" else "Hata"
                                }
                                Surface(
                                    onClick = onOpenBugNotes,
                                    shape = RoundedCornerShape(12.dp),
                                    color = cardBg,
                                    border = BorderStroke(1.dp, statusAccent.copy(alpha = if (entry.archived) 0.28f else 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = statusAccent.copy(alpha = 0.18f)
                                            ) {
                                                Text(
                                                    text = if (entry.archived) (if (isEn) "Archived" else "Arşivde") else catLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = statusAccent,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (entry.screenName.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                                                ) {
                                                    Text(
                                                        text = entry.screenName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.weight(1f))
                                            if (isPinned) {
                                                Icon(
                                                    Icons.Rounded.PushPin,
                                                    contentDescription = if (isEn) "Pinned" else "Sabitlendi",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = FinanceFormatters.formatDate(entry.createdAtEpoch),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = entry.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (entry.errorMessage.isNotBlank()) {
                                            Text(
                                                text = entry.errorMessage,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ExpenseRed,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!entry.archived) {
                                                IconButton(onClick = { viewModel.toggleBugNoteResolved(entry.id) }) {
                                                    Icon(
                                                        if (entry.resolved) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                        contentDescription = if (entry.resolved) (if (isEn) "Mark open" else "Bekleyen yap") else (if (isEn) "Mark resolved" else "Çözüldü işaretle"),
                                                        tint = if (entry.resolved) IncomeGreen else WarningAmber,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            IconButton(onClick = {
                                                val nextArch = !entry.archived
                                                viewModel.setBugNoteArchived(entry.id, nextArch)
                                                viewModel.showMessage(
                                                    if (nextArch) (if (isEn) "Moved to archive." else "Arşive taşındı.")
                                                    else (if (isEn) "Restored from archive." else "Arşivden geri alındı.")
                                                )
                                            }) {
                                                Icon(
                                                    if (entry.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                                    contentDescription = if (entry.archived) (if (isEn) "Restore" else "Arşivden çıkar") else (if (isEn) "Archive" else "Arşivle"),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            IconButton(onClick = { viewModel.removeBugNote(entry.id) }) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = if (isEn) "Delete note" else "Notu sil",
                                                    tint = ExpenseRed,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    TextButton(onClick = { viewModel.clearBugNotes() }) {
                        Text(if (isEn) "Clear List" else "Listeyi Temizle", color = ExpenseRed)
                    }
                }
            }
        }
    }

        // Sticky floating Apply / Discard bar whenever staged changes differ from saved preferences
        AnimatedVisibility(
            visible = hasPendingChanges,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_apply_bar")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.pendingChangesTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { draft = savedDraft },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_discard_button")
                        ) {
                            Text(if (isEn) "Discard" else "Vazgeç")
                        }
                        Button(
                            onClick = applyAllDraft,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_apply_button")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(if (isEn) "Apply Changes" else "Değişiklikleri Uygula", maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showResetDesignDialog) {
        AlertDialog(
            onDismissRequest = { showResetDesignDialog = false },
            icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(strings.designResetDialogTitle) },
            text = { Text(strings.designResetDialogBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDesignDialog = false
                        viewModel.resetAppDesign(strings.designResetDoneMsg)
                        draft = draft.copy(
                            themeMode = ThemeMode.AUTO_SYSTEM,
                            accentPreset = AccentColorPreset.PARLIAMENT_BLUE,
                            darkStartHour = 20,
                            darkEndHour = 7,
                            powerSavingMode = PowerSavingMode.OFF,
                            masterHubIconKey = "LIRA",
                            masterHubColorHex = 0L,
                            autoGroupNumbers = true,
                            selectedTickerCodes = listOf("USD", "EUR", "GRAM_ALTIN"),
                            rateSource = MarketRateSource.AUTO,
                            hiddenSummaryCards = emptySet()
                        )
                    }
                ) { Text(strings.designResetConfirm) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDesignDialog = false }) { Text(strings.discard) }
            }
        )
    }

    activeExportKindDialog?.let { exportKind ->
        ScopedExportPickerDialog(
            kind = exportKind,
            onDismiss = { activeExportKindDialog = null },
            onConfirm = { chosenScope ->
                activeExportKindDialog = null
                when (exportKind) {
                    SettingsExportKind.PDF, SettingsExportKind.EXCEL -> {
                        val format = if (exportKind == SettingsExportKind.PDF) ExportFormat.PDF else ExportFormat.EXCEL
                        scope.launch {
                            viewModel.setCloudSyncBusy(true)
                            val res = ExportManager.generateAndShare(
                                context = context,
                                scope = chosenScope,
                                format = format,
                                transactions = transactions,
                                debts = debts,
                                accounts = accounts,
                                storageTreeUri = prefs.storageTreeUri
                            )
                            viewModel.setCloudSyncBusy(false)
                            res.onSuccess { uri ->
                                ExportManager.launchShareIntent(context, uri, format, chosenScope)
                            }.onFailure { err ->
                                viewModel.showMessage(
                                    "${if (isEn) "Export error" else "Dışa aktarma hatası"}: ${err.localizedMessage}"
                                )
                            }
                        }
                    }
                    SettingsExportKind.OFFLINE_JSON -> {
                        pendingOfflineExportScope = chosenScope
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        val scopeSlug = chosenScope.name.lowercase(Locale.US)
                        localBackupExportLauncher.launch("cebimde_hesap_${scopeSlug}_$stamp.json")
                    }
                }
            }
        )
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            icon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = ExpenseRed) },
            title = { Text(if (isEn) "Delete All Data" else "Tüm Verileri Sil") },
            text = {
                Text(
                    if (isEn) {
                        "All incomes, expenses, debts, bank/card accounts, reminders, and salary history on this account will be permanently deleted. This cannot be undone (you can restore from a backup if available)."
                    } else {
                        "Hesabınızdaki tüm gelirler, giderler, borçlar, banka/kart hesapları, hatırlatıcılar ve maaş geçmişi kalıcı olarak silinecek. Bu işlem geri alınamaz (Google Drive yedeğiniz varsa daha sonra yükleyebilirsiniz)."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAllDialog = false
                        viewModel.deleteAllUserData()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpenseRed,
                        contentColor = Color.White
                    )
                ) { Text(if (isEn) "Yes, Delete All" else "Evet, Tümünü Sil") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) { Text(strings.discard) }
            }
        )
    }

    if (showRestoreDriveDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDriveDialog = false },
            icon = { Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(if (isEn) "Restore from Google Drive" else "Google Drive'dan Yükle") },
            text = {
                Text(
                    if (isEn) {
                        "The latest Cebimde Hesap backup in your Google Drive will be downloaded and replace your current data. Continue?"
                    } else {
                        "Google Drive hesabınızdaki son Cebimde Hesap yedeği indirilecek ve mevcut verilerinizin yerine yüklenecektir. Devam etmek istiyor musunuz?"
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    showRestoreDriveDialog = false
                    startDriveOperation(PendingDriveOperation.RESTORE)
                }) { Text(if (isEn) "Restore Backup" else "Yedeği Yükle") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDriveDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showSalaryPinFallback) {
        com.example.ui.components.SecurityVerifyDialog(
            hasPin = prefs.hasPin,
            biometricEnabled = biometricCapableGlobal,
            verifyPin = { viewModel.verifyPin(it) },
            onVerified = {
                salarySectionExpanded = true
                showSalaryPinFallback = false
            },
            onDismiss = { showSalaryPinFallback = false }
        )
    }

    if (showSecurityConfirmPinDialog) {
        com.example.ui.components.SecurityVerifyDialog(
            hasPin = prefs.hasPin,
            biometricEnabled = false,
            verifyPin = { viewModel.verifyPin(it) },
            onVerified = {
                pendingSecurityConfirmAction?.invoke()
                pendingSecurityConfirmAction = null
                showSecurityConfirmPinDialog = false
            },
            onDismiss = {
                pendingSecurityConfirmAction = null
                showSecurityConfirmPinDialog = false
            }
        )
    }

    // PIN Setup / Change Dialog
    if (showPinSetupDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            title = {
                Text(
                    if (prefs.hasPin) (if (isEn) "Change App PIN" else "Uygulama Şifresini Değiştir")
                    else (if (isEn) "Set App PIN" else "Uygulama Şifresi Belirle")
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(8); err = null },
                        label = { Text(if (isEn) "New PIN (At least 4 digits)" else "Yeni PIN (En az 4 rakam)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { confirmPin = it.filter { c -> c.isDigit() }.take(8); err = null },
                        label = { Text(if (isEn) "Confirm PIN" else "PIN Tekrar") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    err?.let { msg ->
                        Text(msg, color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newPin.length < 4) {
                        err = if (isEn) "PIN must be at least 4 digits." else "Şifre en az 4 rakam olmalıdır."
                    } else if (newPin != confirmPin) {
                        err = if (isEn) "PINs do not match." else "Girilen şifreler uyuşmuyor."
                    } else {
                        viewModel.setPin(newPin)
                        viewModel.showMessage(if (isEn) "App PIN saved." else "Uygulama şifresi kaydedildi.")
                        showPinSetupDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // Forgot PIN -> Re-authenticate with Google Sign-In to reset PIN
    if (showForgotPinDialog) {
        AlertDialog(
            onDismissRequest = { showForgotPinDialog = false },
            title = { Text(if (isEn) "Reset PIN with Google" else "Şifreyi Google ile Sıfırla") },
            text = {
                Text(
                    if (isEn) {
                        "Re-authenticate with your Google account to reset your forgotten app PIN."
                    } else {
                        "Mevcut Google hesabınızı yeniden doğrulayarak unuttuğunuz uygulama PIN şifresini sıfırlayabilirsiniz."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            viewModel.setPin("")
                            viewModel.showMessage(
                                if (isEn) "Identity verified. Old PIN removed, you can set a new one."
                                else "Kimlik doğrulandı. Eski PIN kaldırıldı, yeni şifre belirleyebilirsiniz."
                            )
                            showForgotPinDialog = false
                            showPinSetupDialog = true
                        },
                        onAuthError = { msg ->
                            viewModel.showMessage(
                                if (isEn) "Verification failed: $msg" else "Doğrulama başarısız: $msg"
                            )
                        },
                        scope = scope
                    )
                }) { Text(if (isEn) "Verify with Google" else "Google ile Doğrula") }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPinDialog = false }) { Text(strings.discard) }
            }
        )
    }

    // Ticker Selection Dialog from Settings (stages into draft; user confirms with Apply)
    if (showTickerFilterDialog) {
        val tempSelection = remember(draft.selectedTickerCodes) {
            mutableStateListOf<String>().apply { addAll(draft.selectedTickerCodes) }
        }
        AlertDialog(
            onDismissRequest = { showTickerFilterDialog = false },
            title = { Text(if (isEn) "Top Row FX & Commodities (Pick 3)" else "Üst Satır Döviz & Emtia (3 Adet)") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(quotes) { quote ->
                        val checked = quote.code in tempSelection
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) {
                                        if (tempSelection.size > 1) tempSelection.remove(quote.code)
                                    } else {
                                        if (tempSelection.size >= 3) tempSelection.removeAt(0)
                                        tempSelection.add(quote.code)
                                    }
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (checked) {
                                        if (tempSelection.size > 1) tempSelection.remove(quote.code)
                                    } else {
                                        if (tempSelection.size >= 3) tempSelection.removeAt(0)
                                        tempSelection.add(quote.code)
                                    }
                                }
                            )
                            com.example.ui.components.MarketAssetIcon(
                                code = quote.code,
                                shortSymbol = quote.shortSymbol,
                                size = 24.dp
                            )
                            Spacer(Modifier.size(8.dp))
                            Text("${localizedQuoteName(quote.code, quote.displayName, lang)} (${quote.shortSymbol})", modifier = Modifier.weight(1f))
                            Text(FinanceFormatters.formatMoney(quote.priceTry), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = tempSelection.size == 3,
                    onClick = {
                        draft = draft.copy(selectedTickerCodes = tempSelection.toList())
                        showTickerFilterDialog = false
                    }
                ) { Text(strings.select) }
            },
            dismissButton = {
                TextButton(onClick = { showTickerFilterDialog = false }) { Text(strings.close) }
            }
        )
    }

    if (showUnsavedDialog && hasPendingChanges) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = {
                Text(
                    text = if (isEn) "Unsaved Settings Changes" else "Kaydedilmemiş Ayar Değişiklikleri",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isEn) {
                        "You have pending changes in settings. Would you like to apply or discard them?"
                    } else {
                        "Ayarlarda henüz uygulanmamış değişiklikleriniz var. Uygulamak ister misiniz?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        applyAllDraft()
                        showUnsavedDialog = false
                    },
                    modifier = Modifier.testTag("unsaved_dialog_apply_button")
                ) {
                    Text(if (isEn) "Apply Changes" else "Değişiklikleri Uygula")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        draft = savedDraft
                        showUnsavedDialog = false
                    },
                    modifier = Modifier.testTag("unsaved_dialog_discard_button")
                ) {
                    Text(if (isEn) "Discard" else "Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun ExpandableSettingsCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    initiallyExpanded: Boolean = false,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    expandedOverride: Boolean? = null,
    onToggleOverride: (() -> Unit)? = null,
    testTag: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    var localExpanded by remember { mutableStateOf(initiallyExpanded) }
    val expanded = expandedOverride ?: localExpanded
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "settings_chevron"
    )

    com.example.ui.components.FintechSurfaceCard(
        accentColor = accentColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clickable {
                        if (onToggleOverride != null) onToggleOverride()
                        else localExpanded = !localExpanded
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                com.example.ui.components.IconMedallion(
                    icon = icon,
                    tint = accentColor,
                    sizeDp = 38,
                    iconSizeDp = 20
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) (if (isEn) "Collapse" else "Daralt") else (if (isEn) "Expand" else "Genişlet"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(arrowRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(label: String, granted: Boolean, isEn: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                contentDescription = if (granted) (if (isEn) "Granted" else "İzin Verildi") else (if (isEn) "Denied" else "İzin Yok"),
                tint = if (granted) IncomeGreen else ExpenseRed,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (granted) (if (isEn) "Allowed" else "İzinli") else (if (isEn) "Off" else "Kapalı"),
                style = MaterialTheme.typography.labelMedium,
                color = if (granted) IncomeGreen else ExpenseRed
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> SettingsDropdownField(
    label: String,
    selectedLabel: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    selectedLeadingIcon: (@Composable () -> Unit)? = null,
    optionLeadingIcon: (@Composable (T) -> Unit)? = null,
    testTag: String = ""
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = selectedLeadingIcon,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { (value, textLabel) ->
                DropdownMenuItem(
                    leadingIcon = optionLeadingIcon?.let { iconFn -> { iconFn(value) } },
                    text = { Text(textLabel) },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    }
                )
            }
        }
    }
}
