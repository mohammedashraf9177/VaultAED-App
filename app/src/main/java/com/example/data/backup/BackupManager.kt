package com.example.data.backup

import com.example.data.local.AccountConfigEntity
import com.example.data.local.CategoryHabitEntity
import com.example.data.local.DueEntity
import com.example.data.local.DueInstallmentEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyCode
import com.example.data.model.ExchangeRates
import com.example.util.DateUtils
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class ParsedBackupData(
    val exportedAtMillis: Long,
    val accountConfig: AccountConfigEntity?,
    val exchangeRates: ExchangeRates?,
    val transactions: List<TransactionEntity>,
    val savingsGoals: List<SavingsGoalEntity>,
    val dues: List<DueEntity>,
    val installments: List<DueInstallmentEntity>,
    val habits: List<CategoryHabitEntity>
)

/**
 * Manual-only portable JSON Backup / Restore and CSV Record Export manager.
 */
object BackupManager {

    private const val BACKUP_SCHEMA_VERSION = 1

    fun buildJsonBackup(
        config: AccountConfigEntity?,
        rates: ExchangeRates,
        transactions: List<TransactionEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        dues: List<DueEntity>,
        installments: List<DueInstallmentEntity>,
        habits: List<CategoryHabitEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "VaultAED")
        root.put("schemaVersion", BACKUP_SCHEMA_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())

        root.put("exchangeRates", JSONObject().apply {
            put("aedToInr", rates.aedToInr)
            put("aedToUsd", rates.aedToUsd)
            put("updatedAtMillis", rates.updatedAtMillis)
            put("isLiveOnline", rates.isLiveOnline)
        })

        if (config != null) {
            root.put("accountConfig", JSONObject().apply {
                put("cardOpeningAed", config.cardOpeningAed)
                put("cashOpeningAed", config.cashOpeningAed)
                put("savingsOpeningAed", config.savingsOpeningAed)
                put("openingDateEpochDay", config.openingDateEpochDay)
            })
        }

