package com.example.ui.screens.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.PositionFamiliarity
import com.example.data.engine.PositionSystemEngine
import com.example.data.model.Player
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
import com.example.ui.theme.WarnAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerPositionCard(
    player: Player,
    onCorrectPosition: (
        playerId: String,
        newPrimaryPos: String,
        newSecondaryPositions: List<String>,
        newPreferredFoot: String,
        reportNote: String,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by remember(player.id) { mutableStateOf(false) }
    val primaryNorm = remember(player.posCode) { PositionSystemEngine.normalizePosCode(player.posCode) }
    val recommendedRole = remember(player, primaryNorm) {
        PositionSystemEngine.defaultRoleForPlayer(player, primaryNorm)
    }
    val breakdown = remember(player) {
        PositionSystemEngine.fullFamiliarityBreakdown(player).take(6)
    }

    TacticalCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "المراكز والتأقلم والدور",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                if (player.positionVerifiedByUser) {
                    StatPill("مُصحّح يدوياً", accentColor = PitchEmerald)
                }
            }

            val isUnverified = !player.positionVerifiedByUser &&
                (player.positionReportNote == "unverified" || player.preferredFoot == "unverified")
            val footDisplay = when (player.preferredFoot) {
                "يمين", "شمال", "الاتنين" -> player.preferredFoot
                else -> "غير محدد"
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatPill(
                    "${PositionSystemEngine.arabicLabelForPos(primaryNorm)} ($primaryNorm)",
                    accentColor = PitchEmerald,
                )
                player.secondaryPosCodes.forEach { sec ->
                    StatPill(
                        PositionSystemEngine.normalizePosCode(sec),
                        accentColor = BroadcastCyan,
                    )
                }
                StatPill("قدم: $footDisplay", accentColor = if (footDisplay == "غير محدد") WarnAmber else ChampionGold)
                StatPill("دور مقترح: $recommendedRole", accentColor = BroadcastCyan)
                if (isUnverified) {
                    StatPill("غير مُتحقّق", accentColor = WarnAmber)
                }
            }

            if (player.positionReportNote.isNotBlank() && player.positionReportNote != "unverified") {
                Text(
                    text = "ملاحظة التوثيق: ${player.positionReportNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            } else if (isUnverified) {
                Text(
                    text = "المركز الثانوي أو القدم غير متوفرة من المصدر — يمكنك تعديلها يدوياً.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarnAmber,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                breakdown.forEach { eval ->
                    val barColor = familiarityColor(eval.familiarity)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = eval.slotPosCode,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = barColor,
                            modifier = Modifier.widthIn(min = 36.dp),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(CardSurface),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((eval.score / 100f).coerceIn(0.05f, 1f))
                                    .fillMaxHeight()
                                    .background(barColor),
                            )
                        }
                        Text(
                            text = "${eval.familiarity.labelAr} (${eval.score}%)",
                            fontFamily = ReadexProFontFamily,
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { showDialog = true },
                border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = BroadcastCyan.copy(alpha = 0.12f),
                    contentColor = BroadcastCyan,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("correct_position_btn"),
            ) {
                Text(
                    text = "إبلاغ / تصحيح المركز والقدم يدوياً",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    if (showDialog) {
        CorrectPositionDialog(
            player = player,
            onDismiss = { showDialog = false },
            onConfirm = { newPrimary, newSecondaries, newFoot, note ->
                onCorrectPosition(player.id, newPrimary, newSecondaries, newFoot, note)
                showDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CorrectPositionDialog(
    player: Player,
    onDismiss: () -> Unit,
    onConfirm: (String, List<String>, String, String) -> Unit,
) {
    var selectedPrimary by remember(player.id) {
        mutableStateOf(PositionSystemEngine.normalizePosCode(player.posCode))
    }
    val selectedSecondaries = remember(player.id) {
        mutableStateListOf<String>().apply {
            addAll(player.secondaryPosCodes.map { PositionSystemEngine.normalizePosCode(it) })
        }
    }
    var selectedFoot by remember(player.id) {
        mutableStateOf(if (player.preferredFoot in listOf("يمين", "شمال", "الاتنين")) player.preferredFoot else "يمين")
    }
    var note by remember(player.id) { mutableStateOf(if (player.positionReportNote == "unverified") "" else player.positionReportNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightPitch,
        title = {
            Text(
                text = "تصحيح مركز ${player.name}",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("المركز الأساسي:", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PositionSystemEngine.CANONICAL_POSITIONS.forEach { pos ->
                        val active = pos == selectedPrimary
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) PitchEmeraldDeep else CardSurface,
                            border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedPrimary = pos
                                    selectedSecondaries.remove(pos)
                                    if (pos == "GK") selectedSecondaries.clear()
                                },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = pos,
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (active) Color.White else TextSecondary,
                                )
                            }
                        }
                    }
                }

                if (selectedPrimary != "GK") {
                    Text(
                        "المراكز الثانوية (حتى 4):",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PositionSystemEngine.OUTFIELD_POSITIONS
                            .filter { it != selectedPrimary }
                            .forEach { pos ->
                                val chosen = pos in selectedSecondaries
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (chosen) BroadcastCyan.copy(alpha = 0.25f) else CardSurface,
                                    border = BorderStroke(1.dp, if (chosen) BroadcastCyan else CardStroke),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (chosen) selectedSecondaries.remove(pos)
                                            else if (selectedSecondaries.size < 4) selectedSecondaries.add(pos)
                                        },
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = pos,
                                            fontFamily = ReadexProFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = if (chosen) Color.White else TextSecondary,
                                        )
                                    }
                                }
                            }
                    }
                }

                Text("القدم المفضلة:", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("يمين", "شمال", "الاتنين").forEach { foot ->
                        val active = foot == selectedFoot
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) ChampionGold.copy(alpha = 0.25f) else CardSurface,
                            border = BorderStroke(1.dp, if (active) ChampionGold else CardStroke),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedFoot = foot },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = foot,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) ChampionGold else TextSecondary,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(180) },
                    label = { Text("سبب التصحيح / ملاحظة (اختياري)") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("position_report_note_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedPrimary, selectedSecondaries.toList(), selectedFoot, note) },
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.height(48.dp).testTag("save_position_correction_btn"),
            ) {
                Text("حفظ التصحيح", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp),
            ) {
                Text("إلغاء", color = TextSecondary)
            }
        },
    )
}

private fun familiarityColor(fam: PositionFamiliarity): Color = when (fam) {
    PositionFamiliarity.NATURAL -> PitchEmerald
    PositionFamiliarity.ACCOMPLISHED -> BroadcastCyan
    PositionFamiliarity.COMPETENT -> WarnAmber
    PositionFamiliarity.AWKWARD -> Color(0xFFFF7A2F)
    PositionFamiliarity.UNFAMILIAR -> AlertCrimson
}
