package com.example.data

import android.content.Context
import java.time.LocalDate

object PayCycleService {
    private const val PREFS_NAME = "debt_freedom_os_prefs"
    private const val KEY_LAUNCH_CYCLE_START = "launch_cycle_start"
    private const val KEY_LAUNCH_CYCLE_END = "launch_cycle_end"

    private var launchCycleStart: LocalDate? = null
    private var launchCycleEnd: LocalDate? = null

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedStart = prefs.getString(KEY_LAUNCH_CYCLE_START, null)
        val savedEnd = prefs.getString(KEY_LAUNCH_CYCLE_END, null)

        if (savedStart != null && savedEnd != null) {
            launchCycleStart = LocalDate.parse(savedStart)
            launchCycleEnd = LocalDate.parse(savedEnd)
        } else {
            // Default first cycle for existing users or fallback
            val currentCycle = calculateCurrentPayCycle(LocalDate.now())
            launchCycleStart = currentCycle.startDate
            launchCycleEnd = currentCycle.endDate
            prefs.edit()
                .putString(KEY_LAUNCH_CYCLE_START, currentCycle.startDate.toString())
                .putString(KEY_LAUNCH_CYCLE_END, currentCycle.endDate.toString())
                .apply()
        }
    }

    // Setter for tests and manual config
    fun setLaunchCycle(start: LocalDate, end: LocalDate) {
        launchCycleStart = start
        launchCycleEnd = end
    }

    fun getLaunchCycleStart(): LocalDate {
        return launchCycleStart ?: calculateCurrentPayCycle(LocalDate.now()).startDate
    }

    fun getLaunchCycleEnd(): LocalDate {
        return launchCycleEnd ?: calculateCurrentPayCycle(LocalDate.now()).endDate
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

    fun isFirstCycle(referenceDate: LocalDate): Boolean {
        val cycle = calculateCurrentPayCycle(referenceDate)
        return cycle.startDate == getLaunchCycleStart() && cycle.endDate == getLaunchCycleEnd()
    }
}
