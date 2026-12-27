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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.GlobalSearchCategory
import com.example.data.engine.GlobalSearchItem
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@Composable
fun GlobalSearchScreen(
    game: GameState,
    initialQuery: String = "",
    onBack: () -> Unit,
    onOpenMyPlayer: (Int) -> Unit,
    onOpenClubProfile: (String) -> Unit,
    onOpenCompetitionProfile: (String) -> Unit,
    onOpenNationalTeamProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf(initialQuery) }
    var category by remember { mutableStateOf(GlobalSearchCategory.ALL) }
    val results = remember(game, query, category) {
        WorldDirectoryEngine.searchGlobal(game, query, category, limit = 100)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header + Search Box
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onBack,
                border = BorderStroke(1.dp, CardStroke),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp).testTag("global_search_back_btn"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع", tint = TextPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("رجوع", fontSize = 12.sp, color = TextPrimary)
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ابحث عن لاعب، نادٍ، منتخب، بطولة، مدرب أو ملعب...", fontSize = 12.sp, color = TextSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PitchEmerald) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PitchEmerald,
                    unfocusedBorderColor = CardStroke,
                    focusedContainerColor = MidnightPitch,
                    unfocusedContainerColor = MidnightPitch,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier.weight(1f).testTag("global_search_input"),
            )
        }

        // Category Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(GlobalSearchCategory.entries) { cat ->
                val active = cat == category
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) PitchEmeraldDark else CardSurface,
                    border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { category = cat }
                        .testTag("global_search_cat_${cat.name}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) PitchEmerald else TextSecondary,
                        )
                    }
                }
            }
        }

        // Results Count + List
        TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.88f), modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "النتائج (${results.size}) — اضغط على أي عنصر لفتح ملفه",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
                if (results.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(36.dp))
                            Text("لا توجد نتائج مطابقة لـ \"$query\"", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(results, key = { it.id }) { item ->
                            GlobalSearchResultRow(
                                item = item,
                                onClick = {
                                    when (item.category) {
                                        GlobalSearchCategory.PLAYERS -> {
                                            if (item.myPlayerIndex >= 0) onOpenMyPlayer(item.myPlayerIndex)
                                            else if (item.targetClubId.isNotBlank()) onOpenClubProfile(item.targetClubId)
                                        }
                                        GlobalSearchCategory.CLUBS,
                                        GlobalSearchCategory.MANAGERS,
                                        GlobalSearchCategory.STADIUMS -> {
                                            if (item.targetClubId.isNotBlank()) onOpenClubProfile(item.targetClubId)
                                        }
                                        GlobalSearchCategory.COMPETITIONS -> {
                                            if (item.targetCompetitionId.isNotBlank()) onOpenCompetitionProfile(item.targetCompetitionId)
                                        }
                                        GlobalSearchCategory.NATIONAL_TEAMS -> {
                                            if (item.targetNationName.isNotBlank()) onOpenNationalTeamProfile(item.targetNationName)
                                        }
                                        GlobalSearchCategory.ALL -> Unit
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalSearchResultRow(
    item: GlobalSearchItem,
    onClick: () -> Unit,
) {
    val accent = when (item.category) {
        GlobalSearchCategory.PLAYERS -> PitchEmerald
        GlobalSearchCategory.CLUBS -> BroadcastCyan
        GlobalSearchCategory.NATIONAL_TEAMS -> BroadcastCyan
        GlobalSearchCategory.COMPETITIONS -> ChampionGold
        GlobalSearchCategory.MANAGERS -> ChampionGold
        GlobalSearchCategory.STADIUMS -> TextPrimary
        GlobalSearchCategory.ALL -> PitchEmerald
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("search_item_${item.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(item.colorHex)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (item.isEstimated) StatPill("تقدير", accentColor = ChampionGold)
                }
                Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        StatPill(item.badgeText, accentColor = accent)
    }
}
