package com.example.data.engine

import com.example.data.model.DepthHealth
import com.example.data.model.GameState
import com.example.data.model.PlannerEntrySource
import com.example.data.model.PlannerFit
import com.example.data.model.Player
import com.example.data.model.SquadPlannerEntry
import com.example.data.model.SquadPlannerPositionRow
import com.example.data.model.SquadPlannerSnapshot
import kotlin.math.roundToInt

/**
 * Pure, read-only Squad Planner engine computing a 3-season depth chart per position
 * directly from GameState without modifying saved data.
 */
object SquadPlannerEngine {

    private data class PositionMeta(
        val code: String,
        val labelAr: String,
        val groupAr: String,
    )

    private val POSITION_CATALOG: List<PositionMeta> = listOf(
        PositionMeta("GK", "حارس مرمى", "حراسة"),
        PositionMeta("RB", "ظهير أيمن", "دفاع"),
        PositionMeta("RWB", "جناح دفاعي أيمن", "دفاع"),
        PositionMeta("CB", "قلب دفاع", "دفاع"),
        PositionMeta("LB", "ظهير أيسر", "دفاع"),
        PositionMeta("LWB", "جناح دفاعي أيسر", "دفاع"),
        PositionMeta("DM", "ارتكاز دفاعي", "وسط"),
        PositionMeta("CM", "وسط محوري", "وسط"),
        PositionMeta("AM", "صانع ألعاب", "وسط"),
        PositionMeta("RM", "وسط أيمن", "وسط"),
        PositionMeta("LM", "وسط أيسر", "وسط"),
        PositionMeta("RW", "جناح أيمن", "هجوم"),
        PositionMeta("LW", "جناح أيسر", "هجوم"),
        PositionMeta("SS", "مهاجم ثانٍ", "هجوم"),
        PositionMeta("ST", "مهاجم صريح", "هجوم"),
    )

