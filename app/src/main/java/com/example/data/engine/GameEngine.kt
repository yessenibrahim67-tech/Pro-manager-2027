package com.example.data.engine

import com.example.data.model.CareerStats
import com.example.data.model.GameState
import com.example.data.model.InboxAction
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.IncomingOffer
import com.example.data.model.LiveMatchSession
import com.example.data.model.LoanedPlayer
import com.example.data.model.MarketListing
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventKind
import com.example.data.model.MatchPhase
import com.example.data.model.NegotiationResult
import com.example.data.model.Player
import com.example.data.model.PlayerMatchRating
import com.example.data.model.PressAnswer
import com.example.data.model.PressQuestion
import com.example.data.model.RoundFixtureResult
import com.example.data.model.ScorerEntry
import com.example.data.model.SeasonHistoryEntry
import com.example.data.model.TacticEffectSummary
import com.example.data.model.TacticPreset
import com.example.data.model.TacticsConfig
import com.example.data.model.Team
import com.example.data.model.TransferRecord
import com.example.data.model.TransferWindowStatus
import com.example.data.model.YouthFocus
import com.example.data.model.YouthPlayer
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

object GameEngine {

    fun makePlayer(
        group: String,
        low: Int,
        high: Int,
        shirtNumber: Int = 0,
        random: Random = Random.Default,
        leagueSlug: String = "egy.1",
        usedNames: Set<String> = emptySet(),
        forcedPosCode: String = "",
    ): Player {
        val (name, nation) = RealisticNames.generateNameAndNation(leagueSlug, usedNames, random)
        val posChoices = GameConstants.GROUP_POS[group] ?: listOf("CM")
        val posCode = forcedPosCode.ifBlank { posChoices[random.nextInt(posChoices.size)] }
        val trait = GameConstants.TRAITS[random.nextInt(GameConstants.TRAITS.size)]
        val rating = random.nextInt(low, high + 1)
        val age = random.nextInt(18, 34)
        val heightCm = when (group) {
            "حارس" -> random.nextInt(184, 200)
            "دفاع" -> random.nextInt(175, 194)
            "هجوم" -> random.nextInt(170, 190)
            else -> random.nextInt(168, 187)
        }
        val weightKg = (heightCm - 105 + random.nextInt(-5, 6)).coerceIn(60, 96)
        val foot = when (random.nextInt(10)) {
            0, 1 -> "شمال"
            2 -> "الاتنين"
            else -> "يمين"
        }
        val pot = WorldCatalog.generatePotential(rating, age, "$name-$rating-$age")
        val draft = Player(
            id = UUID.randomUUID().toString(),
            name = name,
            group = group,
            posCode = posCode,
            rating = rating,
            age = age,
            fitness = 100,
            outMatches = 0,
            goals = 0,
            contractYears = random.nextInt(1, 5),
            form = 6.5f,
            shirtNumber = shirtNumber,
            preferredFoot = foot,
            heightCm = heightCm,
            weightKg = weightKg,
            trait = trait,
            nationality = nation,
            marketValueMillions = 0.0,
            potential = pot,
            attributes = WorldCatalog.generateAttributes(posCode, rating, "$name-$posCode"),
        )
        val estVal = ValuationEngine.calculatePlayerValueMillions(draft, leagueSlug, 68, 1)
        val estWage = ValuationEngine.calculatePlayerWageMillions(draft, leagueSlug, 2, 68, 1)
        return draft.copy(marketValueMillions = estVal, annualWage = estWage)
    }

    fun newGame(clubIndex: Int, random: Random = Random.Default): GameState {
        val safeClubIndex = clubIndex.coerceIn(GameConstants.CLUBS.indices)
        val template = PositionSystemEngine.BALANCED_SQUAD_TEMPLATE
        val teams = GameConstants.CLUBS.mapIndexed { idx, clubName ->
            val used = mutableSetOf<String>()
            val players = template.mapIndexed { pIdx, slot ->
                val low = when {
                    slot.isStarterTier -> 66
                    slot.isRotationTier -> 60
                    else -> 55
                }
                val high = when {
                    slot.isStarterTier -> 83
                    slot.isRotationTier -> 75
                    else -> 68
                }
                val group = PositionSystemEngine.groupForPosCode(slot.primaryPos)
                val pl = makePlayer(
                    group = group,
                    low = low,
                    high = high,
                    shirtNumber = pIdx + 1,
                    random = random,
                    leagueSlug = "egy.1",
                    usedNames = used,
                    forcedPosCode = slot.primaryPos,
                ).copy(
                    secondaryPosCodes = slot.secondaryPos,
                    preferredFoot = slot.preferredFoot,
                )
                used.add(pl.name)
                pl
            }
            Team(
                id = idx,
                club = clubName,
                colorHex = GameConstants.CLUB_COLORS[idx],
                players = players,
            )
        }
        val state = GameState(
            myClubIndex = safeClubIndex,
            teams = teams,
            money = 25,
            season = 1,
            round = 0,
            morale = 60,
            trust = 60,
            stadiumLevel = 1,
            formationIndex = 0,
            tactics = TacticsConfig(),
            leagueSlug = "egy.1",
            news = listOf("الإدارة بترحب بيك. هدفك من الإدارة ظاهر في الصفحة الرئيسية."),
        )
        return ValuationEngine.recalculateSavePricing(
            StatsAwardsEngine.ensureInitial(
                CareerBoardEngine.ensureInitial(
                    SquadDevelopmentEngine.ensureInitial(
                MedicalCentreEngine.ensureInitial(
                    DressingRoomEngine.ensureInitial(
                        LivingWorldEngine.ensureInitial(
                            EconomyEngine.ensureEconomyInitialized(
                                WorldTransferCatalog.ensureWorldClubs(
                                    ClubManagementEngine.ensureInitial(
                                        CompetitionsEngine.ensureInitial(
                                            ensureInitialAcademy(ensureInitialInbox(assignObjective(state)), random),
                                            random,
                                        ),
                                        random,
                                    ),
                                    random,
                                ),
                                applyStartingBudget = true,
                            ),
                            random,
                        ),
                        random,
                    )
                ),
                random,
            ),
            ),
            ),
            force = true,
        )
    }

    fun assignObjective(state: GameState): GameState {
        val ranked = state.teams.sortedByDescending { strength(it, state) }
        val place = ranked.indexOfFirst { it.id == state.myTeam.id }
        val goal = when {
            place == 0 -> 1
            place < 5 -> 4
            place < 11 -> 10
            else -> max(1, ranked.size - 4)
        }
        return state.copy(
            seasonObjective = goal,
            objectiveSeason = state.season,
            objectiveClub = state.myTeam.club,
        )
    }

    fun playerPriceDouble(player: Player, leagueSlug: String = "egy.1", clubRep: Int = 70): Double {
        if (player.marketValueMillions > 0.0) return player.marketValueMillions
        return ValuationEngine.calculatePlayerValueMillions(player, leagueSlug, clubRep, 1)
    }

    fun playerPrice(player: Player): Int {
        val v = playerPriceDouble(player)
        return max(1, v.roundToInt())
    }

    fun squadValue(team: Team): Int = team.players.sumOf { playerPrice(it) }

    fun wages(team: Team): Float {
        val total = team.players.sumOf { playerPrice(it).toDouble() }
        return ((total / 350.0) * 10.0).roundToInt() / 10f
    }

    fun gateReceipts(stadiumLevel: Int): Float = 0.6f + 0.5f * stadiumLevel

    fun shortName(fullName: String): String {
        val parts = fullName.trim().split(" ")
        return if (parts.size > 1) parts.last() else fullName
    }

    fun starsOf(rating: Int): Int = ((rating - 50) / 8 + 1).coerceIn(1, 5)

    fun strength(team: Team, state: GameState? = null): Double {
        val starters = team.players.take(11)
        if (starters.isEmpty()) return 60.0
        val isMyTeam = state != null && team.id == state.myTeam.id
        val formationIdx = if (isMyTeam) state.formationIndex else 0
        val slotCodes = PositionSystemEngine.slotPosCodesForFormation(formationIdx)
        // AI opponents pick a balanced position-aware XI implicitly when evaluated
        val effectiveStarters = if (!isMyTeam && team.players.size >= 11) {
            PositionSystemEngine.bestBalancedLineup(team, formationIdx).take(11)
        } else {
            starters
        }
        var total = 0.0
        effectiveStarters.forEachIndexed { idx, p ->
            val effectiveRating = (p.rating - EconomyEngine.playerAdaptationPenalty(p)).coerceAtLeast(48)
            val slotPos = slotCodes.getOrElse(idx) { "CM" }
            val posEval = PositionSystemEngine.evaluatePosition(p, slotPos)
            total += effectiveRating *
                posEval.multiplier *
                (0.7 + 0.3 * p.fitness / 100.0) *
                (if (p.outMatches > 0) 0.5 else 1.0) *
                (1.0 + (p.form - 6.5) * 0.025)
        }
        if (isMyTeam) {
            total *= 0.94 + state.morale / 1000.0
            if (effectiveStarters.any { it.name == state.captainName && state.captainName.isNotEmpty() }) {
                total *= 1.01
            }
        }
        return total / effectiveStarters.size
    }

    fun currentTactic(state: GameState): TacticEffectSummary {
        val t = state.tactics
        val shape = GameConstants.FORMATIONS[state.formationIndex.coerceIn(GameConstants.FORMATIONS.indices)]
        var scored = shape.scoredFactor
        var conceded = shape.concededFactor

        val mEff = GameConstants.MENTALITY_EFFECTS[t.mentality.coerceIn(GameConstants.MENTALITY_EFFECTS.indices)]
        val dEff = GameConstants.DEF_EFFECTS[t.defStyle.coerceIn(GameConstants.DEF_EFFECTS.indices)]
        val bEff = GameConstants.BUILD_EFFECTS[t.buildUp.coerceIn(GameConstants.BUILD_EFFECTS.indices)]
        val cEff = GameConstants.CHANCE_EFFECTS[t.chanceCreate.coerceIn(GameConstants.CHANCE_EFFECTS.indices)]

        scored *= mEff.first * dEff.first * bEff.first * cEff.first
        conceded *= mEff.second * dEff.second * bEff.second * cEff.second

        scored *= 1.0 + (t.defDepth - 5) * 0.01 + (t.boxPlayers - 5) * 0.015 + (t.corners + t.freeKicks - 4) * 0.008
        conceded *= 1.0 + (t.defDepth - 5) * 0.008 + (t.boxPlayers - 5) * 0.01 + (t.defWidth - 5) * 0.004
        scored *= 1.0 + (t.attWidth - 5) * 0.004

        // Phase 2 FM: Player Role multipliers (clamped nicely so tactics matter without breaking balance)
        t.slotRoles.values.forEach { roleName ->
            val eff = GameConstants.ROLE_EFFECTS[roleName]
            if (eff != null) {
                scored *= eff.first
                conceded *= eff.second
            }
        }
        // Set-piece bonus if dedicated takers are assigned from the starting XI
        val starterNames = state.myTeam.players.take(11).map { it.name }.toSet()
        if (t.penaltyTakerName in starterNames) scored *= 1.015
        if (t.freeKickTakerName in starterNames) scored *= 1.015
        if (t.cornerTakerName in starterNames) scored *= 1.015
        // Routine tweaks
        if (t.cornerRoutine == 1 || t.cornerRoutine == 2) scored *= 1.01
        if (t.freeKickRoutine == 0) scored *= 1.01
        // Phase 5: Role duties (دفاع / دعم / هجوم) & tactical familiarity
        t.slotDuties.values.forEach { duty ->
            when (duty) {
                "هجوم" -> { scored *= 1.008; conceded *= 1.007 }
                "دفاع" -> { scored *= 0.994; conceded *= 0.990 }
                else -> { scored *= 1.002; conceded *= 0.999 }
            }
        }
        state.squadDev?.tacticalFamiliarity?.let { fam ->
            val famBonus = ((fam - 70f) / 100f) * 0.06
            scored *= (1.0 + famBonus).coerceIn(0.96, 1.03)
            conceded *= (1.0 - famBonus * 0.8).coerceIn(0.97, 1.03)
        }

        return TacticEffectSummary(
            mentalityName = GameConstants.MENTALITIES[t.mentality.coerceIn(GameConstants.MENTALITIES.indices)],
            scoredFactor = scored,
            concededFactor = conceded,
        )
    }

    fun standings(state: GameState): List<Team> = LeaguePyramidEngine.standingsForLeague(state)

    fun topScorers(state: GameState, onlyMine: Boolean = false, limit: Int = 20): List<ScorerEntry> {
        val myId = state.myTeam.id
        return state.teams
            .filter { !onlyMine || it.id == myId }
            .flatMap { team ->
                team.players.filter { it.goals > 0 }.map { p ->
                    ScorerEntry(
                        playerName = p.name,
                        clubName = team.club,
                        clubColorHex = team.colorHex,
                        posCode = p.posCode,
                        goals = p.goals,
                        isMine = team.id == myId,
                    )
                }
            }
            .sortedByDescending { it.goals }
            .take(limit)
    }

    fun roundOrder(teamCount: Int, round: Int): List<Int> {
        val order = MutableList(1) { 0 }
        for (i in 0 until teamCount - 1) {
            order.add(1 + (i + round) % (teamCount - 1))
        }
        return order
    }

    fun fixturePairsForRound(state: GameState, round: Int = state.round): List<Pair<Team, Team>> {
        val order = roundOrder(state.teams.size, round)
        val pairs = mutableListOf<Pair<Team, Team>>()
        for (k in 0 until order.size / 2) {
            var home = state.teams[order[k]]
            var away = state.teams[order[order.size - 1 - k]]
            if (round >= order.size - 1) {
                val tmp = home
                home = away
                away = tmp
            }
            pairs.add(home to away)
        }
        return pairs
    }

    fun myFixtureForRound(state: GameState, round: Int = state.round): Pair<Team, Team>? {
        if (round >= state.totalRounds) return null
        val myId = state.myTeam.id
        return fixturePairsForRound(state, round).firstOrNull { it.first.id == myId || it.second.id == myId }
    }

    fun rival(state: GameState): Team {
        val pair = myFixtureForRound(state) ?: return state.myTeam
        return if (pair.first.id == state.myTeam.id) pair.second else pair.first
    }

    fun swapPlayers(state: GameState, indexA: Int, indexB: Int): GameState {
        val team = state.myTeam
        if (indexA == indexB || indexA !in team.players.indices || indexB !in team.players.indices) return state
        val mutablePlayers = team.players.toMutableList()
        val temp = mutablePlayers[indexA]
        mutablePlayers[indexA] = mutablePlayers[indexB]
        mutablePlayers[indexB] = temp
        val updatedTeams = state.teams.map { if (it.id == team.id) it.copy(players = mutablePlayers) else it }
        return state.copy(teams = updatedTeams)
    }

