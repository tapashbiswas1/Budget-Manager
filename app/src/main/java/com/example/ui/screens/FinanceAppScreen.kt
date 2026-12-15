package com.example.ui.screens

import android.content.Context
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Budget
import com.example.data.Expense
import com.example.data.SalaryBudget
import com.example.data.SalaryRecord
import com.example.ui.FinanceViewModel
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealBright
import com.example.ui.theme.ObsidianBg
import com.example.utils.GoogleSheetsSyncManager
import java.text.NumberFormat
import java.util.Locale

enum class AppTab {
    Dashboard, Budgets, Expenses, Salary, Surveyor, Reports
}

/**
 * Isolated state holder for all modal dialogs and sync status popups.
 * Keeping these mutable states inside a @Stable holder read ONLY by [FinanceDialogsHost]
 * prevents opening or closing any dialog from recomposing the root Scaffold or active LazyColumn.
 */
@Stable
internal class FinanceDialogState {
    var showAddBudgetDialog by mutableStateOf(false)
    var showAddExpenseDialog by mutableStateOf(false)
    var showAddSurveyDialog by mutableStateOf(false)
    var showAddSalaryRecordDialog by mutableStateOf(false)
    var showAddSalaryBudgetDialog by mutableStateOf(false)
    var salaryRecordToEdit by mutableStateOf<SalaryRecord?>(null)
    var salaryBudgetToEdit by mutableStateOf<SalaryBudget?>(null)
    var budgetToEdit by mutableStateOf<Budget?>(null)
    var expenseToEdit by mutableStateOf<Expense?>(null)
    var syncPopupState by mutableStateOf<SyncPopupState>(SyncPopupState.Idle)
}

