package com.example.ui.screens.competitions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.engine.CalendarAndDrawsEngine
import com.example.data.engine.LeaguePyramidEngine
import com.example.data.model.CompetitionDrawState
import com.example.data.model.CompetitionsState
import com.example.data.model.GameState
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.MidnightPitch
import com.example.ui.theme.WarnAmber
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDark
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@Composable
fun LeagueCupAndGlobalsPane(
    game: GameState,
    comps: CompetitionsState,
    onPlayLeagueCup: () -> Unit,
    onPlayContinentalSuperCup: () -> Unit,
    onOpenDraw: (String) -> Unit,
) {
    val lc = comps.leagueCup
    val cwc = comps.clubWorldCup
    val contSuperName = remember(game.leagueSlug) { CalendarAndDrawsEngine.continentalSuperCupName(game.leagueSlug) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Left: League Cup fixtures & play action
        TacticalCard(modifier = Modifier.weight(1.15f).fillMaxHeight()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(lc.name, style = MaterialTheme.typography.titleMedium, color = ChampionGold, modifier = Modifier.weight(1f))
                    if (lc.enabled) {
                        Surface(shape = RoundedCornerShape(8.dp), color = PitchEmerald.copy(alpha = 0.16f)) {
                            Text(
                                text = if (lc.roundIndex >= 4) "انتهت" else "دور ${lc.roundIndex + 1}/4",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = PitchEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                if (!lc.enabled) {
                    Text(
                        text = "لا توجد بطولة كأس رابطة مفعّلة في هذا البلد حسب الهيكل القياسي.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPlayLeagueCup,
                            enabled = lc.roundIndex < 4,
                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = VoidNavy),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("play_league_cup_btn"),
                        ) {
                            Text(if (lc.roundIndex >= 4) "اكتملت البطولة" else "العب الدور التالي", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { onOpenDraw("league_cup") },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BroadcastCyan),
                            modifier = Modifier.height(48.dp).testTag("open_league_cup_draw_btn"),
                        ) {
                            Text("عرض القرعة", color = BroadcastCyan)
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(lc.fixtures) { fx ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (fx.isMyMatch) PitchEmeraldDark.copy(alpha = 0.45f) else VoidNavy.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, if (fx.isMyMatch) PitchEmerald else CardStroke),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${fx.roundName} — ${fx.homeName} × ${fx.awayName}", style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (fx.wentToExtraTime || fx.penaltiesSummary.isNotBlank()) {
                                            Text(
                                                text = if (fx.penaltiesSummary.isNotBlank()) fx.penaltiesSummary else "بعد وقت إضافي",
                                                fontSize = 10.sp,
                                                color = ChampionGold,
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (fx.played) "${fx.homeGoals} - ${fx.awayGoals}" else "قادمة",
                                        fontFamily = ReadexProFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (fx.played) ChampionGold else TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right: Qualification status + Continental Super Cup + Club World Cup (4-year real cycle)
        Column(
            modifier = Modifier.weight(0.95f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("التأهل القاري من الموسم الماضي", style = MaterialTheme.typography.titleSmall, color = BroadcastCyan)
                    Text(
                        text = comps.qualifiedNextContinental.ifBlank { "يُحدَّد التأهل تلقائياً بناءً على ترتيبك في الدوري ولقب الكأس بنهاية الموسم." },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "النظام القاري الحالي: ${if (comps.continentalFormat == "LEAGUE_PHASE") "مرحلة الدوري (أوعية مصنفة)" else "مجموعات ثم إقصائيات"}",
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
            }

            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(18.dp))
                        Text(contSuperName, style = MaterialTheme.typography.titleSmall, color = ChampionGold)
                    }
                    if (comps.continentalSuperCupPlayed) {
                        Text("الفائز هذا الموسم: ${comps.continentalSuperCupWinner}", style = MaterialTheme.typography.bodySmall, color = PitchEmerald)
                    } else {
                        Button(
                            onClick = onPlayContinentalSuperCup,
                            colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = VoidNavy),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("play_cont_super_btn"),
                        ) {
                            Text("العب $contSuperName", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(18.dp))
                        Text("كأس العالم للأندية (FIFA)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    Text(cwc.stage, style = MaterialTheme.typography.bodySmall, color = if (cwc.activeThisSeason) PitchEmerald else ChampionGold)
                    Text("النسخة تُقام وفق الدورة الحقيقية كل 4 سنوات (2025، 2029، 2033…).", fontSize = 11.sp, color = TextSecondary)
                    if (cwc.qualifiedClubs.isNotEmpty()) {
                        Text("الأندية المتأهلة (مرجعية): ${cwc.qualifiedClubs.take(6).joinToString("، ")}", fontSize = 11.sp, color = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun DrawsAndRegistrationPane(
    game: GameState,
    comps: CompetitionsState,
    onOpenDraw: (String) -> Unit,
    onToggleRegistration: (String, String) -> Unit,
    onAutoFillRegistration: (String) -> Unit = {},
    onApplyWorkPermit: (String) -> Unit = {},
) {
    val rules = remember(game.leagueSlug, comps.leagueTier) { CalendarAndDrawsEngine.knockoutRulesFor(game) }
    val regs = remember(comps.registrations, game.myTeam.players) {
        if (comps.registrations.isNotEmpty()) comps.registrations else CalendarAndDrawsEngine.ensureRegistrations(game)
    }
    var selectedRegKey by remember { mutableStateOf(regs.firstOrNull()?.competitionKey ?: "league") }
    val activeReg = regs.firstOrNull { it.competitionKey == selectedRegKey } ?: regs.firstOrNull()
    val localKey = remember(game.leagueSlug) { LeaguePyramidEngine.localNationalityKeyword(LeaguePyramidEngine.countryCodeOf(game.leagueSlug)) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Left: Launch Animated Draws + Knockout/Card Rules
        Column(
            modifier = Modifier.weight(0.95f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(18.dp))
                        Text("حفل القرعة المصنّفة (4 أوعية)", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                    }
                    Text("قرعة متدرجة مع تصنيف الأوعية وحماية البلد في البطولات القارية وعرض المسار الإقصائي.", fontSize = 11.sp, color = TextSecondary)
                    Button(
                        onClick = { onOpenDraw("continental") },
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastCyan, contentColor = VoidNavy),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("draw_btn_continental"),
                    ) { Text("قرعة ${comps.continental.tournamentName}") }
                    OutlinedButton(
                        onClick = { onOpenDraw("cup") },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PitchEmerald),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("draw_btn_cup"),
                    ) { Text("قرعة ${comps.domesticCup.name}", color = PitchEmerald) }
                }
            }

            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Gavel, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(18.dp))
                        Text("لوائح الحسم والبطاقات والإيقاف", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    rules.forEach { rule ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = VoidNavy.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, CardStroke),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(rule.competition, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ChampionGold)
                                Text(rule.summary, fontSize = 11.sp, color = TextSecondary)
                                Text(
                                    text = "إيقاف بعد ${rule.yellowSuspensionThreshold} إنذارات • هدف خارج الأرض: ${if (rule.awayGoalsApplied) "مُفعّل" else "مُلغى"}",
                                    fontSize = 10.sp,
                                    color = BroadcastCyan,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Right: Per-competition Squad Registration
        TacticalCard(modifier = Modifier.weight(1.25f).fillMaxHeight()) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.HowToReg, contentDescription = null, tint = PitchEmerald, modifier = Modifier.size(18.dp))
                    Text("قيد وتسجيل قوائم البطولات", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    regs.forEach { reg ->
                        val selected = reg.competitionKey == selectedRegKey
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) PitchEmerald else VoidNavy,
                            border = BorderStroke(1.dp, if (selected) PitchEmerald else CardStroke),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedRegKey = reg.competitionKey }
                                .testTag("reg_tab_${reg.competitionKey}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(reg.competitionName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (selected) VoidNavy else TextPrimary, maxLines = 1)
                            }
                        }
                    }
                }
                if (activeReg != null) {
                    val regIds = activeReg.registeredPlayerIds.toSet()
                    val compliance = remember(activeReg, game.myTeam.players, game.workPermits, game.leagueSlug) {
                        com.example.data.engine.LoanAndRegistrationEngine.complianceReport(game, activeReg)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("المسجلون: ${compliance.registeredCount}/${compliance.spec.maxPlayers}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PitchEmerald)
                        Text("محليون: ${compliance.homegrownCount}/${compliance.spec.minHomegrown}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (compliance.homegrownCount < compliance.spec.minHomegrown) WarnAmber else PitchEmerald)
                        Text("U21 معفى: ${compliance.u21ExemptCount}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BroadcastCyan)
                        Text("الأجانب: ${compliance.foreignCount}/${compliance.spec.maxForeign}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (compliance.foreignCount > compliance.spec.maxForeign) AlertCrimson else BroadcastCyan)
                        Text(if (activeReg.isLocked) "مغلقة" else "الإغلاق: ج${activeReg.deadlineRound}", fontSize = 10.sp, color = TextSecondary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (compliance.isCompliant) "✓ القائمة مطابقة لجميع لوائح القيد" else "⚠ ${compliance.issues.first()}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (compliance.isCompliant) PitchEmerald else AlertCrimson,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!activeReg.isLocked) {
                            OutlinedButton(
                                onClick = { onAutoFillRegistration(activeReg.competitionKey) },
                                border = BorderStroke(1.dp, BroadcastCyan),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(48.dp).testTag("reg_autofill_btn"),
                            ) {
                                Text("تعبئة ذكية", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BroadcastCyan)
                            }
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(game.myTeam.players.sortedByDescending { it.rating }, key = { it.id }) { p ->
                            val info = remember(p, activeReg, game.workPermits, game.leagueSlug) {
                                com.example.data.engine.LoanAndRegistrationEngine.evaluatePlayerRegistration(
                                    game, p, compliance.spec, regIds
                                )
                            }
                            val isReg = info.isRegistered
                            val needsPermit = info.workPermit == com.example.data.model.WorkPermitStatus.PENDING ||
                                info.workPermit == com.example.data.model.WorkPermitStatus.REJECTED
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            needsPermit -> AlertCrimson.copy(alpha = 0.16f)
                                            isReg -> PitchEmeraldDark.copy(alpha = 0.4f)
                                            else -> VoidNavy.copy(alpha = 0.6f)
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        when {
                                            needsPermit -> AlertCrimson.copy(alpha = 0.65f)
                                            isReg -> PitchEmerald.copy(alpha = 0.7f)
                                            else -> CardStroke
                                        },
                                        RoundedCornerShape(8.dp),
                                    )
                                    .clickable(enabled = !activeReg.isLocked && !needsPermit) { onToggleRegistration(activeReg.competitionKey, p.id) }
                                    .padding(horizontal = 10.dp)
                                    .testTag("reg_player_${p.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    Text("#${p.shirtNumber.takeIf { it > 0 } ?: '-'}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                    Text(p.posCode, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ChampionGold)
                                    Text(p.name, fontSize = 12.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = info.eligibility.shortAr,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when (info.eligibility) {
                                            com.example.data.model.SquadEligibilityGroup.CLUB_TRAINED -> PitchEmerald
                                            com.example.data.model.SquadEligibilityGroup.HOMEGROWN -> PitchEmerald.copy(alpha = 0.85f)
                                            com.example.data.model.SquadEligibilityGroup.U21_EXEMPT -> ChampionGold
                                            com.example.data.model.SquadEligibilityGroup.FOREIGN -> BroadcastCyan
                                        },
                                    )
                                    if (p.isLoanedIn) Text("معار", fontSize = 10.sp, color = ChampionGold)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (needsPermit) {
                                        Button(
                                            onClick = { onApplyWorkPermit(p.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = WarnAmber, contentColor = VoidNavy),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.height(48.dp).testTag("apply_permit_${p.id}"),
                                        ) {
                                            Text("تصريح عمل", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Text("${p.rating}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = if (isReg) "مسجل" else "غير مسجل",
                                            tint = if (isReg) PitchEmerald else CardStroke,
                                            modifier = Modifier.size(20.dp),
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
}

@Composable
fun AnimatedDrawOverlayDialog(
    draw: CompetitionDrawState,
    onRevealNext: () -> Unit,
    onRevealAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    var spinCount by remember { mutableIntStateOf(0) }
    val rotation by animateFloatAsState(targetValue = spinCount * 360f, animationSpec = tween(550), label = "draw_spin")

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MidnightPitch,
            border = BorderStroke(1.5.dp, ChampionGold.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(0.9f).widthIn(max = 860.dp).fillMaxHeight(0.86f).testTag("animated_draw_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(24.dp).rotate(rotation))
                        Column {
                            Text("حفل قرعة ${draw.competitionName}", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                            Text("${draw.formatLabel} • ${draw.countryRestrictionNote}", fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp).testTag("close_draw_btn")) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextPrimary)
                    }
                }

                // 4 Seeded Pots Strip
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    draw.pots.forEach { pot ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, CardStroke),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("وعاء ${pot.potNumber}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BroadcastCyan)
                                pot.clubs.forEach { c ->
                                    Text(c, fontSize = 10.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                // Revealed pairs + Bracket preview
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VoidNavy.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, CardStroke),
                        modifier = Modifier.weight(1.1f).fillMaxHeight(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("المواجهات المسحوبة (${draw.revealedPairs.size}/${draw.revealedPairs.size + draw.pendingPairs.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PitchEmerald)
                            AnimatedContent(
                                targetState = draw.revealedPairs.lastOrNull(),
                                transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                                label = "draw_reveal",
                            ) { last ->
                                if (last != null) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = PitchEmeraldDark.copy(alpha = 0.6f), border = BorderStroke(1.dp, PitchEmerald), modifier = Modifier.fillMaxWidth()) {
                                        Text("${last.first}   ×   ${last.second}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(10.dp))
                                    }
                                }
                            }
                            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(draw.revealedPairs) { pair ->
                                    Text("• ${pair.first} × ${pair.second}", fontSize = 12.sp, color = TextPrimary)
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VoidNavy.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, CardStroke),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("المسار الإقصائي (Bracket)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ChampionGold)
                            if (!draw.completed) {
                                Text("أكمل سحب المواجهات لإظهار المسار النهائي كاملاً.", fontSize = 11.sp, color = TextSecondary)
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(draw.bracketLines) { line ->
                                        Text(line, fontSize = 11.sp, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Controls
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { spinCount++; onRevealNext() },
                        enabled = !draw.completed,
                        colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = VoidNavy),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("draw_reveal_next_btn"),
                    ) { Text(if (draw.completed) "اكتملت القرعة" else "اسحب المواجهة التالية") }
                    OutlinedButton(
                        onClick = { spinCount++; onRevealAll() },
                        enabled = !draw.completed,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BroadcastCyan),
                        modifier = Modifier.height(48.dp).testTag("draw_reveal_all_btn"),
                    ) { Text("كشف الكل", color = BroadcastCyan) }
                }
            }
        }
    }
}