    fun autoFixInjured(state: GameState): GameState {
        val team = state.myTeam
        val players = team.players.toMutableList()
        val slotCodes = PositionSystemEngine.slotPosCodesForFormation(state.formationIndex)
        var changed = false
        for (i in 0 until min(11, players.size)) {
            if (players[i].outMatches > 0) {
                val targetSlotPos = slotCodes.getOrElse(i) { players[i].posCode }
                val replacement = (11 until players.size)
                    .filter { players[it].outMatches == 0 }
                    .maxByOrNull { PositionSystemEngine.slotFitScore(players[it], targetSlotPos) }
                if (replacement != null) {
                    val tmp = players[i]
                    players[i] = players[replacement]
                    players[replacement] = tmp
                    changed = true
                }
            }
        }
        if (!changed) return state
        val updatedTeams = state.teams.map { if (it.id == team.id) it.copy(players = players) else it }
        return state.copy(teams = updatedTeams)
    }

    fun autoPickBalancedLineup(state: GameState): Pair<GameState, String> {
        val team = state.myTeam
        val ordered = PositionSystemEngine.bestBalancedLineup(team, state.formationIndex)
        val updatedTeams = state.teams.map { if (it.id == team.id) it.copy(players = ordered) else it }
        val nextState = state.copy(teams = updatedTeams)
        val warnings = PositionSystemEngine.analyzeLineupWarnings(nextState.myTeam, nextState.formationIndex)
        val msg = if (warnings.isEmpty()) {
            "تم اختيار تشكيل متوازن: كل اللاعبين في مراكز مناسبة!"
        } else {
            "تم اختيار أفضل تشكيل متوازن متاح (${warnings.size} لاعب خارج مركزه المفضل بسبب قلة الخيارات)."
        }
        return nextState to msg
    }

    fun savePreset(state: GameState, slot: String): GameState {
        val newPresets = state.presets.toMutableMap()
        newPresets[slot] = TacticPreset(state.formationIndex, state.tactics)
        return state.copy(presets = newPresets)
    }

    fun loadPreset(state: GameState, slot: String): GameState {
        val preset = state.presets[slot] ?: return state
        return state.copy(formationIndex = preset.formationIndex, tactics = preset.tactics)
    }

    fun simulateGoals(expected: Double, random: Random = Random.Default): Int {
        var count = 0
        for (i in 0 until 8) {
            if (random.nextDouble() < expected / 8.0) count++
        }
        return count
    }

    fun pickScorer(players: List<Player>, random: Random = Random.Default): Player {
        if (players.size < 11) return players.random(random)
        val roll = random.nextDouble()
        val idx = when {
            roll < 0.60 -> random.nextInt(8, 11)
            roll < 0.90 -> random.nextInt(5, 8)
            else -> random.nextInt(1, 5)
        }
        return players[idx]
    }

    fun prepareLiveMatch(state: GameState, random: Random = Random.Default): Pair<GameState, LiveMatchSession>? {
        val cleanState = autoFixInjured(state)
        val fixture = myFixtureForRound(cleanState) ?: return null
        val home = fixture.first
        val away = fixture.second
        val mine = cleanState.myTeam
        val mySide = if (home.id == mine.id) 0 else 1
        val rivalTeam = if (mySide == 0) away else home

        val sh = strength(home, cleanState)
        val sa = strength(away, cleanState)
        val tactic = currentTactic(cleanState)

        var xh = 1.5 * (sh / sa).pow(4.0)
        var xa = 1.15 * (sa / sh).pow(4.0)
        if (home.id == mine.id) {
            xh *= tactic.scoredFactor
            xa *= tactic.concededFactor
        } else {
            xa *= tactic.scoredFactor
            xh *= tactic.concededFactor
        }

        val possessionHome = (50 + (sh - sa) * 1.5).toInt().coerceIn(30, 70)
        val danger = rivalTeam.players.take(11).sortedByDescending { it.rating }.take(3)
        val advice = if (strength(rivalTeam, cleanState) > strength(mine, cleanState)) {
            "دافع وارتد بالهجمات المرتدة"
        } else {
            "اهجم واضغط عالي من البداية"
        }

        val balancedHome = if (mySide == 0) home else home.copy(players = PositionSystemEngine.bestBalancedLineup(home, 0))
        val balancedAway = if (mySide == 1) away else away.copy(players = PositionSystemEngine.bestBalancedLineup(away, 0))
        val liveHome = MatchSimulationEngine.toLivePlayers(balancedHome, isMyTeam = mySide == 0, teamMorale = cleanState.morale)
        val liveAway = MatchSimulationEngine.toLivePlayers(balancedAway, isMyTeam = mySide == 1, teamMorale = cleanState.morale)
        val atmosphere = MatchAtmosphereEngine.buildAtmosphere(cleanState, home, away, mySide, random)
        val prePress = MatchAtmosphereEngine.buildPreMatchPressQuestions(
            opponentName = rivalTeam.club,
            isDerby = atmosphere.isDerby,
            weather = atmosphere.weather,
        )
        val initialTempo = cleanState.tactics.buildUp.coerceIn(0, 3)
        val initialWidth = when {
            cleanState.tactics.attWidth <= 3 -> 0
            cleanState.tactics.attWidth >= 7 -> 2
            else -> 1
        }
        val session = LiveMatchSession(
            roundNumber = cleanState.round + 1,
            homeTeamId = home.id,
            awayTeamId = away.id,
            homeTeamName = home.club,
            awayTeamName = away.club,
            homeColorHex = home.colorHex,
            awayColorHex = away.colorHex,
            homeLogoUrl = home.logoUrl,
            awayLogoUrl = away.logoUrl,
            homeStrength = sh.roundToInt(),
            awayStrength = sa.roundToInt(),
            mySideIndex = mySide,
            startTacticScored = tactic.scoredFactor,
            startTacticConceded = tactic.concededFactor,
            expectedHome = xh,
            expectedAway = xa,
            possessionHome = possessionHome,
            halfMinutes = emptyList(),
            phase = MatchPhase.PREVIEW,
            dangerousOpponents = danger,
            assistantAdvice = advice,
            liveMentalityIndex = cleanState.tactics.mentality,
            liveFormationIndex = cleanState.formationIndex,
            livePressingIndex = cleanState.tactics.defStyle,
            liveHomePlayers = liveHome,
            liveAwayPlayers = liveAway,
            myTeamMoraleLive = cleanState.morale,
            homeBaseCaptainName = if (mySide == 0) cleanState.captainName else "",
            awayBaseCaptainName = if (mySide == 1) cleanState.captainName else "",
            atmosphere = atmosphere,
            preMatchPressQuestions = if (cleanState.delegation.pressToAssistant) emptyList() else prePress,
            preMatchTalkApplied = if (cleanState.delegation.pressToAssistant) "تولى المساعد المؤتمر الصحفي بتصريح متوازن." else "",
            liveTempoIndex = initialTempo,
            liveWidthIndex = initialWidth,
            activeOppositionInstructions = cleanState.oppositionInstructions,
            activeMatchPlans = AssistantAndPlanEngine.effectivePlans(cleanState),
        )
        return cleanState to session
    }

    fun generateHalfMinutes(halfIndex: Int, random: Random = Random.Default): List<Int> {
        return List(8) { halfIndex * 45 + random.nextInt(1, 46) }.sorted()
    }

    fun stepMatchMinute(
        state: GameState,
        session: LiveMatchSession,
        random: Random = Random.Default
    ): LiveMatchSession {
        return MatchSimulationEngine.advanceOneMinute(state, session, random)
    }

    @Suppress("unused")
    private fun legacyStepMatchMinuteUnused(
        state: GameState,
        session: LiveMatchSession,
        random: Random = Random.Default
    ): LiveMatchSession {
        if (session.phase != MatchPhase.FIRST_HALF && session.phase != MatchPhase.SECOND_HALF) {
            return session
        }
        val idx = session.eventIndex
        if (idx >= session.halfMinutes.size) {
            return if (session.phase == MatchPhase.FIRST_HALF) {
                session.copy(phase = MatchPhase.HALFTIME, currentMinute = 45, lastGoalBanner = null)
            } else {
                session.copy(currentMinute = 90, lastGoalBanner = null)
            }
        }

        val minute = session.halfMinutes[idx]
        val homeTeam = state.teams.first { it.id == session.homeTeamId }
        val awayTeam = state.teams.first { it.id == session.awayTeamId }
        val sides = listOf(homeTeam, awayTeam)
        val expected = listOf(session.expectedHome, session.expectedAway)

        val side = if (random.nextDouble() < session.possessionHome / 100.0) 0 else 1
        val other = 1 - side
        val player = pickScorer(sides[side].players, random)
        val keeper = sides[other].players.firstOrNull()
        val possForSide = if (side == 0) session.possessionHome else 100 - session.possessionHome
        val goalChance = expected[side] / 2.0 / (8.0 * possForSide / 100.0)

        var homeGoals = session.homeGoals
        var awayGoals = session.awayGoals
        var homeShots = session.homeShots
        var awayShots = session.awayShots
        val scorers = session.goalScorersByPlayerId.toMutableMap()
        var goalBanner: String? = null

        val event = when {
            random.nextDouble() < goalChance -> {
                if (side == 0) { homeGoals++; homeShots++ } else { awayGoals++; awayShots++ }
                scorers[player.id] = (scorers[player.id] ?: 0) + 1
                goalBanner = "⚽ جووووول! ${player.name} (${sides[side].club})"
                MatchEvent(
                    minute = minute,
                    sideIndex = side,
                    playerName = player.name,
                    kind = MatchEventKind.GOAL,
                    commentary = "جوووووول! ${player.name} (${sides[side].club})",
                )
            }
            random.nextDouble() < 0.45 -> {
                if (side == 0) homeShots++ else awayShots++
                val pick = random.nextInt(3)
                val (kind, text) = when (pick) {
                    0 -> MatchEventKind.SAVE to "تصدي خرافي من ${keeper?.name ?: "الحارس"}"
                    1 -> MatchEventKind.WOODWORK to "${player.name} في العارضة!"
                    else -> MatchEventKind.MISS to "${player.name} ضيّع انفراد"
                }
                MatchEvent(minute = minute, sideIndex = side, playerName = player.name, kind = kind, commentary = text)
            }
            random.nextDouble() < 0.30 -> {
                MatchEvent(
                    minute = minute,
                    sideIndex = side,
                    playerName = player.name,
                    kind = MatchEventKind.YELLOW_CARD,
                    commentary = "إنذار لـ ${player.name}",
                )
            }
            else -> {
                MatchEvent(
                    minute = minute,
                    sideIndex = side,
                    playerName = player.name,
                    kind = MatchEventKind.BUILD_UP,
                    commentary = "${player.name} بيبني هجمة منظمة",
                )
            }
        }

        val nextIdx = idx + 1
        val nextPhase = if (nextIdx >= session.halfMinutes.size) {
            if (session.phase == MatchPhase.FIRST_HALF) MatchPhase.HALFTIME else MatchPhase.SECOND_HALF
        } else {
            session.phase
        }

        return session.copy(
            homeGoals = homeGoals,
            awayGoals = awayGoals,
            homeShots = homeShots,
            awayShots = awayShots,
            currentMinute = if (nextPhase == MatchPhase.HALFTIME) 45 else minute,
            eventIndex = nextIdx,
            phase = nextPhase,
            feed = listOf(event) + session.feed,
            goalScorersByPlayerId = scorers,
            lastGoalBanner = goalBanner,
        )
    }

    fun subMostTiredStarter(state: GameState): Pair<GameState, String> {
        val team = state.myTeam
        val players = team.players.toMutableList()
        if (players.size <= 11) return state to "مفيش بدلاء متاحين"
        var tiredIdx = 1
        for (i in 1 until min(11, players.size)) {
            if (players[i].fitness < players[tiredIdx].fitness) {
                tiredIdx = i
            }
        }
        val subIdx = (11 until players.size).firstOrNull {
            players[it].group == players[tiredIdx].group && players[it].outMatches == 0
        } ?: (11 until players.size).firstOrNull { players[it].outMatches == 0 }

        if (subIdx == null) return state to "مفيش بديل جاهز في نفس المركز"
        val outPlayer = players[tiredIdx]
        val inPlayer = players[subIdx]
        players[tiredIdx] = inPlayer
        players[subIdx] = outPlayer
        val updatedTeams = state.teams.map { if (it.id == team.id) it.copy(players = players) else it }
        return state.copy(teams = updatedTeams) to "دخل ${inPlayer.name} بدل ${outPlayer.name}"
    }

    fun applyHalftimeTalk(
        state: GameState,
        session: LiveMatchSession,
        talkIndex: Int,
        random: Random = Random.Default
    ): LiveMatchSession {
        return MatchSimulationEngine.applyHalftimeTalk(state, session, talkIndex, random)
    }

