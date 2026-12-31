package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BugNoteEntry
import com.example.model.ChatMessage
import com.example.model.CustomCategory
import com.example.model.FloatingActionId
import com.example.model.FxRateAlert
import com.example.model.FxRateAlertCodec
import com.example.model.LearnedScanTemplate
import com.example.model.PowerSavingMode
import com.example.model.ScanHistoryEntry
import com.example.model.ScanLearningCodec
import com.example.model.VirtualCardInfo
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cebimde_hesap_prefs")

enum class MarketRateSource(val key: String, val labelTr: String, val labelEn: String) {
    AUTO("AUTO", "Otomatik (En İyi Kaynak)", "Automatic (Best Source)"),
    TRUNCGIL("TRUNCGIL", "Truncgil Finans (Kapalıçarşı/TCMB)", "Truncgil Finance (TR Market)"),
    EXCHANGE_RATE_API("EXCHANGE_RATE_API", "ExchangeRate-API + Spot Altın", "ExchangeRate-API + Spot Gold");

    companion object {
        fun fromKey(key: String?): MarketRateSource =
            entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class SummaryTimeFilter(val key: String, val labelTr: String, val labelEn: String) {
    DAY("DAY", "Gün", "Day"),
    WEEK("WEEK", "Hafta", "Week"),
    MONTH("MONTH", "Ay", "Month"),
    YEAR("YEAR", "Yıl", "Year"),
    ALL("ALL", "Tümü", "All");

    fun label(isEn: Boolean): String = if (isEn) labelEn else labelTr

    companion object {
        fun fromKey(key: String?): SummaryTimeFilter =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ALL
    }
}

data class SummaryBoxTimeSelection(
    val filter: SummaryTimeFilter = SummaryTimeFilter.ALL,
    val year: Int? = null,
    val month: Int? = null, // 0..11 (Calendar.MONTH)
    val anchorEpoch: Long? = null // Exact start-of-day or start-of-week epoch for DAY / WEEK
)

data class FloatingButtonPref(
    val id: FloatingActionId,
    val iconKey: String,
    val colorHex: Long,
    val visible: Boolean = true
)

data class AppPreferencesState(
    val themeMode: ThemeMode = ThemeMode.AUTO_SYSTEM,
    val accentPreset: AccentColorPreset = AccentColorPreset.PARLIAMENT_BLUE,
    val darkStartHour: Int = 20,
    val darkStartMinute: Int = 0,
    val darkEndHour: Int = 7,
    val darkEndMinute: Int = 0,
    val powerSavingMode: PowerSavingMode = PowerSavingMode.OFF,
    val timeZoneId: String = "Europe/Istanbul",
    val use24HourFormat: Boolean = true,
    val selectedTickerCodes: List<String> = listOf("USD", "EUR", "GRAM_ALTIN"),
    val lastRatesUpdateEpoch: Long = 0L,
    val cachedRatesJson: String = "",
    val hubOffsetXRatio: Float = 0.88f,
    val hubOffsetYRatio: Float = 0.78f,
    val buttonPrefs: Map<FloatingActionId, FloatingButtonPref> = defaultFloatingButtons(),
    val pinHash: String = "",
    val biometricEnabled: Boolean = false,
    val autoLockSeconds: Int = 60,
    val initialPermissionsRequested: Boolean = false,
    val storageTreeGranted: Boolean = false,
    val storageTreeUri: String = "",
    val masterHubIconKey: String = "LIRA",
    val sampleDataSeeded: Boolean = false,
    val searchHistory: List<String> = emptyList(),
    val favoriteQueries: List<String> = listOf("Doğalgaz", "Kredi Kartı", "Altın Borcu", "KDV"),
    val snoozeReminderHours: Int = 24,
    val appLanguage: String = "tr",
    val firstDayOfWeek: Int = java.util.Calendar.MONDAY,
    val autoGroupNumbers: Boolean = true,
    val rateSource: MarketRateSource = MarketRateSource.AUTO,
    val hiddenSummaryCards: Set<String> = emptySet(),
    val hiddenBoxes: Set<String> = emptySet(),
    val summaryBoxTimeFilters: Map<String, SummaryBoxTimeSelection> = emptyMap(),
    val fxDemoDebtMigrated: Boolean = false,
    val lockSalarySectionWithBiometric: Boolean = true,
    val bugNotes: List<BugNoteEntry> = emptyList(),
    val displayCurrency: String = "TRY",
    val launcherIconKey: String = "DEFAULT",
    val masterHubColorHex: Long = 0L,
    val fabButtonOrder: List<FloatingActionId> = FloatingActionId.entries,
    val customCategories: List<CustomCategory> = emptyList(),
    val virtualCards: List<VirtualCardInfo> = emptyList(),
    val pinnedTxIds: List<String> = emptyList(),
    val lockedTxIds: Set<String> = emptySet(),
    val pinnedDebtIds: List<String> = emptyList(),
    val lockedDebtIds: Set<String> = emptySet(),
    val pinnedAccountIds: List<String> = emptyList(),
    val lockedAccountIds: Set<String> = emptySet(),
    val summaryCardOrder: List<String> = emptyList(),
    val pinnedSummaryCards: List<String> = emptyList(),
    val lockedSummaryCards: Set<String> = emptySet(),
    val lockedSummarySnapshots: Map<String, Double> = emptyMap(),
    val summaryCardCurrencies: Map<String, String> = emptyMap(),
    val summaryCardTitles: Map<String, String> = emptyMap(),
    val summaryCardColors: Map<String, Long> = emptyMap(),
    val pinnedFamilyIds: List<String> = emptyList(),
    val lockedFamilyIds: Set<String> = emptySet(),
    val pinnedBugNoteIds: List<String> = emptyList(),
    val lockedBugNoteIds: Set<String> = emptySet(),
    val pinnedSalaryIds: List<String> = emptyList(),
    val lockedSalaryIds: Set<String> = emptySet(),
    val categoryBudgetLimits: Map<String, Double> = emptyMap(),
    val budgetAlertsEnabled: Boolean = true,
    val showSalaryGlobally: Boolean = false,
    val bottomBarPinned: Boolean = true,
    val dismissedAnomalyIds: Set<String> = emptySet(),
    val localProfilePhotoPath: String = "",
    val heroBgTheme: String = "OCEAN_WAVES",
    val heroBgDynamicByDebt: Boolean = true,
    val heroBgAnimated: Boolean = true,
    val updateCheckUrl: String = "",
    val lastUpdateCheckEpoch: Long = 0L,
    val autoCheckUpdates: Boolean = true,
    val learnedScanTemplates: List<LearnedScanTemplate> = emptyList(),
    val scanHistory: List<ScanHistoryEntry> = emptyList(),
    val aiChatHistory: List<ChatMessage> = emptyList(),
    val fxRateAlerts: List<FxRateAlert> = emptyList()
) {
    val hasPin: Boolean get() = pinHash.isNotEmpty()
    fun summaryTimeSelectionFor(boxKey: String): SummaryBoxTimeSelection =
        summaryBoxTimeFilters[boxKey] ?: SummaryBoxTimeSelection()
    fun summaryTimeFilterFor(boxKey: String): SummaryTimeFilter =
        summaryTimeSelectionFor(boxKey).filter
}

fun defaultFloatingButtons(): Map<FloatingActionId, FloatingButtonPref> = mapOf(
    FloatingActionId.QUICK_ADD to FloatingButtonPref(FloatingActionId.QUICK_ADD, "ADD", 0xFF0B6E4F, true),
    FloatingActionId.AI_ASSISTANT to FloatingButtonPref(FloatingActionId.AI_ASSISTANT, "AI", 0xFFD4A017, true),
    FloatingActionId.SEARCH to FloatingButtonPref(FloatingActionId.SEARCH, "SEARCH", 0xFF163A8A, true),
    FloatingActionId.CALCULATOR to FloatingButtonPref(FloatingActionId.CALCULATOR, "CALC", 0xFF5B21B6, true),
    FloatingActionId.EXPORT to FloatingButtonPref(FloatingActionId.EXPORT, "EXPORT", 0xFF0F766E, true),
    FloatingActionId.BUG_NOTE to FloatingButtonPref(FloatingActionId.BUG_NOTE, "BUG", 0xFFEA580C, true)
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val DARK_START_H = intPreferencesKey("dark_start_h")
        val DARK_START_M = intPreferencesKey("dark_start_m")
        val DARK_END_H = intPreferencesKey("dark_end_h")
        val DARK_END_M = intPreferencesKey("dark_end_m")
        val POWER_MODE = stringPreferencesKey("power_mode")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")
        val USE_24H = booleanPreferencesKey("use_24h")
        val TICKER_CODES = stringPreferencesKey("ticker_codes")
        val LAST_RATES_EPOCH = longPreferencesKey("last_rates_epoch")
        val CACHED_RATES_JSON = stringPreferencesKey("cached_rates_json")
        val HUB_X = floatPreferencesKey("hub_x")
        val HUB_Y = floatPreferencesKey("hub_y")
        val BUTTON_PREFS_JSON = stringPreferencesKey("button_prefs_json")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AUTO_LOCK_SEC = intPreferencesKey("auto_lock_sec")
        val INITIAL_PERMS_REQUESTED = booleanPreferencesKey("initial_perms_requested")
        val STORAGE_TREE_GRANTED = booleanPreferencesKey("storage_tree_granted")
        val STORAGE_TREE_URI = stringPreferencesKey("storage_tree_uri")
        val MASTER_HUB_ICON = stringPreferencesKey("master_hub_icon")
        val SAMPLE_DATA_SEEDED = booleanPreferencesKey("sample_data_seeded")
        val SEARCH_HISTORY = stringPreferencesKey("search_history")
        val FAVORITE_QUERIES = stringPreferencesKey("favorite_queries")
        val SNOOZE_REMINDER_HOURS = intPreferencesKey("snooze_reminder_hours")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val FIRST_DAY_OF_WEEK = intPreferencesKey("first_day_of_week")
        val AUTO_GROUP_NUMBERS = booleanPreferencesKey("auto_group_numbers")
        val RATE_SOURCE = stringPreferencesKey("rate_source")
        val HIDDEN_SUMMARY_CARDS = stringPreferencesKey("hidden_summary_cards")
        val HIDDEN_BOXES = stringPreferencesKey("hidden_boxes")
        val SUMMARY_BOX_TIME_FILTERS = stringPreferencesKey("summary_box_time_filters")
        val FX_DEMO_DEBT_MIGRATED = booleanPreferencesKey("fx_demo_debt_migrated")
        val LOCK_SALARY_BIOMETRIC = booleanPreferencesKey("lock_salary_biometric")
        val BUG_NOTES_JSON = stringPreferencesKey("bug_notes_json")
        val DISPLAY_CURRENCY = stringPreferencesKey("display_currency")
        val LAUNCHER_ICON_KEY = stringPreferencesKey("launcher_icon_key")
        val MASTER_HUB_COLOR_HEX = longPreferencesKey("master_hub_color_hex")
        val FAB_BUTTON_ORDER = stringPreferencesKey("fab_button_order")
        val CUSTOM_CATEGORIES_JSON = stringPreferencesKey("custom_categories_json")
        val VIRTUAL_CARDS_JSON = stringPreferencesKey("virtual_cards_json")
        val PINNED_TX_IDS = stringPreferencesKey("pinned_tx_ids")
        val LOCKED_TX_IDS = stringPreferencesKey("locked_tx_ids")
        val PINNED_DEBT_IDS = stringPreferencesKey("pinned_debt_ids")
        val LOCKED_DEBT_IDS = stringPreferencesKey("locked_debt_ids")
        val PINNED_ACCOUNT_IDS = stringPreferencesKey("pinned_account_ids")
        val LOCKED_ACCOUNT_IDS = stringPreferencesKey("locked_account_ids")
        val SUMMARY_CARD_ORDER = stringPreferencesKey("summary_card_order")
        val PINNED_SUMMARY_CARDS = stringPreferencesKey("pinned_summary_cards")
        val LOCKED_SUMMARY_CARDS = stringPreferencesKey("locked_summary_cards")
        val LOCKED_SUMMARY_SNAPSHOTS_JSON = stringPreferencesKey("locked_summary_snapshots_json")
        val SUMMARY_CARD_CURRENCIES_JSON = stringPreferencesKey("summary_card_currencies_json")
        val SUMMARY_CARD_TITLES_JSON = stringPreferencesKey("summary_card_titles_json")
        val SUMMARY_CARD_COLORS_JSON = stringPreferencesKey("summary_card_colors_json")
        val PINNED_FAMILY_IDS = stringPreferencesKey("pinned_family_ids")
        val LOCKED_FAMILY_IDS = stringPreferencesKey("locked_family_ids")
        val PINNED_BUGNOTE_IDS = stringPreferencesKey("pinned_bugnote_ids")
        val LOCKED_BUGNOTE_IDS = stringPreferencesKey("locked_bugnote_ids")
        val PINNED_SALARY_IDS = stringPreferencesKey("pinned_salary_ids")
        val LOCKED_SALARY_IDS = stringPreferencesKey("locked_salary_ids")
        val CATEGORY_BUDGET_LIMITS_JSON = stringPreferencesKey("category_budget_limits_json")
        val BUDGET_ALERTS_ENABLED = booleanPreferencesKey("budget_alerts_enabled")
        val SHOW_SALARY_GLOBALLY = booleanPreferencesKey("show_salary_globally")
        val BOTTOM_BAR_PINNED = booleanPreferencesKey("bottom_bar_pinned")
        val DISMISSED_ANOMALY_IDS = stringPreferencesKey("dismissed_anomaly_ids")
        val LOCAL_PROFILE_PHOTO_PATH = stringPreferencesKey("local_profile_photo_path")
        val HERO_BG_THEME = stringPreferencesKey("hero_bg_theme")
        val HERO_BG_DYNAMIC_BY_DEBT = booleanPreferencesKey("hero_bg_dynamic_by_debt")
        val HERO_BG_ANIMATED = booleanPreferencesKey("hero_bg_animated")
        val UPDATE_CHECK_URL = stringPreferencesKey("update_check_url")
        val LAST_UPDATE_CHECK_EPOCH = longPreferencesKey("last_update_check_epoch")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LEARNED_SCAN_TEMPLATES_JSON = stringPreferencesKey("learned_scan_templates_json")
        val SCAN_HISTORY_JSON = stringPreferencesKey("scan_history_json")
        val AI_CHAT_HISTORY_JSON = stringPreferencesKey("ai_chat_history_json")
        val FX_RATE_ALERTS_JSON = stringPreferencesKey("fx_rate_alerts_json")
        val LAST_SYNCED_CLOUD_UID = stringPreferencesKey("last_synced_cloud_uid")

        val SYNCED_STRING_KEYS: List<Preferences.Key<String>> = listOf(
            THEME_MODE, ACCENT_PRESET, POWER_MODE, TIMEZONE_ID,
            TICKER_CODES, BUTTON_PREFS_JSON, MASTER_HUB_ICON, FAB_BUTTON_ORDER,
            SEARCH_HISTORY, FAVORITE_QUERIES, APP_LANGUAGE, RATE_SOURCE,
            HIDDEN_SUMMARY_CARDS, HIDDEN_BOXES, SUMMARY_BOX_TIME_FILTERS,
            BUG_NOTES_JSON, DISPLAY_CURRENCY, LAUNCHER_ICON_KEY,
            CUSTOM_CATEGORIES_JSON, VIRTUAL_CARDS_JSON,
            PINNED_TX_IDS, LOCKED_TX_IDS,
            PINNED_DEBT_IDS, LOCKED_DEBT_IDS,
            PINNED_ACCOUNT_IDS, LOCKED_ACCOUNT_IDS,
            SUMMARY_CARD_ORDER, PINNED_SUMMARY_CARDS, LOCKED_SUMMARY_CARDS, LOCKED_SUMMARY_SNAPSHOTS_JSON,
            SUMMARY_CARD_CURRENCIES_JSON, SUMMARY_CARD_TITLES_JSON, SUMMARY_CARD_COLORS_JSON,
            PINNED_FAMILY_IDS, LOCKED_FAMILY_IDS,
            PINNED_BUGNOTE_IDS, LOCKED_BUGNOTE_IDS,
            PINNED_SALARY_IDS, LOCKED_SALARY_IDS,
            CATEGORY_BUDGET_LIMITS_JSON,
            DISMISSED_ANOMALY_IDS,
            HERO_BG_THEME,
            UPDATE_CHECK_URL,
            LEARNED_SCAN_TEMPLATES_JSON,
            FX_RATE_ALERTS_JSON
        ).sortedBy { it.name }

        val SYNCED_INT_KEYS: List<Preferences.Key<Int>> = listOf(
            DARK_START_H, DARK_START_M, DARK_END_H, DARK_END_M,
            AUTO_LOCK_SEC, SNOOZE_REMINDER_HOURS, FIRST_DAY_OF_WEEK
        ).sortedBy { it.name }

        val SYNCED_LONG_KEYS: List<Preferences.Key<Long>> = listOf(
            MASTER_HUB_COLOR_HEX
        ).sortedBy { it.name }

        val SYNCED_FLOAT_KEYS: List<Preferences.Key<Float>> = listOf(
            HUB_X, HUB_Y
        ).sortedBy { it.name }

        val SYNCED_BOOLEAN_KEYS: List<Preferences.Key<Boolean>> = listOf(
            USE_24H, AUTO_GROUP_NUMBERS, LOCK_SALARY_BIOMETRIC,
            BUDGET_ALERTS_ENABLED, SHOW_SALARY_GLOBALLY, BOTTOM_BAR_PINNED,
            HERO_BG_DYNAMIC_BY_DEBT, HERO_BG_ANIMATED,
            AUTO_CHECK_UPDATES
        ).sortedBy { it.name }
    }

    val preferencesFlow: Flow<AppPreferencesState> = context.dataStore.data.map { prefs ->
        val tickers = prefs[Keys.TICKER_CODES]
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.distinct()
            ?.take(5)
            ?.takeIf { it.isNotEmpty() }
            ?: listOf("USD", "EUR", "GRAM_ALTIN")

        val hiddenCards = prefs[Keys.HIDDEN_SUMMARY_CARDS]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()

        val hiddenBoxesSet = prefs[Keys.HIDDEN_BOXES]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()

        AppPreferencesState(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            accentPreset = AccentColorPreset.fromKey(prefs[Keys.ACCENT_PRESET]),
            darkStartHour = prefs[Keys.DARK_START_H] ?: 20,
            darkStartMinute = prefs[Keys.DARK_START_M] ?: 0,
            darkEndHour = prefs[Keys.DARK_END_H] ?: 7,
            darkEndMinute = prefs[Keys.DARK_END_M] ?: 0,
            powerSavingMode = PowerSavingMode.fromKey(prefs[Keys.POWER_MODE]),
            timeZoneId = prefs[Keys.TIMEZONE_ID] ?: "Europe/Istanbul",
            use24HourFormat = prefs[Keys.USE_24H] ?: true,
            selectedTickerCodes = tickers,
            lastRatesUpdateEpoch = prefs[Keys.LAST_RATES_EPOCH] ?: 0L,
            cachedRatesJson = prefs[Keys.CACHED_RATES_JSON] ?: "",
            hubOffsetXRatio = prefs[Keys.HUB_X] ?: 0.86f,
            hubOffsetYRatio = prefs[Keys.HUB_Y] ?: 0.78f,
            buttonPrefs = parseButtonPrefs(prefs[Keys.BUTTON_PREFS_JSON]),
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            autoLockSeconds = prefs[Keys.AUTO_LOCK_SEC] ?: 60,
            initialPermissionsRequested = prefs[Keys.INITIAL_PERMS_REQUESTED] ?: false,
            storageTreeGranted = prefs[Keys.STORAGE_TREE_GRANTED] ?: false,
            storageTreeUri = prefs[Keys.STORAGE_TREE_URI] ?: "",
            masterHubIconKey = prefs[Keys.MASTER_HUB_ICON] ?: "LIRA",
            sampleDataSeeded = prefs[Keys.SAMPLE_DATA_SEEDED] ?: false,
            searchHistory = parseStringList(prefs[Keys.SEARCH_HISTORY]),
            favoriteQueries = parseStringList(prefs[Keys.FAVORITE_QUERIES]).ifEmpty {
                listOf("Doğalgaz", "Kredi Kartı", "Altın Borcu", "KDV")
            },
            snoozeReminderHours = (prefs[Keys.SNOOZE_REMINDER_HOURS] ?: 24).coerceIn(1, 168),
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "tr",
            firstDayOfWeek = prefs[Keys.FIRST_DAY_OF_WEEK] ?: java.util.Calendar.MONDAY,
            autoGroupNumbers = prefs[Keys.AUTO_GROUP_NUMBERS] ?: true,
            rateSource = MarketRateSource.fromKey(prefs[Keys.RATE_SOURCE]),
            hiddenSummaryCards = hiddenCards,
            hiddenBoxes = hiddenBoxesSet,
            summaryBoxTimeFilters = parseSummaryTimeFilters(prefs[Keys.SUMMARY_BOX_TIME_FILTERS]),
            fxDemoDebtMigrated = prefs[Keys.FX_DEMO_DEBT_MIGRATED] ?: false,
            lockSalarySectionWithBiometric = prefs[Keys.LOCK_SALARY_BIOMETRIC] ?: true,
            bugNotes = parseBugNotes(prefs[Keys.BUG_NOTES_JSON]),
            displayCurrency = prefs[Keys.DISPLAY_CURRENCY]?.takeIf { it.isNotBlank() } ?: "TRY",
            launcherIconKey = prefs[Keys.LAUNCHER_ICON_KEY]?.takeIf { it.isNotBlank() } ?: "DEFAULT",
            masterHubColorHex = prefs[Keys.MASTER_HUB_COLOR_HEX] ?: 0L,
            fabButtonOrder = parseFabOrder(prefs[Keys.FAB_BUTTON_ORDER]),
            customCategories = parseCustomCategories(prefs[Keys.CUSTOM_CATEGORIES_JSON]),
            virtualCards = parseVirtualCards(prefs[Keys.VIRTUAL_CARDS_JSON]),
            pinnedTxIds = parseCsvList(prefs[Keys.PINNED_TX_IDS]),
            lockedTxIds = parseCsvSet(prefs[Keys.LOCKED_TX_IDS]),
            pinnedDebtIds = parseCsvList(prefs[Keys.PINNED_DEBT_IDS]),
            lockedDebtIds = parseCsvSet(prefs[Keys.LOCKED_DEBT_IDS]),
            pinnedAccountIds = parseCsvList(prefs[Keys.PINNED_ACCOUNT_IDS]),
            lockedAccountIds = parseCsvSet(prefs[Keys.LOCKED_ACCOUNT_IDS]),
            summaryCardOrder = parseCsvList(prefs[Keys.SUMMARY_CARD_ORDER]),
            pinnedSummaryCards = parseCsvList(prefs[Keys.PINNED_SUMMARY_CARDS]),
            lockedSummaryCards = parseCsvSet(prefs[Keys.LOCKED_SUMMARY_CARDS]),
            lockedSummarySnapshots = parseDoubleMap(prefs[Keys.LOCKED_SUMMARY_SNAPSHOTS_JSON]),
            summaryCardCurrencies = parseStringMap(prefs[Keys.SUMMARY_CARD_CURRENCIES_JSON]),
            summaryCardTitles = parseStringMap(prefs[Keys.SUMMARY_CARD_TITLES_JSON]),
            summaryCardColors = parseLongMap(prefs[Keys.SUMMARY_CARD_COLORS_JSON]),
            pinnedFamilyIds = parseCsvList(prefs[Keys.PINNED_FAMILY_IDS]),
            lockedFamilyIds = parseCsvSet(prefs[Keys.LOCKED_FAMILY_IDS]),
            pinnedBugNoteIds = parseCsvList(prefs[Keys.PINNED_BUGNOTE_IDS]),
            lockedBugNoteIds = parseCsvSet(prefs[Keys.LOCKED_BUGNOTE_IDS]),
            pinnedSalaryIds = parseCsvList(prefs[Keys.PINNED_SALARY_IDS]),
            lockedSalaryIds = parseCsvSet(prefs[Keys.LOCKED_SALARY_IDS]),
            categoryBudgetLimits = parseDoubleMap(prefs[Keys.CATEGORY_BUDGET_LIMITS_JSON]),
            budgetAlertsEnabled = prefs[Keys.BUDGET_ALERTS_ENABLED] ?: true,
            showSalaryGlobally = prefs[Keys.SHOW_SALARY_GLOBALLY] ?: false,
            bottomBarPinned = prefs[Keys.BOTTOM_BAR_PINNED] ?: true,
            dismissedAnomalyIds = parseCsvSet(prefs[Keys.DISMISSED_ANOMALY_IDS]),
            localProfilePhotoPath = prefs[Keys.LOCAL_PROFILE_PHOTO_PATH].orEmpty(),
            heroBgTheme = prefs[Keys.HERO_BG_THEME]?.takeIf { it.isNotBlank() } ?: "OCEAN_WAVES",
            heroBgDynamicByDebt = prefs[Keys.HERO_BG_DYNAMIC_BY_DEBT] ?: true,
            heroBgAnimated = prefs[Keys.HERO_BG_ANIMATED] ?: true,
            updateCheckUrl = prefs[Keys.UPDATE_CHECK_URL].orEmpty(),
            lastUpdateCheckEpoch = prefs[Keys.LAST_UPDATE_CHECK_EPOCH] ?: 0L,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            learnedScanTemplates = ScanLearningCodec.decodeTemplates(prefs[Keys.LEARNED_SCAN_TEMPLATES_JSON]),
            scanHistory = ScanLearningCodec.decodeHistory(prefs[Keys.SCAN_HISTORY_JSON]),
            aiChatHistory = ScanLearningCodec.decodeChatMessages(prefs[Keys.AI_CHAT_HISTORY_JSON]),
            fxRateAlerts = FxRateAlertCodec.decode(prefs[Keys.FX_RATE_ALERTS_JSON])
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setAccentPreset(preset: AccentColorPreset) {
        context.dataStore.edit { it[Keys.ACCENT_PRESET] = preset.key }
    }

    suspend fun setDarkSchedule(startH: Int, startM: Int, endH: Int, endM: Int) {
        context.dataStore.edit {
            it[Keys.DARK_START_H] = startH
            it[Keys.DARK_START_M] = startM
            it[Keys.DARK_END_H] = endH
            it[Keys.DARK_END_M] = endM
        }
    }

    suspend fun setPowerSavingMode(mode: PowerSavingMode) {
        context.dataStore.edit { it[Keys.POWER_MODE] = mode.key }
    }

    suspend fun setTimeSettings(timeZoneId: String, use24h: Boolean) {
        context.dataStore.edit {
            it[Keys.TIMEZONE_ID] = timeZoneId
            it[Keys.USE_24H] = use24h
        }
    }

    suspend fun setSelectedTickers(codes: List<String>) {
        val clean = codes.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(5)
        if (clean.isNotEmpty()) {
            context.dataStore.edit { it[Keys.TICKER_CODES] = clean.joinToString(",") }
        }
    }

    suspend fun saveCachedRates(epoch: Long, ratesJson: String) {
        context.dataStore.edit {
            it[Keys.LAST_RATES_EPOCH] = epoch
            it[Keys.CACHED_RATES_JSON] = ratesJson
        }
    }

    suspend fun saveHubPosition(xRatio: Float, yRatio: Float) {
        context.dataStore.edit {
            it[Keys.HUB_X] = xRatio.coerceIn(0.1f, 0.92f)
            it[Keys.HUB_Y] = yRatio.coerceIn(0.15f, 0.85f)
        }
    }

    suspend fun setUpdateCheckUrl(url: String) {
        context.dataStore.edit {
            it[Keys.UPDATE_CHECK_URL] = url.trim()
        }
    }

    suspend fun setLastUpdateCheckEpoch(epoch: Long) {
        context.dataStore.edit {
            it[Keys.LAST_UPDATE_CHECK_EPOCH] = epoch
        }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.AUTO_CHECK_UPDATES] = enabled
        }
    }

    suspend fun saveLearnedScanTemplates(templates: List<LearnedScanTemplate>) {
        context.dataStore.edit {
            it[Keys.LEARNED_SCAN_TEMPLATES_JSON] = ScanLearningCodec.encodeTemplates(templates)
        }
    }

    suspend fun saveFxRateAlerts(alerts: List<FxRateAlert>) {
        context.dataStore.edit {
            it[Keys.FX_RATE_ALERTS_JSON] = FxRateAlertCodec.encode(alerts)
        }
    }

    suspend fun saveScanHistory(entries: List<ScanHistoryEntry>) {
        context.dataStore.edit {
            it[Keys.SCAN_HISTORY_JSON] = ScanLearningCodec.encodeHistory(entries)
        }
    }

    suspend fun saveAiChatHistory(messages: List<ChatMessage>) {
        context.dataStore.edit {
            it[Keys.AI_CHAT_HISTORY_JSON] = ScanLearningCodec.encodeChatMessages(messages)
        }
    }

    suspend fun clearAiChatHistory() {
        context.dataStore.edit {
            it.remove(Keys.AI_CHAT_HISTORY_JSON)
        }
    }

    suspend fun saveButtonPrefs(map: Map<FloatingActionId, FloatingButtonPref>) {
        val json = JSONObject()
        map.forEach { (id, pref) ->
            json.put(
                id.name,
                JSONObject().apply {
                    put("icon", pref.iconKey)
                    put("color", pref.colorHex)
                    put("visible", pref.visible)
                }
            )
        }
        context.dataStore.edit { it[Keys.BUTTON_PREFS_JSON] = json.toString() }
    }

    suspend fun setPin(pin: String) {
        val hash = if (pin.isBlank()) "" else sha256(pin)
        context.dataStore.edit { it[Keys.PIN_HASH] = hash }
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return true
        return sha256(pin) == storedHash
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setLockSalarySectionWithBiometric(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOCK_SALARY_BIOMETRIC] = enabled }
    }

