package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.data.engine.AssistantAndPlanEngine
import com.example.data.engine.GameConstants
import com.example.data.model.DelegationSettings
import com.example.data.model.GameState
import com.example.data.model.MatchPlanRule
import com.example.data.model.MatchPlanTrigger
import com.example.data.model.OppositionInstruction
import com.example.ui.components.StatPill
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.MidnightPitch
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDark
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarnAmber

// ============================================================================
// #2 — DELEGATION (التفويض للمساعد الفني)
// ============================================================================

@Composable
fun DelegationPane(
    game: GameState,
    onUpdateDelegation: ((DelegationSettings) -> DelegationSettings) -> Unit,
    onRunAssistantNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val del = game.delegation
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MidnightPitch.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("delegation_header_card"),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PitchEmeraldDark),
                ) {
                    Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = PitchEmerald, modifier = Modifier.size(26.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "التفويض للمساعد الفني",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = TextPrimary,
                    )
                    Text(
                        text = if (del.lastAssistantReport.isNotBlank()) "آخر تقرير: ${del.lastAssistantReport}"
                        else "فوّض المهام الروتينية لمساعدك للتفرغ للتكتيك والمباريات.",
                        color = if (del.lastAssistantReport.isNotBlank()) BroadcastCyan else TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatPill(text = "${del.activeCount} / 4 مفعّلة", accentColor = PitchEmerald)
                    StatPill(text = "أُنجز: ${del.actionsHandledCount}", accentColor = ChampionGold)
                }
            }
        }

        DelegationToggleCard(
            title = "إدارة المباريات الودية",
            subtitle = "يلعب المساعد الوديات المجدولة ويرسل لك النتيجة وتأثير المعنويات في البريد.",
            icon = Icons.Filled.SportsSoccer,
            accent = PitchEmerald,
            checked = del.friendliesToAssistant,
            testTag = "delegation_friendlies_switch",
            onCheckedChange = { on -> onUpdateDelegation { it.copy(friendliesToAssistant = on) } },
        )
        DelegationToggleCard(
            title = "تجديد عقود الشباب (تحت 21)",
            subtitle = "يجدد المساعد تلقائياً عقود اللاعبين الشباب التي ينتهي عقدها خلال عام إلى 3 مواسم.",
            icon = Icons.Filled.School,
            accent = ChampionGold,
            checked = del.youthContractsToAssistant,
            testTag = "delegation_youth_contracts_switch",
            onCheckedChange = { on -> onUpdateDelegation { it.copy(youthContractsToAssistant = on) } },
        )
        DelegationToggleCard(
            title = "إدارة التدريب والأحمال",
            subtitle = "يحافظ المساعد يومياً على الجاهزية البدنية وحدّة المباريات لجميع اللاعبين الجاهزين.",
            icon = Icons.Filled.FitnessCenter,
            accent = BroadcastCyan,
            checked = del.trainingToAssistant,
            testTag = "delegation_training_switch",
            onCheckedChange = { on -> onUpdateDelegation { it.copy(trainingToAssistant = on) } },
        )
        DelegationToggleCard(
            title = "المؤتمرات الصحفية",
            subtitle = "يتولى المساعد الرد بتصريحات متوازنة على أسئلة ما قبل المباريات وبعدها تلقائياً.",
            icon = Icons.Filled.Mic,
            accent = WarnAmber,
            checked = del.pressToAssistant,
            testTag = "delegation_press_switch",
            onCheckedChange = { on -> onUpdateDelegation { it.copy(pressToAssistant = on) } },
        )

        Button(
            onClick = onRunAssistantNow,
            enabled = del.activeCount > 0,
            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = VoidNavy),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("delegation_run_now_btn"),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text("تنفيذ مهام المساعد الآن", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun DelegationToggleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, if (checked) accent.copy(alpha = 0.65f) else CardStroke),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = TextSecondary, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = VoidNavy,
                    checkedTrackColor = accent,
                ),
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}

// ============================================================================
// #3 — OPPOSITION INSTRUCTIONS (تعليمات الخصم)
// ============================================================================

