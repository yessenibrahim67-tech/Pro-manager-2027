package com.example.ui.screens.match

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.MatchAtmosphereEngine
import com.example.data.model.LiveMatchSession
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurfDark
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarnAmber
import kotlin.math.roundToInt

/**
 * Compact pre-match atmosphere strip showing weather, pitch, referee, stadium attendance, derby badge & familiarity.
 */
@Composable
fun PreMatchAtmosphereStrip(
    session: LiveMatchSession,
    modifier: Modifier = Modifier,
) {
    val atm = session.atmosphere
    TacticalCard(
        borderColor = if (atm.isDerby) ChampionGold.copy(alpha = 0.75f) else CardStroke,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AtmosphereChip("${atm.weather.emoji} ${atm.weather.label}", BroadcastCyan, Modifier.weight(1f))
                AtmosphereChip("${atm.pitch.emoji} ${atm.pitch.label}", PitchEmerald, Modifier.weight(1f))
                AtmosphereChip("👨‍⚖️ ${atm.refereeName} (${atm.refereeStrictness.label})", WarnAmber, Modifier.weight(1.2f))
                AtmosphereChip(
                    text = "🏟️ ${atm.attendance}/${atm.capacity}" + if (atm.isDerby) " • ديربي" else "",
                    accent = if (atm.isDerby) ChampionGold else TextSecondary,
                    modifier = Modifier.weight(1.2f),
                )
            }
            if (atm.opponentReport.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(VoidNavy.copy(alpha = 0.7f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "تقرير المنافس: ${atm.opponentReport}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    StatPill(
                        text = "انسجام التكتيك ${(atm.tacticalFamiliarity * 100).roundToInt()}%",
                        accentColor = PitchEmerald,
                    )
                }
            }
        }
    }
}

