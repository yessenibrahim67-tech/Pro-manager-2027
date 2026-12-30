package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.engine.HolidayModeEngine
import com.example.data.model.GameState
import com.example.data.model.HolidayConfig
import com.example.data.model.HolidayPreset
import com.example.ui.components.StatPill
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
// #9 — HOLIDAY MODE DIALOG (وضع الإجازة)
// ============================================================================

@Composable
fun HolidayModeDialog(
    game: GameState,
    onRunHoliday: (HolidayConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    var config by remember(game.holidayConfig) { mutableStateOf(game.holidayConfig) }
    val report = game.lastHolidayReport

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MidnightPitch,
            border = BorderStroke(1.5.dp, BroadcastCyan.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 880.dp)
                .fillMaxHeight(0.88f)
                .testTag("holiday_mode_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.BeachAccess, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(26.dp))
                        Column {
                            Text("وضع الإجازة", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            Text("تخطّي الأيام تلقائياً مع التوقف عند الأحداث المهمة التي تختارها", fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp).testTag("close_holiday_dialog_btn")) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = TextPrimary)
                    }
                }

                // Body (2 columns in landscape)
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Right/Main column: Presets + Stop Rules
                    Column(
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("مدة الإجازة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ChampionGold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            HolidayPreset.entries.forEach { preset ->
                                val selected = config.preset == preset
                                val days = HolidayModeEngine.presetDuration(game, preset)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) PitchEmeraldDark else CardSurface,
                                    border = BorderStroke(1.dp, if (selected) PitchEmerald else CardStroke),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            config = config.copy(preset = preset, durationDays = days)
                                        }
                                        .testTag("holiday_preset_${preset.name}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${preset.labelAr} (${days}ي)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) PitchEmerald else TextPrimary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text("قواعد التوقف التلقائي", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ChampionGold)

                        HolidayRuleSwitch(
                            label = "التوقف يوم المباراة",
                            checked = config.stopOnMatchDay,
                            onChange = { config = config.copy(stopOnMatchDay = it) },
                            testTag = "holiday_stop_match",
                        )
                        HolidayRuleSwitch(
                            label = "التوقف عند وصول عرض انتقال رسمي",
                            checked = config.stopOnTransferOffer,
                            onChange = { config = config.copy(stopOnTransferOffer = it) },
                            testTag = "holiday_stop_offer",
                        )
                        HolidayRuleSwitch(
                            label = "التوقف عند رسالة عاجلة تحتاج قراراً",
                            checked = config.stopOnUrgentInbox,
                            onChange = { config = config.copy(stopOnUrgentInbox = it) },
                            testTag = "holiday_stop_urgent",
                        )
                        HolidayRuleSwitch(
                            label = "التوقف عند إصابة لاعب أساسي",
                            checked = config.stopOnKeyInjury,
                            onChange = { config = config.copy(stopOnKeyInjury = it) },
                            testTag = "holiday_stop_injury",
                        )
                        HolidayRuleSwitch(
                            label = "التوقف عند اقتراب انتهاء عقد مهم",
                            checked = config.stopOnExpiringContract,
                            onChange = { config = config.copy(stopOnExpiringContract = it) },
                            testTag = "holiday_stop_contract",
                        )
                        HolidayRuleSwitch(
                            label = "التوقف عند مخالفة قائمة القيد",
                            checked = config.stopOnRegistrationIssue,
                            onChange = { config = config.copy(stopOnRegistrationIssue = it) },
                            testTag = "holiday_stop_reg",
                        )
                        HolidayRuleSwitch(
                            label = "التوقف عند توصيات اجتماع الطاقم",
                            checked = config.stopOnStaffMeeting,
                            onChange = { config = config.copy(stopOnStaffMeeting = it) },
                            testTag = "holiday_stop_meeting",
                        )
                    }

                    // Side column: Last Holiday Report
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CardSurface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, CardStroke),
                        modifier = Modifier.weight(0.95f).fillMaxHeight(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("تقرير آخر إجازة", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BroadcastCyan)
                            if (report == null) {
                                Text("لم تستخدم وضع الإجازة بعد. اختر المدة وقواعد التوقف واضغط بدء الإجازة.", fontSize = 11.sp, color = TextSecondary)
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatPill("${report.daysSkipped} يوم", accentColor = PitchEmerald)
                                    if (report.matchesPlayed > 0) {
                                        StatPill("${report.wins}ف ${report.draws}ت ${report.losses}خ", accentColor = ChampionGold)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatPill("الميزانية: ${if (report.moneyDelta >= 0) "+${report.moneyDelta}" else "${report.moneyDelta}"}م", accentColor = if (report.moneyDelta >= 0) PitchEmerald else WarnAmber)
                                    StatPill("المعنويات: ${if (report.moraleDelta >= 0) "+${report.moraleDelta}" else "${report.moraleDelta}"}", accentColor = BroadcastCyan)
                                }
                                Text("سبب التوقف: ${report.stopReason}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ChampionGold)
                                if (report.events.isNotEmpty()) {
                                    Text("أبرز الأحداث:", fontSize = 11.sp, color = TextSecondary)
                                    report.events.forEach { ev ->
                                        Text("• $ev", fontSize = 11.sp, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onRunHoliday(config) },
                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("start_holiday_btn"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بدء الإجازة (${config.durationDays} يوم)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HolidayRuleSwitch(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = CardSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, if (checked) PitchEmerald.copy(alpha = 0.45f) else CardStroke),
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, fontSize = 12.sp, color = if (checked) Color.White else TextSecondary, modifier = Modifier.weight(1f))
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = VoidNavy,
                    checkedTrackColor = PitchEmerald,
                    uncheckedTrackColor = VoidNavy,
                ),
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}
