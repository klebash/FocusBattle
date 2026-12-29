package com.focusbattle.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusbattle.app.model.FocusBattleState
import com.focusbattle.app.model.Player
import com.focusbattle.app.model.Team
import com.focusbattle.app.ui.components.ClubCrest
import com.focusbattle.app.ui.components.FocusRingCanvas
import com.focusbattle.app.ui.components.NavHomeIcon
import com.focusbattle.app.ui.components.NavMarketIcon
import com.focusbattle.app.ui.components.PlayerAvatar
import com.focusbattle.app.ui.theme.StadiumColors
import kotlin.math.roundToInt

private val PRESET_MINUTES = listOf(15, 25, 45, 60, 90)

@Composable
fun FocusScreen(
    team: Team,
    appState: FocusBattleState,
    selectedMinutes: Int,
    onMinutesChange: (Int) -> Unit,
    targetPlayer: Player,
    isRunning: Boolean,
    remainingSeconds: Int,
    totalSeconds: Int,
    leftAppWarning: Boolean,
    onStart: () -> Unit,
    onGiveUpConfirm: () -> Unit,
    onToggleStrictMode: (Boolean) -> Unit,
    onDismissWarning: () -> Unit,
    onChangeTeam: () -> Unit,
    onOpenMarket: () -> Unit,
    hasOverlayPermission: Boolean,
    onRequestOverlayPermission: () -> Unit
) {
    val primary = StadiumColors.AppBlue
    val clubColor = Color(team.primaryColorHex)
    var showGiveUpDialog by remember { mutableStateOf(false) }

    val progress = if (isRunning && totalSeconds > 0) {
        remainingSeconds.toFloat() / totalSeconds.toFloat()
    } else {
        1f
    }

    val displaySeconds = if (isRunning) remainingSeconds else selectedMinutes * 60
    val mins = displaySeconds / 60
    val secs = displaySeconds % 60
    val formattedTime = "%02d:%02d".format(mins, secs)

    val rewardPoints = selectedMinutes * 2
    val isOwned = appState.unlockedPlayers.containsKey(targetPlayer.id)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Symmetric Header: [Home Icon]  [Crest + Team Name]  [★ Coins]
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(StadiumColors.CardElevated)
                    .border(1.dp, StadiumColors.CardBorder, RoundedCornerShape(12.dp))
                    .clickable(enabled = !isRunning) { onChangeTeam() },
                contentAlignment = Alignment.Center
            ) {
                NavHomeIcon(color = primary, modifier = Modifier.size(18.dp))
            }

            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClubCrest(
                    primaryColor = clubColor,
                    accentColor = Color.White,
                    initials = team.shortName,
                    size = 34.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = team.name,
                    color = StadiumColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clip(RoundedCornerShape(50))
                    .background(primary)
                    .clickable(enabled = !isRunning) { onOpenMarket() }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "★ ${appState.coins}",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (leftAppWarning && isRunning) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(primary)
                    .clickable { onDismissWarning() }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Warning! Stay focused to avoid a red card.",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Target player card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(StadiumColors.CardBg)
                .border(1.5.dp, StadiumColors.CardBorder, RoundedCornerShape(16.dp))
                .clickable(enabled = !isRunning) { onOpenMarket() }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatar(
                playerId = targetPlayer.id,
                playerName = targetPlayer.name,
                number = targetPlayer.number,
                kitColor = if (targetPlayer.position.code == "GK") Color(0xFF1B5E20) else clubColor,
                accentColor = clubColor,
                unlocked = isOwned,
                showLockOverlay = false,
                size = 48.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isOwned) "TRAINING" else "${appState.coins}/${targetPlayer.price} ★",
                    color = primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = targetPlayer.name,
                    color = StadiumColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${targetPlayer.position.code} • OVR ${targetPlayer.baseRating}",
                    color = StadiumColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            if (!isRunning) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StadiumColors.CardElevated)
                        .border(1.dp, StadiumColors.CardBorder, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    NavMarketIcon(color = primary, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        val avatarSaturation = if (isRunning && totalSeconds > 0) {
            (0.20f + 0.80f * (1f - progress)).coerceIn(0.20f, 1f)
        } else {
            1f
        }
        Box(
            modifier = Modifier.size(236.dp),
            contentAlignment = Alignment.Center
        ) {
            FocusRingCanvas(
                progress = progress,
                accentColor = primary,
                isRunning = isRunning,
                isWarning = leftAppWarning,
                modifier = Modifier.fillMaxSize()
            )
            PlayerAvatar(
                playerId = targetPlayer.id,
                playerName = targetPlayer.name,
                number = targetPlayer.number,
                kitColor = if (targetPlayer.position.code == "GK") Color(0xFF1B5E20) else clubColor,
                accentColor = clubColor,
                unlocked = true,
                saturation = avatarSaturation,
                showLockOverlay = false,
                size = 152.dp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = formattedTime,
            color = StadiumColors.TextPrimary,
            fontSize = 48.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )
        Text(
            text = if (isRunning) {
                "+${(totalSeconds / 60).coerceAtLeast(1) * 2} ★ on finish"
            } else {
                "+$rewardPoints ★ reward"
            },
            color = primary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (!isRunning) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PRESET_MINUTES.forEach { preset ->
                    val active = selectedMinutes == preset
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) primary else StadiumColors.CardBg)
                            .border(
                                width = 1.dp,
                                color = if (active) primary else StadiumColors.CardBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onMinutesChange(preset) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${preset}m",
                            color = if (active) Color.White else StadiumColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Slider(
                value = selectedMinutes.toFloat(),
                onValueChange = {
                    val snapped = ((it / 5f).roundToInt() * 5).coerceIn(5, 90)
                    onMinutesChange(snapped)
                },
                valueRange = 5f..90f,
                steps = 16,
                colors = SliderDefaults.colors(
                    thumbColor = primary,
                    activeTrackColor = primary,
                    inactiveTrackColor = StadiumColors.CardBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StadiumColors.CardBg)
                    .border(1.dp, StadiumColors.CardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Strict Mode",
                        color = StadiumColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Leaving the app triggers a red card",
                        color = StadiumColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = appState.strictMode,
                    onCheckedChange = onToggleStrictMode,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = primary,
                        uncheckedThumbColor = StadiumColors.TextMuted,
                        uncheckedTrackColor = StadiumColors.CardElevated
                    )
                )
            }

            if (appState.strictMode && !hasOverlayPermission) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StadiumColors.CardElevated)
                        .border(1.dp, primary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable { onRequestOverlayPermission() }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Enable banner over other apps",
                        color = StadiumColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Allow →",
                        color = primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Kick Off  •  +$rewardPoints ★",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StadiumColors.CardBg)
                    .border(1.dp, StadiumColors.CardBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Stay focused! Finish to collect your coins.",
                    color = StadiumColors.TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = { showGiveUpDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, StadiumColors.RedCard),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StadiumColors.RedCard)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 12.dp, height = 16.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(StadiumColors.RedCard)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Give Up",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showGiveUpDialog) {
        AlertDialog(
            onDismissRequest = { showGiveUpDialog = false },
            containerColor = StadiumColors.CardBg,
            title = {
                Text(
                    text = "Give up session?",
                    color = StadiumColors.TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = "Quitting now gives you a red card and 0 points.",
                    color = StadiumColors.TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGiveUpDialog = false
                        onGiveUpConfirm()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StadiumColors.RedCard)
                ) {
                    Text("Give Up", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGiveUpDialog = false }) {
                    Text("Keep Going", color = primary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
