package com.focusbattle.app.model

enum class Position(val code: String, val labelGr: String) {
    GK("GK", "Goalkeeper"),
    RB("RB", "Right Back"),
    CB("CB", "Center Back"),
    LB("LB", "Left Back"),
    CDM("CDM", "Defensive Mid"),
    CM("CM", "Central Mid"),
    CAM("CAM", "Attacking Mid"),
    RM("RM", "Right Mid"),
    LM("LM", "Left Mid"),
    RW("RW", "Right Wing"),
    LW("LW", "Left Wing"),
    CF("CF", "Center Forward"),
    ST("ST", "Striker")
}

data class Player(
    val id: String,
    val number: Int,
    val name: String,
    val shortName: String,
    val position: Position,
    val baseRating: Int,
    val pitchX: Float, // 0f (left) .. 1f (right)
    val pitchY: Float, // 0f (top/attack) .. 1f (bottom/goal)
    val minMinutesToScout: Int, // kept for compatibility
    val price: Int = 100
)

data class Team(
    val id: String,
    val name: String,
    val shortName: String,
    val city: String,
    val motto: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val accentColorHex: Long,
    val formation: String,
    val isAvailable: Boolean,
    val players: List<Player>
)

data class PlayerProgress(
    val playerId: String,
    val unlockedAtMillis: Long,
    val sessionsCompleted: Int = 1,
    val totalMinutes: Int = 0
) {
    val stars: Int
        get() = when {
            sessionsCompleted >= 6 -> 5
            sessionsCompleted >= 4 -> 4
            sessionsCompleted >= 3 -> 3
            sessionsCompleted >= 2 -> 2
            else -> 1
        }
}

data class SessionRecord(
    val id: String,
    val teamId: String,
    val playerId: String,
    val playerName: String,
    val durationMinutes: Int,
    val completed: Boolean, // false = Red Card (abandoned / left app)
    val timestampMillis: Long,
    val coinsEarned: Int
)

data class ActiveSessionInfo(
    val playerId: String,
    val playerName: String,
    val durationMinutes: Int,
    val endAtMillis: Long,
    val strictMode: Boolean
)

data class FocusBattleState(
    val selectedTeamId: String? = null,
    val customClubName: String? = null,
    val customClubColorHex: Long = 0xFFC8102E,
    val unlockedPlayers: Map<String, PlayerProgress> = emptyMap(),
    val history: List<SessionRecord> = emptyList(),
    val coins: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val strictMode: Boolean = true,
    val leagues: List<League> = emptyList(),
    val activeLeagueId: String? = null,
    val activeSession: ActiveSessionInfo? = null
) {
    val hasCreatedClub: Boolean
        get() = !customClubName.isNullOrBlank()

    val completedSessions: Int
        get() = history.count { it.completed }

    val redCards: Int
        get() = history.count { !it.completed }

    val totalFocusMinutes: Int
        get() = history.filter { it.completed }.sumOf { it.durationMinutes }
}

enum class GameMode {
    SINGLE_PLAYER,
    MULTIPLAYER
}

enum class AppTab(val labelGr: String) {
    FOCUS("Focus"),
    SQUAD("Squad"),
    MARKET("Market"),
    LEAGUE("League"),
    LEAGUE_CLUB("Club"),
    STATS("Stats")
}