    fun finalizeMatch(
        state: GameState,
        session: LiveMatchSession,
        random: Random = Random.Default
    ): Pair<GameState, LiveMatchSession> {
        val mine = state.myTeam
        val myScored = if (session.mySideIndex == 0) session.homeGoals else session.awayGoals
        val myAgainst = if (session.mySideIndex == 0) session.awayGoals else session.homeGoals
        val won = myScored > myAgainst
        val draw = myScored == myAgainst

        val newNews = state.news.toMutableList()
        val teamsMap = state.teams.associateBy { it.id }.toMutableMap()

        // Apply goals scored in my live match
        val applyLiveGoals: (Team) -> Team = { t ->
            t.copy(
                players = t.players.map { p ->
                    val g = session.goalScorersByPlayerId[p.id] ?: 0
                    if (g > 0) p.copy(goals = p.goals + g) else p
                }
            )
        }
        teamsMap[session.homeTeamId] = applyLiveGoals(teamsMap[session.homeTeamId]!!)
        teamsMap[session.awayTeamId] = applyLiveGoals(teamsMap[session.awayTeamId]!!)

        // Simulate other round fixtures
        val otherResults = mutableListOf<RoundFixtureResult>()
        val pairs = fixturePairsForRound(state, state.round)
        for ((origHome, origAway) in pairs) {
            val isMyMatch = origHome.id == session.homeTeamId || origAway.id == session.homeTeamId
            val home = teamsMap[origHome.id]!!
            val away = teamsMap[origAway.id]!!

            val (hg, ag) = if (isMyMatch) {
                session.homeGoals to session.awayGoals
            } else {
                val sh = strength(home, state)
                val sa = strength(away, state)
                val xh = 1.5 * (sh / sa).pow(4.0)
                val xa = 1.15 * (sa / sh).pow(4.0)
                val gH = simulateGoals(xh, random)
                val gA = simulateGoals(xa, random)
                otherResults.add(RoundFixtureResult(home.club, away.club, gH, gA, false))
                gH to gA
            }

            // Record scorers for simulated matches
            val updatedHomePlayers = home.players.toMutableList()
            val updatedAwayPlayers = away.players.toMutableList()
            if (!isMyMatch) {
                repeat(hg) {
                    val scorer = pickScorer(updatedHomePlayers, random)
                    val i = updatedHomePlayers.indexOfFirst { it.id == scorer.id }
                    if (i >= 0) updatedHomePlayers[i] = updatedHomePlayers[i].copy(goals = updatedHomePlayers[i].goals + 1)
                }
                repeat(ag) {
                    val scorer = pickScorer(updatedAwayPlayers, random)
                    val i = updatedAwayPlayers.indexOfFirst { it.id == scorer.id }
                    if (i >= 0) updatedAwayPlayers[i] = updatedAwayPlayers[i].copy(goals = updatedAwayPlayers[i].goals + 1)
                }
            }

            teamsMap[home.id] = home.copy(
                players = updatedHomePlayers,
                played = home.played + 1,
                wins = home.wins + if (hg > ag) 1 else 0,
                draws = home.draws + if (hg == ag) 1 else 0,
                losses = home.losses + if (hg < ag) 1 else 0,
                goalsFor = home.goalsFor + hg,
                goalsAgainst = home.goalsAgainst + ag,
                points = home.points + if (hg > ag) 3 else if (hg == ag) 1 else 0,
            )
            teamsMap[away.id] = away.copy(
                players = updatedAwayPlayers,
                played = away.played + 1,
                wins = away.wins + if (ag > hg) 1 else 0,
                draws = away.draws + if (ag == hg) 1 else 0,
                losses = away.losses + if (ag < hg) 1 else 0,
                goalsFor = away.goalsFor + ag,
                goalsAgainst = away.goalsAgainst + hg,
                points = away.points + if (ag > hg) 3 else if (ag == hg) 1 else 0,
            )
        }

        // Player ratings, stamina, cards, injuries & form using REAL live match telemetry
        val myUpdatedTeam = teamsMap[mine.id]!!
        val ratingsList = mutableListOf<PlayerMatchRating>()
        val ratedPlayers = myUpdatedTeam.players.toMutableList()
        val liveById = session.myLivePlayers.associateBy { it.playerId }
        var levelSum = 0.0
        for (i in 0 until min(11, ratedPlayers.size)) levelSum += ratedPlayers[i].rating / 11.0

        for (i in ratedPlayers.indices) {
            var p = ratedPlayers[i]
            val wasOut = p.outMatches
            // Single source of truth: MedicalCentreEngine decrements injury durations; GameEngine decrements suspensions/non-medical absences
            if (p.outMatches > 0 && p.outReason != "مصاب") {
                p = p.copy(outMatches = max(0, p.outMatches - 1))
                if (p.outMatches == 0) p = p.copy(outReason = "")
            }
            val lp = liveById[p.id]
            val participated = if (lp != null) (lp.isStarter || lp.subbedInAt >= 0) else (i < 11)

            if (participated) {
                val gNow = lp?.goals ?: (session.goalScorersByPlayerId[p.id] ?: 0)
                val r = (lp?.rating ?: (6.5f + gNow * 1.1f + (if (won) 0.4f else if (!draw) -0.4f else 0f)))
                    .coerceIn(4.0f, 10.0f)
                val finalStamina = (lp?.stamina?.roundToInt() ?: (p.fitness - random.nextInt(9, 17) + 6)).coerceIn(25, 100)
                val mins = (lp?.minutesPlayed ?: 90).coerceAtLeast(1)
                val newForm = (p.form * 0.6f + r * 0.4f).coerceIn(4.0f, 10.0f)

                ratingsList.add(
                    PlayerMatchRating(
                        playerId = p.id,
                        name = p.name,
                        posCode = p.posCode,
                        rating = r,
                        goalsScored = gNow,
                        yellowCards = lp?.yellowCards ?: 0,
                        redCard = lp?.redCard ?: false,
                        injured = lp?.injured ?: false,
                        isSub = lp != null && !lp.isStarter && lp.subbedInAt >= 0,
                        finalStamina = finalStamina,
                        minutesPlayed = mins,
                    )
                )

                val updatedMin = p.minutesPlayed + mins
                var updatedXp = p.trainingXp
                var updatedRating = p.rating
                if (p.age <= 23 && p.rating < max(p.potential, p.rating)) {
                    val focusBoost = if (focusMatchesGroup(state.youthFocus, p.group)) 8 else 0
                    val xpGain = (8 + (mins / 15) + (r - 6f).roundToInt() * 3 + state.academyLevel * 2 + focusBoost).coerceIn(4, 36)
                    updatedXp += xpGain
                    if (updatedXp >= 100 && updatedRating < p.potential) {
                        updatedRating += 1
                        updatedXp -= 100
                        newNews.add(0, "📈 تطور نجم شاب: ${shortName(p.name)} وصل لقوة $updatedRating بفضل مشاركته والتدريب!")
                    }
                }
                val postLoad = FitnessFatigueEngine.applyPostMatchLoad(
                    player = p,
                    minutesPlayed = mins,
                    pressingLevel = session.livePressingIndex.coerceIn(0, 4),
                    isAwayTravel = session.awayTeamId == mine.id,
                    harshWeather = session.atmosphere.weather != com.example.data.model.MatchWeather.CLEAR,
                )
                val syncedCond = min(postLoad.condition, finalStamina).coerceIn(20, 100)
                p = postLoad.copy(
                    form = newForm,
                    fitness = syncedCond,
                    condition = syncedCond,
                    satOutCount = 0,
                    minutesPlayed = updatedMin,
                    trainingXp = updatedXp,
                    rating = updatedRating,
                    attributes = if (updatedRating > p.rating) {
                        p.attributes.mapValues { (_, v) -> (v + 1).coerceAtMost(99) }
                    } else p.attributes,
                )

                // Persist REAL in-match injury / red card / yellow cards
                if (wasOut == 0 && lp != null) {
                    if (lp.injured && lp.injuryMatchesOut > 0) {
                        val dur = max(1, lp.injuryMatchesOut)
                        p = p.copy(outMatches = dur, outReason = "مصاب")
                        newNews.add(0, "🚑 ${p.name}: ${lp.injuryName.ifBlank { "إصابة" }}، هيغيب $dur ماتش")
                    }
                    if (lp.redCard) {
                        p = p.copy(outMatches = max(p.outMatches, 1), outReason = "موقوف")
                        newNews.add(0, "🟥 ${p.name} اتطرد وموقوف الماتش الجاي")
                    } else if (lp.yellowCards > 0) {
                        val yc = p.yellowCards + lp.yellowCards
                        p = p.copy(yellowCards = yc)
                        if (yc % 5 == 0) {
                            p = p.copy(outMatches = max(p.outMatches, 1), outReason = "موقوف")
                            newNews.add(0, "🟨 ${p.name} موقوف الماتش الجاي لتراكم 5 إنذارات")
                        }
                    }
                }
            } else {
                val newSat = if (p.outMatches > 0) 0 else p.satOutCount + 1
                val rec = FitnessFatigueEngine.applyDailyRecovery(p, isMatchDay = false, coachBonus = 1f)
                p = rec.copy(fitness = min(100, max(rec.condition, p.fitness + 12)), satOutCount = newSat)
            }
            ratedPlayers[i] = p
        }
        // Advance signing adaptation for players who appeared in this match
        val playedIds = session.myLivePlayers.filter { it.isOnPitch || it.subbedOutAt >= 0 }.map { it.playerId }.toSet()
        val assistantLvl = state.clubMgmt?.staff?.firstOrNull { it.role.contains("مساعد") }?.level ?: 1
        val adaptedPlayers = EconomyEngine.applyAdaptationProgressOnMatch(ratedPlayers, playedIds, assistantLvl)
        teamsMap[mine.id] = myUpdatedTeam.copy(players = adaptedPlayers)

        val motm = ratingsList.maxByOrNull { it.rating }

        // Finances, morale, trust, form, stats (realistic league-scaled economy handled by EconomyEngine.matchEconomyTick below)
        val isHomeMatch = session.mySideIndex == 0
        val matchReward = if (won) 2 else if (draw) 1 else 0
        val gateInc = EconomyEngine.matchTicketIncome(state, isHomeMatch)
        val wagesOut = EconomyEngine.squadWagePerMatch(teamsMap[mine.id]!!, state)
        val newBalanceFraction = state.balanceFraction
        val newMoney = state.money

        var moraleDelta = if (won) 8 else if (draw) 0 else -8
        var trustDelta = if (won) 8 else if (draw) 0 else -8

        val unhappyPlayer = ratedPlayers.firstOrNull { it.satOutCount == 6 && it.rating >= levelSum }
        if (unhappyPlayer != null) {
            moraleDelta -= 4
            newNews.add(0, "😠 ${unhappyPlayer.name} زعلان من قعدة الدكة")
        }

        val formMark = if (won) "✅" else if (draw) "➖" else "❌"
        val newForm = (state.recentForm + formMark).takeLast(5)
        val word = if (won) "فوز" else if (draw) "تعادل" else "خسارة"
        newNews.add(0, "$word $myScored - $myAgainst في الجولة ${state.round + 1}")

        // Board review every 4 matches
        var boardNote = ""
        val playedCount = state.round + 1
        if (playedCount % 4 == 0) {
            val winsInLast4 = newForm.takeLast(4).count { it == "✅" }.coerceIn(0, 4)
            val bChange = listOf(-8, -4, 2, 5, 8)[winsInLast4]
            val grade = listOf("ضعيف جداً", "ضعيف", "مقبول", "جيد جداً", "ممتاز")[winsInLast4]
            trustDelta += bChange
            boardNote = "تقييم آخر 4 ماتشات: $grade (الثقة ${if (bChange >= 0) "+$bChange" else "$bChange"})"
            newNews.add(0, "🏢 الإدارة: $boardNote")
        }

        val newStats = state.stats.let { s ->
            val nextStreak = if (won) s.streak + 1 else 0
            s.copy(
                wins = s.wins + if (won) 1 else 0,
                cleanSheets = s.cleanSheets + if (myAgainst == 0) 1 else 0,
                goals = s.goals + myScored,
                streak = nextStreak,
                bestStreak = max(s.bestStreak, nextStreak),
                xp = s.xp + if (won) 30 else if (draw) 12 else 5,
                log = (listOf("$formMark $myScored - $myAgainst  •  الموسم ${state.season} جولة ${state.round + 1}") + s.log).take(30),
            )
        }

        val nextInbox = state.inbox.toMutableList()
        val opponentName = if (session.mySideIndex == 0) session.awayTeamName else session.homeTeamName
        nextInbox.add(
            0,
            InboxMessage(
                id = UUID.randomUUID().toString(),
                sender = "مساعد المدرب",
                title = "تقرير مباراة $opponentName ($myScored - $myAgainst)",
                body = "انتهت الجولة ${state.round + 1} بنتيجة $word ($myScored - $myAgainst). " +
                    "رجل المباراة: ${motm?.name ?: "-"}. " +
                    "المعنويات ${if (moraleDelta >= 0) "+$moraleDelta" else "$moraleDelta"} • " +
                    "ثقة الإدارة ${if (trustDelta >= 0) "+$trustDelta" else "$trustDelta"} • " +
                    "المكافأة: +$matchReward مليون." +
                    (if (boardNote.isNotEmpty()) "\n\n$boardNote" else ""),
                category = InboxCategory.MATCH,
                day = state.currentDay,
                season = state.season,
                isRead = false,
                isUrgent = boardNote.isNotEmpty(),
            )
        )
        val injuredNow = teamsMap[state.myTeam.id]?.players?.filter { it.outMatches > 0 }.orEmpty()
        if (injuredNow.isNotEmpty()) {
            nextInbox.add(
                0,
                InboxMessage(
                    id = UUID.randomUUID().toString(),
                    sender = "الجهاز الطبي",
                    title = "تقرير طبي: ${injuredNow.size} لاعب غير جاهز",
                    body = "اللاعيبة الغايبين حالياً:\n" + injuredNow.joinToString("\n") {
                        "• ${it.name} (${it.outReason.ifBlank { "مصاب" }} — ${it.outMatches} ماتش)"
                    },
                    category = InboxCategory.MEDICAL,
                    day = state.currentDay,
                    season = state.season,
                    isRead = false,
                    isUrgent = true,
                )
            )
        }

        // Phase 3: Advance youth team matches/training & loaned-out players
        val (progressedYouth, youthNews, youthInbox) = progressYouthSquadOnMatchday(state, random)
        val (remainingLoans, returnedYouth, returnedSenior, loanNews, loanInbox) = progressLoansOnMatchday(state, random)
        youthNews.forEach { newNews.add(0, it) }
        loanNews.forEach { newNews.add(0, it) }
        youthInbox.forEach { nextInbox.add(0, it) }
        loanInbox.forEach { nextInbox.add(0, it) }

        val myTeamFinal = if (returnedSenior.isNotEmpty()) {
            val existing = teamsMap[mine.id]!!
            existing.copy(players = existing.players + returnedSenior)
        } else {
            teamsMap[mine.id]!!
        }
        teamsMap[mine.id] = myTeamFinal

        // Phase 4: Expire old bids and occasionally generate new incoming offers during transfer windows
        val nextRoundNum = state.round + 1
        val keptOffers = state.incomingOffers.filter { it.expiresRound >= nextRoundNum }.toMutableList()
        val tempForWindow = state.copy(round = nextRoundNum)
        if (tempForWindow.isTransferWindowOpen && keptOffers.size < 3 && random.nextDouble() < 0.42) {
            val newOffer = generateIncomingOffer(state.copy(teams = state.teams.map { teamsMap[it.id]!! }, round = nextRoundNum), keptOffers, random)
            if (newOffer != null) {
                keptOffers.add(0, newOffer)
                newNews.add(0, "💼 عرض رسمي من ${newOffer.buyerClubName} لشراء ${shortName(newOffer.playerName)} (${newOffer.offeredFee}م)")
                nextInbox.add(
                    0,
                    InboxMessage(
                        id = UUID.randomUUID().toString(),
                        sender = "المدير الرياضي",
                        title = "عرض شراء رسمي: ${shortName(newOffer.playerName)}",
                        body = "قدّم نادي ${newOffer.buyerClubName} عرضاً بقيمة ${newOffer.offeredFee} مليون للتعاقد مع ${newOffer.playerName} (${newOffer.posCode} • قوة ${newOffer.rating}). راجع شاشة الانتقالات للقبول أو التفاوض على سعر أعلى.",
                        category = InboxCategory.SQUAD,
                        day = state.currentDay + 1,
                        season = state.season,
                        isRead = false,
                        isUrgent = true,
                    )
                )
            }
        }
        // Alert inbox when winter transfer window opens
        val wasOpen = state.isTransferWindowOpen
        val nowOpen = tempForWindow.isTransferWindowOpen
        if (!wasOpen && nowOpen && tempForWindow.transferWindowStatus == TransferWindowStatus.WINTER) {
            newNews.add(0, "🪟 فُتحت فترة الانتقالات الشتوية!")
            nextInbox.add(
                0,
                InboxMessage(
                    id = UUID.randomUUID().toString(),
                    sender = "رابطة الأندية",
                    title = "انطلاق فترة القيد الشتوي",
                    body = "سوق الانتقالات الشتوي أصبح مفتوحاً الآن! يمكنك التعاقد مع لاعبين جدد أو دراسة عروض البيع.",
                    category = InboxCategory.NEWS,
                    day = state.currentDay + 1,
                    season = state.season,
                    isRead = false,
                    isUrgent = true,
                )
            )
        }

        val isEnteringDeadlineDay = tempForWindow.isDeadlineDay && tempForWindow.round != state.lastDeadlineDayAlertRound
        if (isEnteringDeadlineDay) {
            newNews.add(0, "🔥 اليوم الأخير في سوق الانتقالات (Deadline Day)! كل العروض حاسمة!")
            nextInbox.add(
                0,
                InboxMessage(
                    id = UUID.randomUUID().toString(),
                    sender = "مكتب الانتقالات",
                    title = "🔥 اليوم الأخير في فترة القيد!",
                    body = "هذه آخر جولة قبل إغلاق نافذة الانتقالات الحالية. توقع عروضاً سريعة وضغطاً من المنافسين.",
                    category = InboxCategory.NEWS,
                    day = state.currentDay + 1,
                    season = state.season,
                    isRead = false,
                    isUrgent = true,
                )
            )
        }

        val rawNextState = state.copy(
            teams = state.teams.map { teamsMap[it.id]!! },
            money = newMoney,
            balanceFraction = newBalanceFraction,
            round = nextRoundNum,
            currentDay = state.currentDay + 1,
            nextMatchDay = state.currentDay + 4,
            morale = (state.morale + moraleDelta).coerceIn(0, 100),
            trust = (state.trust + trustDelta).coerceIn(0, 100),
            recentForm = newForm,
            news = newNews.take(15),
            stats = newStats,
            inbox = nextInbox.take(40),
            youthSquad = (progressedYouth + returnedYouth).take(22),
            loanedOut = remainingLoans,
            incomingOffers = keptOffers,
            lastDeadlineDayAlertRound = if (isEnteringDeadlineDay) tempForWindow.round else state.lastDeadlineDayAlertRound,
        )
        val (econState, econNews) = EconomyEngine.matchEconomyTick(
            state = rawNextState,
            isHome = isHomeMatch,
            won = won,
            draw = draw,
            roundCompleted = nextRoundNum,
            random = random,
        )
        val (scoutedState, scoutNews) = TransferEngine.progressScoutingOnDay(econState)
        val (aiState, aiNews) = TransferEngine.processDailyAiTransfers(scoutedState, random)
        val (pendingState, pendingNews) = TransferEngine.activatePendingTransfersIfWindowOpen(aiState)
        val (worldState, worldNews) = LivingWorldEngine.onMatchdayTick(pendingState, nextRoundNum, random)
        val (dressingState, dressingNews) = DressingRoomEngine.onMatchdayTick(
            state = worldState,
            won = won,
            draw = draw,
            roundCompleted = nextRoundNum,
            random = random,
            playedPlayerIds = playedIds,
        )
        val (trainingState, trainingNews) = SquadDevelopmentEngine.applyWeeklyTrainingTick(dressingState, nextRoundNum, random)
        val (medicalState, medicalNews) = MedicalCentreEngine.onMatchdayTick(
            state = trainingState,
            playedPlayerIds = playedIds,
            roundCompleted = nextRoundNum,
            random = random,
            pitchCondition = session.atmosphere.pitch,
        )
        val (pyramidState, pyramidNews) = LeaguePyramidEngine.simulateRoundTick(medicalState, nextRoundNum, random)
        val (careerState, careerNews) = CareerBoardEngine.onMatchdayTick(
            state = pyramidState,
            isHome = isHomeMatch,
            won = won,
            draw = draw,
            roundCompleted = nextRoundNum,
        )
        val (statsState, statsNews) = StatsAwardsEngine.recordMatchStats(
            state = careerState,
            session = session.copy(ratings = ratingsList),
            myScored = myScored,
            myAgainst = myAgainst,
            roundCompleted = nextRoundNum,
            random = random,
        )
        val (visionState, visionNews) = ClubVisionAndStaffEngine.onMatchdayVisionTick(statsState, nextRoundNum)
        val nextState = visionState.copy(
            news = (visionNews + statsNews + careerNews + pyramidNews + medicalNews + trainingNews + dressingNews + worldNews + econNews + pendingNews + aiNews + scoutNews + visionState.news).take(18)
        ).let { ClubManagementEngine.refreshObjectives(it) }

        val pressQs = generatePressQuestions(
            won = won,
            draw = draw,
            opponentName = opponentName,
            motmName = motm?.name ?: "الفريق",
            myScored = myScored,
            myAgainst = myAgainst,
        )

        val finishedSession = session.copy(
            phase = MatchPhase.FULL_TIME,
            ratings = ratingsList,
            manOfMatch = motm,
            otherResults = otherResults,
            matchRewardMoney = matchReward,
            gateIncome = gateInc,
            wagesPaid = wagesOut,
            trustDelta = trustDelta,
            moraleDelta = moraleDelta,
            boardReviewNote = boardNote,
            lastGoalBanner = null,
            varBannerText = null,
            pressQuestions = if (nextState.delegation.pressToAssistant) emptyList() else pressQs,
            postMatchAnalysis = MatchAtmosphereEngine.buildPostMatchAnalysis(session),
            fanReactionText = MatchAtmosphereEngine.buildFanReaction(session),
            otherRoundHighlights = MatchAtmosphereEngine.buildOtherRoundHighlights(otherResults),
        )
        return nextState to finishedSession
    }

