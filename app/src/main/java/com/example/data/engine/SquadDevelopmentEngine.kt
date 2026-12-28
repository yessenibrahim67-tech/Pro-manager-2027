package com.example.data.engine

import com.example.data.model.ClubManagementState
import com.example.data.model.GameState
import com.example.data.model.IndividualTrainingFocus
import com.example.data.model.Player
import com.example.data.model.PlayerPositionTraining
import com.example.data.model.SquadDevelopmentState
import com.example.data.model.StaffCandidate
import com.example.data.model.StaffMember
import com.example.data.model.TrainingSessionType
import com.example.data.model.YouthMatchResult
import com.example.data.model.YouthPlayer
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Phase 5 Engine:
 * - Weekly 7-day training plan & overload score (feeds into MedicalCentreEngine)
 * - Individual player focus & new position training (unlocks secondaryPosCodes at 100%)
 * - Tactical familiarity & role duty effects
 * - Youth scouting-estimate potential ranges & U21 / reserve matches
 * - Full 7-role coaching/backroom staff (hire, fire, quality-scaled advice)
 */
object SquadDevelopmentEngine {

    val DAY_LABELS = listOf("السبت", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة")

    val DUTIES = listOf("دفاع", "دعم", "هجوم")

    val POSITION_CODES = PositionSystemEngine.CANONICAL_POSITIONS

    val ALL_STAFF_ROLES: List<Pair<String, String>> = listOf(
        "مساعد المدرب" to "يرفع انسجام التكتيك وجودة التغييرات والنصائح أثناء المباراة",
        "مدرب اللياقة" to "يسرّع استشفاء اللاعبين ويخفف إجهاد التدريب الأسبوعي",
        "طبيب الفريق" to "يقلل مدة الإصابات وخطر الانتكاس ويحمي النجوم من الإجهاد",
        "مدرب الحراس" to "يطوّر تقييم حراس المرمى والشباب في المركز",
        "محلل الأداء" to "يكشف نقاط ضعف المنافس ويزيد دقة تقارير التكتيك والأرقام",
        "الكشاف الرئيسي" to "يضيّق مدى تقدير إمكانيات الناشئين ويرفع دقة تقارير الكشف",
        "المدير الرياضي" to "يساعد في تخطيط التشكيلة ومراقبة العقود وجودة التعاقدات",
    )

    private val CANDIDATE_FIRST_NAMES = listOf(
        "أحمد", "خالد", "طارق", "كريم", "يوسف", "سامح", "عمر", "مازن",
        "شريف", "هاني", "وائل", "رامي", "زياد", "مصطفى", "حسن", "تامر",
    )
    private val CANDIDATE_LAST_NAMES = listOf(
        "حسن", "الشناوي", "سليمان", "فؤاد", "عبد الله", "علي", "ناصر",
        "منصور", "السيد", "رمضان", "إبراهيم", "صبري", "عثمان", "جلال",
    )
    private val SPECIALTIES_BY_ROLE: Map<String, List<String>> = mapOf(
        "مساعد المدرب" to listOf("ضغط عالٍ", "استحواذ", "تحولات سريعة"),
        "مدرب اللياقة" to listOf("استشفاء سريع", "تحمّل بدني", "وقاية عضلية"),
        "طبيب الفريق" to listOf("تأهيل ركبة", "إصابات عضلية", "علوم رياضية"),
        "مدرب الحراس" to listOf("لعب بالقدم", "رد فعل", "كرات عرضية"),
        "محلل الأداء" to listOf("تحليل بيانات", "ركلات ثابتة", "قراءة المنافس"),
        "الكشاف الرئيسي" to listOf("مواهب أفريقية", "شباب تحت 21", "لاعبون مجانيون"),
        "المدير الرياضي" to listOf("تفاوض ذكي", "بناء أكاديمية", "توازن أجور"),
    )

    fun ensureInitial(state: GameState, random: Random = Random.Default): GameState {
        val ensuredStaffState = ensureFullStaffRoles(state, random)
        if (ensuredStaffState.squadDev != null) return ensuredStaffState

        val plan = defaultWeeklyPlan()
        val load = computeWeeklyLoadScore(plan)
        val fam = (64f + (state.round.coerceAtMost(12) * 2.2f) + ((state.clubMgmt?.trainingLevel ?: 1) * 1.5f))
            .coerceIn(55f, 94f)
        val dev = SquadDevelopmentState(
            weeklyPlan = plan,
            tacticalFamiliarity = fam,
            lastWeeklyLoadScore = load,
            lastTrainingNote = "تم تفعيل الخطة التدريبية الأسبوعية ومتابعة الانسجام التكتيكي.",
        )
        return ensuredStaffState.copy(squadDev = dev)
    }

    fun ensureFullStaffRoles(state: GameState, random: Random = Random.Default): GameState {
        val cm = state.clubMgmt ?: return state
        val existingRoles = cm.staff.map { it.role }.toSet()
        val missing = ALL_STAFF_ROLES.filter { (role, _) -> role !in existingRoles }
        if (missing.isEmpty()) return state

        val usedNames = cm.staff.map { it.name }.toMutableSet()
        val added = missing.mapIndexed { idx, (role, desc) ->
            val name = pickUniqueName(usedNames, random)
            usedNames.add(name)
            val specialties = SPECIALTIES_BY_ROLE[role].orEmpty()
            StaffMember(
                id = "staff_ext_${role.hashCode().let { abs(it) }}_$idx",
                role = role,
                name = name,
                level = 1,
                salary = 0.16f + (idx * 0.02f),
                bonusDesc = desc,
                specialty = if (specialties.isNotEmpty()) specialties[random.nextInt(specialties.size)] else "",
            )
        }
        return state.copy(clubMgmt = cm.copy(staff = cm.staff + added))
    }

    fun defaultWeeklyPlan(): List<TrainingSessionType> = listOf(
        TrainingSessionType.PHYSICAL,
        TrainingSessionType.TACTICAL,
        TrainingSessionType.ATTACK,
        TrainingSessionType.RECOVERY,
        TrainingSessionType.DEFENSE,
        TrainingSessionType.SET_PIECES,
        TrainingSessionType.RECOVERY,
    )

    fun computeWeeklyLoadScore(plan: List<TrainingSessionType>): Int {
        if (plan.isEmpty()) return 50
        val raw = plan.sumOf { it.fatigueDelta }
        // Default plan sum is 6+2+3-9+3+1-9 = -3; heavy plan (all physical) is +42; all recovery is -63
        return (54 + raw * 1.45).roundToInt().coerceIn(10, 100)
    }

    fun overloadRiskLabel(loadScore: Int): String = when {
        loadScore >= 78 -> "مرتفع جداً (خطر إصابات)"
        loadScore >= 64 -> "فوق المتوسط"
        loadScore >= 40 -> "متوازن وآمن"
        else -> "منخفض (استشفاء)"
    }

    fun staffLevelFor(state: GameState, roleKeyword: String): Int {
        return state.clubMgmt?.staff?.firstOrNull { it.role.contains(roleKeyword) }?.level ?: 0
    }

    fun coachQualityMultiplier(state: GameState): Float {
        val trainingLvl = (state.clubMgmt?.trainingLevel ?: 1).coerceIn(1, 5)
        val assistantLvl = staffLevelFor(state, "مساعد")
        val fitnessLvl = staffLevelFor(state, "لياقة")
        val gkLvl = staffLevelFor(state, "حراس")
        val staffAvg = (assistantLvl + fitnessLvl + gkLvl) / 3f
        return (0.86f + trainingLvl * 0.08f + staffAvg * 0.06f).coerceIn(0.85f, 1.60f)
    }

    fun setWeeklySession(
        state: GameState,
        dayIndex: Int,
        sessionType: TrainingSessionType,
    ): Pair<GameState, String> {
        val ensured = ensureInitial(state)
        val dev = ensured.squadDev ?: return ensured to "تعذر تحديث جدول التدريب."
        val safePlan = if (dev.weeklyPlan.size == 7) dev.weeklyPlan.toMutableList() else defaultWeeklyPlan().toMutableList()
        if (dayIndex !in 0..6) return ensured to "اليوم غير صالح."
        safePlan[dayIndex] = sessionType
        val newLoad = computeWeeklyLoadScore(safePlan)
        val note = "تحديث تدريب ${DAY_LABELS[dayIndex]} إلى: ${sessionType.label} (حمل الأسبوع: $newLoad/100 — ${overloadRiskLabel(newLoad)})."
        return ensured.copy(
            squadDev = dev.copy(
                weeklyPlan = safePlan,
                lastWeeklyLoadScore = newLoad,
                lastTrainingNote = note,
            )
        ) to note
    }

    fun setIndividualFocus(
        state: GameState,
        playerId: String,
        focus: IndividualTrainingFocus,
    ): Pair<GameState, String> {
        val ensured = ensureInitial(state)
        val dev = ensured.squadDev ?: return ensured to "تعذر تحديث التركيز الفردي."
        val player = ensured.myTeam.players.firstOrNull { it.id == playerId }
            ?: return ensured to "اللاعب غير موجود."
        val updated = dev.individualFocuses.toMutableMap().apply { put(playerId, focus) }
        val note = "تركيز ${GameEngine.shortName(player.name)} الفردي: ${focus.label}."
        return ensured.copy(
            squadDev = dev.copy(individualFocuses = updated, lastTrainingNote = note)
        ) to note
    }

    fun startPositionTraining(
        state: GameState,
        playerId: String,
        targetPosCode: String,
    ): Pair<GameState, String> {
        val ensured = ensureInitial(state)
        val dev = ensured.squadDev ?: return ensured to "تعذر بدء تدريب المركز الجديد."
        val player = ensured.myTeam.players.firstOrNull { it.id == playerId }
            ?: return ensured to "اللاعب غير موجود."
        val cleanPos = PositionSystemEngine.normalizePosCode(targetPosCode)
        val primary = PositionSystemEngine.normalizePosCode(player.posCode)
        if (cleanPos !in POSITION_CODES) return ensured to "المركز المختار غير صالح."
        if ((primary == "GK") != (cleanPos == "GK")) {
            return ensured to "لا يمكن إعادة تدريب حارس مرمى لمركز ميداني أو العكس."
        }
        if (cleanPos == primary) return ensured to "${GameEngine.shortName(player.name)} يجيد مركز $cleanPos بالفعل كمركز أساسي."
        if (cleanPos in player.secondaryPosCodes.map { PositionSystemEngine.normalizePosCode(it) }) {
            return ensured to "${GameEngine.shortName(player.name)} يجيد مركز $cleanPos كمركز ثانوي."
        }

        val updated = dev.positionTraining.toMutableMap().apply {
            val prev = this[playerId]
            val curEval = PositionSystemEngine.evaluatePosition(player, cleanPos)
            val initialProgress = if (prev?.targetPosCode == cleanPos) prev.progress else curEval.score.coerceIn(5, 45)
            put(playerId, PlayerPositionTraining(playerId = playerId, targetPosCode = cleanPos, progress = initialProgress))
        }
        val note = "بدأ ${GameEngine.shortName(player.name)} برنامج تأهيل طويل الأمد لمركز ${PositionSystemEngine.arabicLabelForPos(cleanPos)} ($cleanPos) — يستغرق عدة أشهر."
        return ensured.copy(
            squadDev = dev.copy(positionTraining = updated, lastTrainingNote = note)
        ) to note
    }

    fun defaultDutyForSlot(posCode: String): String = when (PositionSystemEngine.normalizePosCode(posCode)) {
        "GK", "CB", "DM" -> "دفاع"
        "ST", "SS", "RW", "LW" -> "هجوم"
        else -> "دعم"
    }

    fun setSlotDuty(state: GameState, slotIndex: Int, duty: String): GameState {
        if (slotIndex !in 0..10) return state
        val safeDuty = if (duty in DUTIES) duty else "دعم"
        val updated = state.tactics.slotDuties.toMutableMap().apply { put(slotIndex, safeDuty) }
        return state.copy(tactics = state.tactics.copy(slotDuties = updated))
    }

    /**
     * Called once per matchday cycle (before MedicalCentreEngine.onMatchdayTick so overload feeds injury risk).
     */
    fun applyWeeklyTrainingTick(
        state: GameState,
        roundCompleted: Int,
        random: Random = Random.Default,
    ): Pair<GameState, List<String>> {
        val ensured = ensureInitial(state)
        val dev = ensured.squadDev ?: return ensured to emptyList()
        val plan = if (dev.weeklyPlan.size == 7) dev.weeklyPlan else defaultWeeklyPlan()
        val coachMult = coachQualityMultiplier(ensured)
        val fitnessStaffLvl = staffLevelFor(ensured, "لياقة")
        val assistantLvl = staffLevelFor(ensured, "مساعد")
        val loadScore = computeWeeklyLoadScore(plan)
        val avgXp = plan.sumOf { it.xpGain } / 7f
        val famDelta = (plan.sumOf { it.famGain.toDouble() }.toFloat() / 7f) * (1f + assistantLvl * 0.12f)
        val nextFam = (dev.tacticalFamiliarity + famDelta - (if (roundCompleted % 6 == 0) 0.4f else 0f))
            .coerceIn(45f, 99f)

        val rawFatigueSum = plan.sumOf { it.fatigueDelta }
        val fitnessOffset = ((-rawFatigueSum * 0.25f) + fitnessStaffLvl * 0.8f).roundToInt().coerceIn(-8, 6)

        val news = mutableListOf<String>()
        val unlockedMsgs = mutableListOf<String>()
        val nextPosMap = dev.positionTraining.toMutableMap()

        val updatedPlayers = ensured.myTeam.players.map { p ->
            val isInjured = p.outMatches > 0 && p.outReason == "مصاب"
            if (isInjured) return@map p

            val focus = dev.individualFocuses[p.id] ?: IndividualTrainingFocus.BALANCED
            val ageBonus = if (p.age <= 22) 1.35f else if (p.age >= 31) 0.65f else 1.0f
            val gkBonus = if (p.group == "حارس") 1f + staffLevelFor(ensured, "حراس") * 0.08f else 1f
            val focusXpBonus = if (focus == IndividualTrainingFocus.BALANCED) 1.0f else 1.12f
            val xpAdd = (avgXp * coachMult * ageBonus * gkBonus * focusXpBonus * 0.55f).roundToInt().coerceAtLeast(1)

            var nextXp = p.trainingXp + xpAdd
            var nextRating = p.rating
            var nextAttrs = p.attributes
            if (nextXp >= 100 && p.rating < p.potential.coerceAtLeast(p.rating)) {
                nextXp -= 100
                nextRating = (p.rating + 1).coerceAtMost(99)
                nextAttrs = boostAttributesForFocus(p.attributes, focus)
                news.add("📈 تطور ${GameEngine.shortName(p.name)} في التدريب (${focus.label}) إلى تقييم $nextRating!")
            }

            val staminaSave = if (focus == IndividualTrainingFocus.STAMINA && fitnessOffset < 0) 2 else 0
            val nextFit = (p.fitness + fitnessOffset + staminaSave).coerceIn(48, 100)

            var nextSecondary = p.secondaryPosCodes
            var nextFamMap = p.positionFamiliarityMap
            val posJob = nextPosMap[p.id]
            if (posJob != null) {
                val targetNorm = PositionSystemEngine.normalizePosCode(posJob.targetPosCode)
                val gain = PositionSystemEngine.weeklyRetrainProgressGain(p, targetNorm, coachMult)
                val newProg = (posJob.progress + gain).coerceAtMost(100)
                val updatedMap = nextFamMap.toMutableMap()
                // Familiarity climbs realistically through awkward (30+) -> competent (55+) -> accomplished (75+) -> natural-like (88+)
                val mappedFamiliarity = (20 + (newProg * 0.68f)).roundToInt().coerceIn(20, 88)
                updatedMap[targetNorm] = maxOf(updatedMap[targetNorm] ?: 0, mappedFamiliarity)
                nextFamMap = updatedMap

                if (newProg >= 100) {
                    if (targetNorm !in nextSecondary.map { PositionSystemEngine.normalizePosCode(it) }) {
                        nextSecondary = nextSecondary + targetNorm
                    }
                    updatedMap[targetNorm] = maxOf(updatedMap[targetNorm] ?: 0, 85)
                    nextFamMap = updatedMap
                    nextPosMap.remove(p.id)
                    unlockedMsgs.add("🎯 بعد أشهر من التدريب، أتقن ${GameEngine.shortName(p.name)} مركز ${PositionSystemEngine.arabicLabelForPos(targetNorm)} ($targetNorm)!")
                } else {
                    nextPosMap[p.id] = posJob.copy(targetPosCode = targetNorm, progress = newProg)
                }
            }

            p.copy(
                rating = nextRating,
                trainingXp = nextXp.coerceIn(0, 120),
                fitness = nextFit,
                attributes = nextAttrs,
                secondaryPosCodes = nextSecondary,
                positionFamiliarityMap = nextFamMap,
            )
        }

        val updatedTeams = ensured.teams.mapIndexed { idx, t ->
            if (idx == ensured.myClubIndex) t.copy(players = updatedPlayers) else t
        }

        val youthResult = simulateYouthMatch(ensured, roundCompleted, random)
        val nextYouthMatches = (listOf(youthResult) + dev.youthMatches).take(16)
        if (youthResult.myGoals > youthResult.oppGoals) {
            news.add("🌱 فريق الرديف/الشباب فاز ${youthResult.myGoals}-${youthResult.oppGoals} على ${youthResult.opponentName}.")
        }
        news.addAll(unlockedMsgs)
        if (loadScore >= 78) {
            news.add("⚠️ الحمل التدريبي الأسبوعي مرتفع ($loadScore/100) — يرفع خطر الإصابات العضلية.")
        }

        val note = "الجولة $roundCompleted: انسجام تكتيكي ${nextFam.roundToInt()}% • جودة التدريب ×${String.format(java.util.Locale.US, "%.2f", coachMult)} • حمل الأسبوع $loadScore/100."
        val nextState = ensured.copy(
            teams = updatedTeams,
            squadDev = dev.copy(
                weeklyPlan = plan,
                positionTraining = nextPosMap,
                tacticalFamiliarity = nextFam,
                youthMatches = nextYouthMatches,
                lastWeeklyLoadScore = loadScore,
                lastTrainingNote = note,
            ),
        )
        return nextState to news.take(4)
    }

    private fun boostAttributesForFocus(
        attrs: Map<String, Int>,
        focus: IndividualTrainingFocus,
    ): Map<String, Int> {
        if (attrs.isEmpty()) return attrs
        val keys = when (focus) {
            IndividualTrainingFocus.TECHNIQUE -> listOf("التمرير", "المراوغة", "التحكم", "passing", "dribbling")
            IndividualTrainingFocus.FINISHING -> listOf("التسديد", "الإنهاء", "shooting", "finishing")
            IndividualTrainingFocus.DEFENDING -> listOf("الدفاع", "الافتكاك", "defending", "tackling")
            IndividualTrainingFocus.STAMINA -> listOf("اللياقة", "التحمل", "السرعة", "stamina", "pace")
            IndividualTrainingFocus.COMPOSURE -> listOf("التركيز", "الهدوء", "القيادة", "composure", "vision")
            IndividualTrainingFocus.BALANCED -> attrs.keys.take(2).toList()
        }
        val out = attrs.toMutableMap()
        var bumped = 0
        for (k in keys) {
            if (k in out) {
                out[k] = (out[k]!! + 1).coerceAtMost(99)
                bumped++
            }
        }
        if (bumped == 0) {
            out.keys.firstOrNull()?.let { first ->
                out[first] = (out[first]!! + 1).coerceAtMost(99)
            }
        }
        return out
    }

    fun simulateYouthMatch(
        state: GameState,
        roundCompleted: Int,
        random: Random = Random.Default,
    ): YouthMatchResult {
        val rivals = state.teams.filterIndexed { idx, _ -> idx != state.myClubIndex }
        val oppClub = if (rivals.isNotEmpty()) rivals[random.nextInt(rivals.size)].club else "الأكاديمية الوطنية"
        val myYouth = state.youthSquad.map { it.player }
        val youthStrength = if (myYouth.isNotEmpty()) {
            myYouth.take(11).map { it.rating }.average() + (state.academyLevel * 1.4)
        } else {
            58.0 + state.academyLevel * 1.8
        }
        val oppStrength = 60.0 + random.nextDouble(-4.0, 5.5)
        val diff = ((youthStrength - oppStrength) * 0.16).roundToInt()
        val myGoals = (random.nextInt(0, 3) + diff.coerceIn(0, 3)).coerceIn(0, 5)
        val oppGoals = (random.nextInt(0, 3) + (-diff).coerceIn(0, 2)).coerceIn(0, 4)

        val scorersPool = myYouth.ifEmpty { state.myTeam.players.drop(11).ifEmpty { state.myTeam.players } }
        val topScorer = if (myGoals > 0 && scorersPool.isNotEmpty()) {
            scorersPool.sortedByDescending { it.rating }.take(5).random(random).name
        } else {
            "—"
        }
        val summary = when {
            myGoals > oppGoals -> "انتصار مميز لشباب ${state.myTeam.club} وتطور واضح للناشئين."
            myGoals == oppGoals -> "تعادل مفيد منح المواهب الشابة دقائق لعب قوية."
            else -> "خسارة قاسية لكنها تجربة احتكاك مهمة لفريق الرديف."
        }
        return YouthMatchResult(
            round = roundCompleted,
            opponentName = "رديف $oppClub",
            myGoals = myGoals,
            oppGoals = oppGoals,
            topScorer = if (topScorer == "—") "—" else GameEngine.shortName(topScorer),
            summary = summary,
        )
    }

    /**
     * Potential is intentionally displayed as a scouting estimate range, never the raw hidden value.
     */
    fun youthPotentialRange(youth: YouthPlayer, state: GameState): Pair<Int, Int> {
        val rawPot = youth.player.potential.coerceIn(youth.player.rating, 99)
        val chiefScoutLvl = staffLevelFor(state, "الكشاف")
        val precision = state.academyLevel.coerceIn(1, 5) + state.scoutLevel.coerceIn(1, 5) + chiefScoutLvl.coerceIn(0, 5)
        // Spread narrows from ±8 down to ±2 as scouting/academy improves
        val halfSpread = (9 - (precision / 2)).coerceIn(2, 8)
        val hashOffset = (abs(youth.player.id.hashCode()) % (halfSpread + 1)) - (halfSpread / 2)
        val center = (rawPot + hashOffset).coerceIn(youth.player.rating, 96)
        val low = (center - halfSpread).coerceAtLeast(youth.player.rating)
        val high = (center + halfSpread).coerceAtMost(99)
        return low to high
    }

    fun youthPotentialRangeLabel(youth: YouthPlayer, state: GameState): String {
        val (low, high) = youthPotentialRange(youth, state)
        return "$low–$high (تقدير كشفي)"
    }

    fun generateStaffCandidates(
        state: GameState,
        role: String,
        random: Random = Random.Default,
    ): List<StaffCandidate> {
        val desc = ALL_STAFF_ROLES.firstOrNull { it.first == role }?.second ?: "دعم الجهاز الفني"
        val specialties = SPECIALTIES_BY_ROLE[role].orEmpty()
        val existingNames = state.clubMgmt?.staff?.map { it.name }?.toMutableSet() ?: mutableSetOf()
        val levels = listOf(
            (random.nextInt(1, 3)).coerceIn(1, 5),
            (random.nextInt(2, 4)).coerceIn(1, 5),
            (random.nextInt(3, 6)).coerceIn(1, 5),
        )
        return levels.mapIndexed { idx, lvl ->
            val name = pickUniqueName(existingNames, random)
            existingNames.add(name)
            val signingFee = (lvl * 2 + if (lvl >= 4) 2 else 0).coerceAtLeast(1)
            val salary = 0.16f + lvl * 0.08f
            val spec = if (specialties.isNotEmpty()) specialties[(idx + random.nextInt(specialties.size)) % specialties.size] else ""
            StaffCandidate(
                id = "cand_${UUID.randomUUID().toString().take(8)}",
                role = role,
                name = name,
                level = lvl,
                signingFee = signingFee,
                salary = salary,
                bonusDesc = desc,
                specialty = spec,
            )
        }
    }

    fun hireStaffCandidate(
        state: GameState,
        candidate: StaffCandidate,
    ): Pair<GameState, String> {
        val cm = state.clubMgmt ?: return state to "إدارة النادي غير متاحة."
        if (state.money < candidate.signingFee) {
            return state to "الميزانية غير كافية لتوقيع ${candidate.name} (${candidate.signingFee} م)."
        }
        val newMember = StaffMember(
            id = "staff_${UUID.randomUUID().toString().take(8)}",
            role = candidate.role,
            name = candidate.name,
            level = candidate.level.coerceIn(1, 5),
            salary = candidate.salary,
            bonusDesc = candidate.bonusDesc,
            specialty = candidate.specialty,
        )
        val existingIdx = cm.staff.indexOfFirst { it.role == candidate.role }
        val nextStaff = if (existingIdx >= 0) {
            cm.staff.toMutableList().apply { set(existingIdx, newMember) }
        } else {
            cm.staff + newMember
        }
        val msg = "تم التعاقد مع ${candidate.name} (${candidate.role} — مستوى ${candidate.level}/5) مقابل ${candidate.signingFee} م."
        return state.copy(
            money = state.money - candidate.signingFee,
            clubMgmt = cm.copy(staff = nextStaff),
            news = (listOf("✅ $msg") + state.news).take(15),
        ) to msg
    }

    fun fireStaffMember(
        state: GameState,
        staffId: String,
    ): Pair<GameState, String> {
        val cm = state.clubMgmt ?: return state to "إدارة النادي غير متاحة."
        val target = cm.staff.firstOrNull { it.id == staffId } ?: return state to "عضو الجهاز غير موجود."
        val severance = (target.level * 1).coerceAtLeast(1)
        val nextStaff = cm.staff.filterNot { it.id == staffId }
        val msg = "تمت إقالة ${target.name} (${target.role}) — تعويض نهاية خدمة: $severance م."
        return state.copy(
            money = (state.money - severance).coerceAtLeast(0),
            clubMgmt = cm.copy(staff = nextStaff),
            news = (listOf("ℹ️ $msg") + state.news).take(15),
        ) to msg
    }

    /**
     * Advice depth & accuracy scale directly with each staff member's level.
     */
    fun staffAdviceSummary(state: GameState): List<Pair<String, String>> {
        val dev = state.squadDev
        val fam = (dev?.tacticalFamiliarity ?: 68f).roundToInt()
        val load = dev?.lastWeeklyLoadScore ?: 55
        val out = mutableListOf<Pair<String, String>>()

        val asstLvl = staffLevelFor(state, "مساعد")
        out.add(
            "مساعد المدرب" to when {
                asstLvl == 0 -> "المركز شاغر — عيّن مساعداً للحصول على نصائح تكتيكية أدق."
                asstLvl >= 4 -> "الانسجام التكتيكي $fam%. يُنصح بتثبيت الأدوار والواجبات قبل القمم."
                asstLvl >= 2 -> "الانسجام التكتيكي $fam% — حصص التكتيك الأسبوعية ترفع الفاعلية."
                else -> "الفريق يحتاج مزيداً من المباريات للتأقلم مع الخطة الحالية."
            }
        )

        val analystLvl = staffLevelFor(state, "محلل")
        val weakestGroup = state.myTeam.players.take(11)
            .groupBy { it.group }
            .mapValues { (_, list) -> list.map { it.rating }.average() }
            .minByOrNull { it.value }?.key ?: "الدفاع"
        out.add(
            "محلل الأداء" to when {
                analystLvl == 0 -> "المركز شاغر — لا تتوفر تحليلات عميقة لنقاط ضعف التشكيل."
                analystLvl >= 4 -> "أضعف خط حالياً: $weakestGroup — ركّز التدريب عليه وحدّد واجبات داعمة."
                analystLvl >= 2 -> "المؤشر يشير لحاجة خط ($weakestGroup) لتركيز إضافي في التدريب."
                else -> "التحليل الأولي متاح — طوّر المحلل لتقارير أكثر تفصيلاً."
            }
        )

        val docLvl = staffLevelFor(state, "طبيب")
        val highRiskCount = state.medicalCentre?.healthProfiles?.count { !it.isInjured && it.injuryRiskPct >= 45 } ?: 0
        out.add(
            "طبيب الفريق" to when {
                docLvl == 0 -> "المركز شاغر — خطورة الإصابات بدون مراقبة طبية كاملة!"
                docLvl >= 3 -> "حمل الأسبوع $load/100 • يوجد $highRiskCount لاعبين بخطر إصابة مرتفع ويحتاجون استشفاء."
                else -> "حمل الأسبوع $load/100 — راقب اللاعبين المرهقين في المركز الطبي."
            }
        )

        val scoutLvl = staffLevelFor(state, "الكشاف")
        val spread = (9 - ((state.academyLevel + state.scoutLevel + scoutLvl) / 2)).coerceIn(2, 8)
        out.add(
            "الكشاف الرئيسي" to when {
                scoutLvl == 0 -> "المركز شاغر — مدى الخطأ في تقدير إمكانيات الناشئين واسع (±$spread)."
                scoutLvl >= 4 -> "دقة كشف ممتازة للمواهب الشابة (هامش ±$spread فقط)."
                else -> "تقديرات الأكاديمية الحالية بهامش ±$spread — طوّر الكشاف لتضييق المدى."
            }
        )

        val dofLvl = staffLevelFor(state, "المدير الرياضي")
        val expiring = state.myTeam.players.count { it.contractYears <= 1 }
        out.add(
            "المدير الرياضي" to when {
                dofLvl == 0 -> "المركز شاغر — لا يوجد تنبيه مبكر لملف العقود المنتهية."
                dofLvl >= 3 -> "يوجد $expiring لاعباً بعقد سنة أو أقل — يُفضل التجديد أو البيع المبكر."
                else -> "راقب ملف العقود والتوازن بين ميزانية الانتقالات والأجور."
            }
        )
        return out
    }

    private fun pickUniqueName(used: Set<String>, random: Random): String {
        repeat(20) {
            val candidate = "${CANDIDATE_FIRST_NAMES[random.nextInt(CANDIDATE_FIRST_NAMES.size)]} ${CANDIDATE_LAST_NAMES[random.nextInt(CANDIDATE_LAST_NAMES.size)]}"
            if (candidate !in used) return candidate
        }
        return "${CANDIDATE_FIRST_NAMES[random.nextInt(CANDIDATE_FIRST_NAMES.size)]} ${CANDIDATE_LAST_NAMES[random.nextInt(CANDIDATE_LAST_NAMES.size)]} ${random.nextInt(2, 9)}"
    }
}
