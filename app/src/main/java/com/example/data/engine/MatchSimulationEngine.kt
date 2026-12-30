package com.example.data.engine

import com.example.data.model.ActiveHighlight
import com.example.data.model.GameState
import com.example.data.model.HighlightFrame
import com.example.data.model.HighlightStepKind
import com.example.data.model.IndividualTalkType
import com.example.data.model.LiveMatchSession
import com.example.data.model.LiveMatchStats
import com.example.data.model.LivePlayerState
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventKind
import com.example.data.model.MatchPhase
import com.example.data.model.Player
import com.example.data.model.PlayerMood
import com.example.data.model.ShoutReactionSummary
import com.example.data.model.Team
import com.example.data.model.TouchlineShoutType
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

object MatchSimulationEngine {

    val HALFTIME_TALK_OPTIONS = listOf(
        Triple(0, "اضغطوا وهاجموا", "هجوم عالي وزيادة المخاطرة"),
        Triple(1, "اقفلوا ورا", "انضباط دفاعي ومرتدات"),
        Triple(2, "كملوا كده", "ثبات تكتيكي وثقة"),
        Triple(3, "شجّعهم وحفّزهم", "رفع المعنويات والهدوء"),
        Triple(4, "حزم ومطالبة بالمزيد", "رد فعل قوي من الطموحين"),
    )

    fun toLivePlayers(team: Team, isMyTeam: Boolean, teamMorale: Int): List<LivePlayerState> {
        return team.players.mapIndexed { idx, p ->
            val onPitch = idx < 11
            val startMood = when {
                !isMyTeam -> PlayerMood.NEUTRAL
                teamMorale >= 75 -> PlayerMood.HAPPY
                teamMorale <= 38 -> PlayerMood.NERVOUS
                p.form >= 7.5f -> PlayerMood.FOCUSED
                else -> PlayerMood.NEUTRAL
            }
            LivePlayerState(
                playerId = p.id,
                name = p.name,
                posCode = p.posCode,
                group = p.group,
                baseRating = p.rating,
                age = p.age,
                trait = p.trait.ifBlank { "هادي ومركز" },
                shirtNumber = if (p.shirtNumber in 1..99) p.shirtNumber else idx + 1,
                slotIndex = idx,
                isStarter = onPitch,
                isOnPitch = onPitch,
                secondaryPosCodes = p.secondaryPosCodes,
                positionFamiliarityMap = p.positionFamiliarityMap,
                subbedInAt = if (onPitch) 0 else -1,
                subbedOutAt = -1,
                stamina = p.fitness.toFloat().coerceIn(40f, 100f),
                rating = 6.5f,
                mood = startMood,
                talkModifier = 0f,
            )
        }
    }

    /**
     * Real live team strength computed directly from whoever is currently on the pitch,
     * weighted by stamina, red cards, injuries, talk modifiers, and captain presence.
     */
    fun computeEffectiveSideStrength(
        players: List<LivePlayerState>,
        captainName: String,
        teamMorale: Int,
        isMyTeam: Boolean,
        slotPosCodes: List<String> = emptyList(),
    ): Double {
        val active = players.filter { it.isOnPitch && !it.redCard }
        if (active.isEmpty()) return 50.0
        var sum = 0.0
        var leaderAura = 0.0
        for (p in active) {
            val staminaFactor = 0.68 + 0.32 * (p.stamina / 100.0)
            val injuryPenalty = if (p.injured) 0.58 else 1.0
            val talkFactor = (1.0 + p.talkModifier).coerceIn(0.88, 1.12)
            val ratingFactor = 0.94 + ((p.rating - 6.5) * 0.015).coerceIn(-0.04, 0.05)
            val posFactor = if (slotPosCodes.isNotEmpty() && p.slotIndex in slotPosCodes.indices) {
                val targetSlot = slotPosCodes[p.slotIndex]
                val dummy = com.example.data.model.Player(
                    id = p.playerId,
                    name = p.name,
                    group = p.group,
                    posCode = p.posCode,
                    rating = p.baseRating,
                    age = p.age,
                    secondaryPosCodes = p.secondaryPosCodes,
                    positionFamiliarityMap = p.positionFamiliarityMap,
                )
                PositionSystemEngine.evaluatePosition(dummy, targetSlot).multiplier
            } else {
                1.0
            }
            sum += p.baseRating * posFactor * staminaFactor * injuryPenalty * talkFactor * ratingFactor
            if (p.trait == "قائد بالفطرة" && (p.mood == PlayerMood.INSPIRED || p.mood == PlayerMood.FOCUSED)) {
                leaderAura += 0.012
            }
        }
        val avg = sum / active.size
        // Red card penalty: playing with fewer than 11 men genuinely weakens control & defense
        val missingMen = (11 - active.size).coerceAtLeast(0)
        val manDownFactor = (1.0 - missingMen * 0.14).coerceAtLeast(0.50)
        val moraleFactor = if (isMyTeam) (0.93 + teamMorale / 950.0) else 1.0
        val captainFactor = if (captainName.isNotBlank() && active.any { it.name == captainName }) 1.015 else 1.0
        return avg * manDownFactor * moraleFactor * captainFactor * (1.0 + leaderAura.coerceAtMost(0.03))
    }

    /**
     * Current live tactical multipliers combining live formation, mentality, pressing, and halftime talk.
     */
    fun computeLiveTacticFactors(session: LiveMatchSession): Pair<Double, Double> {
        val form = GameConstants.FORMATIONS[session.liveFormationIndex.coerceIn(GameConstants.FORMATIONS.indices)]
        val ment = GameConstants.MENTALITY_EFFECTS[session.liveMentalityIndex.coerceIn(GameConstants.MENTALITY_EFFECTS.indices)]
        val press = GameConstants.DEF_EFFECTS[session.livePressingIndex.coerceIn(GameConstants.DEF_EFFECTS.indices)]
        val tempoAtt = when (session.liveTempoIndex) { 0 -> 0.94; 2 -> 1.05; 3 -> 1.09; else -> 1.0 }
        val tempoDef = when (session.liveTempoIndex) { 0 -> 0.95; 2 -> 1.04; 3 -> 1.08; else -> 1.0 }
        val widthAtt = when (session.liveWidthIndex) { 0 -> 0.98; 2 -> 1.04; else -> 1.0 }
        val wasteAtt = if (session.liveTimeWasting) 0.86 else 1.0
        val wasteDef = if (session.liveTimeWasting) 0.90 else 1.0
        val famFactor = (0.90 + session.atmosphere.tacticalFamiliarity * 0.14).coerceIn(0.95, 1.06)

        val att = form.scoredFactor * ment.first * press.first *
            session.preMatchTalkAttackMult * session.halftimeTalkAttackMult *
            tempoAtt * widthAtt * wasteAtt * famFactor
        val def = form.concededFactor * ment.second * press.second *
            session.preMatchTalkDefenseMult * session.halftimeTalkDefenseMult *
            tempoDef * wasteDef / famFactor.coerceAtLeast(0.95)
        return att to def
    }

    /**
     * Live possession probability for the home side (0.24 .. 0.76) responding directly to
     * on-pitch strength, red cards, mentality, and pressing intensity.
     */
    fun computeLiveHomePossessionChance(session: LiveMatchSession): Double {
        val mySlots = PositionSystemEngine.slotPosCodesForFormation(session.liveFormationIndex)
        val homeStr = computeEffectiveSideStrength(
            session.liveHomePlayers, session.homeBaseCaptainName, session.myTeamMoraleLive, session.mySideIndex == 0,
            slotPosCodes = if (session.mySideIndex == 0) mySlots else emptyList(),
        )
        val awayStr = computeEffectiveSideStrength(
            session.liveAwayPlayers, session.awayBaseCaptainName, session.myTeamMoraleLive, session.mySideIndex == 1,
            slotPosCodes = if (session.mySideIndex == 1) mySlots else emptyList(),
        )
        val mentShift = (session.liveMentalityIndex - 2) * 0.035
        val pressShift = when (session.livePressingIndex) {
            3 -> 0.045 // ضغط مستمر
            2 -> 0.025 // ضغط بعد فقد الكرة
            1 -> 0.015
            4 -> -0.04 // تراجع للخلف
            else -> 0.0
        }
        val myShift = if (session.mySideIndex == 0) mentShift + pressShift else -(mentShift + pressShift)
        val raw = 0.52 + (homeStr - awayStr) * 0.014 + myShift
        return raw.coerceIn(0.24, 0.76)
    }

    /**
     * Advances a running highlight by 1 frame, or commits the final outcome when the ball crosses the line!
     * Score & shots ONLY change inside commitHighlightOutcome when the highlight finishes.
     */
    fun advanceHighlightStep(
        session: LiveMatchSession,
        random: Random = Random.Default,
    ): LiveMatchSession {
        val hl = session.activeHighlight ?: return session
        val nextFrameIdx = hl.currentFrameIndex + 1

        if (nextFrameIdx < hl.frames.size) {
            val frame = hl.frames[nextFrameIdx]
            val updatedHl = hl.copy(currentFrameIndex = nextFrameIdx)
            val rippleSide = if (frame.triggerNetRipple) {
                if (hl.attackingSide == 0) 1 else 0
            } else -1
            val varBanner = if (frame.isVarReview) "📺 مراجعة تقنية الفيديو VAR..." else session.varBannerText
            val varTicks = if (frame.isVarReview) 2 else session.varBannerTicksLeft
            val withFrame = session.copy(
                activeHighlight = updatedHl,
                ambientBallX = frame.ballX,
                ambientBallY = frame.ballY,
                lastNetRippleSide = if (rippleSide != -1) rippleSide else session.lastNetRippleSide,
                varBannerText = varBanner,
                varBannerTicksLeft = varTicks,
            )
            // Never commit outcomes during replay playback or when VAR disallows the goal
            return if (!session.isReplaying && frame.stepKind == HighlightStepKind.GOAL_NET && !hl.committed && !hl.varDisallowedGoal) {
                commitHighlightOutcome(withFrame, keepHighlightOpen = true, random = random)
            } else {
                withFrame
            }
        }

        // Highlight finished: if replay, just clear without mutating score/stats
        if (session.isReplaying) {
            return session.copy(activeHighlight = null, isReplaying = false)
        }
        val resolved = if (!hl.committed) commitHighlightOutcome(session, keepHighlightOpen = false, random = random) else session
        return resolved.copy(
            activeHighlight = null,
            lastReplayHighlight = hl.copy(currentFrameIndex = 0, committed = true),
        )
    }

