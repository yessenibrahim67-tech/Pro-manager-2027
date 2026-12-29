package com.example.data.engine

import com.example.data.model.DataSourceTag
import com.example.data.model.GameState
import com.example.data.model.LeagueSquadComparisonReport
import com.example.data.model.Player
import com.example.data.model.Team
import com.example.data.model.WorldClub
import kotlin.math.roundToInt

/**
 * Realism Upgrade — Step 2: Complete Squads Engine
 * - Enforces one club per player globally across active league, world clubs & youth academy.
 * - Ensures unique valid shirt numbers (1..99) for every squad.
 * - Handles loan returns safely without duplicating players.
 * - Compares existing rosters against live fetched 2026/27 rosters (add missing, remove departed, keep loans).
 * - Reports before/after counts, reserve/youth depth, foreign/squad limit issues, source, date checked, and unverified items.
 */
object SquadAuditEngine {

    const val DEFAULT_DATE_CHECKED = "2026-12-29"

    /**
     * Ensures every player in a squad holds a unique shirt number in 1..99.
     * Goalkeepers prefer 1, 16, 23, 30; outfielders 2..11 (starters), reserves 12..40, youth 41..99.
     */
    fun ensureUniqueShirtNumbers(players: List<Player>): Pair<List<Player>, Int> {
        val used = mutableSetOf<Int>()
        var conflictsFixed = 0

        val gkPreferred = listOf(1, 16, 23, 30, 33, 40, 50)
        fun nextFree(candidates: IntRange): Int {
            for (n in candidates) if (n !in used) return n
            for (n in 1..99) if (n !in used) return n
            return 99
        }

        val updated = players.mapIndexed { idx, p ->
            val current = p.shirtNumber
            if (current in 1..99 && used.add(current)) {
                p
            } else {
                conflictsFixed++
                val chosen = when {
                    PositionSystemEngine.normalizePosCode(p.posCode) == "GK" ->
                        gkPreferred.firstOrNull { it !in used } ?: nextFree(12..99)
                    idx < 11 -> nextFree(2..11)
                    p.age <= 20 -> nextFree(41..99)
                    else -> nextFree(12..40)
                }
                used.add(chosen)
                p.copy(shirtNumber = chosen)
            }
        }
        return updated to conflictsFixed
    }

    /**
     * Counts duplicate shirt numbers or invalid numbers (<=0 or >99) inside a squad.
     */
    fun countShirtConflicts(players: List<Player>): Int {
        val seen = mutableSetOf<Int>()
        var conflicts = 0
        players.forEach { p ->
            if (p.shirtNumber !in 1..99 || !seen.add(p.shirtNumber)) conflicts++
        }
        return conflicts
    }

    /**
     * Counts global one-club-per-player violations across active league teams,
     * world clubs, and youth squad (same ID or same normalized name+posCode across clubs).
     */
    fun countGlobalOneClubViolations(state: GameState): Int {
        val seenIds = mutableSetOf<String>()
        val seenKeys = mutableSetOf<String>()
        var violations = 0

        state.teams.forEach { t ->
            t.players.forEach { p ->
                val idDup = !seenIds.add(p.id)
                val key = "${p.name.trim().lowercase()}|${PositionSystemEngine.normalizePosCode(p.posCode)}"
                val nameDup = !seenKeys.add(key)
                if (idDup || nameDup) violations++
            }
        }
        state.worldClubs.forEach { wc ->
            wc.players.forEach { p ->
                val idDup = !seenIds.add(p.id)
                val key = "${p.name.trim().lowercase()}|${PositionSystemEngine.normalizePosCode(p.posCode)}"
                val nameDup = !seenKeys.add(key)
                if (idDup || nameDup) violations++
            }
        }
        state.youthSquad.forEach { yp ->
            val p = yp.player
            val idDup = !seenIds.add(p.id)
            val key = "${p.name.trim().lowercase()}|${PositionSystemEngine.normalizePosCode(p.posCode)}"
            val nameDup = !seenKeys.add(key)
            if (idDup || nameDup) violations++
        }
        return violations
    }

