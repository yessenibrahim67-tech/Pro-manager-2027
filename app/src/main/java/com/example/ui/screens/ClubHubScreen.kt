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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.CareerBoardEngine
import com.example.data.engine.ClubManagementEngine
import com.example.data.engine.GameEngine
import com.example.data.engine.SquadDevelopmentEngine
import com.example.data.engine.ValuationEngine
import com.example.data.model.BoardObjective
import com.example.data.model.ClubManagementState
import com.example.data.model.FacilityUpgradeProject
import com.example.data.model.GameState
import com.example.data.model.JobOffer
import com.example.data.model.NationalTeamJobOffer
import com.example.data.model.RehabPlan
import com.example.data.model.StaffCandidate
import com.example.data.model.StaffMember
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import com.example.ui.components.ClubCrestOrLogo
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalCard
import com.example.ui.screens.club.ClubVisionPane
import com.example.ui.screens.club.DressingRoomPane
import com.example.ui.screens.club.EconomyDashboardSection
import com.example.ui.screens.club.LivingWorldPane
import com.example.ui.screens.club.MedicalCentrePane
import com.example.ui.screens.club.StaffMeetingsPane
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDark
import com.example.ui.theme.PitchEmeraldDeep
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarnAmber

@Composable
fun ClubHubScreen(
    game: GameState,
    subTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onUpgradeStadium: () -> Unit,
    onUpgradeTraining: () -> Unit,
    onUpgradeMedical: () -> Unit,
    onSetTicketLevel: (Int) -> Unit,
    onUpgradeStaff: (String) -> Unit,
    onClaimObjective: (String) -> Unit,
    onRefreshJobOffers: () -> Unit,
    onAcceptJobOffer: (JobOffer) -> Unit,
    onTakeBankLoan: (Int, Int) -> Unit = { _, _ -> },
    onRepayDebtEarly: (String) -> Unit = {},
    onSetCaptain: (String) -> Unit = {},
    onSetViceCaptain: (String) -> Unit = {},
    onCreateMentoringGroup: (String, List<String>, String) -> Unit = { _, _, _ -> },
    onRemoveMentoringGroup: (String) -> Unit = {},
    onHoldDressingRoomMeeting: (String) -> Unit = {},
    onAddressDressingRoomUnrest: (String, String) -> Unit = { _, _ -> },
    onSetMedicalRehabPlan: (String, RehabPlan) -> Unit = { _, _ -> },
    onRushPlayerBack: (String) -> Unit = {},
    onRestPlayerInMedical: (String) -> Unit = {},
    onPostponeCalendarEvent: (String) -> Unit = {},
    onScheduleFriendly: () -> Unit = {},
    onHireStaffCandidate: (StaffCandidate) -> Unit = {},
    onFireStaffMember: (String) -> Unit = {},
    onAcceptJobWithInterview: (JobOffer, Int, Int, Int) -> Unit = { offer, _, _, _ -> onAcceptJobOffer(offer) },
    onUpgradeManagerLicence: () -> Unit = {},
    onAcceptNationalJob: (NationalTeamJobOffer) -> Unit = {},
    onUpdateDelegation: ((com.example.data.model.DelegationSettings) -> com.example.data.model.DelegationSettings) -> Unit = {},
    onRunAssistantNow: () -> Unit = {},
    onRequestVisionSupport: () -> Unit = {},
    onConveneStaffMeeting: () -> Unit = {},
    onResolveStaffRecommendation: (String, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val cm = remember(game.clubMgmt, game.season, game.round, game.myClubIndex) {
        game.clubMgmt ?: ClubManagementEngine.ensureInitial(game).clubMgmt ?: ClubManagementState()
    }
    val claimableCount = cm.objectives.count { it.completed && !it.claimed }
    val unrestCount = game.dressingRoom?.activeUnrestCount ?: 0
    val injuredCount = game.medicalCentre?.activeInjuries?.size ?: 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Sub-tabs row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ClubTabChip("المالية والمنشآت", Icons.Default.AccountBalance, subTab == 0, onClick = { onSelectSubTab(0) }, testTag = "club_tab_finances")
            ClubTabChip("الطاقم الفني", Icons.Default.Badge, subTab == 1, onClick = { onSelectSubTab(1) }, testTag = "club_tab_staff")
            ClubTabChip(
                label = "المهام والعروض",
                icon = Icons.Default.TaskAlt,
                selected = subTab == 2,
                badge = if (claimableCount > 0) "$claimableCount" else null,
                onClick = { onSelectSubTab(2) },
                testTag = "club_tab_objectives",
            )
            ClubTabChip("التقويم والأرشيف", Icons.Default.CalendarMonth, subTab == 3, onClick = { onSelectSubTab(3) }, testTag = "club_tab_calendar")
            ClubTabChip("العالم الحي", Icons.Default.Public, subTab == 4, onClick = { onSelectSubTab(4) }, testTag = "club_tab_world")
            ClubTabChip(
                label = "غرفة الملابس",
                icon = Icons.Default.Groups,
                selected = subTab == 5,
                badge = if (unrestCount > 0) "$unrestCount" else null,
                onClick = { onSelectSubTab(5) },
                testTag = "club_tab_dressing",
            )
            ClubTabChip(
                label = "المركز الطبي",
                icon = Icons.Default.LocalHospital,
                selected = subTab == 6,
                badge = if (injuredCount > 0) "$injuredCount" else null,
                onClick = { onSelectSubTab(6) },
                testTag = "club_tab_medical",
            )
            ClubTabChip(
                label = "التفويض",
                icon = Icons.Default.Badge,
                selected = subTab == 7,
                badge = if (game.delegation.activeCount > 0) "${game.delegation.activeCount}" else null,
                onClick = { onSelectSubTab(7) },
                testTag = "club_tab_delegation",
            )
            ClubTabChip(
                label = "رؤية النادي",
                icon = Icons.Default.AccountBalance,
                selected = subTab == 8,
                badge = game.clubVision?.let { "${it.overallAlignmentPct}%" },
                onClick = { onSelectSubTab(8) },
                testTag = "club_tab_vision",
            )
            val pendingRecs = game.staffMeetings?.pendingCount ?: 0
            ClubTabChip(
                label = "اجتماعات الطاقم",
                icon = Icons.Default.Groups,
                selected = subTab == 9,
                badge = if (pendingRecs > 0) "$pendingRecs" else null,
                onClick = { onSelectSubTab(9) },
                testTag = "club_tab_meetings",
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when (subTab) {
                0 -> FinancesAndFacilitiesPane(
                    game = game,
                    cm = cm,
                    onUpgradeStadium = onUpgradeStadium,
                    onUpgradeTraining = onUpgradeTraining,
                    onUpgradeMedical = onUpgradeMedical,
                    onSetTicketLevel = onSetTicketLevel,
                    onTakeBankLoan = onTakeBankLoan,
                    onRepayDebtEarly = onRepayDebtEarly,
                )
                1 -> StaffPane(
                    game = game,
                    money = game.money,
                    cm = cm,
                    onUpgradeStaff = onUpgradeStaff,
                    onHireStaffCandidate = onHireStaffCandidate,
                    onFireStaffMember = onFireStaffMember,
                )
                2 -> ObjectivesAndOffersPane(
                    game = game,
                    cm = cm,
                    onClaimObjective = onClaimObjective,
                    onRefreshJobOffers = onRefreshJobOffers,
                    onAcceptJobWithInterview = onAcceptJobWithInterview,
                    onUpgradeManagerLicence = onUpgradeManagerLicence,
                    onAcceptNationalJob = onAcceptNationalJob,
                )
                3 -> CalendarAndArchivePane(
                    game = game,
                    cm = cm,
                    onPostponeEvent = onPostponeCalendarEvent,
                    onScheduleFriendly = onScheduleFriendly,
                )
                4 -> LivingWorldPane(game = game)
                5 -> DressingRoomPane(
                    game = game,
                    onSetCaptain = onSetCaptain,
                    onSetViceCaptain = onSetViceCaptain,
                    onCreateMentoringGroup = onCreateMentoringGroup,
                    onRemoveMentoringGroup = onRemoveMentoringGroup,
                    onHoldMeeting = onHoldDressingRoomMeeting,
                    onAddressUnrest = onAddressDressingRoomUnrest,
                )
                6 -> MedicalCentrePane(
                    game = game,
                    onSetRehabPlan = onSetMedicalRehabPlan,
                    onRushPlayerBack = onRushPlayerBack,
                    onRestPlayer = onRestPlayerInMedical,
                )
                7 -> DelegationPane(
                    game = game,
                    onUpdateDelegation = onUpdateDelegation,
                    onRunAssistantNow = onRunAssistantNow,
                )
                8 -> ClubVisionPane(
                    game = game,
                    onRequestVisionSupport = onRequestVisionSupport,
                )
                else -> StaffMeetingsPane(
                    game = game,
                    onConveneMeeting = onConveneStaffMeeting,
                    onResolveRecommendation = onResolveStaffRecommendation,
                )
            }
        }
    }
}

