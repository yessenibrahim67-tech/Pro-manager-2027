package com.example.data.engine

import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.data.model.Team
import kotlin.math.roundToInt

enum class PositionFamiliarity(
    val labelAr: String,
    val shortAr: String,
    val ratingMultiplier: Double,
    val minScore: Int,
) {
    NATURAL("طبيعي", "طبيعي", 1.00, 90),
    ACCOMPLISHED("متمكن", "متمكن", 0.95, 75),
    COMPETENT("مقبول", "مقبول", 0.88, 55),
    AWKWARD("غير مريح", "ضعيف", 0.78, 30),
    UNFAMILIAR("غريب", "غريب", 0.65, 0);

    val penaltyPct: Int get() = ((1.0 - ratingMultiplier) * 100.0).roundToInt()

    val isWarning: Boolean get() = this == AWKWARD || this == UNFAMILIAR

    companion object {
        fun fromScore(score: Int): PositionFamiliarity = when {
            score >= 90 -> NATURAL
            score >= 75 -> ACCOMPLISHED
            score >= 55 -> COMPETENT
            score >= 30 -> AWKWARD
            else -> UNFAMILIAR
        }
    }
}

data class PositionEvaluation(
    val slotPosCode: String,
    val score: Int, // 0..100
    val familiarity: PositionFamiliarity,
    val multiplier: Double,
    val penaltyPct: Int,
    val preferredFootNote: String = "",
)

data class LineupPositionWarning(
    val slotIndex: Int,
    val slotPosCode: String,
    val playerId: String,
    val playerName: String,
    val actualPosCode: String,
    val familiarity: PositionFamiliarity,
    val score: Int,
    val penaltyPct: Int,
)

object PositionSystemEngine {

    /**
     * Exact 15 canonical positions required by the Realism Upgrade Spec.
     */
    val CANONICAL_POSITIONS: List<String> = listOf(
        "GK", "RB", "LB", "CB", "RWB", "LWB",
        "DM", "CM", "AM", "RM", "LM", "RW", "LW", "SS", "ST",
    )

    val OUTFIELD_POSITIONS: List<String> = CANONICAL_POSITIONS.filter { it != "GK" }

    /**
     * Realistic 28-player position blueprint — never random, never by squad order.
     * Balanced coverage for 4-3-3, 4-4-2, and 3-5-2 (3 GK, 9 DEF, 9 MID, 7 ATT).
     */
    data class SquadTemplateSlot(
        val primaryPos: String,
        val secondaryPos: List<String>,
        val preferredFoot: String,
        val isStarterTier: Boolean,
        val isRotationTier: Boolean,
    )

