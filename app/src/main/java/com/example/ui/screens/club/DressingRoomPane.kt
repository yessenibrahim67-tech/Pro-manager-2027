package com.example.ui.screens.club

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.engine.DressingRoomEngine
import com.example.data.engine.GameEngine
import com.example.data.model.GameState
import com.example.data.model.LeadershipTier
import com.example.data.model.MentoringGroup
import com.example.data.model.PlayerFriendship
import com.example.data.model.PlayerPromise
import com.example.data.model.PromiseStatus
import com.example.data.model.SocialClique
import com.example.data.model.TeamLeaderProfile
import com.example.data.model.UnrestIssue
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceAlt
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDark
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarnAmber

@Composable
fun DressingRoomPane(
    game: GameState,
    onSetCaptain: (String) -> Unit,
    onSetViceCaptain: (String) -> Unit,
    onCreateMentoringGroup: (String, List<String>, String) -> Unit,
    onRemoveMentoringGroup: (String) -> Unit,
    onHoldMeeting: (String) -> Unit,
    onAddressUnrest: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dr = remember(game.dressingRoom, game.captainName, game.morale, game.round, game.myTeam.players) {
        game.dressingRoom ?: DressingRoomEngine.ensureInitial(game).dressingRoom ?: com.example.data.model.DressingRoomState()
    }
    var showCreateMentorDialog by rememberSaveable { mutableStateOf(false) }
    val canMeet = game.round - dr.lastMeetingRound >= 2
    val activeIssues = remember(dr.unrestIssues) { dr.unrestIssues.filter { !it.resolved } }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // KPI Strip + Team Meeting Bar
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val atmoColor = when {
                        dr.atmosphere >= 72 -> PitchEmerald
                        dr.atmosphere >= 52 -> WarnAmber
                        else -> AlertCrimson
                    }
                    DressingKpiPill("الجو العام", "${dr.atmosphere}% (${dr.atmosphereLabel})", atmoColor, Icons.Default.Groups, Modifier.weight(1f))
                    DressingKpiPill("التماسك", "${dr.cohesion}%", BroadcastCyan, Icons.Default.Handshake, Modifier.weight(1f))
                    DressingKpiPill("دعم المدرب", "${dr.managerSupport}%", ChampionGold, Icons.Default.Shield, Modifier.weight(1f))
                    DressingKpiPill(
                        "التوتر / وعود",
                        "${dr.activeUnrestCount} / ${dr.activePromisesCount}",
                        if (dr.activeUnrestCount > 0) AlertCrimson else PitchEmerald,
                        Icons.Default.Warning,
                        Modifier.weight(1f),
                    )
                }

                // Team meeting quick actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Forum, contentDescription = "اجتماع غرفة الملابس", tint = ChampionGold, modifier = Modifier.size(18.dp))
                    Text(
                        if (canMeet) "اجتماع الفريق:" else "الاجتماع متاح بعد ${2 - (game.round - dr.lastMeetingRound)} جولة",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (canMeet) TextPrimary else TextSecondary,
                    )
                    MeetingChip("تشجيع وتحفيز", PitchEmerald, canMeet, "dr_meet_encourage") { onHoldMeeting("ENCOURAGE") }
                    MeetingChip("حزم وانضباط", WarnAmber, canMeet, "dr_meet_demand") { onHoldMeeting("DEMAND") }
                    MeetingChip("احتواء واستماع", BroadcastCyan, canMeet, "dr_meet_sympathize") { onHoldMeeting("SYMPATHIZE") }
                }
            }
        }

        // Main two-column split
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Right-in-RTL (first child): Leaders & Cliques
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Leadership Hierarchy
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Star, contentDescription = "الهرم القيادي", tint = ChampionGold, modifier = Modifier.size(18.dp))
                            Text("القادة والهرم القيادي", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                        }
                        dr.leaders.forEach { leader ->
                            LeaderCard(
                                leader = leader,
                                isCaptain = leader.playerName == game.captainName,
                                isVice = leader.playerName == dr.viceCaptainName,
                                onSetCaptain = { onSetCaptain(leader.playerName) },
                                onSetVice = { onSetViceCaptain(leader.playerName) },
                            )
                        }
                    }
                }

                // Social Cliques
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = "الشلل والتجمعات", tint = BroadcastCyan, modifier = Modifier.size(18.dp))
                            Text("الشلل والتجمعات داخل الفريق", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan)
                        }
                        dr.cliques.forEach { clique ->
                            CliqueCard(clique = clique)
                        }
                    }
                }
            }

            // Left-in-RTL (second child): Unrest, Promises, Mentoring, Friendships
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Active Unrest Issues
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = "التوتر والشكاوى",
                                tint = if (activeIssues.isNotEmpty()) AlertCrimson else PitchEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                "التوتر والشكاوى (${activeIssues.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (activeIssues.isNotEmpty()) AlertCrimson else PitchEmerald,
                            )
                        }
                        if (activeIssues.isEmpty()) {
                            EmptyDressingHint("غرفة الملابس مستقرة حالياً — لا توجد شكاوى أو تمردات نشطة.")
                        } else {
                            activeIssues.forEach { iss ->
                                UnrestCard(issue = iss, onAddress = { action -> onAddressUnrest(iss.id, action) })
                            }
                        }
                    }
                }

                // Promises
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Handshake, contentDescription = "الوعود", tint = ChampionGold, modifier = Modifier.size(18.dp))
                            Text("وعود اللاعبين", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                        }
                        if (dr.promises.isEmpty()) {
                            EmptyDressingHint("لا توجد وعود مسجلة حالياً.")
                        } else {
                            dr.promises.take(6).forEach { prm ->
                                PromiseCard(prm = prm)
                            }
                        }
                    }
                }

                // Mentoring Groups
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Default.School, contentDescription = "التوجيه", tint = PitchEmerald, modifier = Modifier.size(18.dp))
                                Text("مجموعات التوجيه والإرشاد", style = MaterialTheme.typography.titleMedium, color = PitchEmerald)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PitchEmeraldDark,
                                border = BorderStroke(1.dp, PitchEmerald),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showCreateMentorDialog = true }
                                    .testTag("dr_add_mentoring"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "إضافة مجموعة توجيه", tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text("مجموعة جديدة", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                        if (dr.mentoringGroups.isEmpty()) {
                            EmptyDressingHint("أنشئ مجموعة توجيه لربط اللاعبين الكبار بالناشئين ورفع الانسجام والتطور.")
                        } else {
                            dr.mentoringGroups.forEach { grp ->
                                MentoringCard(group = grp, onRemove = { onRemoveMentoringGroup(grp.id) })
                            }
                        }
                    }
                }

                // Key Friendships
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = "الصداقات", tint = BroadcastCyan, modifier = Modifier.size(18.dp))
                            Text("أقوى الصداقات والروابط", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan)
                        }
                        dr.friendships.take(6).forEach { fr ->
                            FriendshipRow(fr = fr)
                        }
                    }
                }

                // Recent Events
                if (dr.recentEvents.isNotEmpty()) {
                    TacticalCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("آخر أخبار غرفة الملابس", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                            dr.recentEvents.take(5).forEach { ev ->
                                Text("• $ev", fontSize = 11.sp, color = TextPrimary, lineHeight = 16.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateMentorDialog) {
        CreateMentoringDialog(
            game = game,
            onDismiss = { showCreateMentorDialog = false },
            onConfirm = { mentorId, menteeIds, focus ->
                onCreateMentoringGroup(mentorId, menteeIds, focus)
                showCreateMentorDialog = false
            },
        )
    }
}

@Composable
private fun DressingKpiPill(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = CardSurfaceAlt,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(15.dp))
            }
            Column {
                Text(
                    value,
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(label, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MeetingChip(
    label: String,
    accent: Color,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) accent.copy(alpha = 0.16f) else CardSurfaceAlt,
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.55f) else CardStroke),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Text(
                label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) accent else TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LeaderCard(
    leader: TeamLeaderProfile,
    isCaptain: Boolean,
    isVice: Boolean,
    onSetCaptain: () -> Unit,
    onSetVice: () -> Unit,
) {
    val tierColor = when (leader.tier) {
        LeadershipTier.CAPTAIN -> ChampionGold
        LeadershipTier.VICE_CAPTAIN -> BroadcastCyan
        LeadershipTier.LEADER -> PitchEmerald
        LeadershipTier.INFLUENTIAL -> WarnAmber
        LeadershipTier.SQUAD -> TextSecondary
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = if (isCaptain) ChampionGold.copy(alpha = 0.10f) else CardSurfaceAlt,
        border = BorderStroke(1.dp, if (isCaptain) ChampionGold.copy(alpha = 0.55f) else CardStroke),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (isCaptain) "🅒 ${leader.playerName}" else if (isVice) "🥈 ${leader.playerName}" else leader.playerName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        "${leader.posCode} • ${leader.age} سنة • تقييم ${leader.rating} • ${leader.trait}",
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = tierColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, tierColor.copy(alpha = 0.45f)),
                ) {
                    Text(
                        leader.tier.label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = tierColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }
            // Influence bar
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("نفوذ ${leader.influence}%", fontSize = 10.sp, color = TextSecondary)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(VoidNavy),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((leader.influence / 100f).coerceIn(0.05f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(tierColor),
                    )
                }
                Text("سعادة ${leader.happiness}%", fontSize = 10.sp, color = if (leader.happiness < 50) AlertCrimson else PitchEmerald)
            }
            if (!isCaptain && !isVice) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onSetCaptain,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dr_make_cap_${leader.playerId}"),
                        border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.5f)),
                    ) {
                        Text("تعيين قائداً", fontSize = 11.sp, color = ChampionGold)
                    }
                    OutlinedButton(
                        onClick = onSetVice,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dr_make_vice_${leader.playerId}"),
                        border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.5f)),
                    ) {
                        Text("تعيين نائباً", fontSize = 11.sp, color = BroadcastCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun CliqueCard(clique: SocialClique) {
    val moodColor = when {
        clique.mood >= 72 -> PitchEmerald
        clique.mood >= 55 -> BroadcastCyan
        clique.mood >= 40 -> WarnAmber
        else -> AlertCrimson
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CardSurfaceAlt,
        border = BorderStroke(1.dp, moodColor.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(clique.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = moodColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        "${clique.moodLabel} (${clique.mood}%)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = moodColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(clique.description, fontSize = 10.sp, color = TextSecondary)
            Text(
                clique.memberNames.joinToString(" • ") { GameEngine.shortName(it) },
                fontSize = 10.sp,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun UnrestCard(issue: UnrestIssue, onAddress: (String) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dr_unrest_${issue.id}"),
        shape = RoundedCornerShape(10.dp),
        color = AlertCrimson.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(issue.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = AlertCrimson)
            Text(issue.reason, fontSize = 11.sp, color = TextPrimary)
            Text(
                "المتضامنون: ${issue.supporterIds.size} لاعبين • منذ ${issue.roundsActive.coerceAtLeast(1)} جولة",
                fontSize = 10.sp,
                color = TextSecondary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(
                    onClick = { onAddress("PROMISE") },
                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDark),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("dr_unrest_promise_${issue.id}"),
                ) {
                    Text("وعد جديد", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = { onAddress("BACK_PLAYER") },
                    border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("dr_unrest_back_${issue.id}"),
                ) {
                    Text("احتواء ودعم", fontSize = 11.sp, color = BroadcastCyan)
                }
                OutlinedButton(
                    onClick = { onAddress("DISCIPLINE") },
                    border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("dr_unrest_disc_${issue.id}"),
                ) {
                    Text("عقوبة", fontSize = 11.sp, color = AlertCrimson)
                }
            }
        }
    }
}

@Composable
private fun PromiseCard(prm: PlayerPromise) {
    val stColor = when (prm.status) {
        PromiseStatus.ACTIVE -> BroadcastCyan
        PromiseStatus.KEPT -> PitchEmerald
        PromiseStatus.BROKEN -> AlertCrimson
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CardSurfaceAlt,
        border = BorderStroke(1.dp, stColor.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${GameEngine.shortName(prm.playerName)} — ${prm.kind.label}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = stColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        prm.status.label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = stColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(prm.title, fontSize = 10.sp, color = TextSecondary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(VoidNavy),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((prm.progressPct / 100f).coerceIn(0.04f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(stColor),
                    )
                }
                Text("حتى ج${prm.targetRound}", fontSize = 10.sp, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun MentoringCard(group: MentoringGroup, onRemove: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CardSurfaceAlt,
        border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "المرشد: ${GameEngine.shortName(group.mentorName)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = ChampionGold,
                    )
                    Text(
                        "الناشئون: ${group.menteeNames.joinToString(" • ") { GameEngine.shortName(it) }}",
                        fontSize = 10.sp,
                        color = TextPrimary,
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("dr_remove_mnt_${group.id}"),
                ) {
                    Icon(Icons.Default.Close, contentDescription = "إنهاء التوجيه", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(VoidNavy),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((group.progress / 100f).coerceIn(0.05f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(PitchEmerald),
                )
            }
            Text(
                "${group.focus} • تقدم ${group.progress}% • دورات مكتملة: ${group.sessionsCompleted}",
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun FriendshipRow(fr: PlayerFriendship) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CardSurfaceAlt,
        border = BorderStroke(1.dp, CardStroke),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${GameEngine.shortName(fr.playerAName)} 🤝 ${GameEngine.shortName(fr.playerBName)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(fr.reason, fontSize = 10.sp, color = TextSecondary)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "${fr.strength}%",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (fr.strength >= 75) PitchEmerald else BroadcastCyan,
            )
        }
    }
}

@Composable
private fun EmptyDressingHint(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CardSurface.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, CardStroke),
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.padding(12.dp))
    }
}

@Composable
private fun CreateMentoringDialog(
    game: GameState,
    onDismiss: () -> Unit,
    onConfirm: (String, List<String>, String) -> Unit,
) {
    val mentors = remember(game.myTeam.players) {
        game.myTeam.players.filter { it.age >= 25 || it.rating >= 74 }.sortedByDescending { it.rating }.take(8)
    }
    val youngsters = remember(game.myTeam.players) {
        game.myTeam.players.filter { it.age <= 24 }.sortedByDescending { it.potential.takeIf { pot -> pot > 0 } ?: it.rating }.take(10)
    }
    var selectedMentorId by remember { mutableStateOf(mentors.firstOrNull()?.id.orEmpty()) }
    var selectedMenteeIds by remember { mutableStateOf(setOf<String>()) }
    var selectedFocus by remember { mutableStateOf(DressingRoomEngine.MENTORING_FOCUSES.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text("إنشاء مجموعة توجيه جديدة", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("1) اختر المرشد (خبرة 25+):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    mentors.forEach { m ->
                        val active = m.id == selectedMentorId
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) ChampionGold.copy(alpha = 0.22f) else CardSurfaceAlt,
                            border = BorderStroke(1.dp, if (active) ChampionGold else CardStroke),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedMentorId = m.id },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(
                                    "${GameEngine.shortName(m.name)} (${m.age})",
                                    fontSize = 11.sp,
                                    color = if (active) ChampionGold else TextSecondary,
                                )
                            }
                        }
                    }
                }

                Text("2) اختر حتى 3 لاعبين شباب (24 أو أقل):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    youngsters.filter { it.id != selectedMentorId }.forEach { y ->
                        val active = y.id in selectedMenteeIds
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) PitchEmeraldDark else CardSurfaceAlt,
                            border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedMenteeIds = if (active) selectedMenteeIds - y.id
                                    else if (selectedMenteeIds.size < 3) selectedMenteeIds + y.id
                                    else selectedMenteeIds
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(
                                    "${GameEngine.shortName(y.name)} (${y.age})",
                                    fontSize = 11.sp,
                                    color = if (active) Color.White else TextSecondary,
                                )
                            }
                        }
                    }
                }

                Text("3) محور التوجيه:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DressingRoomEngine.MENTORING_FOCUSES.forEach { f ->
                        val active = f == selectedFocus
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) BroadcastCyan.copy(alpha = 0.22f) else CardSurfaceAlt,
                            border = BorderStroke(1.dp, if (active) BroadcastCyan else CardStroke),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedFocus = f },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(f, fontSize = 11.sp, color = if (active) BroadcastCyan else TextSecondary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedMentorId, selectedMenteeIds.toList(), selectedFocus) },
                enabled = selectedMentorId.isNotBlank() && selectedMenteeIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDark),
                modifier = Modifier.height(48.dp),
            ) {
                Text("إنشاء المجموعة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("إلغاء", color = TextSecondary)
            }
        },
    )
}
