package com.example.data.engine

import com.example.data.model.GameState
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.InjuryRecord
import com.example.data.model.MedicalCentreState
import com.example.data.model.Player
import com.example.data.model.PlayerHealthProfile
import com.example.data.model.RehabPlan
import kotlin.math.roundToInt
import kotlin.random.Random

object MedicalCentreEngine {

    private data class InjuryTemplate(
        val name: String,
        val severity: Int,
        val minMatches: Int,
        val maxMatches: Int,
        val causeLabel: String,
    )

    private val FATIGUE_INJURIES = listOf(
        InjuryTemplate("شد عضلي بالخلفية", 1, 2, 4, "إجهاد عضلي وتكرار المباريات"),
        InjuryTemplate("إجهاد بالعضلة الضامة", 1, 1, 3, "حمل تدريبي أو إرهاق متراكم"),
        InjuryTemplate("شد في عضلة السمانة", 2, 2, 4, "إرهاق وأرضية ملعب ثقيلة"),
        InjuryTemplate("التواء في الكاحل", 2, 2, 4, "التحام بدني / أرضية ملعب"),
        InjuryTemplate("التواء في أربطة الركبة", 3, 5, 9, "إجهاد مع حركة خاطئة"),
        InjuryTemplate("ارتجاج خفيف (بروتوكول أمان)", 1, 1, 2, "احتكاك هوائي"),
    )

    fun ensureInitial(state: GameState): GameState {
        val existing = state.medicalCentre
        if (existing != null && existing.healthProfiles.isNotEmpty()) {
            return state
        }
        val medLevel = state.clubMgmt?.medicalLevel ?: 1
        val players = state.myTeam.players
        val activeInj = players.filter { it.outMatches > 0 && it.outReason == "مصاب" }.map { p ->
            InjuryRecord(
                playerId = p.id,
                playerName = p.name,
                posCode = p.posCode,
                injuryName = if (p.outMatches >= 4) "إصابة عضلية متوسطة" else "شد عضلي خفيف",
                severity = if (p.outMatches >= 4) 2 else 1,
                matchesTotal = p.outMatches,
                matchesRemaining = p.outMatches,
                rehabPlan = RehabPlan.BALANCED,
                relapseRiskPct = (18 - medLevel * 2).coerceIn(6, 22),
                startedRound = state.round,
            )
        }
        val profiles = players.map { p ->
            val initFatigue = ((100 - p.fitness) * 1.1f).roundToInt().coerceIn(8, 85)
            PlayerHealthProfile(
                playerId = p.id,
                playerName = p.name,
                posCode = p.posCode,
                fitness = p.fitness,
                fatigueLoad = initFatigue,
                injuryRiskPct = computeRisk(p, initFatigue, medLevel, 0, 0),
                isInjured = p.outMatches > 0 && p.outReason == "مصاب",
                matchesOut = p.outMatches,
            )
        }
        val mc = MedicalCentreState(
            activeInjuries = activeInj,
            healthProfiles = profiles,
            medicalHistory = existing?.medicalHistory?.takeIf { it.isNotEmpty() }
                ?: listOf("🏥 تفعيل نظام الرصد الطبي والإرهاق (مستوى المركز الطبي $medLevel/5)."),
            relapsesCount = existing?.relapsesCount ?: 0,
            rushedCount = existing?.rushedCount ?: 0,
            injuriesPrevented = existing?.injuriesPrevented ?: 0,
        )
        return state.copy(medicalCentre = mc)
    }

    fun specialistCostMillions(state: GameState, severity: Int): Int {
        val profile = EconomyEngine.profileForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        return (severity * 1.2f * profile.revenueScale.coerceAtMost(2.5f)).roundToInt().coerceAtLeast(1)
    }

