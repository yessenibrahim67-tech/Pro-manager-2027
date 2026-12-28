package com.example.data.engine

import com.example.data.model.GameState
import com.example.data.model.LiveMatchSession
import com.example.data.model.MatchAnalyticsSnapshot
import com.example.data.model.MatchAtmosphereInfo
import com.example.data.model.PassLink
import com.example.data.model.PitchCondition
import com.example.data.model.PlayerMood
import com.example.data.model.PressAnswer
import com.example.data.model.PressQuestion
import com.example.data.model.RefereeStrictness
import com.example.data.model.RoundFixtureResult
import com.example.data.model.Team
import com.example.data.model.MatchWeather
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Focused helper engine for Phase 4 Match Day realism:
 * - Pre-match atmosphere (weather, pitch, referee, crowd, derby, familiarity, predicted XIs, opponent report)
 * - Pre-match press conference & team talk
 * - Live heat map & pass map analytics tracking
 * - Post-match tactical explanation ("لماذا فزنا / خسرنا"), fan mood reaction & other fixture highlights
 */
object MatchAtmosphereEngine {

    private val REFEREE_NAMES = listOf(
        "أمين عمر",
        "إبراهيم نور الدين",
        "محمود البنا",
        "طارق مجدي",
        "أحمد الغندور",
        "سالم السالمي",
        "كريم الطرابلسي",
        "ياسين بوحمد",
        "خالد الحسن",
        "مازن العتيبي",
    )

    val TEMPO_LABELS = listOf("بطيء", "متوازن", "سريع", "خاطف")
    val WIDTH_LABELS = listOf("ضيق", "متوازن", "واسع")

    val PRE_MATCH_TALK_OPTIONS = listOf(
        Triple(0, "الفوز ولا غيره", "دافع هجومي + معنويات للطموحين"),
        Triple(1, "هدوء وثبات", "تركيز دفاعي وتقليل الأخطاء"),
        Triple(2, "متّعوا الجماهير", "إيقاع هجومي حر وحماس جماهيري"),
        Triple(3, "لا توجد ضغوط", "رفع الثقة وتقليل توتر المتوترين"),
    )

