package com.example

import com.example.data.backup.BackupManager
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyCode
import com.example.data.model.ExchangeRates
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `currency conversion round trips accurately across AED INR USD`() {
        val rates = ExchangeRates(aedToInr = 23.20, aedToUsd = 1.0 / 3.6725)
        val amountInr = 2320.0
        val baseAed = rates.toAed(amountInr, CurrencyCode.INR)
        assertEquals(100.0, baseAed, 0.001)
        assertEquals(2320.0, rates.fromAed(baseAed, CurrencyCode.INR), 0.01)
        assertEquals(27.229, rates.fromAed(baseAed, CurrencyCode.USD), 0.01)
    }

    @Test
    fun `csv export escapes notes with commas cleanly`() {
        val today = DateUtils.epochDayOf(2026, 12, 9)
        val rates = ExchangeRates(aedToInr = 23.0, aedToUsd = 0.2723)
        val csv = BackupManager.buildCsvExport(
            listOf(TransactionEntity(1L, "EXPENSE", 25.0, "Food & Dining", "Tea, samosa", "CASH", null, null, today, 1L)),
            rates
        )
        assertTrue(csv.contains("\"Tea, samosa\""))
        assertTrue(csv.contains("2026-12-09"))
    }
}
