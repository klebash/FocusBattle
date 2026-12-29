package com.focusbattle.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.focusbattle.app.model.Team

/**
 * Fixed clean Blue & White app palette with classic green football pitch.
 * Only the club crest and player jerseys adopt the user's chosen club color.
 */
object StadiumColors {
    val AppBlue = Color(0xFF1565C0)
    val AppBlueDark = Color(0xFF0D47A1)
    val PureWhite = Color(0xFFFFFFFF)

    val NightBg = Color(0xFFF6F9FD)
    val CardBg = Color(0xFFFFFFFF)
    val CardElevated = Color(0xFFEDF3FA)
    val CardBorder = Color(0xFFD3E0EE)
    val TextPrimary = Color(0xFF142233)
    val TextSecondary = Color(0xFF52667D)
    val TextMuted = Color(0xFF889BB0)

    // Classic mowed green football pitch (always green!)
    val PitchLight = Color(0xFF2E8B4B)
    val PitchDark = Color(0xFF25753F)
    val PitchLine = Color(0xDDFFFFFF)

    // Semantic aliases
    val Gold = Color(0xFF1565C0)
    val Success = Color(0xFF2E8B4B)
    val RedCard = Color(0xFFD32F2F)
    val LiverpoolRed = Color(0xFFC8102E)
}

@Composable
fun FocusBattleTheme(
    team: Team? = null,
    content: @Composable () -> Unit
) {
    val colorScheme = lightColorScheme(
        primary = StadiumColors.AppBlue,
        onPrimary = StadiumColors.PureWhite,
        secondary = StadiumColors.PureWhite,
        onSecondary = StadiumColors.AppBlue,
        tertiary = StadiumColors.AppBlueDark,
        background = StadiumColors.NightBg,
        onBackground = StadiumColors.TextPrimary,
        surface = StadiumColors.CardBg,
        onSurface = StadiumColors.TextPrimary,
        surfaceVariant = StadiumColors.CardElevated,
        onSurfaceVariant = StadiumColors.TextSecondary,
        error = StadiumColors.RedCard,
        onError = Color.White
    )

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