@Composable
private fun ClubTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    badge: String? = null,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) PitchEmeraldDark else CardSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, if (selected) PitchEmerald else CardStroke),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = label, tint = if (selected) PitchEmerald else TextSecondary, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else TextSecondary, maxLines = 1)
            if (badge != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ChampionGold)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(badge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = VoidNavy)
                }
            }
        }
    }
}

@Composable
private fun FinancesAndFacilitiesPane(
    game: GameState,
    cm: ClubManagementState,
    onUpgradeStadium: () -> Unit,
    onUpgradeTraining: () -> Unit,
    onUpgradeMedical: () -> Unit,
    onSetTicketLevel: (Int) -> Unit,
    onTakeBankLoan: (Int, Int) -> Unit,
    onRepayDebtEarly: (String) -> Unit,
) {
    val wages = remember(game.myTeam.players, cm.staff) { ClubManagementEngine.estimatedWageBill(game) }
    val gateInc = remember(game.stadiumLevel, cm.ticketLevel, cm.sponsors) { ClubManagementEngine.estimatedMatchGateIncome(game) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Left: Budget + Economy & FFP Dashboard + Tickets + Sponsors
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الوضع المالي للنادي", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        StatBox("الميزانية", ValuationEngine.formatEuroInt(game.money), ChampionGold, Modifier.weight(1f))
                        StatBox("رواتب/مباراة", ValuationEngine.formatEuroFloat(wages), AlertCrimson, Modifier.weight(1f))
                        StatBox("دخل متوقع", "+${ValuationEngine.formatEuroFloat(gateInc)}", PitchEmerald, Modifier.weight(1f))
                    }
                }
            }

            EconomyDashboardSection(
                game = game,
                onTakeBankLoan = onTakeBankLoan,
                onRepayDebtEarly = onRepayDebtEarly,
            )

            SquadAnalyticsCard(game = game)

            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تسعيرة التذاكر", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(ClubManagementEngine.ticketLabel(cm.ticketLevel), style = MaterialTheme.typography.bodySmall, color = BroadcastCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("منخفضة", "متوازنة", "مرتفعة").forEachIndexed { idx, lbl ->
                            val sel = cm.ticketLevel == idx
                            Button(
                                onClick = { onSetTicketLevel(idx) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (sel) PitchEmerald else VoidNavy,
                                    contentColor = if (sel) VoidNavy else TextSecondary,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("ticket_level_$idx"),
                            ) {
                                Text(lbl, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("عقود الرعاية النشطة", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    cm.sponsors.forEach { sp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(VoidNavy.copy(alpha = 0.65f))
                                .border(1.dp, CardStroke, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(sp.name, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                Text("متبقي ${sp.remainingMatches} مباراة • مكافأة فوز: +${ValuationEngine.formatEuroInt(sp.bonusOnWin)}", fontSize = 11.sp, color = TextSecondary)
                            }
                            StatPill("+${ValuationEngine.formatEuroFloat(sp.perMatchIncome)}/ماتش", accentColor = PitchEmerald)
                        }
                    }
                }
            }
        }

        // Right: Facilities Upgrades (Timed construction projects)
        val activeUpgrades = game.careerBoard?.activeUpgrades.orEmpty()
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FacilityUpgradeCard(
                title = "الملعب الرئيسي",
                desc = "يرفع دخل التذاكر وسعة الجماهير كل مباراة (مدة التنفيذ: 6 جولات)",
                level = game.stadiumLevel,
                cost = game.stadiumLevel * 8,
                money = game.money,
                icon = Icons.Default.Stadium,
                activeProject = activeUpgrades.firstOrNull { it.facilityKey == CareerBoardEngine.FACILITY_STADIUM },
                onUpgrade = onUpgradeStadium,
                testTag = "upgrade_stadium_button",
            )
            FacilityUpgradeCard(
                title = "مرافق التدريب",
                desc = "تسرّع تطور اللاعبين وترفع الجاهزية التكتيكية (مدة التنفيذ: 4 جولات)",
                level = cm.trainingLevel,
                cost = cm.trainingLevel * 6,
                money = game.money,
                icon = Icons.Default.FitnessCenter,
                activeProject = activeUpgrades.firstOrNull { it.facilityKey == CareerBoardEngine.FACILITY_TRAINING },
                onUpgrade = onUpgradeTraining,
                testTag = "upgrade_training_button",
            )
            FacilityUpgradeCard(
                title = "المركز الطبي",
                desc = "يقلل فرص الإصابات ويسرّع عودة المصابين (مدة التنفيذ: 3 جولات)",
                level = cm.medicalLevel,
                cost = cm.medicalLevel * 5,
                money = game.money,
                icon = Icons.Default.LocalHospital,
                activeProject = activeUpgrades.firstOrNull { it.facilityKey == CareerBoardEngine.FACILITY_MEDICAL },
                onUpgrade = onUpgradeMedical,
                testTag = "upgrade_medical_button",
            )
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(VoidNavy.copy(alpha = 0.72f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, fontSize = 11.sp, color = TextSecondary)
        Text(value, fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = color)
    }
}

