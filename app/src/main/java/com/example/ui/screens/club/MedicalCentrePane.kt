package com.example.ui.screens.club

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.GameEngine
import com.example.data.engine.MedicalCentreEngine
import com.example.data.model.GameState
import com.example.data.model.InjuryRecord
import com.example.data.model.PlayerHealthProfile
import com.example.data.model.RehabPlan
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceAlt
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDark
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarnAmber

@Composable
fun MedicalCentrePane(
    game: GameState,
    onSetRehabPlan: (String, RehabPlan) -> Unit,
    onRushPlayerBack: (String) -> Unit,
    onRestPlayer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mc = remember(game.medicalCentre, game.myTeam.players, game.round) {
        game.medicalCentre ?: MedicalCentreEngine.ensureInitial(game).medicalCentre ?: com.example.data.model.MedicalCentreState()
    }
    val medLevel = game.clubMgmt?.medicalLevel ?: 1
    val sortedRisk = remember(mc.healthProfiles) {
        mc.healthProfiles.filter { !it.isInjured }.sortedByDescending {
            (if (it.rushedWatchMatches > 0) 100 else 0) + it.injuryRiskPct
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val weeklyLoad = game.squadDev?.lastWeeklyLoadScore ?: 55
        val doctorLvl = com.example.data.engine.SquadDevelopmentEngine.staffLevelFor(game, "طبيب")
        val loadColor = when {
            weeklyLoad >= 78 -> AlertCrimson
            weeklyLoad >= 64 -> WarnAmber
            else -> PitchEmerald
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, loadColor.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "حمل التدريب الأسبوعي: $weeklyLoad/100 • ${com.example.data.engine.SquadDevelopmentEngine.overloadRiskLabel(weeklyLoad)}",
                    fontSize = 11.sp,
                    color = loadColor,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (doctorLvl > 0) "طبيب الفريق: مستوى $doctorLvl/5" else "طبيب الفريق: شاغر!",
                    fontSize = 11.sp,
                    color = if (doctorLvl > 0) BroadcastCyan else WarnAmber,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        // KPI Strip
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MedicalKpiPill("مستوى المركز", "$medLevel / 5", BroadcastCyan, Icons.Default.LocalHospital, Modifier.weight(1f))
                MedicalKpiPill("مصابون الآن", "${mc.activeInjuries.size}", if (mc.activeInjuries.isNotEmpty()) AlertCrimson else PitchEmerald, Icons.Default.HealthAndSafety, Modifier.weight(1f))
                MedicalKpiPill("خطر مرتفع", "${mc.highRiskCount}", if (mc.highRiskCount > 0) WarnAmber else PitchEmerald, Icons.Default.Warning, Modifier.weight(1f))
                MedicalKpiPill("انتكاسات / وقاية", "${mc.relapsesCount} / ${mc.injuriesPrevented}", ChampionGold, Icons.Default.Speed, Modifier.weight(1f))
            }
        }

        // Two-column layout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Right-in-RTL: Active Injuries & Rehab Choices
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.LocalHospital, contentDescription = "الإصابات النشطة", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                            Text("الإصابات النشطة وبرامج التأهيل", style = MaterialTheme.typography.titleMedium, color = AlertCrimson)
                        }
                        if (mc.activeInjuries.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = CardSurfaceAlt,
                                border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.4f)),
                            ) {
                                Text(
                                    "لا توجد إصابات حالياً — جميع اللاعبين متاحون للتشكيل!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PitchEmerald,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        } else {
                            mc.activeInjuries.forEach { inj ->
                                val specFee = MedicalCentreEngine.specialistCostMillions(game, inj.severity)
                                InjuryRehabCard(
                                    inj = inj,
                                    specialistCost = specFee,
                                    onSelectPlan = { plan -> onSetRehabPlan(inj.playerId, plan) },
                                    onRushBack = { onRushPlayerBack(inj.playerId) },
                                )
                            }
                        }
                    }
                }

                // Medical History Log
                if (mc.medicalHistory.isNotEmpty()) {
                    TacticalCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("السجل الطبي الأخير", style = MaterialTheme.typography.titleSmall, color = ChampionGold)
                            mc.medicalHistory.take(8).forEach { line ->
                                Text("• $line", fontSize = 11.sp, color = TextPrimary, lineHeight = 16.sp)
                            }
                        }
                    }
                }
            }

            // Left-in-RTL: Fatigue & Injury Risk Monitor
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = "مراقبة الإرهاق", tint = WarnAmber, modifier = Modifier.size(18.dp))
                            Text("مراقبة الإرهاق وخطر الإصابة", style = MaterialTheme.typography.titleMedium, color = WarnAmber)
                        }
                        Text(
                            "الإجهاد المتراكم يرفع خطر الإصابة — امنح اللاعبين المنهكين راحة استشفائية قبل المباريات.",
                            fontSize = 10.sp,
                            color = TextSecondary,
                        )
                        sortedRisk.take(12).forEach { hp ->
                            HealthRiskRow(
                                profile = hp,
                                onRest = { onRestPlayer(hp.playerId) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MedicalKpiPill(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = CardSurfaceAlt,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(15.dp))
            }
            Column {
                Text(value, fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = accent, maxLines = 1)
                Text(label, fontSize = 10.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun InjuryRehabCard(
    inj: InjuryRecord,
    specialistCost: Int,
    onSelectPlan: (RehabPlan) -> Unit,
    onRushBack: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("med_inj_${inj.playerId}"),
        shape = RoundedCornerShape(10.dp),
        color = AlertCrimson.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${GameEngine.shortName(inj.playerName)} (${inj.posCode})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Text(inj.injuryName, fontSize = 11.sp, color = AlertCrimson)
                }
                Surface(shape = RoundedCornerShape(6.dp), color = VoidNavy) {
                    Text(
                        "متبقي ${inj.matchesRemaining} م",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ChampionGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                "الخطة الحالية: ${inj.rehabPlan.label} • خطر الانتكاس: ${inj.relapseRiskPct}%",
                fontSize = 10.sp,
                color = if (inj.relapseRiskPct >= 28) WarnAmber else TextSecondary,
            )

            // Rehab Plan Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RehabPlan.entries.forEach { plan ->
                    val active = inj.rehabPlan == plan
                    val label = if (plan == RehabPlan.SPECIALIST) "${plan.label} (${specialistCost}م)" else plan.label
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) PitchEmeraldDark else CardSurfaceAlt,
                        border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectPlan(plan) }
                            .testTag("med_plan_${inj.playerId}_${plan.name}"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else TextSecondary, maxLines = 1)
                        }
                    }
                }
            }

            // Rush Back Button with clear warning
            OutlinedButton(
                onClick = onRushBack,
                border = BorderStroke(1.dp, WarnAmber.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("med_rush_${inj.playerId}"),
            ) {
                Icon(Icons.Default.Warning, contentDescription = "استعجال العودة", tint = WarnAmber, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("استعجال عودة اللاعب (مخاطرة انتكاس عالية!)", fontSize = 11.sp, color = WarnAmber)
            }
        }
    }
}

