package com.example.data.engine

import com.example.data.model.ActiveTransferClause
import com.example.data.model.AgentPersona
import com.example.data.model.AgentStyle
import com.example.data.model.BidDeadline
import com.example.data.model.ClubBidTerms
import com.example.data.model.DataSourceTag
import com.example.data.model.DealType
import com.example.data.model.DeepMarketListing
import com.example.data.model.GameState
import com.example.data.model.InboundLoanContract
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.IncomingOffer
import com.example.data.model.InstallmentObligation
import com.example.data.model.LoanBuyOption
import com.example.data.model.MarketAgeFilter
import com.example.data.model.MarketFilters
import com.example.data.model.MarketListing
import com.example.data.model.MarketScope
import com.example.data.model.MarketSortBy
import com.example.data.model.MarketStatusFilter
import com.example.data.model.NegotiationMessage
import com.example.data.model.NegotiationSession
import com.example.data.model.NegotiationStage
import com.example.data.model.PendingTransfer
import com.example.data.model.Player
import com.example.data.model.PlayerContractTerms
import com.example.data.model.RivalBidInfo
import com.example.data.model.ScoutingAssignment
import com.example.data.model.SquadRole
import com.example.data.model.Team
import com.example.data.model.TransferPromise
import com.example.data.model.TransferRecord
import com.example.data.model.TransferWindowStatus
import com.example.data.model.WorldClub
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

object TransferEngine {

    private val AGENT_NAMES = listOf(
        "خالد مندور", "طارق السعيد", "مروان العوضي", "سمير نجيب", "يوسف غانم",
        "رامي عبد الهادي", "ماركو روسي", "كارلوس مينديز", "لوكاس فيرير", "دانيال كولينز",
        "أمين بن علي", "فيصل الحربي", "سعيد القحطاني", "أندريا كونتي", "ميشيل لوران",
    )

    fun myClubReputation(state: GameState): Int =
        WorldTransferCatalog.clubReputationForLeagueTeam(state, state.myTeam.id, state.myTeam.club)

    fun myClubPlaysContinental(state: GameState): Boolean {
        val comps = state.competitions
        if (comps != null && !comps.continental.eliminated) return true
        val rank = GameEngine.standings(state).indexOfFirst { it.id == state.myTeam.id } + 1
        return rank in 1..3
    }

    fun availableLeagueFilters(state: GameState): List<String> {
        val names = linkedSetOf("الكل", state.leagueName)
        state.worldClubs.forEach { names.add(it.leagueName) }
        return names.toList()
    }

    fun availableClubFilters(state: GameState): List<String> {
        val names = linkedSetOf("الكل")
        state.teams.forEach { names.add(it.club) }
        state.worldClubs.forEach { names.add(it.name) }
        return names.toList()
    }

    fun availableNationalityFilters(state: GameState): List<String> {
        val names = linkedSetOf("الكل")
        state.teams.forEach { t -> t.players.forEach { if (it.nationality.isNotBlank()) names.add(it.nationality) } }
        state.worldClubs.forEach { wc -> wc.players.forEach { if (it.nationality.isNotBlank()) names.add(it.nationality) } }
        return names.toList()
    }

    val ALL_POSITIONS = listOf("الكل", "GK", "CB", "RB", "LB", "DM", "CM", "AM", "RM", "LM", "RW", "LW", "ST", "CF")

    fun effectiveScoutPower(state: GameState): Int {
        val chiefScoutLvl = SquadDevelopmentEngine.staffLevelFor(state, "الكشاف")
        return (state.scoutLevel + (chiefScoutLvl / 2)).coerceIn(1, 7)
    }

    fun scoutingEstimateRange(value: Int, knowledgePct: Int, minVal: Int = 40, maxVal: Int = 99): Pair<Int, Int> {
        val safeVal = value.coerceIn(minVal, maxVal)
        val spread = when {
            knowledgePct >= 95 -> 0
            knowledgePct >= 75 -> 2
            knowledgePct >= 50 -> 4
            knowledgePct >= 25 -> 6
            else -> 9
        }
        return (safeVal - spread).coerceAtLeast(minVal) to (safeVal + spread).coerceAtMost(maxVal)
    }

    fun baseKnowledgeForPlayer(state: GameState, playerId: String, isSameLeague: Boolean): Int {
        val explicit = state.scoutKnowledge[playerId]
        if (explicit != null) return explicit.coerceIn(0, 100)
        val scoutPower = effectiveScoutPower(state)
        if (playerId in state.scoutedPlayerIds || scoutPower >= 6) return 100
        return if (isSameLeague) (28 + scoutPower * 10).coerceAtMost(85)
        else (8 + scoutPower * 8).coerceAtMost(58)
    }

    fun playerRealisticAskingPriceDouble(
        player: Player,
        sellerRep: Int,
        sellerFinancialPower: Int,
        isRival: Boolean,
        isTransferListed: Boolean,
        isUnhappy: Boolean,
        sellerSquadSize: Int,
        leagueSlug: String = "egy.1",
        isDeadlineDay: Boolean = false,
    ): Double {
        val fairVal = if (player.marketValueMillions > 0.0) player.marketValueMillions
        else ValuationEngine.calculatePlayerValueMillions(player, leagueSlug, sellerRep, 1)
        return ValuationEngine.calculateAskingPriceMillions(
            player = player,
            marketValueMillions = fairVal,
            sellerRep = sellerRep,
            sellerFinancialPower = sellerFinancialPower,
            isRival = isRival,
            isTransferListed = isTransferListed,
            isUnhappy = isUnhappy,
            sellerSquadSize = sellerSquadSize,
            isDeadlineDay = isDeadlineDay,
        )
    }

    fun playerRealisticAskingPrice(
        player: Player,
        sellerRep: Int,
        sellerFinancialPower: Int,
        isRival: Boolean,
        isTransferListed: Boolean,
        isUnhappy: Boolean,
        sellerSquadSize: Int,
    ): Int {
        val d = playerRealisticAskingPriceDouble(player, sellerRep, sellerFinancialPower, isRival, isTransferListed, isUnhappy, sellerSquadSize)
        return max(1, d.roundToInt())
    }

    fun expectedWageFor(player: Player, sellerFinancialPower: Int = 3, leagueSlug: String = "egy.1", sellerRep: Int = 70): Float {
        if (player.annualWage > 0f) return player.annualWage
        return ValuationEngine.calculatePlayerWageMillions(player, leagueSlug, sellerFinancialPower, sellerRep, 1)
    }

    private fun isRivalClub(state: GameState, leagueSlug: String, otherRep: Int, clubName: String): Boolean {
        if (leagueSlug != state.leagueSlug) return false
        val myRep = myClubReputation(state)
        val myName = state.myTeam.club
        val classicDerby = (myName.contains("الأهلي") && clubName.contains("الزمالك")) ||
            (myName.contains("الزمالك") && clubName.contains("الأهلي")) ||
            (myName.contains("الوداد") && clubName.contains("الرجاء")) ||
            (myName.contains("الرجاء") && clubName.contains("الوداد")) ||
            (myName.contains("Real Madrid", true) && clubName.contains("Barcelona", true)) ||
            (myName.contains("ريال مدريد") && clubName.contains("برشلونة"))
        return classicDerby || abs(myRep - otherRep) <= 5
    }