    fun commitHighlightOutcome(
        session: LiveMatchSession,
        keepHighlightOpen: Boolean,
        random: Random = Random.Default,
    ): LiveMatchSession {
        val hl = session.activeHighlight ?: return session
        if (hl.committed) return if (keepHighlightOpen) session else session.copy(activeHighlight = null)

        var homeGoals = session.homeGoals
        var awayGoals = session.awayGoals
        var homeShots = session.homeShots
        var awayShots = session.awayShots
        var stats = session.stats
        var scorers = session.goalScorersByPlayerId.toMutableMap()
        var homePlayers = session.liveHomePlayers.toMutableList()
        var awayPlayers = session.liveAwayPlayers.toMutableList()
        var goalBanner = session.lastGoalBanner
        var goalBannerTicks = session.goalBannerTicksLeft
        var cardBanner = session.cardBanner
        var cardBannerIsRed = session.cardBannerIsRed
        var cardBannerTicks = session.cardBannerTicksLeft
        var forcedPauseReason = session.forcedPauseReason
        var isPaused = session.isPaused
        var injuryAlertId = session.injuryAlertPlayerId
        var moraleLive = session.myTeamMoraleLive

        val atkList = if (hl.attackingSide == 0) homePlayers else awayPlayers
        val defList = if (hl.attackingSide == 0) awayPlayers else homePlayers
        val atkIdx = atkList.indexOfFirst { it.playerId == hl.primaryPlayerId }
        val gkIdx = defList.indexOfFirst { it.isOnPitch && !it.redCard && it.group == "حارس" }

        if (hl.causesShot) {
            if (hl.attackingSide == 0) {
                homeShots++
                stats = stats.copy(
                    homeShots = stats.homeShots + 1,
                    homeOnTarget = stats.homeOnTarget + if (hl.causesShotOnTarget) 1 else 0,
                    homeXg = stats.homeXg + hl.xg,
                    homeBigChances = stats.homeBigChances + if (hl.causesBigChance) 1 else 0,
                )
            } else {
                awayShots++
                stats = stats.copy(
                    awayShots = stats.awayShots + 1,
                    awayOnTarget = stats.awayOnTarget + if (hl.causesShotOnTarget) 1 else 0,
                    awayXg = stats.awayXg + hl.xg,
                    awayBigChances = stats.awayBigChances + if (hl.causesBigChance) 1 else 0,
                )
            }
            if (atkIdx >= 0) {
                val p = atkList[atkIdx]
                atkList[atkIdx] = p.copy(shots = p.shots + 1)
            }
        }

        if (hl.causesCorner) {
            stats = if (hl.attackingSide == 0) stats.copy(homeCorners = stats.homeCorners + 1)
            else stats.copy(awayCorners = stats.awayCorners + 1)
        }

        if (hl.causesFoul) {
            stats = if (hl.targetSideForCardOrInjury == 0) stats.copy(homeFouls = stats.homeFouls + 1)
            else stats.copy(awayFouls = stats.awayFouls + 1)
        }

        var analytics = MatchAtmosphereEngine.recordTouchAndPass(
            session.analytics,
            side = hl.attackingSide,
            x = hl.toX,
            y = hl.toY,
            fromX = hl.fromX,
            fromY = hl.fromY,
        )
        if (hl.causesVarCheck) {
            analytics = analytics.copy(
                varChecks = analytics.varChecks + 1,
                varOverturned = analytics.varOverturned + if (hl.varDisallowedGoal) 1 else 0,
            )
        }
        if (hl.causesOffside) {
            analytics = if (hl.attackingSide == 0) analytics.copy(offsidesHome = analytics.offsidesHome + 1)
            else analytics.copy(offsidesAway = analytics.offsidesAway + 1)
        }
        if (hl.causesPenalty) {
            analytics = if (hl.attackingSide == 0) analytics.copy(penaltiesHome = analytics.penaltiesHome + 1)
            else analytics.copy(penaltiesAway = analytics.penaltiesAway + 1)
        }
        if (hl.causesFreeKick) {
            analytics = if (hl.attackingSide == 0) analytics.copy(freeKicksHome = analytics.freeKicksHome + 1)
            else analytics.copy(freeKicksAway = analytics.freeKicksAway + 1)
        }
        if (hl.causesThrowIn) {
            analytics = if (hl.attackingSide == 0) analytics.copy(throwInsHome = analytics.throwInsHome + 1)
            else analytics.copy(throwInsAway = analytics.throwInsAway + 1)
        }
        if (hl.causesTackle) {
            analytics = if (hl.attackingSide == 0) analytics.copy(tacklesAway = analytics.tacklesAway + 1)
            else analytics.copy(tacklesHome = analytics.tacklesHome + 1)
        }
        var varBannerText = if (hl.causesVarCheck) {
            if (hl.varDisallowedGoal) "📺 قرار VAR: إلغاء الهدف بداعي التسلل!"
            else "📺 قرار VAR: تأكيد صحة الهدف/اللعبة"
        } else session.varBannerText
        var varBannerTicks = if (hl.causesVarCheck) 4 else session.varBannerTicksLeft

        if (hl.causesGoal && !hl.varDisallowedGoal) {
            if (hl.attackingSide == 0) homeGoals++ else awayGoals++
            scorers[hl.primaryPlayerId] = (scorers[hl.primaryPlayerId] ?: 0) + 1
            if (atkIdx >= 0) {
                val p = atkList[atkIdx]
                atkList[atkIdx] = p.copy(
                    goals = p.goals + 1,
                    rating = (p.rating + 0.95f).coerceIn(4.0f, 10.0f),
                    mood = PlayerMood.INSPIRED,
                )
            }
            if (gkIdx >= 0) {
                val gk = defList[gkIdx]
                defList[gkIdx] = gk.copy(rating = (gk.rating - 0.35f).coerceIn(4.0f, 10.0f))
            }
            val clubName = if (hl.attackingSide == 0) session.homeTeamName else session.awayTeamName
            goalBanner = "⚽ جوووول! ${GameEngine.shortName(hl.primaryPlayerName)} ($clubName)"
            goalBannerTicks = 4
            if (hl.attackingSide == session.mySideIndex) {
                moraleLive = (moraleLive + 7).coerceAtMost(100)
            } else {
                moraleLive = (moraleLive - 5).coerceAtLeast(15)
            }
        } else if (hl.outcomeKind == MatchEventKind.SAVE && gkIdx >= 0) {
            val gk = defList[gkIdx]
            defList[gkIdx] = gk.copy(rating = (gk.rating + 0.35f).coerceIn(4.0f, 10.0f))
            if (atkIdx >= 0) {
                val p = atkList[atkIdx]
                atkList[atkIdx] = p.copy(rating = (p.rating + 0.12f).coerceIn(4.0f, 10.0f))
            }
        } else if (hl.outcomeKind == MatchEventKind.MISS && atkIdx >= 0) {
            val p = atkList[atkIdx]
            atkList[atkIdx] = p.copy(rating = (p.rating - 0.10f).coerceIn(4.0f, 10.0f))
        } else if (hl.outcomeKind == MatchEventKind.WOODWORK && atkIdx >= 0) {
            val p = atkList[atkIdx]
            atkList[atkIdx] = p.copy(rating = (p.rating + 0.18f).coerceIn(4.0f, 10.0f))
        }

        if (hl.causesYellowCard || hl.causesRedCard) {
            val targetSide = hl.targetSideForCardOrInjury
            val tList = if (targetSide == 0) homePlayers else awayPlayers
            val tIdx = tList.indexOfFirst { it.playerId == hl.targetPlayerIdForCardOrInjury }
            if (tIdx >= 0) {
                val p = tList[tIdx]
                val newYellows = p.yellowCards + if (hl.causesYellowCard) 1 else 0
                val isRed = hl.causesRedCard || newYellows >= 2
                tList[tIdx] = p.copy(
                    yellowCards = newYellows.coerceAtMost(2),
                    redCard = isRed,
                    isOnPitch = if (isRed) false else p.isOnPitch,
                    subbedOutAt = if (isRed) hl.minute else p.subbedOutAt,
                    rating = (p.rating - if (isRed) 1.2f else 0.35f).coerceIn(4.0f, 10.0f),
                    mood = if (isRed) PlayerMood.FRUSTRATED else PlayerMood.NERVOUS,
                )
                if (targetSide == 0) {
                    stats = stats.copy(
                        homeYellows = stats.homeYellows + if (hl.causesYellowCard) 1 else 0,
                        homeReds = stats.homeReds + if (isRed) 1 else 0,
                    )
                } else {
                    stats = stats.copy(
                        awayYellows = stats.awayYellows + if (hl.causesYellowCard) 1 else 0,
                        awayReds = stats.awayReds + if (isRed) 1 else 0,
                    )
                }
                cardBanner = if (isRed) "🟥 طرد مباشر/ثاني لـ ${GameEngine.shortName(p.name)}!" else "🟨 إنذار لـ ${GameEngine.shortName(p.name)}"
                cardBannerIsRed = isRed
                cardBannerTicks = 3
                if (isRed && targetSide == session.mySideIndex) {
                    moraleLive = (moraleLive - 6).coerceAtLeast(15)
                    forcedPauseReason = "طُرد ${GameEngine.shortName(p.name)}! عدّل خطتك أو تكتيكك"
                    isPaused = true
                }
            }
        }

        if (hl.causesInjury) {
            val targetSide = hl.targetSideForCardOrInjury
            val tList = if (targetSide == 0) homePlayers else awayPlayers
            val tIdx = tList.indexOfFirst { it.playerId == hl.targetPlayerIdForCardOrInjury }
            if (tIdx >= 0) {
                val p = tList[tIdx]
                tList[tIdx] = p.copy(
                    injured = true,
                    injuryName = hl.injuryName,
                    injuryMatchesOut = hl.injuryMatchesOut,
                    mood = PlayerMood.FRUSTRATED,
                )
                if (targetSide == session.mySideIndex) {
                    injuryAlertId = p.playerId
                    forcedPauseReason = "🚑 إصابة ${GameEngine.shortName(p.name)} (${hl.injuryName}) — ينصح بتبديله!"
                    isPaused = true
                } else {
                    // Opponent auto-subs injured player if possible
                    val benchIdx = tList.indexOfFirst { !it.isOnPitch && !it.redCard && it.subbedOutAt < 0 && it.group == p.group }
                        .takeIf { it >= 0 }
                        ?: tList.indexOfFirst { !it.isOnPitch && !it.redCard && it.subbedOutAt < 0 }
                    if (benchIdx >= 0) {
                        val sub = tList[benchIdx]
                        tList[tIdx] = tList[tIdx].copy(isOnPitch = false, subbedOutAt = hl.minute, slotIndex = sub.slotIndex)
                        tList[benchIdx] = sub.copy(isOnPitch = true, subbedInAt = hl.minute, slotIndex = p.slotIndex, stamina = 96f)
                    }
                }
            }
        }

        val event = MatchEvent(
            minute = hl.minute,
            stoppageMinute = hl.stoppageMinute,
            sideIndex = hl.attackingSide,
            playerName = hl.primaryPlayerName,
            kind = hl.outcomeKind,
            commentary = hl.outcomeCommentary,
            xg = if (hl.causesShot) hl.xg else 0.0,
            badgeNote = hl.outcomeBadge,
        )

        val momentumBoost = when {
            hl.causesGoal -> if (hl.attackingSide == 0) 0.95f else -0.95f
            hl.causesBigChance -> if (hl.attackingSide == 0) 0.72f else -0.72f
            hl.causesShot -> if (hl.attackingSide == 0) 0.45f else -0.45f
            else -> null
        }
        val timeline = if (momentumBoost != null && session.momentumTimeline.isNotEmpty()) {
            session.momentumTimeline.dropLast(1) + momentumBoost
        } else session.momentumTimeline

        return session.copy(
            homeGoals = homeGoals,
            awayGoals = awayGoals,
            homeShots = homeShots,
            awayShots = awayShots,
            stats = stats,
            goalScorersByPlayerId = scorers,
            liveHomePlayers = homePlayers,
            liveAwayPlayers = awayPlayers,
            feed = listOf(event) + session.feed,
            lastGoalBanner = goalBanner,
            goalBannerTicksLeft = goalBannerTicks,
            cardBanner = cardBanner,
            cardBannerIsRed = cardBannerIsRed,
            cardBannerTicksLeft = cardBannerTicks,
            forcedPauseReason = forcedPauseReason,
            injuryAlertPlayerId = injuryAlertId,
            isPaused = isPaused,
            momentumTimeline = timeline,
            myTeamMoraleLive = moraleLive,
            activeHighlight = if (keepHighlightOpen) hl.copy(committed = true) else null,
            lastReplayHighlight = if (!keepHighlightOpen) hl.copy(currentFrameIndex = 0, committed = true) else session.lastReplayHighlight,
            analytics = analytics,
            varBannerText = varBannerText,
            varBannerTicksLeft = varBannerTicks,
            quietMinutesSinceHighlight = 0,
        )
    }

