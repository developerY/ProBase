package com.zoewave.probase.seaweed.data

import android.content.Context
import com.zoewave.probase.seaweed.database.CreditCardDao
import com.zoewave.probase.seaweed.database.EnvelopeDao
import com.zoewave.probase.seaweed.database.EnvelopeEntity
import com.zoewave.probase.seaweed.model.BudgetTarget
import com.zoewave.probase.seaweed.model.Category
import com.zoewave.probase.seaweed.model.RecurringExpense
import com.zoewave.probase.seaweed.model.Transaction
import com.zoewave.probase.seaweed.model.UserSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class ExportedEnvelopeRecord(
    val envelopeId: String,
    val name: String,
    val limitMinor: Long,
    val spentMinor: Long = 0L,
    val categoryIdsJson: String = "[]",
    val priority: String = "NORMAL",
    val createdAtEpochMs: Long = 0L
)

@Serializable
data class SeaweedLedgerBackup(
    val schemaVersion: Int = 3,
    val exportedAtEpochMs: Long,
    val userSettings: UserSettings,
    val categories: List<Category>,
    val budgetTargets: List<BudgetTarget>,
    val recurringExpenses: List<RecurringExpense>,
    val transactions: List<Transaction>,
    val envelopes: List<ExportedEnvelopeRecord>
)

@Singleton
class SeaweedDataManagementService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val transactionRepository: TransactionRepository,
    private val budgetTargetRepository: BudgetTargetRepository,
    private val recurringExpenseRepository: RecurringExpenseRepository,
    private val categoryRepository: CategoryRepository,
    private val userSettingsRepository: UserSettingsRepository,
    private val envelopeDao: EnvelopeDao,
    private val creditCardDao: CreditCardDao,
    private val clock: Clock
) {
    private val backupJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /**
     * Permanently deletes all local financial tables, Tink-encrypted receipt `.enc` files, and
     * user settings, then re-initializes fresh-install default categories and recurring bill slots.
     */
    suspend fun wipeAllLocalDataAndReseed() = withContext(Dispatchers.IO) {
        transactionRepository.clearAllData()
        budgetTargetRepository.clearAllData()
        recurringExpenseRepository.clearAllData()
        categoryRepository.clearAllData()
        envelopeDao.deleteAllEnvelopes()
        creditCardDao.deleteAllRewards()
        creditCardDao.deleteAllCards()
        userSettingsRepository.clearAllData()
        purgeAllEncryptedEvidenceFiles()

        categoryRepository.initializeDefaultCategories()
        recurringExpenseRepository.initializeDefaultExpenses()
    }

    /**
     * Deletes encrypted `.enc` evidence image files associated with a specific `documentId`
     * (e.g. `doc_1a2b3c4d`), preventing unbounded local file storage growth when scans are
     * cancelled or transactions are deleted.
     */
    suspend fun deleteEvidenceFilesForDocument(documentId: String?) = withContext(Dispatchers.IO) {
        if (documentId.isNullOrBlank()) return@withContext
        val dir = File(context.filesDir, "evidence_images")
        if (!dir.exists()) return@withContext
        dir.listFiles { file ->
            file.isFile && file.name.startsWith("${documentId}_") && file.name.endsWith(".enc")
        }?.forEach { it.delete() }
    }

    private fun purgeAllEncryptedEvidenceFiles() {
        val dir = File(context.filesDir, "evidence_images")
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.delete() }
        }
    }

    suspend fun exportLedgerJson(): String = withContext(Dispatchers.IO) {
        val backup = SeaweedLedgerBackup(
            exportedAtEpochMs = clock.millis(),
            userSettings = userSettingsRepository.getUserSettings().first(),
            categories = categoryRepository.getAllCategories().first(),
            budgetTargets = budgetTargetRepository.getAllBudgets().first(),
            recurringExpenses = recurringExpenseRepository.getAllExpenses().first(),
            transactions = transactionRepository.getAllTransactions().first(),
            envelopes = envelopeDao.observeAllEnvelopes().first().map { entity ->
                ExportedEnvelopeRecord(
                    envelopeId = entity.envelopeId,
                    name = entity.name,
                    limitMinor = entity.limitMinor,
                    spentMinor = entity.spentMinor,
                    categoryIdsJson = entity.categoryIdsJson,
                    priority = entity.priority,
                    createdAtEpochMs = entity.createdAtEpochMs
                )
            }
        )
        backupJson.encodeToString(backup)
    }

    suspend fun exportTransactionsCsv(): String = withContext(Dispatchers.IO) {
        val categoriesMap = categoryRepository.getAllCategories().first().associateBy { it.id }
        val transactions = transactionRepository.getAllTransactions().first().sortedByDescending { it.timestamp }
        buildString {
            appendLine("id,timestamp_epoch_ms,category_id,category_name,amount_cents,type,description")
            for (tx in transactions) {
                val catName = categoriesMap[tx.categoryId]?.name ?: tx.categoryId
                val type = (tx.userOverrideType ?: tx.defaultType).name
                appendLine(
                    listOf(
                        csvEscape(tx.id),
                        tx.timestamp.toString(),
                        csvEscape(tx.categoryId),
                        csvEscape(catName),
                        tx.amountCents.toString(),
                        csvEscape(type),
                        csvEscape(tx.description)
                    ).joinToString(",")
                )
            }
        }
    }

    suspend fun importLedgerJson(rawJson: String) = withContext(Dispatchers.IO) {
        val backup = backupJson.decodeFromString<SeaweedLedgerBackup>(rawJson)
        userSettingsRepository.saveUserSettings(backup.userSettings)
        backup.categories.forEach { categoryRepository.saveCategory(it) }
        backup.budgetTargets.forEach { budgetTargetRepository.saveBudget(it) }
        backup.recurringExpenses.forEach { recurringExpenseRepository.saveExpense(it) }
        backup.transactions.forEach { transactionRepository.addTransaction(it) }
        backup.envelopes.forEach { record ->
            envelopeDao.insertOrUpdate(
                EnvelopeEntity(
                    envelopeId = record.envelopeId,
                    name = record.name,
                    limitMinor = record.limitMinor,
                    spentMinor = record.spentMinor,
                    categoryIdsJson = record.categoryIdsJson,
                    priority = record.priority,
                    createdAtEpochMs = record.createdAtEpochMs
                )
            )
        }
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