    fun buildDeepMarket(
        state: GameState,
        searchQuery: String,
        filters: MarketFilters,
    ): List<DeepMarketListing> {
        val q = searchQuery.trim().lowercase()
        val myId = state.myTeam.id
        val myRep = myClubReputation(state)
        val myLeagueTier = WorldTransferCatalog.leagueTierOf(state.leagueSlug)
        val myCont = myClubPlaysContinental(state)
        val activeScoutIds = state.scoutingAssignments.map { it.playerId }.toSet()
        val out = mutableListOf<DeepMarketListing>()

        fun considerPlayer(
            p: Player,
            worldClubId: String,
            numericClubId: Int,
            clubName: String,
            leagueSlug: String,
            leagueName: String,
            country: String,
            logoUrl: String,
            rep: Int,
            finPower: Int,
            playsCont: Boolean,
            squadSize: Int,
            isSameLeague: Boolean,
            isWorldCatalog: Boolean,
            isMyClub: Boolean = false,
        ) {
            when (filters.scope) {
                MarketScope.ALL -> if (isMyClub && !filters.includeMyClub) return
                MarketScope.LEAGUE -> if (!isSameLeague || (isMyClub && !filters.includeMyClub)) return
                MarketScope.ABROAD -> if (isSameLeague || isMyClub) return
                MarketScope.MY_CLUB -> if (!isMyClub) return
                MarketScope.SHORTLIST -> if (p.id !in state.shortlistIds) return
            }
            if (filters.leagueFilter != "الكل" && leagueName != filters.leagueFilter) return
            if (filters.clubFilter != "الكل" && clubName != filters.clubFilter) return
            if (filters.groupFilter != "الكل" && p.group != filters.groupFilter) return
            if (filters.positionFilter != "الكل" && !p.posCode.equals(filters.positionFilter, ignoreCase = true)) return
            if (filters.nationalityFilter != "الكل" && p.nationality != filters.nationalityFilter) return
            if (filters.preferredFootFilter != "الكل" && p.preferredFoot != filters.preferredFootFilter) return
            if (p.age !in filters.minAge..filters.maxAge) return
            if (p.heightCm !in filters.minHeightCm..filters.maxHeightCm) return
            if (p.contractYears > filters.contractExpiryMaxYears) return
            if (filters.onlyExpiringContract && p.contractYears > 1) return
            if (filters.onlyListedOrUnhappy && !p.isTransferListed && !p.isLoanListed && !p.isUnhappy && p.happiness >= 62) return
            when (filters.statusFilter) {
                MarketStatusFilter.ALL -> Unit
                MarketStatusFilter.TRANSFER_LISTED -> if (!p.isTransferListed) return
                MarketStatusFilter.LOAN_LISTED -> if (!p.isLoanListed) return
                MarketStatusFilter.UNHAPPY -> if (!p.isUnhappy && p.happiness >= 62) return
                MarketStatusFilter.EXPIRING -> if (p.contractYears > 1) return
            }
            when (filters.ageFilter) {
                MarketAgeFilter.U21 -> if (p.age > 21) return
                MarketAgeFilter.PRIME -> if (p.age !in 21..26) return
                MarketAgeFilter.PEAK -> if (p.age !in 27..30) return
                MarketAgeFilter.VETERAN -> if (p.age <= 30) return
                MarketAgeFilter.ALL -> Unit
            }
            if (filters.attrKey != "الكل" && filters.minAttrValue > 0) {
                val attrVal = p.attributes[filters.attrKey] ?: p.rating
                if (attrVal < filters.minAttrValue) return
            }
            if (q.isNotEmpty()) {
                val matched = p.name.lowercase().contains(q) ||
                    p.posCode.lowercase().contains(q) ||
                    clubName.lowercase().contains(q) ||
                    p.nationality.lowercase().contains(q) ||
                    leagueName.lowercase().contains(q)
                if (!matched) return
            }

            val knowledge = if (isMyClub) 100 else baseKnowledgeForPlayer(state, p.id, isSameLeague)
            val isFullyScouted = knowledge >= 95
            val spread = ((100 - knowledge) / 14).coerceAtLeast(0)
            val jitterSeed = abs(p.id.hashCode() % 3) - 1
            val rLow = (p.rating - spread + jitterSeed.coerceAtMost(0)).coerceIn(45, 95)
            val rHigh = (p.rating + spread + jitterSeed.coerceAtLeast(0)).coerceIn(rLow, 96)
            if (p.rating < filters.minRating && (isMyClub || knowledge >= 55)) return
            val effPot = max(p.potential, p.rating)
            if (effPot < filters.minPotential && (isMyClub || knowledge >= 55)) return

            val rival = !isMyClub && isRivalClub(state, leagueSlug, rep, clubName)
            val unhappy = p.isUnhappy || p.happiness < 60 || p.satOutCount >= 5
            val marketVal = if (p.marketValueMillions > 0.0) p.marketValueMillions
            else ValuationEngine.calculatePlayerValueMillions(p, leagueSlug, rep, 1)
            val askingDouble = playerRealisticAskingPriceDouble(p, rep, finPower, rival, p.isTransferListed, unhappy, squadSize, leagueSlug, state.isDeadlineDay)
            val asking = max(1, askingDouble.roundToInt())
            val maxCap = min(filters.maxPriceMillions.toDouble(), filters.maxValueMillions)
            if (askingDouble > maxCap || marketVal < filters.minValueMillions) return

            val estWage = expectedWageFor(p, finPower, leagueSlug, rep)
            if (estWage.toDouble() > filters.maxWageMillions) return
            val potLow = (effPot - (spread + 1)).coerceAtLeast(rLow)
            val potHigh = (effPot + (spread + 2)).coerceAtMost(96)
            val ratingDisplay = if (spread == 0) "${p.rating}" else "$rLow–$rHigh"
            val potentialDisplay = if (isFullyScouted) "$effPot" else "$potLow–$potHigh"
            val wageDisplay = if (knowledge >= 65) ValuationEngine.formatWageEuroFloat(estWage) else "~${ValuationEngine.formatWageEuroFloat(estWage)}"

            val pros = mutableListOf<String>()
            val cons = mutableListOf<String>()
            if (isFullyScouted || knowledge >= 55) {
                if (effPot >= p.rating + 6) pros.add("إمكانية تطور عالية ($potentialDisplay)")
                if (p.contractYears <= 1) pros.add("عقد ينتهي قريباً (تخفيض بالسعر)")
                if (p.isTransferListed) pros.add("معروض للبيع رسمياً")
                if (p.isLoanListed) pros.add("معروض للإعارة رسمياً")
                if (unhappy) pros.add("غير سعيد مع ناديه الحالي")
                if (p.trait.isNotBlank() && isFullyScouted) pros.add("شخصية: ${p.trait}")
                if (rival) cons.add("نادي منافس تقليدي (تعقيد بالتفاوض)")
                if (p.age >= 32) cons.add("تقدّم في العمر")
            }

            val tierGap = WorldTransferCatalog.leagueTierOf(leagueSlug) - myLeagueTier
            val repGap = rep - myRep
            val starPenalty = if (p.rating >= myRep + 10) 2 else if (p.rating >= myRep + 6) 1 else 0
            val interestScore = (if (unhappy) 2 else 0) +
                (if (p.isTransferListed) 2 else 0) +
                (if (p.contractYears <= 1) 1 else 0) +
                (if (myCont && !playsCont) 1 else 0) -
                tierGap -
                (if (repGap >= 15) 3 else if (repGap >= 8) 2 else if (repGap >= 3) 1 else 0) -
                starPenalty
            val interest = when {
                isMyClub -> "لاعبك"
                interestScore >= 2 -> "مرتفع"
                interestScore >= 0 -> "متوسط"
                interestScore >= -2 -> "منخفض"
                else -> "صعب جداً"
            }
            if (!isMyClub && interest == "صعب جداً") cons.add("يرى ناديك أقل من طموحه حالياً")

            val reportText = if (isFullyScouted) {
                "تقرير مؤكد 100% • القوة ${p.rating} / الإمكانية $effPot • القيمة ${ValuationEngine.formatEuro(marketVal)} • المطلوب ${ValuationEngine.formatEuro(askingDouble)}" +
                    (if (p.dataSource != DataSourceTag.REAL && !isMyClub) " • تقديرية" else "")
            } else {
                "معرفة الكشافة $knowledge% — النطاق التقديري ($ratingDisplay، إمكانية $potentialDisplay). أرسل كشاف لتقليل عدم اليقين."
            }

            val isDataEstimated = !isMyClub && (p.dataSource != DataSourceTag.REAL || p.annualWage <= 0f || !isFullyScouted)
            out.add(
                DeepMarketListing(
                    listing = MarketListing(
                        player = p,
                        sellerClubId = numericClubId,
                        sellerClubName = clubName,
                        sellerLogoUrl = logoUrl,
                        askingPrice = asking,
                        estimatedWage = estWage,
                        isScouted = isFullyScouted,
                        scoutReport = reportText,
                    ),
                    worldClubId = worldClubId,
                    leagueSlug = leagueSlug,
                    leagueName = leagueName,
                    country = country,
                    clubReputation = rep,
                    playsContinental = playsCont,
                    isRival = rival,
                    isTransferListed = p.isTransferListed,
                    isUnhappy = unhappy,
                    isFromWorldCatalog = isWorldCatalog,
                    knowledgePct = knowledge,
                    ratingDisplay = ratingDisplay,
                    ratingLow = rLow,
                    ratingHigh = rHigh,
                    potentialDisplay = potentialDisplay,
                    wageDisplay = wageDisplay,
                    dataSourceTag = p.dataSource,
                    isDataEstimated = isDataEstimated,
                    pros = pros.take(3),
                    cons = cons.take(3),
                    interestLevel = interest,
                    activeRivalBids = if (!isMyClub && p.rating >= 76 && p.age <= 27 && abs(p.id.hashCode()) % 5 == 0) 1 else 0,
                    isBeingScouted = p.id in activeScoutIds,
                    marketValueMillions = marketVal,
                    askingPriceMillions = askingDouble,
                    isLoanListed = p.isLoanListed,
                    isMyClub = isMyClub,
                )
            )
        }

        // 1) Active league clubs (including MY team when enabled so search covers every player in the game!)
        val myLeagueCont = myLeagueTier >= 4
        for (team in state.teams) {
            val isMine = team.id == myId
            val rep = WorldTransferCatalog.clubReputationForLeagueTeam(state, team.id, team.club)
            for (p in team.players) {
                considerPlayer(
                    p = p,
                    worldClubId = "l:${team.id}",
                    numericClubId = team.id,
                    clubName = team.club,
                    leagueSlug = state.leagueSlug,
                    leagueName = state.leagueName,
                    country = "الدوري المحلي",
                    logoUrl = team.logoUrl,
                    rep = rep,
                    finPower = myLeagueTier.coerceIn(1, 5),
                    playsCont = myLeagueCont || team.wins >= 6,
                    squadSize = team.players.size,
                    isSameLeague = true,
                    isWorldCatalog = false,
                    isMyClub = isMine,
                )
            }
        }

        // 2) Persistent World Clubs
        for (wc in state.worldClubs) {
            for (p in wc.players) {
                considerPlayer(
                    p = p,
                    worldClubId = wc.id,
                    numericClubId = -1,
                    clubName = wc.name,
                    leagueSlug = wc.leagueSlug,
                    leagueName = wc.leagueName,
                    country = wc.country,
                    logoUrl = wc.logoUrl,
                    rep = wc.reputation,
                    finPower = wc.financialPower,
                    playsCont = wc.playsContinental,
                    squadSize = max(16, wc.players.size + 8),
                    isSameLeague = false,
                    isWorldCatalog = true,
                    isMyClub = false,
                )
            }
        }

        val sorted = when (filters.sortBy) {
            MarketSortBy.RATING -> out.sortedByDescending { it.listing.player.rating }
            MarketSortBy.POTENTIAL -> out.sortedByDescending { max(it.listing.player.potential, it.listing.player.rating) }
            MarketSortBy.PRICE -> out.sortedByDescending { it.askingPriceMillions }
            MarketSortBy.WAGE -> out.sortedByDescending { it.listing.estimatedWage }
            MarketSortBy.AGE -> out.sortedByDescending { it.listing.player.age }
            MarketSortBy.CONTRACT -> out.sortedByDescending { it.listing.player.contractYears }
            MarketSortBy.NAME -> out.sortedBy { it.listing.player.name }
        }
        return if (filters.sortAsc) sorted.reversed() else sorted
    }

    // ---- Progressive Scouting ----

    fun startScoutingAssignment(
        state: GameState,
        item: DeepMarketListing,
    ): Pair<GameState, String> {
        val pid = item.listing.player.id
        if (item.knowledgePct >= 100) return state to "اللاعب مستكشف بالكامل بالفعل (100%)"
        if (state.scoutingAssignments.any { it.playerId == pid }) {
            return state to "هناك كشاف يراقب ${GameEngine.shortName(item.listing.player.name)} بالفعل"
        }
        val scoutPower = effectiveScoutPower(state)
        val cost = if (scoutPower >= 5) 0 else 1
        if (state.money < cost) return state to "الميزانية لا تكفي لإرسال كشاف (محتاج ${ValuationEngine.formatEuroInt(cost)})"
        val accuracy = (52 + scoutPower * 8).coerceAtMost(100)
        // High-level scout + Chief Scout completes immediately locally or faster abroad
        val daysNeeded = when {
            scoutPower >= 6 -> 0
            item.isFromWorldCatalog -> max(1, 5 - scoutPower)
            else -> max(1, 4 - scoutPower)
        }
        if (daysNeeded == 0) {
            return state.copy(
                money = state.money - cost,
                scoutedPlayerIds = state.scoutedPlayerIds + pid,
                scoutKnowledge = state.scoutKnowledge + (pid to 100),
            ) to "وصل تقرير الكشافة الكامل فوراً عن ${GameEngine.shortName(item.listing.player.name)}!"
        }
        val assignment = ScoutingAssignment(
            playerId = pid,
            playerName = item.listing.player.name,
            clubName = item.listing.sellerClubName,
            leagueName = item.leagueName,
            progressPct = (18 + scoutPower * 9).coerceAtMost(75),
            daysRemaining = daysNeeded,
            estimatedAccuracy = accuracy,
            costPaid = cost,
        )
        return state.copy(
            money = state.money - cost,
            scoutingAssignments = listOf(assignment) + state.scoutingAssignments,
            scoutKnowledge = state.scoutKnowledge + (pid to max(item.knowledgePct, 50)),
        ) to "تم إرسال كشاف لمراقبة ${GameEngine.shortName(item.listing.player.name)} ($daysNeeded أيام • دقة ~$accuracy%)"
    }

