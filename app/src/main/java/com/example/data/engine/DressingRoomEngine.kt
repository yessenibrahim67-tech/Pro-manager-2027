package com.example.data.engine

import com.example.data.model.DressingRoomState
import com.example.data.model.GameState
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.LeadershipTier
import com.example.data.model.MentoringGroup
import com.example.data.model.Player
import com.example.data.model.PlayerFriendship
import com.example.data.model.PlayerPromise
import com.example.data.model.PromiseKind
import com.example.data.model.PromiseStatus
import com.example.data.model.SocialClique
import com.example.data.model.SquadRole
import com.example.data.model.TeamLeaderProfile
import com.example.data.model.UnrestIssue
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

object DressingRoomEngine {

    val MENTORING_FOCUSES = listOf(
        "الشخصية والعقلية",
        "الانضباط التكتيكي",
        "الخبرة والثقة",
    )

    fun ensureInitial(state: GameState, random: Random = Random.Default): GameState {
        val existing = state.dressingRoom
        if (existing != null && existing.leaders.isNotEmpty() && existing.cliques.isNotEmpty()) {
            return state
        }
        val players = state.myTeam.players
        if (players.isEmpty()) return state

        val effectiveCaptain = state.captainName.takeIf { c -> players.any { it.name == c } }
            ?: players.sortedByDescending { leadershipScore(it) }.first().name

        val viceCandidate = existing?.viceCaptainName?.takeIf { v -> v != effectiveCaptain && players.any { it.name == v } }
            ?: players.filter { it.name != effectiveCaptain }
                .sortedByDescending { leadershipScore(it) }
                .firstOrNull()?.name.orEmpty()

        val leaders = buildLeaders(players, effectiveCaptain, viceCandidate)
        val friendships = buildInitialFriendships(players, random)
        val cliques = buildCliques(players, friendships)
        val promises = existing?.promises?.takeIf { it.isNotEmpty() } ?: seedInitialPromises(players, state.round)
        val mentoring = existing?.mentoringGroups?.takeIf { it.isNotEmpty() } ?: seedInitialMentoring(players)
        val unrest = existing?.unrestIssues ?: emptyList()

        val baseState = DressingRoomState(
            viceCaptainName = viceCandidate,
            leaders = leaders,
            friendships = friendships,
            cliques = cliques,
            mentoringGroups = mentoring,
            promises = promises,
            unrestIssues = unrest,
            recentEvents = existing?.recentEvents?.takeIf { it.isNotEmpty() }
                ?: listOf("🤝 تأسيس هيكل غرفة الملابس بقيادة $effectiveCaptain ونائبه $viceCandidate."),
            lastMeetingRound = existing?.lastMeetingRound ?: -5,
        )
        return state.copy(
            captainName = effectiveCaptain,
            dressingRoom = recalcMetrics(baseState, players, state.morale),
        )
    }

    private fun leadershipScore(p: Player): Int {
        var s = p.rating + (p.age - 22).coerceIn(-6, 12) * 2
        when {
            p.trait.contains("قياد") || p.trait.contains("كابتن") -> s += 16
            p.trait.contains("مقاتل") || p.trait.contains("روح") -> s += 10
            p.trait.contains("هادئ") || p.trait.contains("ذكي") -> s += 7
            p.trait.contains("عصبي") -> s -= 4
        }
        when (p.squadRole) {
            SquadRole.STAR -> s += 8
            SquadRole.STARTER -> s += 4
            SquadRole.ROTATION -> s += 1
            SquadRole.BACKUP, SquadRole.PROSPECT -> s -= 6
        }
        return s.coerceIn(25, 100)
    }

    private fun buildLeaders(
        players: List<Player>,
        captainName: String,
        viceCaptainName: String,
    ): List<TeamLeaderProfile> {
        val ranked = players.sortedByDescending {
            val bonus = when (it.name) {
                captainName -> 100
                viceCaptainName -> 60
                else -> 0
            }
            leadershipScore(it) + bonus
        }
        return ranked.take(10).mapIndexed { idx, p ->
            val rawInf = leadershipScore(p)
            val tier = when {
                p.name == captainName -> LeadershipTier.CAPTAIN
                p.name == viceCaptainName -> LeadershipTier.VICE_CAPTAIN
                idx <= 3 && rawInf >= 74 -> LeadershipTier.LEADER
                idx <= 6 -> LeadershipTier.INFLUENTIAL
                else -> LeadershipTier.SQUAD
            }
            val inf = when (tier) {
                LeadershipTier.CAPTAIN -> (rawInf + 15).coerceIn(72, 99)
                LeadershipTier.VICE_CAPTAIN -> (rawInf + 8).coerceIn(64, 94)
                LeadershipTier.LEADER -> rawInf.coerceIn(58, 88)
                LeadershipTier.INFLUENTIAL -> rawInf.coerceIn(45, 78)
                LeadershipTier.SQUAD -> rawInf.coerceIn(28, 64)
            }
            val loyalty = (55 + (p.age - 20).coerceAtLeast(0) * 2 + (p.happiness - 65) / 2).coerceIn(30, 96)
            TeamLeaderProfile(
                playerId = p.id,
                playerName = p.name,
                posCode = p.posCode,
                rating = p.rating,
                age = p.age,
                tier = tier,
                influence = inf,
                trait = p.trait.ifBlank { "متوازن" },
                loyalty = loyalty,
                happiness = p.happiness,
            )
        }
    }

