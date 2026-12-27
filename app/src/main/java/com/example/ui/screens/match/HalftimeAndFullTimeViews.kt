package com.example.ui.screens.match

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.GameConstants
import com.example.data.engine.GameEngine
import com.example.data.model.LiveMatchSession
import com.example.ui.components.ClubCrestOrLogo
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.MidnightPitch
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDeep
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarnAmber
import kotlin.math.roundToInt

@Composable
fun HalftimeDressingRoomView(
    session: LiveMatchSession,
    onSubTired: () -> Unit,
    onMakeSub: (outPlayerId: String, inPlayerId: String) -> Unit,
    onChangeFormation: (Int) -> Unit,
    onChangeMentality: (Int) -> Unit,
    onChangePressing: (Int) -> Unit,
    onHalftimeTalk: (Int) -> Unit,
) {
    var showFreeSubDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Halftime Broadcast Header
        TacticalCard(
            borderColor = ChampionGold,
            borderWidth = 1.5.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MidnightPitch.copy(alpha = 0.94f))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClubCrestOrLogo(session.homeTeamId, session.homeColorHex, session.homeTeamName, session.homeLogoUrl, size = 38.dp)
                    Text(session.homeTeamName, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    StatPill(text = "استراحة الشوطين • تبديلات مجانية بدون نافذة", accentColor = ChampionGold)
                    Text(
                        text = "${session.homeGoals} - ${session.awayGoals}",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = Color.White,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(session.awayTeamName, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                    ClubCrestOrLogo(session.awayTeamId, session.awayColorHex, session.awayTeamName, session.awayLogoUrl, size = 38.dp)
                }
            }
        }

        // Main 2-column Dressing Room layout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Left: First-Half Stats & Squad Stamina/Ratings
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ملخص الشوط الأول", style = MaterialTheme.typography.titleSmall, color = BroadcastCyan)
                        MatchStatsComparisonCard(
                            stats = session.stats,
                            homeName = session.homeTeamName,
                            awayName = session.awayTeamName,
                            homeColor = Color(session.homeColorHex),
                            awayColor = Color(session.awayColorHex),
                        )
                        MomentumWaveBar(
                            timeline = session.momentumTimeline,
                            homeColor = Color(session.homeColorHex),
                            awayColor = Color(session.awayColorHex),
                        )
                    }
                }

                // Quick Tactics at Halftime
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("تعديل التكتيك قبل الشوط الثاني", style = MaterialTheme.typography.titleSmall, color = ChampionGold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GameConstants.FORMATIONS.forEachIndexed { idx, def ->
                                val active = session.liveFormationIndex == idx
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) PitchEmerald.copy(alpha = 0.24f) else VoidNavy,
                                    border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onChangeFormation(idx) },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(def.name, color = if (active) PitchEmerald else TextSecondary, fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(0 to "دفاعي جداً", 1 to "دفاعي", 2 to "متوازن", 3 to "هجومي", 4 to "كل الهجوم").forEach { (idx, lbl) ->
                                val active = session.liveMentalityIndex == idx
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) BroadcastCyan.copy(alpha = 0.24f) else VoidNavy,
                                    border = BorderStroke(1.dp, if (active) BroadcastCyan else CardStroke),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onChangeMentality(idx) },
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 2.dp)) {
                                        Text(lbl, fontSize = 9.sp, color = if (active) BroadcastCyan else TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(4 to "تراجع", 0 to "متوازن", 2 to "بعد الفقد", 3 to "ضغط عالي").forEach { (idx, lbl) ->
                                val active = session.livePressingIndex == idx
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) WarnAmber.copy(alpha = 0.24f) else VoidNavy,
                                    border = BorderStroke(1.dp, if (active) WarnAmber else CardStroke),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onChangePressing(idx) },
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 2.dp)) {
                                        Text(lbl, fontSize = 9.sp, color = if (active) WarnAmber else TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right: Squad Status + Free Halftime Subs + Team Talk Actions
            Column(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("حالة اللاعبين واللياقة", style = MaterialTheme.typography.titleSmall, color = PitchEmerald)
                            Text("تبديلات متبقية: ${session.subsRemaining}/5 (مجانية)", fontSize = 10.sp, color = ChampionGold, fontWeight = FontWeight.Bold)
                        }
                        val onPitch = session.myLivePlayers.filter { it.isOnPitch && !it.redCard }.sortedBy { it.slotIndex }
                        onPitch.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pair.forEach { p ->
                                    val stamColor = if (p.stamina >= 68f) PitchEmerald else if (p.stamina >= 48f) ChampionGold else AlertCrimson
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (p.injured) AlertCrimson.copy(alpha = 0.2f) else VoidNavy.copy(alpha = 0.72f))
                                            .padding(horizontal = 7.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${p.mood.emoji} ${GameEngine.shortName(p.name)}${if (p.injured) " 🚑" else ""}${if (p.yellowCards > 0) " 🟨" else ""}",
                                            fontSize = 10.sp,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "${p.stamina.roundToInt()}% • ${String.format("%.1f", p.rating)}",
                                            fontSize = 9.sp,
                                            fontFamily = ReadexProFontFamily,
                                            color = stamColor,
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }

                        if (session.halftimeSubNote.isNotEmpty()) {
                            StatPill(text = session.halftimeSubNote, accentColor = PitchEmerald)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onSubTired,
                                enabled = !session.halftimeSubUsed && session.subsUsed < session.maxSubs,
                                border = BorderStroke(1.dp, if (session.halftimeSubUsed) CardStroke else BroadcastCyan),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("halftime_sub_button"),
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (session.halftimeSubUsed) "تم تبديل المُنهَك" else "بدّل الأكثر تعباً", fontSize = 11.sp, maxLines = 1)
                            }
                            Button(
                                onClick = { showFreeSubDialog = true },
                                enabled = session.subsUsed < session.maxSubs,
                                colors = ButtonDefaults.buttonColors(containerColor = CardSurface, contentColor = PitchEmerald),
                                border = BorderStroke(1.dp, PitchEmerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تبديل يدوي مجاني", fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }

                // Team Talk Panel — starts 2nd half immediately with personality-driven reactions!
                TacticalCard(borderColor = PitchEmerald.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("خطاب غرفة الملابس (وبدء الشوط الثاني)", style = MaterialTheme.typography.titleSmall, color = PitchEmerald)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onHalftimeTalk(0) },
                                colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("halftime_attack_button"),
                            ) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("اضغطوا وهاجموا", fontSize = 11.sp, maxLines = 1)
                            }
                            Button(
                                onClick = { onHalftimeTalk(1) },
                                colors = ButtonDefaults.buttonColors(containerColor = BroadcastCyan, contentColor = VoidNavy),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("halftime_defend_button"),
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("اقفلوا ورا", fontSize = 11.sp, maxLines = 1)
                            }
                            Button(
                                onClick = { onHalftimeTalk(2) },
                                colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("halftime_continue_button"),
                            ) {
                                Icon(Icons.Default.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("كملوا كده", fontSize = 11.sp, maxLines = 1)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onHalftimeTalk(3) },
                                border = BorderStroke(1.dp, ChampionGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampionGold),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("شجّعهم وارفع المعنويات", fontSize = 11.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onHalftimeTalk(4) },
                                border = BorderStroke(1.dp, WarnAmber),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = WarnAmber),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("حزم ومطالبة بالمزيد", fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFreeSubDialog) {
        LiveSubstitutionDialog(
            session = session,
            onMakeSub = onMakeSub,
            onDismiss = { showFreeSubDialog = false },
        )
    }
}

