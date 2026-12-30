package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.BankAccount
import com.example.model.DebtRecord
import com.example.model.FamilyMember
import com.example.model.FinanceTransaction
import com.example.model.ReminderItem
import com.example.model.SalaryHistoryEntry
import com.example.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

private const val LOCAL_TAG = "LocalFinanceStore"
private const val LOCAL_FILE_NAME = "cebimde_local_finance.json"

/**
 * Thread-safe, atomic local JSON storage used when the user chooses to use
 * the app without signing into a Google account (Guest / Local Mode).
 * All collections stay 100% functional on-device and can be seamlessly migrated
 * to Firestore if the user later opts in to Google Sign-In.
 */
class LocalFinanceStore private constructor(appContext: Context) {

    companion object {
        @Volatile
        private var instance: LocalFinanceStore? = null

        fun getInstance(context: Context): LocalFinanceStore =
            instance ?: synchronized(this) {
                instance ?: LocalFinanceStore(context.applicationContext).also { instance = it }
            }
    }

    private val file = File(appContext.filesDir, LOCAL_FILE_NAME)
    private val mutex = Mutex()

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profileFlow: StateFlow<UserProfile?> = _profile.asStateFlow()

    private val _accounts = MutableStateFlow<List<BankAccount>>(emptyList())
    val accountsFlow: StateFlow<List<BankAccount>> = _accounts.asStateFlow()

    private val _transactions = MutableStateFlow<List<FinanceTransaction>>(emptyList())
    val transactionsFlow: StateFlow<List<FinanceTransaction>> = _transactions.asStateFlow()

    private val _debts = MutableStateFlow<List<DebtRecord>>(emptyList())
    val debtsFlow: StateFlow<List<DebtRecord>> = _debts.asStateFlow()

    private val _reminders = MutableStateFlow<List<ReminderItem>>(emptyList())
    val remindersFlow: StateFlow<List<ReminderItem>> = _reminders.asStateFlow()

    private val _salaryHistory = MutableStateFlow<List<SalaryHistoryEntry>>(emptyList())
    val salaryHistoryFlow: StateFlow<List<SalaryHistoryEntry>> = _salaryHistory.asStateFlow()

    private val _familyMembers = MutableStateFlow<List<FamilyMember>>(emptyList())
    val familyMembersFlow: StateFlow<List<FamilyMember>> = _familyMembers.asStateFlow()

    init {
        loadFromDiskSync()
    }

    fun hasAnyData(): Boolean =
        _accounts.value.isNotEmpty() ||
            _transactions.value.isNotEmpty() ||
            _debts.value.isNotEmpty() ||
            _salaryHistory.value.isNotEmpty() ||
            _familyMembers.value.isNotEmpty()