    val BALANCED_SQUAD_TEMPLATE: List<SquadTemplateSlot> = listOf(
        // Starting XI (exact 4-3-3 natural fit)
        SquadTemplateSlot("GK", emptyList(), "يمين", isStarterTier = true, isRotationTier = false),
        SquadTemplateSlot("RB", listOf("RWB"), "يمين", isStarterTier = true, isRotationTier = false),
        SquadTemplateSlot("CB", listOf("DM"), "يمين", isStarterTier = true, isRotationTier = false),
        SquadTemplateSlot("CB", emptyList(), "شمال", isStarterTier = true, isRotationTier = false),
        SquadTemplateSlot("LB", listOf("LWB"), "شمال", isStarterTier = true, isRotationTier = false),
        SquadTemplateSlot("CM", listOf("AM"), "يمين", isStarterTier = true, isRotationTier = false),
        SquadTemplateSlot("DM", listOf("CM"), "يمين", isStarterTier = true, isRotationTier = false),
        SquadTemplateSlot("CM", listOf("DM"), "شمال", isStarterTier = true, isRotationTier = false),
        SquadTemplateSlot("RW", listOf("RM", "AM"), "شمال", isStarterTier = true, isRotationTier = false), // inverted inside forward
        SquadTemplateSlot("ST", listOf("SS"), "يمين", isStarterTier = true, isRotationTier = false),
        SquadTemplateSlot("LW", listOf("LM", "SS"), "يمين", isStarterTier = true, isRotationTier = false), // inverted inside forward
        // Key Rotation (9 players covering every line)
        SquadTemplateSlot("GK", emptyList(), "يمين", isStarterTier = false, isRotationTier = true),
        SquadTemplateSlot("RB", listOf("RWB", "RM"), "يمين", isStarterTier = false, isRotationTier = true),
        SquadTemplateSlot("CB", listOf("RB"), "يمين", isStarterTier = false, isRotationTier = true),
        SquadTemplateSlot("LB", listOf("LWB", "LM"), "شمال", isStarterTier = false, isRotationTier = true),
        SquadTemplateSlot("DM", listOf("CB"), "يمين", isStarterTier = false, isRotationTier = true),
        SquadTemplateSlot("CM", listOf("RM"), "يمين", isStarterTier = false, isRotationTier = true),
        SquadTemplateSlot("AM", listOf("SS", "CM"), "شمال", isStarterTier = false, isRotationTier = true),
        SquadTemplateSlot("RM", listOf("RW", "RWB"), "يمين", isStarterTier = false, isRotationTier = true),
        SquadTemplateSlot("ST", emptyList(), "شمال", isStarterTier = false, isRotationTier = true),
        // Squad Depth / Youth (8 players covering RWB/LWB/LM/SS/CB/DM/LW/GK)
        SquadTemplateSlot("GK", emptyList(), "شمال", isStarterTier = false, isRotationTier = false),
        SquadTemplateSlot("CB", listOf("LB"), "شمال", isStarterTier = false, isRotationTier = false),
        SquadTemplateSlot("RWB", listOf("RB", "RM"), "يمين", isStarterTier = false, isRotationTier = false),
        SquadTemplateSlot("LWB", listOf("LB", "LM"), "شمال", isStarterTier = false, isRotationTier = false),
        SquadTemplateSlot("LM", listOf("LW"), "شمال", isStarterTier = false, isRotationTier = false),
        SquadTemplateSlot("DM", listOf("CM"), "يمين", isStarterTier = false, isRotationTier = false),
        SquadTemplateSlot("SS", listOf("ST", "AM"), "يمين", isStarterTier = false, isRotationTier = false),
        SquadTemplateSlot("LW", listOf("RW"), "يمين", isStarterTier = false, isRotationTier = false),
    )

    private val LEGACY_ALIAS_MAP = mapOf(
        "CDM" to "DM",
        "CAM" to "AM",
        "CF" to "ST",
        "RCM" to "CM",
        "LCM" to "CM",
        "RCB" to "CB",
        "LCB" to "CB",
        "RF" to "RW",
        "LF" to "LW",
        "GK" to "GK",
    )

    fun normalizePosCode(raw: String): String {
        val up = raw.trim().uppercase()
        LEGACY_ALIAS_MAP[up]?.let { return it }
        return if (up in CANONICAL_POSITIONS) up else "CM"
    }

    fun groupForPosCode(code: String): String = when (normalizePosCode(code)) {
        "GK" -> "حارس"
        "CB", "RB", "LB", "RWB", "LWB" -> "دفاع"
        "DM", "CM", "AM", "RM", "LM" -> "وسط"
        "RW", "LW", "SS", "ST" -> "هجوم"
        else -> "وسط"
    }

    fun arabicLabelForPos(code: String): String = when (normalizePosCode(code)) {
        "GK" -> "حارس مرمى"
        "RB" -> "ظهير أيمن"
        "LB" -> "ظهير أيسر"
        "CB" -> "قلب دفاع"
        "RWB" -> "جناح دفاعي أيمن"
        "LWB" -> "جناح دفاعي أيسر"
        "DM" -> "ارتكاز دفاعي"
        "CM" -> "وسط محور"
        "AM" -> "صانع ألعاب"
        "RM" -> "وسط أيمن"
        "LM" -> "وسط أيسر"
        "RW" -> "جناح أيمن"
        "LW" -> "جناح أيسر"
        "SS" -> "مهاجم متأخر"
        "ST" -> "رأس حربة"
        else -> "وسط محور"
    }

