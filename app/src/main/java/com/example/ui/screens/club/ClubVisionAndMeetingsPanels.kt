package com.example.ui.screens.club

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Visibility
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
import com.example.data.engine.ClubVisionAndStaffEngine
import com.example.data.model.ClubVisionPillar
import com.example.data.model.GameState
import com.example.data.model.StaffMeetingRecommendation
import com.example.data.model.VisionPillarType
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

// ============================================================================
// #5 — CLUB VISION (رؤية النادي وفلسفة الإدارة)
// ============================================================================

@Composable
fun ClubVisionPane(
    game: GameState,
    onRequestVisionSupport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vision = remember(game.clubVision, game.season, game.round, game.money, game.tactics.mentality, game.myTeam.players) {
        ClubVisionAndStaffEngine.evaluateVision(game).clubVision ?: ClubVisionAndStaffEngine.ensureVision(game)
    }
    val alignColor = when {
        vision.overallAlignmentPct >= 75 -> PitchEmerald
        vision.overallAlignmentPct >= 55 -> ChampionGold
        else -> AlertCrimson
    }
    val alreadyRequested = vision.philosophyRequestSeason == game.season

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Hero Vision Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MidnightPitch.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, alignColor.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().testTag("club_vision_header"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(alignColor.copy(alpha = 0.16f))
                        .border(1.dp, alignColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = alignColor, modifier = Modifier.size(26.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "رؤية النادي: ${vision.philosophyName}",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = Color.White,
                    )
                    Text(
                        text = vision.philosophySummary,
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatPill("التوافق ${vision.overallAlignmentPct}%", accentColor = alignColor)
                        StatPill(
                            text = if (vision.boardPatienceBonus >= 0) "صبر الإدارة +${vision.boardPatienceBonus}" else "ضغط الإدارة ${vision.boardPatienceBonus}",
                            accentColor = if (vision.boardPatienceBonus >= 0) PitchEmerald else AlertCrimson,
                        )
                    }
                }
                Button(
                    onClick = onRequestVisionSupport,
                    enabled = !alreadyRequested,
                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("vision_request_support_btn"),
                ) {
                    Text(
                        text = if (alreadyRequested) "تمت المراجعة" else "مراجعة الرؤية",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }

        // 5-Year Roadmap & Board Feedback
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("الهدف الاستراتيجي (5 مواسم)", style = MaterialTheme.typography.titleSmall, color = ChampionGold, fontWeight = FontWeight.Bold)
                Text(vision.fiveYearGoal, fontSize = 12.sp, color = TextPrimary)
                if (vision.boardFeedback.isNotBlank()) {
                    Text("تقييم المجلس: ${vision.boardFeedback}", fontSize = 11.sp, color = BroadcastCyan)
                }
            }
        }

        // Pillars 2-column grid for landscape
        vision.pillars.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { pillar ->
                    VisionPillarCard(pillar = pillar, modifier = Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun VisionPillarCard(
    pillar: ClubVisionPillar,
    modifier: Modifier = Modifier,
) {
    val accent = when (pillar.type) {
        VisionPillarType.YOUTH_DEVELOPMENT -> BroadcastCyan
        VisionPillarType.ATTACKING_FOOTBALL -> PitchEmerald
        VisionPillarType.FINANCIAL_PROFIT -> ChampionGold
        VisionPillarType.COMPETITIVE_SUCCESS -> Color(0xFFB388FF)
    }
    val icon = when (pillar.type) {
        VisionPillarType.YOUTH_DEVELOPMENT -> Icons.Filled.School
        VisionPillarType.ATTACKING_FOOTBALL -> Icons.Filled.SportsSoccer
        VisionPillarType.FINANCIAL_PROFIT -> Icons.Filled.AccountBalance
        VisionPillarType.COMPETITIVE_SUCCESS -> Icons.Filled.EmojiEvents
    }
    val statusColor = if (pillar.isOnTrack) PitchEmerald else WarnAmber

    TacticalCard(
        borderColor = accent.copy(alpha = 0.45f),
        modifier = modifier.testTag("vision_pillar_${pillar.id}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Text(pillar.title, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                StatPill("أهمية ${pillar.importancePct}%", accentColor = accent)
            }
            Text(pillar.description, fontSize = 11.sp, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("الهدف: ${pillar.targetLabel}", fontSize = 10.sp, color = TextSecondary)
                Text("الحالي: ${pillar.currentLabel}", fontSize = 10.sp, color = statusColor, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { (pillar.progressPct / 100f).coerceIn(0f, 1f) },
                color = statusColor,
                trackColor = VoidNavy,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (pillar.isOnTrack) "على المسار الصحيح ✓" else "يحتاج تحسين", fontSize = 10.sp, color = statusColor, fontWeight = FontWeight.Bold)
                Text("${pillar.progressPct}%", fontFamily = ReadexProFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

// ============================================================================
// #6 — STAFF MEETINGS (اجتماعات الطاقم الفني)
// ============================================================================

@Composable
fun StaffMeetingsPane(
    game: GameState,
    onConveneMeeting: () -> Unit,
    onResolveRecommendation: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val meeting = remember(game.staffMeetings) {
        game.staffMeetings ?: ClubVisionAndStaffEngine.ensureMeeting(game)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header Bar
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MidnightPitch.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("staff_meeting_header"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BroadcastCyan.copy(alpha = 0.16f)),
                ) {
                    Icon(Icons.Filled.Groups, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(26.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "اجتماعات الطاقم الفني (اجتماع #${meeting.meetingNumber})",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = Color.White,
                    )
                    Text(
                        text = meeting.summaryNote.ifBlank { "راجع توصيات الطاقم واقبل أو ارفض كل قرار لتنفيذه مباشرة." },
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                    StatPill("توصيات معلقة: ${meeting.pendingCount}", accentColor = if (meeting.pendingCount > 0) ChampionGold else PitchEmerald)
                }
                Button(
                    onClick = onConveneMeeting,
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastCyan, contentColor = VoidNavy),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("convene_meeting_btn"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("اجتماع جديد", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        // Recommendations List
        meeting.recommendations.forEach { rec ->
            StaffRecommendationCard(
                rec = rec,
                onAccept = { onResolveRecommendation(rec.id, true) },
                onReject = { onResolveRecommendation(rec.id, false) },
            )
        }

        // History Section
        if (meeting.history.isNotEmpty()) {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("سجل قرارات الاجتماعات السابقة", style = MaterialTheme.typography.titleSmall, color = ChampionGold, fontWeight = FontWeight.Bold)
                    meeting.history.take(6).forEach { h ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${h.title} (${h.staffRole})", fontSize = 11.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(h.outcomeNote, fontSize = 10.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            StatPill(
                                text = if (h.accepted) "مقبولة" else "مرفوضة",
                                accentColor = if (h.accepted) PitchEmerald else AlertCrimson,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffRecommendationCard(
    rec: StaffMeetingRecommendation,
    onAccept: () -> Unit,
    onReject: () -> Unit,
) {
    val borderColor = when {
        rec.resolved && rec.accepted -> PitchEmerald.copy(alpha = 0.6f)
        rec.resolved && !rec.accepted -> AlertCrimson.copy(alpha = 0.45f)
        else -> CardStroke
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth().testTag("staff_rec_${rec.id}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    StatPill(rec.staffRole, accentColor = BroadcastCyan)
                    Text(rec.staffName, fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                StatPill(rec.impactLabel, accentColor = ChampionGold)
            }
            Text(rec.title, fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
            Text("السبب: ${rec.reason}", fontSize = 11.sp, color = TextSecondary)
            if (rec.resolved) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (rec.accepted) PitchEmeraldDark else VoidNavy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = (if (rec.accepted) "✓ " else "✕ ") + rec.resolutionNote,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (rec.accepted) PitchEmerald else TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("accept_rec_${rec.id}"),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("قبول وتنفيذ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onReject,
                        border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(0.7f).height(48.dp).testTag("reject_rec_${rec.id}"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("رفض", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
