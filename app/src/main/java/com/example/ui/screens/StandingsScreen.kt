package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.GameEngine
import com.example.data.model.GameState
import com.example.data.model.ScorerEntry
import com.example.data.model.Team
import com.example.ui.components.ClubCrestOrLogo
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalCard
import com.example.ui.screens.standings.StatsAndAwardsPane
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.BronzeMedal
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceAlt
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.MidnightPitch
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDark
import com.example.ui.theme.PitchEmeraldDeep
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.SilverMedal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

private enum class StandingsSortCol(val label: String) {
    POINTS("نقاط"),
    DIFF("فرق"),
    GF("له"),
    GA("عليه"),
    WINS("ف"),
    DRAWS("ت"),
    LOSSES("خ"),
    PLAYED("لعب"),
    NAME("الفريق"),
}

private enum class StandingsZoneFilter(val label: String) {
    ALL("الكل"),
    TOP4("القمة (1-4)"),
    MID("الوسط"),
    BOTTOM("مناطق الهبوط"),
}

@Composable
fun StandingsScreen(
    game: GameState,
    subTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onOpenClubProfile: (String) -> Unit = {},
    onOpenCompetitionProfile: (String) -> Unit = {},
    onOpenMyPlayer: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val ranked = remember(game.teams) { GameEngine.standings(game) }
    val rankMap = remember(ranked) { ranked.mapIndexed { idx, t -> t.id to (idx + 1) }.toMap() }
    var sortCol by remember { mutableStateOf(StandingsSortCol.POINTS) }
    var sortAsc by remember { mutableStateOf(false) }
    var zoneFilter by remember { mutableStateOf(StandingsZoneFilter.ALL) }
    var onlyMineScorers by remember { mutableStateOf(false) }

    val filteredSortedRows = remember(ranked, sortCol, sortAsc, zoneFilter) {
        val total = ranked.size
        val filtered = when (zoneFilter) {
            StandingsZoneFilter.ALL -> ranked
            StandingsZoneFilter.TOP4 -> ranked.take(4)
            StandingsZoneFilter.MID -> ranked.drop(4).dropLast(3.coerceAtMost((total - 4).coerceAtLeast(0)))
            StandingsZoneFilter.BOTTOM -> ranked.takeLast(3.coerceAtMost(total))
        }
        val base = when (sortCol) {
            StandingsSortCol.POINTS -> filtered.sortedWith(compareByDescending<Team> { it.points }.thenByDescending { it.goalDiff }.thenByDescending { it.goalsFor })
            StandingsSortCol.DIFF -> filtered.sortedByDescending { it.goalDiff }
            StandingsSortCol.GF -> filtered.sortedByDescending { it.goalsFor }
            StandingsSortCol.GA -> filtered.sortedBy { it.goalsAgainst }
            StandingsSortCol.WINS -> filtered.sortedByDescending { it.wins }
            StandingsSortCol.DRAWS -> filtered.sortedByDescending { it.draws }
            StandingsSortCol.LOSSES -> filtered.sortedByDescending { it.losses }
            StandingsSortCol.PLAYED -> filtered.sortedByDescending { it.played }
            StandingsSortCol.NAME -> filtered.sortedBy { it.club }
        }
        if (sortAsc) base.reversed() else base
    }

    val scorers = remember(game.teams, onlyMineScorers) {
        GameEngine.topScorers(game, onlyMine = onlyMineScorers, limit = 25)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header + Sub-tabs (scrollable horizontally on phones)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenCompetitionProfile("comp:league") }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Text(
                    text = when (subTab) {
                        0 -> "جدول الترتيب"
                        1 -> "هدافين الدوري"
                        else -> "الإحصائيات والجوائز العالمية"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${game.leagueName} ‹  •  الموسم ${game.season}  •  الجولة ${game.round}/${game.totalRounds}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PitchEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (subTab == 1) {
                    FilterToggleChip(
                        text = if (onlyMineScorers) "هدافين فريقك فقط" else "كل الدوري",
                        active = onlyMineScorers,
                        onClick = { onlyMineScorers = !onlyMineScorers },
                        modifier = Modifier.testTag("toggle_my_scorers"),
                    )
                }
                SubTabButton(
                    text = "الترتيب",
                    selected = subTab == 0,
                    onClick = { onSelectSubTab(0) },
                    modifier = Modifier.testTag("standings_tab_table"),
                )
                SubTabButton(
                    text = "الهدافين",
                    selected = subTab == 1,
                    onClick = { onSelectSubTab(1) },
                    modifier = Modifier.testTag("standings_tab_scorers"),
                )
                SubTabButton(
                    text = "الجوائز والإحصائيات",
                    selected = subTab == 2,
                    onClick = { onSelectSubTab(2) },
                    modifier = Modifier.testTag("standings_tab_awards"),
                )
            }
        }

        if (subTab == 0) {
            // Zone Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(StandingsZoneFilter.entries) { zf ->
                    FilterToggleChip(
                        text = zf.label,
                        active = zf == zoneFilter,
                        onClick = { zoneFilter = zf },
                        modifier = Modifier.testTag("standings_filter_${zf.name}"),
                    )
                }
            }

            LeagueTableView(
                rows = filteredSortedRows,
                rankMap = rankMap,
                totalCount = ranked.size,
                myTeamId = game.myTeam.id,
                sortCol = sortCol,
                sortAsc = sortAsc,
                onToggleSort = { col ->
                    if (sortCol == col) sortAsc = !sortAsc
                    else {
                        sortCol = col
                        sortAsc = false
                    }
                },
                onOpenClubProfile = onOpenClubProfile,
                modifier = Modifier.weight(1f),
            )
        } else if (subTab == 1) {
            ScorersListView(
                game = game,
                scorers = scorers,
                onOpenClubProfile = onOpenClubProfile,
                onOpenMyPlayer = onOpenMyPlayer,
                modifier = Modifier.weight(1f),
            )
        } else {
            StatsAndAwardsPane(
                game = game,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LeagueTableView(
    rows: List<Team>,
    rankMap: Map<Int, Int>,
    totalCount: Int,
    myTeamId: Int,
    sortCol: StandingsSortCol,
    sortAsc: Boolean,
    onToggleSort: (StandingsSortCol) -> Unit,
    onOpenClubProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expandedTeamId by remember { mutableStateOf<Int?>(null) }
    TacticalCard(
        containerColor = MidnightPitch.copy(alpha = 0.88f),
        modifier = modifier.fillMaxWidth(),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompact = maxWidth < 600.dp
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Sticky Sortable Header
                stickyHeader {
                    if (isCompact) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PitchEmeraldDeep)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TableCell("#", Modifier.width(30.dp), Color.White, FontWeight.Bold)
                            SortableHeaderCell("الفريق", StandingsSortCol.NAME, sortCol, sortAsc, onToggleSort, Modifier.weight(1f), TextAlign.Start)
                            SortableHeaderCell("ل", StandingsSortCol.PLAYED, sortCol, sortAsc, onToggleSort, Modifier.width(34.dp))
                            SortableHeaderCell("فرق", StandingsSortCol.DIFF, sortCol, sortAsc, onToggleSort, Modifier.width(42.dp))
                            SortableHeaderCell("ن", StandingsSortCol.POINTS, sortCol, sortAsc, onToggleSort, Modifier.width(42.dp), defaultColor = ChampionGold)
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PitchEmeraldDeep)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TableCell("#", Modifier.width(36.dp), Color.White, FontWeight.Bold)
                            Spacer(modifier = Modifier.width(34.dp))
                            SortableHeaderCell("الفريق", StandingsSortCol.NAME, sortCol, sortAsc, onToggleSort, Modifier.weight(1f), TextAlign.Start)
                            SortableHeaderCell("لعب", StandingsSortCol.PLAYED, sortCol, sortAsc, onToggleSort, Modifier.width(48.dp))
                            SortableHeaderCell("ف", StandingsSortCol.WINS, sortCol, sortAsc, onToggleSort, Modifier.width(40.dp))
                            SortableHeaderCell("ت", StandingsSortCol.DRAWS, sortCol, sortAsc, onToggleSort, Modifier.width(40.dp))
                            SortableHeaderCell("خ", StandingsSortCol.LOSSES, sortCol, sortAsc, onToggleSort, Modifier.width(40.dp))
                            SortableHeaderCell("له", StandingsSortCol.GF, sortCol, sortAsc, onToggleSort, Modifier.width(44.dp))
                            SortableHeaderCell("عليه", StandingsSortCol.GA, sortCol, sortAsc, onToggleSort, Modifier.width(48.dp))
                            SortableHeaderCell("فرق", StandingsSortCol.DIFF, sortCol, sortAsc, onToggleSort, Modifier.width(50.dp))
                            SortableHeaderCell("نقاط", StandingsSortCol.POINTS, sortCol, sortAsc, onToggleSort, Modifier.width(58.dp), defaultColor = ChampionGold)
                        }
                    }
                }

                itemsIndexed(rows, key = { _, t -> t.id }) { _, team ->
                    val actualRank = rankMap[team.id] ?: 1
                    val isMine = team.id == myTeamId
                    val isExpanded = expandedTeamId == team.id
                    val zoneColor = when {
                        actualRank == 1 -> ChampionGold
                        actualRank <= 4 -> BroadcastCyan
                        actualRank > totalCount - 3 -> AlertCrimson
                        else -> TextSecondary
                    }
                    val rowBg = when {
                        isMine -> PitchEmeraldDark
                        actualRank % 2 == 0 -> CardSurface.copy(alpha = 0.78f)
                        else -> CardSurfaceAlt.copy(alpha = 0.78f)
                    }
                    val diff = team.goalDiff
                    val diffColor = when {
                        diff > 0 -> PitchEmerald
                        diff < 0 -> AlertCrimson
                        else -> TextSecondary
                    }

                    if (isCompact) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(rowBg)
                                .border(if (isMine) 1.5.dp else 0.dp, if (isMine) PitchEmerald else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable { expandedTeamId = if (isExpanded) null else team.id }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("standing_row_${team.id}"),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("$actualRank", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, color = zoneColor, fontSize = 13.sp, modifier = Modifier.width(26.dp), textAlign = TextAlign.Center)
                                ClubCrestOrLogo(team.id, team.colorHex, team.club, team.logoUrl, size = 24.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(team.club, style = MaterialTheme.typography.titleSmall, color = if (isMine) PitchEmerald else TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                TableCell("${team.played}", Modifier.width(34.dp), TextSecondary)
                                TableCell(if (diff > 0) "+$diff" else "$diff", Modifier.width(42.dp), diffColor, FontWeight.SemiBold)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.width(42.dp).clip(RoundedCornerShape(8.dp)).background(VoidNavy.copy(alpha = 0.85f)).padding(vertical = 3.dp),
                                ) {
                                    Text("${team.points}", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, color = ChampionGold, fontSize = 14.sp)
                                }
                            }
                            if (isExpanded) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "ف ${team.wins} • ت ${team.draws} • خ ${team.losses} • له ${team.goalsFor} • عليه ${team.goalsAgainst}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = VoidNavy,
                                        border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onOpenClubProfile("l:${team.id}") },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                            Text("ملف النادي", style = MaterialTheme.typography.labelSmall, color = BroadcastCyan)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(rowBg)
                                .border(
                                    width = if (isMine) 1.5.dp else 0.dp,
                                    color = if (isMine) PitchEmerald else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable { onOpenClubProfile("l:${team.id}") }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("standing_row_${team.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(VoidNavy.copy(alpha = 0.8f))
                                    .padding(vertical = 3.dp),
                            ) {
                                Text(
                                    text = "$actualRank",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = zoneColor,
                                    fontSize = 13.sp,
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            ClubCrestOrLogo(
                                clubIndex = team.id,
                                clubColorHex = team.colorHex,
                                clubName = team.club,
                                logoUrl = team.logoUrl,
                                size = 28.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = team.club,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isMine) PitchEmerald else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            TableCell("${team.played}", Modifier.width(48.dp), TextSecondary)
                            TableCell("${team.wins}", Modifier.width(40.dp), TextPrimary)
                            TableCell("${team.draws}", Modifier.width(40.dp), TextSecondary)
                            TableCell("${team.losses}", Modifier.width(40.dp), TextSecondary)
                            TableCell("${team.goalsFor}", Modifier.width(44.dp), TextSecondary)
                            TableCell("${team.goalsAgainst}", Modifier.width(48.dp), TextSecondary)
                            TableCell(if (diff > 0) "+$diff" else "$diff", Modifier.width(50.dp), diffColor, FontWeight.SemiBold)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(58.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(VoidNavy.copy(alpha = 0.85f))
                                    .padding(vertical = 3.dp),
                            ) {
                                Text(
                                    text = "${team.points}",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = ChampionGold,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SortableHeaderCell(
    label: String,
    col: StandingsSortCol,
    activeCol: StandingsSortCol,
    sortAsc: Boolean,
    onClick: (StandingsSortCol) -> Unit,
    modifier: Modifier,
    align: TextAlign = TextAlign.Center,
    defaultColor: Color = Color.White,
) {
    val active = col == activeCol
    val arrow = if (active) (if (sortAsc) " ▲" else " ▼") else ""
    Box(
        contentAlignment = if (align == TextAlign.Start) Alignment.CenterStart else Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick(col) }
            .testTag("standings_sort_${col.name}"),
    ) {
        Text(
            text = "$label$arrow",
            fontFamily = ReadexProFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = if (active) ChampionGold else defaultColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun ScorersListView(
    game: GameState,
    scorers: List<ScorerEntry>,
    onOpenClubProfile: (String) -> Unit,
    onOpenMyPlayer: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    TacticalCard(
        containerColor = MidnightPitch.copy(alpha = 0.88f),
        modifier = modifier.fillMaxWidth(),
    ) {
        if (scorers.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.SportsSoccer,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "لسه مفيش أهداف اتسجلت في الموسم ده",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(scorers) { index, item ->
                    val medalColor = when (index) {
                        0 -> ChampionGold
                        1 -> SilverMedal
                        2 -> BronzeMedal
                        else -> if (item.isMine) PitchEmerald else CardStroke
                    }
                    val clubTeam = game.teams.firstOrNull { it.club == item.clubName }
                    val myIdx = if (item.isMine) game.myTeam.players.indexOfFirst { it.name == item.playerName } else -1

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (item.isMine) PitchEmeraldDark else CardSurface.copy(alpha = 0.85f))
                            .border(
                                width = if (index < 3 || item.isMine) 1.5.dp else 1.dp,
                                color = medalColor.copy(alpha = if (index < 3) 0.9f else 0.45f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable {
                                if (myIdx >= 0) onOpenMyPlayer(myIdx)
                                else if (clubTeam != null) onOpenClubProfile("l:${clubTeam.id}")
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VoidNavy),
                        ) {
                            if (index == 0) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = "الأول",
                                    tint = ChampionGold,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Text(
                                    text = "${index + 1}",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (index < 3) medalColor else TextSecondary,
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.playerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = item.clubName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.isMine) PitchEmerald else TextSecondary,
                                    modifier = Modifier.clickable {
                                        if (clubTeam != null) onOpenClubProfile("l:${clubTeam.id}")
                                    },
                                )
                                Text("•", color = TextSecondary, fontSize = 10.sp)
                                Text(
                                    text = item.posCode,
                                    fontFamily = ReadexProFontFamily,
                                    fontSize = 11.sp,
                                    color = BroadcastCyan,
                                )
                            }
                        }

                        StatPill(
                            text = "⚽ ${item.goals}",
                            accentColor = ChampionGold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TableCell(
    text: String,
    modifier: Modifier,
    color: Color,
    fontWeight: FontWeight = FontWeight.Normal,
) {
    Text(
        text = text,
        fontFamily = ReadexProFontFamily,
        fontWeight = fontWeight,
        fontSize = 13.sp,
        color = color,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

@Composable
private fun SubTabButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) PitchEmeraldDeep else CardSurface,
        border = BorderStroke(1.dp, if (selected) PitchEmerald else CardStroke),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FilterToggleChip(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) ChampionGold.copy(alpha = 0.2f) else VoidNavy.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, if (active) ChampionGold else CardStroke),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) ChampionGold else TextSecondary,
            )
        }
    }
}
