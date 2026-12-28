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
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.engine.ValuationEngine
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DealType
import com.example.data.model.GameState
import com.example.data.model.IncomingOffer
import com.example.data.model.LoanBuyOption
import com.example.data.model.TransferRecord
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceAlt
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ChampionGoldDark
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
fun ScoutingAssignmentsTab(
    game: GameState,
    isFetchingLeague: Boolean,
    onFetchWorldLeague: (String) -> Unit,
    onCancelScouting: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val fetchableLeagues = listOf(
        "eng.1" to "الدوري الإنجليزي",
        "esp.1" to "الليغا الإسبانية",
        "ita.1" to "سيري آ الإيطالي",
        "ger.1" to "البوندسليغا",
        "fra.1" to "ليغ 1 الفرنسي",
        "ksa.1" to "دوري روشن",
        "egy.1" to "الدوري المصري",
        "mar.1" to "البطولة المغربية",
        "tun.1" to "الرابطة التونسية",
        "bra.1" to "الدوري البرازيلي",
        "por.1" to "الدوري البرتغالي",
        "tur.1" to "الدوري التركي",
    )
    val scoutPower = com.example.data.engine.TransferEngine.effectiveScoutPower(game)
    val chiefScoutLvl = com.example.data.engine.SquadDevelopmentEngine.staffLevelFor(game, "الكشاف")
    val scoutCost = if (scoutPower >= 5) "مجاني" else ValuationEngine.formatEuroInt(1)

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // Active Scouting Assignments
        TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.92f), modifier = Modifier.weight(1.1f).fillMaxHeight()) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("🔭 مهام الكشافة النشطة (${game.scoutingAssignments.size})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    StatPill("قوة $scoutPower • تكلفة $scoutCost", BroadcastCyan)
                }
                Text(
                    text = if (chiefScoutLvl > 0) "الكشاف الرئيسي: مستوى $chiefScoutLvl/5 — يسرّع التقارير ويقلل هامش الخطأ." else "منصب الكشاف الرئيسي شاغر — عيّنه من شاشة النادي لرفع دقة الكشف.",
                    fontSize = 10.sp,
                    color = if (chiefScoutLvl > 0) PitchEmerald else WarnAmber,
                )
                if (game.scoutingAssignments.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.TravelExplore, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(38.dp))
                            Text("لا توجد مهام كشف نشطة حالياً", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("اختر أي لاعب من السوق العالمي واضغط \"إرسال كشاف للتأكيد\"", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(game.scoutingAssignments, key = { it.playerId }) { a ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CardSurface,
                                border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${a.playerName} (${a.clubName})", style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("باقي ${a.daysRemaining} يوم", fontSize = 11.sp, color = ChampionGold)
                                    }
                                    LinearProgressIndicator(
                                        progress = { (a.progressPct / 100f).coerceIn(0f, 1f) },
                                        color = BroadcastCyan,
                                        trackColor = VoidNavy,
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${a.leagueName} • ${a.progressPct}% • دقة ~${a.estimatedAccuracy}%", fontSize = 10.sp, color = TextSecondary, modifier = Modifier.weight(1f))
                                        TextButton(
                                            onClick = { onCancelScouting(a.playerId) },
                                            modifier = Modifier.height(48.dp).testTag("cancel_scout_${a.playerId}"),
                                        ) {
                                            Text("إلغاء", fontSize = 11.sp, color = AlertCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Load Real World Leagues into Persistent World Clubs
        TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.92f), modifier = Modifier.weight(1f).fillMaxHeight()) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("🌍 جلب أندية حقيقية للسوق الدائم", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    if (isFetchingLeague) CircularProgressIndicator(color = PitchEmerald, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "حالياً يوجد ${game.worldClubs.size} نادي عالمي دائم في ملف الحفظ. اضغط على أي دوري لجلب قوائم حقيقية إضافية وحفظها بشكل دائم.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(fetchableLeagues.chunked(2)) { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { (slug, label) ->
                                val alreadyFetched = game.worldClubs.any { it.leagueSlug == slug && it.isRealFetched }
                                OutlinedButton(
                                    onClick = { onFetchWorldLeague(slug) },
                                    enabled = !isFetchingLeague,
                                    border = BorderStroke(1.dp, if (alreadyFetched) PitchEmerald else CardStroke),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (alreadyFetched) PitchEmerald else TextPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("fetch_league_$slug"),
                                ) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (alreadyFetched) "✓ $label" else label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IncomingOffersDeepTab(
    offers: List<IncomingOffer>,
    isWindowOpen: Boolean,
    onAccept: (String) -> Unit,
    onCounter: (String) -> Unit,
    onCounterCustom: (String, Double) -> Unit = { id, _ -> onCounter(id) },
    onReject: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var counteringOffer by remember { mutableStateOf<IncomingOffer?>(null) }

    if (offers.isEmpty()) {
        TacticalCard(modifier = modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.LocalOffer, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(40.dp))
                    Text("لا توجد عروض بيع أو إعارة واردة حالياً", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = if (isWindowOpen) "أدرج أي لاعب في قائمة الانتقالات أو الإعارة من ملفه الشخصي لجذب عروض واقعية فوراً" else "ستبدأ العروض بالوصول عند فتح فترة القيد القادمة",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }
        return
    }

    TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.90f), modifier = modifier.fillMaxWidth()) {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(offers, key = { it.id }) { offer ->
                val accent = when (offer.dealType) {
                    DealType.LOAN -> BroadcastCyan
                    DealType.EXCHANGE_CASH -> WarnAmber
                    DealType.PERMANENT -> ChampionGold
                }
                val exactFee = if (offer.offeredFeeMillions > 0.0) offer.offeredFeeMillions else offer.offeredFee.toDouble()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1.4f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${offer.playerName} (${offer.posCode} • ${offer.rating})", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                StatPill(offer.dealType.shortLabel, accent)
                            }
                            Text(
                                text = "من ${offer.buyerClubName}" +
                                    (if (offer.buyerLeagueName.isNotBlank()) " (${offer.buyerLeagueName})" else "") +
                                    " • ينتهي بعد الجولة ${offer.expiresRound}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            val detail = buildList {
                                if (offer.installments > 0) add("أقساط ${ValuationEngine.formatEuroInt(offer.installments)}")
                                if (offer.sellOnPct > 0) add("إعادة بيع ${offer.sellOnPct}%")
                                if (offer.dealType == DealType.LOAN) {
                                    add("${offer.durationMatches} ماتش")
                                    add("راتب ${offer.loanWageSplitPct}%")
                                    add("مشاركة ≥${offer.minPlayingTimePct}%")
                                }
                                if (offer.loanBuyOption != LoanBuyOption.NONE) add("${offer.loanBuyOption.label} ${ValuationEngine.formatEuroInt(offer.loanBuyFee)}")
                                if (offer.exchangePlayerName.isNotBlank()) add("+ ${offer.exchangePlayerName} (${offer.exchangePlayerRating})")
                            }.joinToString(" • ")
                            if (detail.isNotBlank()) Text(detail, fontSize = 10.sp, color = BroadcastCyan)
                        }
                        StatPill(ValuationEngine.formatEuro(exactFee), ChampionGold, ChampionGoldDark)
                        Button(
                            onClick = { onAccept(offer.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("accept_offer_${offer.id}"),
                        ) { Text("قبول", style = MaterialTheme.typography.labelLarge) }
                        OutlinedButton(
                            onClick = { counteringOffer = offer },
                            border = BorderStroke(1.dp, BroadcastCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("counter_offer_${offer.id}"),
                        ) { Text("مضاد", style = MaterialTheme.typography.labelLarge) }
                        OutlinedButton(
                            onClick = { onReject(offer.id) },
                            border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.8f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("reject_offer_${offer.id}"),
                        ) { Text("رفض", style = MaterialTheme.typography.labelLarge) }
                    }
                }
            }
        }
    }

    counteringOffer?.let { offer ->
        val currentFee = if (offer.offeredFeeMillions > 0.0) offer.offeredFeeMillions else offer.offeredFee.toDouble()
        val minVal = (currentFee * 1.05).coerceAtLeast(0.05)
        val maxVal = (currentFee * 1.85).coerceAtLeast(minVal + 0.5)
        var counterFee by remember(offer.id) { mutableDoubleStateOf((currentFee * 1.18).coerceIn(minVal, maxVal)) }
        AlertDialog(
            onDismissRequest = { counteringOffer = null },
            containerColor = MidnightPitch,
            title = { Text("عرض مضاد — ${offer.buyerClubName}", color = BroadcastCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${offer.playerName} • العرض الحالي: ${ValuationEngine.formatEuro(currentFee)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = "المبلغ المطلوب: ${ValuationEngine.formatEuro(counterFee)}",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = ChampionGold,
                    )
                    Slider(
                        value = counterFee.toFloat(),
                        onValueChange = { counterFee = it.toDouble() },
                        valueRange = minVal.toFloat()..maxVal.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = ChampionGold, activeTrackColor = BroadcastCyan),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCounterCustom(offer.id, counterFee)
                        counteringOffer = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                    modifier = Modifier.height(48.dp).testTag("confirm_counter_offer_btn"),
                ) { Text("إرسال العرض المضاد") }
            },
            dismissButton = {
                TextButton(onClick = { counteringOffer = null }, modifier = Modifier.height(48.dp)) {
                    Text("إلغاء", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
fun ContractsAndLoansTab(
    game: GameState,
    onExerciseBuyOption: (String) -> Unit,
    onReturnInboundLoan: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // Inbound Loans + Pending Pre-Agreements
        TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.92f), modifier = Modifier.weight(1f).fillMaxHeight()) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🔁 الإعارات الواردة والاتفاقات المسبقة", style = MaterialTheme.typography.titleMedium, color = Color.White)
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (game.inboundLoans.isEmpty() && game.pendingTransfers.isEmpty()) {
                        item {
                            Text("لا توجد إعارات واردة أو اتفاقات مسبقة حالياً.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    items(game.inboundLoans, key = { it.player.id }) { loan ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${loan.player.name} (${loan.player.posCode})", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text("من ${loan.parentClubName}", fontSize = 10.sp, color = BroadcastCyan)
                                }
                                Text("تحمل راتب ${loan.wageSplitPct}% • حد أدنى للمشاركة ${loan.minMinutesPct}% • باقي ${loan.matchesRemaining} ماتش", fontSize = 10.sp, color = TextSecondary)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (loan.buyOption != LoanBuyOption.NONE) {
                                        Button(
                                            onClick = { onExerciseBuyOption(loan.player.id) },
                                            enabled = game.money >= loan.buyFee,
                                            colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = VoidNavy),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("exercise_buy_${loan.player.id}"),
                                        ) {
                                            Text("${loan.buyOption.label} (${ValuationEngine.formatEuroInt(loan.buyFee)})", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                        }
                                    }
                                    if (loan.buyOption != LoanBuyOption.MANDATORY) {
                                        OutlinedButton(
                                            onClick = { onReturnInboundLoan(loan.player.id) },
                                            border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.7f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(0.9f).height(48.dp).testTag("return_inbound_loan_${loan.player.id}"),
                                        ) {
                                            Text("إنهاء الإعارة", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    items(game.pendingTransfers, key = { it.id }) { pt ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CardSurfaceAlt,
                            border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("📝 ${pt.player.name} (${pt.fromClubName})", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text("ينضم تلقائياً عند فتح ${pt.arrivesOnWindow}", fontSize = 10.sp, color = ChampionGold)
                                }
                                StatPill("اتفاق مسبق", ChampionGold)
                            }
                        }
                    }
                }
            }
        }

        // Installments & Active Clauses
        TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.92f), modifier = Modifier.weight(1f).fillMaxHeight()) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("📑 الأقساط والبنود النشطة", style = MaterialTheme.typography.titleMedium, color = Color.White)
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (game.activeInstallments.isEmpty() && game.activeClauses.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(34.dp))
                                    Text("لا توجد أقساط أو بنود عقود نشطة بعد", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                    items(game.activeInstallments, key = { it.id }) { ins ->
                        Surface(shape = RoundedCornerShape(10.dp), color = CardSurface, border = BorderStroke(1.dp, WarnAmber.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${ins.playerName} • ${ins.counterpartyClub}", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text("${if (ins.isPayable) "قسط مستحق علينا" else "قسط مستحق لنا"} • باقي ${ins.remainingSeasons} موسم", fontSize = 10.sp, color = TextSecondary)
                                }
                                StatPill("${ValuationEngine.formatEuroInt(ins.amountPerSeason)}/موسم", if (ins.isPayable) AlertCrimson else PitchEmerald)
                            }
                        }
                    }
                    items(game.activeClauses, key = { it.id }) { cl ->
                        Surface(shape = RoundedCornerShape(10.dp), color = CardSurface, border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${cl.playerName} • ${cl.counterpartyClub}", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                val notes = buildList {
                                    if (cl.sellOnPct > 0) add("إعادة بيع ${cl.sellOnPct}%")
                                    if (cl.buyBackFee > 0) add("إعادة شراء ${ValuationEngine.formatEuroInt(cl.buyBackFee)}")
                                    if (cl.addOnAmount > 0 && !cl.addOnPaid) add("مكافآت مشروطة ${ValuationEngine.formatEuroInt(cl.addOnAmount)}")
                                }.joinToString(" • ")
                                Text(notes, fontSize = 10.sp, color = BroadcastCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TransferHistoryDeepTab(
    records: List<TransferRecord>,
    filter: Int,
    onSelectFilter: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown = when (filter) {
        1 -> records.filter { !it.isAiTransfer }
        2 -> records.filter { it.isAiTransfer }
        else -> records
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val opts = listOf(0 to "الكل (${records.size})", 1 to "صفقات فريقي", 2 to "سوق العالم (AI)")
            items(opts) { (idx, label) ->
                val active = filter == idx
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) PitchEmeraldDark else CardSurface,
                    border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                    modifier = Modifier.height(48.dp).clip(RoundedCornerShape(10.dp)).clickable { onSelectFilter(idx) },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) PitchEmerald else TextSecondary)
                    }
                }
            }
        }

        if (shown.isEmpty()) {
            TacticalCard(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.History, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(40.dp))
                        Text("لا توجد صفقات في هذا القسم بعد", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                }
            }
            return
        }

        TacticalCard(containerColor = MidnightPitch.copy(alpha = 0.90f), modifier = Modifier.fillMaxWidth().weight(1f)) {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(shown) { tr ->
                    val badgeColor = when {
                        tr.isAiTransfer -> BroadcastCyan
                        tr.isIncoming -> PitchEmerald
                        else -> ChampionGold
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = badgeColor, modifier = Modifier.size(18.dp))
                                Column {
                                    Text("${tr.playerName} • ${tr.dealType.shortLabel}", style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${tr.fromClub} ⟵ ${tr.toClub} • م${tr.season} ج${tr.round}" +
                                            (if (tr.exchangeNote.isNotBlank()) " ${tr.exchangeNote}" else ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (tr.clausesSummary.isNotBlank()) {
                                        Text(tr.clausesSummary, fontSize = 9.sp, color = BroadcastCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            StatPill(if (tr.fee > 0) ValuationEngine.formatEuroInt(tr.fee) else "مجاني / إعارة", badgeColor)
                        }
                    }
                }
            }
        }
    }
}
