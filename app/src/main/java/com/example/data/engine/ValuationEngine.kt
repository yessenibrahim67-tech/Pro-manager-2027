package com.example.data.engine

import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.data.model.Team
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Single source of truth for realistic Euro (€) player valuations, annual wages,
 * asking prices, separate club transfer/wage budgets, and safe save migration.
 */
object ValuationEngine {

    const val CURRENT_PRICING_VERSION = 1

    /**
     * Unified Euro display format across the entire app:
     * < €1M -> €180K, < €100M -> €4.2M, >= €100M -> €150M (or €165.0M when exact requested).
     */
    fun formatEuro(millions: Double): String {
        val v = if (millions.isNaN() || millions.isInfinite()) 0.0 else millions
        val absV = abs(v)
        val sign = if (v < 0) "-" else ""
        return when {
            absV == 0.0 -> "€0"
            absV < 0.995 -> {
                val k = max(1, (absV * 1000.0).roundToInt())
                "$sign€${k}K"
            }
            absV < 100.0 -> "$sign€${String.format(Locale.US, "%.1f", absV)}M"
            else -> "$sign€${absV.roundToInt()}M"
        }
    }

    fun formatEuroFloat(millions: Float): String = formatEuro(millions.toDouble())

    fun formatEuroInt(millions: Int): String = formatEuro(millions.toDouble())

    fun formatWageEuro(annualMillions: Double): String = "${formatEuro(annualMillions)}/س"

    fun formatWageEuroFloat(annualMillions: Float): String = formatWageEuro(annualMillions.toDouble())

    /**
     * Returns true for leagues where transfer budgets are scaled down by 30-50%
     * relative to historical/uncalibrated values (Egyptian, Moroccan, North/South African & similar).
     */
    fun isReducedBudgetLeague(leagueSlug: String): Boolean {
        val s = leagueSlug.lowercase()
        return s.isBlank() ||
            s.startsWith("egy") ||
            s.startsWith("mar") ||
            s.startsWith("tun") ||
            s.startsWith("alg") ||
            s.startsWith("rsa") ||
            s.startsWith("gha") ||
            s.startsWith("nga") ||
            s.startsWith("sen") ||
            s.startsWith("civ") ||
            s.startsWith("cmr") ||
            s.startsWith("ken") ||
            s.startsWith("tza") ||
            s.startsWith("sud") ||
            s.startsWith("lby") ||
            s.startsWith("irq") ||
            s.startsWith("jor") ||
            s.startsWith("col") ||
            s.startsWith("chi") ||
            s.startsWith("per") ||
            s.startsWith("gre") ||
            s.startsWith("cze") ||
            s.startsWith("pol")
    }

    fun leagueValueScale(leagueSlug: String, tier: Int = 1): Double {
        val s = leagueSlug.lowercase()
        val tierMult = when (tier.coerceIn(1, 3)) {
            1 -> 1.0
            2 -> 0.45
            else -> 0.22
        }
        val base = when {
            s.startsWith("eng.1") -> 1.05
            s.startsWith("esp.1") -> 1.00
            s.startsWith("ger.1") || s.startsWith("ita.1") || s.startsWith("fra.1") -> 0.88
            s.startsWith("ksa.1") -> 0.56
            s.startsWith("por.1") || s.startsWith("ned.1") || s.startsWith("bra.1") -> 0.52
            s.startsWith("tur.1") || s.startsWith("arg.1") || s.startsWith("bel.1") -> 0.40
            s.startsWith("usa.1") || s.startsWith("mex.1") -> 0.36
            s.startsWith("jpn.1") || s.startsWith("kor.1") || s.startsWith("uae.1") || s.startsWith("qat.1") -> 0.28
            s.startsWith("egy.1") || s.isBlank() -> 0.165
            s.startsWith("rsa.1") -> 0.155
            s.startsWith("mar.1") -> 0.125
            s.startsWith("tun.1") || s.startsWith("alg.1") -> 0.115
            s.startsWith("eng.2") -> 0.34
            s.startsWith("esp.2") || s.startsWith("ger.2") || s.startsWith("ita.2") || s.startsWith("fra.2") -> 0.24
            isReducedBudgetLeague(s) -> 0.10
            else -> 0.22
        }
        return base * tierMult
    }

