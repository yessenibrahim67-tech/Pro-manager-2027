package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.CompetitionsEngine
import com.example.data.engine.GameEngine
import com.example.data.engine.LeaguePyramidEngine
import com.example.data.engine.SeasonCalendarEngine
import com.example.data.engine.ValuationEngine
import com.example.ui.screens.competitions.AnimatedDrawOverlayDialog
import com.example.ui.screens.competitions.DrawsAndRegistrationPane
import com.example.ui.screens.competitions.LeagueCupAndGlobalsPane
import com.example.data.model.CompetitionsState
import com.example.data.model.ContinentalGroupRow
import com.example.data.model.CupFixture
import com.example.data.model.GameState
import com.example.ui.components.ClubCrestOrLogo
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
fun CompetitionsScreen(
    game: GameState,
    subTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onPlayDomesticCup: () -> Unit,
    onPlaySuperCup: () -> Unit,
    onPlayContinental: () -> Unit,
    onPlayNationalMatch: () -> Unit,
    onPlayPlayoff: () -> Unit,
    onPlayLeagueCup: () -> Unit = {},
    onPlayContinentalSuperCup: () -> Unit = {},
    onOpenDraw: (String) -> Unit = {},
    onRevealNextDraw: () -> Unit = {},
    onRevealAllDraw: () -> Unit = {},
    onCloseDraw: () -> Unit = {},
    onToggleRegistration: (String, String) -> Unit = { _, _ -> },
    onAutoFillRegistration: (String) -> Unit = {},
    onApplyWorkPermit: (String) -> Unit = {},
    onPostponeCalendarMatch: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val comps = remember(game.competitions, game.season, game.myClubIndex) {
        game.competitions ?: CompetitionsEngine.ensureInitial(game).competitions ?: return@remember null
    } ?: return

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header Banner: Tier, Trophies, Playoff Alert
        CompetitionsHeaderBanner(
            game = game,
            comps = comps,
            onPlayPlayoff = onPlayPlayoff,
        )

        // 5 Sub-Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CompSubTabChip(
                label = "الكأس المحلي",
                icon = Icons.Default.EmojiEvents,
                selected = subTab == 0,
                badge = if (comps.domesticCup.roundIndex < 4 && !comps.domesticCup.eliminated) "!" else null,
                onClick = { onSelectSubTab(0) },
                testTag = "comp_tab_cup",
            )
            CompSubTabChip(
                label = "كأس السوبر",
                icon = Icons.Default.MilitaryTech,
                selected = subTab == 1,
                badge = if (!comps.superCup.played) "جديد" else null,
                onClick = { onSelectSubTab(1) },
                testTag = "comp_tab_super",
            )
            CompSubTabChip(
                label = "البطولة القارية",
                icon = Icons.Default.Public,
                selected = subTab == 2,
                badge = if (comps.continental.championName.isEmpty() && !comps.continental.eliminated) "ج${comps.continental.matchday + 1}" else null,
                onClick = { onSelectSubTab(2) },
                testTag = "comp_tab_continental",
            )
            CompSubTabChip(
                label = "الصعود والهبوط",
                icon = Icons.Default.TrendingUp,
                selected = subTab == 3,
                badge = if (comps.playoffPending) "ملحق" else null,
                onClick = { onSelectSubTab(3) },
                testTag = "comp_tab_tiers",
            )
            CompSubTabChip(
                label = "المنتخب الوطني",
                icon = Icons.Default.Flag,
                selected = subTab == 4,
                onClick = { onSelectSubTab(4) },
                testTag = "comp_tab_national",
            )
            CompSubTabChip(
                label = "كأس الرابطة والعالمية",
                icon = Icons.Default.EmojiEvents,
                selected = subTab == 5,
                badge = if (comps.leagueCup.enabled && comps.leagueCup.roundIndex < 4) "!" else null,
                onClick = { onSelectSubTab(5) },
                testTag = "comp_tab_league_cup",
            )
            CompSubTabChip(
                label = "القرعة والتسجيل",
                icon = Icons.Default.Public,
                selected = subTab == 6,
                onClick = { onSelectSubTab(6) },
                testTag = "comp_tab_draws",
            )
            CompSubTabChip(
                label = "تقويم الموسم",
                icon = Icons.Default.Shield,
                selected = subTab == 7,
                onClick = { onSelectSubTab(7) },
                testTag = "comp_tab_calendar",
            )
        }

        // Content Body
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when (subTab) {
                0 -> DomesticCupPane(
                    game = game,
                    comps = comps,
                    onPlayRound = onPlayDomesticCup,
                )
                1 -> SuperCupPane(
                    game = game,
                    comps = comps,
                    onPlaySuperCup = onPlaySuperCup,
                )
                2 -> ContinentalPane(
                    game = game,
                    comps = comps,
                    onPlayContinental = onPlayContinental,
                )
                3 -> TiersAndPlayoffPane(
                    game = game,
                    comps = comps,
                    onPlayPlayoff = onPlayPlayoff,
                )
                4 -> NationalTeamPane(
                    game = game,
                    comps = comps,
                    onPlayNational = onPlayNationalMatch,
                )
                5 -> LeagueCupAndGlobalsPane(
                    game = game,
                    comps = comps,
                    onPlayLeagueCup = onPlayLeagueCup,
                    onPlayContinentalSuperCup = onPlayContinentalSuperCup,
                    onOpenDraw = onOpenDraw,
                )
                6 -> DrawsAndRegistrationPane(
                    game = game,
                    comps = comps,
                    onOpenDraw = onOpenDraw,
                    onToggleRegistration = onToggleRegistration,
                    onAutoFillRegistration = onAutoFillRegistration,
                    onApplyWorkPermit = onApplyWorkPermit,
                )
                else -> SeasonCalendarPane(
                    game = game,
                    onPostponeMatch = onPostponeCalendarMatch,
                )
            }
        }
    }

    comps.drawState?.let { activeDraw ->
        AnimatedDrawOverlayDialog(
            draw = activeDraw,
            onRevealNext = onRevealNextDraw,
            onRevealAll = onRevealAllDraw,
            onDismiss = onCloseDraw,
        )
    }
}