    private fun buildInitialFriendships(players: List<Player>, random: Random): List<PlayerFriendship> {
        val pairs = mutableListOf<PlayerFriendship>()
        val used = mutableSetOf<String>()

        fun addPair(a: Player, b: Player, strength: Int, reason: String) {
            if (a.id == b.id) return
            val key = if (a.id < b.id) "${a.id}|${b.id}" else "${b.id}|${a.id}"
            if (key in used) return
            used.add(key)
            pairs.add(PlayerFriendship(a.id, a.name, b.id, b.name, strength.coerceIn(30, 98), reason))
        }

        // Same line partnerships
        players.groupBy { it.group }.values.forEach { group ->
            val sorted = group.sortedByDescending { it.rating }
            if (sorted.size >= 2) addPair(sorted[0], sorted[1], random.nextInt(72, 88), "شراكة في نفس الخط")
            if (sorted.size >= 4) addPair(sorted[1], sorted[2], random.nextInt(58, 76), "تفاهم تكتيكي")
        }
        // Same nationality bonds
        players.groupBy { it.nationality }.values.filter { it.size >= 2 }.forEach { natGroup ->
            for (i in 0 until minOf(2, natGroup.size - 1)) {
                addPair(natGroup[i], natGroup[i + 1], random.nextInt(68, 86), "نفس الجنسية (${natGroup[i].nationality})")
            }
        }
        // Youth peers
        val youngsters = players.filter { it.age <= 23 }
        if (youngsters.size >= 2) {
            addPair(youngsters[0], youngsters[1], random.nextInt(66, 82), "جيل واحد وصداقة قريبة")
        }
        // Veterans
        val vets = players.filter { it.age >= 29 }
        if (vets.size >= 2) {
            addPair(vets[0], vets[1], random.nextInt(70, 88), "خبرة طويلة معاً")
        }
        return pairs.sortedByDescending { it.strength }.take(12)
    }

    private fun buildCliques(players: List<Player>, friendships: List<PlayerFriendship>): List<SocialClique> {
        val cliques = mutableListOf<SocialClique>()

        val coreVets = players.filter { it.age >= 27 }.sortedByDescending { leadershipScore(it) }.take(5)
        if (coreVets.size >= 3) {
            val avgMood = coreVets.map { it.happiness }.average().roundToInt()
            cliques.add(
                SocialClique(
                    id = "clique_core",
                    name = "مجموعة الحرس القديم",
                    description = "اللاعبون أصحاب الخبرة والأكثر تأثيراً داخل غرفة الملابس.",
                    memberIds = coreVets.map { it.id },
                    memberNames = coreVets.map { it.name },
                    mood = avgMood,
                    influence = 82,
                )
            )
        }

        val youngCore = players.filter { it.age <= 24 }.sortedByDescending { it.rating }.take(5)
        if (youngCore.size >= 3) {
            val avgMood = youngCore.map { it.happiness }.average().roundToInt()
            cliques.add(
                SocialClique(
                    id = "clique_youth",
                    name = "شلة الشباب الصاعد",
                    description = "مواهب شابة تطمح لدقائق لعب أكثر ودور أكبر في التشكيل.",
                    memberIds = youngCore.map { it.id },
                    memberNames = youngCore.map { it.name },
                    mood = avgMood,
                    influence = 58,
                )
            )
        }

        val topNat = players.groupBy { it.nationality }.maxByOrNull { it.value.size }
        if (topNat != null && topNat.value.size >= 4) {
            val members = topNat.value.sortedByDescending { it.rating }.take(5)
            cliques.add(
                SocialClique(
                    id = "clique_nat",
                    name = "أبناء ${topNat.key}",
                    description = "تجمع لاعبين تجمعهم نفس اللغة والثقافة وانسجام قوي.",
                    memberIds = members.map { it.id },
                    memberNames = members.map { it.name },
                    mood = members.map { it.happiness }.average().roundToInt(),
                    influence = 66,
                )
            )
        }

        val friendsOnly = players.filter { p -> friendships.any { it.playerAId == p.id || it.playerBId == p.id } }
            .filter { p -> cliques.none { p.id in it.memberIds } }
            .take(4)
        if (friendsOnly.size >= 3) {
            cliques.add(
                SocialClique(
                    id = "clique_tactics",
                    name = "جناح المحترفين",
                    description = "لاعبون يركزون على الانضباط الفردي والتنافس على المراكز الأساسية.",
                    memberIds = friendsOnly.map { it.id },
                    memberNames = friendsOnly.map { it.name },
                    mood = friendsOnly.map { it.happiness }.average().roundToInt(),
                    influence = 48,
                )
            )
        }
        return cliques
    }

