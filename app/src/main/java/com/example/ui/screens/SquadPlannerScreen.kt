package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.SquadPlannerEngine
import com.example.data.model.DepthHealth
import com.example.data.model.GameState
import com.example.data.model.PlannerEntrySource
import com.example.data.model.PlannerFit
import com.example.data.model.SquadPlannerEntry
import com.example.data.model.SquadPlannerPositionRow
import com.example.data.model.SquadPlannerSnapshot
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

private val PLANNER_FILTERS = listOf(
    "الكل",
    "ثغرات فقط",
    "عقود منتهية",
    "حراسة",
    "دفاع",
    "وسط",
    "هجوم",
)

private val AmberWarn = Color(0xFFF59E0B)

/**
 * Phase 1 — Item #1: Original 3-season Squad Planner (Depth Chart per position,
 * expiring contracts, loan returns, youth prospects, and tactical gaps).
 */
@Composable
fun SquadPlannerScreen(
    game: GameState,
    onOpenPlayerProfile: (Int) -> Unit,
    onSearchMarketForGroup: (String) -> Unit,
    onOpenYouthAcademy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var seasonOffset by remember { mutableIntStateOf(0) }
    var selectedFilter by remember { mutableStateOf("الكل") }

    val snapshot = remember(
        game.season,
        game.formationIndex,
        game.myTeam.players,
        game.loanedOut,
        game.youthSquad,
        seasonOffset,
    ) {
        SquadPlannerEngine.buildSnapshot(game, seasonOffset)
    }

    val filteredPositions = remember(snapshot, selectedFilter) {
        when (selectedFilter) {
            "ثغرات فقط" -> snapshot.positions.filter {
                it.health == DepthHealth.CRITICAL || it.health == DepthHealth.THIN
            }
            "عقود منتهية" -> snapshot.positions.filter { row ->
                row.entries.any { it.isExpiringThisSeason || it.isDepartingByThen }
            }
            "حراسة", "دفاع", "وسط", "هجوم" -> snapshot.positions.filter { it.groupAr == selectedFilter }
            else -> snapshot.positions
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        val useTwoColumns = maxWidth >= 640.dp
        val rowsChunked = remember(filteredPositions, useTwoColumns) {
            if (useTwoColumns) filteredPositions.chunked(2) else filteredPositions.map { listOf(it) }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Header: 3-season switcher + summary KPIs
            PlannerHeaderCard(
                snapshot = snapshot,
                seasonOffset = seasonOffset,
                onSelectOffset = { seasonOffset = it },
            )

            // Filter chips row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PLANNER_FILTERS.forEach { label ->
                    val active = selectedFilter == label
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) PitchEmeraldDark else CardSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { selectedFilter = label }
                            .testTag("planner_filter_$label"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = label,
                                color = if (active) PitchEmerald else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (filteredPositions.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MidnightPitch.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = PitchEmerald,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "لا توجد مراكز مطابقة لهذا الفلتر في ${snapshot.seasonLabelAr}",
                            color = TextPrimary,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 14.dp),
                ) {
                    items(rowsChunked, key = { chunk -> chunk.joinToString("-") { it.posCode } }) { chunk ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            chunk.forEach { posRow ->
                                PositionDepthCard(
                                    row = posRow,
                                    seasonOffset = seasonOffset,
                                    onOpenPlayerProfile = onOpenPlayerProfile,
                                    onSearchMarket = {
                                        onSearchMarketForGroup(SquadPlannerEngine.marketGroupForPosition(posRow.groupAr))
                                    },
                                    onOpenYouth = onOpenYouthAcademy,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (useTwoColumns && chunk.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlannerHeaderCard(
    snapshot: SquadPlannerSnapshot,
    seasonOffset: Int,
    onSelectOffset: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MidnightPitch.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, CardStroke),
        modifier = Modifier.fillMaxWidth().testTag("planner_header_card"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = ChampionGold,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "مخطط التشكيلة (3 مواسم) • خطة ${snapshot.formationName}",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "يعرض العمق المتوقع، العقود المنتهية، العائدين من الإعارة، ومواهب الأكاديمية دون تعديل الحفظ.",
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Season switcher + compact KPI pills in a scrollable row so 360dp-tall phones stay spacious
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(
                    0 to "الموسم الحالي (${snapshot.seasonNumber - seasonOffset})",
                    1 to "الموسم القادم (+1)",
                    2 to "بعد موسمين (+2)",
                ).forEach { (offset, label) ->
                    val active = seasonOffset == offset
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) ChampionGold.copy(alpha = 0.2f) else CardSurface,
                        border = BorderStroke(1.dp, if (active) ChampionGold else CardStroke),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectOffset(offset) }
                            .testTag("planner_season_tab_$offset"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Text(
                                text = label,
                                color = if (active) ChampionGold else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(Modifier.width(4.dp))

                StatPill(text = "مغطّاة: ${snapshot.coveredCount}", accentColor = PitchEmerald)
                StatPill(
                    text = "ثغرات: ${snapshot.gapCount}",
                    accentColor = if (snapshot.gapCount > 0) AlertCrimson else PitchEmerald,
                )
                StatPill(
                    text = "عقود منتهية: ${snapshot.expiringContractsCount}",
                    accentColor = if (snapshot.expiringContractsCount > 0) AmberWarn else TextSecondary,
                )
                if (seasonOffset >= 1) {
                    StatPill(text = "عائدون: ${snapshot.returningLoaneesCount}", accentColor = BroadcastCyan)
                }
                StatPill(text = "ناشئون: ${snapshot.youthProspectsCount}", accentColor = PitchEmerald)
            }
        }
    }
}

@Composable
private fun PositionDepthCard(
    row: SquadPlannerPositionRow,
    seasonOffset: Int,
    onOpenPlayerProfile: (Int) -> Unit,
    onSearchMarket: () -> Unit,
    onOpenYouth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val healthColor = when (row.health) {
        DepthHealth.CRITICAL -> AlertCrimson
        DepthHealth.THIN -> AmberWarn
        DepthHealth.CONTRACT_RISK -> BroadcastCyan
        DepthHealth.COVERED -> PitchEmerald
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSurface.copy(alpha = 0.94f),
        border = BorderStroke(
            width = if (row.health == DepthHealth.CRITICAL) 1.4.dp else 1.dp,
            color = if (row.health == DepthHealth.CRITICAL) AlertCrimson.copy(alpha = 0.75f)
            else if (row.isInActiveFormation) healthColor.copy(alpha = 0.4f)
            else CardStroke,
        ),
        modifier = modifier.testTag("planner_pos_card_${row.posCode}"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(VoidNavy)
                            .border(1.dp, healthColor.copy(alpha = 0.7f), RoundedCornerShape(9.dp)),
                    ) {
                        Text(
                            text = row.posCode,
                            color = healthColor,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.labelAr,
                            color = TextPrimary,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val slotText = if (row.isInActiveFormation) "في الخطة ×${row.slotsInFormation}" else "خارج الخطة"
                        Text(
                            text = "${row.groupAr} • $slotText • متاح: ${row.activeCount}",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = healthColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, healthColor.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        if (row.health == DepthHealth.CRITICAL || row.health == DepthHealth.THIN) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = healthColor, modifier = Modifier.size(11.dp))
                        }
                        Text(
                            text = row.health.labelAr,
                            color = healthColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Depth list
            if (row.entries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(VoidNavy.copy(alpha = 0.7f))
                        .padding(vertical = 10.dp, horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = "لا يوجد أي لاعب طبيعي أو ثانوي لهذا المركز.",
                        color = AlertCrimson,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    var activeRank = 0
                    row.entries.take(6).forEach { entry ->
                        val rankLabel = if (!entry.isDepartingByThen && entry.source != PlannerEntrySource.YOUTH_PROSPECT) {
                            activeRank++
                            "$activeRank"
                        } else if (entry.source == PlannerEntrySource.YOUTH_PROSPECT) {
                            "ش"
                        } else {
                            "×"
                        }
                        PlannerEntryRow(
                            entry = entry,
                            rankLabel = rankLabel,
                            seasonOffset = seasonOffset,
                            onClick = if (entry.playerIndex >= 0) ({ onOpenPlayerProfile(entry.playerIndex) }) else null,
                        )
                    }
                    if (row.entries.size > 6) {
                        Text(
                            text = "+ ${row.entries.size - 6} لاعبين آخرين",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }

            // Quick Action Footer for gaps / expiring / youth prospects
            if (row.health != DepthHealth.COVERED || row.youthProspectsCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (row.health != DepthHealth.COVERED) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = VoidNavy.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSearchMarket() }
                                .testTag("planner_market_${row.posCode}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("بحث في السوق", color = BroadcastCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                    if (row.youthProspectsCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = VoidNavy.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenYouth() }
                                .testTag("planner_youth_${row.posCode}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Icon(Icons.Filled.School, contentDescription = null, tint = PitchEmerald, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("الأكاديمية (${row.youthProspectsCount})", color = PitchEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlannerEntryRow(
    entry: SquadPlannerEntry,
    rankLabel: String,
    seasonOffset: Int,
    onClick: (() -> Unit)?,
) {
    val rowAlpha = if (entry.isDepartingByThen) 0.58f else 1f
    val accent = when {
        entry.isDepartingByThen -> AlertCrimson
        entry.source == PlannerEntrySource.LOAN_RETURN -> BroadcastCyan
        entry.source == PlannerEntrySource.YOUTH_PROSPECT -> PitchEmerald
        entry.fit == PlannerFit.SECONDARY -> ChampionGold
        else -> PitchEmerald
    }
    val ratingDiff = entry.projectedRating - entry.currentRating

    val baseMod = Modifier
        .fillMaxWidth()
        .alpha(rowAlpha)
        .clip(RoundedCornerShape(10.dp))
        .background(VoidNavy.copy(alpha = 0.72f))
        .border(
            1.dp,
            if (entry.isDepartingByThen || entry.isExpiringThisSeason) accent.copy(alpha = 0.45f)
            else CardStroke.copy(alpha = 0.5f),
            RoundedCornerShape(10.dp),
        )
    val rowMod = if (onClick != null) baseMod.height(48.dp).clickable { onClick() } else baseMod.height(48.dp)

    Row(
        modifier = rowMod.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f)),
        ) {
            Text(
                text = rankLabel,
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = entry.name,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (entry.fit == PlannerFit.SECONDARY) {
                    Text(
                        text = "ثانوي",
                        color = ChampionGold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            val subLabel = when {
                entry.isDepartingByThen && entry.isLoanedIn -> entry.originClubNote.ifBlank { "انتهاء إعارة" }
                entry.isDepartingByThen -> "مغادر — ينتهي عقده"
                entry.source == PlannerEntrySource.LOAN_RETURN -> entry.originClubNote
                entry.source == PlannerEntrySource.YOUTH_PROSPECT -> entry.originClubNote
                entry.isLoanedIn -> entry.originClubNote
                entry.isExpiringThisSeason -> "ينتهي عقده خلال عام"
                entry.isAgeRisk -> "تقدم في العمر (${entry.projectedAge}س)"
                else -> "${entry.projectedAge} سنة • عقد ${entry.contractYearsLeft}م"
            }
            val subColor = when {
                entry.isDepartingByThen -> AlertCrimson
                entry.isExpiringThisSeason || entry.isAgeRisk -> AmberWarn
                entry.source == PlannerEntrySource.LOAN_RETURN -> BroadcastCyan
                entry.source == PlannerEntrySource.YOUTH_PROSPECT -> PitchEmerald
                else -> TextSecondary
            }
            Text(
                text = subLabel,
                color = subColor,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Projected rating + trend arrow
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (seasonOffset > 0 && ratingDiff != 0) {
                Icon(
                    imageVector = if (ratingDiff > 0) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                    contentDescription = null,
                    tint = if (ratingDiff > 0) PitchEmerald else AlertCrimson,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = "${entry.projectedRating}",
                color = TextPrimary,
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
            )
        }

        // Small contract / status pill
        if (!entry.isDepartingByThen && entry.source == PlannerEntrySource.FIRST_TEAM) {
            val cColor = if (entry.isExpiringThisSeason || entry.isLoanedIn) AmberWarn else TextSecondary
            Text(
                text = if (entry.isLoanedIn) "إعارة" else "${entry.contractYearsLeft}م",
                color = cColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
        } else if (entry.isDepartingByThen) {
            Icon(
                imageVector = Icons.Filled.Groups,
                contentDescription = "مغادر",
                tint = AlertCrimson,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
