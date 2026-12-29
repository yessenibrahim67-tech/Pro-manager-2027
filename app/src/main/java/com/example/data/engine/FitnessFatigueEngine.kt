package com.example.data.engine

import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.data.model.Team
import kotlin.math.roundToInt

/**
 * Realism Upgrade — Step 5: Separate Fitness, Accumulated Fatigue & Match Sharpness Engine.
 * - Condition (0..100): short-term match-day readiness.
 * - Accumulated Fatigue (0..100): long-term load built across congested weeks & high minutes.
 * - Match Sharpness (0..100): rhythm gained from playing, decays when resting too long.
 * - Influenced by minutes played, age, stamina, natural fitness, pressing, intensity, weather, travel & rest days.
 * - Per-player training intensity (0=rest, 1=light, 2=balanced, 3=heavy) & personal rest days.
 * - Sports science staff advice & AI rotation for tired starters.
 */
object FitnessFatigueEngine {

    val TRAINING_INTENSITY_LABELS = listOf("راحة كاملة", "خفيف", "متوازن", "مكثف")

    data class SportsScienceAdvice(
        val playerId: String,
        val playerName: String,
        val severity: String, // "high", "medium", "info"
        val message: String,
        val recommendedAction: String,
    )

    data class LateMatchPenalty(
        val paceMultiplier: Double,
        val concentrationMultiplier: Double,
    )

    private fun staminaFactor(p: Player): Double {
        val stam = (p.attributes["تحمل"] ?: p.attributes["بدنية"] ?: p.attributes["لياقة"] ?: 68).coerceIn(30, 99)
        return (1.28 - (stam / 160.0)).coerceIn(0.65, 1.15)
    }

    private fun ageFactor(age: Int): Double = when {
        age <= 22 -> 0.88
        age <= 27 -> 1.00
        age <= 30 -> 1.14
        age <= 33 -> 1.28
        else -> 1.44
    }

    /**
     * Applies realistic post-match physical load separating short-term condition,
     * long-term accumulated fatigue, and match sharpness.
     */
    fun applyPostMatchLoad(
        player: Player,
        minutesPlayed: Int,
        pressingLevel: Int = 2, // 0..4
        isAwayTravel: Boolean = false,
        harshWeather: Boolean = false,
        matchIntensity: Double = 1.0,
    ): Player {
        if (minutesPlayed <= 0) {
            return player.copy(matchSharpness = (player.matchSharpness - 2).coerceIn(35, 100))
        }
        val minRatio = (minutesPlayed.toDouble() / 90.0).coerceIn(0.05, 1.35)
        val pressMult = 0.86 + (pressingLevel.coerceIn(0, 4) * 0.08)
        val travelAdd = if (isAwayTravel) 3.5 else 0.0
        val weatherAdd = if (harshWeather) 4.0 else 0.0
        val mult = minRatio * ageFactor(player.age) * staminaFactor(player) * pressMult * matchIntensity

        val conditionDrop = (18.0 * mult + travelAdd + weatherAdd).roundToInt().coerceIn(2, 42)
        val fatigueGain = (7.5 * mult + if (isAwayTravel) 2.5 else 0.0 + if (harshWeather) 2.0 else 0.0).roundToInt().coerceIn(1, 22)
        val sharpnessGain = (minutesPlayed / 12.0).roundToInt().coerceIn(2, 10)

        val nextCondition = (player.condition - conditionDrop).coerceIn(20, 100)
        val nextFatigue = (player.accumulatedFatigue + fatigueGain).coerceIn(0, 100)
        val nextSharp = (player.matchSharpness + sharpnessGain).coerceIn(30, 100)

        return player.copy(
            condition = nextCondition,
            fitness = nextCondition, // keep legacy fitness synced
            accumulatedFatigue = nextFatigue,
            matchSharpness = nextSharp,
        )
    }