    private fun seedInitialPromises(players: List<Player>, currentRound: Int): List<PlayerPromise> {
        val list = mutableListOf<PlayerPromise>()
        players.filter { it.promisedLabel.isNotBlank() || it.squadRole == SquadRole.STAR }.take(2).forEach { p ->
            list.add(
                PlayerPromise(
                    id = "prm_${p.id}_init",
                    playerId = p.id,
                    playerName = p.name,
                    kind = PromiseKind.PLAYING_TIME,
                    title = if (p.promisedLabel.isNotBlank()) p.promisedLabel else "المشاركة بانتظام في التشكيل الأساسي",
                    targetRound = currentRound + 6,
                    status = PromiseStatus.ACTIVE,
                    severity = 2,
                    progressPct = 40,
                    note = "وعد مرتبط بدور ${p.squadRole.label}",
                )
            )
        }
        return list
    }

    private fun seedInitialMentoring(players: List<Player>): List<MentoringGroup> {
        val mentor = players.filter { it.age >= 27 }.maxByOrNull { leadershipScore(it) } ?: return emptyList()
        val mentees = players.filter { it.age <= 22 && it.id != mentor.id && it.group == mentor.group }
            .ifEmpty { players.filter { it.age <= 22 && it.id != mentor.id } }
            .take(2)
        if (mentees.isEmpty()) return emptyList()
        return listOf(
            MentoringGroup(
                id = "mnt_init_${mentor.id}",
                mentorId = mentor.id,
                mentorName = mentor.name,
                menteeIds = mentees.map { it.id },
                menteeNames = mentees.map { it.name },
                focus = MENTORING_FOCUSES.first(),
                progress = 20,
                sessionsCompleted = 0,
                lastBenefit = "بدأ التوجيه بين ${GameEngine.shortName(mentor.name)} والناشئين.",
            )
        )
    }

    private fun recalcMetrics(
        dr: DressingRoomState,
        players: List<Player>,
        teamMorale: Int,
    ): DressingRoomState {
        val avgHappiness = if (players.isNotEmpty()) players.map { it.happiness }.average() else 70.0
        val avgFriend = if (dr.friendships.isNotEmpty()) dr.friendships.map { it.strength }.average() else 62.0
        val activeUnrest = dr.unrestIssues.filter { !it.resolved }
        val unrestPenalty = activeUnrest.sumOf { it.severity * 7 }
        val brokenPenalty = dr.promises.count { it.status == PromiseStatus.BROKEN } * 5
        val mentoringBonus = dr.mentoringGroups.size * 3

        val updatedCliques = dr.cliques.map { cl ->
            val memPlayers = players.filter { it.id in cl.memberIds }
            val rawMood = if (memPlayers.isNotEmpty()) memPlayers.map { it.happiness }.average().roundToInt() else cl.mood
            val cliqueUnrest = activeUnrest.count { iss -> iss.leaderPlayerId in cl.memberIds || iss.supporterIds.any { it in cl.memberIds } }
            cl.copy(mood = (rawMood - cliqueUnrest * 9).coerceIn(15, 98))
        }

        val unadaptedCount = players.take(11).count { it.adaptationMatchesLeft > 0 }
        val adaptationPenalty = (unadaptedCount * 1.5).roundToInt().coerceAtMost(7)
        val cohesion = (avgFriend * 0.65 + teamMorale * 0.25 + mentoringBonus + 6 - unrestPenalty * 0.4 - adaptationPenalty)
            .roundToInt().coerceIn(20, 99)
        val atmosphere = (avgHappiness * 0.55 + teamMorale * 0.35 + cohesion * 0.1 - unrestPenalty - brokenPenalty * 0.5)
            .roundToInt().coerceIn(15, 99)
        val captainInf = dr.leaders.firstOrNull { it.tier == LeadershipTier.CAPTAIN }?.influence ?: 65
        val managerSupport = (atmosphere * 0.55 + captainInf * 0.25 + teamMorale * 0.2 - brokenPenalty - unrestPenalty * 0.6)
            .roundToInt().coerceIn(15, 99)

        return dr.copy(
            atmosphere = atmosphere,
            cohesion = cohesion,
            managerSupport = managerSupport,
            cliques = updatedCliques,
        )
    }

