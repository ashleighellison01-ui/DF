package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts ORDER BY priority ASC")
    fun getAllDebtsFlow(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts ORDER BY priority ASC")
    suspend fun getAllDebts(): List<DebtEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebts(debts: List<DebtEntity>)

    @Update
    suspend fun updateDebt(debt: DebtEntity)

    @Query("DELETE FROM debts WHERE id = :debtId")
    suspend fun deleteDebt(debtId: String)

    @Query("SELECT * FROM extra_payments ORDER BY date DESC")
    fun getExtraPaymentsFlow(): Flow<List<ExtraPaymentEntity>>

    @Query("SELECT * FROM extra_payments ORDER BY date DESC")
    suspend fun getExtraPayments(): List<ExtraPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtraPayment(extraPayment: ExtraPaymentEntity)

    @Query("DELETE FROM extra_payments WHERE id = :id")
    suspend fun deleteExtraPayment(id: Long)

    @Query("SELECT * FROM financial_memory ORDER BY id DESC")
    fun getFinancialMemoryFlow(): Flow<List<FinancialMemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFinancialMemory(memory: FinancialMemoryEntity)

    @Query("DELETE FROM financial_memory WHERE id = :id")
    suspend fun deleteFinancialMemory(id: Long)
}