    /**
     * Exact roles tailored to each of the 15 canonical positions.
     */
    fun rolesForPosition(code: String): List<String> = when (normalizePosCode(code)) {
        "GK" -> listOf("حارس تقليدي", "حارس ليبرو")
        "CB" -> listOf("مدافع صلب", "مدافع بنّاء", "مدافع قاطع")
        "RB", "LB" -> listOf("ظهير تقليدي", "ظهير دفاعي", "ظهير هجومي", "ظهير مقلوب")
        "RWB", "LWB" -> listOf("جناح دفاعي متكامل", "ظهير هجومي", "ظهير مقلوب")
        "DM" -> listOf("ارتكاز قاطع", "صانع ألعاب عميق", "محور مزدوج")
        "CM" -> listOf("بوكس تو بوكس", "صانع ألعاب", "ارتكاز قاطع", "محور متقدم")
        "AM" -> listOf("صانع ألعاب متقدم", "مهاجم وهمي", "وسط متقدم ضاغط")
        "RM", "LM" -> listOf("جناح تقليدي", "وسط عريض", "جناح مقلوب")
        "RW", "LW" -> listOf("مهاجم داخلي", "جناح تقليدي", "جناح صانع")
        "SS" -> listOf("مهاجم متأخر", "مهاجم وهمي", "مهاجم ضاغط")
        "ST" -> listOf("قنّاص", "مهاجم محطة", "مهاجم متحرك", "مهاجم ضاغط")
        else -> listOf("بوكس تو بوكس", "صانع ألعاب")
    }

    fun defaultRoleForPlayer(player: Player, slotPosCode: String): String {
        val pos = normalizePosCode(slotPosCode)
        val pass = player.attributes["تمرير"] ?: player.rating
        val def = player.attributes["دفاع"] ?: player.rating
        val foot = player.preferredFoot
        return when (pos) {
            "GK" -> if (pass >= 68) "حارس ليبرو" else "حارس تقليدي"
            "CB" -> if (pass >= 70 && pass >= def - 4) "مدافع بنّاء" else "مدافع صلب"
            "RB" -> if (foot == "شمال") "ظهير مقلوب" else if (pass >= 72) "ظهير هجومي" else "ظهير تقليدي"
            "LB" -> if (foot == "يمين") "ظهير مقلوب" else if (pass >= 72) "ظهير هجومي" else "ظهير تقليدي"
            "RWB", "LWB" -> "جناح دفاعي متكامل"
            "DM" -> if (pass >= 74) "صانع ألعاب عميق" else "ارتكاز قاطع"
            "CM" -> if (pass >= 76) "صانع ألعاب" else "بوكس تو بوكس"
            "AM" -> "صانع ألعاب متقدم"
            "RM" -> if (foot == "شمال") "جناح مقلوب" else "جناح تقليدي"
            "LM" -> if (foot == "يمين") "جناح مقلوب" else "جناح تقليدي"
            "RW" -> if (foot == "شمال" || foot == "الاتنين") "مهاجم داخلي" else "جناح تقليدي"
            "LW" -> if (foot == "يمين" || foot == "الاتنين") "مهاجم داخلي" else "جناح تقليدي"
            "SS" -> "مهاجم متأخر"
            "ST" -> if (player.heightCm >= 186) "مهاجم محطة" else if (player.attributes["سرعة"] ?: 70 >= 78) "مهاجم متحرك" else "قنّاص"
            else -> rolesForPosition(pos).first()
        }
    }

    /**
     * Positional closeness table (0..100 baseline familiarity when playing out of primary position).
     */
    private val ADJACENCY_SCORES: Map<String, Map<String, Int>> = mapOf(
        "GK" to emptyMap(),
        "RB" to mapOf("RWB" to 72, "RM" to 58, "CB" to 52, "LB" to 46, "DM" to 40, "RW" to 38),
        "LB" to mapOf("LWB" to 72, "LM" to 58, "CB" to 52, "RB" to 46, "DM" to 40, "LW" to 38),
        "CB" to mapOf("DM" to 56, "RB" to 48, "LB" to 48, "RWB" to 34, "LWB" to 34),
        "RWB" to mapOf("RB" to 74, "RM" to 68, "RW" to 56, "LWB" to 42, "CM" to 38),
        "LWB" to mapOf("LB" to 74, "LM" to 68, "LW" to 56, "RWB" to 42, "CM" to 38),
        "DM" to mapOf("CM" to 72, "CB" to 58, "AM" to 46, "RB" to 38, "LB" to 38),
        "CM" to mapOf("DM" to 70, "AM" to 70, "RM" to 54, "LM" to 54, "SS" to 42),
        "AM" to mapOf("CM" to 70, "SS" to 72, "RW" to 58, "LW" to 58, "RM" to 56, "LM" to 56, "ST" to 48, "DM" to 44),
        "RM" to mapOf("RW" to 74, "RWB" to 66, "AM" to 58, "CM" to 54, "LM" to 56, "RB" to 52, "LW" to 46),
        "LM" to mapOf("LW" to 74, "LWB" to 66, "AM" to 58, "CM" to 54, "RM" to 56, "LB" to 52, "RW" to 46),
        "RW" to mapOf("RM" to 74, "LW" to 62, "SS" to 58, "AM" to 58, "ST" to 52, "RWB" to 44),
        "LW" to mapOf("LM" to 74, "RW" to 62, "SS" to 58, "AM" to 58, "ST" to 52, "LWB" to 44),
        "SS" to mapOf("ST" to 74, "AM" to 72, "RW" to 58, "LW" to 58, "CM" to 42),
        "ST" to mapOf("SS" to 74, "RW" to 54, "LW" to 54, "AM" to 48),
    )

