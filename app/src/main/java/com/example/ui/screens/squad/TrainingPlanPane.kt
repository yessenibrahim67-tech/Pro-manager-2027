package com.example.ui.screens.squad

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.GameEngine
import com.example.data.engine.SquadDevelopmentEngine
import com.example.data.model.GameState
import com.example.data.model.IndividualTrainingFocus
import com.example.data.model.Player
import com.example.data.model.TrainingSessionType
import com.example.ui.components.StatPill
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDeep
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarnAmber
import kotlin.math.roundToInt

@Composable
fun TrainingPlanPane(
    game: GameState,
    selectedPlayer: Player?,
    onSetWeeklySession: (Int, TrainingSessionType) -> Unit,
    onSetIndividualFocus: (String, IndividualTrainingFocus) -> Unit,
    onStartPositionTraining: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dev = game.squadDev
    val plan = dev?.weeklyPlan?.takeIf { it.size == 7 } ?: SquadDevelopmentEngine.defaultWeeklyPlan()
    val loadScore = SquadDevelopmentEngine.computeWeeklyLoadScore(plan)
    val loadColor = when {
        loadScore >= 78 -> AlertCrimson
        loadScore >= 64 -> WarnAmber
        else -> PitchEmerald
    }
    val coachMult = SquadDevelopmentEngine.coachQualityMultiplier(game)
    val familiarity = (dev?.tacticalFamiliarity ?: 68f).roundToInt()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Load & Coach quality summary
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CardSurfaceElevated,
            border = BorderStroke(1.dp, loadColor.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "حمل الأسبوع",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                    StatPill(text = "$loadScore/100", accentColor = loadColor)
                }
                Text(
                    text = SquadDevelopmentEngine.overloadRiskLabel(loadScore),
                    fontSize = 11.sp,
                    color = loadColor,
                    fontWeight = FontWeight.SemiBold,
                )
                LinearProgressIndicator(
                    progress = { (loadScore / 100f).coerceIn(0f, 1f) },
                    color = loadColor,
                    trackColor = VoidNavy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StatPill(
                        text = "المدربون ×${String.format(java.util.Locale.US, "%.2f", coachMult)}",
                        accentColor = ChampionGold,
                    )
                    StatPill(
                        text = "انسجام $familiarity%",
                        accentColor = BroadcastCyan,
                    )
                }
            }
        }

        // 7-day weekly session cycler
        Text(
            text = "الجدول الأسبوعي (اضغط لتغيير الحصة)",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
        val allSessions = TrainingSessionType.entries
        plan.forEachIndexed { dayIdx, session ->
            val dayName = SquadDevelopmentEngine.DAY_LABELS.getOrElse(dayIdx) { "اليوم ${dayIdx + 1}" }
            val sessionColor = when (session) {
                TrainingSessionType.RECOVERY -> BroadcastCyan
                TrainingSessionType.PHYSICAL -> WarnAmber
                TrainingSessionType.TACTICAL -> PitchEmerald
                TrainingSessionType.ATTACK -> ChampionGold
                TrainingSessionType.DEFENSE -> Color(0xFF93C5FD)
                TrainingSessionType.SET_PIECES -> Color(0xFFC4B5FD)
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, sessionColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        val next = allSessions[(allSessions.indexOf(session) + 1) % allSessions.size]
                        onSetWeeklySession(dayIdx, next)
                    }
                    .testTag("training_day_$dayIdx"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = dayName,
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${session.emoji} ${session.label}",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = sessionColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Individual focus & new position training for selected player
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "التطوير الفردي وتدريب مركز جديد",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
        if (selectedPlayer == null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, CardStroke),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "اختر لاعباً من الملعب أو الدكة لتعديل تركيزه الفردي أو تدريبه على مركز جديد.",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(10.dp),
                )
            }
        } else {
            val currentFocus = dev?.individualFocuses?.get(selectedPlayer.id) ?: IndividualTrainingFocus.BALANCED
            val focuses = IndividualTrainingFocus.entries
            val posJob = dev?.positionTraining?.get(selectedPlayer.id)
            val candidatePositions = SquadDevelopmentEngine.POSITION_CODES.filter {
                it != selectedPlayer.posCode && it !in selectedPlayer.secondaryPosCodes && it != "GK"
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CardSurfaceElevated,
                border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = GameEngine.shortName(selectedPlayer.name),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                        val secText = if (selectedPlayer.secondaryPosCodes.isNotEmpty()) {
                            " + ${selectedPlayer.secondaryPosCodes.joinToString("/")}"
                        } else ""
                        StatPill("${selectedPlayer.posCode}$secText", accentColor = BroadcastCyan)
                    }

                    // Individual focus selector
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PitchEmeraldDeep.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, PitchEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val next = focuses[(focuses.indexOf(currentFocus) + 1) % focuses.size]
                                onSetIndividualFocus(selectedPlayer.id, next)
                            }
                            .testTag("individual_focus_btn"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("التركيز:", fontSize = 11.sp, color = TextSecondary)
                            Text(
                                text = currentFocus.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                    Text(
                        text = currentFocus.statHint,
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )

                    // New position training
                    if (posJob != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "تدريب مركز: ${posJob.targetPosCode}",
                                    fontSize = 11.sp,
                                    color = ChampionGold,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${posJob.progress}%",
                                    fontSize = 11.sp,
                                    color = ChampionGold,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(VoidNavy),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((posJob.progress / 100f).coerceIn(0.05f, 1f))
                                        .fillMaxHeight()
                                        .background(ChampionGold),
                                )
                            }
                        }
                    }

                    if (selectedPlayer.group != "حارس" && candidatePositions.isNotEmpty()) {
                        val nextTarget = posJob?.let { cur ->
                            val idx = candidatePositions.indexOf(cur.targetPosCode)
                            candidatePositions[(idx + 1) % candidatePositions.size]
                        } ?: candidatePositions.first()
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onStartPositionTraining(selectedPlayer.id, nextTarget) }
                                .testTag("position_training_btn"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (posJob != null) "تغيير المركز المستهدف" else "بدء تدريب مركز جديد",
                                    fontSize = 11.sp,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = nextTarget,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ChampionGold,
                                )
                            }
                        }
                    }
                }
            }
        }

        val lastNote = dev?.lastTrainingNote
        if (!lastNote.isNullOrBlank()) {
            Text(
                text = lastNote,
                fontSize = 10.sp,
                color = TextSecondary,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
