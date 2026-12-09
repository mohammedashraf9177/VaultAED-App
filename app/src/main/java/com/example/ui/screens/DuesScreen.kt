package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.data.local.DueEntity
import com.example.data.local.DueInstallmentEntity
import com.example.data.model.AccountType
import com.example.data.model.DueType
import com.example.data.model.DueWithInstallments
import com.example.ui.LedgerUiState
import com.example.ui.components.ClearLedgerDatePickerDialog
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.PrivacyAmountText
import com.example.ui.components.SolidDateSelectorField
import com.example.ui.components.SolidPrimaryButton
import com.example.ui.components.SolidSecondaryButton
import com.example.ui.components.SolidSegmentedControl
import com.example.ui.components.SolidTextField
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningTint
import com.example.ui.theme.ControlBorder
import com.example.ui.theme.CrispDivider
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.ExpenseCoralTint
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenTint
import com.example.ui.theme.MistSurface
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SolidWhite
import com.example.util.DateUtils

private enum class DuesFilter(val label: String) {
    ALL("All"),
    LENT("Lent"),
    BORROWED("Borrowed")
}

@Composable
fun DuesScreen(
    state: LedgerUiState,
    onSaveDue: (
        existingId: Long,
        type: DueType,
        personName: String,
        totalAmountDisplay: Double,
        account: AccountType,
        note: String,
        dateEpochDay: Long,
        alreadySpentPastDebt: Boolean
    ) -> Unit,
    onDeleteDue: (Long) -> Unit,
    onSaveInstallment: (
        existingId: Long,
        dueId: Long,
        amountDisplay: Double,
        account: AccountType,
        note: String,
        dateEpochDay: Long
    ) -> Unit,
    onDeleteInstallment: (Long) -> Unit
) {
    var selectedFilter by remember { mutableStateOf(DuesFilter.ALL) }
    var showAddDueDialog by remember { mutableStateOf(false) }
    var editingDue by remember { mutableStateOf<DueEntity?>(null) }
    var deletingDue by remember { mutableStateOf<DueEntity?>(null) }

    var addingInstallmentForDue by remember { mutableStateOf<DueWithInstallments?>(null) }
    var editingInstallmentPair by remember { mutableStateOf<Pair<DueWithInstallments, DueInstallmentEntity>?>(null) }
    var deletingInstallment by remember { mutableStateOf<DueInstallmentEntity?>(null) }

    val filteredDues = remember(state.duesWithInstallments, selectedFilter) {
        when (selectedFilter) {
            DuesFilter.ALL -> state.duesWithInstallments
            DuesFilter.LENT -> state.duesWithInstallments.filter { it.due.type == DueType.LENT.name }
            DuesFilter.BORROWED -> state.duesWithInstallments.filter { it.due.type == DueType.BORROWED.name }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Summary Strip (Lent vs Borrowed Outstanding)
        item {
            LiquidGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = IncomeGreenTint,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("To Receive (Lent)", style = MaterialTheme.typography.labelSmall, color = IncomeGreen)
                            PrivacyAmountText(
                                text = state.exchangeRates.format(state.totalLentOutstandingAed, state.selectedCurrency),
                                isHidden = state.isPrivacyHidden,
                                style = MaterialTheme.typography.titleLarge,
                                color = IncomeGreen
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ExpenseCoralTint,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("To Pay (Borrowed)", style = MaterialTheme.typography.labelSmall, color = ExpenseCoral)
                            PrivacyAmountText(
                                text = state.exchangeRates.format(state.totalBorrowedOutstandingAed, state.selectedCurrency),
                                isHidden = state.isPrivacyHidden,
                                style = MaterialTheme.typography.titleLarge,
                                color = ExpenseCoral
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                SolidSegmentedControl(
                    options = DuesFilter.entries,
                    selected = selectedFilter,
                    labelFor = { it.label },
                    onSelect = { selectedFilter = it }
                )

                Spacer(modifier = Modifier.height(12.dp))

                SolidPrimaryButton(
                    text = "Add Lent / Borrowed",
                    onClick = { showAddDueDialog = true },
                    icon = Icons.Rounded.Add,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_due_button")
                )
            }
        }

        // 2. Dues List
        if (filteredDues.isEmpty()) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No dues tracked",
                            style = MaterialTheme.typography.titleMedium,
                            color = ObsidianInk
                        )
                        Text(
                            text = "Record money you lent or borrowed, log partial repayment installments across dates, and edit any entry anytime.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                    }
                }
            }
        } else {
            items(filteredDues, key = { it.due.id }) { dueItem ->
                DueRecordCard(
                    dueItem = dueItem,
                    state = state,
                    onEditDue = { editingDue = dueItem.due },
                    onDeleteDue = { deletingDue = dueItem.due },
                    onAddInstallment = { addingInstallmentForDue = dueItem },
                    onEditInstallment = { ins -> editingInstallmentPair = dueItem to ins },
                    onDeleteInstallment = { ins -> deletingInstallment = ins }
                )
            }
        }
    }

    if (showAddDueDialog) {
        DueEditorDialog(
            existing = null,
            state = state,
            onSave = { type, person, total, account, note, date, pastDebt ->
                onSaveDue(0L, type, person, total, account, note, date, pastDebt)
                showAddDueDialog = false
            },
            onDismiss = { showAddDueDialog = false }
        )
    }

    editingDue?.let { due ->
        DueEditorDialog(
            existing = due,
            state = state,
            onSave = { type, person, total, account, note, date, pastDebt ->
                onSaveDue(due.id, type, person, total, account, note, date, pastDebt)
                editingDue = null
            },
            onDismiss = { editingDue = null }
        )
    }

    deletingDue?.let { due ->
        AlertDialog(
            onDismissRequest = { deletingDue = null },
            containerColor = SolidWhite,
            title = { Text("Delete Due Record?", color = ObsidianInk) },
            text = {
                Text(
                    "Delete the ${DueType.fromName(due.type).label.lowercase()} record for ${due.personName} along with all of its repayment installments?",
                    color = SlateInk
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDue(due.id)
                        deletingDue = null
                    }
                ) {
                    Text("Delete", color = ExpenseCoral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingDue = null }) {
                    Text("Cancel", color = MutedSlate)
                }
            }
        )
    }

    addingInstallmentForDue?.let { dueItem ->
        InstallmentEditorDialog(
            dueItem = dueItem,
            existing = null,
            state = state,
            onSave = { amt, account, note, date ->
                onSaveInstallment(0L, dueItem.due.id, amt, account, note, date)
                addingInstallmentForDue = null
            },
            onDismiss = { addingInstallmentForDue = null }
        )
    }

    editingInstallmentPair?.let { (dueItem, ins) ->
        InstallmentEditorDialog(
            dueItem = dueItem,
            existing = ins,
            state = state,
            onSave = { amt, account, note, date ->
                onSaveInstallment(ins.id, dueItem.due.id, amt, account, note, date)
                editingInstallmentPair = null
            },
            onDismiss = { editingInstallmentPair = null }
        )
    }

    deletingInstallment?.let { ins ->
        AlertDialog(
            onDismissRequest = { deletingInstallment = null },
            containerColor = SolidWhite,
            title = { Text("Delete Installment?", color = ObsidianInk) },
            text = {
                Text(
                    "Remove this repayment installment from ${DateUtils.formatShortDate(ins.dateEpochDay)}? The remaining due and account balance will recalculate.",
                    color = SlateInk
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteInstallment(ins.id)
                        deletingInstallment = null
                    }
                ) {
                    Text("Delete", color = ExpenseCoral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingInstallment = null }) {
                    Text("Cancel", color = MutedSlate)
                }
            }
        )
    }
}

