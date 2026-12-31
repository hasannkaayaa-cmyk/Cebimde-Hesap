package com.example.ui.i18n

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.AccountType
import com.example.model.AppLanguage
import com.example.model.DebtDirection
import com.example.model.ExportFormat
import com.example.model.ExportScope
import com.example.model.FloatingActionId
import com.example.model.PowerSavingMode
import com.example.model.ReminderType
import com.example.model.TxKind
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.ThemeMode

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.TR }
val LocalSalaryVisible = compositionLocalOf { false }

data class UiStrings(
    val appTitle: String,
    val tabSummary: String,
    val tabExpenseDebt: String,
    val tabIncomeBudget: String,
    val tabReportAi: String,
    val tabAccount: String,
    val netWorth: String,
    val totalDebt: String,
    val totalReceivable: String,
    val totalIncome: String,
    val totalExpense: String,
    val cardsAndAccountsSummary: String,
    val totalCardDebt: String,
    val totalCardLimit: String,
    val totalAccountBalance: String,
    val totalKmhDebt: String,
    val notificationsTitle: String,
    val notificationHistory: String,
    val activeNotifications: String,
    val noNotifications: String,
    val swipeHint: String,
    val settingsLanguage: String,
    val settingsCalendarStart: String,
    val monday: String,
    val sunday: String,
    val localBackupWizard: String,
    val localBackupDesc: String,
    val backupNow: String,
    val restoreFromFile: String,
    val editButton: String,
    val correctButton: String,
    val approveAndSave: String,
    val adjustButton: String,
    val savingsGoalTitle: String,
    // Common actions
    val save: String,
    val cancel: String,
    val close: String,
    val select: String,
    val ok: String,
    val update: String,
    val delete: String,
    val archive: String,
    val add: String,
    val apply: String,
    val discard: String,
    val reset: String,
    val today: String,
    val hiddenLabel: String,
    val allLabel: String,
    val allMonths: String,
    val allDates: String,
    val regularLabel: String,
    val irregularLabel: String,
    // Settings / Staged apply & Reset
    val pendingChangesTitle: String,
    val settingsAppliedMsg: String,
    val designResetButton: String,
    val designResetDialogTitle: String,
    val designResetDialogBody: String,
    val designResetConfirm: String,
    val designResetDoneMsg: String,
    // Summary Screen
    val signInBadgeText: String,
    val signedInStatus: String,
    val localModeStatus: String,
    val hiddenWidgetsPrefix: String,
    val showHiddenWidgets: String,
    val monthlyNetStatus: String,
    val hideLabel: String,
    val thisMonthIncome: String,
    val thisMonthExpense: String,
    val cardsTotalDebtTitle: String,
    val activeCardsCountSuffix: String,
    val totalLimitPrefix: String,
    val totalLiquidTitle: String,
    val bankAndInvestmentsSubtitle: String,
    val expenseSummaryTitle: String,
    val pendingExpensesPrefix: String,
    val tapForDetails: String,
    val netDebtPositionTitle: String,
    val debtsAndReceivablesSubtitle: String,
    val upcomingPaymentsTitle: String,
    val archiveAndTrash: String,
    val netAssetFormulaHint: String,
    val expensesModalTitle: String,
    val noRecordedExpenses: String,
    val longPressTip: String,
    val goToAllDetails: String,
    val netWorthOverviewTitle: String,
    val assetsTotalLabel: String,
    val debtsTotalLabel: String,
    val netWorthResultLabel: String,
    val netWorthHint: String,
    val hiddenBoxPinTitle: String,
    val hiddenBoxPinSubtitle: String,
    val debtsAndLoansSummaryTitle: String,
    val noDebtsMessage: String,
    val summaryCardsTitle: String,
    val noCardsAdded: String,
    val cashAccountsTitle: String,
    val noCashAccountsMessage: String,
    val moveUp: String,
    val moveDown: String,
    val deleteToTrash: String,
    val trashButtonLabel: String,
    val archiveButtonLabel: String
)