        root.put("savingsGoals", JSONArray().apply {
            savingsGoals.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("targetAmountAed", g.targetAmountAed)
                    put("initialSavedAed", g.initialSavedAed)
                    put("note", g.note)
                    put("createdDateEpochDay", g.createdDateEpochDay)
                })
            }
        })

        root.put("transactions", JSONArray().apply {
            transactions.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("type", t.type)
                    put("amountAed", t.amountAed)
                    put("category", t.category)
                    put("note", t.note)
                    put("account", t.account)
                    if (t.toAccount != null) put("toAccount", t.toAccount)
                    if (t.savingsGoalId != null) put("savingsGoalId", t.savingsGoalId)
                    put("dateEpochDay", t.dateEpochDay)
                    put("createdAtMillis", t.createdAtMillis)
                })
            }
        })

        root.put("dues", JSONArray().apply {
            dues.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("type", d.type)
                    put("personName", d.personName)
                    put("totalAmountAed", d.totalAmountAed)
                    put("account", d.account)
                    put("note", d.note)
                    put("dateEpochDay", d.dateEpochDay)
                    put("alreadySpentPastDebt", d.alreadySpentPastDebt)
                    put("createdAtMillis", d.createdAtMillis)
                })
            }
        })

        root.put("dueInstallments", JSONArray().apply {
            installments.forEach { ins ->
                put(JSONObject().apply {
                    put("id", ins.id)
                    put("dueId", ins.dueId)
                    put("amountAed", ins.amountAed)
                    put("account", ins.account)
                    put("note", ins.note)
                    put("dateEpochDay", ins.dateEpochDay)
                    put("createdAtMillis", ins.createdAtMillis)
                })
            }
        })

        root.put("categoryHabits", JSONArray().apply {
            habits.forEach { h ->
                put(JSONObject().apply {
                    put("normalizedNote", h.normalizedNote)
                    put("category", h.category)
                    put("transactionType", h.transactionType)
                    put("usageCount", h.usageCount)
                    put("updatedAtMillis", h.updatedAtMillis)
                })
            }
        })

        return root.toString(2)
    }

    fun parseJsonBackup(rawJson: String): Result<ParsedBackupData> = runCatching {
        val root = JSONObject(rawJson)
        val appName = root.optString("app", "")
        if (appName != "VaultAED" && appName != "ClearLedger" && !root.has("transactions")) {
            throw IllegalArgumentException("This file is not a valid VaultAED backup.")
        }

        val exportedAt = root.optLong("exportedAtMillis", System.currentTimeMillis())

        val rates = root.optJSONObject("exchangeRates")?.let { r ->
            ExchangeRates(
                aedToInr = r.optDouble("aedToInr", 23.15),
                aedToUsd = r.optDouble("aedToUsd", 0.272294),
                updatedAtMillis = r.optLong("updatedAtMillis", 0L),
                isLiveOnline = r.optBoolean("isLiveOnline", false)
            )
        }

        val config = root.optJSONObject("accountConfig")?.let { c ->
            AccountConfigEntity(
                id = 1,
                cardOpeningAed = c.optDouble("cardOpeningAed", 0.0),
                cashOpeningAed = c.optDouble("cashOpeningAed", 0.0),
                savingsOpeningAed = c.optDouble("savingsOpeningAed", 0.0),
                openingDateEpochDay = c.optLong("openingDateEpochDay", DateUtils.todayEpochDay())
            )
        }

        val goals = buildList {
            val arr = root.optJSONArray("savingsGoals") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    SavingsGoalEntity(
                        id = o.optLong("id", 0L),
                        name = o.getString("name"),
                        targetAmountAed = o.getDouble("targetAmountAed"),
                        initialSavedAed = o.optDouble("initialSavedAed", 0.0),
                        note = o.optString("note", ""),
                        createdDateEpochDay = o.optLong("createdDateEpochDay", DateUtils.todayEpochDay())
                    )
                )
            }
        }

        val transactions = buildList {
            val arr = root.optJSONArray("transactions") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    TransactionEntity(
                        id = o.optLong("id", 0L),
                        type = o.getString("type"),
                        amountAed = o.getDouble("amountAed"),
                        category = o.optString("category", "Other"),
                        note = o.optString("note", ""),
                        account = o.optString("account", "CARD"),
                        toAccount = if (o.has("toAccount") && !o.isNull("toAccount")) o.getString("toAccount") else null,
                        savingsGoalId = if (o.has("savingsGoalId") && !o.isNull("savingsGoalId")) o.getLong("savingsGoalId") else null,
                        dateEpochDay = o.getLong("dateEpochDay"),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val dues = buildList {
            val arr = root.optJSONArray("dues") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    DueEntity(
                        id = o.optLong("id", 0L),
                        type = o.getString("type"),
                        personName = o.getString("personName"),
                        totalAmountAed = o.getDouble("totalAmountAed"),
                        account = o.optString("account", "CASH"),
                        note = o.optString("note", ""),
                        dateEpochDay = o.getLong("dateEpochDay"),
                        alreadySpentPastDebt = o.optBoolean("alreadySpentPastDebt", false),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val installments = buildList {
            val arr = root.optJSONArray("dueInstallments") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    DueInstallmentEntity(
                        id = o.optLong("id", 0L),
                        dueId = o.getLong("dueId"),
                        amountAed = o.getDouble("amountAed"),
                        account = o.optString("account", "CASH"),
                        note = o.optString("note", ""),
                        dateEpochDay = o.getLong("dateEpochDay"),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val habits = buildList {
            val arr = root.optJSONArray("categoryHabits") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    CategoryHabitEntity(
                        normalizedNote = o.getString("normalizedNote"),
                        category = o.getString("category"),
                        transactionType = o.optString("transactionType", "EXPENSE"),
                        usageCount = o.optInt("usageCount", 1),
                        updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        ParsedBackupData(
            exportedAtMillis = exportedAt,
            accountConfig = config,
            exchangeRates = rates,
            transactions = transactions,
            savingsGoals = goals,
            dues = dues,
            installments = installments,
            habits = habits
        )
    }

    fun buildCsvExport(
        transactions: List<TransactionEntity>,
        rates: ExchangeRates
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Date,Type,Category,Note,Account,ToAccount,Amount_AED,Amount_INR,Amount_USD")
        transactions.forEach { t ->
            val dateStr = DateUtils.formatIsoDate(t.dateEpochDay)
            val aed = String.format(Locale.US, "%.2f", t.amountAed)
            val inr = String.format(Locale.US, "%.2f", rates.fromAed(t.amountAed, CurrencyCode.INR))
            val usd = String.format(Locale.US, "%.2f", rates.fromAed(t.amountAed, CurrencyCode.USD))
            sb.appendLine(
                listOf(
                    csvEscape(dateStr),
                    csvEscape(t.type),
                    csvEscape(t.category),
                    csvEscape(t.note),
                    csvEscape(t.account),
                    csvEscape(t.toAccount.orEmpty()),
                    aed,
                    inr,
                    usd
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