    fun isAdjacent(fromPos: String, toPos: String): Boolean {
        val a = normalizePosCode(fromPos)
        val b = normalizePosCode(toPos)
        return (ADJACENCY_SCORES[a]?.get(b) ?: 0) >= 55
    }

    /**
     * Evaluates a player's real familiarity, multiplier, and foot suitability for a given slot position.
     */
    fun evaluatePosition(player: Player, targetSlotPos: String): PositionEvaluation {
        val primary = normalizePosCode(player.posCode)
        val target = normalizePosCode(targetSlotPos)
        val secondaries = player.secondaryPosCodes.map { normalizePosCode(it) }.toSet()

        // Hard separation between goalkeeper and outfield
        if ((primary == "GK") != (target == "GK")) {
            return PositionEvaluation(
                slotPosCode = target,
                score = 5,
                familiarity = PositionFamiliarity.UNFAMILIAR,
                multiplier = 0.45,
                penaltyPct = 55,
                preferredFootNote = if (target == "GK") "لاعب ميدان في مركز الحراسة" else "حارس مرمى خارج منطقته",
            )
        }

        val baseScore = when {
            primary == target -> 100
            target in secondaries -> 88
            else -> ADJACENCY_SCORES[primary]?.get(target) ?: 18
        }
        val storedOverride = player.positionFamiliarityMap[target]
            ?: player.positionFamiliarityMap.entries.firstOrNull { normalizePosCode(it.key) == target }?.value
        val finalScore = maxOf(baseScore, storedOverride ?: 0).coerceIn(0, 100)
        val fam = PositionFamiliarity.fromScore(finalScore)

        val footNote = when {
            player.preferredFoot != "يمين" && player.preferredFoot != "شمال" -> ""
            target in listOf("RB", "RWB", "RM") && player.preferredFoot == "شمال" -> "قدم عكسية (يميل للعمق)"
            target in listOf("LB", "LWB", "LM") && player.preferredFoot == "يمين" -> "قدم عكسية (يميل للعمق)"
            target == "RW" && player.preferredFoot == "شمال" -> "قدم مثالية لمهاجم داخلي"
            target == "LW" && player.preferredFoot == "يمين" -> "قدم مثالية لمهاجم داخلي"
            else -> ""
        }

        return PositionEvaluation(
            slotPosCode = target,
            score = finalScore,
            familiarity = fam,
            multiplier = fam.ratingMultiplier,
            penaltyPct = fam.penaltyPct,
            preferredFootNote = footNote,
        )
    }

    fun slotPosCodesForFormation(formationIndex: Int): List<String> {
        val form = GameConstants.FORMATIONS[formationIndex.coerceIn(GameConstants.FORMATIONS.indices)]
        return if (form.slotPosCodes.size == 11) {
            form.slotPosCodes.map { normalizePosCode(it) }
        } else {
            listOf("GK", "RB", "CB", "CB", "LB", "CM", "DM", "CM", "RW", "ST", "LW")
        }
    }

    /**
     * Scans the current Starting XI against the selected formation's slot positions
     * and returns out-of-position warnings ordered by severity.
     */
    fun analyzeLineupWarnings(team: Team, formationIndex: Int): List<LineupPositionWarning> {
        val slotCodes = slotPosCodesForFormation(formationIndex)
        val starters = team.players.take(11)
        val warnings = mutableListOf<LineupPositionWarning>()
        starters.forEachIndexed { idx, p ->
            val slotPos = slotCodes.getOrElse(idx) { "CM" }
            val eval = evaluatePosition(p, slotPos)
            if (eval.familiarity.isWarning) {
                warnings.add(
                    LineupPositionWarning(
                        slotIndex = idx,
                        slotPosCode = slotPos,
                        playerId = p.id,
                        playerName = p.name,
                        actualPosCode = normalizePosCode(p.posCode),
                        familiarity = eval.familiarity,
                        score = eval.score,
                        penaltyPct = eval.penaltyPct,
                    )
                )
            }
        }
        return warnings.sortedBy { it.score }
    }