    fun buildAtmosphere(
        state: GameState,
        home: Team,
        away: Team,
        mySide: Int,
        random: Random = Random.Default,
    ): MatchAtmosphereInfo {
        val weatherRoll = random.nextDouble()
        val weather = when {
            weatherRoll < 0.62 -> MatchWeather.CLEAR
            weatherRoll < 0.77 -> MatchWeather.RAIN
            weatherRoll < 0.89 -> MatchWeather.WIND
            else -> MatchWeather.HEAT
        }
        val pitchRoll = random.nextDouble()
        val pitch = when {
            weather == MatchWeather.RAIN -> if (pitchRoll < 0.72) PitchCondition.WET else PitchCondition.WORN
            pitchRoll < 0.64 -> PitchCondition.EXCELLENT
            pitchRoll < 0.86 -> PitchCondition.WET
            else -> PitchCondition.WORN
        }
        val refStrict = when (val r = random.nextDouble()) {
            in 0.0..0.28 -> RefereeStrictness.LENIENT
            in 0.28..0.72 -> RefereeStrictness.BALANCED
            else -> RefereeStrictness.STRICT
        }
        val refName = REFEREE_NAMES[random.nextInt(REFEREE_NAMES.size)]

        val homeRank = (state.teams.indexOfFirst { it.id == home.id }.takeIf { it >= 0 } ?: 5) + 1
        val awayRank = (state.teams.indexOfFirst { it.id == away.id }.takeIf { it >= 0 } ?: 5) + 1
        val homeStr = GameEngine.strength(home, state)
        val awayStr = GameEngine.strength(away, state)
        val isDerby = abs(homeStr - awayStr) <= 4.5 && (homeRank <= 4 || awayRank <= 4 || random.nextDouble() < 0.18)

        val capacity = (18000 + (state.stadiumLevel.coerceIn(1, 5) - 1) * 11000).coerceIn(12000, 80000)
        val fillBase = when {
            isDerby -> 0.94
            homeStr >= 74 -> 0.86
            else -> 0.68
        }
        val weatherPenalty = if (weather == MatchWeather.RAIN || weather == MatchWeather.WIND) -0.09 else 0.0
        val attendance = (capacity * (fillBase + weatherPenalty + random.nextDouble(-0.08, 0.07)).coerceIn(0.42, 1.0))
            .roundToInt()
        val homeCrowdBoost = (1.03 + (attendance.toDouble() / capacity) * 0.06 + if (isDerby) 0.025 else 0.0)
            .coerceIn(1.02, 1.12)

        val trainingLvl = state.clubMgmt?.trainingLevel ?: 1
        val familiarity = (state.squadDev?.tacticalFamiliarity?.div(100f)
            ?: (0.68f + (state.round.coerceAtMost(12) * 0.022f) + (trainingLvl * 0.015f)))
            .coerceIn(0.45f, 0.99f)

        val homeXI = home.players.take(11).map { "${it.posCode} ${GameEngine.shortName(it.name)}" }
        val awayXI = away.players.take(11).map { "${it.posCode} ${GameEngine.shortName(it.name)}" }
        val rival = if (mySide == 0) away else home
        val rivalAvg = rival.players.take(11).map { it.rating }.average().takeIf { !it.isNaN() } ?: 65.0
        val topPos = rival.players.take(11).maxByOrNull { it.rating }?.group ?: "هجوم"
        val weakestGroup = rival.players.take(11)
            .groupBy { it.group }
            .mapValues { (_, list) -> list.map { it.rating }.average() }
            .minByOrNull { it.value }?.key ?: "دفاع"

        val report = buildString {
            append(if (isDerby) "مواجهة قمة/ديربي مشتعلة! " else "مباراة تكتيكية متزنة. ")
            append("متوسط قوة المنافس ${rivalAvg.roundToInt()} — ")
            append("أخطر خط لديهم: $topPos، ")
            append("وأضعف نقطة يمكن استغلالها: $weakestGroup.")
            if (weather == MatchWeather.RAIN) append(" الأمطار قد تسرّع الكرة وتزيد الأخطاء.")
            if (pitch == PitchCondition.WORN) append(" أرضية الملعب المتآكلة تُصعّب التمرير القصير.")
            if (refStrict == RefereeStrictness.STRICT) append(" الحكم صارم جداً مع التدخلات.")
        }

        return MatchAtmosphereInfo(
            weather = weather,
            pitch = pitch,
            refereeName = refName,
            refereeStrictness = refStrict,
            stadiumName = "استاد ${home.club}",
            attendance = attendance,
            capacity = capacity,
            isDerby = isDerby,
            homeCrowdBoost = homeCrowdBoost,
            tacticalFamiliarity = familiarity,
            homePredictedLineup = homeXI,
            awayPredictedLineup = awayXI,
            opponentReport = report,
        )
    }

