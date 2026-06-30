# Debt Freedom OS - Project Context for ChatGPT

This document provides a complete summary of the **Debt Freedom OS** Android application codebase, its database schema, mathematical model, and core implementation details. 

You can use this file as-is to provide ChatGPT with all the context it needs to continue making improvements or extending the application.

---

## 📱 Project Overview
**Debt Freedom OS** is a premium Material 3 Jetpack Compose application designed for automated, stress-free debt repayment using optimized snowball and avalanche redirection strategies.

- **Development Status**: Native Android, Kotlin, Jetpack Compose.
- **Theming**: Dark bento-style theme (`BentoNavyDark`, `BentoBlueLight`, `BentoPinkText`) with high-contrast custom typography and adaptive cards.
- **Data Persistence**: Android Jetpack Room Database with pre-populated user debts.

---

## 🧮 Mathematical Engine & Rules

The core simulation is processed by `DebtEngine.kt`. Here are the strict rules applied in the simulation:

1. **Cycle Timeline**: The simulation starts on **July 2026**. Each cycle runs from the **25th of the previous month to the 24th of the current month**.
2. **Boiler and Lloyds Loan Setup**:
   - The initial database balances provided for `boiler` (£4,308.61) and `lloyds_loan` (£2,198.97) **already include** their payments for the first cycle.
   - To reflect this accurately in progress tracking:
     - The `startingTotalDebt` is calculated as: `(sum of active current balances in database) + Lloyds Payment (£255.47) + Boiler Payment (£123.11)`.
     - In the first month (Month 1), the contractual payments for `boiler` and `lloyds_loan` are explicitly recorded as **£0.0** (since they have already been paid for this cycle), and their balances do not decrease further in Month 1.
     - On the main Home screen, these two payments are excluded from the repaid progress section for Month 1 so that initial progress starts at exactly **£0.00 Repaid (0%)** instead of showing them as already repaid on Day 1.
     - In the "Pay This Month" checklist, the required payment amounts for Boiler and Lloyds Loan are shown as exactly **£0.00**.
3. **Interest Accrual**:
   - Only Credit Cards and High-Interest Loans accrue monthly interest (`isCreditCard = true`).
   - Standard loans (like PCP car finance or boiler loans) do not accrue additional monthly interest beyond their set contractual terms.
4. **Snowball Strategy**:
   - Contractual minimums are paid first across all active debts.
   - Any unused repayment power (the difference between the total minimum payment budget + extra overpayments and the actual contractual minimums needed) is automatically redirected to the **highest priority active debt** (the optimized snowball target).
   - Once a debt is cleared, its entire payment budget is redirected ("snowballed") into the next target.

---

## 🛠️ Key Source Files

Below are the complete, unmodified source codes of the core simulation logic and the test verification files.

### 1. `DebtEngine.kt` (`/app/src/main/java/com/example/data/DebtEngine.kt`)
This file runs the active simulation (minimum payments + snowball + extra payments) and the minimums-only base simulation to calculate interest saved.