    fun cancelScoutingAssignment(
        state: GameState,
        playerId: String,
    ): Pair<GameState, String> {
        val target = state.scoutingAssignments.firstOrNull { it.playerId == playerId }
            ?: return state to "المهمة الكشفية غير موجودة"
        return state.copy(
            scoutingAssignments = state.scoutingAssignments.filterNot { it.playerId == playerId }
        ) to "تم إلغاء متابعة ${GameEngine.shortName(target.playerName)}"
    }

    fun progressScoutingOnDay(state: GameState): Pair<GameState, List<String>> {
        if (state.scoutingAssignments.isEmpty()) return state to emptyList()
        val remaining = mutableListOf<ScoutingAssignment>()
        val knowledge = state.scoutKnowledge.toMutableMap()
        val scouted = state.scoutedPlayerIds.toMutableSet()
        val news = mutableListOf<String>()
        val inbox = state.inbox.toMutableList()
        val scoutPower = effectiveScoutPower(state)

        for (a in state.scoutingAssignments) {
            val nextDays = a.daysRemaining - 1
            val nextPct = min(100, a.progressPct + 24 + scoutPower * 6)
            if (nextDays <= 0 || nextPct >= 100) {
                knowledge[a.playerId] = 100
                scouted.add(a.playerId)
                news.add("🔭 اكتمل تقرير الكشافة عن ${GameEngine.shortName(a.playerName)} (${a.clubName})")
                inbox.add(
                    0,
                    InboxMessage(
                        id = UUID.randomUUID().toString(),
                        sender = "رئيس الكشافة",
                        title = "تقرير مكتمل: ${GameEngine.shortName(a.playerName)}",
                        body = "أنهى فريق الكشافة متابعة ${a.playerName} (${a.clubName} — ${a.leagueName}). الدقة: ${a.estimatedAccuracy}%. التقرير الكامل متاح الآن في سوق الانتقالات.",
                        category = InboxCategory.SQUAD,
                        day = state.currentDay + 1,
                        season = state.season,
                        isRead = false,
                    )
                )
            } else {
                knowledge[a.playerId] = max(knowledge[a.playerId] ?: 0, nextPct)
                remaining.add(a.copy(daysRemaining = nextDays, progressPct = nextPct))
            }
        }
        return state.copy(
            scoutingAssignments = remaining,
            scoutKnowledge = knowledge,
            scoutedPlayerIds = scouted,
            inbox = inbox.take(40),
        ) to news
    }

    // ---- Two-Stage Negotiation ----

    fun agentForPlayer(playerId: String): AgentPersona {
        val seed = abs(playerId.hashCode())
        val name = AGENT_NAMES[seed % AGENT_NAMES.size]
        val style = AgentStyle.entries[seed % AgentStyle.entries.size]
        val greed = when (style) {
            AgentStyle.GREEDY -> 1.22f
            AgentStyle.TOUGH -> 1.14f
            AgentStyle.AMBITIOUS -> 1.08f
            AgentStyle.BALANCED -> 1.00f
            AgentStyle.PATIENT -> 0.92f
        }
        val patience = when (style) {
            AgentStyle.PATIENT -> 88
            AgentStyle.BALANCED -> 78
            AgentStyle.AMBITIOUS -> 72
            AgentStyle.TOUGH -> 64
            AgentStyle.GREEDY -> 68
        }
        return AgentPersona(name, style, greed, patience)
    }

    fun openNegotiation(state: GameState, item: DeepMarketListing, random: Random = Random.Default): NegotiationSession {
        val p = item.listing.player
        val baseAgent = agentForPlayer(p.id)
        val rel = state.agentRelationships[baseAgent.name]
        val agent = if (rel != null) {
            val trustShift = (rel.trustScore - 50) / 100f // -0.45..+0.50
            baseAgent.copy(
                greedFactor = (baseAgent.greedFactor - trustShift * 0.16f).coerceIn(0.80f, 1.38f),
                patienceStart = (baseAgent.patienceStart + (rel.trustScore - 50) / 4).coerceIn(35, 98),
            )
        } else baseAgent
        val lockUntil = state.lockedOutPlayerDays[p.id] ?: 0
        val isLocked = lockUntil > state.currentDay
        val myRep = EconomyEngine.effectiveClubReputation(state)

        // Generate realistic rival bids for attractive players
        val rivals = mutableListOf<RivalBidInfo>()
        if (item.activeRivalBids > 0 || (p.rating >= 77 && p.age <= 26 && random.nextDouble() < 0.35)) {
            val candidates = state.worldClubs
                .filter { it.id != item.worldClubId && it.reputation >= p.rating - 6 }
                .ifEmpty { state.worldClubs.take(3) }
            candidates.shuffled(random).take(if (p.rating >= 84) 2 else 1).forEach { rc ->
                rivals.add(
                    RivalBidInfo(
                        clubName = rc.name,
                        leagueName = rc.leagueName,
                        bidAmount = max(1, (item.listing.askingPrice * (0.94 + random.nextDouble() * 0.14)).roundToInt()),
                        isUrgent = state.transferWindowRoundsLeft <= 1,
                    )
                )
            }
        }

        val initialClubTerms = ClubBidTerms(
            dealType = DealType.PERMANENT,
            upfrontFee = item.listing.askingPrice.coerceAtMost(max(1, state.money)),
            installmentsTotal = 0,
            installmentSeasons = 2,
            addOnAmount = 0,
            sellOnPct = 0,
            buyBackClause = 0,
            deadline = BidDeadline.HOURS_24,
            loanFee = max(1, (item.listing.askingPrice * 0.08).roundToInt()),
            loanWageSplitPct = 60,
            loanBuyOption = LoanBuyOption.OPTIONAL,
            loanBuyFee = (item.listing.askingPrice * 1.05).roundToInt(),
            loanMinMinutesPct = 60,
        )
        val desiredRole = when {
            p.rating >= myRep + 4 -> SquadRole.STAR
            p.rating >= myRep - 3 -> SquadRole.STARTER
            p.age <= 21 -> SquadRole.PROSPECT
            else -> SquadRole.ROTATION
        }
        val initialPlayerTerms = PlayerContractTerms(
            wage = item.listing.estimatedWage,
            years = if (p.age >= 31) 2 else 3,
            signingBonus = ((item.listing.estimatedWage * 0.8f * 10f).roundToInt() / 10f).coerceAtLeast(0.2f),
            agentFee = ((item.listing.estimatedWage * 0.5f * 10f).roundToInt() / 10f).coerceAtLeast(0.1f),
            squadRole = desiredRole,
            releaseClause = 0,
            promises = if (desiredRole == SquadRole.STAR || desiredRole == SquadRole.STARTER) listOf(TransferPromise.STARTING_XI) else emptyList(),
        )
        val introMsgs = buildList {
            add(NegotiationMessage("النادي", "نحن في ${item.listing.sellerClubName} مستعدون للاستماع لعرض رسمي بشأن ${p.name}."))
            if (rivals.isNotEmpty()) {
                add(NegotiationMessage("منافس", "تنبيه: هناك اهتمام منافس من ${rivals.joinToString(" و ") { it.clubName }}!"))
            }
            if (isLocked) {
                add(NegotiationMessage("النادي", "المفاوضات مجمدة مؤقتاً حتى اليوم $lockUntil بعد انسحاب سابق.", isRejection = true))
            }
            if (state.isTransferEmbargoed) {
                add(NegotiationMessage("النادي", "تنبيه FFP: النادي تحت حظر قيد لـ ${state.ffpEmbargoRoundsLeft} جولات — التعاقدات المدفوعة ممنوعة مؤقتاً.", isRejection = true))
            }
            if (state.isDeadlineDay) {
                add(NegotiationMessage("منافس", "🔥 اليوم الأخير في سوق الانتقالات (Deadline Day): المفاوضات عاجلة والأندية ترفع مطالبها!"))
            }
            if (!state.isTransferWindowOpen) {
                add(NegotiationMessage("النادي", "القيد مغلق الآن — يمكن إبرام اتفاق مسبق للانضمام عند فتح النافذة القادمة."))
            }
        }
        return NegotiationSession(
            playerId = p.id,
            playerName = p.name,
            playerPosCode = p.posCode,
            playerGroup = p.group,
            playerAge = p.age,
            playerRating = p.rating,
            playerPotential = p.potential,
            playerPhotoUrl = p.photoUrl,
            playerDataSource = p.dataSource,
            sellerClubId = item.worldClubId,
            sellerClubNumericId = item.listing.sellerClubId,
            sellerClubName = item.listing.sellerClubName,
            sellerLeagueSlug = item.leagueSlug,
            sellerLeagueName = item.leagueName,
            sellerLogoUrl = item.listing.sellerLogoUrl,
            sellerReputation = item.clubReputation,
            buyerReputation = myRep,
            isRivalClub = item.isRival,
            isEstimatedValue = item.isDataEstimated,
            stage = if (isLocked) NegotiationStage.FAILED else NegotiationStage.CLUB,
            clubPatience = (if (item.isRival) 62 else 82),
            agentPatience = agent.patienceStart,
            askingPrice = item.listing.askingPrice,
            estimatedWage = item.listing.estimatedWage,
            clubTerms = initialClubTerms,
            agentPersona = agent,
            playerTerms = initialPlayerTerms,
            rivalBids = rivals,
            rejectionReasons = if (isLocked) listOf("تم إيقاف المفاوضات مؤقتاً حتى اليوم $lockUntil") else emptyList(),
            history = introMsgs,
            isPendingPreAgreement = !state.isTransferWindowOpen,
            lockedOutUntilDay = lockUntil,
        )
    }