    /**
     * Enforces strict ONE CLUB PER PLAYER across active league teams, world clubs, and youth academy.
     * Priority when deduplicating:
     *   1) Active league clubs before world clubs
     *   2) Loan destination club (`isLoanedIn == true`) before parent club
     *   3) Real-source players over estimated/generated
     *   4) Higher rating
     * Also guarantees unique IDs and unique shirt numbers across every repaired club.
     */
    fun enforceOneClubPerPlayer(state: GameState): Triple<GameState, Int, Int> {
        val usedIds = mutableSetOf<String>()
        val globalPlayerByNamePos = mutableMapOf<String, String>() // normKey -> ownerTag ("t:id" / "w:id" / "y")
        var dupesRemoved = 0
        var shirtFixedTotal = 0

        fun preferCandidate(candidate: Player, existing: Player): Boolean = when {
            candidate.isLoanedIn && !existing.isLoanedIn -> true
            !candidate.isLoanedIn && existing.isLoanedIn -> false
            candidate.dataSource == DataSourceTag.REAL && existing.dataSource != DataSourceTag.REAL -> true
            candidate.dataSource != DataSourceTag.REAL && existing.dataSource == DataSourceTag.REAL -> false
            else -> candidate.rating > existing.rating
        }

        // Pass 1: Determine single canonical winning club + player globally across ALL active league teams
        data class Winner(val teamId: Int, val player: Player)
        val winners = LinkedHashMap<String, Winner>()
        state.teams.forEach { team ->
            team.players.forEach { raw ->
                val norm = PositionSystemEngine.migratePlayerPositions(raw)
                val normKey = "${norm.name.trim().lowercase()}|${norm.posCode}"
                val prev = winners[normKey]
                if (prev == null || preferCandidate(norm, prev.player)) {
                    winners[normKey] = Winner(team.id, norm)
                }
            }
        }

        // Pass 2: Rebuild active league teams keeping only each player's canonical winning copy
        val keptActiveTeams = state.teams.map { team ->
            val kept = mutableListOf<Player>()
            val keptKeysInTeam = mutableSetOf<String>()
            team.players.forEach { raw ->
                val norm = PositionSystemEngine.migratePlayerPositions(raw)
                val normKey = "${norm.name.trim().lowercase()}|${norm.posCode}"
                val winner = winners[normKey]
                val isWinner = winner != null && winner.teamId == team.id &&
                    winner.player.id == norm.id && keptKeysInTeam.add(normKey)
                if (isWinner) {
                    globalPlayerByNamePos[normKey] = "t:${team.id}"
                    val uniquePlayer = if (usedIds.add(norm.id)) {
                        norm
                    } else {
                        dupesRemoved++
                        val newId = "t${team.id}_${kept.size}_${norm.posCode}_${norm.age}_${usedIds.size}"
                        usedIds.add(newId)
                        norm.copy(id = newId)
                    }
                    kept.add(uniquePlayer)
                } else {
                    dupesRemoved++
                }
            }
            team.copy(players = kept)
        }

        // Pass 3: Remove any player from worldClubs who already belongs to an active league team or another world club
        val cleanedWorldClubs = state.worldClubs.map { wc ->
            val filtered = mutableListOf<Player>()
            wc.players.forEach { raw ->
                val p = PositionSystemEngine.migratePlayerPositions(raw)
                val key = "${p.name.trim().lowercase()}|${p.posCode}"
                val existingOwner = globalPlayerByNamePos[key]
                val isIdTaken = p.id in usedIds
                if (existingOwner != null || isIdTaken) {
                    dupesRemoved++
                } else {
                    globalPlayerByNamePos[key] = "w:${wc.id}"
                    usedIds.add(p.id)
                    filtered.add(p)
                }
            }
            val (numbered, fixed) = ensureUniqueShirtNumbers(filtered)
            shirtFixedTotal += fixed
            wc.copy(players = numbered)
        }

        // Pass 4: Remove any youth player already promoted into first team or world clubs
        val cleanedYouth = state.youthSquad.filter { yp ->
            val key = "${yp.player.name.trim().lowercase()}|${PositionSystemEngine.normalizePosCode(yp.player.posCode)}"
            val dup = key in globalPlayerByNamePos || yp.player.id in usedIds
            if (dup) dupesRemoved++
            else {
                globalPlayerByNamePos[key] = "y"
                usedIds.add(yp.player.id)
            }
            !dup
        }

        // Pass 5: Validate min squad sizes (18 players, 2 GK) without introducing cross-club name or ID collisions
        val usedGlobalNames = globalPlayerByNamePos.keys.map { it.substringBefore("|") }.toMutableSet()
        val repairedTeams = EconomyEngine.validateAndRepairSquads(keptActiveTeams, state.leagueSlug).map { team ->
            val dedupFilled = team.players.mapIndexed { idx, p ->
                val norm = PositionSystemEngine.migratePlayerPositions(p)
                val normKey = "${norm.name.trim().lowercase()}|${norm.posCode}"
                val owner = globalPlayerByNamePos[normKey]
                val fixedPlayer = if (owner != null && owner != "t:${team.id}") {
                    // Rename filler collision created by validateAndRepairSquads
                    val regenerated = GameEngine.makePlayer(
                        norm.group,
                        (norm.rating - 2).coerceAtLeast(50),
                        (norm.rating + 2).coerceAtMost(75),
                        shirtNumber = norm.shirtNumber,
                        leagueSlug = state.leagueSlug,
                        usedNames = usedGlobalNames,
                    )
                    usedGlobalNames.add(regenerated.name.trim().lowercase())
                    val newKey = "${regenerated.name.trim().lowercase()}|${PositionSystemEngine.normalizePosCode(regenerated.posCode)}"
                    globalPlayerByNamePos[newKey] = "t:${team.id}"
                    regenerated
                } else {
                    globalPlayerByNamePos.putIfAbsent(normKey, "t:${team.id}")
                    usedGlobalNames.add(norm.name.trim().lowercase())
                    norm
                }
                if (owner == "t:${team.id}" || fixedPlayer.id !in usedIds) {
                    usedIds.add(fixedPlayer.id)
                    fixedPlayer
                } else {
                    val newId = "fill_${team.id}_${idx}_${usedIds.size}"
                    usedIds.add(newId)
                    fixedPlayer.copy(id = newId)
                }
            }
            val (numbered, fixed) = ensureUniqueShirtNumbers(dedupFilled)
            shirtFixedTotal += fixed
            team.copy(players = numbered)
        }

        val nextState = state.copy(
            teams = repairedTeams,
            worldClubs = cleanedWorldClubs,
            youthSquad = cleanedYouth,
        )
        return Triple(nextState, dupesRemoved, shirtFixedTotal)
    }

