package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ClearLedgerDao {

    // Transactions
    @Query("SELECT * FROM transactions ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(entity: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(entity: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    // Savings Goals
    @Query("SELECT * FROM savings_goals ORDER BY createdDateEpochDay DESC, id DESC")
    fun observeAllSavingsGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY createdDateEpochDay DESC, id DESC")
    suspend fun getAllSavingsGoalsOnce(): List<SavingsGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsGoal(entity: SavingsGoalEntity): Long

    @Update
    suspend fun updateSavingsGoal(entity: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteSavingsGoalById(id: Long)

    // Dues & Installments
    @Query("SELECT * FROM dues ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeAllDues(): Flow<List<DueEntity>>

    @Query("SELECT * FROM dues ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    suspend fun getAllDuesOnce(): List<DueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDue(entity: DueEntity): Long

    @Update
    suspend fun updateDue(entity: DueEntity)

    @Query("DELETE FROM dues WHERE id = :id")
    suspend fun deleteDueById(id: Long)

    @Query("SELECT * FROM due_installments ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeAllInstallments(): Flow<List<DueInstallmentEntity>>

    @Query("SELECT * FROM due_installments ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    suspend fun getAllInstallmentsOnce(): List<DueInstallmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallment(entity: DueInstallmentEntity): Long

    @Update
    suspend fun updateInstallment(entity: DueInstallmentEntity)

    @Query("DELETE FROM due_installments WHERE id = :id")
    suspend fun deleteInstallmentById(id: Long)

    // Local Category Habit Memory
    @Query("SELECT * FROM category_habits ORDER BY usageCount DESC, updatedAtMillis DESC")
    fun observeAllHabits(): Flow<List<CategoryHabitEntity>>

    @Query("SELECT * FROM category_habits")
    suspend fun getAllHabitsOnce(): List<CategoryHabitEntity>

    @Query("SELECT * FROM category_habits WHERE normalizedNote = :normalizedNote LIMIT 1")
    suspend fun getHabitByNote(normalizedNote: String): CategoryHabitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(entity: CategoryHabitEntity)

    // Opening Balances Config
    @Query("SELECT * FROM account_config WHERE id = 1 LIMIT 1")
    fun observeAccountConfig(): Flow<AccountConfigEntity?>

    @Query("SELECT * FROM account_config WHERE id = 1 LIMIT 1")
    suspend fun getAccountConfigOnce(): AccountConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccountConfig(entity: AccountConfigEntity)

    // Full Atomic Restore helpers
    @Query("DELETE FROM due_installments")
    suspend fun clearInstallments()

    @Query("DELETE FROM dues")
    suspend fun clearDues()

    @Query("DELETE FROM transactions")
    suspend fun clearTransactions()

    @Query("DELETE FROM savings_goals")
    suspend fun clearSavingsGoals()

    @Query("DELETE FROM category_habits")
    suspend fun clearHabits()

    @Query("DELETE FROM account_config")
    suspend fun clearAccountConfig()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTransactions(items: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSavingsGoals(items: List<SavingsGoalEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDues(items: List<DueEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllInstallments(items: List<DueInstallmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllHabits(items: List<CategoryHabitEntity>)

    @Transaction
    suspend fun replaceAllData(
        config: AccountConfigEntity?,
        transactions: List<TransactionEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        dues: List<DueEntity>,
        installments: List<DueInstallmentEntity>,
        habits: List<CategoryHabitEntity>
    ) {
        clearInstallments()
        clearDues()
        clearTransactions()
        clearSavingsGoals()
        clearHabits()
        clearAccountConfig()

        if (config != null) upsertAccountConfig(config)
        if (savingsGoals.isNotEmpty()) insertAllSavingsGoals(savingsGoals)
        if (transactions.isNotEmpty()) insertAllTransactions(transactions)
        if (dues.isNotEmpty()) insertAllDues(dues)
        if (installments.isNotEmpty()) insertAllInstallments(installments)
        if (habits.isNotEmpty()) insertAllHabits(habits)
    }
}