    suspend fun addBugNote(
        text: String,
        category: String = "HATA",
        screenName: String = "",
        errorMessage: String = "",
        screenshotPath: String? = null,
        entryId: String = UUID.randomUUID().toString()
    ) {
        val cleanText = text.trim()
        val cleanError = errorMessage.trim()
        if (cleanText.isBlank() && cleanError.isBlank() && screenshotPath.isNullOrBlank()) return
        context.dataStore.edit { prefs ->
            val current = parseBugNotes(prefs[Keys.BUG_NOTES_JSON]).toMutableList()
            current.add(
                0,
                BugNoteEntry(
                    id = entryId.ifBlank { UUID.randomUUID().toString() },
                    text = cleanText.ifBlank { cleanError.ifBlank { "Ekran görüntüsü" } },
                    createdAtEpoch = System.currentTimeMillis(),
                    category = category.ifBlank { "HATA" },
                    screenName = screenName.trim(),
                    errorMessage = cleanError,
                    screenshotPath = screenshotPath?.takeIf { it.isNotBlank() },
                    resolved = false
                )
            )
            prefs[Keys.BUG_NOTES_JSON] = serializeBugNotes(current.take(200))
        }
    }

    suspend fun toggleBugNoteResolved(id: String) {
        context.dataStore.edit { prefs ->
            val current = parseBugNotes(prefs[Keys.BUG_NOTES_JSON]).map { entry ->
                if (entry.id == id) entry.copy(resolved = !entry.resolved) else entry
            }
            prefs[Keys.BUG_NOTES_JSON] = serializeBugNotes(current)
        }
    }