    fun startNextSeason(state: GameState, random: Random = Random.Default): GameState {
        val ranked = standings(state)
        val myPos = ranked.indexOfFirst { it.id == state.myTeam.id } + 1
        val bestScorer = state.myTeam.players.maxByOrNull { it.goals }
        val entry = SeasonHistoryEntry(
            season = state.season,
            club = state.myTeam.club,
            position = myPos,
            champion = ranked.first().club,
            topScorer = bestScorer?.let { "${it.name} (${it.goals})" } ?: "-",
        )

        val newNews = state.news.toMutableList()
        var money = state.money
        var trust = state.trust

        val currentTier = state.competitions?.leagueTier ?: 1
        val goalBonus = CompetitionsEngine.tierGoalBonus(currentTier)
        if (myPos <= state.seasonObjective) {
            trust = min(100, trust + 15)
            money += goalBonus
            newNews.add(0, "🏢 الإدارة: حققت الهدف (مركز $myPos)، ومكافأة $goalBonus مليون!")
        } else {
            trust = max(10, trust - 15)
            newNews.add(0, "🏢 الإدارة زعلانة، الهدف (أول ${state.seasonObjective}) ما اتحققش")
        }

        val basePrize = CompetitionsEngine.tierBasePrize(currentTier)
        val prize = max(3, basePrize - (myPos - 1) * (if (currentTier == 1) 3 else 2))
        money += prize
        newNews.add(0, "🏆 جائزة نهاية الموسم (${CompetitionsEngine.tierName(currentTier)}): $prize مليون")

        val compTransition = CompetitionsEngine.transitionSeason(state, myPos, ranked.size, random)
        money += compTransition.tierBonusMoney
        newNews.add(0, compTransition.tierNewsLine)

        val agedTeams = state.teams.map { team ->
            val usedNamesInTeam = team.players.map { it.name }.toMutableSet()
            val players = team.players.map { p ->
                var np = p.copy(
                    age = p.age + 1,
                    goals = 0,
                    fitness = 100,
                    condition = 100,
                    accumulatedFatigue = 0,
                    matchSharpness = 68,
                    personalRestDaysLeft = 0,
                    outMatches = 0,
                    outReason = "",
                    yellowCards = 0,
                    contractYears = max(1, p.contractYears - 1),
                    satOutCount = 0,
                )
                np = when {
                    np.age < 24 -> np.copy(rating = min(95, np.rating + random.nextInt(1, 5)))
                    np.age > 31 -> np.copy(rating = max(50, np.rating - random.nextInt(1, 5)))
                    else -> np
                }
                if (np.age >= 35 && random.nextDouble() < (np.age - 34) * 0.35) {
                    if (team.id == state.myTeam.id) {
                        newNews.add(0, "👋 ${np.name} اعتزل، وطلع مكانه ناشئ")
                    }
                    val regen = makePlayer(
                        group = np.group,
                        low = 55,
                        high = 74,
                        shirtNumber = np.shirtNumber,
                        random = random,
                        leagueSlug = state.leagueSlug,
                        usedNames = usedNamesInTeam,
                    ).copy(
                        age = random.nextInt(17, 21),
                        contractYears = 3,
                    )
                    usedNamesInTeam.add(regen.name)
                    regen
                } else {
                    np
                }
            }
            team.copy(
                players = players,
                points = 0,
                played = 0,
                wins = 0,
                draws = 0,
                losses = 0,
                goalsFor = 0,
                goalsAgainst = 0,
            )
        }

        // Phase 3: Age existing youth players & generate seasonal Youth Intake
        val agedYouth = state.youthSquad.mapNotNull { yp ->
            val nextAge = yp.player.age + 1
            if (nextAge >= 21) null
            else yp.copy(player = yp.player.copy(age = nextAge, fitness = 100, outMatches = 0))
        }
        val nextSeasonNum = state.season + 1
        val intakeCount = (6 + state.academyLevel).coerceAtMost(10)
        val myAgedPlayers = agedTeams.getOrNull(state.myClubIndex)?.players ?: state.myTeam.players
        val used = (myAgedPlayers.map { it.name } + agedYouth.map { it.player.name }).toMutableSet()
        val freshIntake = generateYouthIntakeBatch(
            season = nextSeasonNum,
            academyLevel = state.academyLevel,
            count = intakeCount,
            leagueSlug = state.leagueSlug,
            usedNames = used,
            random = random,
        )
        val topGem = freshIntake.maxByOrNull { it.player.potential }
        val updatedYouthSquad = (freshIntake + agedYouth).take(22)
        newNews.add(0, "🌱 انضمت دفعة ناشئين جديدة (${freshIntake.size} لاعبين) للأكاديمية!")

        val seasonInbox = listOf(
            InboxMessage(
                id = UUID.randomUUID().toString(),
                sender = "مجلس الإدارة",
                title = "بداية الموسم $nextSeasonNum وتقييم الموسم الماضي",
                body = "أنهينا الموسم ${state.season} في المركز $myPos (${ranked.first().club} بطل المسابقة).\n" +
                    "جائزة نهاية الموسم: +$prize مليون.\n" +
                    "الهدف الجديد للموسم $nextSeasonNum محدد في الصفحة الرئيسية.",
                category = InboxCategory.BOARD,
                day = 1,
                season = nextSeasonNum,
                isRead = false,
                isUrgent = true,
                requiresAction = true,
                actions = listOf(
                    InboxAction("ack_board", "متقبل التحدي", isPrimary = true),
                    InboxAction("ask_patience", "نطلب دعم الجماهير"),
                ),
            ),
            InboxMessage(
                id = UUID.randomUUID().toString(),
                sender = "رئيس الأكاديمية",
                title = "دفعة ناشئين جديدة — موسم $nextSeasonNum",
                body = "انضم ${freshIntake.size} مواهب شابة جديدة لأكاديمية النادي (مستوى ${state.academyLevel}/5).\n" +
                    (if (topGem != null) "أبرز موهبة: ${topGem.player.name} (${topGem.player.posCode} • إمكانية ${topGem.player.potential} • تقييم ${topGem.scoutGrade})." else ""),
                category = InboxCategory.SQUAD,
                day = 1,
                season = nextSeasonNum,
                isRead = false,
                isUrgent = false,
            ),
        ) + state.inbox

        val nextClubMgmt = ClubManagementEngine.onSeasonTransition(state, myPos, random)
        val prevTier = currentTier
        val nextTier = compTransition.nextCompetitions.leagueTier
        val wasRelegated = nextTier > prevTier
        val wasPromoted = nextTier < prevTier
        val wonLeague = myPos == 1

        val oldLeagueName = state.leagueName
        val nextSlug = compTransition.nextLeagueSlug.ifBlank { state.leagueSlug }
        val nextLeagueName = compTransition.nextLeagueName.ifBlank { state.leagueName }
        // Remove lump-sum prize from direct money (now paid realistically via EconomyEngine.settleSeasonTransitionEconomy)
        money -= prize
        val preTransitionState = state.copy(
            leagueSlug = nextSlug,
            leagueName = nextLeagueName,
            teams = agedTeams,
            money = money,
            trust = trust,
            season = nextSeasonNum,
            round = 0,
            currentDay = 1,
            nextMatchDay = 4,
            history = listOf(entry) + state.history,
            recentForm = emptyList(),
            lastDeadlineDayAlertRound = -1,
            news = newNews.take(15),
            inbox = seasonInbox.take(40),
            youthSquad = updatedYouthSquad,
            lastYouthIntakeSeason = nextSeasonNum,
            competitions = compTransition.nextCompetitions,
            clubMgmt = nextClubMgmt,
        )
        val (econTransitioned, econSeasonNews) = EconomyEngine.settleSeasonTransitionEconomy(
            state = preTransitionState.copy(season = state.season), // record history for the completed season
            myPos = myPos,
            totalClubs = ranked.size,
            relegated = wasRelegated,
            promoted = wasPromoted,
            trophyWon = wonLeague,
            random = random,
        )
        val tierImpactState = when {
            wasPromoted -> LeaguePyramidEngine.applyPromotionImpact(econTransitioned, prevTier, nextTier, oldLeagueName, nextLeagueName)
            wasRelegated -> LeaguePyramidEngine.applyRelegationWishes(econTransitioned, prevTier, nextTier, oldLeagueName, nextLeagueName)
            else -> econTransitioned
        }
        val (pyramidTransitioned, pyramidSeasonNews) = LeaguePyramidEngine.onSeasonTransition(
            state = tierImpactState,
            completedSeason = state.season,
            random = random,
        )
        val (livingTransitioned, livingSeasonNews) = LivingWorldEngine.onSeasonTransition(
            state = pyramidTransitioned.copy(season = state.season),
            rankedIds = ranked.map { it.id },
            random = random,
        )
        val (instSettled, instNews) = TransferEngine.processSeasonInstallments(
            assignObjective(livingTransitioned.copy(season = nextSeasonNum))
        )
        val (activated, actNews) = TransferEngine.activatePendingTransfersIfWindowOpen(instSettled)
        val dressingSeason = DressingRoomEngine.onSeasonTransition(activated, myPos, random)
        val medicalSeason = MedicalCentreEngine.onSeasonTransition(dressingSeason)
        val awardsSource = StatsAwardsEngine.onSeasonTransition(state, myPos, random)
        val ceremonyInboxItem = awardsSource.inbox.firstOrNull { it.id == "world_awards_s${state.season}" }
        val finalSeasonState = medicalSeason.copy(
            statsAwards = awardsSource.statsAwards,
            seasonCalendar = null,
            inbox = (listOfNotNull(ceremonyInboxItem) + medicalSeason.inbox).take(40),
            news = (pyramidSeasonNews + livingSeasonNews + actNews + instNews + econSeasonNews + medicalSeason.news).take(18),
        ).let { SeasonCalendarEngine.ensureCalendar(it) }
        return ClubManagementEngine.refreshObjectives(finalSeasonState)
    }

