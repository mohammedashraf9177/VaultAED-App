package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.model.AccountType
import com.example.data.model.TransactionType
import com.example.ui.LedgerUiState
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.PrivacyAmountText
import com.example.ui.components.categoryVisual
import com.example.ui.theme.ControlBorder
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MistSurface
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.SavingsBlue
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SolidWhite
import com.example.util.DateUtils
import java.util.Locale

@Composable
fun MonthsScreen(
    state: LedgerUiState,
    onSaveTransaction: (
        existingId: Long,
        type: TransactionType,
        amountDisplay: Double,
        category: String,
        note: String,
        account: AccountType,
        toAccount: AccountType?,
        savingsGoalId: Long?,
        dateEpochDay: Long
    ) -> Unit,
    onDeleteTransaction: (Long) -> Unit
) {
    val initialYm = remember { DateUtils.currentYearMonth() }
    var selectedYear by remember { mutableIntStateOf(initialYm.first) }
    var selectedMonth by remember { mutableIntStateOf(initialYm.second) }
    var selectedEpochDay by remember { mutableLongStateOf(DateUtils.todayEpochDay()) }

    var editingRecord by remember { mutableStateOf<TransactionEntity?>(null) }
    var deletingRecord by remember { mutableStateOf<TransactionEntity?>(null) }

    val monthTransactions = remember(state.transactions, selectedYear, selectedMonth) {
        state.transactions.filter { tx ->
            val (y, m, _) = DateUtils.yearMonthDay(tx.dateEpochDay)
            y == selectedYear && m == selectedMonth
        }
    }

    val monthlyIncomeAed = remember(monthTransactions) {
        monthTransactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountAed }
    }
    val monthlySpentAed = remember(monthTransactions) {
        monthTransactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountAed }
    }
    val monthlySavedAed = remember(monthTransactions) {
        monthTransactions.filter { it.type == TransactionType.SAVE_ASIDE.name }.sumOf { it.amountAed }
    }

    val categoryBreakdown = remember(monthTransactions) {
        monthTransactions
            .filter { it.type == TransactionType.EXPENSE.name }
            .groupBy { it.category }
            .map { (cat, list) -> cat to list.sumOf { it.amountAed } }
            .sortedByDescending { it.second }
    }

    val txByDay = remember(monthTransactions) {
        monthTransactions.groupBy { it.dateEpochDay }
    }

    val selectedDayRecords = remember(state.transactions, selectedEpochDay) {
        state.transactions.filter { it.dateEpochDay == selectedEpochDay }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Month Selector
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SolidWhite,
                border = BorderStroke(1.dp, ControlBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MistSurface,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("month_prev_button")
                            .clickable {
                                val (ny, nm) = DateUtils.shiftMonth(selectedYear, selectedMonth, -1)
                                selectedYear = ny
                                selectedMonth = nm
                                selectedEpochDay = DateUtils.epochDayOf(ny, nm, 1)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous month",
                                tint = ObsidianInk
                            )
                        }
                    }

                    Text(
                        text = DateUtils.formatMonthYear(selectedYear, selectedMonth),
                        style = MaterialTheme.typography.titleLarge,
                        color = ObsidianInk,
                        modifier = Modifier.testTag("month_selector_label")
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MistSurface,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("month_next_button")
                            .clickable {
                                val (ny, nm) = DateUtils.shiftMonth(selectedYear, selectedMonth, 1)
                                selectedYear = ny
                                selectedMonth = nm
                                selectedEpochDay = DateUtils.epochDayOf(ny, nm, 1)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next month",
                                tint = ObsidianInk
                            )
                        }
                    }
                }
            }
        }

        // 2. Monthly Totals (Income / Spent / Saved)
        item {
            LiquidGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MonthMetricTile(
                        label = "Income",
                        amount = state.exchangeRates.format(monthlyIncomeAed, state.selectedCurrency),
                        accent = IncomeGreen,
                        isHidden = state.isPrivacyHidden,
                        modifier = Modifier.weight(1f)
                    )
                    MonthMetricTile(
                        label = "Spent",
                        amount = state.exchangeRates.format(monthlySpentAed, state.selectedCurrency),
                        accent = ExpenseCoral,
                        isHidden = state.isPrivacyHidden,
                        modifier = Modifier.weight(1f)
                    )
                    MonthMetricTile(
                        label = "Saved",
                        amount = state.exchangeRates.format(monthlySavedAed, state.selectedCurrency),
                        accent = SavingsBlue,
                        isHidden = state.isPrivacyHidden,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Interactive Calendar View
        item {
            LiquidGlassCard(strong = true, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Calendar",
                        style = MaterialTheme.typography.titleLarge,
                        color = ObsidianInk
                    )
                    Text(
                        text = "Tap a date to view entries",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Day of week headers
                val weekDays = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekDays.forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val daysCount = DateUtils.daysInMonth(selectedYear, selectedMonth)
                val firstOffset = DateUtils.firstDayOfWeekInMonth(selectedYear, selectedMonth)
                val totalCells = ((firstOffset + daysCount + 6) / 7) * 7
                val todayEpoch = DateUtils.todayEpochDay()

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (weekStart in 0 until totalCells step 7) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (col in 0 until 7) {
                                val cellIndex = weekStart + col
                                val dayNum = cellIndex - firstOffset + 1
                                if (dayNum in 1..daysCount) {
                                    val cellEpoch = DateUtils.epochDayOf(selectedYear, selectedMonth, dayNum)
                                    val dayTxs = txByDay[cellEpoch].orEmpty()
                                    val isSelected = cellEpoch == selectedEpochDay
                                    val isToday = cellEpoch == todayEpoch
                                    val hasExpense = dayTxs.any { it.type == TransactionType.EXPENSE.name }
                                    val hasIncome = dayTxs.any { it.type == TransactionType.INCOME.name }
                                    val hasSaved = dayTxs.any {
                                        it.type == TransactionType.SAVE_ASIDE.name || it.type == TransactionType.TRANSFER.name
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    isSelected -> ObsidianInk
                                                    isToday -> MistSurface
                                                    dayTxs.isNotEmpty() -> SolidWhite.copy(alpha = 0.85f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .testTag("calendar_day_$dayNum")
                                            .clickable { selectedEpochDay = cellEpoch },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = if (isSelected) SolidWhite else ObsidianInk
                                            )
                                            if (dayTxs.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    if (hasExpense) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSelected) SolidWhite else ExpenseCoral)
                                                        )
                                                    }
                                                    if (hasIncome) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSelected) SolidWhite else IncomeGreen)
                                                        )
                                                    }
                                                    if (hasSaved) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSelected) SolidWhite else SavingsBlue)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Selected Date Entries
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Entries on ${DateUtils.formatShortDate(selectedEpochDay)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ObsidianInk
                )
                Text(
                    text = "${selectedDayRecords.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate
                )
            }
        }

        if (selectedDayRecords.isEmpty()) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "No entries recorded on ${DateUtils.formatShortDate(selectedEpochDay)}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }
        } else {
            items(selectedDayRecords, key = { "cal_${it.id}" }) { tx ->
                TransactionRecordRow(
                    tx = tx,
                    state = state,
                    onEdit = { editingRecord = tx },
                    onDelete = { deletingRecord = tx }
                )
            }
        }

        // 5. Category-Wise Breakdown Progress Bars
        item {
            LiquidGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Spending Breakdown",
                    style = MaterialTheme.typography.titleLarge,
                    color = ObsidianInk
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (categoryBreakdown.isEmpty()) {
                    Text(
                        text = "No expenses logged in ${DateUtils.formatMonthYear(selectedYear, selectedMonth)}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        categoryBreakdown.forEach { (category, amountAed) ->
                            val share = if (monthlySpentAed > 0.0) (amountAed / monthlySpentAed).toFloat().coerceIn(0f, 1f) else 0f
                            val (_, tint) = categoryVisual(category)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CategoryIconBadge(category = category, size = 32.dp)
                                        Column {
                                            Text(
                                                text = category,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = ObsidianInk
                                            )
                                            Text(
                                                text = String.format(Locale.US, "%.0f%% of spent", share * 100f),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MutedSlate
                                            )
                                        }
                                    }
                                    PrivacyAmountText(
                                        text = state.exchangeRates.format(amountAed, state.selectedCurrency),
                                        isHidden = state.isPrivacyHidden,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ObsidianInk
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { share },
                                    color = tint,
                                    trackColor = MistSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingRecord?.let { record ->
        EditTransactionDialog(
            record = record,
            state = state,
            onSave = { type, amt, cat, note, acc, toAcc, goalId, date ->
                onSaveTransaction(record.id, type, amt, cat, note, acc, toAcc, goalId, date)
                editingRecord = null
            },
            onDismiss = { editingRecord = null }
        )
    }

    deletingRecord?.let { record ->
        AlertDialog(
            onDismissRequest = { deletingRecord = null },
            containerColor = SolidWhite,
            title = { Text("Delete Record?", color = ObsidianInk) },
            text = {
                Text(
                    "Remove \"${record.note.ifBlank { record.category }}\"?",
                    color = SlateInk
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(record.id)
                        deletingRecord = null
                    }
                ) {
                    Text("Delete", color = ExpenseCoral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingRecord = null }) {
                    Text("Cancel", color = MutedSlate)
                }
            }
        )
    }
}

@Composable
private fun MonthMetricTile(
    label: String,
    amount: String,
    accent: Color,
    isHidden: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SolidWhite.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, ControlBorder.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate
            )
            PrivacyAmountText(
                text = amount,
                isHidden = isHidden,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}
