package com.example.data

import android.content.Context
import com.example.model.BankAccount
import com.example.model.DebtRecord
import com.example.model.FamilyMember
import com.example.model.FinanceTransaction
import com.example.model.ReminderItem
import com.example.model.SalaryHistoryEntry
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class FinanceRepository(
    private val db: FirebaseFirestore,
    context: Context,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val localStore = LocalFinanceStore.getInstance(context)

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Devam etmek için Google ile giriş yapmalısınız.")

    private fun Double.safeFinite(fallback: Double = 0.0): Double =
        if (isFinite()) this else fallback

    private fun Double.safeNonNeg(): Double =
        if (isFinite()) coerceAtLeast(0.0) else 0.0

    private fun Double.safeRate(minRate: Double = 0.0001): Double =
        if (isFinite() && this > 0.0) coerceAtLeast(minRate) else 1.0

    private fun Double.safePercent(): Double =
        if (isFinite()) coerceIn(0.0, 100.0) else 0.0

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        if (userId.isBlank()) localStore.profileFlow
        else flow {
            val path = "users/$userId"
            emitAll(
                userDoc(userId).snapshots()
                    .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    .catch { error -> logStreamError(error, OperationType.GET, path, userId) }
            )
        }

    fun observeAccounts(userId: String): Flow<List<BankAccount>> =
        if (userId.isBlank()) localStore.accountsFlow
        else flow {
            val path = "users/$userId/accounts"
            emitAll(
                userDoc(userId).collection("accounts").snapshots()
                    .map { snap -> snap.toObjects(BankAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    .catch { error -> logStreamError(error, OperationType.LIST, path, userId) }
            )
        }

    fun observeTransactions(userId: String): Flow<List<FinanceTransaction>> =
        if (userId.isBlank()) localStore.transactionsFlow
        else flow {
            val path = "users/$userId/transactions"
            emitAll(
                userDoc(userId).collection("transactions").snapshots()
                    .map { snap ->
                        snap.documents.mapNotNull { doc ->
                            val tx = doc.toObject(FinanceTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                ?: return@mapNotNull null
                            val resolvedPaid = doc.getBoolean("isPaid") ?: doc.getBoolean("paid") ?: tx.isPaid
                            if (tx.isPaid == resolvedPaid) tx else tx.copy(isPaid = resolvedPaid)
                        }
                    }
                    .catch { error -> logStreamError(error, OperationType.LIST, path, userId) }
            )
        }

    fun observeDebts(userId: String): Flow<List<DebtRecord>> =
        if (userId.isBlank()) localStore.debtsFlow
        else flow {
            val path = "users/$userId/debts"
            emitAll(
                userDoc(userId).collection("debts").snapshots()
                    .map { snap -> snap.toObjects(DebtRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    .catch { error -> logStreamError(error, OperationType.LIST, path, userId) }
            )
        }

    fun observeReminders(userId: String): Flow<List<ReminderItem>> =
        if (userId.isBlank()) localStore.remindersFlow
        else flow {
            val path = "users/$userId/reminders"
            emitAll(
                userDoc(userId).collection("reminders").snapshots()
                    .map { snap -> snap.toObjects(ReminderItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    .catch { error -> logStreamError(error, OperationType.LIST, path, userId) }
            )
        }

    fun observeSalaryHistory(userId: String): Flow<List<SalaryHistoryEntry>> =
        if (userId.isBlank()) localStore.salaryHistoryFlow
        else flow {
            val path = "users/$userId/salaryHistory"
            emitAll(
                userDoc(userId).collection("salaryHistory").snapshots()
                    .map { snap -> snap.toObjects(SalaryHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    .catch { error -> logStreamError(error, OperationType.LIST, path, userId) }
            )
        }

    fun observeFamilyMembers(userId: String): Flow<List<FamilyMember>> =
        if (userId.isBlank()) localStore.familyMembersFlow
        else flow {
            val path = "users/$userId/familyMembers"
            emitAll(
                userDoc(userId).collection("familyMembers").snapshots()
                    .map { snap -> snap.toObjects(FamilyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    .catch { error -> logStreamError(error, OperationType.LIST, path, userId) }
            )
        }

    fun observeCloudPrefsJson(userId: String): Flow<String?> =
        if (userId.isBlank()) flow { emit(null) }
        else flow {
            val path = "users/$userId/appPrefs/default"
            emitAll(
                userDoc(userId).collection("appPrefs").document("default").snapshots()
                    .map { snap -> if (snap.exists()) snap.getString("payloadJson") else null }
                    .catch { error -> logStreamError(error, OperationType.GET, path, userId) }
            )
        }

    suspend fun fetchCloudPrefsJson(userId: String): Result<String?> {
        if (userId.isBlank()) return Result.success(null)
        val path = "users/$userId/appPrefs/default"
        return try {
            val snap = userDoc(userId).collection("appPrefs").document("default").get().await()
            Result.success(if (snap.exists()) snap.getString("payloadJson") else null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveCloudPrefsJson(userId: String, payloadJson: String): Result<Unit> {
        if (userId.isBlank()) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google ile giriş yapmalısınız."))
        if (uid != userId) return Result.failure(IllegalStateException("Oturum kullanıcısı uyuşmuyor."))
        if (payloadJson.length < 2 || payloadJson.length > 500_000) {
            return Result.failure(IllegalArgumentException("Tercih verisi boyut sınırı dışında."))
        }
        val path = "users/$uid/appPrefs/default"
        val docRef = userDoc(uid).collection("appPrefs").document("default")
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "schemaVersion" to 1,
                        "payloadJson" to payloadJson,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "schemaVersion" to 1,
                        "payloadJson" to payloadJson,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    suspend fun ensureUserProfile(displayName: String, email: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return localStore.ensureProfile(displayName, email)
        val path = "users/$uid"
        return try {
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.take(120).ifBlank { "Kullanıcı" },
                    "email" to email.take(160),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(profile: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return localStore.updateProfile(profile)
        val path = "users/$uid"
        return try {
            ensureUserProfile(profile.displayName, profile.email).getOrThrow()
            val payload = mapOf<String, Any?>(
                "displayName" to profile.displayName.take(120).ifBlank { "Kullanıcı" },
                "email" to profile.email.take(160),
                "workplace" to profile.workplace?.take(120)?.takeIf { it.isNotBlank() },
                "jobTitle" to profile.jobTitle?.take(120)?.takeIf { it.isNotBlank() },
                "hireDateEpoch" to profile.hireDateEpoch,
                "currentSalary" to profile.currentSalary?.safeNonNeg(),
                "salaryCurrency" to profile.salaryCurrency?.take(12)?.takeIf { it.isNotBlank() },
                "salaryPayDay" to profile.salaryPayDay?.coerceIn(1, 31),
                "salaryPayHour" to profile.salaryPayHour?.coerceIn(0, 23),
                "salaryPayMinute" to profile.salaryPayMinute?.coerceIn(0, 59),
                "salaryPaidNextMonth" to profile.salaryPaidNextMonth,
                "salaryAccountId" to profile.salaryAccountId?.take(128)?.takeIf { it.isNotBlank() },
                "raiseMonth" to profile.raiseMonth?.coerceIn(1, 12),
                "raiseDay" to profile.raiseDay?.coerceIn(1, 31),
                "autoTransferTargetId" to profile.autoTransferTargetId?.take(128)?.takeIf { it.isNotBlank() },
                "autoTransferAmount" to profile.autoTransferAmount?.safeNonNeg(),
                "careerLocked" to profile.careerLocked,
                "updatedAt" to FieldValue.serverTimestamp()
            ).mapValues { it.value ?: FieldValue.delete() }
            userDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAccount(account: BankAccount): Result<String> {
        val uid = auth.currentUser?.uid ?: return localStore.saveAccount(account)
        var path = "users/$uid/accounts"
        return try {
            val col = userDoc(uid).collection("accounts")
            val docRef = if (account.id.isBlank()) col.document() else col.document(account.id)
            path = docRef.path
            val baseMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "bankName" to account.bankName.trim().take(80).ifBlank { "Banka" },
                "accountName" to account.accountName.trim().take(80).ifBlank { "Hesap" },
                "accountType" to account.accountType,
                "currency" to account.currency.take(16).ifBlank { "TRY" },
                "balance" to account.balance.safeFinite(),
                "flexLimit" to account.flexLimit.safeNonNeg(),
                "flexDebt" to account.flexDebt.safeNonNeg(),
                "flexStatementDay" to account.flexStatementDay?.coerceIn(0, 31),
                "creditLimit" to account.creditLimit.safeNonNeg(),
                "currentDebt" to account.currentDebt.safeNonNeg(),
                "last4Digits" to account.last4Digits?.take(4)?.takeIf { it.isNotBlank() },
                "statementDay" to account.statementDay?.coerceIn(0, 31),
                "dueDay" to account.dueDay?.coerceIn(0, 31),
                "interestRate" to account.interestRate?.safeNonNeg(),
                "termDays" to account.termDays?.coerceIn(0, 36500),
                "maturityDateEpoch" to account.maturityDateEpoch?.coerceAtLeast(0L),
                "entryRate" to account.entryRate?.safeNonNeg(),
                "salaryAccount" to account.salaryAccount,
                "sortOrder" to account.sortOrder,
                "requireAuthToView" to account.requireAuthToView,
                "disabled" to account.disabled,
                "archived" to account.archived,
                "deleted" to account.deleted,
                "archivedAtEpoch" to account.archivedAtEpoch,
                "deletedAtEpoch" to account.deletedAtEpoch,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (account.id.isBlank()) {
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                val clean = baseMap.filterValues { it != null } as Map<String, Any>
                docRef.set(clean).await()
            } else {
                baseMap.remove("userId")
                val updateMap = baseMap.mapValues { it.value ?: FieldValue.delete() }
                docRef.update(updateMap).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTransaction(tx: FinanceTransaction): Result<String> {
        val uid = auth.currentUser?.uid ?: return localStore.saveTransaction(tx)
        var path = "users/$uid/transactions"
        return try {
            val col = userDoc(uid).collection("transactions")
            val docRef = if (tx.id.isBlank()) col.document() else col.document(tx.id)
            path = docRef.path
            val baseMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "kind" to tx.kind,
                "regular" to tx.regular,
                "title" to tx.title.trim().take(120).ifBlank { tx.category.ifBlank { "İşlem" } },
                "category" to tx.category.trim().take(60).ifBlank { "Diğer" },
                "amount" to tx.amount.safeNonNeg(),
                "currency" to tx.currency.take(16).ifBlank { "TRY" },
                "amountTry" to tx.amountTry.safeNonNeg(),
                "vatRate" to tx.vatRate.safePercent(),
                "vatAmount" to tx.vatAmount.safeNonNeg(),
                "accountId" to tx.accountId?.take(128)?.takeIf { it.isNotBlank() },
                "targetAccountId" to tx.targetAccountId?.take(128)?.takeIf { it.isNotBlank() },
                "cardLast4" to tx.cardLast4?.take(4)?.takeIf { it.isNotBlank() },
                "familyMember" to tx.familyMember?.take(80)?.takeIf { it.isNotBlank() },
                "recipient" to tx.recipient?.take(80)?.takeIf { it.isNotBlank() },
                "invoiceNo" to tx.invoiceNo?.take(64)?.takeIf { it.isNotBlank() },
                "invoiceTime" to tx.invoiceTime?.take(16)?.takeIf { it.isNotBlank() },
                "contractNo" to tx.contractNo?.take(64)?.takeIf { it.isNotBlank() },
                "installationNo" to tx.installationNo?.take(64)?.takeIf { it.isNotBlank() },
                "utilityProvider" to tx.utilityProvider?.take(80)?.takeIf { it.isNotBlank() },
                "consumptionAmount" to tx.consumptionAmount?.safeNonNeg(),
                "consumptionUnit" to tx.consumptionUnit?.take(16)?.takeIf { it.isNotBlank() },
                "readingDays" to tx.readingDays?.coerceIn(0, 366),
                "tenantName" to tx.tenantName?.take(100)?.takeIf { it.isNotBlank() },
                "rentRaiseMonth" to tx.rentRaiseMonth?.coerceIn(1, 12),
                "rentRaiseDay" to tx.rentRaiseDay?.coerceIn(1, 31),
                "lastRaiseAppliedYear" to tx.lastRaiseAppliedYear?.coerceIn(2000, 2100),
                "receiptHash" to tx.receiptHash?.take(128)?.takeIf { it.isNotBlank() },
                "invoiceDateEpoch" to tx.invoiceDateEpoch?.coerceAtLeast(0L),
                "recordDateEpoch" to tx.recordDateEpoch?.coerceAtLeast(0L),
                "paymentDateEpoch" to tx.paymentDateEpoch.coerceAtLeast(0L),
                "dueDay" to tx.dueDay?.coerceIn(0, 31),
                "reminderEpoch" to tx.reminderEpoch?.coerceAtLeast(0L),
                "sortOrder" to tx.sortOrder,
                "variableBill" to tx.variableBill,
                "autoPay" to tx.autoPay,
                "isPaid" to tx.isPaid,
                "contractEnded" to tx.contractEnded,
                "contractEndedAtEpoch" to tx.contractEndedAtEpoch?.coerceAtLeast(0L),
                "notes" to tx.notes?.take(300)?.takeIf { it.isNotBlank() },
                "lineItemsJson" to tx.lineItemsJson?.take(24000)?.takeIf { it.isNotBlank() },
                "hidden" to tx.hidden,
                "archived" to tx.archived,
                "deleted" to tx.deleted,
                "archivedAtEpoch" to tx.archivedAtEpoch,
                "deletedAtEpoch" to tx.deletedAtEpoch,
                "aiFlagged" to tx.aiFlagged,
                "aiSuggestion" to tx.aiSuggestion?.take(300)?.takeIf { it.isNotBlank() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (tx.id.isBlank()) {
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseMap.filterValues { it != null } as Map<String, Any>).await()
            } else {
                val existingSnap = docRef.get().await()
                if (!existingSnap.exists()) {
                    baseMap["createdAt"] = FieldValue.serverTimestamp()
                    docRef.set(baseMap.filterValues { it != null } as Map<String, Any>).await()
                } else {
                    baseMap.remove("userId")
                    val updateMap = baseMap.mapValues { it.value ?: FieldValue.delete() }
                    docRef.update(updateMap).await()
                }
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun patchTransactionFlags(
        txId: String,
        hidden: Boolean? = null,
        archived: Boolean? = null,
        deleted: Boolean? = null,
        aiFlagged: Boolean? = null,
        amount: Double? = null,
        amountTry: Double? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return localStore.patchTransactionFlags(
            txId = txId,
            hidden = hidden,
            archived = archived,
            deleted = deleted,
            aiFlagged = aiFlagged,
            amount = amount,
            amountTry = amountTry
        )
        var path = "users/$uid/transactions/$txId"
        return try {
            require(txId.isNotBlank())
            val docRef = userDoc(uid).collection("transactions").document(txId)
            path = docRef.path
            val patch = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            hidden?.let { patch["hidden"] = it }
            archived?.let {
                patch["archived"] = it
                patch["archivedAtEpoch"] = if (it) System.currentTimeMillis() else FieldValue.delete()
            }
            deleted?.let {
                patch["deleted"] = it
                patch["deletedAtEpoch"] = if (it) System.currentTimeMillis() else FieldValue.delete()
            }
            aiFlagged?.let { patch["aiFlagged"] = it }
            amount?.let { patch["amount"] = it.safeNonNeg() }
            amountTry?.let { patch["amountTry"] = it.safeNonNeg() }
            docRef.update(patch).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTransactionSortOrders(orderedIds: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return localStore.updateTransactionSortOrders(orderedIds)
        return try {
            val base = orderedIds.size.toLong()
            orderedIds.chunked(400).forEachIndexed { chunkIdx, chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { idx, id ->
                    val globalIdx = chunkIdx * 400 + idx
                    val ref = userDoc(uid).collection("transactions").document(id)
                    batch.update(ref, mapOf("sortOrder" to (base - globalIdx), "updatedAt" to FieldValue.serverTimestamp()))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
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
    ): Result<Unit> {
        val cleanIds = txIds.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return localStore.updateGroupInstruction(
            txIds = cleanIds,
            accountId = accountId,
            cardLast4 = cardLast4,
            autoPay = autoPay,
            dueDay = dueDay,
            contractNo = contractNo,
            installationNo = installationNo,
            tenantName = tenantName,
            rentRaiseDay = rentRaiseDay,
            rentRaiseMonth = rentRaiseMonth,
            markRegular = markRegular
        )
        return try {
            cleanIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    val ref = userDoc(uid).collection("transactions").document(id)
                    val patch = mutableMapOf<String, Any>(
                        "autoPay" to autoPay,
                        "accountId" to (accountId?.take(128)?.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
                        "cardLast4" to (cardLast4?.take(4)?.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
                        "dueDay" to (dueDay?.coerceIn(1, 31) ?: FieldValue.delete()),
                        "contractNo" to (contractNo?.trim()?.take(60)?.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
                        "installationNo" to (installationNo?.trim()?.take(60)?.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
                        "tenantName" to (tenantName?.trim()?.take(80)?.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
                        "rentRaiseDay" to (rentRaiseDay?.coerceIn(1, 31) ?: FieldValue.delete()),
                        "rentRaiseMonth" to (rentRaiseMonth?.coerceIn(1, 12) ?: FieldValue.delete()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (markRegular) {
                        patch["regular"] = true
                    }
                    batch.update(ref, patch)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteTransactionPermanently(txId: String): Result<Unit> =
        if (auth.currentUser == null) localStore.deleteTransactionPermanently(txId)
        else deleteDoc("transactions", txId)

    suspend fun saveDebt(debt: DebtRecord): Result<String> {
        val uid = auth.currentUser?.uid ?: return localStore.saveDebt(debt)
        var path = "users/$uid/debts"
        return try {
            val col = userDoc(uid).collection("debts")
            val docRef = if (debt.id.isBlank()) col.document() else col.document(debt.id)
            path = docRef.path
            val baseMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "direction" to debt.direction,
                "regular" to debt.regular,
                "title" to debt.title.trim().take(120).ifBlank { debt.personOrBank.ifBlank { "Borç" } },
                "personOrBank" to debt.personOrBank.trim().take(100).ifBlank { "Kişi/Kurum" },
                "contactPhone" to debt.contactPhone?.take(32)?.takeIf { it.isNotBlank() },
                "currency" to debt.currency.take(16).ifBlank { "TRY" },
                "originalAmount" to debt.originalAmount.safeNonNeg(),
                "remainingAmount" to debt.remainingAmount.safeNonNeg(),
                "rateAtBorrowDate" to debt.rateAtBorrowDate.safeRate(),
                "borrowDateEpoch" to debt.borrowDateEpoch.coerceAtLeast(0L),
                "dueDateEpoch" to debt.dueDateEpoch?.coerceAtLeast(0L),
                "finalDueDateEpoch" to debt.finalDueDateEpoch?.coerceAtLeast(0L),
                "reminderDaysBefore" to debt.reminderDaysBefore?.coerceIn(0, 30),
                "notificationEnabled" to debt.notificationEnabled,
                "interestRate" to debt.interestRate?.safeNonNeg(),
                "deductionFee" to debt.deductionFee?.safeNonNeg(),
                "totalRepayment" to debt.totalRepayment?.safeNonNeg(),
                "savingsGoalTry" to debt.savingsGoalTry?.safeNonNeg(),
                "installmentCount" to debt.installmentCount?.coerceIn(0, 1200),
                "paidInstallments" to debt.paidInstallments?.coerceIn(0, 1200),
                "installmentAmount" to debt.installmentAmount?.safeNonNeg(),
                "autoPayAccountId" to debt.autoPayAccountId?.take(128)?.takeIf { it.isNotBlank() },
                "familyMember" to debt.familyMember?.take(80)?.takeIf { it.isNotBlank() },
                "notes" to debt.notes?.take(300)?.takeIf { it.isNotBlank() },
                "sortOrder" to debt.sortOrder,
                "hidden" to debt.hidden,
                "archived" to debt.archived,
                "deleted" to debt.deleted,
                "archivedAtEpoch" to debt.archivedAtEpoch,
                "deletedAtEpoch" to debt.deletedAtEpoch,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (debt.id.isBlank()) {
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseMap.filterValues { it != null } as Map<String, Any>).await()
            } else {
                baseMap.remove("userId")
                val updateMap = baseMap.mapValues { it.value ?: FieldValue.delete() }
                docRef.update(updateMap).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun patchDebtFlags(
        debtId: String,
        hidden: Boolean? = null,
        archived: Boolean? = null,
        deleted: Boolean? = null,
        remainingAmount: Double? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return localStore.patchDebtFlags(
            debtId = debtId,
            hidden = hidden,
            archived = archived,
            deleted = deleted,
            remainingAmount = remainingAmount
        )
        var path = "users/$uid/debts/$debtId"
        return try {
            require(debtId.isNotBlank())
            val docRef = userDoc(uid).collection("debts").document(debtId)
            path = docRef.path
            val patch = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            hidden?.let { patch["hidden"] = it }
            archived?.let {
                patch["archived"] = it
                patch["archivedAtEpoch"] = if (it) System.currentTimeMillis() else FieldValue.delete()
            }
            deleted?.let {
                patch["deleted"] = it
                patch["deletedAtEpoch"] = if (it) System.currentTimeMillis() else FieldValue.delete()
            }
            remainingAmount?.let { patch["remainingAmount"] = it.safeNonNeg() }
            docRef.update(patch).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDebtSortOrders(orderedIds: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return localStore.updateDebtSortOrders(orderedIds)
        return try {
            val base = orderedIds.size.toLong()
            orderedIds.chunked(400).forEachIndexed { chunkIdx, chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { idx, id ->
                    val globalIdx = chunkIdx * 400 + idx
                    val ref = userDoc(uid).collection("debts").document(id)
                    batch.update(ref, mapOf("sortOrder" to (base - globalIdx), "updatedAt" to FieldValue.serverTimestamp()))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDebtPermanently(debtId: String): Result<Unit> =
        if (auth.currentUser == null) localStore.deleteDebtPermanently(debtId)
        else deleteDoc("debts", debtId)

    suspend fun patchAccountFlags(
        accountId: String,
        archived: Boolean? = null,
        deleted: Boolean? = null,
        disabled: Boolean? = null,
        requireAuthToView: Boolean? = null,
        balance: Double? = null,
        flexDebt: Double? = null,
        currentDebt: Double? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return localStore.patchAccountFlags(
            accountId = accountId,
            archived = archived,
            deleted = deleted,
            disabled = disabled,
            requireAuthToView = requireAuthToView,
            balance = balance,
            flexDebt = flexDebt,
            currentDebt = currentDebt
        )
        var path = "users/$uid/accounts/$accountId"
        return try {
            require(accountId.isNotBlank())
            val docRef = userDoc(uid).collection("accounts").document(accountId)
            path = docRef.path
            val patch = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            archived?.let {
                patch["archived"] = it
                patch["archivedAtEpoch"] = if (it) System.currentTimeMillis() else FieldValue.delete()
            }
            deleted?.let {
                patch["deleted"] = it
                patch["deletedAtEpoch"] = if (it) System.currentTimeMillis() else FieldValue.delete()
            }
            disabled?.let { patch["disabled"] = it }
            requireAuthToView?.let { patch["requireAuthToView"] = it }
            balance?.let { patch["balance"] = it.safeFinite() }
            flexDebt?.let { patch["flexDebt"] = it.safeNonNeg() }
            currentDebt?.let { patch["currentDebt"] = it.safeNonNeg() }
            docRef.update(patch).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAccountSortOrders(orderedIds: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return localStore.updateAccountSortOrders(orderedIds)
        return try {
            val base = orderedIds.size.toLong()
            orderedIds.chunked(400).forEachIndexed { chunkIdx, chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { idx, id ->
                    val globalIdx = chunkIdx * 400 + idx
                    val ref = userDoc(uid).collection("accounts").document(id)
                    batch.update(ref, mapOf("sortOrder" to (base - globalIdx), "updatedAt" to FieldValue.serverTimestamp()))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAccountPermanently(accountId: String): Result<Unit> =
        if (auth.currentUser == null) localStore.deleteAccountPermanently(accountId)
        else deleteDoc("accounts", accountId)

    suspend fun saveReminder(reminder: ReminderItem): Result<String> {
        val uid = auth.currentUser?.uid ?: return localStore.saveReminder(reminder)
        var path = "users/$uid/reminders"
        return try {
            val col = userDoc(uid).collection("reminders")
            val docRef = if (reminder.id.isBlank()) col.document() else col.document(reminder.id)
            path = docRef.path
            val baseMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to reminder.title.trim().take(140).ifBlank { "Hatırlatıcı" },
                "message" to reminder.message.trim().take(400).ifBlank { "Ödeme zamanı" },
                "reminderType" to reminder.reminderType,
                "relatedId" to reminder.relatedId?.take(128)?.takeIf { it.isNotBlank() },
                "amount" to reminder.amount?.safeNonNeg(),
                "currency" to reminder.currency?.take(16)?.takeIf { it.isNotBlank() },
                "dueDateEpoch" to reminder.dueDateEpoch.coerceAtLeast(0L),
                "read" to reminder.read,
                "resolved" to reminder.resolved,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (reminder.id.isBlank()) {
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseMap.filterValues { it != null } as Map<String, Any>).await()
            } else {
                baseMap.remove("userId")
                val updateMap = baseMap.mapValues { it.value ?: FieldValue.delete() }
                docRef.update(updateMap).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun dismissReminderToHistory(reminderId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return localStore.dismissReminderToHistory(reminderId)
        var path = "users/$uid/reminders/$reminderId"
        return try {
            val docRef = userDoc(uid).collection("reminders").document(reminderId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveReminder(reminderId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return localStore.resolveReminder(reminderId)
        var path = "users/$uid/reminders/$reminderId"
        return try {
            val docRef = userDoc(uid).collection("reminders").document(reminderId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "read" to true,
                    "resolved" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun restoreReminderFromHistory(reminderId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return localStore.restoreReminderFromHistory(reminderId)
        var path = "users/$uid/reminders/$reminderId"
        return try {
            val docRef = userDoc(uid).collection("reminders").document(reminderId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "read" to false,
                    "resolved" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addSalaryHistory(entry: SalaryHistoryEntry): Result<Unit> =
        saveSalaryHistory(entry).map { Unit }

    suspend fun saveSalaryHistory(entry: SalaryHistoryEntry): Result<String> {
        val uid = auth.currentUser?.uid ?: return localStore.saveSalaryHistory(entry)
        var path = "users/$uid/salaryHistory"
        return try {
            val col = userDoc(uid).collection("salaryHistory")
            val docRef = if (entry.id.isBlank()) col.document() else col.document(entry.id)
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "periodLabel" to entry.periodLabel.take(80).ifBlank { "Maaş" },
                "amountTry" to entry.amountTry.safeNonNeg(),
                "usdRate" to entry.usdRate.safeRate(0.01),
                "amountUsd" to entry.amountUsd.safeNonNeg(),
                "raisePercentTry" to entry.raisePercentTry.safeFinite(),
                "raisePercentUsd" to entry.raisePercentUsd.safeFinite(),
                "effectiveDateEpoch" to entry.effectiveDateEpoch.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (entry.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                payload.remove("userId")
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSalaryHistory(entryId: String): Result<Unit> =
        if (auth.currentUser == null) localStore.deleteSalaryHistory(entryId)
        else deleteDoc("salaryHistory", entryId)

    suspend fun restoreAllFromTrash(): Result<Int> {
        val uid = auth.currentUser?.uid ?: return localStore.restoreAllFromTrash()
        return try {
            var count = 0
            listOf("transactions", "debts", "accounts").forEach { colName ->
                val snap = userDoc(uid).collection(colName).whereEqualTo("deleted", true).get().await()
                snap.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc ->
                        batch.update(
                            doc.reference,
                            mapOf(
                                "deleted" to false,
                                "deletedAtEpoch" to FieldValue.delete(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        count++
                    }
                    batch.commit().await()
                }
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreAllFromArchive(): Result<Int> {
        val uid = auth.currentUser?.uid ?: return localStore.restoreAllFromArchive()
        return try {
            var count = 0
            listOf("transactions", "debts", "accounts").forEach { colName ->
                val snap = userDoc(uid).collection(colName).whereEqualTo("archived", true).get().await()
                snap.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc ->
                        batch.update(
                            doc.reference,
                            mapOf(
                                "archived" to false,
                                "archivedAtEpoch" to FieldValue.delete(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        count++
                    }
                    batch.commit().await()
                }
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addFamilyMember(name: String, relation: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return localStore.addFamilyMember(name, relation)
        var path = "users/$uid/familyMembers"
        return try {
            val docRef = userDoc(uid).collection("familyMembers").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to name.trim().take(60).ifBlank { "Aile Üyesi" },
                "relation" to relation.trim().take(40).ifBlank { "Aile" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFamilyMember(memberId: String): Result<Unit> =
        if (auth.currentUser == null) localStore.deleteFamilyMember(memberId)
        else deleteDoc("familyMembers", memberId)

    private suspend fun deleteDoc(collection: String, docId: String): Result<Unit> {
        var path = "users/unknown/$collection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            val docRef = userDoc(uid).collection(collection).document(docId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(displayName: String, email: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return localStore.deleteAllUserData(displayName, email)
        return try {
            val subcollections = listOf("accounts", "transactions", "debts", "reminders", "salaryHistory", "familyMembers", "appPrefs")
            for (sub in subcollections) {
                val snap = userDoc(uid).collection(sub).get().await()
                val chunks = snap.documents.chunked(400)
                for (chunk in chunks) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            userDoc(uid).delete().await()
            ensureUserProfile(displayName, email)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun exportBackupJson(): Result<String> {
        val uid = auth.currentUser?.uid ?: return localStore.exportBackupJson()
        return try {
            val profile = userDoc(uid).get().await().toObject(UserProfile::class.java)
            val accounts = userDoc(uid).collection("accounts").get().await().toObjects(BankAccount::class.java)
            val transactions = userDoc(uid).collection("transactions").get().await().toObjects(FinanceTransaction::class.java)
            val debts = userDoc(uid).collection("debts").get().await().toObjects(DebtRecord::class.java)
            val reminders = userDoc(uid).collection("reminders").get().await().toObjects(ReminderItem::class.java)
            val salaryHistory = userDoc(uid).collection("salaryHistory").get().await().toObjects(SalaryHistoryEntry::class.java)
            val familyMembers = userDoc(uid).collection("familyMembers").get().await().toObjects(FamilyMember::class.java)

            val root = JSONObject().apply {
                put("version", 1)
                put("exportedAtEpoch", System.currentTimeMillis())
                profile?.let { p ->
                    put("profile", JSONObject().apply {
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
                    accounts.forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id)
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
                    transactions.forEach { t ->
                        put(JSONObject().apply {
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
                    debts.forEach { d ->
                        put(JSONObject().apply {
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
                    reminders.forEach { r ->
                        put(JSONObject().apply {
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
                    salaryHistory.forEach { s ->
                        put(JSONObject().apply {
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
                    familyMembers.forEach { f ->
                        put(JSONObject().apply {
                            put("name", f.name)
                            put("relation", f.relation)
                        })
                    }
                })
            }
            Result.success(root.toString())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreBackupJson(jsonStr: String, displayName: String, email: String): Result<Int> {
        val uid = auth.currentUser?.uid ?: return localStore.restoreBackupJson(jsonStr, displayName, email)
        return try {
            val root = JSONObject(jsonStr)
            if (!root.has("version")) {
                return Result.failure(IllegalArgumentException("Geçersiz yedek dosyası biçimi."))
            }
            val scopeKey = root.optString("scope", "ALL")
            val isFullRestore = scopeKey.isBlank() || scopeKey == "ALL"
            if (isFullRestore) {
                deleteAllUserData(displayName, email).getOrThrow()
            }

            var restoredCount = 0
            val accountIdMap = mutableMapOf<String, String>()

            fun JSONObject.optStrOrNull(key: String): String? =
                if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotBlank() } else null

            fun JSONObject.optIntOrNull(key: String): Int? =
                if (has(key) && !isNull(key)) optInt(key) else null

            fun JSONObject.optDoubleOrNull(key: String): Double? =
                if (has(key) && !isNull(key)) optDouble(key).takeIf { it.isFinite() } else null

            fun JSONObject.optLongOrNull(key: String): Long? =
                if (has(key) && !isNull(key)) optLong(key) else null

            val accountsArr = root.optJSONArray("accounts") ?: JSONArray()
            for (i in 0 until accountsArr.length()) {
                val o = accountsArr.getJSONObject(i)
                val oldId = o.optString("id")
                val newId = saveAccount(
                    BankAccount(
                        userId = uid,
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
                ).getOrThrow()
                if (oldId.isNotBlank()) accountIdMap[oldId] = newId
                restoredCount++
            }

            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            for (i in 0 until txArr.length()) {
                val o = txArr.getJSONObject(i)
                val mappedAccId = o.optStrOrNull("accountId")?.let { accountIdMap[it] ?: it }
                val mappedTargetId = o.optStrOrNull("targetAccountId")?.let { accountIdMap[it] ?: it }
                saveTransaction(
                    FinanceTransaction(
                        userId = uid,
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
                ).getOrThrow()
                restoredCount++
            }

            val debtsArr = root.optJSONArray("debts") ?: JSONArray()
            for (i in 0 until debtsArr.length()) {
                val o = debtsArr.getJSONObject(i)
                val mappedAutoPay = o.optStrOrNull("autoPayAccountId")?.let { accountIdMap[it] ?: it }
                saveDebt(
                    DebtRecord(
                        userId = uid,
                        direction = o.optString("direction", "BORROWED"),
                        regular = o.optBoolean("regular", false),
                        title = o.optString("title", "Borç"),
                        personOrBank = o.optString("personOrBank", "Kişi/Kurum"),
                        contactPhone = o.optStrOrNull("contactPhone"),
                        currency = o.optString("currency", "TRY"),
                        originalAmount = o.optDouble("originalAmount", 0.0),
                        remainingAmount = o.optDouble("remainingAmount", 0.0),
                        rateAtBorrowDate = o.optDouble("rateAtBorrowDate", 1.0).safeRate(),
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
                ).getOrThrow()
                restoredCount++
            }

            val remArr = root.optJSONArray("reminders") ?: JSONArray()
            for (i in 0 until remArr.length()) {
                val o = remArr.getJSONObject(i)
                val mappedRel = o.optStrOrNull("relatedId")?.let { accountIdMap[it] ?: it }
                saveReminder(
                    ReminderItem(
                        userId = uid,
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
                ).getOrThrow()
                restoredCount++
            }

            val salArr = root.optJSONArray("salaryHistory") ?: JSONArray()
            for (i in 0 until salArr.length()) {
                val o = salArr.getJSONObject(i)
                addSalaryHistory(
                    SalaryHistoryEntry(
                        userId = uid,
                        periodLabel = o.optString("periodLabel", "Maaş"),
                        entryType = o.optString("entryType", "SALARY"),
                        amountTry = o.optDouble("amountTry", 0.0),
                        usdRate = o.optDouble("usdRate", 35.0).coerceAtLeast(0.01),
                        amountUsd = o.optDouble("amountUsd", 0.0),
                        raisePercentTry = o.optDouble("raisePercentTry", 0.0),
                        raisePercentUsd = o.optDouble("raisePercentUsd", 0.0),
                        effectiveDateEpoch = o.optLong("effectiveDateEpoch", System.currentTimeMillis())
                    )
                ).getOrThrow()
                restoredCount++
            }

            val famArr = root.optJSONArray("familyMembers") ?: JSONArray()
            for (i in 0 until famArr.length()) {
                val o = famArr.getJSONObject(i)
                addFamilyMember(
                    name = o.optString("name", "Aile Üyesi"),
                    relation = o.optString("relation", "Aile")
                ).getOrThrow()
                restoredCount++
            }

            root.optJSONObject("profile")?.let { p ->
                updateUserProfile(
                    UserProfile(
                        userId = uid,
                        displayName = displayName,
                        email = email,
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
                )
            }

            Result.success(restoredCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun seedSampleData(
        displayName: String,
        email: String,
        gramGoldRate: Double,
        ceyrekGoldRate: Double,
        usdRate: Double
    ): Result<Int> {
        val uid = auth.currentUser?.uid ?: "local"
        return try {
            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L
            var createdCount = 0

            val salaryAccId = saveAccount(
                BankAccount(
                    userId = uid,
                    bankName = "Garanti BBVA",
                    accountName = "Maaş Vadesiz Hesap",
                    accountType = "VADESIZ",
                    currency = "TRY",
                    balance = 28450.0,
                    flexLimit = 10000.0,
                    salaryAccount = true
                )
            ).getOrThrow()
            createdCount++

            val cardAccId = saveAccount(
                BankAccount(
                    userId = uid,
                    bankName = "Yapı Kredi",
                    accountName = "World Kredi Kartı",
                    accountType = "KREDI_KARTI",
                    currency = "TRY",
                    creditLimit = 85000.0,
                    currentDebt = 14320.0,
                    last4Digits = "4821",
                    statementDay = 5,
                    dueDay = 15
                )
            ).getOrThrow()
            createdCount++

            val goldAccId = saveAccount(
                BankAccount(
                    userId = uid,
                    bankName = "Ziraat Bankası",
                    accountName = "Gram Altın Birikim",
                    accountType = "DOVIZ_EMTIA",
                    currency = "GRAM_ALTIN",
                    balance = 12.0 * gramGoldRate
                )
            ).getOrThrow()
            createdCount++

            saveAccount(
                BankAccount(
                    userId = uid,
                    bankName = "Enpara",
                    accountName = "Vadeli Mevduat (32 Gün)",
                    accountType = "VADELI",
                    currency = "TRY",
                    balance = 125000.0,
                    interestRate = 46.0,
                    termDays = 32,
                    maturityDateEpoch = now + 18 * dayMs
                )
            ).getOrThrow()
            createdCount++

            val sampleTxs = listOf(
                FinanceTransaction(
                    userId = uid, kind = "INCOME", regular = true,
                    title = "Aylık Net Maaş", category = "Maaş",
                    amount = 62500.0, currency = "TRY", amountTry = 62500.0,
                    accountId = salaryAccId, paymentDateEpoch = now - 6 * dayMs, dueDay = 15
                ),
                FinanceTransaction(
                    userId = uid, kind = "INCOME", regular = false,
                    title = "Proje Danışmanlık Ödemesi", category = "Freelance / Ek İş",
                    amount = 14000.0, currency = "TRY", amountTry = 14000.0,
                    accountId = salaryAccId, paymentDateEpoch = now - 3 * dayMs
                ),
                FinanceTransaction(
                    userId = uid, kind = "EXPENSE", regular = true,
                    title = "Ev Kirası", category = "Kira",
                    amount = 22000.0, currency = "TRY", amountTry = 22000.0,
                    accountId = salaryAccId, paymentDateEpoch = now - 5 * dayMs, dueDay = 1, autoPay = true
                ),
                FinanceTransaction(
                    userId = uid, kind = "EXPENSE", regular = true,
                    title = "Doğalgaz Faturası", category = "Doğalgaz",
                    amount = 1850.0, currency = "TRY", amountTry = 1850.0,
                    vatRate = 20.0, vatAmount = 308.33,
                    accountId = salaryAccId, paymentDateEpoch = now - 4 * dayMs, dueDay = 18, variableBill = true
                ),
                FinanceTransaction(
                    userId = uid, kind = "EXPENSE", regular = true,
                    title = "Fiber İnternet", category = "İnternet",
                    amount = 540.0, currency = "TRY", amountTry = 540.0,
                    vatRate = 20.0, vatAmount = 90.0,
                    accountId = cardAccId, cardLast4 = "4821", paymentDateEpoch = now - 8 * dayMs, dueDay = 12, autoPay = true
                ),
                FinanceTransaction(
                    userId = uid, kind = "EXPENSE", regular = false,
                    title = "Migros Market Alışverişi", category = "Market",
                    amount = 3420.0, currency = "TRY", amountTry = 3420.0,
                    vatRate = 10.0, vatAmount = 310.91,
                    accountId = cardAccId, cardLast4 = "4821", paymentDateEpoch = now - 2 * dayMs
                ),
                FinanceTransaction(
                    userId = uid, kind = "EXPENSE", regular = false,
                    title = "Özel Sağlık Muayene", category = "Sağlık",
                    amount = 2600.0, currency = "TRY", amountTry = 2600.0,
                    vatRate = 10.0, vatAmount = 236.36,
                    accountId = cardAccId, cardLast4 = "4821", familyMember = "Ayşe", paymentDateEpoch = now - dayMs
                ),
                FinanceTransaction(
                    userId = uid, kind = "EXPENSE", regular = false,
                    title = "Akaryakıt & Otopark", category = "Ulaşım",
                    amount = 1950.0, currency = "TRY", amountTry = 1950.0,
                    vatRate = 20.0, vatAmount = 325.0,
                    accountId = cardAccId, cardLast4 = "4821", paymentDateEpoch = now - 3 * dayMs
                )
            )
            sampleTxs.forEach {
                saveTransaction(it).getOrThrow()
                createdCount++
            }

            val sampleDebts = listOf(
                DebtRecord(
                    userId = uid, direction = "BORROWED", regular = false,
                    title = "Düğün Altın Borcu", personOrBank = "Mehmet Yılmaz",
                    currency = "CEYREK_ALTIN", originalAmount = 2.0, remainingAmount = 2.0,
                    rateAtBorrowDate = ceyrekGoldRate * 0.92,
                    borrowDateEpoch = now - 45 * dayMs, dueDateEpoch = now + 20 * dayMs
                ),
                DebtRecord(
                    userId = uid, direction = "BORROWED", regular = false,
                    title = "Kısa Vadeli Döviz Borcu", personOrBank = "Eren Kaya",
                    currency = "USD", originalAmount = 500.0, remainingAmount = 500.0,
                    rateAtBorrowDate = usdRate * 1.09,
                    borrowDateEpoch = now - 35 * dayMs, dueDateEpoch = now + 25 * dayMs
                ),
                DebtRecord(
                    userId = uid, direction = "LENT", regular = false,
                    title = "Kısa Vadeli Alacak", personOrBank = "Burak Demir",
                    currency = "USD", originalAmount = 300.0, remainingAmount = 300.0,
                    rateAtBorrowDate = usdRate * 0.96,
                    borrowDateEpoch = now - 15 * dayMs, dueDateEpoch = now + 10 * dayMs
                ),
                DebtRecord(
                    userId = uid, direction = "LOAN", regular = true,
                    title = "İhtiyaç Kredisi (12 Taksit)", personOrBank = "İş Bankası",
                    currency = "TRY", originalAmount = 120000.0, remainingAmount = 80000.0,
                    rateAtBorrowDate = 1.0, borrowDateEpoch = now - 120 * dayMs,
                    dueDateEpoch = now + 5 * dayMs, interestRate = 3.69,
                    totalRepayment = 154200.0, installmentCount = 12, paidInstallments = 4,
                    installmentAmount = 12850.0, autoPayAccountId = salaryAccId
                )
            )
            sampleDebts.forEach {
                saveDebt(it).getOrThrow()
                createdCount++
            }

            val sampleReminders = listOf(
                ReminderItem(
                    userId = uid,
                    title = "Yapı Kredi *4821 Son Ödeme",
                    message = "World Kredi Kartı ekstrenizin son ödeme günü yaklaşıyor (14.320 ₺).",
                    reminderType = "CARD_DUE",
                    relatedId = cardAccId,
                    amount = 14320.0,
                    currency = "TRY",
                    dueDateEpoch = now + 4 * dayMs
                ),
                ReminderItem(
                    userId = uid,
                    title = "İş Bankası Kredi Taksidi",
                    message = "5. taksit ödemeniz için son 5 gün (12.850 ₺).",
                    reminderType = "PAYMENT",
                    amount = 12850.0,
                    currency = "TRY",
                    dueDateEpoch = now + 5 * dayMs
                )
            )
            sampleReminders.forEach {
                saveReminder(it).getOrThrow()
                createdCount++
            }

            addSalaryHistory(
                SalaryHistoryEntry(
                    userId = uid,
                    periodLabel = "Temmuz 2025",
                    amountTry = 48000.0,
                    usdRate = 40.5,
                    amountUsd = 48000.0 / 40.5,
                    raisePercentTry = 0.0,
                    raisePercentUsd = 0.0,
                    effectiveDateEpoch = now - 180 * dayMs
                )
            )
            addSalaryHistory(
                SalaryHistoryEntry(
                    userId = uid,
                    periodLabel = "Ocak 2026",
                    amountTry = 62500.0,
                    usdRate = usdRate.coerceAtLeast(1.0),
                    amountUsd = 62500.0 / usdRate.coerceAtLeast(1.0),
                    raisePercentTry = 30.2,
                    raisePercentUsd = ((62500.0 / usdRate.coerceAtLeast(1.0)) - (48000.0 / 40.5)) / (48000.0 / 40.5) * 100.0,
                    effectiveDateEpoch = now - 30 * dayMs
                )
            )
            addFamilyMember("Ayşe", "Eş")
            addFamilyMember("Kerem", "Çocuk")

            updateUserProfile(
                UserProfile(
                    userId = uid,
                    displayName = displayName,
                    email = email,
                    workplace = "Teknoloji A.Ş.",
                    jobTitle = "Proje Uzmanı",
                    currentSalary = 62500.0,
                    salaryCurrency = "TRY",
                    salaryPayDay = 5,
                    salaryPayHour = 21,
                    salaryPayMinute = 0,
                    salaryPaidNextMonth = true,
                    salaryAccountId = salaryAccId,
                    raiseMonth = 1,
                    raiseDay = 1,
                    autoTransferTargetId = goldAccId,
                    autoTransferAmount = 7500.0
                )
            )

            Result.success(createdCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncLocalToCloudIfCloudEmpty(displayName: String, email: String): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.success(0)
        if (!localStore.hasAnyData()) return Result.success(0)
        return try {
            val hasAcc = !userDoc(uid).collection("accounts").limit(1).get().await().isEmpty
            val hasTx = !userDoc(uid).collection("transactions").limit(1).get().await().isEmpty
            val hasDebt = !userDoc(uid).collection("debts").limit(1).get().await().isEmpty
            if (hasAcc || hasTx || hasDebt) {
                return Result.success(0)
            }
            val localJson = localStore.exportBackupJson().getOrThrow()
            restoreBackupJson(localJson, displayName, email)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
