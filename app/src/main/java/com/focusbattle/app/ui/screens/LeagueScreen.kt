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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusbattle.app.data.MatchEngine
import com.focusbattle.app.data.SupabaseConfig
import com.focusbattle.app.data.TeamRepository
import com.focusbattle.app.model.FocusBattleState
import com.focusbattle.app.model.League
import com.focusbattle.app.model.LeagueMatch
import com.focusbattle.app.model.LeagueMember
import com.focusbattle.app.model.MatchdayCadence
import com.focusbattle.app.model.Player
import com.focusbattle.app.model.Team
import com.focusbattle.app.ui.components.NavBackIcon
import com.focusbattle.app.ui.theme.StadiumColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LeagueSubTab(val label: String) {
    TABLE("Table"),
    FIXTURES("Fixtures"),
    SQUAD("Club")
}

@Composable
fun LeagueScreen(
    team: Team,
    appState: FocusBattleState,
    isSyncing: Boolean = false,
    syncMessage: String? = null,
    onSyncOnline: () -> Unit = {},
    onCreateLeague: (name: String, cadence: MatchdayCadence, botCount: Int, startingBudget: Int, code: String?, clubName: String, clubColorHex: Long) -> Unit,
    onSelectLeague: (String?) -> Unit,
    onGenerateSchedule: (League) -> Unit = {},
    onPlayMatchday: (League) -> LeagueMatch?,
    onBuyLeaguePlayer: (leagueId: String, player: Player) -> Unit
) {
    val primary = StadiumColors.AppBlue
    val activeLeague = appState.leagues.firstOrNull { it.id == appState.activeLeagueId }

    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var subTab by remember { mutableStateOf(LeagueSubTab.TABLE) }
    var sortByFocus by remember { mutableStateOf(false) }
    var matchReport by remember { mutableStateOf<LeagueMatch?>(null) }

    if (activeLeague == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Leagues",
                    color = StadiumColors.TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (SupabaseConfig.isConfigured) StadiumColors.Success else StadiumColors.CardElevated)
                        .border(
                            1.dp,
                            if (SupabaseConfig.isConfigured) StadiumColors.Success else StadiumColors.CardBorder,
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (SupabaseConfig.isConfigured) "ONLINE" else "LOCAL",
                        color = if (SupabaseConfig.isConfigured) Color.White else StadiumColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (!syncMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = syncMessage,
                    color = primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (SupabaseConfig.isConfigured) {
                    "Create a league or join with a 6-character code."
                } else {
                    "Local demo mode."
                },
                color = StadiumColors.TextSecondary,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primary)
                ) {
                    Text("+ Create", color = Color.White, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showJoinDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, primary)
                ) {
                    Text("Join Code", color = primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (appState.leagues.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(StadiumColors.CardElevated)
                        .border(1.dp, StadiumColors.CardBorder, RoundedCornerShape(18.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No leagues yet.\nCreate one and invite your friends!",
                        color = StadiumColors.TextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                }
            } else {
                Text(
                    text = "Your Leagues",
                    color = StadiumColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                appState.leagues.forEach { league ->
                    val user = league.members.firstOrNull { it.isUser }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .border(1.5.dp, StadiumColors.CardBorder, RoundedCornerShape(16.dp))
                            .clickable { onSelectLeague(league.id) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = league.name,
                                color = StadiumColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${league.cadence.labelGr} • MD ${league.currentMatchday.coerceAtMost(league.totalMatchdays)}/${league.totalMatchdays} • ${league.inviteCode}",
                                color = StadiumColors.TextSecondary,
                                fontSize = 11.sp
                            )
                            if (user != null) {
                                Text(
                                    text = "${user.unlockedPlayerIds.size} players • ${user.points} pts",
                                    color = primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "→",
                            color = primary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    } else {
        val userMember = activeLeague.members.firstOrNull { it.isUser }
        val seasonFinished = activeLeague.currentMatchday > activeLeague.totalMatchdays

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StadiumColors.CardElevated)
                        .border(1.dp, StadiumColors.CardBorder, RoundedCornerShape(10.dp))
                        .clickable { onSelectLeague(null) },
                    contentAlignment = Alignment.Center
                ) {
                    NavBackIcon(color = primary, modifier = Modifier.size(18.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeLeague.name,
                        color = StadiumColors.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${activeLeague.inviteCode} • ${activeLeague.cadence.labelGr} • MD ${activeLeague.currentMatchday.coerceAtMost(activeLeague.totalMatchdays)}/${activeLeague.totalMatchdays}",
                        color = StadiumColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StadiumColors.CardElevated)
                    .border(1.dp, StadiumColors.CardBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                LeagueSubTab.entries.forEach { tab ->
                    val active = tab == subTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) primary else Color.Transparent)
                            .clickable { subTab = tab }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            color = if (active) Color.White else StadiumColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (subTab) {
                LeagueSubTab.TABLE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPill("Standings", !sortByFocus, primary, Modifier.weight(1f)) {
                            sortByFocus = false
                        }
                        FilterPill("Focus Board", sortByFocus, primary, Modifier.weight(1f)) {
                            sortByFocus = true
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val standings = remember(activeLeague.members, sortByFocus) {
                        if (sortByFocus) {
                            activeLeague.members.sortedByDescending { it.totalFocusMinutes }
                        } else {
                            activeLeague.members.sortedWith(
                                compareByDescending<LeagueMember> { it.points }
                                    .thenByDescending { it.goalDiff }
                                    .thenByDescending { it.goalsFor }
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(standings, key = { _, m -> m.id }) { idx, member ->
                            val r = MatchEngine.computeRatings(member, team.players)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (member.isUser) primary.copy(alpha = 0.08f) else Color.White)
                                    .border(
                                        width = if (member.isUser) 1.5.dp else 1.dp,
                                        color = if (member.isUser) primary else StadiumColors.CardBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    color = if (idx == 0) primary else StadiumColors.TextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.width(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (member.isUser) "${member.name} (You)" else member.name,
                                        color = StadiumColors.TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "OVR ${r.overall} (ATT ${r.att} · MID ${r.mid} · DEF ${r.def})",
                                        color = StadiumColors.TextMuted,
                                        fontSize = 10.sp
                                    )
                                }
                                if (sortByFocus) {
                                    Text(
                                        text = "${member.totalFocusMinutes}m",
                                        color = primary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                } else {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${member.points} pts",
                                            color = primary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "${member.wins}-${member.draws}-${member.losses} (${member.goalsFor}:${member.goalsAgainst})",
                                            color = StadiumColors.TextMuted,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LeagueSubTab.FIXTURES -> {
                    val displayMd = activeLeague.currentMatchday.coerceAtMost(activeLeague.totalMatchdays)
                    val roundMatches = activeLeague.matches.filter { it.matchday == displayMd }

                    if (activeLeague.matches.isEmpty()) {
                        if (activeLeague.members.size >= 2) {
                            Button(
                                onClick = { onGenerateSchedule(activeLeague) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = primary)
                            ) {
                                Text(
                                    text = "Generate Schedule (${activeLeague.members.size})",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(StadiumColors.CardElevated)
                                    .border(1.dp, StadiumColors.CardBorder, RoundedCornerShape(14.dp))
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Waiting for players (Code: ${activeLeague.inviteCode})",
                                    color = StadiumColors.TextSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    } else if (!seasonFinished) {
                        val kickoffMs = if (activeLeague.nextMatchdayAtMillis > 0L) {
                            activeLeague.nextMatchdayAtMillis
                        } else {
                            MatchEngine.computeNextKickoffMillis(activeLeague.cadence)
                        }
                        val nowMs = System.currentTimeMillis()
                        val remainingMs = (kickoffMs - nowMs).coerceAtLeast(0L)
                        val remHours = remainingMs / (1000L * 60 * 60)
                        val remMins = (remainingMs / (1000L * 60)) % 60
                        val dateFmt = remember {
                            SimpleDateFormat("dd/MM 'at' HH:mm", Locale.getDefault())
                        }
                        val kickoffLabel = dateFmt.format(Date(kickoffMs))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(primary)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "NEXT KICKOFF • MD ${activeLeague.currentMatchday}",
                                color = Color(0xCCFFFFFF),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = kickoffLabel,
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (remainingMs > 0L) {
                                    "In ${remHours}h ${remMins}m"
                                } else {
                                    "Starting now..."
                                },
                                color = Color(0xEEFFFFFF),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(primary)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Season finished!",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    val allPlayed = activeLeague.matches.filter { it.isPlayed }.sortedByDescending { it.matchday }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!seasonFinished && roundMatches.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Matchday $displayMd",
                                    color = StadiumColors.TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            items(roundMatches, key = { it.id }) { m ->
                                MatchCard(m = m, primary = primary, onClick = { if (m.isPlayed) matchReport = m })
                            }
                        }
                        if (allPlayed.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Results",
                                    color = StadiumColors.TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            items(allPlayed, key = { "done_${it.id}" }) { m ->
                                MatchCard(m = m, primary = primary, onClick = { matchReport = m })
                            }
                        }
                    }
                }

                LeagueSubTab.SQUAD -> {
                    if (userMember != null) {
                        val r = MatchEngine.computeRatings(userMember, team.players)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(primary)
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("WALLET", color = Color(0xCCFFFFFF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text("★ ${appState.coins}", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Focus: ${userMember.matchdayFocusMinutes}m (+${r.focusBoost} OVR)", color = Color(0xEEFFFFFF), fontSize = 11.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("OVR ${r.overall}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                Text("ATT ${r.att} · MID ${r.mid} · DEF ${r.def}", color = Color(0xEEFFFFFF), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val ownedSet = userMember.unlockedPlayerIds.toSet()
                        val buyable = remember(team.players, ownedSet) {
                            team.players.filter { it.id !in ownedSet }.take(60)
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(buyable, key = { it.id }) { player ->
                                val canAfford = appState.coins >= player.price
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White)
                                        .border(1.dp, if (canAfford) primary else StadiumColors.CardBorder, RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = player.name,
                                            color = StadiumColors.TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${player.position.code} • OVR ${player.baseRating}",
                                            color = StadiumColors.TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Button(
                                        onClick = { onBuyLeaguePlayer(activeLeague.id, player) },
                                        enabled = canAfford,
                                        colors = ButtonDefaults.buttonColors(containerColor = primary),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("${player.price} ★", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var clubName by remember { mutableStateOf(team.name) }
        var clubColorHex by remember { mutableLongStateOf(team.primaryColorHex) }
        var cadence by remember { mutableStateOf(MatchdayCadence.WEEKLY) }
        var botCount by remember { mutableIntStateOf(5) }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = StadiumColors.CardBg,
            title = { Text("New League", color = StadiumColors.TextPrimary, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text("League name...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primary,
                            unfocusedBorderColor = StadiumColors.CardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = clubName,
                        onValueChange = { if (it.length <= 24) clubName = it },
                        placeholder = { Text("Your club name...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primary,
                            unfocusedBorderColor = StadiumColors.CardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Jersey & Crest Color", color = StadiumColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TeamRepository.clubColorOptions.forEach { hex ->
                            val active = hex == clubColorHex
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .border(if (active) 2.5.dp else 1.dp, if (active) StadiumColors.TextPrimary else StadiumColors.CardBorder, CircleShape)
                                    .clickable { clubColorHex = hex }
                                    .padding(if (active) 3.dp else 0.dp)
                                    .background(Color(hex), CircleShape)
                            )
                        }
                    }
                    Text("Schedule (Kickoff 22:00)", color = StadiumColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MatchdayCadence.entries.forEach { c ->
                            FilterPill(c.labelGr, cadence == c, primary, Modifier.weight(1f)) { cadence = c }
                        }
                    }
                    if (!SupabaseConfig.isConfigured) {
                        Text("Opponents", color = StadiumColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 5, 7).forEach { cnt ->
                                FilterPill("$cnt bots", botCount == cnt, primary, Modifier.weight(1f)) { botCount = cnt }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateDialog = false
                        onCreateLeague(
                            name.ifBlank { "Focus League" },
                            cadence,
                            botCount,
                            200,
                            null,
                            clubName.trim().ifBlank { team.name },
                            clubColorHex
                        )
                        subTab = LeagueSubTab.TABLE
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primary)
                ) {
                    Text("Create", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel", color = StadiumColors.TextSecondary) }
            }
        )
    }

    if (showJoinDialog) {
        var code by remember { mutableStateOf("") }
        var clubName by remember { mutableStateOf(team.name) }
        var clubColorHex by remember { mutableLongStateOf(team.primaryColorHex) }
        AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            containerColor = StadiumColors.CardBg,
            title = { Text("Join League", color = StadiumColors.TextPrimary, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { if (it.length <= 6) code = it.uppercase() },
                        placeholder = { Text("6-char code (e.g. LIV492)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = clubName,
                        onValueChange = { if (it.length <= 24) clubName = it },
                        placeholder = { Text("Your club name...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Jersey & Crest Color", color = StadiumColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TeamRepository.clubColorOptions.forEach { hex ->
                            val active = hex == clubColorHex
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .border(if (active) 2.5.dp else 1.dp, if (active) StadiumColors.TextPrimary else StadiumColors.CardBorder, CircleShape)
                                    .clickable { clubColorHex = hex }
                                    .padding(if (active) 3.dp else 0.dp)
                                    .background(Color(hex), CircleShape)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showJoinDialog = false
                        onCreateLeague(
                            "League ${code.ifBlank { "LIVE" }}",
                            MatchdayCadence.WEEKLY,
                            5,
                            200,
                            code.ifBlank { null },
                            clubName.trim().ifBlank { team.name },
                            clubColorHex
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primary)
                ) {
                    Text("Join", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinDialog = false }) { Text("Cancel", color = StadiumColors.TextSecondary) }
            }
        )
    }

    matchReport?.let { m ->
        val hr = m.homeRatings
        val ar = m.awayRatings
        AlertDialog(
            onDismissRequest = { matchReport = null },
            containerColor = StadiumColors.CardBg,
            title = {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Matchday ${m.matchday}", color = StadiumColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${m.homeName} ${m.homeGoals ?: "-"} - ${m.awayGoals ?: "-"} ${m.awayName}",
                        color = primary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                }
            },
            text = {
                if (hr != null && ar != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CompareRow("ATT", "${hr.att}", "${ar.att}")
                        CompareRow("MID", "${hr.mid}", "${ar.mid}")
                        CompareRow("DEF / GK", "${hr.def}", "${ar.def}")
                        CompareRow("Focus Boost", "+${hr.focusBoost}", "+${ar.focusBoost}")
                        CompareRow("Team OVR", "${hr.overall}", "${ar.overall}")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { matchReport = null }, colors = ButtonDefaults.buttonColors(containerColor = primary)) {
                    Text("OK", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    active: Boolean,
    primary: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) primary else Color.White)
            .border(1.dp, if (active) primary else StadiumColors.CardBorder, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) Color.White else StadiumColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MatchCard(m: LeagueMatch, primary: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, StadiumColors.CardBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = m.homeName,
            color = StadiumColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (m.isPlayed) primary else StadiumColors.CardElevated)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (m.isPlayed) "${m.homeGoals} - ${m.awayGoals}" else "vs",
                color = if (m.isPlayed) Color.White else primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            text = m.awayName,
            color = StadiumColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompareRow(label: String, left: String, right: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StadiumColors.CardElevated)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(left, color = StadiumColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = StadiumColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Text(right, color = StadiumColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
    }
}
