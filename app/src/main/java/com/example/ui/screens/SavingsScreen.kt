package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.SavingsGoalEntity
import com.example.data.model.AccountType
import com.example.data.model.SavingsGoalWithProgress
import com.example.data.model.TransactionType
import com.example.ui.LedgerUiState
import com.example.ui.components.ClearLedgerDatePickerDialog
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.PrivacyAmountText
import com.example.ui.components.SolidDateSelectorField
import com.example.ui.components.SolidPrimaryButton
import com.example.ui.components.SolidSecondaryButton
import com.example.ui.components.SolidSegmentedControl
import com.example.ui.components.SolidTextField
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
fun SavingsScreen(
    state: LedgerUiState,
    onSaveGoal: (existingId: Long, name: String, targetDisplay: Double, initialSavedDisplay: Double, note: String, dateEpochDay: Long) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onSaveAsideToGoal: (goalId: Long, goalName: String, fromAccount: AccountType, amountDisplay: Double, note: String, dateEpochDay: Long) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var deletingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var depositingGoal by remember { mutableStateOf<SavingsGoalWithProgress?>(null) }

    val totalTargetAed = remember(state.savingsGoals) {
        state.savingsGoals.sumOf { it.goal.targetAmountAed }
    }
    val totalAllocatedSavedAed = remember(state.savingsGoals) {
        state.savingsGoals.sumOf { it.totalSavedAed }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Savings Overview Glass Card
        item {
            LiquidGlassCard(strong = true, contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Savings Account Balance",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        PrivacyAmountText(
                            text = state.exchangeRates.format(state.balances.savingsAed, state.selectedCurrency),
                            isHidden = state.isPrivacyHidden,
                            style = MaterialTheme.typography.displayMedium,
                            color = SavingsBlue
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SavingsBlue.copy(alpha = 0.12f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Savings,
                                contentDescription = "Savings",
                                tint = SavingsBlue,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bucket Targets", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        PrivacyAmountText(
                            text = state.exchangeRates.format(totalTargetAed, state.selectedCurrency),
                            isHidden = state.isPrivacyHidden,
                            style = MaterialTheme.typography.titleMedium,
                            color = ObsidianInk
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Allocated Saved", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        PrivacyAmountText(
                            text = state.exchangeRates.format(totalAllocatedSavedAed, state.selectedCurrency),
                            isHidden = state.isPrivacyHidden,
                            style = MaterialTheme.typography.titleMedium,
                            color = IncomeGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SolidPrimaryButton(
                    text = "New Savings Goal",
                    onClick = { showCreateDialog = true },
                    icon = Icons.Rounded.Add,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_savings_goal_button")
                )
            }
        }

        // 2. Named Savings Buckets
        if (state.savingsGoals.isEmpty()) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No savings buckets yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = ObsidianInk
                        )
                        Text(
                            text = "Create named buckets like Emergency, Home, or a planned purchase to track Target, Saved, and Remaining cleanly.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                    }
                }
            }
        } else {
            items(state.savingsGoals, key = { it.goal.id }) { item ->
                SavingsGoalCard(
                    item = item,
                    state = state,
                    onDeposit = { depositingGoal = item },
                    onEdit = { editingGoal = item.goal },
                    onDelete = { deletingGoal = item.goal }
                )
            }
        }
    }

    if (showCreateDialog) {
        SavingsGoalEditorDialog(
            existing = null,
            state = state,
            onSave = { name, target, initialSaved, note, date ->
                onSaveGoal(0L, name, target, initialSaved, note, date)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    editingGoal?.let { goal ->
        SavingsGoalEditorDialog(
            existing = goal,
            state = state,
            onSave = { name, target, initialSaved, note, date ->
                onSaveGoal(goal.id, name, target, initialSaved, note, date)
                editingGoal = null
            },
            onDismiss = { editingGoal = null }
        )
    }

    depositingGoal?.let { item ->
        SaveAsideToGoalDialog(
            item = item,
            state = state,
            onSave = { fromAcc, amt, note, date ->
                onSaveAsideToGoal(item.goal.id, item.goal.name, fromAcc, amt, note, date)
                depositingGoal = null
            },
            onDismiss = { depositingGoal = null }
        )
    }

    deletingGoal?.let { goal ->
        AlertDialog(
            onDismissRequest = { deletingGoal = null },
            containerColor = SolidWhite,
            title = { Text("Delete Savings Goal?", color = ObsidianInk) },
            text = {
                Text(
                    "Remove the \"${goal.name}\" bucket? Existing savings transactions remain in your Savings account.",
                    color = SlateInk
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteGoal(goal.id)
                        deletingGoal = null
                    }
                ) {
                    Text("Delete", color = ExpenseCoral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingGoal = null }) {
                    Text("Cancel", color = MutedSlate)
                }
            }
        )
    }
}

@Composable
private fun SavingsGoalCard(
    item: SavingsGoalWithProgress,
    state: LedgerUiState,
    onDeposit: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val pctText = String.format(Locale.US, "%.0f%%", item.progress * 100f)

    LiquidGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.goal.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = ObsidianInk
                )
                if (item.goal.note.isNotBlank()) {
                    Text(
                        text = item.goal.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SavingsBlue.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = pctText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = SavingsBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit goal", tint = SlateInk, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete goal", tint = ExpenseCoral, modifier = Modifier.size(19.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { item.progress },
            color = if (item.remainingAed <= 0.005) IncomeGreen else SavingsBlue,
            trackColor = MistSurface,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp))
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GoalStatColumn(
                label = "Target",
                amount = state.exchangeRates.format(item.goal.targetAmountAed, state.selectedCurrency),
                isHidden = state.isPrivacyHidden,
                modifier = Modifier.weight(1f)
            )
            GoalStatColumn(
                label = "Saved",
                amount = state.exchangeRates.format(item.totalSavedAed, state.selectedCurrency),
                isHidden = state.isPrivacyHidden,
                modifier = Modifier.weight(1f)
            )
            GoalStatColumn(
                label = "Remaining",
                amount = state.exchangeRates.format(item.remainingAed, state.selectedCurrency),
                isHidden = state.isPrivacyHidden,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        SolidSecondaryButton(
            text = "Save Aside to ${item.goal.name}",
            onClick = onDeposit,
            icon = Icons.Rounded.Add,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun GoalStatColumn(
    label: String,
    amount: String,
    isHidden: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SolidWhite.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, ControlBorder.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
            PrivacyAmountText(
                text = amount,
                isHidden = isHidden,
                style = MaterialTheme.typography.titleSmall,
                color = ObsidianInk
            )
        }
    }
}

@Composable
private fun SavingsGoalEditorDialog(
    existing: SavingsGoalEntity?,
    state: LedgerUiState,
    onSave: (name: String, targetDisplay: Double, initialSavedDisplay: Double, note: String, dateEpochDay: Long) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var targetText by remember {
        mutableStateOf(
            existing?.let { state.exchangeRates.formatPlainInput(it.targetAmountAed, state.selectedCurrency) }.orEmpty()
        )
    }
    var initialSavedText by remember {
        mutableStateOf(
            existing?.let { state.exchangeRates.formatPlainInput(it.initialSavedAed, state.selectedCurrency) } ?: "0.00"
        )
    }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    val dateEpochDay = existing?.createdDateEpochDay ?: DateUtils.todayEpochDay()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SolidWhite,
            border = BorderStroke(1.dp, ControlBorder),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (existing == null) "New Savings Goal" else "Edit Savings Goal",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ObsidianInk
                )
                SolidTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Goal Name (e.g. Emergency, Home)"
                )
                SolidTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = "Target Amount (${state.selectedCurrency.code})",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                SolidTextField(
                    value = initialSavedText,
                    onValueChange = { initialSavedText = it },
                    label = "Starting Saved Amount (${state.selectedCurrency.code})",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                SolidTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Note (optional)"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = MutedSlate)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SolidPrimaryButton(
                        text = if (existing == null) "Create" else "Update",
                        onClick = {
                            val target = targetText.trim().toDoubleOrNull() ?: return@SolidPrimaryButton
                            if (name.isBlank() || target <= 0.0) return@SolidPrimaryButton
                            val initSaved = initialSavedText.trim().toDoubleOrNull() ?: 0.0
                            onSave(name, target, initSaved, note, dateEpochDay)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SaveAsideToGoalDialog(
    item: SavingsGoalWithProgress,
    state: LedgerUiState,
    onSave: (fromAccount: AccountType, amountDisplay: Double, note: String, dateEpochDay: Long) -> Unit,
    onDismiss: () -> Unit
) {
    var fromAccount by remember { mutableStateOf(AccountType.CARD) }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("Save for ${item.goal.name}") }
    var dateEpochDay by remember { mutableLongStateOf(DateUtils.todayEpochDay()) }
    var showDatePicker by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SolidWhite,
            border = BorderStroke(1.dp, ControlBorder),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Save Aside • ${item.goal.name}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ObsidianInk
                )
                Text(
                    text = "Moves funds from Card or Cash into Savings and allocates to this bucket.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
                SolidSegmentedControl(
                    options = listOf(AccountType.CARD, AccountType.CASH),
                    selected = fromAccount,
                    labelFor = { "From ${it.label}" },
                    onSelect = { fromAccount = it }
                )
                SolidTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = "Amount (${state.selectedCurrency.code})",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                SolidDateSelectorField(
                    label = "Date",
                    formattedDate = DateUtils.formatShortDate(dateEpochDay),
                    onClick = { showDatePicker = true }
                )
                SolidTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = "Note"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = MutedSlate)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SolidPrimaryButton(
                        text = "Save Aside",
                        onClick = {
                            val amt = amountText.trim().toDoubleOrNull() ?: return@SolidPrimaryButton
                            if (amt <= 0.0) return@SolidPrimaryButton
                            onSave(fromAccount, amt, noteText, dateEpochDay)
                        }
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        ClearLedgerDatePickerDialog(
            initialEpochDay = dateEpochDay,
            onDateSelected = { dateEpochDay = it },
            onDismiss = { showDatePicker = false }
        )
    }
}
