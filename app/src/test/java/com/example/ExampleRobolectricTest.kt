package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.*
import org.junit.Assert.*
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
  fun `test settle debt and reverse settlement`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    
    // Create an in-memory database for isolated, thread-safe testing on JVM
    val db = androidx.room.Room.inMemoryDatabaseBuilder(
        context,
        com.example.data.DebtDatabase::class.java
    ).allowMainThreadQueries().build()
    
    // Inject as the singleton INSTANCE
    com.example.data.DebtDatabase.setTestDatabase(db)
    
    val viewModel = com.example.ui.DebtViewModel(context)
    val dao = db.debtDao
    
    // Seed starting debts directly and synchronously
    dao.insertDebts(com.example.data.DebtDatabase.getStartingDebts())
    
    // Find Zopa Loan directly from dao
    val debts = dao.getAllDebts()
    val zopa = debts.find { it.id == "zopa_loan" }
    assertNotNull("Zopa loan should exist in defaults", zopa)
    val originalBalance = zopa!!.balance
    
    // Settle Zopa loan via viewModel
    viewModel.settleDebt("zopa_loan", originalBalance, "Settle my zopa")
    
    // Loop with small delays to wait for the background update to complete
    var zopaAfterSettle: com.example.data.DebtEntity? = null
    for (i in 1..30) {
        zopaAfterSettle = dao.getAllDebts().find { it.id == "zopa_loan" }
        if (zopaAfterSettle != null && zopaAfterSettle.balance == 0.0) {
            break
        }
        delay(100)
    }
    
    assertNotNull(zopaAfterSettle)
    assertEquals(0.0, zopaAfterSettle!!.balance, 0.01)
    
    // Verify extra payment recorded
    val extras = dao.getExtraPayments()
    val settlementPayment = extras.find { it.debtId == "zopa_loan" && (it.notes == "Full Settlement" || it.notes.contains("Full Settlement")) }
    assertNotNull("Settlement extra payment should be recorded", settlementPayment)
    
    // Delete this extra payment to reverse settlement via viewModel
    viewModel.deleteExtraPayment(settlementPayment!!.id)
    
    // Loop with small delays to wait for the background restore to complete
    var zopaAfterDelete: com.example.data.DebtEntity? = null
    for (i in 1..30) {
        zopaAfterDelete = dao.getAllDebts().find { it.id == "zopa_loan" }
        if (zopaAfterDelete != null && Math.abs(zopaAfterDelete.balance - originalBalance) < 0.01) {
            break
        }
        delay(100)
    }
    
    assertNotNull(zopaAfterDelete)
    assertEquals(originalBalance, zopaAfterDelete!!.balance, 0.01)
    
    // Verify extra payment is deleted
    val extrasAfterDelete = dao.getExtraPayments()
    assertNull(extrasAfterDelete.find { it.id == settlementPayment.id })
    
    db.close()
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
