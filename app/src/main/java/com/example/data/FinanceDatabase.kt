package com.example.data

import androidx.compose.runtime.Immutable
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Immutable
@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val senderName: String,
    val amount: Double,
    val date: Long,
    val notes: String,
    val budgetType: String = "Professional" // e.g. "Personal", "Professional"
)

@Immutable
@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val budgetId: Int?, // Optional link to a budget
    val productName: String,
    val amount: Double,
    val date: Long,
    val category: String, // e.g., "Food", "Transport", "Utilities", "Others"
    val quantity: Int? = null,
    val weight: Double? = null,
    val unitType: String? = null, // e.g., "kg", "g", "pcs", "items"
    val expenseType: String = "Professional" // e.g., "Personal", "Professional"
)

@Immutable
@Entity(tableName = "survey_records")
data class SurveyRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: Long,
    val clientName: String,
    val poleCount: Int,
    val ratePerPole: Double,
    val amountReceived: Double,
    val notes: String = ""
) {
    val totalEarned: Double
        get() = poleCount * ratePerPole

    val amountPending: Double
        get() = totalEarned - amountReceived
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY date DESC")
    fun getAllBudgets(): Flow<List<Budget>>

    @Query("SELECT * FROM budgets WHERE id = :id LIMIT 1")
    suspend fun getBudgetById(id: Int): Budget?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: Budget): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgets(budgets: List<Budget>): List<Long>

    @Update
    suspend fun updateBudget(budget: Budget)

    @Update
    suspend fun updateBudgets(budgets: List<Budget>)

    @Delete
    suspend fun deleteBudget(budget: Budget)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun getAllExpenses(): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE budgetId = :budgetId ORDER BY date DESC")
    fun getExpensesForBudget(budgetId: Int): Flow<List<Expense>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<Expense>): List<Long>

    @Update
    suspend fun updateExpense(expense: Expense)

    @Update
    suspend fun updateExpenses(expenses: List<Expense>)

    @Delete
    suspend fun deleteExpense(expense: Expense)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Int)
}

@Database(entities = [Budget::class, Expense::class, SurveyRecord::class, SalaryBudget::class, SalaryRecord::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun budgetDao(): BudgetDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun surveyRecordDao(): SurveyRecordDao
    abstract fun salaryDao(): SalaryDao
}

@Immutable
@Entity(tableName = "salary_budgets")
data class SalaryBudget(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sourceName: String,
    val amount: Double,
    val date: Long,
    val notes: String = ""
)

@Immutable
@Entity(tableName = "salary_records")
data class SalaryRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val workerName: String,
    val amount: Double,
    val date: Long,
    val paidBy: String = "Tapash (Owner)",
    val roleOrWork: String = "Farm Worker",
    val paymentMode: String = "Cash",
    val salaryBudgetId: Int? = null,
    val notes: String = ""
)

@Dao
interface SalaryDao {
    @Query("SELECT * FROM salary_budgets ORDER BY date DESC")
    fun getAllSalaryBudgets(): Flow<List<SalaryBudget>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalaryBudget(budget: SalaryBudget): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalaryBudgets(budgets: List<SalaryBudget>): List<Long>

    @Update
    suspend fun updateSalaryBudget(budget: SalaryBudget)

    @Delete
    suspend fun deleteSalaryBudget(budget: SalaryBudget)

    @Query("SELECT * FROM salary_records ORDER BY date DESC")
    fun getAllSalaryRecords(): Flow<List<SalaryRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalaryRecord(record: SalaryRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalaryRecords(records: List<SalaryRecord>): List<Long>

    @Update
    suspend fun updateSalaryRecord(record: SalaryRecord)

    @Update
    suspend fun updateSalaryRecords(records: List<SalaryRecord>)

    @Delete
    suspend fun deleteSalaryRecord(record: SalaryRecord)
}

@Dao
interface SurveyRecordDao {
    @Query("SELECT * FROM survey_records ORDER BY date DESC")
    fun getAllSurveyRecords(): Flow<List<SurveyRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurveyRecord(record: SurveyRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurveyRecords(records: List<SurveyRecord>): List<Long>

    @Update
    suspend fun updateSurveyRecord(record: SurveyRecord)

    @Update
    suspend fun updateSurveyRecords(records: List<SurveyRecord>)

    @Delete
    suspend fun deleteSurveyRecord(record: SurveyRecord)
}
