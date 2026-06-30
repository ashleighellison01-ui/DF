package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "financial_memory")
data class FinancialMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val eventText: String,
    val interestSaved: Double,
    val monthsSaved: Int
)
