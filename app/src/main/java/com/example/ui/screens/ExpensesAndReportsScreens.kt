package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.Budget
import com.example.data.Expense
import com.example.ui.FinanceUiState
import com.example.ui.FinanceViewModel
import com.example.ui.theme.AccentEmeraldLight
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentSky
import com.example.ui.theme.EmeraldSurfaceDark
import com.example.ui.theme.IndigoBorderDark
import com.example.ui.theme.IndigoSurfaceDark
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceInner
import com.example.ui.theme.RoseSurfaceDark
import com.example.ui.theme.SkyBorderDark
import com.example.ui.theme.SkySurfaceDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.utils.GoogleSheetsSyncManager
import com.example.utils.ReportGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ExpensesView(
    uiState: FinanceUiState,
    listState: LazyListState = rememberLazyListState(),
    onEditExpense: (Expense) -> Unit,
    onDeleteExpense: (Expense) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var debouncedSearchQuery by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("Date (Newest)") }
    var expandedSortDropdown by remember { mutableStateOf(false) }
    val tabs = remember { listOf("Professional", "Personal") }
    val sortOptions = remember { listOf("Date (Newest)", "Date (Oldest)", "Amount (Highest)", "Amount (Lowest)", "Name (A-Z)") }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotBlank()) delay(120L)
        debouncedSearchQuery = searchQuery
    }

    val filteredExpenses by produceState<List<Expense>?>(
        initialValue = null,
        uiState.expenses,
        selectedTab,
        debouncedSearchQuery,
        sortBy
    ) {
        value = withContext(Dispatchers.Default) {
            val targetType = tabs[selectedTab]
            val query = debouncedSearchQuery
            uiState.expenses.filter { expense ->
                val matchesTab = if (targetType == "Professional") {
                    expense.expenseType.equals("professional", ignoreCase = true)
                } else {
                    !expense.expenseType.equals("professional", ignoreCase = true)
                }
                val matchesSearch = query.isBlank() ||
                    expense.productName.contains(query, ignoreCase = true) ||
                    expense.category.contains(query, ignoreCase = true) ||
                    expense.expenseType.contains(query, ignoreCase = true) ||
                    expense.amount.toString().contains(query, ignoreCase = true) ||
                    (expense.unitType != null && expense.unitType.contains(query, ignoreCase = true))

                matchesTab && matchesSearch
            }.sortedWith { a, b ->
                val primaryComp = when (sortBy) {
                    "Date (Newest)" -> b.date.compareTo(a.date)
                    "Date (Oldest)" -> a.date.compareTo(b.date)
                    "Amount (Highest)" -> b.amount.compareTo(a.amount)
                    "Amount (Lowest)" -> a.amount.compareTo(b.amount)
                    "Name (A-Z)" -> a.productName.compareTo(b.productName, ignoreCase = true)
                    else -> b.date.compareTo(a.date)
                }
                if (primaryComp != 0) primaryComp else b.id.compareTo(a.id)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Expenses Ledger",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Detailed transaction tracking and physical quantities",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Professional | Personal Segmented Pill Toggle
        item {
            ObsidianSegmentedToggle(
                options = listOf(
                    "Professional" to Icons.Filled.Apartment,
                    "Personal" to Icons.Filled.Person
                ),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                activeColor = AccentIndigo,
                tagPrefix = "expenses_tab"
            )
        }

        // Search & Sort Bar
        item {
            ObsidianSearchAndSortBar(
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                placeholder = "Search name, categ...",
                sortBy = sortBy,
                sortOptions = sortOptions,
                expandedSort = expandedSortDropdown,
                onExpandedSortChange = { expandedSortDropdown = it },
                onSortSelected = { sortBy = it },
                searchTag = "expenses_search_input",
                sortButtonTag = "expenses_sort_button",
                sortDropdownTag = "expenses_sort_dropdown",
                sortItemTagPrefix = "expenses_sort_item"
            )
        }

        val displayedExpenses = filteredExpenses
        if (displayedExpenses != null && displayedExpenses.isEmpty()) {
            item {
                ObsidianCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(32.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = Shape16,
                            color = IndigoSurfaceDark,
                            border = BorderStroke(1.dp, IndigoBorderDark),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (tabs[selectedTab] == "Professional") Icons.Filled.Apartment else Icons.Filled.Person,
                                    contentDescription = "Empty Expenses",
                                    modifier = Modifier.size(28.dp),
                                    tint = AccentIndigoLight
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No ${tabs[selectedTab]} Expenses",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap the '+' button to log a new ${tabs[selectedTab].lowercase()} expense.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else if (displayedExpenses != null) {
            items(
                items = displayedExpenses,
                key = { it.id },
                contentType = { "expense_row" }
            ) { expense ->
                val linkedBudget = uiState.resolvedBudgetByExpenseId[expense.id]
                ExpenseDetailRow(
                    expense = expense,
                    linkedBudget = linkedBudget,
                    onEdit = { onEditExpense(expense) },
                    onDelete = { onDeleteExpense(expense) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(110.dp)) }
    }
}

@Composable
fun ExpenseDetailRow(
    expense: Expense,
    linkedBudget: Budget?,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val catStyle = categoryVisualStyle(expense.category)
    val isProf = expense.expenseType.equals("Professional", ignoreCase = true)

    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expense_detail_row_${expense.id}"),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = { expanded = !expanded }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rounded square category-tinted icon box (lightweight Box instead of nested Surface)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(Shape14)
                    .background(catStyle.containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = catStyle.icon,
                    contentDescription = expense.category,
                    tint = catStyle.color,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.productName,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${expense.category} • ${formatDate(expense.date)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isProf) IndigoSurfaceDark else SkySurfaceDark,
                    border = BorderStroke(1.dp, if (isProf) IndigoBorderDark else SkyBorderDark)
                ) {
                    Text(
                        text = expense.expenseType,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = if (isProf) AccentIndigoLight else AccentSky,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "- " + formatMoney(expense.amount),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 16.sp
                    ),
                    color = AccentRose,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ObsidianBorder)
                )
                Spacer(modifier = Modifier.height(12.dp))

                val budgetSource = linkedBudget?.senderName ?: "General Account"
                Text(
                    text = "Paid From: $budgetSource",
                    style = MaterialTheme.typography.bodySmall,
                    color = AccentSky
                )

                val hasQuantity = expense.quantity != null
                val hasWeight = expense.weight != null
                if (hasQuantity || hasWeight) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianSurfaceInner)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        if (hasQuantity) {
                            Column {
                                Text("Quantity", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    "${expense.quantity} units",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                                    color = TextPrimary
                                )
                            }
                        }
                        if (hasWeight) {
                            Column {
                                Text("Weight / Volume", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    "${expense.weight} ${expense.unitType ?: ""}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_expense_button_${expense.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit Expense",
                            tint = AccentSky
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_expense_button_${expense.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete Expense",
                            tint = AccentRose
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsView(
    uiState: FinanceUiState,
    viewModel: FinanceViewModel,
    listState: LazyListState = rememberLazyListState(),
    selectedCategory: String = "All",
    onCategorySelected: (String) -> Unit = {},
    onEditExpense: (Expense) -> Unit = {},
    onDeleteExpense: (Expense) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var startDate by remember { mutableStateOf<Long?>(null) }
    var endDate by remember { mutableStateOf<Long?>(null) }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var debouncedSearchQuery by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("Date (Newest)") }
    var expandedSortDropdown by remember { mutableStateOf(false) }
    val sortOptions = remember { listOf("Date (Newest)", "Date (Oldest)", "Amount (Highest)", "Amount (Lowest)", "Name (A-Z)") }
    val categories = remember { listOf("All", "Incomes/Budgets", "Personal Spends", "Professional Spends") }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotBlank()) delay(120L)
        debouncedSearchQuery = searchQuery
    }

    LaunchedEffect(startDate, endDate) {
        viewModel.updateDateFilters(startDate, endDate)
    }

    val filteredAndSortedExpenses by produceState(
        initialValue = if (selectedCategory == "Incomes/Budgets") emptyList() else uiState.expenses,
        uiState.expenses,
        debouncedSearchQuery,
        sortBy,
        selectedCategory
    ) {
        value = if (selectedCategory == "Incomes/Budgets") {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                val query = debouncedSearchQuery
                uiState.expenses.filter { expense ->
                    val matchesCategory = when (selectedCategory) {
                        "Personal Spends" -> expense.expenseType.equals("Personal", ignoreCase = true)
                        "Professional Spends" -> expense.expenseType.equals("Professional", ignoreCase = true)
                        else -> true
                    }
                    matchesCategory && (
                        query.isBlank() ||
                            expense.productName.contains(query, ignoreCase = true) ||
                            expense.category.contains(query, ignoreCase = true) ||
                            expense.expenseType.contains(query, ignoreCase = true) ||
                            expense.amount.toString().contains(query, ignoreCase = true)
                        )
                }.sortedWith { a, b ->
                    val primaryComp = when (sortBy) {
                        "Date (Newest)" -> b.date.compareTo(a.date)
                        "Date (Oldest)" -> a.date.compareTo(b.date)
                        "Amount (Highest)" -> b.amount.compareTo(a.amount)
                        "Amount (Lowest)" -> a.amount.compareTo(b.amount)
                        "Name (A-Z)" -> a.productName.compareTo(b.productName, ignoreCase = true)
                        else -> b.date.compareTo(a.date)
                    }
                    if (primaryComp != 0) primaryComp else b.id.compareTo(a.id)
                }
            }
        }
    }

    val filteredBudgets by produceState(
        initialValue = if (selectedCategory != "Incomes/Budgets") emptyList() else uiState.budgets,
        uiState.budgets,
        debouncedSearchQuery,
        sortBy,
        selectedCategory
    ) {
        value = if (selectedCategory != "Incomes/Budgets") {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                val query = debouncedSearchQuery
                uiState.budgets.filter { budget ->
                    query.isBlank() ||
                        budget.senderName.contains(query, ignoreCase = true) ||
                        budget.notes.contains(query, ignoreCase = true) ||
                        budget.budgetType.contains(query, ignoreCase = true)
                }.sortedWith { a, b ->
                    val primaryComp = when (sortBy) {
                        "Date (Newest)" -> b.date.compareTo(a.date)
                        "Date (Oldest)" -> a.date.compareTo(b.date)
                        "Amount (Highest)" -> b.amount.compareTo(a.amount)
                        "Amount (Lowest)" -> a.amount.compareTo(b.amount)
                        "Name (A-Z)" -> a.senderName.compareTo(b.senderName, ignoreCase = true)
                        else -> b.date.compareTo(a.date)
                    }
                    if (primaryComp != 0) primaryComp else b.id.compareTo(a.id)
                }
            }
        }
    }

    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val text = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { inputStream ->
                            inputStream.bufferedReader().use { it.readText() }
                        }
                    }
                    if (text != null) {
                        viewModel.importCsv(text, context = context) { success, error ->
                            val syncMsg = if (GoogleSheetsSyncManager.isAutoSyncEnabled(context)) " & synced to Google Sheet" else ""
                            Toast.makeText(
                                context,
                                "Import Complete! Loaded $success records$syncMsg. Errors: $error",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to read CSV: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "reports_header") {
            Spacer(modifier = Modifier.height(6.dp))
            Column {
            Text(
                text = "Professional Statements",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Generate and export accounting-compliant records for spreadsheets and auditor reviews.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            }
        }

        // 3-Column Summary Strip Card (INCOMES | SPENDS | NET)
        item(key = "reports_summary_strip") {
            ObsidianCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "INCOMES",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatMoney(uiState.totalBudget),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 14.5.sp
                            ),
                            color = AccentEmeraldLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "SPENDS",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatMoney(uiState.totalExpense),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 14.5.sp
                            ),
                            color = AccentRose,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "NET",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatMoney(uiState.netBalance),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 14.5.sp
                            ),
                            color = AccentSky,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Category Filter Chips Row
        item(key = "reports_category_chips") {
            Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            categories.forEach { category ->
                val isSelected = selectedCategory == category
                Surface(
                    onClick = { onCategorySelected(category) },
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) AccentIndigo else ObsidianSurfaceInner,
                    border = if (isSelected) null else BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("report_category_chip_${category.replace("/", "_").replace(" ", "_").lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) Color.White else TextSecondary
                        )
                    }
                    }
                }
            }
        }

        // Select Statement Period Card
        item(key = "reports_period_card") {
            ObsidianCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
            Text(
                text = "Select Statement Period",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { showStartDatePicker = true },
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurfaceInner,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("btn_select_start_date")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (startDate != null) formatDate(startDate!!) else "Start Date",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = { showEndDatePicker = true },
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurfaceInner,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("btn_select_end_date")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (endDate != null) formatDate(endDate!!) else "End Date",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (startDate != null || endDate != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    onClick = {
                        startDate = null
                        endDate = null
                        viewModel.clearDateFilters()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = IndigoSurfaceDark,
                    border = BorderStroke(1.dp, IndigoBorderDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Reset Period to All History",
                        style = MaterialTheme.typography.labelLarge,
                        color = AccentIndigoLight,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
            }
        }

        // Export & Import Options Section
        item(key = "reports_export_import") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "Export Options",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    color = TextPrimary
                )

                ActionRowCard(
                    title = "PDF Statement",
                    subtitle = "Person-wise allocations, category spending & full ledger",
                    icon = Icons.Filled.PictureAsPdf,
                    iconTint = AccentRose,
                    iconBg = RoseSurfaceDark,
                    testTag = "export_pdf_card",
                    onClick = {
                        scope.launch {
                            try {
                                val pdfFile = withContext(Dispatchers.IO) {
                                    ReportGenerator.generatePdfReport(
                                        context,
                                        uiState.budgets,
                                        uiState.expenses,
                                        startDate,
                                        endDate
                                    )
                                }
                                shareFile(context, pdfFile, "application/pdf")
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error creating PDF: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                )

                ActionRowCard(
                    title = "Excel Spreadsheet",
                    subtitle = "Raw transaction data formatted for Excel",
                    icon = Icons.Filled.TableChart,
                    iconTint = AccentEmeraldLight,
                    iconBg = EmeraldSurfaceDark,
                    testTag = "export_csv_card",
                    onClick = {
                        scope.launch {
                            try {
                                val csvFile = withContext(Dispatchers.IO) {
                                    ReportGenerator.generateCsvReport(
                                        context,
                                        uiState.budgets,
                                        uiState.expenses,
                                        startDate,
                                        endDate
                                    )
                                }
                                shareFile(context, csvFile, "text/csv")
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error creating CSV: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                )

                Text(
                    text = "Import Options",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    color = TextPrimary
                )

                ActionRowCard(
                    title = "Import Expense Report (CSV / Excel)",
                    subtitle = "Select an exported CSV sheet to restore/merge budgets & expenses",
                    icon = Icons.Filled.FileUpload,
                    iconTint = AccentSky,
                    iconBg = SkySurfaceDark,
                    testTag = "import_csv_card",
                    onClick = { csvPickerLauncher.launch("text/*") }
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ObsidianBorder)
                )

                Text(
                    text = when (selectedCategory) {
                        "Incomes/Budgets" -> "Budgets & Incomes Registry"
                        "Personal Spends" -> "Personal Expenses Registry"
                        "Professional Spends" -> "Professional Expenses Registry"
                        else -> "All Transactions Registry"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    color = TextPrimary
                )

                ObsidianSearchAndSortBar(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    placeholder = "Search item, category, type...",
                    sortBy = sortBy,
                    sortOptions = sortOptions,
                    expandedSort = expandedSortDropdown,
                    onExpandedSortChange = { expandedSortDropdown = it },
                    onSortSelected = { sortBy = it },
                    searchTag = "reports_search_input",
                    sortButtonTag = "reports_sort_button",
                    sortDropdownTag = "reports_sort_dropdown",
                    sortItemTagPrefix = "reports_sort_item"
                )
            }
        }

        if (selectedCategory == "Incomes/Budgets") {
            if (filteredBudgets.isEmpty()) {
                item(key = "reports_empty_budgets") {
                    EmptyRegistryPlaceholder("No matching budgets found")
                }
            } else {
                items(
                    items = filteredBudgets,
                    key = { "rep_bud_${it.id}" },
                    contentType = { "report_budget" }
                ) { budget ->
                    val isProf = budget.budgetType.equals("Professional", ignoreCase = true)
                    ObsidianCard(
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isProf) Icons.Filled.Business else Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = if (isProf) AccentIndigoLight else AccentSky,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = budget.senderName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "+ ${formatMoney(budget.amount)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                color = AccentEmeraldLight
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Allocated: ${formatDate(budget.date)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            if (budget.notes.isNotBlank()) {
                                Text(
                                    text = budget.notes,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (filteredAndSortedExpenses.isEmpty()) {
                item(key = "reports_empty_expenses") {
                    EmptyRegistryPlaceholder("No matching expenses found")
                }
            } else {
                items(
                    items = filteredAndSortedExpenses,
                    key = { "rep_exp_${it.id}" },
                    contentType = { "report_expense" }
                ) { expense ->
                    val linkedBudget = uiState.resolvedBudgetByExpenseId[expense.id]
                    ExpenseDetailRow(
                        expense = expense,
                        linkedBudget = linkedBudget,
                        onEdit = { onEditExpense(expense) },
                        onDelete = { onDeleteExpense(expense) }
                    )
                }
            }
        }

        item(key = "reports_bottom_spacer") {
            Spacer(modifier = Modifier.height(104.dp))
        }
    }

    if (showStartDatePicker) {
        val startPickerState = rememberDatePickerState(initialSelectedDateMillis = startDate)
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        val selectedUtc = startPickerState.selectedDateMillis
                        startDate = selectedUtc?.let { GoogleSheetsSyncManager.utcMidnightToLocalMidday(it) }
                        showStartDatePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentIndigo)
                ) {
                    Text("Select")
                }
            }
        ) {
            DatePicker(state = startPickerState)
        }
    }

    if (showEndDatePicker) {
        val endPickerState = rememberDatePickerState(initialSelectedDateMillis = endDate)
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        val selectedUtc = endPickerState.selectedDateMillis
                        endDate = selectedUtc?.let { GoogleSheetsSyncManager.utcMidnightToLocalMidday(it) }
                        showEndDatePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentIndigo)
                ) {
                    Text("Select")
                }
            }
        ) {
            DatePicker(state = endPickerState)
        }
    }
}

@Composable
internal fun ActionRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    ObsidianCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = iconBg,
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.5.sp),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = TextSecondary
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun EmptyRegistryPlaceholder(message: String) {
    ObsidianCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.History,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = TextMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun CategoryReportView(
    category: String,
    uiState: FinanceUiState,
    viewModel: FinanceViewModel,
    onBack: () -> Unit,
    onEditExpense: (Expense) -> Unit,
    onDeleteExpense: (Expense) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var debouncedSearchQuery by remember { mutableStateOf("") }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotBlank()) delay(120L)
        debouncedSearchQuery = searchQuery
    }

    val isBudget = category == "Incomes/Budgets"
    val isPersonal = category == "Personal Spends"
    val isProfessional = category == "Professional Spends"

    val filteredExpenses by produceState(
        initialValue = emptyList<Expense>(),
        uiState.expenses,
        category,
        debouncedSearchQuery
    ) {
        value = if (isBudget) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                val query = debouncedSearchQuery
                uiState.expenses.filter { expense ->
                    val matchesCategory = when {
                        isPersonal -> expense.expenseType.equals("Personal", ignoreCase = true)
                        isProfessional -> expense.expenseType.equals("Professional", ignoreCase = true)
                        else -> expense.category.equals(category, ignoreCase = true)
                    }
                    matchesCategory && (
                        query.isBlank() ||
                            expense.productName.contains(query, ignoreCase = true) ||
                            expense.category.contains(query, ignoreCase = true) ||
                            expense.expenseType.contains(query, ignoreCase = true)
                        )
                }.sortedWith { a, b ->
                    val dateComp = b.date.compareTo(a.date)
                    if (dateComp != 0) dateComp else b.id.compareTo(a.id)
                }
            }
        }
    }

    val filteredBudgets by produceState(
        initialValue = emptyList<Budget>(),
        uiState.budgets,
        debouncedSearchQuery,
        isBudget
    ) {
        value = if (!isBudget) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                val query = debouncedSearchQuery
                uiState.budgets.filter { budget ->
                    query.isBlank() ||
                        budget.senderName.contains(query, ignoreCase = true) ||
                        budget.notes.contains(query, ignoreCase = true) ||
                        budget.budgetType.contains(query, ignoreCase = true)
                }.sortedWith { a, b ->
                    val dateComp = b.date.compareTo(a.date)
                    if (dateComp != 0) dateComp else b.id.compareTo(a.id)
                }
            }
        }
    }

    val totalAmount = remember(filteredExpenses, filteredBudgets, isBudget) {
        if (isBudget) filteredBudgets.sumOf { it.amount } else filteredExpenses.sumOf { it.amount }
    }

    val itemCount = if (isBudget) filteredBudgets.size else filteredExpenses.size
    val averageAmount = if (itemCount > 0) totalAmount / itemCount else 0.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBack,
                shape = RoundedCornerShape(14.dp),
                color = ObsidianSurfaceInner,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .size(44.dp)
                    .testTag("btn_category_report_back")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = when {
                        isBudget -> "Incomes & Budgets"
                        isPersonal -> "Personal Expenses"
                        isProfessional -> "Professional Expenses"
                        else -> "$category Spendings"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Detailed Category Breakdown",
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentSky
                )
            }
        }

        // Summary Strip
        ObsidianCard(
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBudget) "TOTAL" else "SPENT",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatMoney(totalAmount),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                        color = if (isBudget) AccentEmeraldLight else AccentRose,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(modifier = Modifier.weight(0.8f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ENTRIES", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$itemCount",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                        color = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("AVERAGE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatMoney(averageAmount),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                        color = AccentSky,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search transactions...", color = TextMuted) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = AccentSky) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("category_report_search"),
            shape = RoundedCornerShape(18.dp),
            colors = obsidianTextFieldColors(AccentSky)
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (isBudget) {
            if (filteredBudgets.isEmpty()) {
                EmptyRegistryPlaceholder("No matching budgets found.")
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = filteredBudgets,
                        key = { it.id },
                        contentType = { "cat_report_budget" }
                    ) { budget ->
                        val isProf = budget.budgetType.equals("Professional", ignoreCase = true)
                        ObsidianCard(
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isProf) Icons.Filled.Business else Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = if (isProf) AccentIndigoLight else AccentSky,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = budget.senderName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "+ ${formatMoney(budget.amount)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                    color = AccentEmeraldLight
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Allocated: ${formatDate(budget.date)}" + if (budget.notes.isNotBlank()) " • ${budget.notes}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(100.dp)) }
                }
            }
        } else {
            if (filteredExpenses.isEmpty()) {
                EmptyRegistryPlaceholder("No matching expenses found.")
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = filteredExpenses,
                        key = { it.id },
                        contentType = { "cat_report_expense" }
                    ) { expense ->
                        val linkedBudget = uiState.resolvedBudgetByExpenseId[expense.id]
                        ExpenseDetailRow(
                            expense = expense,
                            linkedBudget = linkedBudget,
                            onEdit = { onEditExpense(expense) },
                            onDelete = { onDeleteExpense(expense) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(100.dp)) }
                }
            }
        }
    }
}

internal fun shareFile(context: Context, file: File, mimeType: String) {
    val uri = FileProvider.getUriForFile(
        context,
        "com.aistudio.budgettracker.fileprovider",
        file
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Financial Export Statement")
        putExtra(Intent.EXTRA_TEXT, "Here is the compiled budget and expense statement generated by Budget Tracker.")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Export Statement"))
}
