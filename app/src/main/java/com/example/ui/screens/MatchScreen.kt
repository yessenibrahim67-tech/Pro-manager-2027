package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SportsSoccer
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.IndividualTalkType
import com.example.data.model.LiveMatchSession
import com.example.data.model.MatchPhase
import com.example.data.model.Player
import com.example.data.model.TouchlineShoutType
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.ClubCrestOrLogo
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalCard
import com.example.ui.screens.match.FullTimeReportView
import com.example.ui.screens.match.HalftimeDressingRoomView
import com.example.ui.screens.match.LivePitchStage
import com.example.ui.screens.match.LiveSubstitutionDialog
import com.example.ui.screens.match.MatchDugoutConsole
import com.example.ui.screens.match.MomentumWaveBar
import com.example.ui.screens.match.TouchlineShoutsBar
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

@Composable
fun MatchScreen(
    session: LiveMatchSession,
    myPlayers: List<Player>,
    onKickoff: () -> Unit,
    onOpenSquad: () -> Unit,
    onCycleSpeed: () -> Unit,
    onSkipPhase: () -> Unit,
    onPauseLoop: () -> Unit,
    onResumeLoop: () -> Unit,
    onMakeLiveSub: (outStarterIdx: Int, inBenchIdx: Int) -> Unit,
    onMakeLiveSubById: (outPlayerId: String, inPlayerId: String) -> Unit = { outId, inId ->
        val outIdx = myPlayers.indexOfFirst { it.id == outId }
        val inIdx = myPlayers.indexOfFirst { it.id == inId }
        if (outIdx >= 0 && inIdx >= 0) onMakeLiveSub(outIdx, inIdx)
    },
    onChangeLiveMentality: (Int) -> Unit,
    onChangeLiveFormation: (Int) -> Unit = {},
    onChangeLivePressing: (Int) -> Unit = {},
    onTogglePause: () -> Unit = { if (session.isPaused) onResumeLoop() else onPauseLoop() },
    onTouchlineShout: (TouchlineShoutType) -> Unit = {},
    onIndividualTalk: (String, IndividualTalkType) -> Unit = { _, _ -> },
    onDismissForcedPause: () -> Unit = onResumeLoop,
    onSubTired: () -> Unit,
    onHalftimeTalk: (Int) -> Unit,
    onAnswerPress: (questionId: String, answerId: String) -> Unit,
    onFinishHome: () -> Unit,
    onFinishTable: () -> Unit,
    onSetHighlightMode: (com.example.data.model.HighlightMode) -> Unit = {},
    onReplayLastHighlight: () -> Unit = {},
    onChangeLiveTempo: (Int) -> Unit = {},
    onChangeLiveWidth: (Int) -> Unit = {},
    onToggleLiveTimeWasting: () -> Unit = {},
    onPreMatchTalk: (Int) -> Unit = {},
    onAnswerPrePress: (questionId: String, answerId: String) -> Unit = { _, _ -> },
    game: com.example.data.model.GameState? = null,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        AtmosphericBackdrop(
            drawableRes = R.drawable.img_stadium_night_1798277259593,
            contentDescription = "أرضية الملعب",
            scrimAlpha = 0.84f,
        )

        when (session.phase) {
            MatchPhase.PREVIEW -> MatchPreviewView(
                session = session,
                game = game,
                onKickoff = onKickoff,
                onOpenSquad = onOpenSquad,
                onBack = onFinishHome,
                onPreMatchTalk = onPreMatchTalk,
                onAnswerPrePress = onAnswerPrePress,
            )
            MatchPhase.FIRST_HALF, MatchPhase.SECOND_HALF -> LiveBroadcastMatchView(
                session = session,
                onCycleSpeed = onCycleSpeed,
                onSkipPhase = onSkipPhase,
                onTogglePause = onTogglePause,
                onPauseLoop = onPauseLoop,
                onResumeLoop = onResumeLoop,
                onDismissForcedPause = onDismissForcedPause,
                onMakeLiveSubById = onMakeLiveSubById,
                onChangeLiveFormation = onChangeLiveFormation,
                onChangeLiveMentality = onChangeLiveMentality,
                onChangeLivePressing = onChangeLivePressing,
                onTouchlineShout = onTouchlineShout,
                onIndividualTalk = onIndividualTalk,
                onSetHighlightMode = onSetHighlightMode,
                onReplayLastHighlight = onReplayLastHighlight,
                onChangeLiveTempo = onChangeLiveTempo,
                onChangeLiveWidth = onChangeLiveWidth,
                onToggleLiveTimeWasting = onToggleLiveTimeWasting,
            )
            MatchPhase.HALFTIME -> HalftimeDressingRoomView(
                session = session,
                onSubTired = onSubTired,
                onMakeSub = onMakeLiveSubById,
                onChangeFormation = onChangeLiveFormation,
                onChangeMentality = onChangeLiveMentality,
                onChangePressing = onChangeLivePressing,
                onHalftimeTalk = onHalftimeTalk,
            )
            MatchPhase.FULL_TIME -> FullTimeReportView(
                session = session,
                onAnswerPress = onAnswerPress,
                onFinishHome = onFinishHome,
                onFinishTable = onFinishTable,
            )
        }
    }
}