    fun buildPreMatchMedicalReport(
        state: GameState,
        pitchCondition: com.example.data.model.PitchCondition = com.example.data.model.PitchCondition.EXCELLENT,
    ): List<com.example.data.model.PreMatchMedicalItem> {
        val ensured = ensureInitial(state)
        val mc = ensured.medicalCentre ?: return emptyList()
        val medLevel = ensured.clubMgmt?.medicalLevel ?: 1
        val profById = mc.healthProfiles.associateBy { it.playerId }
        val injById = mc.activeInjuries.associateBy { it.playerId }
        val items = mutableListOf<com.example.data.model.PreMatchMedicalItem>()

        ensured.myTeam.players.forEach { p ->
            val prof = profById[p.id]
            val inj = injById[p.id]
            val chronic = prof?.chronicCount ?: 0
            val rushedPct = prof?.rushedRelapsePct ?: 0
            val risk = computeRisk(p, prof?.fatigueLoad ?: p.accumulatedFatigue, medLevel, chronic, rushedPct, pitchCondition)
            when {
                p.outMatches > 0 && p.outReason == "مصاب" -> {
                    val rangeTxt = inj?.estimatedRangeLabel ?: "${p.outMatches} مباريات متبقية"
                    items.add(
                        com.example.data.model.PreMatchMedicalItem(
                            playerId = p.id,
                            playerName = p.name,
                            posCode = p.posCode,
                            statusLabel = "مصاب • غائب",
                            riskPct = 100,
                            sharpness = p.matchSharpness,
                            advice = "${inj?.injuryName ?: "إصابة"} — $rangeTxt",
                            isUnavailable = true,
                        )
                    )
                }
                p.outMatches > 0 && p.outReason == "موقوف" -> {
                    items.add(
                        com.example.data.model.PreMatchMedicalItem(
                            playerId = p.id,
                            playerName = p.name,
                            posCode = p.posCode,
                            statusLabel = "موقوف",
                            riskPct = 0,
                            sharpness = p.matchSharpness,
                            advice = "غياب إداري/تأديبي (${p.outMatches} مباراة)",
                            isUnavailable = true,
                        )
                    )
                }
                (prof?.rushedWatchMatches ?: 0) > 0 || risk >= 52 || p.matchSharpness < 62 -> {
                    val advice = when {
                        (prof?.rushedWatchMatches ?: 0) > 0 -> "عائد بتعجل — خطر انتكاس $risk% لو لعب أساسياً (قرارك)."
                        risk >= 65 -> "خطر إصابة مرتفع ($risk%) — يفضّل إراحته أو إشراكه بديلاً."
                        p.matchSharpness < 62 -> "جاهزية مباراة منخفضة (${p.matchSharpness}%) بعد عودة من إصابة."
                        else -> "إجهاد ملحوظ — راقب دقائقه في الشوط الثاني."
                    }
                    items.add(
                        com.example.data.model.PreMatchMedicalItem(
                            playerId = p.id,
                            playerName = p.name,
                            posCode = p.posCode,
                            statusLabel = if ((prof?.rushedWatchMatches ?: 0) > 0) "مشكوك فيه" else "تحت المراقبة",
                            riskPct = risk,
                            sharpness = p.matchSharpness,
                            advice = advice,
                            isUnavailable = false,
                        )
                    )
                }
            }
        }
        return items.sortedWith(compareByDescending<com.example.data.model.PreMatchMedicalItem> { it.isUnavailable }.thenByDescending { it.riskPct }).take(8)
    }

