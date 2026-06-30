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
    return PayCycleService.calculateCurrentPayCycle(referenceDate)
}

fun DebtEntity.withPayCycleAwareness(referenceDate: LocalDate = LocalDate.now()): DebtEntity {
    val cycle = PayCycleService.calculateCurrentPayCycle(referenceDate)
    val cycleStartStr = cycle.startDate.toString()
    val cycleEndStr = cycle.endDate.toString()

    var alreadyMade = false

    // If we are in the launch cycle, preserve the original pre-paid state (which is true for Lloyds and Boiler)
    if (PayCycleService.isFirstCycle(referenceDate)) {
        alreadyMade = this.paymentAlreadyMadeThisCycle
    }

    // Always check lastPaymentDate to see if a payment was recorded in the active cycle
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

    return this.copy(
        currentPayCycleStart = cycleStartStr,
        currentPayCycleEnd = cycleEndStr,
        paymentAlreadyMadeThisCycle = alreadyMade
    )
}
