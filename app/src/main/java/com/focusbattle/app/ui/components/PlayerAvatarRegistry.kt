package com.focusbattle.app.ui.components

import androidx.annotation.DrawableRes
import com.focusbattle.app.R

object PlayerAvatarRegistry {
    @DrawableRes
    fun avatarResFor(playerId: String): Int? = when (playerId) {
        "liv_alisson" -> R.drawable.avatar_alisson
        "liv_gravenberch" -> R.drawable.avatar_gravenberch
        "liv_robertson" -> R.drawable.avatar_robertson
        "liv_salah" -> R.drawable.avatar_salah
        "liv_trent" -> R.drawable.avatar_trent
        "liv_vandijk" -> R.drawable.avatar_vandijk
        else -> null // Remaining legends use distinct procedural LegendChibiAvatar portraits
    }
}