    private fun resolveSellerAndPlayer(state: GameState, session: NegotiationSession): Triple<Player, Int, List<Player>>? {
        return if (session.sellerClubId.startsWith("l:")) {
            val team = state.teams.firstOrNull { it.id == session.sellerClubNumericId } ?: return null
            val p = team.players.firstOrNull { it.id == session.playerId } ?: return null
            Triple(p, team.players.size, team.players)
        } else {
            val wc = state.worldClubs.firstOrNull { it.id == session.sellerClubId } ?: return null
            val p = wc.players.firstOrNull { it.id == session.playerId } ?: return null
            Triple(p, max(16, wc.players.size + 8), wc.players)
        }
    }

    fun submitClubBid(
        state: GameState,
        session: NegotiationSession,
        terms: ClubBidTerms,
    ): Pair<GameState, NegotiationSession> {
        if (session.stage != NegotiationStage.CLUB) return state to session
        val found = resolveSellerAndPlayer(state, session)
            ?: return state to session.copy(
                stage = NegotiationStage.FAILED,
                rejectionReasons = listOf("اللاعب لم يعد متاحاً في النادي البائع."),
            )
        val (player, squadSize, sellerSquad) = found
        val reasons = mutableListOf<String>()

        // Financial Fair Play embargo enforcement
        if (state.isTransferEmbargoed && terms.dealType != DealType.LOAN) {
            return state to session.copy(
                clubTerms = terms,
                rejectionReasons = listOf("حظر قيد (اللعب المالي النظيف): لا يمكنك إبرام تعاقدات شراء جديدة لمدة ${state.ffpEmbargoRoundsLeft} جولات. يمكنك التفاوض على إعارة منخفضة التكلفة أو بيع لاعبين أولاً."),
                history = session.history + NegotiationMessage("النادي", "تم رفض تسجيل العرض بسبب عقوبة اللعب المالي النظيف.", isRejection = true),
            )
        }
        // Financial validation against user's budget
        val immediateCash = if (terms.dealType == DealType.LOAN) terms.loanFee else terms.upfrontFee
        if (immediateCash > state.money) {
            return state to session.copy(
                clubTerms = terms,
                rejectionReasons = listOf("المبلغ المقدم ($immediateCash م) يتجاوز ميزانيتك المتاحة (${state.money} م)."),
                history = session.history + NegotiationMessage("أنت", "عرض مرفوض إدارياً: سيولة غير كافية.", isRejection = true),
            )
        }
        if (state.myTeam.players.size >= 36 && terms.exchangePlayerIds.isEmpty()) {
            return state to session.copy(
                clubTerms = terms,
                rejectionReasons = listOf("قائمة فريقك ممتلئة (36 لاعباً). بع لاعباً أو أدخله في صفقة تبادل."),
            )
        }
        if (squadSize <= 12 && terms.dealType != DealType.EXCHANGE_CASH) {
            return state to session.copy(
                stage = NegotiationStage.FAILED,
                clubTerms = terms,
                rejectionReasons = listOf("${session.sellerClubName} لا يملك بديلاً كافياً ويرفض التفريط في أي لاعب بدون تبادل."),
                history = session.history + NegotiationMessage("النادي", "نرفض البيع لنقص العدد إلا بصفقة تبادل.", isRejection = true),
            )
        }

        val deadlinePremium = if (state.isDeadlineDay && !player.isTransferListed) 1.08 else 1.0
        val rivalHighest = session.rivalBids.maxOfOrNull { it.bidAmount } ?: 0
        val sameGroupCount = sellerSquad.count { it.group == player.group }
        val replacementPenalty = if (sameGroupCount <= 2) 1.15 else 1.0
        val targetMin = max(1, (session.askingPrice * (0.94 - state.scoutLevel * 0.015) * replacementPenalty * deadlinePremium).roundToInt())
            .let { max(it, rivalHighest) }

        val updatedHistory = session.history.toMutableList()

        // LOAN EVALUATION
        if (terms.dealType == DealType.LOAN) {
            val isImportant = player.rating >= session.sellerReputation - 5 && !player.isTransferListed && !player.isUnhappy
            if (isImportant && terms.loanBuyOption != LoanBuyOption.MANDATORY && player.age >= 23) {
                reasons.add("اللاعب عنصر أساسي ولا يقبل ${session.sellerClubName} إعارته إلا مع بند شراء إلزامي أو عرض بيع نهائي.")
                if (session.isRivalClub) reasons.add("وجود منافسة مباشرة يجعل الإعارة صعبة للغاية.")
                return state to session.copy(
                    clubTerms = terms,
                    roundCount = session.roundCount + 1,
                    clubPatience = (session.clubPatience - 22).coerceAtLeast(0),
                    rejectionReasons = reasons,
                    clubCounterTerms = terms.copy(
                        loanBuyOption = LoanBuyOption.MANDATORY,
                        loanBuyFee = max(2, (session.askingPrice * 0.95).roundToInt()),
                        loanWageSplitPct = 100,
                        loanFee = max(1, (session.askingPrice * 0.12).roundToInt()),
                    ),
                    history = updatedHistory + NegotiationMessage(
                        "النادي",
                        "نرفض إعارة نجم مهم بدون إلزامية شراء (${(session.askingPrice * 0.95).roundToInt()}م) وتحمل كامل راتبه.",
                        isRejection = true,
                    ),
                )
            }
            val minLoanFee = max(1, (session.askingPrice * 0.06).roundToInt())
            val okWageSplit = terms.loanWageSplitPct >= 50
            val okMinutes = terms.loanMinMinutesPct >= 40
            val okBuy = terms.loanBuyOption != LoanBuyOption.MANDATORY || terms.loanBuyFee >= (session.askingPrice * 0.85).roundToInt()
            if (terms.loanFee >= minLoanFee && okWageSplit && okMinutes && okBuy) {
                updatedHistory.add(
                    NegotiationMessage("النادي", "وافق ${session.sellerClubName} على شروط الإعارة! انتقل للتفاوض مع اللاعب ووكيله.", isAccepted = true)
                )
                return state to session.copy(
                    stage = NegotiationStage.PLAYER_AGENT,
                    clubTerms = terms,
                    clubCounterTerms = null,
                    rejectionReasons = emptyList(),
                    history = updatedHistory,
                )
            }
            if (terms.loanFee < minLoanFee) reasons.add("رسوم الإعارة منخفضة (المطلوب $minLoanFee م على الأقل).")
            if (!okWageSplit) reasons.add("النادي يطلب تحمل 50% من الراتب على الأقل.")
            if (!okMinutes) reasons.add("اللاعب بحاجة لضمان وقت لعب لا يقل عن 40%.")
            if (!okBuy) reasons.add("قيمة الشراء الإلزامي أقل من تقييم النادي (${(session.askingPrice * 0.85).roundToInt()}م).")
            val nextPatience = (session.clubPatience - 16).coerceAtLeast(0)
            val failed = nextPatience <= 0
            return (if (failed) state.copy(lockedOutPlayerDays = state.lockedOutPlayerDays + (session.playerId to state.currentDay + 4)) else state) to session.copy(
                stage = if (failed) NegotiationStage.FAILED else NegotiationStage.CLUB,
                clubTerms = terms,
                clubPatience = nextPatience,
                roundCount = session.roundCount + 1,
                rejectionReasons = reasons,
                clubCounterTerms = if (failed) null else terms.copy(
                    loanFee = max(terms.loanFee, minLoanFee),
                    loanWageSplitPct = max(terms.loanWageSplitPct, 65),
                    loanMinMinutesPct = max(terms.loanMinMinutesPct, 55),
                ),
                history = updatedHistory + NegotiationMessage("النادي", if (failed) "انسحب ${session.sellerClubName} من طاولة المفاوضات." else reasons.first(), isRejection = true),
            )
        }

        // PERMANENT & EXCHANGE + CASH EVALUATION
        var exchangeValue = 0
        val exchangedPlayers = state.myTeam.players.filter { it.id in terms.exchangePlayerIds }
        if (terms.dealType == DealType.EXCHANGE_CASH) {
            if (exchangedPlayers.isEmpty()) {
                return state to session.copy(
                    clubTerms = terms,
                    rejectionReasons = listOf("اختر لاعباً واحداً على الأقل من فريقك لصفقة التبادل."),
                )
            }
            for (ep in exchangedPlayers) {
                val baseVal = GameEngine.playerPrice(ep)
                val needMult = if (sellerSquad.count { it.group == ep.group } <= 3) 1.12 else 0.88
                exchangeValue += (baseVal * needMult).roundToInt()
            }
        }

        val upfrontVal = terms.upfrontFee.toDouble()
        val installVal = terms.installmentsTotal * (if (terms.installmentSeasons <= 2) 0.90 else 0.82)
        val addOnVal = terms.addOnAmount * 0.65
        val sellOnWeight = if (player.age <= 24) 0.22 else 0.08
        val sellOnVal = terms.sellOnPct * (session.askingPrice * sellOnWeight / 20.0)
        val buyBackVal = if (terms.buyBackClause in 1..(session.askingPrice * 2)) session.askingPrice * 0.14 else 0.0
        val effectiveOffer = (upfrontVal + installVal + addOnVal + sellOnVal + buyBackVal + exchangeValue).roundToInt()

        val patienceDropBase = when {
            effectiveOffer < targetMin * 0.65 -> 32
            effectiveOffer < targetMin * 0.82 -> 20
            effectiveOffer < targetMin -> 12
            else -> 0
        }
        val nextPatience = (session.clubPatience - patienceDropBase + terms.deadline.clubPatienceBonus).coerceIn(0, 100)

        if (effectiveOffer >= targetMin) {
            updatedHistory.add(
                NegotiationMessage(
                    "النادي",
                    "وافق ${session.sellerClubName} على العرض (القيمة المكافئة ~$effectiveOffer م)! انتقل الآن للاتفاق مع اللاعب ووكيله.",
                    isAccepted = true,
                )
            )
            return state to session.copy(
                stage = NegotiationStage.PLAYER_AGENT,
                clubTerms = terms,
                clubCounterTerms = null,
                roundCount = session.roundCount + 1,
                clubPatience = nextPatience,
                rejectionReasons = emptyList(),
                history = updatedHistory,
            )
        }

        // Rejected -> clear reasons + counter offer or walk away
        if (sameGroupCount <= 2) reasons.add("النادي يخشى نقص البدائل في مركز ${player.group}.")
        if (session.isRivalClub) reasons.add("التوتر والمنافسة مع ${session.sellerClubName} يرفعان السعر المطلوب.")
        if (rivalHighest > effectiveOffer) reasons.add("هناك عرض منافس أعلى بقيمة ${rivalHighest}م.")
        if (terms.upfrontFee < targetMin * 0.45 && terms.dealType == DealType.PERMANENT) {
            reasons.add("النادي يفضل سيولة فورية أعلى (المقدم الحالي ضعيف).")
        }
        reasons.add("القيمة الإجمالية لعرضك (~$effectiveOffer م) أقل من تقييم النادي (${targetMin}م).")

        if (nextPatience <= 0 || session.roundCount >= 4) {
            updatedHistory.add(NegotiationMessage("النادي", "انتهى صبر ${session.sellerClubName} وأُغلقت المفاوضات مؤقتاً!", isRejection = true))
            return state.copy(
                lockedOutPlayerDays = state.lockedOutPlayerDays + (session.playerId to state.currentDay + 4)
            ) to session.copy(
                stage = NegotiationStage.FAILED,
                clubTerms = terms,
                clubPatience = 0,
                roundCount = session.roundCount + 1,
                clubCounterTerms = null,
                rejectionReasons = reasons + "تم تجميد المفاوضات لمدة 4 أيام.",
                history = updatedHistory,
            )
        }

        val gap = (targetMin - effectiveOffer).coerceAtLeast(1)
        val counterTerms = terms.copy(
            upfrontFee = (terms.upfrontFee + (gap * 0.72).roundToInt()).coerceAtLeast(1),
            installmentsTotal = max(terms.installmentsTotal, (gap * 0.28).roundToInt()),
            sellOnPct = if (player.age <= 24 && terms.sellOnPct < 15) 15 else terms.sellOnPct,
        )
        updatedHistory.add(
            NegotiationMessage(
                "النادي",
                "عرض مضاد: نطلب ${counterTerms.upfrontFee}م مقدم" +
                    (if (counterTerms.installmentsTotal > 0) " + ${counterTerms.installmentsTotal}م أقساط" else "") +
                    (if (counterTerms.sellOnPct > 0) " + ${counterTerms.sellOnPct}% إعادة بيع." else "."),
                isRejection = true,
            )
        )
        return state to session.copy(
            clubTerms = terms,
            clubCounterTerms = counterTerms,
            clubPatience = nextPatience,
            roundCount = session.roundCount + 1,
            rejectionReasons = reasons,
            history = updatedHistory,
        )
    }