    /**
     * Advances the match clock by 1 minute. Never pre-computes goals!
     * Updates stamina, possession ticks, momentum graph, opponent tactical adjustments,
     * and occasionally spawns a multi-frame 2D pitch highlight.
     */
    fun advanceOneMinute(
        state: GameState,
        session: LiveMatchSession,
        random: Random = Random.Default,
    ): LiveMatchSession {
        if (session.phase != MatchPhase.FIRST_HALF && session.phase != MatchPhase.SECOND_HALF) {
            return session
        }

        // First advance any active highlight step-by-step (no skipping!)
        if (session.activeHighlight != null) {
            return advanceHighlightStep(session, random)
        }

        // Tick down goal/card/VAR flash banners
        val nextGoalTicks = (session.goalBannerTicksLeft - 1).coerceAtLeast(0)
        val nextCardTicks = (session.cardBannerTicksLeft - 1).coerceAtLeast(0)
        val nextVarTicks = (session.varBannerTicksLeft - 1).coerceAtLeast(0)
        val clearGoalBanner = if (nextGoalTicks == 0) null else session.lastGoalBanner
        val clearCardBanner = if (nextCardTicks == 0) null else session.cardBanner
        val clearVarBanner = if (nextVarTicks == 0) null else session.varBannerText

        val baseMinute = session.currentMinute
        val endRegular = if (session.phase == MatchPhase.FIRST_HALF) 45 else 90
        var nextMin = baseMinute
        var nextStoppage = session.stoppageMinutes
        var nextStoppageElapsed = session.stoppageElapsed

        if (baseMinute < endRegular) {
            nextMin = baseMinute + 1
            if (nextMin == endRegular) {
                nextStoppage = if (session.phase == MatchPhase.FIRST_HALF) random.nextInt(1, 4) else random.nextInt(2, 5)
                nextStoppageElapsed = 0
                val stoppageEvent = MatchEvent(
                    minute = endRegular,
                    sideIndex = -1,
                    playerName = "الحكم الرابع",
                    kind = MatchEventKind.BUILD_UP,
                    commentary = "⏱️ الحكم الرابع يرفع لوحة الوقت بدل الضائع: +$nextStoppage دقائق",
                )
                return session.copy(
                    currentMinute = nextMin,
                    stoppageMinutes = nextStoppage,
                    stoppageElapsed = 0,
                    feed = listOf(stoppageEvent) + session.feed,
                    lastGoalBanner = clearGoalBanner,
                    goalBannerTicksLeft = nextGoalTicks,
                    cardBanner = clearCardBanner,
                    cardBannerTicksLeft = nextCardTicks,
                )
            }
        } else if (nextStoppageElapsed < nextStoppage) {
            nextStoppageElapsed++
        } else {
            // Half ended!
            return if (session.phase == MatchPhase.FIRST_HALF) {
                val htEvent = MatchEvent(
                    minute = 45,
                    sideIndex = -1,
                    playerName = "الحكم",
                    kind = MatchEventKind.HALFTIME,
                    commentary = "⏸️ صافرة نهاية الشوط الأول — استراحة بين الشوطين (${session.homeGoals} - ${session.awayGoals})",
                )
                session.copy(
                    phase = MatchPhase.HALFTIME,
                    currentMinute = 45,
                    stoppageElapsed = 0,
                    isPaused = true,
                    windowOpenThisPause = false,
                    lastGoalBanner = null,
                    goalBannerTicksLeft = 0,
                    cardBanner = null,
                    cardBannerTicksLeft = 0,
                    feed = listOf(htEvent) + session.feed,
                )
            } else {
                val ftEvent = MatchEvent(
                    minute = 90,
                    stoppageMinute = nextStoppage,
                    sideIndex = -1,
                    playerName = "الحكم",
                    kind = MatchEventKind.FULL_TIME,
                    commentary = "🏁 صافرة نهاية المباراة! النتيجة النهائية: ${session.homeTeamName} ${session.homeGoals} - ${session.awayGoals} ${session.awayTeamName}",
                )
                session.copy(
                    phase = MatchPhase.FULL_TIME,
                    currentMinute = 90,
                    isPaused = true,
                    lastGoalBanner = null,
                    goalBannerTicksLeft = 0,
                    cardBanner = null,
                    cardBannerTicksLeft = 0,
                    feed = listOf(ftEvent) + session.feed,
                )
            }
        }

        // Drain stamina realistically each minute for on-pitch players
        val myPressMult = when (session.livePressingIndex) {
            3 -> 1.42f // ضغط مستمر
            2 -> 1.24f // ضغط بعد فقد الكرة
            1 -> 1.12f
            4 -> 0.85f // تراجع للخلف
            else -> 1.0f
        }
        val myMentMult = 0.86f + session.liveMentalityIndex * 0.08f
        val tempoStaminaMult = when (session.liveTempoIndex) { 0 -> 0.90f; 2 -> 1.12f; 3 -> 1.24f; else -> 1.0f }
        val weatherStaminaMult = session.atmosphere.weather.staminaMult

        fun drainList(list: List<LivePlayerState>, isMyTeam: Boolean): List<LivePlayerState> {
            val teamIntensity = (if (isMyTeam) myPressMult * myMentMult * tempoStaminaMult else 1.0f) * weatherStaminaMult
            return list.map { p ->
                if (!p.isOnPitch || p.redCard) p
                else {
                    val posDrain = when (p.group) {
                        "حارس" -> 0.14f
                        "دفاع" -> 0.34f
                        "وسط" -> 0.48f
                        else -> 0.43f
                    }
                    val ageFactor = if (p.age >= 31) 1.22f else if (p.age <= 22) 0.90f else 1.0f
                    val drained = (p.stamina - posDrain * teamIntensity * ageFactor).coerceAtLeast(18f)
                    p.copy(stamina = drained, minutesPlayed = p.minutesPlayed + 1)
                }
            }
        }

        var nextHomePlayers = drainList(session.liveHomePlayers, session.mySideIndex == 0)
        var nextAwayPlayers = drainList(session.liveAwayPlayers, session.mySideIndex == 1)

        // Opponent occasionally makes a realistic second-half substitution for tired legs
        val feedItems = mutableListOf<MatchEvent>()
        if (nextMin in listOf(60, 72, 81) && random.nextDouble() < 0.65) {
            val oppList = if (session.mySideIndex == 0) nextAwayPlayers.toMutableList() else nextHomePlayers.toMutableList()
            val tiredIdx = oppList.withIndex()
                .filter { it.value.isOnPitch && !it.value.redCard && it.value.group != "حارس" }
                .minByOrNull { it.value.stamina }?.index
            val benchIdx = if (tiredIdx != null) {
                oppList.indexOfFirst { !it.isOnPitch && !it.redCard && it.subbedOutAt < 0 && it.group == oppList[tiredIdx].group }
                    .takeIf { it >= 0 }
                    ?: oppList.indexOfFirst { !it.isOnPitch && !it.redCard && it.subbedOutAt < 0 }
            } else -1
            if (tiredIdx != null && benchIdx >= 0) {
                val outP = oppList[tiredIdx]
                val inP = oppList[benchIdx]
                oppList[tiredIdx] = outP.copy(isOnPitch = false, subbedOutAt = nextMin, slotIndex = inP.slotIndex)
                oppList[benchIdx] = inP.copy(isOnPitch = true, subbedInAt = nextMin, slotIndex = outP.slotIndex, stamina = 96f)
                if (session.mySideIndex == 0) nextAwayPlayers = oppList else nextHomePlayers = oppList
                val oppClub = if (session.mySideIndex == 0) session.awayTeamName else session.homeTeamName
                feedItems.add(
                    MatchEvent(
                        minute = nextMin,
                        stoppageMinute = nextStoppageElapsed,
                        sideIndex = 1 - session.mySideIndex,
                        playerName = inP.name,
                        kind = MatchEventKind.SUB,
                        commentary = "🔄 تبديل ($oppClub): خروج ${GameEngine.shortName(outP.name)} ودخول ${GameEngine.shortName(inP.name)}",
                    )
                )
            }
        }

        // Compute live possession & momentum for this minute
        val workingSession = session.copy(liveHomePlayers = nextHomePlayers, liveAwayPlayers = nextAwayPlayers)
        val homePossChance = computeLiveHomePossessionChance(workingSession)
        val ballSide = if (random.nextDouble() < homePossChance) 0 else 1
        val nextStats = if (ballSide == 0) {
            session.stats.copy(homePossessionTicks = session.stats.homePossessionTicks + 1)
        } else {
            session.stats.copy(awayPossessionTicks = session.stats.awayPossessionTicks + 1)
        }
        val noise = (random.nextFloat() * 0.28f - 0.14f)
        val minuteMomentum = (((homePossChance - 0.5) * 2.4).toFloat() + noise + if (ballSide == 0) 0.18f else -0.18f)
            .coerceIn(-1f, 1f)
        val nextTimeline = (session.momentumTimeline + minuteMomentum).takeLast(96)

        // Move ambient ball smoothly on pitch weighted by possession side
        val ambientX = if (ballSide == 0) {
            (0.45f + random.nextFloat() * 0.34f).coerceIn(0.18f, 0.85f)
        } else {
            (0.20f + random.nextFloat() * 0.34f).coerceIn(0.15f, 0.82f)
        }
        val ambientY = (0.20f + random.nextFloat() * 0.60f).coerceIn(0.16f, 0.84f)

        // Slight chance of a highlight spawning each minute adjusted by highlight mode & tempo
        val quiet = session.quietMinutesSinceHighlight + 1
        val pressTempoBonus = when (session.livePressingIndex) { 3 -> 0.04; 2 -> 0.02; 4 -> -0.02; else -> 0.0 }
        val modeBonus = session.highlightMode.spawnBonus
        val timeWastePenalty = if (session.liveTimeWasting) -0.05 else 0.0
        val spawnProb = (0.24 + pressTempoBonus + modeBonus + timeWastePenalty + if (quiet >= 6) 0.22 else 0.0).coerceIn(0.10, 0.52)
        val shouldSpawnHighlight = random.nextDouble() < spawnProb
        val nextAnalytics = MatchAtmosphereEngine.recordTouchAndPass(
            session.analytics,
            side = ballSide,
            x = ambientX,
            y = ambientY,
            fromX = session.ambientBallX,
            fromY = session.ambientBallY,
        )

        val baseUpdatedSession = workingSession.copy(
            currentMinute = nextMin,
            stoppageMinutes = nextStoppage,
            stoppageElapsed = nextStoppageElapsed,
            stats = nextStats,
            possessionHome = nextStats.homePossessionPct,
            momentumTimeline = nextTimeline,
            ambientBallX = ambientX,
            ambientBallY = ambientY,
            lastGoalBanner = clearGoalBanner,
            goalBannerTicksLeft = nextGoalTicks,
            cardBanner = clearCardBanner,
            cardBannerIsRed = cardBannerIsRedIfKept(clearCardBanner, session.cardBannerIsRed),
            cardBannerTicksLeft = nextCardTicks,
            varBannerText = clearVarBanner,
            varBannerTicksLeft = nextVarTicks,
            analytics = nextAnalytics,
            feed = if (feedItems.isNotEmpty()) feedItems + session.feed else session.feed,
            quietMinutesSinceHighlight = quiet,
        )

        val (plannedSession, planEvents) = AssistantAndPlanEngine.applyMatchPlans(
            session = baseUpdatedSession,
            currentMinute = nextMin,
            stoppageMinute = nextStoppageElapsed,
        )
        val updatedSession = if (planEvents.isNotEmpty()) {
            plannedSession.copy(feed = planEvents + plannedSession.feed)
        } else {
            plannedSession
        }

        if (shouldSpawnHighlight) {
            val highlight = buildHighlight(updatedSession, ballSide, nextMin, nextStoppageElapsed, random)
            if (highlight != null) {
                return updatedSession.copy(
                    activeHighlight = highlight,
                    ambientBallX = highlight.frames.first().ballX,
                    ambientBallY = highlight.frames.first().ballY,
                    quietMinutesSinceHighlight = 0,
                )
            }
        }

        return updatedSession
    }

