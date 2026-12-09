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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.AccountType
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
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.SavingsBlue
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SolidWhite
import com.example.ui.theme.TransferIndigo
import com.example.util.DateUtils

@Composable
fun AccountsScreen(
    state: LedgerUiState,
    onSaveOpeningBalances: (cardDisplay: Double, cashDisplay: Double, savingsDisplay: Double, dateEpochDay: Long) -> Unit,
    onQuickTransfer: (from: AccountType, to: AccountType, amountDisplay: Double, note: String, dateEpochDay: Long) -> Unit,
    onExportJsonBackup: () -> Unit,
    onExportCsvRecords: () -> Unit,
    onRestoreJsonBackup: () -> Unit
) {
    var showOpeningBalanceDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Account Cards (Card, Cash, Savings)
        item {
            LiquidGlassCard(strong = true, contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "Combined Accounts",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate
                )
                Spacer(modifier = Modifier.height(4.dp))
                PrivacyAmountText(
                    text = state.exchangeRates.format(state.balances.totalAed, state.selectedCurrency),
                    isHidden = state.isPrivacyHidden,
                    style = MaterialTheme.typography.displayMedium,
                    color = ObsidianInk
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SolidPrimaryButton(
                        text = "Transfer",
                        onClick = { showTransferDialog = true },
                        icon = Icons.AutoMirrored.Rounded.CompareArrows,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("accounts_transfer_button")
                    )
                    SolidSecondaryButton(
                        text = "Opening Bal.",
                        onClick = { showOpeningBalanceDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("accounts_opening_balance_button")
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AccountDetailGlassCard(
                    title = "Card",
                    subtitle = "Opening: ${state.exchangeRates.format(state.accountConfig.cardOpeningAed, state.selectedCurrency)}",
                    balanceText = state.exchangeRates.format(state.balances.cardAed, state.selectedCurrency),
                    isHidden = state.isPrivacyHidden,
                    icon = Icons.Rounded.CreditCard,
                    accent = ObsidianInk
                )
                AccountDetailGlassCard(
                    title = "Cash",
                    subtitle = "Opening: ${state.exchangeRates.format(state.accountConfig.cashOpeningAed, state.selectedCurrency)}",
                    balanceText = state.exchangeRates.format(state.balances.cashAed, state.selectedCurrency),
                    isHidden = state.isPrivacyHidden,
                    icon = Icons.Rounded.AccountBalanceWallet,
                    accent = IncomeGreen
                )
                AccountDetailGlassCard(
                    title = "Savings",
                    subtitle = "Opening: ${state.exchangeRates.format(state.accountConfig.savingsOpeningAed, state.selectedCurrency)}",
                    balanceText = state.exchangeRates.format(state.balances.savingsAed, state.selectedCurrency),
                    isHidden = state.isPrivacyHidden,
                    icon = Icons.Rounded.Savings,
                    accent = SavingsBlue
                )
            }
        }

        // 2. Local Offline Habit Memory Stats
        item {
            LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = TransferIndigo,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Offline Habit Memory",
                            style = MaterialTheme.typography.titleMedium,
                            color = ObsidianInk
                        )
                        Text(
                            text = "${state.habits.size} learned note-to-category mappings stored locally for instant offline auto-categorization.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }
            }
        }

        // 3. Manual-Only Professional Backup & Restore
        item {
            LiquidGlassCard(strong = true, contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "Manual Backup & Export",
                    style = MaterialTheme.typography.titleLarge,
                    color = ObsidianInk
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "All data lives permanently in your on-device SQLite database. No automatic cloud or background backups are ever run.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
                Spacer(modifier = Modifier.height(14.dp))

                SolidPrimaryButton(
                    text = "Export JSON Backup",
                    onClick = onExportJsonBackup,
                    icon = Icons.Rounded.FileDownload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_json_backup_button")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SolidSecondaryButton(
                        text = "Export CSV",
                        onClick = onExportCsvRecords,
                        icon = Icons.Rounded.TableChart,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_csv_button")
                    )
                    SolidSecondaryButton(
                        text = "Restore JSON",
                        onClick = onRestoreJsonBackup,
                        icon = Icons.Rounded.FileUpload,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("restore_json_backup_button")
                    )
                }
            }
        }
    }

    if (showOpeningBalanceDialog) {
        OpeningBalanceDialog(
            state = state,
            onSave = { card, cash, savings, date ->
                onSaveOpeningBalances(card, cash, savings, date)
                showOpeningBalanceDialog = false
            },
            onDismiss = { showOpeningBalanceDialog = false }
        )
    }

    if (showTransferDialog) {
        QuickTransferDialog(
            state = state,
            onSave = { from, to, amt, note, date ->
                onQuickTransfer(from, to, amt, note, date)
                showTransferDialog = false
            },
            onDismiss = { showTransferDialog = false }
        )
    }
}