    fun acceptClubCounter(session: NegotiationSession): NegotiationSession {
        val counter = session.clubCounterTerms ?: return session
        return session.copy(
            stage = NegotiationStage.PLAYER_AGENT,
            clubTerms = counter,
            clubCounterTerms = null,
            rejectionReasons = emptyList(),
            history = session.history + NegotiationMessage("أنت", "تم قبول العرض المضاد من ${session.sellerClubName} — نبدأ مفاوضات الوكيل واللاعب.", isAccepted = true),
        )
    }

    fun submitPlayerContract(
        state: GameState,
        session: NegotiationSession,
        contract: PlayerContractTerms,
    ): Pair<GameState, NegotiationSession> {
        if (session.stage != NegotiationStage.PLAYER_AGENT) return state to session
        val found = resolveSellerAndPlayer(state, session)
            ?: return state to session.copy(stage = NegotiationStage.FAILED, rejectionReasons = listOf("اللاعب لم يعد متاحاً."))
        val (player, _, _) = found

        val myRep = session.buyerReputation
        val sellerRep = session.sellerReputation
        val myTier = WorldTransferCatalog.leagueTierOf(state.leagueSlug)
        val sellerTier = WorldTransferCatalog.leagueTierOf(session.sellerLeagueSlug)
        val myCont = myClubPlaysContinental(state)
        val reasons = mutableListOf<String>()

        val repGap = myRep - sellerRep
        val tierGap = myTier - sellerTier
        val unhappy = player.isUnhappy || player.happiness < 60
        val ambition = when {
            player.trait.contains("طموح") || player.trait.contains("الكبيرة") -> 1.15f
            player.trait.contains("هادي") -> 0.94f
            else -> 1.0f
        }
        val expectedWage = max(0.1f, session.estimatedWage * session.agentPersona.greedFactor * contract.squadRole.wageMult *
            (if (myCont) 0.96f else 1.08f) *
            (if (repGap < -8) 1.35f else 1.0f))

        // Hard realism gate: Small club trying to sign a star!
        val isHugeStarForClub = player.rating >= myRep + 9 || (repGap <= -14 && player.rating >= 78) || tierGap <= -2
        val compellingReason = (contract.wage >= expectedWage * 1.85f) ||
            (player.age >= 32 && contract.wage >= expectedWage * 1.35f) ||
            (unhappy && player.contractYears <= 1 && contract.squadRole == SquadRole.STAR)
        if (isHugeStarForClub && !compellingReason) {
            reasons.add("الفارق الكبير في سمعة النادي ومستوى الدوري يجعل ${GameEngine.shortName(player.name)} يرفض الانتقال حالياً.")
            if (!myCont) reasons.add("اللاعب يريد المشاركة في بطولة قارية/أوروبية كبرى.")
            reasons.add("لا يمكن إقناع نجم بهذا الحجم إلا براتب استثنائي (${String.format("%.1f", expectedWage * 1.9f)}م+) ودور نجم الفريق.")
            val nextPat = (session.agentPatience - 30).coerceAtLeast(0)
            return state to session.copy(
                stage = if (nextPat <= 0) NegotiationStage.FAILED else NegotiationStage.PLAYER_AGENT,
                playerTerms = contract,
                agentPatience = nextPat,
                rejectionReasons = reasons,
                history = session.history + NegotiationMessage("الوكيل", reasons.first(), isRejection = true),
            )
        }

        // Check individual contract components
        val wageRatio = contract.wage / max(0.1f, expectedWage)
        val wantSignOn = ((expectedWage * 0.65f * ambition * 10f).roundToInt() / 10f).coerceAtLeast(0.1f)
        val wantAgentFee = ((expectedWage * 0.45f * session.agentPersona.greedFactor * 10f).roundToInt() / 10f).coerceAtLeast(0.1f)
        val wantsBigRole = player.rating >= myRep - 2 && player.age in 22..31

        if (wageRatio < 0.90f) reasons.add("الراتب المعروض أقل من توقعات اللاعب (يطلب ~${String.format("%.1f", expectedWage)}م).")
        if (contract.signingBonus < wantSignOn * 0.70f) reasons.add("مكافأة التوقيع ضعيفة (يطلب ~${String.format("%.1f", wantSignOn)}م).")
        if (contract.agentFee < wantAgentFee * 0.70f) reasons.add("عمولة الوكيل ${session.agentPersona.name} أقل من المطلوب (~${String.format("%.1f", wantAgentFee)}م).")
        if (wantsBigRole && contract.squadRole.ordinal >= SquadRole.ROTATION.ordinal) {
            reasons.add("اللاعب يرفض دور التدوير/البديل ويريد دوراً أساسياً مضموناً.")
        }
        if (player.age >= 32 && contract.years < 2) reasons.add("اللاعب المخضرم يفضّل الاستقرار بعقد لا يقل عن موسمين.")
        if (TransferPromise.CONTINENTAL in contract.promises && !myCont) {
            reasons.add("لا يمكنك تقديم وعد اللعب القاري لأن النادي ليس مشاركاً قارياً حالياً.")
        }
        val cashNeededNow = (if (session.clubTerms.dealType == DealType.LOAN) session.clubTerms.loanFee else session.clubTerms.upfrontFee) +
            (contract.signingBonus + contract.agentFee).roundToInt()
        if (cashNeededNow > state.money) {
            reasons.add("الميزانية لا تكفي لدفع المقدم + مكافأة التوقيع + عمولة الوكيل (${ValuationEngine.formatEuroInt(cashNeededNow)}).")
        }
        val wageBud = ValuationEngine.effectiveWageBudget(state)
        val wageUsed = ValuationEngine.squadAnnualWageBill(state.myTeam.players)
        val annualCost = if (session.clubTerms.dealType == DealType.LOAN) {
            contract.wage.toDouble() * (session.clubTerms.loanWageSplitPct / 100.0)
        } else {
            contract.wage.toDouble()
        }
        if (wageBud > 0.0 && wageUsed + annualCost > wageBud * 1.15) {
            val remWage = (wageBud - wageUsed).coerceAtLeast(0.0)
            reasons.add("راتب اللاعب يتجاوز ميزانية الرواتب المتاحة حالياً (${ValuationEngine.formatEuro(remWage)} سنوياً).")
        }

        if (reasons.isEmpty()) {
            return finalizeTransferDeal(state, session, contract)
        }

        val nextPatience = (session.agentPatience - 20).coerceAtLeast(0)
        if (nextPatience <= 0) {
            val worsened = EconomyEngine.updateAgentRelationship(
                state = state.copy(lockedOutPlayerDays = state.lockedOutPlayerDays + (session.playerId to state.currentDay + 4)),
                agentName = session.agentPersona.name,
                trustDelta = -9,
                dealDone = false,
                walkAway = true,
                outcome = "انهيار مفاوضات ${session.playerName}",
            )
            return worsened to session.copy(
                stage = NegotiationStage.FAILED,
                playerTerms = contract,
                agentPatience = 0,
                playerCounterTerms = null,
                rejectionReasons = reasons + "انهارت المفاوضات مع الوكيل مؤقتاً (4 أيام) وتأثرت علاقتك به.",
                history = session.history + NegotiationMessage("الوكيل", "انسحبنا من المفاوضات بسبب عدم تلبية مطالب موكلي.", isRejection = true),
            )
        }

        val counter = contract.copy(
            wage = ((max(contract.wage, expectedWage) * 10f).roundToInt() / 10f),
            signingBonus = max(contract.signingBonus, wantSignOn),
            agentFee = max(contract.agentFee, wantAgentFee),
            squadRole = if (wantsBigRole) SquadRole.STARTER else contract.squadRole,
            releaseClause = if (player.age <= 24 && repGap < 8 && contract.releaseClause == 0) (session.askingPrice * 1.65).roundToInt() else contract.releaseClause,
        )
        return state to session.copy(
            playerTerms = contract,
            playerCounterTerms = counter,
            agentPatience = nextPatience,
            rejectionReasons = reasons,
            history = session.history + NegotiationMessage(
                "الوكيل",
                "طلب مضاد من ${session.agentPersona.name}: راتب ${String.format("%.1f", counter.wage)}م • توقيع ${String.format("%.1f", counter.signingBonus)}م • عمولة ${String.format("%.1f", counter.agentFee)}م.",
                isRejection = true,
            ),
        )
    }

    fun acceptPlayerCounter(state: GameState, session: NegotiationSession): Pair<GameState, NegotiationSession> {
        val counter = session.playerCounterTerms ?: return state to session
        return finalizeTransferDeal(state, session, counter)
    }

