package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey val id: String,
    val name: String,
    val balance: Double,
    val startingBalance: Double,
    val payment: Double,
    val apr: Double,
    val remainingTerm: Int?,
    val priority: Int,
    val paymentDueDay: Int? = null,
    val lastPaymentDate: String? = null,
    val paymentAlreadyMadeThisCycle: Boolean = false,
    val currentPayCycleStart: String? = null,
    val currentPayCycleEnd: String? = null
)

data class PayCycle(
    val startDate: LocalDate,
    val endDate: LocalDate
) {
    fun formatStart(): String = startDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.US))
    fun formatEnd(): String = endDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.US))
}

fun calculateCurrentPayCycle(referenceDate: LocalDate = LocalDate.now()): PayCycle {
    val day = referenceDate.dayOfMonth
    return if (day >= 25) {
        PayCycle(
            startDate = LocalDate.of(referenceDate.year, referenceDate.monthValue, 25),
            endDate = LocalDate.of(referenceDate.year, referenceDate.monthValue, 24).plusMonths(1)
        )
    } else {
        PayCycle(
            startDate = LocalDate.of(referenceDate.year, referenceDate.monthValue, 25).minusMonths(1),
            endDate = LocalDate.of(referenceDate.year, referenceDate.monthValue, 24)
        )
    }
}

fun DebtEntity.withPayCycleAwareness(referenceDate: LocalDate = LocalDate.of(2026, 6, 30)): DebtEntity {
    val cycle = calculateCurrentPayCycle(referenceDate)
    val cycleStartStr = cycle.startDate.toString()
    val cycleEndStr = cycle.endDate.toString()

    var alreadyMade = this.paymentAlreadyMadeThisCycle
    if (!alreadyMade) {
        val lastPay = this.lastPaymentDate?.let {
            try {
                LocalDate.parse(it)
            } catch (e: Exception) {
                null
            }
        }
        if (lastPay != null) {
            if (!lastPay.isBefore(cycle.startDate) && !lastPay.isAfter(cycle.endDate)) {
                alreadyMade = true
            }
        }
    }

    // Special rule for month 1 only: Lloyds and Boiler are already paid
    if (this.id == "lloyds_loan" || this.id == "boiler") {
        alreadyMade = true
    }

    return this.copy(
        currentPayCycleStart = cycleStartStr,
        currentPayCycleEnd = cycleEndStr,
        paymentAlreadyMadeThisCycle = alreadyMade
    )
}