    fun leagueWageScale(leagueSlug: String, tier: Int = 1): Double {
        val s = leagueSlug.lowercase()
        val tierMult = when (tier.coerceIn(1, 3)) {
            1 -> 1.0
            2 -> 0.48
            else -> 0.25
        }
        val base = when {
            s.startsWith("eng.1") -> 1.05
            s.startsWith("esp.1") -> 1.02
            s.startsWith("ger.1") || s.startsWith("ita.1") || s.startsWith("fra.1") -> 0.84
            s.startsWith("ksa.1") -> 0.90
            s.startsWith("usa.1") -> 0.58
            s.startsWith("por.1") || s.startsWith("ned.1") || s.startsWith("tur.1") || s.startsWith("bra.1") -> 0.42
            s.startsWith("arg.1") || s.startsWith("mex.1") || s.startsWith("uae.1") || s.startsWith("qat.1") -> 0.34
            s.startsWith("egy.1") || s.isBlank() -> 0.165
            s.startsWith("rsa.1") -> 0.150
            s.startsWith("mar.1") -> 0.120
            s.startsWith("tun.1") || s.startsWith("alg.1") -> 0.110
            isReducedBudgetLeague(s) -> 0.095
            else -> 0.20
        }
        return base * tierMult
    }

    /**
     * Realistic market value in € millions (spread from ~€45K to €180M, with very few players > €100M).
     * Factors: ability, potential, age curve, position, contract length, form, injury, reputation, league.
     */
    fun calculatePlayerValueMillions(
        player: Player,
        leagueSlug: String,
        clubRep: Int = 70,
        tier: Int = 1,
    ): Double {
        val r = player.rating.coerceIn(45, 96)
        // Steep curve so OVR 58 is modest (~0.18M in Egypt), OVR 80 is ~4.2M in Egypt,
        // and only young/prime 90+ stars in top European leagues pass €100M.
        val rawAbility = when {
            r >= 90 -> 118.0 + (r - 90) * 34.0
            r >= 87 -> 76.0 + (r - 87) * 14.0
            r >= 84 -> 42.0 + (r - 84) * 11.2
            r >= 80 -> 19.0 + (r - 80) * 5.75
            r >= 75 -> 7.6 + (r - 75) * 2.28
            r >= 70 -> 3.0 + (r - 70) * 0.92
            r >= 64 -> 1.15 + (r - 64) * 0.31
            else -> 0.28 + (r - 45).coerceAtLeast(0) * 0.045
        }

        // Potential uplift for young prospects
        val pot = max(r, if (player.potential > 0) player.potential else r)
        val potGap = (pot - r).coerceIn(0, 20)
        val potMult = when {
            player.age <= 20 -> 1.0 + potGap * 0.065
            player.age <= 23 -> 1.0 + potGap * 0.042
            player.age <= 26 -> 1.0 + potGap * 0.018
            else -> 1.0
        }

        // Realistic age curve
        val ageMult = when {
            player.age <= 18 -> 1.24
            player.age <= 21 -> 1.20
            player.age <= 24 -> 1.18
            player.age <= 26 -> 1.12
            player.age == 27 -> 1.05
            player.age == 28 -> 0.96
            player.age == 29 -> 0.86
            player.age == 30 -> 0.72
            player.age == 31 -> 0.58
            player.age == 32 -> 0.44
            player.age == 33 -> 0.33
            player.age == 34 -> 0.25
            player.age == 35 -> 0.19
            player.age == 36 -> 0.15
            else -> 0.12
        }

        // Position market multiplier
        val posMult = when (player.posCode.uppercase()) {
            "ST", "CF", "SS", "RW", "LW" -> 1.12
            "AM" -> 1.08
            "CM", "RM", "LM" -> 1.00
            "DM" -> 0.96
            "CB" -> 0.94
            "RB", "LB" -> 0.92
            "GK" -> 0.76
            else -> 1.00
        }

        // Contract length impact (expiring contracts reduce market value)
        val contractMult = when {
            player.contractYears <= 1 -> 0.76
            player.contractYears == 2 -> 0.95
            player.contractYears == 3 -> 1.04
            player.contractYears == 4 -> 1.10
            else -> 1.14
        }

        // Form & injury impact
        val formMult = (0.86 + ((player.form.coerceIn(5.0f, 8.8f) - 5.0f) / 3.8f) * 0.24).coerceIn(0.84, 1.12)
        val injuryMult = if (player.outMatches >= 6) 0.80 else if (player.outMatches >= 2) 0.90 else 1.0

        // Reputation & club stature
        val pRep = if (player.reputation > 0) player.reputation else EconomyEngine.effectivePlayerReputation(player)
        val repMult = (0.82 + (pRep / 100.0) * 0.26) * (0.84 + (clubRep.coerceIn(40, 98) / 100.0) * 0.20)

        // League economy scale
        val lgScale = leagueValueScale(leagueSlug, tier)

        // World-class superstar protection: keep Messi-like veterans respected, and keep very few > €100M
        var value = rawAbility * potMult * ageMult * posMult * contractMult * formMult * injuryMult * repMult * lgScale

        // Keep rare ultra-elite peak slightly capped and round cleanly
        value = value.coerceIn(0.05, 180.0)
        return when {
            value < 1.0 -> ((value * 100.0).roundToInt() / 100.0).coerceAtLeast(0.05)
            value < 20.0 -> (value * 10.0).roundToInt() / 10.0
            else -> value.roundToInt().toDouble()
        }
    }