    fun buildSnapshot(state: GameState, seasonOffset: Int): SquadPlannerSnapshot {
        val safeOffset = seasonOffset.coerceIn(0, 2)
        val formation = GameConstants.FORMATIONS[state.formationIndex.coerceIn(GameConstants.FORMATIONS.indices)]
        val activeSlotCounts = formation.slotPosCodes
            .map { PositionSystemEngine.normalizePosCode(it) }
            .groupingBy { it }
            .eachCount()

        val teamPlayers = state.myTeam.players
        val loanedOut = state.loanedOut
        val youthSquad = state.youthSquad

        // Show all positions in the active formation PLUS core tactical positions and any occupied position
        val coreSet = setOf("GK", "RB", "CB", "LB", "DM", "CM", "AM", "RW", "LW", "ST")
        val occupiedPositions = buildSet {
            addAll(activeSlotCounts.keys)
            addAll(coreSet)
            teamPlayers.forEach { add(PositionSystemEngine.normalizePosCode(it.posCode)) }
            loanedOut.forEach { add(PositionSystemEngine.normalizePosCode(it.player.posCode)) }
        }

        val rows = POSITION_CATALOG
            .filter { it.code in occupiedPositions }
            .map { meta ->
                val slotsNeeded = activeSlotCounts[meta.code] ?: 0
                val entries = mutableListOf<SquadPlannerEntry>()

                // 1) First-team squad members who naturally or secondarily play this position
                teamPlayers.forEachIndexed { idx, p ->
                    val fit = resolveFit(p, meta.code) ?: return@forEachIndexed
                    val projAge = p.age + safeOffset
                    val projRating = projectRating(p, safeOffset)
                    val remainingYears = p.contractYears - safeOffset
                    val isLoanedInDeparting = p.isLoanedIn && safeOffset >= 1
                    val isContractExpired = !p.isLoanedIn && remainingYears <= 0
                    val isDeparting = isLoanedInDeparting || isContractExpired
                    val isExpiringNow = !p.isLoanedIn && remainingYears == 1
                    val ageThreshold = if (meta.code == "GK") 36 else 34
                    val note = when {
                        p.isLoanedIn && safeOffset >= 1 -> "ينتهي استعارته (${p.parentClubName.ifBlank { "ناديه" }})"
                        p.isLoanedIn -> "معار من ${p.parentClubName.ifBlank { "نادٍ آخر" }}"
                        else -> ""
                    }
                    entries.add(
                        SquadPlannerEntry(
                            playerId = p.id,
                            playerIndex = idx,
                            name = p.name,
                            source = PlannerEntrySource.FIRST_TEAM,
                            fit = fit,
                            primaryPosCode = PositionSystemEngine.normalizePosCode(p.posCode),
                            projectedAge = projAge,
                            projectedRating = projRating,
                            currentRating = p.rating,
                            potential = maxOf(p.potential, p.rating),
                            contractYearsLeft = remainingYears.coerceAtLeast(0),
                            isExpiringThisSeason = isExpiringNow,
                            isDepartingByThen = isDeparting,
                            isLoanedIn = p.isLoanedIn,
                            isAgeRisk = projAge >= ageThreshold,
                            originClubNote = note,
                        )
                    )
                }

                // 2) Returning loaned-out players (available from seasonOffset >= 1)
                if (safeOffset >= 1) {
                    loanedOut.forEach { loan ->
                        val p = loan.player
                        val fit = resolveFit(p, meta.code) ?: return@forEach
                        val projAge = p.age + safeOffset
                        val projRating = projectLoaneeRating(p, safeOffset)
                        val remainingYears = (p.contractYears - safeOffset).coerceAtLeast(0)
                        val isContractExpired = remainingYears <= 0
                        entries.add(
                            SquadPlannerEntry(
                                playerId = p.id,
                                playerIndex = -1,
                                name = p.name,
                                source = PlannerEntrySource.LOAN_RETURN,
                                fit = fit,
                                primaryPosCode = PositionSystemEngine.normalizePosCode(p.posCode),
                                projectedAge = projAge,
                                projectedRating = projRating,
                                currentRating = p.rating,
                                potential = maxOf(p.potential, p.rating),
                                contractYearsLeft = remainingYears,
                                isExpiringThisSeason = remainingYears == 1,
                                isDepartingByThen = isContractExpired,
                                isLoanedIn = false,
                                isAgeRisk = projAge >= if (meta.code == "GK") 36 else 34,
                                originClubNote = "عائد من ${loan.destinationClub}",
                            )
                        )
                    }
                }

                // 3) Top youth prospects matching this position (shown for seasonOffset >= 1, or if primary gap exists)
                youthSquad.forEach { y ->
                    val p = y.player
                    val fit = resolveFit(p, meta.code) ?: return@forEach
                    val showYouth = safeOffset >= 1 || fit == PlannerFit.PRIMARY
                    if (!showYouth) return@forEach
                    val projAge = p.age + safeOffset
                    val projRating = projectYouthRating(p, safeOffset)
                    entries.add(
                        SquadPlannerEntry(
                            playerId = p.id,
                            playerIndex = -1,
                            name = p.name,
                            source = PlannerEntrySource.YOUTH_PROSPECT,
                            fit = fit,
                            primaryPosCode = PositionSystemEngine.normalizePosCode(p.posCode),
                            projectedAge = projAge,
                            projectedRating = projRating,
                            currentRating = p.rating,
                            potential = maxOf(p.potential, p.rating),
                            contractYearsLeft = (p.contractYears).coerceAtLeast(2),
                            isExpiringThisSeason = false,
                            isDepartingByThen = false,
                            isLoanedIn = false,
                            isAgeRisk = false,
                            originClubNote = "أكاديمية (${y.scoutGrade})",
                        )
                    )
                }

                // Sort: non-departing first, primary before secondary, first team > loan return > youth, highest projected rating
                val sortedEntries = entries.sortedWith(
                    compareBy<SquadPlannerEntry>(
                        { if (it.isDepartingByThen) 1 else 0 },
                        { if (it.fit == PlannerFit.PRIMARY) 0 else 1 },
                        {
                            when (it.source) {
                                PlannerEntrySource.FIRST_TEAM -> 0
                                PlannerEntrySource.LOAN_RETURN -> 1
                                PlannerEntrySource.YOUTH_PROSPECT -> 2
                            }
                        },
                        { -it.projectedRating },
                    )
                )

                val availableNonYouth = sortedEntries.filter { !it.isDepartingByThen && it.source != PlannerEntrySource.YOUTH_PROSPECT }
                val departingCount = sortedEntries.count { it.isDepartingByThen && it.source == PlannerEntrySource.FIRST_TEAM }
                val returningCount = sortedEntries.count { it.source == PlannerEntrySource.LOAN_RETURN && !it.isDepartingByThen }
                val youthCount = sortedEntries.count { it.source == PlannerEntrySource.YOUTH_PROSPECT }

                val starterTarget = if (slotsNeeded > 0) slotsNeeded else 1
                val idealDepth = starterTarget * 2

                val hasExpiringStarter = availableNonYouth
                    .take(starterTarget)
                    .any { it.isExpiringThisSeason || (it.isLoanedIn && safeOffset == 0) }

                val health = when {
                    availableNonYouth.isEmpty() && slotsNeeded > 0 -> DepthHealth.CRITICAL
                    availableNonYouth.isEmpty() -> DepthHealth.THIN
                    availableNonYouth.size < idealDepth && slotsNeeded > 0 -> DepthHealth.THIN
                    hasExpiringStarter -> DepthHealth.CONTRACT_RISK
                    availableNonYouth.size < idealDepth -> DepthHealth.THIN
                    else -> DepthHealth.COVERED
                }

                SquadPlannerPositionRow(
                    posCode = meta.code,
                    labelAr = meta.labelAr,
                    groupAr = meta.groupAr,
                    isInActiveFormation = slotsNeeded > 0,
                    slotsInFormation = slotsNeeded,
                    health = health,
                    entries = sortedEntries,
                    activeCount = availableNonYouth.size,
                    departingCount = departingCount,
                    returningLoaneesCount = returningCount,
                    youthProspectsCount = youthCount,
                )
            }

        // Deduplicated global KPI counts across unique players
        val expiringUnique = teamPlayers.count { p ->
            !p.isLoanedIn && (p.contractYears - safeOffset) <= 1 && (p.contractYears - safeOffset) >= 0
        }
        val departingLoansUnique = if (safeOffset >= 1) teamPlayers.count { it.isLoanedIn } else 0
        val returningLoaneesUnique = if (safeOffset >= 1) loanedOut.size else 0
        val youthUnique = youthSquad.size

        val seasonLabel = when (safeOffset) {
            0 -> "الموسم الحالي (${state.season})"
            1 -> "الموسم القادم (${state.season + 1})"
            else -> "بعد موسمين (${state.season + 2})"
        }

        return SquadPlannerSnapshot(
            seasonOffset = safeOffset,
            seasonNumber = state.season + safeOffset,
            seasonLabelAr = seasonLabel,
            formationName = formation.name,
            positions = rows,
            coveredCount = rows.count { it.health == DepthHealth.COVERED },
            gapCount = rows.count { it.isInActiveFormation && (it.health == DepthHealth.CRITICAL || it.health == DepthHealth.THIN) },
            expiringContractsCount = expiringUnique,
            departingLoansInCount = departingLoansUnique,
            returningLoaneesCount = returningLoaneesUnique,
            youthProspectsCount = youthUnique,
        )
    }