@Composable
private fun SeasonCalendarPane(
    game: GameState,
    onPostponeMatch: (String) -> Unit,
) {
    val ensured = remember(game.season, game.seasonCalendar, game.round) {
        SeasonCalendarEngine.ensureCalendar(game)
    }
    val cal = ensured.seasonCalendar ?: return
    val matches = remember(cal) { cal.matches.sortedBy { it.dayOfSeason } }
    val phase = remember(cal) { SeasonCalendarEngine.currentPhaseLabel(cal) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "تقويم الموسم ${cal.season} • $phase",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "التاريخ الحالي: ${SeasonCalendarEngine.formatDate(cal.currentDayOfSeason)} • التوقفات الدولية: سبتمبر، أكتوبر، نوفمبر، مارس • عطلة شتوية: أواخر ديسمبر",
                    style = MaterialTheme.typography.labelSmall,
                    color = PitchEmerald,
                )
                Text(
                    text = "قاعدة الراحة: يومان كاملان على الأقل بين أي مباراتين رسميتين • التواريخ تقديرية غير مُتحقّق منها لموسم 2026/27",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampionGold,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).testTag("season_calendar_list"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(matches, key = { it.id }) { m ->
                val restColor = when {
                    m.restDaysSincePrevMatch >= 5 -> PitchEmerald
                    m.restDaysSincePrevMatch >= 2 -> BroadcastCyan
                    else -> AlertCrimson
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (m.played) CardSurface.copy(alpha = 0.65f) else MidnightPitch.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, if (m.postponed) ChampionGold.copy(alpha = 0.6f) else CardStroke),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${m.dateLabel} • ${m.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (m.played) TextSecondary else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${m.competitionName} — ضد ${m.opponent} (${if (m.isHome) "أرض" else "خارج"})",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatPill(text = "راحة: ${m.restDaysSincePrevMatch} أيام", accentColor = restColor)
                                if (m.postponed) StatPill(text = "مؤجلة", accentColor = ChampionGold)
                                if (m.played) StatPill(text = "انتهت", accentColor = TextSecondary)
                            }
                        }
                        if (!m.played) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = VoidNavy,
                                border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onPostponeMatch(m.id) }
                                    .testTag("postpone_match_${m.id}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text("تأجيل", style = MaterialTheme.typography.labelSmall, color = ChampionGold, maxLines = 1)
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
private fun CompetitionsHeaderBanner(
    game: GameState,
    comps: CompetitionsState,
    onPlayPlayoff: () -> Unit,
) {
    TacticalCard(
        containerColor = MidnightPitch.copy(alpha = 0.94f),
        borderColor = if (comps.playoffPending) AlertCrimson.copy(alpha = 0.8f) else ChampionGold.copy(alpha = 0.45f),
        cornerRadius = 16.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ChampionGoldDark.copy(alpha = 0.25f),
                            Color.Transparent,
                            PitchEmeraldDark.copy(alpha = 0.22f),
                        )
                    )
                )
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
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ChampionGold.copy(alpha = 0.16f))
                        .border(1.dp, ChampionGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "البطولات",
                        tint = ChampionGold,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "مركز البطولات والكؤوس",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatPill(
                            text = CompetitionsEngine.tierName(comps.leagueTier),
                            accentColor = PitchEmerald,
                        )
                        StatPill(
                            text = "جائزة البطولة: ${CompetitionsEngine.tierBasePrize(comps.leagueTier)}م",
                            accentColor = ChampionGold,
                        )
                        StatPill(
                            text = "الألقاب: ${comps.trophies.size}",
                            accentColor = BroadcastCyan,
                        )
                    }
                }
            }

            if (comps.playoffPending) {
                Button(
                    onClick = onPlayPlayoff,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AlertCrimson,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("banner_play_playoff_button"),
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "العب ملحق الصعود أمام ${comps.playoffOpponent}",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            } else if (comps.lastTierEvent.isNotBlank()) {
                StatPill(
                    text = comps.lastTierEvent,
                    accentColor = WarnAmber,
                )
            }
        }
    }
}