    /**
     * Realistic annual wage in € millions/year (spread from ~€35K/yr to €26M/yr).
     */
    fun calculatePlayerWageMillions(
        player: Player,
        leagueSlug: String,
        clubFinPower: Int = 3,
        clubRep: Int = 70,
        tier: Int = 1,
    ): Float {
        val r = player.rating.coerceIn(45, 96)
        val baseEur = when {
            r >= 91 -> 18.5 + (r - 91) * 4.5
            r >= 88 -> 11.2 + (r - 88) * 2.4
            r >= 85 -> 6.8 + (r - 85) * 1.45
            r >= 80 -> 2.8 + (r - 80) * 0.80
            r >= 75 -> 1.15 + (r - 75) * 0.33
            r >= 70 -> 0.50 + (r - 70) * 0.13
            r >= 64 -> 0.22 + (r - 64) * 0.046
            else -> 0.08 + (r - 45).coerceAtLeast(0) * 0.008
        }

        // Veterans in big clubs earn high wages despite lower transfer value (e.g. Salah, Messi)
        val ageWageMult = when {
            player.age <= 19 -> 0.68
            player.age <= 22 -> 0.86
            player.age <= 29 -> 1.08
            player.age <= 34 -> 1.12
            else -> 0.96
        }

        val finMult = (0.76 + clubFinPower.coerceIn(1, 5) * 0.08)
        val repMult = (0.78 + clubRep.coerceIn(40, 98) / 280.0)
        val lgScale = leagueWageScale(leagueSlug, tier)
        val dropMult = 1.0 - (player.relegationWageDropPct.coerceIn(0, 40) / 100.0)

        val raw = (baseEur * ageWageMult * finMult * repMult * lgScale * dropMult).coerceIn(0.03, 28.0)
        return when {
            raw < 1.0 -> ((raw * 100.0).roundToInt() / 100.0).toFloat()
            else -> ((raw * 10.0).roundToInt() / 10.0).toFloat()
        }
    }

    /**
     * Realistic asking price in € millions (differs from market value based on importance,
     * rivalry, urgency, contract, transfer listing, unhappiness, and squad depth).
     */
    fun calculateAskingPriceMillions(
        player: Player,
        marketValueMillions: Double,
        sellerRep: Int,
        sellerFinancialPower: Int,
        isRival: Boolean,
        isTransferListed: Boolean,
        isUnhappy: Boolean,
        sellerSquadSize: Int,
        isDeadlineDay: Boolean = false,
    ): Double {
        if (player.askingPriceMillions > 0.0 && isTransferListed) {
            return player.askingPriceMillions.coerceAtLeast(0.05)
        }
        val base = marketValueMillions.coerceAtLeast(0.05)
        var mult = 1.0
        // Contract length
        mult *= when {
            player.contractYears <= 1 -> 0.72
            player.contractYears == 2 -> 0.96
            player.contractYears == 3 -> 1.10
            player.contractYears == 4 -> 1.22
            else -> 1.32
        }
        // Player importance relative to club stature
        val importanceDiff = player.rating - (sellerRep - 8)
        if (importanceDiff >= 10) mult *= 1.32
        else if (importanceDiff >= 5) mult *= 1.16
        else if (importanceDiff <= -6) mult *= 0.80

        mult *= 0.88 + sellerFinancialPower.coerceIn(1, 5) * 0.06
        if (isRival) mult *= 1.30
        if (isTransferListed) mult *= 0.76
        if (isUnhappy) mult *= 0.82
        if (sellerSquadSize <= 14) mult *= 1.24
        if (isDeadlineDay) mult *= 1.14

        val result = (base * mult).coerceIn(0.05, 220.0)
        return if (result < 1.0) (result * 100.0).roundToInt() / 100.0
        else (result * 10.0).roundToInt() / 10.0
    }

