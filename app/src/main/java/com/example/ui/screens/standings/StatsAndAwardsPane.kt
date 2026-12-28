package com.example.ui.screens.standings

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.StatsAwardsEngine
import com.example.data.model.GameState
import com.example.data.model.PlayerCompStats
import com.example.data.model.StatsMetric
import com.example.data.model.WorldAwardCeremonyResult
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalCard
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

@Composable
fun StatsAndAwardsPane(
    game: GameState,
    modifier: Modifier = Modifier,
) {
    val sa = remember(game.statsAwards) {
        game.statsAwards ?: StatsAwardsEngine.ensureInitial(game).statsAwards
    }
    var innerTab by remember { mutableStateOf(0) } // 0=Stats, 1=Monthly & Season, 2=World & Hall of Fame
    var metric by remember { mutableStateOf(StatsMetric.CONTRIBUTIONS) }
    var onlyMine by remember { mutableStateOf(false) }
    var compFilter by remember { mutableStateOf<String?>(null) }
    var selectedCeremony by remember { mutableStateOf<WorldAwardCeremonyResult?>(null) }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                0 to "إحصائيات اللاعبين",
                1 to "الشهرية وتشكيلة الموسم",
                2 to "الجوائز العالمية والمشاهير",
            ).forEach { (idx, label) ->
                val sel = innerTab == idx
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) PitchEmeraldDark else CardSurface,
                    border = BorderStroke(1.dp, if (sel) PitchEmerald else CardStroke),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { innerTab = idx }
                        .testTag("awards_inner_tab_$idx"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) PitchEmerald else TextSecondary)
                    }
                }
            }
        }

        when (innerTab) {
            0 -> {
                // Metric & scope filters
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChipCompact(
                            text = if (onlyMine) "فريقي فقط" else "كل الدوري",
                            active = onlyMine,
                            onClick = { onlyMine = !onlyMine },
                            testTag = "stats_only_mine_toggle",
                        )
                    }
                    items(listOf(null to "كل البطولات", StatsAwardsEngine.COMP_LEAGUE to "الدوري", StatsAwardsEngine.COMP_CUP to "الكأس")) { (valKey, label) ->
                        FilterChipCompact(
                            text = label,
                            active = compFilter == valKey,
                            onClick = { compFilter = valKey },
                            testTag = "stats_comp_${valKey ?: "all"}",
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StatsMetric.entries) { m ->
                        FilterChipCompact(
                            text = m.label,
                            active = metric == m,
                            onClick = { metric = m },
                            testTag = "stats_metric_${m.name}",
                        )
                    }
                }

                val rows = remember(game.statsAwards, metric, compFilter, onlyMine) {
                    StatsAwardsEngine.leaderboard(game, metric, compFilter, onlyMine, limit = 30)
                }

                TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.9f), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (rows.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "ستبدأ الإحصائيات المتقدمة بالظهور فور لعب أول مباراة (أهداف، صناعة، فرص، تصديات، شباك نظيفة، دقائق، تقييمات وبطاقات).",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(rows, key = { "${it.playerId}|${it.competition}" }) { p ->
                                PlayerStatRow(p = p, metric = metric)
                            }
                        }
                    }
                }
            }

            1 -> {
                val (liveLeagueAwards, liveTots) = remember(game.statsAwards, game.teams, game.round) {
                    val myPos = (com.example.data.engine.GameEngine.standings(game).indexOfFirst { it.id == game.myTeam.id } + 1).coerceAtLeast(1)
                    if (sa?.seasonLeagueAwards?.isNotEmpty() == true) {
                        sa.seasonLeagueAwards to sa.teamOfTheSeason
                    } else {
                        StatsAwardsEngine.computeLeagueSeasonAwards(game, myPos)
                    }
                }
                val contAwards = remember(game.statsAwards, game.competitions) {
                    sa?.continentalAwards?.ifEmpty { StatsAwardsEngine.computeContinentalAwards(game) }
                        ?: StatsAwardsEngine.computeContinentalAwards(game)
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.92f)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("الجوائز الشهرية", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                                val monthly = sa?.monthlyAwards.orEmpty()
                                if (monthly.isEmpty()) {
                                    Text("تُعلن جوائز الشهر (لاعب، حارس، شاب، مدرب) كل 4 جولات.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                } else {
                                    monthly.take(8).forEach { m ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(VoidNavy.copy(alpha = 0.7f)).padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("الشهر ${m.monthIndex} • ${m.awardTitle}", fontSize = 11.sp, color = ChampionGold, fontWeight = FontWeight.Bold)
                                                Text("${m.winnerName} (${m.clubName}) — ${m.detail}", fontSize = 11.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TacticalCard(containerColor = CardSurface) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("جوائز الدوري (متابعة حية / الموسم)", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan)
                                liveLeagueAwards.forEach { aw ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(VoidNavy.copy(alpha = 0.65f)).padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(aw.title, fontSize = 11.sp, color = BroadcastCyan, fontWeight = FontWeight.Bold)
                                        Text("${aw.winnerName} (${aw.detail})", fontSize = 11.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TacticalCard(containerColor = CardSurface, modifier = Modifier.testTag("tots_card")) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("تشكيلة الموسم (TOTS XI)", style = MaterialTheme.typography.titleMedium, color = PitchEmerald)
                                liveTots.forEach { slot ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(VoidNavy.copy(alpha = 0.65f)).padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            StatPill(slot.posCode, accentColor = PitchEmerald)
                                            Column {
                                                Text(slot.playerName, fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                                                Text("${slot.clubName} • ${slot.statLine}", fontSize = 10.sp, color = TextSecondary)
                                            }
                                        }
                                        Text(String.format("%.1f", slot.avgRating), fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, color = ChampionGold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.9f)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("الجوائز القارية والدولية", style = MaterialTheme.typography.titleMedium, color = WarnAmber)
                                contAwards.forEach { aw ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(VoidNavy.copy(alpha = 0.65f)).padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(aw.title, fontSize = 11.sp, color = WarnAmber, fontWeight = FontWeight.Bold)
                                        Text("${aw.winnerName} (${aw.detail})", fontSize = 11.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val previewCeremony = remember(game.statsAwards, game.teams, game.round) {
                    val myPos = (com.example.data.engine.GameEngine.standings(game).indexOfFirst { it.id == game.myTeam.id } + 1).coerceAtLeast(1)
                    sa?.worldCeremonyResults?.ifEmpty { StatsAwardsEngine.runWorldAwardsCeremony(game, myPos) }
                        ?: StatsAwardsEngine.runWorldAwardsCeremony(game, myPos)
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text("الجوائز العالمية (اضغط على أي جائزة لعرض القائمة المختصرة والتصويت)", style = MaterialTheme.typography.titleSmall, color = ChampionGold)
                    }
                    items(previewCeremony, key = { "${it.season}_${it.category.name}" }) { res ->
                        TacticalCard(
                            borderColor = ChampionGold.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedCeremony = res }
                                .testTag("world_award_${res.category.name}"),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${res.category.badge} ${res.category.label}", style = MaterialTheme.typography.titleSmall, color = ChampionGold, fontWeight = FontWeight.Bold)
                                    Text("المتصدر / الفائز: ${res.winnerName} (${res.clubName})", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    Text(res.note, fontSize = 10.sp, color = TextSecondary)
                                }
                                StatPill("عرض الحفل", accentColor = BroadcastCyan)
                            }
                        }
                    }

                    item {
                        TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.92f), modifier = Modifier.testTag("hall_of_fame_card")) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(18.dp))
                                    Text("قاعة المشاهير والأرقام القياسية", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                                }
                                if (sa != null) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatPill("مباريات مسيرتك: ${sa.allTimeCareerMatches}", accentColor = BroadcastCyan)
                                        StatPill("الأهداف: ${sa.allTimeCareerGoals}", accentColor = PitchEmerald)
                                        StatPill("الصناعة: ${sa.allTimeCareerAssists}", accentColor = ChampionGold)
                                    }
                                }
                                val hof = sa?.hallOfFame.orEmpty()
                                if (hof.isEmpty()) {
                                    Text("تُسجّل الأسماء الخالدة هنا عند نهاية المواسم والفوز بالبطولات والجوائز العالمية.", fontSize = 11.sp, color = TextSecondary)
                                } else {
                                    hof.take(10).forEach { entry ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(VoidNavy.copy(alpha = 0.7f)).padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${entry.name} (${entry.category})", fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                                                Text("${entry.achievement} — ${entry.clubName}", fontSize = 10.sp, color = TextSecondary)
                                            }
                                            StatPill("م${entry.season}", accentColor = ChampionGold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val worldHist = sa?.worldAwardsHistory.orEmpty()
                    if (worldHist.isNotEmpty()) {
                        item {
                            TacticalCard(containerColor = CardSurface) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("أرشيف الجوائز العالمية", style = MaterialTheme.typography.titleSmall, color = BroadcastCyan)
                                    worldHist.take(14).forEach { h ->
                                        Text("${h.category.badge} م${h.season} • ${h.category.label}: ${h.winnerName} (${h.clubName})", fontSize = 11.sp, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedCeremony?.let { cer ->
        AlertDialog(
            onDismissRequest = { selectedCeremony = null },
            containerColor = CardSurface,
            title = {
                Text("${cer.category.badge} حفل ${cer.category.label}", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الفائز: ${cer.winnerName} — ${cer.clubName}", style = MaterialTheme.typography.titleSmall, color = PitchEmerald, fontWeight = FontWeight.Bold)
                    Text(cer.note, fontSize = 11.sp, color = TextSecondary)
                    Spacer(Modifier.height(2.dp))
                    cer.shortlist.forEachIndexed { idx, nm ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${idx + 1}. ${nm.name} (${nm.clubName})", fontSize = 12.sp, color = if (idx == 0) ChampionGold else TextPrimary, fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal)
                                Text("${nm.votesPct}%", fontFamily = ReadexProFontFamily, fontSize = 12.sp, color = BroadcastCyan, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { (nm.votesPct / 100f).coerceIn(0.04f, 1f) },
                                color = if (idx == 0) ChampionGold else BroadcastCyan,
                                trackColor = VoidNavy,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            )
                            Text(nm.reason, fontSize = 10.sp, color = TextSecondary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedCeremony = null },
                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = VoidNavy),
                    modifier = Modifier.height(48.dp),
                ) { Text("إغلاق", fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
private fun PlayerStatRow(p: PlayerCompStats, metric: StatsMetric) {
    val highlightValue = when (metric) {
        StatsMetric.GOALS -> "${p.goals} هدف"
        StatsMetric.ASSISTS -> "${p.assists} صناعة"
        StatsMetric.CONTRIBUTIONS -> "${p.goalContributions} مساهمة"
        StatsMetric.CHANCES -> "${p.chancesCreated} فرصة"
        StatsMetric.CLEAN_SHEETS -> "${p.cleanSheets} نظيفة"
        StatsMetric.SAVES -> "${p.saves} تصدي"
        StatsMetric.RATING -> String.format("%.2f", p.avgRating)
        StatsMetric.MINUTES -> "${p.minutes} د"
        StatsMetric.APPEARANCES -> "${p.appearances} مباراة"
        StatsMetric.CARDS -> "${p.yellowCards} ص / ${p.redCards} ح"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (p.isMine) PitchEmeraldDark.copy(alpha = 0.65f) else VoidNavy.copy(alpha = 0.72f))
            .border(1.dp, if (p.isMine) PitchEmerald.copy(alpha = 0.55f) else CardStroke, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            StatPill(p.posCode, accentColor = if (p.isMine) PitchEmerald else BroadcastCyan)
            Column {
                Text(p.playerName, fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${p.clubName} • ${p.competition} • لعب ${p.appearances} (${p.minutes}د) • ${p.goals}ج / ${p.assists}ص / ${p.yellowCards}صفر",
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        StatPill(highlightValue, accentColor = ChampionGold)
    }
}

@Composable
private fun FilterChipCompact(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) PitchEmeraldDark else CardSurface,
        border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(text, fontSize = 11.sp, color = if (active) PitchEmerald else TextSecondary, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
        }
    }
}
