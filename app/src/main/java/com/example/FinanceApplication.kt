package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.AppDatabase
import com.example.data.FinanceRepository

class FinanceApplication : Application() {
    val database: AppDatabase by lazy {
        Room.databaseBuilder(
            this,
            AppDatabase::class.java,
            "finance_database"
        )
            .setJournalMode(androidx.room.RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .fallbackToDestructiveMigration()
            .build()
    }

    val repository: FinanceRepository by lazy {
        FinanceRepository(
            database.budgetDao(),
            database.expenseDao(),
            database.surveyRecordDao(),
            database.salaryDao(),
            database
        )
    }
}
