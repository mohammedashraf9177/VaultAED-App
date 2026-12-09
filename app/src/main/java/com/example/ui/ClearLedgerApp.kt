package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.backup.ParsedBackupData
import com.example.data.model.AccountType
import com.example.data.model.TransactionType
import com.example.ui.components.EditExchangeRatesDialog
import com.example.ui.components.TopLedgerHeader
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.DuesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MonthsScreen
import com.example.ui.screens.SavingsScreen
import com.example.ui.theme.GlassNavFill
import com.example.ui.theme.MistSurface
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SolidWhite
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LedgerTab(
    val title: String,
    val headerTitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", "VaultAED", Icons.Rounded.Home, Icons.Outlined.Home),
    MONTHS("Months", "Months", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    SAVINGS("Savings", "Savings", Icons.Rounded.Savings, Icons.Outlined.Savings),
    DUES("Dues", "Dues", Icons.Rounded.Handshake, Icons.Outlined.Handshake),
    ACCOUNTS("Accounts", "Accounts", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
}

@Composable
fun ClearLedgerApp(
    viewModel: LedgerViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val smartCategoryStatus by viewModel.smartCategoryStatus.collectAsStateWithLifecycle()

    var currentTabName by rememberSaveable { mutableStateOf(LedgerTab.HOME.name) }
    val currentTab = remember(currentTabName) {
        LedgerTab.entries.firstOrNull { it.name == currentTabName } ?: LedgerTab.HOME
    }
    val saveableStateHolder = rememberSaveableStateHolder()
    var showEditRatesDialog by remember { mutableStateOf(false) }
    var pendingRestoreData by remember { mutableStateOf<ParsedBackupData?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    // Return to Home tab on Android system back press when viewing a secondary tab
    BackHandler(enabled = currentTab != LedgerTab.HOME) {
        currentTabName = LedgerTab.HOME.name
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // Manual JSON Backup Export (Zero-permission Storage Access Framework)
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                runCatching {
                    val json = viewModel.generateJsonBackup()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Unable to open output stream")
                    }
                }.onSuccess {
                    viewModel.showStatus("JSON backup exported")
                }.onFailure { err ->
                    viewModel.showStatus("Export failed: ${err.localizedMessage ?: "Unknown error"}")
                }
            }
        }
    }

    // Manual CSV Export (Zero-permission Storage Access Framework)
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                runCatching {
                    val csv = viewModel.generateCsvExport()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("Unable to open output stream")
                    }
                }.onSuccess {
                    viewModel.showStatus("CSV records exported")
                }.onFailure { err ->
                    viewModel.showStatus("CSV export failed: ${err.localizedMessage ?: "Unknown error"}")
                }
            }
        }
    }

    // Manual JSON Restore (Zero-permission Storage Access Framework)
    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val readResult = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Unable to read backup file")
                    }
                }
                readResult.onSuccess { rawJson ->
                    viewModel.parseBackupJson(rawJson)
                        .onSuccess { parsed -> pendingRestoreData = parsed }
                        .onFailure { err ->
                            viewModel.showStatus(err.localizedMessage ?: "Invalid VaultAED backup file")
                        }
                }.onFailure { err ->
                    viewModel.showStatus("Could not open file: ${err.localizedMessage ?: "Unknown error"}")
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Liquid Glass Ambient Pearl & Ice-Blue Backdrop
        Image(
            painter = painterResource(id = R.drawable.img_liquid_glass_bg_1796805665113),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x40F8FAFC))
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 600.dp

            val contentArea: @Composable (Modifier) -> Unit = { mod ->
                Column(
                    modifier = mod
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                ) {
                    TopLedgerHeader(
                        title = currentTab.headerTitle,
                        selectedCurrency = state.selectedCurrency,
                        isPrivacyHidden = state.isPrivacyHidden,
                        isSyncingRates = state.isSyncingRates,
                        onSelectCurrency = { viewModel.setCurrency(it) },
                        onOpenEditRates = { showEditRatesDialog = true },
                        onTogglePrivacy = { viewModel.togglePrivacy() }
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .imePadding()
                    ) {
                        saveableStateHolder.SaveableStateProvider(key = currentTab.name) {
                            when (currentTab) {
                            LedgerTab.HOME -> HomeScreen(
                                state = state,
                                smartCategoryStatus = smartCategoryStatus,
                                onNoteChanged = { note, type, cb ->
                                    viewModel.onNoteChangedForCategorization(note, type, cb)
                                },
                                onTriggerAiNow = { note, type, cb ->
                                    viewModel.triggerAiCategorizationNow(note, type, cb)
                                },
                                onResetSmartCategory = { viewModel.resetSmartCategoryStatus() },
                                onSaveTransaction = { id, type, amt, cat, note, acc, toAcc, goalId, date ->
                                    viewModel.saveTransaction(id, type, amt, cat, note, acc, toAcc, goalId, date)
                                },
                                onDeleteTransaction = { viewModel.deleteTransaction(it) }
                            )

                            LedgerTab.MONTHS -> MonthsScreen(
                                state = state,
                                onSaveTransaction = { id, type, amt, cat, note, acc, toAcc, goalId, date ->
                                    viewModel.saveTransaction(id, type, amt, cat, note, acc, toAcc, goalId, date)
                                },
                                onDeleteTransaction = { viewModel.deleteTransaction(it) }
                            )

                            LedgerTab.SAVINGS -> SavingsScreen(
                                state = state,
                                onSaveGoal = { id, name, target, initSaved, note, date ->
                                    viewModel.saveSavingsGoal(id, name, target, initSaved, note, date)
                                },
                                onDeleteGoal = { viewModel.deleteSavingsGoal(it) },
                                onSaveAsideToGoal = { goalId, _, fromAcc, amt, note, date ->
                                    viewModel.saveTransaction(
                                        existingId = 0L,
                                        type = TransactionType.SAVE_ASIDE,
                                        amountInDisplayCurrency = amt,
                                        category = "Savings",
                                        note = note,
                                        account = fromAcc,
                                        toAccount = AccountType.SAVINGS,
                                        savingsGoalId = goalId,
                                        dateEpochDay = date
                                    )
                                }
                            )

                            LedgerTab.DUES -> DuesScreen(
                                state = state,
                                onSaveDue = { id, type, person, total, acc, note, date, pastDebt ->
                                    viewModel.saveDue(id, type, person, total, acc, note, date, pastDebt)
                                },
                                onDeleteDue = { viewModel.deleteDue(it) },
                                onSaveInstallment = { id, dueId, amt, acc, note, date ->
                                    viewModel.saveInstallment(id, dueId, amt, acc, note, date)
                                },
                                onDeleteInstallment = { viewModel.deleteInstallment(it) }
                            )

                            LedgerTab.ACCOUNTS -> AccountsScreen(
                                state = state,
                                onSaveOpeningBalances = { card, cash, savings, date ->
                                    viewModel.saveOpeningBalances(card, cash, savings, date)
                                },
                                onQuickTransfer = { from, to, amt, note, date ->
                                    viewModel.saveTransaction(
                                        existingId = 0L,
                                        type = TransactionType.TRANSFER,
                                        amountInDisplayCurrency = amt,
                                        category = "Transfer",
                                        note = note,
                                        account = from,
                                        toAccount = to,
                                        savingsGoalId = null,
                                        dateEpochDay = date
                                    )
                                },
                                onExportJsonBackup = {
                                    val stamp = DateUtils.formatIsoDate(DateUtils.todayEpochDay())
                                    exportJsonLauncher.launch("vaultaed-backup-$stamp.json")
                                },
                                onExportCsvRecords = {
                                    val stamp = DateUtils.formatIsoDate(DateUtils.todayEpochDay())
                                    exportCsvLauncher.launch("vaultaed-records-$stamp.csv")
                                },
                                onRestoreJsonBackup = {
                                    restoreJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                }
                            )
                        }
                        }
                    }
                }
            }

            if (isExpanded) {
                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavigationRail(
                            containerColor = GlassNavFill,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            LedgerTab.entries.forEach { tab ->
                                val selected = tab == currentTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTabName = tab.name },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.title
                                        )
                                    },
                                    label = { Text(tab.title, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = SolidWhite,
                                        selectedTextColor = ObsidianInk,
                                        indicatorColor = ObsidianInk,
                                        unselectedIconColor = MutedSlate,
                                        unselectedTextColor = MutedSlate
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .consumeWindowInsets(innerPadding),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            contentArea(Modifier)
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        NavigationBar(
                            containerColor = GlassNavFill,
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 0.dp
                        ) {
                            LedgerTab.entries.forEach { tab ->
                                val selected = tab == currentTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTabName = tab.name },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.title
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SolidWhite,
                                        selectedTextColor = ObsidianInk,
                                        indicatorColor = ObsidianInk,
                                        unselectedIconColor = MutedSlate,
                                        unselectedTextColor = MutedSlate
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    contentArea(
                        Modifier
                            .padding(bottom = innerPadding.calculateBottomPadding())
                            .consumeWindowInsets(innerPadding)
                    )
                }
            }
        }
    }

    if (showEditRatesDialog) {
        EditExchangeRatesDialog(
            rates = state.exchangeRates,
            isSyncing = state.isSyncingRates,
            onRefreshLive = { viewModel.refreshLiveRates(silent = false) },
            onSaveManual = { aedToInr, usdToAed ->
                viewModel.saveManualRates(aedToInr, usdToAed)
            },
            onDismiss = { showEditRatesDialog = false }
        )
    }

    pendingRestoreData?.let { backup ->
        AlertDialog(
            onDismissRequest = { pendingRestoreData = null },
            containerColor = SolidWhite,
            title = { Text("Restore Backup?", color = ObsidianInk) },
            text = {
                Text(
                    text = "Replace current local records with this backup?\n\n" +
                        "• ${backup.transactions.size} Transactions\n" +
                        "• ${backup.savingsGoals.size} Savings Goals\n" +
                        "• ${backup.dues.size} Dues & ${backup.installments.size} Installments\n" +
                        "• ${backup.habits.size} Learned Category Habits",
                    color = SlateInk
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.restoreFromBackup(backup)
                        pendingRestoreData = null
                    }
                ) {
                    Text("Restore Now", color = ObsidianInk, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreData = null }) {
                    Text("Cancel", color = MutedSlate)
                }
            }
        )
    }
}