    /**
     * Separate realistic Club Transfer Budget (€M).
     * Reduced by 30-50% for Egyptian, Moroccan, Tunisian, Algerian, South African & similar leagues.
     */
    fun calculateClubTransferBudget(
        clubName: String,
        leagueSlug: String,
        clubRep: Int,
        tier: Int = 1,
        financialPower: Int = 3,
    ): Double {
        val plain = clubName.lowercase()
        val named = when {
            plain.contains("مانشستر سيتي") || plain.contains("manchester city") -> 150.0
            plain.contains("ريال مدريد") || plain.contains("real madrid") -> 140.0
            plain.contains("تشيلسي") || plain.contains("chelsea") -> 115.0
            plain.contains("ليفربول") || plain.contains("liverpool") -> 110.0
            plain.contains("أرسنال") || plain.contains("arsenal") -> 105.0
            plain.contains("برشلونة") || plain.contains("barcelona") -> 65.0
            plain.contains("إنتر ميامي") || plain.contains("inter miami") -> 18.0
            plain.contains("صنداونز") || plain.contains("sundowns") -> 4.2
            plain.contains("الزمالك") || plain.contains("zamalek") -> 2.4
            plain.contains("الوداد") || plain.contains("wydad") -> 1.6
            plain.contains("الأهلي") && leagueSlug.startsWith("egy") -> 4.0
            plain.contains("بيراميدز") -> 4.4
            plain.contains("الرجاء") -> 1.4
            plain.contains("الترجي") -> 2.0
            else -> null
        }
        if (named != null) {
            val tierScale = when (tier.coerceIn(1, 3)) {
                1 -> 1.0
                2 -> 0.42
                else -> 0.18
            }
            return ((named * tierScale) * 10.0).roundToInt() / 10.0
        }

        val s = leagueSlug.lowercase()
        val tierMult = when (tier.coerceIn(1, 3)) {
            1 -> 1.0
            2 -> 0.42
            else -> 0.18
        }
        val repFactor = (clubRep.coerceIn(35, 98) / 72.0).pow(2.4).coerceIn(0.25, 3.8)
        val finFactor = 0.72 + financialPower.coerceIn(1, 5) * 0.14
        val raw = when {
            s.startsWith("eng.1") -> 58.0 * repFactor * finFactor
            s.startsWith("esp.1") || s.startsWith("ger.1") || s.startsWith("ita.1") || s.startsWith("fra.1") ->
                40.0 * repFactor * finFactor
            s.startsWith("ksa.1") -> 36.0 * repFactor * finFactor
            s.startsWith("por.1") || s.startsWith("ned.1") || s.startsWith("tur.1") || s.startsWith("bra.1") || s.startsWith("arg.1") ->
                14.0 * repFactor * finFactor
            s.startsWith("usa.1") || s.startsWith("mex.1") -> 11.0 * repFactor * finFactor
            // Reduced 30-50% for Egyptian, Moroccan, Tunisian, Algerian, South African & similar leagues
            s.startsWith("egy.1") || s.isBlank() -> 1.65 * repFactor * finFactor
            s.startsWith("rsa.1") -> 1.55 * repFactor * finFactor
            s.startsWith("mar.1") -> 1.15 * repFactor * finFactor
            s.startsWith("tun.1") || s.startsWith("alg.1") -> 1.05 * repFactor * finFactor
            isReducedBudgetLeague(s) -> 0.90 * repFactor * finFactor
            else -> 3.5 * repFactor * finFactor
        } * tierMult
        return ((raw.coerceIn(0.25, 180.0)) * 10.0).roundToInt() / 10.0
    }