@Composable
private fun MatchPreviewView(
    session: LiveMatchSession,
    game: com.example.data.model.GameState?,
    onKickoff: () -> Unit,
    onOpenSquad: () -> Unit,
    onBack: () -> Unit,
    onPreMatchTalk: (Int) -> Unit,
    onAnswerPrePress: (questionId: String, answerId: String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(text = "يوم الماتش", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                Text(
                    text = "الجولة ${session.roundNumber} من الدوري",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PitchEmerald,
                )
            }
            OutlinedButton(
                onClick = onBack,
                border = BorderStroke(1.dp, CardStroke),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp),
            ) {
                Text("رجوع", color = TextSecondary)
            }
        }

        // Big Matchup Broadcast Card
        TacticalCard(
            borderColor = PitchEmerald.copy(alpha = 0.7f),
            borderWidth = 1.5.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(session.homeColorHex).copy(alpha = 0.25f),
                                MidnightPitch.copy(alpha = 0.94f),
                                Color(session.awayColorHex).copy(alpha = 0.25f),
                            )
                        )
                    )
                    .padding(vertical = 20.dp, horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    ClubCrestOrLogo(session.homeTeamId, session.homeColorHex, session.homeTeamName, session.homeLogoUrl, size = 72.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(session.homeTeamName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    StatPill(text = "قوة ${session.homeStrength}", accentColor = PitchEmerald)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "VS",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        color = ChampionGold,
                    )
                    Text(
                        text = "استحواذ متوقع ${session.possessionHome}% - ${100 - session.possessionHome}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    StatPill(text = "5 تبديلات • 3 نوافذ", accentColor = BroadcastCyan)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    ClubCrestOrLogo(session.awayTeamId, session.awayColorHex, session.awayTeamName, session.awayLogoUrl, size = 72.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(session.awayTeamName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    StatPill(text = "قوة ${session.awayStrength}", accentColor = BroadcastCyan)
                }
            }
        }

        // Advice & Dangerous Opponents Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TacticalCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("نصيحة المساعد", style = MaterialTheme.typography.titleMedium, color = PitchEmerald)
                    Text(text = session.assistantAdvice, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                }
            }

            TacticalCard(modifier = Modifier.weight(1.3f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(18.dp))
                        Text("أخطر لاعيبة المنافس", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        session.dangerousOpponents.forEach { p ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VoidNavy.copy(alpha = 0.75f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${p.rating}",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = ChampionGold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Phase 4: Weather, pitch, referee, crowd, derby & opponent report
        com.example.ui.screens.match.PreMatchAtmosphereStrip(session = session)
        if (game != null) {
            val reportItems = remember(game, session.atmosphere.pitch) {
                com.example.data.engine.MedicalCentreEngine.buildPreMatchMedicalReport(game, session.atmosphere.pitch)
            }
            if (reportItems.isNotEmpty()) {
                TacticalCard(
                    borderColor = AlertCrimson.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth().testTag("pre_match_medical_report"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "التقرير الطبي قبل المباراة (${reportItems.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = WarnAmber,
                            )
                            Text(
                                "إشراك لاعب مشكوك فيه قرارك",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                        reportItems.forEach { item ->
                            val badgeColor = when {
                                item.isUnavailable -> AlertCrimson
                                item.riskPct >= 55 -> WarnAmber
                                else -> BroadcastCyan
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(VoidNavy.copy(alpha = 0.65f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${item.playerName} (${item.posCode})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        item.advice,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                StatPill(
                                    text = if (item.isUnavailable) item.statusLabel else "${item.statusLabel} ${item.riskPct}%",
                                    accentColor = badgeColor,
                                )
                            }
                        }
                    }
                }
            }
        }
        com.example.ui.screens.match.PreMatchPrepPanels(
            session = session,
            onPreMatchTalk = onPreMatchTalk,
            onAnswerPrePress = onAnswerPrePress,
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onKickoff,
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1.5f).height(56.dp).testTag("kickoff_button"),
            ) {
                Icon(Icons.Default.SportsSoccer, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("ابدأ الماتش", style = MaterialTheme.typography.titleLarge)
            }

            OutlinedButton(
                onClick = onOpenSquad,
                border = BorderStroke(1.dp, BroadcastCyan),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastCyan),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(56.dp),
            ) {
                Text("عدّل التكتيك والتشكيلة", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun LiveBroadcastMatchView(
    session: LiveMatchSession,
    onCycleSpeed: () -> Unit,
    onSkipPhase: () -> Unit,
    onTogglePause: () -> Unit,
    onPauseLoop: () -> Unit,
    onResumeLoop: () -> Unit,
    onDismissForcedPause: () -> Unit,
    onMakeLiveSubById: (String, String) -> Unit,
    onChangeLiveFormation: (Int) -> Unit,
    onChangeLiveMentality: (Int) -> Unit,
    onChangeLivePressing: (Int) -> Unit,
    onTouchlineShout: (TouchlineShoutType) -> Unit,
    onIndividualTalk: (String, IndividualTalkType) -> Unit,
    onSetHighlightMode: (com.example.data.model.HighlightMode) -> Unit,
    onReplayLastHighlight: () -> Unit,
    onChangeLiveTempo: (Int) -> Unit,
    onChangeLiveWidth: (Int) -> Unit,
    onToggleLiveTimeWasting: () -> Unit,
) {
    var consoleTab by remember { mutableIntStateOf(0) }
    var showSubDialog by remember { mutableStateOf(false) }
    var phoneMatchView by remember { mutableIntStateOf(0) } // 0=الملعب, 1=التحكم والتعليق

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        // 1. Sleek Broadcast Scoreboard & Transport Controls Bar
        BroadcastScoreboardBar(
            session = session,
            onTogglePause = onTogglePause,
            onCycleSpeed = onCycleSpeed,
            onSkipPhase = onSkipPhase,
        )

        // Forced Injury / Red Card Alert Strip
        AnimatedVisibility(visible = session.forcedPauseReason != null) {
            session.forcedPauseReason?.let { reason ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AlertCrimson.copy(alpha = 0.22f))
                        .border(1.dp, AlertCrimson, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = reason,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (session.injuryAlertPlayerId != null && session.canOpenSubWindow) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PitchEmeraldDeep,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onPauseLoop()
                                        showSubDialog = true
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text("بدّل المصاب", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = VoidNavy,
                            border = BorderStroke(1.dp, CardStroke),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onDismissForcedPause),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text("متابعة اللعب", fontSize = 11.sp, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Goal / Card / VAR Flash Banner
        AnimatedVisibility(
            visible = session.lastGoalBanner != null || session.cardBanner != null || session.varBannerText != null,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(),
        ) {
            val isGoal = session.lastGoalBanner != null
            val isVar = !isGoal && session.cardBanner == null && session.varBannerText != null
            val bannerText = session.lastGoalBanner ?: session.cardBanner ?: session.varBannerText.orEmpty()
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isGoal) Brush.horizontalGradient(listOf(PitchEmeraldDeep, ChampionGold, PitchEmeraldDeep))
                        else if (isVar) Brush.horizontalGradient(listOf(VoidNavy, BroadcastCyan, VoidNavy))
                        else if (session.cardBannerIsRed) Brush.horizontalGradient(listOf(VoidNavy, AlertCrimson, VoidNavy))
                        else Brush.horizontalGradient(listOf(VoidNavy, ChampionGold.copy(alpha = 0.7f), VoidNavy))
                    )
                    .padding(vertical = 5.dp),
            ) {
                Text(
                    text = bannerText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isGoal) VoidNavy else Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // 2. Adaptive Broadcast Stage: On phones (< 720.dp) toggle Pitch vs Console so controls never cover the pitch.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val isPhone = maxWidth < 720.dp
            if (isPhone) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("الملعب" to 0, "التكتيك والتعليق" to 1).forEach { (lbl, idx) ->
                            val active = phoneMatchView == idx
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) PitchEmeraldDeep else MidnightPitch,
                                border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { phoneMatchView = idx }
                                    .testTag("phone_match_tab_$idx"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(lbl, style = MaterialTheme.typography.labelMedium, color = if (active) Color.White else TextSecondary, maxLines = 1)
                                }
                            }
                        }
                    }
                    if (phoneMatchView == 0) {
                        Column(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            LivePitchStage(
                                session = session,
                                modifier = Modifier.fillMaxWidth().weight(1f),
                            )
                            MomentumWaveBar(
                                timeline = session.momentumTimeline,
                                homeColor = Color(session.homeColorHex),
                                awayColor = Color(session.awayColorHex),
                            )
                            TouchlineShoutsBar(
                                session = session,
                                onShout = onTouchlineShout,
                            )
                        }
                    } else {
                        MatchDugoutConsole(
                            session = session,
                            selectedTab = consoleTab,
                            onSelectTab = { consoleTab = it },
                            onOpenSubDialog = {
                                onPauseLoop()
                                showSubDialog = true
                            },
                            onChangeFormation = onChangeLiveFormation,
                            onChangeMentality = onChangeLiveMentality,
                            onChangePressing = onChangeLivePressing,
                            onIndividualTalk = onIndividualTalk,
                            onChangeTempo = onChangeLiveTempo,
                            onChangeWidth = onChangeLiveWidth,
                            onToggleTimeWasting = onToggleLiveTimeWasting,
                            modifier = Modifier.fillMaxWidth().weight(1f),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Pitch Stage Column
                    Column(
                        modifier = Modifier
                            .weight(1.38f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LivePitchStage(
                            session = session,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                        // Highlight mode chips + Replay button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            com.example.data.model.HighlightMode.entries.forEach { mode ->
                                val active = session.highlightMode == mode
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) BroadcastCyan.copy(alpha = 0.22f) else VoidNavy.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, if (active) BroadcastCyan else CardStroke),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSetHighlightMode(mode) }
                                        .testTag("highlight_mode_${mode.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(mode.label, fontSize = 9.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, color = if (active) BroadcastCyan else TextSecondary, maxLines = 1)
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (session.lastReplayHighlight != null && !session.isReplaying) ChampionGold.copy(alpha = 0.2f) else VoidNavy.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, if (session.lastReplayHighlight != null) ChampionGold else CardStroke),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = session.lastReplayHighlight != null && !session.isReplaying, onClick = onReplayLastHighlight)
                                    .testTag("replay_last_highlight_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text("⏪ إعادة", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (session.lastReplayHighlight != null) ChampionGold else TextSecondary, maxLines = 1)
                                }
                            }
                        }
                        MomentumWaveBar(
                            timeline = session.momentumTimeline,
                            homeColor = Color(session.homeColorHex),
                            awayColor = Color(session.awayColorHex),
                        )
                        TouchlineShoutsBar(
                            session = session,
                            onShout = onTouchlineShout,
                        )
                    }

                    // Dugout Console (Tabbed: Commentary / Players & Talks / Tactics & Subs / Stats)
                    MatchDugoutConsole(
                        session = session,
                        selectedTab = consoleTab,
                        onSelectTab = { consoleTab = it },
                        onOpenSubDialog = {
                            onPauseLoop()
                            showSubDialog = true
                        },
                        onChangeFormation = onChangeLiveFormation,
                        onChangeMentality = onChangeLiveMentality,
                        onChangePressing = onChangeLivePressing,
                        onIndividualTalk = onIndividualTalk,
                        onChangeTempo = onChangeLiveTempo,
                        onChangeWidth = onChangeLiveWidth,
                        onToggleTimeWasting = onToggleLiveTimeWasting,
                        modifier = Modifier.width(316.dp),
                    )
                }
            }
        }
    }

    if (showSubDialog) {
        LiveSubstitutionDialog(
            session = session,
            onMakeSub = onMakeLiveSubById,
            onDismiss = {
                showSubDialog = false
                if (session.forcedPauseReason == null) onResumeLoop()
            },
        )
    }
}