fun stringsFor(lang: AppLanguage): UiStrings = when (lang) {
    AppLanguage.TR -> UiStrings(
        appTitle = "Cebimde Hesap",
        tabSummary = "Özet",
        tabExpenseDebt = "Gider/Borç",
        tabIncomeBudget = "Gelir/Bütçe",
        tabReportAi = "Rapor/YZ",
        tabAccount = "Hesap",
        netWorth = "Net Varlık",
        totalDebt = "Toplam Borç",
        totalReceivable = "Toplam Alacak",
        totalIncome = "Toplam Gelir",
        totalExpense = "Toplam Gider",
        cardsAndAccountsSummary = "Kartlar & Hesaplar Özeti",
        totalCardDebt = "Toplam Kart Borcu",
        totalCardLimit = "Toplam Kredi Kartı Limiti",
        totalAccountBalance = "Toplam Hesap Bakiyesi",
        totalKmhDebt = "Toplam KMH Borcu",
        notificationsTitle = "Bildirimler & Hatırlatıcılar",
        notificationHistory = "Bildirim Geçmişi",
        activeNotifications = "Aktif Bildirimler",
        noNotifications = "Aktif bildirim bulunmuyor.",
        swipeHint = "Geçmişe almak için bildirimi sağa veya sola kaydırın",
        settingsLanguage = "Uygulama Dili",
        settingsCalendarStart = "Takvim Hafta Başlangıcı",
        monday = "Pazartesi",
        sunday = "Pazar",
        localBackupWizard = "Tek Dokunuş Yerel Yedekleme Sihirbazı",
        localBackupDesc = "Tüm verilerinizi cihazınızdaki yerel depolamaya JSON dosyası olarak kaydedin veya geri yükleyin.",
        backupNow = "Yedekle",
        restoreFromFile = "Geri Yükle",
        editButton = "Düzenle",
        correctButton = "Doğru",
        approveAndSave = "Onayla ve Kaydet",
        adjustButton = "Düzelt",
        savingsGoalTitle = "Borç Ödeme / Birikim Hedefi",
        save = "Kaydet",
        cancel = "İptal",
        close = "Kapat",
        select = "Seç",
        ok = "Tamam",
        update = "Güncelle",
        delete = "Sil",
        archive = "Arşivle",
        add = "Ekle",
        apply = "Uygula",
        discard = "Vazgeç",
        reset = "Sıfırla",
        today = "Bugün",
        hiddenLabel = "Gizli",
        allLabel = "Tümü",
        allMonths = "Tüm Aylar",
        allDates = "Tüm Tarihler",
        regularLabel = "Düzenli",
        irregularLabel = "Düzensiz",
        pendingChangesTitle = "Kaydedilmemiş ayar değişiklikleri var",
        settingsAppliedMsg = "Ayar değişiklikleri uygulandı.",
        designResetButton = "Sıfırla",
        designResetDialogTitle = "Uygulama Tasarımını Sıfırla",
        designResetDialogBody = "Tema modu, vurgu rengi (Parlament Mavisi), zamanlama, enerji tasarruf modu, yüzen buton düzeni, döviz satırı ve görsel tercihler varsayılan haline döndürülür. Finansal kayıtlarınız silinmez.",
        designResetConfirm = "Tasarımı Sıfırla",
        designResetDoneMsg = "Uygulama tasarımı ilk haline sıfırlandı.",
        signInBadgeText = "Özet",
        signedInStatus = "Google Senkronize",
        localModeStatus = "Yerel Kullanım",
        hiddenWidgetsPrefix = "Gizli kutu",
        showHiddenWidgets = "Göster",
        monthlyNetStatus = "Aylık Net Durum",
        hideLabel = "Gizle",
        thisMonthIncome = "Bu Ay Gelir",
        thisMonthExpense = "Bu Ay Gider",
        cardsTotalDebtTitle = "Kartlar Toplam Borç",
        activeCardsCountSuffix = "kayıtlı kart",
        totalLimitPrefix = "Top. Limit:",
        totalLiquidTitle = "Toplam Bakiye",
        bankAndInvestmentsSubtitle = "Banka & Yatırımlar",
        expenseSummaryTitle = "Gider Özeti",
        pendingExpensesPrefix = "Bekleyen:",
        tapForDetails = "Detaylar için dokunun",
        netDebtPositionTitle = "Net Borç / Alacak",
        debtsAndReceivablesSubtitle = "Borç ve Alacaklar",
        upcomingPaymentsTitle = "Yaklaşan Ödemeler & Hatırlatmalar",
        archiveAndTrash = "Arşiv / Çöp Kutusu",
        netAssetFormulaHint = "Hesaplanan net finansal değeriniz (Varlıklar - Borçlar)",
        expensesModalTitle = "Giderler",
        noRecordedExpenses = "Kayıtlı gider bulunmuyor.",
        longPressTip = "İpucu: İşlemlerin üzerine basılı tutarak Düzenle veya Sil seçebilirsiniz.",
        goToAllDetails = "Genel Detaylara Git",
        netWorthOverviewTitle = "Net Varlık Özeti",
        assetsTotalLabel = "Toplam Varlık (Hesap + Yatırım + Alacak)",
        debtsTotalLabel = "Toplam Borç (Kredi + Kart + Şahıs)",
        netWorthResultLabel = "Net Varlık",
        netWorthHint = "Hesaplarınızı ve yatırımlarınızı Gelir/Bütçe ekranından güncelleyebilirsiniz.",
        hiddenBoxPinTitle = "Gizli Kutuyu Aç",
        hiddenBoxPinSubtitle = "Gizli özet verilerini görmek için kimlik doğrulayın",
        debtsAndLoansSummaryTitle = "Borç ve Krediler Özeti",
        noDebtsMessage = "Kayıtlı borç veya alacak bulunmuyor.",
        summaryCardsTitle = "Kredi Kartları",
        noCardsAdded = "Henüz kredi kartı eklenmemiş.",
        cashAccountsTitle = "Banka & Nakit Hesaplar",
        noCashAccountsMessage = "Kayıtlı vadesiz/vadeli hesap bulunmuyor.",
        moveUp = "Yukarı Taşı",
        moveDown = "Aşağı Taşı",
        deleteToTrash = "Sil (Çöp Kutusu)",
        trashButtonLabel = "Çöp Kutusu",
        archiveButtonLabel = "Arşiv"
    )
    AppLanguage.EN -> UiStrings(
        appTitle = "Cebimde Hesap",
        tabSummary = "Summary",
        tabExpenseDebt = "Expenses",
        tabIncomeBudget = "Income",
        tabReportAi = "Reports/AI",
        tabAccount = "Account",
        netWorth = "Net Worth",
        totalDebt = "Total Debt",
        totalReceivable = "Receivables",
        totalIncome = "Total Income",
        totalExpense = "Total Expense",
        cardsAndAccountsSummary = "Cards & Accounts Summary",
        totalCardDebt = "Total Card Debt",
        totalCardLimit = "Total Card Limit",
        totalAccountBalance = "Total Balances",
        totalKmhDebt = "Total Overdraft Debt",
        notificationsTitle = "Notifications & Reminders",
        notificationHistory = "Notification History",
        activeNotifications = "Active Notifications",
        noNotifications = "No active notifications.",
        swipeHint = "Swipe left or right to move notification to history",
        settingsLanguage = "App Language",
        settingsCalendarStart = "Calendar First Day",
        monday = "Monday",
        sunday = "Sunday",
        localBackupWizard = "One-Tap Local Backup Wizard",
        localBackupDesc = "Save a complete JSON backup to local storage or restore from an existing backup file.",
        backupNow = "One-Tap Backup",
        restoreFromFile = "Restore Backup",
        editButton = "Edit",
        correctButton = "Correct",
        approveAndSave = "Confirm & Save",
        adjustButton = "Edit",
        savingsGoalTitle = "Debt Payoff / Savings Goal",
        save = "Save",
        cancel = "Cancel",
        close = "Close",
        select = "Select",
        ok = "OK",
        update = "Update",
        delete = "Delete",
        archive = "Archive",
        add = "Add",
        apply = "Apply",
        discard = "Discard",
        reset = "Reset",
        today = "Today",
        hiddenLabel = "Hidden",
        allLabel = "All",
        allMonths = "All Months",
        allDates = "All Dates",
        regularLabel = "Regular",
        irregularLabel = "Irregular",
        pendingChangesTitle = "You have unapplied settings changes",
        settingsAppliedMsg = "Settings applied.",
        designResetButton = "Reset",
        designResetDialogTitle = "Reset App Design",
        designResetDialogBody = "Restores theme mode, accent color (Parliament Blue), dark schedule, power mode, floating button layout, ticker bar, and formatting to factory defaults. Your financial data is preserved.",
        designResetConfirm = "Reset Design",
        designResetDoneMsg = "App design restored to defaults.",
        signInBadgeText = "Overview",
        signedInStatus = "Google Synced",
        localModeStatus = "Local Mode",
        hiddenWidgetsPrefix = "Hidden card",
        showHiddenWidgets = "Show",
        monthlyNetStatus = "Monthly Net Cashflow",
        hideLabel = "Hide",
        thisMonthIncome = "Income This Month",
        thisMonthExpense = "Expense This Month",
        cardsTotalDebtTitle = "Total Card Debt",
        activeCardsCountSuffix = "active cards",
        totalLimitPrefix = "Total Limit:",
        totalLiquidTitle = "Total Balance",
        bankAndInvestmentsSubtitle = "Banks & Investments",
        expenseSummaryTitle = "Expense Summary",
        pendingExpensesPrefix = "Entries:",
        tapForDetails = "Tap for details",
        netDebtPositionTitle = "Net Debt / Receivable",
        debtsAndReceivablesSubtitle = "Debts & Receivables",
        upcomingPaymentsTitle = "Upcoming Payments & Reminders",
        archiveAndTrash = "Archive / Trash",
        netAssetFormulaHint = "Calculated net financial value (Assets - Liabilities)",
        expensesModalTitle = "Expenses",
        noRecordedExpenses = "No recorded expenses found.",
        longPressTip = "Tip: Long-press any item to Edit or Delete.",
        goToAllDetails = "View All Details",
        netWorthOverviewTitle = "Net Worth Overview",
        assetsTotalLabel = "Total Assets (Accounts + Investments + Receivables)",
        debtsTotalLabel = "Total Liabilities (Loans + Cards + Personal)",
        netWorthResultLabel = "Net Worth",
        netWorthHint = "You can update your accounts and investments from the Income/Budget tab.",
        hiddenBoxPinTitle = "Unlock Hidden Card",
        hiddenBoxPinSubtitle = "Authenticate to view hidden summary metrics",
        debtsAndLoansSummaryTitle = "Debts & Loans Summary",
        noDebtsMessage = "No active debts or receivables found.",
        summaryCardsTitle = "Credit Cards",
        noCardsAdded = "No credit cards added yet.",
        cashAccountsTitle = "Bank & Cash Accounts",
        noCashAccountsMessage = "No checking or savings accounts added.",
        moveUp = "Move Up",
        moveDown = "Move Down",
        deleteToTrash = "Delete (Move to Trash)",
        trashButtonLabel = "Trash",
        archiveButtonLabel = "Archive"
    )
}