    private fun loadFromDiskSync() {
        if (!file.exists()) return
        try {
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) return
            applyJsonSnapshot(JSONObject(raw), preserveIds = true, defaultUserId = "local")
        } catch (e: Exception) {
            Log.e(LOCAL_TAG, "Failed to read local finance state", e)
        }
    }

    private suspend fun persistLocked() {
        withContext(Dispatchers.IO) {
            try {
                val json = buildSnapshotJson(includeIds = true).toString()
                val tmp = File(file.parentFile, "$LOCAL_FILE_NAME.tmp")
                tmp.writeText(json, Charsets.UTF_8)
                if (!tmp.renameTo(file)) {
                    file.writeText(json, Charsets.UTF_8)
                    tmp.delete()
                }
            } catch (e: Exception) {
                Log.e(LOCAL_TAG, "Failed to persist local finance state", e)
            }
        }
    }

    suspend fun ensureProfile(displayName: String, email: String): Result<Unit> = mutex.withLock {
        if (_profile.value == null) {
            _profile.value = UserProfile(
                id = "local_profile",
                userId = "local",
                displayName = displayName.ifBlank { "Yerel Kullanıcı" },
                email = email
            )
            persistLocked()
        }
        Result.success(Unit)
    }

    suspend fun updateProfile(profile: UserProfile): Result<Unit> = mutex.withLock {
        _profile.value = profile.copy(
            id = "local_profile",
            userId = "local",
            displayName = profile.displayName.ifBlank { _profile.value?.displayName ?: "Yerel Kullanıcı" }
        )
        persistLocked()
        Result.success(Unit)
    }

    suspend fun saveAccount(account: BankAccount): Result<String> = mutex.withLock {
        val id = account.id.ifBlank { UUID.randomUUID().toString() }
        val clean = account.copy(
            id = id,
            userId = "local",
            bankName = account.bankName.trim().take(80).ifBlank { "Banka" },
            accountName = account.accountName.trim().take(80).ifBlank { "Hesap" },
            currency = account.currency.take(16).ifBlank { "TRY" }
        )
        _accounts.value = _accounts.value.filterNot { it.id == id } + clean
        persistLocked()
        Result.success(id)
    }

    suspend fun patchAccountFlags(
        accountId: String,
        archived: Boolean? = null,
        deleted: Boolean? = null,
        disabled: Boolean? = null,
        requireAuthToView: Boolean? = null,
        balance: Double? = null,
        flexDebt: Double? = null,
        currentDebt: Double? = null
    ): Result<Unit> = mutex.withLock {
        val now = System.currentTimeMillis()
        _accounts.value = _accounts.value.map { acc ->
            if (acc.id != accountId) acc else acc.copy(
                archived = archived ?: acc.archived,
                archivedAtEpoch = when (archived) {
                    true -> now
                    false -> null
                    null -> acc.archivedAtEpoch
                },
                deleted = deleted ?: acc.deleted,
                deletedAtEpoch = when (deleted) {
                    true -> now
                    false -> null
                    null -> acc.deletedAtEpoch
                },
                disabled = disabled ?: acc.disabled,
                requireAuthToView = requireAuthToView ?: acc.requireAuthToView,
                balance = balance ?: acc.balance,
                flexDebt = flexDebt?.coerceAtLeast(0.0) ?: acc.flexDebt,
                currentDebt = currentDebt?.coerceAtLeast(0.0) ?: acc.currentDebt
            )
        }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun deleteAccountPermanently(accountId: String): Result<Unit> = mutex.withLock {
        _accounts.value = _accounts.value.filterNot { it.id == accountId }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun saveTransaction(tx: FinanceTransaction): Result<String> = mutex.withLock {
        val id = tx.id.ifBlank { UUID.randomUUID().toString() }
        val existing = _transactions.value.firstOrNull { it.id == id }
        val nowTs = com.google.firebase.Timestamp.now()
        val clean = tx.copy(
            id = id,
            userId = "local",
            title = tx.title.trim().take(120).ifBlank { tx.category.ifBlank { "İşlem" } },
            category = tx.category.trim().take(60).ifBlank { "Diğer" },
            currency = tx.currency.take(16).ifBlank { "TRY" },
            createdAt = existing?.createdAt ?: tx.createdAt ?: nowTs,
            updatedAt = nowTs
        )
        _transactions.value = _transactions.value.filterNot { it.id == id } + clean
        persistLocked()
        Result.success(id)
    }

    suspend fun patchTransactionFlags(
        txId: String,
        hidden: Boolean? = null,
        archived: Boolean? = null,
        deleted: Boolean? = null,
        aiFlagged: Boolean? = null,
        amount: Double? = null,
        amountTry: Double? = null
    ): Result<Unit> = mutex.withLock {
        val now = System.currentTimeMillis()
        _transactions.value = _transactions.value.map { tx ->
            if (tx.id != txId) tx else tx.copy(
                hidden = hidden ?: tx.hidden,
                archived = archived ?: tx.archived,
                archivedAtEpoch = when (archived) {
                    true -> now
                    false -> null
                    null -> tx.archivedAtEpoch
                },
                deleted = deleted ?: tx.deleted,
                deletedAtEpoch = when (deleted) {
                    true -> now
                    false -> null
                    null -> tx.deletedAtEpoch
                },
                aiFlagged = aiFlagged ?: tx.aiFlagged,
                amount = amount?.let { if (it.isFinite()) it.coerceAtLeast(0.0) else 0.0 } ?: tx.amount,
                amountTry = amountTry?.let { if (it.isFinite()) it.coerceAtLeast(0.0) else 0.0 } ?: tx.amountTry
            )
        }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun updateTransactionSortOrders(orderedIds: List<String>): Result<Unit> = mutex.withLock {
        val base = orderedIds.size.toLong()
        val orderMap = orderedIds.mapIndexed { idx, id -> id to (base - idx) }.toMap()
        _transactions.value = _transactions.value.map { tx ->
            val next = orderMap[tx.id]
            if (next != null) tx.copy(sortOrder = next) else tx
        }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun updateAccountSortOrders(orderedIds: List<String>): Result<Unit> = mutex.withLock {
        val base = orderedIds.size.toLong()
        val orderMap = orderedIds.mapIndexed { idx, id -> id to (base - idx) }.toMap()
        _accounts.value = _accounts.value.map { acc ->
            val next = orderMap[acc.id]
            if (next != null) acc.copy(sortOrder = next) else acc
        }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun updateGroupInstruction(
        txIds: List<String>,
        accountId: String?,
        cardLast4: String?,
        autoPay: Boolean,
        dueDay: Int?,
        contractNo: String?,
        installationNo: String?,
        tenantName: String?,
        rentRaiseDay: Int?,
        rentRaiseMonth: Int?,
        markRegular: Boolean
    ): Result<Unit> = mutex.withLock {
        val idSet = txIds.toSet()
        _transactions.value = _transactions.value.map { tx ->
            if (tx.id in idSet) {
                tx.copy(
                    autoPay = autoPay,
                    accountId = accountId?.takeIf { it.isNotBlank() },
                    cardLast4 = cardLast4?.take(4)?.takeIf { it.isNotBlank() },
                    dueDay = dueDay?.coerceIn(1, 31),
                    contractNo = contractNo?.trim()?.take(60)?.takeIf { it.isNotBlank() },
                    installationNo = installationNo?.trim()?.take(60)?.takeIf { it.isNotBlank() },
                    tenantName = tenantName?.trim()?.take(80)?.takeIf { it.isNotBlank() },
                    rentRaiseDay = rentRaiseDay?.coerceIn(1, 31),
                    rentRaiseMonth = rentRaiseMonth?.coerceIn(1, 12),
                    regular = if (markRegular) true else tx.regular
                )
            } else {
                tx
            }
        }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun deleteTransactionPermanently(txId: String): Result<Unit> = mutex.withLock {
        _transactions.value = _transactions.value.filterNot { it.id == txId }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun saveDebt(debt: DebtRecord): Result<String> = mutex.withLock {
        val id = debt.id.ifBlank { UUID.randomUUID().toString() }
        val clean = debt.copy(
            id = id,
            userId = "local",
            title = debt.title.trim().take(120).ifBlank { debt.personOrBank.ifBlank { "Borç" } },
            personOrBank = debt.personOrBank.trim().take(100).ifBlank { "Kişi/Kurum" },
            currency = debt.currency.take(16).ifBlank { "TRY" }
        )
        _debts.value = _debts.value.filterNot { it.id == id } + clean
        persistLocked()
        Result.success(id)
    }

    suspend fun patchDebtFlags(
        debtId: String,
        hidden: Boolean? = null,
        archived: Boolean? = null,
        deleted: Boolean? = null,
        remainingAmount: Double? = null
    ): Result<Unit> = mutex.withLock {
        val now = System.currentTimeMillis()
        _debts.value = _debts.value.map { d ->
            if (d.id != debtId) d else d.copy(
                hidden = hidden ?: d.hidden,
                archived = archived ?: d.archived,
                archivedAtEpoch = when (archived) {
                    true -> now
                    false -> null
                    null -> d.archivedAtEpoch
                },
                deleted = deleted ?: d.deleted,
                deletedAtEpoch = when (deleted) {
                    true -> now
                    false -> null
                    null -> d.deletedAtEpoch
                },
                remainingAmount = remainingAmount?.coerceAtLeast(0.0) ?: d.remainingAmount
            )
        }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun updateDebtSortOrders(orderedIds: List<String>): Result<Unit> = mutex.withLock {
        val base = orderedIds.size.toLong()
        val orderMap = orderedIds.mapIndexed { idx, id -> id to (base - idx) }.toMap()
        _debts.value = _debts.value.map { d ->
            val next = orderMap[d.id]
            if (next != null) d.copy(sortOrder = next) else d
        }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun deleteDebtPermanently(debtId: String): Result<Unit> = mutex.withLock {
        _debts.value = _debts.value.filterNot { it.id == debtId }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun saveReminder(reminder: ReminderItem): Result<String> = mutex.withLock {
        val id = reminder.id.ifBlank { UUID.randomUUID().toString() }
        val clean = reminder.copy(id = id, userId = "local")
        _reminders.value = _reminders.value.filterNot { it.id == id } + clean
        persistLocked()
        Result.success(id)
    }

    suspend fun dismissReminderToHistory(reminderId: String): Result<Unit> = mutex.withLock {
        _reminders.value = _reminders.value.map { if (it.id == reminderId) it.copy(read = true) else it }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun resolveReminder(reminderId: String): Result<Unit> = mutex.withLock {
        _reminders.value = _reminders.value.map {
            if (it.id == reminderId) it.copy(read = true, resolved = true) else it
        }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun restoreReminderFromHistory(reminderId: String): Result<Unit> = mutex.withLock {
        _reminders.value = _reminders.value.map {
            if (it.id == reminderId) it.copy(read = false, resolved = false) else it
        }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun saveSalaryHistory(entry: SalaryHistoryEntry): Result<String> = mutex.withLock {
        val id = entry.id.ifBlank { UUID.randomUUID().toString() }
        val clean = entry.copy(
            id = id,
            userId = "local",
            periodLabel = entry.periodLabel.take(80).ifBlank { "Maaş" },
            usdRate = entry.usdRate.coerceAtLeast(0.01)
        )
        _salaryHistory.value = _salaryHistory.value.filterNot { it.id == id } + clean
        persistLocked()
        Result.success(id)
    }

    suspend fun deleteSalaryHistory(entryId: String): Result<Unit> = mutex.withLock {
        _salaryHistory.value = _salaryHistory.value.filterNot { it.id == entryId }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun addFamilyMember(name: String, relation: String): Result<Unit> = mutex.withLock {
        val clean = FamilyMember(
            id = UUID.randomUUID().toString(),
            userId = "local",
            name = name.trim().take(60).ifBlank { "Aile Üyesi" },
            relation = relation.trim().take(40).ifBlank { "Aile" }
        )
        _familyMembers.value = _familyMembers.value + clean
        persistLocked()
        Result.success(Unit)
    }

    suspend fun deleteFamilyMember(memberId: String): Result<Unit> = mutex.withLock {
        _familyMembers.value = _familyMembers.value.filterNot { it.id == memberId }
        persistLocked()
        Result.success(Unit)
    }

    suspend fun restoreAllFromTrash(): Result<Int> = mutex.withLock {
        var count = 0
        _transactions.value = _transactions.value.map {
            if (it.deleted) {
                count++
                it.copy(deleted = false, deletedAtEpoch = null)
            } else it
        }
        _debts.value = _debts.value.map {
            if (it.deleted) {
                count++
                dCopyRestoreTrash(it)
            } else it
        }
        _accounts.value = _accounts.value.map {
            if (it.deleted) {
                count++
                it.copy(deleted = false, deletedAtEpoch = null)
            } else it
        }
        persistLocked()
        Result.success(count)
    }

    private fun dCopyRestoreTrash(d: DebtRecord) = d.copy(deleted = false, deletedAtEpoch = null)

    suspend fun restoreAllFromArchive(): Result<Int> = mutex.withLock {
        var count = 0
        _transactions.value = _transactions.value.map {
            if (it.archived) {
                count++
                it.copy(archived = false, archivedAtEpoch = null)
            } else it
        }
        _debts.value = _debts.value.map {
            if (it.archived) {
                count++
                it.copy(archived = false, archivedAtEpoch = null)
            } else it
        }
        _accounts.value = _accounts.value.map {
            if (it.archived) {
                count++
                it.copy(archived = false, archivedAtEpoch = null)
            } else it
        }
        persistLocked()
        Result.success(count)
    }

    suspend fun deleteAllUserData(displayName: String, email: String): Result<Unit> = mutex.withLock {
        _accounts.value = emptyList()
        _transactions.value = emptyList()
        _debts.value = emptyList()
        _reminders.value = emptyList()
        _salaryHistory.value = emptyList()
        _familyMembers.value = emptyList()
        _profile.value = UserProfile(
            id = "local_profile",
            userId = "local",
            displayName = displayName.ifBlank { "Yerel Kullanıcı" },
            email = email
        )
        persistLocked()
        Result.success(Unit)
    }

    suspend fun exportBackupJson(): Result<String> = mutex.withLock {
        try {
            Result.success(buildSnapshotJson(includeIds = true).toString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreBackupJson(jsonStr: String, displayName: String, email: String): Result<Int> = mutex.withLock {
        try {
            val root = JSONObject(jsonStr)
            if (!root.has("version")) {
                return Result.failure(IllegalArgumentException("Geçersiz yedek dosyası biçimi."))
            }
            val count = applyJsonSnapshot(root, preserveIds = false, defaultUserId = "local")
            if (_profile.value == null) {
                _profile.value = UserProfile(
                    id = "local_profile",
                    userId = "local",
                    displayName = displayName.ifBlank { "Yerel Kullanıcı" },
                    email = email
                )
            }
            persistLocked()
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun applyJsonSnapshot(root: JSONObject, preserveIds: Boolean, defaultUserId: String): Int {
        fun JSONObject.optStrOrNull(key: String): String? =
            if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotBlank() } else null

        fun JSONObject.optIntOrNull(key: String): Int? =
            if (has(key) && !isNull(key)) optInt(key) else null

        fun JSONObject.optDoubleOrNull(key: String): Double? =
            if (has(key) && !isNull(key)) optDouble(key).takeIf { it.isFinite() } else null

        fun JSONObject.optLongOrNull(key: String): Long? =
            if (has(key) && !isNull(key)) optLong(key) else null

        var count = 0
        val accountIdMap = mutableMapOf<String, String>()
        val newAccounts = mutableListOf<BankAccount>()
        val accountsArr = root.optJSONArray("accounts") ?: JSONArray()
        for (i in 0 until accountsArr.length()) {
            val o = accountsArr.getJSONObject(i)
            val oldId = o.optString("id")
            val newId = if (preserveIds && oldId.isNotBlank()) oldId else UUID.randomUUID().toString()
            if (oldId.isNotBlank()) accountIdMap[oldId] = newId
            newAccounts += BankAccount(
                id = newId,
                userId = defaultUserId,
                bankName = o.optString("bankName", "Banka"),
                accountName = o.optString("accountName", "Hesap"),
                accountType = o.optString("accountType", "VADESIZ"),
                currency = o.optString("currency", "TRY"),
                balance = o.optDouble("balance", 0.0),
                flexLimit = o.optDouble("flexLimit", 0.0),
                flexDebt = o.optDouble("flexDebt", 0.0),
                flexStatementDay = o.optIntOrNull("flexStatementDay"),
                creditLimit = o.optDouble("creditLimit", 0.0),
                currentDebt = o.optDouble("currentDebt", 0.0),
                last4Digits = o.optStrOrNull("last4Digits"),
                statementDay = o.optIntOrNull("statementDay"),
                dueDay = o.optIntOrNull("dueDay"),
                interestRate = o.optDoubleOrNull("interestRate"),
                termDays = o.optIntOrNull("termDays"),
                maturityDateEpoch = o.optLongOrNull("maturityDateEpoch"),
                entryRate = o.optDoubleOrNull("entryRate"),
                salaryAccount = o.optBoolean("salaryAccount", false),
                sortOrder = o.optLong("sortOrder", 0L),
                requireAuthToView = o.optBoolean("requireAuthToView", false),
                disabled = o.optBoolean("disabled", false),
                archived = o.optBoolean("archived", false),
                deleted = o.optBoolean("deleted", false),
                archivedAtEpoch = o.optLongOrNull("archivedAtEpoch"),
                deletedAtEpoch = o.optLongOrNull("deletedAtEpoch")
            )
            count++
        }

        val newTxs = mutableListOf<FinanceTransaction>()
        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until txArr.length()) {
            val o = txArr.getJSONObject(i)
            val oldId = o.optString("id")
            val id = if (preserveIds && oldId.isNotBlank()) oldId else UUID.randomUUID().toString()
            val mappedAccId = o.optStrOrNull("accountId")?.let { accountIdMap[it] ?: it }
            val mappedTargetId = o.optStrOrNull("targetAccountId")?.let { accountIdMap[it] ?: it }
            newTxs += FinanceTransaction(
                id = id,
                userId = defaultUserId,
                kind = o.optString("kind", "EXPENSE"),
                regular = o.optBoolean("regular", false),
                title = o.optString("title", "İşlem"),
                category = o.optString("category", "Diğer"),
                amount = o.optDouble("amount", 0.0),
                currency = o.optString("currency", "TRY"),
                amountTry = o.optDouble("amountTry", 0.0),
                vatRate = o.optDouble("vatRate", 0.0),
                vatAmount = o.optDouble("vatAmount", 0.0),
                accountId = mappedAccId,
                targetAccountId = mappedTargetId,
                cardLast4 = o.optStrOrNull("cardLast4"),
                familyMember = o.optStrOrNull("familyMember"),
                recipient = o.optStrOrNull("recipient"),
                invoiceNo = o.optStrOrNull("invoiceNo"),
                invoiceTime = o.optStrOrNull("invoiceTime"),
                contractNo = o.optStrOrNull("contractNo"),
                installationNo = o.optStrOrNull("installationNo"),
                utilityProvider = o.optStrOrNull("utilityProvider"),
                consumptionAmount = o.optDoubleOrNull("consumptionAmount"),
                consumptionUnit = o.optStrOrNull("consumptionUnit"),
                readingDays = o.optIntOrNull("readingDays"),
                tenantName = o.optStrOrNull("tenantName"),
                rentRaiseMonth = o.optIntOrNull("rentRaiseMonth"),
                rentRaiseDay = o.optIntOrNull("rentRaiseDay"),
                lastRaiseAppliedYear = o.optIntOrNull("lastRaiseAppliedYear"),
                receiptHash = o.optStrOrNull("receiptHash"),
                invoiceDateEpoch = o.optLongOrNull("invoiceDateEpoch"),
                recordDateEpoch = o.optLongOrNull("recordDateEpoch"),
                paymentDateEpoch = o.optLong("paymentDateEpoch", System.currentTimeMillis()),
                dueDay = o.optIntOrNull("dueDay"),
                reminderEpoch = o.optLongOrNull("reminderEpoch"),
                sortOrder = o.optLong("sortOrder", 0L),
                variableBill = o.optBoolean("variableBill", false),
                autoPay = o.optBoolean("autoPay", false),
                isPaid = o.optBoolean("isPaid", false),
                contractEnded = o.optBoolean("contractEnded", false),
                contractEndedAtEpoch = o.optLongOrNull("contractEndedAtEpoch"),
                notes = o.optStrOrNull("notes"),
                lineItemsJson = o.optStrOrNull("lineItemsJson"),
                hidden = o.optBoolean("hidden", false),
                archived = o.optBoolean("archived", false),
                deleted = o.optBoolean("deleted", false),
                archivedAtEpoch = o.optLongOrNull("archivedAtEpoch"),
                deletedAtEpoch = o.optLongOrNull("deletedAtEpoch"),
                aiFlagged = o.optBoolean("aiFlagged", false),
                aiSuggestion = o.optStrOrNull("aiSuggestion")
            )
            count++
        }

        val newDebts = mutableListOf<DebtRecord>()
        val debtsArr = root.optJSONArray("debts") ?: JSONArray()
        for (i in 0 until debtsArr.length()) {
            val o = debtsArr.getJSONObject(i)
            val oldId = o.optString("id")
            val id = if (preserveIds && oldId.isNotBlank()) oldId else UUID.randomUUID().toString()
            val mappedAutoPay = o.optStrOrNull("autoPayAccountId")?.let { accountIdMap[it] ?: it }
            newDebts += DebtRecord(
                id = id,
                userId = defaultUserId,
                direction = o.optString("direction", "BORROWED"),
                regular = o.optBoolean("regular", false),
                title = o.optString("title", "Borç"),
                personOrBank = o.optString("personOrBank", "Kişi/Kurum"),
                contactPhone = o.optStrOrNull("contactPhone"),
                currency = o.optString("currency", "TRY"),
                originalAmount = o.optDouble("originalAmount", 0.0),
                remainingAmount = o.optDouble("remainingAmount", 0.0),
                rateAtBorrowDate = o.optDouble("rateAtBorrowDate", 1.0).let { if (it.isFinite() && it > 0.0) it.coerceAtLeast(0.0001) else 1.0 },
                borrowDateEpoch = o.optLong("borrowDateEpoch", System.currentTimeMillis()),
                dueDateEpoch = o.optLongOrNull("dueDateEpoch"),
                finalDueDateEpoch = o.optLongOrNull("finalDueDateEpoch"),
                reminderDaysBefore = o.optIntOrNull("reminderDaysBefore") ?: 1,
                notificationEnabled = o.optBoolean("notificationEnabled", true),
                interestRate = o.optDoubleOrNull("interestRate"),
                deductionFee = o.optDoubleOrNull("deductionFee"),
                totalRepayment = o.optDoubleOrNull("totalRepayment"),
                savingsGoalTry = o.optDoubleOrNull("savingsGoalTry"),
                installmentCount = o.optIntOrNull("installmentCount"),
                paidInstallments = o.optIntOrNull("paidInstallments"),
                installmentAmount = o.optDoubleOrNull("installmentAmount"),
                autoPayAccountId = mappedAutoPay,
                familyMember = o.optStrOrNull("familyMember"),
                notes = o.optStrOrNull("notes"),
                sortOrder = o.optLong("sortOrder", 0L),
                hidden = o.optBoolean("hidden", false),
                archived = o.optBoolean("archived", false),
                deleted = o.optBoolean("deleted", false),
                archivedAtEpoch = o.optLongOrNull("archivedAtEpoch"),
                deletedAtEpoch = o.optLongOrNull("deletedAtEpoch")
            )
            count++
        }

        val newReminders = mutableListOf<ReminderItem>()
        val remArr = root.optJSONArray("reminders") ?: JSONArray()
        for (i in 0 until remArr.length()) {
            val o = remArr.getJSONObject(i)
            val oldId = o.optString("id")
            val id = if (preserveIds && oldId.isNotBlank()) oldId else UUID.randomUUID().toString()
            val mappedRel = o.optStrOrNull("relatedId")?.let { accountIdMap[it] ?: it }
            newReminders += ReminderItem(
                id = id,
                userId = defaultUserId,
                title = o.optString("title", "Hatırlatıcı"),
                message = o.optString("message", "Ödeme zamanı"),
                reminderType = o.optString("reminderType", "PAYMENT"),
                relatedId = mappedRel,
                amount = o.optDoubleOrNull("amount"),
                currency = o.optStrOrNull("currency"),
                dueDateEpoch = o.optLong("dueDateEpoch", System.currentTimeMillis()),
                read = o.optBoolean("read", false),
                resolved = o.optBoolean("resolved", false)
            )
            count++
        }

        val newSalaries = mutableListOf<SalaryHistoryEntry>()
        val salArr = root.optJSONArray("salaryHistory") ?: JSONArray()
        for (i in 0 until salArr.length()) {
            val o = salArr.getJSONObject(i)
            val oldId = o.optString("id")
            val id = if (preserveIds && oldId.isNotBlank()) oldId else UUID.randomUUID().toString()
            newSalaries += SalaryHistoryEntry(
                id = id,
                userId = defaultUserId,
                periodLabel = o.optString("periodLabel", "Maaş"),
                entryType = o.optString("entryType", "SALARY"),
                amountTry = o.optDouble("amountTry", 0.0),
                usdRate = o.optDouble("usdRate", 35.0).coerceAtLeast(0.01),
                amountUsd = o.optDouble("amountUsd", 0.0),
                raisePercentTry = o.optDouble("raisePercentTry", 0.0),
                raisePercentUsd = o.optDouble("raisePercentUsd", 0.0),
                effectiveDateEpoch = o.optLong("effectiveDateEpoch", System.currentTimeMillis())
            )
            count++
        }

        val newFamily = mutableListOf<FamilyMember>()
        val famArr = root.optJSONArray("familyMembers") ?: JSONArray()
        for (i in 0 until famArr.length()) {
            val o = famArr.getJSONObject(i)
            val oldId = o.optString("id")
            val id = if (preserveIds && oldId.isNotBlank()) oldId else UUID.randomUUID().toString()
            newFamily += FamilyMember(
                id = id,
                userId = defaultUserId,
                name = o.optString("name", "Aile Üyesi"),
                relation = o.optString("relation", "Aile")
            )
            count++
        }

        val loadedProfile = root.optJSONObject("profile")?.let { p ->
            UserProfile(
                id = "local_profile",
                userId = defaultUserId,
                displayName = p.optStrOrNull("displayName") ?: "Yerel Kullanıcı",
                email = p.optStrOrNull("email").orEmpty(),
                workplace = p.optStrOrNull("workplace"),
                jobTitle = p.optStrOrNull("jobTitle"),
                hireDateEpoch = p.optLongOrNull("hireDateEpoch"),
                currentSalary = p.optDoubleOrNull("currentSalary"),
                salaryCurrency = p.optStrOrNull("salaryCurrency"),
                salaryPayDay = p.optIntOrNull("salaryPayDay"),
                salaryPayHour = p.optIntOrNull("salaryPayHour"),
                salaryPayMinute = p.optIntOrNull("salaryPayMinute"),
                salaryPaidNextMonth = p.optBoolean("salaryPaidNextMonth", true),
                salaryAccountId = p.optStrOrNull("salaryAccountId")?.let { accountIdMap[it] ?: it },
                raiseMonth = p.optIntOrNull("raiseMonth"),
                raiseDay = p.optIntOrNull("raiseDay"),
                autoTransferTargetId = p.optStrOrNull("autoTransferTargetId")?.let { accountIdMap[it] ?: it },
                autoTransferAmount = p.optDoubleOrNull("autoTransferAmount"),
                careerLocked = p.optBoolean("careerLocked", false)
            )
        }

        val scopeKey = root.optString("scope", "ALL")
        val isFullRestore = scopeKey.isBlank() || scopeKey == "ALL"
        if (isFullRestore) {
            _accounts.value = newAccounts
            _transactions.value = newTxs
            _debts.value = newDebts
            _reminders.value = newReminders
            _salaryHistory.value = newSalaries
            _familyMembers.value = newFamily
            if (loadedProfile != null) _profile.value = loadedProfile
        } else {
            if (newAccounts.isNotEmpty()) _accounts.value = _accounts.value + newAccounts
            if (newTxs.isNotEmpty()) _transactions.value = _transactions.value + newTxs
            if (newDebts.isNotEmpty()) _debts.value = _debts.value + newDebts
            if (newReminders.isNotEmpty()) _reminders.value = _reminders.value + newReminders
            if (newSalaries.isNotEmpty()) _salaryHistory.value = _salaryHistory.value + newSalaries
            if (newFamily.isNotEmpty()) _familyMembers.value = _familyMembers.value + newFamily
        }
        return count
    }

    private fun buildSnapshotJson(includeIds: Boolean): JSONObject = JSONObject().apply {
        put("version", 1)
        put("exportedAtEpoch", System.currentTimeMillis())
        _profile.value?.let { p ->
            put("profile", JSONObject().apply {
                put("displayName", p.displayName)
                put("email", p.email)
                put("workplace", p.workplace ?: JSONObject.NULL)
                put("jobTitle", p.jobTitle ?: JSONObject.NULL)
                put("hireDateEpoch", p.hireDateEpoch ?: JSONObject.NULL)
                put("currentSalary", p.currentSalary ?: JSONObject.NULL)
                put("salaryCurrency", p.salaryCurrency ?: JSONObject.NULL)
                put("salaryPayDay", p.salaryPayDay ?: JSONObject.NULL)
                put("salaryPayHour", p.salaryPayHour ?: JSONObject.NULL)
                put("salaryPayMinute", p.salaryPayMinute ?: JSONObject.NULL)
                put("salaryPaidNextMonth", p.salaryPaidNextMonth)
                put("salaryAccountId", p.salaryAccountId ?: JSONObject.NULL)
                put("raiseMonth", p.raiseMonth ?: JSONObject.NULL)
                put("raiseDay", p.raiseDay ?: JSONObject.NULL)
                put("autoTransferTargetId", p.autoTransferTargetId ?: JSONObject.NULL)
                put("autoTransferAmount", p.autoTransferAmount ?: JSONObject.NULL)
                put("careerLocked", p.careerLocked)
            })
        }
        put("accounts", JSONArray().apply {
            _accounts.value.forEach { a ->
                put(JSONObject().apply {
                    if (includeIds) put("id", a.id)
                    put("bankName", a.bankName)
                    put("accountName", a.accountName)
                    put("accountType", a.accountType)
                    put("currency", a.currency)
                    put("balance", a.balance)
                    put("flexLimit", a.flexLimit)
                    put("flexDebt", a.flexDebt)
                    put("flexStatementDay", a.flexStatementDay ?: JSONObject.NULL)
                    put("creditLimit", a.creditLimit)
                    put("currentDebt", a.currentDebt)
                    put("last4Digits", a.last4Digits ?: JSONObject.NULL)
                    put("statementDay", a.statementDay ?: JSONObject.NULL)
                    put("dueDay", a.dueDay ?: JSONObject.NULL)
                    put("interestRate", a.interestRate ?: JSONObject.NULL)
                    put("termDays", a.termDays ?: JSONObject.NULL)
                    put("maturityDateEpoch", a.maturityDateEpoch ?: JSONObject.NULL)
                    put("entryRate", a.entryRate ?: JSONObject.NULL)
                    put("salaryAccount", a.salaryAccount)
                    put("sortOrder", a.sortOrder)
                    put("requireAuthToView", a.requireAuthToView)
                    put("disabled", a.disabled)
                    put("archived", a.archived)
                    put("deleted", a.deleted)
                    put("archivedAtEpoch", a.archivedAtEpoch ?: JSONObject.NULL)
                    put("deletedAtEpoch", a.deletedAtEpoch ?: JSONObject.NULL)
                })
            }
        })
        put("transactions", JSONArray().apply {
            _transactions.value.forEach { t ->
                put(JSONObject().apply {
                    if (includeIds) put("id", t.id)
                    put("kind", t.kind)
                    put("regular", t.regular)
                    put("title", t.title)
                    put("category", t.category)
                    put("amount", t.amount)
                    put("currency", t.currency)
                    put("amountTry", t.amountTry)
                    put("vatRate", t.vatRate)
                    put("vatAmount", t.vatAmount)
                    put("accountId", t.accountId ?: JSONObject.NULL)
                    put("targetAccountId", t.targetAccountId ?: JSONObject.NULL)
                    put("cardLast4", t.cardLast4 ?: JSONObject.NULL)
                    put("familyMember", t.familyMember ?: JSONObject.NULL)
                    put("recipient", t.recipient ?: JSONObject.NULL)
                    put("invoiceNo", t.invoiceNo ?: JSONObject.NULL)
                    put("invoiceTime", t.invoiceTime ?: JSONObject.NULL)
                    put("contractNo", t.contractNo ?: JSONObject.NULL)
                    put("installationNo", t.installationNo ?: JSONObject.NULL)
                    put("utilityProvider", t.utilityProvider ?: JSONObject.NULL)
                    put("consumptionAmount", t.consumptionAmount ?: JSONObject.NULL)
                    put("consumptionUnit", t.consumptionUnit ?: JSONObject.NULL)
                    put("readingDays", t.readingDays ?: JSONObject.NULL)
                    put("tenantName", t.tenantName ?: JSONObject.NULL)
                    put("rentRaiseMonth", t.rentRaiseMonth ?: JSONObject.NULL)
                    put("rentRaiseDay", t.rentRaiseDay ?: JSONObject.NULL)
                    put("lastRaiseAppliedYear", t.lastRaiseAppliedYear ?: JSONObject.NULL)
                    put("receiptHash", t.receiptHash ?: JSONObject.NULL)
                    put("invoiceDateEpoch", t.invoiceDateEpoch ?: JSONObject.NULL)
                    put("recordDateEpoch", t.recordDateEpoch ?: JSONObject.NULL)
                    put("paymentDateEpoch", t.paymentDateEpoch)
                    put("dueDay", t.dueDay ?: JSONObject.NULL)
                    put("reminderEpoch", t.reminderEpoch ?: JSONObject.NULL)
                    put("sortOrder", t.sortOrder)
                    put("variableBill", t.variableBill)
                    put("autoPay", t.autoPay)
                    put("isPaid", t.isPaid)
                    put("contractEnded", t.contractEnded)
                    put("contractEndedAtEpoch", t.contractEndedAtEpoch ?: JSONObject.NULL)
                    put("notes", t.notes ?: JSONObject.NULL)
                    put("lineItemsJson", t.lineItemsJson ?: JSONObject.NULL)
                    put("hidden", t.hidden)
                    put("archived", t.archived)
                    put("deleted", t.deleted)
                    put("archivedAtEpoch", t.archivedAtEpoch ?: JSONObject.NULL)
                    put("deletedAtEpoch", t.deletedAtEpoch ?: JSONObject.NULL)
                    put("aiFlagged", t.aiFlagged)
                    put("aiSuggestion", t.aiSuggestion ?: JSONObject.NULL)
                })
            }
        })
        put("debts", JSONArray().apply {
            _debts.value.forEach { d ->
                put(JSONObject().apply {
                    if (includeIds) put("id", d.id)
                    put("direction", d.direction)
                    put("regular", d.regular)
                    put("title", d.title)
                    put("personOrBank", d.personOrBank)
                    put("contactPhone", d.contactPhone ?: JSONObject.NULL)
                    put("currency", d.currency)
                    put("originalAmount", d.originalAmount)
                    put("remainingAmount", d.remainingAmount)
                    put("rateAtBorrowDate", d.rateAtBorrowDate)
                    put("borrowDateEpoch", d.borrowDateEpoch)
                    put("dueDateEpoch", d.dueDateEpoch ?: JSONObject.NULL)
                    put("finalDueDateEpoch", d.finalDueDateEpoch ?: JSONObject.NULL)
                    put("reminderDaysBefore", d.reminderDaysBefore ?: JSONObject.NULL)
                    put("notificationEnabled", d.notificationEnabled)
                    put("interestRate", d.interestRate ?: JSONObject.NULL)
                    put("deductionFee", d.deductionFee ?: JSONObject.NULL)
                    put("totalRepayment", d.totalRepayment ?: JSONObject.NULL)
                    put("savingsGoalTry", d.savingsGoalTry ?: JSONObject.NULL)
                    put("installmentCount", d.installmentCount ?: JSONObject.NULL)
                    put("paidInstallments", d.paidInstallments ?: JSONObject.NULL)
                    put("installmentAmount", d.installmentAmount ?: JSONObject.NULL)
                    put("autoPayAccountId", d.autoPayAccountId ?: JSONObject.NULL)
                    put("familyMember", d.familyMember ?: JSONObject.NULL)
                    put("notes", d.notes ?: JSONObject.NULL)
                    put("sortOrder", d.sortOrder)
                    put("hidden", d.hidden)
                    put("archived", d.archived)
                    put("deleted", d.deleted)
                    put("archivedAtEpoch", d.archivedAtEpoch ?: JSONObject.NULL)
                    put("deletedAtEpoch", d.deletedAtEpoch ?: JSONObject.NULL)
                })
            }
        })
        put("reminders", JSONArray().apply {
            _reminders.value.forEach { r ->
                put(JSONObject().apply {
                    if (includeIds) put("id", r.id)
                    put("title", r.title)
                    put("message", r.message)
                    put("reminderType", r.reminderType)
                    put("relatedId", r.relatedId ?: JSONObject.NULL)
                    put("amount", r.amount ?: JSONObject.NULL)
                    put("currency", r.currency ?: JSONObject.NULL)
                    put("dueDateEpoch", r.dueDateEpoch)
                    put("read", r.read)
                    put("resolved", r.resolved)
                })
            }
        })
        put("salaryHistory", JSONArray().apply {
            _salaryHistory.value.forEach { s ->
                put(JSONObject().apply {
                    if (includeIds) put("id", s.id)
                    put("periodLabel", s.periodLabel)
                    put("entryType", s.entryType)
                    put("amountTry", s.amountTry)
                    put("usdRate", s.usdRate)
                    put("amountUsd", s.amountUsd)
                    put("raisePercentTry", s.raisePercentTry)
                    put("raisePercentUsd", s.raisePercentUsd)
                    put("effectiveDateEpoch", s.effectiveDateEpoch)
                })
            }
        })
        put("familyMembers", JSONArray().apply {
            _familyMembers.value.forEach { f ->
                put(JSONObject().apply {
                    if (includeIds) put("id", f.id)
                    put("name", f.name)
                    put("relation", f.relation)
                })
            }
        })
    }
}
