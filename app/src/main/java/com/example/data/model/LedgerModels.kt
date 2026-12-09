package com.example.data.model

import com.example.data.local.DueEntity
import com.example.data.local.DueInstallmentEntity
import com.example.data.local.SavingsGoalEntity
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

enum class CurrencyCode(val code: String, val symbol: String) {
    AED("AED", "AED "),
    INR("INR", "₹"),
    USD("USD", "$");

    companion object {
        fun fromCode(code: String?): CurrencyCode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AED
    }
}

enum class AccountType(val label: String) {
    CARD("Card"),
    CASH("Cash"),
    SAVINGS("Savings");

    companion object {
        fun fromName(value: String?): AccountType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CARD
    }
}

enum class TransactionType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    SAVE_ASIDE("Save Aside"),
    TRANSFER("Transfer");

    companion object {
        fun fromName(value: String?): TransactionType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: EXPENSE
    }
}

enum class DueType(val label: String) {
    LENT("Lent"),
    BORROWED("Borrowed");

    companion object {
        fun fromName(value: String?): DueType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LENT
    }
}

object LedgerCategories {
    val expenseCategories = listOf(
        "Food & Dining",
        "Groceries",
        "Transport",
        "Bills & Recharge",
        "Shopping",
        "Health",
        "Housing",
        "Entertainment",
        "Other"
    )

    val incomeCategories = listOf(
        "Salary",
        "Freelance",
        "Refund",
        "Other"
    )

    fun categoriesFor(type: TransactionType): List<String> = when (type) {
        TransactionType.EXPENSE -> expenseCategories
        TransactionType.INCOME -> incomeCategories
        TransactionType.SAVE_ASIDE -> listOf("Savings")
        TransactionType.TRANSFER -> listOf("Transfer")
    }
}

data class ExchangeRates(
    val aedToInr: Double = 23.15,
    val aedToUsd: Double = 0.272294, // 1 USD = 3.6725 AED
    val updatedAtMillis: Long = 0L,
    val isLiveOnline: Boolean = false
) {
    val usdToAed: Double
        get() = if (aedToUsd > 0.0) 1.0 / aedToUsd else 3.6725

    val usdToInr: Double
        get() = if (aedToUsd > 0.0) aedToInr / aedToUsd else 85.0

    fun fromAed(amountAed: Double, currency: CurrencyCode): Double = when (currency) {
        CurrencyCode.AED -> amountAed
        CurrencyCode.INR -> amountAed * aedToInr
        CurrencyCode.USD -> amountAed * aedToUsd
    }

    fun toAed(amountInCurrency: Double, currency: CurrencyCode): Double = when (currency) {
        CurrencyCode.AED -> amountInCurrency
        CurrencyCode.INR -> if (aedToInr > 0.0) amountInCurrency / aedToInr else amountInCurrency
        CurrencyCode.USD -> if (aedToUsd > 0.0) amountInCurrency / aedToUsd else amountInCurrency
    }

    fun format(
        amountAed: Double,
        currency: CurrencyCode,
        showPlusSign: Boolean = false
    ): String {
        val converted = fromAed(amountAed, currency)
        val isNegative = converted < -0.004
        val absVal = abs(converted)
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val formattedNumber = nf.format(absVal)
        val prefix = when {
            isNegative -> "-${currency.symbol}"
            showPlusSign && absVal >= 0.005 -> "+${currency.symbol}"
            else -> currency.symbol
        }
        return "$prefix$formattedNumber"
    }

    fun formatPlainInput(amountAed: Double, currency: CurrencyCode): String {
        val converted = fromAed(amountAed, currency)
        return String.format(Locale.US, "%.2f", converted)
    }
}

data class AccountBalances(
    val cardAed: Double = 0.0,
    val cashAed: Double = 0.0,
    val savingsAed: Double = 0.0
) {
    val totalAed: Double get() = cardAed + cashAed + savingsAed

    fun forAccount(type: AccountType): Double = when (type) {
        AccountType.CARD -> cardAed
        AccountType.CASH -> cashAed
        AccountType.SAVINGS -> savingsAed
    }
}

data class SavingsGoalWithProgress(
    val goal: SavingsGoalEntity,
    val totalSavedAed: Double
) {
    val remainingAed: Double
        get() = (goal.targetAmountAed - totalSavedAed).coerceAtLeast(0.0)

    val progress: Float
        get() = if (goal.targetAmountAed > 0.0) {
            (totalSavedAed / goal.targetAmountAed).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
}

data class DueWithInstallments(
    val due: DueEntity,
    val installments: List<DueInstallmentEntity>
) {
    val paidAed: Double
        get() = installments.sumOf { it.amountAed }

    val remainingAed: Double
        get() = (due.totalAmountAed - paidAed).coerceAtLeast(0.0)

    val isSettled: Boolean
        get() = remainingAed <= 0.005
}