    fun buildPreMatchPressQuestions(
        opponentName: String,
        isDerby: Boolean,
        weather: MatchWeather,
    ): List<PressQuestion> {
        val q1 = PressQuestion(
            id = "pre_1",
            journalist = "محلل ما قبل المباراة",
            question = if (isDerby) {
                "مواجهة قمة منتظرة أمام $opponentName — ما رسالتك للجماهير قبل البداية؟"
            } else {
                "كيف تقيّم حظوظ فريقك اليوم أمام $opponentName؟"
            },
            answers = listOf(
                PressAnswer(
                    id = "conf",
                    label = "ثقة عالية بالفوز",
                    reaction = "اللاعبون دخلوا بحماس هجومي واضح",
                    moraleDelta = 4,
                    trustDelta = 2,
                ),
                PressAnswer(
                    id = "resp",
                    label = "نحترم الخصم ونلعب بتركيز",
                    reaction = "هدوء وانضباط تكتيكي في المعسكر",
                    moraleDelta = 2,
                    trustDelta = 2,
                ),
                PressAnswer(
                    id = "fire",
                    label = "المباراة حسم في الملعب فقط",
                    reaction = "تحدٍ قوي أشعل الأجواء والضغط",
                    moraleDelta = 3,
                    trustDelta = 1,
                ),
            ),
        )
        val q2 = PressQuestion(
            id = "pre_2",
            journalist = "مراسل أرضية الملعب",
            question = "الأجواء اليوم «${weather.label}» — هل تغيّر أسلوب لعبكم بسبب الطقس؟",
            answers = listOf(
                PressAnswer(
                    id = "adapt",
                    label = "نعم، سنكيّف الإيقاع والتمريرات",
                    reaction = "إشادة تكتيكية بمرونة الجهاز الفني",
                    moraleDelta = 2,
                    trustDelta = 2,
                ),
                PressAnswer(
                    id = "style",
                    label = "لن نتنازل عن هويتنا الهجومية",
                    reaction = "الجماهير هتفت لثقتك بأسلوب الفريق",
                    moraleDelta = 3,
                    trustDelta = 0,
                ),
            ),
        )
        return listOf(q1, q2)
    }

    fun applyPreMatchTeamTalk(session: LiveMatchSession, talkIndex: Int): LiveMatchSession {
        val (label, attMult, defMult) = when (talkIndex) {
            0 -> Triple("الفوز ولا غيره", 1.07, 1.02)
            1 -> Triple("هدوء وثبات", 0.98, 0.92)
            2 -> Triple("متّعوا الجماهير", 1.09, 1.04)
            else -> Triple("لا توجد ضغوط", 1.02, 0.96)
        }
        val updatedPlayers = session.myLivePlayers.map { p ->
            val (mood, delta) = when (talkIndex) {
                0 -> if (p.trait == "عصبي") PlayerMood.NERVOUS to -0.01f else PlayerMood.INSPIRED to 0.03f
                1 -> PlayerMood.FOCUSED to 0.025f
                2 -> if (p.group == "هجوم" || p.group == "وسط") PlayerMood.INSPIRED to 0.035f else PlayerMood.HAPPY to 0.02f
                else -> if (p.mood == PlayerMood.NERVOUS || p.trait == "عصبي") PlayerMood.FOCUSED to 0.035f else PlayerMood.HAPPY to 0.018f
            }
            p.copy(mood = mood, talkModifier = (p.talkModifier + delta).coerceIn(-0.08f, 0.12f))
        }
        val moraleBoost = if (talkIndex == 3 || talkIndex == 2) 3 else 2
        return session.copy(
            preMatchTalkApplied = label,
            preMatchTalkAttackMult = attMult,
            preMatchTalkDefenseMult = defMult,
            myTeamMoraleLive = (session.myTeamMoraleLive + moraleBoost).coerceIn(15, 100),
            liveHomePlayers = if (session.mySideIndex == 0) updatedPlayers else session.liveHomePlayers,
            liveAwayPlayers = if (session.mySideIndex == 1) updatedPlayers else session.liveAwayPlayers,
        )
    }

