package com.example.ui.screens.club

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.EconomyEngine
import com.example.data.engine.ValuationEngine
import com.example.data.model.FfpStatus
import com.example.data.model.GameState
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.MidnightPitch
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDark
import com.example.ui.theme.PitchEmeraldDeep
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarnAmber
import kotlin.math.roundToInt

@Composable
fun EconomyDashboardSection(
    game: GameState,
    onTakeBankLoan: (Int, Int) -> Unit,
    onRepayDebtEarly: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tier = game.competitions?.leagueTier ?: 1
    val profile = remember(game.leagueSlug, tier) { EconomyEngine.profileForLeague(game.leagueSlug, tier) }
    val clubRep = EconomyEngine.effectiveClubReputation(game)
    val totals = game.financeTotals
    val totalDebt = remember(game.debts) { game.debts.sumOf { it.principalRemaining.toDouble() }.toFloat() }
    val wageRatio = totals.wageToRevenueRatio.coerceIn(0f, 1.5f)
    val ffpColor = when (game.ffpStatus) {
        FfpStatus.COMPLIANT -> PitchEmerald
        FfpStatus.WATCHLIST -> BroadcastCyan
        FfpStatus.WARNING -> WarnAmber
        FfpStatus.BREACH, FfpStatus.EMBARGO -> AlertCrimson
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Relegation shock summary if recently relegated
        game.lastRelegationSummary?.let { rel ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AlertCrimson.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.TrendingDown, contentDescription = null, tint = AlertCrimson)
                    Text(rel.summary, style = MaterialTheme.typography.bodySmall, color = Color.White)
                }
            }
        }

        // Top KPI Row: League Profile, Reputation, Cash, Total Debt, Season Net
        TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.94f), borderColor = ffpColor.copy(alpha = 0.5f)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Balance, contentDescription = null, tint = ffpColor, modifier = Modifier.size(20.dp))
                        Column {
                            Text("اللعب المالي النظيف (FFP) واقتصاد الدوري", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "${profile.label} • سمعة النادي: $clubRep/99 • بث سنوي ~${ValuationEngine.formatEuroFloat(profile.tvRightsPerSeason)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    StatPill(game.ffpStatus.label, ffpColor)
                }

                // Separate Transfer Budget & Wage Budget Banner (Unified €)
                val trBud = com.example.data.engine.ValuationEngine.effectiveTransferBudget(game)
                val wgBud = com.example.data.engine.ValuationEngine.effectiveWageBudget(game)
                val wgUsed = com.example.data.engine.ValuationEngine.squadAnnualWageBill(game.myTeam.players)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EconKpi(
                        label = "ميزانية الانتقالات",
                        value = com.example.data.engine.ValuationEngine.formatEuro(trBud),
                        color = ChampionGold,
                        modifier = Modifier.weight(1f).testTag("econ_transfer_budget_kpi"),
                    )
                    EconKpi(
                        label = "ميزانية الرواتب (سنوياً)",
                        value = "${com.example.data.engine.ValuationEngine.formatEuro(wgUsed)} / ${com.example.data.engine.ValuationEngine.formatEuro(wgBud)}",
                        color = BroadcastCyan,
                        modifier = Modifier.weight(1f).testTag("econ_wage_budget_kpi"),
                    )
                }

                // KPI Metrics Strip
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EconKpi("السيولة", com.example.data.engine.ValuationEngine.formatEuro(trBud), ChampionGold, Modifier.weight(1f))
                    EconKpi("الديون", com.example.data.engine.ValuationEngine.formatEuroFloat(totalDebt), if (totalDebt > 0f) WarnAmber else PitchEmerald, Modifier.weight(1f))
                    EconKpi(
                        "صافي الموسم",
                        "${if (totals.seasonNet >= 0) "+" else ""}${com.example.data.engine.ValuationEngine.formatEuroFloat(totals.seasonNet)}",
                        if (totals.seasonNet >= 0) PitchEmerald else AlertCrimson,
                        Modifier.weight(1f),
                    )
                    EconKpi(
                        "الرواتب/الدخل",
                        "${(wageRatio * 100).roundToInt()}%",
                        if (wageRatio > profile.ffpWageRatioLimit) AlertCrimson else BroadcastCyan,
                        Modifier.weight(1f),
                    )
                }

                // FFP Ratio Progress Bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { (wageRatio / profile.ffpWageRatioLimit.coerceAtLeast(0.4f)).coerceIn(0f, 1f) },
                        color = ffpColor,
                        trackColor = CardStroke,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    )
                    Text(
                        text = game.ffpLastNote.ifBlank {
                            "حد الرواتب المسموح: ${(profile.ffpWageRatioLimit * 100).roundToInt()}% • حد الخسارة: ${ValuationEngine.formatEuroFloat(profile.ffpNetLossLimit)}" +
                                (if (game.ffpEmbargoRoundsLeft > 0) " • حظر قيد باقي ${game.ffpEmbargoRoundsLeft} جولات" else "")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (game.ffpStatus == FfpStatus.BREACH || game.ffpStatus == FfpStatus.EMBARGO) AlertCrimson else TextSecondary,
                    )
                }
            }
        }

        // Revenue vs Expense Breakdown (including Merchandise, Youth Academy & Travel)
        val merchTotal = game.careerBoard?.merchandiseTotal ?: 0f
        val youthTotal = game.careerBoard?.youthCostTotal ?: 0f
        val travelTotal = game.careerBoard?.travelCostTotal ?: 0f
        val displayIncome = totals.totalIncome + merchTotal
        val displayExpense = totals.totalExpense + youthTotal + travelTotal
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TacticalCard(containerColor = CardSurface, modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Default.TrendingUp, contentDescription = null, tint = PitchEmerald, modifier = Modifier.size(16.dp))
                        Text("الإيرادات (${ValuationEngine.formatEuroFloat(displayIncome)})", style = MaterialTheme.typography.labelLarge, color = PitchEmerald)
                    }
                    EconRow("تذاكر المباريات", totals.ticketIncome, PitchEmerald)
                    EconRow("حقوق البث التلفزيوني", totals.tvIncome, BroadcastCyan)
                    EconRow("عقود الرعاية", totals.sponsorIncome, ChampionGold)
                    EconRow("جوائز البطولات", totals.prizeIncome, PitchEmerald)
                    EconRow("مبيعات القمصان والمتجر", merchTotal, BroadcastCyan)
                    EconRow("مبيعات اللاعبين", totals.transferSales, ChampionGold)
                }
            }
            TacticalCard(containerColor = CardSurface, modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Default.TrendingDown, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(16.dp))
                        Text("المصروفات (${ValuationEngine.formatEuroFloat(displayExpense)})", style = MaterialTheme.typography.labelLarge, color = AlertCrimson)
                    }
                    EconRow("رواتب اللاعبين", totals.wageExpense, AlertCrimson)
                    EconRow("الطاقم الفني", totals.staffExpense, WarnAmber)
                    EconRow("صيانة المرافق", totals.facilityExpense, TextSecondary)
                    EconRow("تكاليف الناشئين", youthTotal, WarnAmber)
                    EconRow("السفر والتنقل", travelTotal, TextSecondary)
                    EconRow("خدمة الديون", totals.debtExpense, WarnAmber)
                    EconRow("شراء لاعبين + FFP", totals.transferSpend + totals.ffpFines, AlertCrimson)
                }
            }
        }

        // Monthly Financial Reports
        val monthlyReports = game.careerBoard?.monthlyReports.orEmpty()
        if (monthlyReports.isNotEmpty()) {
            TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.92f), modifier = Modifier.testTag("monthly_reports_card")) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(18.dp))
                        Text("التقارير المالية الشهرية (${monthlyReports.size})", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    }
                    monthlyReports.take(4).forEach { r ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, if (r.net >= 0f) PitchEmerald.copy(alpha = 0.4f) else AlertCrimson.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("الشهر ${r.monthIndex} • موسم ${r.season}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    StatPill(
                                        "${if (r.net >= 0f) "+" else ""}${ValuationEngine.formatEuroFloat(r.net)}",
                                        if (r.net >= 0f) PitchEmerald else AlertCrimson,
                                    )
                                }
                                Text(
                                    "دخل: ${ValuationEngine.formatEuroFloat(r.income)} • مصروف: ${ValuationEngine.formatEuroFloat(r.expenses)} • اللعب النظيف: ${r.ffpStatus}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                                if (r.summary.isNotBlank()) {
                                    Text(r.summary, fontSize = 11.sp, color = if (r.net >= 0f) PitchEmerald else WarnAmber)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Debts & Bank Loans Card
        TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.9f)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(18.dp))
                        Text("البنك والديون (${game.debts.size})", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onTakeBankLoan(5, 3) },
                            border = BorderStroke(1.dp, BroadcastCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("take_loan_5_btn"),
                        ) { Text("قرض +${ValuationEngine.formatEuroInt(5)}", style = MaterialTheme.typography.labelMedium) }
                        Button(
                            onClick = { onTakeBankLoan(12, 4) },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = VoidNavy),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("take_loan_12_btn"),
                        ) { Text("قرض +${ValuationEngine.formatEuroInt(12)}", style = MaterialTheme.typography.labelMedium) }
                    }
                }
                if (game.debts.isEmpty()) {
                    Text("النادي خالٍ من الديون حالياً.", style = MaterialTheme.typography.bodySmall, color = PitchEmerald)
                } else {
                    game.debts.forEach { d ->
                        val repayCost = d.principalRemaining.roundToInt().coerceAtLeast(1)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, WarnAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${d.lenderName} • متبقي ${com.example.data.engine.ValuationEngine.formatEuroFloat(d.principalRemaining)} (${d.annualInterestPct}%)", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    Text("القسط: ${com.example.data.engine.ValuationEngine.formatEuroFloat(d.paymentPerSeason)}/موسم • متبقي ${d.remainingSeasons} موسم", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                OutlinedButton(
                                    onClick = { onRepayDebtEarly(d.id) },
                                    enabled = game.money >= repayCost,
                                    border = BorderStroke(1.dp, PitchEmerald),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PitchEmerald),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(48.dp).testTag("repay_debt_${d.id}"),
                                ) { Text("سداد (${com.example.data.engine.ValuationEngine.formatEuroInt(repayCost)})", fontSize = 11.sp) }
                            }
                        }
                    }
                }
            }
        }

        // Prize Payout Schedule
        if (game.prizeSchedule.isNotEmpty()) {
            TacticalCard(containerColor = CardSurface) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(18.dp))
                        Text("جدول دفعات الجوائز والبث", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    }
                    game.prizeSchedule.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(VoidNavy.copy(alpha = 0.65f)).padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (item.paid) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (item.paid) PitchEmerald else ChampionGold,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                text = if (item.paid) "مدفوع (+${ValuationEngine.formatEuroInt(item.amount)})" else "جولة ${item.dueRound} (+${ValuationEngine.formatEuroInt(item.amount)})",
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (item.paid) PitchEmerald else ChampionGold,
                            )
                        }
                    }
                }
            }
        }

        // Board & Fan Deal Reactions
        if (game.dealReactions.isNotEmpty()) {
            TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.9f)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ردود فعل الإدارة والجماهير على الصفقات", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    game.dealReactions.take(4).forEach { rx ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, CardStroke),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(rx.headline, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatPill("الإدارة: ${rx.boardGrade}", gradeColor(rx.boardGrade))
                                    StatPill("الجماهير: ${rx.fanGrade}", gradeColor(rx.fanGrade))
                                }
                                Text("${rx.boardComment} | ${rx.fanComment}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Recent Finance Ledger
        if (game.financeLedger.isNotEmpty()) {
            TacticalCard(containerColor = CardSurface) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                        Text("أحدث قيود الخزينة", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    }
                    game.financeLedger.take(8).forEach { l ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("ج${l.round} • ${l.label}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(
                                text = "${if (l.amount >= 0) "+" else ""}${ValuationEngine.formatEuroFloat(l.amount)}",
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (l.amount >= 0) PitchEmerald else AlertCrimson,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EconKpi(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(VoidNavy.copy(alpha = 0.85f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = color, maxLines = 1)
        Text(label, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
    }
}

@Composable
private fun EconRow(label: String, value: Float, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(ValuationEngine.formatEuroFloat(value), fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = color)
    }
}

private fun gradeColor(grade: String): Color = when {
    grade.startsWith("A") -> PitchEmerald
    grade.startsWith("B") -> BroadcastCyan
    grade.startsWith("C") -> ChampionGold
    grade.startsWith("D") -> WarnAmber
    else -> AlertCrimson
}
