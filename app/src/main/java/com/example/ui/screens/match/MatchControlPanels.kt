package com.example.ui.screens.match

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.engine.GameConstants
import com.example.data.engine.GameEngine
import com.example.data.model.IndividualTalkType
import com.example.data.model.LiveMatchSession
import com.example.data.model.LiveMatchStats
import com.example.data.model.LivePlayerState
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventKind
import com.example.data.model.MatchPhase
import com.example.data.model.PlayerMood
import com.example.data.model.TouchlineShoutType
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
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
fun TouchlineShoutsBar(
    session: LiveMatchSession,
    onShout: (TouchlineShoutType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cooldownLeft = (session.shoutCooldownUntil - session.currentMinute).coerceAtLeast(0)
    val enabled = cooldownLeft == 0 || session.phase == MatchPhase.HALFTIME

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(end = 2.dp),
            ) {
                Icon(Icons.Default.Campaign, contentDescription = "صرخات الخط", tint = ChampionGold, modifier = Modifier.size(16.dp))
                Text(
                    text = if (enabled) "صرخات الخط" else "انتظر $cooldownLeft د",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) ChampionGold else TextSecondary,
                    maxLines = 1,
                )
            }

            TouchlineShoutType.entries.forEach { shout ->
                val accent = when (shout) {
                    TouchlineShoutType.DEMAND_MORE, TouchlineShoutType.FIRE_UP -> AlertCrimson
                    TouchlineShoutType.PRAISE -> ChampionGold
                    TouchlineShoutType.ENCOURAGE -> PitchEmerald
                    TouchlineShoutType.FOCUS, TouchlineShoutType.CALM_DOWN -> BroadcastCyan
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (enabled) accent.copy(alpha = 0.14f) else CardSurface.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.65f) else CardStroke),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = enabled) { onShout(shout) }
                        .testTag("shout_${shout.name.lowercase()}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp),
                    ) {
                        Text(shout.emoji, fontSize = 13.sp)
                        Text(
                            text = shout.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (enabled) TextPrimary else TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        val lastShout = session.lastShoutSummary
        AnimatedVisibility(visible = lastShout != null && (session.currentMinute - lastShout.minute) <= 6) {
            lastShout?.let { summary ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(VoidNavy.copy(alpha = 0.85f))
                        .border(1.dp, PitchEmerald.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = summary.message,
                        fontSize = 10.sp,
                        color = PitchEmerald,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "د ${summary.minute}'",
                        fontSize = 10.sp,
                        color = TextSecondary,
                        fontFamily = ReadexProFontFamily,
                    )
                }
            }
        }
    }
}

@Composable
fun MatchDugoutConsole(
    session: LiveMatchSession,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onOpenSubDialog: () -> Unit,
    onChangeFormation: (Int) -> Unit,
    onChangeMentality: (Int) -> Unit,
    onChangePressing: (Int) -> Unit,
    onIndividualTalk: (String, IndividualTalkType) -> Unit,
    onChangeTempo: (Int) -> Unit = {},
    onChangeWidth: (Int) -> Unit = {},
    onToggleTimeWasting: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    TacticalCard(
        containerColor = MidnightPitch.copy(alpha = 0.94f),
        borderColor = CardStroke,
        modifier = modifier.fillMaxHeight(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact 4-tab bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VoidNavy.copy(alpha = 0.85f))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ConsoleTabButton(
                    label = "التعليق",
                    icon = Icons.Default.ChatBubbleOutline,
                    selected = selectedTab == 0,
                    badge = if (session.feed.isNotEmpty()) "${session.feed.size}" else null,
                    onClick = { onSelectTab(0) },
                    modifier = Modifier.weight(1f),
                )
                ConsoleTabButton(
                    label = "اللاعبون",
                    icon = Icons.Default.Groups,
                    selected = selectedTab == 1,
                    badge = if (session.injuryAlertPlayerId != null) "!" else null,
                    badgeAlert = session.injuryAlertPlayerId != null,
                    onClick = { onSelectTab(1) },
                    modifier = Modifier.weight(1f),
                )
                ConsoleTabButton(
                    label = "التكتيك",
                    icon = Icons.Default.Tune,
                    selected = selectedTab == 2,
                    badge = "${session.subsRemaining}",
                    onClick = { onSelectTab(2) },
                    modifier = Modifier.weight(1f),
                )
                ConsoleTabButton(
                    label = "إحصاء",
                    icon = Icons.Default.BarChart,
                    selected = selectedTab == 3,
                    onClick = { onSelectTab(3) },
                    modifier = Modifier.weight(1f),
                )
            }

            // Tab body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                when (selectedTab) {
                    0 -> CommentaryTabContent(session)
                    1 -> LivePlayersTalkTabContent(session, onIndividualTalk)
                    2 -> LiveTacticsTabContent(
                        session = session,
                        onOpenSubDialog = onOpenSubDialog,
                        onChangeFormation = onChangeFormation,
                        onChangeMentality = onChangeMentality,
                        onChangePressing = onChangePressing,
                        onChangeTempo = onChangeTempo,
                        onChangeWidth = onChangeWidth,
                        onToggleTimeWasting = onToggleTimeWasting,
                    )
                    else -> LiveStatsTabContent(session)
                }
            }
        }
    }
}

