package com.focusbattle.app.data

import com.focusbattle.app.model.League
import com.focusbattle.app.model.LeagueMatch
import com.focusbattle.app.model.LeagueMember
import com.focusbattle.app.model.MatchdayCadence
import com.focusbattle.app.model.Player
import com.focusbattle.app.model.Position
import com.focusbattle.app.model.TeamLineRatings
import java.util.UUID
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.random.Random

object MatchEngine {

    private const val DEFAULT_ROOKIE_OVR = 65
    const val KICKOFF_HOUR = 22 // 22:00 every matchday!

    /**
     * Computes the next scheduled kickoff timestamp at 22:00 local time
     * based on the league's cadence (1, 3, or 7 days).
     */
    fun computeNextKickoffMillis(
        cadence: MatchdayCadence,
        fromMillis: Long = System.currentTimeMillis()
    ): Long {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = fromMillis
            set(java.util.Calendar.HOUR_OF_DAY, KICKOFF_HOUR)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        if (cadence == MatchdayCadence.DAILY) {
            if (cal.timeInMillis <= fromMillis) {
                cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
            }
        } else {
            cal.add(java.util.Calendar.DAY_OF_YEAR, cadence.days)
        }
        return cal.timeInMillis
    }

    private val ATT_POS = setOf(Position.LW, Position.RW, Position.CF, Position.ST)
    private val MID_POS = setOf(Position.CDM, Position.CM, Position.CAM, Position.LM, Position.RM)
    private val DEF_POS = setOf(Position.LB, Position.CB, Position.RB, Position.GK)

    private val BOT_NAMES = listOf(
        "Athena Strikers",
        "Kop Legends",
        "Nordic Press",
        "Midnight FC",
        "Focus Athletic",
        "Tempo United",
        "Derby Hustlers"
    )

    /**
     * Computes fair ATT / MID / DEF / OVR line ratings from a member's unlocked squad
     * plus a capped Focus Boost (every 15 min of focus = +1 OVR across all lines, max +8).
     */
    fun computeRatings(member: LeagueMember, allPlayers: List<Player>): TeamLineRatings {
        val map = allPlayers.associateBy { it.id }
        val owned = member.unlockedPlayerIds.mapNotNull { map[it] }

        val bestAtt = owned.filter { it.position in ATT_POS }
            .sortedByDescending { it.baseRating }.take(3).map { it.baseRating }
        val bestMid = owned.filter { it.position in MID_POS }
            .sortedByDescending { it.baseRating }.take(3).map { it.baseRating }
        val bestDef = owned.filter { it.position in DEF_POS }
            .sortedByDescending { it.baseRating }.take(5).map { it.baseRating }

        fun paddedAvg(values: List<Int>, slots: Int): Int {
            val padded = values + List((slots - values.size).coerceAtLeast(0)) { DEFAULT_ROOKIE_OVR }
            return padded.average().roundToInt()
        }

        val att = paddedAvg(bestAtt, 3)
        val mid = paddedAvg(bestMid, 3)
        val def = paddedAvg(bestDef, 5)
        val overall = ((att * 3 + mid * 3 + def * 5) / 11.0).roundToInt()
        val focusBoost = (member.matchdayFocusMinutes / 15).coerceIn(0, 8)

        return TeamLineRatings(
            att = att,
            mid = mid,
            def = def,
            overall = overall,
            focusBoost = focusBoost
        )
    }

    /**
     * Poisson sampling around expected goals (fair, realistic football scores).
     */
    private fun sampleGoals(lambda: Double, random: Random): Int {
        val safeLambda = lambda.coerceIn(0.25, 4.8)
        val limit = exp(-safeLambda)
        var k = 0
        var p = 1.0
        do {
            k++
            p *= random.nextDouble()
        } while (p > limit && k < 7)
        return (k - 1).coerceIn(0, 6)
    }

    fun simulateMatch(
        match: LeagueMatch,
        home: LeagueMember,
        away: LeagueMember,
        allPlayers: List<Player>,
        random: Random = Random.Default
    ): LeagueMatch {
        val hR = computeRatings(home, allPlayers)
        val aR = computeRatings(away, allPlayers)

        // Effective Attack vs Opponent Defense + Midfield control + Focus Boost
        val edgeHome = (hR.att + hR.mid * 0.35 + hR.focusBoost) -
            (aR.def + aR.mid * 0.25 + aR.focusBoost)
        val edgeAway = (aR.att + aR.mid * 0.35 + aR.focusBoost) -
            (hR.def + hR.mid * 0.25 + hR.focusBoost)

        val homeXg = 1.25 + edgeHome * 0.11
        val awayXg = 1.15 + edgeAway * 0.11 // slight home advantage

        return match.copy(
            homeGoals = sampleGoals(homeXg, random),
            awayGoals = sampleGoals(awayXg, random),
            homeRatings = hR,
            awayRatings = aR
        )
    }

