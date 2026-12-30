package com.example.ui.screens.start

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CareerSlotMeta
import com.example.data.model.CoachingLicence
import com.example.data.model.ManagerProfile
import com.example.data.model.ManagerStyle
import com.example.data.model.NewGameWizardState
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.ClubCrestOrLogo
import com.example.ui.components.StatPill
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.MidnightPitch
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDark
import com.example.ui.theme.PitchEmeraldDeep
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

/**
 * Phase 0 Start Flow Screen:
 * - step == 0: Modern original Main Menu with "New Game", "Load Game", and "Continue" card
 * - step 1..4: 4-step New Game Wizard preserving every choice on Back navigation
 */
@Composable
fun StartFlowScreen(
    wizard: NewGameWizardState,
    lastCareerMeta: CareerSlotMeta?,
    slotsCount: Int,
    managerProfiles: List<ManagerProfile>,
    onContinueLastCareer: () -> Unit,
    onOpenLoadGame: () -> Unit,
    onOpenNewGameWizard: () -> Unit,
    onOpenLiveApiPicker: () -> Unit,
    onWizardBack: () -> Unit,
    onWizardNext: () -> Unit,
    onToggleCountry: (String) -> Unit,
    onCountrySearchChange: (String) -> Unit,
    onContinentFilterChange: (String) -> Unit,
    onSelectActiveCountry: (String) -> Unit,
    onSelectDivision: (String) -> Unit,
    onSelectClub: (String) -> Unit,
    onSelectManager: (String) -> Unit,
    onToggleCreateManagerForm: (Boolean) -> Unit,
    onDraftManagerChange: (name: String?, nat: String?, age: Int?, avatar: Int?, licence: CoachingLicence?, style: ManagerStyle?) -> Unit,
    onSaveDraftManager: () -> Unit,
    onDeleteManagerProfile: (String) -> Unit,
    onStartCareerFromWizard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        AtmosphericBackdrop(
            drawableRes = R.drawable.img_stadium_night_1798277259593,
            contentDescription = "خلفية الملعب الليلي",
            scrimAlpha = 0.72f,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            VoidNavy.copy(alpha = 0.90f),
                            MidnightPitch.copy(alpha = 0.56f),
                            VoidNavy.copy(alpha = 0.88f),
                        )
                    )
                )
        )

        AnimatedContent(
            targetState = wizard.step,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "phase0_start_flow",
        ) { step ->
            if (step == 0) {
                MainMenuContent(
                    lastCareerMeta = lastCareerMeta,
                    slotsCount = slotsCount,
                    onContinue = onContinueLastCareer,
                    onNewGame = onOpenNewGameWizard,
                    onLoadGame = onOpenLoadGame,
                    onOpenLiveApiPicker = onOpenLiveApiPicker,
                )
            } else {
                NewGameWizardContainer(
                    wizard = wizard,
                    managerProfiles = managerProfiles,
                    onBack = onWizardBack,
                    onNext = onWizardNext,
                    onToggleCountry = onToggleCountry,
                    onCountrySearchChange = onCountrySearchChange,
                    onContinentFilterChange = onContinentFilterChange,
                    onSelectActiveCountry = onSelectActiveCountry,
                    onSelectDivision = onSelectDivision,
                    onSelectClub = onSelectClub,
                    onSelectManager = onSelectManager,
                    onToggleCreateManagerForm = onToggleCreateManagerForm,
                    onDraftManagerChange = onDraftManagerChange,
                    onSaveDraftManager = onSaveDraftManager,
                    onDeleteManagerProfile = onDeleteManagerProfile,
                    onStartCareer = onStartCareerFromWizard,
                )
            }
        }
    }
}