    fun onCaptainChanged(state: GameState, newCaptainName: String): GameState {
        val ensured = ensureInitial(state)
        val dr = ensured.dressingRoom ?: return state.copy(captainName = newCaptainName)
        val oldCaptain = state.captainName
        if (oldCaptain == newCaptainName) return ensured

        val vice = if (dr.viceCaptainName == newCaptainName) {
            ensured.myTeam.players.filter { it.name != newCaptainName }
                .sortedByDescending { leadershipScore(it) }
                .firstOrNull()?.name.orEmpty()
        } else dr.viceCaptainName

        var unrest = dr.unrestIssues.toMutableList()
        val events = mutableListOf<String>()
        var players = ensured.myTeam.players.map { p ->
            when (p.name) {
                newCaptainName -> p.copy(happiness = (p.happiness + 10).coerceAtMost(98), isUnhappy = false)
                oldCaptain -> p.copy(happiness = (p.happiness - 12).coerceAtLeast(25))
                else -> p
            }
        }
        val stripped = players.firstOrNull { it.name == oldCaptain }
        if (stripped != null && leadershipScore(stripped) >= 74) {
            val supporters = dr.friendships
                .filter { it.playerAId == stripped.id || it.playerBId == stripped.id }
                .map { if (it.playerAId == stripped.id) it.playerBId else it.playerAId }
                .distinct()
            unrest.add(
                0,
                UnrestIssue(
                    id = UUID.randomUUID().toString(),
                    leaderPlayerId = stripped.id,
                    leaderPlayerName = stripped.name,
                    title = "استياء ${GameEngine.shortName(stripped.name)} من سحب الشارة",
                    reason = "يشعر ${stripped.name} بعدم الاحترام بعد منح شارة القيادة لـ $newCaptainName.",
                    severity = 2,
                    supporterIds = supporters,
                )
            )
            events.add("⚠️ توتر في غرفة الملابس بعد سحب شارة القيادة من $oldCaptain وتعيين $newCaptainName.")
        } else {
            events.add("🅒 تعيين $newCaptainName قائداً للفريق و$vice نائباً له.")
        }

        val updatedTeams = ensured.teams.mapIndexed { idx, t -> if (idx == ensured.myClubIndex) t.copy(players = players) else t }
        val updatedDr = recalcMetrics(
            dr.copy(
                viceCaptainName = vice,
                leaders = buildLeaders(players, newCaptainName, vice),
                unrestIssues = unrest.take(10),
                recentEvents = (events + dr.recentEvents).take(16),
            ),
            players,
            ensured.morale,
        )
        return ensured.copy(
            captainName = newCaptainName,
            teams = updatedTeams,
            dressingRoom = updatedDr,
        )
    }

    fun setViceCaptain(state: GameState, playerName: String): GameState {
        val ensured = ensureInitial(state)
        val dr = ensured.dressingRoom ?: return ensured
        if (playerName == ensured.captainName || ensured.myTeam.players.none { it.name == playerName }) return ensured
        val nextDr = recalcMetrics(
            dr.copy(
                viceCaptainName = playerName,
                leaders = buildLeaders(ensured.myTeam.players, ensured.captainName, playerName),
                recentEvents = (listOf("🥈 تعيين $playerName نائباً لقائد الفريق.") + dr.recentEvents).take(16),
            ),
            ensured.myTeam.players,
            ensured.morale,
        )
        return ensured.copy(dressingRoom = nextDr)
    }

    fun createMentoringGroup(
        state: GameState,
        mentorId: String,
        menteeIds: List<String>,
        focus: String,
    ): Pair<GameState, String> {
        val ensured = ensureInitial(state)
        val dr = ensured.dressingRoom ?: return ensured to "تعذر تحديث مجموعة التوجيه."
        val mentor = ensured.myTeam.players.firstOrNull { it.id == mentorId }
            ?: return ensured to "المرشد غير موجود."
        if (mentor.age < 25 && mentor.rating < 74) {
            return ensured to "المرشد يجب أن يكون بعمر 25+ أو تقييم 74+."
        }
        val cleanMentees = ensured.myTeam.players.filter { it.id in menteeIds && it.id != mentorId && it.age <= 24 }.take(3)
        if (cleanMentees.isEmpty()) {
            return ensured to "اختر لاعباً شاباً واحداً على الأقل (24 سنة أو أقل)."
        }
        val chosenFocus = focus.takeIf { it in MENTORING_FOCUSES } ?: MENTORING_FOCUSES.first()

        // Remove duplicates from existing groups
        val remainingGroups = dr.mentoringGroups.filterNot { it.mentorId == mentorId }
        val newGroup = MentoringGroup(
            id = "mnt_${UUID.randomUUID().toString().take(8)}",
            mentorId = mentor.id,
            mentorName = mentor.name,
            menteeIds = cleanMentees.map { it.id },
            menteeNames = cleanMentees.map { it.name },
            focus = chosenFocus,
            progress = 10,
            sessionsCompleted = 0,
            lastBenefit = "انطلقت جلسات ($chosenFocus) بقيادة ${GameEngine.shortName(mentor.name)}.",
        )
        // Strengthen friendships between mentor and mentees
        val nextFriends = dr.friendships.toMutableList()
        cleanMentees.forEach { m ->
            val idx = nextFriends.indexOfFirst {
                (it.playerAId == mentor.id && it.playerBId == m.id) || (it.playerAId == m.id && it.playerBId == mentor.id)
            }
            if (idx >= 0) {
                nextFriends[idx] = nextFriends[idx].copy(strength = (nextFriends[idx].strength + 10).coerceAtMost(98))
            } else {
                nextFriends.add(PlayerFriendship(mentor.id, mentor.name, m.id, m.name, 62, "علاقة تدريب وتوجيه"))
            }
        }
        val msg = "تم إنشاء مجموعة توجيه: ${GameEngine.shortName(mentor.name)} ← ${cleanMentees.joinToString("، ") { GameEngine.shortName(it.name) }}."
        val nextDr = recalcMetrics(
            dr.copy(
                mentoringGroups = (listOf(newGroup) + remainingGroups).take(5),
                friendships = nextFriends.sortedByDescending { it.strength }.take(14),
                recentEvents = (listOf("🧑‍🏫 $msg") + dr.recentEvents).take(16),
            ),
            ensured.myTeam.players,
            ensured.morale,
        )
        return ensured.copy(dressingRoom = nextDr) to msg
    }

