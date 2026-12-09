package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.CategorizationResult
import com.example.data.ai.SmartCategorizer
import com.example.data.backup.ParsedBackupData
import com.example.data.local.AccountConfigEntity
import com.example.data.local.CategoryHabitEntity
import com.example.data.local.ClearLedgerDatabase
import com.example.data.local.DueEntity
import com.example.data.local.DueInstallmentEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.AccountBalances
import com.example.data.model.AccountType
import com.example.data.model.CurrencyCode
import com.example.data.model.DueType
import com.example.data.model.DueWithInstallments
import com.example.data.model.ExchangeRates
import com.example.data.model.SavingsGoalWithProgress
import com.example.data.model.TransactionType
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.preferences.AppPreferencesState
import com.example.data.remote.ExchangeRateService
import com.example.data.repository.ClearLedgerRepository
import com.example.util.DateUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CategorizerBadgeState {
    IDLE,
    CHECKING_AI,
    MATCHED_HABIT,
    MATCHED_AI,
    OFFLINE_NO_HABIT,
    ERROR
}

data class SmartCategoryUiStatus(
    val state: CategorizerBadgeState = CategorizerBadgeState.IDLE,
    val suggestedCategory: String? = null,
    val detail: String? = null
)

data class LedgerUiState(
    val selectedCurrency: CurrencyCode = CurrencyCode.AED,
    val isPrivacyHidden: Boolean = false,
    val exchangeRates: ExchangeRates = ExchangeRates(),
    val isSyncingRates: Boolean = false,
    val accountConfig: AccountConfigEntity = AccountConfigEntity(
        id = 1,
        cardOpeningAed = 0.0,
        cashOpeningAed = 0.0,
        savingsOpeningAed = 0.0,
        openingDateEpochDay = DateUtils.todayEpochDay()
    ),
    val balances: AccountBalances = AccountBalances(),
    val transactions: List<TransactionEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalWithProgress> = emptyList(),
    val duesWithInstallments: List<DueWithInstallments> = emptyList(),
    val habits: List<CategoryHabitEntity> = emptyList(),
    val totalLentOutstandingAed: Double = 0.0,
    val totalBorrowedOutstandingAed: Double = 0.0,
    val statusMessage: String? = null
)

private data class CoreDbSnapshot(
    val transactions: List<TransactionEntity>,
    val goals: List<SavingsGoalEntity>,
    val dues: List<DueEntity>,
    val installments: List<DueInstallmentEntity>,
    val habits: List<CategoryHabitEntity>
)

class LedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ClearLedgerRepository = ClearLedgerRepository(
        dao = ClearLedgerDatabase.getInstance(application).dao(),
        prefsRepo = AppPreferencesRepository(application),
        exchangeRateService = ExchangeRateService(),
        smartCategorizer = SmartCategorizer(application)
    )

    private val _isSyncingRates = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _smartCategoryStatus = MutableStateFlow(SmartCategoryUiStatus())
    val smartCategoryStatus: StateFlow<SmartCategoryUiStatus> = _smartCategoryStatus.asStateFlow()

    private var categorizeJob: Job? = null

    private val dbSnapshotFlow = combine(
        repository.transactions,
        repository.savingsGoals,
        repository.dues,
        repository.installments,
        repository.habits
    ) { transactions, goals, dues, installments, habits ->
        CoreDbSnapshot(transactions, goals, dues, installments, habits)
    }

    val uiState: StateFlow<LedgerUiState> = combine(
        repository.preferences,
        repository.accountConfig,
        dbSnapshotFlow,
        _isSyncingRates,
        _statusMessage
    ) { prefs: AppPreferencesState, config: AccountConfigEntity?, snapshot: CoreDbSnapshot, syncing: Boolean, msg: String? ->
        val effectiveConfig = config ?: AccountConfigEntity(
            id = 1,
            cardOpeningAed = 0.0,
            cashOpeningAed = 0.0,
            savingsOpeningAed = 0.0,
            openingDateEpochDay = DateUtils.todayEpochDay()
        )

        val balances = computeAccountBalances(
            config = effectiveConfig,
            transactions = snapshot.transactions,
            dues = snapshot.dues,
            installments = snapshot.installments
        )

        val goalProgressList = snapshot.goals.map { goal ->
            val linkedSaved = snapshot.transactions
                .filter { it.type == TransactionType.SAVE_ASIDE.name && it.savingsGoalId == goal.id }
                .sumOf { it.amountAed }
            SavingsGoalWithProgress(
                goal = goal,
                totalSavedAed = goal.initialSavedAed + linkedSaved
            )
        }

        val installmentsByDue = snapshot.installments.groupBy { it.dueId }
        val duesList = snapshot.dues.map { due ->
            DueWithInstallments(
                due = due,
                installments = installmentsByDue[due.id].orEmpty()
            )
        }

        val totalLentOutstanding = duesList
            .filter { it.due.type == DueType.LENT.name }
            .sumOf { it.remainingAed }
        val totalBorrowedOutstanding = duesList
            .filter { it.due.type == DueType.BORROWED.name }
            .sumOf { it.remainingAed }

        LedgerUiState(
            selectedCurrency = prefs.selectedCurrency,
            isPrivacyHidden = prefs.isPrivacyHidden,
            exchangeRates = prefs.exchangeRates,
            isSyncingRates = syncing,
            accountConfig = effectiveConfig,
            balances = balances,
            transactions = snapshot.transactions,
            savingsGoals = goalProgressList,
            duesWithInstallments = duesList,
            habits = snapshot.habits,
            totalLentOutstandingAed = totalLentOutstanding,
            totalBorrowedOutstandingAed = totalBorrowedOutstanding,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LedgerUiState()
    )

    init {
        // Silently fetch latest market rates on startup if online; falls back to cached rates offline.
        refreshLiveRates(silent = true)
    }

    private fun computeAccountBalances(
        config: AccountConfigEntity,
        transactions: List<TransactionEntity>,
        dues: List<DueEntity>,
        installments: List<DueInstallmentEntity>
    ): AccountBalances {
        var card = config.cardOpeningAed
        var cash = config.cashOpeningAed
        var savings = config.savingsOpeningAed

        fun applyDelta(accountName: String, delta: Double) {
            when (AccountType.fromName(accountName)) {
                AccountType.CARD -> card += delta
                AccountType.CASH -> cash += delta
                AccountType.SAVINGS -> savings += delta
            }
        }

        for (tx in transactions) {
            when (TransactionType.fromName(tx.type)) {
                TransactionType.INCOME -> applyDelta(tx.account, tx.amountAed)
                TransactionType.EXPENSE -> applyDelta(tx.account, -tx.amountAed)
                TransactionType.TRANSFER -> {
                    applyDelta(tx.account, -tx.amountAed)
                    tx.toAccount?.let { dest -> applyDelta(dest, tx.amountAed) }
                }
                TransactionType.SAVE_ASIDE -> {
                    val dest = tx.toAccount ?: AccountType.SAVINGS.name
                    if (tx.account != dest) {
                        applyDelta(tx.account, -tx.amountAed)
                        applyDelta(dest, tx.amountAed)
                    }
                }
            }
        }

        val dueTypeById = dues.associate { it.id to DueType.fromName(it.type) }

        for (due in dues) {
            when (DueType.fromName(due.type)) {
                DueType.LENT -> applyDelta(due.account, -due.totalAmountAed)
                DueType.BORROWED -> {
                    // Past debt already spent earlier must NOT inflate Cash/Card balance or count as new income.
                    if (!due.alreadySpentPastDebt) {
                        applyDelta(due.account, due.totalAmountAed)
                    }
                }
            }
        }

        for (ins in installments) {
            when (dueTypeById[ins.dueId]) {
                DueType.LENT -> applyDelta(ins.account, ins.amountAed)
                DueType.BORROWED -> applyDelta(ins.account, -ins.amountAed)
                null -> Unit
            }
        }

        return AccountBalances(cardAed = card, cashAed = cash, savingsAed = savings)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun setCurrency(currency: CurrencyCode) {
        viewModelScope.launch {
            repository.setSelectedCurrency(currency)
        }
    }

    fun togglePrivacy() {
        viewModelScope.launch {
            repository.setPrivacyHidden(!uiState.value.isPrivacyHidden)
        }
    }

    fun refreshLiveRates(silent: Boolean = false) {
        viewModelScope.launch {
            _isSyncingRates.value = true
            val result = repository.refreshLiveRates()
            _isSyncingRates.value = false
            if (!silent) {
                result.fold(
                    onSuccess = { _statusMessage.value = "Live exchange rates updated" },
                    onFailure = { _statusMessage.value = "Offline — using last saved rates" }
                )
            }
        }
    }

    fun saveManualRates(aedToInr: Double, usdToAed: Double) {
        if (aedToInr <= 0.0 || usdToAed <= 0.0) return
        viewModelScope.launch {
            repository.saveManualRates(
                aedToInr = aedToInr,
                aedToUsd = 1.0 / usdToAed
            )
            _statusMessage.value = "Exchange rates saved"
        }
    }

    // Hybrid AI + Offline Local Habit Categorization
    fun resetSmartCategoryStatus() {
        categorizeJob?.cancel()
        _smartCategoryStatus.value = SmartCategoryUiStatus()
    }

    fun onNoteChangedForCategorization(
        rawNote: String,
        type: TransactionType,
        onCategorySuggested: (String) -> Unit
    ) {
        categorizeJob?.cancel()
        try {
            if (type != TransactionType.EXPENSE && type != TransactionType.INCOME) {
                _smartCategoryStatus.value = SmartCategoryUiStatus()
                return
            }
            if (rawNote.trim().length < 2) {
                _smartCategoryStatus.value = SmartCategoryUiStatus()
                return
            }

            // Step 1: Immediate offline local habit lookup
            val localMatch = repository.matchLocalHabit(rawNote, type, uiState.value.habits)
            if (localMatch != null) {
                _smartCategoryStatus.value = SmartCategoryUiStatus(
                    state = CategorizerBadgeState.MATCHED_HABIT,
                    suggestedCategory = localMatch.category,
                    detail = "Habit memory"
                )
                onCategorySuggested(localMatch.category)
                return
            }

            // Step 2: Debounced (600ms) online Gemini AI categorization with strict Throwable guard
            categorizeJob = viewModelScope.launch {
                delay(600L)
                runOnlineCategorization(rawNote, type, onCategorySuggested)
            }
        } catch (t: Throwable) {
            android.util.Log.e("LedgerViewModel", "Note categorization error; falling back offline", t)
            _smartCategoryStatus.value = SmartCategoryUiStatus(
                state = CategorizerBadgeState.OFFLINE_NO_HABIT,
                detail = "Offline — pick once to remember"
            )
        }
    }

    fun triggerAiCategorizationNow(
        rawNote: String,
        type: TransactionType,
        onCategorySuggested: (String) -> Unit
    ) {
        categorizeJob?.cancel()
        try {
            if (rawNote.trim().length < 2) return
            val localMatch = repository.matchLocalHabit(rawNote, type, uiState.value.habits)
            if (localMatch != null) {
                _smartCategoryStatus.value = SmartCategoryUiStatus(
                    state = CategorizerBadgeState.MATCHED_HABIT,
                    suggestedCategory = localMatch.category,
                    detail = "Habit memory"
                )
                onCategorySuggested(localMatch.category)
                return
            }
            categorizeJob = viewModelScope.launch {
                runOnlineCategorization(rawNote, type, onCategorySuggested)
            }
        } catch (t: Throwable) {
            android.util.Log.e("LedgerViewModel", "Manual categorization error; falling back offline", t)
            _smartCategoryStatus.value = SmartCategoryUiStatus(
                state = CategorizerBadgeState.OFFLINE_NO_HABIT,
                detail = "Offline — pick once to remember"
            )
        }
    }

    private suspend fun runOnlineCategorization(
        rawNote: String,
        type: TransactionType,
        onCategorySuggested: (String) -> Unit
    ) {
        _smartCategoryStatus.value = SmartCategoryUiStatus(
            state = CategorizerBadgeState.CHECKING_AI,
            detail = "Categorizing..."
        )
        try {
            when (val res = repository.categorizeOnline(rawNote, type)) {
                is CategorizationResult.FromHabit -> {
                    _smartCategoryStatus.value = SmartCategoryUiStatus(
                        state = CategorizerBadgeState.MATCHED_HABIT,
                        suggestedCategory = res.category,
                        detail = "Habit memory"
                    )
                    onCategorySuggested(res.category)
                }
                is CategorizationResult.FromAi -> {
                    _smartCategoryStatus.value = SmartCategoryUiStatus(
                        state = CategorizerBadgeState.MATCHED_AI,
                        suggestedCategory = res.category,
                        detail = "AI matched & learned"
                    )
                    onCategorySuggested(res.category)
                }
                is CategorizationResult.OfflineNoHabit,
                is CategorizationResult.AiError -> {
                    // Safely fall back to local offline habit memory
                    val fallbackHabit = repository.matchLocalHabit(rawNote, type, uiState.value.habits)
                    if (fallbackHabit != null) {
                        _smartCategoryStatus.value = SmartCategoryUiStatus(
                            state = CategorizerBadgeState.MATCHED_HABIT,
                            suggestedCategory = fallbackHabit.category,
                            detail = "Habit memory"
                        )
                        onCategorySuggested(fallbackHabit.category)
                    } else {
                        _smartCategoryStatus.value = SmartCategoryUiStatus(
                            state = CategorizerBadgeState.OFFLINE_NO_HABIT,
                            detail = "Offline — pick once to remember"
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            android.util.Log.e("LedgerViewModel", "AI categorization failed safely", t)
            val fallbackHabit = runCatching {
                repository.matchLocalHabit(rawNote, type, uiState.value.habits)
            }.getOrNull()
            if (fallbackHabit != null) {
                _smartCategoryStatus.value = SmartCategoryUiStatus(
                    state = CategorizerBadgeState.MATCHED_HABIT,
                    suggestedCategory = fallbackHabit.category,
                    detail = "Habit memory"
                )
                onCategorySuggested(fallbackHabit.category)
            } else {
                _smartCategoryStatus.value = SmartCategoryUiStatus(
                    state = CategorizerBadgeState.OFFLINE_NO_HABIT,
                    detail = "Offline — pick once to remember"
                )
            }
        }
    }

    // Transactions CRUD
    fun saveTransaction(
        existingId: Long = 0L,
        type: TransactionType,
        amountInDisplayCurrency: Double,
        category: String,
        note: String,
        account: AccountType,
        toAccount: AccountType? = null,
        savingsGoalId: Long? = null,
        dateEpochDay: Long
    ) {
        if (amountInDisplayCurrency <= 0.0) return
        val state = uiState.value
        val amountAed = state.exchangeRates.toAed(amountInDisplayCurrency, state.selectedCurrency)
        val resolvedToAccount = when (type) {
            TransactionType.TRANSFER -> toAccount?.name ?: AccountType.CASH.name
            TransactionType.SAVE_ASIDE -> AccountType.SAVINGS.name
            else -> null
        }
        val entity = TransactionEntity(
            id = existingId,
            type = type.name,
            amountAed = amountAed,
            category = category,
            note = note.trim(),
            account = account.name,
            toAccount = resolvedToAccount,
            savingsGoalId = if (type == TransactionType.SAVE_ASIDE) savingsGoalId else null,
            dateEpochDay = dateEpochDay,
            createdAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            if (existingId == 0L) {
                repository.addTransaction(entity)
                _statusMessage.value = "${type.label} saved"
            } else {
                repository.updateTransaction(entity)
                _statusMessage.value = "Record updated"
            }
            resetSmartCategoryStatus()
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            _statusMessage.value = "Record deleted"
        }
    }

    // Opening Balances
    fun saveOpeningBalances(
        cardDisplay: Double,
        cashDisplay: Double,
        savingsDisplay: Double,
        openingDateEpochDay: Long
    ) {
        val state = uiState.value
        val rates = state.exchangeRates
        val currency = state.selectedCurrency
        viewModelScope.launch {
            repository.saveAccountConfig(
                AccountConfigEntity(
                    id = 1,
                    cardOpeningAed = rates.toAed(cardDisplay, currency),
                    cashOpeningAed = rates.toAed(cashDisplay, currency),
                    savingsOpeningAed = rates.toAed(savingsDisplay, currency),
                    openingDateEpochDay = openingDateEpochDay
                )
            )
            _statusMessage.value = "Opening balances updated"
        }
    }

    // Savings Goals CRUD
    fun saveSavingsGoal(
        existingId: Long = 0L,
        name: String,
        targetDisplay: Double,
        initialSavedDisplay: Double,
        note: String,
        createdDateEpochDay: Long
    ) {
        if (name.isBlank() || targetDisplay <= 0.0) return
        val state = uiState.value
        val entity = SavingsGoalEntity(
            id = existingId,
            name = name.trim(),
            targetAmountAed = state.exchangeRates.toAed(targetDisplay, state.selectedCurrency),
            initialSavedAed = state.exchangeRates.toAed(initialSavedDisplay.coerceAtLeast(0.0), state.selectedCurrency),
            note = note.trim(),
            createdDateEpochDay = createdDateEpochDay
        )
        viewModelScope.launch {
            if (existingId == 0L) {
                repository.addSavingsGoal(entity)
                _statusMessage.value = "Savings goal created"
            } else {
                repository.updateSavingsGoal(entity)
                _statusMessage.value = "Savings goal updated"
            }
        }
    }

    fun deleteSavingsGoal(id: Long) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(id)
            _statusMessage.value = "Savings goal deleted"
        }
    }

    // Dues & Installments CRUD
    fun saveDue(
        existingId: Long = 0L,
        type: DueType,
        personName: String,
        totalAmountDisplay: Double,
        account: AccountType,
        note: String,
        dateEpochDay: Long,
        alreadySpentPastDebt: Boolean
    ) {
        if (personName.isBlank() || totalAmountDisplay <= 0.0) return
        val state = uiState.value
        val entity = DueEntity(
            id = existingId,
            type = type.name,
            personName = personName.trim(),
            totalAmountAed = state.exchangeRates.toAed(totalAmountDisplay, state.selectedCurrency),
            account = account.name,
            note = note.trim(),
            dateEpochDay = dateEpochDay,
            alreadySpentPastDebt = if (type == DueType.BORROWED) alreadySpentPastDebt else false
        )
        viewModelScope.launch {
            if (existingId == 0L) {
                repository.addDue(entity)
                _statusMessage.value = "${type.label} record added"
            } else {
                repository.updateDue(entity)
                _statusMessage.value = "${type.label} record updated"
            }
        }
    }

    fun deleteDue(id: Long) {
        viewModelScope.launch {
            repository.deleteDue(id)
            _statusMessage.value = "Due record deleted"
        }
    }

    fun saveInstallment(
        existingId: Long = 0L,
        dueId: Long,
        amountDisplay: Double,
        account: AccountType,
        note: String,
        dateEpochDay: Long
    ) {
        if (amountDisplay <= 0.0) return
        val state = uiState.value
        val entity = DueInstallmentEntity(
            id = existingId,
            dueId = dueId,
            amountAed = state.exchangeRates.toAed(amountDisplay, state.selectedCurrency),
            account = account.name,
            note = note.trim(),
            dateEpochDay = dateEpochDay
        )
        viewModelScope.launch {
            if (existingId == 0L) {
                repository.addInstallment(entity)
                _statusMessage.value = "Repayment installment recorded"
            } else {
                repository.updateInstallment(entity)
                _statusMessage.value = "Installment updated"
            }
        }
    }

    fun deleteInstallment(id: Long) {
        viewModelScope.launch {
            repository.deleteInstallment(id)
            _statusMessage.value = "Installment deleted"
        }
    }

    // Manual Backup & Restore
    suspend fun generateJsonBackup(): String =
        repository.exportBackupJson(uiState.value.exchangeRates)

    suspend fun generateCsvExport(): String =
        repository.exportCsv(uiState.value.exchangeRates)

    fun parseBackupJson(rawJson: String): Result<ParsedBackupData> =
        repository.parseBackupJson(rawJson)

    fun restoreFromBackup(data: ParsedBackupData) {
        viewModelScope.launch {
            repository.applyRestoredBackup(data)
            _statusMessage.value = "Backup restored (${data.transactions.size} records)"
        }
    }

    fun showStatus(message: String) {
        _statusMessage.value = message
    }
}
