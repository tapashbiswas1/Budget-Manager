package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.Budget
import com.example.data.Expense
import com.example.data.SurveyRecord
import com.example.data.SalaryBudget
import com.example.data.SalaryRecord
import com.example.data.FinanceRepository
import com.example.utils.GoogleSheetsSyncManager
import androidx.compose.runtime.Immutable
import com.example.ui.screens.PersonBudgetGroup
import com.example.ui.screens.buildPersonBudgetGroups
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date
import java.util.concurrent.atomic.AtomicInteger

// Data class representing the progress of a specific budget
@Immutable
data class BudgetProgress(
    val budget: Budget,
    val initialAmount: Double,
    val totalSpent: Double,
    val remainingAmount: Double,
    val progress: Float // 0f to 1f
)

@Immutable
data class CategorySpendSlice(
    val category: String,
    val amount: Double,
    val ratio: Float,
    val percent: Int,
    val index: Int
)

// Main UI state containing pre-calculated metrics for easy Composable rendering
@Immutable
data class FinanceUiState(
    val budgets: List<Budget> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val surveyRecords: List<SurveyRecord> = emptyList(),
    val salaryBudgets: List<SalaryBudget> = emptyList(),
    val salaryRecords: List<SalaryRecord> = emptyList(),
    val totalBudget: Double = 0.0,
    val totalExpense: Double = 0.0,
    val totalPersonalExpense: Double = 0.0,
    val totalProfessionalExpense: Double = 0.0,
    val netBalance: Double = 0.0,
    val budgetProgressList: List<BudgetProgress> = emptyList(),
    val personBudgetGroups: List<PersonBudgetGroup> = emptyList(),
    val expenseCountByBudgetId: Map<Int, Int> = emptyMap(),
    val resolvedBudgetByExpenseId: Map<Int, Budget> = emptyMap(),
    val categorySpendMap: Map<String, Double> = emptyMap(),
    val categorySpendSlices: List<CategorySpendSlice> = emptyList(),
    val recentActivity: List<ActivityItem> = emptyList(),
    val totalPolesSurveyed: Int = 0,
    val totalEarnedSurvey: Double = 0.0,
    val totalReceivedSurvey: Double = 0.0,
    val totalPendingSurvey: Double = 0.0,
    val totalSalaryBudget: Double = 0.0,
    val totalSalaryPaid: Double = 0.0,
    val salaryBudgetRemaining: Double = 0.0,
    val distinctPayers: List<String> = emptyList()
)

@Immutable
data class ActivityItem(
    val id: String,
    val type: String, // "INCOME" or "EXPENSE"
    val title: String,
    val subtitle: String,
    val amount: Double,
    val date: Long,
    val category: String
)