@Composable
fun FinanceAppScreen(viewModel: FinanceViewModel) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(AppTab.Dashboard) }
    var selectedReportCategory by remember { mutableStateOf("All") }
    var activeCategoryReport by remember { mutableStateOf<String?>(null) }

    val dialogState = remember { FinanceDialogState() }

    val triggerUpload = remember(viewModel, context, dialogState) {
        {
            dialogState.syncPopupState = SyncPopupState.Syncing(
                "Uploading to Google Sheets",
                "Connecting and uploading records to Google Sheets..."
            )
            viewModel.syncAllDataToGoogleSheets(
                context = context,
                onProgress = { current, total ->
                    dialogState.syncPopupState = SyncPopupState.Syncing(
                        "Uploading to Google Sheets",
                        "Uploading records: $current of $total completed..."
                    )
                },
                onComplete = { success, failed ->
                    if (failed == 0 && success == 0) {
                        dialogState.syncPopupState = SyncPopupState.Success(
                            "Upload Complete",
                            "Google Sheets is already up-to-date with your local records."
                        )
                    } else if (failed > 0) {
                        dialogState.syncPopupState = SyncPopupState.Error(
                            "Upload Notice",
                            "Successfully uploaded $success records, but $failed items encountered an issue."
                        )
                    } else {
                        dialogState.syncPopupState = SyncPopupState.Success(
                            "Upload Complete",
                            "Successfully uploaded all $success records to your Google Sheet!"
                        )
                    }
                }
            )
        }
    }

    val triggerDownload = remember(viewModel, context, dialogState) {
        {
            dialogState.syncPopupState = SyncPopupState.Syncing(
                "Downloading from Google Sheets",
                "Connecting to Google Sheets and downloading all past records..."
            )
            viewModel.restoreAllFromGoogleSheets(context) { success, msg ->
                if (success) {
                    dialogState.syncPopupState = SyncPopupState.Success("Download Complete", msg)
                } else {
                    dialogState.syncPopupState = SyncPopupState.Error("Download Failed", msg)
                }
            }
        }
    }

    val onSelectTab = remember {
        { tab: AppTab ->
            activeCategoryReport = null
            currentTab = tab
        }
    }

    BackHandler(enabled = activeCategoryReport != null || currentTab != AppTab.Dashboard) {
        if (activeCategoryReport != null) {
            activeCategoryReport = null
        } else if (currentTab != AppTab.Dashboard) {
            currentTab = AppTab.Dashboard
        }
    }

    val activeAccentColor = when (currentTab) {
        AppTab.Dashboard -> AccentSky
        AppTab.Budgets -> AccentEmerald
        AppTab.Expenses -> AccentIndigo
        AppTab.Salary -> AccentEmerald
        AppTab.Surveyor -> AccentTeal
        AppTab.Reports -> AccentSky
    }

    val topBarTitle = when (currentTab) {
        AppTab.Dashboard -> "Finance Overview"
        AppTab.Budgets -> "Budgets"
        AppTab.Expenses -> "Expenses"
        AppTab.Salary -> "Salary & Wages"
        AppTab.Surveyor -> "Surveyor Logs"
        AppTab.Reports -> "Reports"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Atmospheric obsidian background with tab-specific ambient glow
        ObsidianAmbientBackground(accentGlow = activeAccentColor)

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                ObsidianTopBar(
                    title = topBarTitle,
                    dotColor = activeAccentColor,
                    onUploadClick = triggerUpload,
                    onDownloadClick = triggerDownload
                )
            },
            bottomBar = {
                ObsidianFloatingBottomBar(
                    currentTab = currentTab,
                    onTabSelected = onSelectTab
                )
            },
            floatingActionButton = {
                if (activeCategoryReport == null && (
                        currentTab == AppTab.Budgets ||
                            currentTab == AppTab.Expenses ||
                            currentTab == AppTab.Surveyor ||
                            currentTab == AppTab.Salary
                        )
                ) {
                    val fabBg = when (currentTab) {
                        AppTab.Salary -> AccentEmerald
                        AppTab.Surveyor -> AccentTealBright
                        else -> AccentIndigo
                    }
                    val fabIconTint = if (currentTab == AppTab.Surveyor) ObsidianBg else Color.White

                    FloatingActionButton(
                        onClick = {
                            when (currentTab) {
                                AppTab.Budgets -> dialogState.showAddBudgetDialog = true
                                AppTab.Expenses -> dialogState.showAddExpenseDialog = true
                                AppTab.Surveyor -> dialogState.showAddSurveyDialog = true
                                AppTab.Salary -> dialogState.showAddSalaryRecordDialog = true
                                else -> {}
                            }
                        },
                        shape = Shape18,
                        containerColor = fabBg,
                        contentColor = fabIconTint,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("fab_add")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = when (currentTab) {
                                AppTab.Budgets -> "Add Budget"
                                AppTab.Expenses -> "Add Expense"
                                AppTab.Surveyor -> "Add Surveyor Log"
                                AppTab.Salary -> "Add Salary Payment"
                                else -> "Add"
                            },
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 900.dp)
                ) {
                    // Isolated uiState collection & hoisted per-tab LazyListStates
                    FinanceTabContentHost(
                        viewModel = viewModel,
                        context = context,
                        currentTab = currentTab,
                        activeCategoryReport = activeCategoryReport,
                        selectedReportCategory = selectedReportCategory,
                        dialogState = dialogState,
                        onNavigateToTab = { currentTab = it },
                        onSetActiveCategoryReport = { activeCategoryReport = it },
                        onCategorySelected = { selectedReportCategory = it },
                        onRestoreFromSheets = triggerDownload
                    )

                    // Isolated dialogs host so opening/closing dialogs never recomposes tabs or lists
                    FinanceDialogsHost(
                        dialogState = dialogState,
                        viewModel = viewModel,
                        context = context
                    )
                }
            }
        }
    }
}