    fun ensureInitialInbox(state: GameState): GameState {
        if (state.inbox.isNotEmpty()) return state
        val club = state.myTeam.club
        val welcome = listOf(
            InboxMessage(
                id = "welcome_board_${state.season}_${state.myTeam.id}",
                sender = "مجلس الإدارة",
                title = "أهلاً بيك في $club — خطة الموسم",
                body = "مجلس الإدارة بيرحب بيك مديراً فنياً لنادي $club في ${state.leagueName}.\n" +
                    "الهدف المطلوب منك هذا الموسم: إنهاء المسابقة ضمن أول ${state.seasonObjective}.\n" +
                    "هل توافق على تعهد واضح أمام الإدارة؟",
                category = InboxCategory.BOARD,
                day = state.currentDay,
                season = state.season,
                isRead = false,
                isUrgent = true,
                requiresAction = true,
                actions = listOf(
                    InboxAction("ack_board", "أوافق على الهدف", isPrimary = true),
                    InboxAction("ask_patience", "أطلب وقت للبناء"),
                ),
            ),
            InboxMessage(
                id = "welcome_staff_${state.season}_${state.myTeam.id}",
                sender = "مساعد المدرب",
                title = "تقرير الجاهزية والتكتيك الأولي",
                body = "الفريق جاهز للموسم ${state.season}. استخدم زرار \"استمرار\" للتقدم بالأيام نحو المباراة القادمة، " +
                    "وسيتوقف النظام تلقائياً عند أي قرار مهم أو يوم مباراة.",
                category = InboxCategory.SQUAD,
                day = state.currentDay,
                season = state.season,
                isRead = false,
            ),
        )
        return state.copy(inbox = welcome)
    }

    /**
     * Smart "Continue" button logic: advances one day toward the next match,
     * boosts tiny squad recovery, and stops early if an important inbox decision
     * or match day arrives.
     */
    fun advanceDay(state: GameState, random: Random = Random.Default): Pair<GameState, String> {
        // Block Continue if there is already an unresolved urgent decision
        if (state.pendingActionInboxCount > 0) {
            return state to "عندك رسالة مهمة في البريد محتاجة قرار الأول"
        }
        if (state.isSeasonFinished) {
            return state to "الموسم انتهى — ابدأ الموسم الجديد"
        }
        if (state.isMatchDay) {
            return state to "يوم المباراة!"
        }

        val nextDay = state.currentDay + 1
        // Daily condition recovery, accumulated fatigue decay & match sharpness update
        val refreshedPlayers = state.myTeam.players.map { p ->
            if (p.outMatches == 0) FitnessFatigueEngine.applyDailyRecovery(p, isMatchDay = false, coachBonus = 1f) else p
        }
        val updatedTeams = state.teams.toMutableList().apply {
            this[state.myClubIndex] = state.myTeam.copy(players = refreshedPlayers)
        }
        val nextInbox = state.inbox.toMutableList()
        var stopReason = if (nextDay >= state.nextMatchDay) "يوم المباراة!" else "اليوم $nextDay"

        // Occasionally fire a realistic important event between matches
        if (nextDay < state.nextMatchDay && random.nextDouble() < 0.32) {
            val pickedPlayer = state.myTeam.players.getOrNull(random.nextInt(state.myTeam.players.size))
            if (pickedPlayer != null && random.nextBoolean()) {
                nextInbox.add(
                    0,
                    InboxMessage(
                        id = UUID.randomUUID().toString(),
                        sender = "غرفة الملابس",
                        title = "${shortName(pickedPlayer.name)} يطلب جلسة خاصة",
                        body = "اللاعب ${pickedPlayer.name} عبّر عن رغبته في حديث تحفيزي قبل الجولة القادمة لتحسين تركيزه ومستواه.",
                        category = InboxCategory.SQUAD,
                        day = nextDay,
                        season = state.season,
                        isRead = false,
                        isUrgent = true,
                        requiresAction = true,
                        targetPlayerName = pickedPlayer.name,
                        actions = listOf(
                            InboxAction("praise_player", "ادعمه وشجعه", isPrimary = true),
                            InboxAction("warn_player", "اطلب التزام أكثر"),
                        ),
                    )
                )
                stopReason = "قرار مهم في البريد: ${shortName(pickedPlayer.name)}"
            } else {
                nextInbox.add(
                    0,
                    InboxMessage(
                        id = UUID.randomUUID().toString(),
                        sender = "مدير الكرة",
                        title = "طلب معسكر تدريبي مصغّر",
                        body = "الطاقم الفني يقترح حصة تدريبية إضافية لرفع معنويات الفريق قبل المباراة (التكلفة: 1 مليون).",
                        category = InboxCategory.BOARD,
                        day = nextDay,
                        season = state.season,
                        isRead = false,
                        isUrgent = true,
                        requiresAction = true,
                        actions = listOf(
                            InboxAction("approve_camp", "موافق (-1 م)", isPrimary = true),
                            InboxAction("reject_camp", "اكتفِ بالتدريب العادي"),
                        ),
                    )
                )
                stopReason = "قرار مهم في البريد: معسكر تدريبي"
            }
        }

        // Gentle daily youth training progress
        val dailyYouth = state.youthSquad.map { yp ->
            val maxPot = max(yp.player.potential, yp.player.rating)
            if (yp.player.rating >= maxPot) yp
            else {
                val baseGain = 2 + state.academyLevel + if (focusMatchesGroup(state.youthFocus, yp.player.group)) 3 else 0
                val nextProg = yp.trainingProgress + baseGain
                if (nextProg >= 100 && yp.player.rating < maxPot) {
                    val upgraded = yp.player.rating + 1
                    yp.copy(
                        player = yp.player.copy(
                            rating = upgraded,
                            attributes = yp.player.attributes.mapValues { (_, v) -> (v + 1).coerceAtMost(99) },
                        ),
                        trainingProgress = nextProg - 100,
                    )
                } else {
                    yp.copy(trainingProgress = nextProg.coerceAtMost(99))
                }
            }
        }

        val baseUpdated = state.copy(
            teams = updatedTeams,
            currentDay = nextDay,
            inbox = nextInbox.take(40),
            youthSquad = dailyYouth,
        )
        val (scoutUpdated, scoutNews) = TransferEngine.progressScoutingOnDay(baseUpdated)
        val (aiUpdated, aiNews) = TransferEngine.processDailyAiTransfers(scoutUpdated, random)
        val (pendingUpdated, pendingNews) = TransferEngine.activatePendingTransfersIfWindowOpen(aiUpdated)
        val (delegatedState, delNote) = AssistantAndPlanEngine.applyDelegation(pendingUpdated, nextDay, random)
        val updatedState = delegatedState.copy(
            news = ((if (delNote.isNotBlank()) listOf("🤝 $delNote") else emptyList()) + pendingNews + aiNews + scoutNews + delegatedState.news).take(18)
        )
        if (stopReason.startsWith("اليوم ") && delNote.isNotBlank()) {
            stopReason = delNote
        } else if (stopReason.startsWith("اليوم ") && scoutNews.isNotEmpty()) {
            stopReason = scoutNews.first()
        }
        return updatedState to stopReason
    }

    fun resolveInboxAction(state: GameState, messageId: String, actionId: String): Pair<GameState, String> {
        val msg = state.inbox.firstOrNull { it.id == messageId } ?: return state to ""
        if (msg.resolvedLabel.isNotEmpty()) return state to ""

        var trust = state.trust
        var morale = state.morale
        var money = state.money
        var teams = state.teams
        var label = "تم التنفيذ"
        var feedback = "تم تسجيل قرارك بنجاح"

        when (actionId) {
            "ack_board" -> {
                trust = min(100, trust + 4)
                label = "تم قبول الهدف (+4 ثقة)"
                feedback = "الإدارة سعيدة بالتزامك (+4 ثقة)"
            }
            "ask_patience" -> {
                trust = max(10, trust - 2)
                morale = min(100, morale + 5)
                label = "تم طلب دعم (+5 معنويات)"
                feedback = "اللاعبين ارتاحوا لتصريحاتك الهادئة (+5 معنويات)"
            }
            "approve_camp" -> {
                if (money >= 1) {
                    money -= 1
                    morale = min(100, morale + 8)
                    val boosted = state.myTeam.players.map {
                        if (it.outMatches == 0) it.copy(fitness = min(100, it.fitness + 6)) else it
                    }
                    teams = state.teams.toMutableList().apply {
                        this[state.myClubIndex] = state.myTeam.copy(players = boosted)
                    }
                    label = "تم تنظيم المعسكر (-1 م)"
                    feedback = "المعسكر رفع المعنويات واللياقة (+8 معنويات)"
                } else {
                    label = "رفض لنقص الميزانية"
                    feedback = "الميزانية لا تكفي حالياً (محتاج 1 مليون)"
                }
            }
            "reject_camp" -> {
                label = "تم رفض المعسكر"
                feedback = "وفرت الميزانية واستمر الفريق في التدريب العادي"
            }
            "praise_player" -> {
                morale = min(100, morale + 3)
                if (msg.targetPlayerName.isNotBlank()) {
                    val updatedPlayers = state.myTeam.players.map {
                        if (it.name == msg.targetPlayerName) it.copy(form = (it.form + 0.4f).coerceAtMost(9.5f)) else it
                    }
                    teams = state.teams.toMutableList().apply {
                        this[state.myClubIndex] = state.myTeam.copy(players = updatedPlayers)
                    }
                }
                label = "تم دعم اللاعب"
                feedback = "دعمت ${shortName(msg.targetPlayerName)} وارتفعت فورمته"
            }
            "warn_player" -> {
                if (msg.targetPlayerName.isNotBlank()) {
                    val updatedPlayers = state.myTeam.players.map {
                        if (it.name == msg.targetPlayerName) it.copy(form = (it.form - 0.1f).coerceAtLeast(4.5f)) else it
                    }
                    teams = state.teams.toMutableList().apply {
                        this[state.myClubIndex] = state.myTeam.copy(players = updatedPlayers)
                    }
                }
                label = "تم توجيه تنبيه"
                feedback = "وجّهت رسالة حازمة للاعب بالتركيز أكثر"
            }
        }

        val updatedInbox = state.inbox.map {
            if (it.id == messageId) it.copy(isRead = true, resolvedLabel = label) else it
        }
        return state.copy(
            teams = teams,
            trust = trust,
            morale = morale,
            money = money,
            inbox = updatedInbox,
        ) to feedback
    }

    // ---- Phase 2 FM: Live In-Match Substitutions, Live Mentality & Press Conference ----

    fun makeLiveSub(
        state: GameState,
        session: LiveMatchSession,
        outStarterIndex: Int,
        inBenchIndex: Int,
    ): Pair<GameState, LiveMatchSession> {
        val outId = state.myTeam.players.getOrNull(outStarterIndex)?.id ?: return state to session
        val inId = state.myTeam.players.getOrNull(inBenchIndex)?.id ?: return state to session
        return MatchSimulationEngine.executeLiveSubstitution(state, session, outId, inId)
    }

    fun applyLiveMentality(
        state: GameState,
        session: LiveMatchSession,
        mentalityIndex: Int,
    ): Pair<GameState, LiveMatchSession> {
        return MatchSimulationEngine.applyLiveTacticChange(
            state = state,
            session = session,
            mentalityIndex = mentalityIndex,
        )
    }

    private fun generatePressQuestions(
        won: Boolean,
        draw: Boolean,
        opponentName: String,
        motmName: String,
        myScored: Int,
        myAgainst: Int,
    ): List<PressQuestion> {
        val q1 = when {
            won -> PressQuestion(
                id = "pq_res",
                journalist = "محرر الكرة المصرية",
                question = "مبروك الفوز $myScored-$myAgainst أمام $opponentName! هل ده أداء البطل؟",
                answers = listOf(
                    PressAnswer("humble", "اللاعيبة يستاهلوا كل التقدير", "تصريح متوازن رفع الروح داخل غرفة الملابس (+3 معنويات)", moraleDelta = 3, trustDelta = 1),
                    PressAnswer("confident", "إحنا قادمون لحصد البطولة!", "الجماهير اشتعلت والإدارة تترقب (+4 معنويات، +2 ثقة)", moraleDelta = 4, trustDelta = 2),
                    PressAnswer("strict", "لسه عندنا أخطاء لازم تتصلح", "الإدارة أحبّت انضباطك (+3 ثقة، -1 معنويات)", moraleDelta = -1, trustDelta = 3),
                ),
            )
            draw -> PressQuestion(
                id = "pq_res",
                journalist = "مراسل الملعب",
                question = "تعادل $myScored-$myAgainst أمام $opponentName — هل شايفها نقطة عادلة؟",
                answers = listOf(
                    PressAnswer("calm", "مباراة صعبة والنقطة مهمة", "رد هادئ خفف الضغط (+2 معنويات)", moraleDelta = 2, trustDelta = 0),
                    PressAnswer("ambitious", "كنا نستحق الفوز وضيعنا فرص", "حماس واضح للتعويض الجولة القادمة (+1 معنويات، +1 ثقة)", moraleDelta = 1, trustDelta = 1),
                    PressAnswer("honest", "أداءنا ما كانش على المستوى", "صراحة قاسية لكنها حفّزت الإدارة (+2 ثقة، -2 معنويات)", moraleDelta = -2, trustDelta = 2),
                ),
            )
            else -> PressQuestion(
                id = "pq_res",
                journalist = "رئيس القسم الرياضي",
                question = "خسارة صعبة $myScored-$myAgainst من $opponentName — هتتعامل معاها إزاي؟",
                answers = listOf(
                    PressAnswer("shield", "أتحمّل المسؤولية كاملة عن النتيجة", "اللاعيبة احترموا دفاعك عنهم (+3 معنويات، -1 ثقة)", moraleDelta = 3, trustDelta = -1),
                    PressAnswer("focus", "هنصلح الأخطاء فوراً في التدريب", "الإدارة تقدّر الهدوء والعمل (+2 ثقة)", moraleDelta = 0, trustDelta = 2),
                    PressAnswer("fire", "بعض اللاعيبة ما أدّوش المطلوب", "غرفة الملابس توترت قليلاً (-3 معنويات، +1 ثقة)", moraleDelta = -3, trustDelta = 1),
                ),
            )
        }
        val q2 = PressQuestion(
            id = "pq_star",
            journalist = "محلل التكتيك",
            question = "إيه رأيك في أداء $motmName والتغييرات التكتيكية النهارده؟",
            answers = listOf(
                PressAnswer("praise_star", "كان نجم اللقاء ويستحق الإشادة", "إشادة رفعت ثقة نجوم الفريق (+2 معنويات)", moraleDelta = 2, trustDelta = 0),
                PressAnswer("team_effort", "السر دايماً في اللعب الجماعي", "توازن ممتاز بين النجوم والبدلاء (+1 معنويات، +1 ثقة)", moraleDelta = 1, trustDelta = 1),
                PressAnswer("tactical", "الخطة والالتزام هم سبب الفارق", "إدارة النادي راضية عن رؤيتك (+2 ثقة)", moraleDelta = 0, trustDelta = 2),
            ),
        )
        return listOf(q1, q2)
    }

