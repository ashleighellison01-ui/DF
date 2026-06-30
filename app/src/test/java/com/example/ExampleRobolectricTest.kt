package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Debt Freedom OS", appName)
  }

  @Test
  fun `run default simulation and print output`() {
    val debts = com.example.data.DebtDatabase.getStartingDebts()
    val result = com.example.data.DebtEngine.runSimulation(debts, emptyList())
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
    } else {
        println("Months is empty!!!")
    }
  }
}