@Composable
private fun MainMenuContent(
    lastCareerMeta: CareerSlotMeta?,
    slotsCount: Int,
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    onLoadGame: () -> Unit,
    onOpenLiveApiPicker: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compactH = maxHeight < 430.dp
        val hPad = if (maxWidth < 760.dp) 14.dp else 28.dp
        val vPad = if (compactH) 12.dp else 22.dp

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = vPad),
            horizontalArrangement = Arrangement.spacedBy(if (compactH) 14.dp else 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Primary Actions Column (Brand + New Game + Load Game + Live API Shortcut)
            Column(
                modifier = Modifier
                    .weight(0.48f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compactH) 44.dp else 54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(listOf(PitchEmerald, PitchEmeraldDeep))
                            )
                            .border(1.dp, ChampionGold.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsSoccer,
                            contentDescription = "شعار مدرب 26",
                            tint = VoidNavy,
                            modifier = Modifier.size(if (compactH) 24.dp else 30.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "مدرب 26",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (compactH) 24.sp else 32.sp,
                            color = TextPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = "إدارة كرة القدم الواقعية • موسم 2026/27",
                            fontSize = if (compactH) 11.sp else 13.sp,
                            color = ChampionGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(Modifier.height(if (compactH) 14.dp else 24.dp))

                Button(
                    onClick = onNewGame,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PitchEmerald,
                        contentColor = VoidNavy,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("main_menu_new_game_btn"),
                ) {
                    Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "لعبة جديدة",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onLoadGame,
                    border = BorderStroke(1.2.dp, ChampionGold.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("main_menu_load_game_btn"),
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (slotsCount > 0) "تحميل لعبة ($slotsCount/9)" else "تحميل لعبة",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = ChampionGold,
                        fontSize = 14.sp,
                    )
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardSurface.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenLiveApiPicker() }
                        .testTag("main_menu_live_api_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Filled.Public, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "اختيار الدوريات الحية (API)",
                            color = BroadcastCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Opposite Panel: Elevated "Continue" Card for last managed club
            ContinueCareerCard(
                meta = lastCareerMeta,
                compact = compactH,
                onContinue = onContinue,
                onNewGame = onNewGame,
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
            )
        }
    }
}

@Composable
private fun ContinueCareerCard(
    meta: CareerSlotMeta?,
    compact: Boolean,
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MidnightPitch.copy(alpha = 0.90f),
            border = BorderStroke(
                1.4.dp,
                if (meta != null) PitchEmerald.copy(alpha = 0.65f) else CardStroke.copy(alpha = 0.6f),
            ),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("main_menu_continue_card"),
        ) {
            if (meta == null) {
                Column(
                    modifier = Modifier.padding(if (compact) 16.dp else 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(CardSurface)
                            .border(1.dp, ChampionGold.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(28.dp))
                    }
                    Text(
                        text = "لا توجد مسيرة محفوظة بعد",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary,
                    )
                    Text(
                        text = "اضغط «لعبة جديدة» لاختيار الدول والأندية وإنشاء ملف المدرب الخاص بك.",
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                    Button(
                        onClick = onNewGame,
                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("ابدأ الآن", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.padding(if (compact) 14.dp else 22.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = PitchEmeraldDark.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.65f)),
                        ) {
                            Text(
                                text = "متابعة آخر مسيرة",
                                color = PitchEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        if (meta.leaguePosition > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ChampionGold.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.6f)),
                            ) {
                                Text(
                                    text = "المركز #${meta.leaguePosition}",
                                    color = ChampionGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ClubCrestOrLogo(
                            clubIndex = meta.slotIndex,
                            clubColorHex = meta.colorHex,
                            clubName = meta.clubName,
                            logoUrl = meta.logoUrl,
                            size = if (compact) 54.dp else 66.dp,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = meta.clubName,
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (compact) 18.sp else 22.sp,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "المدرب: ${meta.managerName.ifBlank { "المدرب" }}",
                                fontSize = 12.sp,
                                color = BroadcastCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = meta.leagueName.ifBlank { "الدوري" },
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatPill(
                            text = meta.dateLabel.ifBlank { "موسم ${meta.season} • ج${meta.round}" },
                            accentColor = TextPrimary,
                            modifier = Modifier.weight(1.3f),
                        )
                        StatPill(
                            text = "ميزانية: ${meta.money}م",
                            accentColor = PitchEmerald,
                            modifier = Modifier.weight(0.85f),
                        )
                        StatPill(
                            text = "ثقة: ${meta.trust}%",
                            accentColor = ChampionGold,
                            modifier = Modifier.weight(0.8f),
                        )
                    }

                    val progress = (meta.round.toFloat() / meta.totalRounds.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("الموسم ${meta.season} • الجولة ${meta.round}/${meta.totalRounds}", fontSize = 10.sp, color = TextSecondary)
                            Text("${meta.trophiesCount} بطولة", fontSize = 10.sp, color = ChampionGold)
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = PitchEmerald,
                            trackColor = VoidNavy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                        )
                    }

                    Button(
                        onClick = onContinue,
                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("main_menu_continue_btn"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "متابعة المسيرة",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                        )
                    }
                }
            }
        }
    }
}