    /**
     * Daily recovery model: condition rebounds quickly, accumulated fatigue clears slower
     * and benefits strongly from personal rest days or reduced training intensity.
     */
    fun applyDailyRecovery(
        player: Player,
        isMatchDay: Boolean = false,
        coachBonus: Float = 1f,
    ): Player {
        if (isMatchDay) return player
        val isPersonalRest = player.personalRestDaysLeft > 0 || player.trainingIntensity == 0
        val restDaysLeft = (player.personalRestDaysLeft - 1).coerceAtLeast(0)

        val intensityCondDelta = when {
            isPersonalRest -> 9
            player.trainingIntensity == 1 -> 6
            player.trainingIntensity == 2 -> 4
            else -> 1 // heavy training limits short-term recovery
        }
        val intensityFatigueDelta = when {
            isPersonalRest -> -7
            player.trainingIntensity == 1 -> -4
            player.trainingIntensity == 2 -> -2
            else -> 2 // heavy training builds accumulated fatigue
        }
        val sharpDelta = when {
            isPersonalRest -> -2
            player.trainingIntensity == 3 -> 2
            player.trainingIntensity == 2 -> 0
            else -> -1
        }
        val ageRecMult = when {
            player.age <= 24 -> 1.15f
            player.age <= 30 -> 1.0f
            else -> 0.80f
        }
        val condGain = (intensityCondDelta * ageRecMult * coachBonus).roundToInt().coerceAtLeast(1)
        val fatigueStep = if (intensityFatigueDelta < 0) {
            (intensityFatigueDelta * ageRecMult * coachBonus).roundToInt().coerceAtMost(-1)
        } else {
            intensityFatigueDelta
        }

        // High accumulated fatigue caps how high short-term condition can recover
        val maxConditionCap = (100 - (player.accumulatedFatigue * 0.25).roundToInt()).coerceIn(68, 100)
        val nextCondition = (player.condition + condGain).coerceIn(25, maxConditionCap)
        val nextFatigue = (player.accumulatedFatigue + fatigueStep).coerceIn(0, 100)
        val nextSharp = (player.matchSharpness + sharpDelta).coerceIn(35, 100)

        return player.copy(
            condition = nextCondition,
            fitness = nextCondition,
            accumulatedFatigue = nextFatigue,
            matchSharpness = nextSharp,
            personalRestDaysLeft = restDaysLeft,
        )
    }

    /**
     * Late-match pace and concentration drop when a player is tired (condition < 65 or fatigue > 55).
     */
    fun lateMatchPenalty(player: Player, minute: Int): LateMatchPenalty {
        val condDeficit = (72 - player.condition).coerceAtLeast(0) / 100.0
        val fatDeficit = (player.accumulatedFatigue - 40).coerceAtLeast(0) / 120.0
        val lateBoost = if (minute >= 65) 1.0 + ((minute - 65) / 25.0) * 0.85 else 0.35
        val paceDrop = (condDeficit * 0.28 + fatDeficit * 0.24) * lateBoost
        val concDrop = (condDeficit * 0.24 + fatDeficit * 0.30) * lateBoost
        return LateMatchPenalty(
            paceMultiplier = (1.0 - paceDrop).coerceIn(0.62, 1.0),
            concentrationMultiplier = (1.0 - concDrop).coerceIn(0.60, 1.0),
        )
    }