    /**
     * Records a touch into the 6x4 pitch heat grid (24 cells) and optionally records a pass link.
     */
    fun recordTouchAndPass(
        analytics: MatchAnalyticsSnapshot,
        side: Int,
        x: Float,
        y: Float,
        fromX: Float? = null,
        fromY: Float? = null,
    ): MatchAnalyticsSnapshot {
        val col = (x.coerceIn(0f, 0.999f) * 6f).toInt().coerceIn(0, 5)
        val row = (y.coerceIn(0f, 0.999f) * 4f).toInt().coerceIn(0, 3)
        val idx = row * 6 + col

        val homeGrid = if (side == 0) {
            analytics.homeHeatGrid.toMutableList().also { list ->
                while (list.size < 24) list.add(0)
                list[idx] = list[idx] + 1
            }
        } else analytics.homeHeatGrid

        val awayGrid = if (side == 1) {
            analytics.awayHeatGrid.toMutableList().also { list ->
                while (list.size < 24) list.add(0)
                list[idx] = list[idx] + 1
            }
        } else analytics.awayHeatGrid

        val nextLinks = if (fromX != null && fromY != null && (abs(x - fromX) > 0.05f || abs(y - fromY) > 0.05f)) {
            val existingIdx = analytics.passLinks.indexOfFirst {
                it.side == side && abs(it.fromX - fromX) < 0.14f && abs(it.fromY - fromY) < 0.14f &&
                    abs(it.toX - x) < 0.14f && abs(it.toY - y) < 0.14f
            }
            if (existingIdx >= 0) {
                analytics.passLinks.toMutableList().also {
                    val old = it[existingIdx]
                    it[existingIdx] = old.copy(count = old.count + 1)
                }
            } else {
                (analytics.passLinks + PassLink(fromX, fromY, x, y, side, 1)).takeLast(40)
            }
        } else analytics.passLinks

        return analytics.copy(
            homeHeatGrid = homeGrid,
            awayHeatGrid = awayGrid,
            passLinks = nextLinks,
        )
    }

    /**
     * Generates a clear, human-readable post-match tactical analysis explaining why the user won, drew, or lost.
     */
    fun buildPostMatchAnalysis(session: LiveMatchSession): List<String> {
        val bullets = mutableListOf<String>()
        val mySide = session.mySideIndex
        val myGoals = if (mySide == 0) session.homeGoals else session.awayGoals
        val oppGoals = if (mySide == 0) session.awayGoals else session.homeGoals
        val myXg = if (mySide == 0) session.stats.homeXg else session.stats.awayXg
        val oppXg = if (mySide == 0) session.stats.awayXg else session.stats.homeXg
        val myPoss = if (mySide == 0) session.stats.homePossessionPct else 100 - session.stats.homePossessionPct
        val myShots = if (mySide == 0) session.stats.homeShots else session.stats.awayShots
        val oppShots = if (mySide == 0) session.stats.awayShots else session.stats.homeShots
        val myOnTarget = if (mySide == 0) session.stats.homeOnTarget else session.stats.awayOnTarget
        val myReds = if (mySide == 0) session.stats.homeReds else session.stats.awayReds
        val oppReds = if (mySide == 0) session.stats.awayReds else session.stats.homeReds

        when {
            myGoals > oppGoals && myXg + 0.35 < oppXg ->
                bullets.add("حسم هجومي استثنائي: سجّلنا $myGoals أهداف من xG ${fmt(myXg)} فقط بينما أهدر الخصم فرصاً خطيرة (xG ${fmt(oppXg)}).")
            myGoals < oppGoals && myXg > oppXg + 0.35 ->
                bullets.add("سوء إنهاء رغم الأفضلية: صنعنا فرصاً أعلى (xG ${fmt(myXg)} مقابل ${fmt(oppXg)}) لكننا فشلنا في الترجمة لأهداف.")
            myGoals > oppGoals ->
                bullets.add("تفوق مستحق بالفرص: حققنا xG ${fmt(myXg)} مقابل ${fmt(oppXg)} وسدّدنا $myOnTarget كرة بين القائمين من أصل $myShots.")
            myGoals == oppGoals ->
                bullets.add("تعادل متوازن رقمياً: الأهداف المتوقعة جاءت متقاربة (نحن ${fmt(myXg)} — الخصم ${fmt(oppXg)}).")
            else ->
                bullets.add("تفوق الخصم في جودة الفرص: سمحنا لـ $oppShots تسديدة بـ xG ${fmt(oppXg)} مقابل ${fmt(myXg)} لنا.")
        }

        when {
            myPoss >= 57 -> bullets.add("سيطرة واضحة على الإيقاع باستحواذ $myPoss% ما حدّ من خطورة التحولات.")
            myPoss <= 43 -> bullets.add("اعتماد واضح على التحولات السريعة باستحواذ $myPoss% فقط.")
            else -> bullets.add("معركة وسط ملعب متكافئة (استحواذ $myPoss%).")
        }

        val avgStamina = session.myLivePlayers.filter { it.isOnPitch && !it.redCard }.map { it.stamina }.average()
        if (!avgStamina.isNaN() && avgStamina < 58.0) {
            bullets.add("هبوط واضح في اللياقة البدنية بنهاية اللقاء (متوسط ${avgStamina.roundToInt()}%) أثّر على الارتداد الدفاعي.")
        }
        if (myReds > 0) bullets.add("البطاقة الحمراء قلّصت التوازن التكتيكي وأجبرتنا على التراجع.")
        if (oppReds > 0) bullets.add("استفدنا من النقص العددي للخصم بعد طرد لاعب منهم.")
        if (session.analytics.varChecks > 0) {
            bullets.add("تقنية الفيديو VAR تدخلت ${session.analytics.varChecks} مرة (تعديل القرار: ${session.analytics.varOverturned}).")
        }
        val weather = session.atmosphere.weather
        if (weather != MatchWeather.CLEAR) {
            bullets.add("عامل الطقس «${weather.label}» وأرضية «${session.atmosphere.pitch.label}» أثّرا على دقة التمريرات والإيقاع.")
        }
        if (session.liveTimeWasting && myGoals >= oppGoals) {
            bullets.add("إضاعة الوقت التكتيكية ساعدتنا في قتل رتم الخصم خلال الدقائق الأخيرة.")
        }
        return bullets.take(5)
    }