@Composable
private fun SquadAnalyticsCard(game: GameState) {
    val players = game.myTeam.players
    val avgAge = remember(players) {
        if (players.isEmpty()) 0.0 else players.map { it.age }.average()
    }
    val totalVal = remember(game.myTeam) { GameEngine.squadValue(game.myTeam) }
    val expiringCount = remember(players) { players.count { it.contractYears <= 1 } }
    val lineAverages = remember(players) {
        listOf(
            "الحراسة" to (players.filter { it.group == "حارس" }.map { it.rating }.takeIf { it.isNotEmpty() }?.average()?.toInt() ?: 0),
            "الدفاع" to (players.filter { it.group == "دفاع" }.map { it.rating }.takeIf { it.isNotEmpty() }?.average()?.toInt() ?: 0),
            "الوسط" to (players.filter { it.group == "وسط" }.map { it.rating }.takeIf { it.isNotEmpty() }?.average()?.toInt() ?: 0),
            "الهجوم" to (players.filter { it.group == "هجوم" }.map { it.rating }.takeIf { it.isNotEmpty() }?.average()?.toInt() ?: 0),
        )
    }

    TacticalCard(modifier = Modifier.fillMaxWidth().testTag("squad_analytics_card")) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("تحليل خطوط الفريق", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan)
                StatPill("${players.size} لاعب", accentColor = PitchEmerald)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatBox("متوسط العمر", String.format("%.1f سنة", avgAge), BroadcastCyan, Modifier.weight(1f))
                StatBox("قيمة الفريق", ValuationEngine.formatEuroInt(totalVal), ChampionGold, Modifier.weight(1f))
                StatBox("عقود بتنتهي", "$expiringCount لاعب", if (expiringCount > 0) WarnAmber else PitchEmerald, Modifier.weight(1f))
            }
            lineAverages.forEach { (lineName, avg) ->
                val col = when {
                    avg >= 78 -> ChampionGold
                    avg >= 70 -> PitchEmerald
                    avg >= 62 -> BroadcastCyan
                    else -> WarnAmber
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(lineName, fontSize = 11.sp, color = TextSecondary, modifier = Modifier.width(54.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(VoidNavy)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((avg.coerceIn(0, 99) / 99f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(col)
                        )
                    }
                    Text(
                        text = "$avg",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = col,
                        modifier = Modifier.width(26.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FacilityUpgradeCard(
    title: String,
    desc: String,
    level: Int,
    cost: Int,
    money: Int,
    icon: ImageVector,
    activeProject: FacilityUpgradeProject? = null,
    onUpgrade: () -> Unit,
    testTag: String,
) {
    val isMax = level >= 5
    val isBuilding = activeProject != null
    TacticalCard(
        borderColor = if (isBuilding) BroadcastCyan.copy(alpha = 0.65f) else CardStroke,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isBuilding) BroadcastCyan.copy(alpha = 0.16f) else PitchEmeraldDark)
                            .border(1.dp, (if (isBuilding) BroadcastCyan else PitchEmerald).copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                    ) {
                        Icon(icon, contentDescription = null, tint = if (isBuilding) BroadcastCyan else PitchEmerald, modifier = Modifier.size(22.dp))
                    }
                    Column {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text(desc, fontSize = 11.sp, color = TextSecondary)
                    }
                }
                StatPill("مستوى $level/5", accentColor = ChampionGold)
            }

            // Level dots bar
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                for (i in 1..5) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (i <= level) PitchEmerald else VoidNavy)
                    )
                }
            }

            if (activeProject != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.testTag("building_progress_${activeProject.facilityKey}")) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("قيد الإنشاء إلى مستوى ${activeProject.targetLevel}/5", fontSize = 11.sp, color = BroadcastCyan, fontWeight = FontWeight.Bold)
                        Text("باقي ${activeProject.roundsRemaining} جولات", fontSize = 11.sp, color = ChampionGold, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { activeProject.progress },
                        color = BroadcastCyan,
                        trackColor = VoidNavy,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    )
                }
            }

            Button(
                onClick = onUpgrade,
                enabled = !isMax && !isBuilding && money >= cost,
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(testTag),
            ) {
                Text(
                    when {
                        isMax -> "أقصى مستوى ✓"
                        isBuilding -> "قيد الإنشاء (باقي ${activeProject.roundsRemaining} جولات)"
                        else -> "بدء التطوير (${ValuationEngine.formatEuroInt(cost)})"
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun StaffPane(
    game: GameState,
    money: Int,
    cm: ClubManagementState,
    onUpgradeStaff: (String) -> Unit,
    onHireStaffCandidate: (StaffCandidate) -> Unit,
    onFireStaffMember: (String) -> Unit,
) {
    var hiringRole by remember { mutableStateOf<String?>(null) }
    var candidates by remember { mutableStateOf<List<StaffCandidate>>(emptyList()) }
    val adviceList = remember(game.clubMgmt?.staff, game.squadDev, game.medicalCentre, game.academyLevel, game.scoutLevel) {
        SquadDevelopmentEngine.staffAdviceSummary(game)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "staff_advice_card") {
            TacticalCard(
                borderColor = BroadcastCyan.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "تقارير ونصائح الجهاز الفني (جودة التقرير تعتمد على مستوى الكادر)",
                        style = MaterialTheme.typography.titleSmall,
                        color = ChampionGold,
                        fontWeight = FontWeight.Bold,
                    )
                    adviceList.forEach { (role, tip) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "$role:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BroadcastCyan,
                            )
                            Text(
                                text = tip,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        val rolesToShow = SquadDevelopmentEngine.ALL_STAFF_ROLES
        items(rolesToShow, key = { it.first }) { (role, desc) ->
            val member = cm.staff.firstOrNull { it.role == role }
            if (member != null) {
                StaffRowCard(
                    member = member,
                    money = money,
                    onUpgrade = { onUpgradeStaff(member.id) },
                    onHireReplacement = {
                        hiringRole = role
                        candidates = SquadDevelopmentEngine.generateStaffCandidates(game, role)
                    },
                    onFire = { onFireStaffMember(member.id) },
                )
            } else {
                VacantStaffCard(
                    role = role,
                    desc = desc,
                    onHireClick = {
                        hiringRole = role
                        candidates = SquadDevelopmentEngine.generateStaffCandidates(game, role)
                    },
                )
            }
        }
    }

    if (hiringRole != null) {
        AlertDialog(
            onDismissRequest = { hiringRole = null },
            containerColor = VoidNavy,
            title = {
                Text(
                    text = "توظيف: $hiringRole",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidates.forEach { cand ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, CardStroke),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(cand.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        text = "مستوى ${cand.level}/5 • تخصص: ${cand.specialty.ifBlank { "عام" }}",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                    )
                                    Text(
                                        text = String.format("مقدم %dم • راتب %.2fم", cand.signingFee, cand.salary),
                                        color = BroadcastCyan,
                                        fontSize = 11.sp,
                                    )
                                }
                                Button(
                                    onClick = {
                                        onHireStaffCandidate(cand)
                                        hiringRole = null
                                    },
                                    enabled = money >= cand.signingFee,
                                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("hire_candidate_${cand.id}"),
                                ) {
                                    Text("توقيع", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { hiringRole = null }) {
                    Text("إغلاق", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun VacantStaffCard(
    role: String,
    desc: String,
    onHireClick: () -> Unit,
) {
    TacticalCard(
        borderColor = WarnAmber.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("$role — (منصب شاغر)", style = MaterialTheme.typography.titleSmall, color = WarnAmber, fontWeight = FontWeight.Bold)
                Text(desc, fontSize = 11.sp, color = TextSecondary)
            }
            Button(
                onClick = onHireClick,
                colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = VoidNavy),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("hire_vacant_$role"),
            ) {
                Text("توظيف", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StaffRowCard(
    member: StaffMember,
    money: Int,
    onUpgrade: () -> Unit,
    onHireReplacement: () -> Unit,
    onFire: () -> Unit,
) {
    val cost = member.level * 4
    val isMax = member.level >= 5
    TacticalCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(BroadcastCyan.copy(alpha = 0.16f))
                            .border(1.5.dp, BroadcastCyan.copy(alpha = 0.6f), CircleShape),
                    ) {
                        Icon(Icons.Default.Badge, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(22.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${member.role} — ${member.name}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text(member.bonusDesc, fontSize = 11.sp, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatPill("مستوى ${member.level}/5", accentColor = ChampionGold)
                            StatPill("راتب ${ValuationEngine.formatEuroFloat(member.salary)}", accentColor = BroadcastCyan)
                            if (member.specialty.isNotBlank()) {
                                StatPill(member.specialty, accentColor = PitchEmerald)
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onUpgrade,
                    enabled = !isMax && money >= cost,
                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("upgrade_${member.id}"),
                ) {
                    Text(if (isMax) "أقصى مستوى" else "ترقية (${ValuationEngine.formatEuroInt(cost)})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onHireReplacement,
                    border = BorderStroke(1.dp, BroadcastCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastCyan),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("replace_${member.id}"),
                ) {
                    Text("بديل", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onFire,
                    border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(0.8f)
                        .height(48.dp)
                        .testTag("fire_${member.id}"),
                ) {
                    Text("إقالة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ObjectivesAndOffersPane(
    game: GameState,
    cm: ClubManagementState,
    onClaimObjective: (String) -> Unit,
    onRefreshJobOffers: () -> Unit,
    onAcceptJobWithInterview: (JobOffer, Int, Int, Int) -> Unit,
    onUpgradeManagerLicence: () -> Unit,
    onAcceptNationalJob: (NationalTeamJobOffer) -> Unit,
) {
    val cb = remember(game.careerBoard, game.season, game.round, game.trust) {
        game.careerBoard ?: CareerBoardEngine.ensureInitial(game).careerBoard
    }
    val nationalOffer = remember(game.careerBoard, game.competitions) {
        CareerBoardEngine.availableNationalJobOffer(game)
    }
    var interviewingOffer by remember { mutableStateOf<JobOffer?>(null) }
    var interviewStep by remember { mutableStateOf(0) }
    var interviewBudgetBonus by remember { mutableStateOf(0) }
    var interviewTrustBonus by remember { mutableStateOf(0) }
    var interviewRepBonus by remember { mutableStateOf(0) }
    var interviewNote by remember { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Left: Manager Career + Board Warnings + Objectives
        Column(
            modifier = Modifier
                .weight(1.1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (cb != null) {
                val nextLic = cb.licence.next()
                TacticalCard(
                    borderColor = ChampionGold.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth().testTag("manager_career_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("مسيرة المدرب: ${game.coachName}", style = MaterialTheme.typography.titleSmall, color = ChampionGold, fontWeight = FontWeight.Bold)
                            StatPill("سمعة ${cb.managerReputation}/99", accentColor = BroadcastCyan)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatBox("الرخصة", cb.licence.shortLabel, PitchEmerald, Modifier.weight(1f))
                            StatBox(
                                "إنذارات الإدارة",
                                "${cb.boardWarnings}/${cb.maxBoardWarnings}",
                                if (cb.boardWarnings >= 2) AlertCrimson else if (cb.boardWarnings == 1) WarnAmber else PitchEmerald,
                                Modifier.weight(1f),
                            )
                            StatBox("الألقاب", "${cb.trophies.size}", ChampionGold, Modifier.weight(1f))
                        }
                        if (cb.fanExpectationLabel.isNotBlank()) {
                            Text("توقعات الجماهير: ${cb.fanExpectationLabel}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        if (cb.activeNationalJob.isNotBlank()) {
                            StatPill("مدرب منتخب ${cb.activeNationalJob}", accentColor = PitchEmerald)
                        }
                        if (nextLic != null) {
                            Button(
                                onClick = onUpgradeManagerLicence,
                                enabled = game.stats.wins >= nextLic.requiredWins && game.money >= nextLic.costMillions,
                                colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upgrade_licence_button"),
                            ) {
                                Text(
                                    "الترقية لـ ${nextLic.shortLabel} (${ValuationEngine.formatEuroInt(nextLic.costMillions)} • مطلوب ${nextLic.requiredWins} فوز)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        } else {
                            Text("وصلت لأعلى رخصة تدريبية (Pro) ✓", fontSize = 11.sp, color = PitchEmerald, fontWeight = FontWeight.Bold)
                        }
                        if (cb.trophies.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("خزانة البطولات", fontSize = 11.sp, color = ChampionGold, fontWeight = FontWeight.Bold)
                                cb.trophies.take(4).forEach { t ->
                                    Text("• ${t.title} — ${t.clubName} (موسم ${t.season})", fontSize = 11.sp, color = TextPrimary)
                                }
                            }
                        }
                        if (cb.careerClubsHistory.isNotEmpty()) {
                            Text(
                                "الأندية: ${cb.careerClubsHistory.joinToString(" ← ")}",
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Text("أهداف ومهام الإدارة (موسم ${game.season})", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
            cm.objectives.forEach { obj ->
                ObjectiveCard(obj = obj, penalized = cb?.penalizedObjectiveIds?.contains(obj.id) == true, onClaim = { onClaimObjective(obj.id) })
            }
        }

        // Right: Job Offers + National Team Offer
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (nationalOffer != null) {
                TacticalCard(
                    borderColor = PitchEmerald.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth().testTag("national_job_offer_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("عرض تدريب منتخب وطني!", style = MaterialTheme.typography.titleSmall, color = PitchEmerald, fontWeight = FontWeight.Bold)
                        Text("منتخب ${nationalOffer.nationName} • تصنيف الفيفا: #${nationalOffer.fifaRank}", fontSize = 11.sp, color = TextPrimary)
                        Text(nationalOffer.targetDesc, fontSize = 11.sp, color = TextSecondary)
                        Button(
                            onClick = { onAcceptNationalJob(nationalOffer) },
                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = VoidNavy),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("accept_national_job_btn"),
                        ) {
                            Text("قبول تدريب منتخب ${nationalOffer.nationName}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("عروض التدريب المتاحة", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan)
                OutlinedButton(
                    onClick = onRefreshJobOffers,
                    border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.6f)),
                    modifier = Modifier.height(48.dp).testTag("refresh_job_offers_button"),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تحديث", fontSize = 12.sp, color = BroadcastCyan)
                }
            }

            cm.jobOffers.forEach { offer ->
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ClubCrestOrLogo(
                                clubIndex = 0,
                                clubColorHex = offer.colorHex,
                                clubName = offer.clubName,
                                logoUrl = offer.logoUrl,
                                size = 38.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(offer.clubName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text("${offer.leagueName} • ${offer.targetDesc}", fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            StatPill(ValuationEngine.formatEuroInt(offer.budget), accentColor = ChampionGold)
                        }
                        Button(
                            onClick = {
                                interviewingOffer = offer
                                interviewStep = 0
                                interviewBudgetBonus = 0
                                interviewTrustBonus = 0
                                interviewRepBonus = 0
                                interviewNote = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastCyan, contentColor = VoidNavy),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("accept_job_${offer.id}"),
                        ) {
                            Icon(Icons.Default.WorkOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("مقابلة عمل — ${offer.clubName}", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    interviewingOffer?.let { offer ->
        val questions = remember(offer.id) { CareerBoardEngine.buildInterviewQuestions(offer) }
        val currentQ = questions.getOrNull(interviewStep)
        AlertDialog(
            onDismissRequest = { interviewingOffer = null },
            containerColor = CardSurface,
            title = {
                Text("مقابلة عمل — إدارة ${offer.clubName}", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (currentQ != null) {
                        Text("السؤال ${interviewStep + 1} من ${questions.size}", fontSize = 11.sp, color = BroadcastCyan)
                        Text(currentQ.prompt, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        if (interviewNote.isNotBlank()) {
                            Text(interviewNote, fontSize = 11.sp, color = PitchEmerald)
                        }
                        currentQ.options.forEach { opt ->
                            Button(
                                onClick = {
                                    interviewBudgetBonus += opt.bonusBudgetMillions
                                    interviewTrustBonus += opt.bonusTrust
                                    interviewRepBonus += opt.bonusReputation
                                    interviewNote = opt.feedback
                                    interviewStep += 1
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VoidNavy, contentColor = TextPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text(opt.label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    } else {
                        Text("اكتملت المقابلة بنجاح!", color = PitchEmerald, fontWeight = FontWeight.Bold)
                        Text(
                            "المكافآت المكتسبة: +${ValuationEngine.formatEuroInt(interviewBudgetBonus)} ميزانية • +$interviewTrustBonus% ثقة • +$interviewRepBonus سمعة",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                        )
                    }
                }
            },
            confirmButton = {
                if (currentQ == null) {
                    Button(
                        onClick = {
                            onAcceptJobWithInterview(offer, interviewBudgetBonus, interviewTrustBonus, interviewRepBonus)
                            interviewingOffer = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = VoidNavy),
                        modifier = Modifier.height(48.dp).testTag("confirm_interview_job_btn"),
                    ) {
                        Text("توقيع العقد", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { interviewingOffer = null }, modifier = Modifier.height(48.dp)) {
                    Text("إلغاء", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun ObjectiveCard(obj: BoardObjective, penalized: Boolean = false, onClaim: () -> Unit) {
    val pct = (obj.progress.toFloat() / obj.target.coerceAtLeast(1)).coerceIn(0f, 1f)
    TacticalCard(
        borderColor = when {
            obj.claimed -> CardStroke
            obj.completed -> PitchEmerald
            penalized -> AlertCrimson.copy(alpha = 0.7f)
            else -> CardStroke
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(obj.title, style = MaterialTheme.typography.titleSmall, color = if (obj.completed) PitchEmerald else if (penalized) AlertCrimson else TextPrimary, fontWeight = FontWeight.Bold)
                    Text("${obj.targetDesc} • موعد: جولة ${obj.deadlineRound}", fontSize = 11.sp, color = TextSecondary)
                }
                StatPill("+${ValuationEngine.formatEuroInt(obj.rewardMoney)} / +${obj.rewardTrust}%", accentColor = ChampionGold)
            }
            if (penalized && !obj.completed && !obj.claimed) {
                Text("انتهت المهلة دون تحقق الهدف — تم توجيه إنذار وخصم ثقة.", fontSize = 11.sp, color = AlertCrimson)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(VoidNavy)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(pct)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (obj.completed) PitchEmerald else BroadcastCyan)
                )
            }
            if (obj.completed && !obj.claimed) {
                Button(
                    onClick = onClaim,
                    colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = VoidNavy),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("claim_obj_${obj.id}"),
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("استلام المكافأة", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            } else if (obj.claimed) {
                Text("✓ تم استلام المكافأة", fontSize = 11.sp, color = PitchEmerald, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CalendarAndArchivePane(
    game: GameState,
    cm: ClubManagementState,
    onPostponeEvent: (String) -> Unit,
    onScheduleFriendly: () -> Unit,
) {
    val events = remember(game.currentDay, game.round, game.competitions) {
        com.example.data.engine.CalendarAndDrawsEngine.buildRichCalendar(game)
    }
    val clashes = remember(events) { com.example.data.engine.CalendarAndDrawsEngine.detectClashes(events) }
    var monthView by remember { mutableStateOf(false) }
    var selectedMonth by remember { mutableStateOf(((game.currentDay - 1) / 28).coerceIn(0, 9)) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Rich Clash-Free Calendar (List & Month view)
        TacticalCard(modifier = Modifier.weight(1.25f).fillMaxHeight()) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("التقويم الموحّد للموسم", style = MaterialTheme.typography.titleMedium, color = PitchEmerald)
                        Text(
                            text = if (clashes == 0) "✓ خالٍ من التعارضات" else "⚠ تعارضات: $clashes",
                            fontSize = 10.sp,
                            color = if (clashes == 0) PitchEmerald else AlertCrimson,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { monthView = !monthView },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(48.dp).testTag("calendar_view_toggle"),
                        ) { Text(if (monthView) "عرض قائمة" else "عرض شهري", fontSize = 11.sp, color = BroadcastCyan) }
                        Button(
                            onClick = onScheduleFriendly,
                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = VoidNavy),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(48.dp).testTag("schedule_friendly_btn"),
                        ) { Text("+ ودية", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }

                if (monthView) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        com.example.data.engine.CalendarAndDrawsEngine.SEASON_MONTHS.forEachIndexed { idx, label ->
                            val sel = idx == selectedMonth
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) ChampionGold else VoidNavy,
                                modifier = Modifier.height(48.dp).clip(RoundedCornerShape(8.dp)).clickable { selectedMonth = idx },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) VoidNavy else TextPrimary)
                                }
                            }
                        }
                    }
                }

                val shown = if (monthView) events.filter { it.monthIndex == selectedMonth } else events
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(shown, key = { it.id }) { item ->
                        val col = when (item.type) {
                            "SUPER" -> ChampionGold
                            "CUP", "LEAGUE_CUP" -> WarnAmber
                            "CONTINENTAL" -> BroadcastCyan
                            "NATIONAL", "WINTER_BREAK" -> PitchEmerald
                            "FRIENDLY", "PRESEASON" -> Color(0xFF9E8CFF)
                            "WINDOW" -> AlertCrimson
                            else -> TextPrimary
                        }
                        val ha = when (item.isHome) {
                            true -> "أرضنا"
                            false -> "خارجنا"
                            null -> "خاص"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(VoidNavy.copy(alpha = 0.7f))
                                .border(1.dp, col.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatPill("${com.example.data.engine.CalendarAndDrawsEngine.SEASON_MONTHS.getOrElse(item.monthIndex) { "" }} ${item.dayOfMonth}", accentColor = col)
                                    Text(item.title, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("${item.competition} • ${item.venue} • $ha" + (if (item.postponed) " • مؤجلة" else ""), fontSize = 10.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (item.resultText.isNotBlank()) {
                                Text(item.resultText, fontSize = 11.sp, color = PitchEmerald, fontWeight = FontWeight.Bold)
                            } else if (item.canPostpone && !item.postponed) {
                                OutlinedButton(
                                    onClick = { onPostponeEvent(item.id) },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(48.dp).testTag("postpone_${item.id}"),
                                ) { Text("تأجيل", fontSize = 10.sp, color = WarnAmber) }
                            }
                        }
                    }
                }
            }
        }

        // Awards & Season Archive
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("جوائز المواسم", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                    if (cm.seasonAwards.isEmpty()) {
                        Text("تُحسم جوائز مدرب الموسم والهداف وأفضل لاعب شاب عند نهاية كل موسم.", fontSize = 12.sp, color = TextSecondary)
                    } else {
                        cm.seasonAwards.take(8).forEach { aw ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(VoidNavy.copy(alpha = 0.6f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(aw.title, fontSize = 12.sp, color = ChampionGold, fontWeight = FontWeight.Bold)
                                Text("${aw.winnerName} (${aw.detail})", fontSize = 11.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    val worldRes = game.statsAwards?.worldCeremonyResults.orEmpty()
                    if (worldRes.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("أحدث الجوائز العالمية", fontSize = 12.sp, color = BroadcastCyan, fontWeight = FontWeight.Bold)
                        worldRes.take(4).forEach { wr ->
                            Text("${wr.category.badge} ${wr.category.label}: ${wr.winnerName} (${wr.clubName})", fontSize = 11.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("أرشيف المواسم (${game.history.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    if (game.history.isEmpty()) {
                        Text("لسه أول موسم — كمّل الموسم عشان يتحفظ في السجل التاريخي!", fontSize = 12.sp, color = TextSecondary)
                    } else {
                        game.history.forEach { h ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(VoidNavy.copy(alpha = 0.6f))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("موسم ${h.season} • ${h.club}", style = MaterialTheme.typography.labelLarge, color = PitchEmerald)
                                    Text("البطل: ${h.champion} • الهداف: ${h.topScorer}", fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                StatPill("مركز #${h.position}", accentColor = if (h.position == 1) ChampionGold else BroadcastCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}
