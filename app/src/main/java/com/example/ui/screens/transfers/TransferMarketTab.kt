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
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign
import com.example.data.engine.TransferEngine
import com.example.data.engine.ValuationEngine
import com.example.data.engine.WorldCatalog
import com.example.data.model.DataSourceTag
import com.example.data.model.DeepMarketListing
import com.example.data.model.GameState
import com.example.data.model.MarketAgeFilter
import com.example.data.model.MarketFilters
import com.example.data.model.MarketScope
import com.example.data.model.MarketSortBy
import com.example.data.model.MarketStatusFilter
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
    onSaveFilter: (String) -> Unit = {},
    onApplySavedFilter: (String) -> Unit = {},
    onDeleteSavedFilter: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var showSaveFilterDialog by remember { mutableStateOf(false) }
    var newFilterName by remember { mutableStateOf("") }
    var compareSlotA by remember { mutableStateOf<DeepMarketListing?>(null) }
    var compareSlotB by remember { mutableStateOf<DeepMarketListing?>(null) }
    var showCompareDialog by remember { mutableStateOf(false) }

    val leagues = remember(game.worldClubs, game.leagueName) { TransferEngine.availableLeagueFilters(game) }
    val clubs = remember(game.teams, game.worldClubs) { TransferEngine.availableClubFilters(game) }
    val nations = remember(game.teams, game.worldClubs) { TransferEngine.availableNationalityFilters(game) }
    val groups = listOf("الكل", "حارس", "دفاع", "وسط", "هجوم")
    val attrOptions = remember { listOf("الكل") + WorldCatalog.OUTFIELD_ATTR_KEYS.take(6) }

    val activeFiltersCount = listOf(
        filters.leagueFilter != "الكل",
        filters.clubFilter != "الكل",
        filters.groupFilter != "الكل",
        filters.positionFilter != "الكل",
        filters.nationalityFilter != "الكل",
        filters.ageFilter != MarketAgeFilter.ALL,
        filters.statusFilter != MarketStatusFilter.ALL,
        filters.preferredFootFilter != "الكل",
        filters.minRating > 45,
        filters.minPotential > 45,
        filters.maxValueMillions < 250.0,
        filters.maxWageMillions < 50.0,
        filters.contractExpiryMaxYears < 5,
        filters.minHeightCm > 155 || filters.maxHeightCm < 210,
        filters.attrKey != "الكل" && filters.minAttrValue > 0,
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
                containerColor = VoidNavy.copy(alpha = 0.96f),
                borderColor = BroadcastCyan.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Saved filters + Save/Reset actions
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        item {
                            FilterChipBox(
                                label = "حفظ الفلتر",
                                selected = false,
                                accentColor = ChampionGold,
                                onClick = { showSaveFilterDialog = true },
                                testTag = "save_filter_btn",
                            )
                        }
                        if (activeFiltersCount > 0) {
                            item {
                                FilterChipBox(
                                    label = "إعادة ضبط",
                                    selected = false,
                                    accentColor = AlertCrimson,
                                    onClick = { onUpdateFilters { MarketFilters(scope = it.scope, sortBy = it.sortBy, sortAsc = it.sortAsc) } },
                                    testTag = "reset_filters_btn",
                                )
                            }
                        }
                        items(game.savedMarketFilters, key = { it.id }) { sf ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilterChipBox(
                                    label = "★ ${sf.name}",
                                    selected = false,
                                    accentColor = PitchEmerald,
                                    onClick = { onApplySavedFilter(sf.id) },
                                    testTag = "saved_filter_${sf.id}",
                                )
                                IconButton(
                                    onClick = { onDeleteSavedFilter(sf.id) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف الفلتر", tint = AlertCrimson, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    // Position group + Status filter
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
                        items(MarketStatusFilter.entries) { st ->
                            FilterChipBox(
                                label = st.label,
                                selected = filters.statusFilter == st,
                                accentColor = WarnAmber,
                                onClick = { onUpdateFilters { it.copy(statusFilter = st) } },
                                testTag = "filter_status_${st.name}",
                            )
                        }
                    }

                    // Exact Position Code
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TransferEngine.ALL_POSITIONS) { pos ->
                            FilterChipBox(
                                label = if (pos == "الكل") "كل المراكز" else pos,
                                selected = filters.positionFilter == pos,
                                accentColor = BroadcastCyan,
                                onClick = { onUpdateFilters { it.copy(positionFilter = pos) } },
                                testTag = "filter_pos_$pos",
                            )
                        }
                    }

                    // Age + Min Rating + Min Potential + Contract Expiry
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
                        items(listOf(45 to "أي قوة", 68 to "قوة ≥68", 75 to "قوة ≥75", 82 to "قوة ≥82", 87 to "قوة ≥87")) { (mr, lbl) ->
                            FilterChipBox(
                                label = lbl,
                                selected = filters.minRating == mr,
                                accentColor = PitchEmerald,
                                onClick = { onUpdateFilters { it.copy(minRating = mr) } },
                                testTag = "filter_minr_$mr",
                            )
                        }
                        items(listOf(45 to "أي إمكانية", 78 to "تطور ≥78", 85 to "تطور ≥85")) { (mp, lbl) ->
                            FilterChipBox(
                                label = lbl,
                                selected = filters.minPotential == mp,
                                accentColor = ChampionGold,
                                onClick = { onUpdateFilters { it.copy(minPotential = mp) } },
                                testTag = "filter_minp_$mp",
                            )
                        }
                        items(listOf(5 to "أي عقد", 1 to "عقد ≤1س", 2 to "عقد ≤2س")) { (cy, lbl) ->
                            FilterChipBox(
                                label = lbl,
                                selected = filters.contractExpiryMaxYears == cy,
                                accentColor = WarnAmber,
                                onClick = { onUpdateFilters { it.copy(contractExpiryMaxYears = cy) } },
                                testTag = "filter_con_$cy",
                            )
                        }
                    }

                    // Value € + Wage € + Foot + Height
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(1.0, 5.0, 15.0, 50.0, 100.0, 250.0)) { cap ->
                            FilterChipBox(
                                label = if (cap >= 250.0) "أي قيمة" else "≤ ${ValuationEngine.formatEuro(cap)}",
                                selected = filters.maxValueMillions == cap,
                                accentColor = ChampionGold,
                                onClick = { onUpdateFilters { it.copy(maxValueMillions = cap, maxPriceMillions = cap.toInt().coerceAtLeast(1)) } },
                                testTag = "filter_val_${cap.toInt()}",
                            )
                        }
                        items(listOf(0.5, 2.0, 10.0, 50.0)) { wc ->
                            FilterChipBox(
                                label = if (wc >= 50.0) "أي راتب" else "راتب ≤${ValuationEngine.formatEuro(wc)}",
                                selected = filters.maxWageMillions == wc,
                                accentColor = BroadcastCyan,
                                onClick = { onUpdateFilters { it.copy(maxWageMillions = wc) } },
                                testTag = "filter_wage_${(wc * 10).toInt()}",
                            )
                        }
                        items(listOf("الكل", "يمين", "شمال", "الاتنين")) { ft ->
                            FilterChipBox(
                                label = if (ft == "الكل") "أي قدم" else ft,
                                selected = filters.preferredFootFilter == ft,
                                accentColor = PitchEmerald,
                                onClick = { onUpdateFilters { it.copy(preferredFootFilter = ft) } },
                                testTag = "filter_foot_$ft",
                            )
                        }
                        item {
                            FilterChipBox(
                                label = if (filters.minHeightCm >= 185) "طول ≥185 ✓" else "طول ≥185",
                                selected = filters.minHeightCm >= 185,
                                accentColor = BroadcastCyan,
                                onClick = { onUpdateFilters { it.copy(minHeightCm = if (it.minHeightCm >= 185) 155 else 185) } },
                                testTag = "filter_tall",
                            )
                        }
                    }

                    // Key Attribute filter
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(attrOptions) { ak ->
                            FilterChipBox(
                                label = if (ak == "الكل") "أي مهارة" else "$ak ≥75",
                                selected = filters.attrKey == ak,
                                accentColor = ChampionGold,
                                onClick = { onUpdateFilters { it.copy(attrKey = ak, minAttrValue = if (ak == "الكل") 0 else 75) } },
                                testTag = "filter_attr_$ak",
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

                    // Club Picker Row
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(clubs.take(30)) { cl ->
                            FilterChipBox(
                                label = if (cl == "الكل") "كل الأندية" else cl,
                                selected = filters.clubFilter == cl,
                                accentColor = BroadcastCyan,
                                onClick = { onUpdateFilters { it.copy(clubFilter = cl) } },
                                testTag = "filter_club_$cl",
                            )
                        }
                    }

                    // Nationality Picker Row
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(nations.take(25)) { nt ->
                            FilterChipBox(
                                label = if (nt == "الكل") "كل الجنسيات" else nt,
                                selected = filters.nationalityFilter == nt,
                                accentColor = WarnAmber,
                                onClick = { onUpdateFilters { it.copy(nationalityFilter = nt) } },
                                testTag = "filter_nat_$nt",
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "النتائج: ${listings.size} لاعب من ${game.teams.size + game.worldClubs.size} نادي",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                if (compareSlotA != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BroadcastCyan.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, BroadcastCyan),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (compareSlotA != null && compareSlotB != null) showCompareDialog = true
                                else compareSlotA = null
                            }
                            .testTag("open_compare_banner_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(
                                text = if (compareSlotB != null) "مقارنة (2/2) ✓" else "مقارنة: ${compareSlotA?.listing?.player?.name.orEmpty().take(10)}...",
                                fontSize = 11.sp,
                                color = BroadcastCyan,
                            )
                        }
                    }
                }
            }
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
                        onAddToCompare = {
                            when {
                                compareSlotA == null || compareSlotA?.listing?.player?.id == selected.listing.player.id -> {
                                    compareSlotA = selected
                                }
                                else -> {
                                    compareSlotB = selected
                                    showCompareDialog = true
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    if (showSaveFilterDialog) {
        AlertDialog(
            onDismissRequest = { showSaveFilterDialog = false },
            containerColor = MidnightPitch,
            title = { Text("حفظ الفلتر الحالي", color = ChampionGold) },
            text = {
                OutlinedTextField(
                    value = newFilterName,
                    onValueChange = { newFilterName = it },
                    placeholder = { Text("مثال: مواهب مصر تحت 23", color = TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PitchEmerald,
                        unfocusedBorderColor = CardStroke,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("save_filter_name_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveFilter(newFilterName)
                        newFilterName = ""
                        showSaveFilterDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                    modifier = Modifier.height(48.dp).testTag("confirm_save_filter_btn"),
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveFilterDialog = false }, modifier = Modifier.height(48.dp)) {
                    Text("إلغاء", color = TextSecondary)
                }
            },
        )
    }

    val slotA = compareSlotA
    val slotB = compareSlotB
    if (showCompareDialog && slotA != null && slotB != null) {
        val a = slotA
        val b = slotB
        AlertDialog(
            onDismissRequest = { showCompareDialog = false },
            containerColor = MidnightPitch,
            title = { Text("مقارنة لاعبين جنباً إلى جنب", color = ChampionGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(a.listing.player.name, color = PitchEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("المعيار", color = TextSecondary, fontSize = 11.sp, modifier = Modifier.width(68.dp), textAlign = TextAlign.Center)
                        Text(b.listing.player.name, color = BroadcastCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    val compareRows = listOf(
                        Triple("النادي", a.listing.sellerClubName, b.listing.sellerClubName),
                        Triple("الدوري", a.leagueName.take(12), b.leagueName.take(12)),
                        Triple("المركز", a.listing.player.posCode, b.listing.player.posCode),
                        Triple("القوة", a.ratingDisplay, b.ratingDisplay),
                        Triple("الإمكانية", a.potentialDisplay, b.potentialDisplay),
                        Triple("القيمة", ValuationEngine.formatEuro(a.marketValueMillions), ValuationEngine.formatEuro(b.marketValueMillions)),
                        Triple("المطلوب", ValuationEngine.formatEuro(a.askingPriceMillions), ValuationEngine.formatEuro(b.askingPriceMillions)),
                        Triple("الراتب", a.wageDisplay, b.wageDisplay),
                        Triple("السن", "${a.listing.player.age}", "${b.listing.player.age}"),
                        Triple("العقد", "${a.listing.player.contractYears}س", "${b.listing.player.contractYears}س"),
                        Triple("القدم", a.listing.player.preferredFoot, b.listing.player.preferredFoot),
                        Triple("الطول", "${a.listing.player.heightCm}سم", "${b.listing.player.heightCm}سم"),
                    )
                    compareRows.forEach { (lbl, av, bv) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(VoidNavy.copy(alpha = 0.72f))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(av, fontSize = 11.sp, color = TextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(lbl, fontSize = 10.sp, color = TextSecondary, modifier = Modifier.width(68.dp), textAlign = TextAlign.Center)
                            Text(bv, fontSize = 11.sp, color = TextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showCompareDialog = false },
                    modifier = Modifier.height(48.dp),
                ) { Text("إغلاق", color = PitchEmerald) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        compareSlotA = null
                        compareSlotB = null
                        showCompareDialog = false
                    },
                    modifier = Modifier.height(48.dp),
                ) { Text("مسح المقارنة", color = AlertCrimson) }
            },
        )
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
                    if (item.isMyClub) {
                        TinyBadge("فريقي", PitchEmerald)
                    } else if (item.isTransferListed) {
                        TinyBadge("معروض", ChampionGold)
                    } else if (item.isLoanListed) {
                        TinyBadge("للإعارة", BroadcastCyan)
                    } else if (item.isUnhappy) {
                        TinyBadge("غير سعيد", WarnAmber)
                    }
                    if (!item.isMyClub && item.dataSourceTag != DataSourceTag.REAL) {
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
                        text = if (item.isMyClub) "لاعبك" else "اهتمام: ${item.interestLevel}",
                        fontSize = 9.sp,
                        color = if (item.isMyClub) PitchEmerald else interestColor,
                    )
                    Text(
                        text = ValuationEngine.formatEuro(if (item.askingPriceMillions > 0.0) item.askingPriceMillions else item.listing.askingPrice.toDouble()),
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
    onAddToCompare: () -> Unit = {},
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

        // Key Valuations (Unified €)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MarketMetricBox("القوة", item.ratingDisplay, RatingColor((item.ratingLow + item.ratingHigh) / 2), Modifier.weight(1f))
            MarketMetricBox("الإمكانية", item.potentialDisplay, PitchEmerald, Modifier.weight(1f))
            MarketMetricBox("القيمة", ValuationEngine.formatEuro(item.marketValueMillions), ChampionGold, Modifier.weight(1f))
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
            OutlinedButton(
                onClick = onAddToCompare,
                border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastCyan),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("compare_market_player_btn"),
            ) {
                Icon(Icons.Default.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("إضافة للمقارنة جنباً إلى جنب", style = MaterialTheme.typography.labelLarge)
            }
            if (!item.isMyClub && item.knowledgePct < 100 && !item.isBeingScouted) {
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
                        text = if (scoutCost == 0) "إرسال كشاف (مجاني)" else "إرسال كشاف للتأكيد (${ValuationEngine.formatEuroInt(scoutCost)})",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            if (!item.isMyClub) {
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
            } else {
                StatPill("هذا اللاعب ضمن فريقك — استخدم ملفه الشخصي للإعارة أو قائمة الانتقالات", PitchEmerald)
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