    /**
     * Separate realistic Club Annual Wage Budget (€M/year).
     */
    fun calculateClubWageBudget(
        clubName: String,
        leagueSlug: String,
        clubRep: Int,
        tier: Int = 1,
        financialPower: Int = 3,
    ): Double {
        val plain = clubName.lowercase()
        val named = when {
            plain.contains("مانشستر سيتي") || plain.contains("manchester city") -> 275.0
            plain.contains("ريال مدريد") || plain.contains("real madrid") -> 260.0
            plain.contains("ليفربول") || plain.contains("liverpool") -> 220.0
            plain.contains("برشلونة") || plain.contains("barcelona") -> 210.0
            plain.contains("أرسنال") || plain.contains("arsenal") -> 205.0
            plain.contains("تشيلسي") || plain.contains("chelsea") -> 195.0
            plain.contains("إنتر ميامي") || plain.contains("inter miami") -> 38.0
            plain.contains("صنداونز") || plain.contains("sundowns") -> 11.0
            plain.contains("الزمالك") || plain.contains("zamalek") -> 8.5
            plain.contains("الوداد") || plain.contains("wydad") -> 5.5
            plain.contains("الأهلي") && leagueSlug.startsWith("egy") -> 12.5
            plain.contains("بيراميدز") -> 13.0
            plain.contains("الرجاء") -> 5.0
            plain.contains("الترجي") -> 6.8
            else -> null
        }
        if (named != null) {
            val tierScale = when (tier.coerceIn(1, 3)) {
                1 -> 1.0
                2 -> 0.45
                else -> 0.22
            }
            return ((named * tierScale) * 10.0).roundToInt() / 10.0
        }

        val s = leagueSlug.lowercase()
        val tierMult = when (tier.coerceIn(1, 3)) {
            1 -> 1.0
            2 -> 0.45
            else -> 0.22
        }
        val repFactor = (clubRep.coerceIn(35, 98) / 72.0).pow(2.1).coerceIn(0.30, 3.4)
        val finFactor = 0.78 + financialPower.coerceIn(1, 5) * 0.10
        val raw = when {
            s.startsWith("eng.1") -> 115.0 * repFactor * finFactor
            s.startsWith("esp.1") || s.startsWith("ger.1") || s.startsWith("ita.1") || s.startsWith("fra.1") ->
                82.0 * repFactor * finFactor
            s.startsWith("ksa.1") -> 76.0 * repFactor * finFactor
            s.startsWith("por.1") || s.startsWith("ned.1") || s.startsWith("tur.1") || s.startsWith("bra.1") || s.startsWith("arg.1") ->
                28.0 * repFactor * finFactor
            s.startsWith("usa.1") || s.startsWith("mex.1") -> 24.0 * repFactor * finFactor
            s.startsWith("egy.1") || s.isBlank() -> 5.2 * repFactor * finFactor
            s.startsWith("rsa.1") -> 4.8 * repFactor * finFactor
            s.startsWith("mar.1") -> 3.6 * repFactor * finFactor
            s.startsWith("tun.1") || s.startsWith("alg.1") -> 3.3 * repFactor * finFactor
            isReducedBudgetLeague(s) -> 2.8 * repFactor * finFactor
            else -> 9.0 * repFactor * finFactor
        } * tierMult
        return ((raw.coerceIn(0.6, 320.0)) * 10.0).roundToInt() / 10.0
    }

    /**
     * Current annual wage commitment of a squad in €M/year.
     */
    fun squadAnnualWageBill(players: List<Player>): Double =
        players.sumOf { it.annualWage.toDouble().coerceAtLeast(0.0) }

