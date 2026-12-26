package com.example.ui.screens.club

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.LivingWorldEngine
import com.example.data.model.AiManagerProfile
import com.example.data.model.ClubLifecycleStatus
import com.example.data.model.ClubMomentum
import com.example.data.model.GameState
import com.example.data.model.WorldRecordEntry
import com.example.data.model.WorldTimelineEvent
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceAlt
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDark
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarnAmber
import kotlin.math.roundToInt

@Composable
fun LivingWorldPane(
    game: GameState,
    modifier: Modifier = Modifier,
) {
    val lw = remember(game.livingWorld, game.season, game.round, game.myClubIndex) {
        game.livingWorld ?: LivingWorldEngine.ensureInitial(game).livingWorld ?: com.example.data.model.LivingWorldState()
    }
    var onlyUnderPressure by rememberSaveable { mutableStateOf(false) }

    val teamById = remember(game.teams) { game.teams.associateBy { it.id } }
    val sortedManagers = remember(lw.managers, onlyUnderPressure) {
        val base = lw.managers.sortedByDescending { it.pressure }
        if (onlyUnderPressure) base.filter { it.isUnderPressure } else base
    }
    val sortedStatuses = remember(lw.clubStatuses) {
        lw.clubStatuses.sortedByDescending { it.trendScore }
    }
    val underPressureCount = remember(lw.managers) { lw.managers.count { it.isUnderPressure } }
    val takeoversCount = remember(lw.clubStatuses) { lw.clubStatuses.sumOf { it.takeoverCount } }
    val brokenRecordsCount = remember(lw.records) { lw.records.count { it.isBrokenInSave } }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Broadcast Summary Strip
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WorldKpiPill("المدربون", "${lw.managers.size}", BroadcastCyan, Icons.Default.Person, Modifier.weight(1f))
                WorldKpiPill("تحت الضغط", "$underPressureCount", if (underPressureCount > 0) AlertCrimson else PitchEmerald, Icons.Default.Warning, Modifier.weight(1f))
                WorldKpiPill("استحواذات", "$takeoversCount", ChampionGold, Icons.Default.AccountBalance, Modifier.weight(1f))
                WorldKpiPill("أرقام مكسورة", "$brokenRecordsCount", PitchEmerald, Icons.Default.EmojiEvents, Modifier.weight(1f))
            }
        }

        // Main two-column layout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Right-in-RTL (first child): AI Managers & Job Security
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "مدربو الأندية والضغط الفني",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampionGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "الإقالات والتعيينات حسب النتائج والمركز المتوقع",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                            FilterToggleChip(
                                label = "تحت الضغط",
                                count = underPressureCount,
                                active = onlyUnderPressure,
                                onClick = { onlyUnderPressure = !onlyUnderPressure },
                            )
                        }

                        if (sortedManagers.isEmpty()) {
                            EmptySectionHint("لا يوجد مدربون تحت الضغط حالياً — الأجواء هادئة في الدوري.")
                        } else {
                            sortedManagers.forEach { mgr ->
                                val colorHex = teamById[mgr.clubId]?.colorHex ?: 0xFF10B981L
                                AiManagerRow(mgr = mgr, clubColorHex = colorHex)
                            }
                        }
                    }
                }
            }

            // Left-in-RTL (second child): Timeline, Club Momentum & Records
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Live Timeline
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Campaign, contentDescription = "أحداث العالم", tint = BroadcastCyan, modifier = Modifier.size(18.dp))
                            Text("أحداث العالم المباشرة", style = MaterialTheme.typography.titleMedium, color = BroadcastCyan)
                        }
                        if (lw.events.isEmpty()) {
                            EmptySectionHint("لا توجد تطورات درامية مسجّلة حتى الآن.")
                        } else {
                            lw.events.take(8).forEach { ev ->
                                WorldTimelineRow(ev = ev)
                            }
                        }
                    }
                }

                // All-Time Records Cabinet
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = "الأرقام القياسية", tint = ChampionGold, modifier = Modifier.size(18.dp))
                            Text("الأرقام القياسية للدوري", style = MaterialTheme.typography.titleMedium, color = ChampionGold)
                        }
                        lw.records.forEach { rec ->
                            WorldRecordRow(rec = rec)
                        }
                    }
                }

                // Club Rise / Decline & Ownership
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Public, contentDescription = "حالة الأندية", tint = PitchEmerald, modifier = Modifier.size(18.dp))
                            Text("صعود وهبوط الأندية والملكية", style = MaterialTheme.typography.titleMedium, color = PitchEmerald)
                        }
                        sortedStatuses.forEach { st ->
                            val budget = teamById[st.clubId]?.budgetMillions?.roundToInt() ?: 0
                            ClubMomentumRow(
                                st = st,
                                isMyClub = st.clubId == game.myTeam.id,
                                budgetMillions = budget,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldKpiPill(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = CardSurfaceAlt,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            }
            Column {
                Text(
                    value,
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = accent,
                    maxLines = 1,
                )
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FilterToggleChip(
    label: String,
    count: Int,
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) AlertCrimson.copy(alpha = 0.22f) else CardSurfaceAlt,
        border = BorderStroke(1.dp, if (active) AlertCrimson else CardStroke),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("world_filter_pressure"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "$label ($count)",
                style = MaterialTheme.typography.labelMedium,
                color = if (active) AlertCrimson else TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AiManagerRow(
    mgr: AiManagerProfile,
    clubColorHex: Long,
) {
    val pressureColor = when {
        mgr.pressure >= 80 -> AlertCrimson
        mgr.pressure >= 65 -> WarnAmber
        mgr.pressure >= 40 -> BroadcastCyan
        else -> PitchEmerald
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("world_manager_${mgr.clubId}"),
        shape = RoundedCornerShape(10.dp),
        color = CardSurfaceAlt,
        border = BorderStroke(1.dp, if (mgr.isUnderPressure) pressureColor.copy(alpha = 0.45f) else CardStroke),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(clubColorHex)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            mgr.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${mgr.clubName} • ${mgr.nationality}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = pressureColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, pressureColor.copy(alpha = 0.45f)),
                ) {
                    Text(
                        mgr.securityLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = pressureColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }

            // Pressure meter bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(VoidNavy),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((mgr.pressure / 100f).coerceIn(0.04f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(pressureColor),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "الأسلوب: ${mgr.style.label} • سمعة ${mgr.reputation}",
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
                Text(
                    buildString {
                        append("ضغط ${mgr.pressure}%")
                        if (mgr.trophies > 0) append(" • 🏆${mgr.trophies}")
                        if (mgr.sackedBefore > 0) append(" • تبديل ${mgr.sackedBefore}")
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (mgr.isUnderPressure) pressureColor else TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun WorldTimelineRow(ev: WorldTimelineEvent) {
    val (accent, icon, tag) = when (ev.kind) {
        "SACKING" -> Triple(AlertCrimson, Icons.Default.Warning, "إقالة")
        "HIRING" -> Triple(BroadcastCyan, Icons.Default.SwapHoriz, "تعيين")
        "TAKEOVER" -> Triple(ChampionGold, Icons.Default.AccountBalance, "استحواذ")
        "RECORD" -> Triple(ChampionGold, Icons.Default.EmojiEvents, "قياسي")
        "RISE" -> Triple(PitchEmerald, Icons.AutoMirrored.Filled.TrendingUp, "صعود")
        "DECLINE" -> Triple(AlertCrimson, Icons.AutoMirrored.Filled.TrendingDown, "تراجع")
        else -> Triple(BroadcastCyan, Icons.Default.Public, "خبر")
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CardSurfaceAlt,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
            ) {
                Icon(icon, contentDescription = tag, tint = accent, modifier = Modifier.size(16.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        tag,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                    )
                    Text(
                        "م${ev.season} • ج${ev.round}",
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
                Text(
                    ev.headline,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                if (ev.detail.isNotBlank()) {
                    Text(
                        ev.detail,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        lineHeight = 15.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorldRecordRow(rec: WorldRecordEntry) {
    val accent = if (rec.isBrokenInSave) ChampionGold else BroadcastCyan
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("world_record_${rec.id}"),
        shape = RoundedCornerShape(10.dp),
        color = if (rec.isBrokenInSave) ChampionGold.copy(alpha = 0.10f) else CardSurfaceAlt,
        border = BorderStroke(1.dp, if (rec.isBrokenInSave) ChampionGold.copy(alpha = 0.55f) else CardStroke),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        rec.title,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    if (rec.isBrokenInSave) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(ChampionGold)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text("جديد", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = VoidNavy)
                        }
                    }
                }
                Text(
                    "${rec.holderName} • ${rec.clubName}" + if (rec.season > 0) " (م${rec.season})" else " (تاريخي)",
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                rec.valueText,
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ClubMomentumRow(
    st: ClubLifecycleStatus,
    isMyClub: Boolean,
    budgetMillions: Int,
) {
    val (momColor, momIcon) = when (st.momentum) {
        ClubMomentum.RISING -> PitchEmerald to Icons.AutoMirrored.Filled.TrendingUp
        ClubMomentum.STABLE -> BroadcastCyan to Icons.Default.Public
        ClubMomentum.DECLINING -> WarnAmber to Icons.AutoMirrored.Filled.TrendingDown
        ClubMomentum.CRISIS -> AlertCrimson to Icons.Default.Warning
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = if (isMyClub) PitchEmeraldDark.copy(alpha = 0.35f) else CardSurfaceAlt,
        border = BorderStroke(1.dp, if (isMyClub) PitchEmerald.copy(alpha = 0.6f) else CardStroke),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(momIcon, contentDescription = st.momentum.label, tint = momColor, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (isMyClub) "${st.clubName} (ناديك)" else st.clubName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        "ملكية: ${st.ownerType}" +
                            (if (st.takeoverCount > 0) " • استحواذ ×${st.takeoverCount}" else "") +
                            " • خزينة ${budgetMillions}م",
                        fontSize = 10.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = momColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, momColor.copy(alpha = 0.4f)),
            ) {
                Text(
                    st.momentum.label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = momColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptySectionHint(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CardSurface.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, CardStroke),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(14.dp),
        )
    }
}
