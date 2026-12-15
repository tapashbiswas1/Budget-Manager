package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class FinanceRepository(
    private val budgetDao: BudgetDao,
    private val expenseDao: ExpenseDao,
    private val surveyRecordDao: SurveyRecordDao,
    private val salaryDao: SalaryDao,
    private val database: AppDatabase? = null
) {
    val allBudgets: Flow<List<Budget>> = budgetDao.getAllBudgets()
    val allExpenses: Flow<List<Expense>> = expenseDao.getAllExpenses()
    val allSurveyRecords: Flow<List<SurveyRecord>> = surveyRecordDao.getAllSurveyRecords()
    val allSalaryBudgets: Flow<List<SalaryBudget>> = salaryDao.getAllSalaryBudgets()
    val allSalaryRecords: Flow<List<SalaryRecord>> = salaryDao.getAllSalaryRecords()

    suspend fun <R> runInTransaction(block: suspend () -> R): R {
        return if (database != null) {
            database.withTransaction(block)
        } else {
            block()
        }
    }

    suspend fun insertSalaryBudget(budget: SalaryBudget): Long {
        return salaryDao.insertSalaryBudget(budget)
    }

    suspend fun insertSalaryBudgets(budgets: List<SalaryBudget>): List<Long> {
        if (budgets.isEmpty()) return emptyList()
        return salaryDao.insertSalaryBudgets(budgets)
    }

    suspend fun updateSalaryBudget(budget: SalaryBudget) {
        salaryDao.updateSalaryBudget(budget)
    }

    suspend fun deleteSalaryBudget(budget: SalaryBudget) {
        salaryDao.deleteSalaryBudget(budget)
    }

    suspend fun insertSalaryRecord(record: SalaryRecord): Long {
        return salaryDao.insertSalaryRecord(record)
    }

    suspend fun insertSalaryRecords(records: List<SalaryRecord>): List<Long> {
        if (records.isEmpty()) return emptyList()
        return salaryDao.insertSalaryRecords(records)
    }

    suspend fun updateSalaryRecord(record: SalaryRecord) {
        salaryDao.updateSalaryRecord(record)
    }

    suspend fun updateSalaryRecords(records: List<SalaryRecord>) {
        if (records.isEmpty()) return
        salaryDao.updateSalaryRecords(records)
    }

    suspend fun deleteSalaryRecord(record: SalaryRecord) {
        salaryDao.deleteSalaryRecord(record)
    }

    suspend fun insertSurveyRecord(record: SurveyRecord): Long {
        return surveyRecordDao.insertSurveyRecord(record)
    }

    suspend fun insertSurveyRecords(records: List<SurveyRecord>): List<Long> {
        if (records.isEmpty()) return emptyList()
        return surveyRecordDao.insertSurveyRecords(records)
    }

    suspend fun updateSurveyRecord(record: SurveyRecord) {
        surveyRecordDao.updateSurveyRecord(record)
    }

    suspend fun updateSurveyRecords(records: List<SurveyRecord>) {
        if (records.isEmpty()) return
        surveyRecordDao.updateSurveyRecords(records)
    }

    suspend fun deleteSurveyRecord(record: SurveyRecord) {
        surveyRecordDao.deleteSurveyRecord(record)
    }

    fun getExpensesForBudget(budgetId: Int): Flow<List<Expense>> {
        return expenseDao.getExpensesForBudget(budgetId)
    }

    suspend fun getBudgetById(id: Int): Budget? {
        return budgetDao.getBudgetById(id)
    }

    suspend fun insertBudget(budget: Budget): Long {
        return budgetDao.insertBudget(budget)
    }

    suspend fun insertBudgets(budgets: List<Budget>): List<Long> {
        if (budgets.isEmpty()) return emptyList()
        return budgetDao.insertBudgets(budgets)
    }

    suspend fun updateBudget(budget: Budget) {
        budgetDao.updateBudget(budget)
    }

    suspend fun updateBudgets(budgets: List<Budget>) {
        if (budgets.isEmpty()) return
        budgetDao.updateBudgets(budgets)
    }

    suspend fun deleteBudget(budget: Budget) {
        budgetDao.deleteBudget(budget)
    }

    suspend fun insertExpense(expense: Expense): Long {
        return expenseDao.insertExpense(expense)
    }

    suspend fun insertExpenses(expenses: List<Expense>): List<Long> {
        if (expenses.isEmpty()) return emptyList()
        return expenseDao.insertExpenses(expenses)
    }

    suspend fun updateExpense(expense: Expense) {
        expenseDao.updateExpense(expense)
    }

    suspend fun updateExpenses(expenses: List<Expense>) {
        if (expenses.isEmpty()) return
        expenseDao.updateExpenses(expenses)
    }

    suspend fun deleteExpense(expense: Expense) {
        expenseDao.deleteExpense(expense)
    }

    suspend fun deleteExpenseById(id: Int) {
        expenseDao.deleteExpenseById(id)
    }
}
