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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.EmojiEvents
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.WorldDirectoryEngine
import com.example.data.model.GameState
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

@Composable
fun CompetitionProfileScreen(
    game: GameState,
    competitionId: String,
    onBack: () -> Unit,
    onOpenClubProfile: (String) -> Unit,
    onOpenMyPlayer: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = remember(game, competitionId) { WorldDirectoryEngine.buildCompetitionProfile(game, competitionId) }
    var tab by remember(competitionId) { mutableIntStateOf(0) }
    val tabs = listOf("الترتيب / الأقواس", "القواعد والمباريات", "المتصدرون", "الأبطال والسجلات")

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TacticalCard(borderColor = ChampionGold.copy(alpha = 0.65f), borderWidth = 1.5.dp, modifier = Modifier.fillMaxWidth()) {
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
                        modifier = Modifier.height(48.dp).testTag("comp_profile_back_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع", tint = TextPrimary, modifier = Modifier.size(18.dp))
                    }
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(34.dp))
                    Column {
                        Text(profile.name, style = MaterialTheme.typography.headlineSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(profile.subtitle, style = MaterialTheme.typography.bodySmall, color = PitchEmerald)
                    }
                }
                StatPill(profile.kind, accentColor = ChampionGold)
            }
        }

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
                        .testTag("comp_profile_tab_$idx"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(tabs[idx], style = MaterialTheme.typography.labelLarge, color = if (active) PitchEmerald else TextSecondary)
                    }
                }
            }
        }

        TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.88f), modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when (tab) {
                    0 -> {
                        if (profile.table.isNotEmpty()) {
                            itemsIndexed(profile.table, key = { _, t -> t.id }) { idx, team ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CardSurface)
                                        .clickable { onOpenClubProfile("l:${team.id}") }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("${idx + 1}", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, color = ChampionGold, modifier = Modifier.width(24.dp))
                                        Text(team.club, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    }
                                    Text("لعب ${team.played} • فرق ${team.goalDiff} • ${team.points} نقطة", fontSize = 11.sp, color = BroadcastCyan)
                                }
                            }
                        } else if (profile.bracketRounds.isNotEmpty()) {
                            items(profile.bracketRounds) { (label, round) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CardSurface)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(label, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    StatPill(round, accentColor = BroadcastCyan)
                                }
                            }
                        } else {
                            item { Text("لا توجد بيانات ترتيب حالياً لهذه المسابقة.", color = TextSecondary) }
                        }
                    }
                    1 -> {
                        item { Text("قواعد البطولة", style = MaterialTheme.typography.titleMedium, color = ChampionGold) }
                        items(profile.rules) { r ->
                            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CardSurface).padding(12.dp)) {
                                Text("• $r", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                        }
                        item { Spacer(modifier = Modifier.height(6.dp)) }
                        item { Text("المباريات والمواعيد", style = MaterialTheme.typography.titleMedium, color = PitchEmerald) }
                        items(profile.fixtures) { f ->
                            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CardSurface).padding(12.dp)) {
                                Text(f, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                        }
                    }
                    2 -> {
                        if (profile.leaders.isEmpty()) {
                            item { Text("لا تتوفر إحصاءات متصدرين بعد لهذه البطولة.", color = TextSecondary) }
                        } else {
                            items(profile.leaders) { l ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CardSurface)
                                        .clickable {
                                            if (l.myPlayerIndex >= 0) onOpenMyPlayer(l.myPlayerIndex)
                                            else if (l.clubId.isNotBlank()) onOpenClubProfile(l.clubId)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(l.playerName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text("${l.label} • ${l.clubName}", fontSize = 11.sp, color = TextSecondary)
                                    }
                                    StatPill(l.valueText, accentColor = ChampionGold)
                                }
                            }
                        }
                    }
                    else -> {
                        item { Text("الأبطال السابقون", style = MaterialTheme.typography.titleMedium, color = ChampionGold) }
                        items(profile.pastWinners) { w ->
                            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CardSurface).padding(12.dp)) {
                                Text(w, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                        }
                        item { Spacer(modifier = Modifier.height(6.dp)) }
                        item { Text("الأرقام القياسية", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan) }
                        items(profile.records) { rec ->
                            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CardSurface).padding(12.dp)) {
                                Text(rec, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