    fun removeMentoringGroup(state: GameState, groupId: String): GameState {
        val ensured = ensureInitial(state)
        val dr = ensured.dressingRoom ?: return ensured
        val nextDr = recalcMetrics(
            dr.copy(mentoringGroups = dr.mentoringGroups.filterNot { it.id == groupId }),
            ensured.myTeam.players,
            ensured.morale,
        )
        return ensured.copy(dressingRoom = nextDr)
    }

    fun holdTeamMeeting(state: GameState, tone: String): Pair<GameState, String> {
        val ensured = ensureInitial(state)
        val dr = ensured.dressingRoom ?: return ensured to "تعذر عقد الاجتماع."
        if (ensured.round - dr.lastMeetingRound < 2) {
            return ensured to "يمكن عقد اجتماع غرفة الملابس مرة كل جولتين للحفاظ على تأثيره."
        }
        val captainInf = dr.leaders.firstOrNull { it.tier == LeadershipTier.CAPTAIN }?.influence ?: 60
        val (moraleDelta, happyDelta, summary) = when (tone) {
            "ENCOURAGE" -> {
                val boost = if (captainInf >= 72) 7 else 5
                Triple(boost, 5, "اجتماع تحفيزي ناجح! اللاعبون استجابوا بقوة وارتفعت الروح.")
            }
            "DEMAND" -> {
                if (dr.managerSupport >= 62) {
                    Triple(6, 3, "نبرتك الحازمة فرضت الانضباط داخل غرفة الملابس.")
                } else {
                    Triple(-4, -5, "بعض المجموعات رفضت اللهجة القاسية وتصاعد التوتر.")
                }
            }
            else -> Triple(4, 7, "استمعت لمطالب اللاعبين وهدأت الأجواء بين الشلل المختلفة.")
        }
        val updatedPlayers = ensured.myTeam.players.map { p ->
            val h = (p.happiness + happyDelta).coerceIn(20, 99)
            p.copy(happiness = h, isUnhappy = if (happyDelta > 0 && h >= 58) false else p.isUnhappy)
        }
        val nextTeams = ensured.teams.mapIndexed { idx, t -> if (idx == ensured.myClubIndex) t.copy(players = updatedPlayers) else t }
        val nextMorale = (ensured.morale + moraleDelta).coerceIn(15, 100)
        val nextDr = recalcMetrics(
            dr.copy(
                lastMeetingRound = ensured.round,
                recentEvents = (listOf("🗣️ $summary") + dr.recentEvents).take(16),
            ),
            updatedPlayers,
            nextMorale,
        )
        return ensured.copy(teams = nextTeams, morale = nextMorale, dressingRoom = nextDr) to summary
    }

