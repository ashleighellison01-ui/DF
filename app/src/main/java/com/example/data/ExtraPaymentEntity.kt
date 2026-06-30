package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "extra_payments")
data class ExtraPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String, // YYYY-MM-DD
    val debtId: String, // Name or ID of the targeted debt, e.g. "my_credit_card"
    val amount: Double,
    val frequency: String, // "One-off", "Recurring"
    val numberOfMonths: Int, // e.g. 12 months for recurring, or 1 for one-off
    val notes: String
)
