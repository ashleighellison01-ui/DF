package com.example.data.engine

import com.example.data.DebtEntity
import com.example.data.ExtraPaymentEntity
import java.time.LocalDate

object PaymentAllocator {
    
    // Allocate regular contractual payments
    fun allocateContractualPayments(
        activeDebts: List<DebtEntity>,
        currentBalances: MutableMap<String, Double>,
        isFirstCycle: Boolean
    ): Map<String, Double> {
        val contractualPayments = mutableMapOf<String, Double>()
        for (debt in activeDebts) {
            val bal = currentBalances[debt.id] ?: 0.0
            if (bal > 0.0) {
                // If it's the first cycle and the payment has already been made, contractual is £0.00
                val alreadyPaidThisMonth = isFirstCycle && debt.paymentAlreadyMadeThisCycle
                val actualPayment = if (alreadyPaidThisMonth) 0.0 else debt.payment.coerceAtMost(bal)
                contractualPayments[debt.id] = actualPayment
                currentBalances[debt.id] = bal - actualPayment
            } else {
                contractualPayments[debt.id] = 0.0
            }
        }
        return contractualPayments
    }

    // Allocate any extra payments matching the month
    fun allocateExtraPayments(
        extraPayments: List<ExtraPaymentEntity>,
        currentBalances: MutableMap<String, Double>,
        currentDate: LocalDate,
        activeDebts: List<DebtEntity>,
        contractualPayments: MutableMap<String, Double>,
        monthEvents: MutableList<String>
    ): Double {
        var leftoverExtraPool = 0.0
        val matchingExtraPayments = extraPayments.filter { extra ->
            isExtraPaymentActiveInMonth(extra, currentDate)
        }
        
        for (extra in matchingExtraPayments) {
            val extraAmt = extra.amount
            val debtId = extra.debtId
            val bal = currentBalances[debtId] ?: 0.0
            val notesLower = extra.notes.lowercase()
            val isSettlement = notesLower == "full settlement" || 
                               notesLower.contains("full settlement") || 
                               notesLower.contains("(full settlement)") || 
                               notesLower.contains("[full settlement]") || 
                               notesLower.contains("settlement") || 
                               notesLower.contains("settle")
            
            if (bal > 0.0) {
                val appliedExtra = extraAmt.coerceAtMost(bal)
                contractualPayments[debtId] = (contractualPayments[debtId] ?: 0.0) + appliedExtra
                currentBalances[debtId] = bal - appliedExtra
                val debtName = activeDebts.find { it.id == debtId }?.name ?: debtId
                monthEvents.add("Extra payment of £${String.format("%.2f", appliedExtra)} made to $debtName (${extra.notes.ifBlank { "User Overpayment" }})")
                
                val leftover = extraAmt - appliedExtra
                if (leftover > 0.0 && !isSettlement) {
                    leftoverExtraPool += leftover
                }
            } else {
                if (!isSettlement) {
                    leftoverExtraPool += extraAmt
                }
            }
        }
        return leftoverExtraPool
    }

    // Allocate redirection (repayment power leftover + any surplus extra) to highest priority active debt
    fun allocateRedirectionPool(
        redirectionPool: Double,
        activeDebts: List<DebtEntity>,
        currentBalances: MutableMap<String, Double>,
        contractualPayments: MutableMap<String, Double>,
        monthEvents: MutableList<String>
    ): Double {
        var remainingPool = redirectionPool
        val prioritySortedDebts = activeDebts.sortedBy { it.priority }
        
        for (debt in prioritySortedDebts) {
            if (remainingPool <= 0.0) break
            val bal = currentBalances[debt.id] ?: 0.0
            if (bal > 0.0) {
                val appliedRedirection = remainingPool.coerceAtMost(bal)
                contractualPayments[debt.id] = (contractualPayments[debt.id] ?: 0.0) + appliedRedirection
                currentBalances[debt.id] = bal - appliedRedirection
                remainingPool -= appliedRedirection
                
                if (appliedRedirection > 0.0) {
                    monthEvents.add("Optimized Snowball: Redirected £${String.format("%.2f", appliedRedirection)} extra to ${debt.name}")
                }
            }
        }
        return remainingPool
    }

    private fun isExtraPaymentActiveInMonth(extra: ExtraPaymentEntity, currentDate: LocalDate): Boolean {
        val extraDate = try {
            LocalDate.parse(extra.date)
        } catch (e: Exception) {
            return false
        }
        
        val cycleStart = currentDate.withDayOfMonth(25).minusMonths(1)
        val cycleEnd = currentDate.withDayOfMonth(24)
        
        if (extra.frequency == "One-off") {
            return !extraDate.isBefore(cycleStart) && !extraDate.isAfter(cycleEnd)
        } else {
            // Recurring overpayment
            val endRangeDate = extraDate.plusMonths(extra.numberOfMonths.toLong() - 1)
            return !extraDate.isAfter(cycleEnd) && !endRangeDate.isBefore(cycleStart)
        }
    }
}
