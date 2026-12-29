package com.focusbattle.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusbattle.app.model.FocusBattleState
import com.focusbattle.app.model.SessionRecord
import com.focusbattle.app.model.Team
import com.focusbattle.app.ui.components.PlayerAvatar
import com.focusbattle.app.ui.theme.StadiumColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatsScreen(
    team: Team,
    appState: FocusBattleState
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = "Stats & History",
            color = StadiumColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = team.name,
            color = StadiumColors.TextSecondary,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                label = "Focus Minutes",
                value = "${appState.totalFocusMinutes}′",
                valueColor = StadiumColors.AppBlue,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "Wins",
                value = "${appState.completedSessions}",
                valueColor = StadiumColors.AppBlue,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                label = "Red Cards",
                value = "${appState.redCards}",
                valueColor = StadiumColors.RedCard,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "Best Streak",
                value = "${appState.bestStreak}",
                valueColor = StadiumColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Recent Matches",
            color = StadiumColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (appState.history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StadiumColors.CardBg)
                    .border(1.dp, StadiumColors.CardBorder, RoundedCornerShape(16.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matches yet.\nStart your first focus session!",
                    color = StadiumColors.TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(appState.history.reversed()) { record ->
                    SessionHistoryRow(record = record, team = team)
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(StadiumColors.CardElevated)
            .border(1.dp, StadiumColors.CardBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(
            text = label,
            color = StadiumColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun SessionHistoryRow(record: SessionRecord, team: Team) {
    val formatter = remember {
        SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
    }
    val dateLabel = formatter.format(Date(record.timestampMillis))
    val player = team.players.firstOrNull { it.id == record.playerId }
    val primary = StadiumColors.AppBlue
    val clubColor = Color(team.primaryColorHex)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(StadiumColors.CardBg)
            .border(
                width = 1.dp,
                color = if (record.completed) StadiumColors.CardBorder else StadiumColors.RedCard.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayerAvatar(
            playerId = record.playerId,
            playerName = record.playerName,
            number = player?.number ?: 0,
            kitColor = if (player?.position?.code == "GK") Color(0xFF1B5E20) else clubColor,
            accentColor = if (record.completed) clubColor else StadiumColors.RedCard,
            unlocked = true,
            redCarded = !record.completed,
            showLockOverlay = false,
            size = 42.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = record.playerName,
                color = StadiumColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$dateLabel • ${record.durationMinutes} min",
                color = StadiumColors.TextSecondary,
                fontSize = 11.sp
            )
        }
        if (record.completed) {
            Text(
                text = "+${record.coinsEarned} ★",
                color = primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
        } else {
            Text(
                text = "RED CARD",
                color = StadiumColors.RedCard,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