    /**
     * Safely migrates an existing save (pricingVersion < CURRENT_PRICING_VERSION) to the
     * realistic Euro valuation & separate transfer/wage budget model without losing
     * trophies, stats, history, squad identity, or career progress.
     */
    fun recalculateSavePricing(state: GameState, force: Boolean = false): GameState {
        if (!force && state.pricingVersion >= CURRENT_PRICING_VERSION && state.wageBudgetMillions > 0.0) {
            return state
        }
        val tier = state.competitions?.leagueTier ?: 1
        val leagueFin = WorldTransferCatalog.leagueTierOf(state.leagueSlug).coerceIn(1, 5)

        val updatedTeams = state.teams.map { team ->
            val rep = if (team.reputation > 0) team.reputation
            else EconomyEngine.initialClubReputation(team, state.leagueSlug, tier)
            val newBud = calculateClubTransferBudget(team.club, state.leagueSlug, rep, tier, leagueFin)
            val updatedPlayers = team.players.map { p ->
                val newVal = calculatePlayerValueMillions(p, state.leagueSlug, rep, tier)
                val newWage = calculatePlayerWageMillions(p, state.leagueSlug, leagueFin, rep, tier)
                val newAsking = if (p.isTransferListed && p.askingPriceMillions > 0.0) {
                    (p.askingPriceMillions).coerceIn(0.05, 220.0)
                } else 0.0
                p.copy(
                    marketValueMillions = newVal,
                    annualWage = newWage,
                    askingPriceMillions = newAsking,
                    releaseClause = if (p.releaseClause > 0) (newVal * 2.5).roundToInt().coerceAtLeast(1) else 0,
                )
            }
            team.copy(
                reputation = rep,
                budgetMillions = newBud.toFloat(),
                players = updatedPlayers,
            )
        }

        val updatedWorldClubs = state.worldClubs.map { wc ->
            val wcTier = if (wc.leagueSlug.endsWith(".2")) 2 else 1
            val updatedPlayers = wc.players.map { p ->
                val newVal = calculatePlayerValueMillions(p, wc.leagueSlug, wc.reputation, wcTier)
                val newWage = calculatePlayerWageMillions(p, wc.leagueSlug, wc.financialPower, wc.reputation, wcTier)
                p.copy(
                    marketValueMillions = newVal,
                    annualWage = newWage,
                    releaseClause = if (p.releaseClause > 0) (newVal * 2.5).roundToInt().coerceAtLeast(1) else 0,
                )
            }
            wc.copy(players = updatedPlayers)
        }

        val myTeam = updatedTeams[state.myClubIndex.coerceIn(updatedTeams.indices)]
        val myRep = if (state.clubReputation > 0) state.clubReputation else myTeam.reputation
        val newTransferBudget = calculateClubTransferBudget(myTeam.club, state.leagueSlug, myRep, tier, leagueFin)
        val rawWageBudget = calculateClubWageBudget(myTeam.club, state.leagueSlug, myRep, tier, leagueFin)
        val currentWageBill = squadAnnualWageBill(myTeam.players)
        val newWageBudget = max(rawWageBudget, ((currentWageBill * 1.12) * 10.0).roundToInt() / 10.0)

        // Safely recalculate incoming offers if any are pending so they match new Euro scale
        val updatedOffers = state.incomingOffers.map { offer ->
            val target = myTeam.players.firstOrNull { it.id == offer.playerId }
            if (target == null) offer
            else {
                val fairVal = target.marketValueMillions.coerceAtLeast(0.05)
                val newFee = (fairVal * if (offer.dealType == com.example.data.model.DealType.LOAN) 0.12 else 0.95)
                    .coerceAtLeast(0.05)
                offer.copy(
                    offeredFee = max(1, newFee.roundToInt()),
                    offeredFeeMillions = ((newFee * 100.0).roundToInt() / 100.0),
                    loanBuyFee = if (offer.loanBuyFee > 0) max(1, (fairVal * 1.08).roundToInt()) else 0,
                )
            }
        }

        return state.copy(
            teams = updatedTeams,
            worldClubs = updatedWorldClubs,
            money = newTransferBudget.roundToInt().coerceAtLeast(1),
            transferBudgetMillions = newTransferBudget,
            wageBudgetMillions = newWageBudget,
            incomingOffers = updatedOffers,
            pricingVersion = CURRENT_PRICING_VERSION,
        )
    }

    /**
     * Helper to keep exact double transfer budget and legacy integer `money` synchronized.
     */
    fun effectiveTransferBudget(state: GameState): Double =
        if (state.transferBudgetMillions > 0.0) state.transferBudgetMillions else state.money.toDouble()

    fun effectiveWageBudget(state: GameState): Double =
        if (state.wageBudgetMillions > 0.0) state.wageBudgetMillions
        else calculateClubWageBudget(
            clubName = state.myTeam.club,
            leagueSlug = state.leagueSlug,
            clubRep = EconomyEngine.effectiveClubReputation(state),
            tier = state.competitions?.leagueTier ?: 1,
            financialPower = WorldTransferCatalog.leagueTierOf(state.leagueSlug).coerceIn(1, 5),
        )
}
