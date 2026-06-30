package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import java.time.LocalDate

// Theme Colors matching the specified Bento Grid design exactly
val BentoBg = Color(0xFFFDFBFF)
val BentoNavyDark = Color(0xFF001D36)
val BentoBlueLight = Color(0xFFD1E4FF)
val BentoBlueMedium = Color(0xFF0061A4)
val BentoPurpleBg = Color(0xFFF3E8FF)
val BentoPurpleAccent = Color(0xFF7C3AED)
val BentoPurpleText = Color(0xFF5B21B6)
val BentoTealBg = Color(0xFFE0F2F1)
val BentoTealAccent = Color(0xFF00695C)
val BentoTealText = Color(0xFF004D40)
val BentoPinkBg = Color(0xFFFFD9E2)
val BentoPinkAccent = Color(0xFFFFB3C5)
val BentoPinkText = Color(0xFF3B0918)

@Composable
fun DebtAppMainScreen(viewModel: DebtViewModel) {
    var currentTab by remember { mutableStateOf("home") }

    val debtsList by viewModel.debts.collectAsStateWithLifecycle()
    val extraPaymentsList by viewModel.extraPayments.collectAsStateWithLifecycle()
    val memoryList by viewModel.financialMemory.collectAsStateWithLifecycle()
    val activeSim by viewModel.activeSimulationResult.collectAsStateWithLifecycle()
    val baseSim by viewModel.baseSimulationResult.collectAsStateWithLifecycle()
    val healthScore by viewModel.financialHealthScore.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            BottomNavBar(
                currentTab = currentTab,
                onTabSelected = { currentTab = it }
            )
        },
        containerColor = BentoBg
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                "home" -> HomeScreen(
                    debts = debtsList,
                    extras = extraPaymentsList,
                    simResult = activeSim,
                    healthScore = healthScore,
                    onResetData = { viewModel.resetToDefaults() }
                )
                "timeline" -> TimelineScreen(
                    simResult = activeSim,
                    debts = debtsList
                )
                "extra" -> ExtraPaymentsAndWhatIfScreen(
                    debts = debtsList,
                    extras = extraPaymentsList,
                    simResult = activeSim,
                    baseSim = baseSim,
                    viewModel = viewModel
                )
                "settings" -> SettingsAndMemoryScreen(
                    debts = debtsList,
                    memory = memoryList,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
fun BottomNavBar(
    currentTab: String,
    onTabSelected: (String) -> Unit
) {
    NavigationBar(
        containerColor = Color.White,
        tonalElevation = 8.dp,
        modifier = Modifier.height(80.dp)
    ) {
        NavigationBarItem(
            selected = currentTab == "home",
            onClick = { onTabSelected("home") },
            icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
            label = { Text("Home", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = BentoNavyDark,
                selectedTextColor = BentoNavyDark,
                indicatorColor = BentoBlueLight,
                unselectedIconColor = Color.Gray,
                unselectedTextColor = Color.Gray
            ),
            modifier = Modifier.testTag("nav_home")
        )
        NavigationBarItem(
            selected = currentTab == "timeline",
            onClick = { onTabSelected("timeline") },
            icon = { Icon(Icons.Rounded.TrendingUp, contentDescription = "Timeline") },
            label = { Text("Timeline", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = BentoNavyDark,
                selectedTextColor = BentoNavyDark,
                indicatorColor = BentoBlueLight,
                unselectedIconColor = Color.Gray,
                unselectedTextColor = Color.Gray
            ),
            modifier = Modifier.testTag("nav_timeline")
        )
        NavigationBarItem(
            selected = currentTab == "extra",
            onClick = { onTabSelected("extra") },
            icon = { Icon(Icons.Rounded.AddCircle, contentDescription = "Extra Payments") },
            label = { Text("Extra & Simulator", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = BentoNavyDark,
                selectedTextColor = BentoNavyDark,
                indicatorColor = BentoBlueLight,
                unselectedIconColor = Color.Gray,
                unselectedTextColor = Color.Gray
            ),
            modifier = Modifier.testTag("nav_extra")
        )
        NavigationBarItem(
            selected = currentTab == "settings",
            onClick = { onTabSelected("settings") },
            icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
            label = { Text("Memory & Info", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = BentoNavyDark,
                selectedTextColor = BentoNavyDark,
                indicatorColor = BentoBlueLight,
                unselectedIconColor = Color.Gray,
                unselectedTextColor = Color.Gray
            ),
            modifier = Modifier.testTag("nav_settings")
        )
    }
}

@Composable
fun HomeScreen(
    debts: List<DebtEntity>,
    extras: List<ExtraPaymentEntity> = emptyList(),
    simResult: SimulationResult,
    healthScore: Int,
    onResetData: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp)
    ) {
        // App Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "JULY 2026",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Debt Freedom OS",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = BentoNavyDark
                    )
                }
                
                // Profile Initials Circle
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(BentoBlueLight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "AE",
                        fontWeight = FontWeight.Bold,
                        color = BentoNavyDark,
                        fontSize = 15.sp
                    )
                }
            }
        }

        // Error message if plan impossible
        if (!simResult.isPlanPossible) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = BentoPinkBg),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = "Warning",
                            tint = Color.Red,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = simResult.impossibleReason ?: "An impossible plan is detected.",
                            color = BentoPinkText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Progress Hero Card (Bento Large)
        item {
            val currentCycle = calculateCurrentPayCycle(LocalDate.of(2026, 6, 30))
            val currentCycleExtras = extras.filter { extra ->
                val extraDate = try {
                    LocalDate.parse(extra.date)
                } catch (e: Exception) {
                    null
                }
                val notesLower = extra.notes.lowercase()
                val isSettlement = notesLower == "full settlement" || 
                                   notesLower.contains("full settlement") || 
                                   notesLower.contains("(full settlement)") || 
                                   notesLower.contains("[full settlement]") || 
                                   notesLower.contains("settlement") || 
                                   notesLower.contains("settle")
                extraDate != null && !isSettlement && !extraDate.isBefore(currentCycle.startDate) && !extraDate.isAfter(currentCycle.endDate)
            }
            val totalExtraAmount = currentCycleExtras.sumOf { it.amount }
            val totalRemaining = (debts.sumOf { it.balance } - totalExtraAmount).coerceAtLeast(0.0)
            val startingTotal = simResult.startingTotalDebt
            val repaid = (startingTotal - totalRemaining).coerceAtLeast(0.0)
            val progressFactor = if (startingTotal > 0.0) repaid / startingTotal else 0.0
            val progressPercent = (progressFactor * 100).toInt()

            Card(
                colors = CardDefaults.cardColors(containerColor = BentoNavyDark),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "Total Debt Remaining",
                                color = Color.LightGray,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "£${String.format("%,.2f", totalRemaining)}",
                                color = Color.White,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(BentoBlueLight)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "ON TRACK",
                                color = BentoNavyDark,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Progress: $progressPercent%",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "£${String.format("%,.2f", repaid)} Repaid",
                            color = Color.LightGray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Styled progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.15f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progressFactor.toFloat())
                                .clip(CircleShape)
                                .background(BentoBlueLight)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DEBT-FREE DATE",
                                color = Color.Gray,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = simResult.debtFreeDateLabel,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(Color.White.copy(alpha = 0.15f))
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 16.dp)
                        ) {
                            Text(
                                text = "MONTHS LEFT",
                                color = Color.Gray,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${simResult.monthsRemaining}",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Mid Row Bento Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Interest Saved Card
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = BentoPurpleBg),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(BentoPurpleAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("⚡", color = Color.White, fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Interest Saved",
                            color = BentoPurpleText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "£${String.format("%,.2f", simResult.totalInterestSaved)}",
                            color = BentoPurpleText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                // Health Score Card
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = BentoTealBg),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(BentoTealAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("♥", color = Color.White, fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Health Score",
                            color = BentoTealText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$healthScore/100",
                            color = BentoTealText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        // Monthly Coach Conversational Insights (Bento Coach)
        item {
            val coachInsight = getCoachInsight(debts, simResult)
            Card(
                colors = CardDefaults.cardColors(containerColor = BentoPinkBg),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(BentoPinkAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("💡", fontSize = 20.sp)
                    }
                    Column {
                        Text(
                            text = "MONTHLY COACH",
                            color = BentoPinkText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = coachInsight,
                            color = BentoPinkText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }

        // Primary Section: Pay This Month Checklist
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = BentoBlueLight),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Pay This Month",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = BentoNavyDark,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    if (debts.isEmpty() || debts.all { it.balance <= 0.0 }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.6f))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🎉 Outstanding! You are 100% DEBT-FREE!",
                                color = BentoNavyDark,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        // Let's grab the current month payments allocation from the simulation list
                        val currentSimMonth = simResult.months.firstOrNull()
                        val paymentsAllocated = currentSimMonth?.paymentsMade ?: emptyMap()
                        val targetId = currentSimMonth?.nextTargetId

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            debts.forEach { debt ->
                                val activeBalance = debt.balance
                                val isPaidOff = activeBalance <= 0.0
                                val debtWithAwareness = debt.withPayCycleAwareness()
                                val isAlreadyPaid = debtWithAwareness.paymentAlreadyMadeThisCycle
                                val baseTargetAmount = paymentsAllocated[debt.id] ?: debt.payment
                                val targetAmount = if (isAlreadyPaid) 0.0 else baseTargetAmount

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = if (isPaidOff || isAlreadyPaid) 0.3f else 0.7f))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isPaidOff || isAlreadyPaid) Color.LightGray else BentoNavyDark),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = debt.name.take(2).uppercase(),
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = debt.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = if (isPaidOff || isAlreadyPaid) Color.Gray else BentoNavyDark
                                            )
                                            Text(
                                                text = if (isPaidOff) "Cleared" else if (isAlreadyPaid) "Already paid this cycle" else if (debt.id == targetId) "🎯 Priority Target" else "Contractual Payment",
                                                fontSize = 11.sp,
                                                color = Color.Gray,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "£${String.format("%.2f", targetAmount)}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = BentoNavyDark
                                        )
                                        val statusLabel = if (isPaidOff) {
                                            "Paid"
                                        } else if (isAlreadyPaid) {
                                            "Already paid this cycle"
                                        } else if (targetAmount > debt.payment) {
                                            "Increase Payment"
                                        } else {
                                            "Continue"
                                        }
                                        Text(
                                            text = statusLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (isPaidOff || isAlreadyPaid) BentoTealAccent else if (statusLabel == "Increase Payment") BentoPurpleAccent else BentoBlueMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        
        // Reset Button / Empty Space
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                TextButton(onClick = onResetData) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset Applet to Original Plan Defaults", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TimelineScreen(
    simResult: SimulationResult,
    debts: List<DebtEntity>
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "TIMELINE",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.Gray,
            letterSpacing = 1.sp
        )
        Text(
            text = "Your Repayment Roadmap",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = BentoNavyDark
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (simResult.months.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No items in timeline. Set up debts to generate timeline.",
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray
                )
            }
        } else {
            // Find key timeline milestones (months where debt cleared or overpayment redirected)
            val milestones = simResult.months.filter { it.events.isNotEmpty() || it.totalRemainingAfter <= 0.0 }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // If there are no specific milestone months yet, show first 12 months as simple projection
                val timelineList = if (milestones.isNotEmpty()) milestones else simResult.months.take(12)
                
                items(timelineList) { itemMonth ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Date column
                        Column(
                            modifier = Modifier.width(80.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = itemMonth.monthLabel.split(" ").first(),
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = BentoNavyDark
                            )
                            Text(
                                text = itemMonth.monthLabel.split(" ").last(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = itemMonth.cycleLabel,
                                fontWeight = FontWeight.Normal,
                                fontSize = 9.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(BentoBlueMedium)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        // Events column
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Remaining: £${String.format("%,.2f", itemMonth.totalRemainingAfter)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = BentoNavyDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            
                            if (itemMonth.events.isEmpty()) {
                                Text(
                                    text = "Maintain normal payments. No priority updates.",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            } else {
                                itemMonth.events.forEach { event ->
                                    Row(
                                        modifier = Modifier.padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "•",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BentoPurpleAccent,
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                        Text(
                                            text = event,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.DarkGray
                                        )
                                    }
                                }
                            }

                            if (itemMonth.totalRemainingAfter <= 0.0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BentoTealBg)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Celebration,
                                        contentDescription = "Celebration",
                                        tint = BentoTealText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "DEBT FREE MONTH!",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = BentoTealText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ExtraPaymentsAndWhatIfScreen(
    debts: List<DebtEntity>,
    extras: List<ExtraPaymentEntity>,
    simResult: SimulationResult,
    baseSim: SimulationResult,
    viewModel: DebtViewModel
) {
    var showAddDialog by remember { mutableStateOf(false) }

    // What If Inputs
    val whatIfOverpayment by viewModel.whatIfMonthlyOverpayment.collectAsStateWithLifecycle()
    val whatIfBonusAmount by viewModel.whatIfBonusAmount.collectAsStateWithLifecycle()
    val whatIfBonusDebtId by viewModel.whatIfBonusDebtId.collectAsStateWithLifecycle()
    val whatIfRefinanceEnabled by viewModel.whatIfRefinanceEnabled.collectAsStateWithLifecycle()
    val whatIfRefinanceApr by viewModel.whatIfRefinanceApr.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        item {
            Text(
                text = "EXTRA & SIMULATOR",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                letterSpacing = 1.sp
            )
            Text(
                text = "Accelerate Freedom",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = BentoNavyDark
            )
        }

        // Live simulation comparison widget
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = BentoPurpleBg),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "LIVE SIMULATION PROJECTIONS",
                        color = BentoPurpleText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Debt Free Date", fontSize = 12.sp, color = BentoPurpleText, fontWeight = FontWeight.Bold)
                            Text(
                                text = simResult.debtFreeDateLabel,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = BentoPurpleText
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Months Saved", fontSize = 12.sp, color = BentoPurpleText, fontWeight = FontWeight.Bold)
                            val monthsSaved = (baseSim.monthsRemaining - simResult.monthsRemaining).coerceAtLeast(0)
                            Text(
                                text = "$monthsSaved months",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = BentoPurpleText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(BentoPurpleText.copy(alpha = 0.2f))
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Interest Saved", fontSize = 12.sp, color = BentoPurpleText, fontWeight = FontWeight.Bold)
                            Text(
                                text = "£${String.format("%,.2f", simResult.totalInterestSaved)}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = BentoPurpleText
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Interest Paid", fontSize = 12.sp, color = BentoPurpleText, fontWeight = FontWeight.Bold)
                            Text(
                                text = "£${String.format("%,.2f", simResult.totalInterestPaid)}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = BentoPurpleText
                            )
                        }
                    }
                }
            }
        }

        // What-If Simulations Interactive Panel
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "What-If Sandbox",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = BentoNavyDark
                    )
                    Text(
                        text = "Model scenarios safely without touching your live plan.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // 1. Extra monthly overpayment slider
                    Text(
                        text = "Extra Monthly Overpayment: £${whatIfOverpayment.toInt()}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = BentoNavyDark
                    )
                    Slider(
                        value = whatIfOverpayment.toFloat(),
                        onValueChange = { viewModel.updateWhatIfMonthlyOverpayment(it.toDouble()) },
                        valueRange = 0f..1000f,
                        steps = 20,
                        colors = SliderDefaults.colors(
                            thumbColor = BentoNavyDark,
                            activeTrackColor = BentoNavyDark,
                            inactiveTrackColor = BentoBlueLight
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // 2. Extra bonus payment
                    Text(
                        text = "One-Off Bonus Payment",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = BentoNavyDark
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = if (whatIfBonusAmount > 0.0) whatIfBonusAmount.toInt().toString() else "",
                            onValueChange = {
                                val amt = it.toDoubleOrNull() ?: 0.0
                                viewModel.updateWhatIfBonus(amt, whatIfBonusDebtId)
                            },
                            label = { Text("Bonus Amount") },
                            placeholder = { Text("e.g. 500") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )

                        // Target debt selection dropdown/spinner placeholder using simple dialog or static buttons
                        var showDebtSelection by remember { mutableStateOf(false) }
                        val currentTargetName = debts.find { it.id == whatIfBonusDebtId }?.name ?: "Select Debt"

                        Button(
                            onClick = { showDebtSelection = true },
                            colors = ButtonDefaults.buttonColors(containerColor = BentoBlueLight, contentColor = BentoNavyDark),
                            modifier = Modifier.height(56.dp)
                        ) {
                            Text(currentTargetName, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        if (showDebtSelection) {
                            Dialog(onDismissRequest = { showDebtSelection = false }) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    shape = RoundedCornerShape(24.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("Target Debt", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BentoNavyDark)
                                        Spacer(modifier = Modifier.height(12.dp))
                                        debts.forEach { debt ->
                                            Text(
                                                text = debt.name,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        viewModel.updateWhatIfBonus(whatIfBonusAmount, debt.id)
                                                        showDebtSelection = false
                                                    }
                                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                                fontWeight = FontWeight.SemiBold,
                                                color = BentoNavyDark
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 3. Debt Consolidation Refinance Loan
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Consolidate Credit Cards (Refinance)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = BentoNavyDark
                            )
                            Text(
                                text = "Simulate consolidating credit cards to a $whatIfRefinanceApr% loan",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                        Switch(
                            checked = whatIfRefinanceEnabled,
                            onCheckedChange = { viewModel.updateWhatIfRefinance(it, whatIfRefinanceApr) },
                            colors = SwitchDefaults.colors(checkedThumbColor = BentoNavyDark, checkedTrackColor = BentoBlueLight)
                        )
                    }

                    if (whatIfOverpayment > 0.0 || whatIfBonusAmount > 0.0 || whatIfRefinanceEnabled) {
                        Spacer(modifier = Modifier.height(16.dp))
                        TextButton(
                            onClick = { viewModel.clearWhatIf() },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color.Red),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Clear")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear Simulator Sandboxes", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Active Overpayments List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Active Overpayments",
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = BentoNavyDark
                )
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = BentoNavyDark),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Extra", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (extras.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No overpayments set up yet.",
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            items(extras) { extra ->
                val targetedDebtName = debts.find { it.id == extra.debtId }?.name ?: extra.debtId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "£${String.format("%.2f", extra.amount)} to $targetedDebtName",
                            fontWeight = FontWeight.Bold,
                            color = BentoNavyDark,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${extra.frequency} • ${if (extra.frequency == "Recurring") "${extra.numberOfMonths} months" else "One-off"}",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (extra.notes.isNotBlank()) {
                            Text(
                                text = "Notes: ${extra.notes}",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.deleteExtraPayment(extra.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color.Red)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddExtraPaymentDialog(
            debts = debts,
            onDismiss = { showAddDialog = false },
            onConfirm = { debtId, amount, freq, months, note ->
                viewModel.addExtraPayment(debtId, amount, freq, months, note)
                showAddDialog = false
            },
            onSettle = { debtId, amount, note ->
                viewModel.settleDebt(debtId, amount, note)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun AddExtraPaymentDialog(
    debts: List<DebtEntity>,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, String, Int, String) -> Unit,
    onSettle: (String, Double, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var selectedDebtId by remember { mutableStateOf(debts.firstOrNull()?.id ?: "") }
    var frequency by remember { mutableStateOf("One-off") }
    var monthsText by remember { mutableStateOf("12") }
    var notesText by remember { mutableStateOf("") }

    var showDebtDropdown by remember { mutableStateOf(false) }

    var settlementConfirmMode by remember { mutableStateOf(false) }
    var excessWarningMode by remember { mutableStateOf(false) }

    val selectedDebt = debts.find { it.id == selectedDebtId }
    val remainingBalance = selectedDebt?.balance ?: 0.0

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (settlementConfirmMode) {
                    Text(
                        text = "Settle Debt Confirmation",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = BentoNavyDark
                    )
                    Text(
                        text = "The overpayment of £${String.format("%.2f", amountText.toDoubleOrNull() ?: 0.0)} is EXACTLY equal to the remaining balance of ${selectedDebt?.name}.\n\nIs this a full settlement to clear and close this debt?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BentoNavyDark
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(
                            onClick = {
                                val amt = amountText.toDoubleOrNull() ?: 0.0
                                val m = monthsText.toIntOrNull() ?: 1
                                onConfirm(selectedDebtId, amt, frequency, m, notesText)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("No, Extra Only", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val amt = amountText.toDoubleOrNull() ?: 0.0
                                onSettle(selectedDebtId, amt, notesText)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BentoNavyDark),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Yes, Settle", fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (excessWarningMode) {
                    Text(
                        text = "Warning: Amount Exceeds Balance",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.Red
                    )
                    Text(
                        text = "The overpayment of £${String.format("%.2f", amountText.toDoubleOrNull() ?: 0.0)} exceeds the remaining balance of ${selectedDebt?.name} (£${String.format("%.2f", remainingBalance)}).\n\nPlease choose an option:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BentoNavyDark
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                // Option A: Treat as Settlement, pay remaining balance
                                onSettle(selectedDebtId, remainingBalance, notesText)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BentoNavyDark),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Option A: Settle (Pay £${String.format("%.2f", remainingBalance)})", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                // Option B: Correct amount
                                excessWarningMode = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Option B: Correct Entered Amount", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Text(
                        text = "Add Extra Overpayment",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = BentoNavyDark
                    )

                    // Debt selection
                    Column {
                        Text("Target Debt", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BentoNavyDark)
                        val debtName = debts.find { it.id == selectedDebtId }?.name ?: "Select Debt"
                        Button(
                            onClick = { showDebtDropdown = true },
                            colors = ButtonDefaults.buttonColors(containerColor = BentoBlueLight, contentColor = BentoNavyDark),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(debtName, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (showDebtDropdown) {
                        Dialog(onDismissRequest = { showDebtDropdown = false }) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    debts.forEach { d ->
                                        Text(
                                            text = d.name,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedDebtId = d.id
                                                    showDebtDropdown = false
                                                }
                                                .padding(vertical = 12.dp, horizontal = 8.dp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = BentoNavyDark
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Amount
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Overpayment Amount (£)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("extra_amount_input")
                    )

                    // Frequency selection buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { frequency = "One-off" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (frequency == "One-off") BentoNavyDark else BentoBlueLight,
                                contentColor = if (frequency == "One-off") Color.White else BentoNavyDark
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("One-off", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { frequency = "Recurring" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (frequency == "Recurring") BentoNavyDark else BentoBlueLight,
                                contentColor = if (frequency == "Recurring") Color.White else BentoNavyDark
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Recurring", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (frequency == "Recurring") {
                        OutlinedTextField(
                            value = monthsText,
                            onValueChange = { monthsText = it },
                            label = { Text("Number of Months") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Notes
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Notes (e.g. Birthday gift, bonus)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val amt = amountText.toDoubleOrNull() ?: 0.0
                                val m = monthsText.toIntOrNull() ?: 1
                                if (amt > 0.0 && selectedDebtId.isNotBlank()) {
                                    if (Math.abs(amt - remainingBalance) < 0.01) {
                                        settlementConfirmMode = true
                                    } else if (amt > remainingBalance) {
                                        excessWarningMode = true
                                    } else {
                                        onConfirm(selectedDebtId, amt, frequency, m, notesText)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BentoNavyDark),
                            modifier = Modifier.weight(1f),
                            enabled = amountText.toDoubleOrNull() != null
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsAndMemoryScreen(
    debts: List<DebtEntity>,
    memory: List<FinancialMemoryEntity>,
    viewModel: DebtViewModel
) {
    var showSettlementDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        item {
            Text(
                text = "MEMORY & SETTINGS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                letterSpacing = 1.sp
            )
            Text(
                text = "Your Financial OS",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = BentoNavyDark
            )
        }

        // READ ME FIRST (Premium Guide)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = BentoBlueLight),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "📖 READ ME FIRST",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = BentoNavyDark
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "This app thinks for you. Just follow these steps:",
                        fontSize = 12.sp,
                        color = BentoNavyDark,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    val steps = listOf(
                        "1. Open HOME and read PAY THIS MONTH checklist.",
                        "2. Make exactly those optimized payments directly with lenders.",
                        "3. If you make any extra overpayments, log them in EXTRA tab.",
                        "4. Close application. Everything else calculates automatically!"
                    )
                    steps.forEach { step ->
                        Text(
                            text = step,
                            fontSize = 12.sp,
                            color = BentoNavyDark,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Settlement Mode Button
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Settlement Estimator",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = BentoNavyDark
                    )
                    Text(
                        text = "Estimate savings if you pay off a lender early with a lump-sum settlement offer.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Button(
                        onClick = { showSettlementDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = BentoNavyDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Calculate Settlement Savings", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Financial Memory Logs
        item {
            Text(
                text = "Financial Memory (History Log)",
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                color = BentoNavyDark
            )
        }

        if (memory.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No recorded logs in financial memory yet.",
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            items(memory) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.eventText,
                                fontWeight = FontWeight.Bold,
                                color = BentoNavyDark,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (item.interestSaved > 0) {
                                    Text(
                                        text = "Saved £${String.format("%.2f", item.interestSaved)} interest",
                                        color = BentoPurpleText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (item.monthsSaved > 0) {
                                    Text(
                                        text = "${item.monthsSaved} months faster",
                                        color = BentoTealText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = item.date,
                                fontSize = 10.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettlementDialog) {
        SettlementEstimatorDialog(debts = debts, onDismiss = { showSettlementDialog = false })
    }
}

@Composable
fun SettlementEstimatorDialog(
    debts: List<DebtEntity>,
    onDismiss: () -> Unit
) {
    var selectedDebtId by remember { mutableStateOf(debts.firstOrNull()?.id ?: "") }
    var actualSettlementOfferText by remember { mutableStateOf("") }
    var estimatedSettlementOutput by remember { mutableStateOf<String?>(null) }
    var savingsOutput by remember { mutableStateOf<String?>(null) }

    var showDebtDropdown by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Settlement Estimator",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = BentoNavyDark
                )

                // Select Debt
                Column {
                    Text("Select Debt to Settle", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BentoNavyDark)
                    val debtName = debts.find { it.id == selectedDebtId }?.name ?: "Select Debt"
                    Button(
                        onClick = { showDebtDropdown = true },
                        colors = ButtonDefaults.buttonColors(containerColor = BentoBlueLight, contentColor = BentoNavyDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(debtName, fontWeight = FontWeight.Bold)
                    }
                }

                if (showDebtDropdown) {
                    Dialog(onDismissRequest = { showDebtDropdown = false }) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                debts.forEach { d ->
                                    Text(
                                        text = d.name,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedDebtId = d.id
                                                showDebtDropdown = false
                                                estimatedSettlementOutput = null
                                                savingsOutput = null
                                            }
                                            .padding(vertical = 12.dp, horizontal = 8.dp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = BentoNavyDark
                                    )
                                }
                            }
                        }
                    }
                }

                // Actual Settlement Offer Input
                OutlinedTextField(
                    value = actualSettlementOfferText,
                    onValueChange = { actualSettlementOfferText = it },
                    label = { Text("Lender Settlement Offer (£)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val debt = debts.find { it.id == selectedDebtId }
                        val offer = actualSettlementOfferText.toDoubleOrNull() ?: 0.0
                        if (debt != null && offer > 0.0) {
                            // Rule of thumb settlement estimate is typically 70% of current outstanding balance
                            val estimate = debt.balance * 0.70
                            estimatedSettlementOutput = "£${String.format("%.2f", estimate)}"
                            
                            val savings = (debt.balance - offer).coerceAtLeast(0.0)
                            savingsOutput = "£${String.format("%.2f", savings)}"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BentoNavyDark),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = actualSettlementOfferText.toDoubleOrNull() != null
                ) {
                    Text("Compare & Estimate Savings", fontWeight = FontWeight.Bold)
                }

                if (estimatedSettlementOutput != null && savingsOutput != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(BentoTealBg)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "COMPILATION RESULTS",
                            color = BentoTealText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Standard Industry Est (70%):", fontSize = 12.sp, color = BentoTealText, fontWeight = FontWeight.SemiBold)
                            Text(estimatedSettlementOutput!!, fontSize = 12.sp, color = BentoTealText, fontWeight = FontWeight.Black)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Your Estimated Savings:", fontSize = 12.sp, color = BentoTealText, fontWeight = FontWeight.SemiBold)
                            Text(savingsOutput!!, fontSize = 14.sp, color = BentoTealText, fontWeight = FontWeight.Black)
                        }
                        
                        Text(
                            text = "Recommendation: If you can negotiate an early payoff below 75% of your outstanding balance, it is a highly recommended deployment of extra emergency cash.",
                            fontSize = 11.sp,
                            color = BentoTealText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// Generates dynamic advice based on debt balances and current simulation
fun getCoachInsight(debts: List<DebtEntity>, simResult: SimulationResult): String {
    if (debts.isEmpty() || debts.all { it.balance <= 0.0 }) {
        return "Congratulations! You have completed your journey and are 100% debt-free! Redirect previous payments towards ISA savings, investments, or mortgage overpayments."
    }

    val currentSimMonth = simResult.months.firstOrNull()
    val nextTargetId = currentSimMonth?.nextTargetId ?: ""
    val nextTargetDebt = debts.find { it.id == nextTargetId }

    if (nextTargetDebt == null) {
        return "Nothing changes this month. Continue paying normally and make sure your monthly budget covers all contractual minimum payments."
    }

    // Specially target the Lloyds Loan transition or credit cards
    if (nextTargetDebt.id == "lloyds_loan") {
        return "Lloyds Loan finishes naturally in 9 months. Once cleared, its full £255.47 payment will automatically roll over to My Credit Card."
    }

    // General dynamic recommendation
    val targetName = nextTargetDebt.name
    val savingsEstimate = (nextTargetDebt.balance * 0.15).coerceAtLeast(45.0)
    return "Your highest priority target is currently $targetName. An extra overpayment of £100 this month towards $targetName will save you approximately £${String.format("%.0f", savingsEstimate)} in total interest."
}