@Composable
fun OppositionInstructionsPane(
    game: GameState,
    onToggleInstruction: (targetName: String, posCode: String, clubName: String, field: String) -> Unit,
    onAutoTargetTopThree: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val oppTeam = remember(game.round, game.teams, game.myClubIndex) {
        AssistantAndPlanEngine.nextScheduledOpponent(game)
    }
    val oppPlayers = remember(oppTeam) {
        oppTeam?.players?.sortedByDescending { it.rating }?.take(11).orEmpty()
    }
    val instrMap = remember(game.oppositionInstructions) {
        game.oppositionInstructions.associateBy { it.targetPlayerName }
    }
    val activePlayersCount = game.oppositionInstructions.count { it.hasAnyActive }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = VoidNavy.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("opposition_header_card"),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = oppTeam?.let { "الخصم القادم: ${it.club}" } ?: "لا توجد مباراة قادمة",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    StatPill(text = "مراقَب: $activePlayersCount", accentColor = BroadcastCyan)
                }
                Text(
                    text = "المراقبة اللصيقة (-9% خطورة) • الضغط الشرس (-7% خطورة، +أخطاء) • القدم الضعيفة (-8% دقة).",
                    color = TextSecondary,
                    fontSize = 9.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { oppTeam?.let { onAutoTargetTopThree(it.club) } },
                        enabled = oppTeam != null,
                        border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("opp_auto_top3_btn"),
                    ) {
                        Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = PitchEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("أخطر 3 تلقائياً", color = PitchEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onClearAll,
                        enabled = activePlayersCount > 0,
                        border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("opp_clear_all_btn"),
                    ) {
                        Icon(Icons.Filled.ClearAll, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مسح", color = AlertCrimson, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        oppPlayers.forEachIndexed { idx, p ->
            val current = instrMap[p.name] ?: OppositionInstruction(p.name, p.posCode, oppTeam?.club.orEmpty())
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = VoidNavy.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, if (current.hasAnyActive) BroadcastCyan.copy(alpha = 0.55f) else CardStroke),
                modifier = Modifier.fillMaxWidth().testTag("opp_player_row_$idx"),
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(CardSurface),
                        ) {
                            Text(p.posCode, color = ChampionGold, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Text(
                            text = p.name,
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${p.rating} • ${p.preferredFoot}",
                            color = TextSecondary,
                            fontSize = 10.sp,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OppToggleChip("مراقبة", current.tightMarking, PitchEmerald, Modifier.weight(1f), "opp_mark_$idx") {
                            onToggleInstruction(p.name, p.posCode, oppTeam?.club.orEmpty(), "tightMarking")
                        }
                        OppToggleChip("ضغط", current.hardPressing, WarnAmber, Modifier.weight(1f), "opp_press_$idx") {
                            onToggleInstruction(p.name, p.posCode, oppTeam?.club.orEmpty(), "hardPressing")
                        }
                        OppToggleChip("ضعيفة", current.showWeakFoot, BroadcastCyan, Modifier.weight(1f), "opp_weak_$idx") {
                            onToggleInstruction(p.name, p.posCode, oppTeam?.club.orEmpty(), "showWeakFoot")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OppToggleChip(
    label: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) accent.copy(alpha = 0.22f) else CardSurface,
        border = BorderStroke(1.dp, if (active) accent else CardStroke),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Text(
                text = label,
                color = if (active) accent else TextSecondary,
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

// ============================================================================
// #4 — MATCH PLANS (خطط المباراة التلقائية)
// ============================================================================

@Composable
fun MatchPlansPane(
    game: GameState,
    onUpdatePlan: (String, (MatchPlanRule) -> MatchPlanRule) -> Unit,
    modifier: Modifier = Modifier,
) {
    val plans = remember(game.matchPlans) { AssistantAndPlanEngine.effectivePlans(game) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = VoidNavy.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("match_plans_header_card"),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "خطط المباراة التلقائية",
                    color = ChampionGold,
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                )
                Text(
                    text = "تُطبّق تلقائياً مرة واحدة داخل المباراة المباشرة عند تحقق الشرط.",
                    color = TextSecondary,
                    fontSize = 10.sp,
                )
            }
        }

        plans.forEach { plan ->
            val accent = when (plan.trigger) {
                MatchPlanTrigger.WINNING -> PitchEmerald
                MatchPlanTrigger.LOSING -> WarnAmber
                MatchPlanTrigger.DOWN_TO_TEN -> AlertCrimson
            }
            val mentName = GameConstants.MENTALITIES[plan.targetMentality.coerceIn(GameConstants.MENTALITIES.indices)]
            val pressName = GameConstants.DEF_STYLES[plan.targetPressing.coerceIn(GameConstants.DEF_STYLES.indices)]

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VoidNavy.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, if (plan.enabled) accent.copy(alpha = 0.65f) else CardStroke),
                modifier = Modifier.fillMaxWidth().testTag("match_plan_card_${plan.id}"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = plan.trigger.labelAr,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Switch(
                            checked = plan.enabled,
                            onCheckedChange = { on -> onUpdatePlan(plan.id) { it.copy(enabled = on) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = VoidNavy, checkedTrackColor = accent),
                            modifier = Modifier.testTag("match_plan_toggle_${plan.id}"),
                        )
                    }

                    // Minute threshold adjuster
                    if (plan.trigger != MatchPlanTrigger.DOWN_TO_TEN) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("بدءاً من الدقيقة: ${plan.minMinute}'", color = TextSecondary, fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(
                                    onClick = { onUpdatePlan(plan.id) { it.copy(minMinute = (it.minMinute - 5).coerceIn(1, 85)) } },
                                    modifier = Modifier.testTag("plan_min_minus_${plan.id}"),
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "إنقاص الدقيقة", tint = TextPrimary)
                                }
                                IconButton(
                                    onClick = { onUpdatePlan(plan.id) { it.copy(minMinute = (it.minMinute + 5).coerceIn(1, 85)) } },
                                    modifier = Modifier.testTag("plan_min_plus_${plan.id}"),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "زيادة الدقيقة", tint = accent)
                                }
                            }
                        }
                    }

                    // Cycle controls row
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OppToggleChip("عقلية: $mentName", plan.enabled, accent, testTag = "plan_ment_${plan.id}") {
                            onUpdatePlan(plan.id) { it.copy(targetMentality = (it.targetMentality + 1) % GameConstants.MENTALITIES.size) }
                        }
                        OppToggleChip("ضغط: $pressName", plan.enabled, BroadcastCyan, testTag = "plan_press_${plan.id}") {
                            onUpdatePlan(plan.id) { it.copy(targetPressing = (it.targetPressing + 1) % GameConstants.DEF_STYLES.size) }
                        }
                        OppToggleChip(
                            label = if (plan.enableTimeWasting) "إضاعة وقت: نعم" else "إضاعة وقت: لا",
                            active = plan.enableTimeWasting,
                            accent = ChampionGold,
                            testTag = "plan_waste_${plan.id}",
                        ) {
                            onUpdatePlan(plan.id) { it.copy(enableTimeWasting = !it.enableTimeWasting) }
                        }
                    }
                }
            }
        }
    }
}