    fun addressUnrest(state: GameState, issueId: String, action: String): Pair<GameState, String> {
        val ensured = ensureInitial(state)
        val dr = ensured.dressingRoom ?: return ensured to "تعذر معالجة القضية."
        val issue = dr.unrestIssues.firstOrNull { it.id == issueId && !it.resolved }
            ?: return ensured to "القضية غير متاحة أو تم حلّها بالفعل."

        var nextPromises = dr.promises
        var happyDelta = 0
        var moraleDelta = 0
        val note: String
        val resolved: Boolean

        when (action) {
            "PROMISE" -> {
                val prm = PlayerPromise(
                    id = "prm_${UUID.randomUUID().toString().take(8)}",
                    playerId = issue.leaderPlayerId,
                    playerName = issue.leaderPlayerName,
                    kind = PromiseKind.PLAYING_TIME,
                    title = "منح دقائق لعب أكبر خلال الجولات القادمة",
                    targetRound = ensured.round + 5,
                    status = PromiseStatus.ACTIVE,
                    severity = 3,
                    progressPct = 20,
                    note = "وعد جديد لتهدئة ${GameEngine.shortName(issue.leaderPlayerName)}",
                )
                nextPromises = (listOf(prm) + dr.promises).take(16)
                happyDelta = 9
                moraleDelta = 3
                resolved = true
                note = "قدمت وعداً واضحاً لـ ${GameEngine.shortName(issue.leaderPlayerName)} فهدأت الأجواء — احرص على الوفاء به!"
            }
            "BACK_PLAYER" -> {
                happyDelta = 7
                moraleDelta = 4
                resolved = true
                note = "احتويت غضب ${GameEngine.shortName(issue.leaderPlayerName)} بدعم علني واستعدت ثقة زملائه."
            }
            else -> { // DISCIPLINE
                if (dr.managerSupport >= 65) {
                    happyDelta = -2
                    moraleDelta = 2
                    resolved = true
                    note = "فرضت سلطتك بدعم قادة الفريق وتوقفت الشكوى."
                } else {
                    happyDelta = -8
                    moraleDelta = -5
                    resolved = false
                    note = "قرار العقوبة أثار تعاطف شلّته وزاد الانقسام داخل غرفة الملابس!"
                }
            }
        }

        val affectedIds = (issue.supporterIds + issue.leaderPlayerId).toSet()
        val updatedPlayers = ensured.myTeam.players.map { p ->
            if (p.id in affectedIds) {
                val h = (p.happiness + happyDelta).coerceIn(18, 99)
                p.copy(happiness = h, isUnhappy = h < 50)
            } else p
        }
        val nextTeams = ensured.teams.mapIndexed { idx, t -> if (idx == ensured.myClubIndex) t.copy(players = updatedPlayers) else t }
        val nextIssues = dr.unrestIssues.map {
            if (it.id == issueId) it.copy(resolved = resolved, roundsActive = it.roundsActive + 1) else it
        }
        val nextMorale = (ensured.morale + moraleDelta).coerceIn(15, 100)
        val nextDr = recalcMetrics(
            dr.copy(
                promises = nextPromises,
                unrestIssues = nextIssues,
                recentEvents = (listOf(if (resolved) "✅ $note" else "⚠️ $note") + dr.recentEvents).take(16),
            ),
            updatedPlayers,
            nextMorale,
        )
        return ensured.copy(teams = nextTeams, morale = nextMorale, dressingRoom = nextDr) to note
    }

