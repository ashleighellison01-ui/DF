package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

class DebtViewModel(application: Application) : AndroidViewModel(application) {

    init {
        PayCycleService.initialize(application)
    }

    private val database = DebtDatabase.getDatabase(application, viewModelScope)
    private val dao = database.debtDao

    // Flows from database
    val debts = dao.getAllDebtsFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val extraPayments = dao.getExtraPaymentsFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val financialMemory = dao.getFinancialMemoryFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // What-If Simulation State
    private val _whatIfMonthlyOverpayment = MutableStateFlow(0.0)
    val whatIfMonthlyOverpayment = _whatIfMonthlyOverpayment.asStateFlow()

    private val _whatIfBonusAmount = MutableStateFlow(0.0)
    val whatIfBonusAmount = _whatIfBonusAmount.asStateFlow()

    private val _whatIfBonusDebtId = MutableStateFlow<String?>(null)
    val whatIfBonusDebtId = _whatIfBonusDebtId.asStateFlow()

    private val _whatIfRefinanceEnabled = MutableStateFlow(false)
    val whatIfRefinanceEnabled = _whatIfRefinanceEnabled.asStateFlow()

    private val _whatIfRefinanceApr = MutableStateFlow(9.9)
    val whatIfRefinanceApr = _whatIfRefinanceApr.asStateFlow()

    // Combined Active Simulation Result
    val activeSimulationResult: StateFlow<SimulationResult> = combine(
        debts,
        extraPayments,
        _whatIfMonthlyOverpayment,
        _whatIfBonusAmount,
        _whatIfBonusDebtId,
        _whatIfRefinanceEnabled,
        _whatIfRefinanceApr
    ) { array ->
        val debtsList = array[0] as List<DebtEntity>
        val extras = array[1] as List<ExtraPaymentEntity>
        val monthlyOver = array[2] as Double
        val bonusAmt = array[3] as Double
        val bonusId = array[4] as String?
        val refEnabled = array[5] as Boolean
        val refApr = array[6] as Double

        DebtEngine.runSimulation(
            debts = debtsList,
            extraPayments = extras,
            whatIfMonthlyOverpayment = monthlyOver,
            whatIfBonusAmount = bonusAmt,
            whatIfBonusDebtId = bonusId,
            whatIfRefinanceEnabled = refEnabled,
            whatIfRefinanceApr = refApr
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SimulationResult(emptyList(), 0.0, 0.0, "Calculating...", 0, true, null, 0.0)
    )

    // Baseline Simulation (No extra payments or what-ifs)
    val baseSimulationResult: StateFlow<SimulationResult> = debts.map { debtsList ->
        DebtEngine.runSimulation(debtsList, emptyList())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SimulationResult(emptyList(), 0.0, 0.0, "Calculating...", 0, true, null, 0.0)
    )

    // Calculate Financial Health Score out of 100
    val financialHealthScore: StateFlow<Int> = combine(
        debts,
        activeSimulationResult
    ) { debtsList, sim ->
        if (debtsList.isEmpty()) return@combine 100
        
        var score = 0
        
        // 1. Debt Reduction Progress (max 30 pts)
        val startingTotal = debtsList.sumOf { it.startingBalance }
        val currentTotal = debtsList.sumOf { it.balance }
        val repaid = (startingTotal - currentTotal).coerceAtLeast(0.0)
        val progressPercent = if (startingTotal > 0) repaid / startingTotal else 1.0
        score += (progressPercent * 30).toInt()

        // 2. Average Interest Rate Rating (max 25 pts)
        val totalActiveBalance = debtsList.filter { it.balance > 0 }.sumOf { it.balance }
        val weightedApr = if (totalActiveBalance > 0) {
            debtsList.sumOf { it.balance * it.apr } / totalActiveBalance
        } else {
            0.0
        }
        val aprScore = ((40.0 - weightedApr).coerceIn(0.0, 40.0) / 40.0 * 25).toInt()
        score += aprScore

        // 3. Credit Card Utilization (max 15 pts)
        val creditCards = debtsList.filter { it.id.contains("card") || it.name.contains("Card", ignoreCase = true) }
        val cardBalance = creditCards.sumOf { it.balance }
        val cardLimitEstimate = 5000.0 // Assumed combined limit
        val utilization = if (cardLimitEstimate > 0) cardBalance / cardLimitEstimate else 0.0
        val utilScore = ((1.0 - utilization).coerceIn(0.0, 1.0) * 15).toInt()
        score += utilScore

        // 4. Overpayment commitment/savings (max 15 pts)
        // Give points based on whether they have configured recurring overpayments
        val hasOverpayments = if (sim.totalInterestSaved > 0) 15 else 5
        score += hasOverpayments

        // 5. Payment consistency (max 15 pts)
        // Fully active contractual behavior
        score += 15

        score.coerceIn(0, 100)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 100
    )

    fun updateWhatIfMonthlyOverpayment(amount: Double) {
        _whatIfMonthlyOverpayment.value = amount
    }

    fun updateWhatIfBonus(amount: Double, debtId: String?) {
        _whatIfBonusAmount.value = amount
        _whatIfBonusDebtId.value = debtId
    }

    fun updateWhatIfRefinance(enabled: Boolean, apr: Double) {
        _whatIfRefinanceEnabled.value = enabled
        _whatIfRefinanceApr.value = apr
    }

    fun clearWhatIf() {
        _whatIfMonthlyOverpayment.value = 0.0
        _whatIfBonusAmount.value = 0.0
        _whatIfBonusDebtId.value = null
        _whatIfRefinanceEnabled.value = false
    }

    // Database Actions
    fun addDebt(debt: DebtEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertDebts(listOf(debt))
        }
    }