    /**
     * Sports science staff recommendations for rotation, rest days, and match sharpness.
     */
    fun sportsScienceAdvice(state: GameState): List<SportsScienceAdvice> {
        val out = mutableListOf<SportsScienceAdvice>()
        state.myTeam.players.forEach { p ->
            when {
                p.outMatches > 0 -> Unit
                p.accumulatedFatigue >= 65 || p.condition < 62 -> out.add(
                    SportsScienceAdvice(
                        playerId = p.id,
                        playerName = GameEngine.shortName(p.name),
                        severity = "high",
                        message = "إرهاق متراكم (${p.accumulatedFatigue}%) / جاهزية (${p.condition}%) — خطر إصابة وفقدان سرعة",
                        recommendedAction = "امنحه 2-3 أيام راحة أو قم بالتدوير",
                    )
                )
                p.accumulatedFatigue >= 45 || p.condition < 74 -> out.add(
                    SportsScienceAdvice(
                        playerId = p.id,
                        playerName = GameEngine.shortName(p.name),
                        severity = "medium",
                        message = "مؤشرات تعب متوسطة — يحتاج تخفيف الحمل التدريبي",
                        recommendedAction = "خفض شدة التدريب إلى خفيف",
                    )
                )
                p.matchSharpness < 60 -> out.add(
                    SportsScienceAdvice(
                        playerId = p.id,
                        playerName = GameEngine.shortName(p.name),
                        severity = "info",
                        message = "حساسية المباريات منخفضة (${p.matchSharpness}%)",
                        recommendedAction = "يحتاج دقائق لعب لاستعادة الإيقاع",
                    )
                )
            }
        }
        return out.sortedBy {
            when (it.severity) {
                "high" -> 0
                "medium" -> 1
                else -> 2
            }
        }
    }

    /**
     * AI rotation keeping positional balance while resting heavily fatigued starters.
     */
    fun autoRotateForFatigue(team: Team, formationIndex: Int): Team {
        val balanced = PositionSystemEngine.bestBalancedLineup(team, formationIndex)
        if (balanced.size <= 11) return team.copy(players = balanced)
        val xi = balanced.take(11).toMutableList()
        val bench = balanced.drop(11).toMutableList()
        val slots = PositionSystemEngine.slotPosCodesForFormation(formationIndex)
        for (i in 0 until 11) {
            val starter = xi[i]
            val tired = starter.condition < 72 || starter.accumulatedFatigue >= 58 || starter.outMatches > 0
            if (!tired) continue
            val slotPos = slots.getOrElse(i) { "CM" }
            val replacementIdx = bench.indexOfFirst { cand ->
                cand.outMatches == 0 &&
                    cand.condition >= starter.condition + 10 &&
                    cand.accumulatedFatigue < starter.accumulatedFatigue &&
                    PositionSystemEngine.evaluatePosition(cand, slotPos).familiarity.scoreOrFallback() >= 55
            }
            if (replacementIdx >= 0) {
                val rep = bench.removeAt(replacementIdx)
                bench.add(starter)
                xi[i] = rep
            }
        }
        return team.copy(players = xi + bench)
    }

    private fun PositionFamiliarity.scoreOrFallback(): Int = minScore

    fun setPlayerTrainingIntensity(state: GameState, playerId: String, intensity: Int): Pair<GameState, String> {
        val clamped = intensity.coerceIn(0, 3)
        var name = ""
        val updated = state.teams.mapIndexed { idx, team ->
            if (idx != state.myClubIndex) team
            else team.copy(players = team.players.map { p ->
                if (p.id == playerId) {
                    name = GameEngine.shortName(p.name)
                    p.copy(trainingIntensity = clamped)
                } else p
            })
        }
        val label = TRAINING_INTENSITY_LABELS[clamped]
        return state.copy(teams = updated) to "شدة تدريب $name: $label"
    }

    fun givePlayerRestDays(state: GameState, playerId: String, days: Int): Pair<GameState, String> {
        val clamped = days.coerceIn(1, 5)
        var name = ""
        val updated = state.teams.mapIndexed { idx, team ->
            if (idx != state.myClubIndex) team
            else team.copy(players = team.players.map { p ->
                if (p.id == playerId) {
                    name = GameEngine.shortName(p.name)
                    p.copy(personalRestDaysLeft = clamped, trainingIntensity = 0)
                } else p
            })
        }
        return state.copy(teams = updated) to "تم منح $name راحة $clamped أيام للتعافي"
    }
}