@Composable
private fun AccountDetailGlassCard(
    title: String,
    subtitle: String,
    balanceText: String,
    isHidden: Boolean,
    icon: ImageVector,
    accent: Color
) {
    LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.12f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = ObsidianInk
                    )
                    Text(
                        text = if (isHidden) "Opening: ••••" else subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                }
            }
            PrivacyAmountText(
                text = balanceText,
                isHidden = isHidden,
                style = MaterialTheme.typography.titleLarge,
                color = ObsidianInk
            )
        }
    }
}

@Composable
private fun OpeningBalanceDialog(
    state: LedgerUiState,
    onSave: (card: Double, cash: Double, savings: Double, dateEpochDay: Long) -> Unit,
    onDismiss: () -> Unit
) {
    var cardText by remember {
        mutableStateOf(state.exchangeRates.formatPlainInput(state.accountConfig.cardOpeningAed, state.selectedCurrency))
    }
    var cashText by remember {
        mutableStateOf(state.exchangeRates.formatPlainInput(state.accountConfig.cashOpeningAed, state.selectedCurrency))
    }
    var savingsText by remember {
        mutableStateOf(state.exchangeRates.formatPlainInput(state.accountConfig.savingsOpeningAed, state.selectedCurrency))
    }
    var dateEpochDay by remember {
        mutableLongStateOf(
            if (state.accountConfig.openingDateEpochDay > 0L) state.accountConfig.openingDateEpochDay
            else DateUtils.todayEpochDay()
        )
    }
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
                    text = "Opening Balances",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ObsidianInk
                )
                Text(
                    text = "Defaults to 0 so you can start cleanly from zero, or set exact opening figures in ${state.selectedCurrency.code}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )

                SolidTextField(
                    value = cardText,
                    onValueChange = { cardText = it },
                    label = "Card Opening (${state.selectedCurrency.code})",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                SolidTextField(
                    value = cashText,
                    onValueChange = { cashText = it },
                    label = "Cash Opening (${state.selectedCurrency.code})",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                SolidTextField(
                    value = savingsText,
                    onValueChange = { savingsText = it },
                    label = "Savings Opening (${state.selectedCurrency.code})",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                SolidDateSelectorField(
                    label = "Opening Balance Date",
                    formattedDate = DateUtils.formatShortDate(dateEpochDay),
                    onClick = { showDatePicker = true }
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
                        text = "Save",
                        onClick = {
                            onSave(
                                cardText.trim().toDoubleOrNull() ?: 0.0,
                                cashText.trim().toDoubleOrNull() ?: 0.0,
                                savingsText.trim().toDoubleOrNull() ?: 0.0,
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

@Composable
private fun QuickTransferDialog(
    state: LedgerUiState,
    onSave: (from: AccountType, to: AccountType, amountDisplay: Double, note: String, dateEpochDay: Long) -> Unit,
    onDismiss: () -> Unit
) {
    var fromAccount by remember { mutableStateOf(AccountType.CARD) }
    var toAccount by remember { mutableStateOf(AccountType.CASH) }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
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
                    text = "Account Transfer",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ObsidianInk
                )
                Text("From", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                SolidSegmentedControl(
                    options = AccountType.entries,
                    selected = fromAccount,
                    labelFor = { it.label },
                    onSelect = {
                        fromAccount = it
                        if (toAccount == it) toAccount = AccountType.entries.first { acc -> acc != it }
                    }
                )
                Text("To", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                val destOptions = AccountType.entries.filter { it != fromAccount }
                val validTo = if (toAccount in destOptions) toAccount else destOptions.first()
                SolidSegmentedControl(
                    options = destOptions,
                    selected = validTo,
                    labelFor = { it.label },
                    onSelect = { toAccount = it }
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
                        text = "Transfer",
                        onClick = {
                            val amt = amountText.trim().toDoubleOrNull() ?: return@SolidPrimaryButton
                            if (amt <= 0.0) return@SolidPrimaryButton
                            onSave(
                                fromAccount,
                                validTo,
                                amt,
                                noteText.ifBlank { "${fromAccount.label} to ${validTo.label}" },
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
