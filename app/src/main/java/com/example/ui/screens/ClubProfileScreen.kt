package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.GameEngine
import com.example.data.engine.ValuationEngine
import com.example.data.engine.WorldDirectoryEngine
import com.example.data.model.GameState
import com.example.ui.components.ClubCrestOrLogo
import com.example.ui.components.RatingColor
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalCard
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

@Composable
fun ClubProfileScreen(
    game: GameState,
    clubId: String,
    onBack: () -> Unit,
    onOpenClubProfile: (String) -> Unit,
    onOpenMyPlayer: (Int) -> Unit,
    onOpenCompetition: (String) -> Unit,
    onOpenTransfersForClub: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = remember(game, clubId) { WorldDirectoryEngine.buildClubProfile(game, clubId) }
    var tab by remember(clubId) { mutableIntStateOf(0) }
    val tabs = listOf("نظرة عامة", "التشكيلة", "المالية", "الطاقم", "المباريات والانتقالات", "الألقاب والمنافسون")

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Hero Banner
        TacticalCard(
            containerColor = Color.Transparent,
            borderColor = Color(profile.colorHex).copy(alpha = 0.65f),
            borderWidth = 1.5.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(profile.colorHex).copy(alpha = 0.28f),
                                MidnightPitch.copy(alpha = 0.94f),
                                CardSurface.copy(alpha = 0.94f),
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        border = BorderStroke(1.dp, CardStroke),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("club_profile_back_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع", tint = TextPrimary, modifier = Modifier.size(18.dp))
                    }
                    ClubCrestOrLogo(
                        clubIndex = profile.id.hashCode(),
                        clubColorHex = profile.colorHex,
                        clubName = profile.name,
                        logoUrl = profile.logoUrl,
                        size = 58.dp,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(profile.name, style = MaterialTheme.typography.headlineSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (profile.isMyClub) StatPill("فريقي", accentColor = PitchEmerald)
                            if (profile.isFinancesEstimated) StatPill("مالية تقديرية", accentColor = WarnAmber)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${profile.leagueName} • ${profile.divisionLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BroadcastCyan,
                                modifier = Modifier.clickable {
                                    onOpenCompetition(if (profile.leagueSlug == game.leagueSlug) "comp:league" else "comp:w:${profile.leagueSlug}")
                                },
                            )
                            Text("• ${profile.country}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClubMetricBadge("السمعة", "${profile.reputation}", ChampionGold)
                    ClubMetricBadge("القيمة", ValuationEngine.formatEuro(profile.squadValueMillions), PitchEmerald)
                    ClubMetricBadge("اللاعبون", "${profile.squad.size}", BroadcastCyan)
                }
            }
        }

        // Sub-tabs
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(tabs.indices.toList()) { idx ->
                val active = tab == idx
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) PitchEmeraldDark else CardSurface,
                    border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { tab = idx }
                        .testTag("club_profile_tab_$idx"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(tabs[idx], style = MaterialTheme.typography.labelLarge, color = if (active) PitchEmerald else TextSecondary)
                    }
                }
            }
        }

        // Content
        TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.88f), modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (tab) {
                    0 -> {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ClubInfoTile(Icons.Default.Stadium, "الملعب", "${profile.stadiumName} (~${profile.stadiumCapacity / 1000} ألف)", BroadcastCyan, Modifier.weight(1f))
                                ClubInfoTile(Icons.Default.Groups, "المدرب", profile.managerName, ChampionGold, Modifier.weight(1f))
                                ClubInfoTile(Icons.Default.AccountBalance, "الوصف", profile.foundedNote, PitchEmerald, Modifier.weight(1f))
                            }
                        }
                        item {
                            Text("التاريخ والسجل", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                        }
                        items(profile.historyLines) { line ->
                            ClubListRow(line)
                        }
                        item {
                            OutlinedButton(
                                onClick = { onOpenTransfersForClub(profile.name) },
                                border = BorderStroke(1.dp, PitchEmerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("club_open_transfers_btn"),
                            ) {
                                Text("عرض لاعبي ${profile.name} في سوق الانتقالات", color = PitchEmerald)
                            }
                        }
                    }
                    1 -> {
                        item {
                            Text("التشكيلة (${profile.squad.size} لاعب)", style = MaterialTheme.typography.titleMedium, color = PitchEmerald)
                        }
                        items(profile.squad, key = { it.id }) { p ->
                            val myIdx = if (profile.isMyClub) game.myTeam.players.indexOfFirst { it.id == p.id } else -1
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CardSurface)
                                    .clickable {
                                        if (myIdx >= 0) onOpenMyPlayer(myIdx)
                                        else onOpenTransfersForClub(profile.name)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    StatPill(p.posCode, accentColor = BroadcastCyan)
                                    Column {
                                        Text(p.name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${p.age}س • ${p.nationality} • عقد ${p.contractYears}س", fontSize = 10.sp, color = TextSecondary)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val pVal = if (p.marketValueMillions > 0.0) p.marketValueMillions else GameEngine.playerPriceDouble(p, profile.leagueSlug, profile.reputation)
                                    Text(ValuationEngine.formatEuro(pVal), fontFamily = ReadexProFontFamily, fontSize = 11.sp, color = ChampionGold)
                                    StatPill("${p.rating}", accentColor = RatingColor(p.rating))
                                }
                            }
                        }
                    }
                    2 -> {
                        item {
                            Text(
                                text = if (profile.isFinancesEstimated) "البيانات المالية (تقديرية للمنافس)" else "البيانات المالية للنادي (€)",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (profile.isFinancesEstimated) WarnAmber else PitchEmerald,
                            )
                        }
                        item { ClubListRow("ميزانية الانتقالات: ${ValuationEngine.formatEuro(profile.transferBudgetMillions)}") }
                        item { ClubListRow("ميزانية الرواتب (سنوياً): ${ValuationEngine.formatWageEuro(profile.annualWageBillMillions)} / حد ${ValuationEngine.formatWageEuro(profile.wageBudgetMillions)}") }
                        item { ClubListRow("إجمالي القيمة السوقية للتشكيلة: ${ValuationEngine.formatEuro(profile.squadValueMillions)}") }
                    }
                    3 -> {
                        item { Text("الطاقم الفني والإداري", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan) }
                        items(profile.staffList) { (name, level) ->
                            ClubListRow("$name — $level")
                        }
                    }
                    4 -> {
                        item { Text("المباريات القادمة", style = MaterialTheme.typography.titleMedium, color = PitchEmerald) }
                        items(profile.fixtures) { f -> ClubListRow(f) }
                        item { Spacer(modifier = Modifier.height(6.dp)) }
                        item { Text("آخر الانتقالات", style = MaterialTheme.typography.titleMedium, color = ChampionGold) }
                        items(profile.transfers) { tr -> ClubListRow(tr) }
                    }
                    else -> {
                        item { Text("الألقاب والإنجازات", style = MaterialTheme.typography.titleMedium, color = ChampionGold) }
                        items(profile.honours) { h -> ClubListRow(h) }
                        item { Spacer(modifier = Modifier.height(6.dp)) }
                        item { Text("المنافسون البارزون", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan) }
                        items(profile.rivals) { (rid, rname) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CardSurface)
                                    .clickable { onOpenClubProfile(rid) }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(rname, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("فتح ملف النادي ‹", fontSize = 11.sp, color = PitchEmerald)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClubMetricBadge(label: String, value: String, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(VoidNavy.copy(alpha = 0.72f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(value, fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, color = color, fontSize = 14.sp)
        Text(label, fontSize = 10.sp, color = TextSecondary)
    }
}

@Composable
private fun ClubInfoTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardSurface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Column {
            Text(label, fontSize = 10.sp, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ClubListRow(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CardSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}