@Composable
private fun FinanceTabContentHost(
    viewModel: FinanceViewModel,
    context: Context,
    currentTab: AppTab,
    activeCategoryReport: String?,
    selectedReportCategory: String,
    dialogState: FinanceDialogState,
    onNavigateToTab: (AppTab) -> Unit,
    onSetActiveCategoryReport: (String?) -> Unit,
    onCategorySelected: (String) -> Unit,
    onRestoreFromSheets: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Hoisted LazyListStates keep every tab's exact scroll offset alive across tab switches
    val dashboardListState = rememberLazyListState()
    val budgetsListState = rememberLazyListState()
    val expensesListState = rememberLazyListState()
    val salaryListState = rememberLazyListState()
    val surveyorListState = rememberLazyListState()
    val reportsListState = rememberLazyListState()

    val onEditBudget = remember(dialogState) { { b: Budget -> dialogState.budgetToEdit = b } }
    val onDeleteBudget = remember(viewModel, context) { { b: Budget -> viewModel.deleteBudget(b, context = context) } }
    val onEditExpense = remember(dialogState) { { e: Expense -> dialogState.expenseToEdit = e } }
    val onDeleteExpense = remember(viewModel, context) { { e: Expense -> viewModel.deleteExpense(e, context = context) } }
    val onQuickAddExpense = remember(dialogState) { { dialogState.showAddExpenseDialog = true } }
    val onQuickAddBudget = remember(dialogState) { { dialogState.showAddBudgetDialog = true } }
    val onAddSalaryPayment = remember(dialogState) { { dialogState.showAddSalaryRecordDialog = true } }
    val onAddSalaryBudget = remember(dialogState) { { dialogState.showAddSalaryBudgetDialog = true } }
    val onEditSalaryPayment = remember(dialogState) { { r: SalaryRecord -> dialogState.salaryRecordToEdit = r } }
    val onEditSalaryBudget = remember(dialogState) { { b: SalaryBudget -> dialogState.salaryBudgetToEdit = b } }
    val onBackCategoryReport = remember(onSetActiveCategoryReport) { { onSetActiveCategoryReport(null) } }
    val onNavBudgets = remember(onNavigateToTab) { { onNavigateToTab(AppTab.Budgets) } }
    val onNavExpenses = remember(onNavigateToTab) { { onNavigateToTab(AppTab.Expenses) } }
    val onNavReports = remember(onNavigateToTab) { { onNavigateToTab(AppTab.Reports) } }

    if (activeCategoryReport != null) {
        CategoryReportView(
            category = activeCategoryReport,
            uiState = uiState,
            viewModel = viewModel,
            onBack = onBackCategoryReport,
            onEditExpense = onEditExpense,
            onDeleteExpense = onDeleteExpense
        )
    } else {
        when (currentTab) {
            AppTab.Dashboard -> DashboardView(
                uiState = uiState,
                listState = dashboardListState,
                onNavigateToBudgets = onNavBudgets,
                onNavigateToExpenses = onNavExpenses,
                onNavigateToReports = onNavReports,
                onQuickAddExpense = onQuickAddExpense,
                onQuickAddBudget = onQuickAddBudget,
                onNavigateToReportsWithCategory = onSetActiveCategoryReport,
                onRestoreFromSheets = onRestoreFromSheets
            )
            AppTab.Budgets -> BudgetsView(
                uiState = uiState,
                listState = budgetsListState,
                onEditBudget = onEditBudget,
                onDeleteBudget = onDeleteBudget
            )
            AppTab.Expenses -> ExpensesView(
                uiState = uiState,
                listState = expensesListState,
                onEditExpense = onEditExpense,
                onDeleteExpense = onDeleteExpense
            )
            AppTab.Salary -> SalaryView(
                uiState = uiState,
                viewModel = viewModel,
                listState = salaryListState,
                onAddPayment = onAddSalaryPayment,
                onAddBudget = onAddSalaryBudget,
                onEditPayment = onEditSalaryPayment,
                onEditBudget = onEditSalaryBudget
            )
            AppTab.Surveyor -> SurveyorView(
                uiState = uiState,
                viewModel = viewModel,
                listState = surveyorListState
            )
            AppTab.Reports -> ReportsView(
                uiState = uiState,
                viewModel = viewModel,
                listState = reportsListState,
                selectedCategory = selectedReportCategory,
                onCategorySelected = onCategorySelected,
                onEditExpense = onEditExpense,
                onDeleteExpense = onDeleteExpense
            )
        }
    }
}

