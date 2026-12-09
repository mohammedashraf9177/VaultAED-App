package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String, // EXPENSE, INCOME, SAVE_ASIDE, TRANSFER
    val amountAed: Double,
    val category: String,
    val note: String,
    val account: String, // CARD, CASH, SAVINGS
    val toAccount: String? = null, // Destination for TRANSFER or SAVE_ASIDE
    val savingsGoalId: Long? = null, // Optional Savings Goal bucket for SAVE_ASIDE
    val dateEpochDay: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val targetAmountAed: Double,
    val initialSavedAed: Double = 0.0,
    val note: String = "",
    val createdDateEpochDay: Long
)

@Entity(tableName = "dues")
data class DueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String, // LENT, BORROWED
    val personName: String,
    val totalAmountAed: Double,
    val account: String, // CARD, CASH, SAVINGS
    val note: String = "",
    val dateEpochDay: Long,
    val alreadySpentPastDebt: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "due_installments",
    foreignKeys = [
        ForeignKey(
            entity = DueEntity::class,
            parentColumns = ["id"],
            childColumns = ["dueId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["dueId"])]
)
data class DueInstallmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dueId: Long,
    val amountAed: Double,
    val account: String, // CARD, CASH, SAVINGS
    val note: String = "",
    val dateEpochDay: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "category_habits")
data class CategoryHabitEntity(
    @PrimaryKey val normalizedNote: String,
    val category: String,
    val transactionType: String, // EXPENSE or INCOME
    val usageCount: Int = 1,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "account_config")
data class AccountConfigEntity(
    @PrimaryKey val id: Int = 1,
    val cardOpeningAed: Double = 0.0,
    val cashOpeningAed: Double = 0.0,
    val savingsOpeningAed: Double = 0.0,
    val openingDateEpochDay: Long = 0L
)