    private fun finalizeTransferDeal(
        state: GameState,
        session: NegotiationSession,
        contract: PlayerContractTerms,
    ): Pair<GameState, NegotiationSession> {
        val found = resolveSellerAndPlayer(state, session)
            ?: return state to session.copy(stage = NegotiationStage.FAILED, rejectionReasons = listOf("تعذر إتمام الصفقة."))
        val (player, _, _) = found
        val terms = session.clubTerms
        val extrasCost = (contract.signingBonus + contract.agentFee).roundToInt()
        val upfrontCost = (if (terms.dealType == DealType.LOAN) terms.loanFee else terms.upfrontFee) + extrasCost

        if (upfrontCost > state.money) {
            return state to session.copy(
                rejectionReasons = listOf("السيولة غير كافية لدفع المقدم والعمولات ($upfrontCost م مقابل ${state.money} م).")
            )
        }

        // Handle Pre-Agreement when transfer window is closed
        if (!state.isTransferWindowOpen) {
            val pending = PendingTransfer(
                id = UUID.randomUUID().toString(),
                player = player.copy(
                    annualWage = contract.wage,
                    contractYears = contract.years,
                    releaseClause = contract.releaseClause,
                    squadRole = contract.squadRole,
                    promisedLabel = contract.promises.firstOrNull()?.shortLabel.orEmpty(),
                ),
                fromClubId = session.sellerClubId,
                fromClubName = session.sellerClubName,
                toClubName = state.myTeam.club,
                terms = terms,
                contract = contract,
                arrivesOnWindow = "النافذة القادمة",
            )
            val updated = state.copy(
                money = state.money - upfrontCost,
                pendingTransfers = listOf(pending) + state.pendingTransfers,
                news = (listOf("📝 اتفاق مسبق: ${player.name} ينضم عند فتح القيد القادم!") + state.news).take(15),
            )
            return updated to session.copy(
                stage = NegotiationStage.COMPLETED,
                playerTerms = contract,
                dealSummaryNote = "اتفاق مسبق مكتمل! سينضم ${player.name} تلقائياً عند فتح فترة القيد القادمة.",
                history = session.history + NegotiationMessage("الوكيل", "تم توقيع الاتفاق المسبق بنجاح!", isAccepted = true),
            )
        }

        // Immediate execution: move player persistently from seller -> myTeam (+ exchanged players reverse!)
        val exchanged = if (terms.dealType == DealType.EXCHANGE_CASH) {
            state.myTeam.players.filter { it.id in terms.exchangePlayerIds }
        } else emptyList()

        val usedNums = state.myTeam.players.map { it.shirtNumber }.toSet()
        val shirt = (1..99).firstOrNull { it !in usedNums && it >= 12 } ?: (1..99).firstOrNull { it !in usedNums } ?: 33
        val signedPlayer = player.copy(
            shirtNumber = shirt,
            contractYears = if (terms.dealType == DealType.LOAN) 1 else contract.years.coerceIn(1, 5),
            fitness = 100,
            outMatches = 0,
            satOutCount = 0,
            annualWage = contract.wage,
            releaseClause = contract.releaseClause,
            squadRole = contract.squadRole,
            happiness = 86,
            isUnhappy = false,
            isTransferListed = false,
            isLoanedIn = terms.dealType == DealType.LOAN,
            parentClubId = if (terms.dealType == DealType.LOAN) session.sellerClubId else "",
            parentClubName = if (terms.dealType == DealType.LOAN) session.sellerClubName else "",
            promisedLabel = contract.promises.firstOrNull()?.shortLabel.orEmpty(),
        )

        var newTeams = state.teams.map { t ->
            when {
                t.id == state.myTeam.id -> {
                    val kept = t.players.filterNot { ep -> exchanged.any { it.id == ep.id } }
                    t.copy(players = kept + signedPlayer)
                }
                session.sellerClubId.startsWith("l:") && t.id == session.sellerClubNumericId -> {
                    val kept = t.players.filterNot { it.id == player.id }
                    t.copy(players = kept + exchanged)
                }
                else -> t
            }
        }
        val newWorldClubs = state.worldClubs.map { wc ->
            if (!session.sellerClubId.startsWith("l:") && wc.id == session.sellerClubId) {
                val kept = wc.players.filterNot { it.id == player.id }
                wc.copy(players = kept + exchanged)
            } else wc
        }

        // Track installments, clauses & inbound loans
        val nextInstallments = state.activeInstallments.toMutableList()
        if (terms.dealType != DealType.LOAN && terms.installmentsTotal > 0) {
            nextInstallments.add(
                0,
                InstallmentObligation(
                    id = UUID.randomUUID().toString(),
                    playerName = player.name,
                    counterpartyClub = session.sellerClubName,
                    amountPerSeason = max(1, (terms.installmentsTotal / max(1, terms.installmentSeasons))),
                    remainingSeasons = terms.installmentSeasons.coerceIn(2, 3),
                    isPayable = true,
                )
            )
        }
        val nextClauses = state.activeClauses.toMutableList()
        if (terms.sellOnPct > 0 || terms.buyBackClause > 0 || terms.addOnAmount > 0) {
            nextClauses.add(
                0,
                ActiveTransferClause(
                    id = UUID.randomUUID().toString(),
                    playerId = signedPlayer.id,
                    playerName = signedPlayer.name,
                    counterpartyClub = session.sellerClubName,
                    sellOnPct = terms.sellOnPct,
                    buyBackFee = terms.buyBackClause,
                    addOnAmount = terms.addOnAmount,
                    isSellingClubClause = true,
                )
            )
        }
        val nextInbound = state.inboundLoans.toMutableList()
        if (terms.dealType == DealType.LOAN) {
            nextInbound.add(
                0,
                InboundLoanContract(
                    player = signedPlayer,
                    parentClubId = session.sellerClubId,
                    parentClubName = session.sellerClubName,
                    matchesRemaining = terms.loanMatches,
                    totalMatches = terms.loanMatches,
                    wageSplitPct = terms.loanWageSplitPct,
                    buyOption = terms.loanBuyOption,
                    buyFee = terms.loanBuyFee,
                    minMinutesPct = terms.loanMinMinutesPct,
                    allowRecall = terms.loanAllowRecall,
                )
            )
        }

        val clausesTxt = buildList {
            if (terms.installmentsTotal > 0) add("أقساط ${terms.installmentsTotal}م")
            if (terms.addOnAmount > 0) add("مكافآت ${terms.addOnAmount}م")
            if (terms.sellOnPct > 0) add("إعادة بيع ${terms.sellOnPct}%")
            if (terms.buyBackClause > 0) add("إعادة شراء ${terms.buyBackClause}م")
            if (contract.releaseClause > 0) add("شرط جزائي ${contract.releaseClause}م")
            if (terms.dealType == DealType.LOAN && terms.loanBuyOption != LoanBuyOption.NONE) add("${terms.loanBuyOption.label} ${terms.loanBuyFee}م")
        }.joinToString(" • ")

        val exNote = if (exchanged.isNotEmpty()) "+ تبادل ${exchanged.joinToString { GameEngine.shortName(it.name) }}" else ""
        val totalFee = if (terms.dealType == DealType.LOAN) terms.loanFee else terms.upfrontFee + terms.installmentsTotal
        val rec = TransferRecord(
            playerName = signedPlayer.name,
            fromClub = session.sellerClubName,
            toClub = state.myTeam.club,
            fee = totalFee,
            wage = contract.wage,
            years = contract.years,
            isIncoming = true,
            season = state.season,
            round = state.round + 1,
            dealType = terms.dealType,
            clausesSummary = clausesTxt,
            isAiTransfer = false,
            exchangeNote = exNote,
        )
        val headline = "✍️ ${terms.dealType.label}: ${signedPlayer.name} ينضم من ${session.sellerClubName} ($totalFee م)!"
        val nextInbox = listOf(
            InboxMessage(
                id = UUID.randomUUID().toString(),
                sender = "المدير الرياضي",
                title = "تمت صفقة ${GameEngine.shortName(signedPlayer.name)}",
                body = "انضم ${signedPlayer.name} (${signedPlayer.posCode}) من ${session.sellerClubName} (${terms.dealType.label}).\n" +
                    "المقدم والعمولات المدفوعة فوراً: $upfrontCost م • الراتب: ${String.format("%.1f", contract.wage)}م • الدور: ${contract.squadRole.label}." +
                    (if (clausesTxt.isNotBlank()) "\nالبنود: $clausesTxt" else ""),
                category = InboxCategory.SQUAD,
                day = state.currentDay,
                season = state.season,
                isRead = false,
            )
        ) + state.inbox

        val baseUpdated = state.copy(
            teams = newTeams,
            worldClubs = newWorldClubs,
            money = (state.money - upfrontCost).coerceAtLeast(0),
            morale = min(100, state.morale + 2),
            news = (listOf(headline) + state.news).take(18),
            inbox = nextInbox.take(45),
            transferHistory = (listOf(rec) + state.transferHistory).take(80),
            shortlistIds = state.shortlistIds - signedPlayer.id,
            activeInstallments = nextInstallments,
            activeClauses = nextClauses,
            inboundLoans = nextInbound,
            scoutingAssignments = state.scoutingAssignments.filterNot { it.playerId == signedPlayer.id },
        )
        val (withImpact, rx) = EconomyEngine.recordTransferImpact(
            state = baseUpdated,
            player = signedPlayer,
            feeMillions = upfrontCost,
            fairValue = session.askingPrice.coerceAtLeast(1),
            isIncoming = true,
            counterpartyClub = session.sellerClubName,
            counterpartyLeague = session.sellerLeagueName,
            isRivalDeal = session.isRivalClub,
            isDeadlineDay = state.isDeadlineDay,
            agentName = session.agentPersona.name,
            dealTypeLabel = terms.dealType.label,
        )
        val withRecord = LivingWorldEngine.checkTransferRecord(
            state = withImpact,
            playerName = signedPlayer.name,
            toClub = state.myTeam.club,
            fee = totalFee,
        )
        return withRecord to session.copy(
            stage = NegotiationStage.COMPLETED,
            playerTerms = contract,
            playerCounterTerms = null,
            rejectionReasons = emptyList(),
            dealSummaryNote = "تم التعاقد مع ${signedPlayer.name} (#$shirt)! الإدارة: ${rx.boardGrade} | الجماهير: ${rx.fanGrade}. $clausesTxt",
            history = session.history + NegotiationMessage(
                "الوكيل",
                "مبروك! وقّع ${signedPlayer.name} لنادي ${state.myTeam.club}. تقييم الإدارة: ${rx.boardGrade} • الجماهير: ${rx.fanGrade}.",
                isAccepted = true,
            ),
        )
    }

