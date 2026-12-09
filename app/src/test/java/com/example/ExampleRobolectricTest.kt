package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.local.AccountConfigEntity
import com.example.data.local.CategoryHabitEntity
import com.example.data.local.DueEntity
import com.example.data.local.DueInstallmentEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.ExchangeRates
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("VaultAED", appName)
    }

    @Test
    fun `json backup and restore preserves all records and past debt flags`() {
        val today = DateUtils.epochDayOf(2026, 12, 9)
        val rates = ExchangeRates(aedToInr = 23.15, aedToUsd = 0.272294, updatedAtMillis = 123456L, isLiveOnline = true)
        val config = AccountConfigEntity(1, 500.0, 200.0, 1000.0, today)
        val txs = listOf(
            TransactionEntity(1L, "EXPENSE", 15.0, "Food & Dining", "Tea & samosa", "CASH", null, null, today, 1000L)
        )
        val goals = listOf(
            SavingsGoalEntity(1L, "Emergency", 5000.0, 1000.0, "Core buffer", today)
        )
        val dues = listOf(
            DueEntity(1L, "BORROWED", "Alex", 300.0, "CASH", "Old trip split", today, alreadySpentPastDebt = true, createdAtMillis = 1000L)
        )
        val installments = listOf(
            DueInstallmentEntity(1L, 1L, 100.0, "CARD", "Part 1", today, 2000L)
        )
        val habits = listOf(
            CategoryHabitEntity("tea samosa", "Food & Dining", "EXPENSE", 3, 2000L)
        )

        val json = BackupManager.buildJsonBackup(config, rates, txs, goals, dues, installments, habits)
        val parsed = BackupManager.parseJsonBackup(json).getOrThrow()

        assertEquals(1, parsed.transactions.size)
        assertEquals("Tea & samosa", parsed.transactions.first().note)
        assertEquals(1, parsed.savingsGoals.size)
        assertEquals(1, parsed.dues.size)
        assertTrue(parsed.dues.first().alreadySpentPastDebt)
        assertEquals(1, parsed.installments.size)
        assertEquals(1, parsed.habits.size)
        assertEquals(500.0, parsed.accountConfig!!.cardOpeningAed, 0.001)
    }
}