    fun answerPressQuestion(
        state: GameState,
        session: LiveMatchSession,
        questionId: String,
        answerId: String,
    ): Pair<GameState, LiveMatchSession> {
        val question = session.pressQuestions.firstOrNull { it.id == questionId } ?: return state to session
        if (question.chosenAnswerId.isNotEmpty()) return state to session
        val answer = question.answers.firstOrNull { it.id == answerId } ?: return state to session

        val updatedQuestions = session.pressQuestions.map {
            if (it.id == questionId) it.copy(chosenAnswerId = answerId) else it
        }
        val headline = "🎙️ تصريح المدرب: \"${answer.label}\""
        val updatedState = state.copy(
            morale = (state.morale + answer.moraleDelta).coerceIn(0, 100),
            trust = (state.trust + answer.trustDelta).coerceIn(0, 100),
            news = (listOf(headline) + state.news).take(15),
        )
        val updatedSession = session.copy(pressQuestions = updatedQuestions)
        return updatedState to updatedSession
    }

    // ---- Phase 3 FM: Youth Academy, Intake, Promote, Loan & Development ----

    fun academyUpgradeCost(currentLevel: Int): Int = when (currentLevel) {
        1 -> 6
        2 -> 10
        3 -> 16
        4 -> 24
        else -> 0
    }

    private fun focusMatchesGroup(focus: YouthFocus, group: String): Boolean = when (focus) {
        YouthFocus.BALANCED -> false
        YouthFocus.ATTACK -> group == "هجوم"
        YouthFocus.MIDFIELD -> group == "وسط"
        YouthFocus.DEFENSE -> group == "دفاع" || group == "حارس"
        YouthFocus.PHYSICAL -> true
    }

    private fun scoutGradeFor(potential: Int, rating: Int): String = when {
        potential >= 86 -> "A+"
        potential >= 81 -> "A"
        potential >= 76 -> "B+"
        potential >= 71 || rating >= 62 -> "B"
        else -> "C"
    }

    private fun generateYouthProspect(
        group: String,
        forcedPosCode: String,
        season: Int,
        academyLevel: Int,
        leagueSlug: String,
        usedNames: MutableSet<String>,
        random: Random = Random.Default,
    ): YouthPlayer {
        val baseLow = 52 + (academyLevel - 1) * 2
        val baseHigh = 64 + (academyLevel - 1) * 3
        val age = random.nextInt(15, 19)
        val raw = makePlayer(
            group = group,
            low = baseLow,
            high = baseHigh,
            shirtNumber = 0,
            random = random,
            leagueSlug = leagueSlug,
            usedNames = usedNames,
            forcedPosCode = forcedPosCode,
        )
        usedNames.add(raw.name)
        val potFloor = (raw.rating + 11 + academyLevel * 2).coerceAtMost(90)
        val potCeil = (raw.rating + 21 + academyLevel * 3).coerceAtMost(95)
        val isWonderkid = random.nextDouble() < (0.14 + academyLevel * 0.05)
        val potential = if (isWonderkid) random.nextInt(max(85, potFloor), 95) else random.nextInt(potFloor, max(potFloor + 1, potCeil))
        val valueM = (((raw.rating - 40).coerceAtLeast(1).toDouble().pow(1.6) / 14.0) * if (isWonderkid) 1.9 else 1.1)
            .let { (it * 10.0).roundToInt() / 10.0 }
            .coerceIn(0.3, 18.0)
        val prospect = raw.copy(
            age = age,
            contractYears = 3,
            fitness = 100,
            outMatches = 0,
            potential = potential,
            marketValueMillions = valueM,
            minutesPlayed = 0,
            trainingXp = 0,
            attributes = WorldCatalog.generateAttributes(raw.posCode, raw.rating, "${raw.name}-${raw.id}"),
        )
        return YouthPlayer(
            player = prospect,
            trainingProgress = random.nextInt(12, 52),
            youthMatchesPlayed = random.nextInt(0, 6),
            scoutGrade = scoutGradeFor(potential, prospect.rating),
            intakeSeason = season,
        )
    }

    private fun generateYouthIntakeBatch(
        season: Int,
        academyLevel: Int,
        count: Int,
        leagueSlug: String = "egy.1",
        usedNames: MutableSet<String> = mutableSetOf(),
        random: Random = Random.Default,
    ): List<YouthPlayer> {
        val slots = listOf(
            "حارس" to "GK",
            "دفاع" to "CB",
            "دفاع" to "RB",
            "دفاع" to "LB",
            "وسط" to "DM",
            "وسط" to "CM",
            "وسط" to "AM",
            "هجوم" to "RW",
            "هجوم" to "LW",
            "هجوم" to "ST",
            "حارس" to "GK",
            "دفاع" to "CB",
        )
        return (0 until count).map { idx ->
            val (group, posCode) = if (idx < slots.size) slots[idx] else slots.random(random)
            generateYouthProspect(group, posCode, season, academyLevel, leagueSlug, usedNames, random)
        }.sortedByDescending { it.player.potential }
    }

    fun ensureInitialAcademy(state: GameState, random: Random = Random.Default): GameState {
        if (state.youthSquad.isNotEmpty() || state.loanedOut.isNotEmpty() || state.lastYouthIntakeSeason > 0) {
            return repairAcademyIfNeeded(state, random)
        }
        val used = state.myTeam.players.map { it.name }.toMutableSet()
        val initialBatch = generateYouthIntakeBatch(
            season = state.season,
            academyLevel = state.academyLevel,
            count = 12,
            leagueSlug = state.leagueSlug,
            usedNames = used,
            random = random,
        )
        return state.copy(
            youthSquad = initialBatch,
            lastYouthIntakeSeason = state.season,
        )
    }

    /** Repairs legacy youth players that had duplicate names, wrong region, or missing attributes/values. */
    private fun repairAcademyIfNeeded(state: GameState, random: Random = Random.Default): GameState {
        val seen = state.myTeam.players.map { it.name }.toMutableSet()
        var changed = false
        val expectedRegion = RealisticNames.regionForLeague(state.leagueSlug)
        val repaired = state.youthSquad.map { yp ->
            val p = yp.player
            val isDuplicate = p.name in seen
            val needsRegionFix = expectedRegion != RealisticNames.Region.ARAB && p.nationality == "مصر"
            val needsAttrs = p.attributes.isEmpty() || p.marketValueMillions <= 0.0
            if (!isDuplicate && !needsRegionFix && !needsAttrs) {
                seen.add(p.name)
                return@map yp
            }
            changed = true
            val (newName, newNation) = if (isDuplicate || needsRegionFix) {
                RealisticNames.generateNameAndNation(state.leagueSlug, seen, random)
            } else {
                p.name to p.nationality
            }
            seen.add(newName)
            val newVal = if (p.marketValueMillions > 0.0) p.marketValueMillions else {
                (((p.rating - 40).coerceAtLeast(1).toDouble().pow(1.6) / 14.0))
                    .let { (it * 10.0).roundToInt() / 10.0 }
                    .coerceIn(0.3, 15.0)
            }
            yp.copy(
                player = p.copy(
                    name = newName,
                    nationality = newNation,
                    marketValueMillions = newVal,
                    attributes = p.attributes.ifEmpty { WorldCatalog.generateAttributes(p.posCode, p.rating, "$newName-${p.id}") },
                )
            )
        }
        return if (changed) state.copy(youthSquad = repaired) else state
    }

    fun upgradeAcademy(state: GameState): Pair<GameState, String> {
        if (state.academyLevel >= 5) return state to "الأكاديمية وصلت لأعلى مستوى (5/5)"
        val cost = academyUpgradeCost(state.academyLevel)
        if (state.money < cost) return state to "الميزانية مش كفاية (محتاج $cost مليون)"
        val newLevel = state.academyLevel + 1
        val headline = "🏫 تم تطوير أكاديمية الناشئين للمستوى $newLevel/5!"
        val updated = state.copy(
            money = state.money - cost,
            academyLevel = newLevel,
            trust = min(100, state.trust + 4),
            news = (listOf(headline) + state.news).take(15),
        )
        return updated to "الأكاديمية اطورت للمستوى $newLevel/5 (-$cost م)"
    }

    fun setYouthFocus(state: GameState, focus: YouthFocus): GameState {
        return state.copy(youthFocus = focus)
    }

    private fun nextFreeShirtNumber(players: List<Player>): Int {
        val used = players.map { it.shirtNumber }.toSet()
        for (num in 20..99) if (num !in used) return num
        for (num in 1..99) if (num !in used) return num
        return players.size + 1
    }

    fun promoteYouthPlayer(state: GameState, youthPlayerId: String): Pair<GameState, String> {
        val yp = state.youthSquad.firstOrNull { it.player.id == youthPlayerId } ?: return state to "اللاعب غير موجود"
        if (state.myTeam.players.size >= 40) return state to "قايمة الفريق الأول ممتلئة (40 لاعب)"
        val shirt = nextFreeShirtNumber(state.myTeam.players)
        val promoted = yp.player.copy(
            shirtNumber = shirt,
            contractYears = 3,
            fitness = 100,
            outMatches = 0,
            satOutCount = 0,
        )
        val updatedTeams = state.teams.toMutableList().apply {
            this[state.myClubIndex] = state.myTeam.copy(players = state.myTeam.players + promoted)
        }
        val headline = "🌟 تم تصعيد الناشئ ${promoted.name} (${promoted.posCode} • ${promoted.rating}) للفريق الأول"
        val updated = state.copy(
            teams = updatedTeams,
            youthSquad = state.youthSquad.filterNot { it.player.id == youthPlayerId },
            morale = min(100, state.morale + 2),
            news = (listOf(headline) + state.news).take(15),
        )
        return updated to "تم تصعيد ${shortName(promoted.name)} للفريق الأول (#$shirt)"
    }

    fun releaseYouthPlayer(state: GameState, youthPlayerId: String): Pair<GameState, String> {
        val yp = state.youthSquad.firstOrNull { it.player.id == youthPlayerId } ?: return state to "اللاعب غير موجود"
        val updated = state.copy(
            youthSquad = state.youthSquad.filterNot { it.player.id == youthPlayerId },
        )
        return updated to "تم تسريح ${shortName(yp.player.name)} من الأكاديمية"
    }

    private fun pickLoanPartnerClub(state: GameState, random: Random = Random.Default): String {
        val others = state.teams.filter { it.id != state.myTeam.id }.map { it.club }
        val fallback = listOf("نادي الساحل", "شباب التحدي", "نادي المستقبل", "اتحاد الجنوب", "نادي النخبة")
        return if (others.isNotEmpty()) others.random(random) else fallback.random(random)
    }

    fun loanOutYouthPlayer(
        state: GameState,
        youthPlayerId: String,
        matchesLength: Int = 6,
        random: Random = Random.Default,
    ): Pair<GameState, String> {
        val yp = state.youthSquad.firstOrNull { it.player.id == youthPlayerId } ?: return state to "اللاعب غير موجود"
        val destClub = pickLoanPartnerClub(state, random)
        val fee = if (yp.player.potential >= 82) 2 else 1
        val loan = LoanedPlayer(
            player = yp.player,
            destinationClub = destClub,
            matchesRemaining = matchesLength,
            totalMatches = matchesLength,
            feeReceived = fee,
            fromYouth = true,
            startingRating = yp.player.rating,
        )
        val headline = "🔁 إعارة الناشئ ${shortName(yp.player.name)} إلى $destClub ($matchesLength ماتشات • +$fee م)"
        val updated = state.copy(
            youthSquad = state.youthSquad.filterNot { it.player.id == youthPlayerId },
            loanedOut = listOf(loan) + state.loanedOut,
            money = state.money + fee,
            news = (listOf(headline) + state.news).take(15),
        )
        return updated to "تمت إعارة ${shortName(yp.player.name)} لـ $destClub (+$fee م)"
    }

    fun loanOutSeniorPlayer(
        state: GameState,
        playerIndex: Int,
        matchesLength: Int = 8,
        random: Random = Random.Default,
    ): Pair<GameState, String> {
        val players = state.myTeam.players
        if (playerIndex !in players.indices) return state to "اللاعب غير موجود"
        if (players.size <= 15) return state to "لا يمكن الإعارة — الفريق محتاج 15 لاعب على الأقل"
        val p = players[playerIndex]
        if (p.age > 24) return state to "الإعارة متاحة للاعبين الشباب (24 سنة فأقل)"
        val destClub = pickLoanPartnerClub(state, random)
        val fee = max(1, (playerPrice(p) * 0.15).roundToInt().coerceAtMost(4))
        val loan = LoanedPlayer(
            player = p,
            destinationClub = destClub,
            matchesRemaining = matchesLength,
            totalMatches = matchesLength,
            feeReceived = fee,
            fromYouth = false,
            startingRating = p.rating,
        )
        val updatedPlayers = players.toMutableList().apply { removeAt(playerIndex) }
        val updatedTeams = state.teams.toMutableList().apply {
            this[state.myClubIndex] = state.myTeam.copy(players = updatedPlayers)
        }
        val headline = "🔁 إعارة ${shortName(p.name)} إلى $destClub لمدة $matchesLength ماتشات (+$fee م)"
        val updated = state.copy(
            teams = updatedTeams,
            loanedOut = listOf(loan) + state.loanedOut,
            money = state.money + fee,
            news = (listOf(headline) + state.news).take(15),
        )
        return updated to "تمت إعارة ${shortName(p.name)} لـ $destClub (+$fee م)"
    }