@Composable
private fun CompSubTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    badge: String? = null,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) PitchEmeraldDark else CardSurface.copy(alpha = 0.85f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) PitchEmerald else CardStroke,
        ),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) PitchEmerald else TextSecondary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else TextSecondary,
                maxLines = 1,
            )
            if (badge != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) PitchEmerald else ChampionGold.copy(alpha = 0.25f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = badge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) VoidNavy else ChampionGold,
                    )
                }
            }
        }
    }
}

// ============================================================
// Sub-Tab 0: Domestic Cup
// ============================================================

@Composable
private fun DomesticCupPane(
    game: GameState,
    comps: CompetitionsState,
    onPlayRound: () -> Unit,
) {
    val cup = comps.domesticCup
    val rounds = listOf("دور الـ16", "ربع النهائي", "نصف النهائي", "النهائي")
    val isFinished = cup.roundIndex >= 4

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Round Progression Strip + Action
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = cup.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        if (cup.championName.isNotEmpty()) {
                            StatPill("البطل: ${cup.championName}", accentColor = ChampionGold)
                        } else if (cup.eliminated) {
                            StatPill("ودّع فريقك البطولة", accentColor = AlertCrimson)
                        } else {
                            StatPill("منافسة جارية", accentColor = PitchEmerald)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rounds.forEachIndexed { idx, rName ->
                            val done = idx < cup.roundIndex
                            val active = idx == cup.roundIndex && !isFinished
                            val bg = when {
                                active -> PitchEmeraldDark
                                done -> ChampionGold.copy(alpha = 0.16f)
                                else -> VoidNavy.copy(alpha = 0.65f)
                            }
                            val stroke = when {
                                active -> PitchEmerald
                                done -> ChampionGold.copy(alpha = 0.55f)
                                else -> CardStroke
                            }
                            val textCol = when {
                                active -> Color.White
                                done -> ChampionGold
                                else -> TextSecondary
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .border(1.dp, stroke, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(rName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = textCol)
                            }
                        }
                    }
                }

                if (!isFinished) {
                    Button(
                        onClick = onPlayRound,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchEmeraldDeep,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("play_domestic_cup_button"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("العب ${rounds.getOrElse(cup.roundIndex) { "الجولة" }}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Fixtures List grouped by latest round first
        val orderedFixtures = remember(cup.fixtures) {
            val rOrder = mapOf("النهائي" to 3, "نصف النهائي" to 2, "ربع النهائي" to 1, "دور الـ16" to 0)
            cup.fixtures.sortedWith(compareByDescending<CupFixture> { rOrder[it.roundName] ?: -1 }.thenByDescending { it.isMyMatch })
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(orderedFixtures, key = { it.id }) { fx ->
                FixtureRowCard(fx = fx, myClub = game.myTeam.club)
            }
        }
    }
}

@Composable
private fun FixtureRowCard(
    fx: CupFixture,
    myClub: String,
) {
    val highlight = fx.isMyMatch
    TacticalCard(
        containerColor = if (highlight) PitchEmeraldDark.copy(alpha = 0.45f) else CardSurface.copy(alpha = 0.88f),
        borderColor = if (highlight) PitchEmerald.copy(alpha = 0.7f) else CardStroke,
        cornerRadius = 14.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StatPill(
                text = fx.roundName,
                accentColor = if (fx.roundName == "النهائي") ChampionGold else BroadcastCyan,
                modifier = Modifier.width(100.dp),
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                val hWon = fx.played && fx.winnerName == fx.homeName
                val aWon = fx.played && fx.winnerName == fx.awayName
                Text(
                    text = fx.homeName,
                    style = MaterialTheme.typography.titleSmall,
                    color = when {
                        fx.homeName == myClub -> PitchEmerald
                        hWon -> ChampionGold
                        else -> TextPrimary
                    },
                    fontWeight = if (hWon || fx.homeName == myClub) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(VoidNavy.copy(alpha = 0.9f))
                        .border(1.dp, if (fx.played) CardStroke else PitchEmerald.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = if (fx.played) "${fx.homeGoals} - ${fx.awayGoals}" else "ضد",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (fx.played) Color.White else TextSecondary,
                    )
                }
                Text(
                    text = fx.awayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = when {
                        fx.awayName == myClub -> PitchEmerald
                        aWon -> ChampionGold
                        else -> TextPrimary
                    },
                    fontWeight = if (aWon || fx.awayName == myClub) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.width(86.dp),
            ) {
                if (fx.played) {
                    Text(
                        text = if (fx.winnerName == myClub) "تأهل ✓" else if (fx.isMyMatch) "خروج" else "منتهية",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (fx.winnerName == myClub) PitchEmerald else if (fx.isMyMatch) AlertCrimson else TextSecondary,
                    )
                } else {
                    Text(
                        text = "قريباً",
                        fontSize = 11.sp,
                        color = BroadcastCyan,
                    )
                }
            }
        }
    }
}

// ============================================================
// Sub-Tab 1: Super Cup
// ============================================================

@Composable
private fun SuperCupPane(
    game: GameState,
    comps: CompetitionsState,
    onPlaySuperCup: () -> Unit,
) {
    val sup = comps.superCup
    val oppTeam = game.teams.firstOrNull { it.club == sup.awayName }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        TacticalCard(
            containerColor = MidnightPitch.copy(alpha = 0.95f),
            borderColor = ChampionGold.copy(alpha = 0.65f),
            borderWidth = 1.5.dp,
            cornerRadius = 22.dp,
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(ChampionGoldDark.copy(alpha = 0.25f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(26.dp))
                    Text(
                        text = "${sup.name} — موسم ${game.season}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = ChampionGold,
                    )
                }

                Text(
                    text = "مباراة القمة الافتتاحية بين البطل والوصيف • مكافأة الفوز: +4 مليون • مكافأة المشاركة: +1 مليون",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    // Home (My club)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        ClubCrestOrLogo(
                            clubIndex = game.myTeam.id,
                            clubColorHex = game.myTeam.colorHex,
                            clubName = sup.homeName,
                            logoUrl = game.myTeam.logoUrl,
                            size = 64.dp,
                        )
                        Text(
                            text = sup.homeName,
                            style = MaterialTheme.typography.titleMedium,
                            color = PitchEmerald,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }

                    // Score / VS
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(VoidNavy)
                            .border(1.5.dp, ChampionGold.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                    ) {
                        Text(
                            text = if (sup.played) "${sup.homeGoals} - ${sup.awayGoals}" else "VS",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 28.sp,
                            color = if (sup.played) ChampionGold else Color.White,
                        )
                    }

                    // Away Opponent
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        ClubCrestOrLogo(
                            clubIndex = oppTeam?.id ?: 99,
                            clubColorHex = oppTeam?.colorHex ?: 0xFF334155L,
                            clubName = sup.awayName,
                            logoUrl = oppTeam?.logoUrl.orEmpty(),
                            size = 64.dp,
                        )
                        Text(
                            text = sup.awayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                if (sup.played) {
                    val iWon = sup.winnerName == game.myTeam.club
                    StatPill(
                        text = if (iWon) "🏆 مبروك! تُوِّج فريقك بكأس السوبر!" else "البطل: ${sup.winnerName}",
                        accentColor = if (iWon) ChampionGold else AlertCrimson,
                        backgroundColor = if (iWon) ChampionGold.copy(alpha = 0.14f) else AlertCrimson.copy(alpha = 0.14f),
                    )
                } else {
                    Button(
                        onClick = onPlaySuperCup,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampionGold,
                            contentColor = VoidNavy,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("play_super_cup_button"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("العب مباراة السوبر الآن", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ============================================================
// Sub-Tab 2: Continental Tournament (4x4 groups + knockouts)
// ============================================================

@Composable
private fun ContinentalPane(
    game: GameState,
    comps: CompetitionsState,
    @Suppress("UNUSED_PARAMETER") onPlayContinental: () -> Unit,
) {
    val cont = comps.continental
    val isSwiss = cont.formatType.startsWith("SWISS") && cont.leaguePhaseTable.isNotEmpty()
    val inGroupOrLeague = cont.stage == "دور المجموعات" || cont.stage == "مرحلة الدوري"
    val maxMd = if (cont.totalMatchdays > 0) cont.totalMatchdays else 6

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = cont.tournamentName,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatPill(
                            text = if (inGroupOrLeague) "${cont.stage} • الجولة ${cont.matchday}/$maxMd" else cont.stage,
                            accentColor = BroadcastCyan,
                        )
                        StatPill("${cont.totalClubs} نادياً", accentColor = PitchEmerald)
                        StatPill(
                            text = if (cont.awayGoalsRuleActive) "هدف خارج الأرض: مُفعّل" else "بدون هدف خارج الأرض",
                            accentColor = ChampionGold,
                        )
                        if (cont.championName.isNotEmpty()) {
                            StatPill("البطل: ${cont.championName}", accentColor = ChampionGold)
                        } else if (cont.eliminated) {
                            StatPill("خارج المنافسة", accentColor = AlertCrimson)
                        }
                    }
                    if (cont.qualificationNote.isNotBlank()) {
                        Text(
                            text = "التأهل: ${cont.qualificationNote}",
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                    }
                }

                // Spec Step 3: Removed direct "play tournament now" button — matches run via season schedule.
                Surface(
                    color = BroadcastCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("continental_schedule_badge"),
                ) {
                    Text(
                        text = if (cont.championName.isNotEmpty()) "انتهت البطولة" else "تُلعب عبر جدول الموسم",
                        color = BroadcastCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (cont.drawRestrictions.isNotEmpty()) {
                item {
                    TacticalCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "قيود القرعة ونظام البطولة" + if (cont.isUnverifiedList) " • قائمة مدمجة غير مُتحقّق منها لموسم 2026/27" else "",
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampionGold,
                            )
                            cont.drawRestrictions.forEach { rule ->
                                Text("• $rule", fontSize = 11.sp, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            if (cont.myOpponents.isNotEmpty()) {
                item {
                    TacticalCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "منافسو ${game.myTeam.club} (${cont.myOpponents.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = BroadcastCyan,
                            )
                            Text(
                                text = cont.myOpponents.joinToString("  •  "),
                                fontSize = 11.sp,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }

            if (cont.knockouts.isNotEmpty()) {
                item {
                    Text(
                        text = "الأدوار الإقصائية (ذهاب وإياب • أشواط إضافية وترجيح • دون هدف خارج الأرض)",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampionGold,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                items(cont.knockouts.reversed(), key = { it.id }) { fx ->
                    FixtureRowCard(fx = fx, myClub = game.myTeam.club)
                }
            }

            if (isSwiss) {
                item {
                    Text(
                        text = if (cont.totalClubs == 36) {
                            "جدول مرحلة الدوري (1-8 لدور الـ16 • 9-24 ملحق • 25-36 خروج)"
                        } else {
                            "جدول مرحلة الدوري (${cont.totalClubs} نادياً • أول 16 إلى دور الـ16)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
                item {
                    TacticalCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("#", fontSize = 10.sp, color = TextSecondary, modifier = Modifier.width(24.dp))
                                Text("النادي", fontSize = 10.sp, color = TextSecondary, modifier = Modifier.weight(1f))
                                Text("لعب", fontSize = 10.sp, color = TextSecondary, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                                Text("فارق", fontSize = 10.sp, color = TextSecondary, modifier = Modifier.width(34.dp), textAlign = TextAlign.Center)
                                Text("نقاط", fontSize = 10.sp, color = ChampionGold, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp), textAlign = TextAlign.Center)
                            }
                            cont.leaguePhaseTable.forEachIndexed { idx, row ->
                                val rank = idx + 1
                                val zoneColor = when {
                                    cont.totalClubs == 36 && rank <= 8 -> PitchEmerald
                                    cont.totalClubs == 36 && rank <= 24 -> BroadcastCyan
                                    cont.totalClubs == 24 && rank <= 16 -> PitchEmerald
                                    else -> AlertCrimson
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (row.isMine) ChampionGold.copy(alpha = 0.14f) else Color.Transparent, RoundedCornerShape(6.dp))
                                        .padding(vertical = 3.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("$rank", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = zoneColor, modifier = Modifier.width(24.dp))
                                    Text(
                                        "${row.clubName}" + if (row.countryCode.isNotBlank()) " (${row.countryCode})" else "",
                                        fontSize = 11.sp,
                                        fontWeight = if (row.isMine) FontWeight.Bold else FontWeight.Normal,
                                        color = if (row.isMine) ChampionGold else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text("${row.played}", fontSize = 11.sp, color = TextSecondary, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                                    Text("${if (row.gd > 0) "+" else ""}${row.gd}", fontSize = 11.sp, color = TextSecondary, modifier = Modifier.width(34.dp), textAlign = TextAlign.Center)
                                    Text("${row.points}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.width(34.dp), textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = "المجموعات (${cont.groups.size} مجموعات • يتأهل الأول والثاني من كل مجموعة)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
                val pairs = cont.groups.chunked(2)
                itemsIndexed(pairs) { rowIdx, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEachIndexed { colIdx, groupRows ->
                            val gIndex = rowIdx * 2 + colIdx
                            val labels = listOf("المجموعة أ", "المجموعة ب", "المجموعة ج", "المجموعة د", "المجموعة هـ", "المجموعة و", "المجموعة ز", "المجموعة ح")
                            ContinentalGroupCard(
                                groupLabel = labels.getOrElse(gIndex) { "مجموعة ${gIndex + 1}" },
                                rows = groupRows,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            if (cont.pots.isNotEmpty()) {
                item {
                    Text(
                        text = "الأوعية المصنفة (${cont.pots.size} أوعية)",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
                items(cont.pots.chunked(2)) { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { pot ->
                            TacticalCard(modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("وعاء ${pot.potNumber} (${pot.clubs.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BroadcastCyan)
                                    Text(pot.clubs.joinToString(" • "), fontSize = 10.sp, color = TextSecondary)
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinentalGroupCard(
    groupLabel: String,
    rows: List<ContinentalGroupRow>,
    modifier: Modifier = Modifier,
) {
    val hasMine = rows.any { it.isMine }
    TacticalCard(
        containerColor = if (hasMine) CardSurfaceAlt.copy(alpha = 0.95f) else CardSurface.copy(alpha = 0.88f),
        borderColor = if (hasMine) PitchEmerald.copy(alpha = 0.6f) else CardStroke,
        cornerRadius = 14.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = groupLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (hasMine) PitchEmerald else BroadcastCyan,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ل", "ف", "ت", "خ", "فرق", "ن").forEach { h ->
                        Text(
                            text = h,
                            fontSize = 10.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(22.dp),
                        )
                    }
                }
            }
            rows.forEachIndexed { idx, row ->
                val qualifies = idx < 2
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                row.isMine -> PitchEmeraldDark.copy(alpha = 0.55f)
                                qualifies -> PitchEmerald.copy(alpha = 0.06f)
                                else -> Color.Transparent
                            }
                        )
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (qualifies) PitchEmerald else AlertCrimson.copy(alpha = 0.6f))
                        )
                        Text(
                            text = row.clubName,
                            fontSize = 12.sp,
                            fontWeight = if (row.isMine) FontWeight.Bold else FontWeight.Normal,
                            color = if (row.isMine) PitchEmerald else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${row.played}", fontSize = 11.sp, color = TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.width(22.dp))
                        Text("${row.wins}", fontSize = 11.sp, color = TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.width(22.dp))
                        Text("${row.draws}", fontSize = 11.sp, color = TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.width(22.dp))
                        Text("${row.losses}", fontSize = 11.sp, color = TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.width(22.dp))
                        Text(
                            text = if (row.gd > 0) "+${row.gd}" else "${row.gd}",
                            fontSize = 11.sp,
                            color = if (row.gd >= 0) PitchEmerald else AlertCrimson,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(22.dp),
                        )
                        Text(
                            text = "${row.points}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (row.isMine) ChampionGold else TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(22.dp),
                        )
                    }
                }
            }
        }
    }
}

// ============================================================
// Sub-Tab 3: Multi-tier Promotion, Relegation & Playoff
// ============================================================

@Composable
private fun TiersAndPlayoffPane(
    game: GameState,
    comps: CompetitionsState,
    onPlayPlayoff: () -> Unit,
) {
    val cc = remember(game.leagueSlug) { LeaguePyramidEngine.countryCodeOf(game.leagueSlug) }
    val pyramidSpecs = remember(cc) { LeaguePyramidEngine.pyramidForCountry(cc) }
    var selectedSlug by remember(game.leagueSlug) { mutableStateOf(game.leagueSlug) }

    val selectedSpec = remember(selectedSlug, comps.leagueTier) {
        LeaguePyramidEngine.ruleForLeague(selectedSlug, comps.leagueTier)
    }
    val compliance = remember(game.myTeam.players, game.leagueSlug, comps.leagueTier) {
        LeaguePyramidEngine.squadComplianceReport(game)
    }
    val activeDivs = remember(comps.pyramidDivisions) { comps.pyramidDivisions }
    val selectedDiv = activeDivs.firstOrNull { it.slug == selectedSlug }
    val isActiveLeague = selectedSlug == game.leagueSlug
    val ranked = remember(game.teams, game.leagueSlug) { GameEngine.standings(game) }
    val maxTier = remember(cc) { LeaguePyramidEngine.maxTierForCountry(cc) }

    val autoPromote = selectedSpec.autoPromoteCount
    val relegStartForActive = (ranked.size - selectedSpec.autoRelegateCount + 1).coerceAtLeast(2)

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Left/Main: Country pyramid selector + color-coded division table (active or sibling)
        TacticalCard(
            modifier = Modifier
                .weight(1.35f)
                .fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "هرم ${LeaguePyramidEngine.countryNameAr(cc)} — ${selectedSpec.nameAr}",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (selectedSpec.isVerifiedStandard) PitchEmerald.copy(alpha = 0.16f) else ChampionGold.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = if (selectedSpec.isVerifiedStandard) "لائحة قياسية" else "يحتاج تحقق 26/27",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedSpec.isVerifiedStandard) PitchEmerald else ChampionGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                // Division selector chips (all linked divisions in the country pyramid)
                if (pyramidSpecs.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pyramidSpecs.forEach { spec ->
                            val selected = spec.slug == selectedSlug
                            val isMineHere = spec.slug == game.leagueSlug
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) PitchEmerald else VoidNavy,
                                border = BorderStroke(1.dp, if (isMineHere) ChampionGold else CardStroke),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedSlug = spec.slug }
                                    .testTag("pyramid_div_chip_${spec.slug}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Text(
                                        text = "درجة ${spec.tier}" + if (isMineHere) " ★" else "",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) VoidNavy else TextPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Legend matching the exact country rule
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (selectedSpec.tier == 1) ZoneLegendDot("منافسة / قاري", PitchEmerald)
                    if (selectedSpec.tier > 1 && autoPromote > 0) ZoneLegendDot("صعود مباشر ($autoPromote)", PitchEmerald)
                    if (selectedSpec.hasPromotionPlayoff) ZoneLegendDot("ملحق صعود (${selectedSpec.playoffStartPos}-${selectedSpec.playoffEndPos})", BroadcastCyan)
                    if (selectedSpec.hasRelegationPlayoff) ZoneLegendDot("ملحق بقاء (${selectedSpec.relegationPlayoffPos})", ChampionGold)
                    if (selectedSpec.tier < maxTier && selectedSpec.autoRelegateCount > 0) ZoneLegendDot("هبوط (${selectedSpec.autoRelegateCount})", AlertCrimson)
                }

                if (isActiveLeague) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        itemsIndexed(ranked) { idx, team ->
                            val pos = idx + 1
                            val zoneColor = when {
                                selectedSpec.tier == 1 && pos <= 2 -> PitchEmerald
                                selectedSpec.tier > 1 && pos <= autoPromote -> PitchEmerald
                                selectedSpec.hasPromotionPlayoff && pos in selectedSpec.playoffStartPos..selectedSpec.playoffEndPos -> BroadcastCyan
                                selectedSpec.hasRelegationPlayoff && pos == selectedSpec.relegationPlayoffPos -> ChampionGold
                                selectedSpec.tier < maxTier && selectedSpec.autoRelegateCount > 0 && pos >= relegStartForActive && ranked.size >= 8 -> AlertCrimson
                                else -> Color.Transparent
                            }
                            val isMine = team.id == game.myTeam.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isMine -> PitchEmeraldDark.copy(alpha = 0.5f)
                                            zoneColor != Color.Transparent -> zoneColor.copy(alpha = 0.08f)
                                            else -> VoidNavy.copy(alpha = 0.45f)
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(18.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (zoneColor != Color.Transparent) zoneColor else CardStroke)
                                    )
                                    Text(
                                        text = "$pos",
                                        fontFamily = ReadexProFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (isMine) ChampionGold else TextSecondary,
                                        modifier = Modifier.width(20.dp),
                                    )
                                    Text(
                                        text = team.club,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isMine) PitchEmerald else TextPrimary,
                                        fontWeight = if (isMine) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "${team.played}ل • ${if (team.goalDiff >= 0) "+${team.goalDiff}" else "${team.goalDiff}"} • ${team.points}ن",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isMine) ChampionGold else TextPrimary,
                                )
                            }
                        }
                    }
                } else if (selectedDiv != null) {
                    val sibRelegStart = (selectedDiv.table.size - selectedSpec.autoRelegateCount + 1).coerceAtLeast(2)
                    Text(
                        text = "الجولة ${selectedDiv.playedRounds}/${selectedDiv.totalRounds} • هدّاف الدرجة: ${selectedDiv.topScorerName.ifBlank { "-" }} (${selectedDiv.topScorerGoals} هدف)",
                        fontSize = 11.sp,
                        color = BroadcastCyan,
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        itemsIndexed(selectedDiv.table) { idx, row ->
                            val pos = idx + 1
                            val zoneColor = when {
                                selectedSpec.tier == 1 && pos <= 2 -> PitchEmerald
                                selectedSpec.tier > 1 && pos <= autoPromote -> PitchEmerald
                                selectedSpec.hasPromotionPlayoff && pos in selectedSpec.playoffStartPos..selectedSpec.playoffEndPos -> BroadcastCyan
                                selectedSpec.hasRelegationPlayoff && pos == selectedSpec.relegationPlayoffPos -> ChampionGold
                                selectedSpec.tier < maxTier && selectedSpec.autoRelegateCount > 0 && pos >= sibRelegStart -> AlertCrimson
                                else -> Color.Transparent
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (zoneColor != Color.Transparent) zoneColor.copy(alpha = 0.08f) else VoidNavy.copy(alpha = 0.45f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(18.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (zoneColor != Color.Transparent) zoneColor else CardStroke)
                                    )
                                    Text("$pos", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary, modifier = Modifier.width(20.dp))
                                    Text(
                                        text = row.clubName + if (!row.isRealSource) " (تقديري)" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "${row.played}ل • ${if (row.gd >= 0) "+${row.gd}" else "${row.gd}"} • ${row.points}ن",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = TextPrimary,
                                )
                            }
                        }
                    }
                    if (selectedDiv.lastResults.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = VoidNavy.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, CardStroke),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("آخر نتائج الدرجة:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ChampionGold)
                                selectedDiv.lastResults.take(3).forEach { res ->
                                    Text("• $res", fontSize = 11.sp, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right Column: Playoff CTA + Rules/Squad Compliance + Impact Summary + Division History + Prizes + Trophies
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (comps.playoffPending) {
                val isRelegPlayoff = comps.lastTierEvent.contains("بقاء")
                TacticalCard(
                    borderColor = AlertCrimson.copy(alpha = 0.8f),
                    containerColor = AlertCrimson.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (isRelegPlayoff) "⚠️ ملحق البقاء الحاسم!" else "⚔️ ملحق الصعود الحاسم!",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "مباراة فاصلة أمام ${comps.playoffOpponent}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Button(
                            onClick = onPlayPlayoff,
                            colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("tiers_play_playoff_button"),
                        ) {
                            Text(if (isRelegPlayoff) "العب ملحق البقاء الآن" else "العب ملحق الصعود الآن", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Promotion / Relegation financial & squad impact card
            comps.lastPromotionSummary?.let { impact ->
                TacticalCard(
                    borderColor = if (impact.isPromotion) PitchEmerald.copy(alpha = 0.7f) else AlertCrimson.copy(alpha = 0.7f),
                    containerColor = (if (impact.isPromotion) PitchEmerald else AlertCrimson).copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (impact.isPromotion) "🚀 تأثير الصعود الأخير" else "📉 تأثير الهبوط الأخير",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (impact.isPromotion) PitchEmerald else AlertCrimson,
                        )
                        Text(impact.summary, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Text(
                            text = "البث: ${if (impact.tvChangePct >= 0) "+" else ""}${impact.tvChangePct}% • الرعاة: ${if (impact.sponsorChangePct >= 0) "+" else ""}${impact.sponsorChangePct}% • السمعة: ${if (impact.reputationDelta >= 0) "+" else ""}${impact.reputationDelta}",
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                        if (impact.playersWantingLeave.isNotEmpty()) {
                            Text(
                                text = "طلب الرحيل: ${impact.playersWantingLeave.joinToString("، ")}",
                                fontSize = 11.sp,
                                color = AlertCrimson,
                            )
                        }
                    }
                }
            }

            // Active Division Rules & Squad/Foreign-Player Compliance
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "لوائح ${selectedSpec.nameAr}",
                        style = MaterialTheme.typography.titleSmall,
                        color = BroadcastCyan,
                    )
                    Text("عدد الفرق المعتمد: ${selectedSpec.expectedTeamCount} فريق", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text("كسر التعادل: ${selectedSpec.tieBreaker.label}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("حد القائمة: ${compliance.currentSquadSize}/${compliance.spec.squadLimit} • الأجانب: ${compliance.currentForeignCount}/${compliance.spec.foreignPlayerLimit}", style = MaterialTheme.typography.bodySmall, color = if (compliance.issues.isEmpty()) PitchEmerald else AlertCrimson)
                    Text(selectedSpec.verificationNote, fontSize = 10.sp, color = if (selectedSpec.isVerifiedStandard) TextSecondary else ChampionGold)
                    compliance.issues.forEach { issue ->
                        Text("⚠️ $issue", fontSize = 11.sp, color = AlertCrimson)
                    }
                }
            }

            // Sibling division history when recorded
            if (selectedDiv != null && selectedDiv.history.isNotEmpty()) {
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("سجل المواسم — ${selectedDiv.name}", style = MaterialTheme.typography.titleSmall, color = ChampionGold)
                        selectedDiv.history.take(5).forEach { h ->
                            Text(
                                text = "م${h.season}: بطل ${h.champion}" +
                                    (if (h.promoted.isNotEmpty()) " • صعد: ${h.promoted.joinToString("، ")}" else "") +
                                    (if (h.playoffWinner.isNotBlank()) " (ملحق: ${h.playoffWinner})" else ""),
                                fontSize = 11.sp,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "درجات ${LeaguePyramidEngine.countryNameAr(cc)} والمكافآت",
                        style = MaterialTheme.typography.titleSmall,
                        color = ChampionGold,
                    )
                    (1..maxTier).forEach { tier ->
                        val active = comps.leagueTier == tier
                        val tierSlug = LeaguePyramidEngine.slugForTier(cc, tier) ?: game.leagueSlug
                        val tierLabel = LeaguePyramidEngine.ruleForLeague(tierSlug, tier).nameAr
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) PitchEmeraldDark.copy(alpha = 0.55f) else VoidNavy.copy(alpha = 0.65f))
                                .border(1.dp, if (active) PitchEmerald else CardStroke, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tierLabel + if (active) " (درجتك)" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) PitchEmerald else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "مكافأة الهدف: +${ValuationEngine.formatEuro(CompetitionsEngine.tierGoalBonus(tier).toDouble())}",
                                    fontSize = 10.sp,
                                    color = TextSecondary,
                                )
                            }
                            Text(
                                text = ValuationEngine.formatEuro(CompetitionsEngine.tierBasePrize(tier).toDouble()),
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = ChampionGold,
                            )
                        }
                    }
                }
            }

            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "خزينة ألقابك (${comps.trophies.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                    if (comps.trophies.isEmpty()) {
                        Text(
                            text = "لسه مفيش بطولات — نافس على الدوري والكأس والسوبر والقارية!",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    } else {
                        comps.trophies.forEach { t ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(16.dp))
                                Text(t, style = MaterialTheme.typography.bodySmall, color = ChampionGold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoneLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 11.sp, color = TextSecondary)
    }
}

// ============================================================
// Sub-Tab 4: National Team
// ============================================================

@Composable
private fun NationalTeamPane(
    game: GameState,
    comps: CompetitionsState,
    onPlayNational: () -> Unit,
) {
    val nat = comps.nationalTeam
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Nation Info + Action
        TacticalCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(PitchEmeraldDark)
                            .border(1.5.dp, PitchEmerald, RoundedCornerShape(14.dp)),
                    ) {
                        Icon(Icons.Default.Flag, contentDescription = nat.nationName, tint = PitchEmerald, modifier = Modifier.size(28.dp))
                    }
                    Column {
                        Text(
                            text = "منتخب ${nat.nationName}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = nat.stage,
                            style = MaterialTheme.typography.bodySmall,
                            color = BroadcastCyan,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill("تصنيف فيفا: #${nat.fifaRank}", accentColor = ChampionGold)
                    StatPill("النقاط: ${nat.points}", accentColor = PitchEmerald)
                    StatPill("المباريات: ${nat.played}", accentColor = BroadcastCyan)
                }

                Button(
                    onClick = onPlayNational,
                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("play_national_match_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("العب مباراة دولية للمنتخب", style = MaterialTheme.typography.labelLarge)
                }

                Text(
                    text = "اللاعبون المستدعون من ناديك",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampionGold,
                )
                if (nat.calledUpNames.isEmpty()) {
                    Text("لا يوجد لاعبون مستدعون حالياً", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                } else {
                    nat.calledUpNames.forEach { name ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(VoidNavy.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = PitchEmerald, modifier = Modifier.size(16.dp))
                            Text(name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            }
        }

        // Recent Results
        TacticalCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "آخر نتائج منتخب ${nat.nationName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                if (nat.recentResults.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        Text(
                            text = "لسه مفيش مباريات دولية اتلعبت — ابدأ أول مباراة عشان تحسّن تصنيف الفيفا وفورمة لاعبتك الدوليين!",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(nat.recentResults) { line ->
                            val col = when {
                                line.startsWith("فوز") -> PitchEmerald
                                line.startsWith("تعادل") -> ChampionGold
                                else -> AlertCrimson
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VoidNavy.copy(alpha = 0.72f))
                                    .border(1.dp, col.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(col))
                                Text(line, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