@Composable
private fun ConsoleTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    badgeAlert: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) PitchEmeraldDeep.copy(alpha = 0.28f) else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) PitchEmerald else Color.Transparent),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(icon, contentDescription = label, tint = if (selected) PitchEmerald else TextSecondary, modifier = Modifier.size(14.dp))
                if (badge != null) {
                    Text(
                        text = badge,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (badgeAlert) AlertCrimson else ChampionGold,
                        fontFamily = ReadexProFontFamily,
                    )
                }
            }
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) Color.White else TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CommentaryTabContent(session: LiveMatchSession) {
    if (session.feed.isEmpty()) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = "صافرة البداية... بانتظار أول هجمة خطيرة",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        items(session.feed) { event ->
            EnhancedMatchEventRow(event = event, isMySide = event.sideIndex == session.mySideIndex)
        }
    }
}

@Composable
fun EnhancedMatchEventRow(event: MatchEvent, isMySide: Boolean) {
    val (accent, badge) = when (event.kind) {
        MatchEventKind.GOAL -> ChampionGold to "⚽"
        MatchEventKind.SAVE -> BroadcastCyan to "🧤"
        MatchEventKind.WOODWORK -> WarnAmber to "💥"
        MatchEventKind.MISS -> TextSecondary to "😱"
        MatchEventKind.YELLOW_CARD -> ChampionGold to "🟨"
        MatchEventKind.RED_CARD -> AlertCrimson to "🟥"
        MatchEventKind.INJURY -> AlertCrimson to "🚑"
        MatchEventKind.SUB -> PitchEmerald to "🔄"
        MatchEventKind.TACTIC -> BroadcastCyan to "🧠"
        MatchEventKind.SHOUT -> ChampionGold to "📢"
        MatchEventKind.TALK -> PitchEmerald to "🗣️"
        MatchEventKind.CORNER -> BroadcastCyan to "🚩"
        MatchEventKind.FREE_KICK -> BroadcastCyan to "🎯"
        MatchEventKind.PENALTY -> ChampionGold to "🥅"
        MatchEventKind.THROW_IN -> PitchEmerald to "↩️"
        MatchEventKind.OFFSIDE -> WarnAmber to "🚩"
        MatchEventKind.VAR -> BroadcastCyan to "📺"
        MatchEventKind.DEFLECTION -> WarnAmber to "🛡️"
        MatchEventKind.FOUL -> WarnAmber to "⚠️"
        MatchEventKind.HALFTIME -> ChampionGold to "⏸️"
        MatchEventKind.FULL_TIME -> PitchEmerald to "🏁"
        MatchEventKind.BUILD_UP -> CardStroke to "▸"
    }
    val isMajor = event.kind in listOf(MatchEventKind.GOAL, MatchEventKind.PENALTY, MatchEventKind.VAR, MatchEventKind.RED_CARD, MatchEventKind.INJURY)
    val minLabel = if (event.stoppageMinute > 0) "${event.minute}+${event.stoppageMinute}'" else "${event.minute}'"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                when (event.kind) {
                    MatchEventKind.GOAL -> PitchEmerald.copy(alpha = 0.16f)
                    MatchEventKind.RED_CARD, MatchEventKind.INJURY -> AlertCrimson.copy(alpha = 0.14f)
                    else -> CardSurface.copy(alpha = 0.85f)
                }
            )
            .border(
                width = if (isMajor) 1.dp else 0.dp,
                color = if (isMajor) accent.copy(alpha = 0.8f) else Color.Transparent,
                shape = RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = minLabel,
            fontFamily = ReadexProFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = accent,
            modifier = Modifier.width(34.dp),
        )
        Text(badge, fontSize = 13.sp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.commentary,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = if (isMajor) FontWeight.Bold else FontWeight.Normal,
                color = if (isMajor) Color.White else if (isMySide) TextPrimary else TextSecondary,
            )
            if (event.xg > 0.0 || event.badgeNote.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (event.xg > 0.0) {
                        Text(
                            text = "xG ${String.format("%.2f", event.xg)}",
                            fontSize = 9.sp,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = ChampionGold,
                        )
                    }
                    if (event.badgeNote.isNotEmpty()) {
                        Text(
                            text = event.badgeNote,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LivePlayersTalkTabContent(
    session: LiveMatchSession,
    onIndividualTalk: (String, IndividualTalkType) -> Unit,
) {
    var expandedPlayerId by remember { mutableStateOf<String?>(null) }
    val onPitch = session.myLivePlayers.filter { it.isOnPitch && !it.redCard }.sortedBy { it.slotIndex }
    val gone = session.myLivePlayers.filter { it.redCard || it.subbedOutAt >= 0 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        item {
            Text(
                text = "اضغط على أي لاعب لحديث فردي مباشر",
                fontSize = 10.sp,
                color = TextSecondary,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
        items(onPitch, key = { it.playerId }) { p ->
            val expanded = expandedPlayerId == p.playerId
            val cooldownLeft = (p.talkCooldownUntil - session.currentMinute).coerceAtLeast(0)
            val canTalk = cooldownLeft == 0 || session.phase == MatchPhase.HALFTIME

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (p.injured) AlertCrimson.copy(alpha = 0.16f) else if (expanded) CardSurfaceElevated else CardSurface.copy(alpha = 0.85f))
                    .border(
                        width = 1.dp,
                        color = when {
                            p.injured -> AlertCrimson
                            expanded -> PitchEmerald
                            else -> CardStroke.copy(alpha = 0.65f)
                        },
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable { expandedPlayerId = if (expanded) null else p.playerId }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = p.posCode,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = BroadcastCyan,
                        modifier = Modifier.width(26.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = GameEngine.shortName(p.name),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (p.goals > 0) Text("⚽${p.goals}", fontSize = 9.sp)
                            if (p.yellowCards > 0) Text("🟨", fontSize = 9.sp)
                            if (p.injured) Text("🚑", fontSize = 9.sp)
                        }
                        // Stamina bar
                        val stamColor = when {
                            p.stamina >= 70f -> PitchEmerald
                            p.stamina >= 48f -> ChampionGold
                            else -> AlertCrimson
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(VoidNavy)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((p.stamina / 100f).coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .background(stamColor)
                                )
                            }
                            Text("${p.stamina.roundToInt()}%", fontSize = 9.sp, color = stamColor, fontFamily = ReadexProFontFamily)
                            Text(p.mood.emoji, fontSize = 10.sp)
                        }
                    }
                    // Live rating pill
                    val rColor = when {
                        p.rating >= 7.5f -> PitchEmerald
                        p.rating >= 6.5f -> ChampionGold
                        else -> AlertCrimson
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(rColor.copy(alpha = 0.2f))
                            .border(1.dp, rColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = String.format("%.1f", p.rating),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ReadexProFontFamily,
                            color = rColor,
                        )
                    }
                }

                AnimatedVisibility(visible = expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "الشخصية: ${p.trait}  •  الحالة: ${p.mood.label}" +
                                if (!canTalk) "  •  متاح بعد $cooldownLeft د" else "",
                            fontSize = 9.sp,
                            color = TextSecondary,
                        )
                        if (p.lastReactionText.isNotEmpty()) {
                            Text(
                                text = p.lastReactionText,
                                fontSize = 10.sp,
                                color = moodAccent(p.mood),
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            IndividualTalkType.entries.forEach { talk ->
                                val tColor = when (talk) {
                                    IndividualTalkType.PRAISE -> ChampionGold
                                    IndividualTalkType.ENCOURAGE -> PitchEmerald
                                    IndividualTalkType.DEMAND_MORE -> AlertCrimson
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (canTalk) tColor.copy(alpha = 0.16f) else VoidNavy.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, if (canTalk) tColor else CardStroke),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = canTalk) { onIndividualTalk(p.playerId, talk) }
                                        .testTag("talk_${talk.name.lowercase()}_${p.slotIndex}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 3.dp)) {
                                        Text(
                                            text = "${talk.emoji} ${talk.label}",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (canTalk) tColor else TextSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (gone.isNotEmpty()) {
            item {
                Text("خارج الملعب (مستبدل/مطرود)", fontSize = 9.sp, color = TextSecondary, modifier = Modifier.padding(top = 4.dp))
            }
            items(gone, key = { "out_${it.playerId}" }) { p ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(VoidNavy.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${GameEngine.shortName(p.name)} ${if (p.redCard) "🟥" else "↓ ${p.subbedOutAt}'"}",
                        fontSize = 10.sp,
                        color = if (p.redCard) AlertCrimson else TextSecondary,
                    )
                    Text(String.format("%.1f", p.rating), fontSize = 10.sp, color = TextSecondary, fontFamily = ReadexProFontFamily)
                }
            }
        }
    }
}

private fun moodAccent(mood: PlayerMood): Color = when (mood) {
    PlayerMood.INSPIRED, PlayerMood.HAPPY -> PitchEmerald
    PlayerMood.FOCUSED -> BroadcastCyan
    PlayerMood.NEUTRAL -> TextSecondary
    PlayerMood.NERVOUS -> WarnAmber
    PlayerMood.FRUSTRATED -> AlertCrimson
}

@Composable
private fun LiveTacticsTabContent(
    session: LiveMatchSession,
    onOpenSubDialog: () -> Unit,
    onChangeFormation: (Int) -> Unit,
    onChangeMentality: (Int) -> Unit,
    onChangePressing: (Int) -> Unit,
    onChangeTempo: (Int) -> Unit,
    onChangeWidth: (Int) -> Unit,
    onToggleTimeWasting: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Substitutions Windows Card (5 subs in 3 windows, halftime free)
        val canSub = session.canOpenSubWindow
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (canSub) PitchEmeraldDeep.copy(alpha = 0.25f) else VoidNavy.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, if (session.injuryAlertPlayerId != null) AlertCrimson else if (canSub) PitchEmerald else CardStroke),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = canSub, onClick = onOpenSubDialog)
                .testTag("match_live_sub_button"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = if (canSub) PitchEmerald else TextSecondary, modifier = Modifier.size(18.dp))
                    Column {
                        Text(
                            text = if (session.injuryAlertPlayerId != null) "تبديل طارئ للإصابة!" else "إجراء تبديل مباشر",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canSub) Color.White else TextSecondary,
                        )
                        Text(
                            text = "متبقي ${session.subsRemaining}/5 • النوافذ ${session.subWindowsRemaining}/3",
                            fontSize = 9.sp,
                            color = if (session.windowOpenThisPause) ChampionGold else TextSecondary,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(session.maxSubWindows) { idx ->
                        val used = idx < session.subWindowsUsed
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (used) AlertCrimson.copy(alpha = 0.7f) else PitchEmerald)
                        )
                    }
                }
            }
        }

        // Formation Switcher
        Text("الخطة والتشكيل", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ChampionGold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            GameConstants.FORMATIONS.forEachIndexed { idx, def ->
                val active = session.liveFormationIndex == idx
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) PitchEmerald.copy(alpha = 0.24f) else VoidNavy.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onChangeFormation(idx) }
                        .testTag("live_formation_$idx"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = def.name,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (active) PitchEmerald else TextSecondary,
                        )
                    }
                }
            }
        }

        // Mentality Switcher (preserves testTag live_mentality_0..4)
        Text("العقلية الهجومية / الدفاعية", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ChampionGold)
        val mentLabels = listOf(0 to "دفاعي جداً", 1 to "دفاعي", 2 to "متوازن", 3 to "هجومي", 4 to "هجومي جداً")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            mentLabels.take(3).forEach { (idx, label) ->
                TacticPillButton(
                    label = label,
                    active = session.liveMentalityIndex == idx,
                    accent = if (idx == 2) PitchEmerald else BroadcastCyan,
                    onClick = { onChangeMentality(idx) },
                    modifier = Modifier.weight(1f).testTag("live_mentality_$idx"),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            mentLabels.drop(3).forEach { (idx, label) ->
                TacticPillButton(
                    label = label,
                    active = session.liveMentalityIndex == idx,
                    accent = if (idx == 3) WarnAmber else AlertCrimson,
                    onClick = { onChangeMentality(idx) },
                    modifier = Modifier.weight(1f).testTag("live_mentality_$idx"),
                )
            }
        }

        // Pressing Style Switcher (DEF_STYLES)
        Text("أسلوب الضغط (يؤثر على اللياقة)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ChampionGold)
        val pressOpts = listOf(
            4 to "تراجع",
            0 to "متوازن",
            1 to "لمسة ثقيلة",
            2 to "بعد الفقد",
            3 to "ضغط مستمر",
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            pressOpts.take(3).forEach { (idx, label) ->
                TacticPillButton(
                    label = label,
                    active = session.livePressingIndex == idx,
                    accent = BroadcastCyan,
                    onClick = { onChangePressing(idx) },
                    modifier = Modifier.weight(1f).testTag("live_pressing_$idx"),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            pressOpts.drop(3).forEach { (idx, label) ->
                TacticPillButton(
                    label = label,
                    active = session.livePressingIndex == idx,
                    accent = if (idx == 3) AlertCrimson else WarnAmber,
                    onClick = { onChangePressing(idx) },
                    modifier = Modifier.weight(1f).testTag("live_pressing_$idx"),
                )
            }
        }

        // Tempo Switcher
        Text("إيقاع اللعب", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ChampionGold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            com.example.data.engine.MatchAtmosphereEngine.TEMPO_LABELS.forEachIndexed { idx, label ->
                TacticPillButton(
                    label = label,
                    active = session.liveTempoIndex == idx,
                    accent = BroadcastCyan,
                    onClick = { onChangeTempo(idx) },
                    modifier = Modifier.weight(1f).testTag("live_tempo_$idx"),
                )
            }
        }

        // Width Switcher & Time Wasting Toggle
        Text("عرض الملعب وإضاعة الوقت", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ChampionGold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            com.example.data.engine.MatchAtmosphereEngine.WIDTH_LABELS.forEachIndexed { idx, label ->
                TacticPillButton(
                    label = label,
                    active = session.liveWidthIndex == idx,
                    accent = PitchEmerald,
                    onClick = { onChangeWidth(idx) },
                    modifier = Modifier.weight(1f).testTag("live_width_$idx"),
                )
            }
        }
        TacticPillButton(
            label = if (session.liveTimeWasting) "⏱️ إضاعة الوقت: مفعّل" else "⏱️ إضاعة الوقت: متوقف",
            active = session.liveTimeWasting,
            accent = WarnAmber,
            onClick = onToggleTimeWasting,
            modifier = Modifier.fillMaxWidth().testTag("live_time_wasting_toggle"),
        )
    }
}

@Composable
private fun TacticPillButton(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (active) accent.copy(alpha = 0.24f) else VoidNavy.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, if (active) accent else CardStroke),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = if (active) accent else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LiveStatsTabContent(session: LiveMatchSession) {
    var showPassMap by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MatchStatsComparisonCard(
            stats = session.stats,
            homeName = session.homeTeamName,
            awayName = session.awayTeamName,
            homeColor = Color(session.homeColorHex),
            awayColor = Color(session.awayColorHex),
        )
        MiniHeatAndPassMapCard(
            session = session,
            showPassMap = showPassMap,
            onToggleMode = { showPassMap = it },
        )
    }
}

@Composable
fun MatchStatsComparisonCard(
    stats: LiveMatchStats,
    homeName: String,
    awayName: String,
    homeColor: Color,
    awayColor: Color,
    modifier: Modifier = Modifier,
) {
    val homePoss = stats.homePossessionPct
    val awayPoss = 100 - homePoss
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(GameEngine.shortName(homeName), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = homeColor)
            Text("الإحصائيات", fontSize = 10.sp, color = TextSecondary)
            Text(GameEngine.shortName(awayName), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = awayColor)
        }
        StatCompareBar("الاستحواذ", "$homePoss%", "$awayPoss%", homePoss.toFloat(), awayPoss.toFloat(), homeColor, awayColor)
        StatCompareBar("الأهداف المتوقعة xG", String.format("%.2f", stats.homeXg), String.format("%.2f", stats.awayXg), stats.homeXg.toFloat(), stats.awayXg.toFloat(), homeColor, awayColor)
        StatCompareBar("التسديدات", "${stats.homeShots}", "${stats.awayShots}", stats.homeShots.toFloat(), stats.awayShots.toFloat(), homeColor, awayColor)
        StatCompareBar("على المرمى", "${stats.homeOnTarget}", "${stats.awayOnTarget}", stats.homeOnTarget.toFloat(), stats.awayOnTarget.toFloat(), homeColor, awayColor)
        StatCompareBar("فرص كبيرة", "${stats.homeBigChances}", "${stats.awayBigChances}", stats.homeBigChances.toFloat(), stats.awayBigChances.toFloat(), homeColor, awayColor)
        StatCompareBar("الركنيات", "${stats.homeCorners}", "${stats.awayCorners}", stats.homeCorners.toFloat(), stats.awayCorners.toFloat(), homeColor, awayColor)
        StatCompareBar("الأخطاء", "${stats.homeFouls}", "${stats.awayFouls}", stats.homeFouls.toFloat(), stats.awayFouls.toFloat(), homeColor, awayColor)
        StatCompareBar("بطاقات صفراء", "${stats.homeYellows}", "${stats.awayYellows}", stats.homeYellows.toFloat(), stats.awayYellows.toFloat(), ChampionGold, ChampionGold)
        if (stats.homeReds > 0 || stats.awayReds > 0) {
            StatCompareBar("بطاقات حمراء", "${stats.homeReds}", "${stats.awayReds}", stats.homeReds.toFloat(), stats.awayReds.toFloat(), AlertCrimson, AlertCrimson)
        }
    }
}

