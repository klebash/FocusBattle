package com.focusbattle.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusbattle.app.data.TeamRepository
import com.focusbattle.app.model.FocusBattleState
import com.focusbattle.app.model.Player
import com.focusbattle.app.model.Position
import com.focusbattle.app.model.Team
import com.focusbattle.app.ui.components.FootballPitchCanvas
import com.focusbattle.app.ui.components.NavSearchIcon
import com.focusbattle.app.ui.components.NavSettingsIcon
import com.focusbattle.app.ui.components.PitchPlayerNode
import com.focusbattle.app.ui.components.PlayerAvatar
import com.focusbattle.app.ui.theme.StadiumColors
import kotlin.math.roundToInt

private enum class SquadViewMode(val label: String) {
    PITCH("Squad (4-3-3)"),
    MARKET("Market")
}

private enum class PositionFilter(val label: String) {
    ALL("All"),
    GK("GK"),
    DEF("DEF"),
    MID("MID"),
    ATT("ATT");

    fun matches(position: Position): Boolean = when (this) {
        ALL -> true
        GK -> position == Position.GK
        DEF -> position == Position.CB || position == Position.LB || position == Position.RB
        MID -> position == Position.CDM || position == Position.CM ||
            position == Position.CAM || position == Position.LM || position == Position.RM
        ATT -> position == Position.LW || position == Position.RW ||
            position == Position.CF || position == Position.ST
    }
}

private data class PitchSlot(
    val label: String,
    val x: Float,
    val y: Float,
    val allowedPositions: Set<Position>,
    val filterJump: PositionFilter
)

private val FORMATION_433_SLOTS = listOf(
    PitchSlot("LW", 0.19f, 0.17f, setOf(Position.LW, Position.LM, Position.CF, Position.ST), PositionFilter.ATT),
    PitchSlot("ST", 0.50f, 0.13f, setOf(Position.ST, Position.CF, Position.LW, Position.RW), PositionFilter.ATT),
    PitchSlot("RW", 0.81f, 0.17f, setOf(Position.RW, Position.RM, Position.CF, Position.ST), PositionFilter.ATT),
    PitchSlot("CM", 0.25f, 0.41f, setOf(Position.CM, Position.CAM, Position.LM, Position.CDM), PositionFilter.MID),
    PitchSlot("CDM", 0.50f, 0.48f, setOf(Position.CDM, Position.CM, Position.CAM), PositionFilter.MID),
    PitchSlot("CM", 0.75f, 0.41f, setOf(Position.CM, Position.CAM, Position.RM, Position.CDM), PositionFilter.MID),
    PitchSlot("LB", 0.14f, 0.67f, setOf(Position.LB, Position.CB, Position.LM), PositionFilter.DEF),
    PitchSlot("CB", 0.38f, 0.71f, setOf(Position.CB, Position.CDM), PositionFilter.DEF),
    PitchSlot("CB", 0.62f, 0.71f, setOf(Position.CB, Position.CDM), PositionFilter.DEF),
    PitchSlot("RB", 0.86f, 0.67f, setOf(Position.RB, Position.CB, Position.RM), PositionFilter.DEF),
    PitchSlot("GK", 0.50f, 0.89f, setOf(Position.GK), PositionFilter.GK)
)