    // ---- AI World Market & Incoming Offers ----

    fun processDailyAiTransfers(state: GameState, random: Random = Random.Default): Pair<GameState, List<String>> {
        if (!state.isTransferWindowOpen) return state to emptyList()
        val news = mutableListOf<String>()
        var teams = state.teams
        var worldClubs = state.worldClubs
        val history = state.transferHistory.toMutableList()
        val incoming = state.incomingOffers.toMutableList()
        val inbox = state.inbox.toMutableList()

        // 1) Process AI-to-AI persistent transfers (1 transfer roughly every 2-3 days)
        if (random.nextDouble() < 0.45 && teams.size >= 3) {
            val leagueSellers = teams.filter { it.id != state.myTeam.id && it.players.size >= 14 }
            val seller = leagueSellers.randomOrNull(random)
            val buyers = teams.filter { it.id != state.myTeam.id && it.id != seller?.id }
            val buyer = buyers.randomOrNull(random)
            if (seller != null && buyer != null) {
                val p = seller.players.filter { cand ->
                    cand.age <= 32 && buyer.players.none { bp ->
                        bp.id == cand.id || bp.name.trim().equals(cand.name.trim(), ignoreCase = true)
                    }
                }.randomOrNull(random)
                if (p != null) {
                    val fee = max(1, (GameEngine.playerPrice(p) * (0.85 + random.nextDouble() * 0.30)).roundToInt())
                    teams = teams.map { t ->
                        when (t.id) {
                            seller.id -> t.copy(players = t.players.filterNot { it.id == p.id })
                            buyer.id -> t.copy(players = t.players + p.copy(happiness = 76, isTransferListed = false))
                            else -> t
                        }
                    }
                    history.add(
                        0,
                        TransferRecord(
                            playerName = p.name,
                            fromClub = seller.club,
                            toClub = buyer.club,
                            fee = fee,
                            wage = expectedWageFor(p),
                            years = 3,
                            isIncoming = false,
                            season = state.season,
                            round = state.round + 1,
                            dealType = DealType.PERMANENT,
                            isAiTransfer = true,
                        )
                    )
                    news.add("🌍 صفقة عالمية: ${GameEngine.shortName(p.name)} من ${seller.club} إلى ${buyer.club} ($fee م)")
                }
            }
        }
        // Occasional worldwide club-to-club transfer
        if (random.nextDouble() < 0.32 && worldClubs.size >= 2) {
            val sellerWc = worldClubs.filter { it.players.size >= 6 }.randomOrNull(random)
            val buyerWc = worldClubs.filter { it.id != sellerWc?.id && it.reputation >= (sellerWc?.reputation ?: 0) - 10 }.randomOrNull(random)
            if (sellerWc != null && buyerWc != null) {
                val p = sellerWc.players.filter { cand ->
                    (!cand.isRealPlayer || cand.isUnhappy || random.nextDouble() < 0.35) &&
                        buyerWc.players.none { bp ->
                            bp.id == cand.id || bp.name.trim().equals(cand.name.trim(), ignoreCase = true)
                        }
                }.randomOrNull(random)
                if (p != null) {
                    val fee = max(1, (GameEngine.playerPrice(p) * (0.9 + random.nextDouble() * 0.25)).roundToInt())
                    worldClubs = worldClubs.map { wc ->
                        when (wc.id) {
                            sellerWc.id -> wc.copy(players = wc.players.filterNot { it.id == p.id })
                            buyerWc.id -> wc.copy(players = wc.players + p.copy(happiness = 78))
                            else -> wc
                        }
                    }
                    history.add(
                        0,
                        TransferRecord(
                            playerName = p.name,
                            fromClub = sellerWc.name,
                            toClub = buyerWc.name,
                            fee = fee,
                            wage = expectedWageFor(p, buyerWc.financialPower),
                            years = 4,
                            isIncoming = false,
                            season = state.season,
                            round = state.round + 1,
                            dealType = DealType.PERMANENT,
                            isAiTransfer = true,
                        )
                    )
                    news.add("🌐 سوق العالم: ${GameEngine.shortName(p.name)} ينتقل إلى ${buyerWc.name} ($fee م)")
                }
            }
        }

        // 2) Occasional rich incoming bid for one of MY players (Permanent, Loan, or Exchange!)
        if (incoming.size < 4 && random.nextDouble() < 0.32) {
            val offer = generateRichIncomingOffer(state.copy(teams = teams, worldClubs = worldClubs), incoming, random)
            if (offer != null) {
                incoming.add(0, offer)
                news.add("💼 عرض ${offer.dealType.shortLabel} من ${offer.buyerClubName} لـ ${GameEngine.shortName(offer.playerName)}")
                inbox.add(
                    0,
                    InboxMessage(
                        id = UUID.randomUUID().toString(),
                        sender = "المدير الرياضي",
                        title = "عرض رسمي (${offer.dealType.shortLabel}): ${GameEngine.shortName(offer.playerName)}",
                        body = "قدّم ${offer.buyerClubName} عرضاً (${offer.dealType.label}) بقيمة ${offer.offeredFee}م مقابل ${offer.playerName}.",
                        category = InboxCategory.SQUAD,
                        day = state.currentDay + 1,
                        season = state.season,
                        isRead = false,
                        isUrgent = true,
                    )
                )
            }
        }

        return state.copy(
            teams = teams,
            worldClubs = worldClubs,
            transferHistory = history.take(80),
            incomingOffers = incoming,
            inbox = inbox.take(40),
        ) to news
    }

    fun generateOfferForListedPlayer(
        state: GameState,
        playerId: String,
        forceLoan: Boolean = false,
        random: Random = Random.Default,
    ): IncomingOffer? {
        val target = state.myTeam.players.firstOrNull { it.id == playerId } ?: return null
        if (target.isLoanedIn) return null
        val useWorld = state.worldClubs.isNotEmpty() && random.nextDouble() < 0.55
        val (buyerId, buyerName, buyerLeague) = if (useWorld) {
            val wc = state.worldClubs.filter { it.reputation >= target.rating - 12 }.randomOrNull(random)
                ?: state.worldClubs.random(random)
            Triple(wc.id, wc.name, wc.leagueName)
        } else {
            val other = state.teams.filter { it.id != state.myTeam.id }.randomOrNull(random) ?: return null
            Triple("l:${other.id}", other.club, state.leagueName)
        }
        val fairVal = if (target.marketValueMillions > 0.0) target.marketValueMillions
        else ValuationEngine.calculatePlayerValueMillions(target, state.leagueSlug, myClubReputation(state), 1)
        val wantAsk = if (target.askingPriceMillions > 0.0) target.askingPriceMillions else fairVal
        val isLoan = forceLoan || (target.isLoanListed && !target.isTransferListed)
        return if (isLoan) {
            val loanFee = (fairVal * (0.06 + random.nextDouble() * 0.08)).coerceAtLeast(0.05)
            val cleanFee = if (loanFee < 1.0) (loanFee * 100.0).roundToInt() / 100.0 else (loanFee * 10.0).roundToInt() / 10.0
            val split = target.loanWageSplitPct.coerceIn(30, 100)
            val buyOpt = target.loanBuyOption
            val buyFee = if (buyOpt == LoanBuyOption.NONE) 0.0
            else (target.loanBuyFeeMillions.takeIf { it > 0.0 } ?: (fairVal * 1.05))
            IncomingOffer(
                id = UUID.randomUUID().toString(),
                playerId = target.id,
                playerName = target.name,
                posCode = target.posCode,
                rating = target.rating,
                buyerClubName = buyerName,
                offeredFee = max(1, cleanFee.roundToInt()),
                offeredFeeMillions = cleanFee,
                expiresRound = state.round + 3,
                buyerClubId = buyerId,
                buyerLeagueName = buyerLeague,
                dealType = DealType.LOAN,
                loanWageSplitPct = split,
                loanBuyOption = buyOpt,
                loanBuyFee = if (buyFee > 0.0) max(1, buyFee.roundToInt()) else 0,
                durationMatches = target.loanDurationMatches.coerceIn(6, 30),
                minPlayingTimePct = target.loanMinPlayingTimePct.coerceIn(20, 90),
            )
        } else {
            val offerRaw = (min(wantAsk, fairVal * 1.15) * (0.82 + random.nextDouble() * 0.18)).coerceAtLeast(0.05)
            val cleanFee = if (offerRaw < 1.0) (offerRaw * 100.0).roundToInt() / 100.0 else (offerRaw * 10.0).roundToInt() / 10.0
            IncomingOffer(
                id = UUID.randomUUID().toString(),
                playerId = target.id,
                playerName = target.name,
                posCode = target.posCode,
                rating = target.rating,
                buyerClubName = buyerName,
                offeredFee = max(1, cleanFee.roundToInt()),
                offeredFeeMillions = cleanFee,
                expiresRound = state.round + 3,
                buyerClubId = buyerId,
                buyerLeagueName = buyerLeague,
                dealType = DealType.PERMANENT,
                installments = if (cleanFee >= 6.0 && random.nextBoolean()) max(1, (cleanFee * 0.25).roundToInt()) else 0,
                sellOnPct = if (target.age <= 24) 10 else 0,
            )
        }
    }

