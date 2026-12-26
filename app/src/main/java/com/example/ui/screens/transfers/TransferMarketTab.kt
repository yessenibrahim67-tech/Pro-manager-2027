package com.example.ui.screens.transfers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.data.engine.TransferEngine
import com.example.data.model.DataSourceTag
import com.example.data.model.DeepMarketListing
import com.example.data.model.GameState
import com.example.data.model.MarketAgeFilter
import com.example.data.model.MarketFilters
import com.example.data.model.MarketScope
import com.example.data.model.MarketSortBy
import com.example.ui.components.ClubCrestOrLogo
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.RatingColor
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceAlt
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
fun TransferMarketTab(
    game: GameState,
    listings: List<DeepMarketListing>,
    selected: DeepMarketListing?,
    searchQuery: String,
    filters: MarketFilters,
    onSearchChange: (String) -> Unit,
    onUpdateFilters: ((MarketFilters) -> MarketFilters) -> Unit,
    onSelectPlayer: (String) -> Unit,
    onStartScouting: (DeepMarketListing) -> Unit,
    onToggleShortlist: (String) -> Unit,
    onOpenNegotiation: (DeepMarketListing) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAdvancedFilters by remember { mutableStateOf(false) }
    val leagues = remember(game.worldClubs, game.leagueName) { TransferEngine.availableLeagueFilters(game) }
    val groups = listOf("الكل", "حارس", "دفاع", "وسط", "هجوم")
    val activeFiltersCount = listOf(
        filters.leagueFilter != "الكل",
        filters.ageFilter != MarketAgeFilter.ALL,
        filters.onlyExpiringContract,
        filters.onlyListedOrUnhappy,
        filters.maxPriceMillions < 250,
    ).count { it }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Search + Scope + Filters Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("ابحث باللاعب، النادي، الدوري، الجنسية...", fontSize = 11.sp, color = TextSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح البحث", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PitchEmerald,
                    unfocusedBorderColor = CardStroke,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = VoidNavy.copy(alpha = 0.88f),
                    unfocusedContainerColor = VoidNavy.copy(alpha = 0.88f),
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.width(240.dp).testTag("market_search_input"),
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(MarketScope.entries) { scope ->
                    val label = if (scope == MarketScope.SHORTLIST) "${scope.label} (${game.shortlistIds.size})" else scope.label
                    FilterChipBox(
                        label = label,
                        selected = filters.scope == scope,
                        accentColor = if (scope == MarketScope.SHORTLIST) ChampionGold else PitchEmerald,
                        onClick = { onUpdateFilters { it.copy(scope = scope) } },
                        testTag = "scope_${scope.name}",
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (showAdvancedFilters || activeFiltersCount > 0) BroadcastCyan.copy(alpha = 0.2f) else CardSurface,
                border = BorderStroke(1.dp, if (showAdvancedFilters || activeFiltersCount > 0) BroadcastCyan else CardStroke),
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showAdvancedFilters = !showAdvancedFilters }
                    .testTag("toggle_filters_btn"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 12.dp),
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = "فلاتر متقدمة", tint = BroadcastCyan, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (activeFiltersCount > 0) "فلاتر ($activeFiltersCount)" else "فلاتر",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (activeFiltersCount > 0) BroadcastCyan else TextPrimary,
                    )
                }
            }
        }

        // Collapsible Advanced Filter Drawer
        AnimatedVisibility(visible = showAdvancedFilters) {
            TacticalCard(
                containerColor = VoidNavy.copy(alpha = 0.94f),
                borderColor = BroadcastCyan.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Position + Status Toggles
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(groups) { g ->
                            FilterChipBox(
                                label = g,
                                selected = filters.groupFilter == g,
                                accentColor = PitchEmerald,
                                onClick = { onUpdateFilters { it.copy(groupFilter = g) } },
                                testTag = "market_group_$g",
                            )
                        }
                        item {
                            FilterChipBox(
                                label = "عقد ينتهي (≤1س)",
                                selected = filters.onlyExpiringContract,
                                accentColor = ChampionGold,
                                onClick = { onUpdateFilters { it.copy(onlyExpiringContract = !it.onlyExpiringContract) } },
                                testTag = "filter_expiring",
                            )
                        }
                        item {
                            FilterChipBox(
                                label = "معروض / غير سعيد",
                                selected = filters.onlyListedOrUnhappy,
                                accentColor = WarnAmber,
                                onClick = { onUpdateFilters { it.copy(onlyListedOrUnhappy = !it.onlyListedOrUnhappy) } },
                                testTag = "filter_listed",
                            )
                        }
                    }
                    // League + Age + Max Price
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MarketAgeFilter.entries) { af ->
                            FilterChipBox(
                                label = af.label,
                                selected = filters.ageFilter == af,
                                accentColor = BroadcastCyan,
                                onClick = { onUpdateFilters { it.copy(ageFilter = af) } },
                                testTag = "filter_age_${af.name}",
                            )
                        }
                        items(listOf(10, 30, 60, 250)) { cap ->
                            FilterChipBox(
                                label = if (cap == 250) "أي سعر" else "≤ $cap م",
                                selected = filters.maxPriceMillions == cap,
                                accentColor = ChampionGold,
                                onClick = { onUpdateFilters { it.copy(maxPriceMillions = cap) } },
                                testTag = "filter_price_$cap",
                            )
                        }
                    }
                    // League Picker Row
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(leagues) { lg ->
                            FilterChipBox(
                                label = lg,
                                selected = filters.leagueFilter == lg,
                                accentColor = PitchEmerald,
                                onClick = { onUpdateFilters { it.copy(leagueFilter = lg) } },
                                testTag = "filter_league_$lg",
                            )
                        }
                    }
                }
            }
        }

        // Compact Sort Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "النتائج: ${listings.size} لاعب من ${game.teams.size - 1 + game.worldClubs.size} نادي دائم",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(MarketSortBy.entries) { sort ->
                    val isActive = filters.sortBy == sort
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isActive) PitchEmeraldDark else CardSurface.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, if (isActive) PitchEmerald else CardStroke.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onUpdateFilters {
                                    if (it.sortBy == sort) it.copy(sortAsc = !it.sortAsc)
                                    else it.copy(sortBy = sort, sortAsc = sort == MarketSortBy.AGE || sort == MarketSortBy.CONTRACT)
                                }
                            },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) {
                            Text(sort.label, fontSize = 11.sp, color = if (isActive) PitchEmerald else TextSecondary)
                            if (isActive) {
                                Icon(
                                    imageVector = if (filters.sortAsc) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    tint = PitchEmerald,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (listings.isEmpty()) {
            TacticalCard(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(38.dp))
                        Text(
                            text = if (filters.scope == MarketScope.SHORTLIST) "القائمة المختصرة فارغة — احفظ أي لاعب من السوق العالمي" else "لا يوجد لاعبين مطابقين للبحث أو الفلاتر الحالية",
                            color = TextSecondary,
                        )
                    }
                }
            }
            return
        }

        // Main Split Desktop Layout: Table (Right in RTL) + Inspector (Left in RTL)
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TacticalCard(
                containerColor = MidnightPitch.copy(alpha = 0.92f),
                modifier = Modifier.weight(1.25f).fillMaxHeight(),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    items(listings.take(120), key = { "${it.worldClubId}_${it.listing.player.id}" }) { item ->
                        MarketPlayerRow(
                            item = item,
                            isSelected = item.listing.player.id == selected?.listing?.player?.id,
                            isShortlisted = item.listing.player.id in game.shortlistIds,
                            onClick = { onSelectPlayer(item.listing.player.id) },
                        )
                    }
                }
            }

            TacticalCard(
                containerColor = MidnightPitch.copy(alpha = 0.95f),
                borderColor = PitchEmerald.copy(alpha = 0.45f),
                modifier = Modifier.weight(0.95f).fillMaxHeight(),
            ) {
                if (selected == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("اختر لاعباً لعرض تقرير الكشافة والتفاوض", color = TextSecondary)
                    }
                } else {
                    MarketPlayerInspector(
                        game = game,
                        item = selected,
                        onStartScouting = { onStartScouting(selected) },
                        onToggleShortlist = { onToggleShortlist(selected.listing.player.id) },
                        onOpenNegotiation = { onOpenNegotiation(selected) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MarketPlayerRow(
    item: DeepMarketListing,
    isSelected: Boolean,
    isShortlisted: Boolean,
    onClick: () -> Unit,
) {
    val p = item.listing.player
    val interestColor = when (item.interestLevel) {
        "مرتفع" -> PitchEmerald
        "متوسط" -> BroadcastCyan
        "منخفض" -> WarnAmber
        else -> AlertCrimson
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) CardSurfaceAlt else CardSurface.copy(alpha = 0.80f),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) PitchEmerald else CardStroke.copy(alpha = 0.55f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("market_row_${p.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlayerAvatar(p.name, p.photoUrl, size = 36.dp, accentColor = if (item.knowledgePct >= 95) PitchEmerald else CardStroke)
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = p.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isShortlisted) Icon(Icons.Default.Bookmark, contentDescription = "مختصرة", tint = ChampionGold, modifier = Modifier.size(13.dp))
                    if (item.isBeingScouted) Icon(Icons.Default.TravelExplore, contentDescription = "تحت الكشف", tint = BroadcastCyan, modifier = Modifier.size(13.dp))
                    if (item.activeRivalBids > 0) Icon(Icons.Default.LocalFireDepartment, contentDescription = "منافسة", tint = AlertCrimson, modifier = Modifier.size(13.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "${item.listing.sellerClubName} • ${item.leagueName.take(16)} • ${p.posCode} • ${p.age}س",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.isTransferListed) {
                        TinyBadge("معروض", ChampionGold)
                    } else if (item.isUnhappy) {
                        TinyBadge("غير سعيد", WarnAmber)
                    }
                    if (item.dataSourceTag != DataSourceTag.REAL) {
                        TinyBadge("تقدير", BroadcastCyan)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = item.ratingDisplay,
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = RatingColor((item.ratingLow + item.ratingHigh) / 2),
                    )
                    Text(
                        text = "↗${item.potentialDisplay}",
                        fontFamily = ReadexProFontFamily,
                        fontSize = 9.sp,
                        color = if (item.knowledgePct >= 95) PitchEmerald else TextSecondary,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "اهتمام: ${item.interestLevel}",
                        fontSize = 9.sp,
                        color = interestColor,
                    )
                    Text(
                        text = "${item.listing.askingPrice} م",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = ChampionGold,
                    )
                }
            }
        }
    }
}