    /**
     * Checks active inbound loans and safely returns any expired loans (`matchesRemaining <= 0`)
     * to their parent club without leaving duplicate player entries.
     */
    fun processExpiredLoanReturns(state: GameState): Pair<GameState, Int> {
        val expired = state.inboundLoans.filter { it.matchesRemaining <= 0 }
        if (expired.isEmpty()) return state to 0
        var cur = state
        var returned = 0
        expired.forEach { loan ->
            val before = cur.inboundLoans.size
            val next = TransferEngine.returnInboundLoan(cur, loan.player.id).first
            if (next.inboundLoans.size < before) {
                cur = next
                returned++
            }
        }
        return cur to returned
    }

    /**
     * Full local squad repair + before/after comparison report persisted inside GameState.
     */
    fun repairAndAuditActiveLeague(
        state: GameState,
        dateChecked: String = DEFAULT_DATE_CHECKED,
    ): Pair<GameState, LeagueSquadComparisonReport> {
        val playersBefore = state.teams.sumOf { it.players.size }
        val (afterLoans, loansReturned) = processExpiredLoanReturns(state)
        val (deduped, dupesRemoved, shirtFixed) = enforceOneClubPerPlayer(afterLoans)
        val playersAfter = deduped.teams.sumOf { it.players.size }

        val report = buildLeagueReport(
            state = deduped,
            playersBefore = playersBefore,
            playersAfter = playersAfter,
            addedCount = (playersAfter - playersBefore).coerceAtLeast(0),
            removedCount = (playersBefore - playersAfter).coerceAtLeast(0),
            duplicatesResolved = dupesRemoved,
            shirtConflictsFixed = shirtFixed,
            loansReturned = loansReturned,
            sourceLabel = if (deduped.isRealCareer && deduped.teams.flatMap { it.players }.any { it.dataSource == DataSourceTag.REAL }) {
                "مصدر حي (مفحوص محلياً)"
            } else {
                "قاعدة مدمجة تقديرية (غير مُتحقّق لموسم 2026/27)"
            },
            dateChecked = dateChecked,
            isLiveVerified = deduped.isRealCareer && deduped.teams.flatMap { it.players }.any { it.dataSource == DataSourceTag.REAL },
        )

        val updatedReports = (listOf(report) + deduped.squadAuditReports.filterNot { it.leagueSlug == report.leagueSlug }).take(30)
        return deduped.copy(squadAuditReports = updatedReports) to report
    }

