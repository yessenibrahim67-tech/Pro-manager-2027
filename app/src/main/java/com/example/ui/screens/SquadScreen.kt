package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import com.example.data.engine.FitnessFatigueEngine
import com.example.data.engine.GameConstants
import com.example.data.engine.GameEngine
import com.example.data.engine.PositionFamiliarity
import com.example.data.engine.PositionSystemEngine
import com.example.data.engine.SquadDevelopmentEngine
import com.example.data.model.GameState
import com.example.data.model.IndividualTrainingFocus
import com.example.data.model.Player
import com.example.data.model.TacticsConfig
import com.example.data.model.TrainingSessionType
import com.example.ui.screens.squad.TrainingPlanPane
import com.example.ui.components.FitnessColor
import com.example.ui.components.RatingColor
import com.example.ui.components.StatPill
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
import com.example.ui.theme.TurfDark
import com.example.ui.theme.TurfLight
import com.example.ui.theme.TurfLine
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarnAmber
import kotlin.math.roundToInt

@Composable
fun SquadScreen(
    game: GameState,
    pickedPlayerIndex: Int,
    onPlayerTapped: (Int) -> Unit,
    onSetCaptain: (String) -> Unit,
    onOpenPlayerProfile: (Int) -> Unit,
    onSetSlotRole: (Int, String) -> Unit,
    onSetFormation: (Int) -> Unit,
    onUpdateTactics: ((TacticsConfig) -> TacticsConfig) -> Unit,
    onSavePreset: (String) -> Unit,
    onLoadPreset: (String) -> Unit,
    onSwapPlayers: (Int, Int) -> Unit = { _, _ -> },
    onSetSlotDuty: (Int, String) -> Unit = { _, _ -> },
    onSetWeeklySession: (Int, TrainingSessionType) -> Unit = { _, _ -> },
    onSetIndividualFocus: (String, IndividualTrainingFocus) -> Unit = { _, _ -> },
    onStartPositionTraining: (String, String) -> Unit = { _, _ -> },
    onAutoPickBalanced: () -> Unit = {},
    onSetPlayerTrainingIntensity: (String, Int) -> Unit = { _, _ -> },
    onGivePlayerRestDays: (String, Int) -> Unit = { _, _ -> },
    onToggleOppInstruction: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onAutoTargetTopThreeOpp: (String) -> Unit = {},
    onClearOppInstructions: () -> Unit = {},
    onUpdateMatchPlan: (String, (com.example.data.model.MatchPlanRule) -> com.example.data.model.MatchPlanRule) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val mine = game.myTeam
    val players = mine.players
    val formation = GameConstants.FORMATIONS[game.formationIndex.coerceIn(GameConstants.FORMATIONS.indices)]
    val slotPosCodes = remember(game.formationIndex) {
        PositionSystemEngine.slotPosCodesForFormation(game.formationIndex)
    }
    val lineupWarnings = remember(mine.players, game.formationIndex) {
        PositionSystemEngine.analyzeLineupWarnings(mine, game.formationIndex)
    }
    val scienceAdvice = remember(mine.players) {
        FitnessFatigueEngine.sportsScienceAdvice(game)
    }
    val tacticEffect = GameEngine.currentTactic(game)
    val myStrength = GameEngine.strength(mine, game).roundToInt()
    val familiarity = (game.squadDev?.tacticalFamiliarity ?: 68f).roundToInt()
    var tacticsPanelTab by remember { mutableIntStateOf(0) } // 0=التكتيك, 1=ركلات ثابتة, 2=التدريب
    var phoneSquadTab by remember { mutableIntStateOf(0) } // 0=الملعب, 1=البدلاء, 2=التكتيك واللياقة

    @Composable
    fun PitchSection(modifier: Modifier) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Formation bar & team strength (horizontally scrollable on narrow phones)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GameConstants.FORMATIONS.forEachIndexed { idx, f ->
                        val active = idx == game.formationIndex
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) PitchEmeraldDeep else CardSurface,
                            border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSetFormation(idx) }
                                .testTag("formation_btn_$idx"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Text(
                                    text = f.name,
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (active) Color.White else TextSecondary,
                                )
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (pickedPlayerIndex >= 0) {
                        StatPill(
                            text = "اختار لاعب تاني للتبديل",
                            accentColor = ChampionGold,
                        )
                    } else {
                        StatPill(text = "انسجام $familiarity%", accentColor = BroadcastCyan)
                        StatPill(text = "قوة $myStrength", accentColor = PitchEmerald)
                    }
                    OutlinedButton(
                        onClick = onAutoPickBalanced,
                        border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = BroadcastCyan.copy(alpha = 0.12f),
                            contentColor = BroadcastCyan,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("auto_pick_balanced_btn"),
                    ) {
                        Text(
                            text = "متوازن",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (lineupWarnings.isNotEmpty()) {
                val preview = lineupWarnings.take(2).joinToString(" • ") { w ->
                    "${GameEngine.shortName(w.playerName)} (${w.actualPosCode} في ${w.slotPosCode} -${w.penaltyPct}%)"
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AlertCrimson.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wrong_position_warning_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "⚠️ تحذير مراكز (${lineupWarnings.size}): $preview",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFD0D6),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Pitch Canvas with 11 Starter Nodes — force physical LTR coordinate space so drag gestures,
            // token offsets, RB/LB flanks, and Canvas passing links align 1:1 with the user's finger.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BoxWithConstraints(
                    contentAlignment = Alignment.TopStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(2.dp, PitchEmerald.copy(alpha = 0.5f), RoundedCornerShape(18.dp)),
                ) {
                    val pitchW = constraints.maxWidth.toFloat()
                    val pitchH = constraints.maxHeight.toFloat()
                    val haptic = LocalHapticFeedback.current
                    val density = LocalDensity.current

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        // Alternating mowed grass stripes
                        val stripeCount = 10
                        val stripeH = h / stripeCount
                        for (s in 0 until stripeCount) {
                            drawRect(
                                color = if (s % 2 == 0) TurfLight else TurfDark,
                                topLeft = Offset(0f, s * stripeH),
                                size = Size(w, stripeH + 1f),
                            )
                        }

                        // Pitch markings
                        val pad = 10f
                        val innerW = w - pad * 2
                        val innerH = h - pad * 2
                        val strokeStyle = Stroke(width = 2.5f)
                        drawRoundRect(
                            color = TurfLine,
                            topLeft = Offset(pad, pad),
                            size = Size(innerW, innerH),
                            cornerRadius = CornerRadius(8f, 8f),
                            style = strokeStyle,
                        )
                        // Halfway line
                        drawLine(
                            color = TurfLine,
                            start = Offset(pad, h / 2f),
                            end = Offset(w - pad, h / 2f),
                            strokeWidth = 2.5f,
                        )
                        // Center circle
                        val circleR = innerW.coerceAtMost(innerH) * 0.14f
                        drawCircle(
                            color = TurfLine,
                            radius = circleR,
                            center = Offset(w / 2f, h / 2f),
                            style = strokeStyle,
                        )
                        drawCircle(color = TurfLine, radius = 4f, center = Offset(w / 2f, h / 2f))

                        // Top & Bottom Penalty Boxes
                        val boxW = innerW * 0.48f
                        val boxH = innerH * 0.16f
                        drawRect(
                            color = TurfLine,
                            topLeft = Offset((w - boxW) / 2f, pad),
                            size = Size(boxW, boxH),
                            style = strokeStyle,
                        )
                        drawRect(
                            color = TurfLine,
                            topLeft = Offset((w - boxW) / 2f, h - pad - boxH),
                            size = Size(boxW, boxH),
                            style = strokeStyle,
                        )

                        // Tactical passing links between teammates
                        GameConstants.PASSING_LINKS.forEach { (aIdx, bIdx) ->
                            val a = formation.spots.getOrNull(aIdx)
                            val b = formation.spots.getOrNull(bIdx)
                            if (a != null && b != null) {
                                drawLine(
                                    color = PitchEmerald.copy(alpha = 0.42f),
                                    start = Offset(a.x * w, a.y * h),
                                    end = Offset(b.x * w, b.y * h),
                                    strokeWidth = 2f,
                                )
                            }
                        }
                    }

                    // 11 Clickable & Draggable Starter Tokens
                    val tokenW = 72.dp
                    val tokenH = 62.dp
                    val tokenWPx = with(density) { tokenW.toPx() }
                    val tokenHPx = with(density) { tokenH.toPx() }

                    val starters = players.take(11)
                    val latestFormation by rememberUpdatedState(formation)
                    val latestStartersSize by rememberUpdatedState(starters.size)
                    val latestOnSwapPlayers by rememberUpdatedState(onSwapPlayers)

                    var draggingIdx by remember { mutableIntStateOf(-1) }
                    var dragOffsetX by remember { mutableFloatStateOf(0f) }
                    var dragOffsetY by remember { mutableFloatStateOf(0f) }
                    var dropTargetIdx by remember { mutableIntStateOf(-1) }

                    starters.forEachIndexed { idx, player ->
                        val spot = formation.spots[idx]
                        val maxX = (pitchW - tokenWPx).coerceAtLeast(0f)
                        val maxY = (pitchH - tokenHPx).coerceAtLeast(0f)
                        val baseX = (spot.x * pitchW - tokenWPx / 2f).coerceIn(0f, maxX)
                        val baseY = (spot.y * pitchH - tokenHPx / 2f).coerceIn(0f, maxY)
                        val isDragging = idx == draggingIdx
                        val baseXInt = baseX.roundToInt()
                        val baseYInt = baseY.roundToInt()
                        val clampedDragX = if (isDragging) (baseX + dragOffsetX).coerceIn(0f, maxX) - baseX else 0f
                        val clampedDragY = if (isDragging) (baseY + dragOffsetY).coerceIn(0f, maxY) - baseY else 0f
                        val isSelected = idx == pickedPlayerIndex || idx == dropTargetIdx || isDragging
                        val isCaptain = game.captainName == player.name && player.name.isNotEmpty()
                        val dutyShort = when (game.tactics.slotDuties[idx]) {
                            "هجوم" -> "ه"
                            "دفاع" -> "د"
                            "دعم" -> "م"
                            else -> ""
                        }

                        val targetSlotPos = slotPosCodes.getOrElse(idx) { "CM" }
                        val posEval = PositionSystemEngine.evaluatePosition(player, targetSlotPos)

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            PitchPlayerToken(
                                player = player,
                                slotPosCode = targetSlotPos,
                                posEval = posEval,
                                isSelected = isSelected,
                                isCaptain = isCaptain,
                                dutyBadge = dutyShort,
                                onClick = { onPlayerTapped(idx) },
                                modifier = Modifier
                                    .zIndex(if (isDragging) 20f else if (idx == dropTargetIdx) 10f else 1f)
                                    .absoluteOffset { IntOffset(baseXInt, baseYInt) }
                                    .width(tokenW)
                                    .height(tokenH)
                                    .pointerInput(idx, pitchW, pitchH) {
                                        detectDragGestures(
                                            onDragStart = {
                                                draggingIdx = idx
                                                dragOffsetX = 0f
                                                dragOffsetY = 0f
                                                dropTargetIdx = -1
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDragCancel = {
                                                draggingIdx = -1
                                                dragOffsetX = 0f
                                                dragOffsetY = 0f
                                                dropTargetIdx = -1
                                            },
                                            onDragEnd = {
                                                val target = dropTargetIdx
                                                if (target in 0..10 && target != idx && target < latestStartersSize) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    latestOnSwapPlayers(idx, target)
                                                }
                                                draggingIdx = -1
                                                dragOffsetX = 0f
                                                dragOffsetY = 0f
                                                dropTargetIdx = -1
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffsetX += dragAmount.x
                                                dragOffsetY += dragAmount.y
                                                val spots = latestFormation.spots
                                                val curSpot = spots.getOrNull(idx) ?: return@detectDragGestures
                                                val curBaseX = (curSpot.x * pitchW - tokenWPx / 2f).coerceIn(0f, maxX)
                                                val curBaseY = (curSpot.y * pitchH - tokenHPx / 2f).coerceIn(0f, maxY)
                                                val curCenterX = (curBaseX + dragOffsetX).coerceIn(0f, maxX) + tokenWPx / 2f
                                                val curCenterY = (curBaseY + dragOffsetY).coerceIn(0f, maxY) + tokenHPx / 2f
                                                var nearest = -1
                                                var bestDist = Float.MAX_VALUE
                                                for (other in 0 until latestStartersSize.coerceAtMost(spots.size)) {
                                                    if (other != idx) {
                                                        val osp = spots[other]
                                                        val ox = osp.x * pitchW
                                                        val oy = osp.y * pitchH
                                                        val dx = curCenterX - ox
                                                        val dy = curCenterY - oy
                                                        val dist = dx * dx + dy * dy
                                                        if (dist < bestDist) {
                                                            bestDist = dist
                                                            nearest = other
                                                        }
                                                    }
                                                }
                                                val snapRadius = maxOf(tokenWPx, tokenHPx) * 1.65f
                                                val nextTarget = if (bestDist <= snapRadius * snapRadius) nearest else -1
                                                if (nextTarget != dropTargetIdx && nextTarget >= 0) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                dropTargetIdx = nextTarget
                                            },
                                        )
                                    }
                                    .graphicsLayer {
                                        translationX = clampedDragX
                                        translationY = clampedDragY
                                        val s = if (isDragging) 1.09f else if (idx == dropTargetIdx) 1.05f else 1f
                                        scaleX = s
                                        scaleY = s
                                        alpha = if (isDragging) 0.96f else 1f
                                    }
                                    .testTag("starter_slot_$idx"),
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun BenchSection(modifier: Modifier) {
        TacticalCard(
            containerColor = MidnightPitch.copy(alpha = 0.90f),
            modifier = modifier,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "دكة البدلاء",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "تبديل",
                        tint = PitchEmerald,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = "اضغط على لاعبين للتبديل",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val bench = players.drop(11)
                    itemsIndexed(bench, key = { _, p -> p.id }) { offset, player ->
                        val actualIdx = 11 + offset
                        val isSelected = actualIdx == pickedPlayerIndex
                        BenchPlayerRow(
                            player = player,
                            isSelected = isSelected,
                            isCaptain = game.captainName == player.name && player.name.isNotEmpty(),
                            onClick = { onPlayerTapped(actualIdx) },
                            modifier = Modifier.testTag("bench_slot_$actualIdx"),
                        )
                    }
                }

                // Selected Player Captain, Profile & Tactical Role
                if (pickedPlayerIndex in players.indices) {
                    val picked = players[pickedPlayerIndex]
                    if (pickedPlayerIndex < 11) {
                        val slotPos = slotPosCodes.getOrElse(pickedPlayerIndex) { picked.posCode }
                        val slotEval = PositionSystemEngine.evaluatePosition(picked, slotPos)
                        val roleChoices = PositionSystemEngine.rolesForPosition(slotPos)
                        val defaultRole = PositionSystemEngine.defaultRoleForPlayer(picked, slotPos)
                        val currentRole = game.tactics.slotRoles[pickedPlayerIndex]?.takeIf { it in roleChoices } ?: defaultRole
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when (slotEval.familiarity) {
                                PositionFamiliarity.NATURAL -> PitchEmerald.copy(alpha = 0.14f)
                                PositionFamiliarity.ACCOMPLISHED -> BroadcastCyan.copy(alpha = 0.14f)
                                PositionFamiliarity.COMPETENT -> WarnAmber.copy(alpha = 0.14f)
                                else -> AlertCrimson.copy(alpha = 0.18f)
                            },
                            border = BorderStroke(
                                1.dp,
                                when (slotEval.familiarity) {
                                    PositionFamiliarity.NATURAL -> PitchEmerald.copy(alpha = 0.5f)
                                    PositionFamiliarity.ACCOMPLISHED -> BroadcastCyan.copy(alpha = 0.5f)
                                    PositionFamiliarity.COMPETENT -> WarnAmber.copy(alpha = 0.55f)
                                    else -> AlertCrimson.copy(alpha = 0.7f)
                                },
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "مركز $slotPos: ${slotEval.familiarity.labelAr}" +
                                    (if (slotEval.penaltyPct > 0) " (-${slotEval.penaltyPct}%)" else "") +
                                    " • قدم: ${picked.preferredFoot}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (roleChoices.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            TacticCycleButton(
                                label = "دور ${GameEngine.shortName(picked.name)}",
                                value = currentRole,
                                onClick = {
                                    val nextIdx = (roleChoices.indexOf(currentRole) + 1) % roleChoices.size
                                    onSetSlotRole(pickedPlayerIndex, roleChoices[nextIdx])
                                },
                                modifier = Modifier.testTag("cycle_player_role_btn"),
                            )
                        }
                        val currentDuty = game.tactics.slotDuties[pickedPlayerIndex]
                            ?: SquadDevelopmentEngine.defaultDutyForSlot(slotPos)
                        Spacer(modifier = Modifier.height(6.dp))
                        TacticCycleButton(
                            label = "واجب المركز",
                            value = currentDuty,
                            onClick = {
                                val nextDuty = SquadDevelopmentEngine.DUTIES[
                                    (SquadDevelopmentEngine.DUTIES.indexOf(currentDuty) + 1) % SquadDevelopmentEngine.DUTIES.size
                                ]
                                onSetSlotDuty(pickedPlayerIndex, nextDuty)
                            },
                            modifier = Modifier.testTag("cycle_player_duty_btn"),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onSetCaptain(picked.name) },
                            border = BorderStroke(1.dp, ChampionGold),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ChampionGold.copy(alpha = 0.14f),
                                contentColor = ChampionGold,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("set_captain_button"),
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "قائد",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                        OutlinedButton(
                            onClick = { onOpenPlayerProfile(pickedPlayerIndex) },
                            border = BorderStroke(1.dp, BroadcastCyan),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = BroadcastCyan.copy(alpha = 0.14f),
                                contentColor = BroadcastCyan,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_profile_button"),
                        ) {
                            Icon(Icons.Default.PersonSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "ملفه",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun TacticsSection(modifier: Modifier) {
        TacticalCard(
            containerColor = MidnightPitch.copy(alpha = 0.90f),
            modifier = modifier,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "التكتيك",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatPill(
                            text = "هـ ${String.format("%.2f", tacticEffect.scoredFactor)}",
                            accentColor = PitchEmerald,
                        )
                        StatPill(
                            text = "د ${String.format("%.2f", tacticEffect.concededFactor)}",
                            accentColor = BroadcastCyan,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("التكتيك" to 0, "ثابتة" to 1, "التدريب" to 2, "الخصم" to 3, "خطط آلية" to 4).forEach { (title, idx) ->
                        val active = tacticsPanelTab == idx
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) PitchEmeraldDeep else CardSurface,
                            border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { tacticsPanelTab = idx }
                                .testTag("tactics_panel_tab_$idx"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White else TextSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                if (tacticsPanelTab == 3) {
                    OppositionInstructionsPane(
                        game = game,
                        onToggleInstruction = onToggleOppInstruction,
                        onAutoTargetTopThree = onAutoTargetTopThreeOpp,
                        onClearAll = onClearOppInstructions,
                    )
                } else if (tacticsPanelTab == 4) {
                    MatchPlansPane(
                        game = game,
                        onUpdatePlan = onUpdateMatchPlan,
                    )
                } else if (tacticsPanelTab == 2) {
                    // Step 5: Sports Science Advice + Condition / Fatigue / Sharpness + Training Intensity & Rest Days
                    val selPlayer = players.getOrNull(pickedPlayerIndex)
                    if (selPlayer != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VoidNavy.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth().testTag("player_fitness_card"),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "الحالة البدنية: ${GameEngine.shortName(selPlayer.name)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                )
                                FitnessMetricBar("الجاهزية", selPlayer.condition, PitchEmerald)
                                FitnessMetricBar("الإرهاق المتراكم", selPlayer.accumulatedFatigue, AlertCrimson)
                                FitnessMetricBar("حساسية المباريات", selPlayer.matchSharpness, BroadcastCyan)
                                if (selPlayer.personalRestDaysLeft > 0) {
                                    Text(
                                        text = "راحة شخصية متبقية: ${selPlayer.personalRestDaysLeft} أيام",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampionGold,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    FitnessFatigueEngine.TRAINING_INTENSITY_LABELS.forEachIndexed { idx, label ->
                                        val active = selPlayer.trainingIntensity == idx
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (active) PitchEmeraldDeep else CardSurface,
                                            border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onSetPlayerTrainingIntensity(selPlayer.id, idx) }
                                                .testTag("intensity_btn_$idx"),
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                                Text(label, fontSize = 10.sp, color = if (active) Color.White else TextSecondary, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onGivePlayerRestDays(selPlayer.id, 3) },
                                    border = BorderStroke(1.dp, ChampionGold),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("give_rest_days_btn"),
                                ) {
                                    Text("منح راحة 3 أيام للتعافي", fontSize = 11.sp, color = ChampionGold, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (scienceAdvice.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AlertCrimson.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, WarnAmber.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().testTag("sports_science_advice_card"),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("توصيات علوم الرياضة (${scienceAdvice.size})", style = MaterialTheme.typography.labelLarge, color = WarnAmber)
                                scienceAdvice.take(3).forEach { adv ->
                                    Text(
                                        text = "• ${adv.playerName}: ${adv.message} — ${adv.recommendedAction}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    TrainingPlanPane(
                        game = game,
                        selectedPlayer = selPlayer,
                        onSetWeeklySession = onSetWeeklySession,
                        onSetIndividualFocus = onSetIndividualFocus,
                        onStartPositionTraining = onStartPositionTraining,
                    )
                } else if (tacticsPanelTab == 1) {
                    val starterNames = players.take(11).map { it.name }.ifEmpty { listOf("-") }
                    val penTaker = game.tactics.penaltyTakerName.ifBlank { starterNames.last() }
                    val fkTaker = game.tactics.freeKickTakerName.ifBlank { starterNames.last() }
                    val corTaker = game.tactics.cornerTakerName.ifBlank { starterNames.getOrElse(7) { starterNames.first() } }

                    Text(
                        text = "المتخصصون يمنحون إضافة تكتيكية فعلية داخل الماتش",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    TacticCycleButton(
                        label = "ركلات الجزاء",
                        value = GameEngine.shortName(penTaker),
                        onClick = {
                            val next = starterNames[(starterNames.indexOf(penTaker) + 1) % starterNames.size]
                            onUpdateTactics { it.copy(penaltyTakerName = next) }
                        },
                        modifier = Modifier.testTag("setpiece_pen_btn"),
                    )
                    TacticCycleButton(
                        label = "الضربات الحرة",
                        value = GameEngine.shortName(fkTaker),
                        onClick = {
                            val next = starterNames[(starterNames.indexOf(fkTaker) + 1) % starterNames.size]
                            onUpdateTactics { it.copy(freeKickTakerName = next) }
                        },
                        modifier = Modifier.testTag("setpiece_fk_btn"),
                    )
                    TacticCycleButton(
                        label = "الركنيات",
                        value = GameEngine.shortName(corTaker),
                        onClick = {
                            val next = starterNames[(starterNames.indexOf(corTaker) + 1) % starterNames.size]
                            onUpdateTactics { it.copy(cornerTakerName = next) }
                        },
                        modifier = Modifier.testTag("setpiece_cor_btn"),
                    )
                    TacticCycleButton(
                        label = "أسلوب الركنيات",
                        value = GameConstants.CORNER_ROUTINES[game.tactics.cornerRoutine.coerceIn(GameConstants.CORNER_ROUTINES.indices)],
                        onClick = {
                            onUpdateTactics { it.copy(cornerRoutine = (it.cornerRoutine + 1) % GameConstants.CORNER_ROUTINES.size) }
                        },
                        modifier = Modifier.testTag("setpiece_cor_routine_btn"),
                    )
                    TacticCycleButton(
                        label = "أسلوب الحرات",
                        value = GameConstants.FREE_KICK_ROUTINES[game.tactics.freeKickRoutine.coerceIn(GameConstants.FREE_KICK_ROUTINES.indices)],
                        onClick = {
                            onUpdateTactics { it.copy(freeKickRoutine = (it.freeKickRoutine + 1) % GameConstants.FREE_KICK_ROUTINES.size) }
                        },
                        modifier = Modifier.testTag("setpiece_fk_routine_btn"),
                    )
                } else {
                TacticCycleButton(
                    label = "العقلية",
                    value = GameConstants.MENTALITIES[game.tactics.mentality],
                    onClick = {
                        onUpdateTactics { it.copy(mentality = (it.mentality + 1) % GameConstants.MENTALITIES.size) }
                    },
                    modifier = Modifier.testTag("tactic_mentality_btn"),
                )
                TacticCycleButton(
                    label = "أسلوب الدفاع",
                    value = GameConstants.DEF_STYLES[game.tactics.defStyle],
                    onClick = {
                        onUpdateTactics { it.copy(defStyle = (it.defStyle + 1) % GameConstants.DEF_STYLES.size) }
                    },
                    modifier = Modifier.testTag("tactic_def_btn"),
                )
                TacticCycleButton(
                    label = "بناء الهجمة",
                    value = GameConstants.BUILD_STYLES[game.tactics.buildUp],
                    onClick = {
                        onUpdateTactics { it.copy(buildUp = (it.buildUp + 1) % GameConstants.BUILD_STYLES.size) }
                    },
                    modifier = Modifier.testTag("tactic_build_btn"),
                )
                TacticCycleButton(
                    label = "صناعة الفرص",
                    value = GameConstants.CHANCE_STYLES[game.tactics.chanceCreate],
                    onClick = {
                        onUpdateTactics { it.copy(chanceCreate = (it.chanceCreate + 1) % GameConstants.CHANCE_STYLES.size) }
                    },
                    modifier = Modifier.testTag("tactic_chance_btn"),
                )

                // Preset save/load slots (3 slots)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1", "2", "3").forEach { slot ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CardSurfaceElevated,
                                border = BorderStroke(1.dp, CardStroke),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSavePreset(slot) }
                                    .testTag("save_preset_$slot"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                ) {
                                    Icon(Icons.Default.Bookmark, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("حفظ $slot", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                }
                            }
                            if (game.presets.containsKey(slot)) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = PitchEmerald.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, PitchEmerald),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onLoadPreset(slot) }
                                        .testTag("load_preset_$slot"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    ) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = PitchEmerald, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("خطة $slot", style = MaterialTheme.typography.labelSmall, color = PitchEmerald)
                                    }
                                }
                            }
                        }
                    }
                }

                // 6 Exact Godot Sliders
                GameConstants.SLIDERS.forEach { sliderDef ->
                    val currentVal = sliderDef.getter(game.tactics)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = sliderDef.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            Text(
                                text = "$currentVal",
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = PitchEmerald,
                            )
                        }
                        Slider(
                            value = currentVal.toFloat(),
                            onValueChange = { v ->
                                val intV = v.roundToInt().coerceIn(1, sliderDef.max)
                                if (intV != currentVal) {
                                    onUpdateTactics { sliderDef.updater(it, intV) }
                                }
                            },
                            valueRange = 1f..sliderDef.max.toFloat(),
                            steps = (sliderDef.max - 2).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = PitchEmerald,
                                activeTrackColor = PitchEmerald,
                                inactiveTrackColor = CardStroke,
                            ),
                            modifier = Modifier.height(28.dp),
                        )
                    }
                }
                } // end tacticsPanelTab == 0
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        val isPhone = maxWidth < 720.dp
        if (isPhone) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("الملعب" to 0, "البدلاء" to 1, "التكتيك واللياقة" to 2).forEach { (title, idx) ->
                        val active = phoneSquadTab == idx
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) PitchEmeraldDeep else MidnightPitch,
                            border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { phoneSquadTab = idx }
                                .testTag("phone_squad_tab_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(title, style = MaterialTheme.typography.labelMedium, color = if (active) Color.White else TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                when (phoneSquadTab) {
                    0 -> PitchSection(modifier = Modifier.fillMaxWidth().weight(1f))
                    1 -> BenchSection(modifier = Modifier.fillMaxWidth().weight(1f))
                    else -> TacticsSection(modifier = Modifier.fillMaxWidth().weight(1f))
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PitchSection(modifier = Modifier.weight(1.55f).fillMaxHeight())
                BenchSection(modifier = Modifier.weight(0.78f).fillMaxHeight())
                TacticsSection(modifier = Modifier.weight(0.95f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun FitnessMetricBar(label: String, value: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("$value%", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = color)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(CardSurface),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((value / 100f).coerceIn(0.03f, 1f))
                    .fillMaxHeight()
                    .background(color),
            )
        }
    }
}

@Composable
private fun PitchPlayerToken(
    player: Player,
    slotPosCode: String,
    posEval: com.example.data.engine.PositionEvaluation,
    isSelected: Boolean,
    isCaptain: Boolean,
    dutyBadge: String = "",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val famBorder = when (posEval.familiarity) {
        PositionFamiliarity.NATURAL -> PitchEmerald.copy(alpha = 0.78f)
        PositionFamiliarity.ACCOMPLISHED -> BroadcastCyan.copy(alpha = 0.80f)
        PositionFamiliarity.COMPETENT -> WarnAmber.copy(alpha = 0.85f)
        PositionFamiliarity.AWKWARD -> Color(0xFFFF7A2F)
        PositionFamiliarity.UNFAMILIAR -> AlertCrimson
    }
    val borderColor by animateColorAsState(
        when {
            isSelected -> ChampionGold
            player.outMatches > 0 -> AlertCrimson
            else -> famBorder
        },
        label = "tokenBorder",
    )
    val bgColor = if (isSelected) Color(0xFF47370F) else VoidNavy.copy(alpha = 0.90f)
    val fitColor = FitnessColor(player.fitness, player.outMatches > 0)
    val posMismatch = posEval.familiarity.isWarning

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(if (isSelected || posMismatch) 2.dp else 1.2.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${player.rating}",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = RatingColor(player.rating),
            )
            val realPos = PositionSystemEngine.normalizePosCode(player.posCode)
            Text(
                text = buildString {
                    if (isCaptain) append("🅒")
                    if (posMismatch) append("⚠")
                    if (realPos == slotPosCode) {
                        append(realPos)
                    } else {
                        append("$realPos→$slotPosCode")
                    }
                    if (dutyBadge.isNotEmpty()) append("·$dutyBadge")
                },
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (realPos == slotPosCode) 9.sp else 7.5.sp,
                color = when {
                    posMismatch -> AlertCrimson
                    isCaptain -> ChampionGold
                    posEval.familiarity == PositionFamiliarity.COMPETENT -> WarnAmber
                    else -> TextSecondary
                },
                maxLines = 1,
            )
        }
        Text(
            text = GameEngine.shortName(player.name),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(CardSurface),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((player.fitness / 100f).coerceIn(0.1f, 1f))
                    .fillMaxHeight()
                    .background(fitColor),
            )
        }
    }
}

@Composable
private fun BenchPlayerRow(
    player: Player,
    isSelected: Boolean,
    isCaptain: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOut = player.outMatches > 0
    val fitColor = FitnessColor(player.fitness, isOut)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) ChampionGold.copy(alpha = 0.2f) else CardSurface.copy(alpha = 0.9f))
            .border(1.dp, if (isSelected) ChampionGold else CardStroke, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(VoidNavy),
        ) {
            Text(
                text = "${player.rating}",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = RatingColor(player.rating),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = (if (isCaptain) "🅒 " else "") + player.name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) ChampionGold else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = player.posCode,
                    fontFamily = ReadexProFontFamily,
                    fontSize = 10.sp,
                    color = BroadcastCyan,
                )
                Text(
                    text = if (isOut) "${player.outReason.ifEmpty { "مصاب" }} ${player.outMatches}" else "${player.fitness}%",
                    fontFamily = ReadexProFontFamily,
                    fontSize = 10.sp,
                    color = fitColor,
                )
            }
        }
    }
}

@Composable
private fun TacticCycleButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardSurfaceElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, CardStroke),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = PitchEmerald,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