    fun recallLoanedPlayer(state: GameState, playerId: String): Pair<GameState, String> {
        val loan = state.loanedOut.firstOrNull { it.player.id == playerId } ?: return state to "اللاعب غير موجود"
        val rest = state.loanedOut.filterNot { it.player.id == playerId }
        return if (loan.fromYouth) {
            val yp = YouthPlayer(
                player = loan.player,
                trainingProgress = 0,
                youthMatchesPlayed = 0,
                scoutGrade = scoutGradeFor(loan.player.potential, loan.player.rating),
                intakeSeason = state.season,
            )
            state.copy(
                loanedOut = rest,
                youthSquad = listOf(yp) + state.youthSquad,
            ) to "رجع ${shortName(loan.player.name)} للأكاديمية من الإعارة"
        } else {
            val updatedTeams = state.teams.toMutableList().apply {
                this[state.myClubIndex] = state.myTeam.copy(players = state.myTeam.players + loan.player)
            }
            state.copy(
                teams = updatedTeams,
                loanedOut = rest,
            ) to "رجع ${shortName(loan.player.name)} للفريق الأول من الإعارة"
        }
    }

    private data class YouthTickResult(
        val squad: List<YouthPlayer>,
        val news: List<String>,
        val inbox: List<InboxMessage>,
    )

    private fun progressYouthSquadOnMatchday(state: GameState, random: Random): YouthTickResult {
        val newsOut = mutableListOf<String>()
        val inboxOut = mutableListOf<InboxMessage>()
        val updated = state.youthSquad.map { yp ->
            val maxPot = max(yp.player.potential, yp.player.rating)
            val playedMinutes = if (random.nextDouble() < 0.78) random.nextInt(45, 91) else 20
            val matchXp = (playedMinutes / 7) + state.academyLevel * 3 + if (focusMatchesGroup(state.youthFocus, yp.player.group)) 8 else 0
            val newMinutes = yp.player.minutesPlayed + playedMinutes
            val newYouthMatches = yp.youthMatchesPlayed + if (playedMinutes >= 45) 1 else 0
            var newProg = yp.trainingProgress + matchXp
            var newRating = yp.player.rating
            var newAttrs = yp.player.attributes
            if (newProg >= 100 && newRating < maxPot) {
                newRating += 1
                newProg -= 100
                newAttrs = newAttrs.mapValues { (_, v) -> (v + 1).coerceAtMost(99) }
                if (newRating >= 65 || yp.scoutGrade == "A+") {
                    newsOut.add("📈 ناشئ يتألق: ${shortName(yp.player.name)} ارتفع لقوة $newRating")
                }
                if (newRating >= 68 && yp.player.rating < 68) {
                    inboxOut.add(
                        InboxMessage(
                            id = UUID.randomUUID().toString(),
                            sender = "رئيس الأكاديمية",
                            title = "${shortName(yp.player.name)} جاهز للفريق الأول!",
                            body = "الموهبة ${yp.player.name} (${yp.player.posCode}) وصل لقوة $newRating مع إمكانية ${yp.player.potential}. فكّر في تصعيده للفريق الأول!",
                            category = InboxCategory.SQUAD,
                            day = state.currentDay + 1,
                            season = state.season,
                            isRead = false,
                        )
                    )
                }
            }
            yp.copy(
                player = yp.player.copy(
                    rating = newRating,
                    minutesPlayed = newMinutes,
                    attributes = newAttrs,
                ),
                trainingProgress = newProg.coerceAtMost(99),
                youthMatchesPlayed = newYouthMatches,
                scoutGrade = scoutGradeFor(yp.player.potential, newRating),
            )
        }
        return YouthTickResult(updated, newsOut, inboxOut)
    }

    private data class LoanTickResult(
        val active: List<LoanedPlayer>,
        val returnedYouth: List<YouthPlayer>,
        val returnedSenior: List<Player>,
        val news: List<String>,
        val inbox: List<InboxMessage>,
    )

    private fun progressLoansOnMatchday(state: GameState, random: Random): LoanTickResult {
        val active = mutableListOf<LoanedPlayer>()
        val retYouth = mutableListOf<YouthPlayer>()
        val retSenior = mutableListOf<Player>()
        val newsOut = mutableListOf<String>()
        val inboxOut = mutableListOf<InboxMessage>()

        for (loan in state.loanedOut) {
            val maxPot = max(loan.player.potential, loan.player.rating)
            val newMin = loan.player.minutesPlayed + random.nextInt(65, 91)
            val xpGain = 32 + state.academyLevel * 3
            var newXp = loan.player.trainingXp + xpGain
            var newRating = loan.player.rating
            var newAttrs = loan.player.attributes
            if (newXp >= 100 && newRating < maxPot) {
                newRating += 1
                newXp -= 100
                newAttrs = newAttrs.mapValues { (_, v) -> (v + 1).coerceAtMost(99) }
            }
            val updatedPlayer = loan.player.copy(
                rating = newRating,
                minutesPlayed = newMin,
                trainingXp = newXp.coerceAtMost(99),
                attributes = newAttrs,
            )
            val playedNow = random.nextInt(65, 91)
            val updatedLoanWithReport = LoanAndRegistrationEngine.advanceLoanWatchReport(
                loan = loan,
                updatedPlayer = updatedPlayer,
                minutesPlayedNow = playedNow,
                random = random,
            )
            val rem = loan.matchesRemaining - 1
            if (rem <= 0) {
                val gain = newRating - loan.startingRating
                val gainTxt = if (gain > 0) "تطور +$gain في القوة" else "اكتسب خبرة مباريات"
                newsOut.add("🔙 عودة ${shortName(updatedPlayer.name)} من الإعارة ($gainTxt)")
                inboxOut.add(
                    InboxMessage(
                        id = UUID.randomUUID().toString(),
                        sender = "مدير الإعارات",
                        title = "عودة ${shortName(updatedPlayer.name)} من ${loan.destinationClub}",
                        body = "أنهى ${updatedPlayer.name} فترة إعارته بنجاح ($gainTxt — قوته الآن $newRating • تقييم ${String.format("%.1f", updatedLoanWithReport.avgRating)}).",
                        category = InboxCategory.SQUAD,
                        day = state.currentDay + 1,
                        season = state.season,
                        isRead = false,
                    )
                )
                if (loan.fromYouth) {
                    retYouth.add(
                        YouthPlayer(
                            player = updatedPlayer,
                            trainingProgress = newXp.coerceAtMost(99),
                            youthMatchesPlayed = loan.totalMatches,
                            scoutGrade = scoutGradeFor(updatedPlayer.potential, newRating),
                            intakeSeason = state.season,
                        )
                    )
                } else {
                    retSenior.add(updatedPlayer)
                }
            } else {
                active.add(updatedLoanWithReport.copy(matchesRemaining = rem))
            }
        }
        return LoanTickResult(active, retYouth, retSenior, newsOut, inboxOut)
    }

    // ---- Phase 4 FM: Transfers, Scouts, Negotiations & Sale Offers ----

    fun scoutUpgradeCost(currentLevel: Int): Int = when (currentLevel) {
        1 -> 5
        2 -> 9
        3 -> 15
        4 -> 22
        else -> 0
    }

    fun upgradeScouts(state: GameState): Pair<GameState, String> {
        if (state.scoutLevel >= 5) return state to "قسم الكشافة وصل لأعلى مستوى (5/5)"
        val cost = scoutUpgradeCost(state.scoutLevel)
        if (state.money < cost) return state to "الميزانية مش كفاية (محتاج $cost مليون)"
        val next = state.scoutLevel + 1
        return state.copy(
            money = state.money - cost,
            scoutLevel = next,
            news = (listOf("🔭 تم تطوير شبكة الكشافة للمستوى $next/5!") + state.news).take(15),
        ) to "تم تطوير الكشافة للمستوى $next/5 (-$cost م)"
    }

    fun estimatedWage(player: Player): Float {
        val base = playerPrice(player) * 0.035f
        return ((base.coerceIn(0.1f, 3.5f)) * 10f).roundToInt() / 10f
    }

    fun buildTransferMarket(
        state: GameState,
        searchQuery: String = "",
        groupFilter: String = "الكل",
        onlyShortlist: Boolean = false,
    ): List<MarketListing> {
        val myId = state.myTeam.id
        val q = searchQuery.trim().lowercase()
        val out = mutableListOf<MarketListing>()
        for (team in state.teams) {
            if (team.id == myId) continue
            for (p in team.players) {
                if (onlyShortlist && p.id !in state.shortlistIds) continue
                if (groupFilter != "الكل" && p.group != groupFilter) continue
                if (q.isNotEmpty()) {
                    val match = p.name.lowercase().contains(q) ||
                        p.posCode.lowercase().contains(q) ||
                        team.club.lowercase().contains(q) ||
                        p.nationality.lowercase().contains(q)
                    if (!match) continue
                }
                val isScouted = p.id in state.scoutedPlayerIds || state.scoutLevel >= 5
                val asking = max(1, (playerPrice(p) * (1.0 + (p.contractYears - 2) * 0.08)).roundToInt())
                val report = if (isScouted) {
                    "إمكانية مؤكدة ${p.potential} • السمة: ${p.trait.ifBlank { "متوازن" }} • السعر العادل ~${(asking * 0.92).roundToInt()}م"
                } else {
                    val low = (p.rating - 1).coerceAtLeast(50)
                    val high = (p.potential + 3).coerceAtMost(95)
                    "غير مُستكشف بالكامل — الإمكانية المتوقعة ($low-$high). أرسل كشاف لتأكيد التقرير."
                }
                out.add(
                    MarketListing(
                        player = p,
                        sellerClubId = team.id,
                        sellerClubName = team.club,
                        sellerLogoUrl = team.logoUrl,
                        askingPrice = asking,
                        estimatedWage = estimatedWage(p),
                        isScouted = isScouted,
                        scoutReport = report,
                    )
                )
            }
        }
        return out.sortedByDescending { it.player.rating }
    }

    fun scoutPlayer(state: GameState, playerId: String): Pair<GameState, String> {
        if (playerId in state.scoutedPlayerIds) return state to "اللاعب مستكشف بالفعل"
        val cost = if (state.scoutLevel >= 4) 0 else 1
        if (state.money < cost) return state to "الميزانية مش كفاية لإرسال كشاف (محتاج 1م)"
        return state.copy(
            money = state.money - cost,
            scoutedPlayerIds = state.scoutedPlayerIds + playerId,
        ) to if (cost == 0) "تم استكشاف اللاعب مجاناً!" else "تم إرسال كشاف وإعداد التقرير (-1م)"
    }

    fun toggleShortlist(state: GameState, playerId: String): Pair<GameState, String> {
        val next = state.shortlistIds.toMutableSet()
        val added = if (playerId in next) {
            next.remove(playerId)
            false
        } else {
            next.add(playerId)
            true
        }
        return state.copy(shortlistIds = next) to (if (added) "أُضيف للقائمة المختصرة ⭐" else "أُزيل من القائمة المختصرة")
    }

    fun negotiateTransfer(
        state: GameState,
        sellerClubId: Int,
        playerId: String,
        offerFee: Int,
        offerWage: Float,
        offerYears: Int,
    ): Pair<GameState, NegotiationResult> {
        if (!state.isTransferWindowOpen) {
            return state to NegotiationResult(
                success = false,
                title = "فترة القيد مغلقة",
                clubFeedback = "لا يمكن إتمام صفقات الآن. انتظر فترة القيد القادمة.",
                playerFeedback = "يمكنك إضافة اللاعب للقائمة المختصرة وإرسال كشاف حالياً.",
            )
        }
        if (state.myTeam.players.size >= 30) {
            return state to NegotiationResult(
                success = false,
                title = "القائمة ممتلئة",
                clubFeedback = "لديك 30 لاعباً بالفعل في الفريق الأول.",
                playerFeedback = "بع أو أعِر لاعباً أولاً لإتاحة مكان في القائمة.",
            )
        }
        if (offerFee > state.money) {
            return state to NegotiationResult(
                success = false,
                title = "الميزانية غير كافية",
                clubFeedback = "العرض المقدم ($offerFee م) يتجاوز ميزانيتك الحالية (${state.money} م).",
                playerFeedback = "قلّل العرض أو بع لاعباً لتوفير السيولة.",
            )
        }
        val seller = state.teams.firstOrNull { it.id == sellerClubId }
            ?: return state to NegotiationResult(false, "خطأ", "النادي غير موجود", "")
        val player = seller.players.firstOrNull { it.id == playerId }
            ?: return state to NegotiationResult(false, "خطأ", "اللاعب غير متاح", "")
        if (seller.players.size <= 12) {
            return state to NegotiationResult(
                success = false,
                title = "النادي يرفض البيع",
                clubFeedback = "${seller.club} يرفض التفريط في اللاعب بسبب نقص العدد لديهم.",
                playerFeedback = "اللاعب مستمر مع ناديه حالياً.",
            )
        }

        val asking = max(1, (playerPrice(player) * (1.0 + (player.contractYears - 2) * 0.08)).roundToInt())
        val feeRatio = offerFee.toDouble() / asking.toDouble()
        val clubThreshold = (0.92 - state.scoutLevel * 0.025).coerceAtLeast(0.80)
        val clubAccepted = feeRatio >= clubThreshold

        val demandWage = estimatedWage(player)
        val wageOk = offerWage >= demandWage * 0.90f
        val yearsBonus = if (offerYears in 3..4) 0.1f else 0f
        val playerAccepted = offerWage >= (demandWage * (0.92f - yearsBonus)) && offerYears >= 1

        if (!clubAccepted) {
            val minExpected = (asking * clubThreshold).roundToInt().coerceAtLeast(1)
            return state to NegotiationResult(
                success = false,
                title = "رفض من نادي ${seller.club}",
                clubFeedback = "عرضك ($offerFee م) أقل من تقييم النادي. يطلبون ما لا يقل عن $minExpected مليون.",
                playerFeedback = "لم نصل لمرحلة توقيع اللاعب بعد.",
            )
        }
        if (!playerAccepted) {
            return state to NegotiationResult(
                success = false,
                title = "اللاعب رفض الشروط الشخصية",
                clubFeedback = "${seller.club} وافق على عرض الـ $offerFee مليون.",
                playerFeedback = "وكيل ${shortName(player.name)} يطلب مرتباً لا يقل عن ${String.format("%.1f", demandWage)}م ومدة عقد مناسبة.",
            )
        }

        // Complete the transfer!
        val signedPlayer = player.copy(
            shirtNumber = nextFreeShirtNumber(state.myTeam.players),
            contractYears = offerYears.coerceIn(1, 5),
            fitness = 100,
            outMatches = 0,
            satOutCount = 0,
        )
        val updatedTeams = state.teams.map { t ->
            when (t.id) {
                seller.id -> t.copy(players = t.players.filterNot { it.id == player.id })
                state.myTeam.id -> t.copy(players = t.players + signedPlayer)
                else -> t
            }
        }
        val rec = TransferRecord(
            playerName = player.name,
            fromClub = seller.club,
            toClub = state.myTeam.club,
            fee = offerFee,
            wage = offerWage,
            years = offerYears,
            isIncoming = true,
            season = state.season,
            round = state.round + 1,
        )
        val headline = "✍️ صفقة رسمية: ${player.name} ينضم من ${seller.club} مقابل $offerFee م!"
        val nextInbox = listOf(
            InboxMessage(
                id = UUID.randomUUID().toString(),
                sender = "المدير الرياضي",
                title = "تم التعاقد مع ${shortName(player.name)}",
                body = "وقّع ${player.name} (${player.posCode} • قوة ${player.rating}) عقداً لمدة $offerYears سنين بمرتب ${String.format("%.1f", offerWage)}م مقابل صفقة بقيمة $offerFee مليون.",
                category = InboxCategory.SQUAD,
                day = state.currentDay,
                season = state.season,
                isRead = false,
            )
        ) + state.inbox

        val updated = state.copy(
            teams = updatedTeams,
            money = state.money - offerFee,
            morale = min(100, state.morale + 3),
            news = (listOf(headline) + state.news).take(15),
            inbox = nextInbox.take(40),
            transferHistory = (listOf(rec) + state.transferHistory).take(40),
            shortlistIds = state.shortlistIds - player.id,
        )
        return updated to NegotiationResult(
            success = true,
            title = "تمت الصفقة بنجاح! 🎉",
            clubFeedback = "وافق ${seller.club} على انتقال اللاعب مقابل $offerFee مليون.",
            playerFeedback = "وقّع ${shortName(player.name)} عقداً لمدة $offerYears سنين (#${signedPlayer.shirtNumber}).",
        )
    }

