package com.focusbattle.app.model

enum class MatchdayCadence(val labelGr: String, val days: Int) {
    DAILY("Daily", 1),
    EVERY_3_DAYS("3 Days", 3),
    WEEKLY("Weekly", 7)
}

data class TeamLineRatings(
    val att: Int,
    val mid: Int,
    val def: Int,
    val overall: Int,
    val focusBoost: Int
)

data class LeagueMember(
    val id: String,
    val name: String,
    val isUser: Boolean,
    val budget: Int,
    val unlockedPlayerIds: List<String>,
    val matchdayFocusMinutes: Int = 0,
    val totalFocusMinutes: Int = 0,
    val played: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0
) {
    val points: Int
        get() = wins * 3 + draws

    val goalDiff: Int
        get() = goalsFor - goalsAgainst
}

data class LeagueMatch(
    val id: String,
    val matchday: Int,
    val homeId: String,
    val awayId: String,
    val homeName: String,
    val awayName: String,
    val homeGoals: Int? = null,
    val awayGoals: Int? = null,
    val homeRatings: TeamLineRatings? = null,
    val awayRatings: TeamLineRatings? = null
) {
    val isPlayed: Boolean
        get() = homeGoals != null && awayGoals != null
}

data class League(
    val id: String,
    val name: String,
    val inviteCode: String,
    val cadence: MatchdayCadence,
    val startingBudget: Int,
    val userClubName: String = "My League FC",
    val userClubColorHex: Long = 0xFF1D3C87,
    val currentMatchday: Int = 1,
    val totalMatchdays: Int = 1,
    val nextMatchdayAtMillis: Long = 0L,
    val members: List<LeagueMember>,
    val matches: List<LeagueMatch>
)