    /**
     * Compares an existing saved league's clubs against a freshly fetched official roster map
     * (clubName -> fetched players): adds missing players, removes departed players,
     * preserves user-loaned-in players until loan ends, enforces one club per player & unique shirts,
     * and records an honest before/after LeagueSquadComparisonReport.
     */
    fun compareAndApplyLeagueSync(
        state: GameState,
        leagueSlug: String,
        fetchedByClubName: Map<String, List<Player>>,
        sourceLabel: String,
        dateChecked: String = DEFAULT_DATE_CHECKED,
    ): Pair<GameState, LeagueSquadComparisonReport> {
        val playersBefore = state.teams.sumOf { it.players.size }
        var added = 0
        var removed = 0
        var shirtsFixed = 0

        val activeLoanedIds = state.inboundLoans.map { it.player.id }.toSet()
        val normFetched = fetchedByClubName.mapKeys { WorldCatalog.plain(it.key) }

        val updatedTeams = state.teams.map { team ->
            val remoteList = normFetched[WorldCatalog.plain(team.club)] ?: return@map team
            if (remoteList.isEmpty()) return@map team

            val currentByKey = team.players.associateBy {
                "${it.name.trim().lowercase()}|${PositionSystemEngine.normalizePosCode(it.posCode)}"
            }
            val remoteKeys = remoteList.map {
                "${it.name.trim().lowercase()}|${PositionSystemEngine.normalizePosCode(it.posCode)}"
            }.toSet()

            // Keep existing matching players (preserving user edits/stats/contract/manual position fix)
            val kept = mutableListOf<Player>()
            team.players.forEach { existing ->
                val key = "${existing.name.trim().lowercase()}|${PositionSystemEngine.normalizePosCode(existing.posCode)}"
                when {
                    key in remoteKeys -> kept.add(existing)
                    existing.isLoanedIn || existing.id in activeLoanedIds -> kept.add(existing)
                    existing.positionVerifiedByUser -> kept.add(existing)
                    else -> removed++
                }
            }

            // Add missing official players
            remoteList.forEach { remote ->
                val normPos = PositionSystemEngine.normalizePosCode(remote.posCode)
                val key = "${remote.name.trim().lowercase()}|$normPos"
                if (key !in currentByKey) {
                    added++
                    kept.add(
                        remote.copy(
                            posCode = normPos,
                            group = PositionSystemEngine.groupForPosCode(normPos),
                            dataSource = DataSourceTag.REAL,
                            isRealPlayer = true,
                        )
                    )
                }
            }

            val (numbered, fixed) = ensureUniqueShirtNumbers(kept)
            shirtsFixed += fixed
            team.copy(players = numbered)
        }

        val (deduped, dupesRemoved, dedupShirts) = enforceOneClubPerPlayer(state.copy(teams = updatedTeams))
        shirtsFixed += dedupShirts
        val playersAfter = deduped.teams.sumOf { it.players.size }

        val report = buildLeagueReport(
            state = deduped,
            playersBefore = playersBefore,
            playersAfter = playersAfter,
            addedCount = added,
            removedCount = removed,
            duplicatesResolved = dupesRemoved,
            shirtConflictsFixed = shirtsFixed,
            loansReturned = 0,
            sourceLabel = sourceLabel,
            dateChecked = dateChecked,
            isLiveVerified = true,
            extraUnverified = if (normFetched.size < state.teams.size) {
                listOf("تعذر التحقق من ${state.teams.size - normFetched.size} نادٍ في المصدر الخارجي")
            } else {
                emptyList()
            },
        )
        val updatedReports = (listOf(report) + deduped.squadAuditReports.filterNot { it.leagueSlug == leagueSlug }).take(30)
        return deduped.copy(squadAuditReports = updatedReports, isRealCareer = true) to report
    }