    private fun cardBannerIsRedIfKept(banner: String?, old: Boolean): Boolean = if (banner == null) false else old

    private fun buildHighlight(
        session: LiveMatchSession,
        attackingSide: Int,
        minute: Int,
        stoppage: Int,
        random: Random,
    ): ActiveHighlight? {
        val atkPlayers = (if (attackingSide == 0) session.liveHomePlayers else session.liveAwayPlayers)
            .filter { it.isOnPitch && !it.redCard }
        val defPlayers = (if (attackingSide == 0) session.liveAwayPlayers else session.liveHomePlayers)
            .filter { it.isOnPitch && !it.redCard }
        if (atkPlayers.isEmpty() || defPlayers.isEmpty()) return null

        val mySlots = PositionSystemEngine.slotPosCodesForFormation(session.liveFormationIndex)
        val homeStr = computeEffectiveSideStrength(
            session.liveHomePlayers, session.homeBaseCaptainName, session.myTeamMoraleLive, session.mySideIndex == 0,
            slotPosCodes = if (session.mySideIndex == 0) mySlots else emptyList(),
        )
        val awayStr = computeEffectiveSideStrength(
            session.liveAwayPlayers, session.awayBaseCaptainName, session.myTeamMoraleLive, session.mySideIndex == 1,
            slotPosCodes = if (session.mySideIndex == 1) mySlots else emptyList(),
        )
        val (myAtt, myDef) = computeLiveTacticFactors(session)
        val atkStr = if (attackingSide == 0) homeStr else awayStr
        val defStr = if (attackingSide == 0) awayStr else homeStr
        val tacFactor = if (attackingSide == session.mySideIndex) myAtt else myDef

        // Decide event type: attack chance (most common), card/foul, or injury
        val eventRoll = random.nextDouble()
        val myHighPress = (attackingSide != session.mySideIndex && session.livePressingIndex >= 2)
        val foulProb = if (myHighPress) 0.16 else 0.11

        // Pick attacker & passer realistically
        val attackers = atkPlayers.filter { it.group == "هجوم" || it.group == "وسط" }.ifEmpty { atkPlayers }
        val shooter = attackers.let { list ->
            val fwd = list.filter { it.group == "هجوم" }
            if (fwd.isNotEmpty() && random.nextDouble() < 0.62) fwd.random(random) else list.random(random)
        }
        val isOpponentAttacking = attackingSide != session.mySideIndex
        val oppFoulExtra = if (isOpponentAttacking) {
            AssistantAndPlanEngine.oppositionFoulBonus(session.activeOppositionInstructions, shooter.name)
        } else 0.0
        val adjustedFoulProb = foulProb + oppFoulExtra
        val passer = atkPlayers.filter { it.playerId != shooter.playerId && it.group != "حارس" }
            .randomOrNull(random) ?: shooter
        val keeper = defPlayers.firstOrNull { it.group == "حارس" } ?: defPlayers.first()
        val defender = defPlayers.filter { it.group == "دفاع" || it.group == "وسط" }.randomOrNull(random) ?: keeper

        val dir = if (attackingSide == 0) 1f else -1f // home attacks right (toward x=1), away attacks left (toward x=0)
        val goalX = if (attackingSide == 0) 0.96f else 0.04f
        val netX = if (attackingSide == 0) 0.99f else 0.01f
        val gkX = if (attackingSide == 0) 0.92f else 0.08f
        val atkClub = if (attackingSide == 0) session.homeTeamName else session.awayTeamName
        val weather = session.atmosphere.weather
        val pitch = session.atmosphere.pitch
        val referee = session.atmosphere.refereeStrictness
        val crowdBoost = if (attackingSide == 0) session.atmosphere.homeCrowdBoost else 1.0

        // Check in-match injury first (weighted by low stamina & pitch condition)
        val tiredRiskCandidates = defPlayers + atkPlayers
        val lowestStaminaPlayer = tiredRiskCandidates.filter { it.group != "حارس" && !it.injured }.minByOrNull { it.stamina }
        val baseInjuryChance = if (lowestStaminaPlayer != null && lowestStaminaPlayer.stamina < 48f) 0.028
        else if (lowestStaminaPlayer != null && lowestStaminaPlayer.stamina < 62f) 0.011
        else 0.004
        val injuryChance = baseInjuryChance * pitch.injuryMult
        if (lowestStaminaPlayer != null && eventRoll < injuryChance) {
            val sideOfInjured = if (session.liveHomePlayers.any { it.playerId == lowestStaminaPlayer.playerId }) 0 else 1
            val injDef = GameConstants.INJURIES[random.nextInt(0, 3)]
            val outLen = random.nextInt(injDef.minMatches, injDef.maxMatches + 1) + 1
            val bx = (0.35f + random.nextFloat() * 0.30f)
            val by = (0.28f + random.nextFloat() * 0.44f)
            return ActiveHighlight(
                id = UUID.randomUUID().toString(),
                minute = minute,
                stoppageMinute = stoppage,
                attackingSide = sideOfInjured,
                primaryPlayerId = lowestStaminaPlayer.playerId,
                primaryPlayerName = lowestStaminaPlayer.name,
                frames = listOf(
                    HighlightFrame(
                        HighlightStepKind.BUILD_UP, bx, by, bx, by,
                        attackingSide = sideOfInjured,
                        lineText = "سقوط ${GameEngine.shortName(lowestStaminaPlayer.name)} على أرض الملعب بدون كرة!",
                        actorName = lowestStaminaPlayer.name,
                    ),
                    HighlightFrame(
                        HighlightStepKind.INJURY_STOP, bx, by, bx, by,
                        attackingSide = sideOfInjured,
                        lineText = "الجهاز الطبي يدخل لعلاج ${GameEngine.shortName(lowestStaminaPlayer.name)} (${injDef.name})",
                        actorName = lowestStaminaPlayer.name,
                    ),
                ),
                outcomeKind = MatchEventKind.INJURY,
                outcomeCommentary = "🚑 إصابة ${GameEngine.shortName(lowestStaminaPlayer.name)}: ${injDef.name} (قد يحتاج تبديل فوراً)",
                outcomeBadge = "إصابة",
                causesInjury = true,
                injuryName = injDef.name,
                injuryMatchesOut = outLen,
                targetPlayerIdForCardOrInjury = lowestStaminaPlayer.playerId,
                targetSideForCardOrInjury = sideOfInjured,
                fromX = bx, fromY = by, toX = bx, toY = by,
            )
        }

        // Foul & Yellow/Red card highlight (scaled by referee strictness & weather)
        val effFoulProb = adjustedFoulProb * 1.65 * weather.foulMult * referee.foulMult
        if (eventRoll < injuryChance + effFoulProb) {
            val defSide = 1 - attackingSide
            val isHard = defender.trait == "عصبي" || myHighPress || random.nextDouble() < 0.25
            val directRed = random.nextDouble() < (0.010 * referee.cardMult)
            val secondYellowDamp = if (defender.yellowCards >= 1) 0.42 else 1.0
            val willYellow = !directRed && (random.nextDouble() < ((if (isHard) 0.72 else 0.56) * referee.cardMult * secondYellowDamp).coerceAtMost(0.92))
            val willRed = directRed || (willYellow && defender.yellowCards >= 1)
            val bx = (0.5f + dir * (0.08f + random.nextFloat() * 0.22f)).coerceIn(0.18f, 0.82f)
            val by = (0.22f + random.nextFloat() * 0.56f)
            val isBoxFreeKick = abs(bx - goalX) < 0.24f
            val commentary = when {
                directRed -> "🟥 طرد مباشر! تدخل عنيف من ${GameEngine.shortName(defender.name)} والحكم يشهر البطاقة الحمراء!"
                willRed -> "🟥 إنذار ثانٍ وطرد لـ ${GameEngine.shortName(defender.name)}! الفريق هيكمّل منقوص!"
                willYellow -> "🟨 إنذار لـ ${GameEngine.shortName(defender.name)} بعد إعاقة ${GameEngine.shortName(shooter.name)}"
                isBoxFreeKick -> "⚠️ ركلة حرة خطيرة على مشارف المنطقة بعد مخالفة على ${GameEngine.shortName(shooter.name)}"
                else -> "⚠️ مخالفة من ${GameEngine.shortName(defender.name)} ضد ${GameEngine.shortName(shooter.name)} في وسط الملعب"
            }
            return ActiveHighlight(
                id = UUID.randomUUID().toString(),
                minute = minute,
                stoppageMinute = stoppage,
                attackingSide = attackingSide,
                primaryPlayerId = shooter.playerId,
                primaryPlayerName = shooter.name,
                secondaryPlayerName = defender.name,
                frames = listOf(
                    HighlightFrame(
                        HighlightStepKind.TACKLE, bx - dir * 0.08f, by, bx - dir * 0.08f, by,
                        targetX = bx, targetY = by, attackingSide = attackingSide,
                        lineText = "${GameEngine.shortName(shooter.name)} يحاول التقدم وسط ضغط ${GameEngine.shortName(defender.name)}...",
                        actorName = shooter.name,
                    ),
                    HighlightFrame(
                        HighlightStepKind.FOUL_CARD, bx, by, bx, by,
                        attackingSide = defSide,
                        lineText = if (willRed) "تدخل عنيف! الحكم يُخرج البطاقة الحمراء!" else if (willYellow) "صافرة ومخالفة وإنذار!" else "صافرة خطأ من الحكم",
                        actorName = defender.name,
                    ),
                ),
                outcomeKind = when {
                    willRed -> MatchEventKind.RED_CARD
                    willYellow -> MatchEventKind.YELLOW_CARD
                    isBoxFreeKick -> MatchEventKind.FREE_KICK
                    else -> MatchEventKind.FOUL
                },
                outcomeCommentary = commentary,
                outcomeBadge = if (willRed) "طرد" else if (willYellow) "إنذار" else if (isBoxFreeKick) "ركلة حرة" else "خطأ",
                causesFoul = true,
                causesYellowCard = willYellow,
                causesRedCard = directRed,
                causesFreeKick = isBoxFreeKick,
                causesTackle = true,
                targetPlayerIdForCardOrInjury = defender.playerId,
                targetSideForCardOrInjury = defSide,
                fromX = bx - dir * 0.08f, fromY = by, toX = bx, toY = by,
            )
        }

        // Occasional non-shot tactical moment: offside trap or throw-in
        val tacticalMomentThreshold = injuryChance + effFoulProb + 0.085
        if (eventRoll < tacticalMomentThreshold) {
            val isOffside = random.nextBoolean()
            val lineX = if (attackingSide == 0) 0.72f + random.nextFloat() * 0.08f else 0.20f + random.nextFloat() * 0.08f
            val bx = if (isOffside) lineX + dir * 0.03f else (0.35f + random.nextFloat() * 0.30f)
            val by = if (isOffside) (0.30f + random.nextFloat() * 0.40f) else if (random.nextBoolean()) 0.04f else 0.96f
            return ActiveHighlight(
                id = UUID.randomUUID().toString(),
                minute = minute,
                stoppageMinute = stoppage,
                attackingSide = attackingSide,
                primaryPlayerId = shooter.playerId,
                primaryPlayerName = shooter.name,
                secondaryPlayerName = passer.name,
                frames = listOf(
                    HighlightFrame(
                        stepKind = if (isOffside) HighlightStepKind.OFFSIDE else HighlightStepKind.THROW_IN,
                        ballX = bx, ballY = by, actorX = bx - dir * 0.08f, actorY = by,
                        targetX = bx, targetY = by, attackingSide = attackingSide,
                        lineText = if (isOffside) "راية التسلل ترتفع على ${GameEngine.shortName(shooter.name)}!" else "رمية تماس سريعة لبناء هجمة على الطرف",
                        actorName = if (isOffside) shooter.name else passer.name,
                        offsideLineX = if (isOffside) lineX else null,
                    )
                ),
                outcomeKind = if (isOffside) MatchEventKind.OFFSIDE else MatchEventKind.THROW_IN,
                outcomeCommentary = if (isOffside) {
                    "🚩 تسلل على ${GameEngine.shortName(shooter.name)} بعد مصيدة دفاعية ذكية"
                } else {
                    "↩️ رمية تماس لـ $atkClub ينفذها ${GameEngine.shortName(passer.name)}"
                },
                outcomeBadge = if (isOffside) "تسلل" else "تماس",
                causesOffside = isOffside,
                causesThrowIn = !isOffside,
                fromX = bx - dir * 0.08f, fromY = by, toX = bx, toY = by,
            )
        }

        // Build-up & Shot Highlight (includes through ball, cross, overlap, corner, free kick, penalty, deflection, VAR!)
        val strengthRatio = (atkStr / defStr.coerceAtLeast(35.0)).pow(1.65).coerceIn(0.48, 2.05)
        val chanceRoll = random.nextDouble()
        val chanceType = when {
            chanceRoll < 0.016 -> 4 // realistic penalty rate (~0.25-0.32 per match)
            chanceRoll < 0.14 -> 3 // corner / free kick set-piece
            chanceRoll < 0.43 -> 0 // through ball
            chanceRoll < 0.72 -> 1 // wing cross / overlap
            else -> 2 // dribble / edge-of-box shot
        }
        val laneY = when (chanceType) {
            1 -> if (random.nextBoolean()) 0.14f else 0.86f
            else -> (0.28f + random.nextFloat() * 0.44f)
        }
        val boxX = (0.5f + dir * (0.26f + random.nextFloat() * 0.13f)).coerceIn(0.11f, 0.89f)
        val boxY = (0.36f + random.nextFloat() * 0.28f)
        val midX = (0.5f + dir * (random.nextFloat() * 0.12f)).coerceIn(0.32f, 0.68f)

        // Realistic xG per chance quality
        val baseXg = when (chanceType) {
            4 -> 0.72 // penalty kick
            3 -> 0.09 + random.nextDouble() * 0.14 // corner / free kick
            0 -> 0.17 + random.nextDouble() * 0.21 // one-on-one / through ball
            1 -> 0.10 + random.nextDouble() * 0.15 // header from cross / overlap
            else -> 0.06 + random.nextDouble() * 0.12 // dribble / edge of box
        }
        val shooterQuality = ((shooter.baseRating - 55) / 50.0).coerceIn(0.1, 0.9)
        val talkAdj = shooter.talkModifier.toDouble()
        val staminaAdj = (shooter.stamina / 100.0) * 0.12 + 0.88
        val gkSaveFactor = ((keeper.baseRating - 58) / 80.0).coerceIn(0.0, 0.35)
        val envFactor = weather.xgMult * pitch.xgMult * crowdBoost

        val oppInstrXgMult = if (isOpponentAttacking) {
            AssistantAndPlanEngine.oppositionXgMultiplier(session.activeOppositionInstructions, shooter.name)
        } else 1.0
        val finalXg = (baseXg * tacFactor * envFactor * oppInstrXgMult * (0.78 + 0.42 * strengthRatio) * staminaAdj * (1.0 + talkAdj))
            .coerceIn(0.04, if (chanceType == 4) 0.80 else 0.60)
        val rawScoreProb = if (chanceType == 4) {
            (0.76 + (shooterQuality - 0.5) * 0.16 - gkSaveFactor * 0.25).coerceIn(0.55, 0.88)
        } else {
            (finalXg * (0.58 + shooterQuality * 0.26 - gkSaveFactor * 0.50)).coerceIn(0.03, 0.48)
        }
        val isBigChance = finalXg >= 0.28 || chanceType == 4

        val shotRoll = random.nextDouble()
        val isDeflected = chanceType != 4 && random.nextDouble() < 0.14
        val outcomeKind: MatchEventKind
        val isGoal: Boolean
        val isOnTarget: Boolean
        val isCorner: Boolean
        val diveY: Float
        val finalBallY: Float
        val outcomeText: String
        val finalFrameLine: String

        when {
            shotRoll < rawScoreProb -> {
                outcomeKind = if (chanceType == 4) MatchEventKind.PENALTY else MatchEventKind.GOAL
                isGoal = true
                isOnTarget = true
                isCorner = false
                finalBallY = if (random.nextBoolean()) 0.44f else 0.56f
                diveY = 1f - finalBallY
                finalFrameLine = if (chanceType == 4) "جووول من ركلة جزاء!" else "الكورة في الشباك! جووووول!"
                outcomeText = if (chanceType == 4) {
                    "⚽ جوووول! ${GameEngine.shortName(shooter.name)} ينفذ ركلة الجزاء بنجاح لـ $atkClub!"
                } else {
                    listOf(
                        "جوووووول! ${GameEngine.shortName(shooter.name)} يمزّق الشباك بهدف عالمي لـ $atkClub!",
                        "هدف رائع! ${GameEngine.shortName(shooter.name)} يسجل بعد تمريرة ذكية من ${GameEngine.shortName(passer.name)}!",
                        "في المرمى! ${GameEngine.shortName(shooter.name)} يحسمها بثقة ويفرح جماهير $atkClub!",
                    ).random(random)
                }
            }
            shotRoll < rawScoreProb + 0.31 -> {
                outcomeKind = MatchEventKind.SAVE
                isGoal = false
                isOnTarget = true
                isCorner = random.nextDouble() < 0.55
                finalBallY = (0.42f + random.nextFloat() * 0.16f)
                diveY = finalBallY
                finalFrameLine = "تصدي رائع من ${GameEngine.shortName(keeper.name)}!"
                outcomeText = "🧤 تصدي خرافي من ${GameEngine.shortName(keeper.name)} لتسديدة ${GameEngine.shortName(shooter.name)}" +
                    if (isCorner) " وتخرج لركنية!" else "!"
            }
            shotRoll < rawScoreProb + 0.40 -> {
                outcomeKind = if (isDeflected) MatchEventKind.DEFLECTION else MatchEventKind.WOODWORK
                isGoal = false
                isOnTarget = false
                isCorner = isDeflected
                finalBallY = if (random.nextBoolean()) 0.39f else 0.61f
                diveY = 0.5f
                finalFrameLine = if (isDeflected) "ارتداد من المدافع وتخرج لركنية!" else "يا خبر! في العارضة!"
                outcomeText = if (isDeflected) {
                    "🛡️ تسديدة ${GameEngine.shortName(shooter.name)} ترتد من الدفاع وتتحول لركنية"
                } else {
                    "💥 العارضة تحرم ${GameEngine.shortName(shooter.name)} من هدف محقق لـ $atkClub!"
                }
            }
            else -> {
                outcomeKind = MatchEventKind.MISS
                isGoal = false
                isOnTarget = false
                isCorner = false
                finalBallY = if (random.nextBoolean()) 0.31f else 0.69f
                diveY = 0.5f
                finalFrameLine = "ضاعت الكورة خارج المرمى!"
                outcomeText = "😱 ${GameEngine.shortName(shooter.name)} يضيّع فرصة خطيرة فوق العارضة"
            }
        }

        // Occasional VAR check on goals (borderline offside check ~13% of open-play goals, overturned ~35% of checks)
        val hasVarCheck = isGoal && chanceType != 4 && random.nextDouble() < 0.13
        val varOverturned = hasVarCheck && random.nextDouble() < 0.35
        val finalCausesGoal = isGoal && !varOverturned
        val finalOutcomeKind = if (varOverturned) MatchEventKind.VAR else outcomeKind
        val finalOutcomeText = if (varOverturned) {
            "📺 بعد مراجعة VAR: إلغاء هدف ${GameEngine.shortName(shooter.name)} بداعي التسلل!"
        } else if (hasVarCheck) {
            "$outcomeText (📺 VAR أكد صحة الهدف)"
        } else outcomeText

        val buildLine = when (chanceType) {
            4 -> "صافرة ركلة جزاء لـ $atkClub! ${GameEngine.shortName(shooter.name)} يتقدم للتنفيذ"
            3 -> "ركلة ركنية/حرة خطيرة لـ $atkClub ينفذها ${GameEngine.shortName(passer.name)}"
            0 -> "بداية هجمة منظمة من ${GameEngine.shortName(passer.name)} في وسط الملعب..."
            1 -> "انطلاقة سريعة وتداخل (Overlap) على الطرف من ${GameEngine.shortName(passer.name)}!"
            else -> "${GameEngine.shortName(shooter.name)} يستلم الكرة ويبحث عن ثغرة..."
        }
        val moveLine = when (chanceType) {
            4 -> "الكل يحبس أنفاسه أمام علامة الجزاء!"
            3 -> "الكرة تعبر داخل منطقة الجزاء وسط ازدحام..."
            0 -> "تمريرة بينية قاتلة نحو ${GameEngine.shortName(shooter.name)} داخل المنطقة!"
            1 -> "عرضية متقنة من ${GameEngine.shortName(passer.name)} على رأس ${GameEngine.shortName(shooter.name)}!"
            else -> "${GameEngine.shortName(shooter.name)} يراوغ الدفاع ويقترب من المرمى!"
        }
        val shotLine = if (isDeflected && !isGoal) "تسديدة تغيّر اتجاهها بعد لمسة مدافع!" else "تسديدة قوية من ${GameEngine.shortName(shooter.name)} باتجاه المرمى!"

        val endBallX = if (isGoal) netX else if (outcomeKind == MatchEventKind.SAVE) gkX else goalX
        val endStepKind = when {
            chanceType == 4 && isGoal -> HighlightStepKind.GOAL_NET
            isDeflected && outcomeKind == MatchEventKind.DEFLECTION -> HighlightStepKind.DEFLECTION
            outcomeKind == MatchEventKind.GOAL -> HighlightStepKind.GOAL_NET
            outcomeKind == MatchEventKind.SAVE -> HighlightStepKind.SAVE
            outcomeKind == MatchEventKind.WOODWORK -> HighlightStepKind.WOODWORK
            else -> HighlightStepKind.MISS
        }

        val baseFrames = mutableListOf(
            HighlightFrame(
                stepKind = when (chanceType) {
                    4 -> HighlightStepKind.PENALTY
                    3 -> HighlightStepKind.CORNER
                    else -> HighlightStepKind.BUILD_UP
                },
                ballX = midX,
                ballY = laneY,
                actorX = midX,
                actorY = laneY,
                targetX = boxX,
                targetY = boxY,
                attackingSide = attackingSide,
                lineText = buildLine,
                actorName = passer.name,
                isOverlap = chanceType == 1,
            ),
            HighlightFrame(
                stepKind = when (chanceType) {
                    4 -> HighlightStepKind.PENALTY
                    3 -> HighlightStepKind.CROSS
                    0 -> HighlightStepKind.THROUGH_BALL
                    1 -> HighlightStepKind.CROSS
                    else -> HighlightStepKind.DRIBBLE
                },
                ballX = boxX,
                ballY = boxY,
                actorX = midX,
                actorY = laneY,
                targetX = boxX,
                targetY = boxY,
                attackingSide = attackingSide,
                lineText = moveLine,
                showPassLine = chanceType != 2 && chanceType != 4,
                actorName = passer.name,
                secondaryName = shooter.name,
                offsideLineX = if (chanceType == 0) boxX - dir * 0.02f else null,
                isOverlap = chanceType == 1,
            ),
            HighlightFrame(
                stepKind = HighlightStepKind.SHOT,
                ballX = (boxX + goalX) * 0.5f,
                ballY = (boxY + finalBallY) * 0.5f,
                actorX = boxX,
                actorY = boxY,
                targetX = endBallX,
                targetY = finalBallY,
                attackingSide = attackingSide,
                lineText = shotLine,
                showShotArc = true,
                actorName = shooter.name,
                keeperDiveY = 0.5f,
            ),
            HighlightFrame(
                stepKind = endStepKind,
                ballX = endBallX,
                ballY = finalBallY,
                actorX = boxX,
                actorY = boxY,
                targetX = endBallX,
                targetY = finalBallY,
                attackingSide = attackingSide,
                lineText = finalFrameLine,
                showShotArc = true,
                triggerNetRipple = finalCausesGoal,
                actorName = shooter.name,
                secondaryName = keeper.name,
                keeperDiveY = diveY,
            ),
        )
        if (hasVarCheck) {
            baseFrames.add(
                HighlightFrame(
                    stepKind = HighlightStepKind.VAR_CHECK,
                    ballX = endBallX,
                    ballY = finalBallY,
                    actorX = boxX,
                    actorY = boxY,
                    targetX = endBallX,
                    targetY = finalBallY,
                    attackingSide = attackingSide,
                    lineText = if (varOverturned) "📺 قرار VAR: إلغاء الهدف للتسلل!" else "📺 قرار VAR: الهدف صحيح واحتسابه رسمياً!",
                    isVarReview = true,
                    offsideLineX = boxX - dir * 0.01f,
                    actorName = shooter.name,
                )
            )
        }

        return ActiveHighlight(
            id = UUID.randomUUID().toString(),
            minute = minute,
            stoppageMinute = stoppage,
            attackingSide = attackingSide,
            primaryPlayerId = shooter.playerId,
            primaryPlayerName = shooter.name,
            secondaryPlayerName = passer.name,
            keeperName = keeper.name,
            frames = baseFrames,
            xg = (finalXg * 100.0).roundToInt() / 100.0,
            outcomeKind = finalOutcomeKind,
            outcomeCommentary = finalOutcomeText,
            outcomeBadge = when {
                varOverturned -> "VAR إلغاء"
                hasVarCheck -> "VAR تأكيد"
                chanceType == 4 -> "ركلة جزاء"
                finalCausesGoal -> "هدف"
                isBigChance -> "فرصة كبيرة"
                chanceType == 3 -> "ثابتة"
                else -> ""
            },
            causesGoal = finalCausesGoal,
            causesShot = true,
            causesShotOnTarget = isOnTarget && !varOverturned,
            causesBigChance = isBigChance,
            causesCorner = isCorner || chanceType == 3,
            causesPenalty = chanceType == 4,
            causesVarCheck = hasVarCheck,
            varDisallowedGoal = varOverturned,
            fromX = midX,
            fromY = laneY,
            toX = boxX,
            toY = boxY,
        )
    }