    private fun computeRisk(
        player: Player,
        fatigueLoad: Int,
        medLevel: Int,
        chronicCount: Int,
        rushedRelapsePct: Int,
        pitchCondition: com.example.data.model.PitchCondition = com.example.data.model.PitchCondition.EXCELLENT,
    ): Int {
        if (rushedRelapsePct > 0) return rushedRelapsePct.coerceIn(25, 92)
        val fitPenalty = ((100 - minOf(player.fitness, player.condition)).coerceAtLeast(0) * 0.45f).roundToInt()
        val accumPenalty = (player.accumulatedFatigue * 0.30f).roundToInt()
        val trainPenalty = when (player.trainingIntensity) {
            3 -> 7
            1 -> -3
            0 -> -6
            else -> 0
        }
        val pitchPenalty = when (pitchCondition) {
            com.example.data.model.PitchCondition.WORN -> 8
            com.example.data.model.PitchCondition.WET -> 4
            com.example.data.model.PitchCondition.EXCELLENT -> 0
        }
        val agePenalty = when {
            player.age >= 33 -> 12
            player.age >= 30 -> 7
            player.age <= 20 -> 3
            else -> 0
        }
        val medShield = medLevel * 5
        val raw = (fatigueLoad * 0.42f).roundToInt() + fitPenalty + accumPenalty + trainPenalty + pitchPenalty + agePenalty + chronicCount * 6 - medShield
        return raw.coerceIn(5, 92)
    }

    fun setRehabPlan(
        state: GameState,
        playerId: String,
        newPlan: RehabPlan,
    ): Pair<GameState, String> {
        val ensured = ensureInitial(state)
        val mc = ensured.medicalCentre ?: return ensured to "تعذر تحديث البرنامج الطبي."
        val idx = mc.activeInjuries.indexOfFirst { it.playerId == playerId }
        if (idx < 0) return ensured to "اللاعب ليس ضمن قائمة المصابين حالياً."
        val inj = mc.activeInjuries[idx]
        if (inj.rehabPlan == newPlan) return ensured to "اللاعب يتبع بالفعل (${newPlan.label})."

        val medLevel = ensured.clubMgmt?.medicalLevel ?: 1
        var money = ensured.money
        var costPaid = inj.costPaid
        var nextRemaining = inj.matchesRemaining
        val nextRisk: Int

        when (newPlan) {
            RehabPlan.CONSERVATIVE -> {
                if (inj.rehabPlan != RehabPlan.CONSERVATIVE) nextRemaining += 1
                nextRisk = (10 - medLevel).coerceIn(3, 12)
            }
            RehabPlan.BALANCED -> {
                nextRisk = (18 - medLevel * 2).coerceIn(6, 22)
            }
            RehabPlan.AGGRESSIVE -> {
                nextRemaining = (inj.matchesRemaining - 1).coerceAtLeast(1)
                nextRisk = (38 - medLevel * 2).coerceIn(22, 46)
            }
            RehabPlan.SPECIALIST -> {
                val fee = specialistCostMillions(ensured, inj.severity)
                if (money < fee) {
                    return ensured to "الميزانية غير كافية لإرسال اللاعب لأخصائي عالمي ($fee م)."
                }
                money -= fee
                costPaid += fee
                nextRemaining = (inj.matchesRemaining - 1).coerceAtLeast(1)
                nextRisk = (8 - medLevel).coerceIn(2, 10)
            }
        }

        val updatedInj = inj.copy(
            rehabPlan = newPlan,
            matchesRemaining = nextRemaining,
            matchesTotal = maxOf(inj.matchesTotal, nextRemaining),
            relapseRiskPct = nextRisk,
            costPaid = costPaid,
        )
        val nextTeams = ensured.teams.mapIndexed { tIdx, team ->
            if (tIdx == ensured.myClubIndex) {
                team.copy(players = team.players.map { p ->
                    if (p.id == playerId) p.copy(outMatches = nextRemaining, outReason = "مصاب") else p
                })
            } else team
        }
        val msg = "تغيير خطة تأهيل ${GameEngine.shortName(inj.playerName)} إلى (${newPlan.label}) — متبقي $nextRemaining مباريات (خطر انتكاس $nextRisk%)."
        val nextInjuries = mc.activeInjuries.toMutableList().apply { set(idx, updatedInj) }
        val nextProfiles = mc.healthProfiles.map {
            if (it.playerId == playerId) it.copy(matchesOut = nextRemaining) else it
        }
        return ensured.copy(
            money = money,
            teams = nextTeams,
            medicalCentre = mc.copy(
                activeInjuries = nextInjuries,
                healthProfiles = nextProfiles,
                medicalHistory = (listOf("🩺 $msg") + mc.medicalHistory).take(20),
            ),
        ) to msg
    }

