package com.example.ui.screens.match

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.GameConstants
import com.example.data.engine.GameEngine
import com.example.data.model.HighlightStepKind
import com.example.data.model.LiveMatchSession
import com.example.data.model.LivePlayerState
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.MidnightPitch
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurfDark
import com.example.ui.theme.TurfLight
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarnAmber
import kotlin.math.sin

@Composable
fun LivePitchStage(
    session: LiveMatchSession,
    modifier: Modifier = Modifier,
) {
    val highlight = session.activeHighlight
    val currentFrame = highlight?.frames?.getOrNull(highlight.currentFrameIndex)
    val speedAnimMs = when (session.speedMultiplier) {
        4 -> 180
        2 -> 320
        else -> 480
    }

    val targetBallX = currentFrame?.ballX ?: session.ambientBallX
    val targetBallY = currentFrame?.ballY ?: session.ambientBallY

    val animBallX by animateFloatAsState(
        targetValue = targetBallX,
        animationSpec = tween(durationMillis = speedAnimMs, easing = FastOutSlowInEasing),
        label = "ballX",
    )
    val animBallY by animateFloatAsState(
        targetValue = targetBallY,
        animationSpec = tween(durationMillis = speedAnimMs, easing = FastOutSlowInEasing),
        label = "ballY",
    )

    val infinite = rememberInfiniteTransition(label = "pitchPulse")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    val homeColor = Color(session.homeColorHex)
    val awayColor = Color(session.awayColorHex)

    // Convert vertical formation spots (GK at y=0.88 -> ST at y=0.12) into horizontal pitch coords
    val homeFormation = if (session.mySideIndex == 0) session.liveFormationIndex else 0
    val awayFormation = if (session.mySideIndex == 1) session.liveFormationIndex else 0

    val homeMentalityShift = if (session.mySideIndex == 0) (session.liveMentalityIndex - 2) * 0.04f else 0f
    val awayMentalityShift = if (session.mySideIndex == 1) (session.liveMentalityIndex - 2) * 0.04f else 0f
    val homePressShift = if (session.mySideIndex == 0 && session.livePressingIndex in 2..3) 0.03f else 0f
    val awayPressShift = if (session.mySideIndex == 1 && session.livePressingIndex in 2..3) 0.03f else 0f

    val ballPullX = (animBallX - 0.5f) * 0.16f
    val ballPullY = (animBallY - 0.5f) * 0.10f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MidnightPitch)
            .border(
                width = 1.5.dp,
                color = when {
                    currentFrame?.triggerNetRipple == true -> ChampionGold
                    highlight != null -> PitchEmerald.copy(alpha = 0.8f)
                    else -> CardStroke
                },
                shape = RoundedCornerShape(18.dp),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padX = size.width * 0.045f
            val padY = size.height * 0.075f
            val pW = size.width - padX * 2f
            val pH = size.height - padY * 2f

            fun px(nx: Float): Float = padX + nx.coerceIn(0f, 1f) * pW
            fun py(ny: Float): Float = padY + ny.coerceIn(0f, 1f) * pH

            // 1. Mowed emerald broadcast turf stripes
            drawRect(color = Color(0xFF0A1F15))
            val stripeCount = 10
            val stripeW = pW / stripeCount
            for (i in 0 until stripeCount) {
                val c = if (i % 2 == 0) TurfDark else TurfLight
                drawRect(
                    color = c.copy(alpha = 0.88f),
                    topLeft = Offset(padX + i * stripeW, padY),
                    size = Size(stripeW + 0.5f, pH),
                )
            }

            // Stadium overhead spotlight glow & subtle dark vignette
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2835FFA9), Color.Transparent, Color(0x7004090F)),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.width * 0.68f,
                ),
            )

            // 2. Crisp tactical pitch chalk lines
            val lineColor = Color.White.copy(alpha = 0.55f)
            val lineW = 2.dp.toPx()
            drawRoundRect(
                color = lineColor,
                topLeft = Offset(padX, padY),
                size = Size(pW, pH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = lineW),
            )
            // Halfway line
            drawLine(lineColor, Offset(px(0.5f), padY), Offset(px(0.5f), padY + pH), strokeWidth = lineW)
            // Center circle & spot
            val centerR = pH * 0.19f
            drawCircle(lineColor, radius = centerR, center = Offset(px(0.5f), py(0.5f)), style = Stroke(width = lineW))
            drawCircle(lineColor, radius = 3.5.dp.toPx(), center = Offset(px(0.5f), py(0.5f)))

            // Left & right penalty boxes
            val penW = pW * 0.155f
            val penH = pH * 0.56f
            val penTop = padY + (pH - penH) / 2f
            drawRect(lineColor, topLeft = Offset(padX, penTop), size = Size(penW, penH), style = Stroke(width = lineW))
            drawRect(lineColor, topLeft = Offset(padX + pW - penW, penTop), size = Size(penW, penH), style = Stroke(width = lineW))

            // 6-yard boxes
            val sixW = pW * 0.055f
            val sixH = pH * 0.28f
            val sixTop = padY + (pH - sixH) / 2f
            drawRect(lineColor, topLeft = Offset(padX, sixTop), size = Size(sixW, sixH), style = Stroke(width = lineW))
            drawRect(lineColor, topLeft = Offset(padX + pW - sixW, sixTop), size = Size(sixW, sixH), style = Stroke(width = lineW))

            // Penalty spots
            drawCircle(lineColor, radius = 2.5.dp.toPx(), center = Offset(padX + pW * 0.105f, py(0.5f)))
            drawCircle(lineColor, radius = 2.5.dp.toPx(), center = Offset(padX + pW * 0.895f, py(0.5f)))

            // Goals & Nets (left & right)
            val goalW = pW * 0.025f
            val goalH = pH * 0.18f
            val goalTop = padY + (pH - goalH) / 2f
            val leftRipple = currentFrame?.triggerNetRipple == true && currentFrame.attackingSide == 1
            val rightRipple = currentFrame?.triggerNetRipple == true && currentFrame.attackingSide == 0
            val rippleShift = sin(pulse * Math.PI.toFloat() * 4f) * 5.dp.toPx()

            drawRect(
                color = if (leftRipple) ChampionGold.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.22f),
                topLeft = Offset(padX - goalW + if (leftRipple) rippleShift else 0f, goalTop),
                size = Size(goalW, goalH),
            )
            drawRect(
                color = if (leftRipple) ChampionGold else Color.White.copy(alpha = 0.85f),
                topLeft = Offset(padX - goalW + if (leftRipple) rippleShift else 0f, goalTop),
                size = Size(goalW, goalH),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawRect(
                color = if (rightRipple) ChampionGold.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.22f),
                topLeft = Offset(padX + pW, goalTop),
                size = Size(goalW + if (rightRipple) rippleShift else 0f, goalH),
            )
            drawRect(
                color = if (rightRipple) ChampionGold else Color.White.copy(alpha = 0.85f),
                topLeft = Offset(padX + pW, goalTop),
                size = Size(goalW + if (rightRipple) rippleShift else 0f, goalH),
                style = Stroke(width = 2.dp.toPx()),
            )

            // Subtle attack danger glow zone on highlight
            if (currentFrame != null && currentFrame.stepKind in listOf(HighlightStepKind.PASS, HighlightStepKind.CROSS, HighlightStepKind.SHOT, HighlightStepKind.GOAL_NET)) {
                val dangerCenter = Offset(px(if (currentFrame.attackingSide == 0) 0.90f else 0.10f), py(0.5f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (currentFrame.stepKind == HighlightStepKind.GOAL_NET) ChampionGold else PitchEmerald).copy(alpha = 0.26f + pulse * 0.1f),
                            Color.Transparent,
                        ),
                        center = dangerCenter,
                        radius = pH * 0.45f,
                    ),
                    radius = pH * 0.45f,
                    center = dangerCenter,
                )
            }

            // 3. Home & Away Players dynamically positioned according to live formation, mentality, red cards, injuries
            val homeSpots = GameConstants.FORMATIONS[homeFormation.coerceIn(GameConstants.FORMATIONS.indices)].spots
            val awaySpots = GameConstants.FORMATIONS[awayFormation.coerceIn(GameConstants.FORMATIONS.indices)].spots

            val onPitchHome = session.liveHomePlayers.filter { it.isOnPitch && !it.redCard }
            val onPitchAway = session.liveAwayPlayers.filter { it.isOnPitch && !it.redCard }

            onPitchHome.forEach { p ->
                val spot = homeSpots.getOrElse(p.slotIndex.coerceIn(0, 10)) { homeSpots.firstOrNull() ?: return@forEach }
                val isGk = p.slotIndex == 0 || p.group == "حارس"
                // Map vertical spot (GK=0.88 -> 0.06 left, ST=0.12 -> 0.78 right)
                val baseX = if (isGk) 0.055f else ((1f - spot.y) * 0.80f + 0.04f + homeMentalityShift + homePressShift + ballPullX).coerceIn(0.11f, 0.88f)
                val baseY = if (isGk) {
                    if (currentFrame != null && currentFrame.attackingSide == 1 && currentFrame.stepKind in listOf(HighlightStepKind.SHOT, HighlightStepKind.SAVE, HighlightStepKind.GOAL_NET)) {
                        currentFrame.keeperDiveY
                    } else 0.5f
                } else (spot.x + ballPullY * 0.65f).coerceIn(0.08f, 0.92f)

                val isActor = currentFrame != null && currentFrame.attackingSide == 0 && p.name == currentFrame.actorName
                val finalX = if (isActor) currentFrame.actorX else baseX
                val finalY = if (isActor) currentFrame.actorY else baseY

                drawPlayerNode(
                    center = Offset(px(finalX), py(finalY)),
                    player = p,
                    teamColor = homeColor,
                    isMyTeam = session.mySideIndex == 0,
                    isHighlighted = isActor,
                    pulse = pulse,
                )
            }

            onPitchAway.forEach { p ->
                val spot = awaySpots.getOrElse(p.slotIndex.coerceIn(0, 10)) { awaySpots.firstOrNull() ?: return@forEach }
                val isGk = p.slotIndex == 0 || p.group == "حارس"
                // Away attacks LEFT (GK on right x=0.945)
                val baseX = if (isGk) 0.945f else (spot.y * 0.80f + 0.14f - awayMentalityShift - awayPressShift + ballPullX).coerceIn(0.12f, 0.89f)
                val baseY = if (isGk) {
                    if (currentFrame != null && currentFrame.attackingSide == 0 && currentFrame.stepKind in listOf(HighlightStepKind.SHOT, HighlightStepKind.SAVE, HighlightStepKind.GOAL_NET)) {
                        currentFrame.keeperDiveY
                    } else 0.5f
                } else ((1f - spot.x) + ballPullY * 0.65f).coerceIn(0.08f, 0.92f)

                val isActor = currentFrame != null && currentFrame.attackingSide == 1 && p.name == currentFrame.actorName
                val finalX = if (isActor) currentFrame.actorX else baseX
                val finalY = if (isActor) currentFrame.actorY else baseY

                drawPlayerNode(
                    center = Offset(px(finalX), py(finalY)),
                    player = p,
                    teamColor = awayColor,
                    isMyTeam = session.mySideIndex == 1,
                    isHighlighted = isActor,
                    pulse = pulse,
                )
            }

            // 4. Pass line or Shot laser arc
            if (currentFrame != null) {
                val start = Offset(px(currentFrame.actorX), py(currentFrame.actorY))
                val end = Offset(px(currentFrame.targetX), py(currentFrame.targetY))
                if (currentFrame.showPassLine) {
                    drawLine(
                        color = BroadcastCyan.copy(alpha = 0.85f),
                        start = start,
                        end = end,
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                    )
                    drawCircle(BroadcastCyan.copy(alpha = 0.45f), radius = 12.dp.toPx(), center = end, style = Stroke(width = 1.5.dp.toPx()))
                }
                if (currentFrame.showShotArc) {
                    val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f - 16.dp.toPx())
                    val shotPath = Path().apply {
                        moveTo(start.x, start.y)
                        quadraticTo(mid.x, mid.y, end.x, end.y)
                    }
                    val arcColor = if (currentFrame.stepKind == HighlightStepKind.GOAL_NET) ChampionGold else AlertCrimson
                    drawPath(shotPath, color = arcColor.copy(alpha = 0.9f), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                }
                if (currentFrame.stepKind == HighlightStepKind.FOUL_CARD) {
                    val fc = Offset(px(currentFrame.ballX), py(currentFrame.ballY))
                    drawCircle(
                        color = if (highlight.causesRedCard) AlertCrimson else ChampionGold,
                        radius = (12.dp.toPx() + pulse * 12.dp.toPx()),
                        center = fc,
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                }
                if (currentFrame.offsideLineX != null) {
                    val ox = px(currentFrame.offsideLineX)
                    drawLine(
                        color = AlertCrimson.copy(alpha = 0.85f),
                        start = Offset(ox, padY),
                        end = Offset(ox, padY + pH),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                    )
                }
                if (currentFrame.stepKind == HighlightStepKind.VAR_CHECK || currentFrame.isVarReview) {
                    drawRect(
                        color = BroadcastCyan.copy(alpha = 0.14f + pulse * 0.08f),
                        topLeft = Offset(padX, padY),
                        size = Size(pW, pH),
                    )
                }
                if (currentFrame.stepKind == HighlightStepKind.INJURY_STOP) {
                    val ic = Offset(px(currentFrame.ballX), py(currentFrame.ballY))
                    drawCircle(
                        color = AlertCrimson.copy(alpha = 0.85f),
                        radius = (10.dp.toPx() + pulse * 14.dp.toPx()),
                        center = ic,
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                }
            }

            // 5. The Ball with subtle glow & shadow + shockwave on goal!
            val ballCenter = Offset(px(animBallX), py(animBallY))
            if (currentFrame?.triggerNetRipple == true) {
                drawCircle(
                    color = ChampionGold.copy(alpha = 0.7f * (1f - pulse * 0.5f)),
                    radius = (14.dp.toPx() + pulse * 26.dp.toPx()),
                    center = ballCenter,
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
            drawCircle(Color.Black.copy(alpha = 0.45f), radius = 6.dp.toPx(), center = ballCenter + Offset(1.5f, 2f))
            drawCircle(Color.White.copy(alpha = 0.35f), radius = 9.dp.toPx(), center = ballCenter)
            drawCircle(Color.White, radius = 5.2.dp.toPx(), center = ballCenter)
            drawCircle(VoidNavy, radius = 5.2.dp.toPx(), center = ballCenter, style = Stroke(width = 1.2.dp.toPx()))
        }

        // Top corner direction tags aligned with Canvas Ltr coordinates (home defends left, away defends right)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PitchSideTag(
                        name = session.homeTeamName,
                        color = homeColor,
                        reds = session.stats.homeReds,
                        formation = GameConstants.FORMATIONS[homeFormation.coerceIn(GameConstants.FORMATIONS.indices)].name,
                    )
                    if (session.isReplaying) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BroadcastCyan.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, BroadcastCyan),
                        ) {
                            Text(
                                text = "⏪ إعادة اللقطة",
                                color = BroadcastCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    } else if (session.isPaused) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = WarnAmber.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, WarnAmber),
                        ) {
                            Text(
                                text = "⏸ متوقف مؤقتاً",
                                color = WarnAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    PitchSideTag(
                        name = session.awayTeamName,
                        color = awayColor,
                        reds = session.stats.awayReds,
                        formation = GameConstants.FORMATIONS[awayFormation.coerceIn(GameConstants.FORMATIONS.indices)].name,
                    )
                }
            }
        }

        // Bottom live highlight commentary bar floating over pitch edge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            val captionText = currentFrame?.lineText
                ?: if (session.isPaused && session.forcedPauseReason != null) session.forcedPauseReason
                else if (session.isPaused) "المباراة متوقفة — يمكنك تعديل الخطة أو التبديل أو التحدث مع اللاعبين"
                else "اللعب مستمر في وسط الملعب — ${if (session.stats.homePossessionPct >= 50) session.homeTeamName else session.awayTeamName} يتحكم بالإيقاع"

            val badgeColor = when (currentFrame?.stepKind) {
                HighlightStepKind.GOAL_NET -> ChampionGold
                HighlightStepKind.VAR_CHECK -> BroadcastCyan
                HighlightStepKind.PENALTY -> ChampionGold
                HighlightStepKind.SHOT, HighlightStepKind.DEFLECTION, HighlightStepKind.SAVE, HighlightStepKind.WOODWORK -> AlertCrimson
                HighlightStepKind.PASS, HighlightStepKind.THROUGH_BALL, HighlightStepKind.CROSS, HighlightStepKind.DRIBBLE, HighlightStepKind.CORNER, HighlightStepKind.FREE_KICK -> BroadcastCyan
                HighlightStepKind.OFFSIDE, HighlightStepKind.TACKLE, HighlightStepKind.INJURY_STOP, HighlightStepKind.FOUL_CARD -> WarnAmber
                HighlightStepKind.THROW_IN -> PitchEmerald
                else -> PitchEmerald
            }
            val badgeLabel = when (currentFrame?.stepKind) {
                HighlightStepKind.GOAL_NET -> "هدف!"
                HighlightStepKind.VAR_CHECK -> "VAR"
                HighlightStepKind.PENALTY -> "ركلة جزاء"
                HighlightStepKind.FREE_KICK -> "ركلة حرة"
                HighlightStepKind.CORNER -> "ركنية"
                HighlightStepKind.THROW_IN -> "رمية تماس"
                HighlightStepKind.OFFSIDE -> "تسلل"
                HighlightStepKind.DEFLECTION -> "ارتداد"
                HighlightStepKind.TACKLE -> "افتكاك"
                HighlightStepKind.THROUGH_BALL -> "بينية"
                HighlightStepKind.SHOT -> "تسديدة"
                HighlightStepKind.SAVE -> "تصدي"
                HighlightStepKind.WOODWORK -> "عارضة"
                HighlightStepKind.MISS -> "فرصة ضائعة"
                HighlightStepKind.PASS, HighlightStepKind.CROSS -> "هجمة خطيرة"
                HighlightStepKind.DRIBBLE -> "اختراق"
                HighlightStepKind.FOUL_CARD -> "خطأ"
                HighlightStepKind.INJURY_STOP -> "إصابة"
                HighlightStepKind.BUILD_UP -> "بناء هجمة"
                null -> if (session.isPaused) "إيقاف" else "مباشر"
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(VoidNavy.copy(alpha = 0.86f))
                    .border(1.dp, badgeColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.22f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = badgeLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        maxLines = 1,
                    )
                }
                Text(
                    text = captionText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (currentFrame != null) FontWeight.Bold else FontWeight.Normal,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                AnimatedVisibility(
                    visible = currentFrame != null && highlight.causesShot && highlight.currentFrameIndex >= 2 && highlight.xg > 0.0,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Text(
                        text = "xG ${String.format("%.2f", highlight?.xg ?: 0.0)}",
                        fontFamily = ReadexProFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ChampionGold,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawPlayerNode(
    center: Offset,
    player: LivePlayerState,
    teamColor: Color,
    isMyTeam: Boolean,
    isHighlighted: Boolean,
    pulse: Float,
) {
    val baseR = if (isHighlighted) 10.5.dp.toPx() else 8.dp.toPx()

    if (isHighlighted) {
        drawCircle(
            color = ChampionGold.copy(alpha = 0.35f + pulse * 0.2f),
            radius = baseR + 5.5.dp.toPx(),
            center = center,
        )
    }

    if (player.injured) {
        drawCircle(
            color = AlertCrimson.copy(alpha = 0.85f),
            radius = baseR + 3.dp.toPx() + pulse * 3.dp.toPx(),
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
    }

    // Stamina arc around user team dots
    if (isMyTeam) {
        val stamColor = when {
            player.stamina >= 70f -> PitchEmerald
            player.stamina >= 48f -> ChampionGold
            else -> AlertCrimson
        }
        drawArc(
            color = stamColor,
            startAngle = -90f,
            sweepAngle = (player.stamina / 100f).coerceIn(0f, 1f) * 360f,
            useCenter = false,
            topLeft = Offset(center.x - baseR - 2.dp.toPx(), center.y - baseR - 2.dp.toPx()),
            size = Size((baseR + 2.dp.toPx()) * 2f, (baseR + 2.dp.toPx()) * 2f),
            style = Stroke(width = 1.8.dp.toPx()),
        )
    }

    // Player body circle
    drawCircle(color = VoidNavy.copy(alpha = 0.4f), radius = baseR + 0.5.dp.toPx(), center = center + Offset(1f, 1.5f))
    drawCircle(color = teamColor, radius = baseR, center = center)
    drawCircle(
        color = if (isHighlighted) ChampionGold else Color.White.copy(alpha = 0.85f),
        radius = baseR,
        center = center,
        style = Stroke(width = if (isHighlighted) 2.2.dp.toPx() else 1.2.dp.toPx()),
    )

    // Yellow card pip
    if (player.yellowCards > 0) {
        drawRect(
            color = ChampionGold,
            topLeft = Offset(center.x + baseR * 0.55f, center.y - baseR * 1.15f),
            size = Size(5.dp.toPx(), 6.5.dp.toPx()),
        )
    }
}

@Composable
private fun PitchSideTag(
    name: String,
    color: Color,
    reds: Int,
    formation: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(VoidNavy.copy(alpha = 0.72f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(
            text = "${GameEngine.shortName(name)} ($formation)",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
        )
        if (reds > 0) {
            Text(
                text = "🟥$reds",
                fontSize = 9.sp,
                color = AlertCrimson,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun MomentumWaveBar(
    timeline: List<Float>,
    homeColor: Color,
    awayColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(VoidNavy.copy(alpha = 0.78f))
            .border(1.dp, CardStroke.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("مؤشر الزخم والضغط", fontSize = 9.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
            Text("0' — 90'", fontSize = 9.sp, color = TextSecondary, fontFamily = ReadexProFontFamily)
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
            val midY = size.height / 2f
            drawLine(CardStroke, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1.dp.toPx())
            if (timeline.isEmpty()) return@Canvas
            val totalSlots = maxOf(timeline.size, 45)
            val barW = (size.width / totalSlots).coerceAtLeast(2f)
            timeline.forEachIndexed { idx, v ->
                val x = idx * barW
                val amp = (v.coerceIn(-1f, 1f)) * (size.height * 0.48f)
                if (amp >= 0f) {
                    drawRect(
                        color = homeColor.copy(alpha = 0.85f),
                        topLeft = Offset(x, midY - amp),
                        size = Size((barW - 1f).coerceAtLeast(1.5f), amp),
                    )
                } else {
                    drawRect(
                        color = awayColor.copy(alpha = 0.85f),
                        topLeft = Offset(x, midY),
                        size = Size((barW - 1f).coerceAtLeast(1.5f), -amp),
                    )
                }
            }
        }
    }
}