fun AccountType.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.TR) label else when (this) {
    AccountType.VADESIZ -> "Checking Account"
    AccountType.VADELI -> "Term Deposit"
    AccountType.KREDI_KARTI -> "Credit Card"
    AccountType.DOVIZ_EMTIA -> "FX / Commodity"
    AccountType.YATIRIM -> "Investment / Savings"
}

fun TxKind.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.TR) label else when (this) {
    TxKind.EXPENSE -> "Expense"
    TxKind.INCOME -> "Income"
    TxKind.TRANSFER -> "Transfer"
}

fun DebtDirection.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.TR) label else when (this) {
    DebtDirection.BORROWED -> "Borrowed"
    DebtDirection.LENT -> "Lent (Receivable)"
    DebtDirection.LOAN -> "Bank Loan"
}

fun ReminderType.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.TR) label else when (this) {
    ReminderType.PAYMENT -> "Payment Reminder"
    ReminderType.CARD_DUE -> "Card Statement Due"
    ReminderType.MATURITY -> "Deposit Maturity"
    ReminderType.RATE_STALE -> "Market Rate Update"
    ReminderType.SALARY_CHECK -> "Salary Check"
    ReminderType.AUTO_TRANSFER -> "Auto Transfer"
    ReminderType.RAISE_CHECK -> "Raise Check"
    ReminderType.RATE_ALERT -> "Rate Alert"
    ReminderType.AI_ANOMALY -> "AI Suggestion"
}