@Composable
private fun BroadcastScoreboardBar(
    session: LiveMatchSession,
    onTogglePause: () -> Unit,
    onCycleSpeed: () -> Unit,
    onSkipPhase: () -> Unit,
) {
    val homePoss = session.stats.homePossessionPct
    TacticalCard(
        borderColor = if (session.isPaused) WarnAmber.copy(alpha = 0.7f) else PitchEmerald.copy(alpha = 0.65f),
        borderWidth = 1.2.dp,
        cornerRadius = 14.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MidnightPitch.copy(alpha = 0.96f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Left cluster: Home + Score + Clock + Away
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                ClubCrestOrLogo(session.homeTeamId, session.homeColorHex, session.homeTeamName, session.homeLogoUrl, size = 34.dp)
                Text(
                    text = session.homeTeamName,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (session.mySideIndex == 0) PitchEmerald else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                // Animated score (changes strictly when ball goes in!)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(VoidNavy)
                        .border(1.dp, CardStroke, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    AnimatedContent(
                        targetState = session.homeGoals,
                        transitionSpec = { (fadeIn() + scaleIn(initialScale = 1.35f)) togetherWith fadeOut() },
                        label = "homeScore",
                    ) { g ->
                        Text("$g", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color.White)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (session.isPaused) WarnAmber else AlertCrimson)
                            )
                            Text(
                                text = session.clockLabel,
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (session.isPaused) WarnAmber else AlertCrimson,
                            )
                        }
                        Text(
                            text = if (session.phase == MatchPhase.FIRST_HALF) "شوط 1" else "شوط 2",
                            fontSize = 8.sp,
                            color = TextSecondary,
                        )
                    }
                    AnimatedContent(
                        targetState = session.awayGoals,
                        transitionSpec = { (fadeIn() + scaleIn(initialScale = 1.35f)) togetherWith fadeOut() },
                        label = "awayScore",
                    ) { g ->
                        Text("$g", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color.White)
                    }
                }

                Text(
                    text = session.awayTeamName,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (session.mySideIndex == 1) PitchEmerald else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
                ClubCrestOrLogo(session.awayTeamId, session.awayColorHex, session.awayTeamName, session.awayLogoUrl, size = 34.dp)
            }

            // Compact live telemetry pills
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(126.dp)) {
                Text(
                    text = "استحواذ $homePoss% - ${100 - homePoss}%",
                    fontSize = 9.sp,
                    fontFamily = ReadexProFontFamily,
                    color = PitchEmerald,
                    maxLines = 1,
                )
                Text(
                    text = "xG ${String.format("%.2f", session.stats.homeXg)} - ${String.format("%.2f", session.stats.awayXg)}",
                    fontSize = 9.sp,
                    fontFamily = ReadexProFontFamily,
                    color = ChampionGold,
                    maxLines = 1,
                )
                Text(
                    text = "تبديل ${session.subsUsed}/5 • نافذة ${session.subWindowsUsed}/3",
                    fontSize = 8.sp,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }

            // Transport controls: Pause/Play, Speed, Skip
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (session.isPaused) PitchEmeraldDeep else WarnAmber.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, if (session.isPaused) PitchEmerald else WarnAmber),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onTogglePause)
                        .testTag("match_pause_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    ) {
                        Icon(
                            imageVector = if (session.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (session.isPaused) "استئناف" else "إيقاف مؤقت",
                            tint = if (session.isPaused) Color.White else WarnAmber,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (session.isPaused) "تشغيل" else "إيقاف",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (session.isPaused) Color.White else WarnAmber,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardSurfaceElevated,
                    border = BorderStroke(1.dp, BroadcastCyan),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCycleSpeed)
                        .testTag("match_speed_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    ) {
                        Icon(Icons.Default.FastForward, contentDescription = "السرعة", tint = BroadcastCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${session.speedMultiplier}x",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = BroadcastCyan,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ChampionGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ChampionGold),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onSkipPhase)
                        .testTag("match_skip_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = "تخطي", tint = ChampionGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (session.phase == MatchPhase.FIRST_HALF) "نهاية الشوط" else "النهاية",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ChampionGold,
                        )
                    }
                }
            }
        }
    }
}
