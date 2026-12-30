package com.example.data.storage

import android.content.Context
import com.example.data.engine.PositionSystemEngine
import com.example.data.engine.SquadDevelopmentEngine
import com.example.data.engine.WorldCatalog
import com.example.data.model.IndividualTrainingFocus
import com.example.data.model.PlayerPositionTraining
import com.example.data.model.SquadDevelopmentState
import com.example.data.model.TrainingSessionType
import com.example.data.model.YouthMatchResult
import com.example.data.model.CareerBoardState
import com.example.data.model.CoachingLicence
import com.example.data.model.FacilityUpgradeProject
import com.example.data.model.MonthlyFinanceReport
import com.example.data.model.TrophyRecord
import com.example.data.model.HallOfFameEntry
import com.example.data.model.MonthlyAwardEntry
import com.example.data.model.PlayerCompStats
import com.example.data.model.StatsAwardsState
import com.example.data.model.TeamOfSeasonSlot
import com.example.data.model.WorldAwardCategory
import com.example.data.model.WorldAwardCeremonyResult
import com.example.data.model.WorldAwardNominee
import com.example.data.model.LeagueSquadComparisonReport
import com.example.data.model.BoardObjective
import com.example.data.model.CareerSlotMeta
import com.example.data.model.CareerStats
import com.example.data.model.ClubManagementState
import com.example.data.model.CompetitionDrawPot
import com.example.data.model.CompetitionsState
import com.example.data.model.ContinentalGroupRow
import com.example.data.model.ContinentalLeagueRow
import com.example.data.model.ContinentalPhaseFixture
import com.example.data.model.ContinentalState
import com.example.data.model.CupFixture
import com.example.data.model.DomesticCupState
import com.example.data.model.GameState
import com.example.data.model.JobOffer
import com.example.data.model.SeasonAward
import com.example.data.model.SponsorDeal
import com.example.data.model.StaffMember
import com.example.data.model.InboxAction
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.IncomingOffer
import com.example.data.model.LoanedPlayer
import com.example.data.model.CalendarBlockType
import com.example.data.model.CalendarMatchEntry
import com.example.data.model.SeasonCalendarState
import com.example.data.model.NationalTeamState
import com.example.data.model.Player
import com.example.data.model.SeasonHistoryEntry
import com.example.data.model.SuperCupState
import com.example.data.model.TacticPreset
import com.example.data.model.TacticsConfig
import com.example.data.model.Team
import com.example.data.model.TransferRecord
import com.example.data.model.YouthFocus
import com.example.data.model.YouthPlayer
import com.example.data.model.ActiveTransferClause
import com.example.data.model.BidDeadline
import com.example.data.model.ClubBidTerms
import com.example.data.model.DataSourceTag
import com.example.data.model.DealType
import com.example.data.model.InboundLoanContract
import com.example.data.model.InstallmentObligation
import com.example.data.model.LoanBuyOption
import com.example.data.model.PendingTransfer
import com.example.data.model.PlayerContractTerms
import com.example.data.model.ScoutingAssignment
import com.example.data.model.MarketAgeFilter
import com.example.data.model.MarketFilters
import com.example.data.model.MarketScope
import com.example.data.model.MarketSortBy
import com.example.data.model.MarketStatusFilter
import com.example.data.model.SavedMarketFilter
import com.example.data.model.SquadRole
import com.example.data.model.AgentRelationship
import com.example.data.model.ClubDebt
import com.example.data.model.DealReaction
import com.example.data.model.EconomySeasonTotals
import com.example.data.model.FfpStatus
import com.example.data.model.FinanceCategory
import com.example.data.model.FinanceLedgerEntry
import com.example.data.model.PlayerCareerEntry
import com.example.data.model.PrizeScheduleItem
import com.example.data.model.RelegationClauseSummary
import com.example.data.model.TransferPromise
import com.example.data.model.WorldClub
import com.example.data.model.AiManagerProfile
import com.example.data.model.ClubLifecycleStatus
import com.example.data.model.ClubMomentum
import com.example.data.model.LivingWorldState
import com.example.data.model.ManagerStyle
import com.example.data.model.WorldRecordEntry
import com.example.data.model.WorldTimelineEvent
import com.example.data.model.DressingRoomState
import com.example.data.model.LeadershipTier
import com.example.data.model.MentoringGroup
import com.example.data.model.PlayerFriendship
import com.example.data.model.PlayerPromise
import com.example.data.model.PromotionImpactSummary
import com.example.data.model.PyramidClubRow
import com.example.data.model.PyramidDivisionHistory
import com.example.data.model.PyramidDivisionState
import com.example.data.model.ClubWorldCupState
import com.example.data.model.CompetitionRegistration
import com.example.data.model.LeagueCupState
import com.example.data.model.PromiseKind
import com.example.data.model.PromiseStatus
import com.example.data.model.SocialClique
import com.example.data.model.TeamLeaderProfile
import com.example.data.model.UnrestIssue
import com.example.data.model.InjuryRecord
import com.example.data.model.MedicalCentreState
import com.example.data.model.PlayerHealthProfile
import com.example.data.model.RehabPlan
import com.example.data.model.DelegationSettings
import com.example.data.model.MatchPlanRule
import com.example.data.model.MatchPlanTrigger
import com.example.data.model.OppositionInstruction
import com.example.data.model.ClubVisionPillar
import com.example.data.model.ClubVisionState
import com.example.data.model.HolidayConfig
import com.example.data.model.HolidayPreset
import com.example.data.model.HolidayReport
import com.example.data.model.LoanCoachRecommendation
import com.example.data.model.StaffMeetingHistoryEntry
import com.example.data.model.StaffMeetingRecommendation
import com.example.data.model.StaffMeetingState
import com.example.data.model.StaffRecommendationAction
import com.example.data.model.VisionPillarType
import com.example.data.model.WorkPermitStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SaveRepository(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val saveFile: File
        get() = File(context.filesDir, SAVE_FILE_NAME)

    private val indexFile: File
        get() = File(context.filesDir, SLOTS_INDEX_FILE)

    private fun slotFile(slotIndex: Int): File =
        File(context.filesDir, "save_slot_${slotIndex.coerceIn(0, MAX_SLOTS - 1)}.json")

    fun getActiveSlotIndex(): Int =
        prefs.getInt(KEY_ACTIVE_SLOT, 0).coerceIn(0, MAX_SLOTS - 1)

    fun setActiveSlotIndex(slotIndex: Int) {
        prefs.edit().putInt(KEY_ACTIVE_SLOT, slotIndex.coerceIn(0, MAX_SLOTS - 1)).apply()
    }

    fun hasSave(): Boolean = listSlots().isNotEmpty() || (saveFile.exists() && saveFile.length() > 0)

    fun saveGame(state: GameState) {
        saveToSlot(state, getActiveSlotIndex())
    }

    fun saveToSlot(state: GameState, slotIndex: Int) {
        val safeSlot = slotIndex.coerceIn(0, MAX_SLOTS - 1)
        runCatching {
            val json = encodeGameState(state).toString()
            writeAtomic(slotFile(safeSlot), json)
            if (safeSlot == 0) {
                writeAtomic(saveFile, json)
            }
            setActiveSlotIndex(safeSlot)
            val meta = buildMeta(safeSlot, state)
            val current = readIndexList().filterNot { it.slotIndex == safeSlot } + meta
            writeIndexList(current.sortedBy { it.slotIndex })
        }
    }

    fun loadGame(): GameState? {
        ensureLegacyMigration()
        val active = getActiveSlotIndex()
        loadSlot(active)?.let { return it }
        val first = listSlots().firstOrNull()
        if (first != null) {
            setActiveSlotIndex(first.slotIndex)
            return loadSlot(first.slotIndex)
        }
        if (saveFile.exists() && saveFile.length() > 0) {
            return runCatching {
                decodeGameState(JSONObject(saveFile.readText(Charsets.UTF_8)))
            }.getOrNull()
        }
        return null
    }

    fun loadSlot(slotIndex: Int): GameState? {
        ensureLegacyMigration()
        val f = slotFile(slotIndex)
        if (!f.exists() || f.length() == 0L) return null
        return runCatching {
            decodeGameState(JSONObject(f.readText(Charsets.UTF_8)))
        }.getOrNull()
    }

    fun deleteSlot(slotIndex: Int) {
        val safeSlot = slotIndex.coerceIn(0, MAX_SLOTS - 1)
        runCatching {
            val f = slotFile(safeSlot)
            if (f.exists()) f.delete()
            if (safeSlot == 0 && saveFile.exists()) saveFile.delete()
            val updated = readIndexList().filterNot { it.slotIndex == safeSlot }
            writeIndexList(updated)
            if (getActiveSlotIndex() == safeSlot) {
                val next = updated.firstOrNull()?.slotIndex ?: 0
                setActiveSlotIndex(next)
            }
        }
    }

    fun listSlots(): List<CareerSlotMeta> {
        ensureLegacyMigration()
        return readIndexList()
            .filter { slotFile(it.slotIndex).exists() && slotFile(it.slotIndex).length() > 0L }
            .sortedBy { it.slotIndex }
    }

    fun findFirstEmptySlot(): Int? {
        val occupied = listSlots().map { it.slotIndex }.toSet()
        return (0 until MAX_SLOTS).firstOrNull { it !in occupied }
    }

    fun clearSave() {
        deleteSlot(getActiveSlotIndex())
    }

    fun exportStateJson(state: GameState): String = encodeGameState(state).toString()

    fun exportSlotJson(slotIndex: Int = getActiveSlotIndex()): String? {
        val f = slotFile(slotIndex)
        if (!f.exists() || f.length() == 0L) return null
        return runCatching { f.readText(Charsets.UTF_8) }.getOrNull()
    }

    fun importSaveJson(rawJson: String, targetSlotIndex: Int? = null): Result<Pair<Int, GameState>> = runCatching {
        require(rawJson.isNotBlank()) { "ملف الحفظ فارغ" }
        val jsonObj = JSONObject(rawJson)
        val decoded = decodeGameState(jsonObj)
        require(decoded.teams.isNotEmpty()) { "ملف الحفظ لا يحتوي على فرق صالحة" }
        val slot = targetSlotIndex?.coerceIn(0, MAX_SLOTS - 1)
            ?: findFirstEmptySlot()
            ?: getActiveSlotIndex()
        saveToSlot(decoded, slot)
        slot to decoded
    }

    private fun ensureLegacyMigration() {
        val slot0 = slotFile(0)
        if (!slot0.exists() && saveFile.exists() && saveFile.length() > 0L) {
            runCatching {
                val raw = saveFile.readText(Charsets.UTF_8)
                val state = decodeGameState(JSONObject(raw))
                writeAtomic(slot0, raw)
                val meta = buildMeta(0, state)
                val current = readIndexList().filterNot { it.slotIndex == 0 } + meta
                writeIndexList(current.sortedBy { it.slotIndex })
            }
        }
    }

    private fun writeAtomic(target: File, content: String) {
        val temp = File(context.filesDir, "${target.name}.tmp")
        temp.writeText(content, Charsets.UTF_8)
        if (!temp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            temp.delete()
        }
    }

    private fun buildMeta(slotIndex: Int, s: GameState): CareerSlotMeta {
        val pos = runCatching {
            val table = com.example.data.engine.GameEngine.standings(s)
            val idx = table.indexOfFirst { it.id == s.myTeam.id }
            if (idx >= 0) idx + 1 else 0
        }.getOrDefault(0)
        val dateText = s.seasonCalendar?.let {
            com.example.data.engine.SeasonCalendarEngine.formatDate(it.currentDayOfSeason)
        } ?: "الموسم ${s.season} • الجولة ${s.round}/${s.totalRounds}"
        return CareerSlotMeta(
            slotIndex = slotIndex,
            clubName = s.myTeam.club,
            colorHex = s.myTeam.colorHex,
            logoUrl = s.myTeam.logoUrl,
            leagueName = s.leagueName,
            leagueTier = s.competitions?.leagueTier ?: 1,
            season = s.season,
            round = s.round,
            totalRounds = s.totalRounds,
            money = s.money,
            trust = s.trust,
            trophiesCount = s.competitions?.trophies?.size ?: 0,
            lastSavedAt = System.currentTimeMillis(),
            managerName = s.coachName.ifBlank { "المدرب" },
            leaguePosition = pos,
            dateLabel = dateText,
            activeCountryCodes = s.competitions?.pyramidCountryCode?.takeIf { it.isNotBlank() }?.let { listOf(it) } ?: emptyList(),
        )
    }

    private fun readIndexList(): List<CareerSlotMeta> {
        if (!indexFile.exists() || indexFile.length() == 0L) return emptyList()
        return runCatching {
            val arr = JSONArray(indexFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val ccArr = o.optJSONArray("acc")
                    val ccList = buildList {
                        if (ccArr != null) {
                            for (k in 0 until ccArr.length()) {
                                ccArr.optString(k).takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }
                    }
                    add(
                        CareerSlotMeta(
                            slotIndex = o.optInt("si", i),
                            clubName = o.optString("cn", "نادي"),
                            colorHex = o.optLong("ch", 0xFF10B981L),
                            logoUrl = o.optString("lu", ""),
                            leagueName = o.optString("ln", ""),
                            leagueTier = o.optInt("lt", 1),
                            season = o.optInt("s", 1),
                            round = o.optInt("r", 0),
                            totalRounds = o.optInt("tr", 30),
                            money = o.optInt("m", 25),
                            trust = o.optInt("t", 60),
                            trophiesCount = o.optInt("tc", 0),
                            lastSavedAt = o.optLong("ts", 0L),
                            managerName = o.optString("mn", ""),
                            leaguePosition = o.optInt("lp", 0),
                            dateLabel = o.optString("dl", ""),
                            activeCountryCodes = ccList,
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeIndexList(list: List<CareerSlotMeta>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().apply {
                put("si", m.slotIndex)
                put("cn", m.clubName)
                put("ch", m.colorHex)
                put("lu", m.logoUrl)
                put("ln", m.leagueName)
                put("lt", m.leagueTier)
                put("s", m.season)
                put("r", m.round)
                put("tr", m.totalRounds)
                put("m", m.money)
                put("t", m.trust)
                put("tc", m.trophiesCount)
                put("ts", m.lastSavedAt)
                put("mn", m.managerName)
                put("lp", m.leaguePosition)
                put("dl", m.dateLabel)
                put("acc", JSONArray().apply { m.activeCountryCodes.forEach { put(it) } })
            })
        }
        writeAtomic(indexFile, arr.toString())
    }

    private fun encodeGameState(s: GameState): JSONObject = JSONObject().apply {
        put("version", 2)
        put("me", s.myClubIndex)
        put("money", s.money)
        put("balance", s.balanceFraction.toDouble())
        put("season", s.season)
        put("round", s.round)
        put("morale", s.morale)
        put("trust", s.trust)
        put("stadium", s.stadiumLevel)
        put("formation", s.formationIndex)
        put("captain", s.captainName)
        put("goal", s.seasonObjective)
        put("goal_season", s.objectiveSeason)
        put("goal_club", s.objectiveClub)
        put("coach_name", s.coachName)
        put("real", s.isRealCareer)
        put("league_slug", s.leagueSlug)
        put("league_name", s.leagueName)
        put("custom_url", s.customDataSourceUrl)
        put("day", s.currentDay)
        put("next_match_day", s.nextMatchDay)
        put("acad_lvl", s.academyLevel)
        put("youth_focus", s.youthFocus.name)
        put("youth_intake_s", s.lastYouthIntakeSeason)
        put("youth", JSONArray().apply {
            s.youthSquad.forEach { yp ->
                put(JSONObject().apply {
                    put("pl", encodePlayer(yp.player))
                    put("tp", yp.trainingProgress)
                    put("ym", yp.youthMatchesPlayed)
                    put("sg", yp.scoutGrade)
                    put("is", yp.intakeSeason)
                })
            }
        })
        put("loans", JSONArray().apply {
            s.loanedOut.forEach { lp ->
                put(JSONObject().apply {
                    put("pl", encodePlayer(lp.player))
                    put("club", lp.destinationClub)
                    put("rem", lp.matchesRemaining)
                    put("tot", lp.totalMatches)
                    put("fee", lp.feeReceived)
                    put("fy", lp.fromYouth)
                    put("sr", lp.startingRating)
                    put("app", lp.appearances)
                    put("gl", lp.goals)
                    put("ast", lp.assists)
                    put("ar", lp.avgRating.toDouble())
                    put("lr", lp.lastReportText)
                    put("fl", lp.formLabel)
                    put("rec", lp.recommendation.name)
                })
            }
        })
        put("scout_lvl", s.scoutLevel)
        put("scouted_ids", JSONArray(s.scoutedPlayerIds.toList()))
        put("shortlist_ids", JSONArray(s.shortlistIds.toList()))
        put("in_offers", JSONArray().apply {
            s.incomingOffers.forEach { o ->
                put(JSONObject().apply {
                    put("id", o.id)
                    put("pid", o.playerId)
                    put("pn", o.playerName)
                    put("pos", o.posCode)
                    put("r", o.rating)
                    put("club", o.buyerClubName)
                    put("fee", o.offeredFee)
                    put("exp", o.expiresRound)
                    put("bcid", o.buyerClubId)
                    put("bln", o.buyerLeagueName)
                    put("dt", o.dealType.name)
                    put("ins", o.installments)
                    put("so", o.sellOnPct)
                    put("lws", o.loanWageSplitPct)
                    put("lbo", o.loanBuyOption.name)
                    put("lbf", o.loanBuyFee)
                    put("epn", o.exchangePlayerName)
                    put("epr", o.exchangePlayerRating)
                    put("rc", o.roundCount)
                    put("feem", o.offeredFeeMillions)
                    put("dur", o.durationMatches)
                    put("mpt", o.minPlayingTimePct)
                })
            }
        })
        put("tr_hist", JSONArray().apply {
            s.transferHistory.forEach { tr ->
                put(JSONObject().apply {
                    put("pn", tr.playerName)
                    put("from", tr.fromClub)
                    put("to", tr.toClub)
                    put("fee", tr.fee)
                    put("w", tr.wage.toDouble())
                    put("y", tr.years)
                    put("in", tr.isIncoming)
                    put("s", tr.season)
                    put("rd", tr.round)
                    put("dt", tr.dealType.name)
                    put("cl", tr.clausesSummary)
                    put("ai", tr.isAiTransfer)
                    put("ex", tr.exchangeNote)
                })
            }
        })

        s.competitions?.let { put("comps", encodeCompetitions(it)) }
        s.clubMgmt?.let { put("club_mgmt", encodeClubMgmt(it)) }

        put("world_clubs", JSONArray().apply {
            s.worldClubs.forEach { wc ->
                put(JSONObject().apply {
                    put("id", wc.id)
                    put("n", wc.name)
                    put("slug", wc.leagueSlug)
                    put("ln", wc.leagueName)
                    put("co", wc.country)
                    put("rep", wc.reputation)
                    put("fin", wc.financialPower)
                    put("cont", wc.playsContinental)
                    put("ch", wc.colorHex)
                    put("lu", wc.logoUrl)
                    put("rf", wc.isRealFetched)
                    put("pl", JSONArray().apply { wc.players.forEach { put(encodePlayer(it)) } })
                })
            }
        })
        put("scout_know", JSONObject().apply {
            s.scoutKnowledge.forEach { (k, v) -> put(k, v) }
        })
        put("scout_assign", JSONArray().apply {
            s.scoutingAssignments.forEach { a ->
                put(JSONObject().apply {
                    put("pid", a.playerId)
                    put("pn", a.playerName)
                    put("cn", a.clubName)
                    put("ln", a.leagueName)
                    put("pr", a.progressPct)
                    put("dr", a.daysRemaining)
                    put("acc", a.estimatedAccuracy)
                    put("c", a.costPaid)
                })
            }
        })
        put("tr_inst", JSONArray().apply {
            s.activeInstallments.forEach { ins ->
                put(JSONObject().apply {
                    put("id", ins.id)
                    put("pn", ins.playerName)
                    put("cc", ins.counterpartyClub)
                    put("amt", ins.amountPerSeason)
                    put("rem", ins.remainingSeasons)
                    put("pay", ins.isPayable)
                })
            }
        })
        put("tr_clauses", JSONArray().apply {
            s.activeClauses.forEach { cl ->
                put(JSONObject().apply {
                    put("id", cl.id)
                    put("pid", cl.playerId)
                    put("pn", cl.playerName)
                    put("cc", cl.counterpartyClub)
                    put("so", cl.sellOnPct)
                    put("bb", cl.buyBackFee)
                    put("ao", cl.addOnAmount)
                    put("aop", cl.addOnPaid)
                    put("sc", cl.isSellingClubClause)
                })
            }
        })
        put("in_loans", JSONArray().apply {
            s.inboundLoans.forEach { ln ->
                put(JSONObject().apply {
                    put("pl", encodePlayer(ln.player))
                    put("pcid", ln.parentClubId)
                    put("pcn", ln.parentClubName)
                    put("rem", ln.matchesRemaining)
                    put("tot", ln.totalMatches)
                    put("ws", ln.wageSplitPct)
                    put("bo", ln.buyOption.name)
                    put("bf", ln.buyFee)
                    put("mm", ln.minMinutesPct)
                    put("ar", ln.allowRecall)
                    put("mp", ln.minutesPlayedOnLoan)
                })
            }
        })
        put("tr_lock", JSONObject().apply {
            s.lockedOutPlayerDays.forEach { (k, v) -> put(k, v) }
        })
        put("pending_tr", JSONArray().apply {
            s.pendingTransfers.forEach { pt ->
                put(JSONObject().apply {
                    put("id", pt.id)
                    put("pl", encodePlayer(pt.player))
                    put("fid", pt.fromClubId)
                    put("fn", pt.fromClubName)
                    put("tn", pt.toClubName)
                    put("aw", pt.arrivesOnWindow)
                    put("dt", pt.terms.dealType.name)
                    put("uf", pt.terms.upfrontFee)
                    put("ins", pt.terms.installmentsTotal)
                    put("is", pt.terms.installmentSeasons)
                    put("ao", pt.terms.addOnAmount)
                    put("so", pt.terms.sellOnPct)
                    put("bb", pt.terms.buyBackClause)
                    put("lf", pt.terms.loanFee)
                    put("lws", pt.terms.loanWageSplitPct)
                    put("lbo", pt.terms.loanBuyOption.name)
                    put("lbf", pt.terms.loanBuyFee)
                    put("cw", pt.contract.wage.toDouble())
                    put("cy", pt.contract.years)
                    put("csb", pt.contract.signingBonus.toDouble())
                    put("caf", pt.contract.agentFee.toDouble())
                    put("csr", pt.contract.squadRole.name)
                    put("crc", pt.contract.releaseClause)
                })
            }
        })

        put("fc", encodeTactics(s.tactics))
        put("form", JSONArray(s.recentForm))
        put("news", JSONArray(s.news))
        put("inbox", JSONArray().apply {
            s.inbox.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("sender", m.sender)
                    put("title", m.title)
                    put("body", m.body)
                    put("cat", m.category.name)
                    put("day", m.day)
                    put("season", m.season)
                    put("read", m.isRead)
                    put("urgent", m.isUrgent)
                    put("req", m.requiresAction)
                    put("res", m.resolvedLabel)
                    put("tp", m.targetPlayerName)
                    put("acts", JSONArray().apply {
                        m.actions.forEach { a ->
                            put(JSONObject().apply {
                                put("id", a.id)
                                put("lbl", a.label)
                                put("pri", a.isPrimary)
                            })
                        }
                    })
                })
            }
        })

        put("presets", JSONObject().apply {
            s.presets.forEach { (k, v) ->
                put(k, JSONObject().apply {
                    put("formation", v.formationIndex)
                    put("fc", encodeTactics(v.tactics))
                })
            }
        })

        put("teams", JSONArray().apply {
            s.teams.forEach { t -> put(encodeTeam(t)) }
        })

        put("history", JSONArray().apply {
            s.history.forEach { h ->
                put(JSONObject().apply {
                    put("s", h.season)
                    put("club", h.club)
                    put("pos", h.position)
                    put("champ", h.champion)
                    put("top", h.topScorer)
                })
            }
        })

        put("x", JSONObject().apply {
            put("wins", s.stats.wins)
            put("clean", s.stats.cleanSheets)
            put("goals", s.stats.goals)
            put("streak", s.stats.streak)
            put("best", s.stats.bestStreak)
            put("xp", s.stats.xp)
            put("log", JSONArray(s.stats.log))
        })
        // Realistic Economy, FFP, Debts, Prizes, Agents & Deal Reactions
        put("club_rep", s.clubReputation)
        put("ffp_st", s.ffpStatus.name)
        put("ffp_warn", s.ffpWarnings)
        put("ffp_emb", s.ffpEmbargoRoundsLeft)
        put("ffp_pts", s.ffpPointsDeducted)
        put("ffp_note", s.ffpLastNote)
        put("dl_alert_r", s.lastDeadlineDayAlertRound)
        put("p_ver", s.pricingVersion)
        put("tr_bud", s.transferBudgetMillions)
        put("wg_bud", s.wageBudgetMillions)
        put("saved_filters", JSONArray().apply {
            s.savedMarketFilters.take(15).forEach { sf ->
                val f = sf.filters
                put(JSONObject().apply {
                    put("id", sf.id)
                    put("n", sf.name)
                    put("sc", f.scope.name)
                    put("lg", f.leagueFilter)
                    put("cl", f.clubFilter)
                    put("gr", f.groupFilter)
                    put("pos", f.positionFilter)
                    put("nat", f.nationalityFilter)
                    put("af", f.ageFilter.name)
                    put("mina", f.minAge)
                    put("maxa", f.maxAge)
                    put("minv", f.minValueMillions)
                    put("maxv", f.maxValueMillions)
                    put("maxw", f.maxWageMillions)
                    put("minr", f.minRating)
                    put("minp", f.minPotential)
                    put("con", f.contractExpiryMaxYears)
                    put("ft", f.preferredFootFilter)
                    put("minh", f.minHeightCm)
                    put("maxh", f.maxHeightCm)
                    put("st", f.statusFilter.name)
                    put("ak", f.attrKey)
                    put("av", f.minAttrValue)
                    put("imc", f.includeMyClub)
                    put("sb", f.sortBy.name)
                    put("sa", f.sortAsc)
                })
            }
        })
        put("econ_tot", JSONObject().apply {
            val e = s.financeTotals
            put("ti", e.ticketIncome.toDouble())
            put("tv", e.tvIncome.toDouble())
            put("sp", e.sponsorIncome.toDouble())
            put("pz", e.prizeIncome.toDouble())
            put("sl", e.transferSales.toDouble())
            put("wg", e.wageExpense.toDouble())
            put("sf", e.staffExpense.toDouble())
            put("fc", e.facilityExpense.toDouble())
            put("db", e.debtExpense.toDouble())
            put("ts", e.transferSpend.toDouble())
            put("ff", e.ffpFines.toDouble())
        })
        put("debts", JSONArray().apply {
            s.debts.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("ln", d.lenderName)
                    put("pr", d.principalRemaining.toDouble())
                    put("ip", d.annualInterestPct)
                    put("ps", d.paymentPerSeason.toDouble())
                    put("rs", d.remainingSeasons)
                    put("pu", d.purpose)
                })
            }
        })
        put("pz_sched", JSONArray().apply {
            s.prizeSchedule.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("co", p.competition)
                    put("de", p.description)
                    put("am", p.amount)
                    put("dr", p.dueRound)
                    put("pd", p.paid)
                })
            }
        })
        put("fin_ledg", JSONArray().apply {
            s.financeLedger.take(60).forEach { l ->
                put(JSONObject().apply {
                    put("s", l.season)
                    put("r", l.round)
                    put("c", l.category.name)
                    put("lb", l.label)
                    put("am", l.amount.toDouble())
                })
            }
        })
        put("agent_rel", JSONObject().apply {
            s.agentRelationships.forEach { (k, v) ->
                put(k, JSONObject().apply {
                    put("ts", v.trustScore)
                    put("dd", v.dealsDone)
                    put("wa", v.walkAways)
                    put("lo", v.lastOutcome)
                })
            }
        })
        put("deal_rx", JSONArray().apply {
            s.dealReactions.take(24).forEach { rx ->
                put(JSONObject().apply {
                    put("id", rx.id)
                    put("s", rx.season)
                    put("r", rx.round)
                    put("pn", rx.playerName)
                    put("hl", rx.headline)
                    put("bg", rx.boardGrade)
                    put("bd", rx.boardDelta)
                    put("bc", rx.boardComment)
                    put("fg", rx.fanGrade)
                    put("fd", rx.fanDelta)
                    put("fc", rx.fanComment)
                })
            }
        })
        s.lastRelegationSummary?.let { rel ->
            put("rel_sum", JSONObject().apply {
                put("pa", rel.playersAffected)
                put("ws", rel.wageSavedPerMatch.toDouble())
                put("rc", rel.revenueCutPct)
                put("sm", rel.summary)
            })
        }
        s.livingWorld?.let { lw ->
            put("living_world", JSONObject().apply {
                put("mgrs", JSONArray().apply {
                    lw.managers.forEach { m ->
                        put(JSONObject().apply {
                            put("cid", m.clubId)
                            put("cn", m.clubName)
                            put("n", m.name)
                            put("nat", m.nationality)
                            put("st", m.style.name)
                            put("rep", m.reputation)
                            put("pr", m.pressure)
                            put("as", m.appointedSeason)
                            put("tr", m.trophies)
                            put("sb", m.sackedBefore)
                        })
                    }
                })
                put("sts", JSONArray().apply {
                    lw.clubStatuses.forEach { st ->
                        put(JSONObject().apply {
                            put("cid", st.clubId)
                            put("cn", st.clubName)
                            put("mom", st.momentum.name)
                            put("ts", st.trendScore)
                            put("own", st.ownerType)
                            put("tc", st.takeoverCount)
                            put("le", st.lastEvent)
                        })
                    }
                })
                put("recs", JSONArray().apply {
                    lw.records.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id)
                            put("cat", r.category)
                            put("t", r.title)
                            put("hn", r.holderName)
                            put("cn", r.clubName)
                            put("vt", r.valueText)
                            put("nv", r.numericValue.toDouble())
                            put("s", r.season)
                            put("br", r.isBrokenInSave)
                        })
                    }
                })
                put("evs", JSONArray().apply {
                    lw.events.forEach { ev ->
                        put(JSONObject().apply {
                            put("id", ev.id)
                            put("s", ev.season)
                            put("r", ev.round)
                            put("k", ev.kind)
                            put("hl", ev.headline)
                            put("d", ev.detail)
                        })
                    }
                })
            })
        }
        s.dressingRoom?.let { dr ->
            put("dressing_room", JSONObject().apply {
                put("vc", dr.viceCaptainName)
                put("atm", dr.atmosphere)
                put("coh", dr.cohesion)
                put("sup", dr.managerSupport)
                put("lmr", dr.lastMeetingRound)
                put("ldr", JSONArray().apply {
                    dr.leaders.forEach { l ->
                        put(JSONObject().apply {
                            put("pid", l.playerId)
                            put("pn", l.playerName)
                            put("pos", l.posCode)
                            put("rat", l.rating)
                            put("age", l.age)
                            put("tr", l.tier.name)
                            put("inf", l.influence)
                            put("trt", l.trait)
                            put("loy", l.loyalty)
                            put("hap", l.happiness)
                        })
                    }
                })
                put("frd", JSONArray().apply {
                    dr.friendships.forEach { f ->
                        put(JSONObject().apply {
                            put("aid", f.playerAId)
                            put("an", f.playerAName)
                            put("bid", f.playerBId)
                            put("bn", f.playerBName)
                            put("s", f.strength)
                            put("r", f.reason)
                        })
                    }
                })
                put("clq", JSONArray().apply {
                    dr.cliques.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("n", c.name)
                            put("d", c.description)
                            put("mids", JSONArray(c.memberIds))
                            put("mns", JSONArray(c.memberNames))
                            put("m", c.mood)
                            put("inf", c.influence)
                        })
                    }
                })
                put("mnt", JSONArray().apply {
                    dr.mentoringGroups.forEach { g ->
                        put(JSONObject().apply {
                            put("id", g.id)
                            put("mid", g.mentorId)
                            put("mn", g.mentorName)
                            put("eids", JSONArray(g.menteeIds))
                            put("ens", JSONArray(g.menteeNames))
                            put("f", g.focus)
                            put("p", g.progress)
                            put("sc", g.sessionsCompleted)
                            put("lb", g.lastBenefit)
                        })
                    }
                })
                put("prm", JSONArray().apply {
                    dr.promises.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("pid", p.playerId)
                            put("pn", p.playerName)
                            put("k", p.kind.name)
                            put("t", p.title)
                            put("tr", p.targetRound)
                            put("st", p.status.name)
                            put("sev", p.severity)
                            put("pct", p.progressPct)
                            put("n", p.note)
                        })
                    }
                })
                put("unr", JSONArray().apply {
                    dr.unrestIssues.forEach { u ->
                        put(JSONObject().apply {
                            put("id", u.id)
                            put("lid", u.leaderPlayerId)
                            put("ln", u.leaderPlayerName)
                            put("t", u.title)
                            put("r", u.reason)
                            put("sev", u.severity)
                            put("sids", JSONArray(u.supporterIds))
                            put("ra", u.roundsActive)
                            put("res", u.resolved)
                        })
                    }
                })
                put("evs", JSONArray(dr.recentEvents))
            })
        }
        s.medicalCentre?.let { mc ->
            put("medical_centre", JSONObject().apply {
                put("rel", mc.relapsesCount)
                put("rush", mc.rushedCount)
                put("prev", mc.injuriesPrevented)
                put("inj", JSONArray().apply {
                    mc.activeInjuries.forEach { inj ->
                        put(JSONObject().apply {
                            put("pid", inj.playerId)
                            put("pn", inj.playerName)
                            put("pos", inj.posCode)
                            put("in", inj.injuryName)
                            put("sev", inj.severity)
                            put("mt", inj.matchesTotal)
                            put("mr", inj.matchesRemaining)
                            put("rp", inj.rehabPlan.name)
                            put("rr", inj.relapseRiskPct)
                            put("rb", inj.rushedBack)
                            put("sr", inj.startedRound)
                            put("cp", inj.costPaid)
                            put("emn", inj.estimatedMinMatches)
                            put("emx", inj.estimatedMaxMatches)
                            put("unc", inj.uncertaintyNote)
                            put("cau", inj.causeLabel)
                        })
                    }
                })
                put("hp", JSONArray().apply {
                    mc.healthProfiles.forEach { hp ->
                        put(JSONObject().apply {
                            put("pid", hp.playerId)
                            put("pn", hp.playerName)
                            put("pos", hp.posCode)
                            put("fit", hp.fitness)
                            put("fat", hp.fatigueLoad)
                            put("ir", hp.injuryRiskPct)
                            put("cc", hp.chronicCount)
                            put("inj", hp.isInjured)
                            put("mo", hp.matchesOut)
                            put("rwm", hp.rushedWatchMatches)
                            put("rrp", hp.rushedRelapsePct)
                        })
                    }
                })
                put("hist", JSONArray(mc.medicalHistory))
            })
        }
        s.squadDev?.let { sd ->
            put("squad_dev", JSONObject().apply {
                put("plan", JSONArray(sd.weeklyPlan.map { it.name }))
                put("fam", sd.tacticalFamiliarity.toDouble())
                put("note", sd.lastTrainingNote)
                put("load", sd.lastWeeklyLoadScore)
                put("ifoc", JSONObject().apply {
                    sd.individualFocuses.forEach { (pid, foc) -> put(pid, foc.name) }
                })
                put("pt", JSONArray().apply {
                    sd.positionTraining.values.forEach { item ->
                        put(JSONObject().apply {
                            put("pid", item.playerId)
                            put("pos", item.targetPosCode)
                            put("pr", item.progress)
                        })
                    }
                })
                put("ym", JSONArray().apply {
                    sd.youthMatches.take(16).forEach { ym ->
                        put(JSONObject().apply {
                            put("r", ym.round)
                            put("opp", ym.opponentName)
                            put("mg", ym.myGoals)
                            put("og", ym.oppGoals)
                            put("ts", ym.topScorer)
                            put("sum", ym.summary)
                        })
                    }
                })
            })
        }
        s.careerBoard?.let { cb ->
            put("career_board", JSONObject().apply {
                put("rep", cb.managerReputation)
                put("lic", cb.licence.name)
                put("bw", cb.boardWarnings)
                put("mbw", cb.maxBoardWarnings)
                put("fe", cb.fanExpectationLabel)
                put("mt", cb.merchandiseTotal.toDouble())
                put("yc", cb.youthCostTotal.toDouble())
                put("tc", cb.travelCostTotal.toDouble())
                put("nj", cb.activeNationalJob)
                put("lmr", cb.lastMonthReportRound)
                put("pen", JSONArray(cb.penalizedObjectiveIds.toList()))
                put("ch", JSONArray(cb.careerClubsHistory))
                put("upg", JSONArray().apply {
                    cb.activeUpgrades.forEach { u ->
                        put(JSONObject().apply {
                            put("fk", u.facilityKey)
                            put("lb", u.label)
                            put("tl", u.targetLevel)
                            put("rt", u.roundsTotal)
                            put("rr", u.roundsRemaining)
                            put("cp", u.costPaid)
                        })
                    }
                })
                put("mrep", JSONArray().apply {
                    cb.monthlyReports.take(12).forEach { r ->
                        put(JSONObject().apply {
                            put("mi", r.monthIndex)
                            put("s", r.season)
                            put("inc", r.income.toDouble())
                            put("exp", r.expenses.toDouble())
                            put("net", r.net.toDouble())
                            put("m", r.merchandiseIncome.toDouble())
                            put("y", r.youthCost.toDouble())
                            put("t", r.travelCost.toDouble())
                            put("ffp", r.ffpStatus)
                            put("sum", r.summary)
                        })
                    }
                })
                put("tr", JSONArray().apply {
                    cb.trophies.take(30).forEach { t ->
                        put(JSONObject().apply {
                            put("tt", t.title)
                            put("s", t.season)
                            put("cn", t.clubName)
                            put("d", t.detail)
                        })
                    }
                })
            })
        }
        s.statsAwards?.let { sa ->
            put("stats_awards", JSONObject().apply {
                put("lmar", sa.lastMonthAwardRound)
                put("atg", sa.allTimeCareerGoals)
                put("ata", sa.allTimeCareerAssists)
                put("atm", sa.allTimeCareerMatches)
                put("ps", JSONArray().apply {
                    sa.playerStats.take(150).forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.playerId)
                            put("n", p.playerName)
                            put("c", p.clubName)
                            put("pos", p.posCode)
                            put("im", p.isMine)
                            put("cmp", p.competition)
                            put("age", p.age)
                            put("ap", p.appearances)
                            put("min", p.minutes)
                            put("g", p.goals)
                            put("a", p.assists)
                            put("ch", p.chancesCreated)
                            put("cs", p.cleanSheets)
                            put("sv", p.saves)
                            put("yc", p.yellowCards)
                            put("rc", p.redCards)
                            put("rs", p.ratingSum.toDouble())
                            put("rcnt", p.ratingCount)
                        })
                    }
                })
                put("ma", JSONArray().apply {
                    sa.monthlyAwards.take(40).forEach { m ->
                        put(JSONObject().apply {
                            put("mi", m.monthIndex)
                            put("s", m.season)
                            put("ln", m.leagueName)
                            put("at", m.awardTitle)
                            put("wn", m.winnerName)
                            put("cn", m.clubName)
                            put("d", m.detail)
                        })
                    }
                })
                put("la", JSONArray().apply {
                    sa.seasonLeagueAwards.forEach { a ->
                        put(JSONObject().apply {
                            put("t", a.title); put("w", a.winnerName); put("d", a.detail)
                        })
                    }
                })
                put("ca", JSONArray().apply {
                    sa.continentalAwards.forEach { a ->
                        put(JSONObject().apply {
                            put("t", a.title); put("w", a.winnerName); put("d", a.detail)
                        })
                    }
                })
                put("tots", JSONArray().apply {
                    sa.teamOfTheSeason.forEach { t ->
                        put(JSONObject().apply {
                            put("pos", t.posCode); put("n", t.playerName); put("c", t.clubName)
                            put("r", t.avgRating.toDouble()); put("sl", t.statLine)
                        })
                    }
                })
                fun encodeWorld(list: List<WorldAwardCeremonyResult>) = JSONArray().apply {
                    list.forEach { w ->
                        put(JSONObject().apply {
                            put("s", w.season); put("cat", w.category.name)
                            put("wn", w.winnerName); put("cn", w.clubName)
                            put("ws", w.winnerScore.toDouble()); put("nt", w.note)
                            put("sl", JSONArray().apply {
                                w.shortlist.forEach { nm ->
                                    put(JSONObject().apply {
                                        put("n", nm.name); put("c", nm.clubName)
                                        put("sc", nm.score.toDouble()); put("vp", nm.votesPct); put("r", nm.reason)
                                    })
                                }
                            })
                        })
                    }
                }
                put("wc", encodeWorld(sa.worldCeremonyResults))
                put("wh", encodeWorld(sa.worldAwardsHistory.take(56)))
                put("hof", JSONArray().apply {
                    sa.hallOfFame.take(30).forEach { h ->
                        put(JSONObject().apply {
                            put("id", h.id); put("cat", h.category); put("n", h.name)
                            put("c", h.clubName); put("ach", h.achievement)
                            put("sc", h.score.toDouble()); put("s", h.season)
                        })
                    }
                })
            })
        }
        if (s.squadAuditReports.isNotEmpty()) {
            put("squad_audit_reports", JSONArray().apply {
                s.squadAuditReports.take(30).forEach { r ->
                    put(JSONObject().apply {
                        put("slug", r.leagueSlug)
                        put("ln", r.leagueName)
                        put("reg", r.region)
                        put("cc", r.clubCount)
                        put("pb", r.playersBefore)
                        put("pa", r.playersAfter)
                        put("add", r.addedCount)
                        put("rem", r.removedCount)
                        put("la", r.loansActiveCount)
                        put("lr", r.loansReturnedCount)
                        put("dr", r.duplicatesResolvedCount)
                        put("sf", r.shirtConflictsFixed)
                        put("ry", r.reserveYouthCount)
                        put("fi", r.foreignLimitIssues)
                        put("si", r.squadLimitIssues)
                        put("src", r.sourceLabel)
                        put("dt", r.dateChecked)
                        put("lv", r.isLiveVerified)
                        put("unv", JSONArray(r.unverifiedItems))
                    })
                }
            })
        }
        s.seasonCalendar?.let { cal ->
            put("season_cal", JSONObject().apply {
                put("s", cal.season)
                put("d", cal.currentDayOfSeason)
                put("sr", cal.lastStopReason)
                put("ms", JSONArray().apply {
                    cal.matches.forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id); put("d", m.dayOfSeason); put("dl", m.dateLabel)
                            put("tp", m.type.name); put("tt", m.title); put("op", m.opponent)
                            put("ih", m.isHome); put("cn", m.competitionName); put("rn", m.roundNumber)
                            put("pl", m.played); put("pp", m.postponed); put("rd", m.restDaysSincePrevMatch)
                        })
                    }
                })
            })
        }
        put("delegation", JSONObject().apply {
            put("fr", s.delegation.friendliesToAssistant)
            put("yc", s.delegation.youthContractsToAssistant)
            put("tr", s.delegation.trainingToAssistant)
            put("pr", s.delegation.pressToAssistant)
            put("lr", s.delegation.lastAssistantReport)
            put("ac", s.delegation.actionsHandledCount)
        })
        if (s.oppositionInstructions.isNotEmpty()) {
            put("opp_instr", JSONArray().apply {
                s.oppositionInstructions.forEach { oi ->
                    put(JSONObject().apply {
                        put("nm", oi.targetPlayerName)
                        put("pc", oi.targetPosCode)
                        put("cb", oi.targetClubName)
                        put("tm", oi.tightMarking)
                        put("hp", oi.hardPressing)
                        put("wf", oi.showWeakFoot)
                    })
                }
            })
        }
        if (s.matchPlans.isNotEmpty()) {
            put("match_plans", JSONArray().apply {
                s.matchPlans.forEach { mp ->
                    put(JSONObject().apply {
                        put("id", mp.id)
                        put("tr", mp.trigger.name)
                        put("en", mp.enabled)
                        put("mm", mp.minMinute)
                        put("gd", mp.minGoalDiff)
                        put("mn", mp.targetMentality)
                        put("ps", mp.targetPressing)
                        put("tp", mp.targetTempo)
                        put("tw", mp.enableTimeWasting)
                        put("fm", mp.targetFormationIndex)
                    })
                }
            })
        }
        s.clubVision?.let { v ->
            put("club_vision", JSONObject().apply {
                put("pn", v.philosophyName)
                put("ps", v.philosophySummary)
                put("fg", v.fiveYearGoal)
                put("oa", v.overallAlignmentPct)
                put("bp", v.boardPatienceBonus)
                put("lr", v.lastEvaluatedRound)
                put("bf", v.boardFeedback)
                put("pr", v.philosophyRequestSeason)
                put("pl", JSONArray().apply {
                    v.pillars.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id); put("tp", p.type.name); put("tt", p.title)
                            put("ds", p.description); put("im", p.importancePct)
                            put("tl", p.targetLabel); put("cl", p.currentLabel)
                            put("pg", p.progressPct); put("ot", p.isOnTrack)
                        })
                    }
                })
            })
        }
        s.staffMeetings?.let { m ->
            put("staff_meetings", JSONObject().apply {
                put("mn", m.meetingNumber)
                put("lr", m.lastMeetingRound)
                put("ld", m.lastMeetingDay)
                put("sn", m.summaryNote)
                put("rc", JSONArray().apply {
                    m.recommendations.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id); put("sr", r.staffRole); put("sn", r.staffName)
                            put("tt", r.title); put("rs", r.reason); put("il", r.impactLabel)
                            put("ac", r.action.name); put("pid", r.targetPlayerId); put("pn", r.targetPlayerName)
                            put("rv", r.resolved); put("ap", r.accepted); put("rn", r.resolutionNote)
                        })
                    }
                })
                put("hi", JSONArray().apply {
                    m.history.forEach { h ->
                        put(JSONObject().apply {
                            put("r", h.round); put("s", h.season); put("t", h.title)
                            put("sr", h.staffRole); put("a", h.accepted); put("o", h.outcomeNote)
                        })
                    }
                })
            })
        }
        if (s.workPermits.isNotEmpty()) {
            put("work_permits", JSONObject().apply {
                s.workPermits.forEach { (pid, st) -> put(pid, st.name) }
            })
        }
        put("holiday_cfg", JSONObject().apply {
            val c = s.holidayConfig
            put("pr", c.preset.name); put("dd", c.durationDays)
            put("sm", c.stopOnMatchDay); put("st", c.stopOnTransferOffer)
            put("su", c.stopOnUrgentInbox); put("si", c.stopOnKeyInjury)
            put("se", c.stopOnExpiringContract); put("sr", c.stopOnRegistrationIssue)
            put("ss", c.stopOnStaffMeeting)
        })
        s.lastHolidayReport?.let { rep ->
            put("holiday_rep", JSONObject().apply {
                put("sd", rep.startDay); put("ed", rep.endDay); put("ds", rep.daysSkipped)
                put("mp", rep.matchesPlayed); put("w", rep.wins); put("d", rep.draws); put("l", rep.losses)
                put("md", rep.moneyDelta); put("mr", rep.moraleDelta); put("sr", rep.stopReason)
                put("ev", JSONArray(rep.events))
            })
        }
    }

    private fun encodeTactics(t: TacticsConfig): JSONObject = JSONObject().apply {
        put("m", t.mentality)
        put("def", t.defStyle)
        put("build", t.buildUp)
        put("chance", t.chanceCreate)
        put("width", t.defWidth)
        put("depth", t.defDepth)
        put("awidth", t.attWidth)
        put("box", t.boxPlayers)
        put("corners", t.corners)
        put("free", t.freeKicks)
        put("pen_taker", t.penaltyTakerName)
        put("fk_taker", t.freeKickTakerName)
        put("cor_taker", t.cornerTakerName)
        put("cor_r", t.cornerRoutine)
        put("fk_r", t.freeKickRoutine)
        put("roles", JSONObject().apply {
            t.slotRoles.forEach { (slot, role) -> put(slot.toString(), role) }
        })
        put("duties", JSONObject().apply {
            t.slotDuties.forEach { (slot, duty) -> put(slot.toString(), duty) }
        })
    }

    private fun encodeTeam(t: Team): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("club", t.club)
        put("color", t.colorHex)
        put("logo", t.logoUrl)
        put("pts", t.points)
        put("played", t.played)
        put("w", t.wins)
        put("d", t.draws)
        put("l", t.losses)
        put("gf", t.goalsFor)
        put("ga", t.goalsAgainst)
        put("rep", t.reputation)
        put("bud", t.budgetMillions.toDouble())
        put("dbt", t.debtMillions.toDouble())
        put("players", JSONArray().apply {
            t.players.forEach { p -> put(encodePlayer(p)) }
        })
    }

    private fun encodePlayer(p: Player): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("n", p.name)
        put("p", p.group)
        put("pos", p.posCode)
        put("r", p.rating)
        put("age", p.age)
        put("fit", p.fitness)
        put("out", p.outMatches)
        put("why", p.outReason)
        put("g", p.goals)
        put("yc", p.yellowCards)
        put("con", p.contractYears)
        put("form", p.form.toDouble())
        put("sat", p.satOutCount)
        put("num", p.shirtNumber)
        put("foot", p.preferredFoot)
        put("h", p.heightCm)
        put("w", p.weightKg)
        put("trait", p.trait)
        put("nat", p.nationality)
        put("born", p.birthDate)
        put("img", p.photoUrl)
        put("v", p.marketValueMillions)
        put("pot", p.potential)
        put("fav", p.isFavorite)
        put("min", p.minutesPlayed)
        put("txp", p.trainingXp)
        put("ds", p.dataSource.name)
        put("irp", p.isRealPlayer)
        put("awg", p.annualWage.toDouble())
        put("rcl", p.releaseClause)
        put("tlst", p.isTransferListed)
        put("unh", p.isUnhappy)
        put("hap", p.happiness)
        put("srole", p.squadRole.name)
        put("pcid", p.parentClubId)
        put("pcn", p.parentClubName)
        put("lin", p.isLoanedIn)
        put("prm", p.promisedLabel)
        put("rep", p.reputation)
        put("aml", p.adaptationMatchesLeft)
        put("amt", p.adaptationTotal)
        put("amo", p.adaptationOrigin)
        put("rwd", p.relegationWageDropPct)
        put("ap", p.askingPriceMillions)
        put("ll", p.isLoanListed)
        put("ld", p.loanDurationMatches)
        put("lws", p.loanWageSplitPct)
        put("lbo", p.loanBuyOption.name)
        put("lbf", p.loanBuyFeeMillions)
        put("lmp", p.loanMinPlayingTimePct)
        put("wtl", p.wantsToLeave)
        put("chist", JSONArray().apply {
            p.careerHistory.take(12).forEach { ce ->
                put(JSONObject().apply {
                    put("s", ce.season)
                    put("c", ce.clubName)
                    put("l", ce.leagueName)
                    put("a", ce.appearances)
                    put("g", ce.goals)
                    put("r", ce.avgRating.toDouble())
                    put("n", ce.note)
                })
            }
        })
        put("att", JSONObject().apply {
            p.attributes.forEach { (k, v) -> put(k, v) }
        })
        put("spos", JSONArray(p.secondaryPosCodes))
        put("pfam", JSONObject().apply {
            p.positionFamiliarityMap.forEach { (k, v) -> put(k, v) }
        })
        put("pver", p.positionVerifiedByUser)
        put("pnote", p.positionReportNote)
        put("cond", p.condition)
        put("afat", p.accumulatedFatigue)
        put("mshp", p.matchSharpness)
        put("tint", p.trainingIntensity)
        put("rdl", p.personalRestDaysLeft)
    }

    private fun decodePlayer(pj: JSONObject, pIdx: Int): Player {
        val attMap = LinkedHashMap<String, Int>()
        pj.optJSONObject("att")?.let { attObj ->
            val keys = attObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                attMap[k] = attObj.optInt(k, 65)
            }
        }
        val rawPlayer = Player(
            id = pj.getString("id"),
            name = pj.getString("n"),
            group = pj.getString("p"),
            posCode = pj.optString("pos", "CM"),
            rating = pj.getInt("r"),
            age = pj.getInt("age"),
            fitness = pj.optInt("fit", 100),
            outMatches = pj.optInt("out", 0),
            outReason = pj.optString("why", ""),
            goals = pj.optInt("g", 0),
            yellowCards = pj.optInt("yc", 0),
            contractYears = pj.optInt("con", 2),
            form = pj.optDouble("form", 6.5).toFloat(),
            satOutCount = pj.optInt("sat", 0),
            shirtNumber = pj.optInt("num", pIdx + 1),
            preferredFoot = pj.optString("foot", "يمين"),
            heightCm = pj.optInt("h", 178),
            weightKg = pj.optInt("w", 72),
            trait = pj.optString("trait", ""),
            nationality = pj.optString("nat", "مصر"),
            birthDate = pj.optString("born", ""),
            photoUrl = pj.optString("img", ""),
            marketValueMillions = pj.optDouble("v", 0.0),
            potential = pj.optInt("pot", 0),
            isFavorite = pj.optBoolean("fav", false),
            attributes = attMap,
            minutesPlayed = pj.optInt("min", 0),
            trainingXp = pj.optInt("txp", 0),
            dataSource = runCatching { DataSourceTag.valueOf(pj.optString("ds", DataSourceTag.ESTIMATED.name)) }.getOrDefault(DataSourceTag.ESTIMATED),
            isRealPlayer = pj.optBoolean("irp", false),
            annualWage = pj.optDouble("awg", 0.0).toFloat(),
            releaseClause = pj.optInt("rcl", 0),
            isTransferListed = pj.optBoolean("tlst", false),
            isUnhappy = pj.optBoolean("unh", false),
            happiness = pj.optInt("hap", 72),
            squadRole = runCatching { SquadRole.valueOf(pj.optString("srole", SquadRole.ROTATION.name)) }.getOrDefault(SquadRole.ROTATION),
            parentClubId = pj.optString("pcid", ""),
            parentClubName = pj.optString("pcn", ""),
            isLoanedIn = pj.optBoolean("lin", false),
            promisedLabel = pj.optString("prm", ""),
            reputation = pj.optInt("rep", 0),
            adaptationMatchesLeft = pj.optInt("aml", 0),
            adaptationTotal = pj.optInt("amt", 0),
            adaptationOrigin = pj.optString("amo", ""),
            relegationWageDropPct = pj.optInt("rwd", 0),
            askingPriceMillions = pj.optDouble("ap", 0.0),
            isLoanListed = pj.optBoolean("ll", false),
            loanDurationMatches = pj.optInt("ld", 14),
            loanWageSplitPct = pj.optInt("lws", 50),
            loanBuyOption = runCatching { LoanBuyOption.valueOf(pj.optString("lbo", LoanBuyOption.NONE.name)) }.getOrDefault(LoanBuyOption.NONE),
            loanBuyFeeMillions = pj.optDouble("lbf", 0.0),
            loanMinPlayingTimePct = pj.optInt("lmp", 50),
            wantsToLeave = pj.optBoolean("wtl", false),
            careerHistory = buildList {
                pj.optJSONArray("chist")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val ce = arr.optJSONObject(i) ?: continue
                        add(PlayerCareerEntry(
                            season = ce.optInt("s", 1),
                            clubName = ce.optString("c"),
                            leagueName = ce.optString("l"),
                            appearances = ce.optInt("a", 0),
                            goals = ce.optInt("g", 0),
                            avgRating = ce.optDouble("r", 6.5).toFloat(),
                            note = ce.optString("n"),
                        ))
                    }
                }
            },
            secondaryPosCodes = pj.optJSONArray("spos").toStringList(),
            positionFamiliarityMap = buildMap {
                pj.optJSONObject("pfam")?.let { obj ->
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, obj.optInt(k, 0).coerceIn(0, 100))
                    }
                }
            },
            positionVerifiedByUser = pj.optBoolean("pver", false),
            positionReportNote = pj.optString("pnote", ""),
            condition = pj.optInt("cond", pj.optInt("fit", 100)),
            accumulatedFatigue = pj.optInt("afat", 0),
            matchSharpness = pj.optInt("mshp", 78),
            trainingIntensity = pj.optInt("tint", 2),
            personalRestDaysLeft = pj.optInt("rdl", 0),
        )
        return PositionSystemEngine.migratePlayerPositions(WorldCatalog.ensurePlayerStats(rawPlayer))
    }

    private fun decodeGameState(j: JSONObject): GameState {
        val teamsArr = j.getJSONArray("teams")
        val teams = (0 until teamsArr.length()).map { idx ->
            val tj = teamsArr.getJSONObject(idx)
            val playersArr = tj.getJSONArray("players")
            val players = (0 until playersArr.length()).map { pIdx ->
                decodePlayer(playersArr.getJSONObject(pIdx), pIdx)
            }
            Team(
                id = tj.optInt("id", idx),
                club = tj.getString("club"),
                colorHex = tj.optLong("color", 0xFF2EE6A6L),
                logoUrl = tj.optString("logo", ""),
                players = players,
                points = tj.optInt("pts", 0),
                played = tj.optInt("played", 0),
                wins = tj.optInt("w", 0),
                draws = tj.optInt("d", 0),
                losses = tj.optInt("l", 0),
                goalsFor = tj.optInt("gf", 0),
                goalsAgainst = tj.optInt("ga", 0),
                reputation = tj.optInt("rep", 0),
                budgetMillions = tj.optDouble("bud", 0.0).toFloat(),
                debtMillions = tj.optDouble("dbt", 0.0).toFloat(),
            )
        }

        val presets = mutableMapOf<String, TacticPreset>()
        j.optJSONObject("presets")?.let { po ->
            val keys = po.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = po.getJSONObject(key)
                presets[key] = TacticPreset(
                    formationIndex = item.optInt("formation", 0),
                    tactics = decodeTactics(item.optJSONObject("fc")),
                )
            }
        }

        val history = mutableListOf<SeasonHistoryEntry>()
        j.optJSONArray("history")?.let { ha ->
            for (i in 0 until ha.length()) {
                val h = ha.getJSONObject(i)
                history.add(
                    SeasonHistoryEntry(
                        season = h.optInt("s", 1),
                        club = h.optString("club", ""),
                        position = h.optInt("pos", 1),
                        champion = h.optString("champ", ""),
                        topScorer = h.optString("top", "-"),
                    )
                )
            }
        }

        val statsJson = j.optJSONObject("x")
        val stats = if (statsJson != null) {
            CareerStats(
                wins = statsJson.optInt("wins", 0),
                cleanSheets = statsJson.optInt("clean", 0),
                goals = statsJson.optInt("goals", 0),
                streak = statsJson.optInt("streak", 0),
                bestStreak = statsJson.optInt("best", 0),
                xp = statsJson.optInt("xp", 0),
                log = statsJson.optJSONArray("log").toStringList(),
            )
        } else {
            CareerStats()
        }

        val inboxList = mutableListOf<InboxMessage>()
        j.optJSONArray("inbox")?.let { ia ->
            for (i in 0 until ia.length()) {
                val mj = ia.optJSONObject(i) ?: continue
                val catName = mj.optString("cat", InboxCategory.NEWS.name)
                val cat = runCatching { InboxCategory.valueOf(catName) }.getOrDefault(InboxCategory.NEWS)
                val acts = mutableListOf<InboxAction>()
                mj.optJSONArray("acts")?.let { aa ->
                    for (k in 0 until aa.length()) {
                        val aj = aa.optJSONObject(k) ?: continue
                        acts.add(
                            InboxAction(
                                id = aj.optString("id"),
                                label = aj.optString("lbl"),
                                isPrimary = aj.optBoolean("pri", false),
                            )
                        )
                    }
                }
                inboxList.add(
                    InboxMessage(
                        id = mj.optString("id", "msg_$i"),
                        sender = mj.optString("sender", "الإدارة"),
                        title = mj.optString("title", "رسالة"),
                        body = mj.optString("body", ""),
                        category = cat,
                        day = mj.optInt("day", 1),
                        season = mj.optInt("season", 1),
                        isRead = mj.optBoolean("read", false),
                        isUrgent = mj.optBoolean("urgent", false),
                        requiresAction = mj.optBoolean("req", false),
                        resolvedLabel = mj.optString("res", ""),
                        targetPlayerName = mj.optString("tp", ""),
                        actions = acts,
                    )
                )
            }
        }

        val youthFocusName = j.optString("youth_focus", YouthFocus.BALANCED.name)
        val youthFocus = runCatching { YouthFocus.valueOf(youthFocusName) }.getOrDefault(YouthFocus.BALANCED)
        val youthList = mutableListOf<YouthPlayer>()
        j.optJSONArray("youth")?.let { ya ->
            for (i in 0 until ya.length()) {
                val yo = ya.optJSONObject(i) ?: continue
                val po = yo.optJSONObject("pl") ?: continue
                youthList.add(
                    YouthPlayer(
                        player = decodePlayer(po, i),
                        trainingProgress = yo.optInt("tp", 0),
                        youthMatchesPlayed = yo.optInt("ym", 0),
                        scoutGrade = yo.optString("sg", "B"),
                        intakeSeason = yo.optInt("is", 1),
                    )
                )
            }
        }
        val loanList = mutableListOf<LoanedPlayer>()
        j.optJSONArray("loans")?.let { la ->
            for (i in 0 until la.length()) {
                val lo = la.optJSONObject(i) ?: continue
                val po = lo.optJSONObject("pl") ?: continue
                val decoded = decodePlayer(po, i)
                loanList.add(
                    LoanedPlayer(
                        player = decoded,
                        destinationClub = lo.optString("club", "نادي شريك"),
                        matchesRemaining = lo.optInt("rem", 1),
                        totalMatches = lo.optInt("tot", 6),
                        feeReceived = lo.optInt("fee", 0),
                        fromYouth = lo.optBoolean("fy", true),
                        startingRating = lo.optInt("sr", decoded.rating),
                        appearances = lo.optInt("app", 0),
                        goals = lo.optInt("gl", 0),
                        assists = lo.optInt("ast", 0),
                        avgRating = lo.optDouble("ar", 6.5).toFloat(),
                        lastReportText = lo.optString("lr", ""),
                        formLabel = lo.optString("fl", "مستقر"),
                        recommendation = runCatching {
                            LoanCoachRecommendation.valueOf(lo.optString("rec", LoanCoachRecommendation.KEEP_ON_LOAN.name))
                        }.getOrDefault(LoanCoachRecommendation.KEEP_ON_LOAN),
                    )
                )
            }
        }

        val scoutedIds = j.optJSONArray("scouted_ids").toStringList().toSet()
        val shortlistIds = j.optJSONArray("shortlist_ids").toStringList().toSet()
        val inOffers = mutableListOf<IncomingOffer>()
        j.optJSONArray("in_offers")?.let { oa ->
            for (i in 0 until oa.length()) {
                val oo = oa.optJSONObject(i) ?: continue
                inOffers.add(
                    IncomingOffer(
                        id = oo.optString("id", "offer_$i"),
                        playerId = oo.optString("pid"),
                        playerName = oo.optString("pn"),
                        posCode = oo.optString("pos", "CM"),
                        rating = oo.optInt("r", 70),
                        buyerClubName = oo.optString("club", "نادي منافس"),
                        offeredFee = oo.optInt("fee", 2),
                        expiresRound = oo.optInt("exp", 5),
                        buyerClubId = oo.optString("bcid", ""),
                        buyerLeagueName = oo.optString("bln", ""),
                        dealType = runCatching { DealType.valueOf(oo.optString("dt", DealType.PERMANENT.name)) }.getOrDefault(DealType.PERMANENT),
                        installments = oo.optInt("ins", 0),
                        sellOnPct = oo.optInt("so", 0),
                        loanWageSplitPct = oo.optInt("lws", 0),
                        loanBuyOption = runCatching { LoanBuyOption.valueOf(oo.optString("lbo", LoanBuyOption.NONE.name)) }.getOrDefault(LoanBuyOption.NONE),
                        loanBuyFee = oo.optInt("lbf", 0),
                        exchangePlayerName = oo.optString("epn", ""),
                        exchangePlayerRating = oo.optInt("epr", 0),
                        roundCount = oo.optInt("rc", 0),
                        offeredFeeMillions = oo.optDouble("feem", 0.0),
                        durationMatches = oo.optInt("dur", 14),
                        minPlayingTimePct = oo.optInt("mpt", 50),
                    )
                )
            }
        }
        val trHist = mutableListOf<TransferRecord>()
        j.optJSONArray("tr_hist")?.let { ta ->
            for (i in 0 until ta.length()) {
                val to = ta.optJSONObject(i) ?: continue
                trHist.add(
                    TransferRecord(
                        playerName = to.optString("pn"),
                        fromClub = to.optString("from"),
                        toClub = to.optString("to"),
                        fee = to.optInt("fee", 0),
                        wage = to.optDouble("w", 0.2).toFloat(),
                        years = to.optInt("y", 3),
                        isIncoming = to.optBoolean("in", true),
                        season = to.optInt("s", 1),
                        round = to.optInt("rd", 1),
                        dealType = runCatching { DealType.valueOf(to.optString("dt", DealType.PERMANENT.name)) }.getOrDefault(DealType.PERMANENT),
                        clausesSummary = to.optString("cl", ""),
                        isAiTransfer = to.optBoolean("ai", false),
                        exchangeNote = to.optString("ex", ""),
                    )
                )
            }
        }
        val worldClubsList = mutableListOf<WorldClub>()
        j.optJSONArray("world_clubs")?.let { wa ->
            for (i in 0 until wa.length()) {
                val wo = wa.optJSONObject(i) ?: continue
                val pls = mutableListOf<Player>()
                wo.optJSONArray("pl")?.let { pa ->
                    for (k in 0 until pa.length()) {
                        pa.optJSONObject(k)?.let { pls.add(decodePlayer(it, k)) }
                    }
                }
                worldClubsList.add(
                    WorldClub(
                        id = wo.optString("id", "wc_$i"),
                        name = wo.optString("n", "نادي"),
                        leagueSlug = wo.optString("slug", ""),
                        leagueName = wo.optString("ln", ""),
                        country = wo.optString("co", ""),
                        reputation = wo.optInt("rep", 65),
                        financialPower = wo.optInt("fin", 3),
                        playsContinental = wo.optBoolean("cont", false),
                        colorHex = wo.optLong("ch", 0xFF39C6E6L),
                        logoUrl = wo.optString("lu", ""),
                        players = pls,
                        isRealFetched = wo.optBoolean("rf", false),
                    )
                )
            }
        }
        val scoutKnowMap = LinkedHashMap<String, Int>()
        j.optJSONObject("scout_know")?.let { so ->
            val keys = so.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                scoutKnowMap[k] = so.optInt(k, 0)
            }
        }
        val scoutAssignList = mutableListOf<ScoutingAssignment>()
        j.optJSONArray("scout_assign")?.let { aa ->
            for (i in 0 until aa.length()) {
                val ao = aa.optJSONObject(i) ?: continue
                scoutAssignList.add(
                    ScoutingAssignment(
                        playerId = ao.optString("pid"),
                        playerName = ao.optString("pn"),
                        clubName = ao.optString("cn"),
                        leagueName = ao.optString("ln"),
                        progressPct = ao.optInt("pr", 0),
                        daysRemaining = ao.optInt("dr", 1),
                        estimatedAccuracy = ao.optInt("acc", 70),
                        costPaid = ao.optInt("c", 1),
                    )
                )
            }
        }
        val instList = mutableListOf<InstallmentObligation>()
        j.optJSONArray("tr_inst")?.let { ia ->
            for (i in 0 until ia.length()) {
                val io = ia.optJSONObject(i) ?: continue
                instList.add(
                    InstallmentObligation(
                        id = io.optString("id", "inst_$i"),
                        playerName = io.optString("pn"),
                        counterpartyClub = io.optString("cc"),
                        amountPerSeason = io.optInt("amt", 1),
                        remainingSeasons = io.optInt("rem", 1),
                        isPayable = io.optBoolean("pay", true),
                    )
                )
            }
        }
        val clausesList = mutableListOf<ActiveTransferClause>()
        j.optJSONArray("tr_clauses")?.let { ca ->
            for (i in 0 until ca.length()) {
                val co = ca.optJSONObject(i) ?: continue
                clausesList.add(
                    ActiveTransferClause(
                        id = co.optString("id", "cl_$i"),
                        playerId = co.optString("pid"),
                        playerName = co.optString("pn"),
                        counterpartyClub = co.optString("cc"),
                        sellOnPct = co.optInt("so", 0),
                        buyBackFee = co.optInt("bb", 0),
                        addOnAmount = co.optInt("ao", 0),
                        addOnPaid = co.optBoolean("aop", false),
                        isSellingClubClause = co.optBoolean("sc", false),
                    )
                )
            }
        }
        val inboundList = mutableListOf<InboundLoanContract>()
        j.optJSONArray("in_loans")?.let { la ->
            for (i in 0 until la.length()) {
                val lo = la.optJSONObject(i) ?: continue
                val po = lo.optJSONObject("pl") ?: continue
                inboundList.add(
                    InboundLoanContract(
                        player = decodePlayer(po, i),
                        parentClubId = lo.optString("pcid"),
                        parentClubName = lo.optString("pcn"),
                        matchesRemaining = lo.optInt("rem", 1),
                        totalMatches = lo.optInt("tot", 12),
                        wageSplitPct = lo.optInt("ws", 50),
                        buyOption = runCatching { LoanBuyOption.valueOf(lo.optString("bo", LoanBuyOption.NONE.name)) }.getOrDefault(LoanBuyOption.NONE),
                        buyFee = lo.optInt("bf", 0),
                        minMinutesPct = lo.optInt("mm", 50),
                        allowRecall = lo.optBoolean("ar", true),
                        minutesPlayedOnLoan = lo.optInt("mp", 0),
                    )
                )
            }
        }
        val lockMap = LinkedHashMap<String, Int>()
        j.optJSONObject("tr_lock")?.let { lo ->
            val keys = lo.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                lockMap[k] = lo.optInt(k, 0)
            }
        }
        val pendingList = mutableListOf<PendingTransfer>()
        j.optJSONArray("pending_tr")?.let { pa ->
            for (i in 0 until pa.length()) {
                val po = pa.optJSONObject(i) ?: continue
                val plObj = po.optJSONObject("pl") ?: continue
                pendingList.add(
                    PendingTransfer(
                        id = po.optString("id", "pt_$i"),
                        player = decodePlayer(plObj, i),
                        fromClubId = po.optString("fid"),
                        fromClubName = po.optString("fn"),
                        toClubName = po.optString("tn"),
                        terms = ClubBidTerms(
                            dealType = runCatching { DealType.valueOf(po.optString("dt", DealType.PERMANENT.name)) }.getOrDefault(DealType.PERMANENT),
                            upfrontFee = po.optInt("uf", 1),
                            installmentsTotal = po.optInt("ins", 0),
                            installmentSeasons = po.optInt("is", 2),
                            addOnAmount = po.optInt("ao", 0),
                            sellOnPct = po.optInt("so", 0),
                            buyBackClause = po.optInt("bb", 0),
                            loanFee = po.optInt("lf", 0),
                            loanWageSplitPct = po.optInt("lws", 50),
                            loanBuyOption = runCatching { LoanBuyOption.valueOf(po.optString("lbo", LoanBuyOption.NONE.name)) }.getOrDefault(LoanBuyOption.NONE),
                            loanBuyFee = po.optInt("lbf", 0),
                        ),
                        contract = PlayerContractTerms(
                            wage = po.optDouble("cw", 0.5).toFloat(),
                            years = po.optInt("cy", 3),
                            signingBonus = po.optDouble("csb", 0.2).toFloat(),
                            agentFee = po.optDouble("caf", 0.1).toFloat(),
                            squadRole = runCatching { SquadRole.valueOf(po.optString("csr", SquadRole.STARTER.name)) }.getOrDefault(SquadRole.STARTER),
                            releaseClause = po.optInt("crc", 0),
                        ),
                        arrivesOnWindow = po.optString("aw", "النافذة القادمة"),
                    )
                )
            }
        }

        return GameState(
            myClubIndex = j.getInt("me"),
            teams = teams,
            money = j.optInt("money", 25),
            balanceFraction = j.optDouble("balance", 0.0).toFloat(),
            season = j.optInt("season", 1),
            round = j.optInt("round", 0),
            morale = j.optInt("morale", 60),
            trust = j.optInt("trust", 60),
            stadiumLevel = j.optInt("stadium", 1),
            formationIndex = j.optInt("formation", 0),
            tactics = decodeTactics(j.optJSONObject("fc")),
            presets = presets,
            captainName = j.optString("captain", ""),
            recentForm = j.optJSONArray("form").toStringList(),
            news = j.optJSONArray("news").toStringList(),
            seasonObjective = j.optInt("goal", 4),
            objectiveSeason = j.optInt("goal_season", 1),
            objectiveClub = j.optString("goal_club", ""),
            history = history,
            stats = stats,
            coachName = j.optString("coach_name", "المدرب"),
            isRealCareer = j.optBoolean("real", false),
            leagueSlug = j.optString("league_slug", ""),
            leagueName = j.optString("league_name", "الدوري المصري الممتاز"),
            customDataSourceUrl = j.optString("custom_url", ""),
            inbox = inboxList,
            currentDay = j.optInt("day", 1),
            nextMatchDay = j.optInt("next_match_day", 4),
            academyLevel = j.optInt("acad_lvl", 1),
            youthFocus = youthFocus,
            youthSquad = youthList,
            loanedOut = loanList,
            lastYouthIntakeSeason = j.optInt("youth_intake_s", 0),
            scoutLevel = j.optInt("scout_lvl", 1),
            scoutedPlayerIds = scoutedIds,
            shortlistIds = shortlistIds,
            incomingOffers = inOffers,
            transferHistory = trHist,
            competitions = j.optJSONObject("comps")?.let { decodeCompetitions(it) },
            clubMgmt = j.optJSONObject("club_mgmt")?.let { decodeClubMgmt(it) },
            worldClubs = worldClubsList,
            scoutKnowledge = scoutKnowMap,
            scoutingAssignments = scoutAssignList,
            activeInstallments = instList,
            activeClauses = clausesList,
            inboundLoans = inboundList,
            pendingTransfers = pendingList,
            lockedOutPlayerDays = lockMap,
            clubReputation = j.optInt("club_rep", 0),
            debts = buildList {
                j.optJSONArray("debts")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val d = arr.optJSONObject(i) ?: continue
                        add(ClubDebt(
                            id = d.optString("id"),
                            lenderName = d.optString("ln"),
                            principalRemaining = d.optDouble("pr", 0.0).toFloat(),
                            annualInterestPct = d.optInt("ip", 7),
                            paymentPerSeason = d.optDouble("ps", 1.0).toFloat(),
                            remainingSeasons = d.optInt("rs", 1),
                            purpose = d.optString("pu"),
                        ))
                    }
                }
            },
            prizeSchedule = buildList {
                j.optJSONArray("pz_sched")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val p = arr.optJSONObject(i) ?: continue
                        add(PrizeScheduleItem(
                            id = p.optString("id"),
                            competition = p.optString("co"),
                            description = p.optString("de"),
                            amount = p.optInt("am", 0),
                            dueRound = p.optInt("dr", 1),
                            paid = p.optBoolean("pd", false),
                        ))
                    }
                }
            },
            financeTotals = j.optJSONObject("econ_tot")?.let { e ->
                EconomySeasonTotals(
                    ticketIncome = e.optDouble("ti", 0.0).toFloat(),
                    tvIncome = e.optDouble("tv", 0.0).toFloat(),
                    sponsorIncome = e.optDouble("sp", 0.0).toFloat(),
                    prizeIncome = e.optDouble("pz", 0.0).toFloat(),
                    transferSales = e.optDouble("sl", 0.0).toFloat(),
                    wageExpense = e.optDouble("wg", 0.0).toFloat(),
                    staffExpense = e.optDouble("sf", 0.0).toFloat(),
                    facilityExpense = e.optDouble("fc", 0.0).toFloat(),
                    debtExpense = e.optDouble("db", 0.0).toFloat(),
                    transferSpend = e.optDouble("ts", 0.0).toFloat(),
                    ffpFines = e.optDouble("ff", 0.0).toFloat(),
                )
            } ?: EconomySeasonTotals(),
            financeLedger = buildList {
                j.optJSONArray("fin_ledg")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val l = arr.optJSONObject(i) ?: continue
                        add(FinanceLedgerEntry(
                            season = l.optInt("s", 1),
                            round = l.optInt("r", 0),
                            category = runCatching { FinanceCategory.valueOf(l.optString("c", FinanceCategory.TICKETS.name)) }.getOrDefault(FinanceCategory.TICKETS),
                            label = l.optString("lb"),
                            amount = l.optDouble("am", 0.0).toFloat(),
                        ))
                    }
                }
            },
            ffpStatus = runCatching { FfpStatus.valueOf(j.optString("ffp_st", FfpStatus.COMPLIANT.name)) }.getOrDefault(FfpStatus.COMPLIANT),
            ffpWarnings = j.optInt("ffp_warn", 0),
            ffpEmbargoRoundsLeft = j.optInt("ffp_emb", 0),
            ffpPointsDeducted = j.optInt("ffp_pts", 0),
            ffpLastNote = j.optString("ffp_note", ""),
            agentRelationships = buildMap {
                j.optJSONObject("agent_rel")?.let { obj ->
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = obj.optJSONObject(k) ?: continue
                        put(k, AgentRelationship(k, v.optInt("ts", 50), v.optInt("dd", 0), v.optInt("wa", 0), v.optString("lo")))
                    }
                }
            },
            dealReactions = buildList {
                j.optJSONArray("deal_rx")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val rx = arr.optJSONObject(i) ?: continue
                        add(DealReaction(
                            id = rx.optString("id"),
                            season = rx.optInt("s", 1),
                            round = rx.optInt("r", 1),
                            playerName = rx.optString("pn"),
                            headline = rx.optString("hl"),
                            boardGrade = rx.optString("bg", "B"),
                            boardDelta = rx.optInt("bd", 0),
                            boardComment = rx.optString("bc"),
                            fanGrade = rx.optString("fg", "B"),
                            fanDelta = rx.optInt("fd", 0),
                            fanComment = rx.optString("fc"),
                        ))
                    }
                }
            },
            lastRelegationSummary = j.optJSONObject("rel_sum")?.let { r ->
                RelegationClauseSummary(r.optInt("pa", 0), r.optDouble("ws", 0.0).toFloat(), r.optInt("rc", 0), r.optString("sm"))
            },
            lastDeadlineDayAlertRound = j.optInt("dl_alert_r", -1),
            livingWorld = j.optJSONObject("living_world")?.let { lw ->
                val mgrs = buildList {
                    val arr = lw.optJSONArray("mgrs")
                    if (arr != null) for (i in 0 until arr.length()) {
                        val m = arr.optJSONObject(i) ?: continue
                        val style = runCatching { ManagerStyle.valueOf(m.optString("st", ManagerStyle.BALANCED.name)) }
                            .getOrDefault(ManagerStyle.BALANCED)
                        add(AiManagerProfile(
                            clubId = m.optInt("cid", 0),
                            clubName = m.optString("cn"),
                            name = m.optString("n"),
                            nationality = m.optString("nat"),
                            style = style,
                            reputation = m.optInt("rep", 60),
                            pressure = m.optInt("pr", 20),
                            appointedSeason = m.optInt("as", 1),
                            trophies = m.optInt("tr", 0),
                            sackedBefore = m.optInt("sb", 0),
                        ))
                    }
                }
                val sts = buildList {
                    val arr = lw.optJSONArray("sts")
                    if (arr != null) for (i in 0 until arr.length()) {
                        val st = arr.optJSONObject(i) ?: continue
                        val mom = runCatching { ClubMomentum.valueOf(st.optString("mom", ClubMomentum.STABLE.name)) }
                            .getOrDefault(ClubMomentum.STABLE)
                        add(ClubLifecycleStatus(
                            clubId = st.optInt("cid", 0),
                            clubName = st.optString("cn"),
                            momentum = mom,
                            trendScore = st.optInt("ts", 0),
                            ownerType = st.optString("own", "محلي"),
                            takeoverCount = st.optInt("tc", 0),
                            lastEvent = st.optString("le"),
                        ))
                    }
                }
                val recs = buildList {
                    val arr = lw.optJSONArray("recs")
                    if (arr != null) for (i in 0 until arr.length()) {
                        val r = arr.optJSONObject(i) ?: continue
                        add(WorldRecordEntry(
                            id = r.optString("id"),
                            category = r.optString("cat"),
                            title = r.optString("t"),
                            holderName = r.optString("hn"),
                            clubName = r.optString("cn"),
                            valueText = r.optString("vt"),
                            numericValue = r.optDouble("nv", 0.0).toFloat(),
                            season = r.optInt("s", 0),
                            isBrokenInSave = r.optBoolean("br", false),
                        ))
                    }
                }
                val evs = buildList {
                    val arr = lw.optJSONArray("evs")
                    if (arr != null) for (i in 0 until arr.length()) {
                        val ev = arr.optJSONObject(i) ?: continue
                        add(WorldTimelineEvent(
                            id = ev.optString("id"),
                            season = ev.optInt("s", 1),
                            round = ev.optInt("r", 0),
                            kind = ev.optString("k", "HIRING"),
                            headline = ev.optString("hl"),
                            detail = ev.optString("d"),
                        ))
                    }
                }
                LivingWorldState(managers = mgrs, clubStatuses = sts, records = recs, events = evs)
            },
            dressingRoom = j.optJSONObject("dressing_room")?.let { dr ->
                fun readStrings(arr: JSONArray?): List<String> = buildList {
                    if (arr != null) for (i in 0 until arr.length()) add(arr.optString(i))
                }
                val ldr = buildList {
                    val arr = dr.optJSONArray("ldr")
                    if (arr != null) for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val tier = runCatching { LeadershipTier.valueOf(o.optString("tr", LeadershipTier.SQUAD.name)) }
                            .getOrDefault(LeadershipTier.SQUAD)
                        add(TeamLeaderProfile(
                            playerId = o.optString("pid"),
                            playerName = o.optString("pn"),
                            posCode = o.optString("pos"),
                            rating = o.optInt("rat", 65),
                            age = o.optInt("age", 24),
                            tier = tier,
                            influence = o.optInt("inf", 40),
                            trait = o.optString("trt"),
                            loyalty = o.optInt("loy", 65),
                            happiness = o.optInt("hap", 72),
                        ))
                    }
                }
                val frd = buildList {
                    val arr = dr.optJSONArray("frd")
                    if (arr != null) for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(PlayerFriendship(
                            playerAId = o.optString("aid"),
                            playerAName = o.optString("an"),
                            playerBId = o.optString("bid"),
                            playerBName = o.optString("bn"),
                            strength = o.optInt("s", 55),
                            reason = o.optString("r"),
                        ))
                    }
                }
                val clq = buildList {
                    val arr = dr.optJSONArray("clq")
                    if (arr != null) for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(SocialClique(
                            id = o.optString("id"),
                            name = o.optString("n"),
                            description = o.optString("d"),
                            memberIds = readStrings(o.optJSONArray("mids")),
                            memberNames = readStrings(o.optJSONArray("mns")),
                            mood = o.optInt("m", 68),
                            influence = o.optInt("inf", 50),
                        ))
                    }
                }
                val mnt = buildList {
                    val arr = dr.optJSONArray("mnt")
                    if (arr != null) for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(MentoringGroup(
                            id = o.optString("id"),
                            mentorId = o.optString("mid"),
                            mentorName = o.optString("mn"),
                            menteeIds = readStrings(o.optJSONArray("eids")),
                            menteeNames = readStrings(o.optJSONArray("ens")),
                            focus = o.optString("f"),
                            progress = o.optInt("p", 0),
                            sessionsCompleted = o.optInt("sc", 0),
                            lastBenefit = o.optString("lb"),
                        ))
                    }
                }
                val prm = buildList {
                    val arr = dr.optJSONArray("prm")
                    if (arr != null) for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val kind = runCatching { PromiseKind.valueOf(o.optString("k", PromiseKind.PLAYING_TIME.name)) }
                            .getOrDefault(PromiseKind.PLAYING_TIME)
                        val st = runCatching { PromiseStatus.valueOf(o.optString("st", PromiseStatus.ACTIVE.name)) }
                            .getOrDefault(PromiseStatus.ACTIVE)
                        add(PlayerPromise(
                            id = o.optString("id"),
                            playerId = o.optString("pid"),
                            playerName = o.optString("pn"),
                            kind = kind,
                            title = o.optString("t"),
                            targetRound = o.optInt("tr", 1),
                            status = st,
                            severity = o.optInt("sev", 2),
                            progressPct = o.optInt("pct", 0),
                            note = o.optString("n"),
                        ))
                    }
                }
                val unr = buildList {
                    val arr = dr.optJSONArray("unr")
                    if (arr != null) for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(UnrestIssue(
                            id = o.optString("id"),
                            leaderPlayerId = o.optString("lid"),
                            leaderPlayerName = o.optString("ln"),
                            title = o.optString("t"),
                            reason = o.optString("r"),
                            severity = o.optInt("sev", 2),
                            supporterIds = readStrings(o.optJSONArray("sids")),
                            roundsActive = o.optInt("ra", 0),
                            resolved = o.optBoolean("res", false),
                        ))
                    }
                }
                DressingRoomState(
                    viceCaptainName = dr.optString("vc"),
                    atmosphere = dr.optInt("atm", 68),
                    cohesion = dr.optInt("coh", 64),
                    managerSupport = dr.optInt("sup", 70),
                    leaders = ldr,
                    friendships = frd,
                    cliques = clq,
                    mentoringGroups = mnt,
                    promises = prm,
                    unrestIssues = unr,
                    recentEvents = readStrings(dr.optJSONArray("evs")),
                    lastMeetingRound = dr.optInt("lmr", -5),
                )
            },
            medicalCentre = j.optJSONObject("medical_centre")?.let { mc ->
                fun readStrs(arr: JSONArray?): List<String> = buildList {
                    if (arr != null) for (i in 0 until arr.length()) add(arr.optString(i))
                }
                val injList = buildList {
                    val arr = mc.optJSONArray("inj")
                    if (arr != null) for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val rp = runCatching { RehabPlan.valueOf(o.optString("rp", RehabPlan.BALANCED.name)) }
                            .getOrDefault(RehabPlan.BALANCED)
                        add(InjuryRecord(
                            playerId = o.optString("pid"),
                            playerName = o.optString("pn"),
                            posCode = o.optString("pos"),
                            injuryName = o.optString("in"),
                            severity = o.optInt("sev", 1),
                            matchesTotal = o.optInt("mt", 2),
                            matchesRemaining = o.optInt("mr", 2),
                            rehabPlan = rp,
                            relapseRiskPct = o.optInt("rr", 12),
                            rushedBack = o.optBoolean("rb", false),
                            startedRound = o.optInt("sr", 0),
                            costPaid = o.optInt("cp", 0),
                            estimatedMinMatches = o.optInt("emn", o.optInt("mt", 2)),
                            estimatedMaxMatches = o.optInt("emx", o.optInt("mt", 2)),
                            uncertaintyNote = o.optString("unc", ""),
                            causeLabel = o.optString("cau", ""),
                        ))
                    }
                }
                val hpList = buildList {
                    val arr = mc.optJSONArray("hp")
                    if (arr != null) for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(PlayerHealthProfile(
                            playerId = o.optString("pid"),
                            playerName = o.optString("pn"),
                            posCode = o.optString("pos"),
                            fitness = o.optInt("fit", 100),
                            fatigueLoad = o.optInt("fat", 18),
                            injuryRiskPct = o.optInt("ir", 8),
                            chronicCount = o.optInt("cc", 0),
                            isInjured = o.optBoolean("inj", false),
                            matchesOut = o.optInt("mo", 0),
                            rushedWatchMatches = o.optInt("rwm", 0),
                            rushedRelapsePct = o.optInt("rrp", 0),
                        ))
                    }
                }
                MedicalCentreState(
                    activeInjuries = injList,
                    healthProfiles = hpList,
                    medicalHistory = readStrs(mc.optJSONArray("hist")),
                    relapsesCount = mc.optInt("rel", 0),
                    rushedCount = mc.optInt("rush", 0),
                    injuriesPrevented = mc.optInt("prev", 0),
                )
            },
            transferBudgetMillions = j.optDouble("tr_bud", 0.0),
            wageBudgetMillions = j.optDouble("wg_bud", 0.0),
            pricingVersion = j.optInt("p_ver", 0),
            savedMarketFilters = buildList {
                j.optJSONArray("saved_filters")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val mf = MarketFilters(
                            scope = runCatching { MarketScope.valueOf(o.optString("sc", MarketScope.ALL.name)) }.getOrDefault(MarketScope.ALL),
                            leagueFilter = o.optString("lg", "الكل"),
                            clubFilter = o.optString("cl", "الكل"),
                            groupFilter = o.optString("gr", "الكل"),
                            positionFilter = o.optString("pos", "الكل"),
                            nationalityFilter = o.optString("nat", "الكل"),
                            ageFilter = runCatching { MarketAgeFilter.valueOf(o.optString("af", MarketAgeFilter.ALL.name)) }.getOrDefault(MarketAgeFilter.ALL),
                            minAge = o.optInt("mina", 16),
                            maxAge = o.optInt("maxa", 45),
                            minValueMillions = o.optDouble("minv", 0.0),
                            maxValueMillions = o.optDouble("maxv", 250.0),
                            maxWageMillions = o.optDouble("maxw", 50.0),
                            minRating = o.optInt("minr", 45),
                            minPotential = o.optInt("minp", 45),
                            contractExpiryMaxYears = o.optInt("con", 5),
                            preferredFootFilter = o.optString("ft", "الكل"),
                            minHeightCm = o.optInt("minh", 155),
                            maxHeightCm = o.optInt("maxh", 210),
                            statusFilter = runCatching { MarketStatusFilter.valueOf(o.optString("st", MarketStatusFilter.ALL.name)) }.getOrDefault(MarketStatusFilter.ALL),
                            attrKey = o.optString("ak", "الكل"),
                            minAttrValue = o.optInt("av", 0),
                            includeMyClub = o.optBoolean("imc", true),
                            sortBy = runCatching { MarketSortBy.valueOf(o.optString("sb", MarketSortBy.RATING.name)) }.getOrDefault(MarketSortBy.RATING),
                            sortAsc = o.optBoolean("sa", false),
                        )
                        add(SavedMarketFilter(id = o.optString("id", "sf_$i"), name = o.optString("n", "فلتر محفوظ"), filters = mf))
                    }
                }
            },
            squadDev = j.optJSONObject("squad_dev")?.let { sd ->
                val planList = buildList {
                    sd.optJSONArray("plan")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val name = arr.optString(i, "")
                            val item = runCatching { TrainingSessionType.valueOf(name) }.getOrNull()
                            if (item != null) add(item)
                        }
                    }
                }
                val focuses = LinkedHashMap<String, IndividualTrainingFocus>()
                sd.optJSONObject("ifoc")?.let { fo ->
                    val keys = fo.keys()
                    while (keys.hasNext()) {
                        val pid = keys.next()
                        val item = runCatching { IndividualTrainingFocus.valueOf(fo.optString(pid, "")) }.getOrNull()
                        if (item != null) focuses[pid] = item
                    }
                }
                val posMap = LinkedHashMap<String, PlayerPositionTraining>()
                sd.optJSONArray("pt")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val pid = o.optString("pid", "")
                        if (pid.isNotBlank()) {
                            posMap[pid] = PlayerPositionTraining(
                                playerId = pid,
                                targetPosCode = o.optString("pos", "CM"),
                                progress = o.optInt("pr", 0),
                            )
                        }
                    }
                }
                val youthMatches = buildList {
                    sd.optJSONArray("ym")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(YouthMatchResult(
                                round = o.optInt("r", 1),
                                opponentName = o.optString("opp", "رديف"),
                                myGoals = o.optInt("mg", 0),
                                oppGoals = o.optInt("og", 0),
                                topScorer = o.optString("ts", "—"),
                                summary = o.optString("sum", ""),
                            ))
                        }
                    }
                }
                SquadDevelopmentState(
                    weeklyPlan = if (planList.size == 7) planList else SquadDevelopmentEngine.defaultWeeklyPlan(),
                    individualFocuses = focuses,
                    positionTraining = posMap,
                    tacticalFamiliarity = sd.optDouble("fam", 68.0).toFloat(),
                    youthMatches = youthMatches,
                    lastTrainingNote = sd.optString("note", ""),
                    lastWeeklyLoadScore = sd.optInt("load", 55),
                )
            },
            careerBoard = j.optJSONObject("career_board")?.let { cb ->
                val upgrades = buildList {
                    cb.optJSONArray("upg")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                FacilityUpgradeProject(
                                    facilityKey = o.optString("fk", "stadium"),
                                    label = o.optString("lb", "تطوير المنشأة"),
                                    targetLevel = o.optInt("tl", 2),
                                    roundsTotal = o.optInt("rt", 4),
                                    roundsRemaining = o.optInt("rr", 1),
                                    costPaid = o.optInt("cp", 5),
                                )
                            )
                        }
                    }
                }
                val reports = buildList {
                    cb.optJSONArray("mrep")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                MonthlyFinanceReport(
                                    monthIndex = o.optInt("mi", 1),
                                    season = o.optInt("s", 1),
                                    income = o.optDouble("inc", 0.0).toFloat(),
                                    expenses = o.optDouble("exp", 0.0).toFloat(),
                                    net = o.optDouble("net", 0.0).toFloat(),
                                    merchandiseIncome = o.optDouble("m", 0.0).toFloat(),
                                    youthCost = o.optDouble("y", 0.0).toFloat(),
                                    travelCost = o.optDouble("t", 0.0).toFloat(),
                                    ffpStatus = o.optString("ffp", FfpStatus.COMPLIANT.label),
                                    summary = o.optString("sum", ""),
                                )
                            )
                        }
                    }
                }
                val trophies = buildList {
                    cb.optJSONArray("tr")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                TrophyRecord(
                                    title = o.optString("tt", "بطولة"),
                                    season = o.optInt("s", 1),
                                    clubName = o.optString("cn", ""),
                                    detail = o.optString("d", ""),
                                )
                            )
                        }
                    }
                }
                CareerBoardState(
                    managerReputation = cb.optInt("rep", 45),
                    licence = runCatching { CoachingLicence.valueOf(cb.optString("lic", CoachingLicence.NATIONAL_C.name)) }
                        .getOrDefault(CoachingLicence.NATIONAL_C),
                    boardWarnings = cb.optInt("bw", 0),
                    maxBoardWarnings = cb.optInt("mbw", 3),
                    fanExpectationLabel = cb.optString("fe", ""),
                    activeUpgrades = upgrades,
                    monthlyReports = reports,
                    trophies = trophies,
                    merchandiseTotal = cb.optDouble("mt", 0.0).toFloat(),
                    youthCostTotal = cb.optDouble("yc", 0.0).toFloat(),
                    travelCostTotal = cb.optDouble("tc", 0.0).toFloat(),
                    penalizedObjectiveIds = cb.optJSONArray("pen").toStringList().toSet(),
                    activeNationalJob = cb.optString("nj", ""),
                    lastMonthReportRound = cb.optInt("lmr", 0),
                    careerClubsHistory = cb.optJSONArray("ch").toStringList(),
                )
            },
            statsAwards = j.optJSONObject("stats_awards")?.let { sa ->
                fun decodeWorld(arr: JSONArray?): List<WorldAwardCeremonyResult> = buildList {
                    arr?.let { a ->
                        for (i in 0 until a.length()) {
                            val o = a.optJSONObject(i) ?: continue
                            val cat = runCatching { WorldAwardCategory.valueOf(o.optString("cat", WorldAwardCategory.BALLON_DOR.name)) }
                                .getOrDefault(WorldAwardCategory.BALLON_DOR)
                            val nominees = buildList {
                                o.optJSONArray("sl")?.let { sArr ->
                                    for (k in 0 until sArr.length()) {
                                        val no = sArr.optJSONObject(k) ?: continue
                                        add(
                                            WorldAwardNominee(
                                                name = no.optString("n"),
                                                clubName = no.optString("c"),
                                                score = no.optDouble("sc", 0.0).toFloat(),
                                                votesPct = no.optInt("vp", 0),
                                                reason = no.optString("r"),
                                            )
                                        )
                                    }
                                }
                            }
                            add(
                                WorldAwardCeremonyResult(
                                    season = o.optInt("s", 1),
                                    category = cat,
                                    winnerName = o.optString("wn"),
                                    clubName = o.optString("cn"),
                                    winnerScore = o.optDouble("ws", 0.0).toFloat(),
                                    shortlist = nominees,
                                    note = o.optString("nt"),
                                )
                            )
                        }
                    }
                }
                fun decodeAwards(arr: JSONArray?): List<SeasonAward> = buildList {
                    arr?.let { a ->
                        for (i in 0 until a.length()) {
                            val o = a.optJSONObject(i) ?: continue
                            add(SeasonAward(o.optString("t"), o.optString("w"), o.optString("d")))
                        }
                    }
                }
                val pStats = buildList {
                    sa.optJSONArray("ps")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                PlayerCompStats(
                                    playerId = o.optString("id"),
                                    playerName = o.optString("n"),
                                    clubName = o.optString("c"),
                                    posCode = o.optString("pos", "CM"),
                                    isMine = o.optBoolean("im", false),
                                    competition = o.optString("cmp", "الدوري"),
                                    age = o.optInt("age", 24),
                                    appearances = o.optInt("ap", 0),
                                    minutes = o.optInt("min", 0),
                                    goals = o.optInt("g", 0),
                                    assists = o.optInt("a", 0),
                                    chancesCreated = o.optInt("ch", 0),
                                    cleanSheets = o.optInt("cs", 0),
                                    saves = o.optInt("sv", 0),
                                    yellowCards = o.optInt("yc", 0),
                                    redCards = o.optInt("rc", 0),
                                    ratingSum = o.optDouble("rs", 0.0).toFloat(),
                                    ratingCount = o.optInt("rcnt", 0),
                                )
                            )
                        }
                    }
                }
                val monthly = buildList {
                    sa.optJSONArray("ma")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                MonthlyAwardEntry(
                                    monthIndex = o.optInt("mi", 1),
                                    season = o.optInt("s", 1),
                                    leagueName = o.optString("ln"),
                                    awardTitle = o.optString("at"),
                                    winnerName = o.optString("wn"),
                                    clubName = o.optString("cn"),
                                    detail = o.optString("d"),
                                )
                            )
                        }
                    }
                }
                val tots = buildList {
                    sa.optJSONArray("tots")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                TeamOfSeasonSlot(
                                    posCode = o.optString("pos", "CM"),
                                    playerName = o.optString("n"),
                                    clubName = o.optString("c"),
                                    avgRating = o.optDouble("r", 6.5).toFloat(),
                                    statLine = o.optString("sl"),
                                )
                            )
                        }
                    }
                }
                val hof = buildList {
                    sa.optJSONArray("hof")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                HallOfFameEntry(
                                    id = o.optString("id", "hof_$i"),
                                    category = o.optString("cat", "لاعب"),
                                    name = o.optString("n"),
                                    clubName = o.optString("c"),
                                    achievement = o.optString("ach"),
                                    score = o.optDouble("sc", 0.0).toFloat(),
                                    season = o.optInt("s", 1),
                                )
                            )
                        }
                    }
                }
                StatsAwardsState(
                    playerStats = pStats,
                    monthlyAwards = monthly,
                    lastMonthAwardRound = sa.optInt("lmar", 0),
                    seasonLeagueAwards = decodeAwards(sa.optJSONArray("la")),
                    teamOfTheSeason = tots,
                    continentalAwards = decodeAwards(sa.optJSONArray("ca")),
                    worldCeremonyResults = decodeWorld(sa.optJSONArray("wc")),
                    worldAwardsHistory = decodeWorld(sa.optJSONArray("wh")),
                    hallOfFame = hof,
                    allTimeCareerGoals = sa.optInt("atg", 0),
                    allTimeCareerAssists = sa.optInt("ata", 0),
                    allTimeCareerMatches = sa.optInt("atm", 0),
                )
            },
            squadAuditReports = buildList {
                j.optJSONArray("squad_audit_reports")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            LeagueSquadComparisonReport(
                                leagueSlug = o.optString("slug", "egy.1"),
                                leagueName = o.optString("ln"),
                                region = o.optString("reg", "مصر"),
                                clubCount = o.optInt("cc", 0),
                                playersBefore = o.optInt("pb", 0),
                                playersAfter = o.optInt("pa", 0),
                                addedCount = o.optInt("add", 0),
                                removedCount = o.optInt("rem", 0),
                                loansActiveCount = o.optInt("la", 0),
                                loansReturnedCount = o.optInt("lr", 0),
                                duplicatesResolvedCount = o.optInt("dr", 0),
                                shirtConflictsFixed = o.optInt("sf", 0),
                                reserveYouthCount = o.optInt("ry", 0),
                                foreignLimitIssues = o.optInt("fi", 0),
                                squadLimitIssues = o.optInt("si", 0),
                                sourceLabel = o.optString("src", "قاعدة مدمجة تقديرية (غير مُتحقّق لموسم 2026/27)"),
                                dateChecked = o.optString("dt", "2026-12-29"),
                                isLiveVerified = o.optBoolean("lv", false),
                                unverifiedItems = o.optJSONArray("unv").toStringList(),
                            )
                        )
                    }
                }
            },
            seasonCalendar = j.optJSONObject("season_cal")?.let { cj ->
                val matches = buildList {
                    val ma = cj.optJSONArray("ms") ?: return@buildList
                    for (i in 0 until ma.length()) {
                        val o = ma.optJSONObject(i) ?: continue
                        val type = runCatching { CalendarBlockType.valueOf(o.optString("tp", "LEAGUE")) }
                            .getOrDefault(CalendarBlockType.LEAGUE)
                        add(
                            CalendarMatchEntry(
                                id = o.optString("id"),
                                dayOfSeason = o.optInt("d", 0),
                                dateLabel = o.optString("dl"),
                                type = type,
                                title = o.optString("tt"),
                                opponent = o.optString("op"),
                                isHome = o.optBoolean("ih", true),
                                competitionName = o.optString("cn"),
                                roundNumber = o.optInt("rn", 0),
                                played = o.optBoolean("pl", false),
                                postponed = o.optBoolean("pp", false),
                                restDaysSincePrevMatch = o.optInt("rd", 7),
                            )
                        )
                    }
                }
                SeasonCalendarState(
                    season = cj.optInt("s", 1),
                    currentDayOfSeason = cj.optInt("d", 0),
                    matches = matches,
                    lastStopReason = cj.optString("sr"),
                )
            },
            delegation = j.optJSONObject("delegation")?.let { dj ->
                DelegationSettings(
                    friendliesToAssistant = dj.optBoolean("fr", false),
                    youthContractsToAssistant = dj.optBoolean("yc", false),
                    trainingToAssistant = dj.optBoolean("tr", false),
                    pressToAssistant = dj.optBoolean("pr", false),
                    lastAssistantReport = dj.optString("lr", ""),
                    actionsHandledCount = dj.optInt("ac", 0),
                )
            } ?: DelegationSettings(),
            oppositionInstructions = buildList {
                val arr = j.optJSONArray("opp_instr") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        OppositionInstruction(
                            targetPlayerName = o.optString("nm", ""),
                            targetPosCode = o.optString("pc", ""),
                            targetClubName = o.optString("cb", ""),
                            tightMarking = o.optBoolean("tm", false),
                            hardPressing = o.optBoolean("hp", false),
                            showWeakFoot = o.optBoolean("wf", false),
                        )
                    )
                }
            },
            matchPlans = buildList {
                val arr = j.optJSONArray("match_plans") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val trig = runCatching { MatchPlanTrigger.valueOf(o.optString("tr", "WINNING")) }
                        .getOrDefault(MatchPlanTrigger.WINNING)
                    add(
                        MatchPlanRule(
                            id = o.optString("id", "plan_$i"),
                            trigger = trig,
                            enabled = o.optBoolean("en", false),
                            minMinute = o.optInt("mm", 60),
                            minGoalDiff = o.optInt("gd", 1),
                            targetMentality = o.optInt("mn", 2),
                            targetPressing = o.optInt("ps", 1),
                            targetTempo = o.optInt("tp", 1),
                            enableTimeWasting = o.optBoolean("tw", false),
                            targetFormationIndex = o.optInt("fm", -1),
                        )
                    )
                }
            },
            clubVision = j.optJSONObject("club_vision")?.let { vj ->
                val pillars = buildList {
                    val pa = vj.optJSONArray("pl") ?: return@buildList
                    for (i in 0 until pa.length()) {
                        val o = pa.optJSONObject(i) ?: continue
                        val t = runCatching { VisionPillarType.valueOf(o.optString("tp", "COMPETITIVE_SUCCESS")) }
                            .getOrDefault(VisionPillarType.COMPETITIVE_SUCCESS)
                        add(
                            ClubVisionPillar(
                                id = o.optString("id", "p_$i"),
                                type = t,
                                title = o.optString("tt", ""),
                                description = o.optString("ds", ""),
                                importancePct = o.optInt("im", 25),
                                targetLabel = o.optString("tl", ""),
                                currentLabel = o.optString("cl", ""),
                                progressPct = o.optInt("pg", 50),
                                isOnTrack = o.optBoolean("ot", false),
                            )
                        )
                    }
                }
                ClubVisionState(
                    philosophyName = vj.optString("pn", "مشروع التطوير المتوازن"),
                    philosophySummary = vj.optString("ps", ""),
                    fiveYearGoal = vj.optString("fg", ""),
                    pillars = pillars,
                    overallAlignmentPct = vj.optInt("oa", 65),
                    boardPatienceBonus = vj.optInt("bp", 0),
                    lastEvaluatedRound = vj.optInt("lr", 0),
                    boardFeedback = vj.optString("bf", ""),
                    philosophyRequestSeason = vj.optInt("pr", 0),
                )
            },
            staffMeetings = j.optJSONObject("staff_meetings")?.let { mj ->
                val recs = buildList {
                    val ra = mj.optJSONArray("rc") ?: return@buildList
                    for (i in 0 until ra.length()) {
                        val o = ra.optJSONObject(i) ?: continue
                        val act = runCatching { StaffRecommendationAction.valueOf(o.optString("ac", "ROTATE_MORALE")) }
                            .getOrDefault(StaffRecommendationAction.ROTATE_MORALE)
                        add(
                            StaffMeetingRecommendation(
                                id = o.optString("id", "r_$i"),
                                staffRole = o.optString("sr", ""),
                                staffName = o.optString("sn", ""),
                                title = o.optString("tt", ""),
                                reason = o.optString("rs", ""),
                                impactLabel = o.optString("il", ""),
                                action = act,
                                targetPlayerId = o.optString("pid", ""),
                                targetPlayerName = o.optString("pn", ""),
                                resolved = o.optBoolean("rv", false),
                                accepted = o.optBoolean("ap", false),
                                resolutionNote = o.optString("rn", ""),
                            )
                        )
                    }
                }
                val hist = buildList {
                    val ha = mj.optJSONArray("hi") ?: return@buildList
                    for (i in 0 until ha.length()) {
                        val o = ha.optJSONObject(i) ?: continue
                        add(
                            StaffMeetingHistoryEntry(
                                round = o.optInt("r", 0),
                                season = o.optInt("s", 1),
                                title = o.optString("t", ""),
                                staffRole = o.optString("sr", ""),
                                accepted = o.optBoolean("a", false),
                                outcomeNote = o.optString("o", ""),
                            )
                        )
                    }
                }
                StaffMeetingState(
                    meetingNumber = mj.optInt("mn", 0),
                    lastMeetingRound = mj.optInt("lr", -1),
                    lastMeetingDay = mj.optInt("ld", -1),
                    summaryNote = mj.optString("sn", ""),
                    recommendations = recs,
                    history = hist,
                )
            },
            workPermits = buildMap {
                val wp = j.optJSONObject("work_permits") ?: return@buildMap
                val keys = wp.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val st = runCatching { WorkPermitStatus.valueOf(wp.optString(k, WorkPermitStatus.GRANTED.name)) }
                        .getOrDefault(WorkPermitStatus.GRANTED)
                    put(k, st)
                }
            },
            holidayConfig = j.optJSONObject("holiday_cfg")?.let { hj ->
                val pr = runCatching { HolidayPreset.valueOf(hj.optString("pr", HolidayPreset.DAYS_7.name)) }
                    .getOrDefault(HolidayPreset.DAYS_7)
                HolidayConfig(
                    preset = pr,
                    durationDays = hj.optInt("dd", 7),
                    stopOnMatchDay = hj.optBoolean("sm", true),
                    stopOnTransferOffer = hj.optBoolean("st", true),
                    stopOnUrgentInbox = hj.optBoolean("su", true),
                    stopOnKeyInjury = hj.optBoolean("si", true),
                    stopOnExpiringContract = hj.optBoolean("se", false),
                    stopOnRegistrationIssue = hj.optBoolean("sr", false),
                    stopOnStaffMeeting = hj.optBoolean("ss", false),
                )
            } ?: HolidayConfig(),
            lastHolidayReport = j.optJSONObject("holiday_rep")?.let { rj ->
                HolidayReport(
                    startDay = rj.optInt("sd", 0),
                    endDay = rj.optInt("ed", 0),
                    daysSkipped = rj.optInt("ds", 0),
                    matchesPlayed = rj.optInt("mp", 0),
                    wins = rj.optInt("w", 0),
                    draws = rj.optInt("d", 0),
                    losses = rj.optInt("l", 0),
                    moneyDelta = rj.optInt("md", 0),
                    moraleDelta = rj.optInt("mr", 0),
                    stopReason = rj.optString("sr", ""),
                    events = rj.optJSONArray("ev").toStringList(),
                )
            },
        )
    }

    private fun encodeFixture(f: CupFixture): JSONObject = JSONObject().apply {
        put("id", f.id)
        put("h", f.homeName)
        put("a", f.awayName)
        put("hg", f.homeGoals)
        put("ag", f.awayGoals)
        put("rn", f.roundName)
        put("p", f.played)
        put("w", f.winnerName)
        put("m", f.isMyMatch)
        put("et", f.wentToExtraTime)
        put("ps", f.penaltiesSummary)
        put("lg", f.legInfo)
    }

    private fun decodeFixture(j: JSONObject): CupFixture = CupFixture(
        id = j.optString("id"),
        homeName = j.optString("h"),
        awayName = j.optString("a"),
        homeGoals = j.optInt("hg", 0),
        awayGoals = j.optInt("ag", 0),
        roundName = j.optString("rn", "دور الـ16"),
        played = j.optBoolean("p", false),
        winnerName = j.optString("w"),
        isMyMatch = j.optBoolean("m", false),
        wentToExtraTime = j.optBoolean("et", false),
        penaltiesSummary = j.optString("ps", ""),
        legInfo = j.optString("lg", ""),
    )

    private fun encodeCompetitions(c: CompetitionsState): JSONObject = JSONObject().apply {
        put("tier", c.leagueTier)
        put("te", c.lastTierEvent)
        put("pp", c.playoffPending)
        put("po", c.playoffOpponent)
        put("tr", JSONArray(c.trophies))
        put("cup", JSONObject().apply {
            put("n", c.domesticCup.name)
            put("ri", c.domesticCup.roundIndex)
            put("ch", c.domesticCup.championName)
            put("el", c.domesticCup.eliminated)
            put("fx", JSONArray().apply { c.domesticCup.fixtures.forEach { put(encodeFixture(it)) } })
        })
        put("sup", JSONObject().apply {
            put("n", c.superCup.name)
            put("h", c.superCup.homeName)
            put("a", c.superCup.awayName)
            put("hg", c.superCup.homeGoals)
            put("ag", c.superCup.awayGoals)
            put("p", c.superCup.played)
            put("w", c.superCup.winnerName)
        })
        put("cont", JSONObject().apply {
            put("n", c.continental.tournamentName)
            put("st", c.continental.stage)
            put("md", c.continental.matchday)
            put("mg", c.continental.myGroupIndex)
            put("ch", c.continental.championName)
            put("el", c.continental.eliminated)
            put("ko", JSONArray().apply { c.continental.knockouts.forEach { put(encodeFixture(it)) } })
            put("gr", JSONArray().apply {
                c.continental.groups.forEach { group ->
                    put(JSONArray().apply {
                        group.forEach { row ->
                            put(JSONObject().apply {
                                put("c", row.clubName)
                                put("p", row.played)
                                put("w", row.wins)
                                put("d", row.draws)
                                put("l", row.losses)
                                put("gf", row.gf)
                                put("ga", row.ga)
                                put("pts", row.points)
                                put("m", row.isMine)
                            })
                        }
                    })
                }
            })
            // Realism Step 3 fields
            put("ft", c.continental.formatType)
            put("cc", c.continental.continentCode)
            put("tc", c.continental.tierCode)
            put("tot", c.continental.totalClubs)
            put("tmd", c.continental.totalMatchdays)
            put("pc", c.continental.potCount)
            put("ag_r", c.continental.awayGoalsRuleActive)
            put("tlf", c.continental.twoLegFinal)
            put("qn", c.continental.qualificationNote)
            put("dr", JSONArray(c.continental.drawRestrictions))
            put("opp", JSONArray(c.continental.myOpponents))
            put("uv", c.continental.isUnverifiedList)
            put("pots", JSONArray().apply {
                c.continental.pots.forEach { pot ->
                    put(JSONObject().apply {
                        put("pn", pot.potNumber)
                        put("cl", JSONArray(pot.clubs))
                    })
                }
            })
            put("lpt", JSONArray().apply {
                c.continental.leaguePhaseTable.forEach { r ->
                    put(JSONObject().apply {
                        put("c", r.clubName); put("cc", r.countryCode); put("pot", r.pot)
                        put("p", r.played); put("w", r.wins); put("d", r.draws); put("l", r.losses)
                        put("gf", r.gf); put("ga", r.ga); put("pts", r.points); put("m", r.isMine)
                    })
                }
            })
            put("lpf", JSONArray().apply {
                c.continental.leaguePhaseFixtures.forEach { fx ->
                    put(JSONObject().apply {
                        put("id", fx.id); put("md", fx.matchday); put("h", fx.homeClub); put("a", fx.awayClub)
                        put("m", fx.isMyMatch); put("hg", fx.homeGoals); put("ag", fx.awayGoals); put("pl", fx.played)
                    })
                }
            })
        })
        put("nat", JSONObject().apply {
            put("n", c.nationalTeam.nationName)
            put("rk", c.nationalTeam.fifaRank)
            put("st", c.nationalTeam.stage)
            put("pts", c.nationalTeam.points)
            put("pl", c.nationalTeam.played)
            put("cu", JSONArray(c.nationalTeam.calledUpNames))
            put("rr", JSONArray(c.nationalTeam.recentResults))
        })
        // Phase 2 League Pyramid
        put("pver", c.pyramidVersion)
        put("pcc", c.pyramidCountryCode)
        put("pbr", JSONArray(c.lastPlayoffBracket))
        c.lastPromotionSummary?.let { ps ->
            put("psum", JSONObject().apply {
                put("ip", ps.isPromotion)
                put("ot", ps.oldTier)
                put("nt", ps.newTier)
                put("ol", ps.oldLeagueName)
                put("nl", ps.newLeagueName)
                put("tv", ps.tvChangePct)
                put("sp", ps.sponsorChangePct)
                put("tb", ps.transferBudgetDeltaMillions)
                put("wb", ps.wageBudgetDeltaMillions)
                put("rd", ps.reputationDelta)
                put("md", ps.moraleDelta)
                put("wl", JSONArray(ps.playersWantingLeave))
                put("sm", ps.summary)
            })
        }
        put("pdiv", JSONArray().apply {
            c.pyramidDivisions.forEach { d ->
                put(JSONObject().apply {
                    put("sl", d.slug)
                    put("nm", d.name)
                    put("tr", d.tier)
                    put("etc", d.expectedTeamCount)
                    put("pr", d.playedRounds)
                    put("ttr", d.totalRounds)
                    put("tsn", d.topScorerName)
                    put("tsc", d.topScorerClub)
                    put("tsg", d.topScorerGoals)
                    put("ver", d.isVerifiedStructure)
                    put("rn", d.ruleNote)
                    put("lr", JSONArray(d.lastResults))
                    put("tb", JSONArray().apply {
                        d.table.forEach { r ->
                            put(JSONObject().apply {
                                put("c", r.clubName)
                                put("rt", r.rating)
                                put("p", r.played)
                                put("w", r.wins)
                                put("d", r.draws)
                                put("l", r.losses)
                                put("gf", r.gf)
                                put("ga", r.ga)
                                put("pts", r.points)
                                put("col", r.colorHex)
                                put("rs", r.isRealSource)
                            })
                        }
                    })
                    put("hs", JSONArray().apply {
                        d.history.forEach { h ->
                            put(JSONObject().apply {
                                put("s", h.season)
                                put("ch", h.champion)
                                put("pm", JSONArray(h.promoted))
                                put("rg", JSONArray(h.relegated))
                                put("pw", h.playoffWinner)
                                put("ts", h.topScorer)
                                put("tg", h.topScorerGoals)
                            })
                        }
                    })
                })
            }
        })
        // Phase 3 Competitions, League Cup, CWC, Registration & Calendar
        put("ctier", c.continentalTier)
        put("cfmt", c.continentalFormat)
        put("cscp", c.continentalSuperCupPlayed)
        put("cscw", c.continentalSuperCupWinner)
        put("qnc", c.qualifiedNextContinental)
        put("peids", JSONArray(c.postponedEventIds))
        put("sfr", JSONArray(c.scheduledFriendlies))
        put("lgcup", JSONObject().apply {
            put("n", c.leagueCup.name)
            put("en", c.leagueCup.enabled)
            put("ri", c.leagueCup.roundIndex)
            put("ch", c.leagueCup.championName)
            put("el", c.leagueCup.eliminated)
            put("fx", JSONArray().apply { c.leagueCup.fixtures.forEach { put(encodeFixture(it)) } })
        })
        put("cwc", JSONObject().apply {
            put("ny", c.clubWorldCup.nextYear)
            put("act", c.clubWorldCup.activeThisSeason)
            put("st", c.clubWorldCup.stage)
            put("w", c.clubWorldCup.winnerName)
            put("qc", JSONArray(c.clubWorldCup.qualifiedClubs))
            put("fx", JSONArray().apply { c.clubWorldCup.fixtures.forEach { put(encodeFixture(it)) } })
        })
        put("regs", JSONArray().apply {
            c.registrations.forEach { r ->
                put(JSONObject().apply {
                    put("k", r.competitionKey)
                    put("n", r.competitionName)
                    put("mp", r.maxPlayers)
                    put("mf", r.maxForeign)
                    put("dr", r.deadlineRound)
                    put("lk", r.isLocked)
                    put("ids", JSONArray(r.registeredPlayerIds))
                })
            }
        })
    }

    private fun decodeCompetitions(j: JSONObject): CompetitionsState {
        val cupJ = j.optJSONObject("cup") ?: JSONObject()
        val cupFx = mutableListOf<CupFixture>()
        cupJ.optJSONArray("fx")?.let { arr ->
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { cupFx.add(decodeFixture(it)) }
        }
        val supJ = j.optJSONObject("sup") ?: JSONObject()
        val contJ = j.optJSONObject("cont") ?: JSONObject()
        val koFx = mutableListOf<CupFixture>()
        contJ.optJSONArray("ko")?.let { arr ->
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { koFx.add(decodeFixture(it)) }
        }
        val groups = mutableListOf<List<ContinentalGroupRow>>()
        contJ.optJSONArray("gr")?.let { gArr ->
            for (i in 0 until gArr.length()) {
                val inner = gArr.optJSONArray(i) ?: continue
                val rows = mutableListOf<ContinentalGroupRow>()
                for (k in 0 until inner.length()) {
                    val rj = inner.optJSONObject(k) ?: continue
                    rows.add(
                        ContinentalGroupRow(
                            clubName = rj.optString("c"),
                            played = rj.optInt("p", 0),
                            wins = rj.optInt("w", 0),
                            draws = rj.optInt("d", 0),
                            losses = rj.optInt("l", 0),
                            gf = rj.optInt("gf", 0),
                            ga = rj.optInt("ga", 0),
                            points = rj.optInt("pts", 0),
                            isMine = rj.optBoolean("m", false),
                        )
                    )
                }
                groups.add(rows)
            }
        }
        val natJ = j.optJSONObject("nat") ?: JSONObject()
        return CompetitionsState(
            domesticCup = DomesticCupState(
                name = cupJ.optString("n", "الكأس المحلي"),
                roundIndex = cupJ.optInt("ri", 0),
                fixtures = cupFx,
                championName = cupJ.optString("ch"),
                eliminated = cupJ.optBoolean("el", false),
            ),
            superCup = SuperCupState(
                name = supJ.optString("n", "كأس السوبر"),
                homeName = supJ.optString("h"),
                awayName = supJ.optString("a"),
                homeGoals = supJ.optInt("hg", 0),
                awayGoals = supJ.optInt("ag", 0),
                played = supJ.optBoolean("p", false),
                winnerName = supJ.optString("w"),
            ),
            continental = ContinentalState(
                tournamentName = contJ.optString("n", "دوري أبطال أفريقيا"),
                stage = contJ.optString("st", "دور المجموعات"),
                matchday = contJ.optInt("md", 0),
                groups = groups,
                knockouts = koFx,
                myGroupIndex = contJ.optInt("mg", 0),
                championName = contJ.optString("ch"),
                eliminated = contJ.optBoolean("el", false),
                formatType = contJ.optString("ft", "GROUPS_16"),
                continentCode = contJ.optString("cc", "AFRICA"),
                tierCode = contJ.optInt("tc", 1),
                totalClubs = contJ.optInt("tot", 16),
                totalMatchdays = contJ.optInt("tmd", 6),
                potCount = contJ.optInt("pc", 4),
                awayGoalsRuleActive = contJ.optBoolean("ag_r", false),
                twoLegFinal = contJ.optBoolean("tlf", false),
                qualificationNote = contJ.optString("qn", ""),
                drawRestrictions = contJ.optJSONArray("dr").toStringList(),
                myOpponents = contJ.optJSONArray("opp").toStringList(),
                isUnverifiedList = contJ.optBoolean("uv", true),
                pots = buildList {
                    val pa = contJ.optJSONArray("pots") ?: return@buildList
                    for (i in 0 until pa.length()) {
                        val pj = pa.optJSONObject(i) ?: continue
                        add(CompetitionDrawPot(pj.optInt("pn", i + 1), pj.optJSONArray("cl").toStringList()))
                    }
                },
                leaguePhaseTable = buildList {
                    val ta = contJ.optJSONArray("lpt") ?: return@buildList
                    for (i in 0 until ta.length()) {
                        val rj = ta.optJSONObject(i) ?: continue
                        add(
                            ContinentalLeagueRow(
                                clubName = rj.optString("c"),
                                countryCode = rj.optString("cc"),
                                pot = rj.optInt("pot", 1),
                                played = rj.optInt("p", 0),
                                wins = rj.optInt("w", 0),
                                draws = rj.optInt("d", 0),
                                losses = rj.optInt("l", 0),
                                gf = rj.optInt("gf", 0),
                                ga = rj.optInt("ga", 0),
                                points = rj.optInt("pts", 0),
                                isMine = rj.optBoolean("m", false),
                            )
                        )
                    }
                },
                leaguePhaseFixtures = buildList {
                    val fa = contJ.optJSONArray("lpf") ?: return@buildList
                    for (i in 0 until fa.length()) {
                        val fj = fa.optJSONObject(i) ?: continue
                        add(
                            ContinentalPhaseFixture(
                                id = fj.optString("id"),
                                matchday = fj.optInt("md", 1),
                                homeClub = fj.optString("h"),
                                awayClub = fj.optString("a"),
                                isMyMatch = fj.optBoolean("m", false),
                                homeGoals = fj.optInt("hg", 0),
                                awayGoals = fj.optInt("ag", 0),
                                played = fj.optBoolean("pl", false),
                            )
                        )
                    }
                },
            ),
            nationalTeam = NationalTeamState(
                nationName = natJ.optString("n", "مصر"),
                fifaRank = natJ.optInt("rk", 33),
                stage = natJ.optString("st", "التصفيات القارية"),
                points = natJ.optInt("pts", 0),
                played = natJ.optInt("pl", 0),
                calledUpNames = natJ.optJSONArray("cu").toStringList(),
                recentResults = natJ.optJSONArray("rr").toStringList(),
            ),
            leagueTier = j.optInt("tier", 1),
            lastTierEvent = j.optString("te"),
            playoffPending = j.optBoolean("pp", false),
            playoffOpponent = j.optString("po"),
            trophies = j.optJSONArray("tr").toStringList(),
            pyramidVersion = j.optInt("pver", 0),
            pyramidCountryCode = j.optString("pcc", ""),
            lastPlayoffBracket = j.optJSONArray("pbr").toStringList(),
            lastPromotionSummary = j.optJSONObject("psum")?.let { ps ->
                PromotionImpactSummary(
                    isPromotion = ps.optBoolean("ip", true),
                    oldTier = ps.optInt("ot", 2),
                    newTier = ps.optInt("nt", 1),
                    oldLeagueName = ps.optString("ol"),
                    newLeagueName = ps.optString("nl"),
                    tvChangePct = ps.optInt("tv", 0),
                    sponsorChangePct = ps.optInt("sp", 0),
                    transferBudgetDeltaMillions = ps.optDouble("tb", 0.0),
                    wageBudgetDeltaMillions = ps.optDouble("wb", 0.0),
                    reputationDelta = ps.optInt("rd", 0),
                    moraleDelta = ps.optInt("md", 0),
                    playersWantingLeave = ps.optJSONArray("wl").toStringList(),
                    summary = ps.optString("sm"),
                )
            },
            pyramidDivisions = buildList {
                j.optJSONArray("pdiv")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val d = arr.optJSONObject(i) ?: continue
                        val rows = buildList {
                            d.optJSONArray("tb")?.let { tArr ->
                                for (k in 0 until tArr.length()) {
                                    val r = tArr.optJSONObject(k) ?: continue
                                    add(
                                        PyramidClubRow(
                                            clubName = r.optString("c"),
                                            rating = r.optInt("rt", 65),
                                            played = r.optInt("p", 0),
                                            wins = r.optInt("w", 0),
                                            draws = r.optInt("d", 0),
                                            losses = r.optInt("l", 0),
                                            gf = r.optInt("gf", 0),
                                            ga = r.optInt("ga", 0),
                                            points = r.optInt("pts", 0),
                                            colorHex = r.optLong("col", 0xFF39C6E6L),
                                            isRealSource = r.optBoolean("rs", false),
                                        )
                                    )
                                }
                            }
                        }
                        val hist = buildList {
                            d.optJSONArray("hs")?.let { hArr ->
                                for (k in 0 until hArr.length()) {
                                    val h = hArr.optJSONObject(k) ?: continue
                                    add(
                                        PyramidDivisionHistory(
                                            season = h.optInt("s", 1),
                                            champion = h.optString("ch"),
                                            promoted = h.optJSONArray("pm").toStringList(),
                                            relegated = h.optJSONArray("rg").toStringList(),
                                            playoffWinner = h.optString("pw"),
                                            topScorer = h.optString("ts"),
                                            topScorerGoals = h.optInt("tg", 0),
                                        )
                                    )
                                }
                            }
                        }
                        add(
                            PyramidDivisionState(
                                slug = d.optString("sl"),
                                name = d.optString("nm"),
                                tier = d.optInt("tr", 1),
                                expectedTeamCount = d.optInt("etc", 18),
                                playedRounds = d.optInt("pr", 0),
                                totalRounds = d.optInt("ttr", 34),
                                table = rows,
                                lastResults = d.optJSONArray("lr").toStringList(),
                                topScorerName = d.optString("tsn"),
                                topScorerClub = d.optString("tsc"),
                                topScorerGoals = d.optInt("tsg", 0),
                                history = hist,
                                isVerifiedStructure = d.optBoolean("ver", false),
                                ruleNote = d.optString("rn"),
                            )
                        )
                    }
                }
            },
            continentalTier = j.optInt("ctier", 1),
            continentalFormat = j.optString("cfmt", "GROUPS"),
            continentalSuperCupPlayed = j.optBoolean("cscp", false),
            continentalSuperCupWinner = j.optString("cscw", ""),
            qualifiedNextContinental = j.optString("qnc", ""),
            postponedEventIds = j.optJSONArray("peids").toStringList(),
            scheduledFriendlies = buildList {
                j.optJSONArray("sfr")?.let { arr ->
                    for (i in 0 until arr.length()) add(arr.optInt(i))
                }
            },
            leagueCup = j.optJSONObject("lgcup")?.let { lc ->
                val fx = buildList {
                    lc.optJSONArray("fx")?.let { arr ->
                        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(decodeFixture(it)) }
                    }
                }
                LeagueCupState(
                    name = lc.optString("n", "كأس الرابطة"),
                    enabled = lc.optBoolean("en", false),
                    roundIndex = lc.optInt("ri", 0),
                    fixtures = fx,
                    championName = lc.optString("ch"),
                    eliminated = lc.optBoolean("el", false),
                )
            } ?: LeagueCupState(),
            clubWorldCup = j.optJSONObject("cwc")?.let { cwc ->
                val fx = buildList {
                    cwc.optJSONArray("fx")?.let { arr ->
                        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(decodeFixture(it)) }
                    }
                }
                ClubWorldCupState(
                    nextYear = cwc.optInt("ny", 2029),
                    activeThisSeason = cwc.optBoolean("act", false),
                    stage = cwc.optString("st", "النسخة القادمة في 2029"),
                    qualifiedClubs = cwc.optJSONArray("qc").toStringList(),
                    fixtures = fx,
                    winnerName = cwc.optString("w"),
                )
            } ?: ClubWorldCupState(),
            registrations = buildList {
                j.optJSONArray("regs")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val r = arr.optJSONObject(i) ?: continue
                        add(
                            CompetitionRegistration(
                                competitionKey = r.optString("k"),
                                competitionName = r.optString("n"),
                                maxPlayers = r.optInt("mp", 25),
                                maxForeign = r.optInt("mf", 5),
                                registeredPlayerIds = r.optJSONArray("ids").toStringList(),
                                deadlineRound = r.optInt("dr", 6),
                                isLocked = r.optBoolean("lk", false),
                            )
                        )
                    }
                }
            },
        )
    }

    private fun decodeTactics(j: JSONObject?): TacticsConfig {
        if (j == null) return TacticsConfig()
        val rolesMap = LinkedHashMap<Int, String>()
        j.optJSONObject("roles")?.let { ro ->
            val keys = ro.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val slot = k.toIntOrNull() ?: continue
                rolesMap[slot] = ro.optString(k, "")
            }
        }
        val dutiesMap = LinkedHashMap<Int, String>()
        j.optJSONObject("duties")?.let { dObj ->
            val keys = dObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val slot = k.toIntOrNull() ?: continue
                dutiesMap[slot] = dObj.optString(k, "دعم")
            }
        }
        return TacticsConfig(
            mentality = j.optInt("m", 2),
            defStyle = j.optInt("def", 0),
            buildUp = j.optInt("build", 0),
            chanceCreate = j.optInt("chance", 0),
            defWidth = j.optInt("width", 5),
            defDepth = j.optInt("depth", 5),
            attWidth = j.optInt("awidth", 5),
            boxPlayers = j.optInt("box", 5),
            corners = j.optInt("corners", 2),
            freeKicks = j.optInt("free", 2),
            slotRoles = rolesMap,
            slotDuties = dutiesMap,
            penaltyTakerName = j.optString("pen_taker", ""),
            freeKickTakerName = j.optString("fk_taker", ""),
            cornerTakerName = j.optString("cor_taker", ""),
            cornerRoutine = j.optInt("cor_r", 0),
            freeKickRoutine = j.optInt("fk_r", 0),
        )
    }

    private fun encodeClubMgmt(cm: ClubManagementState): JSONObject = JSONObject().apply {
        put("tl", cm.trainingLevel)
        put("ml", cm.medicalLevel)
        put("tk", cm.ticketLevel)
        put("sp", JSONArray().apply {
            cm.sponsors.forEach { s ->
                put(JSONObject().apply {
                    put("n", s.name)
                    put("pm", s.perMatchIncome.toDouble())
                    put("bw", s.bonusOnWin)
                    put("rm", s.remainingMatches)
                })
            }
        })
        put("st", JSONArray().apply {
            cm.staff.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("r", m.role)
                    put("n", m.name)
                    put("l", m.level)
                    put("s", m.salary.toDouble())
                    put("b", m.bonusDesc)
                    put("sp", m.specialty)
                })
            }
        })
        put("ob", JSONArray().apply {
            cm.objectives.forEach { o ->
                put(JSONObject().apply {
                    put("id", o.id)
                    put("t", o.title)
                    put("d", o.targetDesc)
                    put("dl", o.deadlineRound)
                    put("rm", o.rewardMoney)
                    put("rt", o.rewardTrust)
                    put("p", o.progress)
                    put("tg", o.target)
                    put("c", o.completed)
                    put("cl", o.claimed)
                })
            }
        })
        put("jo", JSONArray().apply {
            cm.jobOffers.forEach { j ->
                put(JSONObject().apply {
                    put("id", j.id)
                    put("cn", j.clubName)
                    put("ln", j.leagueName)
                    put("ch", j.colorHex)
                    put("lu", j.logoUrl)
                    put("b", j.budget)
                    put("td", j.targetDesc)
                    put("sw", j.salaryPerWeek.toDouble())
                })
            }
        })
        put("aw", JSONArray().apply {
            cm.seasonAwards.forEach { a ->
                put(JSONObject().apply {
                    put("t", a.title)
                    put("w", a.winnerName)
                    put("d", a.detail)
                })
            }
        })
    }

    private fun decodeClubMgmt(j: JSONObject): ClubManagementState {
        val sponsors = buildList {
            j.optJSONArray("sp")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        SponsorDeal(
                            name = o.optString("n"),
                            perMatchIncome = o.optDouble("pm", 0.3).toFloat(),
                            bonusOnWin = o.optInt("bw", 1),
                            remainingMatches = o.optInt("rm", 10),
                        )
                    )
                }
            }
        }
        val staff = buildList {
            j.optJSONArray("st")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        StaffMember(
                            id = o.optString("id", "st_$i"),
                            role = o.optString("r"),
                            name = o.optString("n"),
                            level = o.optInt("l", 1),
                            salary = o.optDouble("s", 0.2).toFloat(),
                            bonusDesc = o.optString("b"),
                            specialty = o.optString("sp", ""),
                        )
                    )
                }
            }
        }
        val objectives = buildList {
            j.optJSONArray("ob")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        BoardObjective(
                            id = o.optString("id", "ob_$i"),
                            title = o.optString("t"),
                            targetDesc = o.optString("d"),
                            deadlineRound = o.optInt("dl", 30),
                            rewardMoney = o.optInt("rm", 3),
                            rewardTrust = o.optInt("rt", 8),
                            progress = o.optInt("p", 0),
                            target = o.optInt("tg", 1),
                            completed = o.optBoolean("c", false),
                            claimed = o.optBoolean("cl", false),
                        )
                    )
                }
            }
        }
        val offers = buildList {
            j.optJSONArray("jo")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        JobOffer(
                            id = o.optString("id", "jo_$i"),
                            clubName = o.optString("cn"),
                            leagueName = o.optString("ln"),
                            colorHex = o.optLong("ch", 0xFF10B981L),
                            logoUrl = o.optString("lu", ""),
                            budget = o.optInt("b", 20),
                            targetDesc = o.optString("td"),
                            salaryPerWeek = o.optDouble("sw", 0.5).toFloat(),
                        )
                    )
                }
            }
        }
        val awards = buildList {
            j.optJSONArray("aw")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        SeasonAward(
                            title = o.optString("t"),
                            winnerName = o.optString("w"),
                            detail = o.optString("d"),
                        )
                    )
                }
            }
        }
        return ClubManagementState(
            trainingLevel = j.optInt("tl", 1),
            medicalLevel = j.optInt("ml", 1),
            ticketLevel = j.optInt("tk", 1),
            sponsors = sponsors,
            staff = staff,
            objectives = objectives,
            jobOffers = offers,
            seasonAwards = awards,
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).map { optString(it, "") }
    }

    companion object {
        const val MAX_SLOTS = 9
        private const val SAVE_FILE_NAME = "save2.json"
        private const val SLOTS_INDEX_FILE = "slots_index.json"
        private const val PREFS_NAME = "promanager_prefs"
        private const val KEY_ACTIVE_SLOT = "active_slot_index"
    }
}