@Composable
fun SquadScreen(
    team: Team,
    appState: FocusBattleState,
    initialMarketOpen: Boolean = false,
    lockedViewMode: Boolean = false,
    onBuyPlayer: (Player) -> Unit,
    onSetFocusTarget: (Player) -> Unit,
    onChangeTeam: () -> Unit
) {
    val primary = StadiumColors.AppBlue
    val clubColor = Color(team.primaryColorHex)

    var selectedPlayer by remember { mutableStateOf<Player?>(null) }
    var viewMode by remember(initialMarketOpen, lockedViewMode) {
        mutableStateOf(if (initialMarketOpen) SquadViewMode.MARKET else SquadViewMode.PITCH)
    }
    var searchQuery by remember { mutableStateOf("") }
    var positionFilter by remember { mutableStateOf(PositionFilter.ALL) }

    val unlockedList = remember(team.players, appState.unlockedPlayers) {
        team.players
            .filter { appState.unlockedPlayers.containsKey(it.id) }
            .sortedByDescending { p ->
                val stars = appState.unlockedPlayers[p.id]?.stars ?: 0
                p.baseRating + stars
            }
    }
    val unlockedCount = unlockedList.size
    val totalPlayers = team.players.size
    val progress = if (totalPlayers > 0) unlockedCount.toFloat() / totalPlayers else 0f

    val bestEleven = remember(unlockedList) {
        val used = mutableSetOf<String>()
        FORMATION_433_SLOTS.mapIndexed { idx, slot ->
            val pick = unlockedList.firstOrNull { it.id !in used && it.position in slot.allowedPositions }
            if (pick != null) {
                used.add(pick.id)
                slot to pick
            } else {
                slot to TeamRepository.starterSquad[idx]
            }
        }
    }
    val teamOvr = remember(bestEleven, appState.unlockedPlayers) {
        bestEleven.map { (_, p) ->
            val stars = appState.unlockedPlayers[p.id]?.stars ?: 1
            p.baseRating + (stars - 1).coerceAtLeast(0)
        }.average().roundToInt()
    }

    val filteredCollection = remember(team.players, searchQuery, positionFilter) {
        val q = searchQuery.trim()
        team.players.filter { player ->
            val matchesPos = positionFilter.matches(player.position)
            val matchesQuery = q.isEmpty() ||
                player.name.contains(q, ignoreCase = true) ||
                player.shortName.contains(q, ignoreCase = true) ||
                player.position.code.equals(q, ignoreCase = true)
            matchesPos && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = team.name,
                    color = StadiumColors.TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "OVR $teamOvr  •  $unlockedCount/$totalPlayers",
                    color = StadiumColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(primary)
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "★ ${appState.coins}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StadiumColors.CardElevated)
                        .border(1.dp, StadiumColors.CardBorder, RoundedCornerShape(10.dp))
                        .clickable { onChangeTeam() },
                    contentAlignment = Alignment.Center
                ) {
                    NavSettingsIcon(color = primary, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50)),
            color = primary,
            trackColor = StadiumColors.CardElevated
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (!lockedViewMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StadiumColors.CardElevated)
                    .border(1.dp, StadiumColors.CardBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                SquadViewMode.entries.forEach { mode ->
                    val active = mode == viewMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) primary else Color.Transparent)
                            .clickable { viewMode = mode }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (mode == SquadViewMode.MARKET) "Market ($totalPlayers)" else mode.label,
                            color = if (active) Color.White else StadiumColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (viewMode == SquadViewMode.PITCH) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(2.dp, primary, RoundedCornerShape(20.dp))
            ) {
                FootballPitchCanvas(
                    pitchColor = StadiumColors.PitchLight,
                    modifier = Modifier.fillMaxSize()
                )

                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()
                val density = LocalDensity.current
                val nodeWidthPx = with(density) { 74.dp.toPx() }
                val nodeHeightPx = with(density) { 74.dp.toPx() }

                bestEleven.forEach { (slot, player) ->
                    val x = (slot.x * widthPx - nodeWidthPx / 2f).roundToInt()
                    val y = (slot.y * heightPx - nodeHeightPx / 2f).roundToInt()
                    val isStarter = player.id.startsWith("starter_")
                    val prog = appState.unlockedPlayers[player.id]
                    val stars = prog?.stars ?: 1
                    val effectiveOvr = player.baseRating + (stars - 1).coerceAtLeast(0)

                    PitchPlayerNode(
                        playerId = player.id,
                        playerName = player.name,
                        shortName = if (isStarter) slot.label else player.shortName,
                        number = player.number,
                        positionCode = player.position.code,
                        minMinutesToScout = effectiveOvr,
                        stars = stars,
                        unlocked = true,
                        isGoalKeeper = slot.label == "GK",
                        kitColor = clubColor,
                        accentColor = Color.White,
                        modifier = Modifier
                            .offset { IntOffset(x, y) }
                            .clickable {
                                if (isStarter) {
                                    positionFilter = slot.filterJump
                                    viewMode = SquadViewMode.MARKET
                                } else {
                                    selectedPlayer = player
                                }
                            }
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = {
                    NavSearchIcon(color = StadiumColors.TextMuted, modifier = Modifier.size(18.dp))
                },
                placeholder = {
                    Text(
                        text = "Search player or position...",
                        color = StadiumColors.TextMuted,
                        fontSize = 13.sp
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        Text(
                            text = "✕",
                            color = primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clickable { searchQuery = "" }
                                .padding(horizontal = 12.dp)
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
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

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PositionFilter.entries.forEach { filter ->
                    val active = filter == positionFilter
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) primary else Color.White)
                            .border(
                                width = 1.dp,
                                color = if (active) primary else StadiumColors.CardBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { positionFilter = filter }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = filter.label,
                            color = if (active) Color.White else StadiumColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredCollection.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No players found.",
                        color = StadiumColors.TextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredCollection, key = { it.id }) { player ->
                        val prog = appState.unlockedPlayers[player.id]
                        val unlocked = prog != null
                        val canAfford = !unlocked && appState.coins >= player.price
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (unlocked) Color.White else StadiumColors.CardElevated)
                                .border(
                                    width = if (unlocked || canAfford) 1.5.dp else 1.dp,
                                    color = if (unlocked || canAfford) primary else StadiumColors.CardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedPlayer = player }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                PlayerAvatar(
                                    playerId = player.id,
                                    playerName = player.name,
                                    number = player.number,
                                    kitColor = if (player.position.code == "GK") Color(0xFF1B5E20) else clubColor,
                                    accentColor = clubColor,
                                    unlocked = unlocked,
                                    size = 54.dp
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (unlocked || canAfford) primary else Color.White)
                                        .border(0.8.dp, primary, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = if (prog != null) "${prog.stars}★" else "${player.price}★",
                                        color = if (unlocked || canAfford) Color.White else primary,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = player.shortName,
                                color = StadiumColors.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${player.position.code} • ${player.baseRating}",
                                color = StadiumColors.TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }

    selectedPlayer?.let { player ->
        val prog = appState.unlockedPlayers[player.id]
        val owned = prog != null
        val canAfford = appState.coins >= player.price

        AlertDialog(
            onDismissRequest = { selectedPlayer = null },
            containerColor = StadiumColors.CardBg,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayerAvatar(
                        playerId = player.id,
                        playerName = player.name,
                        number = player.number,
                        kitColor = if (player.position.code == "GK") Color(0xFF1B5E20) else clubColor,
                        accentColor = clubColor,
                        unlocked = owned,
                        size = 64.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = player.name,
                            color = StadiumColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${player.position.labelGr} (${player.position.code})",
                            color = StadiumColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatLine("Base OVR", "${player.baseRating}")
                    StatLine("Position", player.position.code)
                    if (prog != null) {
                        val bonus = (prog.stars - 1).coerceAtLeast(0)
                        val effectiveOvr = player.baseRating + bonus
                        StatLine(
                            "Active OVR",
                            if (bonus > 0) "$effectiveOvr (${player.baseRating} +$bonus★)" else "${player.baseRating}"
                        )
                        StatLine("Training Level", "${prog.stars}★ / 5★")
                        StatLine("Focus Sessions", "${prog.sessionsCompleted}")
                        StatLine("Training Time", "${prog.totalMinutes} min")
                        Text(
                            text = "Each star earned from focus sessions boosts this player's OVR by +1 (up to +4 at 5★).",
                            color = StadiumColors.TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    } else {
                        StatLine("Transfer Price", "${player.price} ★")
                        StatLine("Your Balance", "${appState.coins} ★")
                        Text(
                            text = if (canAfford) {
                                "Ready to sign! Add him straight to your squad."
                            } else {
                                "Need ${player.price - appState.coins} ★ more to sign."
                            },
                            color = StadiumColors.TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            },
            confirmButton = {
                if (owned) {
                    Button(
                        onClick = {
                            selectedPlayer = null
                            onSetFocusTarget(player)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primary)
                    ) {
                        Text("Train", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else if (canAfford) {
                    Button(
                        onClick = {
                            onBuyPlayer(player)
                            selectedPlayer = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primary)
                    ) {
                        Text("Sign (${player.price} ★)", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            selectedPlayer = null
                            onSetFocusTarget(player)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primary)
                    ) {
                        Text("Set Target", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedPlayer = null }) {
                    Text("Close", color = StadiumColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StadiumColors.CardElevated)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = StadiumColors.TextSecondary, fontSize = 13.sp)
        Text(text = value, color = StadiumColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