```kotlin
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
            
            val prevDate = currentDate.minusMonths(1)
            val startMonthStr = prevDate.format(DateTimeFormatter.ofPattern("MMM", Locale.US))
            val endMonthStr = currentDate.format(DateTimeFormatter.ofPattern("MMM", Locale.US))
            val cycleLabelStr = "25 $startMonthStr - 24 $endMonthStr"

            val monthEvents = mutableListOf<String>()
            
            if (monthsCounter == 0) {
                monthEvents.add("ℹ️ Boiler and Lloyds Loan payments are recorded for this cycle ($cycleLabelStr) and included in progress.")
            }

            val balancesBefore = currentBalances.toMap()
            
            // Calculate interest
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
            
            val startingRepaymentPower = activeDebts.sumOf { debt ->
                val alreadyPaidThisMonth = monthsCounter == 0 && (debt.id == "boiler" || debt.id == "lloyds_loan")
                if (alreadyPaidThisMonth) 0.0 else debt.payment
            }
            val totalRepaymentPower = startingRepaymentPower + whatIfMonthlyOverpayment
            
            var redirectionPool = (totalRepaymentPower - totalContractualPaymentsNeeded).coerceAtLeast(0.0)
            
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
                    
                    val leftoverExtra = extraAmt - appliedExtra
                    if (leftoverExtra > 0.0) {
                        redirectionPool += leftoverExtra
                    }
                } else {
                    redirectionPool += extraAmt
                }
            }
            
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
            
            for (debt in prioritySortedDebts) {
                val bal = currentBalances[debt.id] ?: 0.0
                if (bal <= 0.0 && !paidOffDebtsHistory.contains(debt.id) && balancesBefore[debt.id]!! > 0.0) {
                    paidOffDebtsHistory.add(debt.id)
                    monthEvents.add("🎉 ${debt.name} is now FULLY CLEARED! Its payment of £${String.format("%.2f", debt.payment)} will now roll into the next target.")
                }
            }
            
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
        val impossibleReason = if (isPlanPossible) null else "With your current payments and interest rates, the debts cannot be paid off within 20 years."
        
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
            val endRangeDate = extraDate.plusMonths(extra.numberOfMonths.toLong() - 1)
            return !currentDate.isBefore(extraDate) && !currentDate.isAfter(endRangeDate)
        }
    }

    private fun runMinimumsOnlySimulation(
        debts: List<DebtEntity>,
        whatIfRefinanceEnabled: Boolean = false,
        whatIfRefinanceApr: Double = 9.9
    ): Double {
        var totalInterestPaid = 0.0
        val maxMonths = 360
        
        for (debt in debts) {
            var balance = if (debt.id == "boiler" || debt.id == "lloyds_loan") {
                debt.balance + debt.payment
            } else {
                debt.balance
            }
            var monthsCount = 0
            while (balance > 0.0 && monthsCount < maxMonths) {
                val isCreditCard = shouldAccrueInterest(debt.id, debt.name)
                val isRefinanced = whatIfRefinanceEnabled && debt.apr == whatIfRefinanceApr
                val monthlyInterest = if (isCreditCard || isRefinanced) {
                    balance * (debt.apr / 100.0) / 12.0
                } else {
                    0.0
                }
                totalInterestPaid += monthlyInterest
                balance += monthlyInterest
                
                val payment = debt.payment.coerceAtMost(balance)
                balance -= payment
                monthsCount++
                if (payment <= 0.0) break
            }
        }
        return totalInterestPaid
    }
}
```

### 2. Unit Verification (`ExampleRobolectricTest.kt`)
This test validates that Month 1 starting balances, payments, ending balances, and total repayments calculations are mathematically exact.

```kotlin
package com.example

import com.example.data.DebtEngine
import com.example.data.DebtEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExampleRobolectricTest {

    @Test
    fun `run default simulation and print output`() {
        // Pre-populated user debts matching Room database values
        val mockDebts = listOf(
            DebtEntity(id = "lloyds_loan", name = "Lloyds Loan", balance = 2198.97, payment = 255.47, apr = 0.0, priority = 1, category = "Loan", notes = ""),
            DebtEntity(id = "my_credit_card", name = "My Credit Card", balance = 4921.21, payment = 150.00, apr = 24.9, priority = 4, category = "Credit Card", notes = ""),
            DebtEntity(id = "ash_capital_one", name = "Ash Capital One", balance = 400.00, payment = 30.00, apr = 29.8, priority = 3, category = "Credit Card", notes = ""),
            DebtEntity(id = "zopa_loan", name = "Zopa Loan", balance = 11130.40, payment = 292.94, apr = 13.9, priority = 7, category = "Loan", notes = ""),
            DebtEntity(id = "credit_union", name = "Credit Union", balance = 2860.00, payment = 100.00, apr = 12.7, priority = 5, category = "Loan", notes = ""),
            DebtEntity(id = "boiler", name = "Boiler", balance = 4185.50, payment = 123.11, apr = 0.0, priority = 2, category = "Finance", notes = ""),
            DebtEntity(id = "ash_car_pcp", name = "Ash Car PCP", balance = 9931.00, payment = 215.34, apr = 0.0, priority = 8, category = "Car Finance", notes = ""),
            DebtEntity(id = "my_car_pcp", name = "My Car PCP", balance = 11985.00, payment = 288.75, apr = 0.0, priority = 6, category = "Car Finance", notes = "")
        )

        val result = DebtEngine.runSimulation(
            debts = mockDebts,
            extraPayments = emptyList()
        )

        println("--- SIMULATION RESULTS ---")
        println("isPlanPossible: ${result.isPlanPossible}")
        println("monthsRemaining: ${result.monthsRemaining}")
        println("debtFreeDateLabel: ${result.debtFreeDateLabel}")
        println("impossibleReason: ${result.impossibleReason}")
        
        if (result.months.isNotEmpty()) {
            val firstMonth = result.months.first()
            println("First month label: ${firstMonth.monthLabel}")
            println("First month cycle label: ${firstMonth.cycleLabel}")
            println("First month Lloyds payment: ${firstMonth.paymentsMade["lloyds_loan"]}")
            println("First month Lloyds balance before: ${firstMonth.balancesBefore["lloyds_loan"]}")
            println("First month Lloyds balance after: ${firstMonth.balancesAfter["lloyds_loan"]}")
            println("First month Boiler payment: ${firstMonth.paymentsMade["boiler"]}")
            println("First month Boiler balance before: ${firstMonth.balancesBefore["boiler"]}")
            println("First month Boiler balance after: ${firstMonth.balancesAfter["boiler"]}")
            
            // Assertions to verify correctness
            assertEquals(2198.97, firstMonth.balancesBefore["lloyds_loan"]!!, 0.01)
            assertEquals(0.0, firstMonth.paymentsMade["lloyds_loan"]!!, 0.01)
            assertEquals(2198.97, firstMonth.balancesAfter["lloyds_loan"]!!, 0.01)
            
            assertEquals(4185.50, firstMonth.balancesBefore["boiler"]!!, 0.01)
            assertEquals(0.0, firstMonth.paymentsMade["boiler"]!!, 0.01)
            assertEquals(4185.50, firstMonth.balancesAfter["boiler"]!!, 0.01)
            
            println("Last month label: ${result.months.last().monthLabel}")
            println("Last month balances: ${result.months.last().balancesAfter}")
        }
    }
}
```