    fun createLeague(
        name: String,
        cadence: MatchdayCadence,
        userClubName: String,
        userClubColorHex: Long = 0xFF1D3C87,
        botCount: Int,
        startingBudget: Int,
        allPlayers: List<Player>,
        customCode: String? = null
    ): League {
        val code = (customCode ?: generateInviteCode()).uppercase().take(6)
        val starters = allPlayers.filter { it.baseRating in 84..86 }.shuffled()

        // Fair start: user starts with 2 starter players + startingBudget to buy more!
        val userStarters = starters.take(2).map { it.id }
        val userMember = LeagueMember(
            id = "user",
            name = userClubName.ifBlank { "My Club" },
            isUser = true,
            budget = startingBudget,
            unlockedPlayerIds = userStarters
        )

        val bots = (0 until botCount.coerceIn(3, 7)).map { i ->
            val botName = BOT_NAMES.getOrElse(i) { "Bot Club ${i + 1}" }
            val botPool = starters.drop(2 + i * 2).take(3).map { it.id }
            LeagueMember(
                id = "bot_$i",
                name = botName,
                isUser = false,
                budget = startingBudget,
                unlockedPlayerIds = botPool,
                matchdayFocusMinutes = Random.nextInt(15, 75),
                totalFocusMinutes = Random.nextInt(25, 120)
            )
        }

        val members = listOf(userMember) + bots
        val matches = generateRoundRobin(members)
        val totalMatchdays = matches.maxOfOrNull { it.matchday } ?: 1

        return League(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifEmpty { "Focus League" },
            inviteCode = code,
            cadence = cadence,
            startingBudget = startingBudget,
            userClubName = userClubName.ifBlank { "My League FC" },
            userClubColorHex = userClubColorHex,
            currentMatchday = 1,
            totalMatchdays = totalMatchdays,
            nextMatchdayAtMillis = computeNextKickoffMillis(cadence),
            members = members,
            matches = matches
        )
    }

    fun generateRoundRobinPublic(members: List<LeagueMember>): List<LeagueMatch> =
        generateRoundRobin(members)

    private fun generateRoundRobin(members: List<LeagueMember>): List<LeagueMatch> {
        val ids = members.map { it.id }.toMutableList()
        if (ids.size % 2 != 0) ids.add("BYE")
        val memberMap = members.associateBy { it.id }

        val rounds = ids.size - 1
        val half = ids.size / 2
        val result = mutableListOf<LeagueMatch>()
        val rotating = ids.toMutableList()

        for (round in 1..rounds) {
            for (i in 0 until half) {
                val a = rotating[i]
                val b = rotating[rotating.size - 1 - i]
                if (a != "BYE" && b != "BYE") {
                    val homeId = if (round % 2 == 0) b else a
                    val awayId = if (round % 2 == 0) a else b
                    result.add(
                        LeagueMatch(
                            id = "md${round}_${homeId}_$awayId",
                            matchday = round,
                            homeId = homeId,
                            awayId = awayId,
                            homeName = memberMap[homeId]?.name ?: homeId,
                            awayName = memberMap[awayId]?.name ?: awayId
                        )
                    )
                }
            }
            // Rotate all except index 0
            val last = rotating.removeAt(rotating.lastIndex)
            rotating.add(1, last)
        }
        return result
    }

    /**
     * Simulates all unplayed matches of the league's current matchday, updates standings,
     * grants bots a realistic next-round focus + occasional signing, and advances matchday.
     */
    fun playCurrentMatchday(league: League, allPlayers: List<Player>): Pair<League, LeagueMatch?> {
        val md = league.currentMatchday
        val memberMap = league.members.associateBy { it.id }.toMutableMap()
        var userPlayedMatch: LeagueMatch? = null

        val updatedMatches = league.matches.map { m ->
            if (m.matchday == md && !m.isPlayed) {
                val h = memberMap[m.homeId]
                val a = memberMap[m.awayId]
                if (h != null && a != null) {
                    val played = simulateMatch(m, h, a, allPlayers)
                    val hg = played.homeGoals ?: 0
                    val ag = played.awayGoals ?: 0

                    memberMap[h.id] = h.copy(
                        played = h.played + 1,
                        wins = h.wins + if (hg > ag) 1 else 0,
                        draws = h.draws + if (hg == ag) 1 else 0,
                        losses = h.losses + if (hg < ag) 1 else 0,
                        goalsFor = h.goalsFor + hg,
                        goalsAgainst = h.goalsAgainst + ag
                    )
                    memberMap[a.id] = a.copy(
                        played = a.played + 1,
                        wins = a.wins + if (ag > hg) 1 else 0,
                        draws = a.draws + if (ag == hg) 1 else 0,
                        losses = a.losses + if (ag < hg) 1 else 0,
                        goalsFor = a.goalsFor + ag,
                        goalsAgainst = a.goalsAgainst + hg
                    )
                    if (h.isUser || a.isUser) userPlayedMatch = played
                    played
                } else m
            } else m
        }

        // Prepare next matchday: bots gain realistic focus & occasionally buy a legend with their budget
        val nextMembers = league.members.map { orig ->
            val updated = memberMap[orig.id] ?: orig
            if (updated.isUser) {
                updated.copy(matchdayFocusMinutes = 0)
            } else {
                val nextFocus = Random.nextInt(15, 75)
                val earnedBudget = nextFocus * 2
                var newBudget = updated.budget + earnedBudget
                val ownedSet = updated.unlockedPlayerIds.toMutableList()
                val affordable = allPlayers.filter { it.id !in ownedSet && it.price <= newBudget }
                if (affordable.isNotEmpty() && Random.nextDouble() < 0.7) {
                    val pick = affordable.maxByOrNull { it.baseRating }
                    if (pick != null) {
                        ownedSet.add(pick.id)
                        newBudget -= pick.price
                    }
                }
                updated.copy(
                    budget = newBudget,
                    unlockedPlayerIds = ownedSet,
                    matchdayFocusMinutes = nextFocus,
                    totalFocusMinutes = updated.totalFocusMinutes + nextFocus
                )
            }
        }

        val nextMd = (md + 1).coerceAtMost(league.totalMatchdays + 1)
        val updatedLeague = league.copy(
            currentMatchday = nextMd,
            nextMatchdayAtMillis = computeNextKickoffMillis(league.cadence),
            members = nextMembers,
            matches = updatedMatches
        )
        return updatedLeague to userPlayedMatch
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }
}
