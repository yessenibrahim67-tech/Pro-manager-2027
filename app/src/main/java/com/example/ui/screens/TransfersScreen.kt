package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.engine.GameEngine
import com.example.data.engine.TransferEngine
import com.example.data.engine.ValuationEngine
import com.example.data.model.ClubBidTerms
import com.example.data.model.DeepMarketListing
import com.example.data.model.GameState
import com.example.data.model.MarketFilters
import com.example.data.model.NegotiationSession
import com.example.data.model.PlayerContractTerms
import com.example.data.model.TransferWindowStatus
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalCard
import com.example.ui.screens.transfers.ContractsAndLoansTab
import com.example.ui.screens.transfers.IncomingOffersDeepTab
import com.example.ui.screens.transfers.ScoutingAssignmentsTab
import com.example.ui.screens.transfers.TransferHistoryDeepTab
import com.example.ui.screens.transfers.TransferMarketTab
import com.example.ui.screens.transfers.TwoStageNegotiationDialog
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceAlt
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ChampionGoldDark
import com.example.ui.theme.MidnightPitch
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDeep
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@Composable
fun TransfersScreen(
    game: GameState,
    subTab: Int,
    searchQuery: String,
    filters: MarketFilters,
    selectedPlayerId: String?,
    activeNegotiation: NegotiationSession?,
    historyFilter: Int,
    isFetchingWorldLeague: Boolean,
    onSelectSubTab: (Int) -> Unit,
    onSearchChange: (String) -> Unit,
    onUpdateFilters: ((MarketFilters) -> MarketFilters) -> Unit,
    onSelectPlayer: (String) -> Unit,
    onUpgradeScouts: () -> Unit,
    onStartScouting: (DeepMarketListing) -> Unit,
    onToggleShortlist: (String) -> Unit,
    onOpenNegotiation: (DeepMarketListing) -> Unit,
    onCloseNegotiation: () -> Unit,
    onSubmitClubBid: (ClubBidTerms) -> Unit,
    onAcceptClubCounter: () -> Unit,
    onSubmitPlayerContract: (PlayerContractTerms) -> Unit,
    onAcceptPlayerCounter: () -> Unit,
    onAcceptOffer: (String) -> Unit,
    onCounterOffer: (String) -> Unit,
    onCounterOfferCustom: (String, Double) -> Unit = { id, _ -> onCounterOffer(id) },
    onRejectOffer: (String) -> Unit,
    onExerciseBuyOption: (String) -> Unit,
    onFetchWorldLeague: (String) -> Unit,
    onSelectHistoryFilter: (Int) -> Unit,
    onSaveFilter: (String) -> Unit = {},
    onApplySavedFilter: (String) -> Unit = {},
    onDeleteSavedFilter: (String) -> Unit = {},
    onCancelScouting: (String) -> Unit = {},
    onReturnInboundLoan: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val windowStatus = game.transferWindowStatus
    val windowColor = when (windowStatus) {
        TransferWindowStatus.SUMMER -> PitchEmerald
        TransferWindowStatus.WINTER -> BroadcastCyan
        TransferWindowStatus.CLOSED -> AlertCrimson
    }
    val windowCountdownText = if (game.isTransferWindowOpen) {
        "باقي ${game.transferWindowRoundsLeft} جولة"
    } else {
        "يفتح بعد ${game.transferWindowRoundsLeft} جولة"
    }
    val worldClubsCount = (game.teams.size - 1).coerceAtLeast(0) + game.worldClubs.size
    val scoutCost = GameEngine.scoutUpgradeCost(game.scoutLevel)
    val activeContractsBadge = game.inboundLoans.size + game.pendingTransfers.size + game.activeInstallments.size

    val listings = remember(
        game.teams,
        game.worldClubs,
        game.scoutKnowledge,
        game.scoutingAssignments,
        game.shortlistIds,
        game.scoutLevel,
        game.lockedOutPlayerDays,
        game.pricingVersion,
        searchQuery,
        filters,
    ) {
        TransferEngine.buildDeepMarket(game, searchQuery, filters)
    }
    val trBud = ValuationEngine.effectiveTransferBudget(game)
    val wgBud = ValuationEngine.effectiveWageBudget(game)
    val wgUsed = remember(game.myTeam.players) { ValuationEngine.squadAnnualWageBill(game.myTeam.players) }
    val selectedListing = listings.firstOrNull { it.listing.player.id == selectedPlayerId } ?: listings.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Window Status, Worldwide Coverage & Scouts Header Card
        TacticalCard(
            containerColor = MidnightPitch.copy(alpha = 0.94f),
            borderColor = windowColor.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(windowColor.copy(alpha = 0.16f), Color.Transparent)))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(windowColor.copy(alpha = 0.18f))
                            .border(1.dp, windowColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = "سوق الانتقالات العالمي",
                            tint = windowColor,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "مركز الانتقالات العالمي",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            StatPill("${windowStatus.label} • $windowCountdownText", windowColor)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = "الكشافة ${game.scoutLevel}/5",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            repeat(5) { idx ->
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = if (idx < game.scoutLevel) ChampionGold else CardStroke,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            Text(
                                text = "• الانتقالات: ${ValuationEngine.formatEuro(trBud)} • الرواتب: ${ValuationEngine.formatEuro(wgUsed)}/${ValuationEngine.formatEuro(wgBud)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampionGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = BroadcastCyan,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "$worldClubsCount نادي",
                                style = MaterialTheme.typography.bodySmall,
                                color = BroadcastCyan,
                            )
                        }
                    }
                }

                if (game.scoutLevel < 5) {
                    Button(
                        onClick = onUpgradeScouts,
                        enabled = game.money >= scoutCost,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampionGold,
                            contentColor = VoidNavy,
                            disabledContainerColor = CardSurfaceAlt,
                            disabledContentColor = TextSecondary,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("upgrade_scouts_btn"),
                    ) {
                        Icon(Icons.Default.Upgrade, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تطوير الكشافة (${ValuationEngine.formatEuroInt(scoutCost)})", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                } else {
                    StatPill("كشافة عالمية", ChampionGold, ChampionGoldDark)
                }
            }
        }

        // Deadline Day & FFP Embargo live banners
        if (game.isDeadlineDay) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AlertCrimson.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, AlertCrimson),
                modifier = Modifier.fillMaxWidth().testTag("deadline_day_banner"),
            ) {
                Text(
                    text = "🔥 اليوم الأخير في سوق الانتقالات (Deadline Day)! آخر جولة قبل إغلاق القيد — العروض عاجلة والأندية ترفع مطالبها للنجوم.",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
        if (game.isTransferEmbargoed) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AlertCrimson.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth().testTag("ffp_embargo_banner"),
            ) {
                Text(
                    text = "⚖️ حظر قيد (اللعب المالي النظيف): باقي ${game.ffpEmbargoRoundsLeft} جولات — التعاقدات بالشراء ممنوعة مؤقتاً (يمكن الإعارة أو البيع).",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampionGold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }
        game.dealReactions.firstOrNull()?.let { rx ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, CardStroke),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "آخر رد فعل: ${rx.headline}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatPill("إدارة ${rx.boardGrade}", PitchEmerald)
                        StatPill("جمهور ${rx.fanGrade}", ChampionGold)
                    }
                }
            }
        }

        // Scrollable 5 Sub-Tabs Row
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item {
                TransferSubTab(
                    label = "السوق العالمي",
                    selected = subTab == 0,
                    onClick = { onSelectSubTab(0) },
                    testTag = "tr_tab_market",
                )
            }
            item {
                TransferSubTab(
                    label = "الكشافة (${game.scoutingAssignments.size})",
                    selected = subTab == 1,
                    onClick = { onSelectSubTab(1) },
                    testTag = "tr_tab_scouts",
                    highlightColor = if (game.scoutingAssignments.isNotEmpty()) BroadcastCyan else null,
                )
            }
            item {
                TransferSubTab(
                    label = "عروض البيع (${game.incomingOffers.size})",
                    selected = subTab == 2,
                    onClick = { onSelectSubTab(2) },
                    testTag = "tr_tab_offers",
                    highlightColor = if (game.incomingOffers.isNotEmpty()) ChampionGold else null,
                )
            }
            item {
                TransferSubTab(
                    label = if (activeContractsBadge > 0) "العقود والإعارات ($activeContractsBadge)" else "العقود والإعارات",
                    selected = subTab == 3,
                    onClick = { onSelectSubTab(3) },
                    testTag = "tr_tab_contracts",
                )
            }
            item {
                TransferSubTab(
                    label = "سجل العالم (${game.transferHistory.size})",
                    selected = subTab == 4,
                    onClick = { onSelectSubTab(4) },
                    testTag = "tr_tab_history",
                )
            }
        }

        when (subTab) {
            0 -> TransferMarketTab(
                game = game,
                listings = listings,
                selected = selectedListing,
                searchQuery = searchQuery,
                filters = filters,
                onSearchChange = onSearchChange,
                onUpdateFilters = onUpdateFilters,
                onSelectPlayer = onSelectPlayer,
                onStartScouting = onStartScouting,
                onToggleShortlist = onToggleShortlist,
                onOpenNegotiation = onOpenNegotiation,
                onSaveFilter = onSaveFilter,
                onApplySavedFilter = onApplySavedFilter,
                onDeleteSavedFilter = onDeleteSavedFilter,
                modifier = Modifier.weight(1f),
            )
            1 -> ScoutingAssignmentsTab(
                game = game,
                isFetchingLeague = isFetchingWorldLeague,
                onFetchWorldLeague = onFetchWorldLeague,
                onCancelScouting = onCancelScouting,
                modifier = Modifier.weight(1f),
            )
            2 -> IncomingOffersDeepTab(
                offers = game.incomingOffers,
                isWindowOpen = game.isTransferWindowOpen,
                onAccept = onAcceptOffer,
                onCounter = onCounterOffer,
                onCounterCustom = onCounterOfferCustom,
                onReject = onRejectOffer,
                modifier = Modifier.weight(1f),
            )
            3 -> ContractsAndLoansTab(
                game = game,
                onExerciseBuyOption = onExerciseBuyOption,
                onReturnInboundLoan = onReturnInboundLoan,
                modifier = Modifier.weight(1f),
            )
            else -> TransferHistoryDeepTab(
                records = game.transferHistory,
                filter = historyFilter,
                onSelectFilter = onSelectHistoryFilter,
                modifier = Modifier.weight(1f),
            )
        }
    }

    activeNegotiation?.let { session ->
        TwoStageNegotiationDialog(
            game = game,
            session = session,
            onDismiss = onCloseNegotiation,
            onSubmitClubBid = onSubmitClubBid,
            onAcceptClubCounter = onAcceptClubCounter,
            onSubmitPlayerContract = onSubmitPlayerContract,
            onAcceptPlayerCounter = onAcceptPlayerCounter,
        )
    }
}

@Composable
private fun TransferSubTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    highlightColor: Color? = null,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) PitchEmeraldDeep else CardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                selected -> PitchEmerald
                highlightColor != null -> highlightColor
                else -> CardStroke
            },
        ),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else highlightColor ?: TextSecondary,
                maxLines = 1,
            )
        }
    }
}
