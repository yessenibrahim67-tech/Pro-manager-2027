package com.example.ui.screens.transfers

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.engine.GameEngine
import com.example.data.engine.ValuationEngine
import com.example.data.model.BidDeadline
import com.example.data.model.ClubBidTerms
import com.example.data.model.DealType
import com.example.data.model.GameState
import com.example.data.model.LoanBuyOption
import com.example.data.model.NegotiationSession
import com.example.data.model.NegotiationStage
import com.example.data.model.PlayerContractTerms
import com.example.data.model.SquadRole
import com.example.data.model.TransferPromise
import com.example.ui.components.PlayerAvatar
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
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun TwoStageNegotiationDialog(
    game: GameState,
    session: NegotiationSession,
    onDismiss: () -> Unit,
    onSubmitClubBid: (ClubBidTerms) -> Unit,
    onAcceptClubCounter: () -> Unit,
    onSubmitPlayerContract: (PlayerContractTerms) -> Unit,
    onAcceptPlayerCounter: () -> Unit,
) {
    val maxFee = max(session.askingPrice + 25, game.money).coerceAtLeast(10)

    // Stage 1: Club Terms State
    var dealType by remember(session.playerId) { mutableStateOf(session.clubTerms.dealType) }
    var upfrontFee by remember(session.playerId) { mutableIntStateOf(session.clubTerms.upfrontFee.coerceIn(0, maxFee)) }
    var installmentsTotal by remember(session.playerId) { mutableIntStateOf(session.clubTerms.installmentsTotal) }
    var installmentSeasons by remember(session.playerId) { mutableIntStateOf(session.clubTerms.installmentSeasons) }
    var addOnAmount by remember(session.playerId) { mutableIntStateOf(session.clubTerms.addOnAmount) }
    var sellOnPct by remember(session.playerId) { mutableIntStateOf(session.clubTerms.sellOnPct) }
    var buyBackClause by remember(session.playerId) { mutableIntStateOf(session.clubTerms.buyBackClause) }
    var deadline by remember(session.playerId) { mutableStateOf(session.clubTerms.deadline) }
    var loanFee by remember(session.playerId) { mutableIntStateOf(session.clubTerms.loanFee.coerceAtLeast(0)) }
    var loanWageSplit by remember(session.playerId) { mutableIntStateOf(session.clubTerms.loanWageSplitPct) }
    var loanBuyOption by remember(session.playerId) { mutableStateOf(session.clubTerms.loanBuyOption) }
    var loanBuyFee by remember(session.playerId) { mutableIntStateOf(session.clubTerms.loanBuyFee) }
    var loanMinMins by remember(session.playerId) { mutableIntStateOf(session.clubTerms.loanMinMinutesPct) }
    var loanAllowRecall by remember(session.playerId) { mutableStateOf(session.clubTerms.loanAllowRecall) }
    var exchangeIds by remember(session.playerId) { mutableStateOf(session.clubTerms.exchangePlayerIds) }

    // Stage 2: Player & Agent Terms State
    var wage by remember(session.playerId) { mutableFloatStateOf(session.playerTerms.wage) }
    var years by remember(session.playerId) { mutableIntStateOf(session.playerTerms.years) }
    var signingBonus by remember(session.playerId) { mutableFloatStateOf(session.playerTerms.signingBonus) }
    var agentFee by remember(session.playerId) { mutableFloatStateOf(session.playerTerms.agentFee) }
    var squadRole by remember(session.playerId) { mutableStateOf(session.playerTerms.squadRole) }
    var releaseClause by remember(session.playerId) { mutableIntStateOf(session.playerTerms.releaseClause) }
    var promises by remember(session.playerId) { mutableStateOf(session.playerTerms.promises.toSet()) }

    val activePatience = if (session.stage == NegotiationStage.PLAYER_AGENT) session.agentPatience else session.clubPatience
    val patienceColor = when {
        activePatience >= 60 -> PitchEmerald
        activePatience >= 30 -> WarnAmber
        else -> AlertCrimson
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        TacticalCard(
            containerColor = MidnightPitch,
            borderColor = when (session.stage) {
                NegotiationStage.COMPLETED -> PitchEmerald
                NegotiationStage.FAILED -> AlertCrimson
                NegotiationStage.PLAYER_AGENT -> BroadcastCyan
                NegotiationStage.CLUB -> ChampionGold
            },
            borderWidth = 1.5.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 900.dp)
                .fillMaxHeight(0.92f),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Header + Two-Stage Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        PlayerAvatar(session.playerName, session.playerPhotoUrl, size = 46.dp, accentColor = ChampionGold)
                        Column {
                            Text(
                                text = "مفاوضات: ${session.playerName} (${session.playerPosCode} • ${session.playerAge}س)",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val trBud = ValuationEngine.effectiveTransferBudget(game)
                            val remWage = (ValuationEngine.effectiveWageBudget(game) - ValuationEngine.squadAnnualWageBill(game.myTeam.players)).coerceAtLeast(0.0)
                            Text(
                                text = "${session.sellerClubName} (${session.sellerReputation}) ⟵ ناديك (${session.buyerReputation}) • انتقالات: ${ValuationEngine.formatEuro(trBud)} • أجور متاحة: ${ValuationEngine.formatEuro(remWage)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampionGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StagePill("1. النادي", session.stage == NegotiationStage.CLUB, session.stage.ordinal > NegotiationStage.CLUB.ordinal, ChampionGold)
                        StagePill("2. الوكيل", session.stage == NegotiationStage.PLAYER_AGENT, session.stage == NegotiationStage.COMPLETED, BroadcastCyan)
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_negotiation_btn")) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = TextSecondary)
                        }
                    }
                }

                // Rival Bids Alert Ticker
                if (session.rivalBids.isNotEmpty() && session.stage != NegotiationStage.COMPLETED) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AlertCrimson.copy(alpha = 0.14f))
                            .border(1.dp, AlertCrimson.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(16.dp))
                        Text(
                            text = "عروض منافسة: " + session.rivalBids.joinToString(" • ") { "${it.clubName} (${ValuationEngine.formatEuroInt(it.bidAmount)})" },
                            fontSize = 11.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Agent relationship & Deadline Day strip
                val agentRel = game.agentRelationships[session.agentPersona.name]
                if (agentRel != null || game.isDeadlineDay) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (agentRel != null) {
                            StatPill(
                                text = "علاقة الوكيل ${session.agentPersona.name}: ${agentRel.trustScore}/100 (${agentRel.dealsDone} صفقات)",
                                accentColor = if (agentRel.trustScore >= 60) PitchEmerald else if (agentRel.trustScore >= 40) BroadcastCyan else AlertCrimson,
                            )
                        }
                        if (game.isDeadlineDay) {
                            StatPill("🔥 اليوم الأخير (+8% استعجال)", AlertCrimson)
                        }
                    }
                }

                // Main Split Body: Left = Controls, Right = Feedback / History / Counter-Offers
                Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Terms Column
                    Column(
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when (session.stage) {
                            NegotiationStage.CLUB -> {
                                // Deal Type Chips
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    DealType.entries.forEach { dt ->
                                        val active = dt == dealType
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (active) PitchEmeraldDark else CardSurface,
                                            border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { dealType = dt }
                                                .testTag("deal_type_${dt.name}"),
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                                Text(dt.label, style = MaterialTheme.typography.labelMedium, color = if (active) PitchEmerald else TextSecondary, maxLines = 1)
                                            }
                                        }
                                    }
                                }

                                if (dealType == DealType.LOAN) {
                                    NumericStepperRow("رسوم الإعارة", ValuationEngine.formatEuroInt(loanFee), { loanFee = (loanFee - 1).coerceAtLeast(0) }, { loanFee = (loanFee + 1).coerceAtMost(maxFee) }, ChampionGold)
                                    SliderRow("نسبة تحملنا للراتب", "$loanWageSplit%", loanWageSplit.toFloat(), 0f..100f, BroadcastCyan) { loanWageSplit = (it / 5f).roundToInt() * 5 }
                                    SliderRow("الحد الأدنى للمشاركة", "$loanMinMins%", loanMinMins.toFloat(), 10f..90f, PitchEmerald) { loanMinMins = (it / 5f).roundToInt() * 5 }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        LoanBuyOption.entries.forEach { opt ->
                                            val active = opt == loanBuyOption
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (active) BroadcastCyan.copy(alpha = 0.2f) else CardSurface,
                                                border = BorderStroke(1.dp, if (active) BroadcastCyan else CardStroke),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { loanBuyOption = opt },
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(opt.label, fontSize = 11.sp, color = if (active) BroadcastCyan else TextSecondary, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                    if (loanBuyOption != LoanBuyOption.NONE) {
                                        NumericStepperRow("قيمة خيار/إلزامية الشراء", ValuationEngine.formatEuroInt(loanBuyFee), { loanBuyFee = (loanBuyFee - 1).coerceAtLeast(1) }, { loanBuyFee = (loanBuyFee + 1).coerceAtMost(maxFee * 2) }, ChampionGold)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("السماح ببند الاستدعاء للنادي الأصلي", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                        Switch(
                                            checked = loanAllowRecall,
                                            onCheckedChange = { loanAllowRecall = it },
                                            colors = SwitchDefaults.colors(checkedThumbColor = PitchEmerald, checkedTrackColor = PitchEmeraldDark),
                                        )
                                    }
                                } else {
                                    // Permanent or Exchange + Cash
                                    if (dealType == DealType.EXCHANGE_CASH) {
                                        Text("اختر لاعباً من فريقك للمبادلة (بحد أقصى 2):", style = MaterialTheme.typography.labelLarge, color = BroadcastCyan)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            val eligible = game.myTeam.players.filter { !it.isLoanedIn && it.name != game.captainName }
                                            items(eligible, key = { it.id }) { ep ->
                                                val chosen = ep.id in exchangeIds
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (chosen) BroadcastCyan.copy(alpha = 0.22f) else CardSurface,
                                                    border = BorderStroke(1.dp, if (chosen) BroadcastCyan else CardStroke),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            exchangeIds = if (chosen) exchangeIds - ep.id
                                                            else (exchangeIds + ep.id).takeLast(2)
                                                        },
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                        verticalArrangement = Arrangement.Center,
                                                    ) {
                                                        Text("${GameEngine.shortName(ep.name)} (${ep.posCode})", fontSize = 11.sp, color = Color.White, maxLines = 1)
                                                        Text("${ep.rating} • ~${ValuationEngine.formatEuro(GameEngine.playerPriceDouble(ep, game.leagueSlug, game.clubReputation))}", fontSize = 9.sp, color = ChampionGold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    NumericStepperRow(
                                        label = "المبلغ المقدم (تقدير النادي: ~${ValuationEngine.formatEuroInt(session.askingPrice)})",
                                        valueLabel = ValuationEngine.formatEuroInt(upfrontFee),
                                        onMinus = { upfrontFee = (upfrontFee - 1).coerceAtLeast(0) },
                                        onPlus = { upfrontFee = (upfrontFee + 1).coerceAtMost(maxFee) },
                                        accent = ChampionGold,
                                    )
                                    Slider(
                                        value = upfrontFee.toFloat(),
                                        onValueChange = { upfrontFee = it.roundToInt().coerceIn(0, maxFee) },
                                        valueRange = 0f..maxFee.toFloat(),
                                        colors = SliderDefaults.colors(thumbColor = ChampionGold, activeTrackColor = ChampionGold),
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            NumericStepperRow("أقساط ($installmentSeasons مواسم)", ValuationEngine.formatEuroInt(installmentsTotal), { installmentsTotal = (installmentsTotal - 1).coerceAtLeast(0) }, { installmentsTotal = (installmentsTotal + 1).coerceAtMost(maxFee) }, BroadcastCyan)
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            NumericStepperRow("مكافآت مشروطة", ValuationEngine.formatEuroInt(addOnAmount), { addOnAmount = (addOnAmount - 1).coerceAtLeast(0) }, { addOnAmount = (addOnAmount + 1).coerceAtMost(40) }, PitchEmerald)
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            NumericStepperRow("إعادة بيع للبائع", "$sellOnPct%", { sellOnPct = (sellOnPct - 5).coerceAtLeast(0) }, { sellOnPct = (sellOnPct + 5).coerceAtMost(40) }, WarnAmber)
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            NumericStepperRow("بند إعادة شراء", if (buyBackClause == 0) "بدون" else ValuationEngine.formatEuroInt(buyBackClause), { buyBackClause = (buyBackClause - 5).coerceAtLeast(0) }, { buyBackClause = (buyBackClause + 5).coerceAtMost(200) }, TextPrimary)
                                        }
                                    }
                                    Text("مهلة رد النادي:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BidDeadline.entries.forEach { dl ->
                                            val active = dl == deadline
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (active) ChampionGold.copy(alpha = 0.2f) else CardSurface,
                                                border = BorderStroke(1.dp, if (active) ChampionGold else CardStroke),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { deadline = dl },
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(dl.label, fontSize = 11.sp, color = if (active) ChampionGold else TextSecondary, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        onSubmitClubBid(
                                            ClubBidTerms(
                                                dealType = dealType,
                                                upfrontFee = upfrontFee,
                                                installmentsTotal = installmentsTotal,
                                                installmentSeasons = installmentSeasons,
                                                addOnAmount = addOnAmount,
                                                sellOnPct = sellOnPct,
                                                buyBackClause = buyBackClause,
                                                deadline = deadline,
                                                loanFee = loanFee,
                                                loanWageSplitPct = loanWageSplit,
                                                loanBuyOption = loanBuyOption,
                                                loanBuyFee = loanBuyFee,
                                                loanMinMinutesPct = loanMinMins,
                                                loanAllowRecall = loanAllowRecall,
                                                exchangePlayerIds = exchangeIds,
                                            )
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_club_bid_btn"),
                                ) {
                                    Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("إرسال العرض للنادي", style = MaterialTheme.typography.labelLarge)
                                }
                            }

                            NegotiationStage.PLAYER_AGENT -> {
                                // Agent Card
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(BroadcastCyan.copy(alpha = 0.12f))
                                        .border(1.dp, BroadcastCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(22.dp))
                                    Column {
                                        Text("الوكيل: ${session.agentPersona.name}", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text("الأسلوب: ${session.agentPersona.style.label} • تقدير الراتب: ~${ValuationEngine.formatWageEuroFloat(session.estimatedWage)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }

                                NumericStepperRow("الراتب السنوي", ValuationEngine.formatWageEuroFloat(wage), { wage = ((wage - 0.1f).coerceAtLeast(0.1f) * 10).roundToInt() / 10f }, { wage = ((wage + 0.1f).coerceAtMost(12.0f) * 10).roundToInt() / 10f }, BroadcastCyan)
                                NumericStepperRow("مدة العقد", "$years سنين", { years = (years - 1).coerceAtLeast(1) }, { years = (years + 1).coerceAtMost(5) }, PitchEmerald)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        NumericStepperRow("مكافأة توقيع", ValuationEngine.formatEuroFloat(signingBonus), { signingBonus = ((signingBonus - 0.2f).coerceAtLeast(0f) * 10).roundToInt() / 10f }, { signingBonus = ((signingBonus + 0.2f).coerceAtMost(15f) * 10).roundToInt() / 10f }, ChampionGold)
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        NumericStepperRow("عمولة الوكيل", ValuationEngine.formatEuroFloat(agentFee), { agentFee = ((agentFee - 0.1f).coerceAtLeast(0f) * 10).roundToInt() / 10f }, { agentFee = ((agentFee + 0.1f).coerceAtMost(8f) * 10).roundToInt() / 10f }, WarnAmber)
                                    }
                                }
                                NumericStepperRow("الشرط الجزائي", if (releaseClause == 0) "بدون" else ValuationEngine.formatEuroInt(releaseClause), { releaseClause = (releaseClause - 5).coerceAtLeast(0) }, { releaseClause = (releaseClause + 5).coerceAtMost(250) }, TextPrimary)

                                Text("الدور داخل الفريق:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(SquadRole.entries) { role ->
                                        val active = role == squadRole
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (active) PitchEmeraldDark else CardSurface,
                                            border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { squadRole = role },
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                                Text(role.label, fontSize = 11.sp, color = if (active) PitchEmerald else TextSecondary, maxLines = 1)
                                            }
                                        }
                                    }
                                }

                                Text("وعود العقد:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(TransferPromise.entries) { pr ->
                                        val active = pr in promises
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (active) ChampionGold.copy(alpha = 0.2f) else CardSurface,
                                            border = BorderStroke(1.dp, if (active) ChampionGold else CardStroke),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { promises = if (active) promises - pr else promises + pr },
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                                Text(pr.shortLabel, fontSize = 11.sp, color = if (active) ChampionGold else TextSecondary, maxLines = 1)
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        onSubmitPlayerContract(
                                            PlayerContractTerms(
                                                wage = wage,
                                                years = years,
                                                signingBonus = signingBonus,
                                                agentFee = agentFee,
                                                squadRole = squadRole,
                                                releaseClause = releaseClause,
                                                promises = promises.toList(),
                                            )
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastCyan, contentColor = VoidNavy),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_player_contract_btn"),
                                ) {
                                    Text("تقديم العقد للاعب والوكيل", style = MaterialTheme.typography.labelLarge)
                                }
                            }

                            NegotiationStage.COMPLETED -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(PitchEmeraldDark)
                                        .border(1.dp, PitchEmerald, RoundedCornerShape(14.dp))
                                        .padding(18.dp),
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PitchEmerald, modifier = Modifier.size(44.dp))
                                        Text("تم إتمام الصفقة بنجاح! 🎉", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                        Text(session.dealSummaryNote, style = MaterialTheme.typography.bodyMedium, color = PitchEmerald)
                                        Button(
                                            onClick = onDismiss,
                                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = VoidNavy),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                        ) {
                                            Text("عودة إلى السوق العالمي", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }

                            NegotiationStage.FAILED -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(AlertCrimson.copy(alpha = 0.16f))
                                        .border(1.dp, AlertCrimson, RoundedCornerShape(14.dp))
                                        .padding(16.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Default.Warning, contentDescription = null, tint = AlertCrimson)
                                            Text("توقفت المفاوضات", style = MaterialTheme.typography.titleMedium, color = AlertCrimson)
                                        }
                                        session.rejectionReasons.forEach { r ->
                                            Text("• $r", style = MaterialTheme.typography.bodySmall, color = Color.White)
                                        }
                                        Button(
                                            onClick = onDismiss,
                                            colors = ButtonDefaults.buttonColors(containerColor = CardSurfaceAlt, contentColor = Color.White),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                        ) {
                                            Text("إغلاق", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Side Column: Patience + Rejection Reasons + Counter-Offer + Log
                    Column(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(VoidNavy.copy(alpha = 0.88f))
                            .border(1.dp, CardStroke.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("صبر الطرف الآخر", fontSize = 11.sp, color = TextSecondary)
                                Text("$activePatience%", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = patienceColor)
                            }
                            LinearProgressIndicator(
                                progress = { (activePatience / 100f).coerceIn(0f, 1f) },
                                color = patienceColor,
                                trackColor = CardSurfaceAlt,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            )
                        }

                        // Explicit Rejection Reasons
                        if (session.rejectionReasons.isNotEmpty() && session.stage != NegotiationStage.FAILED) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AlertCrimson.copy(alpha = 0.14f))
                                    .border(1.dp, AlertCrimson.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text("أسباب الرفض:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AlertCrimson)
                                session.rejectionReasons.forEach { reason ->
                                    Text("• $reason", fontSize = 10.sp, color = TextPrimary)
                                }
                            }
                        }

                        // Accept Counter-Offer Shortcuts
                        if (session.stage == NegotiationStage.CLUB && session.clubCounterTerms != null) {
                            val ct = session.clubCounterTerms
                            OutlinedButton(
                                onClick = onAcceptClubCounter,
                                border = BorderStroke(1.dp, ChampionGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampionGold),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("accept_club_counter_btn"),
                            ) {
                                Text(
                                    text = if (ct.dealType == DealType.LOAN) "قبول عرض الإعارة المضاد"
                                    else "قبول المضاد (${ValuationEngine.formatEuroInt(ct.upfrontFee)} + ${ValuationEngine.formatEuroInt(ct.installmentsTotal)})",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (session.stage == NegotiationStage.PLAYER_AGENT && session.playerCounterTerms != null) {
                            val pc = session.playerCounterTerms
                            OutlinedButton(
                                onClick = onAcceptPlayerCounter,
                                border = BorderStroke(1.dp, PitchEmerald),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PitchEmerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("accept_player_counter_btn"),
                            ) {
                                Text("قبول طلبات الوكيل (${ValuationEngine.formatWageEuroFloat(pc.wage)})", fontSize = 11.sp, maxLines = 1)
                            }
                        }

                        Text("سجل المفاوضات:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            session.history.reversed().forEach { msg ->
                                val bg = when {
                                    msg.isAccepted -> PitchEmeraldDark.copy(alpha = 0.6f)
                                    msg.isRejection -> AlertCrimson.copy(alpha = 0.16f)
                                    else -> CardSurface
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bg)
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                ) {
                                    Text(msg.sender, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = BroadcastCyan)
                                    Text(msg.text, fontSize = 10.sp, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StagePill(label: String, active: Boolean, done: Boolean, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = when {
            done -> PitchEmeraldDark
            active -> color.copy(alpha = 0.22f)
            else -> CardSurface
        },
        border = BorderStroke(1.dp, when {
            done -> PitchEmerald
            active -> color
            else -> CardStroke
        }),
    ) {
        Text(
            text = if (done) "✓ $label" else label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (done) PitchEmerald else if (active) color else TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun NumericStepperRow(
    label: String,
    valueLabel: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    accent: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CardSurface)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 11.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMinus) {
                Icon(Icons.Default.Remove, contentDescription = "تقليل", tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(valueLabel, fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = accent, maxLines = 1)
            IconButton(onClick = onPlus) {
                Icon(Icons.Default.Add, contentDescription = "زيادة", tint = PitchEmerald, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 11.sp, color = TextPrimary)
            Text(valueLabel, fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
        )
    }
}
