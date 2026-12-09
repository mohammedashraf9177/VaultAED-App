package com.example.data.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.data.local.CategoryHabitEntity
import com.example.data.model.LedgerCategories
import com.example.data.model.TransactionType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "SmartCategorizer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

sealed interface CategorizationResult {
    data class FromHabit(val category: String, val matchedNote: String) : CategorizationResult
    data class FromAi(val category: String) : CategorizationResult
    data object OfflineNoHabit : CategorizationResult
    data class AiError(val message: String) : CategorizationResult
}

/**
 * Hybrid transaction categorizer:
 * 1. Instant local habit memory lookup (works 100% offline).
 * 2. When online and no local habit matches, invokes Gemini via Firebase AI Logic
 *    with strict enum JSON schema and split-timeout failover.
 */
class SmartCategorizer(private val context: Context) {

    fun normalizeNote(raw: String): String =
        raw.trim().lowercase().replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun matchLocalHabit(
        rawNote: String,
        type: TransactionType,
        habits: List<CategoryHabitEntity>
    ): CategorizationResult.FromHabit? {
        val normalized = normalizeNote(rawNote)
        if (normalized.length < 2) return null

        val typeHabits = habits.filter { it.transactionType == type.name }
        if (typeHabits.isEmpty()) return null

        // 1. Exact normalized match
        typeHabits.firstOrNull { it.normalizedNote == normalized }?.let {
            return CategorizationResult.FromHabit(it.category, it.normalizedNote)
        }

        // 2. Token / phrase match against learned notes (prioritize stronger token overlap & usage)
        val inputTokens = normalized.split(" ").filter { it.length >= 2 }.toSet()
        var bestMatch: CategoryHabitEntity? = null
        var bestScore = 0

        for (habit in typeHabits) {
            val habitNote = habit.normalizedNote
            if (habitNote.length < 2) continue
            val habitTokens = habitNote.split(" ").filter { it.length >= 2 }.toSet()

            val score = when {
                normalized.contains(habitNote) -> habitNote.length * 10 + habit.usageCount
                habitNote.contains(normalized) && normalized.length >= 3 -> normalized.length * 8 + habit.usageCount
                else -> {
                    val overlap = inputTokens.intersect(habitTokens)
                    if (overlap.isNotEmpty()) {
                        overlap.sumOf { it.length } * 6 + habit.usageCount
                    } else {
                        0
                    }
                }
            }
            if (score > bestScore) {
                bestScore = score
                bestMatch = habit
            }
        }

        return bestMatch?.let {
            CategorizationResult.FromHabit(it.category, it.normalizedNote)
        }
    }

    fun isNetworkOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun buildSchema(categories: List<String>) = Schema.obj(
        properties = mapOf(
            "category" to Schema.enumeration(
                values = categories,
                description = "The single most accurate financial category for the transaction note."
            )
        )
    )

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        categories: List<String>,
        type: TransactionType
    ): GenerativeModel {
        val systemText = when (type) {
            TransactionType.EXPENSE -> """
                You classify personal expense notes into exactly one category from the allowed list.
                Examples:
                - tea, chai, coffee, samosa, shawarma, biryani, lunch, cafe, restaurant -> Food & Dining
                - supermarket, grocery, milk, bread, vegetables, lulu, carrefour, dmart -> Groceries
                - metro, nol card, taxi, uber, careem, petrol, fuel, bus, parking, auto -> Transport
                - mobile recharge, wifi, electricity, dewa, etisalat, du, airtel, jio, water bill -> Bills & Recharge
                - clothes, shoes, amazon, electronics, mall -> Shopping
                - pharmacy, clinic, doctor, medicine, hospital -> Health
                - rent, maintenance, furniture, home repair -> Housing
                - movie, cinema, netflix, spotify, game -> Entertainment
                Return only JSON matching the schema.
            """.trimIndent()

            else -> """
                You classify personal income notes into exactly one category from the allowed list.
                Examples:
                - monthly salary, paycheck, bonus -> Salary
                - client project, consulting, freelance -> Freelance
                - cashback, return, refund -> Refund
                Return only JSON matching the schema.
            """.trimIndent()
        }

        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = buildSchema(categories)
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemText) }
        )
    }

    private val primaryExpenseModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, LedgerCategories.expenseCategories, TransactionType.EXPENSE)
    }
    private val fallbackExpenseModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, LedgerCategories.expenseCategories, TransactionType.EXPENSE)
    }
    private val primaryIncomeModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, LedgerCategories.incomeCategories, TransactionType.INCOME)
    }
    private val fallbackIncomeModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, LedgerCategories.incomeCategories, TransactionType.INCOME)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun categorizeOnline(
        rawNote: String,
        type: TransactionType
    ): CategorizationResult {
        if (type != TransactionType.EXPENSE && type != TransactionType.INCOME) {
            return CategorizationResult.FromAi(LedgerCategories.categoriesFor(type).first())
        }
        if (!isNetworkOnline()) {
            return CategorizationResult.OfflineNoHabit
        }

        val validCategories = LedgerCategories.categoriesFor(type)
        val primary = if (type == TransactionType.EXPENSE) primaryExpenseModel else primaryIncomeModel
        val fallback = if (type == TransactionType.EXPENSE) fallbackExpenseModel else fallbackIncomeModel

        return try {
            val jsonString = runWithFallback(primary, fallback) { model ->
                val buffer = StringBuilder()
                model.generateContentStream("Transaction note: \"$rawNote\"").collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                CategorizationResult.AiError("AI returned an empty categorization response.")
            } else {
                val json = JSONObject(jsonString)
                val picked = json.optString("category", "")
                if (picked in validCategories) {
                    CategorizationResult.FromAi(picked)
                } else {
                    CategorizationResult.AiError("AI returned unrecognized category.")
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI categorization timed out", e)
            CategorizationResult.AiError("AI categorization timed out. Select a category manually to save it for offline use.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI categorization failed", e)
            CategorizationResult.AiError(e.localizedMessage ?: "Unable to reach AI categorizer.")
        }
    }
}