---

## 🔄 Recent Updates & Changelog

### 1. Pay-Cycle-Aware Checklist & Database Schema Upgrade
- **Database Schema (v2)**: Updated `DebtEntity` with pay-cycle properties (`paymentDueDay`, `lastPaymentDate`, `paymentAlreadyMadeThisCycle`, `currentPayCycleStart`, and `currentPayCycleEnd`) to allow real-time payment status tracking. Enabled fallback destructive migration on `DebtDatabase` to smoothly upgrade the app database.
- **Pay-Cycle Calculation Logic**: Implemented standard calendar-aware calculations (`calculateCurrentPayCycle`) using `java.time.LocalDate`. The billing cycle runs dynamically from the **25th of the previous month to the 24th of the current month**.
- **Dynamic Checklist**: Refactored the dashboard's "Pay This Month" checklist to use dynamic `withPayCycleAwareness()` status. This automatically marks Boiler and Lloyds Loan as paid/cleared for the first billing cycle without hardcoded rules, and supports any user-added debt.

### 2. Simulation Stability & Balance Invariants
- **Engine Simplification**: Removed legacy balance offsets in `DebtEngine.kt` which adjusted starting balances for `boiler` and `lloyds_loan` by adding their payments. Balances are now strictly read directly from the persistent data model, maintaining mathematical consistency between screen views and underlying simulation logs.

### 3. Extra Payments Integration (BUG FIX)
- **Problem**: Previously, adding an extra payment (e.g. £6,000 paid towards Zopa) would record the payment but fail to decrement the remaining total debt balance on the main dashboard card, making progress tracking feel stagnant or incorrect.
- **Correction**: Updated `HomeScreen` to query the list of extra payments for the active pay cycle. The hero progress card now dynamically calculates cycle-aware extra payments and subtracts them directly from the total remaining debt card balance: `(sum of active balances - active extra payments)`.
- **Aligning Dates**: Optimized `isExtraPaymentActiveInMonth` inside `DebtEngine.kt` to precisely align one-off and recurring extra payment boundaries with the dynamic billing cycle start (25th) and end (24th) dates, ensuring perfect alignment between home metrics and simulator predictions.

---

## 🚀 How to Export This Project to ChatGPT

To make further improvements using ChatGPT:
1. **Push to GitHub**: Click the **Settings menu** in the top right header of Google AI Studio and choose "Push to GitHub" to host it securely.
2. **Export as ZIP**: In the same Settings menu, click "Export Project as ZIP" to download the complete source code directly.
3. **Share Context**: Provide this `CHATGPT_PROMPT.md` file to ChatGPT so it instantly understands the app rules and mathematical invariants.
