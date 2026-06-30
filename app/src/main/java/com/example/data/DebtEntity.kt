package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey val id: String,
    val name: String,
    val balance: Double,
    val startingBalance: Double,
    val payment: Double,
    val apr: Double,
    val remainingTerm: Int?,
    val priority: Int
)
