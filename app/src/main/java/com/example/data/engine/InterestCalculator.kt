package com.example.data.engine

import com.example.data.DebtEntity

object InterestCalculator {
    fun calculateMonthlyInterest(debt: DebtEntity, currentBalance: Double, refinanceEnabled: Boolean, refinanceApr: Double): Double {
        if (currentBalance <= 0.0) return 0.0

        val apr = if (refinanceEnabled && debt.apr > 15.0) refinanceApr else debt.apr
        val isCreditCard = shouldAccrueInterest(debt.id, debt.name)

        val monthlyInterestRate = if (isCreditCard || (refinanceEnabled && debt.apr > 15.0)) {
            (apr / 100.0) / 12.0
        } else {
            0.0
        }
        return currentBalance * monthlyInterestRate
    }

    private fun shouldAccrueInterest(debtId: String, debtName: String): Boolean {
        val idLower = debtId.lowercase()
        val nameLower = debtName.lowercase()
        return idLower.contains("credit") || 
               idLower.contains("card") || 
               idLower.contains("capital") || 
               nameLower.contains("credit") || 
               nameLower.contains("card") || 
               nameLower.contains("capital")
    }
}
