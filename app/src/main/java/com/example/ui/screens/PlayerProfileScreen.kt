package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import com.example.data.engine.GameEngine
import com.example.data.engine.ValuationEngine
import com.example.data.engine.WorldCatalog
import com.example.data.engine.WorldDirectoryEngine
import com.example.data.model.GameState
import com.example.data.model.LoanBuyOption
import com.example.data.model.Player
import kotlin.math.roundToInt
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.RatingColor
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.MidnightPitch
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDeep
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarnAmber

@Composable
fun PlayerProfileScreen(
    game: GameState,
    playerIndex: Int,
    comparePlayerIndex: Int,
    playerNote: String,
    onBack: () -> Unit,
    onStepPlayer: (Int) -> Unit,
    onSetCaptain: (String) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onSetShirtNumber: (Int, Int) -> Unit,
    onRenewContract: (Int) -> Unit,
    onTalkPlayer: (Int, Float) -> Unit,
    onSelectCompare: (Int) -> Unit,
    onListForTransfer: (String, Double) -> Unit = { _, _ -> },
    onRemoveFromTransferList: (String) -> Unit = {},
    onListForLoan: (String, Int, Int, LoanBuyOption, Double, Int) -> Unit = { _, _, _, _, _, _ -> },
    onCancelLoanListing: (String) -> Unit = {},
    onOpenClubProfile: (String) -> Unit = {},
    onTrainPlayer: (Int) -> Unit = {},
    onReleasePlayer: (Int) -> Unit = {},
    onCorrectPosition: (String, String, List<String>, String, String) -> Unit = { _, _, _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    val team = game.myTeam
    val safeIdx = playerIndex.coerceIn(0, (team.players.size - 1).coerceAtLeast(0))
    val player = team.players.getOrNull(safeIdx) ?: return
    val isCaptain = game.captainName == player.name && player.name.isNotBlank()
    val marketVal = GameEngine.playerPriceDouble(player, game.leagueSlug, com.example.data.engine.EconomyEngine.effectiveClubReputation(game))
    val renewCost = (marketVal * 0.18).roundToInt().coerceAtLeast(1)
    val wageAnnual = if (player.annualWage > 0f) player.annualWage
    else ValuationEngine.calculatePlayerWageMillions(player, game.leagueSlug, 2, com.example.data.engine.EconomyEngine.effectiveClubReputation(game), game.competitions?.leagueTier ?: 1)
    val starCount = ((player.rating - 50) / 8).coerceIn(1, 5)
    val attrKeys = if (player.posCode == "GK") WorldCatalog.GK_ATTR_KEYS else WorldCatalog.OUTFIELD_ATTR_KEYS
    val effectiveAttrs = remember(player) {
        if (player.attributes.isNotEmpty()) player.attributes
        else WorldCatalog.generateAttributes(player.posCode, player.rating, player.name)
    }
    val effectivePot = maxOf(player.potential, player.rating)

    var showShirtDialog by remember { mutableStateOf(false) }
    var showComparePicker by remember { mutableStateOf(false) }
    var showTransferListDialog by remember { mutableStateOf(false) }
    var showLoanOutDialog by remember { mutableStateOf(false) }
    var showReleaseConfirm by remember { mutableStateOf(false) }
    val groupedAttrs = remember(player) { WorldDirectoryEngine.groupPlayerAttributes(player) }
    val playerInjuries = remember(game.medicalCentre, player.id) {
        game.medicalCentre?.activeInjuries.orEmpty().filter { it.playerId == player.id }.map { "${it.injuryName} (${it.matchesRemaining} مباريات)" }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Hero Player Banner
        TacticalCard(
            borderColor = RatingColor(player.rating).copy(alpha = 0.7f),
            borderWidth = 1.5.dp,
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                RatingColor(player.rating).copy(alpha = 0.22f),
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
                        modifier = Modifier.height(48.dp).testTag("profile_back_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع", tint = TextPrimary, modifier = Modifier.size(18.dp))
                    }

                    PlayerAvatar(
                        name = player.name,
                        photoUrl = player.photoUrl,
                        size = 72.dp,
                        accentColor = RatingColor(player.rating),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isCaptain) StatPill("قائد 🅒", accentColor = ChampionGold)
                            if (player.isTransferListed) {
                                val ask = if (player.askingPriceMillions > 0.0) player.askingPriceMillions else marketVal
                                StatPill("للبيع ${ValuationEngine.formatEuro(ask)}", accentColor = WarnAmber)
                            }
                            if (player.isLoanListed) StatPill("للإعارة", accentColor = BroadcastCyan)
                            if (player.isFavorite) Icon(Icons.Default.Star, contentDescription = "مفضل", tint = ChampionGold, modifier = Modifier.size(18.dp))
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatPill(player.posCode, accentColor = BroadcastCyan)
                            StatPill(player.group, accentColor = PitchEmerald)
                            Text(
                                text = "★".repeat(starCount) + "☆".repeat(5 - starCount),
                                color = ChampionGold,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = "• ${team.club} #${player.shirtNumber.takeIf { it > 0 } ?: (safeIdx + 1)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BroadcastCyan,
                                modifier = Modifier.clickable { onOpenClubProfile("l:${team.id}") },
                            )
                        }
                    }
                }

                // OVR + Potential + Prev/Next arrows
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(VoidNavy)
                                .border(2.5.dp, RatingColor(player.rating), CircleShape),
                        ) {
                            Text(
                                text = "${player.rating}",
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = RatingColor(player.rating),
                            )
                        }
                        Text(
                            text = "إمكانية $effectivePot",
                            fontFamily = ReadexProFontFamily,
                            fontSize = 10.sp,
                            color = PitchEmerald,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onStepPlayer(-1) },
                            border = BorderStroke(1.dp, CardStroke),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("profile_prev_btn"),
                        ) {
                            Text("السابق", fontSize = 11.sp, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = { onStepPlayer(1) },
                            border = BorderStroke(1.dp, CardStroke),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("profile_next_btn"),
                        ) {
                            Text("التالي", fontSize = 11.sp, color = TextPrimary)
                        }
                    }
                }
            }
        }

        if (playerNote.isNotBlank()) {
            TacticalCard(
                containerColor = PitchEmerald.copy(alpha = 0.14f),
                borderColor = PitchEmerald,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = playerNote,
                    style = MaterialTheme.typography.titleSmall,
                    color = PitchEmerald,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }

        // Main Split: Left/Right = Info Cards & FM Attributes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Right column: Personal + Contract + Performance
            Column(
                modifier = Modifier.weight(1.15f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                InfoSectionCard(
                    title = "المعلومات الشخصية",
                    items = listOf(
                        "الجنسية" to player.nationality,
                        "السن" to "${player.age} سنة",
                        "تاريخ الميلاد" to player.birthDate.ifBlank { "غير متوفر" },
                        "القدم المفضلة" to player.preferredFoot,
                        "الطول" to "${player.heightCm} سم",
                        "الوزن" to "${player.weightKg} كجم",
                    ),
                )

                com.example.ui.screens.player.PlayerPositionCard(
                    player = player,
                    onCorrectPosition = onCorrectPosition,
                )

                InfoSectionCard(
                    title = "العقد والقيمة السوقية (€)",
                    items = listOf(
                        "القيمة السوقية" to ValuationEngine.formatEuro(marketVal),
                        "السعر المطلوب" to if (player.isTransferListed && player.askingPriceMillions > 0.0) ValuationEngine.formatEuro(player.askingPriceMillions) else "غير معروض",
                        "باقي في العقد" to "${player.contractYears} سنين",
                        "الراتب السنوي" to ValuationEngine.formatWageEuroFloat(wageAnnual),
                        "رقم القميص" to "#${player.shirtNumber.takeIf { it > 0 } ?: (safeIdx + 1)}",
                        "حالة السوق" to when {
                            player.isTransferListed && player.isLoanListed -> "بيع وإعارة"
                            player.isTransferListed -> "قائمة الانتقالات"
                            player.isLoanListed -> "معروض للإعارة"
                            else -> "مع الفريق"
                        },
                    ),
                )

                InfoSectionCard(
                    title = "الحالة والأداء",
                    items = listOf(
                        "اللياقة" to if (player.outMatches > 0) "${player.outReason} (${player.outMatches})" else "${player.fitness}%",
                        "الفورمة" to String.format("%.1f / 10", player.form),
                        "الأهداف" to "${player.goals} هدف",
                        "البطاقات الصفراء" to "${player.yellowCards}",
                        "الإمكانية القصوى" to "$effectivePot",
                        "الميزة" to player.trait.ifBlank { "لاعب متوازن" },
                    ),
                )
            }

            // Left column: FM Attribute Bars + Manager Actions
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("المهارات والقدرات (FM)", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                            StatPill(if (player.posCode == "GK") "حارس مرمى" else "لاعب ميدان", accentColor = BroadcastCyan)
                        }
                        Text("فنية", style = MaterialTheme.typography.labelLarge, color = PitchEmerald)
                        groupedAttrs.technical.forEach { (k, v) -> AttributeProgressBar(label = k, value = v) }
                        Text("ذهنية", style = MaterialTheme.typography.labelLarge, color = BroadcastCyan)
                        groupedAttrs.mental.forEach { (k, v) -> AttributeProgressBar(label = k, value = v) }
                        Text("بدنية", style = MaterialTheme.typography.labelLarge, color = ChampionGold)
                        groupedAttrs.physical.forEach { (k, v) -> AttributeProgressBar(label = k, value = v) }
                        if (player.posCode == "GK") {
                            Text("حراسة المرمى", style = MaterialTheme.typography.labelLarge, color = WarnAmber)
                            groupedAttrs.goalkeeping.forEach { (k, v) -> AttributeProgressBar(label = k, value = v) }
                        }
                    }
                }

                // Action Buttons Grid
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("قرارات المدرب", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ActionChipButton(
                                label = if (isCaptain) "القائد ✓" else "تعيين قائد",
                                icon = Icons.Default.Star,
                                accent = ChampionGold,
                                onClick = { onSetCaptain(player.name) },
                                modifier = Modifier.weight(1f).testTag("profile_captain_btn"),
                            )
                            ActionChipButton(
                                label = if (player.isFavorite) "إزالة مفضل" else "المفضلة",
                                icon = if (player.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                accent = AlertCrimson,
                                onClick = { onToggleFavorite(safeIdx) },
                                modifier = Modifier.weight(1f).testTag("profile_fav_btn"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ActionChipButton(
                                label = "امدحه (+فورمة)",
                                icon = Icons.Default.ThumbUp,
                                accent = PitchEmerald,
                                onClick = { onTalkPlayer(safeIdx, 0.3f) },
                                modifier = Modifier.weight(1f).testTag("profile_praise_btn"),
                            )
                            ActionChipButton(
                                label = "انتقده",
                                icon = Icons.Default.ThumbDown,
                                accent = WarnAmber,
                                onClick = { onTalkPlayer(safeIdx, -0.3f) },
                                modifier = Modifier.weight(1f).testTag("profile_criticize_btn"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ActionChipButton(
                                label = "رقم القميص",
                                icon = Icons.Default.Edit,
                                accent = BroadcastCyan,
                                onClick = { showShirtDialog = true },
                                modifier = Modifier.weight(1f).testTag("profile_shirt_btn"),
                            )
                            ActionChipButton(
                                label = "مقارنة بلاعب",
                                icon = Icons.Default.CompareArrows,
                                accent = TextPrimary,
                                onClick = { showComparePicker = true },
                                modifier = Modifier.weight(1f).testTag("profile_compare_btn"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ActionChipButton(
                                label = if (player.isTransferListed) "تعديل البيع" else "قائمة الانتقالات",
                                icon = Icons.Default.LocalOffer,
                                accent = if (player.isTransferListed) WarnAmber else ChampionGold,
                                onClick = { showTransferListDialog = true },
                                modifier = Modifier.weight(1f).testTag("profile_transfer_list_btn"),
                            )
                            ActionChipButton(
                                label = if (player.isLoanListed) "تعديل الإعارة" else "إعارة اللاعب",
                                icon = Icons.Default.SwapHoriz,
                                accent = BroadcastCyan,
                                onClick = { showLoanOutDialog = true },
                                modifier = Modifier.weight(1f).testTag("profile_loan_out_btn"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ActionChipButton(
                                label = "تدريب فردي",
                                icon = Icons.Default.Star,
                                accent = PitchEmerald,
                                onClick = { onTrainPlayer(safeIdx) },
                                modifier = Modifier.weight(1f).testTag("profile_train_btn"),
                            )
                            ActionChipButton(
                                label = "استغناء عن اللاعب",
                                icon = Icons.Default.ThumbDown,
                                accent = AlertCrimson,
                                onClick = { showReleaseConfirm = true },
                                modifier = Modifier.weight(1f).testTag("profile_release_btn"),
                            )
                        }
                        Button(
                            onClick = { onRenewContract(safeIdx) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PitchEmeraldDeep,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_renew_btn"),
                        ) {
                            Text(
                                text = "تجديد العقد سنتين (${ValuationEngine.formatEuroInt(renewCost)})",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }

                        // Dynamic Reputation, Signing Adaptation & Relegation Wage Clause
                        val pRep = com.example.data.engine.EconomyEngine.effectivePlayerReputation(player)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, CardStroke),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("سمعة اللاعب", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                    Text("$pRep / 99", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, color = ChampionGold, fontSize = 12.sp)
                                }
                                if (player.adaptationMatchesLeft > 0) {
                                    val penalty = com.example.data.engine.EconomyEngine.playerAdaptationPenalty(player)
                                    Text(
                                        text = "⏳ قيد التأقلم من ${player.adaptationOrigin.ifBlank { "فريقه السابق" }}: متبقي ${player.adaptationMatchesLeft} مباريات (تأثير مؤقت -$penalty)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarnAmber,
                                    )
                                } else {
                                    Text("✓ متأقلم تماماً مع الفريق والدوري", style = MaterialTheme.typography.bodySmall, color = PitchEmerald)
                                }
                                if (player.relegationWageDropPct > 0) {
                                    Text(
                                        text = "📉 بند الهبوط مفعل: خصم -${player.relegationWageDropPct}% من الراتب",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AlertCrimson,
                                    )
                                }
                                if (player.wantsToLeave) {
                                    Text(
                                        text = "🚪 اللاعب يطلب الرحيل للعب في درجة أعلى",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AlertCrimson,
                                    )
                                }
                            }
                        }

                        // Player Career History + Injury History + Honours
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, CardStroke),
                            modifier = Modifier.fillMaxWidth().testTag("player_injuries_honours_card"),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("سجل الإصابات والألقاب", style = MaterialTheme.typography.labelLarge, color = WarnAmber)
                                if (playerInjuries.isEmpty() && player.outMatches == 0) {
                                    Text("• سليم حالياً ولا توجد إصابات نشطة", fontSize = 10.sp, color = PitchEmerald)
                                } else {
                                    if (player.outMatches > 0) {
                                        Text("• غياب حالي: ${player.outReason} (${player.outMatches} مباريات)", fontSize = 10.sp, color = AlertCrimson)
                                    }
                                    playerInjuries.forEach { inj ->
                                        Text("• $inj", fontSize = 10.sp, color = AlertCrimson)
                                    }
                                }
                                val honours = game.history.filter { it.position == 1 }.map { "بطل الدوري (م${it.season})" }
                                if (honours.isEmpty()) {
                                    Text("• الألقاب مع النادي: لا توجد بطولات مسجلة بعد", fontSize = 10.sp, color = TextSecondary)
                                } else {
                                    Text("• الألقاب مع النادي: ${honours.joinToString("، ")}", fontSize = 10.sp, color = ChampionGold)
                                }
                            }
                        }

                        if (player.careerHistory.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CardSurface,
                                border = BorderStroke(1.dp, CardStroke),
                                modifier = Modifier.fillMaxWidth().testTag("player_career_history_card"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("مسيرة اللاعب (${player.careerHistory.size} سجلات)", style = MaterialTheme.typography.labelLarge, color = BroadcastCyan)
                                    player.careerHistory.take(6).forEach { ce ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                text = "م${ce.season} • ${ce.clubName}" + (if (ce.note.isNotBlank()) " (${ce.note})" else ""),
                                                fontSize = 10.sp,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "${ce.goals}هـ • ${String.format("%.1f", ce.avgRating)}",
                                                fontFamily = ReadexProFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                color = ChampionGold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReleaseConfirm) {
        AlertDialog(
            onDismissRequest = { showReleaseConfirm = false },
            containerColor = MidnightPitch,
            title = { Text("تأكيد الاستغناء عن اللاعب", color = AlertCrimson) },
            text = { Text("هل تريد إنهاء عقد ${player.name} والاستغناء عنه مجاناً؟ (سيغادر التشكيلة الحالية)", color = TextPrimary) },
            confirmButton = {
                Button(
                    onClick = {
                        showReleaseConfirm = false
                        onReleasePlayer(safeIdx)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson, contentColor = Color.White),
                    modifier = Modifier.height(48.dp).testTag("confirm_release_player_btn"),
                ) { Text("تأكيد الاستغناء") }
            },
            dismissButton = {
                TextButton(onClick = { showReleaseConfirm = false }, modifier = Modifier.height(48.dp)) {
                    Text("إلغاء", color = TextSecondary)
                }
            },
        )
    }

    // Shirt Number Picker Dialog (1..40)
    if (showShirtDialog) {
        AlertDialog(
            onDismissRequest = { showShirtDialog = false },
            containerColor = MidnightPitch,
            title = { Text("اختار رقم القميص", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..40).chunked(5).forEach { rowNums ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowNums.forEach { num ->
                                val selected = num == player.shirtNumber
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) PitchEmeraldDeep else CardSurface,
                                    border = BorderStroke(1.dp, if (selected) PitchEmerald else CardStroke),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onSetShirtNumber(safeIdx, num)
                                            showShirtDialog = false
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$num",
                                            fontFamily = ReadexProFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.White else TextPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showShirtDialog = false }) {
                    Text("إغلاق", color = PitchEmerald)
                }
            },
        )
    }

    // Compare Player Picker Dialog
    if (showComparePicker) {
        AlertDialog(
            onDismissRequest = { showComparePicker = false },
            containerColor = MidnightPitch,
            title = { Text("اختار لاعب للمقارنة", color = TextPrimary) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(team.players) { idx, candidate ->
                        if (idx != safeIdx) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CardSurface)
                                    .clickable {
                                        onSelectCompare(idx)
                                        showComparePicker = false
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("${candidate.name} (${candidate.posCode})", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                Text("${candidate.rating}", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, color = RatingColor(candidate.rating))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showComparePicker = false }) {
                    Text("إغلاق", color = TextSecondary)
                }
            },
        )
    }

    // Side-by-Side Comparison Dialog
    if (comparePlayerIndex in team.players.indices && comparePlayerIndex != safeIdx) {
        val other = team.players[comparePlayerIndex]
        AlertDialog(
            onDismissRequest = { onSelectCompare(-1) },
            containerColor = MidnightPitch,
            title = { Text("مقارنة اللاعبين", color = ChampionGold) },
            text = {
                ComparePlayersContent(playerA = player, playerB = other, attrKeys = attrKeys)
            },
            confirmButton = {
                TextButton(onClick = { onSelectCompare(-1) }) {
                    Text("تمام", color = PitchEmerald)
                }
            },
        )
    }

    // Transfer List Dialog (Add / Update Asking Price / Remove)
    if (showTransferListDialog) {
        val defaultAsk = if (player.askingPriceMillions > 0.0) player.askingPriceMillions else marketVal
        val minAsk = (marketVal * 0.5).coerceAtLeast(0.05)
        val maxAsk = (marketVal * 2.2).coerceAtLeast(minAsk + 0.5)
        var askingPrice by remember(player.id) { mutableDoubleStateOf(defaultAsk.coerceIn(minAsk, maxAsk)) }
        AlertDialog(
            onDismissRequest = { showTransferListDialog = false },
            containerColor = MidnightPitch,
            title = { Text(if (player.isTransferListed) "إدارة قائمة الانتقالات" else "إضافة لقائمة الانتقالات", color = ChampionGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${player.name} • القيمة السوقية: ${ValuationEngine.formatEuro(marketVal)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = "السعر المطلوب: ${ValuationEngine.formatEuro(askingPrice)}",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = PitchEmerald,
                    )
                    Slider(
                        value = askingPrice.toFloat(),
                        onValueChange = { askingPrice = it.toDouble() },
                        valueRange = minAsk.toFloat()..maxAsk.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = ChampionGold, activeTrackColor = PitchEmerald),
                        modifier = Modifier.testTag("transfer_list_price_slider"),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.8 to "80%", 1.0 to "100%", 1.2 to "120%", 1.5 to "150%").forEach { (mult, lbl) ->
                            val preset = (marketVal * mult).coerceIn(minAsk, maxAsk)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CardSurface,
                                border = BorderStroke(1.dp, CardStroke),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { askingPrice = preset },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(lbl, fontSize = 11.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (player.isTransferListed) {
                        OutlinedButton(
                            onClick = {
                                onRemoveFromTransferList(player.id)
                                showTransferListDialog = false
                            },
                            border = BorderStroke(1.dp, AlertCrimson),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("remove_transfer_list_btn"),
                        ) {
                            Text("إزالة من قائمة الانتقالات")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onListForTransfer(player.id, askingPrice)
                        showTransferListDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                    modifier = Modifier.height(48.dp).testTag("confirm_transfer_list_btn"),
                ) { Text("تأكيد العرض") }
            },
            dismissButton = {
                TextButton(onClick = { showTransferListDialog = false }, modifier = Modifier.height(48.dp)) {
                    Text("إلغاء", color = TextSecondary)
                }
            },
        )
    }

    // Loan Out Dialog (Duration, Wage Split, Buy Option, Min Playing Time)
    if (showLoanOutDialog) {
        var duration by remember(player.id) { mutableIntStateOf(player.loanDurationMatches.coerceIn(6, 30)) }
        var wageSplit by remember(player.id) { mutableIntStateOf(player.loanWageSplitPct.coerceIn(25, 100)) }
        var buyOption by remember(player.id) { mutableStateOf(player.loanBuyOption) }
        var buyFee by remember(player.id) { mutableDoubleStateOf(player.loanBuyFeeMillions.takeIf { it > 0.0 } ?: (marketVal * 1.05)) }
        var minPlay by remember(player.id) { mutableIntStateOf(player.loanMinPlayingTimePct.coerceIn(25, 90)) }
        AlertDialog(
            onDismissRequest = { showLoanOutDialog = false },
            containerColor = MidnightPitch,
            title = { Text(if (player.isLoanListed) "إدارة شروط الإعارة" else "إعارة اللاعب", color = BroadcastCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("المدة (مباريات): $duration مباراة", fontSize = 12.sp, color = TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(10, 14, 20, 28).forEach { m ->
                            val sel = duration == m
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) BroadcastCyan.copy(alpha = 0.22f) else CardSurface,
                                border = BorderStroke(1.dp, if (sel) BroadcastCyan else CardStroke),
                                modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(8.dp)).clickable { duration = m },
                            ) { Box(contentAlignment = Alignment.Center) { Text("$m", color = if (sel) BroadcastCyan else TextPrimary, fontSize = 12.sp) } }
                        }
                    }
                    Text("نسبة تحمل الراتب من النادي المستعير: $wageSplit%", fontSize = 12.sp, color = TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(30, 50, 75, 100).forEach { pct ->
                            val sel = wageSplit == pct
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) PitchEmeraldDeep else CardSurface,
                                border = BorderStroke(1.dp, if (sel) PitchEmerald else CardStroke),
                                modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(8.dp)).clickable { wageSplit = pct },
                            ) { Box(contentAlignment = Alignment.Center) { Text("$pct%", color = Color.White, fontSize = 11.sp) } }
                        }
                    }
                    Text("خيار الشراء:", fontSize = 12.sp, color = TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LoanBuyOption.entries.forEach { opt ->
                            val sel = buyOption == opt
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) ChampionGold.copy(alpha = 0.22f) else CardSurface,
                                border = BorderStroke(1.dp, if (sel) ChampionGold else CardStroke),
                                modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(8.dp)).clickable { buyOption = opt },
                            ) { Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 2.dp)) { Text(opt.label, color = if (sel) ChampionGold else TextSecondary, fontSize = 10.sp, maxLines = 1) } }
                        }
                    }
                    if (buyOption != LoanBuyOption.NONE) {
                        val bMin = (marketVal * 0.5).coerceAtLeast(0.05)
                        val bMax = (marketVal * 2.0).coerceAtLeast(bMin + 0.5)
                        Text("سعر الشراء: ${ValuationEngine.formatEuro(buyFee)}", fontSize = 12.sp, color = ChampionGold, fontWeight = FontWeight.Bold)
                        Slider(
                            value = buyFee.coerceIn(bMin, bMax).toFloat(),
                            onValueChange = { buyFee = it.toDouble() },
                            valueRange = bMin.toFloat()..bMax.toFloat(),
                            colors = SliderDefaults.colors(thumbColor = ChampionGold, activeTrackColor = ChampionGold),
                        )
                    }
                    Text("الحد الأدنى للمشاركة: $minPlay%", fontSize = 12.sp, color = TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(30, 50, 70, 85).forEach { mp ->
                            val sel = minPlay == mp
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) BroadcastCyan.copy(alpha = 0.22f) else CardSurface,
                                border = BorderStroke(1.dp, if (sel) BroadcastCyan else CardStroke),
                                modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(8.dp)).clickable { minPlay = mp },
                            ) { Box(contentAlignment = Alignment.Center) { Text("$mp%", color = if (sel) BroadcastCyan else TextPrimary, fontSize = 11.sp) } }
                        }
                    }
                    if (player.isLoanListed) {
                        OutlinedButton(
                            onClick = {
                                onCancelLoanListing(player.id)
                                showLoanOutDialog = false
                            },
                            border = BorderStroke(1.dp, AlertCrimson),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cancel_loan_list_btn"),
                        ) { Text("إلغاء عرض الإعارة") }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onListForLoan(player.id, duration, wageSplit, buyOption, buyFee, minPlay)
                        showLoanOutDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastCyan, contentColor = VoidNavy),
                    modifier = Modifier.height(48.dp).testTag("confirm_loan_out_btn"),
                ) { Text("عرض للإعارة") }
            },
            dismissButton = {
                TextButton(onClick = { showLoanOutDialog = false }, modifier = Modifier.height(48.dp)) {
                    Text("إلغاء", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun InfoSectionCard(
    title: String,
    items: List<Pair<String, String>>,
) {
    TacticalCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = PitchEmerald)
            items.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { (label, value) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VoidNavy.copy(alpha = 0.72f))
                                .border(1.dp, CardStroke.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(label, style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, color = TextSecondary)
                            Text(
                                text = value,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AttributeProgressBar(
    label: String,
    value: Int,
) {
    val clamped = value.coerceIn(0, 99)
    val progress by animateFloatAsState(
        targetValue = clamped / 99f,
        animationSpec = tween(420),
        label = "attr_$label",
    )
    val barColor = when {
        clamped >= 82 -> PitchEmerald
        clamped >= 70 -> ChampionGold
        clamped >= 55 -> BroadcastCyan
        else -> AlertCrimson
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(
                text = "$clamped",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = barColor,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(VoidNavy.copy(alpha = 0.85f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(barColor),
            )
        }
    }
}

@Composable
private fun ActionChipButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = CardSurfaceElevated.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun ComparePlayersContent(
    playerA: Player,
    playerB: Player,
    attrKeys: List<String>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(GameEngine.shortName(playerA.name), color = PitchEmerald, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("المعيار", color = TextSecondary, modifier = Modifier.width(72.dp), textAlign = TextAlign.Center)
            Text(GameEngine.shortName(playerB.name), color = BroadcastCyan, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        }
        val rows = mutableListOf(
            Triple("القوة", "${playerA.rating}", "${playerB.rating}"),
            Triple("الإمكانية", "${maxOf(playerA.potential, playerA.rating)}", "${maxOf(playerB.potential, playerB.rating)}"),
            Triple("القيمة", ValuationEngine.formatEuro(GameEngine.playerPriceDouble(playerA)), ValuationEngine.formatEuro(GameEngine.playerPriceDouble(playerB))),
            Triple("الراتب", ValuationEngine.formatWageEuroFloat(playerA.annualWage), ValuationEngine.formatWageEuroFloat(playerB.annualWage)),
            Triple("السن", "${playerA.age}", "${playerB.age}"),
        )
        attrKeys.forEach { k ->
            val aVal = playerA.attributes[k] ?: playerA.rating
            val bVal = playerB.attributes[k] ?: playerB.rating
            rows.add(Triple(k, "$aVal", "$bVal"))
        }
        rows.forEach { (label, a, b) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(VoidNavy.copy(alpha = 0.7f))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = a,
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
                Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.width(72.dp), textAlign = TextAlign.Center)
                Text(
                    text = b,
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