    fun onMatchdayTick(
        state: GameState,
        won: Boolean,
        draw: Boolean,
        roundCompleted: Int,
        random: Random = Random.Default,
        playedPlayerIds: Set<String> = emptySet(),
    ): Pair<GameState, List<String>> {
        val ensured = ensureInitial(state, random)
        val dr = ensured.dressingRoom ?: return ensured to emptyList()
        val news = mutableListOf<String>()
        val events = mutableListOf<String>()
        val inbox = ensured.inbox.toMutableList()
        var players = ensured.myTeam.players.toMutableList()
        var morale = ensured.morale

        // 1. Progress mentoring groups
        val nextMentoring = dr.mentoringGroups.map { grp ->
            val mentor = players.firstOrNull { it.id == grp.mentorId } ?: return@map grp
            val inc = if (won) 18 else if (draw) 14 else 11
            val nextProg = grp.progress + inc
            if (nextProg >= 100) {
                var boostedName = ""
                players = players.map { p ->
                    if (p.id in grp.menteeIds) {
                        val nextXp = p.trainingXp + 40
                        val ratingBump = if (nextXp >= 100 && p.rating < (p.potential.takeIf { it > p.rating } ?: 86)) 1 else 0
                        if (boostedName.isEmpty()) boostedName = GameEngine.shortName(p.name)
                        p.copy(
                            trainingXp = nextXp % 100,
                            rating = (p.rating + ratingBump).coerceAtMost(95),
                            happiness = (p.happiness + 4).coerceAtMost(98),
                        )
                    } else p
                }.toMutableList()
                val benefit = "اكتملت دورة توجيه ${GameEngine.shortName(mentor.name)} (+خبرة وتناغم لـ $boostedName)!"
                events.add("🧑‍🏫 $benefit")
                news.add("🧑‍🏫 $benefit")
                grp.copy(progress = 0, sessionsCompleted = grp.sessionsCompleted + 1, lastBenefit = benefit)
            } else {
                grp.copy(progress = nextProg)
            }
        }

        // 2. Evaluate active promises & trigger unrest if broken!
        val nextUnrest = dr.unrestIssues.toMutableList()
        val ranked = GameEngine.standings(ensured)
        val myPos = (ranked.indexOfFirst { it.id == ensured.myTeam.id } + 1).coerceAtLeast(1)

        val nextPromises = dr.promises.map { prm ->
            if (prm.status != PromiseStatus.ACTIVE) return@map prm
            val pIdx = players.indexOfFirst { it.id == prm.playerId }
            if (pIdx < 0) return@map prm
            val player = players[pIdx]
            val fulfilled = when (prm.kind) {
                PromiseKind.PLAYING_TIME -> player.satOutCount <= 1
                PromiseKind.TROPHY -> myPos <= 2
                PromiseKind.CAPTAINCY -> ensured.captainName == player.name || dr.viceCaptainName == player.name
                PromiseKind.CONTRACT -> player.contractYears >= 3
                PromiseKind.NO_SALE -> true
            }
            val nextPct = (prm.progressPct + if (fulfilled) 28 else -12).coerceIn(0, 100)
            if (roundCompleted >= prm.targetRound) {
                if (fulfilled && nextPct >= 45) {
                    players[pIdx] = player.copy(happiness = (player.happiness + 10).coerceAtMost(99), isUnhappy = false)
                    events.add("🤝 تم الوفاء بوعد ${GameEngine.shortName(player.name)} (${prm.kind.label}).")
                    news.add("🤝 ${GameEngine.shortName(player.name)} سعيد بعد الوفاء بوعده!")
                    prm.copy(status = PromiseStatus.KEPT, progressPct = 100, note = "تم التنفيذ في الموعد.")
                } else {
                    // Broken promise -> trigger dressing room unrest spreading to friends!
                    val supporters = dr.friendships
                        .filter { it.playerAId == player.id || it.playerBId == player.id }
                        .map { if (it.playerAId == player.id) it.playerBId else it.playerAId }
                        .distinct()
                    val affectedIds = (supporters + player.id).toSet()
                    players = players.map { p ->
                        if (p.id in affectedIds) {
                            val drop = if (p.id == player.id) 20 else 9
                            val nextH = (p.happiness - drop).coerceAtLeast(18)
                            p.copy(happiness = nextH, isUnhappy = p.id == player.id || nextH < 48)
                        } else p
                    }.toMutableList()
                    morale = (morale - (4 + prm.severity)).coerceAtLeast(15)
                    val title = "غضب ${GameEngine.shortName(player.name)} بعد كسر وعد (${prm.kind.label})"
                    val detail = "كسر الوعد أدى لتوتر داخل غرفة الملابس وتعاطف ${supporters.size} من أصدقائه مع شكواه."
                    nextUnrest.add(
                        0,
                        UnrestIssue(
                            id = UUID.randomUUID().toString(),
                            leaderPlayerId = player.id,
                            leaderPlayerName = player.name,
                            title = title,
                            reason = detail,
                            severity = prm.severity.coerceIn(1, 3),
                            supporterIds = supporters,
                            roundsActive = 1,
                        )
                    )
                    events.add("🔥 $title")
                    news.add("🔥 أزمة في غرفة الملابس: $title")
                    inbox.add(0, InboxMessage(
                        id = UUID.randomUUID().toString(),
                        sender = "غرفة الملابس",
                        title = title,
                        body = detail + "\nافتح تبويب (النادي ← غرفة الملابس) للتدخل وتهدئة الأجواء.",
                        category = InboxCategory.SQUAD,
                        day = ensured.currentDay,
                        season = ensured.season,
                        isUrgent = true,
                    ))
                    prm.copy(status = PromiseStatus.BROKEN, progressPct = nextPct, note = "لم يتحقق الوعد في الموعد المحدد.")
                }
            } else {
                prm.copy(progressPct = nextPct)
            }
        }

        // 3. Organic small unrest if a star sits out too often
        val freshUnhappy = players.firstOrNull {
            it.squadRole == SquadRole.STAR && it.satOutCount >= 4 && nextUnrest.none { iss -> !iss.resolved && iss.leaderPlayerId == it.id }
        }
        if (freshUnhappy != null && random.nextDouble() < 0.35) {
            val supporters = dr.friendships
                .filter { it.playerAId == freshUnhappy.id || it.playerBId == freshUnhappy.id }
                .map { if (it.playerAId == freshUnhappy.id) it.playerBId else it.playerAId }
                .distinct()
            nextUnrest.add(
                0,
                UnrestIssue(
                    id = UUID.randomUUID().toString(),
                    leaderPlayerId = freshUnhappy.id,
                    leaderPlayerName = freshUnhappy.name,
                    title = "شكوى ${GameEngine.shortName(freshUnhappy.name)} من قلة المشاركة",
                    reason = "غاب عن ${freshUnhappy.satOutCount} مباريات ويطالب بدور أساسي واضح.",
                    severity = 2,
                    supporterIds = supporters,
                )
            )
            events.add("⚠️ ${GameEngine.shortName(freshUnhappy.name)} يعترض على جلوسه على دكة البدلاء.")
        }

        // 4. Grow real partnerships from shared match minutes (CB-CB, midfield, attack, nationality) & contract morale drift
        val nextFriendships = dr.friendships.map { fr ->
            val playedTogether = fr.playerAId in playedPlayerIds && fr.playerBId in playedPlayerIds
            val gain = (if (playedTogether) 2 else 0) + (if (won) 1 else 0)
            if (gain > 0) fr.copy(strength = (fr.strength + gain).coerceAtMost(99)) else fr
        }.toMutableList()
        if (playedPlayerIds.size >= 2) {
            val playedByGroup = players.filter { it.id in playedPlayerIds }.groupBy { it.group }
            listOf("دفاع", "وسط", "هجوم").forEach { grp ->
                val pair = playedByGroup[grp]?.take(2) ?: return@forEach
                if (pair.size == 2) {
                    val a = pair[0]
                    val b = pair[1]
                    val exists = nextFriendships.any {
                        (it.playerAId == a.id && it.playerBId == b.id) || (it.playerAId == b.id && it.playerBId == a.id)
                    }
                    if (!exists && nextFriendships.size < 18) {
                        nextFriendships.add(PlayerFriendship(a.id, a.name, b.id, b.name, 62, "شراكة مباريات في خط $grp"))
                    }
                }
            }
        }
        // Subtle morale reaction to expiring contract for key players
        players = players.map { p ->
            if (p.contractYears <= 1 && p.rating >= 74 && p.happiness > 45 && random.nextDouble() < 0.14) {
                p.copy(happiness = (p.happiness - 2).coerceAtLeast(30))
            } else p
        }.toMutableList()
        val agedUnrest = nextUnrest.map { if (!it.resolved) it.copy(roundsActive = it.roundsActive + 1) else it }.take(12)
        val nextTeams = ensured.teams.mapIndexed { idx, t -> if (idx == ensured.myClubIndex) t.copy(players = players) else t }
        val updatedDr = recalcMetrics(
            dr.copy(
                leaders = buildLeaders(players, ensured.captainName, dr.viceCaptainName),
                friendships = nextFriendships,
                mentoringGroups = nextMentoring,
                promises = nextPromises,
                unrestIssues = agedUnrest,
                recentEvents = (events + dr.recentEvents).take(16),
            ),
            players,
            morale,
        )
        // Small feedback loop: strong atmosphere slightly lifts morale; toxic room drags it down
        val atmoNudge = when {
            updatedDr.atmosphere >= 80 && morale < 90 -> 1
            updatedDr.atmosphere <= 38 && morale > 20 -> -1
            else -> 0
        }
        return ensured.copy(
            teams = nextTeams,
            morale = (morale + atmoNudge).coerceIn(15, 100),
            inbox = inbox.take(45),
            dressingRoom = updatedDr,
        ) to news
    }