    fun buildFanReaction(session: LiveMatchSession): String {
        val myGoals = if (session.mySideIndex == 0) session.homeGoals else session.awayGoals
        val oppGoals = if (session.mySideIndex == 0) session.awayGoals else session.homeGoals
        val isDerby = session.atmosphere.isDerby
        return when {
            myGoals - oppGoals >= 3 -> "احتفالات عارمة في المدرجات! الجماهير تهتف باسمك وتصف اللقاء بالعرض الأروع هذا الموسم."
            myGoals > oppGoals && isDerby -> "ليلة لا تُنسى! الفوز في الديربي أشعل مواقع التواصل والجماهير تطالب بالاستمرار نحو اللقب."
            myGoals > oppGoals -> "رضا جماهيري كبير وتصفيق حار للاعبين بعد حصد ثلاث نقاط مهمة."
            myGoals == oppGoals && isDerby -> "آراء منقسمة بين الجماهير: التعادل في القمة مقبول، لكن الكثيرين تمنّوا جرأة هجومية أكبر."
            myGoals == oppGoals -> "هدوء حذر في المدرجات — الجماهير تترقب استعادة نغمة الانتصارات في الجولة القادمة."
            isDerby -> "غضب واضح في المدرجات بعد خسارة الديربي! الضغوط تتصاعد على الجهاز الفني."
            else -> "خيبة أمل بين المشجعين مع مطالبات بمراجعة الخطة والتبديلات قبل المباراة القادمة."
        }
    }

    fun buildOtherRoundHighlights(otherResults: List<RoundFixtureResult>): List<String> {
        if (otherResults.isEmpty()) return emptyList()
        val notes = mutableListOf<String>()
        otherResults.maxByOrNull { it.homeGoals + it.awayGoals }?.let { high ->
            if (high.homeGoals + high.awayGoals >= 4) {
                notes.add("مهرجان أهداف: ${high.homeName} ${high.homeGoals} - ${high.awayGoals} ${high.awayName}")
            }
        }
        otherResults.firstOrNull { abs(it.homeGoals - it.awayGoals) >= 3 }?.let { big ->
            notes.add("فوز كاسح: ${big.homeName} ${big.homeGoals} - ${big.awayGoals} ${big.awayName}")
        }
        otherResults.firstOrNull { it.awayGoals > it.homeGoals }?.let { awayWin ->
            notes.add("مفاجأة خارج الأرض: ${awayWin.awayName} خطف الفوز أمام ${awayWin.homeName} (${awayWin.awayGoals}-${awayWin.homeGoals})")
        }
        return notes.distinct().take(3)
    }

    private fun fmt(v: Double): String = String.format("%.2f", v)
}