@Composable
private fun AtmosphereChip(text: String, accent: Color, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Predicted XI comparison + Pre-match Team Talk selector + Pre-match Press Conference.
 */
@Composable
fun PreMatchPrepPanels(
    session: LiveMatchSession,
    onPreMatchTalk: (Int) -> Unit,
    onAnswerPrePress: (questionId: String, answerId: String) -> Unit,
) {
    val atm = session.atmosphere
    // Predicted Lineups
    if (atm.homePredictedLineup.isNotEmpty() || atm.awayPredictedLineup.isNotEmpty()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PredictedLineupCard(
                title = "تشكيلة ${session.homeTeamName} المتوقعة",
                players = atm.homePredictedLineup,
                accent = Color(session.homeColorHex),
                modifier = Modifier.weight(1f),
            )
            PredictedLineupCard(
                title = "تشكيلة ${session.awayTeamName} المتوقعة",
                players = atm.awayPredictedLineup,
                accent = Color(session.awayColorHex),
                modifier = Modifier.weight(1f),
            )
        }
    }

    // Pre-Match Team Talk
    TacticalCard(borderColor = PitchEmerald.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("خطاب ما قبل المباراة", style = MaterialTheme.typography.titleSmall, color = PitchEmerald)
                if (session.preMatchTalkApplied.isNotEmpty()) {
                    StatPill("تم: ${session.preMatchTalkApplied}", accentColor = ChampionGold)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MatchAtmosphereEngine.PRE_MATCH_TALK_OPTIONS.forEach { (idx, label, desc) ->
                    val chosen = session.preMatchTalkApplied == label
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (chosen) PitchEmerald.copy(alpha = 0.24f) else VoidNavy.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, if (chosen) PitchEmerald else CardStroke),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = session.preMatchTalkApplied.isEmpty()) { onPreMatchTalk(idx) }
                            .testTag("prematch_talk_$idx"),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        ) {
                            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (chosen) PitchEmerald else TextPrimary, maxLines = 1)
                            Text(desc, fontSize = 9.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    // Pre-Match Press Conference
    if (session.preMatchPressQuestions.isNotEmpty()) {
        TacticalCard(borderColor = BroadcastCyan.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("المؤتمر الصحفي قبل اللقاء", style = MaterialTheme.typography.titleSmall, color = BroadcastCyan)
                session.preMatchPressQuestions.forEach { pq ->
                    val chosen = pq.answers.firstOrNull { it.id == pq.chosenAnswerId }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(VoidNavy.copy(alpha = 0.72f))
                            .border(1.dp, CardStroke.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("${pq.journalist}: ${pq.question}", style = MaterialTheme.typography.bodySmall, color = Color.White, fontWeight = FontWeight.Bold)
                        if (chosen != null) {
                            Text(
                                text = "ردك: «${chosen.label}» — ${chosen.reaction} (معنويات +${chosen.moraleDelta}، ثقة +${chosen.trustDelta})",
                                style = MaterialTheme.typography.bodySmall,
                                color = PitchEmerald,
                            )
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pq.answers.forEach { ans ->
                                    OutlinedButton(
                                        onClick = { onAnswerPrePress(pq.id, ans.id) },
                                        border = BorderStroke(1.dp, CardStroke),
                                        shape = RoundedCornerShape(9.dp),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("pre_press_${pq.id}_${ans.id}"),
                                    ) {
                                        Text(ans.label, fontSize = 10.sp, color = TextPrimary, maxLines = 2, textAlign = TextAlign.Center)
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
private fun PredictedLineupCard(
    title: String,
    players: List<String>,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    TacticalCard(modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = players.joinToString(" • "),
                fontSize = 10.sp,
                lineHeight = 15.sp,
                color = TextPrimary,
            )
        }
    }
}

/**
 * Compact visual Heat Map & Pass Map mini-pitch rendered from live match analytics.
 */
@Composable
fun MiniHeatAndPassMapCard(
    session: LiveMatchSession,
    showPassMap: Boolean,
    onToggleMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grid = if (session.mySideIndex == 0) session.analytics.homeHeatGrid else session.analytics.awayHeatGrid
    val maxHeat = (grid.maxOrNull() ?: 1).coerceAtLeast(1)
    val myLinks = session.analytics.passLinks.filter { it.side == session.mySideIndex }
    val teamColor = Color(if (session.mySideIndex == 0) session.homeColorHex else session.awayColorHex)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(VoidNavy.copy(alpha = 0.78f))
            .border(1.dp, CardStroke, RoundedCornerShape(10.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (showPassMap) "خريطة التمريرات" else "الخريطة الحرارية",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = BroadcastCyan,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (!showPassMap) PitchEmerald.copy(alpha = 0.25f) else Color.Transparent,
                    border = BorderStroke(1.dp, if (!showPassMap) PitchEmerald else CardStroke),
                    modifier = Modifier.height(48.dp).clip(RoundedCornerShape(6.dp)).clickable { onToggleMode(false) },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text("حرارية", fontSize = 9.sp, color = if (!showPassMap) PitchEmerald else TextSecondary)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (showPassMap) BroadcastCyan.copy(alpha = 0.25f) else Color.Transparent,
                    border = BorderStroke(1.dp, if (showPassMap) BroadcastCyan else CardStroke),
                    modifier = Modifier.height(48.dp).clip(RoundedCornerShape(6.dp)).clickable { onToggleMode(true) },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text("تمريرات", fontSize = 9.sp, color = if (showPassMap) BroadcastCyan else TextSecondary)
                    }
                }
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(TurfDark),
        ) {
            val cols = 6
            val rows = 4
            val cw = size.width / cols
            val ch = size.height / rows
            if (!showPassMap) {
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val valCount = grid.getOrElse(r * cols + c) { 0 }
                        if (valCount > 0) {
                            val intensity = (valCount.toFloat() / maxHeat).coerceIn(0.12f, 1f)
                            val heatColor = when {
                                intensity >= 0.7f -> AlertCrimson
                                intensity >= 0.4f -> ChampionGold
                                else -> PitchEmerald
                            }
                            drawRect(
                                color = heatColor.copy(alpha = intensity * 0.65f),
                                topLeft = Offset(c * cw, r * ch),
                                size = Size(cw, ch),
                            )
                        }
                    }
                }
            } else {
                myLinks.forEach { link ->
                    val s = Offset(link.fromX * size.width, link.fromY * size.height)
                    val e = Offset(link.toX * size.width, link.toY * size.height)
                    drawLine(
                        color = BroadcastCyan.copy(alpha = (0.35f + link.count * 0.14f).coerceAtMost(0.95f)),
                        start = s,
                        end = e,
                        strokeWidth = (1.5f + link.count * 0.8f).coerceAtMost(5f).dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(color = teamColor, radius = 3.5.dp.toPx(), center = s)
                    drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = e)
                }
            }
            // Pitch outline
            drawRect(Color.White.copy(alpha = 0.4f), style = Stroke(width = 1.dp.toPx()))
            drawLine(Color.White.copy(alpha = 0.4f), Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), strokeWidth = 1.dp.toPx())
        }
        // Quick set-piece counters
        val an = session.analytics
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("VAR: ${an.varChecks} (${an.varOverturned} إلغاء)", fontSize = 9.sp, color = ChampionGold, fontFamily = ReadexProFontFamily)
            Text("تسلل: ${an.offsidesHome}-${an.offsidesAway}", fontSize = 9.sp, color = TextSecondary, fontFamily = ReadexProFontFamily)
            Text("جزاء: ${an.penaltiesHome}-${an.penaltiesAway}", fontSize = 9.sp, color = TextSecondary, fontFamily = ReadexProFontFamily)
        }
    }
}