    fun onSeasonTransition(state: GameState, myPos: Int, random: Random = Random.Default): GameState {
        val ensured = ensureInitial(state, random)
        val dr = ensured.dressingRoom ?: return ensured
        val playerIds = ensured.myTeam.players.map { it.id }.toSet()
        val keptFriends = dr.friendships.filter { it.playerAId in playerIds && it.playerBId in playerIds }
            .ifEmpty { buildInitialFriendships(ensured.myTeam.players, random) }
        val keptMentoring = dr.mentoringGroups.filter { it.mentorId in playerIds }.map { grp ->
            val keptMentees = grp.menteeIds.filter { it in playerIds }
            grp.copy(
                menteeIds = keptMentees,
                menteeNames = ensured.myTeam.players.filter { it.id in keptMentees }.map { it.name },
            )
        }.filter { it.menteeIds.isNotEmpty() }
        val seasonNote = if (myPos <= 3) {
            "🎉 موسم ناجح (#$myPos) عزّز الثقة والتماسك داخل غرفة الملابس!"
        } else {
            "📋 إعادة تقييم العلاقات والأدوار مع بداية الموسم الجديد."
        }
        val nextDr = recalcMetrics(
            dr.copy(
                leaders = buildLeaders(ensured.myTeam.players, ensured.captainName, dr.viceCaptainName),
                friendships = keptFriends,
                cliques = buildCliques(ensured.myTeam.players, keptFriends),
                mentoringGroups = keptMentoring,
                promises = dr.promises.filter { it.status == PromiseStatus.ACTIVE && it.playerId in playerIds },
                unrestIssues = dr.unrestIssues.filter { !it.resolved && it.leaderPlayerId in playerIds },
                recentEvents = (listOf(seasonNote) + dr.recentEvents).take(16),
                lastMeetingRound = -5,
            ),
            ensured.myTeam.players,
            ensured.morale,
        )
        return ensured.copy(dressingRoom = nextDr)
    }
}