    suspend fun setBugNoteArchived(id: String, archived: Boolean) {
        context.dataStore.edit { prefs ->
            val current = parseBugNotes(prefs[Keys.BUG_NOTES_JSON]).map { entry ->
                if (entry.id == id) entry.copy(archived = archived) else entry
            }
            prefs[Keys.BUG_NOTES_JSON] = serializeBugNotes(current)
        }
    }

    suspend fun updateBugNote(
        id: String,
        text: String,
        category: String,
        screenName: String,
        errorMessage: String
    ) {
        val cleanText = text.trim()
        val cleanError = errorMessage.trim()
        if (cleanText.isBlank() && cleanError.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = parseBugNotes(prefs[Keys.BUG_NOTES_JSON]).map { entry ->
                if (entry.id == id) {
                    entry.copy(
                        text = cleanText.ifBlank { cleanError },
                        category = category.ifBlank { entry.category },
                        screenName = screenName.trim(),
                        errorMessage = cleanError
                    )
                } else entry
            }
            prefs[Keys.BUG_NOTES_JSON] = serializeBugNotes(current)
        }
    }

    suspend fun removeBugNote(id: String) {
        var pathToDelete: String? = null
        context.dataStore.edit { prefs ->
            val existing = parseBugNotes(prefs[Keys.BUG_NOTES_JSON])
            pathToDelete = existing.firstOrNull { it.id == id }?.screenshotPath
            val current = existing.filterNot { it.id == id }
            prefs[Keys.BUG_NOTES_JSON] = serializeBugNotes(current)
        }
        pathToDelete?.let { path ->
            runCatching { java.io.File(path).takeIf { it.exists() }?.delete() }
        }
    }