    /**
     * Builds the honest audit report for the active league using live counts, reserve/youth depth,
     * shirt-number conflicts, foreign-player limits, and squad registration limits.
     */
    fun buildLeagueReport(
        state: GameState,
        playersBefore: Int = state.teams.sumOf { it.players.size },
        playersAfter: Int = state.teams.sumOf { it.players.size },
        addedCount: Int = 0,
        removedCount: Int = 0,
        duplicatesResolved: Int = 0,
        shirtConflictsFixed: Int = 0,
        loansReturned: Int = 0,
        sourceLabel: String,
        dateChecked: String = DEFAULT_DATE_CHECKED,
        isLiveVerified: Boolean,
        extraUnverified: List<String> = emptyList(),
    ): LeagueSquadComparisonReport {
        val spec = LeaguePyramidEngine.ruleForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        val localKey = LeaguePyramidEngine.localNationalityKeyword(spec.countryCode)

        val foreignLimitIssues = state.teams.count { team ->
            if (localKey.isBlank()) false
            else team.players.count { p -> p.nationality.isNotBlank() && !p.nationality.contains(localKey, ignoreCase = true) } > spec.foreignPlayerLimit
        }
        val squadLimitIssues = state.teams.count { it.players.size > spec.squadLimit }
        val reserveYouthCount = state.youthSquad.size + state.teams.sumOf { t -> t.players.count { it.age <= 21 } }
        val activeLoansCount = state.inboundLoans.size + state.loanedOut.size + state.teams.sumOf { t -> t.players.count { it.isLoanedIn } }
        val remainingShirtConflicts = state.teams.sumOf { countShirtConflicts(it.players) }
        val remainingGlobalDupes = countGlobalOneClubViolations(state)

        val region = when {
            state.leagueSlug.startsWith("egy") || state.leagueSlug.isBlank() -> "مصر"
            WorldCatalog.CLUB_LEAGUES["أفريقيا"]?.contains(state.leagueSlug) == true -> "أفريقيا"
            else -> "العالم"
        }

        val unverified = buildList {
            if (!isLiveVerified) {
                add("قوائم وانتقالات وإعارات 2026/27 الرسمية لم يُتحقق منها خارجياً بعد")
            }
            if (!spec.isVerifiedStandard) {
                add("قيود الأجانب (${spec.foreignPlayerLimit}) وحد القائمة (${spec.squadLimit}) تقديرية حتى التحقق الرسمي")
            }
            if (remainingShirtConflicts > 0) add("$remainingShirtConflicts تعارض/نقص في أرقام القمصان")
            if (remainingGlobalDupes > 0) add("$remainingGlobalDupes لاعب مكرر عبر أكثر من نادٍ")
            if (foreignLimitIssues > 0) add("$foreignLimitIssues نادٍ يتجاوز حد الأجانب (${spec.foreignPlayerLimit})")
            if (squadLimitIssues > 0) add("$squadLimitIssues نادٍ يتجاوز حد القائمة (${spec.squadLimit})")
            addAll(extraUnverified)
        }

        return LeagueSquadComparisonReport(
            leagueSlug = state.leagueSlug.ifBlank { "egy.1" },
            leagueName = state.leagueName,
            region = region,
            clubCount = state.teams.size,
            playersBefore = playersBefore,
            playersAfter = playersAfter,
            addedCount = addedCount,
            removedCount = removedCount,
            loansActiveCount = activeLoansCount,
            loansReturnedCount = loansReturned,
            duplicatesResolvedCount = duplicatesResolved,
            shirtConflictsFixed = shirtConflictsFixed,
            reserveYouthCount = reserveYouthCount,
            foreignLimitIssues = foreignLimitIssues,
            squadLimitIssues = squadLimitIssues,
            sourceLabel = sourceLabel,
            dateChecked = dateChecked,
            isLiveVerified = isLiveVerified,
            unverifiedItems = unverified,
        )
    }

    /**
     * Quick helper summarizing foreign-player counts & limits for any club squad.
     */
    fun clubRegistrationSummary(state: GameState, team: Team): String {
        val spec = LeaguePyramidEngine.ruleForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        val localKey = LeaguePyramidEngine.localNationalityKeyword(spec.countryCode)
        val foreign = if (localKey.isBlank()) 0 else team.players.count {
            it.nationality.isNotBlank() && !it.nationality.contains(localKey, ignoreCase = true)
        }
        val u21 = team.players.count { it.age <= 21 }
        return "القائمة ${team.players.size}/${spec.squadLimit} • أجانب $foreign/${spec.foreignPlayerLimit} • شباب/رديف $u21"
    }
}