@Composable
private fun MarketPlayerInspector(
    game: GameState,
    item: DeepMarketListing,
    onStartScouting: () -> Unit,
    onToggleShortlist: () -> Unit,
    onOpenNegotiation: () -> Unit,
) {
    val p = item.listing.player
    val isShortlisted = p.id in game.shortlistIds
    val scoutCost = if (game.scoutLevel >= 4) 0 else 1
    val lockedUntil = game.lockedOutPlayerDays[p.id] ?: 0
    val isLocked = lockedUntil > game.currentDay
    val knowledgeFrac = (item.knowledgePct / 100f).coerceIn(0f, 1f)
    val spread = ((100 - item.knowledgePct) / 12).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PlayerAvatar(p.name, p.photoUrl, size = 54.dp, accentColor = RatingColor((item.ratingLow + item.ratingHigh) / 2))
            Column(modifier = Modifier.weight(1f)) {
                Text(p.name, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClubCrestOrLogo(item.listing.sellerClubId.coerceAtLeast(0), 0xFF39C6E6L, item.listing.sellerClubName, item.listing.sellerLogoUrl, size = 18.dp)
                    Text("${item.listing.sellerClubName} • ${item.leagueName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("${p.posCode} • ${p.age}س • ${p.nationality} • عقد ${p.contractYears}س", style = MaterialTheme.typography.bodySmall, color = BroadcastCyan)
                }
            }
            IconButton(
                onClick = onToggleShortlist,
                modifier = Modifier.testTag("shortlist_btn"),
            ) {
                Icon(
                    imageVector = if (isShortlisted) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = "حفظ في المختصرة",
                    tint = if (isShortlisted) ChampionGold else TextSecondary,
                )
            }
        }

        // Data Source / Estimate Honesty Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(VoidNavy.copy(alpha = 0.85f))
                .border(1.dp, if (item.isDataEstimated) WarnAmber.copy(alpha = 0.45f) else PitchEmerald.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Default.Info, contentDescription = null, tint = if (item.isDataEstimated) WarnAmber else PitchEmerald, modifier = Modifier.size(14.dp))
            Text(
                text = when (item.dataSourceTag) {
                    DataSourceTag.REAL -> "هوية اللاعب حقيقية • القيم/الرواتب والسمات الإضافية تقديرية للمحاكاة"
                    DataSourceTag.ESTIMATED -> "بيانات تقديرية (لم يُجلب ملف رسمي كامل بعد)"
                    DataSourceTag.GENERATED -> "لاعب مُنشأ للمحاكاة لاستكمال عمق النادي"
                },
                fontSize = 10.sp,
                color = if (item.isDataEstimated) WarnAmber else PitchEmerald,
            )
        }

        // Key Valuations
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MarketMetricBox("القوة", item.ratingDisplay, RatingColor((item.ratingLow + item.ratingHigh) / 2), Modifier.weight(1f))
            MarketMetricBox("الإمكانية", item.potentialDisplay, PitchEmerald, Modifier.weight(1f))
            MarketMetricBox("التقدير", "~${item.listing.askingPrice}م", ChampionGold, Modifier.weight(1f))
            MarketMetricBox("الراتب", item.wageDisplay, BroadcastCyan, Modifier.weight(1f))
        }

        // Club Status & Interest Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatPill("اهتمام اللاعب: ${item.interestLevel}", when (item.interestLevel) {
                "مرتفع" -> PitchEmerald
                "متوسط" -> BroadcastCyan
                "منخفض" -> WarnAmber
                else -> AlertCrimson
            })
            if (item.isRival) StatPill("منافس مباشر", AlertCrimson)
            if (item.playsContinental) StatPill("مشاركة قارية", ChampionGold)
        }

        // Scouting Knowledge Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (item.knowledgePct >= 95) PitchEmeraldDark.copy(alpha = 0.50f) else VoidNavy.copy(alpha = 0.85f))
                .border(1.dp, if (item.knowledgePct >= 95) PitchEmerald.copy(alpha = 0.55f) else CardStroke, RoundedCornerShape(12.dp))
                .padding(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = if (item.isBeingScouted) "🔭 جاري المتابعة الميدانية..." else "🔭 معرفة الكشافة: ${item.knowledgePct}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (item.knowledgePct >= 95) PitchEmerald else BroadcastCyan,
                    )
                    Text("سمعة النادي: ${item.clubReputation}", fontSize = 10.sp, color = TextSecondary)
                }
                LinearProgressIndicator(
                    progress = { knowledgeFrac },
                    color = if (item.knowledgePct >= 95) PitchEmerald else BroadcastCyan,
                    trackColor = CardSurfaceAlt,
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                )
                Text(item.listing.scoutReport, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                if (item.pros.isNotEmpty() || item.cons.isNotEmpty()) {
                    item.pros.forEach { Text("✓ $it", fontSize = 10.sp, color = PitchEmerald) }
                    item.cons.forEach { Text("! $it", fontSize = 10.sp, color = WarnAmber) }
                }
            }
        }

        // Uncertain Attributes Grid
        val attrs = p.attributes.entries.take(6).toList()
        if (attrs.isNotEmpty()) {
            attrs.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (k, v) ->
                        val label = if (spread == 0) "$v" else "${(v - spread).coerceAtLeast(20)}–${(v + spread).coerceAtMost(99)}"
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CardSurface)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(k, fontSize = 11.sp, color = TextSecondary)
                            Text(
                                text = label,
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (spread == 0 && v >= 78) PitchEmerald else TextPrimary,
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        if (isLocked) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AlertCrimson.copy(alpha = 0.16f))
                    .border(1.dp, AlertCrimson.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(16.dp))
                Text("المفاوضات مجمدة حتى اليوم $lockedUntil بعد انسحاب سابق.", fontSize = 11.sp, color = AlertCrimson)
            }
        }

        Spacer(modifier = Modifier.weight(1f, fill = true))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (item.knowledgePct < 100 && !item.isBeingScouted) {
                OutlinedButton(
                    onClick = onStartScouting,
                    border = BorderStroke(1.dp, BroadcastCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("scout_player_btn"),
                ) {
                    Icon(Icons.Default.TravelExplore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (scoutCost == 0) "إرسال كشاف (مجاني)" else "إرسال كشاف للتأكيد (-1م)",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Button(
                onClick = onOpenNegotiation,
                enabled = !isLocked,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (game.isTransferWindowOpen) PitchEmeraldDeep else ChampionGold.copy(alpha = 0.22f),
                    contentColor = if (game.isTransferWindowOpen) Color.White else ChampionGold,
                    disabledContainerColor = CardSurfaceAlt,
                    disabledContentColor = TextSecondary,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_negotiation_btn"),
            ) {
                Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        isLocked -> "مفاوضات مجمدة مؤقتاً"
                        game.isTransferWindowOpen -> "بدء التفاوض (نادي ← وكيل)"
                        else -> "اتفاق مسبق للنافذة القادمة"
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun FilterChipBox(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accentColor.copy(alpha = 0.20f) else CardSurface,
        border = BorderStroke(1.dp, if (selected) accentColor else CardStroke),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) accentColor else TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MarketMetricBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(VoidNavy.copy(alpha = 0.85f))
            .border(1.dp, CardStroke.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(vertical = 7.dp, horizontal = 4.dp),
    ) {
        Text(label, fontSize = 9.sp, color = TextSecondary, maxLines = 1)
        Text(value, fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = color, maxLines = 1)
    }
}

@Composable
private fun TinyBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 4.dp, vertical = 1.dp),
    ) {
        Text(text, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}