    fun rushPlayerBack(
        state: GameState,
        playerId: String,
    ): Pair<GameState, String> {
        val ensured = ensureInitial(state)
        val mc = ensured.medicalCentre ?: return ensured to "تعذر استعجال العودة."
        val inj = mc.activeInjuries.firstOrNull { it.playerId == playerId }
            ?: return ensured to "اللاعب غير مصاب حالياً."
        val medLevel = ensured.clubMgmt?.medicalLevel ?: 1
        val relapsePct = (34 + inj.severity * 12 + inj.matchesRemaining * 7 - medLevel * 4).coerceIn(32, 82)
        val fitAfterRush = (80 - inj.severity * 6).coerceIn(58, 76)

        val nextTeams = ensured.teams.mapIndexed { tIdx, team ->
            if (tIdx == ensured.myClubIndex) {
                team.copy(players = team.players.map { p ->
                    if (p.id == playerId) p.copy(
                        outMatches = 0,
                        outReason = "",
                        fitness = fitAfterRush,
                        condition = fitAfterRush,
                        matchSharpness = minOf(p.matchSharpness, 52),
                    ) else p
                })
            } else team
        }
        val nextProfiles = mc.healthProfiles.map { pr ->
            if (pr.playerId == playerId) {
                pr.copy(
                    isInjured = false,
                    matchesOut = 0,
                    fitness = fitAfterRush,
                    rushedWatchMatches = 3,
                    rushedRelapsePct = relapsePct,
                    injuryRiskPct = relapsePct,
                )
            } else pr
        }
        val msg = "⚠️ تم الاستعجال في عودة ${GameEngine.shortName(inj.playerName)} للملاعب! خطر انتكاس مرتفع ($relapsePct%) خلال آخر 3 مباريات."
        return ensured.copy(
            teams = nextTeams,
            medicalCentre = mc.copy(
                activeInjuries = mc.activeInjuries.filterNot { it.playerId == playerId },
                healthProfiles = nextProfiles,
                rushedCount = mc.rushedCount + 1,
                medicalHistory = (listOf(msg) + mc.medicalHistory).take(20),
            ),
        ) to msg
    }

    fun restPlayerForRecovery(state: GameState, playerId: String): Pair<GameState, String> {
        val ensured = ensureInitial(state)
        val mc = ensured.medicalCentre ?: return ensured to "تعذر تطبيق الراحة."
        val medLevel = ensured.clubMgmt?.medicalLevel ?: 1
        val p = ensured.myTeam.players.firstOrNull { it.id == playerId } ?: return ensured to "اللاعب غير موجود."
        if (p.outMatches > 0 && p.outReason == "مصاب") return ensured to "اللاعب مصاب بالفعل ويتبع برنامج التأهيل."

        val nextFit = (p.fitness + 10 + medLevel).coerceAtMost(100)
        val nextTeams = ensured.teams.mapIndexed { tIdx, team ->
            if (tIdx == ensured.myClubIndex) {
                team.copy(players = team.players.map { pl -> if (pl.id == playerId) pl.copy(fitness = nextFit) else pl })
            } else team
        }
        val updatedPlayer = p.copy(fitness = nextFit)
        val nextProfiles = mc.healthProfiles.map { pr ->
            if (pr.playerId == playerId) {
                val nextFatigue = (pr.fatigueLoad - 22).coerceAtLeast(5)
                val nextRisk = computeRisk(updatedPlayer, nextFatigue, medLevel, pr.chronicCount, pr.rushedRelapsePct)
                pr.copy(fitness = nextFit, fatigueLoad = nextFatigue, injuryRiskPct = nextRisk)
            } else pr
        }
        val msg = "منح ${GameEngine.shortName(p.name)} جلسة استشفاء وراحة (لياقة $nextFit% وانخفاض خطر الإصابة)."
        return ensured.copy(
            teams = nextTeams,
            medicalCentre = mc.copy(
                healthProfiles = nextProfiles,
                injuriesPrevented = mc.injuriesPrevented + 1,
                medicalHistory = (listOf("🧊 $msg") + mc.medicalHistory).take(20),
            ),
        ) to msg
    }