    /**
     * Computes a player's suitability score for filling a specific formation slot.
     */
    fun slotFitScore(player: Player, slotPosCode: String): Double {
        val eval = evaluatePosition(player, slotPosCode)
        val fitFactor = 0.70 + 0.30 * (player.fitness / 100.0)
        val availFactor = if (player.outMatches > 0) 0.15 else 1.0
        val formFactor = 1.0 + (player.form - 6.5) * 0.02
        return player.rating * eval.multiplier * fitFactor * availFactor * formFactor
    }

    /**
     * Deterministic balanced AI / Assistant lineup optimizer.
     * Always assigns a GK to slot 0, balances defenders/midfielders/attackers strictly by position
     * familiarity & quality (never by squad order or random pick), then refines with 2-opt swaps.
     */
    fun bestBalancedLineup(team: Team, formationIndex: Int): List<Player> {
        val pool = team.players
        if (pool.size <= 1) return pool
        val slotCodes = slotPosCodesForFormation(formationIndex)
        val remaining = pool.toMutableList()
        val chosen = arrayOfNulls<Player>(slotCodes.size)

        // Assign scarcest slots first: GK first, then narrow/rare roles
        val slotOrder = slotCodes.indices.sortedBy { idx ->
            val pos = slotCodes[idx]
            when (pos) {
                "GK" -> 0
                "LB", "LWB", "RB", "RWB" -> 1
                "CB" -> 2
                "DM" -> 3
                "RW", "LW", "RM", "LM" -> 4
                "ST", "SS" -> 5
                else -> 6
            }
        }

        for (slotIdx in slotOrder) {
            if (remaining.isEmpty()) break
            val targetPos = slotCodes[slotIdx]
            val best = remaining.maxByOrNull { slotFitScore(it, targetPos) } ?: continue
            chosen[slotIdx] = best
            remaining.remove(best)
        }

        // 2-opt refinement across the selected XI to maximize total positional harmony
        val xi = chosen.filterNotNull().toMutableList()
        if (xi.size == 11) {
            var improved = true
            var passes = 0
            while (improved && passes < 6) {
                improved = false
                passes++
                for (i in 1 until 11) {
                    for (j in i + 1 until 11) {
                        val before = slotFitScore(xi[i], slotCodes[i]) + slotFitScore(xi[j], slotCodes[j])
                        val after = slotFitScore(xi[j], slotCodes[i]) + slotFitScore(xi[i], slotCodes[j])
                        if (after > before + 0.05) {
                            val tmp = xi[i]
                            xi[i] = xi[j]
                            xi[j] = tmp
                            improved = true
                        }
                    }
                }
            }
        }

        val sortedBench = remaining.sortedWith(
            compareBy<Player> { if (it.outMatches > 0) 1 else 0 }
                .thenBy { if (normalizePosCode(it.posCode) == "GK") 0 else 1 }
                .thenByDescending { it.rating }
        )
        return xi + sortedBench
    }

    /**
     * Retraining takes months: roughly 14-28 matchdays (~3.5 to 7 months) depending on
     * positional closeness, age, and coaching quality.
     */
    fun weeklyRetrainProgressGain(
        player: Player,
        targetPosCode: String,
        coachMultiplier: Float,
    ): Int {
        val primary = normalizePosCode(player.posCode)
        val target = normalizePosCode(targetPosCode)
        if ((primary == "GK") != (target == "GK")) return 0
        val closeness = ADJACENCY_SCORES[primary]?.get(target) ?: 18
        val closenessBonus = when {
            closeness >= 68 -> 1.35f // e.g., RB -> RWB or RM -> RW (~14-16 weeks)
            closeness >= 50 -> 1.05f // e.g., CB -> DM or CM -> AM (~19-22 weeks)
            else -> 0.72f            // distant position (~26-30 weeks / 6-7+ months)
        }
        val ageMult = when {
            player.age <= 21 -> 1.25f
            player.age <= 25 -> 1.05f
            player.age <= 29 -> 0.85f
            else -> 0.65f
        }
        return (4.5f * closenessBonus * ageMult * coachMultiplier).roundToInt().coerceIn(2, 9)
    }