fun PowerSavingMode.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.TR) label else when (this) {
    PowerSavingMode.OFF -> "Off"
    PowerSavingMode.BALANCED -> "Balanced"
    PowerSavingMode.ULTRA -> "Ultra Saver"
}

fun ThemeMode.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.TR) label else when (this) {
    ThemeMode.LIGHT -> "Light Theme"
    ThemeMode.DARK -> "Dark Theme"
    ThemeMode.AUTO_SYSTEM -> "Auto (System)"
    ThemeMode.AUTO_SCHEDULED -> "Auto (Scheduled)"
}

fun AccentColorPreset.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.TR) label else when (this) {
    AccentColorPreset.PARLIAMENT_BLUE -> "Parliament Blue"
    AccentColorPreset.SAPPHIRE -> "Sapphire Blue"
    AccentColorPreset.EMERALD -> "Emerald Green"
    AccentColorPreset.INDIGO -> "Royal Violet"
    AccentColorPreset.GOLD -> "Amber Gold"
    AccentColorPreset.CORAL -> "Coral Red"
    AccentColorPreset.MIDNIGHT_GRAY -> "Midnight Slate"
}

fun ExportScope.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.TR) label else when (this) {
    ExportScope.ALL -> "Full Financial Summary"
    ExportScope.DEBTS -> "Debts & Receivables"
    ExportScope.INCOMES -> "Incomes"
    ExportScope.EXPENSES -> "Expenses & VAT"
    ExportScope.CARD_STATEMENT -> "Credit Card Statement"
}