    /**
     * Execute a live substitution following strict FIFA rules:
     * 5 subs max total, 3 in-play stoppages/windows (multiple subs in the same pause share 1 window),
     * halftime substitutions are FREE (do NOT consume a window!).
     */
    fun executeLiveSubstitution(
        state: GameState,
        session: LiveMatchSession,
        outPlayerId: String,
        inPlayerId: String,
    ): Pair<GameState, LiveMatchSession> {
        if (session.subsUsed >= session.maxSubs) return state to session
        val isHalftime = session.phase == MatchPhase.HALFTIME
        if (!isHalftime && !session.windowOpenThisPause && session.subWindowsUsed >= session.maxSubWindows) {
            return state to session
        }

        val myList = session.myLivePlayers.toMutableList()
        val outIdx = myList.indexOfFirst { it.playerId == outPlayerId && it.isOnPitch && !it.redCard }
        val inIdx = myList.indexOfFirst { it.playerId == inPlayerId && !it.isOnPitch && !it.redCard && it.subbedOutAt < 0 }
        if (outIdx < 0 || inIdx < 0) return state to session

        val outP = myList[outIdx]
        val inP = myList[inIdx]
        val subMin = max(1, session.currentMinute)

        // Update live match player states
        myList[outIdx] = outP.copy(isOnPitch = false, subbedOutAt = subMin, slotIndex = inP.slotIndex)
        myList[inIdx] = inP.copy(
            isOnPitch = true,
            subbedInAt = subMin,
            slotIndex = outP.slotIndex,
            stamina = inP.stamina.coerceAtLeast(94f),
            mood = PlayerMood.FOCUSED,
        )

        val consumesWindow = !isHalftime && !session.windowOpenThisPause
        val nextWindowsUsed = session.subWindowsUsed + if (consumesWindow) 1 else 0
        val nextWindowOpen = if (isHalftime) false else true
        val nextSubsUsed = session.subsUsed + 1

        // Also mirror swap in GameState roster so tactics/squad remain consistent
        val gOutIdx = state.myTeam.players.indexOfFirst { it.id == outPlayerId }
        val gInIdx = state.myTeam.players.indexOfFirst { it.id == inPlayerId }
        val updatedState = if (gOutIdx in 0..10 && gInIdx >= 11) {
            GameEngine.swapPlayers(state, gOutIdx, gInIdx)
        } else state

        val windowText = if (isHalftime) "تبديل استراحة مجاني" else "نافذة $nextWindowsUsed/${session.maxSubWindows}"
        val event = MatchEvent(
            minute = subMin,
            stoppageMinute = session.stoppageElapsed,
            sideIndex = session.mySideIndex,
            playerName = inP.name,
            kind = MatchEventKind.SUB,
            commentary = "🔄 تبديل ($nextSubsUsed/${session.maxSubs} • $windowText): خروج ${GameEngine.shortName(outP.name)} ودخول ${GameEngine.shortName(inP.name)}",
            badgeNote = if (isHalftime) "مجاني" else "$nextSubsUsed/${session.maxSubs}",
        )

        val updatedSession = session.copy(
            liveHomePlayers = if (session.mySideIndex == 0) myList else session.liveHomePlayers,
            liveAwayPlayers = if (session.mySideIndex == 1) myList else session.liveAwayPlayers,
            subsUsed = nextSubsUsed,
            subWindowsUsed = nextWindowsUsed,
            windowOpenThisPause = nextWindowOpen,
            halftimeSubUsed = if (isHalftime) true else session.halftimeSubUsed,
            halftimeSubNote = if (isHalftime) "دخل ${GameEngine.shortName(inP.name)} بدل ${GameEngine.shortName(outP.name)} ($nextSubsUsed/${session.maxSubs})" else session.halftimeSubNote,
            injuryAlertPlayerId = if (session.injuryAlertPlayerId == outPlayerId) null else session.injuryAlertPlayerId,
            forcedPauseReason = if (session.injuryAlertPlayerId == outPlayerId) null else session.forcedPauseReason,
            feed = listOf(event) + session.feed,
        )
        return updatedState to updatedSession
    }

