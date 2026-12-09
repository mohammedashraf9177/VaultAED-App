package com.example.data.repository

import com.example.data.ai.CategorizationResult
import com.example.data.ai.SmartCategorizer
import com.example.data.backup.BackupManager
import com.example.data.backup.ParsedBackupData
import com.example.data.local.AccountConfigEntity
import com.example.data.local.CategoryHabitEntity
import com.example.data.local.ClearLedgerDao
import com.example.data.local.DueEntity
import com.example.data.local.DueInstallmentEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyCode
import com.example.data.model.ExchangeRates
import com.example.data.model.TransactionType
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.preferences.AppPreferencesState
import com.example.data.remote.ExchangeRateService
import kotlinx.coroutines.flow.Flow

class ClearLedgerRepository(
    private val dao: ClearLedgerDao,
    private val prefsRepo: AppPreferencesRepository,
    private val exchangeRateService: ExchangeRateService,
    private val smartCategorizer: SmartCategorizer
) {
    val transactions: Flow<List<TransactionEntity>> = dao.observeAllTransactions()
    val savingsGoals: Flow<List<SavingsGoalEntity>> = dao.observeAllSavingsGoals()
    val dues: Flow<List<DueEntity>> = dao.observeAllDues()
    val installments: Flow<List<DueInstallmentEntity>> = dao.observeAllInstallments()
    val habits: Flow<List<CategoryHabitEntity>> = dao.observeAllHabits()
    val accountConfig: Flow<AccountConfigEntity?> = dao.observeAccountConfig()
    val preferences: Flow<AppPreferencesState> = prefsRepo.preferencesFlow

    // Preferences & Currency
    suspend fun setSelectedCurrency(currency: CurrencyCode) =
        prefsRepo.setSelectedCurrency(currency)

    suspend fun setPrivacyHidden(hidden: Boolean) =
        prefsRepo.setPrivacyHidden(hidden)

    suspend fun saveManualRates(aedToInr: Double, aedToUsd: Double) {
        prefsRepo.updateExchangeRates(
            aedToInr = aedToInr,
            aedToUsd = aedToUsd,
            updatedAtMillis = System.currentTimeMillis(),
            isLiveOnline = false
        )
    }

    suspend fun refreshLiveRates(): Result<ExchangeRates> {
        val result = exchangeRateService.fetchLiveRates()
        return result.map { payload ->
            prefsRepo.updateExchangeRates(
                aedToInr = payload.aedToInr,
                aedToUsd = payload.aedToUsd,
                updatedAtMillis = payload.fetchedAtMillis,
                isLiveOnline = true
            )
            ExchangeRates(
                aedToInr = payload.aedToInr,
                aedToUsd = payload.aedToUsd,
                updatedAtMillis = payload.fetchedAtMillis,
                isLiveOnline = true
            )
        }
    }

    // Transactions & Habit Learning
    suspend fun addTransaction(entity: TransactionEntity): Long {
        val id = dao.insertTransaction(entity)
        learnHabitFromNote(entity.note, entity.category, TransactionType.fromName(entity.type))
        return id
    }

    suspend fun updateTransaction(entity: TransactionEntity) {
        dao.updateTransaction(entity)
        learnHabitFromNote(entity.note, entity.category, TransactionType.fromName(entity.type))
    }

    suspend fun deleteTransaction(id: Long) = dao.deleteTransactionById(id)

    suspend fun learnHabitFromNote(rawNote: String, category: String, type: TransactionType) {
        if (type != TransactionType.EXPENSE && type != TransactionType.INCOME) return
        val normalized = smartCategorizer.normalizeNote(rawNote)
        if (normalized.length < 2) return
        val existing = dao.getHabitByNote(normalized)
        val count = if (existing != null && existing.category == category) existing.usageCount + 1 else 1
        dao.upsertHabit(
            CategoryHabitEntity(
                normalizedNote = normalized,
                category = category,
                transactionType = type.name,
                usageCount = count,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun matchLocalHabit(
        rawNote: String,
        type: TransactionType,
        currentHabits: List<CategoryHabitEntity>
    ): CategorizationResult.FromHabit? = smartCategorizer.matchLocalHabit(rawNote, type, currentHabits)

    suspend fun categorizeOnline(rawNote: String, type: TransactionType): CategorizationResult {
        val res = smartCategorizer.categorizeOnline(rawNote, type)
        if (res is CategorizationResult.FromAi) {
            // Immediately save AI-discovered note-to-category mapping to local habit memory
            learnHabitFromNote(rawNote, res.category, type)
        }
        return res
    }

    // Savings Goals
    suspend fun addSavingsGoal(entity: SavingsGoalEntity): Long = dao.insertSavingsGoal(entity)
    suspend fun updateSavingsGoal(entity: SavingsGoalEntity) = dao.updateSavingsGoal(entity)
    suspend fun deleteSavingsGoal(id: Long) = dao.deleteSavingsGoalById(id)

    // Dues & Installments
    suspend fun addDue(entity: DueEntity): Long = dao.insertDue(entity)
    suspend fun updateDue(entity: DueEntity) = dao.updateDue(entity)
    suspend fun deleteDue(id: Long) = dao.deleteDueById(id)

    suspend fun addInstallment(entity: DueInstallmentEntity): Long = dao.insertInstallment(entity)
    suspend fun updateInstallment(entity: DueInstallmentEntity) = dao.updateInstallment(entity)
    suspend fun deleteInstallment(id: Long) = dao.deleteInstallmentById(id)

    // Opening Balances
    suspend fun saveAccountConfig(config: AccountConfigEntity) = dao.upsertAccountConfig(config)

    // Manual Backup & Restore
    suspend fun exportBackupJson(rates: ExchangeRates): String {
        return BackupManager.buildJsonBackup(
            config = dao.getAccountConfigOnce(),
            rates = rates,
            transactions = dao.getAllTransactionsOnce(),
            savingsGoals = dao.getAllSavingsGoalsOnce(),
            dues = dao.getAllDuesOnce(),
            installments = dao.getAllInstallmentsOnce(),
            habits = dao.getAllHabitsOnce()
        )
    }

    suspend fun exportCsv(rates: ExchangeRates): String {
        return BackupManager.buildCsvExport(
            transactions = dao.getAllTransactionsOnce(),
            rates = rates
        )
    }

    fun parseBackupJson(rawJson: String): Result<ParsedBackupData> =
        BackupManager.parseJsonBackup(rawJson)

    suspend fun applyRestoredBackup(data: ParsedBackupData) {
        dao.replaceAllData(
            config = data.accountConfig,
            transactions = data.transactions,
            savingsGoals = data.savingsGoals,
            dues = data.dues,
            installments = data.installments,
            habits = data.habits
        )
        data.exchangeRates?.let { r ->
            prefsRepo.updateExchangeRates(
                aedToInr = r.aedToInr,
                aedToUsd = r.aedToUsd,
                updatedAtMillis = r.updatedAtMillis,
                isLiveOnline = r.isLiveOnline
            )
        }
    }
}