    private fun resolveFit(player: Player, targetCode: String): PlannerFit? {
        val primary = PositionSystemEngine.normalizePosCode(player.posCode)
        if (primary == targetCode) return PlannerFit.PRIMARY
        val secondary = player.secondaryPosCodes.map { PositionSystemEngine.normalizePosCode(it) }
        if (targetCode in secondary) return PlannerFit.SECONDARY
        return null
    }

    private fun projectRating(player: Player, seasonOffset: Int): Int {
        if (seasonOffset == 0) return player.rating
        val pot = maxOf(player.potential, player.rating)
        val delta = when {
            player.age <= 21 -> (seasonOffset * 2.5).roundToInt()
            player.age <= 24 -> (seasonOffset * 1.4).roundToInt()
            player.age <= 28 -> 0
            player.age <= 31 -> if (seasonOffset >= 2) -1 else 0
            player.age <= 33 -> -seasonOffset
            else -> -(seasonOffset * 2)
        }
        return (player.rating + delta).coerceIn(45, maxOf(pot, player.rating).coerceAtMost(99))
    }

    private fun projectLoaneeRating(player: Player, seasonOffset: Int): Int {
        val pot = maxOf(player.potential, player.rating)
        val boost = if (player.age <= 23) seasonOffset * 2 else seasonOffset
        return (player.rating + boost).coerceIn(45, maxOf(pot, player.rating).coerceAtMost(99))
    }

    private fun projectYouthRating(player: Player, seasonOffset: Int): Int {
        val pot = maxOf(player.potential, player.rating + 4)
        val boost = if (seasonOffset == 0) 0 else seasonOffset * 3
        return (player.rating + boost).coerceIn(45, pot.coerceAtMost(99))
    }

    fun marketGroupForPosition(groupAr: String): String = when (groupAr) {
        "حراسة" -> "حارس"
        "دفاع" -> "دفاع"
        "وسط" -> "وسط"
        "هجوم" -> "هجوم"
        else -> "الكل"
    }
}