    suspend fun clearBugNotes() {
        var pathsToDelete: List<String> = emptyList()
        context.dataStore.edit { prefs ->
            pathsToDelete = parseBugNotes(prefs[Keys.BUG_NOTES_JSON]).mapNotNull { it.screenshotPath }
            prefs.remove(Keys.BUG_NOTES_JSON)
        }
        pathsToDelete.forEach { path ->
            runCatching { java.io.File(path).takeIf { it.exists() }?.delete() }
        }
    }

    suspend fun setAutoLockSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.AUTO_LOCK_SEC] = seconds }
    }

    suspend fun markInitialPermissionsRequested() {
        context.dataStore.edit { it[Keys.INITIAL_PERMS_REQUESTED] = true }
    }

    suspend fun setStorageTreeGranted(granted: Boolean, treeUri: String = "") {
        context.dataStore.edit {
            it[Keys.STORAGE_TREE_GRANTED] = granted
            it[Keys.STORAGE_TREE_URI] = if (granted) treeUri else ""
        }
    }

    suspend fun setMasterHubIcon(iconKey: String) {
        context.dataStore.edit { it[Keys.MASTER_HUB_ICON] = iconKey }
    }

    suspend fun setSampleDataSeeded(seeded: Boolean) {
        context.dataStore.edit { it[Keys.SAMPLE_DATA_SEEDED] = seeded }
    }

    suspend fun addSearchHistory(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = parseStringList(prefs[Keys.SEARCH_HISTORY]).toMutableList()
            current.removeAll { it.equals(trimmed, ignoreCase = true) }
            current.add(0, trimmed)
            val arr = JSONArray(current.take(15))
            prefs[Keys.SEARCH_HISTORY] = arr.toString()
        }
    }

    suspend fun toggleFavoriteQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = parseStringList(prefs[Keys.FAVORITE_QUERIES]).toMutableList()
            if (current.any { it.equals(trimmed, ignoreCase = true) }) {
                current.removeAll { it.equals(trimmed, ignoreCase = true) }
            } else {
                current.add(0, trimmed)
            }
            prefs[Keys.FAVORITE_QUERIES] = JSONArray(current.take(12)).toString()
        }
    }

    suspend fun setSnoozeReminderHours(hours: Int) {
        context.dataStore.edit { it[Keys.SNOOZE_REMINDER_HOURS] = hours.coerceIn(1, 168) }
    }

    suspend fun setAppLanguage(lang: String) {
        context.dataStore.edit { it[Keys.APP_LANGUAGE] = lang }
    }

    suspend fun setFirstDayOfWeek(day: Int) {
        context.dataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = day }
    }

    suspend fun setAutoGroupNumbers(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_GROUP_NUMBERS] = enabled }
    }

    suspend fun setRateSource(source: MarketRateSource) {
        context.dataStore.edit { it[Keys.RATE_SOURCE] = source.key }
    }

    suspend fun setHiddenSummaryCards(hidden: Set<String>) {
        context.dataStore.edit {
            it[Keys.HIDDEN_SUMMARY_CARDS] = hidden.joinToString(",")
        }
    }

    suspend fun setHiddenBox(boxKey: String, hidden: Boolean) {
        val trimmed = boxKey.trim()
        if (trimmed.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_BOXES]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (hidden) current.add(trimmed) else current.remove(trimmed)
            prefs[Keys.HIDDEN_BOXES] = current.joinToString(",")
        }
    }

    suspend fun setHiddenBoxes(hidden: Set<String>) {
        context.dataStore.edit {
            it[Keys.HIDDEN_BOXES] = hidden.joinToString(",")
        }
    }

    suspend fun setSummaryBoxTimeFilter(boxKey: String, filter: SummaryTimeFilter) {
        setSummaryBoxTimeSelection(boxKey, SummaryBoxTimeSelection(filter = filter))
    }

    suspend fun setSummaryBoxTimeSelection(boxKey: String, selection: SummaryBoxTimeSelection) {
        val trimmed = boxKey.trim()
        if (trimmed.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = parseSummaryTimeFilters(prefs[Keys.SUMMARY_BOX_TIME_FILTERS]).toMutableMap()
            current[trimmed] = selection
            val obj = JSONObject()
            current.forEach { (k, v) ->
                obj.put(
                    k,
                    JSONObject().apply {
                        put("filter", v.filter.key)
                        if (v.year != null) put("year", v.year)
                        if (v.month != null) put("month", v.month)
                        if (v.anchorEpoch != null) put("anchorEpoch", v.anchorEpoch)
                    }
                )
            }
            prefs[Keys.SUMMARY_BOX_TIME_FILTERS] = obj.toString()
        }
    }

    suspend fun setFxDemoDebtMigrated(done: Boolean) {
        context.dataStore.edit { it[Keys.FX_DEMO_DEBT_MIGRATED] = done }
    }

    suspend fun clearUserDataPreferences() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.SEARCH_HISTORY)
            prefs.remove(Keys.HIDDEN_BOXES)
            prefs.remove(Keys.HIDDEN_SUMMARY_CARDS)
            prefs.remove(Keys.SUMMARY_BOX_TIME_FILTERS)
            prefs.remove(Keys.PINNED_TX_IDS)
            prefs.remove(Keys.LOCKED_TX_IDS)
            prefs.remove(Keys.PINNED_DEBT_IDS)
            prefs.remove(Keys.LOCKED_DEBT_IDS)
            prefs.remove(Keys.PINNED_ACCOUNT_IDS)
            prefs.remove(Keys.LOCKED_ACCOUNT_IDS)
            prefs.remove(Keys.SUMMARY_CARD_ORDER)
            prefs.remove(Keys.PINNED_SUMMARY_CARDS)
            prefs.remove(Keys.LOCKED_SUMMARY_CARDS)
            prefs.remove(Keys.LOCKED_SUMMARY_SNAPSHOTS_JSON)
            prefs.remove(Keys.SUMMARY_CARD_CURRENCIES_JSON)
            prefs.remove(Keys.SUMMARY_CARD_TITLES_JSON)
            prefs.remove(Keys.SUMMARY_CARD_COLORS_JSON)
            prefs.remove(Keys.PINNED_FAMILY_IDS)
            prefs.remove(Keys.LOCKED_FAMILY_IDS)
            prefs.remove(Keys.PINNED_BUGNOTE_IDS)
            prefs.remove(Keys.LOCKED_BUGNOTE_IDS)
            prefs.remove(Keys.PINNED_SALARY_IDS)
            prefs.remove(Keys.LOCKED_SALARY_IDS)
            prefs.remove(Keys.VIRTUAL_CARDS_JSON)
            prefs.remove(Keys.CATEGORY_BUDGET_LIMITS_JSON)
            prefs.remove(Keys.CUSTOM_CATEGORIES_JSON)
        }
    }

    suspend fun applySettings(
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
        displayCurrency: String? = null
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.key
            prefs[Keys.ACCENT_PRESET] = accentPreset.key
            prefs[Keys.DARK_START_H] = darkStartHour.coerceIn(0, 23)
            prefs[Keys.DARK_START_M] = 0
            prefs[Keys.DARK_END_H] = darkEndHour.coerceIn(0, 23)
            prefs[Keys.DARK_END_M] = 0
            prefs[Keys.POWER_MODE] = powerSavingMode.key
            prefs[Keys.TIMEZONE_ID] = timeZoneId
            prefs[Keys.USE_24H] = use24HourFormat
            if (selectedTickerCodes.isNotEmpty()) {
                prefs[Keys.TICKER_CODES] = selectedTickerCodes.distinct().take(5).joinToString(",")
            }
            prefs[Keys.BIOMETRIC_ENABLED] = biometricEnabled
            if (lockSalarySectionWithBiometric != null) {
                prefs[Keys.LOCK_SALARY_BIOMETRIC] = lockSalarySectionWithBiometric
            }
            prefs[Keys.AUTO_LOCK_SEC] = autoLockSeconds
            prefs[Keys.MASTER_HUB_ICON] = masterHubIconKey
            prefs[Keys.SNOOZE_REMINDER_HOURS] = snoozeReminderHours.coerceIn(1, 168)
            prefs[Keys.APP_LANGUAGE] = appLanguage
            prefs[Keys.FIRST_DAY_OF_WEEK] = firstDayOfWeek
            prefs[Keys.AUTO_GROUP_NUMBERS] = autoGroupNumbers
            prefs[Keys.RATE_SOURCE] = rateSource.key
            if (hiddenSummaryCards != null) {
                prefs[Keys.HIDDEN_SUMMARY_CARDS] = hiddenSummaryCards.joinToString(",")
            }
            if (bottomBarPinned != null) {
                prefs[Keys.BOTTOM_BAR_PINNED] = bottomBarPinned
            }
            if (heroBgTheme != null) {
                prefs[Keys.HERO_BG_THEME] = heroBgTheme
            }
            if (heroBgDynamicByDebt != null) {
                prefs[Keys.HERO_BG_DYNAMIC_BY_DEBT] = heroBgDynamicByDebt
            }
            if (heroBgAnimated != null) {
                prefs[Keys.HERO_BG_ANIMATED] = heroBgAnimated
            }
            if (launcherIconKey != null) {
                prefs[Keys.LAUNCHER_ICON_KEY] = launcherIconKey
            }
            if (displayCurrency != null && displayCurrency.isNotBlank()) {
                prefs[Keys.DISPLAY_CURRENCY] = displayCurrency.trim().uppercase()
            }
        }
    }

    suspend fun resetDesignPreferences() {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = ThemeMode.AUTO_SYSTEM.key
            prefs[Keys.ACCENT_PRESET] = AccentColorPreset.PARLIAMENT_BLUE.key
            prefs[Keys.DARK_START_H] = 20
            prefs[Keys.DARK_START_M] = 0
            prefs[Keys.DARK_END_H] = 7
            prefs[Keys.DARK_END_M] = 0
            prefs[Keys.POWER_MODE] = PowerSavingMode.OFF.key
            prefs[Keys.MASTER_HUB_ICON] = "LIRA"
            prefs[Keys.AUTO_GROUP_NUMBERS] = true
            prefs[Keys.RATE_SOURCE] = MarketRateSource.AUTO.key
            prefs.remove(Keys.HIDDEN_SUMMARY_CARDS)
            prefs.remove(Keys.HIDDEN_BOXES)
            prefs.remove(Keys.BUTTON_PREFS_JSON)
            prefs.remove(Keys.HUB_X)
            prefs.remove(Keys.HUB_Y)
            prefs.remove(Keys.TICKER_CODES)
        }
    }

    private fun parseButtonPrefs(raw: String?): Map<FloatingActionId, FloatingButtonPref> {
        val defaults = defaultFloatingButtons().toMutableMap()
        if (raw.isNullOrBlank()) return defaults
        return try {
            val json = JSONObject(raw)
            FloatingActionId.entries.forEach { id ->
                val obj = json.optJSONObject(id.name)
                val base = defaults[id] ?: return@forEach
                if (obj != null) {
                    defaults[id] = FloatingButtonPref(
                        id = id,
                        iconKey = obj.optString("icon", base.iconKey),
                        colorHex = obj.optLong("color", base.colorHex),
                        visible = obj.optBoolean("visible", true)
                    )
                }
            }
            defaults
        } catch (_: Exception) {
            defaults
        }
    }

    private fun parseSummaryTimeFilters(raw: String?): Map<String, SummaryBoxTimeSelection> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, SummaryBoxTimeSelection>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val childObj = obj.optJSONObject(key)
                if (childObj != null) {
                    result[key] = SummaryBoxTimeSelection(
                        filter = SummaryTimeFilter.fromKey(childObj.optString("filter")),
                        year = if (childObj.has("year") && !childObj.isNull("year")) childObj.optInt("year") else null,
                        month = if (childObj.has("month") && !childObj.isNull("month")) childObj.optInt("month") else null,
                        anchorEpoch = if (childObj.has("anchorEpoch") && !childObj.isNull("anchorEpoch")) childObj.optLong("anchorEpoch") else null
                    )
                } else {
                    result[key] = SummaryBoxTimeSelection(
                        filter = SummaryTimeFilter.fromKey(obj.optString(key))
                    )
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun parseStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseBugNotes(raw: String?): List<BugNoteEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val text = obj.optString("text").trim()
                if (text.isBlank()) return@mapNotNull null
                BugNoteEntry(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    text = text,
                    createdAtEpoch = obj.optLong("createdAtEpoch", System.currentTimeMillis()),
                    category = obj.optString("category", "HATA").ifBlank { "HATA" },
                    screenName = obj.optString("screenName", ""),
                    errorMessage = obj.optString("errorMessage", ""),
                    screenshotPath = obj.optString("screenshotPath", "").takeIf { it.isNotBlank() },
                    resolved = obj.optBoolean("resolved", false),
                    archived = obj.optBoolean("archived", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeBugNotes(entries: List<BugNoteEntry>): String {
        val arr = JSONArray()
        entries.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("text", entry.text)
                    put("createdAtEpoch", entry.createdAtEpoch)
                    put("category", entry.category)
                    put("screenName", entry.screenName)
                    put("errorMessage", entry.errorMessage)
                    put("screenshotPath", entry.screenshotPath ?: "")
                    put("resolved", entry.resolved)
                    put("archived", entry.archived)
                }
            )
        }
        return arr.toString()
    }

    suspend fun setDisplayCurrency(code: String) {
        val clean = code.trim().uppercase().ifBlank { "TRY" }
        context.dataStore.edit { it[Keys.DISPLAY_CURRENCY] = clean }
    }

    suspend fun setLauncherIconKey(key: String) {
        val clean = key.trim().uppercase().ifBlank { "DEFAULT" }
        context.dataStore.edit { it[Keys.LAUNCHER_ICON_KEY] = clean }
    }

    suspend fun setMasterHubColorHex(colorHex: Long) {
        context.dataStore.edit { it[Keys.MASTER_HUB_COLOR_HEX] = colorHex }
    }

    suspend fun setFabButtonOrder(order: List<FloatingActionId>) {
        val full = (order.distinct() + FloatingActionId.entries).distinct()
        context.dataStore.edit { it[Keys.FAB_BUTTON_ORDER] = full.joinToString(",") { id -> id.name } }
    }

    suspend fun addCustomCategory(category: CustomCategory) {
        val cleanName = category.name.trim()
        if (cleanName.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = parseCustomCategories(prefs[Keys.CUSTOM_CATEGORIES_JSON]).toMutableList()
            current.removeAll {
                it.kind == category.kind && it.regular == category.regular && it.name.equals(cleanName, ignoreCase = true)
            }
            current.add(category.copy(name = cleanName))
            prefs[Keys.CUSTOM_CATEGORIES_JSON] = serializeCustomCategories(current)
        }
    }

    suspend fun removeCustomCategory(id: String) {
        context.dataStore.edit { prefs ->
            val current = parseCustomCategories(prefs[Keys.CUSTOM_CATEGORIES_JSON]).filterNot { it.id == id }
            prefs[Keys.CUSTOM_CATEGORIES_JSON] = serializeCustomCategories(current)
        }
    }

    suspend fun saveVirtualCard(card: VirtualCardInfo) {
        val last4 = card.last4Digits.filter { it.isDigit() }.takeLast(4)
        if (card.parentAccountId.isBlank() || last4.length != 4) return
        context.dataStore.edit { prefs ->
            val current = parseVirtualCards(prefs[Keys.VIRTUAL_CARDS_JSON]).toMutableList()
            val idx = current.indexOfFirst { it.id == card.id }
            val normalized = card.copy(
                id = card.id.ifBlank { UUID.randomUUID().toString() },
                name = card.name.trim().ifBlank { "Sanal Kart *$last4" },
                last4Digits = last4
            )
            if (idx >= 0) current[idx] = normalized else current.add(normalized)
            prefs[Keys.VIRTUAL_CARDS_JSON] = serializeVirtualCards(current)
        }
    }

    suspend fun removeVirtualCard(id: String) {
        context.dataStore.edit { prefs ->
            val current = parseVirtualCards(prefs[Keys.VIRTUAL_CARDS_JSON]).filterNot { it.id == id }
            prefs[Keys.VIRTUAL_CARDS_JSON] = serializeVirtualCards(current)
        }
    }

    suspend fun toggleIdInSet(target: String, id: String, forceValue: Boolean? = null) {
        val key = when (target) {
            "PIN_TX" -> Keys.PINNED_TX_IDS
            "LOCK_TX" -> Keys.LOCKED_TX_IDS
            "PIN_DEBT" -> Keys.PINNED_DEBT_IDS
            "LOCK_DEBT" -> Keys.LOCKED_DEBT_IDS
            "PIN_ACC" -> Keys.PINNED_ACCOUNT_IDS
            "LOCK_ACC" -> Keys.LOCKED_ACCOUNT_IDS
            "PIN_SUMMARY" -> Keys.PINNED_SUMMARY_CARDS
            "PIN_FAMILY" -> Keys.PINNED_FAMILY_IDS
            "LOCK_FAMILY" -> Keys.LOCKED_FAMILY_IDS
            "PIN_BUGNOTE" -> Keys.PINNED_BUGNOTE_IDS
            "LOCK_BUGNOTE" -> Keys.LOCKED_BUGNOTE_IDS
            "PIN_SALARY" -> Keys.PINNED_SALARY_IDS
            "LOCK_SALARY" -> Keys.LOCKED_SALARY_IDS
            else -> return
        }
        val prependOnPin = target.startsWith("PIN_")
        context.dataStore.edit { prefs ->
            val current = parseCsvList(prefs[key])
            val shouldAdd = forceValue ?: (id !in current)
            val next = if (shouldAdd) {
                if (prependOnPin) listOf(id) + current.filterNot { it == id }
                else (current.filterNot { it == id } + id)
            } else {
                current.filterNot { it == id }
            }
            prefs[key] = next.joinToString(",")
        }
    }

    suspend fun setIdsInSet(target: String, ids: Set<String>, add: Boolean) {
        val key = when (target) {
            "PIN_TX" -> Keys.PINNED_TX_IDS
            "LOCK_TX" -> Keys.LOCKED_TX_IDS
            "PIN_DEBT" -> Keys.PINNED_DEBT_IDS
            "LOCK_DEBT" -> Keys.LOCKED_DEBT_IDS
            "PIN_ACC" -> Keys.PINNED_ACCOUNT_IDS
            "LOCK_ACC" -> Keys.LOCKED_ACCOUNT_IDS
            "PIN_SUMMARY" -> Keys.PINNED_SUMMARY_CARDS
            "PIN_FAMILY" -> Keys.PINNED_FAMILY_IDS
            "LOCK_FAMILY" -> Keys.LOCKED_FAMILY_IDS
            "PIN_BUGNOTE" -> Keys.PINNED_BUGNOTE_IDS
            "LOCK_BUGNOTE" -> Keys.LOCKED_BUGNOTE_IDS
            "PIN_SALARY" -> Keys.PINNED_SALARY_IDS
            "LOCK_SALARY" -> Keys.LOCKED_SALARY_IDS
            else -> return
        }
        context.dataStore.edit { prefs ->
            val current = parseCsvSet(prefs[key]).toMutableSet()
            if (add) current.addAll(ids) else current.removeAll(ids)
            prefs[key] = current.joinToString(",")
        }
    }

    suspend fun setIdsInSetOrdered(target: String, orderedIds: List<String>, add: Boolean) {
        val key = when (target) {
            "PIN_TX" -> Keys.PINNED_TX_IDS
            "LOCK_TX" -> Keys.LOCKED_TX_IDS
            "PIN_DEBT" -> Keys.PINNED_DEBT_IDS
            "LOCK_DEBT" -> Keys.LOCKED_DEBT_IDS
            "PIN_ACC" -> Keys.PINNED_ACCOUNT_IDS
            "LOCK_ACC" -> Keys.LOCKED_ACCOUNT_IDS
            "PIN_SUMMARY" -> Keys.PINNED_SUMMARY_CARDS
            "PIN_FAMILY" -> Keys.PINNED_FAMILY_IDS
            "LOCK_FAMILY" -> Keys.LOCKED_FAMILY_IDS
            "PIN_BUGNOTE" -> Keys.PINNED_BUGNOTE_IDS
            "LOCK_BUGNOTE" -> Keys.LOCKED_BUGNOTE_IDS
            "PIN_SALARY" -> Keys.PINNED_SALARY_IDS
            "LOCK_SALARY" -> Keys.LOCKED_SALARY_IDS
            else -> return
        }
        val cleanIds = orderedIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        context.dataStore.edit { prefs ->
            val current = parseCsvList(prefs[key])
            val next = if (add) {
                cleanIds + current.filterNot { it in cleanIds }
            } else {
                current.filterNot { it in cleanIds }
            }
            prefs[key] = next.joinToString(",")
        }
    }

    suspend fun setSummaryCardOrder(order: List<String>) {
        context.dataStore.edit { it[Keys.SUMMARY_CARD_ORDER] = order.distinct().joinToString(",") }
    }

    suspend fun setSummaryCardLocked(cardKey: String, locked: Boolean, snapshotValue: Double? = null) {
        context.dataStore.edit { prefs ->
            val lockedSet = parseCsvSet(prefs[Keys.LOCKED_SUMMARY_CARDS]).toMutableSet()
            val snapshots = parseDoubleMap(prefs[Keys.LOCKED_SUMMARY_SNAPSHOTS_JSON]).toMutableMap()
            if (locked) {
                lockedSet.add(cardKey)
                if (snapshotValue != null && snapshotValue.isFinite()) {
                    snapshots[cardKey] = snapshotValue
                }
            } else {
                lockedSet.remove(cardKey)
                snapshots.remove(cardKey)
            }
            prefs[Keys.LOCKED_SUMMARY_CARDS] = lockedSet.joinToString(",")
            prefs[Keys.LOCKED_SUMMARY_SNAPSHOTS_JSON] = serializeDoubleMap(snapshots)
        }
    }

    suspend fun setSummaryCardCurrency(cardKey: String, currencyCode: String?) {
        context.dataStore.edit { prefs ->
            val map = parseStringMap(prefs[Keys.SUMMARY_CARD_CURRENCIES_JSON]).toMutableMap()
            if (currencyCode.isNullOrBlank()) {
                map.remove(cardKey)
            } else {
                map[cardKey] = currencyCode.trim().uppercase()
            }
            prefs[Keys.SUMMARY_CARD_CURRENCIES_JSON] = serializeStringMap(map)
        }
    }

    suspend fun setSummaryCardCustomization(cardKey: String, customTitle: String?, colorHex: Long?) {
        context.dataStore.edit { prefs ->
            val titles = parseStringMap(prefs[Keys.SUMMARY_CARD_TITLES_JSON]).toMutableMap()
            val trimmed = customTitle?.trim().orEmpty()
            if (trimmed.isBlank()) titles.remove(cardKey) else titles[cardKey] = trimmed
            prefs[Keys.SUMMARY_CARD_TITLES_JSON] = serializeStringMap(titles)

            val colors = parseLongMap(prefs[Keys.SUMMARY_CARD_COLORS_JSON]).toMutableMap()
            if (colorHex == null || colorHex == 0L) colors.remove(cardKey) else colors[cardKey] = colorHex
            prefs[Keys.SUMMARY_CARD_COLORS_JSON] = serializeLongMap(colors)
        }
    }

    suspend fun setCategoryBudgetLimit(category: String, limitTry: Double?) {
        val clean = category.trim()
        if (clean.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = parseDoubleMap(prefs[Keys.CATEGORY_BUDGET_LIMITS_JSON]).toMutableMap()
            val existingKey = current.keys.firstOrNull { it.equals(clean, ignoreCase = true) }
            if (limitTry == null || limitTry <= 0.0) {
                if (existingKey != null) current.remove(existingKey)
            } else {
                if (existingKey != null && existingKey != clean) current.remove(existingKey)
                current[clean] = limitTry
            }
            prefs[Keys.CATEGORY_BUDGET_LIMITS_JSON] = serializeDoubleMap(current)
        }
    }

    suspend fun setBudgetAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BUDGET_ALERTS_ENABLED] = enabled }
    }

    suspend fun setShowSalaryGlobally(visible: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_SALARY_GLOBALLY] = visible }
    }

    suspend fun setBottomBarPinned(pinned: Boolean) {
        context.dataStore.edit { it[Keys.BOTTOM_BAR_PINNED] = pinned }
    }

    suspend fun addDismissedAnomalyId(targetId: String) {
        addDismissedAnomalyIds(listOf(targetId))
    }

    suspend fun addDismissedAnomalyIds(targetIds: Collection<String>) {
        val cleaned = targetIds.map { it.trim().replace(",", "") }.filter { it.isNotBlank() }.distinct()
        if (cleaned.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = parseCsvSet(prefs[Keys.DISMISSED_ANOMALY_IDS]).toMutableList()
            cleaned.forEach { id ->
                current.remove(id)
                current.add(id)
            }
            prefs[Keys.DISMISSED_ANOMALY_IDS] = current.takeLast(1000).joinToString(",")
        }
    }

    suspend fun setLocalProfilePhotoPath(path: String) {
        context.dataStore.edit { it[Keys.LOCAL_PROFILE_PHOTO_PATH] = path }
    }

    suspend fun setHeroBgTheme(themeKey: String) {
        context.dataStore.edit { it[Keys.HERO_BG_THEME] = themeKey }
    }

    suspend fun setHeroBgDynamicByDebt(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HERO_BG_DYNAMIC_BY_DEBT] = enabled }
    }

    suspend fun setHeroBgAnimated(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HERO_BG_ANIMATED] = enabled }
    }

    val cloudBackupJsonFlow: Flow<String> = context.dataStore.data.map { prefs ->
        serializeSyncedPrefs(prefs)
    }

    suspend fun getLastSyncedCloudUid(): String =
        context.dataStore.data.first()[Keys.LAST_SYNCED_CLOUD_UID].orEmpty()

    suspend fun setLastSyncedCloudUid(uid: String) {
        context.dataStore.edit { it[Keys.LAST_SYNCED_CLOUD_UID] = uid }
    }

    suspend fun exportCloudBackupJson(): String =
        serializeSyncedPrefs(context.dataStore.data.first())

    suspend fun applyCloudBackupJson(rawJson: String, ownerUid: String) {
        val root = try {
            JSONObject(rawJson)
        } catch (_: Exception) {
            return
        }
        val sObj = root.optJSONObject("s")
        val iObj = root.optJSONObject("i")
        val lObj = root.optJSONObject("l")
        val fObj = root.optJSONObject("f")
        val bObj = root.optJSONObject("b")

        context.dataStore.edit { prefs ->
            Keys.SYNCED_STRING_KEYS.forEach { key ->
                if (key == Keys.DISMISSED_ANOMALY_IDS) {
                    val localCsv = prefs[key]
                    val remoteCsv = if (sObj != null && sObj.has(key.name) && !sObj.isNull(key.name)) {
                        sObj.optString(key.name, "")
                    } else {
                        ""
                    }
                    val merged = mergeCsvSets(localCsv, remoteCsv, maxItems = 1000)
                    if (merged.isNotBlank()) prefs[key] = merged else prefs.remove(key)
                } else if (sObj != null && sObj.has(key.name) && !sObj.isNull(key.name)) {
                    prefs[key] = sObj.optString(key.name, "")
                } else {
                    prefs.remove(key)
                }
            }
            Keys.SYNCED_INT_KEYS.forEach { key ->
                if (iObj != null && iObj.has(key.name) && !iObj.isNull(key.name)) {
                    prefs[key] = iObj.optInt(key.name)
                } else {
                    prefs.remove(key)
                }
            }
            Keys.SYNCED_LONG_KEYS.forEach { key ->
                if (lObj != null && lObj.has(key.name) && !lObj.isNull(key.name)) {
                    prefs[key] = lObj.optLong(key.name)
                } else {
                    prefs.remove(key)
                }
            }
            Keys.SYNCED_FLOAT_KEYS.forEach { key ->
                if (fObj != null && fObj.has(key.name) && !fObj.isNull(key.name)) {
                    val d = fObj.optDouble(key.name, Double.NaN)
                    if (d.isFinite()) prefs[key] = d.toFloat() else prefs.remove(key)
                } else {
                    prefs.remove(key)
                }
            }
            Keys.SYNCED_BOOLEAN_KEYS.forEach { key ->
                if (bObj != null && bObj.has(key.name) && !bObj.isNull(key.name)) {
                    prefs[key] = bObj.optBoolean(key.name)
                } else {
                    prefs.remove(key)
                }
            }
            prefs[Keys.LAST_SYNCED_CLOUD_UID] = ownerUid
        }
    }

    suspend fun resetSyncedPrefsForNewUser(ownerUid: String) {
        context.dataStore.edit { prefs ->
            Keys.SYNCED_STRING_KEYS.forEach { prefs.remove(it) }
            Keys.SYNCED_INT_KEYS.forEach { prefs.remove(it) }
            Keys.SYNCED_LONG_KEYS.forEach { prefs.remove(it) }
            Keys.SYNCED_FLOAT_KEYS.forEach { prefs.remove(it) }
            Keys.SYNCED_BOOLEAN_KEYS.forEach { prefs.remove(it) }
            prefs[Keys.LAST_SYNCED_CLOUD_UID] = ownerUid
        }
    }

    private fun serializeSyncedPrefs(prefs: Preferences): String {
        val sObj = JSONObject()
        Keys.SYNCED_STRING_KEYS.forEach { key ->
            prefs[key]?.let { sObj.put(key.name, it) }
        }
        val iObj = JSONObject()
        Keys.SYNCED_INT_KEYS.forEach { key ->
            prefs[key]?.let { iObj.put(key.name, it) }
        }
        val lObj = JSONObject()
        Keys.SYNCED_LONG_KEYS.forEach { key ->
            prefs[key]?.let { lObj.put(key.name, it) }
        }
        val fObj = JSONObject()
        Keys.SYNCED_FLOAT_KEYS.forEach { key ->
            prefs[key]?.takeIf { it.isFinite() }?.let { fObj.put(key.name, it.toDouble()) }
        }
        val bObj = JSONObject()
        Keys.SYNCED_BOOLEAN_KEYS.forEach { key ->
            prefs[key]?.let { bObj.put(key.name, it) }
        }
        return JSONObject().apply {
            put("s", sObj)
            put("i", iObj)
            put("l", lObj)
            put("f", fObj)
            put("b", bObj)
        }.toString()
    }

    private fun parseLongMap(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = linkedMapOf<String, Long>()
            val it = obj.keys()
            while (it.hasNext()) {
                val k = it.next()
                map[k] = obj.optLong(k, 0L)
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeLongMap(map: Map<String, Long>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun parseCsvSet(raw: String?): Set<String> =
        raw?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.toCollection(LinkedHashSet()) ?: linkedSetOf()

    private fun mergeCsvSets(localRaw: String?, remoteRaw: String?, maxItems: Int): String {
        val merged = LinkedHashSet<String>()
        merged.addAll(parseCsvSet(remoteRaw))
        merged.addAll(parseCsvSet(localRaw))
        return merged.toList().takeLast(maxItems).joinToString(",")
    }

    private fun parseCsvList(raw: String?): List<String> =
        raw?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.distinct() ?: emptyList()

    private fun parseFabOrder(raw: String?): List<FloatingActionId> {
        if (raw.isNullOrBlank()) return FloatingActionId.entries
        val parsed = raw.split(",").mapNotNull { name ->
            FloatingActionId.entries.firstOrNull { it.name == name.trim() }
        }
        return (parsed + FloatingActionId.entries).distinct()
    }

    private fun parseCustomCategories(raw: String?): List<CustomCategory> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val name = obj.optString("name").trim()
                if (name.isBlank()) return@mapNotNull null
                CustomCategory(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = name,
                    kind = obj.optString("kind", "EXPENSE"),
                    regular = obj.optBoolean("regular", false),
                    iconKey = obj.optString("iconKey", "CATEGORY")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeCustomCategories(list: List<CustomCategory>): String {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("kind", c.kind)
                put("regular", c.regular)
                put("iconKey", c.iconKey)
            })
        }
        return arr.toString()
    }

    private fun parseVirtualCards(raw: String?): List<VirtualCardInfo> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val parentId = obj.optString("parentAccountId").trim()
                val last4 = obj.optString("last4Digits").filter { it.isDigit() }.takeLast(4)
                if (parentId.isBlank() || last4.length != 4) return@mapNotNull null
                VirtualCardInfo(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    parentAccountId = parentId,
                    name = obj.optString("name", "Sanal Kart *$last4"),
                    last4Digits = last4,
                    zeroLimitEnabled = obj.optBoolean("zeroLimitEnabled", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeVirtualCards(list: List<VirtualCardInfo>): String {
        val arr = JSONArray()
        list.forEach { v ->
            arr.put(JSONObject().apply {
                put("id", v.id)
                put("parentAccountId", v.parentAccountId)
                put("name", v.name)
                put("last4Digits", v.last4Digits)
                put("zeroLimitEnabled", v.zeroLimitEnabled)
            })
        }
        return arr.toString()
    }

    private fun parseDoubleMap(raw: String?): Map<String, Double> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, Double>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optDouble(k, Double.NaN)
                if (v.isFinite()) map[k] = v
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeDoubleMap(map: Map<String, Double>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> if (v.isFinite()) obj.put(k, v) }
        return obj.toString()
    }

    private fun parseStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k, "").trim()
                if (v.isNotBlank()) map[k] = v
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