@Composable
private fun HealthRiskRow(
    profile: PlayerHealthProfile,
    onRest: () -> Unit,
) {
    val riskColor = when {
        profile.rushedWatchMatches > 0 || profile.injuryRiskPct >= 62 -> AlertCrimson
        profile.injuryRiskPct >= 38 -> WarnAmber
        else -> PitchEmerald
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("med_risk_${profile.playerId}"),
        shape = RoundedCornerShape(10.dp),
        color = if (profile.rushedWatchMatches > 0) AlertCrimson.copy(alpha = 0.12f) else CardSurfaceAlt,
        border = BorderStroke(1.dp, if (profile.injuryRiskPct >= 55 || profile.rushedWatchMatches > 0) riskColor.copy(alpha = 0.5f) else CardStroke),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "${GameEngine.shortName(profile.playerName)} (${profile.posCode})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(shape = RoundedCornerShape(5.dp), color = riskColor.copy(alpha = 0.16f)) {
                        Text(
                            profile.riskLabel,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = riskColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إجهاد ${profile.fatigueLoad}% • لياقة ${profile.fitness}%", fontSize = 10.sp, color = TextSecondary)
                    Text("خطر ${profile.injuryRiskPct}%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = riskColor)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(VoidNavy),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((profile.injuryRiskPct / 100f).coerceIn(0.05f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(riskColor),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onRest,
                colors = ButtonDefaults.buttonColors(containerColor = if (profile.fatigueLoad >= 40 || profile.fitness < 92) BroadcastCyan.copy(alpha = 0.25f) else CardSurface),
                border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.5f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("med_rest_${profile.playerId}"),
            ) {
                Icon(Icons.Default.Hotel, contentDescription = "راحة استشفائية", tint = BroadcastCyan, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("راحة", fontSize = 11.sp, color = BroadcastCyan)
            }
        }
    }
}
