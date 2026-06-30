package com.example.data.engine

import com.example.data.DebtEntity

object ProgressCalculator {
    const val STARTING_DEBT_TOTAL = 41745.24

    fun calculateProgressPercentage(currentTotal: Double): Double {
        if (STARTING_DEBT_TOTAL <= 0.0) return 1.0
        val repaid = (STARTING_DEBT_TOTAL - currentTotal).coerceAtLeast(0.0)
        return (repaid / STARTING_DEBT_TOTAL).coerceIn(0.0, 1.0)
    }

    fun calculateDebtReduction(currentTotal: Double): Double {
        return (STARTING_DEBT_TOTAL - currentTotal).coerceAtLeast(0.0)
    }
}
