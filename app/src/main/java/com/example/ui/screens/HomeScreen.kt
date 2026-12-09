package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.TransactionEntity
import com.example.data.model.AccountType
import com.example.data.model.LedgerCategories
import com.example.data.model.SavingsGoalWithProgress
import com.example.data.model.TransactionType
import com.example.ui.CategorizerBadgeState
import com.example.ui.LedgerUiState
import com.example.ui.SmartCategoryUiStatus
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.ClearLedgerDatePickerDialog
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.PrivacyAmountText
import com.example.ui.components.SolidDateSelectorField
import com.example.ui.components.SolidPrimaryButton
import com.example.ui.components.SolidSegmentedControl
import com.example.ui.components.SolidTextField
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ControlBorder
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MistSurface
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.SavingsBlue
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SolidWhite
import com.example.ui.theme.TransferIndigo
import com.example.util.DateUtils

@Composable
fun HomeScreen(
    state: LedgerUiState,
    smartCategoryStatus: SmartCategoryUiStatus,
    onNoteChanged: (String, TransactionType, (String) -> Unit) -> Unit,
    onTriggerAiNow: (String, TransactionType, (String) -> Unit) -> Unit,
    onResetSmartCategory: () -> Unit,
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
    // Fast Entry Form State persisted across config changes, IME events, and tab switches
    var entryTypeName by rememberSaveable { mutableStateOf(TransactionType.EXPENSE.name) }
    val entryType = remember(entryTypeName) { TransactionType.fromName(entryTypeName) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var noteText by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(LedgerCategories.expenseCategories.first()) }
    var selectedAccountName by rememberSaveable { mutableStateOf(AccountType.CARD.name) }
    val selectedAccount = remember(selectedAccountName) { AccountType.fromName(selectedAccountName) }
    var selectedToAccountName by rememberSaveable { mutableStateOf(AccountType.CASH.name) }
    val selectedToAccount = remember(selectedToAccountName) { AccountType.fromName(selectedToAccountName) }
    var selectedGoalId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedDateEpochDay by rememberSaveable { mutableLongStateOf(DateUtils.todayEpochDay()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    // Search & Type Filter State
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterTypeName by rememberSaveable { mutableStateOf<String?>(null) }
    val filterType = remember(filterTypeName) { filterTypeName?.let { TransactionType.fromName(it) } }

    // Edit & Delete Dialog State
    var editingRecord by remember { mutableStateOf<TransactionEntity?>(null) }
    var deletingRecord by remember { mutableStateOf<TransactionEntity?>(null) }

    val filteredRecords = remember(state.transactions, searchQuery, filterType) {
        val q = searchQuery.trim().lowercase()
        state.transactions.filter { tx ->
            val typeMatches = filterType == null || tx.type == filterType?.name
            val searchMatches = q.isEmpty() ||
                tx.note.lowercase().contains(q) ||
                tx.category.lowercase().contains(q) ||
                tx.account.lowercase().contains(q) ||
                DateUtils.formatShortDate(tx.dateEpochDay).lowercase().contains(q)
            typeMatches && searchMatches
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Compact Liquid Glass Account Summary Strip
        item {
            LiquidGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Total Balance",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate
                )
                Spacer(modifier = Modifier.height(2.dp))
                PrivacyAmountText(
                    text = state.exchangeRates.format(state.balances.totalAed, state.selectedCurrency),
                    isHidden = state.isPrivacyHidden,
                    style = MaterialTheme.typography.displayMedium,
                    color = ObsidianInk,
                    modifier = Modifier.testTag("home_total_balance")
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccountMiniTile(
                        label = "Card",
                        amount = state.exchangeRates.format(state.balances.cardAed, state.selectedCurrency),
                        isHidden = state.isPrivacyHidden,
                        modifier = Modifier.weight(1f)
                    )
                    AccountMiniTile(
                        label = "Cash",
                        amount = state.exchangeRates.format(state.balances.cashAed, state.selectedCurrency),
                        isHidden = state.isPrivacyHidden,
                        modifier = Modifier.weight(1f)
                    )
                    AccountMiniTile(
                        label = "Savings",
                        amount = state.exchangeRates.format(state.balances.savingsAed, state.selectedCurrency),
                        isHidden = state.isPrivacyHidden,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. Fast Logging Card (Glass container with Solid Opaque Controls)
        item {
            LiquidGlassCard(strong = true, contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Quick Entry",
                    style = MaterialTheme.typography.titleLarge,
                    color = ObsidianInk
                )
                Spacer(modifier = Modifier.height(12.dp))

                SolidSegmentedControl(
                    options = TransactionType.entries,
                    selected = entryType,
                    labelFor = { it.label },
                    onSelect = { newType ->
                        entryTypeName = newType.name
                        selectedCategory = LedgerCategories.categoriesFor(newType).first()
                        if (newType == TransactionType.SAVE_ASIDE && selectedAccount == AccountType.SAVINGS) {
                            selectedAccountName = AccountType.CARD.name
                        }
                        if (newType == TransactionType.TRANSFER && selectedToAccount == selectedAccount) {
                            selectedToAccountName = AccountType.entries.first { it != selectedAccount }.name
                        }
                        formError = null
                        onResetSmartCategory()
                    },
                    activeColor = when (entryType) {
                        TransactionType.EXPENSE -> ExpenseCoral
                        TransactionType.INCOME -> IncomeGreen
                        TransactionType.SAVE_ASIDE -> SavingsBlue
                        TransactionType.TRANSFER -> TransferIndigo
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    SolidTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it
                            formError = null
                        },
                        label = "Amount (${state.selectedCurrency.code})",
                        placeholder = "0.00",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("quick_entry_amount")
                    )

                    SolidDateSelectorField(
                        label = "Date",
                        formattedDate = DateUtils.formatDayLabel(selectedDateEpochDay),
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .weight(0.95f)
                            .padding(top = 6.dp),
                        testTag = "quick_entry_date"
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Note Input with Hybrid AI + Offline Habit Auto-Categorization
                SolidTextField(
                    value = noteText,
                    onValueChange = { newNote ->
                        noteText = newNote
                        onNoteChanged(newNote, entryType) { suggested ->
                            selectedCategory = suggested
                        }
                    },
                    label = when (entryType) {
                        TransactionType.EXPENSE -> "Note (e.g. tea, samosa, metro, grocery)"
                        TransactionType.INCOME -> "Note (e.g. salary, freelance, refund)"
                        TransactionType.SAVE_ASIDE -> "Note (optional)"
                        TransactionType.TRANSFER -> "Transfer note (optional)"
                    },
                    trailingIcon = if (entryType == TransactionType.EXPENSE || entryType == TransactionType.INCOME) {
                        {
                            IconButton(
                                onClick = {
                                    onTriggerAiNow(noteText, entryType) { suggested ->
                                        selectedCategory = suggested
                                    }
                                },
                                modifier = Modifier.testTag("smart_categorize_trigger")
                            ) {
                                if (smartCategoryStatus.state == CategorizerBadgeState.CHECKING_AI) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = ObsidianInk
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "Auto-categorize note",
                                        tint = ObsidianInk,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    } else null,
                    modifier = Modifier.testTag("quick_entry_note")
                )

                // Subtle AI / Habit Status Line
                if (smartCategoryStatus.state != CategorizerBadgeState.IDLE &&
                    (entryType == TransactionType.EXPENSE || entryType == TransactionType.INCOME)
                ) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val badgeColor = when (smartCategoryStatus.state) {
                        CategorizerBadgeState.MATCHED_HABIT -> IncomeGreen
                        CategorizerBadgeState.MATCHED_AI -> SavingsBlue
                        CategorizerBadgeState.CHECKING_AI -> MutedSlate
                        CategorizerBadgeState.OFFLINE_NO_HABIT -> AmberWarning
                        CategorizerBadgeState.ERROR -> ExpenseCoral
                        CategorizerBadgeState.IDLE -> MutedSlate
                    }
                    Text(
                        text = smartCategoryStatus.detail.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Category Dropdown (Expense / Income)
                if (entryType == TransactionType.EXPENSE || entryType == TransactionType.INCOME) {
                    SolidCategoryDropdown(
                        label = "Category",
                        selected = selectedCategory,
                        options = LedgerCategories.categoriesFor(entryType),
                        onSelect = { selectedCategory = it },
                        modifier = Modifier.testTag("quick_entry_category")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Savings Goal Picker (Save Aside)
                if (entryType == TransactionType.SAVE_ASIDE && state.savingsGoals.isNotEmpty()) {
                    SolidGoalDropdown(
                        goals = state.savingsGoals,
                        selectedGoalId = selectedGoalId,
                        onSelect = { selectedGoalId = it }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Account Selector(s)
                val availableSourceAccounts = if (entryType == TransactionType.SAVE_ASIDE) {
                    listOf(AccountType.CARD, AccountType.CASH)
                } else {
                    AccountType.entries
                }

                Text(
                    text = when (entryType) {
                        TransactionType.TRANSFER -> "From Account"
                        TransactionType.SAVE_ASIDE -> "Move From"
                        else -> "Account"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate
                )
                Spacer(modifier = Modifier.height(6.dp))
                SolidSegmentedControl(
                    options = availableSourceAccounts,
                    selected = if (selectedAccount in availableSourceAccounts) selectedAccount else availableSourceAccounts.first(),
                    labelFor = { it.label },
                    onSelect = { acc ->
                        selectedAccountName = acc.name
                        if (entryType == TransactionType.TRANSFER && selectedToAccount == acc) {
                            selectedToAccountName = AccountType.entries.first { it != acc }.name
                        }
                    }
                )

                if (entryType == TransactionType.TRANSFER) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "To Account",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSlate
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val destOptions = AccountType.entries.filter { it != selectedAccount }
                    val validDest = if (selectedToAccount in destOptions) selectedToAccount else destOptions.first()
                    SolidSegmentedControl(
                        options = destOptions,
                        selected = validDest,
                        labelFor = { it.label },
                        onSelect = { selectedToAccountName = it.name }
                    )
                }

                formError?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = ExpenseCoral
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                SolidPrimaryButton(
                    text = "Save ${entryType.label}",
                    onClick = {
                        val parsed = amountText.trim().toDoubleOrNull()
                        if (parsed == null || parsed <= 0.0) {
                            formError = "Enter a valid amount greater than 0."
                            return@SolidPrimaryButton
                        }
                        val sourceAcc = if (entryType == TransactionType.SAVE_ASIDE && selectedAccount == AccountType.SAVINGS) {
                            AccountType.CARD
                        } else {
                            selectedAccount
                        }
                        val destAcc = when (entryType) {
                            TransactionType.TRANSFER -> if (selectedToAccount == sourceAcc) {
                                AccountType.entries.first { it != sourceAcc }
                            } else selectedToAccount
                            TransactionType.SAVE_ASIDE -> AccountType.SAVINGS
                            else -> null
                        }
                        onSaveTransaction(
                            0L,
                            entryType,
                            parsed,
                            selectedCategory,
                            noteText.ifBlank { selectedCategory },
                            sourceAcc,
                            destAcc,
                            if (entryType == TransactionType.SAVE_ASIDE) selectedGoalId else null,
                            selectedDateEpochDay
                        )
                        amountText = ""
                        noteText = ""
                        formError = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_entry_save_button")
                )
            }
        }

        // 3. Recent Records Header, Search Bar, and Type Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Records",
                        style = MaterialTheme.typography.headlineSmall,
                        color = ObsidianInk
                    )
                    Text(
                        text = "${filteredRecords.size} items",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSlate
                    )
                }

                SolidTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "Search notes, categories, or dates",
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = MutedSlate)
                        }
                    },
                    modifier = Modifier.testTag("records_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChipPill(
                        label = "All",
                        selected = filterType == null,
                        onClick = { filterTypeName = null }
                    )
                    TransactionType.entries.forEach { t ->
                        FilterChipPill(
                            label = t.label,
                            selected = filterType == t,
                            onClick = { filterTypeName = t.name }
                        )
                    }
                }
            }
        }

        // 4. Records List or Clean Empty State
        if (filteredRecords.isEmpty()) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (state.transactions.isEmpty()) "No records yet" else "No matching records",
                            style = MaterialTheme.typography.titleMedium,
                            color = ObsidianInk
                        )
                        Text(
                            text = if (state.transactions.isEmpty()) {
                                "Log your first expense, income, transfer, or savings entry above."
                            } else {
                                "Try clearing your search or selecting All."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                    }
                }
            }
        } else {
            items(filteredRecords, key = { it.id }) { tx ->
                TransactionRecordRow(
                    tx = tx,
                    state = state,
                    onEdit = { editingRecord = tx },
                    onDelete = { deletingRecord = tx }
                )
            }
        }
    }

    if (showDatePicker) {
        ClearLedgerDatePickerDialog(
            initialEpochDay = selectedDateEpochDay,
            onDateSelected = { selectedDateEpochDay = it },
            onDismiss = { showDatePicker = false }
        )
    }

    editingRecord?.let { record ->
        EditTransactionDialog(
            record = record,
            state = state,
            onSave = { type, amountDisplay, category, note, account, toAccount, goalId, dateEpochDay ->
                onSaveTransaction(
                    record.id,
                    type,
                    amountDisplay,
                    category,
                    note,
                    account,
                    toAccount,
                    goalId,
                    dateEpochDay
                )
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
                    "Remove \"${record.note.ifBlank { record.category }}\" from ${DateUtils.formatShortDate(record.dateEpochDay)}? Your account balances will update immediately.",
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
private fun AccountMiniTile(
    label: String,
    amount: String,
    isHidden: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SolidWhite.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, ControlBorder.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate
            )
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
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ObsidianInk else SolidWhite,
        border = BorderStroke(1.dp, if (selected) ObsidianInk else ControlBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) SolidWhite else SlateInk,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

@Composable
fun TransactionRecordRow(
    tx: TransactionEntity,
    state: LedgerUiState,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val txType = TransactionType.fromName(tx.type)
    val amountColor = when (txType) {
        TransactionType.INCOME -> IncomeGreen
        TransactionType.EXPENSE -> ExpenseCoral
        TransactionType.SAVE_ASIDE -> SavingsBlue
        TransactionType.TRANSFER -> TransferIndigo
    }
    val signedPrefix = when (txType) {
        TransactionType.INCOME -> "+"
        TransactionType.EXPENSE -> "-"
        else -> ""
    }
    val goalName = tx.savingsGoalId?.let { gid ->
        state.savingsGoals.firstOrNull { it.goal.id == gid }?.goal?.name
    }
    val accountSubtitle = when (txType) {
        TransactionType.TRANSFER -> "${AccountType.fromName(tx.account).label} → ${AccountType.fromName(tx.toAccount).label}"
        TransactionType.SAVE_ASIDE -> buildString {
            append("${AccountType.fromName(tx.account).label} → Savings")
            if (goalName != null) append(" ($goalName)")
        }
        else -> AccountType.fromName(tx.account).label
    }

    LiquidGlassCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CategoryIconBadge(category = tx.category, size = 40.dp)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = tx.note.ifBlank { tx.category },
                    style = MaterialTheme.typography.titleMedium,
                    color = ObsidianInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tx.category} • $accountSubtitle",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = DateUtils.formatShortDate(tx.dateEpochDay),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PrivacyAmountText(
                    text = "$signedPrefix${state.exchangeRates.format(tx.amountAed, state.selectedCurrency)}",
                    isHidden = state.isPrivacyHidden,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = amountColor
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("edit_record_${tx.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit record",
                            tint = SlateInk,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("delete_record_${tx.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete record",
                            tint = ExpenseCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolidCategoryDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, style = MaterialTheme.typography.bodyMedium) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SolidWhite,
                unfocusedContainerColor = SolidWhite,
                focusedBorderColor = ObsidianInk,
                unfocusedBorderColor = ControlBorder,
                focusedLabelColor = ObsidianInk,
                unfocusedLabelColor = MutedSlate
            ),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = SolidWhite
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyLarge,
                            color = ObsidianInk
                        )
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolidGoalDropdown(
    goals: List<SavingsGoalWithProgress>,
    selectedGoalId: Long?,
    onSelect: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = goals.firstOrNull { it.goal.id == selectedGoalId }?.goal?.name ?: "General Savings (No bucket)"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text("Savings Bucket (Optional)", style = MaterialTheme.typography.bodyMedium) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SolidWhite,
                unfocusedContainerColor = SolidWhite,
                focusedBorderColor = ObsidianInk,
                unfocusedBorderColor = ControlBorder
            ),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = SolidWhite
        ) {
            DropdownMenuItem(
                text = { Text("General Savings (No bucket)", color = MutedSlate) },
                onClick = {
                    onSelect(null)
                    expanded = false
                }
            )
            goals.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.goal.name, color = ObsidianInk) },
                    onClick = {
                        onSelect(item.goal.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun EditTransactionDialog(
    record: TransactionEntity,
    state: LedgerUiState,
    onSave: (
        type: TransactionType,
        amountDisplay: Double,
        category: String,
        note: String,
        account: AccountType,
        toAccount: AccountType?,
        savingsGoalId: Long?,
        dateEpochDay: Long
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf(TransactionType.fromName(record.type)) }
    var amountText by remember {
        mutableStateOf(state.exchangeRates.formatPlainInput(record.amountAed, state.selectedCurrency))
    }
    var noteText by remember { mutableStateOf(record.note) }
    var category by remember { mutableStateOf(record.category) }
    var account by remember { mutableStateOf(AccountType.fromName(record.account)) }
    var toAccount by remember {
        mutableStateOf(AccountType.fromName(record.toAccount ?: AccountType.CASH.name))
    }
    var goalId by remember { mutableStateOf(record.savingsGoalId) }
    var dateEpochDay by remember { mutableLongStateOf(record.dateEpochDay) }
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
                    text = "Edit Record",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ObsidianInk
                )

                SolidSegmentedControl(
                    options = TransactionType.entries,
                    selected = type,
                    labelFor = { it.label },
                    onSelect = { newType ->
                        type = newType
                        val cats = LedgerCategories.categoriesFor(newType)
                        if (category !in cats) category = cats.first()
                    }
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

                if (type == TransactionType.EXPENSE || type == TransactionType.INCOME) {
                    SolidCategoryDropdown(
                        label = "Category",
                        selected = category,
                        options = LedgerCategories.categoriesFor(type),
                        onSelect = { category = it }
                    )
                }

                if (type == TransactionType.SAVE_ASIDE && state.savingsGoals.isNotEmpty()) {
                    SolidGoalDropdown(
                        goals = state.savingsGoals,
                        selectedGoalId = goalId,
                        onSelect = { goalId = it }
                    )
                }

                val srcOptions = if (type == TransactionType.SAVE_ASIDE) {
                    listOf(AccountType.CARD, AccountType.CASH)
                } else AccountType.entries
                SolidSegmentedControl(
                    options = srcOptions,
                    selected = if (account in srcOptions) account else srcOptions.first(),
                    labelFor = { it.label },
                    onSelect = { account = it }
                )

                if (type == TransactionType.TRANSFER) {
                    val destOptions = AccountType.entries.filter { it != account }
                    val validDest = if (toAccount in destOptions) toAccount else destOptions.first()
                    SolidSegmentedControl(
                        options = destOptions,
                        selected = validDest,
                        labelFor = { it.label },
                        onSelect = { toAccount = it }
                    )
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
                        text = "Update",
                        onClick = {
                            val amt = amountText.trim().toDoubleOrNull() ?: return@SolidPrimaryButton
                            if (amt <= 0.0) return@SolidPrimaryButton
                            onSave(
                                type,
                                amt,
                                category,
                                noteText,
                                account,
                                if (type == TransactionType.TRANSFER) toAccount else null,
                                if (type == TransactionType.SAVE_ASIDE) goalId else null,
                                dateEpochDay
                            )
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