    fun onMatchdayTick(
        state: GameState,
        playedPlayerIds: Set<String>,
        roundCompleted: Int,
        random: Random = Random.Default,
        pitchCondition: com.example.data.model.PitchCondition = com.example.data.model.PitchCondition.EXCELLENT,
    ): Pair<GameState, List<String>> {
        val ensured = ensureInitial(state)
        val mc = ensured.medicalCentre ?: return ensured to emptyList()
        val medLevel = ensured.clubMgmt?.medicalLevel ?: 1
        val doctorStaffLvl = SquadDevelopmentEngine.staffLevelFor(ensured, "طبيب")
        val effectiveMedShield = medLevel + (doctorStaffLvl / 2)
        val weeklyLoadScore = ensured.squadDev?.lastWeeklyLoadScore ?: 55
        val overloadBonus = when {
            weeklyLoadScore >= 80 -> 8
            weeklyLoadScore >= 68 -> 4
            weeklyLoadScore <= 35 -> -5
            else -> 0
        }
        val news = mutableListOf<String>()
        val history = mc.medicalHistory.toMutableList()
        val inbox = ensured.inbox.toMutableList()
        var players = ensured.myTeam.players.toMutableList()
        var relapses = mc.relapsesCount
        var prevented = mc.injuriesPrevented

        // 1. Progress existing injuries & detect recoveries (single source of truth for outMatches on injuries)
        val updatedInjuries = mc.activeInjuries.mapNotNull { inj ->
            val pIdx = players.indexOfFirst { it.id == inj.playerId }
            if (pIdx < 0) return@mapNotNull null
            val rem = (inj.matchesRemaining - 1).coerceAtLeast(0)
            if (rem == 0) {
                val cur = players[pIdx]
                players[pIdx] = cur.copy(
                    outMatches = 0,
                    outReason = "",
                    fitness = cur.fitness.coerceAtLeast(78),
                    condition = cur.condition.coerceAtLeast(78),
                    matchSharpness = (cur.matchSharpness - 16).coerceIn(48, 68),
                )
                val recMsg = "✅ تعافي ${GameEngine.shortName(inj.playerName)} من (${inj.injuryName}) — عودة تدريجية للتدريبات (حدة المباراة منخفضة)."
                history.add(0, recMsg)
                news.add(recMsg)
                null
            } else {
                players[pIdx] = players[pIdx].copy(outMatches = rem, outReason = "مصاب")
                inj.copy(matchesRemaining = rem)
            }
        }.toMutableList()

        // 2. Sync any newly occurred in-match injuries from MatchSimulationEngine
        players.filter { p -> p.outMatches > 0 && p.outReason == "مصاب" && updatedInjuries.none { it.playerId == p.id } }.forEach { p ->
            updatedInjuries.add(
                0,
                InjuryRecord(
                    playerId = p.id,
                    playerName = p.name,
                    posCode = p.posCode,
                    injuryName = if (p.outMatches >= 4) "إصابة مباراة متوسطة" else "كدمة / شد من المباراة",
                    severity = if (p.outMatches >= 4) 2 else 1,
                    matchesTotal = p.outMatches,
                    matchesRemaining = p.outMatches,
                    rehabPlan = RehabPlan.BALANCED,
                    relapseRiskPct = (18 - medLevel * 2).coerceIn(6, 22),
                    startedRound = roundCompleted,
                )
            )
        }

        // 3. Update fatigue loads, check rushed-back relapses & fatigue injuries
        val profileById = mc.healthProfiles.associateBy { it.playerId }
        val nextProfiles = players.mapIndexed { pIdx, p ->
            val prev = profileById[p.id]
            val played = p.id in playedPlayerIds
            val isInj = p.outMatches > 0 && p.outReason == "مصاب"
            var nextFatigue = if (isInj) {
                ((prev?.fatigueLoad ?: 20) - 12 - doctorStaffLvl).coerceAtLeast(8)
            } else if (played) {
                ((prev?.fatigueLoad ?: 18) + 15 + overloadBonus - effectiveMedShield).coerceIn(10, 100)
            } else {
                ((prev?.fatigueLoad ?: 18) - 16 + (overloadBonus / 2).coerceAtLeast(0) - (doctorStaffLvl / 2)).coerceAtLeast(6)
            }
            var chronic = prev?.chronicCount ?: 0
            var watchLeft = (prev?.rushedWatchMatches ?: 0)
            var rushedPct = prev?.rushedRelapsePct ?: 0

            // Rushed back backfire check!
            if (!isInj && played && watchLeft > 0) {
                if (random.nextInt(100) < rushedPct) {
                    val relapseLen = random.nextInt(4, 7)
                    val injName = "انتكاس عضلي خطير (بعد عودة متسرعة)"
                    players[pIdx] = p.copy(outMatches = relapseLen, outReason = "مصاب", fitness = 54)
                    updatedInjuries.add(
                        0,
                        InjuryRecord(
                            playerId = p.id,
                            playerName = p.name,
                            posCode = p.posCode,
                            injuryName = injName,
                            severity = 3,
                            matchesTotal = relapseLen,
                            matchesRemaining = relapseLen,
                            rehabPlan = RehabPlan.CONSERVATIVE,
                            relapseRiskPct = 24,
                            rushedBack = true,
                            startedRound = roundCompleted,
                        )
                    )
                    relapses++
                    chronic++
                    watchLeft = 0
                    rushedPct = 0
                    val msg = "🚨 انتكاس خطير لـ ${GameEngine.shortName(p.name)} بعد الاستعجال في عودته! غياب $relapseLen مباريات."
                    news.add(msg)
                    history.add(0, msg)
                    inbox.add(0, InboxMessage(
                        id = "med_rel_${p.id}_$roundCompleted",
                        sender = "رئيس الجهاز الطبي",
                        title = "انتكاس ${GameEngine.shortName(p.name)}",
                        body = "الاستعجال في إشراك ${p.name} قبل اكتمال التأهيل تسبب في انتكاس سيُبعده $relapseLen مباريات.",
                        category = InboxCategory.SQUAD,
                        day = ensured.currentDay,
                        season = ensured.season,
                        isUrgent = true,
                    ))
                } else {
                    watchLeft = (watchLeft - 1).coerceAtLeast(0)
                    if (watchLeft == 0) {
                        rushedPct = 0
                        prevented++
                    }
                }
            } else if (!isInj && !played && watchLeft > 0) {
                watchLeft = (watchLeft - 1).coerceAtLeast(0)
                if (watchLeft == 0) rushedPct = 0
            }

            // Fatigue-driven muscle strain check for overworked healthy players
            val curPlayer = players[pIdx]
            val curInj = curPlayer.outMatches > 0 && curPlayer.outReason == "مصاب"
            val overloadInjAdd = (if (weeklyLoadScore >= 78) 6 else 0) +
                (if (pitchCondition == com.example.data.model.PitchCondition.WORN) 5 else 0) +
                (if (curPlayer.accumulatedFatigue >= 65) 5 else 0)
            if (!curInj && played && nextFatigue >= 80 && curPlayer.fitness <= 68 && random.nextInt(100) < (24 + overloadInjAdd - effectiveMedShield * 3).coerceAtLeast(5)) {
                val tmpl = FATIGUE_INJURIES.random(random)
                val len = random.nextInt(tmpl.minMatches, tmpl.maxMatches + 1)
                players[pIdx] = curPlayer.copy(outMatches = len, outReason = "مصاب")
                updatedInjuries.add(
                    0,
                    InjuryRecord(
                        playerId = curPlayer.id,
                        playerName = curPlayer.name,
                        posCode = curPlayer.posCode,
                        injuryName = tmpl.name,
                        severity = tmpl.severity,
                        matchesTotal = len,
                        matchesRemaining = len,
                        rehabPlan = RehabPlan.BALANCED,
                        relapseRiskPct = (18 - medLevel * 2).coerceIn(6, 22),
                        startedRound = roundCompleted,
                        estimatedMinMatches = tmpl.minMatches,
                        estimatedMaxMatches = tmpl.maxMatches,
                        uncertaintyNote = "قد يتغير الموعد ±1 مباراة حسب استجابة التأهيل.",
                        causeLabel = tmpl.causeLabel,
                    )
                )
                chronic++
                nextFatigue = 30
                val msg = "🚑 إصابة إرهاق: ${GameEngine.shortName(curPlayer.name)} (${tmpl.name}) — غياب تقديري ${tmpl.minMatches}–${tmpl.maxMatches} مباريات."
                news.add(msg)
                history.add(0, msg)
            }

            val finalP = players[pIdx]
            val finalInj = finalP.outMatches > 0 && finalP.outReason == "مصاب"
            PlayerHealthProfile(
                playerId = finalP.id,
                playerName = finalP.name,
                posCode = finalP.posCode,
                fitness = finalP.fitness,
                fatigueLoad = nextFatigue,
                injuryRiskPct = computeRisk(finalP, nextFatigue, medLevel, chronic, rushedPct, pitchCondition),
                chronicCount = chronic,
                isInjured = finalInj,
                matchesOut = finalP.outMatches,
                rushedWatchMatches = watchLeft,
                rushedRelapsePct = rushedPct,
            )
        }

        val nextTeams = ensured.teams.mapIndexed { idx, team -> if (idx == ensured.myClubIndex) team.copy(players = players) else team }
        return ensured.copy(
            teams = nextTeams,
            inbox = inbox.take(45),
            medicalCentre = mc.copy(
                activeInjuries = updatedInjuries,
                healthProfiles = nextProfiles,
                medicalHistory = history.take(20),
                relapsesCount = relapses,
                injuriesPrevented = prevented,
            ),
        ) to news
    }

    fun onSeasonTransition(state: GameState): GameState {
        val ensured = ensureInitial(state)
        val mc = ensured.medicalCentre ?: return ensured
        val medLevel = ensured.clubMgmt?.medicalLevel ?: 1
        val prevById = mc.healthProfiles.associateBy { it.playerId }
        val resetProfiles = ensured.myTeam.players.map { p ->
            val chronic = ((prevById[p.id]?.chronicCount ?: 0) - 1).coerceAtLeast(0)
            PlayerHealthProfile(
                playerId = p.id,
                playerName = p.name,
                posCode = p.posCode,
                fitness = 100,
                fatigueLoad = 10,
                injuryRiskPct = computeRisk(p.copy(fitness = 100), 10, medLevel, chronic, 0),
                chronicCount = chronic,
                isInjured = false,
                matchesOut = 0,
            )
        }
        return ensured.copy(
            medicalCentre = mc.copy(
                activeInjuries = emptyList(),
                healthProfiles = resetProfiles,
                medicalHistory = (listOf("🏥 بداية موسم جديد — جاهزية بدنية كاملة وتصفير الإجهاد.") + mc.medicalHistory).take(20),
            )
        )
    }
}