@Composable
private fun FinanceDialogsHost(
    dialogState: FinanceDialogState,
    viewModel: FinanceViewModel,
    context: Context
) {
    if (dialogState.showAddBudgetDialog) {
        AddBudgetDialog(
            onDismiss = { dialogState.showAddBudgetDialog = false },
            onSave = { name, amount, date, notes, budgetType ->
                viewModel.addBudget(name, amount, date, notes, budgetType, context = context)
                dialogState.showAddBudgetDialog = false
            }
        )
    }

    val editingBudget = dialogState.budgetToEdit
    if (editingBudget != null) {
        AddBudgetDialog(
            budget = editingBudget,
            onDismiss = { dialogState.budgetToEdit = null },
            onSave = { name, amount, date, notes, budgetType ->
                val updated = editingBudget.copy(
                    senderName = name,
                    amount = amount,
                    date = date,
                    notes = notes,
                    budgetType = budgetType
                )
                viewModel.updateBudget(updated, context = context)
                dialogState.budgetToEdit = null
            }
        )
    }

    if (dialogState.showAddExpenseDialog || dialogState.expenseToEdit != null) {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        if (dialogState.showAddExpenseDialog) {
            AddExpenseDialog(
                uiState = uiState,
                onDismiss = { dialogState.showAddExpenseDialog = false },
                onSave = { budgetId, name, amount, date, category, qty, weight, unit, type ->
                    viewModel.addExpense(budgetId, name, amount, date, category, qty, weight, unit, type, context = context)
                    dialogState.showAddExpenseDialog = false
                }
            )
        }

        val editingExpense = dialogState.expenseToEdit
        if (editingExpense != null) {
            AddExpenseDialog(
                expense = editingExpense,
                uiState = uiState,
                onDismiss = { dialogState.expenseToEdit = null },
                onSave = { budgetId, name, amount, date, category, qty, weight, unit, type ->
                    val updated = editingExpense.copy(
                        budgetId = budgetId,
                        productName = name,
                        amount = amount,
                        date = date,
                        category = category,
                        quantity = qty,
                        weight = weight,
                        unitType = unit,
                        expenseType = type
                    )
                    viewModel.updateExpense(updated, context = context)
                    dialogState.expenseToEdit = null
                }
            )
        }
    }

    if (dialogState.showAddSurveyDialog) {
        AddSurveyRecordDialog(
            onDismiss = { dialogState.showAddSurveyDialog = false },
            onSave = { clientName, poleCount, ratePerPole, amountReceived, date, notes ->
                viewModel.addSurveyRecord(clientName, poleCount, ratePerPole, amountReceived, date, notes, context = context)
                dialogState.showAddSurveyDialog = false
            }
        )
    }

    if (dialogState.showAddSalaryRecordDialog || dialogState.salaryRecordToEdit != null) {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        if (dialogState.showAddSalaryRecordDialog) {
            AddSalaryRecordDialog(
                budgets = uiState.salaryBudgets,
                onDismiss = { dialogState.showAddSalaryRecordDialog = false },
                onSave = { workerName, amount, paidBy, role, mode, date, budgetId, notes ->
                    viewModel.addSalaryRecord(
                        workerName = workerName,
                        amount = amount,
                        date = date,
                        paidBy = paidBy,
                        roleOrWork = role,
                        paymentMode = mode,
                        salaryBudgetId = budgetId,
                        notes = notes,
                        context = context
                    )
                    dialogState.showAddSalaryRecordDialog = false
                }
            )
        }

        val editingSalaryRecord = dialogState.salaryRecordToEdit
        if (editingSalaryRecord != null) {
            AddSalaryRecordDialog(
                recordToEdit = editingSalaryRecord,
                budgets = uiState.salaryBudgets,
                onDismiss = { dialogState.salaryRecordToEdit = null },
                onSave = { workerName, amount, paidBy, role, mode, date, budgetId, notes ->
                    viewModel.updateSalaryRecord(
                        editingSalaryRecord.copy(
                            workerName = workerName,
                            amount = amount,
                            paidBy = paidBy,
                            roleOrWork = role,
                            paymentMode = mode,
                            date = date,
                            salaryBudgetId = budgetId,
                            notes = notes
                        ),
                        context = context
                    )
                    dialogState.salaryRecordToEdit = null
                }
            )
        }
    }

    if (dialogState.showAddSalaryBudgetDialog) {
        AddSalaryBudgetDialog(
            onDismiss = { dialogState.showAddSalaryBudgetDialog = false },
            onSave = { sourceName, amount, date, notes ->
                viewModel.addSalaryBudget(sourceName, amount, date, notes)
                dialogState.showAddSalaryBudgetDialog = false
            }
        )
    }

    val editingSalaryBudget = dialogState.salaryBudgetToEdit
    if (editingSalaryBudget != null) {
        AddSalaryBudgetDialog(
            budgetToEdit = editingSalaryBudget,
            onDismiss = { dialogState.salaryBudgetToEdit = null },
            onSave = { sourceName, amount, date, notes ->
                viewModel.updateSalaryBudget(
                    editingSalaryBudget.copy(
                        sourceName = sourceName,
                        amount = amount,
                        date = date,
                        notes = notes
                    )
                )
                dialogState.salaryBudgetToEdit = null
            }
        )
    }

    SyncStatusPopupDialog(
        state = dialogState.syncPopupState,
        onDismiss = { dialogState.syncPopupState = SyncPopupState.Idle }
    )
}

private val indianMoneyFormatThreadLocal = object : ThreadLocal<NumberFormat>() {
    override fun initialValue(): NumberFormat = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
}

private val formattedMoneyCache = LruCache<Long, String>(2048)

internal fun formatMoney(amount: Double): String {
    val normalized = if (amount == 0.0) 0.0 else amount
    val cacheKey = normalized.toBits()
    formattedMoneyCache.get(cacheKey)?.let { return it }

    val formatted = try {
        "₹" + indianMoneyFormatThreadLocal.get()!!.format(normalized)
    } catch (e: Exception) {
        String.format(Locale.US, "₹%.2f", normalized)
    }
    formattedMoneyCache.put(cacheKey, formatted)
    return formatted
}

internal fun formatDate(timestamp: Long): String {
    return GoogleSheetsSyncManager.formatDate(timestamp)
}
