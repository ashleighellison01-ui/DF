package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [DebtEntity::class, ExtraPaymentEntity::class, FinancialMemoryEntity::class],
    version = 2,
    exportSchema = false
)
abstract class DebtDatabase : RoomDatabase() {
    abstract val debtDao: DebtDao

    companion object {
        @Volatile
        private var INSTANCE: DebtDatabase? = null

        fun setTestDatabase(testDb: DebtDatabase) {
            INSTANCE = testDb
        }

        fun getDatabase(context: Context, scope: CoroutineScope): DebtDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DebtDatabase::class.java,
                    "debt_freedom_os_db"
                )
                .fallbackToDestructiveMigration()
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Prepopulate the starting debts
                        scope.launch(Dispatchers.IO) {
                            INSTANCE?.debtDao?.insertDebts(getStartingDebts())
                        }
                    }
                })
                .build()
                INSTANCE = instance
                instance
            }
        }

        fun getStartingDebts(): List<DebtEntity> {
            return listOf(
                DebtEntity("lloyds_loan", "Lloyds Loan", 2198.97, 2198.97, 255.47, 0.0, 9, 1, paymentAlreadyMadeThisCycle = true),
                DebtEntity("my_credit_card", "My Credit Card", 1263.92, 1263.92, 50.0, 38.65, null, 2),
                DebtEntity("ash_capital_one", "Ash Capital One", 701.01, 701.01, 50.0, 34.08, null, 3),
                DebtEntity("zopa_loan", "Zopa Loan", 9093.67, 9093.67, 239.31, 34.9, 38, 4),
                DebtEntity("credit_union", "Credit Union", 4316.36, 4316.36, 105.0, 9.3, 41, 5),
                DebtEntity("boiler", "Boiler", 4185.50, 4185.50, 123.11, 0.0, 34, 6, paymentAlreadyMadeThisCycle = true),
                DebtEntity("ash_car_pcp", "Ash Car PCP", 8024.88, 8024.88, 276.72, 0.0, 29, 7),
                DebtEntity("my_car_pcp", "My Car PCP", 11960.93, 11960.93, 285.05, 0.0, 42, 8)
            )
        }
    }
}
