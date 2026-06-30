package com.example.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class SimulationMonth(
    val monthLabel: String, // e.g. "Jul 2026"
    val cycleLabel: String, // e.g. "25 Jun - 24 Jul"
    val year: Int,
    val monthIndex: Int, // 1 = Jan, 12 = Dec
    val balancesBefore: Map<String, Double>,
    val balancesAfter: Map<String, Double>,
    val interestCharged: Map<String, Double>,
    val paymentsMade: Map<String, Double>,
    val totalRemainingBefore: Double,
    val totalRemainingAfter: Double,
    val totalInterestCharged: Double,
    val totalPaidThisMonth: Double,
    val events: List<String>,
    val nextTargetId: String?
)

data class SimulationResult(
    val months: List<SimulationMonth>,
    val totalInterestPaid: Double,
    val totalInterestSaved: Double,
    val debtFreeDateLabel: String,
    val monthsRemaining: Int,
    val isPlanPossible: Boolean,
    val impossibleReason: String?,
    val startingTotalDebt: Double
)

object DebtEngine {

    private val dateFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)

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

    fun runSimulation(
        debts: List<DebtEntity>,
        extraPayments: List<ExtraPaymentEntity>,
        whatIfMonthlyOverpayment: Double = 0.0,
        whatIfBonusAmount: Double = 0.0,
        whatIfBonusDebtId: String? = null,
        whatIfRefinanceEnabled: Boolean = false,
        whatIfRefinanceApr: Double = 9.9
    ): SimulationResult {
        if (debts.isEmpty()) {
            return SimulationResult(emptyList(), 0.0, 0.0, "N/A", 0, true, null, 0.0)
        }

        // Apply What-If parameters to the initial model
        val activeDebts = debts.map { debt ->
            var balance = debt.balance
            var apr = debt.apr
            
            // Apply a one-off bonus payoff what-if
            if (whatIfBonusAmount > 0.0 && debt.id == whatIfBonusDebtId) {
                balance = (balance - whatIfBonusAmount).coerceAtLeast(0.0)
            }
            // Apply refinance what-if (consolidation)
            if (whatIfRefinanceEnabled) {
                // If refinance is enabled, we consolidate high-interest debts (APR > 15%) to a single lower APR
                if (apr > 15.0) {
                    apr = whatIfRefinanceApr
                }
            }

            debt.copy(balance = balance, apr = apr)
        }

        val lloydsPayment = activeDebts.find { it.id == "lloyds_loan" }?.payment ?: 255.47
        val boilerPayment = activeDebts.find { it.id == "boiler" }?.payment ?: 123.11
        val startingTotalDebt = activeDebts.sumOf { it.balance } + lloydsPayment + boilerPayment

        if (startingTotalDebt <= 0.0) {
            return SimulationResult(emptyList(), 0.0, 0.0, "Already Debt Free!", 0, true, null, 0.0)
        }

        // We run two simulations to compute "Interest Saved":
        // 1. Base simulation (only minimum payments, NO snowball/redirection)
        val baseInterestPaid = runMinimumsOnlySimulation(activeDebts, whatIfRefinanceEnabled, whatIfRefinanceApr)

        // 2. Active simulation (contractual minimums + snowball redirection + extra payments + what-if overpayments)
        val monthsList = mutableListOf<SimulationMonth>()
        
        // Simulation starts at July 2026
        var currentDate = LocalDate.of(2026, 7, 1)
        var currentBalances = activeDebts.associate { it.id to it.balance }.toMutableMap()
        
        var totalInterestChargedAccumulator = 0.0
        var totalPaidAccumulator = 0.0
        
        val maxSimulationMonths = 240 // 20 years safety cap
        var monthsCounter = 0
        val paidOffDebtsHistory = mutableSetOf<String>()

        while (currentBalances.values.sumOf { it } > 0.0 && monthsCounter < maxSimulationMonths) {
            val monthLabel = currentDate.format(dateFormatter)
            
            // Format dynamic pay cycle: 25th of prev month to 24th of current month
            val prevDate = currentDate.minusMonths(1)
            val startMonthStr = prevDate.format(DateTimeFormatter.ofPattern("MMM", Locale.US))
            val endMonthStr = currentDate.format(DateTimeFormatter.ofPattern("MMM", Locale.US))
            val cycleLabelStr = "25 $startMonthStr - 24 $endMonthStr"

            val monthEvents = mutableListOf<String>()
            
            // Add an informative event in Month 1 about the already-paid boiler/lloyds bills
            if (monthsCounter == 0) {
                monthEvents.add("ℹ️ Boiler and Lloyds Loan payments are recorded for this cycle ($cycleLabelStr) and included in progress.")
            }

            // Map of balances before we do anything this month
            val balancesBefore = currentBalances.toMap()
            
            // Calculate interest for active debts this month
            val interestCharged = mutableMapOf<String, Double>()
            for (debt in activeDebts) {
                val bal = currentBalances[debt.id] ?: 0.0
                if (bal > 0.0) {
                    val isCreditCard = shouldAccrueInterest(debt.id, debt.name)
                    val isRefinanced = whatIfRefinanceEnabled && debt.apr == whatIfRefinanceApr
                    
                    val monthlyInterestRate = if (isCreditCard || isRefinanced) {
                        (debt.apr / 100.0) / 12.0
                    } else {
                        0.0
                    }
                    val interest = bal * monthlyInterestRate
                    interestCharged[debt.id] = interest
                    // Add interest to balance
                    currentBalances[debt.id] = bal + interest
                } else {
                    interestCharged[debt.id] = 0.0
                }
            }
            
            // Apply contractual minimums
            val contractualPayments = mutableMapOf<String, Double>()
            var totalContractualPaymentsNeeded = 0.0
            
            for (debt in activeDebts) {
                val bal = currentBalances[debt.id] ?: 0.0
                if (bal > 0.0) {
                    val alreadyPaidThisMonth = monthsCounter == 0 && (debt.id == "boiler" || debt.id == "lloyds_loan")
                    val actualPayment = if (alreadyPaidThisMonth) 0.0 else debt.payment.coerceAtMost(bal)
                    contractualPayments[debt.id] = actualPayment
                    currentBalances[debt.id] = bal - actualPayment
                    totalContractualPaymentsNeeded += actualPayment
                } else {
                    contractualPayments[debt.id] = 0.0
                }
            }
            
            // Sum of original contractual payments
            val startingRepaymentPower = activeDebts.sumOf { debt ->
                val alreadyPaidThisMonth = monthsCounter == 0 && (debt.id == "boiler" || debt.id == "lloyds_loan")
                if (alreadyPaidThisMonth) 0.0 else debt.payment
            }
            val totalRepaymentPower = startingRepaymentPower + whatIfMonthlyOverpayment
            
            // Redirection Pool starts with whatever "repayment budget" was left after minimums
            var redirectionPool = (totalRepaymentPower - totalContractualPaymentsNeeded).coerceAtLeast(0.0)
            
            // Also add any active extra payments matching this specific month
            val matchingExtraPayments = extraPayments.filter { extra ->
                isExtraPaymentActiveInMonth(extra, currentDate)
            }
            
            for (extra in matchingExtraPayments) {
                val extraAmt = extra.amount
                val debtId = extra.debtId
                val bal = currentBalances[debtId] ?: 0.0
                if (bal > 0.0) {
                    val appliedExtra = extraAmt.coerceAtMost(bal)
                    contractualPayments[debtId] = (contractualPayments[debtId] ?: 0.0) + appliedExtra
                    currentBalances[debtId] = bal - appliedExtra
                    monthEvents.add("Extra payment of £${String.format("%.2f", appliedExtra)} made to ${getDebtNameById(activeDebts, debtId)} (${extra.notes.ifBlank { "User Entry" }})")
                    
                    // Leftover extra goes to generic overpayment
                    val leftoverExtra = extraAmt - appliedExtra
                    if (leftoverExtra > 0.0) {
                        redirectionPool += leftoverExtra
                    }
                } else {
                    redirectionPool += extraAmt
                }
            }
            
            // Allocate redirection pool to highest priority active debt
            val prioritySortedDebts = activeDebts.sortedBy { it.priority }
            for (debt in prioritySortedDebts) {
                if (redirectionPool <= 0.0) break
                val bal = currentBalances[debt.id] ?: 0.0
                if (bal > 0.0) {
                    val appliedRedirection = redirectionPool.coerceAtMost(bal)
                    contractualPayments[debt.id] = (contractualPayments[debt.id] ?: 0.0) + appliedRedirection
                    currentBalances[debt.id] = bal - appliedRedirection
                    redirectionPool -= appliedRedirection
                    
                    if (appliedRedirection > 0.0) {
                        monthEvents.add("Optimized Snowball: Redirected £${String.format("%.2f", appliedRedirection)} extra to ${debt.name}")
                    }
                }
            }
            
            // Track newly cleared debts
            for (debt in prioritySortedDebts) {
                val bal = currentBalances[debt.id] ?: 0.0
                if (bal <= 0.0 && !paidOffDebtsHistory.contains(debt.id) && balancesBefore[debt.id]!! > 0.0) {
                    paidOffDebtsHistory.add(debt.id)
                    monthEvents.add("🎉 ${debt.name} is now FULLY CLEARED! Its payment of £${String.format("%.2f", debt.payment)} will now roll into the next target.")
                }
            }
            
            // Collect metadata for this month
            val totalRemainingAfter = currentBalances.values.sumOf { it }
            val totalInterestThisMonth = interestCharged.values.sumOf { it }
            val totalPaidThisMonth = contractualPayments.values.sumOf { it }
            
            totalInterestChargedAccumulator += totalInterestThisMonth
            totalPaidAccumulator += totalPaidThisMonth
            
            val nextTargetId = prioritySortedDebts.firstOrNull { (currentBalances[it.id] ?: 0.0) > 0.0 }?.id
            
            monthsList.add(
                SimulationMonth(
                    monthLabel = monthLabel,
                    cycleLabel = cycleLabelStr,
                    year = currentDate.year,
                    monthIndex = currentDate.monthValue,
                    balancesBefore = balancesBefore,
                    balancesAfter = currentBalances.toMap(),
                    interestCharged = interestCharged,
                    paymentsMade = contractualPayments,
                    totalRemainingBefore = balancesBefore.values.sumOf { it },
                    totalRemainingAfter = totalRemainingAfter,
                    totalInterestCharged = totalInterestThisMonth,
                    totalPaidThisMonth = totalPaidThisMonth,
                    events = monthEvents,
                    nextTargetId = nextTargetId
                )
            )
            
            // Advance month
            currentDate = currentDate.plusMonths(1)
            monthsCounter++
        }

        val remainingBalance = currentBalances.values.sumOf { it }
        val isPlanPossible = remainingBalance <= 0.0
        val monthsRemaining = if (isPlanPossible) monthsList.size else 999
        val finalDateLabel = if (isPlanPossible && monthsList.isNotEmpty()) {
            monthsList.last().monthLabel
        } else {
            "Never"
        }
        val impossibleReason = if (isPlanPossible) null else "With your current payments and interest rates, the debts cannot be paid off within 20 years. Please consider increasing your monthly overpayment, paying off smaller debts first, or enabling refinancing to lower your APRs."
        
        val interestSaved = (baseInterestPaid - totalInterestChargedAccumulator).coerceAtLeast(0.0)

        return SimulationResult(
            months = monthsList,
            totalInterestPaid = totalInterestChargedAccumulator,
            totalInterestSaved = interestSaved,
            debtFreeDateLabel = finalDateLabel,
            monthsRemaining = monthsRemaining,
            isPlanPossible = isPlanPossible,
            impossibleReason = impossibleReason,
            startingTotalDebt = startingTotalDebt
        )
    }

    private fun getDebtNameById(debts: List<DebtEntity>, id: String): String {
        return debts.find { it.id == id }?.name ?: id
    }

    private fun isExtraPaymentActiveInMonth(extra: ExtraPaymentEntity, currentDate: LocalDate): Boolean {
        val extraDate = try {
            LocalDate.parse(extra.date, DateTimeFormatter.ISO_LOCAL_DATE)
        } catch (e: Exception) {
            LocalDate.of(2026, 7, 1)
        }
        
        if (extra.frequency == "One-off") {
            return extraDate.year == currentDate.year && extraDate.monthValue == currentDate.monthValue
        } else {
            // Recurring overpayment
            val endRangeDate = extraDate.plusMonths(extra.numberOfMonths.toLong() - 1)
            return !currentDate.isBefore(extraDate) && !currentDate.isAfter(endRangeDate)
        }
    }

    // Base simulation: each debt is paid off individually with its own contractual payment.
    // There is NO snowball or redirection.
    private fun runMinimumsOnlySimulation(
        debts: List<DebtEntity>,
        whatIfRefinanceEnabled: Boolean = false,
        whatIfRefinanceApr: Double = 9.9
    ): Double {
        var totalInterestPaid = 0.0
        val maxMonths = 360 // 30 years safety cap
        
        for (debt in debts) {
            // Adjust starting balance for boiler and lloyds_loan so they are consistent
            var balance = if (debt.id == "boiler" || debt.id == "lloyds_loan") {
                debt.balance + debt.payment
            } else {
                debt.balance
            }
            var monthsCount = 0
            while (balance > 0.0 && monthsCount < maxMonths) {
                // Calculate interest
                val isCreditCard = shouldAccrueInterest(debt.id, debt.name)
                val isRefinanced = whatIfRefinanceEnabled && debt.apr == whatIfRefinanceApr
                val monthlyInterest = if (isCreditCard || isRefinanced) {
                    balance * (debt.apr / 100.0) / 12.0
                } else {
                    0.0
                }
                totalInterestPaid += monthlyInterest
                balance += monthlyInterest
                
                // Subtract payment
                val payment = debt.payment.coerceAtMost(balance)
                balance -= payment
                monthsCount++
                if (payment <= 0.0) break
            }
        }
        return totalInterestPaid
    }
}
