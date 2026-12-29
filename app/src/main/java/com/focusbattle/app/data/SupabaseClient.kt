package com.focusbattle.app.data

import android.content.Context
import com.focusbattle.app.model.League
import com.focusbattle.app.model.LeagueMatch
import com.focusbattle.app.model.LeagueMember
import com.focusbattle.app.model.MatchdayCadence
import com.focusbattle.app.model.TeamLineRatings
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.random.Random

/**
 * Lightweight Supabase Auth (Anonymous) + PostgREST client with zero heavy SDK dependencies.
 */
class SupabaseClient(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    var userId: String?
        get() = prefs.getString(KEY_UID, null)
        private set(value) = prefs.edit().putString(KEY_UID, value).apply()

    var accessToken: String?
        get() = prefs.getString(KEY_TOKEN, null)
        private set(value) = prefs.edit().putString(KEY_TOKEN, value).apply()

    private fun refreshToken(): String? = prefs.getString(KEY_REFRESH, null)

    private fun saveAuth(uid: String, token: String, refresh: String?) {
        prefs.edit()
            .putString(KEY_UID, uid)
            .putString(KEY_TOKEN, token)
            .apply { if (refresh != null) putString(KEY_REFRESH, refresh) }
            .apply()
    }

    suspend fun ensureSignedIn(nickname: String, coins: Int): Result<String> =
        withContext(Dispatchers.IO) {
            if (!SupabaseConfig.isConfigured) {
                return@withContext Result.failure(IllegalStateException("Supabase not configured"))
            }
            val existingUid = userId
            val existingToken = accessToken
            if (existingUid != null && existingToken != null) {
                return@withContext Result.success(existingUid)
            }

            // Anonymous sign-in via GoTrue REST API
            runCatching {
                val body = JsonObject().apply {
                    add("data", JsonObject().apply { addProperty("nickname", nickname) })
                }
                val resp = request(
                    method = "POST",
                    path = "/auth/v1/signup",
                    jsonBody = body.toString(),
                    authToken = null
                )
                val root = JsonParser.parseString(resp).asJsonObject
                val token = root.get("access_token")?.asString
                    ?: error("Missing access_token in Supabase anonymous sign-in response")
                val refresh = root.get("refresh_token")?.asString
                val uid = root.getAsJsonObject("user")?.get("id")?.asString
                    ?: error("Missing user.id in Supabase anonymous sign-in response")
                saveAuth(uid, token, refresh)
                upsertProfile(uid, nickname, coins)
                uid
            }
        }

    suspend fun upsertProfile(uid: String, nickname: String, coins: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val row = JsonObject().apply {
                    addProperty("id", uid)
                    addProperty("nickname", nickname)
                    addProperty("coins", coins)
                }
                request(
                    method = "POST",
                    path = "/rest/v1/profiles",
                    jsonBody = row.toString(),
                    preferHeader = "resolution=merge-duplicates,return=minimal"
                )
                Unit
            }
        }

    suspend fun createOnlineLeague(
        name: String,
        cadence: MatchdayCadence,
        clubName: String,
        clubColorHex: Long,
        startingBudget: Int,
        starterPlayerIds: List<String>
    ): Result<League> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = userId ?: error("Not signed in")
            val code = generateCode()
            val leagueBody = JsonObject().apply {
                addProperty("name", name.trim().ifEmpty { "Focus League" })
                addProperty("invite_code", code)
                addProperty("cadence", cadence.name)
                addProperty("starting_budget", startingBudget)
                addProperty("current_matchday", 1)
                addProperty("total_matchdays", 1)
                addProperty("creator_id", uid)
            }
            val createdJson = request(
                method = "POST",
                path = "/rest/v1/leagues",
                jsonBody = leagueBody.toString(),
                preferHeader = "return=representation"
            )
            val createdRow = JsonParser.parseString(createdJson).asJsonArray[0].asJsonObject
            val leagueId = createdRow.get("id").asString

            joinLeagueRow(
                leagueId = leagueId,
                uid = uid,
                clubName = clubName,
                clubColorHex = clubColorHex,
                starterPlayerIds = starterPlayerIds
            )
            fetchLeagueById(leagueId)
        }
    }

    suspend fun joinLeagueByCode(
        inviteCode: String,
        clubName: String,
        clubColorHex: Long,
        starterPlayerIds: List<String>
    ): Result<League> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = userId ?: error("Not signed in")
            val encoded = URLEncoder.encode(inviteCode.trim().uppercase(), "UTF-8")
            val raw = request(
                method = "GET",
                path = "/rest/v1/leagues?invite_code=eq.$encoded&select=*"
            )
            val arr = JsonParser.parseString(raw).asJsonArray
            if (arr.size() == 0) error("No league found with code $inviteCode")
            val leagueId = arr[0].asJsonObject.get("id").asString
            joinLeagueRow(
                leagueId = leagueId,
                uid = uid,
                clubName = clubName,
                clubColorHex = clubColorHex,
                starterPlayerIds = starterPlayerIds
            )
            fetchLeagueById(leagueId)
        }
    }

    suspend fun fetchMyLeagues(): Result<List<League>> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = userId ?: error("Not signed in")
            val rawMembers = request(
                method = "GET",
                path = "/rest/v1/league_members?user_id=eq.$uid&select=league_id"
            )
            val arr = JsonParser.parseString(rawMembers).asJsonArray
            val ids = arr.map { it.asJsonObject.get("league_id").asString }.distinct()
            ids.map { fetchLeagueById(it) }
        }
    }

    suspend fun fetchProfileCoins(): Result<Int?> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = userId ?: error("Not signed in")
            val raw = request("GET", "/rest/v1/profiles?id=eq.$uid&select=coins")
            val arr = JsonParser.parseString(raw).asJsonArray
            if (arr.size() > 0) arr[0].asJsonObject.get("coins")?.asInt else null
        }
    }

    suspend fun syncProfileCoins(coins: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = userId ?: error("Not signed in")
            val patch = JsonObject().apply { addProperty("coins", coins) }
            request(
                method = "PATCH",
                path = "/rest/v1/profiles?id=eq.$uid",
                jsonBody = patch.toString(),
                preferHeader = "return=minimal"
            )
            Unit
        }
    }

    suspend fun saveOnlineSchedule(
        leagueId: String,
        matches: List<LeagueMatch>,
        totalMatchdays: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val rows = JsonArray().apply {
                matches.forEach { m ->
                    add(JsonObject().apply {
                        addProperty("id", "${leagueId}_${m.id}")
                        addProperty("league_id", leagueId)
                        addProperty("matchday", m.matchday)
                        addProperty("home_user_id", m.homeId)
                        addProperty("away_user_id", m.awayId)
                        addProperty("home_name", m.homeName)
                        addProperty("away_name", m.awayName)
                    })
                }
            }
            if (rows.size() > 0) {
                request(
                    method = "POST",
                    path = "/rest/v1/league_matches",
                    jsonBody = rows.toString(),
                    preferHeader = "resolution=merge-duplicates,return=minimal"
                )
            }
            val patch = JsonObject().apply {
                addProperty("total_matchdays", totalMatchdays)
                addProperty("current_matchday", 1)
            }
            request(
                method = "PATCH",
                path = "/rest/v1/leagues?id=eq.$leagueId",
                jsonBody = patch.toString(),
                preferHeader = "return=minimal"
            )
            Unit
        }
    }

    suspend fun saveMatchdayResults(
        league: League,
        playedMatchday: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val rows = JsonArray().apply {
                league.matches.filter { it.matchday == playedMatchday && it.isPlayed }.forEach { m ->
                    val hr = m.homeRatings
                    val ar = m.awayRatings
                    val dbId = if (m.id.startsWith(league.id)) m.id else "${league.id}_${m.id}"
                    add(JsonObject().apply {
                        addProperty("id", dbId)
                        addProperty("league_id", league.id)
                        addProperty("matchday", m.matchday)
                        addProperty("home_user_id", m.homeId)
                        addProperty("away_user_id", m.awayId)
                        addProperty("home_name", m.homeName)
                        addProperty("away_name", m.awayName)
                        addProperty("home_goals", m.homeGoals)
                        addProperty("away_goals", m.awayGoals)
                        if (hr != null) {
                            addProperty("home_att", hr.att)
                            addProperty("home_mid", hr.mid)
                            addProperty("home_def", hr.def)
                            addProperty("home_focus_boost", hr.focusBoost)
                        }
                        if (ar != null) {
                            addProperty("away_att", ar.att)
                            addProperty("away_mid", ar.mid)
                            addProperty("away_def", ar.def)
                            addProperty("away_focus_boost", ar.focusBoost)
                        }
                    })
                }
            }
            if (rows.size() > 0) {
                request(
                    method = "POST",
                    path = "/rest/v1/league_matches",
                    jsonBody = rows.toString(),
                    preferHeader = "resolution=merge-duplicates,return=minimal"
                )
            }
            // Update standings for members
            league.members.forEach { m ->
                val patch = JsonObject().apply {
                    addProperty("played", m.played)
                    addProperty("wins", m.wins)
                    addProperty("draws", m.draws)
                    addProperty("losses", m.losses)
                    addProperty("goals_for", m.goalsFor)
                    addProperty("goals_against", m.goalsAgainst)
                    addProperty("matchday_focus_minutes", m.matchdayFocusMinutes)
                }
                runCatching {
                    request(
                        method = "PATCH",
                        path = "/rest/v1/league_members?league_id=eq.${league.id}&user_id=eq.${m.id}",
                        jsonBody = patch.toString(),
                        preferHeader = "return=minimal"
                    )
                }
            }
            val leaguePatch = JsonObject().apply {
                addProperty("current_matchday", league.currentMatchday)
            }
            runCatching {
                request(
                    method = "PATCH",
                    path = "/rest/v1/leagues?id=eq.${league.id}",
                    jsonBody = leaguePatch.toString(),
                    preferHeader = "return=minimal"
                )
            }
            Unit
        }
    }

    suspend fun syncFocusToLeague(
        leagueId: String,
        newMatchdayMinutes: Int,
        newTotalMinutes: Int,
        newCoins: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = userId ?: error("Not signed in")
            val patch = JsonObject().apply {
                addProperty("matchday_focus_minutes", newMatchdayMinutes)
                addProperty("total_focus_minutes", newTotalMinutes)
            }
            request(
                method = "PATCH",
                path = "/rest/v1/league_members?league_id=eq.$leagueId&user_id=eq.$uid",
                jsonBody = patch.toString(),
                preferHeader = "return=minimal"
            )
            val profilePatch = JsonObject().apply { addProperty("coins", newCoins) }
            request(
                method = "PATCH",
                path = "/rest/v1/profiles?id=eq.$uid",
                jsonBody = profilePatch.toString(),
                preferHeader = "return=minimal"
            )
            Unit
        }
    }

    suspend fun syncLeagueSquadPurchase(
        leagueId: String,
        unlockedIds: List<String>,
        newCoins: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = userId ?: error("Not signed in")
            val patch = JsonObject().apply {
                add("unlocked_player_ids", gson.toJsonTree(unlockedIds))
            }
            request(
                method = "PATCH",
                path = "/rest/v1/league_members?league_id=eq.$leagueId&user_id=eq.$uid",
                jsonBody = patch.toString(),
                preferHeader = "return=minimal"
            )
            val profilePatch = JsonObject().apply { addProperty("coins", newCoins) }
            request(
                method = "PATCH",
                path = "/rest/v1/profiles?id=eq.$uid",
                jsonBody = profilePatch.toString(),
                preferHeader = "return=minimal"
            )
            Unit
        }
    }

    private fun joinLeagueRow(
        leagueId: String,
        uid: String,
        clubName: String,
        clubColorHex: Long,
        starterPlayerIds: List<String>
    ) {
        val body = JsonObject().apply {
            addProperty("league_id", leagueId)
            addProperty("user_id", uid)
            addProperty("club_name", clubName.trim().ifEmpty { "My League FC" })
            addProperty("club_color_hex", clubColorHex)
            add("unlocked_player_ids", gson.toJsonTree(starterPlayerIds))
        }
        request(
            method = "POST",
            path = "/rest/v1/league_members",
            jsonBody = body.toString(),
            preferHeader = "resolution=merge-duplicates,return=minimal"
        )
    }

    private fun fetchLeagueById(leagueId: String): League {
        val myUid = userId
        val leagueRaw = request("GET", "/rest/v1/leagues?id=eq.$leagueId&select=*")
        val lObj = JsonParser.parseString(leagueRaw).asJsonArray[0].asJsonObject

        val membersRaw = request("GET", "/rest/v1/league_members?league_id=eq.$leagueId&select=*")
        val membersArr = JsonParser.parseString(membersRaw).asJsonArray
        val members = membersArr.map { el ->
            val o = el.asJsonObject
            val uid = o.get("user_id").asString
            val unlocked = o.getAsJsonArray("unlocked_player_ids")
                ?.map { it.asString } ?: emptyList()
            LeagueMember(
                id = uid,
                name = o.get("club_name").asString,
                isUser = uid == myUid,
                budget = lObj.get("starting_budget").asInt,
                unlockedPlayerIds = unlocked,
                matchdayFocusMinutes = o.get("matchday_focus_minutes").asInt,
                totalFocusMinutes = o.get("total_focus_minutes").asInt,
                played = o.get("played").asInt,
                wins = o.get("wins").asInt,
                draws = o.get("draws").asInt,
                losses = o.get("losses").asInt,
                goalsFor = o.get("goals_for").asInt,
                goalsAgainst = o.get("goals_against").asInt
            )
        }

        val matchesRaw = request("GET", "/rest/v1/league_matches?league_id=eq.$leagueId&select=*")
        val matchesArr = JsonParser.parseString(matchesRaw).asJsonArray
        val matches = matchesArr.map { el ->
            val o = el.asJsonObject
            val hg = if (o.get("home_goals")?.isJsonNull == false) o.get("home_goals").asInt else null
            val ag = if (o.get("away_goals")?.isJsonNull == false) o.get("away_goals").asInt else null
            val hR = if (o.get("home_att")?.isJsonNull == false) {
                TeamLineRatings(
                    att = o.get("home_att").asInt,
                    mid = o.get("home_mid").asInt,
                    def = o.get("home_def").asInt,
                    overall = ((o.get("home_att").asInt + o.get("home_mid").asInt + o.get("home_def").asInt) / 3),
                    focusBoost = o.get("home_focus_boost")?.asInt ?: 0
                )
            } else null
            val aR = if (o.get("away_att")?.isJsonNull == false) {
                TeamLineRatings(
                    att = o.get("away_att").asInt,
                    mid = o.get("away_mid").asInt,
                    def = o.get("away_def").asInt,
                    overall = ((o.get("away_att").asInt + o.get("away_mid").asInt + o.get("away_def").asInt) / 3),
                    focusBoost = o.get("away_focus_boost")?.asInt ?: 0
                )
            } else null
            LeagueMatch(
                id = o.get("id").asString,
                matchday = o.get("matchday").asInt,
                homeId = o.get("home_user_id").asString,
                awayId = o.get("away_user_id").asString,
                homeName = o.get("home_name").asString,
                awayName = o.get("away_name").asString,
                homeGoals = hg,
                awayGoals = ag,
                homeRatings = hR,
                awayRatings = aR
            )
        }

        val myMember = membersArr.firstOrNull { it.asJsonObject.get("user_id").asString == myUid }?.asJsonObject
        val cadenceName = lObj.get("cadence").asString
        val cadence = MatchdayCadence.entries.firstOrNull { it.name == cadenceName }
            ?: MatchdayCadence.WEEKLY

        return League(
            id = lObj.get("id").asString,
            name = lObj.get("name").asString,
            inviteCode = lObj.get("invite_code").asString,
            cadence = cadence,
            startingBudget = lObj.get("starting_budget").asInt,
            userClubName = myMember?.get("club_name")?.asString ?: "My League FC",
            userClubColorHex = myMember?.get("club_color_hex")?.asLong ?: 0xFF1D3C87,
            currentMatchday = lObj.get("current_matchday").asInt,
            totalMatchdays = lObj.get("total_matchdays").asInt,
            members = members,
            matches = matches
        )
    }

    private fun request(
        method: String,
        path: String,
        jsonBody: String? = null,
        preferHeader: String? = null,
        authToken: String? = accessToken
    ): String {
        val url = URL(SupabaseConfig.SUPABASE_URL.trimEnd('/') + path)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
            setRequestProperty("Content-Type", "application/json")
            if (!authToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $authToken")
            }
            if (!preferHeader.isNullOrBlank()) {
                setRequestProperty("Prefer", preferHeader)
            }
            if (jsonBody != null) {
                doOutput = true
            }
        }
        if (jsonBody != null) {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(jsonBody) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.let { s ->
            BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() }
        }.orEmpty()
        conn.disconnect()
        if (code !in 200..299) {
            error("Supabase HTTP $code: $text")
        }
        return text
    }

    private fun generateCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    companion object {
        private const val PREFS_NAME = "focus_battle_supabase_auth"
        private const val KEY_UID = "uid"
        private const val KEY_TOKEN = "access_token"
        private const val KEY_REFRESH = "refresh_token"
    }
}