fun ExportFormat.localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.TR) label else when (this) {
    ExportFormat.PDF -> "PDF Report (with Charts)"
    ExportFormat.EXCEL -> "Excel (.xls Spreadsheet)"
}

fun FloatingActionId.localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.TR) defaultTitle else when (this) {
    FloatingActionId.QUICK_ADD -> "Quick Add"
    FloatingActionId.AI_ASSISTANT -> "AI Assistant"
    FloatingActionId.SEARCH -> "Smart Search"
    FloatingActionId.CALCULATOR -> "Calculator"
    FloatingActionId.EXPORT -> "Export"
    FloatingActionId.BUG_NOTE -> "Bug, Idea & Note"
}

fun localizedCategoryName(category: String, lang: AppLanguage): String {
    if (lang == AppLanguage.TR) return category
    return when (category) {
        "Doğalgaz" -> "Natural Gas"
        "Elektrik" -> "Electricity"
        "Su" -> "Water"
        "İnternet" -> "Internet"
        "Telefon" -> "Phone"
        "Kira" -> "Rent"
        "Aidat" -> "HOA / Dues"
        "Aile Gideri" -> "Family Expense"
        "Sigorta" -> "Insurance"
        "Abonelik" -> "Subscription"
        "Market" -> "Groceries"
        "Eğitim" -> "Education"
        "Sağlık" -> "Health"
        "Hukuk" -> "Legal"
        "Kıyafet" -> "Clothing"
        "Yeme-İçme" -> "Dining"
        "Ev Tamir" -> "Home Repair"
        "Araç Tamir" -> "Auto Repair"
        "Otopark" -> "Parking"
        "Ulaşım" -> "Transport"
        "Nakit Çekim" -> "Cash Withdrawal"
        "Harçlık" -> "Allowance"
        "Diğer" -> "Other"
        "Maaş" -> "Salary"
        "Kira Geliri" -> "Rental Income"
        "Vadeli Faiz Geliri" -> "Interest Income"
        "Aile Geliri" -> "Family Income"
        "Düzenli Danışmanlık" -> "Consulting"
        "Emekli Maaşı" -> "Pension"
        "Prim / İkramiye" -> "Bonus"
        "Freelance / Ek İş" -> "Freelance / Side Job"
        "İkinci El Satış" -> "Second-Hand Sale"
        "Vergi / Fatura İadesi" -> "Tax / Bill Refund"
        "Hediye / Harçlık" -> "Gift"
        "Temettü / Yatırım Kârı" -> "Dividend / Gain"
        "Bahşiş / Komisyon" -> "Tip / Commission"
        "Diğer Gelir" -> "Other Income"
        else -> category
    }
}

fun localizedQuoteName(code: String, trName: String, lang: AppLanguage): String {
    if (lang == AppLanguage.TR) return trName
    return when (code.uppercase()) {
        "USD" -> "US Dollar"
        "EUR" -> "Euro"
        "GBP" -> "British Pound"
        "CHF" -> "Swiss Franc"
        "JPY" -> "Japanese Yen"
        "SAR" -> "Saudi Riyal"
        "AED" -> "UAE Dirham"
        "GRAM_ALTIN" -> "Gram Gold"
        "CEYREK_ALTIN" -> "Quarter Gold"
        "YARIM_ALTIN" -> "Half Gold"
        "TAM_ALTIN" -> "Full Gold"
        "CUMHURIYET_ALTIN" -> "Republic Gold"
        "GUMUS" -> "Silver (gr)"
        "BTC" -> "Bitcoin"
        "ETH" -> "Ethereum"
        else -> trName
    }
}