    fun generateRichIncomingOffer(
        state: GameState,
        existing: List<IncomingOffer> = state.incomingOffers,
        random: Random = Random.Default,
    ): IncomingOffer? {
        if (state.myTeam.players.size <= 15) return null
        val already = existing.map { it.playerId }.toSet()
        // Strongly prioritize players explicitly listed for transfer or loan by the user!
        val listedCandidates = state.myTeam.players.filter {
            it.id !in already && !it.isLoanedIn && (it.isTransferListed || it.isLoanListed)
        }
        if (listedCandidates.isNotEmpty()) {
            val picked = listedCandidates.random(random)
            return generateOfferForListedPlayer(state, picked.id, forceLoan = picked.isLoanListed && !picked.isTransferListed, random = random)
        }
        val candidates = state.myTeam.players.filter { it.id !in already && it.name != state.captainName && !it.isLoanedIn }
        if (candidates.isEmpty()) return null
        val target = candidates.random(random)
        val useWorld = state.worldClubs.isNotEmpty() && random.nextDouble() < 0.55
        val (buyerId, buyerName, buyerLeague) = if (useWorld) {
            val wc = state.worldClubs.filter { it.reputation >= target.rating - 10 }.randomOrNull(random)
                ?: state.worldClubs.random(random)
            Triple(wc.id, wc.name, wc.leagueName)
        } else {
            val other = state.teams.filter { it.id != state.myTeam.id }.randomOrNull(random) ?: return null
            Triple("l:${other.id}", other.club, state.leagueName)
        }
        val baseDouble = if (target.marketValueMillions > 0.0) target.marketValueMillions
        else ValuationEngine.calculatePlayerValueMillions(target, state.leagueSlug, myClubReputation(state), 1)
        val basePrice = max(1, baseDouble.roundToInt())
        val roll = random.nextDouble()
        val dealType = when {
            target.age <= 23 && roll < 0.25 -> DealType.LOAN
            roll < 0.42 -> DealType.EXCHANGE_CASH
            else -> DealType.PERMANENT
        }
        return when (dealType) {
            DealType.LOAN -> {
                val loanDouble = (baseDouble * 0.10).coerceAtLeast(0.05)
                val cleanLoan = if (loanDouble < 1.0) (loanDouble * 100.0).roundToInt() / 100.0 else (loanDouble * 10.0).roundToInt() / 10.0
                IncomingOffer(
                    id = UUID.randomUUID().toString(),
                    playerId = target.id,
                    playerName = target.name,
                    posCode = target.posCode,
                    rating = target.rating,
                    buyerClubName = buyerName,
                    offeredFee = max(1, cleanLoan.roundToInt()),
                    offeredFeeMillions = cleanLoan,
                    expiresRound = state.round + 3,
                    buyerClubId = buyerId,
                    buyerLeagueName = buyerLeague,
                    dealType = DealType.LOAN,
                    loanWageSplitPct = listOf(50, 75, 100).random(random),
                    loanBuyOption = if (random.nextBoolean()) LoanBuyOption.OPTIONAL else LoanBuyOption.NONE,
                    loanBuyFee = (baseDouble * 1.1).roundToInt(),
                    durationMatches = 14,
                    minPlayingTimePct = 50,
                )
            }
            DealType.EXCHANGE_CASH -> {
                val exDouble = (baseDouble * 0.65).coerceAtLeast(0.05)
                val cleanEx = if (exDouble < 1.0) (exDouble * 100.0).roundToInt() / 100.0 else (exDouble * 10.0).roundToInt() / 10.0
                IncomingOffer(
                    id = UUID.randomUUID().toString(),
                    playerId = target.id,
                    playerName = target.name,
                    posCode = target.posCode,
                    rating = target.rating,
                    buyerClubName = buyerName,
                    offeredFee = max(1, cleanEx.roundToInt()),
                    offeredFeeMillions = cleanEx,
                    expiresRound = state.round + 3,
                    buyerClubId = buyerId,
                    buyerLeagueName = buyerLeague,
                    dealType = DealType.EXCHANGE_CASH,
                    exchangePlayerName = RealisticNames.generateNameAndNation(state.leagueSlug, emptySet(), random).first,
                    exchangePlayerRating = (target.rating - random.nextInt(1, 5)).coerceIn(58, 86),
                )
            }
            else -> {
                val permDouble = (baseDouble * (0.88 + random.nextDouble() * 0.28)).coerceAtLeast(0.05)
                val cleanPerm = if (permDouble < 1.0) (permDouble * 100.0).roundToInt() / 100.0 else (permDouble * 10.0).roundToInt() / 10.0
                IncomingOffer(
                    id = UUID.randomUUID().toString(),
                    playerId = target.id,
                    playerName = target.name,
                    posCode = target.posCode,
                    rating = target.rating,
                    buyerClubName = buyerName,
                    offeredFee = max(1, cleanPerm.roundToInt()),
                    offeredFeeMillions = cleanPerm,
                    expiresRound = state.round + 3,
                    buyerClubId = buyerId,
                    buyerLeagueName = buyerLeague,
                    dealType = DealType.PERMANENT,
                    installments = if (basePrice >= 8 && random.nextBoolean()) max(1, basePrice / 4) else 0,
                    sellOnPct = if (target.age <= 24) 10 else 0,
                )
            }
        }
    }

    fun activatePendingTransfersIfWindowOpen(state: GameState): Pair<GameState, List<String>> {
        if (!state.isTransferWindowOpen || state.pendingTransfers.isEmpty()) return state to emptyList()
        val news = mutableListOf<String>()
        var teams = state.teams
        var worldClubs = state.worldClubs
        val history = state.transferHistory.toMutableList()
        for (pt in state.pendingTransfers) {
            val signed = pt.player.copy(fitness = 100, outMatches = 0, satOutCount = 0)
            teams = teams.map { t ->
                when {
                    t.id == state.myTeam.id -> t.copy(players = t.players + signed)
                    pt.fromClubId == "l:${t.id}" -> t.copy(players = t.players.filterNot { it.id == pt.player.id })
                    else -> t
                }
            }
            worldClubs = worldClubs.map { wc ->
                if (wc.id == pt.fromClubId) wc.copy(players = wc.players.filterNot { it.id == pt.player.id }) else wc
            }
            history.add(
                0,
                TransferRecord(
                    playerName = signed.name,
                    fromClub = pt.fromClubName,
                    toClub = pt.toClubName,
                    fee = pt.terms.upfrontFee + pt.terms.installmentsTotal,
                    wage = pt.contract.wage,
                    years = pt.contract.years,
                    isIncoming = true,
                    season = state.season,
                    round = state.round + 1,
                    dealType = pt.terms.dealType,
                    clausesSummary = "انضمام رسمي من اتفاق مسبق",
                )
            )
            news.add("✅ اكتمل الاتفاق المسبق: ${signed.name} انضم رسمياً للفريق!")
        }
        return state.copy(
            teams = teams,
            worldClubs = worldClubs,
            pendingTransfers = emptyList(),
            transferHistory = history.take(80),
        ) to news
    }

    fun exerciseInboundLoanBuy(state: GameState, playerId: String): Pair<GameState, String> {
        val loan = state.inboundLoans.firstOrNull { it.player.id == playerId } ?: return state to "الإعارة غير موجودة"
        if (loan.buyOption == LoanBuyOption.NONE) return state to "لا يوجد خيار شراء لهذا اللاعب"
        if (state.money < loan.buyFee) return state to "الميزانية لا تكفي لتفعيل خيار الشراء (${loan.buyFee}م)"
        val updatedTeams = state.teams.map { t ->
            if (t.id == state.myTeam.id) {
                t.copy(players = t.players.map { p ->
                    if (p.id == playerId) p.copy(isLoanedIn = false, parentClubId = "", parentClubName = "", contractYears = 3) else p
                })
            } else t
        }
        val rec = TransferRecord(
            playerName = loan.player.name,
            fromClub = loan.parentClubName,
            toClub = state.myTeam.club,
            fee = loan.buyFee,
            wage = loan.player.annualWage,
            years = 3,
            isIncoming = true,
            season = state.season,
            round = state.round + 1,
            dealType = DealType.PERMANENT,
            clausesSummary = "تفعيل خيار الشراء",
        )
        return state.copy(
            teams = updatedTeams,
            money = state.money - loan.buyFee,
            inboundLoans = state.inboundLoans.filterNot { it.player.id == playerId },
            transferHistory = (listOf(rec) + state.transferHistory).take(80),
            news = (listOf("✍️ تم تفعيل خيار شراء ${loan.player.name} نهائياً (${ValuationEngine.formatEuroInt(loan.buyFee)})!") + state.news).take(15),
        ) to "تم شراء ${GameEngine.shortName(loan.player.name)} نهائياً (-${ValuationEngine.formatEuroInt(loan.buyFee)})"
    }

    fun returnInboundLoan(state: GameState, playerId: String): Pair<GameState, String> {
        val loan = state.inboundLoans.firstOrNull { it.player.id == playerId }
            ?: return state to "الإعارة غير موجودة"
        if (loan.buyOption == LoanBuyOption.MANDATORY) {
            return state to "لا يمكن إنهاء الإعارة مبكراً لأنها تتضمن بند شراء إلزامي."
        }
        val returnedPlayer = loan.player.copy(
            isLoanedIn = false,
            parentClubId = "",
            parentClubName = "",
        )
        val updatedTeams = state.teams.map { t ->
            when {
                t.id == state.myTeam.id -> t.copy(players = t.players.filterNot { it.id == playerId })
                t.id.toString() == loan.parentClubId || t.club == loan.parentClubName ->
                    if (t.players.none { it.id == playerId }) t.copy(players = t.players + returnedPlayer) else t
                else -> t
            }
        }
        val updatedWorldClubs = state.worldClubs.map { wc ->
            if (wc.id == loan.parentClubId || wc.name == loan.parentClubName) {
                if (wc.players.none { it.id == playerId }) wc.copy(players = wc.players + returnedPlayer) else wc
            } else wc
        }
        val rec = TransferRecord(
            playerName = loan.player.name,
            fromClub = state.myTeam.club,
            toClub = loan.parentClubName,
            fee = 0,
            wage = 0f,
            years = 0,
            isIncoming = false,
            season = state.season,
            round = state.round + 1,
            dealType = DealType.LOAN,
            clausesSummary = "إنهاء إعارة وإعادة اللاعب",
        )
        return state.copy(
            teams = updatedTeams,
            worldClubs = updatedWorldClubs,
            inboundLoans = state.inboundLoans.filterNot { it.player.id == playerId },
            transferHistory = (listOf(rec) + state.transferHistory).take(80),
            news = (listOf("↩️ تمت إعادة المعار ${loan.player.name} إلى ناديه ${loan.parentClubName}.") + state.news).take(15),
        ) to "تمت إعادة ${GameEngine.shortName(loan.player.name)} إلى ${loan.parentClubName}"
    }

    fun processSeasonInstallments(state: GameState): Pair<GameState, List<String>> {
        if (state.activeInstallments.isEmpty()) return state to emptyList()
        var money = state.money
        val remaining = mutableListOf<InstallmentObligation>()
        val news = mutableListOf<String>()
        for (inst in state.activeInstallments) {
            if (inst.isPayable) {
                money = (money - inst.amountPerSeason).coerceAtLeast(0)
                news.add("💳 سداد قسط صفقة ${GameEngine.shortName(inst.playerName)} (-${inst.amountPerSeason}م)")
            } else {
                money += inst.amountPerSeason
                news.add("💰 تحصيل قسط بيع ${GameEngine.shortName(inst.playerName)} (+${inst.amountPerSeason}م)")
            }
            if (inst.remainingSeasons > 1) {
                remaining.add(inst.copy(remainingSeasons = inst.remainingSeasons - 1))
            }
        }
        return state.copy(money = money, activeInstallments = remaining) to news
    }
}