    /**
     * Live tactic adjustment for Formation, Mentality (0..4), or Pressing (0..4).
     */
    fun applyLiveTacticChange(
        state: GameState,
        session: LiveMatchSession,
        formationIndex: Int = session.liveFormationIndex,
        mentalityIndex: Int = session.liveMentalityIndex,
        pressingIndex: Int = session.livePressingIndex,
    ): Pair<GameState, LiveMatchSession> {
        val safeForm = formationIndex.coerceIn(GameConstants.FORMATIONS.indices)
        val safeMent = mentalityIndex.coerceIn(GameConstants.MENTALITIES.indices)
        val safePress = pressingIndex.coerceIn(GameConstants.DEF_STYLES.indices)

        val changes = mutableListOf<String>()
        if (safeForm != session.liveFormationIndex) changes.add("الخطة: ${GameConstants.FORMATIONS[safeForm].name}")
        if (safeMent != session.liveMentalityIndex) changes.add("العقلية: ${GameConstants.MENTALITIES[safeMent]}")
        if (safePress != session.livePressingIndex) changes.add("الضغط: ${GameConstants.DEF_STYLES[safePress]}")
        if (changes.isEmpty()) return state to session

        val updatedState = state.copy(
            formationIndex = safeForm,
            tactics = state.tactics.copy(mentality = safeMent, defStyle = safePress),
        )
        val event = MatchEvent(
            minute = max(1, session.currentMinute),
            stoppageMinute = session.stoppageElapsed,
            sideIndex = session.mySideIndex,
            playerName = state.coachName,
            kind = MatchEventKind.TACTIC,
            commentary = "🧠 تعديل تكتيكي: ${changes.joinToString(" • ")}",
        )
        val updatedSession = session.copy(
            liveFormationIndex = safeForm,
            liveMentalityIndex = safeMent,
            livePressingIndex = safePress,
            feed = listOf(event) + session.feed,
        )
        return updatedState to updatedSession
    }