@Composable
private fun StatCompareBar(
    label: String,
    homeText: String,
    awayText: String,
    homeVal: Float,
    awayVal: Float,
    homeColor: Color,
    awayColor: Color,
) {
    val total = (homeVal + awayVal).coerceAtLeast(0.01f)
    val homeFrac = if (homeVal + awayVal == 0f) 0.5f else (homeVal / total).coerceIn(0.05f, 0.95f)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(homeText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary, fontFamily = ReadexProFontFamily)
            Text(label, fontSize = 10.sp, color = TextSecondary)
            Text(awayText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary, fontFamily = ReadexProFontFamily)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(VoidNavy),
        ) {
            Box(modifier = Modifier.weight(homeFrac).fillMaxHeight().background(homeColor))
            Box(modifier = Modifier.width(2.dp).fillMaxHeight().background(MidnightPitch))
            Box(modifier = Modifier.weight(1f - homeFrac).fillMaxHeight().background(awayColor))
        }
    }
}

@Composable
fun LiveSubstitutionDialog(
    session: LiveMatchSession,
    onMakeSub: (outPlayerId: String, inPlayerId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val onPitch = session.myLivePlayers.filter { it.isOnPitch && !it.redCard }.sortedBy { it.slotIndex }
    val bench = session.myLivePlayers.filter { !it.isOnPitch && !it.redCard && it.subbedOutAt < 0 }
    val defaultOut = session.injuryAlertPlayerId
        ?: onPitch.filter { it.group != "حارس" }.minByOrNull { it.stamina }?.playerId
        ?: onPitch.firstOrNull()?.playerId
    var selectedOutId by remember(onPitch.size, session.injuryAlertPlayerId) { mutableStateOf(defaultOut) }
    var selectedInId by remember(bench.size) { mutableStateOf(bench.firstOrNull()?.playerId) }

    val isHalftime = session.phase == MatchPhase.HALFTIME
    val windowLabel = if (isHalftime) "تبديلات الاستراحة مجانية (لا تستهلك نافذة!)"
    else if (session.windowOpenThisPause) "النافذة الحالية مفتوحة — يمكنك إجراء تبديل إضافي بدون استهلاك نافذة"
    else "سيتم استخدام نافذة (${session.subWindowsUsed + 1}/${session.maxSubWindows})"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightPitch,
        title = {
            Column {
                Text("التبديلات (${session.subsUsed}/${session.maxSubs})", color = PitchEmerald, fontWeight = FontWeight.Bold)
                Text(windowLabel, fontSize = 11.sp, color = ChampionGold)
            }
        },
        text = {
            if (!session.canOpenSubWindow) {
                Text(
                    text = if (session.subsUsed >= session.maxSubs) "استخدمت الحد الأقصى من التبديلات (5/5)."
                    else "استخدمت كل نوافذ التبديل المتاحة (3/3).",
                    color = AlertCrimson,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("خروج (في الملعب)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AlertCrimson)
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(onPitch, key = { it.playerId }) { p ->
                                val active = p.playerId == selectedOutId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) AlertCrimson.copy(alpha = 0.25f) else if (p.injured) AlertCrimson.copy(alpha = 0.14f) else CardSurface)
                                        .border(1.dp, if (active) AlertCrimson else if (p.injured) WarnAmber else CardStroke, RoundedCornerShape(8.dp))
                                        .clickable { selectedOutId = p.playerId }
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${p.posCode} ${GameEngine.shortName(p.name)}" + if (p.injured) " 🚑" else "",
                                        fontSize = 11.sp,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${p.stamina.roundToInt()}%",
                                        fontSize = 10.sp,
                                        fontFamily = ReadexProFontFamily,
                                        color = if (p.stamina >= 65f) PitchEmerald else if (p.stamina >= 45f) ChampionGold else AlertCrimson,
                                    )
                                }
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("دخول (البدلاء)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PitchEmerald)
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(bench, key = { it.playerId }) { p ->
                                val active = p.playerId == selectedInId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) PitchEmerald.copy(alpha = 0.25f) else CardSurface)
                                        .border(1.dp, if (active) PitchEmerald else CardStroke, RoundedCornerShape(8.dp))
                                        .clickable { selectedInId = p.playerId }
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${p.posCode} ${GameEngine.shortName(p.name)}",
                                        fontSize = 11.sp,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${p.baseRating}",
                                        fontSize = 10.sp,
                                        fontFamily = ReadexProFontFamily,
                                        color = ChampionGold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val outId = selectedOutId
            val inId = selectedInId
            if (session.canOpenSubWindow && outId != null && inId != null) {
                Button(
                    onClick = {
                        onMakeSub(outId, inId)
                        selectedOutId = null
                        selectedInId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                ) {
                    Text("نفّذ التبديل")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("تم / إغلاق", color = TextSecondary)
            }
        },
    )
}