class FinanceViewModel(
    private val repository: FinanceRepository,
    private val application: Application? = null
) : ViewModel() {

    private fun getAppContext(providedContext: Context?): Context? {
        return providedContext ?: application?.applicationContext
    }

    init {
        // Automatically sync and restore past records silently on app launch
        application?.applicationContext?.let { ctx ->
            autoSyncOnLaunch(ctx)
        }
    }

    // Filter dates
    val filterStartDate = MutableStateFlow<Long?>(null)
    val filterEndDate = MutableStateFlow<Long?>(null)

    // Sync status: null if idle, Pair(isSyncing, message)
    private val _syncStatus = MutableStateFlow<Pair<Boolean, String>?>(null)
    val syncStatus: StateFlow<Pair<Boolean, String>?> = _syncStatus.asStateFlow()

    // Combine raw data with calculations on Dispatchers.Default so UI thread is never blocked
    val uiState: StateFlow<FinanceUiState> = combine(
        combine(repository.allBudgets, repository.allExpenses, repository.allSurveyRecords) { b, e, s -> Triple(b, e, s) },
        combine(repository.allSalaryBudgets, repository.allSalaryRecords) { sb, sr -> Pair(sb, sr) },
        filterStartDate,
        filterEndDate
    ) { (budgets, expenses, surveyRecords), (salaryBudgets, salaryRecords), startDate, endDate ->
        val hasDateFilter = startDate != null || endDate != null
        val filteredBudgets = if (!hasDateFilter) budgets else budgets.filter {
            (startDate == null || it.date >= startDate) && (endDate == null || it.date <= endDate)
        }
        val filteredExpenses = if (!hasDateFilter) expenses else expenses.filter {
            (startDate == null || it.date >= startDate) && (endDate == null || it.date <= endDate)
        }
        val filteredSurveys = if (!hasDateFilter) surveyRecords else surveyRecords.filter {
            (startDate == null || it.date >= startDate) && (endDate == null || it.date <= endDate)
        }
        val filteredSalaryBudgets = if (!hasDateFilter) salaryBudgets else salaryBudgets.filter {
            (startDate == null || it.date >= startDate) && (endDate == null || it.date <= endDate)
        }
        val filteredSalaryRecords = if (!hasDateFilter) salaryRecords else salaryRecords.filter {
            (startDate == null || it.date >= startDate) && (endDate == null || it.date <= endDate)
        }

        val totalBudget = filteredBudgets.sumOf { it.amount }
        var totalExpense = 0.0
        for (e in filteredExpenses) {
            totalExpense += e.amount
        }
        val netBalance = totalBudget - totalExpense

        var totalPersonalAll = 0.0
        var totalProfessionalAll = 0.0
        for (e in expenses) {
            if (e.expenseType.equals("Personal", ignoreCase = true)) {
                totalPersonalAll += e.amount
            } else if (e.expenseType.equals("Professional", ignoreCase = true)) {
                totalProfessionalAll += e.amount
            }
        }

        // Survey stats
        var totalPoles = 0
        var totalEarned = 0.0
        var totalReceived = 0.0
        var totalPending = 0.0
        for (s in filteredSurveys) {
            totalPoles += s.poleCount
            totalEarned += s.totalEarned
            totalReceived += s.amountReceived
            totalPending += s.amountPending
        }

        // Salary stats
        val totalSalaryBudget = filteredSalaryBudgets.sumOf { it.amount }
        val totalSalaryPaid = filteredSalaryRecords.sumOf { it.amount }
        val salaryBudgetRemaining = totalSalaryBudget - totalSalaryPaid

        // Distinct Payers for tabs
        val payersSet = linkedSetOf<String>()
        payersSet.add("Tapash (Owner)")
        for (r in salaryRecords) {
            val trimmed = r.paidBy.trim()
            if (trimmed.isNotBlank()) payersSet.add(trimmed)
        }
        val distinctPayers = payersSet.toList()

        // Fast O(B log B + E log B) budget resolution — replaces previous O(B^2 * E) nested scan
        val resolver = FastBudgetResolver(budgets)
        val spentByBudgetId = HashMap<Int, Double>(budgets.size * 2)
        val expenseCountByBudgetId = HashMap<Int, Int>(budgets.size * 2)
        val resolvedBudgetByExpenseId = HashMap<Int, Budget>(expenses.size * 2)

        for (e in expenses) {
            if (e.budgetId != null) {
                expenseCountByBudgetId[e.budgetId] = (expenseCountByBudgetId[e.budgetId] ?: 0) + 1
            }
            val resolved = resolver.resolve(e)
            if (resolved != null) {
                resolvedBudgetByExpenseId[e.id] = resolved
                spentByBudgetId[resolved.id] = (spentByBudgetId[resolved.id] ?: 0.0) + e.amount
            }
        }

        val progressList = budgets.map { budget ->
            val spentOnBudget = spentByBudgetId[budget.id] ?: 0.0
            val remaining = budget.amount - spentOnBudget
            val progress = if (budget.amount > 0) (spentOnBudget / budget.amount).toFloat().coerceIn(0f, 1f) else 1f
            BudgetProgress(
                budget = budget,
                initialAmount = budget.amount,
                totalSpent = spentOnBudget,
                remainingAmount = remaining,
                progress = progress
            )
        }

        // Pre-compute smart person-wise budget groups off the main thread
        val personGroups = buildPersonBudgetGroups(progressList, expenses)

        // Calculate spending category breakdown & pre-sorted immutable slices in a single pass
        val categoryMap = LinkedHashMap<String, Double>()
        for (e in filteredExpenses) {
            val cat = normalizeCategory(e.category)
            categoryMap[cat] = (categoryMap[cat] ?: 0.0) + e.amount
        }
        val categoryTotal = categoryMap.values.sum()
        val categorySlices = categoryMap.entries
            .sortedByDescending { it.value }
            .mapIndexed { idx, entry ->
                val ratio = if (categoryTotal > 0.0) (entry.value / categoryTotal).toFloat().coerceIn(0f, 1f) else 0f
                CategorySpendSlice(
                    category = entry.key,
                    amount = entry.value,
                    ratio = ratio,
                    percent = (ratio * 100f).toInt(),
                    index = idx
                )
            }

        // Compile top 5 recent activities efficiently (both lists are already ordered by date DESC from Room)
        val combinedActivities = ArrayList<ActivityItem>(minOf(filteredBudgets.size, 10) + minOf(filteredExpenses.size, 10))
        filteredBudgets.take(10).forEach { b ->
            combinedActivities.add(
                ActivityItem(
                    id = "budget_${b.id}",
                    type = "INCOME",
                    title = b.senderName,
                    subtitle = "Budget Allocation",
                    amount = b.amount,
                    date = b.date,
                    category = "Income"
                )
            )
        }
        filteredExpenses.take(10).forEach { e ->
            val budgetName = resolvedBudgetByExpenseId[e.id]?.senderName ?: "General"
            combinedActivities.add(
                ActivityItem(
                    id = "expense_${e.id}",
                    type = "EXPENSE",
                    title = e.productName,
                    subtitle = "Paid from: $budgetName",
                    amount = e.amount,
                    date = e.date,
                    category = e.category
                )
            )
        }
        val recent = combinedActivities.sortedByDescending { it.date }.take(5)

        FinanceUiState(
            budgets = budgets,
            expenses = expenses,
            surveyRecords = surveyRecords,
            salaryBudgets = salaryBudgets,
            salaryRecords = salaryRecords,
            totalBudget = totalBudget,
            totalExpense = totalExpense,
            totalPersonalExpense = totalPersonalAll,
            totalProfessionalExpense = totalProfessionalAll,
            netBalance = netBalance,
            budgetProgressList = progressList,
            personBudgetGroups = personGroups,
            expenseCountByBudgetId = expenseCountByBudgetId,
            resolvedBudgetByExpenseId = resolvedBudgetByExpenseId,
            categorySpendMap = categoryMap,
            categorySpendSlices = categorySlices,
            recentActivity = recent,
            totalPolesSurveyed = totalPoles,
            totalEarnedSurvey = totalEarned,
            totalReceivedSurvey = totalReceived,
            totalPendingSurvey = totalPending,
            totalSalaryBudget = totalSalaryBudget,
            totalSalaryPaid = totalSalaryPaid,
            salaryBudgetRemaining = salaryBudgetRemaining,
            distinctPayers = distinctPayers
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = FinanceUiState()
        )

    // Budget Actions
    fun addBudget(
        senderName: String,
        amount: Double,
        date: Long,
        notes: String,
        budgetType: String = "Professional",
        context: Context? = null
    ) {
        viewModelScope.launch {
            val budget = Budget(
                senderName = senderName.uppercase().trim(),
                amount = amount,
                date = date,
                notes = notes.uppercase().trim(),
                budgetType = budgetType
            )
            val insertedId = repository.insertBudget(budget)
            val savedBudget = budget.copy(id = insertedId.toInt())
            getAppContext(context)?.let { ctx ->
                syncSingleBudgetToSheet(ctx, savedBudget, action = "ADD")
            }
        }
    }

    fun updateBudget(budget: Budget, context: Context? = null) {
        viewModelScope.launch {
            val updated = budget.copy(
                senderName = budget.senderName.uppercase().trim(),
                notes = budget.notes.uppercase().trim()
            )
            repository.updateBudget(updated)
            getAppContext(context)?.let { ctx ->
                syncSingleBudgetToSheet(ctx, updated, action = "UPDATE")
            }
        }
    }

    fun deleteBudget(budget: Budget, context: Context? = null) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
            getAppContext(context)?.let { ctx ->
                syncBudgetDeleteToSheet(ctx, budget.id)
            }
        }
    }

    // Expense Actions
    fun addExpense(
        budgetId: Int?,
        productName: String,
        amount: Double,
        date: Long,
        category: String,
        quantity: Int? = null,
        weight: Double? = null,
        unitType: String? = null,
        expenseType: String = "Professional",
        context: Context? = null
    ) {
        viewModelScope.launch {
            val expense = Expense(
                budgetId = budgetId,
                productName = productName.uppercase().trim(),
                amount = amount,
                date = date,
                category = normalizeCategory(category),
                quantity = quantity,
                weight = weight,
                unitType = unitType?.uppercase()?.trim(),
                expenseType = expenseType
            )
            val insertedId = repository.insertExpense(expense)
            val savedExpense = expense.copy(id = insertedId.toInt())
            getAppContext(context)?.let { ctx ->
                syncSingleExpenseToSheet(ctx, savedExpense, action = "ADD")
            }
        }
    }

    fun updateExpense(expense: Expense, context: Context? = null) {
        viewModelScope.launch {
            val updated = expense.copy(
                productName = expense.productName.uppercase().trim(),
                category = normalizeCategory(expense.category),
                unitType = expense.unitType?.uppercase()?.trim()
            )
            repository.updateExpense(updated)
            getAppContext(context)?.let { ctx ->
                syncSingleExpenseToSheet(ctx, updated, action = "UPDATE")
            }
        }
    }

    fun deleteExpense(expense: Expense, context: Context? = null) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            getAppContext(context)?.let { ctx ->
                syncExpenseDeleteToSheet(ctx, expense.id)
            }
        }
    }

    fun deleteExpenseById(id: Int, context: Context? = null) {
        viewModelScope.launch {
            repository.deleteExpenseById(id)
            getAppContext(context)?.let { ctx ->
                syncExpenseDeleteToSheet(ctx, id)
            }
        }
    }

    fun updateDateFilters(start: Long?, end: Long?) {
        filterStartDate.value = start
        filterEndDate.value = end
    }

    fun clearDateFilters() {
        filterStartDate.value = null
        filterEndDate.value = null
    }

    // CSV Parsing & Importing
    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var inQuotes = false
        val curVal = StringBuilder()
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (inQuotes) {
                if (ch == '\"') {
                    if (i + 1 < line.length && line[i + 1] == '\"') {
                        curVal.append('\"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    curVal.append(ch)
                }
            } else {
                if (ch == '\"') {
                    inQuotes = true
                } else if (ch == ',') {
                    result.add(curVal.toString().trim())
                    curVal.setLength(0)
                } else {
                    curVal.append(ch)
                }
            }
            i++
        }
        result.add(curVal.toString().trim())
        return result
    }

    private fun parseDate(dateStr: String): Long {
        return GoogleSheetsSyncManager.parseDateString(dateStr)
    }

    fun syncSingleBudgetToSheet(
        context: Context,
        budget: Budget,
        action: String = "ADD"
    ) {
        viewModelScope.launch {
            if (!GoogleSheetsSyncManager.isAutoSyncEnabled(context)) return@launch
            val url = GoogleSheetsSyncManager.getWebhookUrl(context)
            if (url.isBlank()) return@launch

            val recordId = "BUD-${budget.id}"
            val row = GoogleSheetsSyncManager.formatBudgetRow(
                id = budget.id,
                dateLong = budget.date,
                senderName = budget.senderName,
                amount = budget.amount,
                budgetType = budget.budgetType,
                notes = budget.notes
            )

            if (action == "UPDATE") {
                GoogleSheetsSyncManager.updateRow(context, "Budgets", recordId, row)
            } else {
                GoogleSheetsSyncManager.sendRow(context, "Budgets", row, recordId = recordId, action = "ADD")
            }
        }
    }

    fun syncBudgetDeleteToSheet(
        context: Context,
        id: Int
    ) {
        viewModelScope.launch {
            if (!GoogleSheetsSyncManager.isAutoSyncEnabled(context)) return@launch
            val url = GoogleSheetsSyncManager.getWebhookUrl(context)
            if (url.isBlank()) return@launch

            val recordId = "BUD-$id"
            GoogleSheetsSyncManager.deleteRow(context, "Budgets", recordId)
        }
    }

    fun importCsv(
        csvText: String,
        context: Context? = null,
        onComplete: (successCount: Int, errorCount: Int) -> Unit
    ) {
        viewModelScope.launch {
            var success = 0
            var error = 0
            val lines = csvText.lines()
            if (lines.isEmpty()) {
                onComplete(0, 0)
                return@launch
            }

            // Load existing budgets directly from database flow to avoid relying on asynchronous uiState updates
            val existingBudgetsList = repository.allBudgets.first().toMutableList()
            val newlyCreatedBudgets = mutableMapOf<String, Int>()
            val newlyCreatedBudgetsList = mutableListOf<Budget>()
            val newlyCreatedExpensesList = mutableListOf<Expense>()

            // Skip header if it contains "Date" or "Type" or "Product"
            val firstLineLower = lines[0].lowercase()
            val startIdx = if (firstLineLower.contains("date") || firstLineLower.contains("type") || firstLineLower.contains("product") || firstLineLower.contains("amount")) 1 else 0

            for (i in startIdx until lines.size) {
                val line = lines[i].trim()
                if (line.isBlank()) continue
                try {
                    // Check if line is embedded JSON
                    if (line.startsWith("{") && line.endsWith("}")) {
                        try {
                            val json = org.json.JSONObject(line)
                            if (json.has("row") && json.optJSONArray("row") != null) {
                                val rArr = json.getJSONArray("row")
                                val parts = (0 until rArr.length()).map { rArr.opt(it)?.toString()?.trim() ?: "" }
                                if (parts.size >= 3) {
                                    val dateStr = parts.getOrElse(1) { "" }
                                    val title = parts.getOrElse(2) { "" }
                                    val cat = parts.getOrElse(3) { "Others" }
                                    val amt = parts.getOrElse(4) { "0" }.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                                    val exp = Expense(
                                        budgetId = null,
                                        productName = title.uppercase().trim(),
                                        amount = amt,
                                        date = parseDate(dateStr),
                                        category = normalizeCategory(cat),
                                        expenseType = "Professional"
                                    )
                                    val insertedId = repository.insertExpense(exp)
                                    newlyCreatedExpensesList.add(exp.copy(id = insertedId.toInt()))
                                    success++
                                    continue
                                }
                            }
                        } catch (_: Exception) {}
                    }

                    val parts = parseCsvLine(line)
                    if (parts.size < 3) {
                        error++
                        continue
                    }

                    // Native sheet format check: ID starts with "EXP-"
                    if (parts[0].startsWith("EXP-", ignoreCase = true)) {
                        val dateStr = parts.getOrElse(1) { "" }
                        val title = parts.getOrElse(2) { "" }
                        val cat = parts.getOrElse(3) { "Others" }
                        val amt = parts.getOrElse(4) { "0" }.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                        val nature = parts.getOrElse(5) { "Professional" }
                        val qty = parts.getOrElse(6) { "" }.toIntOrNull()
                        val weight = parts.getOrElse(7) { "" }.toDoubleOrNull()
                        val unit = parts.getOrElse(8) { "" }.takeIf { it.isNotBlank() }

                        val exp = Expense(
                            budgetId = null,
                            productName = title.uppercase().trim(),
                            amount = amt,
                            date = parseDate(dateStr),
                            category = normalizeCategory(cat),
                            quantity = qty,
                            weight = weight,
                            unitType = unit,
                            expenseType = if (nature.lowercase().contains("pers")) "Personal" else "Professional"
                        )
                        val insertedId = repository.insertExpense(exp)
                        newlyCreatedExpensesList.add(exp.copy(id = insertedId.toInt()))
                        success++
                        continue
                    }

                    // Native budget format check: ID starts with "BUD-"
                    if (parts[0].startsWith("BUD-", ignoreCase = true)) {
                        val dateStr = parts.getOrElse(1) { "" }
                        val sender = parts.getOrElse(2) { "" }
                        val amt = parts.getOrElse(3) { "0" }.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                        val bType = parts.getOrElse(4) { "Professional" }
                        val notes = parts.getOrElse(6) { "" }

                        val newBudget = Budget(
                            senderName = sender.uppercase().trim(),
                            amount = amt,
                            date = parseDate(dateStr),
                            notes = notes.uppercase().trim(),
                            budgetType = bType
                        )
                        val insertedId = repository.insertBudget(newBudget)
                        val createdBudget = newBudget.copy(id = insertedId.toInt())
                        existingBudgetsList.add(createdBudget)
                        newlyCreatedBudgets[sender.uppercase().trim()] = insertedId.toInt()
                        newlyCreatedBudgetsList.add(createdBudget)
                        success++
                        continue
                    }

                    // Standard format check: Type in column 1 is INCOME or EXPENSE
                    val type = parts.getOrElse(1) { "" }.uppercase().trim()
                    if (type == "INCOME") {
                        val dateStr = parts[0]
                        val description = parts.getOrElse(2) { "" }
                        val amount = parts.getOrElse(4) { "0" }.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                        val notes = if (parts.size > 9) parts[9] else ""
                        val budgetType = if (notes.uppercase().contains("PROFESSIONAL")) "Professional" else "Personal"
                        val newBudget = Budget(
                            senderName = description.uppercase().trim(),
                            amount = amount,
                            date = parseDate(dateStr),
                            notes = notes.uppercase().trim(),
                            budgetType = budgetType
                        )
                        val insertedId = repository.insertBudget(newBudget)
                        val createdBudget = newBudget.copy(id = insertedId.toInt())
                        existingBudgetsList.add(createdBudget)
                        newlyCreatedBudgets[description.uppercase().trim()] = insertedId.toInt()
                        newlyCreatedBudgetsList.add(createdBudget)
                        success++
                        continue
                    } else if (type == "EXPENSE") {
                        val dateStr = parts[0]
                        val description = parts.getOrElse(2) { "" }
                        val category = parts.getOrElse(3) { "Others" }
                        val amount = parts.getOrElse(4) { "0" }.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                        val qty = if (parts.size > 5) parts[5].toIntOrNull() else null
                        val weight = if (parts.size > 6) parts[6].toDoubleOrNull() else null
                        val unit = if (parts.size > 7) parts[7] else null
                        val budgetSource = if (parts.size > 8) parts[8].trim() else ""
                        val expenseType = if (parts.size > 9 && parts[9].isNotBlank()) parts[9] else "Professional"

                        val linkedBudget = existingBudgetsList.find { it.senderName.equals(budgetSource, ignoreCase = true) }
                        val finalBudgetId = linkedBudget?.id ?: newlyCreatedBudgets[budgetSource.uppercase().trim()]

                        val expense = Expense(
                            budgetId = finalBudgetId,
                            productName = description.uppercase().trim(),
                            amount = amount,
                            date = parseDate(dateStr),
                            category = normalizeCategory(category),
                            quantity = qty,
                            weight = weight,
                            unitType = unit,
                            expenseType = if (expenseType.lowercase().contains("pers")) "Personal" else "Professional"
                        )
                        val insertedId = repository.insertExpense(expense)
                        newlyCreatedExpensesList.add(expense.copy(id = insertedId.toInt()))
                        success++
                        continue
                    }

                    // Flexible Column Discovery for custom/downloaded spreadsheets
                    // Look for Date, Amount, Description/Title
                    var parsedDate: Long? = null
                    var parsedAmount: Double? = null
                    val candidateText = mutableListOf<String>()

                    for (p in parts) {
                        val trimmed = p.trim()
                        if (trimmed.isBlank()) continue
                        if (parsedDate == null) {
                            val d = GoogleSheetsSyncManager.tryParseDate(trimmed)
                            if (d != null) {
                                parsedDate = d
                                continue
                            }
                        }
                        if (parsedAmount == null) {
                            val clean = trimmed.replace(Regex("[^0-9.]"), "")
                            val n = clean.toDoubleOrNull()
                            if (n != null && n > 0.0 && (trimmed.contains(".") || n >= 1.0 || trimmed.contains("₹") || trimmed.contains("$"))) {
                                parsedAmount = n
                                continue
                            }
                        }
                        candidateText.add(trimmed)
                    }

                    if (parsedAmount != null && candidateText.isNotEmpty()) {
                        val title = candidateText[0].uppercase().trim()
                        val category = if (candidateText.size > 1) candidateText[1].trim() else "Others"
                        val timestamp = parsedDate ?: System.currentTimeMillis()

                        val isIncome = title.contains("BUDGET") || title.contains("INCOME") || title.contains("ALLOCATION") ||
                                category.contains("BUDGET") || category.contains("INCOME")

                        if (isIncome) {
                            val newBudget = Budget(
                                senderName = title,
                                amount = parsedAmount,
                                date = timestamp,
                                notes = "Imported from CSV",
                                budgetType = "Professional"
                            )
                            val insertedId = repository.insertBudget(newBudget)
                            val createdBudget = newBudget.copy(id = insertedId.toInt())
                            existingBudgetsList.add(createdBudget)
                            newlyCreatedBudgets[title] = insertedId.toInt()
                            newlyCreatedBudgetsList.add(createdBudget)
                            success++
                        } else {
                            val expense = Expense(
                                budgetId = null,
                                productName = title,
                                amount = parsedAmount,
                                date = timestamp,
                                category = normalizeCategory(category),
                                quantity = null,
                                weight = null,
                                unitType = null,
                                expenseType = "Professional"
                            )
                            val insertedId = repository.insertExpense(expense)
                            newlyCreatedExpensesList.add(expense.copy(id = insertedId.toInt()))
                            success++
                        }
                    } else {
                        error++
                    }
                } catch (e: Exception) {
                    error++
                }
            }

            // Sync imported records to Google Sheets if context provided and auto-sync enabled
            if (context != null && GoogleSheetsSyncManager.isAutoSyncEnabled(context)) {
                for (b in newlyCreatedBudgetsList) {
                    syncSingleBudgetToSheet(context, b, action = "ADD")
                }
                for (exp in newlyCreatedExpensesList) {
                    syncSingleExpenseToSheet(context, exp, action = "ADD")
                }
            }

            onComplete(success, error)
        }
    }

    // Surveyor Actions
    fun importSurveyCsv(
        csvText: String,
        context: Context? = null,
        onComplete: (successCount: Int, errorCount: Int) -> Unit
    ) {
        viewModelScope.launch {
            var success = 0
            var error = 0
            val lines = csvText.lines()
            if (lines.isEmpty()) {
                onComplete(0, 0)
                return@launch
            }

            val newlyCreatedSurveys = mutableListOf<SurveyRecord>()
            val headerLine = lines[0].lowercase()
            val hasHeader = headerLine.contains("date") || headerLine.contains("client") || headerLine.contains("pole") || headerLine.contains("rate") || headerLine.contains("earned") || headerLine.contains("received")
            val startIdx = if (hasHeader) 1 else 0

            for (i in startIdx until lines.size) {
                val line = lines[i]
                if (line.isBlank()) continue
                try {
                    val rawParts = if (line.contains("\t")) {
                        line.split("\t").map { it.trim().removeSurrounding("\"") }
                    } else {
                        parseCsvLine(line)
                    }
                    val parts = rawParts.filter { it.isNotBlank() }
                    if (parts.isEmpty()) continue

                    var dateStr = ""
                    var clientName = ""
                    var poleCount = 0
                    var ratePerPole = 0.0
                    var amountReceived = 0.0
                    var notes = ""

                    // standard survey report format (from export Survey CSV):
                    // 0: Date, 1: Client/Project Name, 2: Poles Completed, 3: Rate Per Pole, 4: Total Earned, 5: Amount Received, 6: Amount Pending, 7: Notes
                    if (rawParts.size >= 4) {
                        dateStr = rawParts[0].trim()
                        clientName = rawParts[1].trim()
                        poleCount = rawParts[2].replace(Regex("[^0-9]"), "").toIntOrNull() ?: 0
                        ratePerPole = rawParts[3].replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0

                        if (rawParts.size >= 8) {
                            amountReceived = rawParts[5].replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                            notes = rawParts[7].trim()
                        } else if (rawParts.size >= 6) {
                            amountReceived = rawParts[5].replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                            if (rawParts.size > 6) notes = rawParts[6].trim()
                        } else if (rawParts.size == 5) {
                            amountReceived = rawParts[4].replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                        }
                    } else if (rawParts.size >= 2) {
                        clientName = rawParts[0].trim()
                        poleCount = rawParts[1].replace(Regex("[^0-9]"), "").toIntOrNull() ?: 0
                        if (rawParts.size > 2) ratePerPole = rawParts[2].replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                        if (rawParts.size > 3) amountReceived = rawParts[3].replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                    }

                    if (clientName.isNotBlank() || poleCount > 0) {
                        val dateLong = if (dateStr.isNotBlank()) parseDate(dateStr) else System.currentTimeMillis()
                        val record = SurveyRecord(
                            clientName = clientName.ifBlank { "SURVEY WORK" }.uppercase().trim(),
                            poleCount = poleCount,
                            ratePerPole = ratePerPole,
                            amountReceived = amountReceived,
                            date = dateLong,
                            notes = notes.uppercase().trim()
                        )
                        val insertedId = repository.insertSurveyRecord(record)
                        newlyCreatedSurveys.add(record.copy(id = insertedId.toInt()))
                        success++
                    } else {
                        error++
                    }
                } catch (e: Exception) {
                    error++
                }
            }

            // Sync imported surveys to Google Sheets if context provided and auto-sync enabled
            if (context != null && GoogleSheetsSyncManager.isAutoSyncEnabled(context)) {
                for (survey in newlyCreatedSurveys) {
                    syncSingleSurveyToSheet(context, survey, action = "ADD")
                }
            }

            onComplete(success, error)
        }
    }

    fun addSurveyRecord(
        clientName: String,
        poleCount: Int,
        ratePerPole: Double,
        amountReceived: Double,
        date: Long,
        notes: String,
        context: Context? = null
    ) {
        viewModelScope.launch {
            val record = SurveyRecord(
                clientName = clientName.uppercase().trim(),
                poleCount = poleCount,
                ratePerPole = ratePerPole,
                amountReceived = amountReceived,
                date = date,
                notes = notes.uppercase().trim()
            )
            val insertedId = repository.insertSurveyRecord(record)
            val savedRecord = record.copy(id = insertedId.toInt())
            getAppContext(context)?.let { ctx ->
                syncSingleSurveyToSheet(ctx, savedRecord, action = "ADD")
            }
        }
    }

    fun updateSurveyRecord(record: SurveyRecord, context: Context? = null) {
        viewModelScope.launch {
            val updated = record.copy(
                clientName = record.clientName.uppercase().trim(),
                notes = record.notes.uppercase().trim()
            )
            repository.updateSurveyRecord(updated)
            getAppContext(context)?.let { ctx ->
                syncSingleSurveyToSheet(ctx, updated, action = "UPDATE")
            }
        }
    }

    fun deleteSurveyRecord(record: SurveyRecord, context: Context? = null) {
        viewModelScope.launch {
            repository.deleteSurveyRecord(record)
            getAppContext(context)?.let { ctx ->
                syncSurveyDeleteToSheet(ctx, record.id)
            }
        }
    }

    // Salary Budget Actions
    fun addSalaryBudget(sourceName: String, amount: Double, date: Long, notes: String) {
        viewModelScope.launch {
            repository.insertSalaryBudget(
                SalaryBudget(
                    sourceName = sourceName.trim(),
                    amount = amount,
                    date = date,
                    notes = notes.trim()
                )
            )
        }
    }

    fun updateSalaryBudget(budget: SalaryBudget) {
        viewModelScope.launch {
            repository.updateSalaryBudget(
                budget.copy(
                    sourceName = budget.sourceName.trim(),
                    notes = budget.notes.trim()
                )
            )
        }
    }

    fun deleteSalaryBudget(budget: SalaryBudget) {
        viewModelScope.launch {
            repository.deleteSalaryBudget(budget)
        }
    }

    // Salary Record Actions
    fun addSalaryRecord(
        workerName: String,
        amount: Double,
        date: Long,
        paidBy: String,
        roleOrWork: String = "Farm Worker",
        paymentMode: String = "Cash",
        salaryBudgetId: Int? = null,
        notes: String = "",
        context: Context? = null
    ) {
        viewModelScope.launch {
            val record = SalaryRecord(
                workerName = workerName.trim(),
                amount = amount,
                date = date,
                paidBy = if (paidBy.isBlank()) "Tapash (Owner)" else paidBy.trim(),
                roleOrWork = if (roleOrWork.isBlank()) "Farm Worker" else roleOrWork.trim(),
                paymentMode = if (paymentMode.isBlank()) "Cash" else paymentMode.trim(),
                salaryBudgetId = salaryBudgetId,
                notes = notes.trim()
            )
            val insertedId = repository.insertSalaryRecord(record)
            val savedRecord = record.copy(id = insertedId.toInt())
            getAppContext(context)?.let { ctx ->
                syncSingleSalaryToSheet(ctx, savedRecord, action = "ADD")
            }
        }
    }

    fun updateSalaryRecord(record: SalaryRecord, context: Context? = null) {
        viewModelScope.launch {
            val updated = record.copy(
                workerName = record.workerName.trim(),
                paidBy = if (record.paidBy.isBlank()) "Tapash (Owner)" else record.paidBy.trim(),
                roleOrWork = if (record.roleOrWork.isBlank()) "Farm Worker" else record.roleOrWork.trim(),
                paymentMode = if (record.paymentMode.isBlank()) "Cash" else record.paymentMode.trim(),
                notes = record.notes.trim()
            )
            repository.updateSalaryRecord(updated)
            getAppContext(context)?.let { ctx ->
                syncSingleSalaryToSheet(ctx, updated, action = "UPDATE")
            }
        }
    }

    fun deleteSalaryRecord(record: SalaryRecord, context: Context? = null) {
        viewModelScope.launch {
            repository.deleteSalaryRecord(record)
            getAppContext(context)?.let { ctx ->
                syncSalaryDeleteToSheet(ctx, record.id)
            }
        }
    }

    // Salary CSV Import
    fun importSalaryCsv(
        csvText: String,
        context: Context? = null,
        onComplete: (successCount: Int, errorCount: Int) -> Unit
    ) {
        viewModelScope.launch {
            var success = 0
            var error = 0
            val lines = csvText.lines()
            if (lines.isEmpty()) {
                onComplete(0, 0)
                return@launch
            }

            val newlyCreatedSalaries = mutableListOf<SalaryRecord>()
            val headerLine = lines[0].lowercase()
            val hasHeader = headerLine.contains("date") || headerLine.contains("worker") ||
                    headerLine.contains("name") || headerLine.contains("salary") ||
                    headerLine.contains("amount") || headerLine.contains("paid")
            val startIdx = if (hasHeader) 1 else 0

            for (i in startIdx until lines.size) {
                val line = lines[i]
                if (line.isBlank()) continue
                try {
                    val rawParts = if (line.contains("\t")) {
                        line.split("\t").map { it.trim().removeSurrounding("\"") }
                    } else {
                        parseCsvLine(line)
                    }
                    val parts = rawParts.filter { it.isNotBlank() }
                    if (parts.isEmpty()) continue

                    val firstPart = rawParts.getOrElse(0) { "" }.trim()
                    val secondPart = rawParts.getOrElse(1) { "" }.trim()

                    if (secondPart.uppercase() == "BUDGET" || secondPart.uppercase() == "SALARY_BUDGET") {
                        val dateLong = parseDate(firstPart)
                        val sourceName = rawParts.getOrElse(2) { "Farm Salary Budget" }.trim()
                        val amount = rawParts.getOrElse(3) { "0" }.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                        val notes = if (rawParts.size > 7) rawParts[7].trim() else rawParts.getOrElse(4) { "" }.trim()
                        if (amount > 0) {
                            repository.insertSalaryBudget(
                                SalaryBudget(
                                    sourceName = if (sourceName.isBlank()) "Farm Salary Budget" else sourceName,
                                    amount = amount,
                                    date = dateLong,
                                    notes = notes
                                )
                            )
                            success++
                        } else {
                            error++
                        }
                    } else {
                        // Worker Salary Payment
                        var dateStr = ""
                        var workerName = ""
                        var amount = 0.0
                        var paidBy = "Tapash (Owner)"
                        var role = "Farm Worker"
                        var paymentMode = "Cash"
                        var notes = ""

                        if (secondPart.uppercase() == "SALARY" && rawParts.size >= 4) {
                            dateStr = firstPart
                            workerName = rawParts[2].trim()
                            amount = rawParts[3].replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                            if (rawParts.size > 4 && rawParts[4].isNotBlank()) paidBy = rawParts[4].trim()
                            if (rawParts.size > 5 && rawParts[5].isNotBlank()) role = rawParts[5].trim()
                            if (rawParts.size > 6 && rawParts[6].isNotBlank()) paymentMode = rawParts[6].trim()
                            if (rawParts.size > 7) notes = rawParts[7].trim()
                        } else if (rawParts.size >= 3) {
                            dateStr = firstPart
                            workerName = secondPart
                            amount = rawParts[2].replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                            if (rawParts.size > 3 && rawParts[3].isNotBlank()) paidBy = rawParts[3].trim()
                            if (rawParts.size > 4 && rawParts[4].isNotBlank()) role = rawParts[4].trim()
                            if (rawParts.size > 5 && rawParts[5].isNotBlank()) paymentMode = rawParts[5].trim()
                            if (rawParts.size > 6) notes = rawParts[6].trim()
                        } else if (rawParts.size == 2) {
                            workerName = firstPart
                            amount = secondPart.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                        }

                        if (workerName.isNotBlank() && amount > 0) {
                            val dateLong = if (dateStr.isNotBlank()) parseDate(dateStr) else System.currentTimeMillis()
                            val salaryRecord = SalaryRecord(
                                workerName = workerName,
                                amount = amount,
                                date = dateLong,
                                paidBy = if (paidBy.isBlank()) "Tapash (Owner)" else paidBy,
                                roleOrWork = if (role.isBlank()) "Farm Worker" else role,
                                paymentMode = if (paymentMode.isBlank()) "Cash" else paymentMode,
                                notes = notes
                            )
                            val insertedId = repository.insertSalaryRecord(salaryRecord)
                            newlyCreatedSalaries.add(salaryRecord.copy(id = insertedId.toInt()))
                            success++
                        } else {
                            error++
                        }
                    }
                } catch (e: Exception) {
                    error++
                }
            }

            // Sync imported salaries to Google Sheets if context provided and auto-sync enabled
            if (context != null && GoogleSheetsSyncManager.isAutoSyncEnabled(context)) {
                for (salary in newlyCreatedSalaries) {
                    syncSingleSalaryToSheet(context, salary, action = "ADD")
                }
            }

            onComplete(success, error)
        }
    }

    // Google Sheets Sync Functions
    fun clearSyncStatus() {
        _syncStatus.value = null
    }

    fun syncSingleExpenseToSheet(
        context: Context,
        expense: Expense,
        action: String = "ADD"
    ) {
        viewModelScope.launch {
            if (!GoogleSheetsSyncManager.isAutoSyncEnabled(context)) return@launch
            val url = GoogleSheetsSyncManager.getWebhookUrl(context)
            if (url.isBlank()) return@launch

            val recordId = "EXP-${expense.id}"
            val row = GoogleSheetsSyncManager.formatExpenseRow(
                id = expense.id,
                dateLong = expense.date,
                title = expense.productName,
                category = expense.category,
                amount = expense.amount,
                nature = expense.expenseType,
                qty = expense.quantity,
                weight = expense.weight,
                unit = expense.unitType,
                notes = expense.unitType?.let { "Unit: $it" } ?: ""
            )

            if (action == "UPDATE") {
                GoogleSheetsSyncManager.updateRow(context, "Expenses", recordId, row)
            } else {
                GoogleSheetsSyncManager.sendRow(context, "Expenses", row, recordId = recordId, action = "ADD")
            }
        }
    }

    fun syncExpenseDeleteToSheet(
        context: Context,
        id: Int
    ) {
        viewModelScope.launch {
            if (!GoogleSheetsSyncManager.isAutoSyncEnabled(context)) return@launch
            val url = GoogleSheetsSyncManager.getWebhookUrl(context)
            if (url.isBlank()) return@launch

            val recordId = "EXP-$id"
            GoogleSheetsSyncManager.deleteRow(context, "Expenses", recordId)
        }
    }

    fun syncSingleSalaryToSheet(
        context: Context,
        record: SalaryRecord,
        action: String = "ADD"
    ) {
        viewModelScope.launch {
            if (!GoogleSheetsSyncManager.isAutoSyncEnabled(context)) return@launch
            val url = GoogleSheetsSyncManager.getWebhookUrl(context)
            if (url.isBlank()) return@launch

            val recordId = "SAL-${record.id}"
            val row = GoogleSheetsSyncManager.formatSalaryRow(
                id = record.id,
                dateLong = record.date,
                workerName = record.workerName,
                role = record.roleOrWork,
                amount = record.amount,
                paidBy = record.paidBy,
                paymentMode = record.paymentMode,
                notes = record.notes
            )

            if (action == "UPDATE") {
                GoogleSheetsSyncManager.updateRow(context, "Salary", recordId, row)
            } else {
                GoogleSheetsSyncManager.sendRow(context, "Salary", row, recordId = recordId, action = "ADD")
            }
        }
    }

    fun syncSalaryDeleteToSheet(
        context: Context,
        id: Int
    ) {
        viewModelScope.launch {
            if (!GoogleSheetsSyncManager.isAutoSyncEnabled(context)) return@launch
            val url = GoogleSheetsSyncManager.getWebhookUrl(context)
            if (url.isBlank()) return@launch

            val recordId = "SAL-$id"
            GoogleSheetsSyncManager.deleteRow(context, "Salary", recordId)
        }
    }

    fun syncSingleSurveyToSheet(
        context: Context,
        record: SurveyRecord,
        action: String = "ADD"
    ) {
        viewModelScope.launch {
            if (!GoogleSheetsSyncManager.isAutoSyncEnabled(context)) return@launch
            val url = GoogleSheetsSyncManager.getWebhookUrl(context)
            if (url.isBlank()) return@launch

            val recordId = "SUR-${record.id}"
            val row = GoogleSheetsSyncManager.formatSurveyorRow(
                id = record.id,
                dateLong = record.date,
                clientOrLocation = record.clientName,
                poleCount = record.poleCount,
                ratePerPole = record.ratePerPole,
                amountReceived = record.amountReceived,
                status = "Done (Pending: ₹${record.amountPending})",
                remarks = record.notes
            )

            if (action == "UPDATE") {
                GoogleSheetsSyncManager.updateRow(context, "Surveyor", recordId, row)
            } else {
                GoogleSheetsSyncManager.sendRow(context, "Surveyor", row, recordId = recordId, action = "ADD")
            }
        }
    }

    fun syncSurveyDeleteToSheet(
        context: Context,
        id: Int
    ) {
        viewModelScope.launch {
            if (!GoogleSheetsSyncManager.isAutoSyncEnabled(context)) return@launch
            val url = GoogleSheetsSyncManager.getWebhookUrl(context)
            if (url.isBlank()) return@launch

            val recordId = "SUR-$id"
            GoogleSheetsSyncManager.deleteRow(context, "Surveyor", recordId)
        }
    }

    fun testGoogleSheetsConnection(
        context: Context,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _syncStatus.value = Pair(true, "Testing Google Sheets connection...")
            val testRow = listOf(
                "TEST-0",
                SimpleDateFormat("dd-MMMM-yyyy", Locale.getDefault()).format(Date()),
                "Connection Test",
                "System",
                0.0,
                "Test",
                "",
                "",
                "",
                System.currentTimeMillis(),
                "Verified from App"
            )
            val result = GoogleSheetsSyncManager.sendRow(context, "Expenses", testRow, "TEST-0", "ADD")
            result.fold(
                onSuccess = {
                    _syncStatus.value = Pair(false, "Connected successfully! Webhook responded OK.")
                    onResult(true, "Connected successfully to Google Sheets!")
                },
                onFailure = { err ->
                    _syncStatus.value = Pair(false, "Connection failed: ${err.localizedMessage ?: err.message}")
                    onResult(false, err.localizedMessage ?: "Unknown error")
                }
            )
        }
    }

    fun syncAllDataToGoogleSheets(
        context: Context,
        onProgress: ((current: Int, total: Int) -> Unit)? = null,
        onComplete: (successCount: Int, failedCount: Int) -> Unit
    ) {
        viewModelScope.launch {
            _syncStatus.value = Pair(true, "Preparing records for Google Sheets sync...")
            val expenses = repository.allExpenses.first().sortedWith(compareBy<Expense> { it.date }.thenBy { it.id })
            val salaries = repository.allSalaryRecords.first().sortedWith(compareBy<SalaryRecord> { it.date }.thenBy { it.id })
            val surveys = repository.allSurveyRecords.first().sortedWith(compareBy<SurveyRecord> { it.date }.thenBy { it.id })
            val budgets = repository.allBudgets.first().sortedWith(compareBy<Budget> { it.date }.thenBy { it.id })

            val totalRecords = budgets.size + expenses.size + salaries.size + surveys.size
            if (totalRecords == 0) {
                val msg = "Local app has 0 records to upload. To download your past records from Google Sheets, tap Download."
                _syncStatus.value = Pair(false, msg)
                onComplete(0, 0)
                return@launch
            }

            // Format all rows cleanly
            val budgetRows = budgets.map { budget ->
                GoogleSheetsSyncManager.formatBudgetRow(
                    id = budget.id,
                    dateLong = budget.date,
                    senderName = budget.senderName,
                    amount = budget.amount,
                    budgetType = budget.budgetType,
                    notes = budget.notes
                )
            }

            val expenseRows = expenses.map { expense ->
                GoogleSheetsSyncManager.formatExpenseRow(
                    id = expense.id,
                    dateLong = expense.date,
                    title = expense.productName,
                    category = expense.category,
                    amount = expense.amount,
                    nature = expense.expenseType,
                    qty = expense.quantity,
                    weight = expense.weight,
                    unit = expense.unitType,
                    notes = expense.unitType?.let { "Unit: $it" } ?: ""
                )
            }

            val salaryRows = salaries.map { salary ->
                GoogleSheetsSyncManager.formatSalaryRow(
                    id = salary.id,
                    dateLong = salary.date,
                    workerName = salary.workerName,
                    role = salary.roleOrWork,
                    amount = salary.amount,
                    paidBy = salary.paidBy,
                    paymentMode = salary.paymentMode,
                    notes = salary.notes
                )
            }

            val surveyRows = surveys.map { survey ->
                GoogleSheetsSyncManager.formatSurveyorRow(
                    id = survey.id,
                    dateLong = survey.date,
                    clientOrLocation = survey.clientName,
                    poleCount = survey.poleCount,
                    ratePerPole = survey.ratePerPole,
                    amountReceived = survey.amountReceived,
                    status = "Done (Pending: ₹${survey.amountPending})",
                    remarks = survey.notes
                )
            }

            // Step 1: Attempt ultra-fast atomic batch upload first!
            _syncStatus.value = Pair(true, "Transmitting data to Google Sheets ($totalRecords records)...")
            val batchResult = GoogleSheetsSyncManager.batchSyncAll(
                context,
                budgets = budgetRows,
                expenses = expenseRows,
                salaries = salaryRows,
                surveys = surveyRows
            )

            if (batchResult.isSuccess) {
                val msg = "Upload complete: Successfully uploaded all $totalRecords records to Google Sheet!"
                _syncStatus.value = Pair(false, msg)
                onComplete(totalRecords, 0)
                return@launch
            }

            // Step 2: High-performance parallel sync with controlled concurrency
            Log.w("SheetsSync", "Batch sync unhandled or failed, falling back to accelerated parallel sync: ${batchResult.exceptionOrNull()?.message}")
            _syncStatus.value = Pair(true, "Syncing records to Google Sheets (0 / $totalRecords)...")

            data class SyncItem(val sheetType: String, val recordId: String, val row: List<Any>)
            val allItemsToSync = mutableListOf<SyncItem>()
            for (i in budgets.indices) allItemsToSync.add(SyncItem("Budgets", "BUD-${budgets[i].id}", budgetRows[i]))
            for (i in expenses.indices) allItemsToSync.add(SyncItem("Expenses", "EXP-${expenses[i].id}", expenseRows[i]))
            for (i in salaries.indices) allItemsToSync.add(SyncItem("Salary", "SAL-${salaries[i].id}", salaryRows[i]))
            for (i in surveys.indices) allItemsToSync.add(SyncItem("Surveyor", "SUR-${surveys[i].id}", surveyRows[i]))

            val successCounter = AtomicInteger(0)
            val failedCounter = AtomicInteger(0)
            val processedCounter = AtomicInteger(0)
            val concurrencyLimiter = Semaphore(5) // 5 concurrent worker threads for speed without hitting quota limits

            suspend fun uploadRowWithRetry(sheetType: String, recordId: String, row: List<Any>): Boolean {
                var attempt = 0
                while (attempt < 3) {
                    attempt++
                    val res = GoogleSheetsSyncManager.updateRow(context, sheetType, recordId, row)
                    if (res.isSuccess) {
                        return true
                    }
                    if (attempt < 3) {
                        delay(250L * attempt)
                    }
                }
                return false
            }

            // Run in parallel across background IO threads
            val jobs = allItemsToSync.map { item ->
                async(Dispatchers.IO) {
                    concurrencyLimiter.withPermit {
                        val ok = uploadRowWithRetry(item.sheetType, item.recordId, item.row)
                        if (ok) successCounter.incrementAndGet() else failedCounter.incrementAndGet()
                        val curr = processedCounter.incrementAndGet()
                        onProgress?.invoke(curr, totalRecords)
                        _syncStatus.value = Pair(true, "Syncing to Google Sheets ($curr / $totalRecords)...")
                    }
                }
            }
            jobs.awaitAll()

            val success = successCounter.get()
            val failed = failedCounter.get()

            val msg = "Sync complete: $success rows synced successfully${if (failed > 0) ", $failed failed" else ""}."
            _syncStatus.value = Pair(false, msg)
            onComplete(success, failed)
        }
    }

    fun restoreAllFromGoogleSheets(
        context: Context,
        onComplete: (success: Boolean, message: String) -> Unit
    ) {
        viewModelScope.launch {
            _syncStatus.value = Pair(true, "Downloading past records from Google Sheets...")
            val result = GoogleSheetsSyncManager.fetchAllData(context)
            result.fold(
                onSuccess = { backupData ->
                    val summaryMsg = withContext(Dispatchers.IO) {
                        val existingExpenses = repository.allExpenses.first()
                        val existingSalaries = repository.allSalaryRecords.first()
                        val existingSurveys = repository.allSurveyRecords.first()
                        val existingBudgets = repository.allBudgets.first()

                        val existingBudgetById = existingBudgets.associateBy { it.id }
                        val existingExpenseById = existingExpenses.associateBy { it.id }
                        val existingSalaryById = existingSalaries.associateBy { it.id }
                        val existingSurveyById = existingSurveys.associateBy { it.id }

                        // O(1) composite hash indexes for fallback matching (avoids O(N^2) scans)
                        val existingBudgetsByKey = existingBudgets.groupBy {
                            "${it.senderName.lowercase()}|${Math.round(it.amount * 100)}"
                        }
                        val existingExpensesByKey = existingExpenses.groupBy {
                            "${it.productName.lowercase()}|${Math.round(it.amount * 100)}"
                        }
                        val existingSalariesByKey = existingSalaries.groupBy {
                            "${it.workerName.lowercase()}|${Math.round(it.amount * 100)}"
                        }
                        val existingSurveysByKey = existingSurveys.groupBy {
                            "${it.clientName.lowercase()}|${it.poleCount}"
                        }

                        val budgetsToInsert = mutableListOf<Budget>()
                        val budgetsToUpdate = mutableListOf<Budget>()
                        val expensesToInsert = mutableListOf<Expense>()
                        val expensesToUpdate = mutableListOf<Expense>()
                        val salariesToInsert = mutableListOf<SalaryRecord>()
                        val salariesToUpdate = mutableListOf<SalaryRecord>()
                        val surveysToInsert = mutableListOf<SurveyRecord>()
                        val surveysToUpdate = mutableListOf<SurveyRecord>()

                        // Restore & Upsert Budgets (Ascending date order)
                        val seenBudgetIds = existingBudgetById.keys.toMutableSet()
                        for (bud in backupData.budgets.sortedWith(compareBy<Budget> { it.date }.thenBy { it.id })) {
                            val match = (if (bud.id > 0) existingBudgetById[bud.id] else null)
                                ?: existingBudgetsByKey["${bud.senderName.lowercase()}|${Math.round(bud.amount * 100)}"]
                                    ?.firstOrNull { Math.abs(it.date - bud.date) < 86_400_000L }
                            if (match == null) {
                                val toInsert = if (bud.id > 0 && seenBudgetIds.add(bud.id)) bud else bud.copy(id = 0)
                                budgetsToInsert.add(toInsert)
                            } else {
                                val hasChanges = match.date != bud.date ||
                                    Math.abs(match.amount - bud.amount) >= 0.01 ||
                                    match.senderName != bud.senderName ||
                                    match.budgetType != bud.budgetType ||
                                    match.notes != bud.notes
                                if (hasChanges) {
                                    budgetsToUpdate.add(bud.copy(id = match.id))
                                }
                            }
                        }

                        // Restore & Upsert Expenses (Ascending date order)
                        val seenExpenseIds = existingExpenseById.keys.toMutableSet()
                        for (exp in backupData.expenses.sortedWith(compareBy<Expense> { it.date }.thenBy { it.id })) {
                            val match = (if (exp.id > 0) existingExpenseById[exp.id] else null)
                                ?: existingExpensesByKey["${exp.productName.lowercase()}|${Math.round(exp.amount * 100)}"]
                                    ?.firstOrNull { Math.abs(it.date - exp.date) < 86_400_000L }
                            if (match == null) {
                                val toInsert = if (exp.id > 0 && seenExpenseIds.add(exp.id)) exp else exp.copy(id = 0)
                                expensesToInsert.add(toInsert)
                            } else {
                                val hasChanges = match.date != exp.date ||
                                    Math.abs(match.amount - exp.amount) >= 0.01 ||
                                    match.productName != exp.productName ||
                                    match.category != exp.category ||
                                    match.expenseType != exp.expenseType ||
                                    match.quantity != exp.quantity ||
                                    match.weight != exp.weight ||
                                    match.unitType != exp.unitType
                                if (hasChanges) {
                                    expensesToUpdate.add(exp.copy(id = match.id, budgetId = match.budgetId ?: exp.budgetId))
                                }
                            }
                        }

                        // Restore & Upsert Salaries (Ascending date order)
                        val seenSalaryIds = existingSalaryById.keys.toMutableSet()
                        for (sal in backupData.salaryRecords.sortedWith(compareBy<SalaryRecord> { it.date }.thenBy { it.id })) {
                            val match = (if (sal.id > 0) existingSalaryById[sal.id] else null)
                                ?: existingSalariesByKey["${sal.workerName.lowercase()}|${Math.round(sal.amount * 100)}"]
                                    ?.firstOrNull { Math.abs(it.date - sal.date) < 86_400_000L }
                            if (match == null) {
                                val toInsert = if (sal.id > 0 && seenSalaryIds.add(sal.id)) sal else sal.copy(id = 0)
                                salariesToInsert.add(toInsert)
                            } else {
                                val hasChanges = match.date != sal.date ||
                                    Math.abs(match.amount - sal.amount) >= 0.01 ||
                                    match.workerName != sal.workerName ||
                                    match.roleOrWork != sal.roleOrWork ||
                                    match.paidBy != sal.paidBy ||
                                    match.paymentMode != sal.paymentMode ||
                                    match.notes != sal.notes
                                if (hasChanges) {
                                    salariesToUpdate.add(sal.copy(id = match.id))
                                }
                            }
                        }

                        // Restore & Upsert Surveys (Ascending date order)
                        val seenSurveyIds = existingSurveyById.keys.toMutableSet()
                        for (sur in backupData.surveyRecords.sortedWith(compareBy<SurveyRecord> { it.date }.thenBy { it.id })) {
                            val match = (if (sur.id > 0) existingSurveyById[sur.id] else null)
                                ?: existingSurveysByKey["${sur.clientName.lowercase()}|${sur.poleCount}"]
                                    ?.firstOrNull { Math.abs(it.date - sur.date) < 86_400_000L }
                            if (match == null) {
                                val toInsert = if (sur.id > 0 && seenSurveyIds.add(sur.id)) sur else sur.copy(id = 0)
                                surveysToInsert.add(toInsert)
                            } else {
                                val hasChanges = match.date != sur.date ||
                                    match.clientName != sur.clientName ||
                                    match.poleCount != sur.poleCount ||
                                    Math.abs(match.ratePerPole - sur.ratePerPole) >= 0.01 ||
                                    Math.abs(match.amountReceived - sur.amountReceived) >= 0.01 ||
                                    match.notes != sur.notes
                                if (hasChanges) {
                                    surveysToUpdate.add(sur.copy(id = match.id))
                                }
                            }
                        }

                        // Commit everything in ONE single SQLite transaction so Room emits ONCE instead of hundreds of times
                        val hasAnyDbChange = budgetsToInsert.isNotEmpty() || budgetsToUpdate.isNotEmpty() ||
                            expensesToInsert.isNotEmpty() || expensesToUpdate.isNotEmpty() ||
                            salariesToInsert.isNotEmpty() || salariesToUpdate.isNotEmpty() ||
                            surveysToInsert.isNotEmpty() || surveysToUpdate.isNotEmpty()

                        if (hasAnyDbChange) {
                            repository.runInTransaction {
                                repository.insertBudgets(budgetsToInsert)
                                repository.updateBudgets(budgetsToUpdate)
                                repository.insertExpenses(expensesToInsert)
                                repository.updateExpenses(expensesToUpdate)
                                repository.insertSalaryRecords(salariesToInsert)
                                repository.updateSalaryRecords(salariesToUpdate)
                                repository.insertSurveyRecords(surveysToInsert)
                                repository.updateSurveyRecords(surveysToUpdate)
                            }
                        }

                        val restoredBudgets = budgetsToInsert.size
                        val updatedBudgets = budgetsToUpdate.size
                        val restoredExpenses = expensesToInsert.size
                        val updatedExpenses = expensesToUpdate.size
                        val restoredSalaries = salariesToInsert.size
                        val updatedSalaries = salariesToUpdate.size
                        val restoredSurveys = surveysToInsert.size
                        val updatedSurveys = surveysToUpdate.size

                        val totalRestored = restoredExpenses + restoredSalaries + restoredSurveys + restoredBudgets
                        val totalUpdated = updatedExpenses + updatedSalaries + updatedSurveys + updatedBudgets
                        if (totalRestored > 0 || totalUpdated > 0) {
                            val parts = mutableListOf<String>()
                            if (totalRestored > 0) {
                                parts.add("Downloaded $totalRestored new ($restoredExpenses expenses, $restoredBudgets budgets, $restoredSalaries salaries, $restoredSurveys surveys)")
                            }
                            if (totalUpdated > 0) {
                                parts.add("Updated $totalUpdated existing ($updatedExpenses expenses, $updatedBudgets budgets, $updatedSalaries salaries, $updatedSurveys surveys)")
                            }
                            parts.joinToString(" and ") + "."
                        } else if (backupData.expenses.isEmpty() && backupData.salaryRecords.isEmpty() && backupData.surveyRecords.isEmpty() && backupData.budgets.isEmpty()) {
                            "Connected to Google Sheet, but 0 records were found to restore. Please ensure your Google Apps Script is updated and deployed as a 'New Version' under Deploy > Manage deployments."
                        } else {
                            "All records are completely up-to-date with Google Sheets (${backupData.expenses.size} expenses checked)."
                        }
                    }

                    _syncStatus.value = Pair(false, summaryMsg)
                    onComplete(true, summaryMsg)
                },
                onFailure = { err ->
                    val errMsg = "Failed to restore: ${err.localizedMessage ?: err.message}"
                    _syncStatus.value = Pair(false, errMsg)
                    onComplete(false, errMsg)
                }
            )
        }
    }

    fun autoSyncOnLaunch(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            // Delay 2.5s so cold-start rendering gets 100% CPU priority with zero contention
            delay(2_500L)
            if (!GoogleSheetsSyncManager.shouldRunAutoSync(context)) return@launch

            try {
                val result = GoogleSheetsSyncManager.fetchAllData(context)
                result.onSuccess { backupData ->
                    val existingExpenses = repository.allExpenses.first()
                    val existingSalaries = repository.allSalaryRecords.first()
                    val existingSurveys = repository.allSurveyRecords.first()
                    val existingBudgets = repository.allBudgets.first()

                    val existingBudgetById = existingBudgets.associateBy { it.id }
                    val existingExpenseById = existingExpenses.associateBy { it.id }
                    val existingSalaryById = existingSalaries.associateBy { it.id }
                    val existingSurveyById = existingSurveys.associateBy { it.id }

                    // O(1) composite lookup maps prevent O(N^2) CPU spikes on 200-1000+ records
                    val existingBudgetsByKey = existingBudgets.groupBy {
                        "${it.senderName.lowercase()}|${Math.round(it.amount * 100)}"
                    }
                    val existingExpensesByKey = existingExpenses.groupBy {
                        "${it.productName.lowercase()}|${Math.round(it.amount * 100)}"
                    }
                    val existingSalariesByKey = existingSalaries.groupBy {
                        "${it.workerName.lowercase()}|${Math.round(it.amount * 100)}"
                    }
                    val existingSurveysByKey = existingSurveys.groupBy {
                        "${it.clientName.lowercase()}|${it.poleCount}"
                    }

                    val budgetsToInsert = mutableListOf<Budget>()
                    val budgetsToUpdate = mutableListOf<Budget>()
                    val expensesToInsert = mutableListOf<Expense>()
                    val expensesToUpdate = mutableListOf<Expense>()
                    val salariesToInsert = mutableListOf<SalaryRecord>()
                    val salariesToUpdate = mutableListOf<SalaryRecord>()
                    val surveysToInsert = mutableListOf<SurveyRecord>()
                    val surveysToUpdate = mutableListOf<SurveyRecord>()

                    val seenBudgetIds = existingBudgetById.keys.toMutableSet()
                    for (bud in backupData.budgets.sortedWith(compareBy<Budget> { it.date }.thenBy { it.id })) {
                        val match = (if (bud.id > 0) existingBudgetById[bud.id] else null)
                            ?: existingBudgetsByKey["${bud.senderName.lowercase()}|${Math.round(bud.amount * 100)}"]
                                ?.firstOrNull()
                        if (match == null) {
                            val toInsert = if (bud.id > 0 && seenBudgetIds.add(bud.id)) bud else bud.copy(id = 0)
                            budgetsToInsert.add(toInsert)
                        } else {
                            val hasChanges = match.date != bud.date ||
                                Math.abs(match.amount - bud.amount) >= 0.01 ||
                                match.senderName != bud.senderName ||
                                match.budgetType != bud.budgetType ||
                                match.notes != bud.notes
                            if (hasChanges) {
                                budgetsToUpdate.add(bud.copy(id = match.id))
                            }
                        }
                    }

                    val seenExpenseIds = existingExpenseById.keys.toMutableSet()
                    for (exp in backupData.expenses.sortedWith(compareBy<Expense> { it.date }.thenBy { it.id })) {
                        val match = (if (exp.id > 0) existingExpenseById[exp.id] else null)
                            ?: existingExpensesByKey["${exp.productName.lowercase()}|${Math.round(exp.amount * 100)}"]
                                ?.firstOrNull { Math.abs(it.date - exp.date) < 86_400_000L }
                        if (match == null) {
                            val toInsert = if (exp.id > 0 && seenExpenseIds.add(exp.id)) exp else exp.copy(id = 0)
                            expensesToInsert.add(toInsert)
                        } else {
                            val hasChanges = match.date != exp.date ||
                                Math.abs(match.amount - exp.amount) >= 0.01 ||
                                match.productName != exp.productName ||
                                match.category != exp.category ||
                                match.expenseType != exp.expenseType ||
                                match.quantity != exp.quantity ||
                                match.weight != exp.weight ||
                                match.unitType != exp.unitType
                            if (hasChanges) {
                                expensesToUpdate.add(exp.copy(id = match.id, budgetId = match.budgetId ?: exp.budgetId))
                            }
                        }
                    }

                    val seenSalaryIds = existingSalaryById.keys.toMutableSet()
                    for (sal in backupData.salaryRecords.sortedWith(compareBy<SalaryRecord> { it.date }.thenBy { it.id })) {
                        val match = (if (sal.id > 0) existingSalaryById[sal.id] else null)
                            ?: existingSalariesByKey["${sal.workerName.lowercase()}|${Math.round(sal.amount * 100)}"]
                                ?.firstOrNull { Math.abs(it.date - sal.date) < 86_400_000L }
                        if (match == null) {
                            val toInsert = if (sal.id > 0 && seenSalaryIds.add(sal.id)) sal else sal.copy(id = 0)
                            salariesToInsert.add(toInsert)
                        } else {
                            val hasChanges = match.date != sal.date ||
                                Math.abs(match.amount - sal.amount) >= 0.01 ||
                                match.workerName != sal.workerName ||
                                match.roleOrWork != sal.roleOrWork ||
                                match.paidBy != sal.paidBy ||
                                match.paymentMode != sal.paymentMode ||
                                match.notes != sal.notes
                            if (hasChanges) {
                                salariesToUpdate.add(sal.copy(id = match.id))
                            }
                        }
                    }

                    val seenSurveyIds = existingSurveyById.keys.toMutableSet()
                    for (sur in backupData.surveyRecords.sortedWith(compareBy<SurveyRecord> { it.date }.thenBy { it.id })) {
                        val match = (if (sur.id > 0) existingSurveyById[sur.id] else null)
                            ?: existingSurveysByKey["${sur.clientName.lowercase()}|${sur.poleCount}"]
                                ?.firstOrNull { Math.abs(it.date - sur.date) < 86_400_000L }
                        if (match == null) {
                            val toInsert = if (sur.id > 0 && seenSurveyIds.add(sur.id)) sur else sur.copy(id = 0)
                            surveysToInsert.add(toInsert)
                        } else {
                            val hasChanges = match.date != sur.date ||
                                match.clientName != sur.clientName ||
                                match.poleCount != sur.poleCount ||
                                Math.abs(match.ratePerPole - sur.ratePerPole) >= 0.01 ||
                                Math.abs(match.amountReceived - sur.amountReceived) >= 0.01 ||
                                match.notes != sur.notes
                            if (hasChanges) {
                                surveysToUpdate.add(sur.copy(id = match.id))
                            }
                        }
                    }

                    val restoredCount = budgetsToInsert.size + expensesToInsert.size + salariesToInsert.size + surveysToInsert.size
                    val updatedCount = budgetsToUpdate.size + expensesToUpdate.size + salariesToUpdate.size + surveysToUpdate.size

                    if (restoredCount > 0 || updatedCount > 0) {
                        repository.runInTransaction {
                            repository.insertBudgets(budgetsToInsert)
                            repository.updateBudgets(budgetsToUpdate)
                            repository.insertExpenses(expensesToInsert)
                            repository.updateExpenses(expensesToUpdate)
                            repository.insertSalaryRecords(salariesToInsert)
                            repository.updateSalaryRecords(salariesToUpdate)
                            repository.insertSurveyRecords(surveysToInsert)
                            repository.updateSurveyRecords(surveysToUpdate)
                        }
                        _syncStatus.value = Pair(false, "Auto-synced: $restoredCount new, $updatedCount updated records.")
                    }
                }
            } catch (_: Exception) {
                // Silent background restore
            }
        }
    }

    fun cleanAndFormatGoogleSheet(
        context: Context,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _syncStatus.value = Pair(true, "Formatting Google Sheet & removing clutter...")
            val result = GoogleSheetsSyncManager.cleanAndFormatSheets(context)
            result.fold(
                onSuccess = {
                    _syncStatus.value = Pair(false, "Google Sheet organized & clutter-free!")
                    onResult(true, "Google Sheet formatted! Duplicates removed, headers styled, and columns auto-fitted.")
                },
                onFailure = { err ->
                    _syncStatus.value = Pair(false, "Clean error: ${err.localizedMessage ?: err.message}")
                    onResult(false, err.localizedMessage ?: "Failed to clean sheet")
                }
            )
        }
    }
}