    fun generateIncomingOffer(
        state: GameState,
        existing: List<IncomingOffer> = state.incomingOffers,
        random: Random = Random.Default,
    ): IncomingOffer? {
        return TransferEngine.generateRichIncomingOffer(state, existing, random)
    }

    fun ensureSampleOfferIfWindowOpen(state: GameState): GameState {
        if (!state.isTransferWindowOpen || state.incomingOffers.isNotEmpty()) return state
        val offer = generateIncomingOffer(state) ?: return state
        return state.copy(incomingOffers = listOf(offer))
    }

    fun listPlayerForTransfer(state: GameState, playerId: String, askingPriceMillions: Double): Pair<GameState, String> {
        val target = state.myTeam.players.firstOrNull { it.id == playerId } ?: return state to "اللاعب غير موجود"
        val cleanAsk = askingPriceMillions.coerceIn(0.05, 220.0)
        val updatedTeams = state.teams.map { t ->
            if (t.id == state.myTeam.id) {
                t.copy(players = t.players.map { p ->
                    if (p.id == playerId) p.copy(isTransferListed = true, askingPriceMillions = cleanAsk, isUnhappy = p.isUnhappy || p.happiness < 55)
                    else p
                })
            } else t
        }
        val msg = "تم إدراج ${shortName(target.name)} في قائمة الانتقالات بسعر مطلوب ${ValuationEngine.formatEuro(cleanAsk)}"
        val withState = state.copy(teams = updatedTeams, news = (listOf("🏷️ $msg") + state.news).take(18))
        // Immediately check if an interested AI club reacts with a realistic bid when window is open
        val withOffer = if (withState.isTransferWindowOpen && withState.incomingOffers.none { it.playerId == playerId }) {
            val aiOffer = TransferEngine.generateOfferForListedPlayer(withState, playerId, forceLoan = false)
            if (aiOffer != null) withState.copy(incomingOffers = listOf(aiOffer) + withState.incomingOffers)
            else withState
        } else withState
        val extra = if (withOffer.incomingOffers.size > withState.incomingOffers.size) " — وصلك عرض رسمي!" else ""
        return withOffer to (msg + extra)
    }

    fun removePlayerFromTransferList(state: GameState, playerId: String): Pair<GameState, String> {
        val target = state.myTeam.players.firstOrNull { it.id == playerId } ?: return state to "اللاعب غير موجود"
        val updatedTeams = state.teams.map { t ->
            if (t.id == state.myTeam.id) {
                t.copy(players = t.players.map { p ->
                    if (p.id == playerId) p.copy(isTransferListed = false, askingPriceMillions = 0.0) else p
                })
            } else t
        }
        val msg = "تمت إزالة ${shortName(target.name)} من قائمة الانتقالات"
        return state.copy(teams = updatedTeams, news = (listOf("↩️ $msg") + state.news).take(18)) to msg
    }

    fun listPlayerForLoan(
        state: GameState,
        playerId: String,
        durationMatches: Int,
        wageSplitPct: Int,
        buyOption: com.example.data.model.LoanBuyOption,
        buyFeeMillions: Double,
        minPlayingTimePct: Int,
    ): Pair<GameState, String> {
        val target = state.myTeam.players.firstOrNull { it.id == playerId } ?: return state to "اللاعب غير موجود"
        val cleanDur = durationMatches.coerceIn(6, 30)
        val cleanSplit = wageSplitPct.coerceIn(20, 100)
        val cleanBuy = if (buyOption == com.example.data.model.LoanBuyOption.NONE) 0.0 else buyFeeMillions.coerceIn(0.05, 180.0)
        val cleanMin = minPlayingTimePct.coerceIn(20, 90)
        val updatedTeams = state.teams.map { t ->
            if (t.id == state.myTeam.id) {
                t.copy(players = t.players.map { p ->
                    if (p.id == playerId) p.copy(
                        isLoanListed = true,
                        loanDurationMatches = cleanDur,
                        loanWageSplitPct = cleanSplit,
                        loanBuyOption = buyOption,
                        loanBuyFeeMillions = cleanBuy,
                        loanMinPlayingTimePct = cleanMin,
                    ) else p
                })
            } else t
        }
        val optTxt = if (buyOption == com.example.data.model.LoanBuyOption.NONE) "بدون شراء" else "${buyOption.label} ${ValuationEngine.formatEuro(cleanBuy)}"
        val msg = "تم عرض ${shortName(target.name)} للإعارة ($cleanDur ماتش • راتب $cleanSplit% • $optTxt)"
        val withState = state.copy(teams = updatedTeams, news = (listOf("🔁 $msg") + state.news).take(18))
        val withOffer = if (withState.isTransferWindowOpen && withState.incomingOffers.none { it.playerId == playerId }) {
            val aiOffer = TransferEngine.generateOfferForListedPlayer(withState, playerId, forceLoan = true)
            if (aiOffer != null) withState.copy(incomingOffers = listOf(aiOffer) + withState.incomingOffers)
            else withState
        } else withState
        val extra = if (withOffer.incomingOffers.size > withState.incomingOffers.size) " — وصلك عرض إعارة!" else ""
        return withOffer to (msg + extra)
    }

    fun cancelPlayerLoanListing(state: GameState, playerId: String): Pair<GameState, String> {
        val target = state.myTeam.players.firstOrNull { it.id == playerId } ?: return state to "اللاعب غير موجود"
        val updatedTeams = state.teams.map { t ->
            if (t.id == state.myTeam.id) {
                t.copy(players = t.players.map { p ->
                    if (p.id == playerId) p.copy(isLoanListed = false) else p
                })
            } else t
        }
        val msg = "تم إلغاء عرض إعارة ${shortName(target.name)}"
        return state.copy(teams = updatedTeams, news = (listOf("↩️ $msg") + state.news).take(18)) to msg
    }

    fun acceptIncomingOffer(state: GameState, offerId: String): Pair<GameState, String> {
        val offer = state.incomingOffers.firstOrNull { it.id == offerId } ?: return state to "العرض غير موجود"
        if (state.myTeam.players.size <= 14) {
            return state to "لا يمكن البيع/الإعارة — الفريق محتاج 14 لاعب على الأقل"
        }
        val player = state.myTeam.players.firstOrNull { it.id == offer.playerId }
            ?: return state.copy(incomingOffers = state.incomingOffers.filterNot { it.id == offerId }) to "اللاعب لم يعد في الفريق"
        val feeExact = if (offer.offeredFeeMillions > 0.0) offer.offeredFeeMillions else offer.offeredFee.toDouble()
        val feeStr = ValuationEngine.formatEuro(feeExact)
        val newTransferBud = ((ValuationEngine.effectiveTransferBudget(state) + feeExact) * 100.0).roundToInt() / 100.0
        val updatedTeams = state.teams.map { t ->
            if (t.id == state.myTeam.id) t.copy(players = t.players.filterNot { it.id == player.id }) else t
        }
        // Handle outgoing loan offer properly into loanedOut list
        if (offer.dealType == com.example.data.model.DealType.LOAN) {
            val dur = offer.durationMatches.coerceIn(6, 30)
            val loanedEntry = LoanedPlayer(
                player = player.copy(isLoanListed = false),
                destinationClub = offer.buyerClubName,
                matchesRemaining = dur,
                totalMatches = dur,
                feeReceived = offer.offeredFee,
                fromYouth = false,
                startingRating = player.rating,
            )
            val rec = TransferRecord(
                playerName = player.name,
                fromClub = state.myTeam.club,
                toClub = offer.buyerClubName,
                fee = offer.offeredFee,
                wage = player.annualWage,
                years = 1,
                isIncoming = false,
                season = state.season,
                round = state.round + 1,
                dealType = com.example.data.model.DealType.LOAN,
                clausesSummary = "إعارة $dur ماتش • راتب ${offer.loanWageSplitPct}% • مشاركة ${offer.minPlayingTimePct}%",
            )
            val headline = "🔁 إعارة رسمية: ${shortName(player.name)} إلى ${offer.buyerClubName} ($feeStr)"
            return state.copy(
                teams = updatedTeams,
                loanedOut = listOf(loanedEntry) + state.loanedOut,
                money = newTransferBud.roundToInt(),
                transferBudgetMillions = newTransferBud,
                incomingOffers = state.incomingOffers.filterNot { it.id == offerId },
                transferHistory = (listOf(rec) + state.transferHistory).take(80),
                news = (listOf(headline) + state.news).take(18),
            ) to "تمت إعارة ${shortName(player.name)} إلى ${offer.buyerClubName} (+$feeStr)"
        }

        val rec = TransferRecord(
            playerName = player.name,
            fromClub = state.myTeam.club,
            toClub = offer.buyerClubName,
            fee = offer.offeredFee,
            wage = if (player.annualWage > 0f) player.annualWage else estimatedWage(player),
            years = 3,
            isIncoming = false,
            season = state.season,
            round = state.round + 1,
            dealType = offer.dealType,
        )
        val headline = "💰 بيع رسمي: ${shortName(player.name)} إلى ${offer.buyerClubName} (+$feeStr)"
        val isRival = state.teams.any { it.club == offer.buyerClubName && it.id != state.myTeam.id }
        val baseSold = state.copy(
            teams = updatedTeams,
            money = newTransferBud.roundToInt(),
            transferBudgetMillions = newTransferBud,
            incomingOffers = state.incomingOffers.filterNot { it.id == offerId },
            transferHistory = (listOf(rec) + state.transferHistory).take(80),
            news = (listOf(headline) + state.news).take(18),
        )
        val (withReaction, rx) = EconomyEngine.recordTransferImpact(
            state = baseSold,
            player = player,
            feeMillions = max(1, feeExact.roundToInt()),
            fairValue = max(1, playerPriceDouble(player, state.leagueSlug, EconomyEngine.effectiveClubReputation(state)).roundToInt()),
            isIncoming = false,
            counterpartyClub = offer.buyerClubName,
            counterpartyLeague = offer.buyerLeagueName.ifBlank { state.leagueName },
            isRivalDeal = isRival,
            isDeadlineDay = state.isDeadlineDay,
            dealTypeLabel = offer.dealType.label,
        )
        return withReaction to "تم بيع ${shortName(player.name)} (+$feeStr) • الإدارة: ${rx.boardGrade} | الجماهير: ${rx.fanGrade}"
    }

    fun counterIncomingOffer(
        state: GameState,
        offerId: String,
        extraFee: Int = 2,
        customFeeMillions: Double? = null,
        random: Random = Random.Default,
    ): Pair<GameState, String> {
        val offer = state.incomingOffers.firstOrNull { it.id == offerId } ?: return state to "العرض غير موجود"
        val player = state.myTeam.players.firstOrNull { it.id == offer.playerId }
            ?: return state.copy(incomingOffers = state.incomingOffers.filterNot { it.id == offerId }) to "اللاعب غير موجود"
        val currentFee = if (offer.offeredFeeMillions > 0.0) offer.offeredFeeMillions else offer.offeredFee.toDouble()
        val fairValue = playerPriceDouble(player, state.leagueSlug, EconomyEngine.effectiveClubReputation(state))
        val targetDouble = customFeeMillions?.coerceAtLeast(currentFee + 0.05)
            ?: (if (currentFee < 2.0) currentFee * 1.18 else currentFee + extraFee.toDouble())
        val cleanTarget = if (targetDouble < 1.0) (targetDouble * 100.0).roundToInt() / 100.0
        else (targetDouble * 10.0).roundToInt() / 10.0
        val maxWilling = if (offer.dealType == com.example.data.model.DealType.LOAN) {
            fairValue * 0.25
        } else {
            fairValue * (if (player.isTransferListed) 1.15 else 1.28)
        }
        return if (cleanTarget <= maxOf(maxWilling, currentFee * 1.08) || random.nextDouble() < 0.35) {
            val updatedOffers = state.incomingOffers.map {
                if (it.id == offerId) it.copy(offeredFee = max(1, cleanTarget.roundToInt()), offeredFeeMillions = cleanTarget) else it
            }
            state.copy(incomingOffers = updatedOffers) to "وافق ${offer.buyerClubName} على رفع العرض إلى ${ValuationEngine.formatEuro(cleanTarget)}!"
        } else {
            state.copy(incomingOffers = state.incomingOffers.filterNot { it.id == offerId }) to "رفض ${offer.buyerClubName} طلب الزيادة وسحب العرض."
        }
    }

    fun rejectIncomingOffer(state: GameState, offerId: String): Pair<GameState, String> {
        val offer = state.incomingOffers.firstOrNull { it.id == offerId } ?: return state to ""
        return state.copy(
            incomingOffers = state.incomingOffers.filterNot { it.id == offerId }
        ) to "تم رفض عرض ${offer.buyerClubName}"
    }
}


