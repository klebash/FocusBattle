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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.focusbattle.app.data.TeamRepository
import com.focusbattle.app.model.FocusBattleState
import com.focusbattle.app.ui.components.ClubCrest
import com.focusbattle.app.ui.theme.StadiumColors

@Composable
fun TeamSelectScreen(
    appState: FocusBattleState,
    onClubSaved: (name: String, primaryColorHex: Long) -> Unit
) {
    var clubName by remember(appState.customClubName) {
        mutableStateOf(appState.customClubName ?: "")
    }
    var selectedColorHex by remember(appState.customClubColorHex) {
        mutableLongStateOf(appState.customClubColorHex)
    }

    val primary = StadiumColors.AppBlue
    val clubColor = Color(selectedColorHex)
    val previewName = clubName.trim().ifEmpty { "My Club" }
    val previewInitials = previewName.filter { it.isLetterOrDigit() }.take(3).uppercase().ifEmpty { "MFC" }
    val totalLegends = TeamRepository.allPlayers.size
    val totalUnlocked = appState.unlockedPlayers.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumColors.NightBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(primary)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = "FOCUSBATTLE • $totalLegends LEGENDS",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = if (appState.hasCreatedClub) "Edit Club" else "Create Your Club",
            color = StadiumColors.TextPrimary,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Name your club and pick your jersey color. Focus sessions earn points to sign legends.",
            color = StadiumColors.TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(primary)
                .padding(vertical = 26.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ClubCrest(
                primaryColor = clubColor,
                accentColor = Color.White,
                initials = previewInitials,
                size = 86.dp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = previewName,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (totalUnlocked > 0) {
                    "$totalUnlocked / $totalLegends unlocked"
                } else {
                    "4-3-3 • $totalLegends legends available"
                },
                color = Color(0xDDFFFFFF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "CLUB NAME",
            color = StadiumColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = clubName,
            onValueChange = { if (it.length <= 24) clubName = it },
            placeholder = {
                Text(
                    text = "e.g. Anfield Kings, Athens FC...",
                    color = StadiumColors.TextMuted
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = primary,
                unfocusedBorderColor = StadiumColors.CardBorder,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                cursorColor = primary,
                focusedTextColor = StadiumColors.TextPrimary,
                unfocusedTextColor = StadiumColors.TextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "JERSEY & CREST COLOR",
            color = StadiumColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TeamRepository.clubColorOptions.forEach { hex ->
                val active = hex == selectedColorHex
                val swatchColor = Color(hex)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (active) swatchColor else Color.Transparent)
                        .border(
                            width = if (active) 3.dp else 1.5.dp,
                            color = if (active) StadiumColors.TextPrimary else StadiumColors.CardBorder,
                            shape = CircleShape
                        )
                        .clickable { selectedColorHex = hex }
                        .padding(if (active) 4.dp else 0.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(swatchColor)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(34.dp))

        Button(
            onClick = { onClubSaved(previewName, selectedColorHex) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = primary,
                contentColor = Color.White
            )
        ) {
            Text(
                text = if (appState.hasCreatedClub) "Save" else "Start with $previewName",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