    /**
     * Safe migration for legacy saves: normalizes CDM->DM, CAM->AM, CF->ST and keeps user overrides intact.
     */
    fun migratePlayerPositions(player: Player): Player {
        val verifiedApplied = VerifiedPositionsCatalog.applyVerifiedProfileIfMissing(player)
        val normPrimary = normalizePosCode(verifiedApplied.posCode)
        val normSecondaries = verifiedApplied.secondaryPosCodes
            .map { normalizePosCode(it) }
            .filter { it != normPrimary && it in CANONICAL_POSITIONS }
            .distinct()
        val normGroup = groupForPosCode(normPrimary)
        val normMap = LinkedHashMap<String, Int>()
        verifiedApplied.positionFamiliarityMap.forEach { (k, v) ->
            val nk = normalizePosCode(k)
            normMap[nk] = maxOf(normMap[nk] ?: 0, v.coerceIn(0, 100))
        }
        if (normPrimary == verifiedApplied.posCode &&
            normSecondaries == verifiedApplied.secondaryPosCodes &&
            normGroup == verifiedApplied.group &&
            normMap == verifiedApplied.positionFamiliarityMap
        ) {
            return verifiedApplied
        }
        return verifiedApplied.copy(
            posCode = normPrimary,
            group = normGroup,
            secondaryPosCodes = normSecondaries,
            positionFamiliarityMap = normMap,
        )
    }

    /**
     * Updates all players in an existing saved game with verified primary/secondary/foot data
     * without losing progress or overwriting user manual corrections.
     */
    fun migrateSavePositions(state: GameState): GameState {
        var changed = false
        val updatedTeams = state.teams.map { team ->
            val migratedPlayers = team.players.map { p ->
                val mp = migratePlayerPositions(p)
                if (mp !== p) changed = true
                mp
            }
            if (migratedPlayers.zip(team.players).any { (a, b) -> a !== b }) {
                team.copy(players = migratedPlayers)
            } else {
                team
            }
        }
        return if (changed) state.copy(teams = updatedTeams) else state
    }

    /**
     * Allows the manager to report and manually correct a player's primary/secondary positions
     * and preferred foot. Persisted in saves and tagged clearly as user-verified.
     */
    fun correctPlayerPosition(
        state: GameState,
        playerId: String,
        newPrimaryPos: String,
        newSecondaryPositions: List<String>,
        newPreferredFoot: String,
        reportNote: String,
    ): Pair<GameState, String> {
        val cleanPrimary = normalizePosCode(newPrimaryPos)
        val cleanSecondaries = newSecondaryPositions
            .map { normalizePosCode(it) }
            .filter { it != cleanPrimary && (cleanPrimary == "GK" || it != "GK") }
            .distinct()
            .take(4)
        val cleanFoot = when (newPreferredFoot) {
            "يمين", "شمال", "الاتنين" -> newPreferredFoot
            else -> "يمين"
        }

        var foundName = ""
        val updatedTeams = state.teams.map { team ->
            team.copy(
                players = team.players.map { p ->
                    if (p.id != playerId) p
                    else {
                        foundName = GameEngine.shortName(p.name)
                        val newMap = p.positionFamiliarityMap.toMutableMap().apply {
                            put(cleanPrimary, 100)
                            cleanSecondaries.forEach { sec ->
                                put(sec, maxOf(this[sec] ?: 0, 84))
                            }
                        }
                        p.copy(
                            posCode = cleanPrimary,
                            group = groupForPosCode(cleanPrimary),
                            secondaryPosCodes = cleanSecondaries,
                            preferredFoot = cleanFoot,
                            positionFamiliarityMap = newMap,
                            positionVerifiedByUser = true,
                            positionReportNote = reportNote.trim().take(180),
                        )
                    }
                }
            )
        }
        if (foundName.isEmpty()) return state to "تعذر العثور على اللاعب."
        val msg = "تم تصحيح وتوثيق مركز $foundName: ${arabicLabelForPos(cleanPrimary)} ($cleanPrimary)" +
            (if (cleanSecondaries.isNotEmpty()) " + ${cleanSecondaries.joinToString("/")}" else "")
        return state.copy(teams = updatedTeams) to msg
    }

    /**
     * Compact list of all 15 positions with familiarity evaluation for profile UI.
     */
    fun fullFamiliarityBreakdown(player: Player): List<PositionEvaluation> {
        val primary = normalizePosCode(player.posCode)
        val pool = if (primary == "GK") listOf("GK") else OUTFIELD_POSITIONS
        return pool
            .map { evaluatePosition(player, it) }
            .sortedByDescending { it.score }
    }
}