    /**
     * Team-wide touchline shout with individualized reactions driven by morale, scoreline, and personality trait!
     */
    fun applyTouchlineShout(
        session: LiveMatchSession,
        shout: TouchlineShoutType,
    ): LiveMatchSession {
        if (session.currentMinute < session.shoutCooldownUntil && session.phase != MatchPhase.HALFTIME) {
            return session
        }
        val diff = session.myGoalsNow - session.oppGoalsNow
        val morale = session.myTeamMoraleLive
        var pos = 0
        var neu = 0
        var neg = 0

        val updatedList = session.myLivePlayers.map { p ->
            if (!p.isOnPitch || p.redCard) p
            else {
                val reaction = evaluateShoutReaction(shout, p.trait, diff, morale)
                when (reaction.first) {
                    PlayerMood.INSPIRED, PlayerMood.HAPPY, PlayerMood.FOCUSED -> pos++
                    PlayerMood.NEUTRAL -> neu++
                    else -> neg++
                }
                val newMod = (p.talkModifier + reaction.second).coerceIn(-0.08f, 0.11f)
                val newRating = (p.rating + reaction.second * 1.4f).coerceIn(4.0f, 10.0f)
                p.copy(
                    mood = reaction.first,
                    talkModifier = newMod,
                    rating = newRating,
                    lastReactionText = reaction.third,
                )
            }
        }

        val moraleDelta = (pos - neg).coerceIn(-5, 6)
        val summaryMsg = "${shout.emoji} ${shout.label}: $pos متفاعل إيجابياً • $neu محايد • $neg مضغوط"
        val summary = ShoutReactionSummary(
            shoutLabel = shout.label,
            positiveCount = pos,
            neutralCount = neu,
            negativeCount = neg,
            message = summaryMsg,
            minute = max(1, session.currentMinute),
        )
        val event = MatchEvent(
            minute = max(1, session.currentMinute),
            stoppageMinute = session.stoppageElapsed,
            sideIndex = session.mySideIndex,
            playerName = "المدرب",
            kind = MatchEventKind.SHOUT,
            commentary = "📢 صرخة من الخط: \"${shout.label}\" — ($pos إيجابي، $neg متوتر)",
        )
        return session.copy(
            liveHomePlayers = if (session.mySideIndex == 0) updatedList else session.liveHomePlayers,
            liveAwayPlayers = if (session.mySideIndex == 1) updatedList else session.liveAwayPlayers,
            shoutCooldownUntil = max(1, session.currentMinute) + 10,
            lastShoutSummary = summary,
            myTeamMoraleLive = (morale + moraleDelta).coerceIn(15, 100),
            feed = listOf(event) + session.feed,
        )
    }

