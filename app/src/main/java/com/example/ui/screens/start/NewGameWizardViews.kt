package com.example.ui.screens.start

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sports
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.PlayableWorldRegistry
import com.example.data.model.CoachingLicence
import com.example.data.model.ManagerProfile
import com.example.data.model.ManagerStyle
import com.example.data.model.NewGameWizardState
import com.example.data.model.PlayableClubSeed
import com.example.ui.components.ClubCrestOrLogo
import com.example.ui.components.StatPill
import com.example.ui.theme.AlertCrimson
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

private val AVATAR_ICONS: List<ImageVector> = listOf(
    Icons.Filled.Person, Icons.Filled.Face, Icons.Filled.Sports, Icons.Filled.Psychology,
    Icons.Filled.School, Icons.Filled.Star, Icons.Filled.Shield, Icons.Filled.Groups,
)

private val AVATAR_COLORS: List<Color> = listOf(
    PitchEmerald, ChampionGold, BroadcastCyan, Color(0xFFF97316),
    Color(0xFFA78BFA), Color(0xFFF43F5E), Color(0xFF38BDF8), Color(0xFF84CC16),
)

@Composable
internal fun NewGameWizardContainer(
    wizard: NewGameWizardState,
    managerProfiles: List<ManagerProfile>,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onToggleCountry: (String) -> Unit,
    onCountrySearchChange: (String) -> Unit,
    onContinentFilterChange: (String) -> Unit,
    onSelectActiveCountry: (String) -> Unit,
    onSelectDivision: (String) -> Unit,
    onSelectClub: (String) -> Unit,
    onSelectManager: (String) -> Unit,
    onToggleCreateManagerForm: (Boolean) -> Unit,
    onDraftManagerChange: (String?, String?, Int?, Int?, CoachingLicence?, ManagerStyle?) -> Unit,
    onSaveDraftManager: () -> Unit,
    onDeleteManagerProfile: (String) -> Unit,
    onStartCareer: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Header + 4-step stepper
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onBack,
                border = BorderStroke(1.dp, CardStroke),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("wizard_back_btn"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع", tint = TextPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("رجوع", color = TextPrimary, fontSize = 12.sp)
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("1. الدول", "2. النادي", "3. المدرب", "4. الملخص").forEachIndexed { idx, label ->
                    val stepNum = idx + 1
                    val isCurrent = wizard.step == stepNum
                    val isDone = wizard.step > stepNum
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            isCurrent -> PitchEmerald.copy(alpha = 0.2f)
                            isDone -> PitchEmeraldDark.copy(alpha = 0.4f)
                            else -> MidnightPitch.copy(alpha = 0.72f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isCurrent -> PitchEmerald
                                isDone -> PitchEmerald.copy(alpha = 0.45f)
                                else -> CardStroke.copy(alpha = 0.4f)
                            },
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)) {
                            Text(
                                text = label,
                                color = if (isCurrent || isDone) PitchEmerald else TextSecondary,
                                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (wizard.step in 1..3) {
                val canAdvance = when (wizard.step) {
                    1 -> wizard.selectedCountryCodes.size in PlayableWorldRegistry.MIN_SELECTED_COUNTRIES..PlayableWorldRegistry.MAX_SELECTED_COUNTRIES
                    2 -> wizard.selectedClubName.isNotBlank()
                    3 -> wizard.selectedManagerId.isNotBlank() || (!wizard.showCreateManagerForm && managerProfiles.isNotEmpty()) || wizard.draftManagerName.trim().length >= 2
                    else -> false
                }
                Button(
                    onClick = onNext,
                    enabled = canAdvance,
                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("wizard_next_btn"),
                ) {
                    Text("التالي", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (!wizard.warningMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AlertCrimson.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(16.dp))
                    Text(wizard.warningMessage, color = AlertCrimson, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (wizard.step) {
                1 -> StepCountriesView(
                    wizard = wizard,
                    onSearchChange = onCountrySearchChange,
                    onContinentChange = onContinentFilterChange,
                    onToggleCountry = onToggleCountry,
                )
                2 -> StepDivisionsClubsView(
                    wizard = wizard,
                    onSelectCountry = onSelectActiveCountry,
                    onSelectDivision = onSelectDivision,
                    onSelectClub = onSelectClub,
                )
                3 -> StepManagerView(
                    wizard = wizard,
                    profiles = managerProfiles,
                    onSelectManager = onSelectManager,
                    onToggleCreateForm = onToggleCreateManagerForm,
                    onDraftChange = onDraftManagerChange,
                    onSaveDraft = onSaveDraftManager,
                    onDeleteProfile = onDeleteManagerProfile,
                )
                4 -> StepSummaryView(
                    wizard = wizard,
                    profiles = managerProfiles,
                    onStart = onStartCareer,
                )
            }
        }
    }
}

@Composable
private fun StepCountriesView(
    wizard: NewGameWizardState,
    onSearchChange: (String) -> Unit,
    onContinentChange: (String) -> Unit,
    onToggleCountry: (String) -> Unit,
) {
    val all = remember { PlayableWorldRegistry.playableCountries() }
    val filtered = remember(wizard.countrySearch, wizard.continentFilter) {
        val q = wizard.countrySearch.trim().lowercase()
        all.filter { c ->
            val matchCont = wizard.continentFilter == "الكل" || c.continentAr == wizard.continentFilter
            val matchQuery = q.isEmpty() || c.nameAr.lowercase().contains(q) || c.code.lowercase().contains(q) || c.confederation.code.lowercase().contains(q)
            matchCont && matchQuery
        }
    }
    val grouped = remember(filtered) { filtered.groupBy { it.continentAr } }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = wizard.countrySearch,
                onValueChange = onSearchChange,
                singleLine = true,
                placeholder = { Text("ابحث عن دولة أو اتحاد قاري...", fontSize = 12.sp, color = TextSecondary) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PitchEmerald,
                    unfocusedBorderColor = CardStroke,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = MidnightPitch.copy(alpha = 0.85f),
                    unfocusedContainerColor = MidnightPitch.copy(alpha = 0.85f),
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("wizard_country_search"),
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (wizard.selectedCountryCodes.size >= PlayableWorldRegistry.MAX_SELECTED_COUNTRIES) ChampionGold.copy(alpha = 0.2f) else PitchEmeraldDark.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, if (wizard.selectedCountryCodes.size >= PlayableWorldRegistry.MAX_SELECTED_COUNTRIES) ChampionGold else PitchEmerald),
                modifier = Modifier.testTag("wizard_country_counter"),
            ) {
                Text(
                    text = "مختار: ${wizard.selectedCountryCodes.size} / ${PlayableWorldRegistry.MAX_SELECTED_COUNTRIES}",
                    color = if (wizard.selectedCountryCodes.size >= PlayableWorldRegistry.MAX_SELECTED_COUNTRIES) ChampionGold else PitchEmerald,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(PlayableWorldRegistry.continentFilters()) { cont ->
                val sel = wizard.continentFilter == cont
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (sel) PitchEmerald.copy(alpha = 0.22f) else MidnightPitch.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, if (sel) PitchEmerald else CardStroke.copy(alpha = 0.5f)),
                    modifier = Modifier.height(48.dp).clip(RoundedCornerShape(999.dp)).clickable { onContinentChange(cont) },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(cont, color = if (sel) PitchEmerald else TextSecondary, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            grouped.forEach { (continent, countries) ->
                item(key = "hdr_$continent") {
                    Text(
                        text = "$continent (${countries.size})",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = ChampionGold,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                items(countries, key = { it.code }) { country ->
                    val selected = country.code in wizard.selectedCountryCodes
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) PitchEmeraldDark.copy(alpha = 0.42f) else MidnightPitch.copy(alpha = 0.85f),
                        border = BorderStroke(1.2.dp, if (selected) PitchEmerald else CardStroke.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleCountry(country.code) }
                            .testTag("wizard_country_${country.code}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                Text(country.flagEmoji, fontSize = 22.sp)
                                Column {
                                    Text(country.nameAr, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${country.divisions.size} درجات مترابطة • ${country.confederation.code}",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (selected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "مختار", tint = PitchEmerald, modifier = Modifier.size(22.dp))
                            } else {
                                Text("اختيار", color = BroadcastCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepDivisionsClubsView(
    wizard: NewGameWizardState,
    onSelectCountry: (String) -> Unit,
    onSelectDivision: (String) -> Unit,
    onSelectClub: (String) -> Unit,
) {
    val selectedCountries = remember(wizard.selectedCountryCodes) {
        wizard.selectedCountryCodes.mapNotNull { PlayableWorldRegistry.countryByCode(it) }
    }
    val activeCountry = selectedCountries.firstOrNull { it.code == wizard.activeCountryCode } ?: selectedCountries.firstOrNull()
    val activeDivision = activeCountry?.divisions?.firstOrNull { it.slug == wizard.activeDivisionSlug }
        ?: activeCountry?.divisions?.firstOrNull()

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Country selector chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(selectedCountries, key = { it.code }) { c ->
                val sel = c.code == activeCountry?.code
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) BroadcastCyan.copy(alpha = 0.22f) else MidnightPitch.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, if (sel) BroadcastCyan else CardStroke.copy(alpha = 0.45f)),
                    modifier = Modifier.height(48.dp).clip(RoundedCornerShape(10.dp)).clickable { onSelectCountry(c.code) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(c.flagEmoji, fontSize = 15.sp)
                        Text(c.nameAr, color = if (sel) BroadcastCyan else TextPrimary, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }

        // Division chips for active country
        if (activeCountry != null) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(activeCountry.divisions, key = { it.slug }) { div ->
                    val sel = div.slug == activeDivision?.slug
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) PitchEmerald.copy(alpha = 0.22f) else MidnightPitch.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, if (sel) PitchEmerald else CardStroke.copy(alpha = 0.45f)),
                        modifier = Modifier.height(48.dp).clip(RoundedCornerShape(10.dp)).clickable { onSelectDivision(div.slug) },
                    ) {
                        Column(verticalArrangement = Arrangement.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text("درجة ${div.tier} • ${div.nameAr}", color = if (sel) PitchEmerald else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(div.promoSummary, color = TextSecondary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Clubs list
        val clubs: List<PlayableClubSeed> = activeDivision?.clubs.orEmpty()
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(clubs, key = { "${activeDivision?.slug}_${it.name}" }) { club ->
                val selected = wizard.selectedClubName == club.name && wizard.activeDivisionSlug == activeDivision?.slug
                val diffColor = when (club.difficultyTier) {
                    1 -> PitchEmerald
                    2 -> BroadcastCyan
                    3 -> ChampionGold
                    else -> AlertCrimson
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) PitchEmeraldDark.copy(alpha = 0.46f) else MidnightPitch.copy(alpha = 0.85f),
                    border = BorderStroke(1.2.dp, if (selected) PitchEmerald else CardStroke.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectClub(club.name) }
                        .testTag("wizard_club_${club.name}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ClubCrestOrLogo(clubIndex = club.rating, clubColorHex = club.colorHex, clubName = club.name, logoUrl = "", size = 42.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(club.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.Stadium, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(12.dp))
                                Text(club.stadium, color = TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${club.budgetMillions}م", color = PitchEmerald, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = diffColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, diffColor.copy(alpha = 0.6f)),
                            ) {
                                Text(club.difficultyLabel, color = diffColor, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepManagerView(
    wizard: NewGameWizardState,
    profiles: List<ManagerProfile>,
    onSelectManager: (String) -> Unit,
    onToggleCreateForm: (Boolean) -> Unit,
    onDraftChange: (String?, String?, Int?, Int?, CoachingLicence?, ManagerStyle?) -> Unit,
    onSaveDraft: () -> Unit,
    onDeleteProfile: (String) -> Unit,
) {
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }
    val showForm = wizard.showCreateManagerForm || profiles.isEmpty()

    if (showForm) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("إنشاء ملف مدرب جديد", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ChampionGold)
                if (profiles.isNotEmpty()) {
                    TextButton(onClick = { onToggleCreateForm(false) }, modifier = Modifier.height(48.dp)) {
                        Text("العودة للمدربين المحفوظين", color = BroadcastCyan, fontSize = 11.sp)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = wizard.draftManagerName,
                    onValueChange = { onDraftChange(it, null, null, null, null, null) },
                    label = { Text("اسم المدرب", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PitchEmerald, unfocusedBorderColor = CardStroke, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                    modifier = Modifier.weight(1.2f).testTag("wizard_manager_name_input"),
                )
                OutlinedTextField(
                    value = wizard.draftManagerNationality,
                    onValueChange = { onDraftChange(null, it, null, null, null, null) },
                    label = { Text("الجنسية", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PitchEmerald, unfocusedBorderColor = CardStroke, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                    modifier = Modifier.weight(0.9f),
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MidnightPitch.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, CardStroke),
                    modifier = Modifier.width(120.dp).height(56.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                        TextButton(onClick = { onDraftChange(null, null, (wizard.draftManagerAge - 1).coerceAtLeast(24), null, null, null) }) { Text("-", color = TextPrimary, fontSize = 16.sp) }
                        Text("${wizard.draftManagerAge}", color = ChampionGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        TextButton(onClick = { onDraftChange(null, null, (wizard.draftManagerAge + 1).coerceAtMost(75), null, null, null) }) { Text("+", color = TextPrimary, fontSize = 16.sp) }
                    }
                }
            }

            // Avatars
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(8) { avIdx ->
                    val sel = wizard.draftManagerAvatar == avIdx
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(AVATAR_COLORS[avIdx].copy(alpha = if (sel) 0.35f else 0.14f))
                            .border(2.dp, if (sel) PitchEmerald else CardStroke.copy(alpha = 0.4f), CircleShape)
                            .clickable { onDraftChange(null, null, null, avIdx, null, null) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(AVATAR_ICONS[avIdx], contentDescription = "صورة $avIdx", tint = AVATAR_COLORS[avIdx], modifier = Modifier.size(24.dp))
                    }
                }
            }

            // Licence
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CoachingLicence.entries) { lic ->
                    val sel = wizard.draftManagerLicence == lic
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) ChampionGold.copy(alpha = 0.22f) else MidnightPitch.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, if (sel) ChampionGold else CardStroke.copy(alpha = 0.45f)),
                        modifier = Modifier.height(48.dp).clip(RoundedCornerShape(10.dp)).clickable { onDraftChange(null, null, null, null, lic, null) },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(lic.label, color = if (sel) ChampionGold else TextSecondary, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }

            // Style
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ManagerStyle.entries) { sty ->
                    val sel = wizard.draftManagerStyle == sty
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) BroadcastCyan.copy(alpha = 0.22f) else MidnightPitch.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, if (sel) BroadcastCyan else CardStroke.copy(alpha = 0.45f)),
                        modifier = Modifier.height(48.dp).clip(RoundedCornerShape(10.dp)).clickable { onDraftChange(null, null, null, null, null, sty) },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(sty.label, color = if (sel) BroadcastCyan else TextSecondary, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }

            Button(
                onClick = onSaveDraft,
                enabled = wizard.draftManagerName.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDeep, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wizard_save_manager_btn"),
            ) {
                Text("حفظ واختيار المدرب", fontWeight = FontWeight.Bold)
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("المدربون المحفوظون (${profiles.size})", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = ChampionGold)
                OutlinedButton(
                    onClick = { onToggleCreateForm(true) },
                    border = BorderStroke(1.dp, PitchEmerald),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = PitchEmerald, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إنشاء مدرب", color = PitchEmerald, fontSize = 12.sp)
                }
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(profiles, key = { it.id }) { profile ->
                    val sel = profile.id == wizard.selectedManagerId
                    val avIdx = profile.avatarIndex.coerceIn(0, 7)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (sel) PitchEmeraldDark.copy(alpha = 0.45f) else MidnightPitch.copy(alpha = 0.85f),
                        border = BorderStroke(1.2.dp, if (sel) PitchEmerald else CardStroke.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onSelectManager(profile.id) },
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape).background(AVATAR_COLORS[avIdx].copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(AVATAR_ICONS[avIdx], contentDescription = null, tint = AVATAR_COLORS[avIdx], modifier = Modifier.size(22.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${profile.nationality} • ${profile.age} سنة • ${profile.licence.shortLabel} • ${profile.style.label}", color = TextSecondary, fontSize = 10.sp)
                            }
                            IconButton(onClick = { confirmDeleteId = profile.id }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف المدرب", tint = AlertCrimson, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    val delId = confirmDeleteId
    if (delId != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteId = null },
            containerColor = MidnightPitch,
            title = { Text("حذف ملف المدرب؟", color = AlertCrimson) },
            text = { Text("سيتم حذف ملف المدرب من القائمة فقط ولن تتأثر حفظات المسيرة.", color = TextPrimary) },
            confirmButton = {
                Button(onClick = { onDeleteProfile(delId); confirmDeleteId = null }, colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson)) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteId = null }) { Text("إلغاء", color = TextSecondary) }
            },
        )
    }
}

@Composable
private fun StepSummaryView(
    wizard: NewGameWizardState,
    profiles: List<ManagerProfile>,
    onStart: () -> Unit,
) {
    val country = PlayableWorldRegistry.countryByCode(wizard.activeCountryCode)
    val division = PlayableWorldRegistry.divisionBySlug(wizard.activeDivisionSlug)
    val club = division?.clubs?.firstOrNull { it.name == wizard.selectedClubName }
    val manager = profiles.firstOrNull { it.id == wizard.selectedManagerId }
    val mgrName = manager?.name ?: wizard.draftManagerName.ifBlank { "المدرب" }
    val mgrLicence = manager?.licence ?: wizard.draftManagerLicence
    val mgrStyle = manager?.style ?: wizard.draftManagerStyle

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MidnightPitch.copy(alpha = 0.9f),
            border = BorderStroke(1.2.dp, PitchEmerald.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ملخص المسيرة الجديدة", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = ChampionGold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (club != null) {
                        ClubCrestOrLogo(clubIndex = club.rating, clubColorHex = club.colorHex, clubName = club.name, logoUrl = "", size = 54.dp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(club?.name ?: wizard.selectedClubName, color = TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Text("${division?.nameAr ?: ""} • ${country?.nameAr ?: ""} • ${country?.confederation?.code ?: ""}", color = BroadcastCyan, fontSize = 11.sp)
                        Text("الملعب: ${club?.stadium ?: "—"}", color = TextSecondary, fontSize = 11.sp)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill(text = "المدرب: $mgrName", accentColor = TextPrimary, modifier = Modifier.weight(1.2f))
                    StatPill(text = mgrLicence.shortLabel, accentColor = ChampionGold, modifier = Modifier.weight(0.6f))
                    StatPill(text = "ميزانية: ${club?.budgetMillions ?: 25}م", accentColor = PitchEmerald, modifier = Modifier.weight(0.85f))
                    StatPill(text = "دول: ${wizard.selectedCountryCodes.size}/7", accentColor = BroadcastCyan, modifier = Modifier.weight(0.75f))
                }
                Text("الأسلوب التدريبي: ${mgrStyle.label} • الصعوبة: ${club?.difficultyLabel ?: "متوازن"}", color = TextSecondary, fontSize = 11.sp)
                Text(
                    "الدول الفعّالة: " + wizard.selectedCountryCodes.mapNotNull { PlayableWorldRegistry.countryByCode(it)?.nameAr }.joinToString("، "),
                    color = TextPrimary,
                    fontSize = 11.sp,
                )
            }
        }

        Button(
            onClick = onStart,
            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = VoidNavy),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("wizard_start_career_btn"),
        ) {
            Text("ابدأ المسيرة الآن", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }
    }
}
