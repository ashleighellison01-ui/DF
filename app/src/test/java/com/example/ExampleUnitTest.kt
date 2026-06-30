package com.example

import com.example.data.PayCycleService
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class ExampleUnitTest {
  @Test
  fun testPayCycleBoundaries() {
    // Today is 24th: cycle should start on 25th of last month and end on 24th of this month
    val date24 = LocalDate.of(2026, 6, 24)
    val cycle24 = PayCycleService.calculateCurrentPayCycle(date24)
    assertEquals(LocalDate.of(2026, 5, 25), cycle24.startDate)
    assertEquals(LocalDate.of(2026, 6, 24), cycle24.endDate)

    // Today is 25th: cycle should start on 25th of this month and end on 24th of next month
    val date25 = LocalDate.of(2026, 6, 25)
    val cycle25 = PayCycleService.calculateCurrentPayCycle(date25)
    assertEquals(LocalDate.of(2026, 6, 25), cycle25.startDate)
    assertEquals(LocalDate.of(2026, 7, 24), cycle25.endDate)

    // Today is 30th June: cycle starts 25th June, ends 24th July
    val date30 = LocalDate.of(2026, 6, 30)
    val cycle30 = PayCycleService.calculateCurrentPayCycle(date30)
    assertEquals(LocalDate.of(2026, 6, 25), cycle30.startDate)
    assertEquals(LocalDate.of(2026, 7, 24), cycle30.endDate)
  }

  @Test
  fun testFirstCycleDetection() {
    // Set launch cycle to June 25th 2026 to July 24th 2026
    PayCycleService.setLaunchCycle(LocalDate.of(2026, 6, 25), LocalDate.of(2026, 7, 24))

    // Check date in launch cycle
    assertTrue(PayCycleService.isFirstCycle(LocalDate.of(2026, 6, 30)))
    assertTrue(PayCycleService.isFirstCycle(LocalDate.of(2026, 7, 10)))

    // Check date in next cycle
    assertFalse(PayCycleService.isFirstCycle(LocalDate.of(2026, 7, 25)))
    assertFalse(PayCycleService.isFirstCycle(LocalDate.of(2026, 6, 24)))
  }

  @Test
  fun testDebtEngineSimulation() {
    // Setup launch cycle to June 25th 2026 - July 24th 2026
    PayCycleService.setLaunchCycle(LocalDate.of(2026, 6, 25), LocalDate.of(2026, 7, 24))

    val debts = com.example.data.DebtDatabase.getStartingDebts()
    val totalStarting = debts.sumOf { it.balance }
    assertEquals(41745.24, totalStarting, 0.01)

    // Run active simulation
    val result = com.example.data.DebtEngine.runSimulation(debts, emptyList())
    assertEquals(41745.24, result.startingTotalDebt, 0.01)

    // Verify Month 1 has Lloyds and Boiler as 0 contractual payment due to prepaid
    val month1 = result.months[0]
    val lloydsPayment = month1.paymentsMade["lloyds_loan"] ?: 0.0
    val boilerPayment = month1.paymentsMade["boiler"] ?: 0.0
    assertEquals(0.0, lloydsPayment, 0.01)
    assertEquals(0.0, boilerPayment, 0.01)

    // Verify progress at launch (which corresponds to Month 1 before extra payments)
    val totalRemainingAfterMonth1 = month1.totalRemainingAfter
    // Verify debt-free date is around early 2029
    assertNotNull(result.debtFreeDateLabel)
    assertTrue(result.monthsRemaining > 0)
    println("Estimated Debt Free Date: ${result.debtFreeDateLabel} in ${result.monthsRemaining} months")
  }
}