    private fun evaluateShoutReaction(
        shout: TouchlineShoutType,
        trait: String,
        goalDiff: Int,
        morale: Int,
    ): Triple<PlayerMood, Float, String> {
        return when (shout) {
            TouchlineShoutType.ENCOURAGE -> when {
                trait == "مجتهد في التمرين" || trait == "قائد بالفطرة" -> Triple(PlayerMood.INSPIRED, 0.035f, "متحفّز جداً للتشجيع")
                goalDiff <= 0 -> Triple(PlayerMood.HAPPY, 0.025f, "ارتاحت نفسيته وبقى أنشط")
                else -> Triple(PlayerMood.FOCUSED, 0.015f, "مستمر بنفس الروح")
            }
            TouchlineShoutType.DEMAND_MORE -> when {
                trait == "طموح" || trait == "بيحب الماتشات الكبيرة" -> Triple(PlayerMood.INSPIRED, 0.045f, "أخذها تحدي شخصي!")
                trait == "عصبي" && (goalDiff < 0 || morale < 55) -> Triple(PlayerMood.FRUSTRATED, -0.03f, "اتعصب وزاد توتره")
                goalDiff >= 2 -> Triple(PlayerMood.NERVOUS, -0.015f, "شايف إنه مضغوط زيادة")
                goalDiff < 0 -> Triple(PlayerMood.FOCUSED, 0.025f, "استجاب ورفع رتمه")
                else -> Triple(PlayerMood.NEUTRAL, 0.01f, "مركز في الملعب")
            }
            TouchlineShoutType.PRAISE -> when {
                goalDiff > 0 -> Triple(PlayerMood.HAPPY, 0.03f, "فرحان بالإشادة وواثق")
                goalDiff < 0 -> Triple(PlayerMood.NERVOUS, -0.02f, "مستغرب الإشادة وهم خسرانين")
                else -> Triple(PlayerMood.HAPPY, 0.015f, "سعيد بدعمك")
            }
            TouchlineShoutType.FOCUS -> when {
                trait == "هادي ومركز" || trait == "قائد بالفطرة" -> Triple(PlayerMood.FOCUSED, 0.038f, "تركيزه في القمة")
                trait == "عصبي" -> Triple(PlayerMood.NEUTRAL, 0.01f, "حاول يهدى")
                else -> Triple(PlayerMood.FOCUSED, 0.02f, "استوعب التوجيه")
            }
            TouchlineShoutType.FIRE_UP -> when {
                trait == "بيحب الماتشات الكبيرة" || trait == "طموح" -> Triple(PlayerMood.INSPIRED, 0.042f, "مشتعل حماساً!")
                trait == "عصبي" -> Triple(PlayerMood.FRUSTRATED, -0.02f, "اندفع بزيادة وقلق")
                else -> Triple(PlayerMood.INSPIRED, 0.022f, "زاد الحماس والضغط")
            }
            TouchlineShoutType.CALM_DOWN -> when {
                trait == "عصبي" -> Triple(PlayerMood.FOCUSED, 0.04f, "هدى ورجع لتركيزه!")
                trait == "هادي ومركز" -> Triple(PlayerMood.FOCUSED, 0.028f, "تحكم ممتاز بالإيقاع")
                goalDiff < 0 -> Triple(PlayerMood.NERVOUS, -0.012f, "عايز يلعب أسرع")
                else -> Triple(PlayerMood.HAPPY, 0.018f, "متوازن وهادئ")
            }
        }
    }

    /**
     * Individual 1-on-1 talk with a specific player on the pitch (Praise, Encourage, Demand More).
     */
    fun applyIndividualTalk(
        session: LiveMatchSession,
        playerId: String,
        talkType: IndividualTalkType,
    ): LiveMatchSession {
        val myList = session.myLivePlayers.toMutableList()
        val idx = myList.indexOfFirst { it.playerId == playerId && it.isOnPitch && !it.redCard }
        if (idx < 0) return session
        val p = myList[idx]
        if (session.currentMinute < p.talkCooldownUntil && session.phase != MatchPhase.HALFTIME) return session

        val diff = session.myGoalsNow - session.oppGoalsNow
        val (mood, modDelta, quote) = when (talkType) {
            IndividualTalkType.PRAISE -> when {
                p.rating >= 7.0f || p.goals > 0 -> Triple(PlayerMood.INSPIRED, 0.055f, "«شكراً يا كوتش، هفضل أقدم كل اللي عندي!»")
                p.trait == "عصبي" -> Triple(PlayerMood.HAPPY, 0.03f, "«الكلام ده فرق معايا جداً!»")
                diff < 0 && p.rating < 6.3f -> Triple(PlayerMood.NERVOUS, -0.018f, "«حاسس إني مقصر ومحتاج أركز أكتر»")
                else -> Triple(PlayerMood.HAPPY, 0.032f, "«مبسوط بثقتك فيّا»")
            }
            IndividualTalkType.ENCOURAGE -> when {
                p.mood == PlayerMood.NERVOUS || p.mood == PlayerMood.FRUSTRATED -> Triple(PlayerMood.FOCUSED, 0.05f, "«تمام يا كوتش، استعدت هدوئي!»")
                p.trait == "مجتهد في التمرين" -> Triple(PlayerMood.INSPIRED, 0.045f, "«هجري لكل كرة لآخر ثانية!»")
                else -> Triple(PlayerMood.HAPPY, 0.03f, "«معاك يا كوتش، هننجزها»")
            }
            IndividualTalkType.DEMAND_MORE -> when {
                p.trait == "طموح" || p.trait == "بيحب الماتشات الكبيرة" || p.trait == "قائد بالفطرة" ->
                    Triple(PlayerMood.INSPIRED, 0.062f, "«هتشوف نسخة تانية مني حالاً!»")
                p.trait == "عصبي" && (p.rating < 6.3f || session.myTeamMoraleLive < 50) ->
                    Triple(PlayerMood.FRUSTRATED, -0.035f, "«الضغط ده مش بيساعدني دلوقتي...»")
                else -> Triple(PlayerMood.FOCUSED, 0.025f, "«حاضر يا كوتش، هشد أكتر»")
            }
        }

        myList[idx] = p.copy(
            mood = mood,
            talkModifier = (p.talkModifier + modDelta).coerceIn(-0.08f, 0.12f),
            rating = (p.rating + modDelta * 1.8f).coerceIn(4.0f, 10.0f),
            talkCooldownUntil = max(1, session.currentMinute) + 15,
            lastReactionText = quote,
        )
        val event = MatchEvent(
            minute = max(1, session.currentMinute),
            stoppageMinute = session.stoppageElapsed,
            sideIndex = session.mySideIndex,
            playerName = p.name,
            kind = MatchEventKind.TALK,
            commentary = "🗣️ حديث خاص مع ${GameEngine.shortName(p.name)} (${talkType.label}): ${mood.emoji} ${mood.label}",
        )
        return session.copy(
            liveHomePlayers = if (session.mySideIndex == 0) myList else session.liveHomePlayers,
            liveAwayPlayers = if (session.mySideIndex == 1) myList else session.liveAwayPlayers,
            feed = listOf(event) + session.feed,
        )
    }

    /**
     * Rich Halftime Team Talk with individualized reactions and second-half tactical multipliers.
     */
    fun applyHalftimeTalk(
        state: GameState,
        session: LiveMatchSession,
        talkIndex: Int,
        random: Random = Random.Default,
    ): LiveMatchSession {
        val diff = session.myGoalsNow - session.oppGoalsNow
        val (label, attMult, defMult, shoutEq) = when (talkIndex) {
            0 -> Quad("اضغطوا وهاجموا", 1.22, 1.14, TouchlineShoutType.FIRE_UP)
            1 -> Quad("اقفلوا ورا", 0.86, 0.78, TouchlineShoutType.CALM_DOWN)
            3 -> Quad("شجّعهم وحفّزهم", 1.08, 0.94, TouchlineShoutType.ENCOURAGE)
            4 -> Quad("حزم ومطالبة بالمزيد", 1.16, 1.02, TouchlineShoutType.DEMAND_MORE)
            else -> Quad("كملوا كده", 1.05, 0.98, TouchlineShoutType.FOCUS)
        }

        var pos = 0
        var neg = 0
        val updatedPlayers = session.myLivePlayers.map { p ->
            if (!p.isOnPitch || p.redCard) p
            else {
                val (mood, modDelta, text) = evaluateShoutReaction(shoutEq, p.trait, diff, session.myTeamMoraleLive)
                if (modDelta >= 0.01f) pos++ else if (modDelta < 0f) neg++
                // Slight halftime breather recovery!
                val recovered = (p.stamina + 6f).coerceAtMost(100f)
                p.copy(
                    stamina = recovered,
                    mood = mood,
                    talkModifier = (p.talkModifier + modDelta).coerceIn(-0.08f, 0.12f),
                    lastReactionText = text,
                )
            }
        }

        val summary = "حديث الاستراحة: \"$label\" • $pos متحفّزين" + if (neg > 0) " • $neg مضغوطين" else ""
        val event = MatchEvent(
            minute = 45,
            sideIndex = session.mySideIndex,
            playerName = "المدرب",
            kind = MatchEventKind.SHOUT,
            commentary = "🎙️ $summary",
        )
        return session.copy(
            phase = MatchPhase.SECOND_HALF,
            currentMinute = 45,
            stoppageMinutes = 0,
            stoppageElapsed = 0,
            isPaused = false,
            windowOpenThisPause = false,
            forcedPauseReason = null,
            halftimeTalkApplied = label,
            lastHalftimeSummary = summary,
            halftimeTalkAttackMult = attMult,
            halftimeTalkDefenseMult = defMult,
            liveHomePlayers = if (session.mySideIndex == 0) updatedPlayers else session.liveHomePlayers,
            liveAwayPlayers = if (session.mySideIndex == 1) updatedPlayers else session.liveAwayPlayers,
            lastGoalBanner = null,
            goalBannerTicksLeft = 0,
            feed = listOf(event) + session.feed,
        )
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