    fun updateDebtBalance(debtId: String, newBalance: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = dao.getAllDebts()
            val debt = list.find { it.id == debtId }
            if (debt != null) {
                dao.updateDebt(debt.copy(balance = newBalance))
                
                // Add event to financial memory
                val eventText = "Updated ${debt.name} balance to £${String.format("%.2f", newBalance)}."
                dao.insertFinancialMemory(
                    FinancialMemoryEntity(
                        date = LocalDate.now().toString(),
                        eventText = eventText,
                        interestSaved = 0.0,
                        monthsSaved = 0
                    )
                )
            }
        }
    }

    fun deleteDebt(debtId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteDebt(debtId)
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch(Dispatchers.IO) {
            // Delete all debts first
            val currentList = dao.getAllDebts()
            for (d in currentList) {
                dao.deleteDebt(d.id)
            }
            // Insert starting defaults
            dao.insertDebts(DebtDatabase.getStartingDebts())
            
            // Log event
            dao.insertFinancialMemory(
                FinancialMemoryEntity(
                    date = LocalDate.now().toString(),
                    eventText = "Reset applet data back to initial default configuration.",
                    interestSaved = 0.0,
                    monthsSaved = 0
                )
            )
        }
    }

    fun addExtraPayment(
        debtId: String,
        amount: Double,
        frequency: String,
        numberOfMonths: Int,
        notes: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val extra = ExtraPaymentEntity(
                date = LocalDate.now().toString(),
                debtId = debtId,
                amount = amount,
                frequency = frequency,
                numberOfMonths = numberOfMonths,
                notes = notes
            )
            dao.insertExtraPayment(extra)
            
            // Calculate benefits for financial memory log
            val debtsList = dao.getAllDebts()
            val currentExtras = dao.getExtraPayments() + extra
            
            // Simulate before this extra payment
            val simBefore = DebtEngine.runSimulation(debtsList, dao.getExtraPayments())
            // Simulate with this extra payment
            val simAfter = DebtEngine.runSimulation(debtsList, currentExtras)
            
            val interestSavedDiff = (simAfter.totalInterestSaved - simBefore.totalInterestSaved).coerceAtLeast(0.0)
            val monthsSavedDiff = (simBefore.monthsRemaining - simAfter.monthsRemaining).coerceAtLeast(0)
            
            val debtName = debtsList.find { it.id == debtId }?.name ?: debtId
            val frequencyLabel = if (frequency == "Recurring") "monthly overpayment of " else "one-off overpayment of "
            val eventText = "Set up a $frequencyLabel£${String.format("%.2f", amount)} towards $debtName."
            
            dao.insertFinancialMemory(
                FinancialMemoryEntity(
                    date = LocalDate.now().toString(),
                    eventText = eventText,
                    interestSaved = interestSavedDiff,
                    monthsSaved = monthsSavedDiff
                )
            )
        }
    }

    fun settleDebt(debtId: String, amount: Double, notes: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = dao.getAllDebts()
            val debt = list.find { it.id == debtId }
            if (debt != null) {
                // Set balance to exactly 0.0 to mark as settled/cleared
                dao.updateDebt(debt.copy(balance = 0.0))
                
                // Record the extra payment for early settlement tracking
                val extra = ExtraPaymentEntity(
                    date = LocalDate.now().toString(),
                    debtId = debtId,
                    amount = amount,
                    frequency = "One-off",
                    numberOfMonths = 1,
                    notes = if (notes.isBlank()) "Full Settlement" else "$notes (Full Settlement)"
                )
                dao.insertExtraPayment(extra)
                
                val eventText = "Negotiated early settlement and fully cleared ${debt.name} with a payment of £${String.format("%.2f", amount)}!"
                dao.insertFinancialMemory(
                    FinancialMemoryEntity(
                        date = LocalDate.now().toString(),
                        eventText = eventText,
                        interestSaved = 0.0,
                        monthsSaved = 0
                    )
                )
            }
        }
    }

    fun deleteExtraPayment(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val extraPayments = dao.getExtraPayments()
            val extra = extraPayments.find { it.id == id }
            if (extra != null) {
                val notesLower = extra.notes.lowercase()
                val isSettlement = notesLower == "full settlement" || 
                                   notesLower.contains("full settlement") || 
                                   notesLower.contains("(full settlement)") || 
                                   notesLower.contains("[full settlement]") || 
                                   notesLower.contains("settlement") || 
                                   notesLower.contains("settle")
                if (isSettlement) {
                    val list = dao.getAllDebts()
                    val debt = list.find { it.id == extra.debtId }
                    if (debt != null) {
                        val restoredBalance = debt.balance + extra.amount
                        dao.updateDebt(debt.copy(balance = restoredBalance))
                        
                        val eventText = "Reversed early settlement for ${debt.name}. Balance restored to £${String.format("%.2f", restoredBalance)}."
                        dao.insertFinancialMemory(
                            FinancialMemoryEntity(
                                date = LocalDate.now().toString(),
                                eventText = eventText,
                                interestSaved = 0.0,
                                monthsSaved = 0
                            )
                        )
                    }
                }
                dao.deleteExtraPayment(id)
            }
        }
    }

    fun deleteMemoryEvent(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteFinancialMemory(id)
        }
    }
}
