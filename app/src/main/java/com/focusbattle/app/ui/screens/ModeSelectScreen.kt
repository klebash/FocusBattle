package com.focusbattle.app.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusbattle.app.model.FocusBattleState
import com.focusbattle.app.model.Team
import com.focusbattle.app.ui.components.ClubCrest
import com.focusbattle.app.ui.theme.StadiumColors

@Composable
fun ModeSelectScreen(
    singleTeam: Team,
    appState: FocusBattleState,
    onSelectSingle: () -> Unit,
    onSelectMulti: () -> Unit
) {
    val primary = StadiumColors.AppBlue
    val clubColor = Color(singleTeam.primaryColorHex)
    val spUnlocked = appState.unlockedPlayers.size
    val totalPlayers = singleTeam.players.size
    val leagueCount = appState.leagues.size
    val activeLeague = appState.leagues.firstOrNull { it.id == appState.activeLeagueId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumColors.NightBg)
            .padding(horizontal = 22.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(primary)
                .padding(horizontal = 16.dp, vertical = 7.dp)
        ) {
            Text(
                text = "★ ${appState.coins}",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "FocusBattle",
            color = StadiumColors.TextPrimary,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Choose your mode. Focus earns shared coins everywhere.",
            color = StadiumColors.TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(30.dp))

        // Single Player Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(primary)
                .clickable { onSelectSingle() }
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClubCrest(
                primaryColor = clubColor,
                accentColor = Color.White,
                initials = singleTeam.shortName,
                size = 62.dp
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SINGLE PLAYER",
                    color = Color(0xCCFFFFFF),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = singleTeam.name,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$spUnlocked/$totalPlayers legends • Squad & Market",
                    color = Color(0xEEFFFFFF),
                    fontSize = 12.sp
                )
            }
            Text(
                text = "→",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Multiplayer Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(2.dp, primary, RoundedCornerShape(22.dp))
                .clickable { onSelectMulti() }
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClubCrest(
                primaryColor = Color(activeLeague?.userClubColorHex ?: 0xFF1D3C87),
                accentColor = Color.White,
                initials = "PVP",
                size = 62.dp
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MULTIPLAYER • LEAGUES",
                    color = primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = activeLeague?.name ?: "Leagues",
                    color = StadiumColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (leagueCount > 0) {
                        "$leagueCount active • Separate club per league"
                    } else {
                        "Create a league & compete 1v1"
                    },
                    color = StadiumColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            Text(
                text = "→",
                color = primary,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