@Composable
fun FullTimeReportView(
    session: LiveMatchSession,
    onAnswerPress: (questionId: String, answerId: String) -> Unit,
    onFinishHome: () -> Unit,
    onFinishTable: () -> Unit,
) {
    val myGoals = if (session.mySideIndex == 0) session.homeGoals else session.awayGoals
    val oppGoals = if (session.mySideIndex == 0) session.awayGoals else session.homeGoals
    val resultColor = when {
        myGoals > oppGoals -> PitchEmerald
        myGoals == oppGoals -> ChampionGold
        else -> AlertCrimson
    }
    val resultLabel = when {
        myGoals > oppGoals -> "فوز مستحق!"
        myGoals == oppGoals -> "تعادل"
        else -> "خسارة"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Final Score Banner
        TacticalCard(
            borderColor = resultColor,
            borderWidth = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MidnightPitch.copy(alpha = 0.94f))
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    StatPill(text = "صافرة النهاية • $resultLabel", accentColor = resultColor)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${session.homeTeamName}  ${session.homeGoals} - ${session.awayGoals}  ${session.awayTeamName}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill(
                        text = "المعنويات ${if (session.moraleDelta >= 0) "+${session.moraleDelta}" else "${session.moraleDelta}"}",
                        accentColor = if (session.moraleDelta >= 0) PitchEmerald else AlertCrimson,
                    )
                    StatPill(
                        text = "الثقة ${if (session.trustDelta >= 0) "+${session.trustDelta}" else "${session.trustDelta}"}",
                        accentColor = if (session.trustDelta >= 0) BroadcastCyan else AlertCrimson,
                    )
                    StatPill(text = "+${session.matchRewardMoney} م", accentColor = ChampionGold)
                }
            }
        }

        if (session.boardReviewNote.isNotEmpty()) {
            TacticalCard(
                borderColor = ChampionGold.copy(alpha = 0.7f),
                containerColor = ChampionGold.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "🏢 مجلس الإدارة: ${session.boardReviewNote}",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampionGold,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        // Main Report Row: Stats + Momentum + Ratings vs Other Results + Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1.25f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Full-time stats & momentum
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("إحصائيات المباراة الكاملة", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan)
                        MatchStatsComparisonCard(
                            stats = session.stats,
                            homeName = session.homeTeamName,
                            awayName = session.awayTeamName,
                            homeColor = Color(session.homeColorHex),
                            awayColor = Color(session.awayColorHex),
                        )
                        MomentumWaveBar(
                            timeline = session.momentumTimeline,
                            homeColor = Color(session.homeColorHex),
                            awayColor = Color(session.awayColorHex),
                        )
                        var postShowPass by remember { mutableStateOf(false) }
                        MiniHeatAndPassMapCard(
                            session = session,
                            showPassMap = postShowPass,
                            onToggleMode = { postShowPass = it },
                        )
                    }
                }

                if (session.postMatchAnalysis.isNotEmpty() || session.fanReactionText.isNotEmpty()) {
                    TacticalCard(borderColor = PitchEmerald.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("تحليل النتيجة: لماذا ${if (myGoals > oppGoals) "فزنا" else if (myGoals == oppGoals) "تعادلنا" else "خسرنا"}؟", style = MaterialTheme.typography.titleSmall, color = PitchEmerald)
                            session.postMatchAnalysis.forEach { bullet ->
                                Text("• $bullet", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            if (session.fanReactionText.isNotEmpty()) {
                                Text(
                                    text = "📣 رد فعل الجماهير: ${session.fanReactionText}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampionGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }

                session.manOfMatch?.let { motm ->
                    TacticalCard(
                        borderColor = ChampionGold,
                        containerColor = ChampionGold.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = ChampionGold)
                                Column {
                                    Text("رجل الماتش", style = MaterialTheme.typography.bodySmall, color = ChampionGold)
                                    Text(motm.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                }
                            }
                            StatPill(text = String.format("%.1f", motm.rating), accentColor = ChampionGold)
                        }
                    }
                }

                // Detailed Ratings Grid (starters + subs + cards + injuries + stamina)
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("تقييمات فريقك (${session.ratings.size} لاعب شاركوا)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        session.ratings.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { r ->
                                    val badges = buildString {
                                        if (r.goalsScored > 0) append(" ⚽${r.goalsScored}")
                                        if (r.yellowCards > 0) append(" 🟨")
                                        if (r.redCard) append(" 🟥")
                                        if (r.injured) append(" 🚑")
                                        if (r.isSub) append(" ↑")
                                    }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(VoidNavy.copy(alpha = 0.7f))
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${GameEngine.shortName(r.name)}$badges",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${r.minutesPlayed}' • لياقة ${r.finalStamina}%",
                                                fontSize = 9.sp,
                                                color = TextSecondary,
                                            )
                                        }
                                        Text(
                                            text = String.format("%.1f", r.rating),
                                            fontFamily = ReadexProFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (r.rating >= 7.5f) PitchEmerald else if (r.rating >= 6.4f) ChampionGold else AlertCrimson,
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(0.85f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("باقي نتايج الجولة", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan)
                        session.otherResults.forEach { res ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(VoidNavy.copy(alpha = 0.7f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(res.homeName, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f), maxLines = 1)
                                Text(
                                    text = "${res.homeGoals} - ${res.awayGoals}",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = ChampionGold,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                )
                                Text(res.awayName, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f), maxLines = 1, textAlign = TextAlign.End)
                            }
                        }
                        if (session.otherRoundHighlights.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ChampionGold.copy(alpha = 0.1f))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text("أبرز أحداث الجولة", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ChampionGold)
                                session.otherRoundHighlights.forEach { note ->
                                    Text("• $note", fontSize = 10.sp, color = TextPrimary)
                                }
                            }
                        }
                    }
                }

                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("دخل التذاكر", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("+${String.format("%.1f", session.gateIncome)} م", color = PitchEmerald, fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("المرتبات", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("-${String.format("%.1f", session.wagesPaid)} م", color = WarnAmber, fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Button(
                    onClick = onFinishHome,
                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("match_done_home_button"),
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("متابعة للرئيسية", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onFinishTable,
                    border = BorderStroke(1.dp, ChampionGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampionGold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("match_done_table_button"),
                ) {
                    Icon(Icons.Default.Leaderboard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("شوف جدول الترتيب", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Post-Match Press Conference
        if (session.pressQuestions.isNotEmpty()) {
            TacticalCard(borderColor = BroadcastCyan.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = BroadcastCyan)
                        Text("المؤتمر الصحفي بعد المباراة", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan)
                    }
                    session.pressQuestions.forEach { pq ->
                        val chosen = pq.answers.firstOrNull { it.id == pq.chosenAnswerId }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(VoidNavy.copy(alpha = 0.72f))
                                .border(1.dp, CardStroke.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(pq.journalist, style = MaterialTheme.typography.labelSmall, color = ChampionGold)
                            Text(pq.question, style = MaterialTheme.typography.titleSmall, color = Color.White)
                            if (chosen != null) {
                                Text(
                                    text = "تصريحك: \"${chosen.label}\" — ${chosen.reaction}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PitchEmerald,
                                )
                            } else {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pq.answers.forEach { ans ->
                                        OutlinedButton(
                                            onClick = { onAnswerPress(pq.id, ans.id) },
                                            border = BorderStroke(1.dp, CardStroke),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("press_ans_${pq.id}_${ans.id}"),
                                        ) {
                                            Text(ans.label, fontSize = 11.sp, color = TextPrimary, maxLines = 2, textAlign = TextAlign.Center)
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
}