// Custom ViewModel Factory
class FinanceViewModelFactory(
    private val repository: FinanceRepository,
    private val application: Application? = null
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FinanceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return FinanceViewModel(repository, application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

// Fast O(B log B) indexed budget resolver replacing repeated O(B) scans
private class FastBudgetResolver(budgets: List<Budget>) {
    private val budgetsById: Map<Int, Budget> = budgets.associateBy { it.id }
    private val budgetsByTypeAsc: Map<String, List<Budget>> = budgets
        .groupBy { it.budgetType.lowercase(Locale.ROOT) }
        .mapValues { (_, list) -> list.sortedBy { it.date } }

    fun resolve(expense: Expense): Budget? {
        if (expense.budgetId != null) {
            return budgetsById[expense.budgetId]
        }
        val matching = budgetsByTypeAsc[expense.expenseType.lowercase(Locale.ROOT)] ?: return null
        if (matching.isEmpty()) return null
        if (matching.size == 1) return matching[0]

        // Binary search for the latest budget with date <= expense.date
        var lo = 0
        var hi = matching.size - 1
        var best = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (matching[mid].date <= expense.date) {
                best = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return if (best >= 0) matching[best] else matching[0]
    }
}

// Helper function to resolve budget for an expense dynamically if not explicitly linked
fun resolveBudgetForExpense(expense: Expense, budgets: List<Budget>): Budget? {
    if (expense.budgetId != null) {
        return budgets.find { it.id == expense.budgetId }
    }
    val matchingBudgets = budgets.filter { b ->
        b.budgetType.equals(expense.expenseType, ignoreCase = true)
    }
    if (matchingBudgets.isEmpty()) return null
    if (matchingBudgets.size == 1) return matchingBudgets.first()

    val onOrBefore = matchingBudgets.filter { b -> b.date <= expense.date }
    return if (onOrBefore.isNotEmpty()) {
        onOrBefore.maxByOrNull { it.date }
    } else {
        matchingBudgets.minByOrNull { it.date }
    }
}

private val STANDARD_CATEGORIES_MAP: Map<String, String> = listOf(
    "Petrol", "Grocery", "Travel", "Household", "Food & Dining", "Accomodation", "Supply", "Payment",
    "Transport", "Accommodation", "Groceries", "Supplies", "Utilities", "Shopping",
    "Entertainment", "Health", "Education", "Investments",
    "Fuel", "Bills", "Personal", "Professional", "Others"
).associateBy { it.lowercase(Locale.ROOT) }

// O(1) category normalizer to prevent duplicate categories
fun normalizeCategory(rawCategory: String): String {
    val trimmed = rawCategory.trim()
    if (trimmed.isBlank()) return "Others"

    val matched = STANDARD_CATEGORIES_MAP[trimmed.lowercase(Locale.ROOT)]
    if (matched != null) return matched

    return trimmed.lowercase().split(" ")
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        }
}
