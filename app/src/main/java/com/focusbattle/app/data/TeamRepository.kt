package com.focusbattle.app.data

import com.focusbattle.app.model.Player
import com.focusbattle.app.model.Position
import com.focusbattle.app.model.Team

object TeamRepository {

    /**
     * 11 default starter players (all OVR 65) so every team starts with a complete
     * 4-3-3 XI and zero empty positions from day one.
     */
    val starterSquad: List<Player> = listOf(
        Player("starter_lw", 11, "Rookie LW", "Rookie", Position.LW, 65, 0.19f, 0.17f, 5, 0),
        Player("starter_st", 9, "Rookie ST", "Rookie", Position.ST, 65, 0.50f, 0.13f, 5, 0),
        Player("starter_rw", 7, "Rookie RW", "Rookie", Position.RW, 65, 0.81f, 0.17f, 5, 0),
        Player("starter_cm1", 8, "Rookie CM", "Rookie", Position.CM, 65, 0.25f, 0.41f, 5, 0),
        Player("starter_cdm", 6, "Rookie CDM", "Rookie", Position.CDM, 65, 0.50f, 0.48f, 5, 0),
        Player("starter_cm2", 10, "Rookie CM", "Rookie", Position.CM, 65, 0.75f, 0.41f, 5, 0),
        Player("starter_lb", 3, "Rookie LB", "Rookie", Position.LB, 65, 0.14f, 0.67f, 5, 0),
        Player("starter_cb1", 4, "Rookie CB", "Rookie", Position.CB, 65, 0.38f, 0.71f, 5, 0),
        Player("starter_cb2", 5, "Rookie CB", "Rookie", Position.CB, 65, 0.62f, 0.71f, 5, 0),
        Player("starter_rb", 2, "Rookie RB", "Rookie", Position.RB, 65, 0.86f, 0.67f, 5, 0),
        Player("starter_gk", 1, "Rookie GK", "Rookie", Position.GK, 65, 0.50f, 0.89f, 5, 0)
    )

    val allPlayers: List<Player> by lazy {
        AllPlayersCatalog.players
            .sortedWith(compareBy({ it.price }, { it.baseRating }, { it.name }))
    }

    fun buildCustomClub(name: String, primaryColorHex: Long): Team {
        val trimmed = name.trim().ifEmpty { "My Club" }
        val lettersOnly = trimmed.filter { it.isLetterOrDigit() }
        val initials = lettersOnly.take(3).uppercase().ifEmpty { "MFC" }
        return Team(
            id = "custom_club",
            name = trimmed,
            shortName = initials,
            city = "Dream Squad",
            motto = "Earn Points • Sign Legends",
            primaryColorHex = primaryColorHex,
            secondaryColorHex = 0xFFFFFFFF,
            accentColorHex = 0xFFFFFFFF,
            formation = "4-3-3",
            isAvailable = true,
            players = allPlayers
        )
    }

    val clubColorOptions: List<Long> = listOf(
        0xFFC8102E, // Red
        0xFF1D3C87, // Royal Blue
        0xFF1A1A1A, // Black
        0xFFA50044, // Burgundy
        0xFF1B6B45, // Emerald
        0xFF004170, // Navy
        0xFF034694  // Classic Blue
    )
}
