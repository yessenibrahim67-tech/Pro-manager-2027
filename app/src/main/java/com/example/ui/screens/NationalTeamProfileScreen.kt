package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.WorldDirectoryEngine
import com.example.data.model.GameState
import com.example.ui.components.RatingColor
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.MidnightPitch
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarnAmber

@Composable
fun NationalTeamProfileScreen(
    game: GameState,
    nationName: String,
    onBack: () -> Unit,
    onOpenMyPlayer: (Int) -> Unit,
    onOpenClubProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = remember(game, nationName) { WorldDirectoryEngine.buildNationalTeamProfile(game, nationName) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TacticalCard(borderColor = BroadcastCyan.copy(alpha = 0.65f), borderWidth = 1.5.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = onBack,
                        border = BorderStroke(1.dp, CardStroke),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("nation_profile_back_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع", tint = TextPrimary, modifier = Modifier.size(18.dp))
                    }
                    Icon(Icons.Default.Public, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(34.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("منتخب ${profile.name}", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            if (profile.isEstimated) StatPill("بيانات تقديرية", accentColor = WarnAmber)
                        }
                        Text("${profile.coachName} • ${profile.confederation}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("#${profile.fifaRanking}", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, color = ChampionGold, fontSize = 20.sp)
                    Text("التصنيف", fontSize = 10.sp, color = TextSecondary)
                }
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Squad list (clickable players/clubs)
            TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.88f), modifier = Modifier.weight(1.3f).fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تشكيلة المنتخب (${profile.squad.size} لاعب)", style = MaterialTheme.typography.titleMedium, color = PitchEmerald)
                    if (profile.squad.isEmpty()) {
                        Text("لا يوجد لاعبون مسجلون حالياً بهذه الجنسية داخل قاعدة البيانات المحمّلة.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(profile.squad, key = { it.first.id + ":" + it.second }) { (p, clubName) ->
                                val myIdx = game.myTeam.players.indexOfFirst { it.id == p.id }
                                val leagueTeam = game.teams.firstOrNull { it.club == clubName }
                                val wc = game.worldClubs.firstOrNull { it.name == clubName }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CardSurface)
                                        .clickable {
                                            when {
                                                myIdx >= 0 -> onOpenMyPlayer(myIdx)
                                                leagueTeam != null -> onOpenClubProfile("l:${leagueTeam.id}")
                                                wc != null -> onOpenClubProfile(wc.id)
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                        StatPill(p.posCode, accentColor = BroadcastCyan)
                                        Column {
                                            Text(p.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                            Text("$clubName • ${p.age}س", fontSize = 10.sp, color = TextSecondary)
                                        }
                                    }
                                    StatPill("${p.rating}", accentColor = RatingColor(p.rating))
                                }
                            }
                        }
                    }
                }
            }

            // Fixtures & History
            TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.88f), modifier = Modifier.weight(0.9f).fillMaxSize()) {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Text("المباريات القادمة والسجل", style = MaterialTheme.typography.titleMedium, color = ChampionGold) }
                    items(profile.fixtures) { f ->
                        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CardSurface).padding(12.dp)) {
                            Text(f, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                    item { Text("التاريخ والاتحاد", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan) }
                    items(profile.history) { h ->
                        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CardSurface).padding(12.dp)) {
                            Text(h, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}