@Composable
private fun DueRecordCard(
    dueItem: DueWithInstallments,
    state: LedgerUiState,
    onEditDue: () -> Unit,
    onDeleteDue: () -> Unit,
    onAddInstallment: () -> Unit,
    onEditInstallment: (DueInstallmentEntity) -> Unit,
    onDeleteInstallment: (DueInstallmentEntity) -> Unit
) {
    val due = dueItem.due
    val dueType = DueType.fromName(due.type)
    val accent = if (dueType == DueType.LENT) IncomeGreen else ExpenseCoral
    val accentTint = if (dueType == DueType.LENT) IncomeGreenTint else ExpenseCoralTint
    val progress = if (due.totalAmountAed > 0.0) {
        (dueItem.paidAed / due.totalAmountAed).toFloat().coerceIn(0f, 1f)
    } else 0f

    LiquidGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
        // Header row: Person + Type badge + Edit/Delete on Main Due Record
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = due.personName,
                        style = MaterialTheme.typography.titleLarge,
                        color = ObsidianInk
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (dueItem.isSettled) MistSurface else accentTint
                    ) {
                        Text(
                            text = if (dueItem.isSettled) "Settled" else dueType.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (dueItem.isSettled) MutedSlate else accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = "${AccountType.fromName(due.account).label} • ${DateUtils.formatShortDate(due.dateEpochDay)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )

                if (due.note.isNotBlank()) {
                    Text(
                        text = due.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateInk
                    )
                }

                if (dueType == DueType.BORROWED && due.alreadySpentPastDebt) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AmberWarningTint
                    ) {
                        Text(
                            text = "Past debt • Excluded from current balance & income",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberWarning,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row {
                IconButton(
                    onClick = onEditDue,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("edit_due_${due.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit due", tint = SlateInk, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onDeleteDue,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_due_${due.id}")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete due", tint = ExpenseCoral, modifier = Modifier.size(19.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { progress },
            color = if (dueItem.isSettled) IncomeGreen else accent,
            trackColor = MistSurface,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(99.dp))
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Total / Paid / Remaining amounts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DueAmountBox(
                label = "Total",
                amount = state.exchangeRates.format(due.totalAmountAed, state.selectedCurrency),
                isHidden = state.isPrivacyHidden,
                modifier = Modifier.weight(1f)
            )
            DueAmountBox(
                label = "Repaid",
                amount = state.exchangeRates.format(dueItem.paidAed, state.selectedCurrency),
                isHidden = state.isPrivacyHidden,
                modifier = Modifier.weight(1f)
            )
            DueAmountBox(
                label = "Remaining",
                amount = state.exchangeRates.format(dueItem.remainingAed, state.selectedCurrency),
                isHidden = state.isPrivacyHidden,
                highlight = !dueItem.isSettled,
                accent = accent,
                modifier = Modifier.weight(1f)
            )
        }

        // Individual Repayment Installments List (with full Edit & Delete on EVERY installment)
        if (dueItem.installments.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = CrispDivider)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Repayment Installments (${dueItem.installments.size})",
                style = MaterialTheme.typography.labelMedium,
                color = MutedSlate
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                dueItem.installments.forEach { ins ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SolidWhite,
                        border = BorderStroke(1.dp, ControlBorder.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${DateUtils.formatShortDate(ins.dateEpochDay)} • ${AccountType.fromName(ins.account).label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ObsidianInk
                                )
                                if (ins.note.isNotBlank()) {
                                    Text(
                                        text = ins.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlate
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                PrivacyAmountText(
                                    text = state.exchangeRates.format(ins.amountAed, state.selectedCurrency),
                                    isHidden = state.isPrivacyHidden,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ObsidianInk
                                )
                                IconButton(
                                    onClick = { onEditInstallment(ins) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("edit_installment_${ins.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Edit installment",
                                        tint = SlateInk,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteInstallment(ins) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("delete_installment_${ins.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete installment",
                                        tint = ExpenseCoral,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!dueItem.isSettled) {
            Spacer(modifier = Modifier.height(12.dp))
            SolidSecondaryButton(
                text = if (dueType == DueType.LENT) "Record Received Installment" else "Record Repayment Installment",
                onClick = onAddInstallment,
                icon = Icons.Rounded.Add,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_installment_${due.id}")
            )
        }
    }
}

@Composable
private fun DueAmountBox(
    label: String,
    amount: String,
    isHidden: Boolean,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    accent: androidx.compose.ui.graphics.Color = ObsidianInk
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SolidWhite.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, ControlBorder.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
            PrivacyAmountText(
                text = amount,
                isHidden = isHidden,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (highlight) accent else ObsidianInk
            )
        }
    }
}

@Composable
private fun DueEditorDialog(
    existing: DueEntity?,
    state: LedgerUiState,
    onSave: (
        type: DueType,
        personName: String,
        totalAmountDisplay: Double,
        account: AccountType,
        note: String,
        dateEpochDay: Long,
        alreadySpentPastDebt: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var dueType by remember { mutableStateOf(DueType.fromName(existing?.type)) }
    var personName by remember { mutableStateOf(existing?.personName.orEmpty()) }
    var totalAmountText by remember {
        mutableStateOf(
            existing?.let { state.exchangeRates.formatPlainInput(it.totalAmountAed, state.selectedCurrency) }.orEmpty()
        )
    }
    var account by remember { mutableStateOf(AccountType.fromName(existing?.account ?: AccountType.CASH.name)) }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    var dateEpochDay by remember { mutableLongStateOf(existing?.dateEpochDay ?: DateUtils.todayEpochDay()) }
    var alreadySpentPastDebt by remember { mutableStateOf(existing?.alreadySpentPastDebt ?: false) }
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
                    text = if (existing == null) "Add Due Record" else "Edit Due Record",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ObsidianInk
                )

                SolidSegmentedControl(
                    options = DueType.entries,
                    selected = dueType,
                    labelFor = { it.label },
                    onSelect = { dueType = it },
                    activeColor = if (dueType == DueType.LENT) IncomeGreen else ExpenseCoral
                )

                SolidTextField(
                    value = personName,
                    onValueChange = { personName = it },
                    label = "Person Name",
                    modifier = Modifier.testTag("due_person_input")
                )

                SolidTextField(
                    value = totalAmountText,
                    onValueChange = { totalAmountText = it },
                    label = "Total Amount (${state.selectedCurrency.code})",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("due_amount_input")
                )

                SolidDateSelectorField(
                    label = "Date",
                    formattedDate = DateUtils.formatShortDate(dateEpochDay),
                    onClick = { showDatePicker = true }
                )

                Text("Account", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                SolidSegmentedControl(
                    options = AccountType.entries,
                    selected = account,
                    labelFor = { it.label },
                    onSelect = { account = it }
                )

                SolidTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Note (optional)"
                )

                // Already-Spent Past Debt Option for Borrowed Records
                if (dueType == DueType.BORROWED) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberWarningTint.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("past_debt_checkbox_row")
                            .clickable { alreadySpentPastDebt = !alreadySpentPastDebt }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = alreadySpentPastDebt,
                                onCheckedChange = { alreadySpentPastDebt = it },
                                colors = CheckboxDefaults.colors(checkedColor = ObsidianInk)
                            )
                            Text(
                                text = "Already spent earlier — do not add to current Cash/Card balance or count as new income",
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianInk
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = MutedSlate)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SolidPrimaryButton(
                        text = if (existing == null) "Save" else "Update",
                        onClick = {
                            val total = totalAmountText.trim().toDoubleOrNull() ?: return@SolidPrimaryButton
                            if (personName.isBlank() || total <= 0.0) return@SolidPrimaryButton
                            onSave(
                                dueType,
                                personName,
                                total,
                                account,
                                note,
                                dateEpochDay,
                                if (dueType == DueType.BORROWED) alreadySpentPastDebt else false
                            )
                        },
                        modifier = Modifier.testTag("save_due_button")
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

@Composable
private fun InstallmentEditorDialog(
    dueItem: DueWithInstallments,
    existing: DueInstallmentEntity?,
    state: LedgerUiState,
    onSave: (amountDisplay: Double, account: AccountType, note: String, dateEpochDay: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val dueType = DueType.fromName(dueItem.due.type)
    var amountText by remember {
        mutableStateOf(
            if (existing != null) {
                state.exchangeRates.formatPlainInput(existing.amountAed, state.selectedCurrency)
            } else {
                state.exchangeRates.formatPlainInput(dueItem.remainingAed, state.selectedCurrency)
            }
        )
    }
    var account by remember {
        mutableStateOf(AccountType.fromName(existing?.account ?: dueItem.due.account))
    }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    var dateEpochDay by remember { mutableLongStateOf(existing?.dateEpochDay ?: DateUtils.todayEpochDay()) }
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
                    text = if (existing == null) "Add Installment • ${dueItem.due.personName}" else "Edit Installment",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ObsidianInk
                )
                Text(
                    text = if (dueType == DueType.LENT) {
                        "Amount received back into your selected account."
                    } else {
                        "Amount repaid from your selected account."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
                SolidTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = "Installment Amount (${state.selectedCurrency.code})",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("installment_amount_input")
                )
                SolidDateSelectorField(
                    label = "Repayment Date",
                    formattedDate = DateUtils.formatShortDate(dateEpochDay),
                    onClick = { showDatePicker = true }
                )
                Text("Account", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                SolidSegmentedControl(
                    options = AccountType.entries,
                    selected = account,
                    labelFor = { it.label },
                    onSelect = { account = it }
                )
                SolidTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Installment Note (optional)"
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
                        text = if (existing == null) "Record" else "Update",
                        onClick = {
                            val amt = amountText.trim().toDoubleOrNull() ?: return@SolidPrimaryButton
                            if (amt <= 0.0) return@SolidPrimaryButton
                            onSave(amt, account, note, dateEpochDay)
                        },
                        modifier = Modifier.testTag("save_installment_button")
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
